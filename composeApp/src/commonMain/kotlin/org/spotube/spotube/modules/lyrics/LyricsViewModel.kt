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

package org.spotube.spotube.modules.lyrics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsAttribution
import org.spotube.plugin_interfaces.plugin_apis.lyrics.hasWordTiming
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.modules.plugin.PluginManager
import org.spotube.spotube.modules.plugin.loadTrackLyrics
import org.spotube.spotube.modules.settings.LYRICS_OFFSET_RANGE
import org.spotube.spotube.modules.settings.LYRICS_SIZE_RANGE
import org.spotube.spotube.modules.settings.LyricsSettings
import org.spotube.spotube.modules.settings.UserSettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.modules.plugin.zhinIOS
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/**
 * Where playback was at [mark]; the lyrics view extrapolates from it every frame, since the
 * players only report the position a few times a second.
 *
 * @property positionMs lyrics time at [mark] (playback position minus the user's offset).
 */
data class LyricsClockAnchor(
    val positionMs: Long = 0L,
    val mark: TimeSource.Monotonic.ValueTimeMark = TimeSource.Monotonic.markNow(),
    val playing: Boolean = false,
    val speed: Float = 1f,
) {
    /** Lyrics time now. */
    fun nowMs(): Long =
        if (!playing) positionMs
        else positionMs + (mark.elapsedNow().inWholeMilliseconds * speed).toLong()
}

data class LyricsUiState(
    /** Render model of the lyrics view (word-synced, line-synced, and/or plain lines). */
    val lines: List<LyricsViewLine> = emptyList(),
    val isSynced: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val recordingId: String? = null,
    val trackTitle: String = "",
    val trackArtists: String = "",
    val coverUrl: String = "",
    /** Line of [lines] the lyrics view follows (-1 for plain lyrics). */
    val focusIndex: Int = -1,
    /** Lines of [lines] being sung right now (overlapping lines are all live). */
    val activeIndices: Set<Int> = emptySet(),
    val hasWordTiming: Boolean = false,
    val songwriters: List<String> = emptyList(),
    val attribution: LyricsAttribution? = null,
    val settings: LyricsSettings = LyricsSettings(),
)

