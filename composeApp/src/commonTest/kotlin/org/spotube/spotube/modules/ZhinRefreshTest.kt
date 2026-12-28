// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.test.runTest
import org.spotube.spotube.modules.home.RefreshPull
import kotlin.test.Test
import kotlin.test.assertEquals

class ZhinRefreshTest {
    @Test fun oneRefreshOnlyOnArmedRelease() = runTest {
        var calls = 0
        val pull = RefreshPull(76f) { calls++ }
        fun drag(px: Float) {
            pull.onPostScroll(Offset.Zero, Offset(0f, px), NestedScrollSource.UserInput)
        }
        pull.onPostScroll(Offset.Zero, Offset(0f, 110f), NestedScrollSource.SideEffect)
        assertEquals(0f, pull.fraction)
        drag(75f)
        pull.onPreFling(Velocity.Zero)
        assertEquals(0, calls)
        drag(86f)
        pull.onPreScroll(Offset(0f, -25f), NestedScrollSource.UserInput)
        pull.onPreFling(Velocity.Zero)
        assertEquals(0, calls)
        drag(120f)
        assertEquals(1f, pull.fraction)
        pull.onPreFling(Velocity.Zero)
        pull.onPreFling(Velocity.Zero)
        assertEquals(0f, pull.fraction)
        assertEquals(1, calls)
    }
}
