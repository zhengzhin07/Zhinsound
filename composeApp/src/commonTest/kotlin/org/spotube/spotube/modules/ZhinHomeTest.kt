// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules

import kotlin.test.*
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.spotube.spotube.modules.home.*

class ZhinHomeTest {
    @Test fun foregroundTapDoesNotWaitForSlowMetadata() = runTest {
        val song = readVietChart(body).first()
        assertEquals(song.asChartTrack(), song.forPlayback(180L) { awaitCancellation() })
        assertEquals(180L, testScheduler.currentTime)
    }

    private val body = """
        {"feed":{"country":"vn","results":[
         {"kind":"songs","name":"Foreign title (feat. Nhạc Việt)","artistName":"Nghệ sĩ Việt","id":"0"},
         {"kind":"songs","name":"Ngày Mới (feat. Lúa)","artistName":"An & Đông","id":"1","releaseDate":"2025-01-02","genres":[{"genreId":"14"}]},
         {"kind":"songs","name":"Ngày Mới","artistName":"An","id":"1"},
         {"kind":"songs","name":"Đêm trên phố","artistName":"Lan","id":"2","releaseDate":"2026-01-02","genres":[{"genreId":"18"}]},
         {"kind":"albums","name":"Mắt Đen","artistName":"An","id":"9"},
         {"kind":"songs","name":"À Paris","artistName":"Noah","id":"4"}
        ]}}
    """.trimIndent()

    @Test fun onlyDomesticTitlesFromVietnamSongChart() {
        val songs = readVietChart(body)
        assertEquals(listOf("Ngày Mới","Đêm trên phố"), songs.map { it.title })
        assertEquals(listOf(1,2), songs.map { it.rank })
        assertEquals(listOf(2,4), songs.map { it.sourceRank })
        assertFails { readVietChart(body.replace("\"vn\"", "\"us\"")) }
        assertFails { readVietChart("{}") }
    }

    @Test fun directSelectionsAndDomesticQueuesHaveSeparateRecommendationRules() {
        assertTrue(preferVietnamese("Tìm em", listOf("Track A")))
        assertFalse(preferVietnamese("Track B", listOf("Tìm em")))
        assertTrue(preferVietnamese(null, listOf("Trái tim", "Đời", "Track C")))
        assertFalse(preferVietnamese(null, emptyList()))
    }

    @Test fun shelvesAreSubsetsOfChart() {
        val songs = readVietChart(body)
        assertEquals("1", songs.shelf(VietShelf.Pop).single().id)
        assertEquals("2", songs.shelf(VietShelf.Rap).single().id)
        assertTrue(songs.shelf(VietShelf.Soul).isEmpty())
        assertEquals(listOf("2","1"), songs.shelf(VietShelf.Recent).map { it.id })
    }

    @Test fun rejectHomonymsAndOtherVersions() {
        val track = readVietChart(body).first()
        assertTrue(track.matches("NGAY MOI (Official Audio)", listOf("An")))
        assertTrue(track.matches("Ngày Mới", listOf("Đông - Topic")))
        assertFalse(track.matches("Ngày Mới", listOf("Another artist")))
        assertFalse(track.matches("Ngày Mới (Remix)", listOf("An")))
        assertFalse(track.matches("Ngày Mới", emptyList()))
    }

    @Test fun chartCanReachThePlayerWhenMetadataIsMissingOrSlow() = runTest {
        val song = readVietChart(body).first()
        val expected = song.asChartTrack()
        assertEquals("vn-chart:1", expected.id)
        assertEquals(listOf("An", "Đông"), expected.artists.map { it.name })
        assertEquals("Ngày Mới", expected.title)
        assertEquals(expected, song.forPlayback { null })
        assertEquals(expected, song.forPlayback { error("source offline") })
        assertEquals(expected, song.forPlayback { awaitCancellation() })
        val found = expected.copy(id = "catalog-id")
        assertEquals(found, song.forPlayback { found })
    }

    @Test fun accentsInCreditsNeverQualify() {
        assertFalse(isVietnameseTitle("Sunset [Bản thu]"))
        assertFalse(isVietnameseTitle("Bésame"))
        assertFalse(isVietnameseTitle("그대여"))
        assertFalse(isVietnameseTitle("你好"))
        assertTrue(isVietnameseTitle("hoá ra…"))
        assertTrue(isVietnameseTitle("Đêm"))
        assertTrue(isVietnameseTitle("hạ trắng"))
        assertFalse(isVietnameseTitle("Smoke & Mirrors (Đêm khuya)"))
        assertFalse(isVietnameseTitle("Anh My Love"))
        assertFalse(isVietnameseTitle("Đuro"))
        assertTrue(isVietnameseTitle("mắt nai"))
    }
}
