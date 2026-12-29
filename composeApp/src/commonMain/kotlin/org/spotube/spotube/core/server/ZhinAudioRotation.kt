// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.server

import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.spotube.plugin_interfaces.plugin_apis.audio.*
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.modules.home.foldTitle
import org.spotube.spotube.modules.plugin.*
import kotlin.time.TimeSource

/** A manual provider is a user choice. Never run other user-installed code as a backup. */
internal fun PluginManagerStates.Data.zhinAudioOrder(selected: String): List<PluginEntry> {
    val primary = selectedPlugins[PluginAbility.AUDIO] ?: return emptyList()
    if (primary.id != selected || !primary.zhinBundled) return emptyList()
    return listOfNotNull(
        primary,
        ZhinCatalog.SoundCloudAudio.installedIn(this),
        ZhinCatalog.YouTubeAudio.installedIn(this),
        plugins.firstOrNull { it == NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN },
        ZhinCatalog.BilibiliAudio.installedIn(this),
        ZhinCatalog.JioSaavn.installedIn(this),
        ZhinCatalog.Piped.installedIn(this),
        ZhinCatalog.Jellyfin.installedIn(this)
    ).distinctBy { it.id }
}

/**
 * One small state machine per recording and selected provider. A decoder rejection excludes
 * that provider for this pass, whereas a normal URL refresh tries the working provider first.
 * The lock also collapses overlapping HEAD, GET and prefetch lookups using the caller's URL cache.
 */
internal class ZhinAudioRotation {
    private val lock = Mutex()
    private val failed = mutableSetOf<String>()
    private var active: String? = null
    private var activeUrl: String? = null
    private var exhausted = false
    private var updated = TimeSource.Monotonic.markNow()
    private var usedCatalog = false

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    suspend fun <T : Any> resolve(
        providers: List<PluginEntry>,
        rejectCurrent: Boolean,
        stillValid: () -> Boolean,
        rejectedUrl: String? = null,
        overlap: Boolean = false,
        chosen: suspend (PluginEntry, T) -> Unit = { _, _ -> },
        lookup: suspend (PluginEntry) -> T?
    ): T? = lock.withLock {
        if (!stillValid()) return@withLock null
        // A late failure for the previous URL (parallel HEAD/GET) must not reject its replacement.
        if (rejectCurrent && (rejectedUrl == null || activeUrl == rejectedUrl)) {
            active?.let { failed += it }
            active = null
            activeUrl = null
        } else if (exhausted && updated.elapsedNow().inWholeMilliseconds >= 4000 ||
            updated.elapsedNow().inWholeSeconds >= 1200) {
            failed.clear()
            usedCatalog = false
            exhausted = false
            active = null
        }
        if (exhausted) return@withLock null
        val candidates = providers.filterNot { it.id in failed }.sortedBy { if (it.id == active) 0 else 1 }
        val winner = coroutineScope {
            val results = Channel<Pair<PluginEntry, T?>>(Channel.UNLIMITED)
            val running = mutableMapOf<String, Job>()
            var next = 0
            fun start() {
                val entry = candidates[next++]
                running[entry.id] = launch {
                    val result = boundedLookup(5500L) { lookup(entry) }
                    results.send(entry to result)
                }
            }
            try {
                if (candidates.isNotEmpty()) start()
                while (running.isNotEmpty() && stillValid()) {
                    // Fast hits cost a single request. Give a slow provider a head start, then
                    // allow one backup. Never save candidates until the winner is known.
                    val event = if (overlap && running.size == 1 && next < candidates.size)
                        select<Pair<PluginEntry, T?>?> {
                            results.onReceive { it }
                            onTimeout(250L) { null }
                        } else results.receive()
                    if (event == null) {
                        start()
                        continue
                    }
                    val (entry, result) = event
                    running.remove(entry.id)
                    if (!stillValid()) break
                    if (result != null) return@coroutineScope entry to result
                    failed += entry.id
                    if (next < candidates.size) start()
                }
                null
            } finally {
                running.values.forEach { it.cancel() }
            }
        }
        currentCoroutineContext().ensureActive()
        if (!stillValid()) return@withLock null
        if (winner != null) {
            val (entry, result) = winner
            chosen(entry, result)
            active = entry.id
            activeUrl = when (result) {
                is StreamInfo -> result.url
                is ZhinResolved -> result.info.url
                else -> null
            }
            updated = TimeSource.Monotonic.markNow()
            return@withLock result
        }
        active = null
        activeUrl = null
        exhausted = true
        updated = TimeSource.Monotonic.markNow()
        null
    }

