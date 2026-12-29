// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules

import org.spotube.spotube.modules.home.*
import kotlin.test.*

class ZingChartTest {
    private val first = """{"@type":"ListItem","position":7,
        "url":"https://zingmp3.vn/bai-hat/Mau-thu/ZTEST012.html","item":{
        "@type":"MusicRecording","name":"Ngày Mới","duration":"PT4M7S",
        "image":"https://photo-resize-zmp3.zadn.vn/w360_r1x1_jpeg/cover/a.jpg",
        "byArtist":[{"name":"Nhóm A"},{"name":"Nghệ sĩ B"}]}}"""
    private fun page(vararg rows: String) = """
        <script type="application/ld+json">{bad}</script>
        <script type='application/ld+json'>{"@type":"MusicPlaylist","url":"https://zingmp3.vn/zing-chart",
            "track":{"itemListElement":[${rows.joinToString()}]}}</script>"""

    @Test fun chartPreservesSourceAndDurationWithoutMixingCatalogs() {
        val row = readZingChart(page(first, first)).single()
        assertEquals(7, row.sourceRank)
        assertEquals("Nhóm A, Nghệ sĩ B", row.artist)
        assertNotNull(row.cover)
        val playback = row.asChartTrack()
        assertEquals("vn-chart:zing-ZTEST012", playback.id)
        assertEquals(247000L, playback.durationMs)
        assertEquals(2, playback.artists.size)
        val other = row.copy(id = "77", date = "2026-01-01")
        val all = listOf(other, row)
        assertEquals(listOf(row), all.shelf(VietShelf.Zing))
        assertEquals(listOf(other), all.shelf(VietShelf.Popular))
        assertEquals(listOf(other), all.shelf(VietShelf.Recent))
    }

    @Test fun fallbackIsExplicitAndKeepsOriginalRanks() {
        val backup = readBundledZing("""[{"position":17,"url":"https://zingmp3.vn/bai-hat/Thu/ZTEST012.html",
            "name":"Ngày Mới","duration":"PT4M7S","artists":["Nhóm A"]}]""")
        val row = backup.single()
        assertTrue(row.bundledChart)
        assertEquals(17, row.sourceRank)
        assertEquals(247000L, row.durationMs)
        assertEquals(backup, backup.shelf(VietShelf.Zing))
        assertFalse(readZingChart(page(first)).single().bundledChart)
    }

    @Test fun skipsForeignBrokenAndMisdirectedEntries() {
        assertTrue(readZingChart(page(first.replace("Ngày Mới", "Foreign title"))).isEmpty())
        assertTrue(readZingChart(page(first.replace("zingmp3.vn/", "zingmp3.vn.example/"))).isEmpty())
        assertTrue(readZingChart(page(first.replace("MusicRecording", "MusicVideo"))).isEmpty())
        assertTrue(readZingChart(page(first).replace("zing-chart", "elsewhere")).isEmpty())
        assertTrue(readZingChart("<html>offline</html>").isEmpty())
        assertNull(readZingChart(page(first.replace("zadn.vn", "zadn.vn.example"))).single().cover)
    }
}
