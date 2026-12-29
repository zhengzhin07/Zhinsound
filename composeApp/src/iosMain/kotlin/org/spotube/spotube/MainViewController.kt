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

package org.spotube.spotube

import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import com.yushosei.newpipe.extractor.NewPipe
import com.yushosei.newpipe.util.DefaultDownloaderImpl
import org.spotube.spotube.core.di.initKoin
import org.spotube.spotube.core.diagnostics.IosDiagnostics
import org.spotube.spotube.core.webview.SafariUserAgent
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.SYSTEM
import org.koin.compose.koinInject
import org.spotube.spotube.modules.plugin.PluginAbility
import org.spotube.spotube.modules.plugin.PluginManager
import org.spotube.spotube.modules.plugin.PluginManagerStates
import org.spotube.spotube.modules.plugin.ZhinCatalog
import org.spotube.spotube.modules.plugin.provisionZhinCatalogs
import org.spotube.spotube.modules.welcome.WelcomeRepository
import platform.Foundation.NSBundle
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.audioplayer.PlayerState
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.server.CacheManager
import org.spotube.spotube.core.server.PlaybackProxyEndpoint
import org.spotube.spotube.core.server.proxyTrackUrl
import org.spotube.spotube.modules.home.ChartSong
import org.spotube.spotube.modules.home.LocalReviewSong
import org.spotube.spotube.modules.home.LocalReviewZing
import org.spotube.spotube.modules.home.asChartTrack
import kotlinx.coroutines.flow.combine

fun MainViewController(appearance: ZhinAppearance) = ComposeUIViewController(configure = {
    // Before anything else, so that startup crashes are recorded
    IosDiagnostics.install()
    initKoin()
    SafariUserAgent.prime()
}) {
    val zing = androidx.compose.runtime.remember(appearance.review) {
        if (appearance.review == "home") kotlinx.coroutines.flow.MutableStateFlow<List<ChartSong>>(emptyList()) else null
    }
    androidx.compose.runtime.CompositionLocalProvider(
        org.spotube.spotube.core.ui.component.LocalZhin provides appearance.design,
        org.spotube.spotube.core.ui.component.LocalPrepareVisibleSongs provides (appearance.review == null),
        LocalReviewZing provides zing,
        LocalReviewSong provides if (appearance.review == "tap")
            ChartSong("tap-fixture", "Kiểm tra phát", "Zhinsound", null, "", "", 1) else null
    ) {
        InitNewPipe {
            App(reviewScene = appearance.review)
            appearance.review?.let { VerifyCatalogServices(it) }
        }
    }
}

@Composable
fun InitNewPipe(
    content: @Composable () -> Unit
) {
    mediaContext = coil3.compose.LocalPlatformContext.current
    val manager = koinInject<PluginManager>()
    val welcome = koinInject<WelcomeRepository>()
    var isInitialized by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        NewPipe.init(DefaultDownloaderImpl.initDefault())
        try {
            val ready = manager.provisionZhinCatalogs { catalog ->
                val path = checkNotNull(NSBundle.mainBundle.pathForResource(catalog.name, "smplug"))
                FileSystem.SYSTEM.read(path.toPath()) { readByteArray() }
            }
            if (ready && welcome.shouldShowOnboarding.value) {
                welcome.completeOnboarding()
                welcome.shouldShowOnboarding.first { !it }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The original setup and plugin screens remain usable if a package is damaged.
            Logger.withTag("ZhinCatalog").e(e) { "Local catalog setup failed" }
        }
        isInitialized = true
    }

    if (isInitialized) {
        content()
    }
}

