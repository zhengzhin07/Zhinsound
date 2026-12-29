// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.plugin

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsResponse
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.zipline.PluginService
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.core.zipline.plugin_apis.lrclib.RealLRCLibLyricsAPI
import org.spotube.spotube.core.zipline.plugin_apis.lrclib.lyricsOvh

/** Check only for the provider's setup markers. Startup also writes unrelated preferences. */
internal fun PluginEntry.hasRequiredSetup(role: PluginAbility, hasKey: (String) -> Boolean): Boolean =
    when {
        ZhinCatalog.Piped.matches(this) -> hasKey("piped.instance") ||
            (role == PluginAbility.AUDIO && hasKey("piped.playback.instance"))
        ZhinCatalog.Jellyfin.matches(this) -> hasKey("session")
        else -> true
    }

internal suspend fun PluginManager.hasProviderSetup(
    entry: PluginEntry, role: PluginAbility = PluginAbility.AUDIO
): Boolean {
    if (!ZhinCatalog.Piped.matches(entry) && !ZhinCatalog.Jellyfin.matches(entry)) return true
    val preferences = database.pluginsDataStore.data.first()
    return entry.hasRequiredSetup(role) { stringPreferencesKey("${entry.id}:$it") in preferences }
}

internal fun PluginManagerStates.Data.catalogBackups(activeId: String, uri: String?): List<PluginEntry> {
    val active = plugins.firstOrNull { it.id == activeId } ?: return emptyList()
    if (!active.zhinBundled || PluginAbility.METADATA !in active.abilities) return emptyList()
    return listOfNotNull(
        otherCatalog(activeId, uri),
        ZhinCatalog.SoundCloud.installedIn(this),
        ZhinCatalog.JioSaavn.installedIn(this),
        ZhinCatalog.QQMusic.installedIn(this),
        ZhinCatalog.CNMetadata.installedIn(this),
        ZhinCatalog.Piped.installedIn(this),
        ZhinCatalog.Jellyfin.installedIn(this)
    ).filter { PluginAbility.METADATA in it.abilities && it.id != activeId }.distinctBy { it.id }
}

internal fun PluginManagerStates.Data.lyricProviders(selected: String): List<PluginEntry> {
    val first = selectedPlugins[PluginAbility.LYRICS] ?: return emptyList()
    if (!first.zhinBundled || first.id != selected) return emptyList()
    return listOfNotNull(
        first, ZhinCatalog.SpicyLyrics.installedIn(this),
        plugins.firstOrNull { it == LRCLIB_BUILT_IN_PLUGIN }, ZhinCatalog.Jellyfin.installedIn(this)
    ).filter { PluginAbility.LYRICS in it.abilities }.distinctBy { it.id }
}

/** Each response, including its timings and attribution, stays intact. */
internal suspend fun PluginManager.loadTrackLyrics(
    selected: PluginService?,
    track: MetadataTrack,
    clients: HttpClientFactory,
    libraryFirst: Boolean,
    current: () -> Boolean
): LyricsResponse? {
    if (!current()) return null
    if (!zhinIOS) return selected?.use { lyricsAPI.getLyrics(track) }
    val providers = selected?.let { (state.value as? PluginManagerStates.Data)?.lyricProviders(it.pluginId) }
    val response = when {
        selected == null -> RealLRCLibLyricsAPI().getLyrics(track)
        providers.isNullOrEmpty() -> return selected.use { lyricsAPI.getLyrics(track) }
        else -> {
            val order = if (libraryFirst) providers.sortedBy { it != LRCLIB_BUILT_IN_PLUGIN } else providers
            firstAvailableLyrics(order, current) { entry ->
                if (!hasProviderSetup(entry, PluginAbility.LYRICS)) null
                else withPluginService(entry) { lyricsAPI.getLyrics(track) }
            }
        }
    }
    if (!current()) return null
    return response ?: lyricsOvh(clients, track)?.takeIf { current() }
}

internal suspend fun firstAvailableLyrics(
    providers: List<PluginEntry>,
    current: () -> Boolean,
    lookup: suspend (PluginEntry) -> LyricsResponse?
): LyricsResponse? {
    var plain: LyricsResponse? = null
    for (entry in providers) {
        if (!current()) return null
        val response = boundedLookup(4500) { lookup(entry) } ?: continue
        if (!current()) return null
        if (response.syncedLyrics?.any { it.time >= 0 && (it.text.isNotBlank() || !it.syllables.isNullOrEmpty()) } == true)
            return response
        if (plain == null && !response.plainLyrics.isNullOrBlank()) plain = response
    }
    return plain?.takeIf { current() }
}
