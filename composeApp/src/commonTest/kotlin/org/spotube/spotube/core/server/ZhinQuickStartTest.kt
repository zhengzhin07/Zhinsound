// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.server

import kotlin.test.*
import kotlin.time.TestTimeSource
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.PaginationStrategy
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.playback.initialTrackPage
import org.spotube.spotube.core.ui.component.VisibleSong
import org.spotube.spotube.core.ui.component.tapCandidates
import org.spotube.spotube.modules.plugin.NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN

@OptIn(ExperimentalCoroutinesApi::class)
class ZhinQuickStartTest {
    private fun song(id: String) = MetadataTrack(id, "Demo", 120000, null, null, emptyList(),
        null, null, null, null, null, null)

    @Test fun selectionUsesVisiblePagesAndPreservesCursor() = runTest {
        val page = PaginationResult((1..200).map { song(it.toString()) }, 400, PaginationStrategy.Cursor("after-200", 50))
        assertSame(page, initialTrackPage(song("198"), page) { error("Unexpected pagination on tap") })
        var calls = 0
        assertNull(initialTrackPage(song("other"), page) { calls++; null })
        assertEquals(1, calls)
    }

    @Test fun threeDistinctVisibleRecordsWithSpotlightFirst() {
        val rows = listOf("a", "a", "b", "c").map { VisibleSong(song(it), 1) } + VisibleSong(song("d"), 0)
        assertEquals(listOf("d", "a", "b"), tapCandidates(rows).map { it.id })
    }

    @Test fun joinsOnlyTheSelectedSongAndDoesNotReuseAfterRejection() = runTest {
        val pool = ZhinWarmPool<String, String>()
        val pending = launch(start = CoroutineStart.UNDISPATCHED) {
            pool.prepare("a") { delay(500); "url" }
        }
        pool.prepare("a") { error("lookup duplicated") }
        assertNull(pool.take("b"))
        delay(420)
        assertEquals("url", pool.take("a"))
        assertEquals(500L, testScheduler.currentTime)
        pending.join()
        assertNull(pool.take("a"))
        pool.prepare("a") { "expired" }
        pool.invalidate { it == "a" }
        assertNull(pool.take("a"))
    }

    @Test fun scrollingCancellationReleasesTap() = runTest {
        val pool = ZhinWarmPool<String, String>()
        val job = launch(start = CoroutineStart.UNDISPATCHED) { pool.prepare("a") { awaitCancellation() } }
        val tap = async(start = CoroutineStart.UNDISPATCHED) { pool.take("a") }
        job.cancelAndJoin()
        assertNull(tap.await())
    }

    @Test fun expiryAndCapacityBoundWork() = runTest {
        val clock = TestTimeSource()
        val pool = ZhinWarmPool<String, String>(limit = 1, time = clock)
        pool.prepare("a") { "one" }
        pool.prepare("b") { error("exceeded limit") }
        assertNull(pool.take("b"))
        clock += 60.seconds
        assertNull(pool.take("a"))
        pool.prepare("b") { "two" }
        assertEquals("two", pool.take("b"))
    }

    @Test fun workingBackupNeverOverridesSelectionAndExpires() {
        val clock = TestTimeSource()
        val recent = ZhinRecentProvider(clock)
        val main = NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN
        val second = main.copy(name = "Other")
        val third = main.copy(name = "Working")
        val providers = listOf(main, second, third)
        assertEquals(providers, recent.order(providers))
        recent.played(third.id)
        assertEquals(listOf(main, third, second), recent.order(providers))
        assertEquals(listOf(main, second), recent.order(listOf(main, second)))
        clock += 300.seconds
        assertEquals(providers, recent.order(providers))
    }

    @Test fun lateResultAfterSelectionChangeIsNeverPublished() = runTest {
        val main = NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN
        var selected = true
        val saved = mutableListOf<String>()
        val tap = async {
            ZhinAudioRotation().resolve<String>(
                listOf(main, main.copy(name = "Second")), false, { selected },
                overlap = true, hedgeMs = 75L, chosen = { _, value -> saved += value }
            ) { delay(200); "old" }
        }
        delay(90)
        selected = false
        assertNull(tap.await())
        assertTrue(saved.isEmpty())
    }

    @Test fun cancellingATapAlsoStopsItsLookups() = runTest {
        val main = NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN
        var running = 0
        val tap = launch {
            ZhinAudioRotation().resolve<String>(
                listOf(main, main.copy(name = "Backup")), false, { true }, overlap = true, hedgeMs = 75L
            ) {
                running++
                try { awaitCancellation() } finally { running-- }
            }
        }
        delay(90)
        assertEquals(2, running)
        tap.cancelAndJoin()
        testScheduler.runCurrent()
        assertEquals(0, running)
    }

    @Test fun slowCleanupDoesNotHoldTheWinningUrl() = runTest {
        val main = NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN
        val backup = main.copy(name = "Backup")
        var closed = false
        val result = ZhinAudioRotation().resolve<String>(
            listOf(main, backup), false, { true }, overlap = true, hedgeMs = 75L
        ) {
            if (it == main) try { awaitCancellation() } finally {
                withContext(NonCancellable) { delay(3500); closed = true }
            }
            delay(40)
            "winner"
        }
        assertEquals("winner", result)
        assertEquals(115L, testScheduler.currentTime)
        assertFalse(closed)
        delay(3501)
        assertTrue(closed)
    }
}
