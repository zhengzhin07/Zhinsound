// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.spotube.spotube.core.ui.component.LocalZhin
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.zhin_refresh

internal class RefreshPull(private val threshold: Float, private val refresh: () -> Unit) : NestedScrollConnection {
    private var distance by mutableFloatStateOf(0f)
    val fraction get() = (distance / threshold).coerceIn(0f, 1f)

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (distance <= 0f || available.y >= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
        val delta = available.y.coerceAtLeast(-distance)
        distance += delta
        return Offset(0f, delta)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        distance = (distance + available.y).coerceAtMost(threshold * 1.35f)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val pulled = distance > 0f
        val armed = distance >= threshold
        distance = 0f
        if (armed) refresh()
        return if (pulled && available.y > 0) Velocity(0f, available.y) else Velocity.Zero
    }
}

@Composable
internal fun ZhinRefresh(refreshing: Boolean, onRefresh: () -> Unit, content: @Composable () -> Unit) {
    val design = LocalZhin.current
    val threshold = with(LocalDensity.current) { 76.dp.toPx() }
    val latest by rememberUpdatedState(onRefresh)
    val pull = remember(threshold, refreshing) {
        RefreshPull(threshold) { design?.feedback(); latest() }
    }
    Box(Modifier.fillMaxSize().then(if (refreshing) Modifier else Modifier.nestedScroll(pull))) {
        content()
        val visible by remember(pull) { derivedStateOf { pull.fraction > 0f } }
        if (refreshing || visible) {
            val rotation = if (refreshing && design?.reduceMotion != true) {
                rememberInfiniteTransition(label = "refresh").animateFloat(0f, 360f,
                    infiniteRepeatable(tween(840, easing = LinearEasing)), label = "refresh-angle")
            } else null
            val label = stringResource(Res.string.zhin_refresh)
            Canvas(Modifier.align(Alignment.TopCenter).padding(top = 10.dp)
                .size(40.dp).background(Color(0xED102434), CircleShape).semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                }.padding(9.dp)) {
                val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                drawArc(Color.White.copy(.22f), 0f, 360f, false, style = stroke)
                drawArc(Color.White, -90f + (rotation?.value ?: 0f),
                    if (refreshing) 259f else 315f * pull.fraction, false, style = stroke)
            }
        }
    }
}
