// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
// Flowing cover background ported to SkSL from Sweet Lyrics iOS by sppq (AGPL-3.0),
// SpicyLyrics/Background, itself following @kawarp/core. Modified 2026-12-28.
// https://github.com/Sppqq/sweet-lyrics-ios
package org.spotube.spotube.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/** Liquid warp of whatever the layer draws, or null where runtime shaders are unavailable. */
internal expect class ZhinWarp() {
    fun effect(width: Float, height: Float, seconds: Float): RenderEffect?
}

/** The cover, heavily blurred and slowly flowing while [playing]. Always dark enough for white text. */
@Composable
internal fun ZhinFlowBackground(model: Any?, playing: Boolean, modifier: Modifier = Modifier) {
    val still = LocalZhin.current?.reduceMotion == true
    val warp = remember { ZhinWarp() }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    val foreground by lifecycle.currentStateFlow.collectAsState()
    var seconds by remember { mutableFloatStateOf(12f) }
    LaunchedEffect(playing, still, foreground) {
        if (!playing || still || !foreground.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                // About 20 updates a second: the flow is slow and the blur is not free.
                else if (now - last >= 48_000_000L) {
                    seconds += ((now - last) / 1_000_000_000f).coerceAtMost(.1f)
                    last = now
                }
            }
        }
    }
    Box(modifier.clipToBounds().background(Color(0xFF0E0E10))) {
        // Keep the moving wash at quarter width and height. The sharp sleeve is a separate
        // image. Apply scaling outside the shader so its input has only 1/16 as many pixels.
        Box(Modifier.align(androidx.compose.ui.Alignment.Center).fillMaxSize(.25f)
            .graphicsLayer { scaleX = 4.05f; scaleY = 4.05f }
            .graphicsLayer {
                renderEffect = warp.effect(size.width, size.height, seconds)
                clip = true
            }) {
            AsyncImage(model, null, Modifier.fillMaxSize().blur(17.5.dp), contentScale = ContentScale.Crop)
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0x73000000), .5f to Color(0x66000000), 1f to Color(0xB3000000))))
    }
}
