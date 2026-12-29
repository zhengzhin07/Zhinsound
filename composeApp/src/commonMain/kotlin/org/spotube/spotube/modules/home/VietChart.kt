// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.home

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.*
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.plugin_interfaces.plugin_apis.metadata.artist.MetadataArtist
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.Thumbnail
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import kotlin.time.TimeSource
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.hours

internal enum class VietShelf { Popular, Zing, Recent, Pop, Rap, Soul }

internal data class ChartSong(
    val id: String, val title: String, val artist: String, val cover: String?,
    val date: String, val genre: String, val rank: Int,
    val sourceRank: Int = rank,
    val sourceUri: String? = null,
    val durationMs: Long = 0L,
    val bundledChart: Boolean = false
) {
    val query get() = "$title $artist"
    fun matches(candidate: String, artists: List<String>): Boolean {
        if (variant.containsMatchIn(candidate) && !variant.containsMatchIn(title)) return false
        val expected = foldTitle(title)
        val actual = foldTitle(shortTitle(candidate))
        if (expected.isEmpty()) return false
        val credited = splitArtists(artist)
        val performers = artists.flatMap(::splitArtists).filter { it.isNotEmpty() && it in credited }
        if (performers.isEmpty()) return false
        return actual == expected || performers.any { actual == it + expected || actual == expected + it }
    }
}

/** The chart already supplies the recording name and credits. Its link is never an audio URL. */
internal fun ChartSong.asChartTrack(): MetadataTrack {
    val credits = artist.split(separator).map { it.trim() }.filter(String::isNotBlank)
    return MetadataTrack(
        id = "vn-chart:$id", title = title, durationMs = durationMs, trackNumber = null, discNumber = null,
        artists = credits.map { MetadataArtist.Basic("vn-artist:${foldTitle(it)}", it, emptyList(), null) },
        album = null, thumbnails = cover?.let { listOf(Thumbnail(it, 600, 600)) },
        explicit = null, popularity = null, isrcCode = null, externalUri = sourceUri
    )
}

internal suspend fun ChartSong.forPlayback(budgetMs: Long = 3500, lookup: suspend () -> MetadataTrack?): MetadataTrack =
    org.spotube.spotube.modules.plugin.boundedLookup(budgetMs) { lookup() } ?: asChartTrack()

private val variant = Regex("""\b(cover|karaoke|lofi|sped up|slowed|remix|instrumental|live|nightcore|piano|acoustic)\b""", RegexOption.IGNORE_CASE)
private val credits = Regex("""\s*[\[(](?:feat(?:uring)?\.?|ft\.?|official|lyrics?|visualizer|music video|from\s|.*soundtrack).*""", RegexOption.IGNORE_CASE)
private val separator = Regex("""\s*(?:,| & | feat\.? | x | ft\.? )\s*""", RegexOption.IGNORE_CASE)
private fun shortTitle(text: String) = text.replace(credits, "").trim()
private fun splitArtists(text: String) = text.split(separator).map { foldTitle(it.removeSuffix(" - Topic")) }

private val foldMap = buildMap<Char,Char> {
    listOf("aàáảãạăằắẳẵặâầấẩẫậ", "eèéẻẽẹêềếểễệ", "iìíỉĩị", "oòóỏõọôồốổỗộơờớởỡợ",
        "uùúủũụưừứửữự", "yỳýỷỹỵ", "dđ").forEach { group ->
        group.forEach { put(it, group.first()) }
    }
}

internal fun foldTitle(text: String) = buildString {
    for (c in text.lowercase()) if (c.isLetterOrDigit()) append(foldMap[c] ?: c)
}

private val vietMark = Regex("[ăđơư\\u1ea0-\\u1ef9\\u031b\\u0309\\u0323\\u0306]")
private val vietWords = setOf("anh","em","mình","yêu","chúng","ta","và","như","tình","khi","về","không",
    "thôi","qua","chưa","ai","vì","cho","nhau","hoa","mơ","nơi","là","rồi","quên","vui","thanh","năm",
    "sao","thương","nhớ","ngày","nhà","tôi","nàng","môi","tay","tìm","trong","xuân","từng","đi","đêm",
    "hoá","hóa","ra","tân","từ","mất","mưa","của","trái","tim","muốn","một","lặng","im","giờ",
    "thì","với","đã","lớn","giá","yên","bình","mắt","này","thế","qua","đường","mùa","đời")
private val words = Regex("""[^\p{L}\p{M}]+""")

/** The VN chart contains international hits as well. Prefer omission over loose matches.
 * Credits, artist names and soundtrack tags are not evidence of the song language. */
internal fun isVietnameseTitle(text: String): Boolean {
    val base = text.substringBefore('(').substringBefore('[').lowercase().trim()
    if (base.isBlank() || base.any { it.isLetter() && it !in 'a'..'z' && it !in foldMap }) return false
    val tokens = base.split(words).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return false
    // A leading crossed D also occurs in European names. It is not by itself a language signal.
    if (vietMark.containsMatchIn(base.replace("đ",""))) return true
    if (tokens.size == 1 && tokens.first() in setOf("em", "anh", "đi", "đêm")) return true
    val accented = base.any { it in foldMap && it !in 'a'..'z' }
    return (accented && tokens.any { it in vietWords }) ||
        (tokens.size > 1 && tokens.all { it in vietWords })
}

