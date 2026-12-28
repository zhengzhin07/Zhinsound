// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
// Timing and attribution remain with Spotube's AGPL lyric renderer. Modified 2026-12-28.
// UI reference: Sweet Lyrics iOS, https://github.com/Sppqq/sweet-lyrics-ios
package org.spotube.spotube.modules.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.spotube.spotube.core.audioplayer.AudioPlayerInterface
import org.spotube.spotube.core.audioplayer.AudioPlayerQueue
import org.spotube.spotube.core.jam.JamRole
import org.spotube.spotube.core.jam.JamRoomService
import org.spotube.spotube.core.ui.component.*
import org.spotube.spotube.modules.shell.formatPlayerTime
import org.spotube.spotube.modules.shell.rememberPlayerUiState
import org.spotube.spotube.resources.iconsax.*
import spotube.composeapp.generated.resources.*

@Composable
internal fun ZhinLyricsPanel(
    ui: LyricsUiState, model: LyricsViewModel, modifier: Modifier,
    close: () -> Unit, optionsVisible: Boolean, options: () -> Unit
) {
    // Always dark, like the player: white type over the flowing cover.
    val ink = Color.White
    val audio = koinInject<AudioPlayerInterface>()
    val queue = koinInject<AudioPlayerQueue>()
    val state = rememberPlayerUiState(audio, queue)
    Box(modifier.fillMaxSize().background(Color(0xFF0E0E10))) {
        if (ui.settings.dynamicBackground && LocalZhin.current?.reduceTransparency != true) {
            ZhinFlowBackground(ui.coverUrl, state.isPlaying, Modifier.matchParentSize())
        }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                ZhinAction(Iconsax.IconsaxArrowDown4, stringResource(Res.string.common_close), tint = ink, onClick = close)
                AsyncImage(ui.coverUrl, null, Modifier.size(46.dp).clip(RoundedCornerShape(11.dp))
                    .background(ink.copy(.12f)), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(ui.trackTitle, color = ink, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ui.trackArtists, color = ink.copy(.75f), fontSize = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                ZhinAction(Iconsax.IconsaxSetting2, stringResource(Res.string.lyrics_options),
                    Modifier.background(ink.copy(.13f), CircleShape), tint = ink, onClick = options)
            }
            Column(Modifier.weight(1f).widthIn(max = 680.dp).fillMaxWidth()) {
                LyricsBody(ui, model, ink)
            }
            // Remove the native overlay while the lyrics sheet owns hit testing.
            if (optionsVisible) Spacer(Modifier.height(118.dp)) else LyricsControls()
        }
    }
}

@Composable
private fun LyricsControls() {
    val audio = koinInject<AudioPlayerInterface>()
    val queue = koinInject<AudioPlayerQueue>()
    val role by koinInject<JamRoomService>().role.collectAsStateWithLifecycle()
    val state = rememberPlayerUiState(audio, queue)
    val scope = rememberCoroutineScope()
    val playing = state.isPlaying || state.isBuffering
    val guest = role == JamRole.Guest
    val host = LocalZhin.current as? ZhinLyricsHost
    if (host != null) {
        val labels = listOf(stringResource(Res.string.player_previous_content_description),
            stringResource(if (playing) Res.string.player_pause_content_description else Res.string.player_play_content_description),
            stringResource(Res.string.player_next_content_description), stringResource(Res.string.player_seek_label))
        key(state.currentQueueEntry) {
            host.LyricsControls(
                Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 18.dp).height(110.dp),
                labels, playing, guest, state.progress, state.bufferedProgress, state.seekDuration.inWholeMilliseconds,
                onAction = { code ->
                    scope.launch {
                        when (code) {
                            0 -> if (!guest) audio.skipToPrevious()
                            1 -> if (playing) audio.pause() else audio.play()
                            2 -> if (!guest) audio.skipToNext()
                        }
                    }
                },
                onSeek = { value ->
                    if (!guest && state.seekDuration.inWholeMilliseconds > 0)
                        scope.launch { audio.seekTo(state.seekDuration * value.coerceIn(0f, 1f).toDouble()) }
                })
        }
        Spacer(Modifier.height(8.dp))
        return
    }
    var drag by remember(state.currentQueueEntry) { mutableStateOf<Float?>(null) }
    val position = drag ?: state.progress
    Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        ZhinSlider(position, { drag = it }, stringResource(Res.string.player_seek_label), Modifier.fillMaxWidth(),
            onValueChangeFinished = {
                drag?.let { value -> scope.launch { audio.seekTo(state.seekDuration * value.toDouble()) } }
                drag = null
            },
            enabled = state.seekDuration.inWholeMilliseconds > 0 && !guest,
            buffered = state.bufferedProgress, height = 34.dp,
            leading = formatPlayerTime(state.seekDuration * position.toDouble()),
            trailing = formatPlayerTime(state.displayDuration))
        ZhinGlass(Modifier.widthIn(max = 300.dp).fillMaxWidth().padding(top = 6.dp).height(60.dp), darkSurface = true) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                ZhinAction(Iconsax.IconsaxPrevious, stringResource(Res.string.player_previous_content_description),
                    enabled = !guest, tint = Color.White, iconSize = 27.dp) { scope.launch { audio.skipToPrevious() } }
                ZhinAction(if (playing) Iconsax.IconsaxPause else Iconsax.IconsaxPlay,
                    stringResource(if (playing) Res.string.player_pause_content_description
                        else Res.string.player_play_content_description),
                    Modifier.size(52.dp), tint = Color.White, iconSize = 34.dp) {
                    scope.launch { if (playing) audio.pause() else audio.play() }
                }
                ZhinAction(Iconsax.IconsaxNext, stringResource(Res.string.player_next_content_description),
                    enabled = !guest, tint = Color.White, iconSize = 27.dp) { scope.launch { audio.skipToNext() } }
            }
        }
    }
}
