// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.plugin

import kotlinx.coroutines.*
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.plugin_interfaces.plugin_apis.metadata.search.MetadataSearchResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.search.MetadataSupportedSearchType
import org.spotube.spotube.core.zipline.PluginServiceScope

internal fun PluginManagerStates.Data.otherCatalog(activeId: String, uri: String?): PluginEntry? {
    val yt = ZhinCatalog.YouTubeMusic.installedIn(this) ?: return null
    val sp = ZhinCatalog.Spotify.installedIn(this) ?: return null
    if (activeId != yt.id && activeId != sp.id) return null
    return when {
        uri?.startsWith("https://open.spotify.com/") == true || uri?.startsWith("spotify:") == true -> yt
        uri?.startsWith("https://music.youtube.com/") == true || uri?.startsWith("https://www.youtube.com/") == true -> sp
        activeId == yt.id -> sp
        else -> yt
    }
}

private val official = Regex("""[\[(]\s*(?:official\s+)?(?:music video|mv|video|audio|visualizer|lyric video|lyrics?)\s*[\])]""")
private fun String.normalTitle() = lowercase().replace(official, "").filter { it.isLetterOrDigit() }

internal fun sameRecording(a: MetadataTrack, b: MetadataTrack): Boolean {
    if (a.durationMs > 0 && b.durationMs > 0 && kotlin.math.abs(a.durationMs - b.durationMs) > 8500) return false
    if (!a.isrcCode.isNullOrBlank() && !b.isrcCode.isNullOrBlank()) return a.isrcCode.equals(b.isrcCode, true)
    val title = a.title.normalTitle()
    if (title.isBlank() || title != b.title.normalTitle()) return false
    return a.artists.any { x -> x.name.isNotBlank() && b.artists.any { it.name.trim().equals(x.name.trim(), true) } }
}

internal suspend fun <T> boundedLookup(ms: Long, block: suspend () -> T?): T? =
    try { withTimeoutOrNull(ms) { block() } }
    catch (e: Exception) { currentCoroutineContext().ensureActive(); null }

internal suspend fun PluginServiceScope.findTracks(
    query: String, fallback: String, accept: (MetadataTrack) -> Boolean
): MetadataTrack? {
    val typed = boundedLookup(4000) {
        if (MetadataSupportedSearchType.TRACK in metadataSearchAPI.supportedSearchTypes)
            metadataSearchAPI.searchTracks(query).items else emptyList()
    }
    typed?.firstOrNull { accept(it.data) }?.let { return it.data }
    return metadataSearchAPI.search(fallback).filterIsInstance<MetadataSearchResult.Track>()
        .firstOrNull { accept(it.data) }?.data
}
