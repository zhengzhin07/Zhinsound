// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.plugin

import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsResponse
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.zipline.PluginService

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
    selected: PluginService,
    track: MetadataTrack,
    current: () -> Boolean
): LyricsResponse? {
    val providers = if (zhinIOS) (state.value as? PluginManagerStates.Data)?.lyricProviders(selected.pluginId)
        else null
    if (providers.isNullOrEmpty()) return selected.use { lyricsAPI.getLyrics(track) }
    return firstAvailableLyrics(providers, { current() && selectedLyricsPlugin.value === selected }) { entry ->
        if (!hasProviderSetup(entry, PluginAbility.LYRICS)) null
        else withPluginService(entry) { lyricsAPI.getLyrics(track) }
    }
}

internal suspend fun firstAvailableLyrics(
    providers: List<PluginEntry>,
    current: () -> Boolean,
    lookup: suspend (PluginEntry) -> LyricsResponse?
): LyricsResponse? {
    for (entry in providers) {
        if (!current()) return null
        val response = boundedLookup(4500) { lookup(entry) } ?: continue
        if (!current()) return null
        if (!response.syncedLyrics.isNullOrEmpty() || !response.plainLyrics.isNullOrBlank()) return response
    }
    return null
}