internal fun preferVietnamese(current: String?, seeds: List<String>): Boolean {
    if (!current.isNullOrBlank()) return isVietnameseTitle(current)
    return seeds.isNotEmpty() && seeds.count(::isVietnameseTitle) * 2 > seeds.size
}

internal fun readVietChart(body: String): List<ChartSong> {
    val feed = Json.parseToJsonElement(body).jsonObject.getValue("feed").jsonObject
    require(feed["country"]?.jsonPrimitive?.content?.lowercase() == "vn")
    fun JsonObject.field(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull.orEmpty().trim()
    val unique = mutableSetOf<String>()
    val result = mutableListOf<ChartSong>()
    val seen = mutableSetOf<Pair<String,String>>()
    val foreignGenres = setOf("k-pop", "j-pop", "mandopop", "cantopop", "thai pop", "bollywood")
    for ((index, element) in feed.getValue("results").jsonArray.take(100).withIndex()) {
        val entry = element as? JsonObject ?: continue
        val title = shortTitle(entry.field("name"))
        val artist = entry.field("artistName")
        val id = entry.field("id")
        val genres = (entry["genres"] as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()
        if (entry.field("kind") != "songs" || !isVietnameseTitle(title) ||
            genres.any { it.field("name").lowercase() in foreignGenres } ||
            artist.isBlank() || id.isBlank() || !unique.add(id) ||
            !seen.add(foldTitle(title) to foldTitle(artist))) continue
        val art = entry.field("artworkUrl100").takeIf {
            it.startsWith("https://") && it.substringAfter("https://").substringBefore('/').endsWith(".mzstatic.com")
        }?.replace("/100x100bb.", "/600x600bb.")
        val genre = genres.map { it.field("genreId") }.firstOrNull { it != "34" }.orEmpty()
        result += ChartSong(id, title, artist, art, entry.field("releaseDate"), genre, result.size + 1,
            sourceRank = index + 1, sourceUri = entry.field("url").takeIf { it.startsWith("https://music.apple.com/") })
    }
    return result
}

internal fun List<ChartSong>.shelf(filter: VietShelf) = when (filter) {
    VietShelf.Popular -> filterNot { it.id.startsWith("zing-") }
    VietShelf.Zing -> filter { it.id.startsWith("zing-") }
    VietShelf.Recent -> filter { it.date.isNotBlank() }.sortedByDescending { it.date }
    VietShelf.Pop -> filter { it.genre == "14" }
    VietShelf.Rap -> filter { it.genre == "18" }
    VietShelf.Soul -> filter { it.genre == "15" }
}

/** Only chart metadata is requested here. The selected Spotube plugin resolves playback. */
internal class VietChartRepository(private val client: HttpClientFactory) {
    private val zingLock = Mutex()
    private var lastZing: TimeSource.Monotonic.ValueTimeMark? = null
    private var zingSongs: List<ChartSong> = emptyList()

    suspend fun readZing(force: Boolean): List<ChartSong> = zingLock.withLock {
        if (!force && zingSongs.isNotEmpty() && (lastZing?.elapsedNow() ?: 1.hours) < 10.minutes)
            return@withLock zingSongs
        val result = try {
            withContext(Dispatchers.IO) { liveZing() }
        } catch (e: Exception) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            return@withLock zingSongs.ifEmpty { withContext(Dispatchers.IO) { bundledZingSongs() } }
        }
        zingSongs = result
        lastZing = TimeSource.Monotonic.markNow()
        result
    }

    private suspend fun liveZing(): List<ChartSong> =
        withTimeout(6500L) {
            val response = client.default.get(ZING_CHART) {
                header("Accept", "text/html")
                header("Cache-Control", "no-cache")
            }
            check(response.status.isSuccess())
            readZingChart(decodeZingPage(response.bodyAsBytes())).also { check(it.isNotEmpty()) }
        }

    private val lock = Mutex()
    private var fetched: TimeSource.Monotonic.ValueTimeMark? = null
    private var songs: List<ChartSong> = emptyList()

    suspend fun read(force: Boolean = false): List<ChartSong> = lock.withLock {
        if (!force && songs.isNotEmpty() && (fetched?.elapsedNow() ?: 1.hours) < 10.minutes) {
            return@withLock songs
        }
        val result = withContext(Dispatchers.IO) {
            withTimeout(15_000) {
                val response = client.default.get("https://rss.marketingtools.apple.com/api/v2/vn/music/most-played/100/songs.json") {
                    header("Cache-Control", "no-cache")
                }
                check(response.status.isSuccess())
                readVietChart(response.bodyAsText())
            }
        }
        check(result.isNotEmpty() || songs.isEmpty())
        songs = result
        fetched = TimeSource.Monotonic.markNow()
        result
    }
}
