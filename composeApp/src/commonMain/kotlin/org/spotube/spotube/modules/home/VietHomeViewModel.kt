// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.home

import org.spotube.spotube.modules.plugin.*
import org.spotube.spotube.core.zipline.PluginServiceScope
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.spotube.plugin_interfaces.plugin_apis.metadata.search.MetadataSearchResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.search.MetadataSupportedSearchType
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.jam.JamRole
import org.spotube.spotube.core.jam.JamRoomService
import org.spotube.spotube.core.remote.RemotePlaybackController
import org.spotube.spotube.core.playback.LazyQueuePager
import org.spotube.spotube.core.zipline.PluginService
import org.spotube.spotube.modules.blacklist.BlacklistRepository
import org.spotube.spotube.modules.plugin.PluginManager

internal enum class ChartNotice { Unavailable, Offline, Blocked, NoMatch, PlaybackError }

internal var reviewTap: kotlin.time.TimeSource.Monotonic.ValueTimeMark? = null
    private set

internal data class VietHomeState(
    val loading: Boolean = true,
    val songs: List<ChartSong> = emptyList(),
    val selection: VietShelf = VietShelf.Popular,
    val shelves: List<VietShelf> = emptyList(),
    val pending: String? = null,
    val notice: ChartNotice? = null,
    val acknowledged: String? = null,
    val playingId: String? = null
) {
    val highlights = songs.take(5)
    val discoveries = songs.drop(highlights.size).take(9).ifEmpty { songs.drop(1) }
}

/** This model belongs exclusively to Home. Discovery and explicit search keep their full catalog. */
internal class VietHomeViewModel(
    private val chart: VietChartRepository,
    private val plugins: PluginManager,
    private val queue: AudioPlayerQueue,
    private val audio: AudioPlayerInterface,
    private val remote: RemotePlaybackController,
    private val jam: JamRoomService,
    private val preloader: org.spotube.spotube.core.audioplayer.TrackPreloader,
    private val blocked: BlacklistRepository
) : ViewModel() {
    private val mutable = MutableStateFlow(VietHomeState())
    private fun currentSong(songs: List<ChartSong>, entry: QueueEntry?): String? {
        val track = (entry as? QueueEntry.StreamingTrack)?.track ?: return null
        val artists = track.artists.map { it.name }
        return songs.firstOrNull { it.matches(track.title, artists) }?.id
    }

    private fun PlayerState.active() = this == PlayerState.PLAYING || this == PlayerState.BUFFERING

    val state = combine(mutable, queue.currentQueueEntryFlow, audio.playerStateFlow, jam.role) { home, entry, player, role ->
        if (!player.active() || role == JamRole.Guest) home
        else home.copy(playingId = currentSong(home.songs, entry))
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), mutable.value)
    private var all: List<ChartSong> = emptyList()
    private var load: Job? = null
    private var action: Job? = null

    init {
        refresh(false)
    }

    fun refresh(force: Boolean = true) {
        if (load?.isActive == true) return
        load = viewModelScope.launch {
            mutable.update { it.copy(loading = true, notice = null) }
            // Publish each feed as it arrives. A slow chart never holds up the other one.
            var failed = false
            suspend fun refreshFeed(zing: Boolean) {
                val rows = try {
                    if (zing) chart.readZing(force) else chart.read(force)
                } catch (e: Exception) {
                    currentCoroutineContext().ensureActive()
                    failed = true
                    return
                }
                if (rows.isEmpty()) return
                all = if (zing) all.shelf(VietShelf.Popular) + rows else rows + all.shelf(VietShelf.Zing)
                val shelves = VietShelf.entries.filter { all.shelf(it).isNotEmpty() }
                mutable.update { state ->
                    val chosen = state.selection.takeIf { it in shelves } ?: shelves.first()
                    state.copy(loading = false, selection = chosen, shelves = shelves,
                        songs = all.shelf(chosen))
                }
            }
            coroutineScope {
                launch { refreshFeed(false) }
                if (zhinIOS) launch { refreshFeed(true) }
            }
            if (all.isEmpty()) mutable.update {
                it.copy(loading = false, notice = if (failed) ChartNotice.Offline else ChartNotice.Unavailable)
            } else mutable.update { it.copy(loading = false) }
        }
    }

    fun choose(shelf: VietShelf) {
        if (shelf !in mutable.value.shelves) return
        mutable.update { it.copy(selection = shelf, songs = all.shelf(shelf)) }
    }

    fun dismiss() = mutable.update { it.copy(notice = null) }

    fun pick(song: ChartSong, enqueue: Boolean = false, lookupCatalog: Boolean = true, onResume: () -> Unit = {}) {
        if (action?.isActive == true && mutable.value.pending == song.id) return
        if (!lookupCatalog) reviewTap = kotlin.time.TimeSource.Monotonic.markNow()
        action?.cancel()
        action = viewModelScope.launch {
            mutable.update { it.copy(pending = song.id, notice = null, acknowledged = null) }
            try {
                if (!enqueue && jam.role.value != JamRole.Guest &&
                    currentSong(listOf(song), queue.currentQueueEntryFlow.value) == song.id) {
                    if (audio.playerStateFlow.value.active()) audio.pause() else {
                        audio.play()
                        onResume()
                    }
                    return@launch
                }
                val service = plugins.selectedMetadataPlugin.value
                val localPlayback = jam.role.value != JamRole.Guest && !enqueue
                val track = if (zhinIOS && localPlayback) {
                    val queued = queue.queueFlow.value.filterIsInstance<QueueEntry.StreamingTrack>()
                        .firstOrNull { currentSong(listOf(song), it) == song.id }
                    // Use the same identity as visible pre-resolution; the catalog fallback still
                    // runs on a miss. Never wait for a second metadata search before starting VLC.
                    queued?.track ?: song.asChartTrack()
                } else {
                    withTimeout(18_000) {
                        resolve(plugins, service ?: plugins.selectedMetadataPlugin.filterNotNull().first(), song)
                    }
                }
                currentCoroutineContext().ensureActive()
                if (service != null) check(plugins.selectedMetadataPlugin.value === service)
                if (track == null) {
                    mutable.update { it.copy(notice = ChartNotice.NoMatch) }
                    return@launch
                }
                val chartTrack = track.id.startsWith("vn-chart:")
                if (blocked.blacklistedTracks.first().any {
                        it.id == track.id || (chartTrack && song.matches(it.title, it.artists.map { a -> a.name }))
                    } || blocked.blacklistedArtists.first().any { artist ->
                        track.artists.any {
                            it.id == artist.id || (chartTrack && foldTitle(it.name) == foldTitle(artist.name))
                        }
                    }) {
                    mutable.update { it.copy(notice = ChartNotice.Blocked) }
                    return@launch
                }
                when {
                    jam.role.value == JamRole.Guest -> remote.addTrackToJam(track)
                    enqueue -> remote.requestTrackAddToQueue(track)
                    else -> {
                        if (zhinIOS && lookupCatalog) preloader.warmTrack(track)
                        val next = if (service == null || !lookupCatalog) null
                            else chartContinuation(mutable.value.songs, song, track, service, plugins, blocked, jam)
                        queue.loadLazy(listOf(QueueEntry.StreamingTrack(track, url = "")), autoPlay = true, pager = next)
                        check((queue.getCurrentQueueEntry() as? QueueEntry.StreamingTrack)?.track?.id == track.id)
                    }
                }
                if (enqueue) mutable.update { it.copy(acknowledged = song.id) }
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                mutable.update { it.copy(notice = ChartNotice.PlaybackError) }
            } finally {
                mutable.update { if (it.pending == song.id) it.copy(pending = null) else it }
            }
            delay(2200)
            mutable.update { it.copy(acknowledged = null) }
        }
    }
}

