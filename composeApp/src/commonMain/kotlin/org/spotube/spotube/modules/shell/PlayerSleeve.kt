// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.shell

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.composeunstyled.Text
import org.spotube.spotube.core.ui.component.LocalZhin
import org.spotube.spotube.core.ui.component.ZhinSky
import org.spotube.spotube.core.ui.image.DetailedCover
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.resources.iconsax.*

@Composable
internal fun PlayerShortcut(label: String, icon: ImageVector, modifier: Modifier, click: () -> Unit) {
    val design = LocalZhin.current
    Row(modifier.heightIn(min = 44.dp).clip(CircleShape)
        .clickable(role = Role.Button) { design?.feedback(); click() }.padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        AppIcon(icon, null, Modifier.size(18.dp), tint = Color.White)
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

@Composable
internal fun PlayerSleeve(
    covers: List<Any>, height: Dp, framed: Boolean, playing: Boolean, toggleLabel: String,
    change: () -> Unit, back: () -> Unit, forward: () -> Unit, allowSkip: Boolean, visual: (@Composable () -> Unit)? = null
) {
    val design = LocalZhin.current
    val still = design?.reduceMotion == true
    val previous by rememberUpdatedState(back)
    val next by rememberUpdatedState(forward)
    var ratio by remember(covers) { mutableFloatStateOf(1f) }
    var distance by remember(covers) { mutableFloatStateOf(0f) }
    val drag by animateFloatAsState(if (still) 0f else distance,
        if (distance == 0f && !still) spring(dampingRatio = .88f, stiffness = 370f) else snap())
    val scale by animateFloatAsState(if (playing || still) 1f else .91f,
        if (still) snap() else spring(dampingRatio = .84f, stiffness = 225f))
    val shape = RoundedCornerShape(25.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)
        .pointerInput(covers, allowSkip) {
            if (!allowSkip) return@pointerInput
            detectHorizontalDragGestures(
                onDragCancel = { distance = 0f },
                onDragEnd = {
                    val threshold = size.width * .18f
                    if (kotlin.math.abs(distance) > threshold) {
                        design?.feedback()
                        if (distance < 0) next() else previous()
                    }
                    distance = 0f
                }) { input, dx ->
                    input.consume()
                    distance += dx
                }
        }.clickable(role = Role.Button, enabled = covers.isNotEmpty(), onClickLabel = toggleLabel) {
            design?.feedback()
            change()
        }, contentAlignment = Alignment.Center) {
        if (framed) {
            val width = minOf(maxWidth, height * ratio)
            Box(Modifier.size(width, width / ratio)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = drag * .36f
                    rotationZ = (drag / 80f).coerceIn(-5f, 5f)
                }
                .shadow(18.dp, shape).clip(shape).background(ZhinSky), contentAlignment = Alignment.Center) {
                AppIcon(Iconsax.IconsaxMusic, null, Modifier.fillMaxSize(.26f), tint = Color(0xFFBDEBFF))
                DetailedCover(covers, Modifier.fillMaxSize()) { if (visual == null) ratio = it.coerceIn(.56f, 2.3f) }
                visual?.invoke()
            }
        }
    }
}
