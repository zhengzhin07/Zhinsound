// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.home

import kotlinx.serialization.json.*
import org.spotube.spotube.core.network.HttpJson
import okio.Buffer
import okio.buffer
import okio.GzipSource
import okio.use

internal const val ZING_CHART = "https://zingmp3.vn/zing-chart"
private val linkedData = Regex("""<script\b[^>]*\btype\s*=\s*["']application/ld\+json["'][^>]*>""", RegexOption.IGNORE_CASE)
private val songPage = Regex("""https://zingmp3\.vn/bai-hat/[A-Za-z0-9%_~-]+/([A-Za-z0-9]{5,20})\.html""")
private val artwork = Regex("""https://(?:photo-resize-zmp3|photo-zmp3|photo-mp3)\.zadn\.vn/[A-Za-z0-9_.%/-]+""")
private val isoDuration = Regex("""PT(?:(\d{1,2})H)?(?:(\d{1,3})M)?(?:(\d{1,2})S)?""")

private fun JsonObject.text(key: String): String =
    (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty().trim()

private fun String.durationMillis(): Long {
    val parts = isoDuration.matchEntire(this)?.groupValues ?: return 0L
    val hours = parts[1].toLongOrNull() ?: 0
    val minutes = parts[2].toLongOrNull() ?: 0
    val seconds = parts[3].toLongOrNull() ?: 0
    return ((hours * 3600 + minutes * 60 + seconds) * 1000).takeIf { it in 1000L..86400000L } ?: 0
}

// URLSession normally expands gzip. Some intermediaries forward compressed bytes without a header.
internal fun decodeZingPage(bytes: ByteArray): String {
    require(bytes.size in 1..2_000_000)
    if (bytes.size < 2 || bytes[0] != 31.toByte() || bytes[1] != 139.toByte()) return bytes.decodeToString()
    return GzipSource(Buffer().write(bytes)).buffer().use { source ->
        val page = Buffer()
        while (page.size <= 2_000_000 && source.read(page, 8192) != -1L) Unit
        require(page.size <= 2_000_000)
        page.readUtf8()
    }
}

/** Only the public MusicPlaylist JSON-LD is read. No scripts, tokens or media endpoints. */
internal fun readZingChart(html: String): List<ChartSong> {
    val entries = linkedData.findAll(html).take(20).mapNotNull { match ->
        val start = match.range.last + 1
        val end = html.indexOf("</script", start, ignoreCase = true)
        if (end <= start) return@mapNotNull null
        val data = runCatching { HttpJson.parseToJsonElement(html.substring(start, end)) as? JsonObject }
            .getOrNull() ?: return@mapNotNull null
        if (data.text("@type") != "MusicPlaylist" || data.text("url").trimEnd('/') != ZING_CHART)
            return@mapNotNull null
        (data["track"] as? JsonObject)?.get("itemListElement") as? JsonArray
    }.firstOrNull() ?: return emptyList()
    return chartRows(entries, false)
}

// Stored facts only. The offline label is independent of the in-memory live chart cache.
internal fun readBundledZing(json: String): List<ChartSong> =
    chartRows(HttpJson.parseToJsonElement(json).jsonArray, true)

internal suspend fun bundledZingSongs(): List<ChartSong> =
    readBundledZing(spotube.composeapp.generated.resources.Res.readBytes("files/zing-chart.json").decodeToString())

private fun chartRows(entries: JsonArray, bundled: Boolean): List<ChartSong> {
    val seen = mutableSetOf<String>()
    val ranks = mutableSetOf<Int>()
    val songs = mutableListOf<ChartSong>()
    for (element in entries.take(100)) {
        val row = element as? JsonObject ?: continue
        val item = if (bundled) row else row["item"] as? JsonObject ?: continue
        if (!bundled && (row.text("@type") != "ListItem" || item.text("@type") != "MusicRecording")) continue
        val url = row.text("url")
        val code = songPage.matchEntire(url)?.groupValues?.get(1) ?: continue
        val title = item.text("name")
        if (title.length !in 1..200 || !isVietnameseTitle(title)) continue
        val rank = row.text("position").toIntOrNull()?.takeIf { it in 1..100 } ?: continue
        val credits = if (bundled) (row["artists"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            else (item["byArtist"] as? JsonArray)?.filterIsInstance<JsonObject>()?.map { it.text("name") }
        val artists = credits?.filter { it.length in 1..140 }?.distinct()?.take(12).orEmpty()
        if (artists.isEmpty() || code in seen || rank in ranks) continue
        seen += code
        ranks += rank
        val image = item.text("image").takeIf { artwork.matches(it) && ".." !in it }
        songs += ChartSong(
            id = "zing-$code", title = title, artist = artists.joinToString(", "), cover = image,
            date = "", genre = "", rank = rank, sourceRank = rank, sourceUri = url,
            durationMs = item.text("duration").durationMillis(), bundledChart = bundled
        )
    }
    return songs.sortedBy { it.sourceRank }
}
