// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.lyrics

import org.spotube.spotube.modules.settings.LyricsSettings
import kotlin.test.*

class ZhinLyricsSyncTest {
    @Test fun thumbStaysAtMostRecentTargetUntilConfirmed() {
        val scrub = org.spotube.spotube.modules.shell.ZhinScrub()
        scrub.commit(.74f)
        assertEquals(.74f, scrub.display(0f))
        scrub.drag = .30f
        assertEquals(.30f, scrub.display(0f))
        scrub.commit(.31f)
        assertEquals(.31f, scrub.display(.74f))
        scrub.clear()
        assertEquals(.32f, scrub.display(.32f))
    }

    @Test fun highlightsNeverLeadDuringStallOrSeek() {
        for (elapsed in 0L..1200L) {
            assertTrue(confirmedLyricMs(1100, 1350, elapsed, true) in 1100L..1350L)
        }
        assertEquals(1350L, confirmedLyricMs(1100, 1350, 8000, true))
        assertEquals(60000L, confirmedLyricMs(1100, 60000, 0, true))
        assertEquals(2021L, confirmedLyricMs(60000, 2021, 0, true))
        assertEquals(2030L, confirmedLyricMs(2021, 2030, 0, false))
    }

    @Test fun perSongDelayIsReversibleAndIsolated() {
        val settings = LyricsSettings(offsetMs = -100).withRecordingOffset("a", 800)
        assertEquals(700, settings.timingOffset("a"))
        assertEquals(-100, settings.timingOffset("b"))
        assertEquals(-100, settings.withRecordingOffset("a", 0).timingOffset("a"))
        assertEquals(9900, settings.withRecordingOffset("a", 99000).timingOffset("a"))
        val recent = (1..200).fold(settings) { acc, i -> acc.withRecordingOffset(i.toString(), 100) }
        assertEquals(150, recent.recordingOffsetsMs.size)
        assertFalse("a" in recent.recordingOffsetsMs)
    }
}