private suspend fun resolve(plugins: PluginManager, provider: PluginService, song: ChartSong): MetadataTrack? {
    suspend fun PluginServiceScope.lookup() = findTracks(song.query,
        song.title + " " + song.artist.substringBefore(" & ").substringBefore(",")) {
        song.matches(it.title, it.artists.map { artist -> artist.name })
    }
    boundedLookup(6500) { provider.use { lookup() } }?.let { return it }
    if (!zhinIOS || plugins.selectedMetadataPlugin.value !== provider) return null
    val data = plugins.state.value as? PluginManagerStates.Data ?: return null
    val other = data.otherCatalog(provider.pluginId, null) ?: return null
    return boundedLookup(6500) { plugins.withPluginService(other) { lookup() } }
}


/** Owned by the queue. No reference to the Home view model survives navigation. */
private fun chartContinuation(
    songs: List<ChartSong>, selected: ChartSong, current: MetadataTrack, service: PluginService,
    plugins: PluginManager, blocked: BlacklistRepository, jam: JamRoomService
): LazyQueuePager = VietChartPager(songs, selected.id, current.id,
    eligible = { plugins.selectedMetadataPlugin.value === service && jam.role.value != JamRole.Guest }
) { candidate ->
    val match = if (zhinIOS) candidate.forPlayback { resolve(plugins, service, candidate) }
        else withTimeoutOrNull(12_000) { resolve(plugins, service, candidate) }
    match?.takeUnless { track ->
        blocked.blacklistedTracks.first().any { it.id == track.id } ||
            blocked.blacklistedArtists.first().any { artist -> track.artists.any { it.id == artist.id } }
    }
}

internal class VietChartPager(
    songs: List<ChartSong>, selectedId: String, currentTrackId: String,
    private val eligible: () -> Boolean,
    private val lookup: suspend (ChartSong) -> MetadataTrack?
) : LazyQueuePager {
    private val candidates = songs.indexOfFirst { it.id == selectedId }.let { index ->
        if (index < 0) emptyList() else songs.drop(index + 1) + songs.take(index)
    }
    private val seen = mutableSetOf(currentTrackId)
    private var cursor = 0
    override val lookaheadThreshold = 1
    override val totalCount: Int? = null
    override val hasMore: Boolean get() = cursor < candidates.size && eligible()

    // Deliver each match immediately. Only the next two tracks are resolved speculatively.
    override suspend fun nextBatch(minItems: Int): List<QueueEntry> {
        while (hasMore) {
            currentCoroutineContext().ensureActive()
            val match = lookup(candidates[cursor])
            cursor++
            if (!eligible()) break
            if (match != null && seen.add(match.id)) {
                return listOf(QueueEntry.StreamingTrack(match, url = ""))
            }
        }
        return emptyList()
    }
}