private data class LoadedLyrics(
    val lines: List<LyricsViewLine> = emptyList(),
    val isSynced: Boolean = false,
    val hasWordTiming: Boolean = false,
    val songwriters: List<String> = emptyList(),
    val attribution: LyricsAttribution? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

private data class TrackHeader(val title: String = "", val artists: String = "", val coverUrl: String = "", val id: String? = null)

class LyricsViewModel(
    private val pluginManager: PluginManager,
    private val audioPlayer: AudioPlayerInterface,
    private val audioPlayerQueue: AudioPlayerQueue,
    private val clients: HttpClientFactory,
    private val settingsStore: UserSettingsStore) : ViewModel() {

    private val loaded = MutableStateFlow(LoadedLyrics())
    private val header = MutableStateFlow(TrackHeader())

    private val lyricsSettings = settingsStore.userSettings
        .map { it.lyrics }
        .distinctUntilChanged()

    /** Lyrics time from the player's last report, offset by the user's setting. */
    private val lyricsPosition = combine(audioPlayer.positionFlow, lyricsSettings, header) { position, settings, head ->
        position.inWholeMilliseconds - settings.timingOffset(head.id)
    }

    /** Clock anchor for frame-accurate highlighting; changes on each position report. */
    val clock: StateFlow<LyricsClockAnchor> = combine(
        lyricsPosition,
        audioPlayer.playerStateFlow,
        audioPlayer.playbackSpeedFlow
    ) { position, state, speed ->
        LyricsClockAnchor(
            positionMs = position,
            mark = TimeSource.Monotonic.markNow(),
            playing = state == PlayerState.PLAYING,
            speed = speed.takeIf { it > 0f } ?: 1f
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricsClockAnchor())

    private data class LyricsCursor(val focus: Int = -1, val active: Set<Int> = emptySet())

    // Only re-emits when the focused or active lines change, not on every position tick.
    private val cursor = combine(
        loaded.map { it.lines }.distinctUntilChanged(),
        lyricsPosition
    ) { lines, position -> LyricsCursor(lyricsFocusIndex(lines, position), lyricsActiveIndices(lines, position)) }
        .distinctUntilChanged()

    val uiState: StateFlow<LyricsUiState> = combine(
        loaded,
        header,
        lyricsSettings,
        cursor
    ) { lyrics, head, settings, cursor ->
        LyricsUiState(
            lines = lyrics.lines,
            isSynced = lyrics.isSynced,
            isLoading = lyrics.isLoading,
            error = lyrics.error,
            recordingId = head.id,
            trackTitle = head.title,
            trackArtists = head.artists,
            coverUrl = head.coverUrl,
            focusIndex = cursor.focus,
            activeIndices = cursor.active,
            hasWordTiming = lyrics.hasWordTiming,
            songwriters = lyrics.songwriters,
            attribution = lyrics.attribution,
            settings = settings
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LyricsUiState())

    private var currentTrackId: String? = null
    private var libraryFirst = false
    private var lookupDuration = 0L

    fun tryOtherSource() {
        libraryFirst = !libraryFirst
        loadLyrics(forceReload = true)
    }

    fun setRecordingOffset(id: String, ms: Int) {
        if (id == header.value.id) updateLyricsSettings { withRecordingOffset(id, ms) }
    }
    private var lyricRequest: Job? = null

    /** Applies a change to the lyrics preferences (the toggles of the options sheet). */
    fun updateLyricsOptions(transform: LyricsSettings.() -> LyricsSettings) = updateLyricsSettings(transform)

    fun setSizePercent(percent: Int) = updateLyricsSettings {
        copy(sizePercent = percent.coerceIn(LYRICS_SIZE_RANGE))
    }

    fun setBlurInactiveLines(enabled: Boolean) = updateLyricsSettings { copy(blurInactiveLines = enabled) }

    fun setShowRomanization(enabled: Boolean) = updateLyricsSettings { copy(showRomanization = enabled) }

    fun setOffsetMs(offset: Int) = updateLyricsSettings {
        copy(offsetMs = offset.coerceIn(LYRICS_OFFSET_RANGE))
    }

    private fun updateLyricsSettings(transform: LyricsSettings.() -> LyricsSettings) {
        viewModelScope.launch {
            val current = settingsStore.userSettings.value
            val next = current.lyrics.transform()
            if (next != current.lyrics) settingsStore.updateSettings(current.copy(lyrics = next))
        }
    }

    fun loadLyrics(forceReload: Boolean = false) {
        val entry = audioPlayerQueue.currentQueueEntryFlow.value as? QueueEntry.StreamingTrack ?: return
        val duration = audioPlayer.durationFlow.value.inWholeMilliseconds
        val track = if (zhinIOS && duration > 0 && currentTrackId == entry.track.id)
            entry.track.copy(durationMs = duration) else entry.track
        if (!forceReload && currentTrackId == track.id &&
            (loaded.value.isLoading || loaded.value.lines.isNotEmpty())) return
        lyricRequest?.cancel()
        if (currentTrackId != track.id) libraryFirst = false
        currentTrackId = track.id
        lookupDuration = track.durationMs
        loaded.value = LoadedLyrics(isLoading = true)
        lyricRequest = viewModelScope.launch {
            val plugin = pluginManager.selectedLyricsPlugin.value
            fun current() = pluginManager.selectedLyricsPlugin.value === plugin &&
                (audioPlayerQueue.currentQueueEntryFlow.value as? QueueEntry.StreamingTrack)?.track?.id == track.id
            try {
                val lyrics = pluginManager.loadTrackLyrics(plugin, track, clients, libraryFirst, ::current)
                ensureActive()
                if (!current()) return@launch
                val synced = lyrics?.syncedLyrics?.sortedBy { it.time }
                val lines = buildLyricsLines(
                    synced = synced,
                    plain = lyrics?.plainLyrics,
                    trackDurationMs = track.durationMs
                )
                loaded.value = LoadedLyrics(
                    lines = lines,
                    isSynced = lines.any { it is LyricsViewLine.Timed },
                    hasWordTiming = lyrics?.hasWordTiming == true,
                    songwriters = lyrics?.songwriters.orEmpty(),
                    attribution = lyrics?.attribution,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                if (current()) loaded.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    init {
        viewModelScope.launch {
            audioPlayerQueue.currentQueueEntryFlow.collect { entry ->
                val trackId = when (entry) {
                    is QueueEntry.StreamingTrack -> entry.track.id
                    else -> null
                }
                if (entry is QueueEntry.StreamingTrack) {
                    val track = entry.track
                    header.value = TrackHeader(
                        id = track.id,
                        title = track.title,
                        artists = track.artists.joinToString(", ") { artist -> artist.name },
                        coverUrl = (track.thumbnails.orEmpty() + track.album?.thumbnails.orEmpty())
                            .filter { it.url.isNotBlank() }.maxByOrNull { it.width.toLong() * it.height }?.url.orEmpty()
                    )
                } else {
                    lyricRequest?.cancel()
                    currentTrackId = null
                    loaded.value = LoadedLyrics()
                    header.value = if (entry is QueueEntry.LocalTrack)
                        TrackHeader(entry.name, entry.artists.joinToString(", ")) else TrackHeader()
                }
                if (trackId != null && trackId != currentTrackId) {
                    loadLyrics()
                }
            }
        }
        // Chart entries may have no duration until VLC opens the actual recording.
        if (zhinIOS) viewModelScope.launch {
            combine(header, audioPlayer.durationFlow) { h, duration -> h.id to duration.inWholeMilliseconds }
                .collectLatest { (id, ms) ->
                    if (id == null || ms <= 0) return@collectLatest
                    delay(550)
                    if (id == currentTrackId && kotlin.math.abs(lookupDuration - ms) > 2000L)
                        loadLyrics(forceReload = true)
                }
        }
        // Switching the lyrics source reloads the current track's lyrics.
        viewModelScope.launch {
            var first = true
            pluginManager.selectedLyricsPlugin.collect {
                if (first) first = false else if (currentTrackId != null) loadLyrics(forceReload = true)
            }
        }
    }

    /** Seeks to lyrics time [timeMs] (the user's offset is added back). */
    fun seekToMs(timeMs: Long) {
        viewModelScope.launch {
            val offset = settingsStore.userSettings.value.lyrics.timingOffset(header.value.id)
            audioPlayer.seekTo((timeMs + offset).coerceAtLeast(0).milliseconds)
        }
    }
}
