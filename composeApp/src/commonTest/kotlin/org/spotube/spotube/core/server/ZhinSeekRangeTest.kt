// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.server

import io.ktor.utils.io.*
import kotlin.test.*
import kotlinx.coroutines.test.runTest

class ZhinSeekRangeTest {
    @Test fun ignoredRangeCopiesOnlyRequestedBytesAcrossBlockBoundaries() = runTest {
        val fixture = ByteArray(70000) { (it / 31).toByte() }
        for (offset in listOf(32760, 66000, 0, 210)) {
            val target = ByteChannel(autoFlush = true)
            ByteReadChannel(fixture).copyRequestedBytes(target, offset.toLong(), offset + 127L)
            target.flushAndClose()
            val result = ByteArray(128)
            target.readFully(result)
            assertContentEquals(fixture.copyOfRange(offset, offset + 128), result)
            assertTrue(target.isClosedForRead)
        }
    }

    @Test fun suffixSeeksReadTailInsteadOfStart() {
        assertEquals(75L to 99L, parseRange("bytes=-25", 100))
        assertEquals(20L to 99L, parseRange("bytes=20-", 100))
        assertNull(parseRange("bytes=100-", 100))
        assertNull(parseRange("bytes=-0", 100))
        assertNull(parseRange("bytes=0-10,20-30", 100))
    }
}
