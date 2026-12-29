/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.core.zipline.plugin_apis.lrclib

import org.koin.core.component.inject
import org.koin.core.component.KoinComponent
import org.spotube.spotube.core.network.HttpJson
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.modules.plugin.boundedLookup
import org.spotube.spotube.modules.home.foldTitle
import org.spotube.plugin_interfaces.plugin_apis.lyrics.*
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlin.math.abs

@Serializable
data class LRCLibResponse(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val albumName: String? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean = false
)

private val presentation = Regex("""(?i)\s*[\[(]\s*(?:(?:official\s+)?(?:mv|music video|video|audio|visualizer|lyrics?|lyric video)|(?:feat\.?|ft\.?)\s+[^)\]]+)\s*[\])]""")
private fun String.cleanTitle() = replace(presentation, "").trim()
private fun String.mainArtist() = removeSuffix(" - Topic").trim()
private fun LRCLibResponse.distance(ms: Long) =
    if (ms > 0 && duration != null && duration > 0) abs(duration * 1000 - ms) else Double.MAX_VALUE

/** Reject look-alike titles and alternate versions. A duration mismatch can still give readable text. */
internal fun selectRecording(track: MetadataTrack, rows: List<LRCLibResponse>): LyricsResponse? {
    val title = foldTitle(track.title.cleanTitle())
    val artist = track.artists.firstOrNull()?.name?.mainArtist()?.let(::foldTitle) ?: return null
    if (title.isBlank() || artist.isBlank()) return null
    var plain: LyricsResponse? = null
    for (row in rows.filter {
        !it.instrumental && foldTitle(it.trackName.cleanTitle()) == title &&
            (foldTitle(it.artistName.mainArtist()) == artist ||
                it.artistName.split(", ", " & ", " feat. ", "; ").any { a -> foldTitle(a.mainArtist()) == artist })
    }.sortedWith(compareBy<LRCLibResponse> { it.distance(track.durationMs) }
        .thenByDescending { !it.albumName.isNullOrBlank() && it.albumName == track.album?.title })) {
        val parsed = row.syncedLyrics?.let { runCatching { LrcParser.parse(it) }.getOrNull() }
            ?.filter { it.time >= 0 }?.takeIf { lines -> lines.any { it.text.isNotBlank() } }
        val text = row.plainLyrics?.takeIf { it.isNotBlank() } ?: parsed?.joinToString("\n") { it.text }
        val distance = row.distance(track.durationMs)
        val timed = parsed?.takeIf { lines ->
            (distance == Double.MAX_VALUE || distance <= 2500) &&
                (track.durationMs <= 0 || lines.none { it.text.isNotBlank() && it.time > track.durationMs + 1500 })
        }
        val response = LyricsResponse(timed, text, attribution = LyricsAttribution("LRCLIB", "https://lrclib.net/"))
        if (!timed.isNullOrEmpty()) return response
        if (plain == null && !text.isNullOrBlank()) plain = response
    }
    return plain
}

class RealLRCLibLyricsAPI : LyricsAPI, KoinComponent {
    private val httpClientFactory: HttpClientFactory by inject()

    override suspend fun getLyrics(track: MetadataTrack): LyricsResponse? {
        val artist = track.artists.firstOrNull()?.name?.mainArtist()?.takeIf { it.isNotBlank() } ?: return null
        val title = track.title.cleanTitle().takeIf { it.isNotBlank() } ?: return null
        suspend fun get(path: String): String? {
            val response = httpClientFactory.default.get("https://lrclib.net/api/$path") {
                header(HttpHeaders.UserAgent, "Zhinsound/1.0.1 (https://github.com/zhengzhin07/Zhinsound)")
                accept(ContentType.Application.Json)
                parameter("track_name", title)
                parameter("artist_name", artist)
                if (path == "get") {
                    track.album?.title?.let { parameter("album_name", it) }
                    if (track.durationMs > 0) parameter("duration", (track.durationMs + 500) / 1000)
                }
            }
            return if (response.status.isSuccess()) response.bodyAsText() else null
        }
        val direct = boundedLookup(1700L) {
            get("get")?.let { HttpJson.decodeFromString<LRCLibResponse>(it) }
        }
        val first = direct?.let { selectRecording(track, listOf(it)) }
        if (first?.syncedLyrics != null) return first
        return boundedLookup(2400L) {
            get("search")?.let { selectRecording(track, HttpJson.decodeFromString<List<LRCLibResponse>>(it)) }
        } ?: first
    }
}

@Serializable
private data class OvhResponse(val lyrics: String? = null)

/** Text only. Never invent word or line timings from a plain-text provider. */
internal suspend fun lyricsOvh(clients: HttpClientFactory, track: MetadataTrack): LyricsResponse? =
    boundedLookup(3000L) {
        val artist = track.artists.firstOrNull()?.name?.mainArtist() ?: return@boundedLookup null
        val title = track.title.cleanTitle()
        if (listOf(artist, title).any { it.isBlank() || it == "." || it == ".." }) return@boundedLookup null
        val result = clients.default.get("https://api.lyrics.ovh/v1/") {
            url { appendPathSegments(artist, title, encodeSlash = true) }
            accept(ContentType.Application.Json)
        }
        if (!result.status.isSuccess()) return@boundedLookup null
        val plain = HttpJson.decodeFromString<OvhResponse>(result.bodyAsText()).lyrics?.trim()
            ?.takeIf { it.isNotEmpty() } ?: return@boundedLookup null
        LyricsResponse(null, plain, attribution = LyricsAttribution("Lyrics.ovh", "https://lyrics.ovh/"))
    }
