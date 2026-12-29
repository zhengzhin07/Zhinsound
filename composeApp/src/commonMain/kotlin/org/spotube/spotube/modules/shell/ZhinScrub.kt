// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.shell

import androidx.compose.runtime.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import kotlin.time.Duration.Companion.milliseconds

/** Keep the thumb on the requested time until VLC confirms. Never drive lyrics from UI state. */
internal class ZhinScrub {
    var drag by mutableStateOf<Float?>(null)
    var target by mutableStateOf<Float?>(null)
        private set
    fun commit(fraction: Float) {
        if (fraction.isFinite()) target = fraction.coerceIn(0f, 1f)
        drag = null
    }
    fun clear() { target = null }
    fun display(progress: Float) = drag ?: target ?: progress
}

@Composable
internal fun rememberZhinScrub(state: PlayerUiState, audio: AudioPlayerInterface): ZhinScrub {
    val scrub = remember(state.currentQueueEntry) { ZhinScrub() }
    val fraction = scrub.target
    LaunchedEffect(scrub, fraction) {
        if (fraction == null) return@LaunchedEffect
        val ms = (state.seekDuration.inWholeMilliseconds * fraction.toDouble()).toLong()
        if (state.seekDuration.inWholeMilliseconds > 0) {
            audio.seekTo(ms.milliseconds)
            withTimeoutOrNull(3000L) {
                audio.positionFlow.first { kotlin.math.abs(it.inWholeMilliseconds - ms) <= 800L }
            }
        }
        if (fraction == scrub.target) scrub.clear()
    }
    return scrub
}
