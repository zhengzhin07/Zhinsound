// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.ui.component

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.koin.compose.koinInject
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.jam.JamRoomService
import org.spotube.spotube.core.server.CacheManager
import org.spotube.spotube.core.server.StreamingUrlRepository
import org.spotube.spotube.modules.blacklist.BlacklistRepository
import org.spotube.spotube.modules.home.foldTitle
import org.spotube.spotube.modules.plugin.zhinIOS
import org.spotube.spotube.modules.settings.UserSettingsSource

internal val LocalPrepareVisibleSongs = staticCompositionLocalOf { true }

internal data class VisibleSong(val track: MetadataTrack, val priority: Int)

internal fun tapCandidates(visible: Collection<VisibleSong>): List<MetadataTrack> =
    visible.sortedBy { it.priority }.asSequence().map { it.track }
        .distinctBy { it.id }.take(3).toList()

/** One worker per app, not per row. Fast scrolling starts no new work. */
internal class ZhinTapPreparation(
    private val streams: StreamingUrlRepository,
    private val cache: CacheManager,
    private val settings: UserSettingsSource,
    private val audio: AudioPlayerInterface,
    private val jam: JamRoomService,
    private val blocked: BlacklistRepository
) {
    private val visible = MutableStateFlow<Map<Any, VisibleSong>>(emptyMap())

    fun offer(token: Any, song: VisibleSong) = visible.update { it + (token to song) }
    fun remove(token: Any) = visible.update { it - token }

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            combine(visible, settings.userSettings.map { it.enableMusicCaching }.distinctUntilChanged(),
                jam.role
            ) { rows, enabled, role ->
                if (!enabled || role != null) emptyList() else tapCandidates(rows.values)
            }.distinctUntilChanged().collectLatest { songs ->
                if (songs.isEmpty()) return@collectLatest
                delay(300)
                for (track in songs) {
                    try {
                        // Never cancel the URL a tap is joining just because VLC began buffering.
                        audio.playerStateFlow.first { it != PlayerState.BUFFERING }
                        if (cache.canPlayFromCache(track.id)) continue
                        val chart = track.id.startsWith("vn-chart:")
                        if (blocked.getTracksSnapshot().any {
                            it.id == track.id || (chart && foldTitle(it.title) == foldTitle(track.title))
                        }) continue
                        if (blocked.getArtistsSnapshot().any { artist ->
                            track.artists.any { it.id == artist.id || (chart && foldTitle(it.name) == foldTitle(artist.name)) }
                        }) continue
                        streams.prepareForTap(track)
                    } catch (e: Exception) {
                        currentCoroutineContext().ensureActive()
                        // A preparation miss must leave the ordinary playback path available.
                    }
                }
            }
        }
    }
}

@Composable
internal fun Modifier.prepareSong(track: MetadataTrack?, enabled: Boolean = true, priority: Int = 1): Modifier {
    if (!enabled || !zhinIOS || track == null || track.id.isBlank() || !LocalPrepareVisibleSongs.current) return this
    val preparation = koinInject<ZhinTapPreparation>()
    val token = remember(track.id) { Any() }
    var visible by remember(token) { mutableStateOf(false) }
    if (visible) {
        LifecycleResumeEffect(token, track, priority) {
            preparation.offer(token, VisibleSong(track, priority))
            onPauseOrDispose { preparation.remove(token) }
        }
    }
    return onGloballyPositioned { bounds ->
        val clipped = bounds.boundsInWindow()
        visible = clipped.width > bounds.size.width * .65f && clipped.height > bounds.size.height * .65f
    }
}
