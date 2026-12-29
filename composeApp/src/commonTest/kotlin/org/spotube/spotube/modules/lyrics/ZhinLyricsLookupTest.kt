// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.lyrics

import kotlin.test.*
import kotlinx.coroutines.test.runTest
import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsResponse
import org.spotube.plugin_interfaces.plugin_apis.metadata.artist.MetadataArtist
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.zipline.plugin_apis.lrclib.*
import org.spotube.spotube.modules.plugin.*

class ZhinLyricsLookupTest {
    private val track = MetadataTrack("fixture", "Mẫu thử (Official MV)", 181000, null, null,
        listOf(MetadataArtist.Basic("a", "Nhóm thử - Topic", emptyList(), null)),
        null, null, null, null, null, null)
    private val row = LRCLibResponse(1, "Mẫu thử", "Nhóm thử", duration = 181.1,
        syncedLyrics = "[00:06.25]Test 1\n[00:10.45]Test 2")

    @Test fun choosesClosestRecordingAndRejectsOtherVersions() {
        val wrong = row.copy(duration = 191.3)
        val nearest = selectRecording(track, listOf(wrong, row))
        assertEquals(6250L, nearest?.syncedLyrics?.first()?.time)
        assertEquals("LRCLIB", nearest?.attribution?.provider)
        assertNull(selectRecording(track, listOf(wrong))?.syncedLyrics)
        assertNotNull(selectRecording(track, listOf(wrong))?.plainLyrics)
        assertNull(selectRecording(track, listOf(row.copy(trackName = "Mẫu thử (Live)"),
            row.copy(artistName = "Other"), row.copy(instrumental = true))))
    }

    @Test fun keepsPlainUntilTimedSourceSucceeds() = runTest {
        val plain = LyricsResponse(null, "Example")
        val pair = listOf(LRCLIB_BUILT_IN_PLUGIN, LRCLIB_BUILT_IN_PLUGIN.copy(name = "Test"))
        val timed = selectRecording(track, listOf(row))
        assertSame(timed, firstAvailableLyrics(pair, { true }) { if (it == pair.first()) plain else timed })
        assertSame(plain, firstAvailableLyrics(pair, { true }) { if (it == pair.first()) plain else null })
    }
}
