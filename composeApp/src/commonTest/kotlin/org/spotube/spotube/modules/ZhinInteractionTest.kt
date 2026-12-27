package org.spotube.spotube.modules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import org.spotube.spotube.modules.library.LibraryOrder
import org.spotube.spotube.modules.library.sortLibrary
import org.spotube.spotube.modules.shell.DockTravel

class ZhinInteractionTest {
    @Test fun dockOnlyChangesAfterContinuousTravel() {
        val changes = mutableListOf<Boolean>()
        val dock = DockTravel(24f) { changes.add(it) }
        listOf(0f, -18f, 4f, -20f, Float.NaN).forEach(dock::consume)
        assertEquals(emptyList(), changes)
        listOf(-4f, -2f, 2f, 22f).forEach(dock::consume)
        assertEquals(listOf(true, false), changes)
    }

    @Test fun orderIsStableAndPreservesProviderOrder() {
        val source = listOf("nhạc", "Anh", " anh", "Bài hát")
        assertSame(source, sortLibrary(source, LibraryOrder.Source) { it })
        assertEquals(listOf("Anh", " anh", "Bài hát", "nhạc"),
            sortLibrary(source, LibraryOrder.Ascending) { it })
        assertEquals(listOf("nhạc", "Bài hát", "Anh", " anh"),
            sortLibrary(source, LibraryOrder.Descending) { it })
        assertEquals("nhạc", source.first())
    }
}
