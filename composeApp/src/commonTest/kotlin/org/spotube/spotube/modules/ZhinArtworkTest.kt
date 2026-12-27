// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules

import kotlin.test.*
import org.spotube.spotube.modules.home.ChartSong
import org.spotube.spotube.core.ui.image.detailedImageUrl
import org.spotube.spotube.core.ui.image.rankedCovers
import org.spotube.plugin_interfaces.plugin_apis.metadata.common.Thumbnail

class ZhinArtworkTest {
    @Test fun keepHighQualityAndOriginalFallback() {
        val thumb = "https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg"
        val sources = rankedCovers(listOf(Thumbnail("tiny", 48, 48), Thumbnail(thumb,480,360)))
        assertEquals(listOf("https://i.ytimg.com/vi/abcdefghijk/maxresdefault.jpg", thumb, "tiny"), sources)
        assertEquals("album", rankedCovers(listOf(Thumbnail(thumb,480,360),Thumbnail("album",1200,1200))).first())
    }

    @Test fun preserveSignedOrUnknownImages() {
        listOf("https://i.ytimg.com/vi/abcdefghijk/hqdefault.jpg?x=1", "https://example.org/a=s22",
            "https://lh3.googleusercontent.com/a=s2400").forEach { assertEquals(it, detailedImageUrl(it)) }
        assertEquals("https://lh3.googleusercontent.com/a=s1200-c",
            detailedImageUrl("https://lh3.googleusercontent.com/a=w80-h80-c"))
    }

    @Test fun creditsInVideoNameAreMatchedOnlyForTheRightPerformer() {
        val row = ChartSong("a", "để dành cho em", "Dangrangto & DONAL", null, "", "14", 1)
        assertTrue(row.matches("Dangrangto • ‘để dành cho em’ (Visualizer)",listOf("Dangrangto")))
        assertFalse(row.matches("để dành cho em",listOf("Khác")))
    }
}