    /** Preserve the previous metadata-based retry, once, after the audio providers. */
    suspend fun tryCatalog(primary: String, prepare: suspend () -> Boolean): Boolean = lock.withLock {
        if (usedCatalog || !exhausted) return@withLock false
        usedCatalog = true
        if (!prepare()) return@withLock false
        failed.remove(primary)
        exhausted = false
        active = primary
        true
    }
}

internal data class ZhinResolved(val info: StreamInfo, val match: ZhinMatch? = null, val savedId: String? = null)

internal data class ZhinMatch(
    val recording: AudioSource.Streamed,
    val stream: AudioStream,
    val candidates: List<AudioSource>
)

private val decorations = Regex("""(?i)[(\[]\s*(official\s+)?(music video|audio|mv|visualizer|lyrics?|lyric video|video)\s*[)\]]""")
private val versionTokens = Regex("""(?i)\b(remix|karaoke|cover|live|nightcore|slowed|instrumental|sped up)\b""")
private fun String.songKey() = foldTitle(replace(decorations, ""))

internal fun AudioSource.matchesSong(track: MetadataTrack): Boolean {
    // A direct video lookup can return a localized title and the label's uploader name.
    if (id == track.id && id.isNotBlank() && confidence == 1f &&
        externalUri == "https://www.youtube.com/watch?v=$id" &&
        (track.externalUri == externalUri || track.externalUri == "https://music.youtube.com/watch?v=$id")) return true
    val expected = track.title.songKey()
    val actual = title.songKey()
    if (expected.isEmpty() || actual.isEmpty()) return false
    if (id == track.id && id.isNotBlank() && actual == expected) return true
    val uploader = artist.orEmpty().songKey()
    val artistMatches = track.artists.any {
        val name = it.name.removeSuffix(" - Topic").songKey()
        name.isNotBlank() && (name in uploader || actual != expected && name in actual)
    }
    val version = versionTokens.findAll(title).map { it.value.lowercase() }.toSet()
    if (version.any { it !in track.title.lowercase() }) return false
    if (actual == expected) return artistMatches || artist.isNullOrBlank() || confidence >= 0.8f
    return artistMatches && (expected in actual || actual.length >= 4 && actual in expected)
}

private fun AudioStream.usable(): Boolean {
    if (url.isBlank() || url.any { it.isWhitespace() }) return false
    if (protocol != StreamProtocol.PROGRESSIVE && url.startsWith("/") && !url.startsWith("//")) return true
    if (!url.startsWith("https://", ignoreCase = true)) return false
    val host = url.substringAfter("://").substringBefore('/').substringBefore('?')
    if (host.isBlank() || '@' in host) return false
    return (extractStreamUrlExpiryMs(url) ?: Long.MAX_VALUE) > kotlin.time.Clock.System.now().toEpochMilliseconds()
}

internal suspend fun AudioAPI.zhinMatch(
    track: MetadataTrack, saved: AudioSource.Basic?, format: AudioFormat, quality: AudioQuality, excludeId: String? = null
): ZhinMatch? {
    suspend fun match(source: AudioSource, candidates: List<AudioSource>): ZhinMatch? {
        if (source.id == excludeId) return null
        val records = when (source) {
            is AudioSource.Streamed -> listOf(source)
            is AudioSource.Basic -> boundedLookup(4000) { getStreamsOfAudioSource(source) }.orEmpty()
        }
        for (record in records) {
            if (record.id == excludeId) continue
            val stream = selectPreferredAudioStream(record.streams.filter { it.usable() }, format, quality)
            if (stream != null) return ZhinMatch(record, stream, candidates)
        }
        return null
    }
    if (saved != null) match(saved, emptyList())?.let { return it }
    val candidates = getStreamsByTrack(track)
    for (source in candidates.asSequence().filter { it.matchesSong(track) }.take(3)) {
        currentCoroutineContext().ensureActive()
        match(source, candidates)?.let { return it }
    }
    return null
}
