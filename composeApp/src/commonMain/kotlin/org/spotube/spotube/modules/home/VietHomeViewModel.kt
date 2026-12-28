// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.home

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
            try {
                all = chart.read(force)
                val shelves = VietShelf.entries.filter { all.shelf(it).isNotEmpty() }
                val chosen = mutable.value.selection.takeIf { it in shelves } ?: VietShelf.Popular
                mutable.update {
                    it.copy(loading = false, selection = chosen, shelves = shelves,
                        songs = all.shelf(chosen), notice = if (all.isEmpty()) ChartNotice.Unavailable else null)
                }
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                mutable.update { it.copy(loading = false, notice = ChartNotice.Offline) }
            }
        }
    }

    fun choose(shelf: VietShelf) {
        if (shelf !in mutable.value.shelves) return
        mutable.update { it.copy(selection = shelf, songs = all.shelf(shelf)) }
    }

    fun dismiss() = mutable.update { it.copy(notice = null) }

    fun pick(song: ChartSong, enqueue: Boolean = false) {
        if (action?.isActive == true && mutable.value.pending == song.id) return
        action?.cancel()
        action = viewModelScope.launch {
            mutable.update { it.copy(pending = song.id, notice = null, acknowledged = null) }
            try {
                if (!enqueue && jam.role.value != JamRole.Guest &&
                    currentSong(listOf(song), queue.currentQueueEntryFlow.value) == song.id) {
                    if (audio.playerStateFlow.value.active()) audio.pause() else audio.play()
                    return@launch
                }
                val (service, track) = withTimeout(18_000) {
                    val service = plugins.selectedMetadataPlugin.filterNotNull().first()
                    val found = resolve(service, song)
                    check(plugins.selectedMetadataPlugin.value === service)
                    service to found
                }
                currentCoroutineContext().ensureActive()
                if (track == null) {
                    mutable.update { it.copy(notice = ChartNotice.NoMatch) }
                    return@launch
                }
                if (blocked.blacklistedTracks.first().any { it.id == track.id } ||
                    blocked.blacklistedArtists.first().any { artist -> track.artists.any { it.id == artist.id } }) {
                    mutable.update { it.copy(notice = ChartNotice.Blocked) }
                    return@launch
                }
                when {
                    jam.role.value == JamRole.Guest -> remote.addTrackToJam(track)
                    enqueue -> remote.requestTrackAddToQueue(track)
                    else -> queue.loadLazy(
                        listOf(QueueEntry.StreamingTrack(track, url = "")), autoPlay = true,
                        pager = chartContinuation(mutable.value.songs, song, track, service, plugins, blocked, jam)
                    )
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

private suspend fun resolve(provider: PluginService, song: ChartSong): MetadataTrack? {
    suspend fun <T> optional(block: suspend () -> T): T? = try {
        block()
    } catch (e: Exception) {
        currentCoroutineContext().ensureActive()
        null
    }
    fun List<MetadataSearchResult.Track>.match() =
        firstOrNull { row -> song.matches(row.data.title, row.data.artists.map { it.name }) }?.data
    val typed = optional {
        provider.use {
            if (MetadataSupportedSearchType.TRACK in metadataSearchAPI.supportedSearchTypes)
                metadataSearchAPI.searchTracks(song.query).items else emptyList()
        }
    }
    typed?.match()?.let { return it }
    val fallback = optional {
        provider.use {
            metadataSearchAPI.search(song.title + " " + song.artist.substringBefore(" & ").substringBefore(","))
                .filterIsInstance<MetadataSearchResult.Track>()
        }
    }
    if (typed == null && fallback == null) error("Catalog unavailable")
    return fallback?.match()
}


/** Owned by the queue. No reference to the Home view model survives navigation. */
private fun chartContinuation(
    songs: List<ChartSong>, selected: ChartSong, current: MetadataTrack, service: PluginService,
    plugins: PluginManager, blocked: BlacklistRepository, jam: JamRoomService
): LazyQueuePager = VietChartPager(songs, selected.id, current.id,
    eligible = { plugins.selectedMetadataPlugin.value === service && jam.role.value != JamRole.Guest }
) { candidate ->
    val match = withTimeoutOrNull(12_000) { resolve(service, candidate) }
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
