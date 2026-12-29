// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.server

import kotlin.test.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import org.spotube.plugin_interfaces.plugin_apis.audio.*
import org.spotube.plugin_interfaces.plugin_apis.metadata.artist.MetadataArtist
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.modules.plugin.*

class ZhinAudioRotationTest {
    @Test fun overlappingResolversOnlyPublishWinner() = runTest {
        var cancelled = false
        val stored = mutableListOf<String>()
        val result = ZhinAudioRotation().resolve<String>(providers, false, { true }, overlap = true,
            chosen = { entry, _ -> stored += entry.id }) {
            if (it == cloud) try { awaitCancellation() } finally { cancelled = true }
            delay(40)
            "ready"
        }
        assertEquals("ready", result)
        assertEquals(listOf(providers[1].id), stored)
        assertTrue(cancelled)
        assertEquals(290L, testScheduler.currentTime)
    }

    @Test fun overlapDoesNotDuplicateFastHitsOrExceedTwoLookups() = runTest {
        var calls = 0
        ZhinAudioRotation().resolve(providers, false, { true }, overlap = true) { calls++; "hit" }
        assertEquals(1, calls)
        var running = 0
        var max = 0
        ZhinAudioRotation().resolve<String>(providers, false, { true }, overlap = true) {
            running++
            max = maxOf(max, running)
            delay(900)
            running--
            null
        }
        assertEquals(2, max)
    }

    private val cloud = NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN.copy(name = "SoundCloud Audio", author = "artemkaVG")
    private val another = cloud.copy(author = "custom")
    private val providers = listOf(cloud, cloud.copy(name = "YouTube Audio", author = "mklamaral"),
        NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN, cloud.copy(name = "Bilibili Audio", author = "蓝色大肥鱼"),
        cloud.copy(name = "JioSaavn", author = "Piper Plumber"),
        cloud.copy(name = "Piped", author = "IceDBorn"))
    private val song = MetadataTrack("item", "Mưa", 215000, null, null, listOf(
        MetadataArtist.Basic("artist", "An", emptyList(), null)), null, null, null, null, null, null)
    private val basic = AudioSource.Basic("remote", "Mưa (Official MV)", "An", null, emptyList(), null, .6f)

    @Test fun hiddenAndOnlyAudio() {
        val data = PluginManagerStates.Data(plugins = providers.reversed() + another + LRCLIB_BUILT_IN_PLUGIN,
            selectedPlugins = mapOf(PluginAbility.AUDIO to cloud))
        assertEquals(providers, data.zhinAudioOrder(cloud.id))
        assertEquals(listOf(another), data.plugins.filterNot { it.zhinBundled })
        assertTrue(data.copy(selectedPlugins = mapOf(PluginAbility.AUDIO to another))
            .zhinAudioOrder(another.id).isEmpty())
    }

    @Test fun silentProviderTimeoutErrorAndEmptyResultAllAdvance() = runTest {
        val route = ZhinAudioRotation()
        val calls = mutableListOf<PluginEntry>()
        val result = route.resolve(providers, false, { true }) {
            calls += it
            when (it) {
                providers[0] -> awaitCancellation()
                providers[1] -> error("provider unavailable")
                providers[2] -> null
                else -> "ready"
            }
        }
        assertEquals("ready", result)
        assertEquals(providers.take(4), calls)
        assertEquals(providers[3], route.resolve(providers, false, { true }) { it })
        assertEquals(providers[4], route.resolve(providers, true, { true }) { it })
        assertEquals(providers[5], route.resolve(providers, true, { true }) { it })
        assertNull(route.resolve(providers, true, { true }) { it })
        assertTrue(route.tryCatalog(cloud.id) { true })
        assertEquals(cloud, route.resolve(providers, false, { true }) { it })
        assertNull(route.resolve(providers, true, { true }) { it })
        assertFalse(route.tryCatalog(cloud.id) { true })
    }

    @Test fun switchingTrackAndCancellingDoesNotCommitOrAdvance() = runTest {
        val route = ZhinAudioRotation()
        var current = true
        val calls = mutableListOf<String>()
        assertNull(route.resolve(providers, false, { current }) {
            calls += it.id
            current = false
            it
        })
        assertEquals(listOf(cloud.id), calls)
        val started = CompletableDeferred<Unit>()
        val job = launch {
            route.resolve<PluginEntry>(providers, false, { true }) { started.complete(Unit); awaitCancellation() }
        }
        started.await()
        job.cancelAndJoin()
        assertEquals(cloud, route.resolve(providers, false, { true }) { it })
    }

    @Test fun wrongSongAndIncompatibleVersionsAreRejected() {
        assertTrue(basic.matchesSong(song))
        assertFalse(basic.copy(title = "Mưa Remix").matchesSong(song))
        assertFalse(basic.copy(title = "Mưa cover").matchesSong(song))
        assertFalse(basic.copy(title = "Khác").matchesSong(song))
        assertFalse(basic.copy(artist = "Bình").matchesSong(song))
        assertTrue(basic.copy(title = "Mua (Official Audio)").matchesSong(song))
        assertFalse(basic.copy(title = "Mua (Karaoke)").matchesSong(song))
        val video = song.copy(id = "fixture0001", externalUri = "https://music.youtube.com/watch?v=fixture0001")
        val localized = basic.copy(id = video.id, title = "Rain", artist = "Studio", confidence = 1f,
            externalUri = "https://www.youtube.com/watch?v=fixture0001")
        assertTrue(localized.matchesSong(video))
        assertFalse(localized.copy(id = "other").matchesSong(video))
    }

    @Test fun lateRejectionOfOldUrlDoesNotSkipSlowWorkingBackup() = runTest {
        val rotation = ZhinAudioRotation()
        val initial = StreamInfo("https://example.invalid/one", StreamProtocol.PROGRESSIVE, "aac", "mp4")
        val next = initial.copy(url = "https://example.invalid/two", protocol = StreamProtocol.HLS)
        assertEquals(initial, rotation.resolve(providers, false, { true }) { initial })
        val calls = mutableListOf<PluginEntry>()
        repeat(2) {
            assertEquals(next, rotation.resolve(providers, true, { true }, initial.url) {
                calls += it
                delay(3800)
                next
            })
        }
        assertEquals(listOf(providers[1], providers[1]), calls)
    }

    @Test fun invalidFirstCandidateDoesNotLoseNextRecording() = runTest {
        val quality = AudioQuality.Lossy(128000)
        val format = AudioFormat("aac", "mp4", listOf(quality))
        val working = AudioStream.Lossy("https://example.invalid/synthetic", "aac", "mp4", bitrate = 128000)
        val sample = AudioSource.Streamed("good", "Mưa", "An", null, emptyList(), null, 1f,
            listOf(working.copy(url = ""), working.copy(url = "file:///invalid"), working))
        val plugin = object : AudioAPI {
            override val supportedQualities = listOf(format)
            override suspend fun getStreamsByTrack(track: MetadataTrack) = listOf(basic, sample)
            override suspend fun getStreamsOfAudioSource(source: AudioSource.Basic): List<AudioSource.Streamed> =
                error("broken source")
        }
        val result = plugin.zhinMatch(song, null, format, quality)
        assertEquals(working, result?.stream)
        assertEquals("good", result?.recording?.id)
    }
}
