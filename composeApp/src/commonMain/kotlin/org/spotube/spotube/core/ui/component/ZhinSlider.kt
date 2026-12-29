// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
// Visual style after the now-playing bar of YesPlayMusic; independent Compose implementation.
package org.spotube.spotube.core.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text

/** Keep the same accessible hit area for the thin player track and the lyrics capsule. */
@Composable
internal fun ZhinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
    onValueChangeCancelled: () -> Unit = {},
    enabled: Boolean = true,
    buffered: Float = 0f,
    height: Dp = 44.dp,
    leading: String? = null,
    trailing: String? = null
) {
    val played = value.coerceIn(0f, 1f)
    val slim = height < 20.dp && (leading != null || trailing != null)
    val tint = if (LocalZhin.current?.tintedGlass != false) Color(0xFF5BD5FF) else Color.White
    var dragging by remember { mutableStateOf(false) }
    var width by remember { mutableFloatStateOf(0f) }
    val change by rememberUpdatedState(onValueChange)
    val finish by rememberUpdatedState(onValueChangeFinished)
    val cancel by rememberUpdatedState(onValueChangeCancelled)
    val grow by animateDpAsState(if (dragging) 6.dp else 0.dp,
        if (LocalZhin.current?.reduceMotion == true) snap() else spring(dampingRatio = .7f, stiffness = 500f))
    fun fraction(x: Float) = if (width > 0f) (x / width).coerceIn(0f, 1f) else 0f

    Box(modifier.height(maxOf(44.dp, height + 6.dp))
        .semantics(mergeDescendants = true) {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo(played, 0f..1f)
            if (!enabled) disabled()
            else setProgress { target ->
                change(target.coerceIn(0f, 1f))
                finish()
                true
            }
        }
        .pointerInput(enabled) {
            if (enabled) detectTapGestures { change(fraction(it.x)); finish() }
        }
        .pointerInput(enabled) {
            if (enabled) detectHorizontalDragGestures(
                onDragStart = { dragging = true; change(fraction(it.x)) },
                onDragEnd = { dragging = false; finish() },
                onDragCancel = { dragging = false; cancel() }
            ) { event, _ ->
                event.consume()
                change(fraction(event.position.x))
            }
        }, contentAlignment = Alignment.Center) {
        if (slim) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(24.dp).align(Alignment.TopCenter)) {
                width = size.width
                val knob = (8.dp + grow / 2).toPx()
                val line = (height + grow / 2).toPx()
                val x = (size.width * played).coerceIn(knob, (size.width - knob).coerceAtLeast(knob))
                val y = center.y
                val start = androidx.compose.ui.geometry.Offset(0f, y)
                val stop = androidx.compose.ui.geometry.Offset(x, y)
                drawLine(Color.White.copy(.22f), start, androidx.compose.ui.geometry.Offset(size.width, y), line)
                drawLine(Color.White.copy(.22f), start,
                    androidx.compose.ui.geometry.Offset(size.width * buffered.coerceIn(0f, 1f), y), line)
                drawLine(tint, start, stop, line)
                drawCircle(tint, knob, stop)
            }
            SliderTimes(leading, trailing, Color.White.copy(.78f), Modifier.fillMaxWidth().align(Alignment.BottomCenter), slim = true)
        } else Box(Modifier.fillMaxWidth().height(height + grow).clip(RoundedCornerShape(50))
            .background(Color.White.copy(.14f))
            .drawWithContent {
                width = size.width
                drawRect(Color.White.copy(.12f), size = Size(size.width * buffered.coerceIn(0f, 1f), size.height))
                drawRect(Color.White, size = Size(size.width * played, size.height))
                drawContent()
            }) {
            if (leading != null || trailing != null) {
                // Drawn twice: light over the empty track, dark where the white fill passes under it.
                SliderTimes(leading, trailing, Color.White, Modifier.fillMaxSize().drawWithContent {
                    clipRect(left = size.width * played) { this@drawWithContent.drawContent() }
                })
                SliderTimes(leading, trailing, Color(0xFF111114), Modifier.fillMaxSize().clearAndSetSemantics {}
                    .drawWithContent {
                        clipRect(right = size.width * played) { this@drawWithContent.drawContent() }
                    })
            }
        }
    }
}

@Composable
private fun SliderTimes(leading: String?, trailing: String?, color: Color, modifier: Modifier, slim: Boolean = false) {
    Row(modifier.padding(horizontal = if (slim) 2.dp else 16.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(leading.orEmpty(), color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(trailing.orEmpty(), color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