/** Simulator review only. The first silent recording must reach VLC through the app's HTTP server. */
@Composable
private fun VerifyCatalogServices(scene: String) {
    val sample = LocalReviewSong.current
    val zing = LocalReviewZing.current
    val queue = koinInject<AudioPlayerQueue>()
    val audio = koinInject<AudioPlayerInterface>()
    val cacheManager = koinInject<CacheManager>()
    val endpoint = koinInject<PlaybackProxyEndpoint>()
    val manager = koinInject<PluginManager>()
    LaunchedEffect(scene) {
        val result = runCatching {
            withTimeout(60_000) {
                val data = manager.state.filterIsInstance<PluginManagerStates.Data>().first()
                val primary = checkNotNull(ZhinCatalog.YouTubeMusic.installedIn(data))
                val alternative = checkNotNull(ZhinCatalog.Spotify.installedIn(data))
                check(data.selectedPlugins[PluginAbility.METADATA]?.id == primary.id)
                check(ZhinCatalog.entries.all { it.installedIn(data) != null })
                manager.selectedMetadataPlugin.first { it?.pluginId == primary.id }!!.use {
                    metadataBrowseAPI
                    check(metadataSearchAPI.supportedSearchTypes.isNotEmpty())
                }
                val audioId = checkNotNull(ZhinCatalog.SoundCloudAudio.installedIn(data)).id
                manager.selectedAudioPlugin.first { it?.pluginId == audioId }!!.use { audioAPI }
                val lyricsId = checkNotNull(ZhinCatalog.SpicyLyrics.installedIn(data)).id
                manager.selectedLyricsPlugin.first { it?.pluginId == lyricsId }!!.use { lyricsAPI }
                if (scene == "first" || scene == "home") {
                    check(PluginAbility.SCROBBLE !in data.selectedPlugins)
                    for (source in ZhinCatalog.entries) {
                        manager.withPluginService(checkNotNull(source.installedIn(data))) {
                            when (source.ability) {
                                PluginAbility.AUDIO -> audioAPI
                                PluginAbility.METADATA -> metadataSearchAPI
                                PluginAbility.LYRICS -> lyricsAPI
                                PluginAbility.SCROBBLE -> scrobbleAPI
                            }
                            Unit
                        }
                    }
                    manager.withPluginService(alternative) {
                        metadataBrowseAPI
                        check(metadataSearchAPI.supportedSearchTypes.isNotEmpty())
                    }
                }
                if (zing != null) {
                    val rows = withTimeout(25_000) { zing.first { it.isNotEmpty() } }
                    check(rows.all { it.id.startsWith("zing-") && it.sourceRank in 1..100 })
                    val mode = if (rows.first().bundledChart) "saved" else "live"
                    val path = manager.paths.getApplicationCacheDirPath().toPath() / "zhin-zing.txt"
                    FileSystem.SYSTEM.write(path) { writeUtf8("zing=$mode rows=" + rows.size) }
                }
                if (scene == "player" || scene == "mini" || scene == "lyrics" || sample != null) {
                    val cache = manager.paths.getApplicationCacheDirPath().toPath()
                    val second = (cache / "review-b.wav").toString()
                    val art = FileSystem.SYSTEM.read(cache / "review-cover.png") { readByteArray() }
                    val local = QueueEntry.LocalTrack("02", listOf("Zhinsound"), 60000L, null, art, second)
                    if (scene == "mini" || scene == "lyrics") {
                        queue.load(listOf(local), autoPlay = false)
                        withTimeout(10_000) { audio.currentMediaItemFlow.first { it?.url == second } }
                        return@withTimeout "ready generation=" + data.generation
                    }
                    val track = sample?.asChartTrack() ?: MetadataTrack(id = "zhin-review-01", title = "01", durationMs = 4_000,
                        trackNumber = 1, discNumber = 1, artists = emptyList(), album = null, thumbnails = null,
                        explicit = false, popularity = 0, isrcCode = null, externalUri = null)
                    val filename = if (sample != null) "review-b.wav" else "review-a.wav"
                    val target = cacheManager.resolveCacheDir() / filename
                    FileSystem.SYSTEM.createDirectories(cacheManager.resolveCacheDir())
                    FileSystem.SYSTEM.copy(cache / filename, target)
                    cacheManager.commitCacheEntry(track.id, target.name,
                        checkNotNull(FileSystem.SYSTEM.metadata(target).size), "audio/wav")
                    checkNotNull(cacheManager.findCachedEntry(track.id))
                    // In the tap scenario only the actual UI can start playback.
                    if (sample == null) queue.load(listOf(QueueEntry.StreamingTrack(track, url = ""), local), autoPlay = true)
                    endpoint.port.first { it != null }
                    val port = checkNotNull(endpoint.port.value)
                    val first = proxyTrackUrl(port, track.id)
                    val timeline = combine(audio.currentMediaItemFlow, audio.playerStateFlow, audio.positionFlow) { item, status, time ->
                        Triple(item?.url, status, time.inWholeMilliseconds)
                    }
                    if (sample != null) {
                        timeline.first { it.first == first && it.second == PlayerState.PLAYING }
                        val startup = checkNotNull(org.spotube.spotube.modules.home.reviewTap).elapsedNow().inWholeMilliseconds
                        timeline.first { it.first == first && it.second == PlayerState.PLAYING && it.third > 200 }
                        suspend fun confirmSeek(ms: Long): Long = withTimeout(4500L) {
                            audio.seekTo(ms.milliseconds)
                            timeline.first { it.first == first && it.second == PlayerState.PLAYING &&
                                it.third in (ms - 600)..(ms + 1500) }.third
                        }
                        val forward = confirmSeek(12000L)
                        val backward = confirmSeek(2000L)
                        // Exercise the native HTTP path without any music service, saved audio or
                        // playback URL cache. The simulator test provides a loopback-only WAV server.
                        val portFile = cache / "zhin-test-port.txt"
                        if (FileSystem.SYSTEM.exists(portFile)) {
                            val testPort = FileSystem.SYSTEM.read(portFile) { readUtf8().trim().toInt() }
                            check(testPort in 1024..65535)
                            val url = "http://127.0.0.1:$testPort/stream/silence.wav"
                            val remote = QueueEntry.LocalTrack("03", listOf("Zhinsound"), 60000L, null, art, url)
                            val started = kotlin.time.TimeSource.Monotonic.markNow()
                            queue.load(listOf(remote), autoPlay = true)
                            withTimeout(8000L) {
                                timeline.first { it.first == url && it.second == PlayerState.PLAYING && it.third in 1L..1900L }
                            }
                            val elapsed = started.elapsedNow().inWholeMilliseconds
                            FileSystem.SYSTEM.write(cache / "zhin-http-start.txt") {
                                writeUtf8("http=playing firstPositionMs=$elapsed")
                            }
                        }
                        return@withTimeout "tap=played proxyPort=$port startupMs=$startup forwardMs=$forward backMs=$backward"
                    }
                    timeline.first { it.first == first && it.second == PlayerState.PLAYING && it.third > 200 }
                    timeline.first { it.first == second && it.second == PlayerState.PLAYING && it.third in 200L..3_999L }
                    val intervals = mutableListOf<Long>()
                    var prev = androidx.compose.runtime.withFrameNanos { it }
                    repeat(150) {
                        val next = androidx.compose.runtime.withFrameNanos { it }
                        intervals += (next - prev) / 1000
                        prev = next
                    }
                    intervals.sort()
                    FileSystem.SYSTEM.write(cache / "zhin-player-metrics.txt") {
                        writeUtf8("proxyPort=$port naturalEnd=01->02 frames=150 medianUs=" + intervals[74] +
                            " p95Us=" + intervals[142] + " over33ms=" + intervals.count { it > 33333 })
                    }
                }
                "ready generation=" + data.generation
            }
        }.getOrElse { "failed " + it::class.simpleName }
        // Allow Compose to finish a frame before the external test captures this screen.
        androidx.compose.runtime.withFrameNanos { }
        val path = manager.paths.getApplicationCacheDirPath().toPath() / "zhin-$scene.txt"
        FileSystem.SYSTEM.write(path) { writeUtf8(result) }
    }
}
