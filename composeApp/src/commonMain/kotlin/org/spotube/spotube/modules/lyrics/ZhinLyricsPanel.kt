// Zhinmusic • SPDX-License-Identifier: AGPL-3.0-or-later
// Timing and attribution remain with Spotube's AGPL lyric renderer.
// UI reference: Sweet Lyrics iOS, https://github.com/Sppqq/sweet-lyrics-ios
package org.spotube.spotube.modules.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.isLightAppearance
import org.spotube.spotube.modules.shell.PlayerSeekBar
import org.spotube.spotube.modules.shell.formatPlayerTime
import org.spotube.spotube.modules.shell.rememberPlayerUiState
import org.spotube.spotube.resources.iconsax.*
import spotube.composeapp.generated.resources.*

@Composable
internal fun ZhinLyricsPanel(
    ui: LyricsUiState, model: LyricsViewModel, modifier: Modifier,
    close: () -> Unit, options: () -> Unit
) {
    val light = isLightAppearance()
    val ink = AppTheme.colors.onSurface
    val canvas = if (light) Color(0xFFF9F7FF) else Color(0xFF0B0715)
    Box(modifier.fillMaxSize().appBackground()) {
        if (ui.settings.dynamicBackground && LocalZhin.current?.reduceTransparency != true) {
            AsyncImage(ui.coverUrl, null, Modifier.matchParentSize().blur(40.dp), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                listOf(canvas.copy(.78f), canvas.copy(.62f), canvas.copy(.92f)))))
        }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                ZhinAction(Iconsax.IconsaxArrowDown4, stringResource(Res.string.common_close), onClick = close)
                AsyncImage(ui.coverUrl, null, Modifier.size(46.dp).clip(RoundedCornerShape(11.dp))
                    .background(ink.copy(.12f)), contentScale = ContentScale.Crop)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(ui.trackTitle, color = ink, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ui.trackArtists, color = ink.copy(.75f), fontSize = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                ZhinGlass { ZhinAction(Iconsax.IconsaxSetting2, stringResource(Res.string.lyrics_options), onClick = options) }
            }
            Column(Modifier.weight(1f).widthIn(max = 680.dp).fillMaxWidth()) {
                LyricsBody(ui, model)
            }
            LyricsControls()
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
    var drag by remember(state.currentQueueEntry) { mutableStateOf<Float?>(null) }
    val position = drag ?: state.progress
    val ink = AppTheme.colors.onSurface
    Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(formatPlayerTime(state.seekDuration * position.toDouble()), color = ink.copy(.8f), fontSize = 12.sp)
            PlayerSeekBar(position, state.bufferedProgress, state.isBuffering, { drag = it }, {
                val target = drag
                drag = null
                if (target != null) scope.launch { audio.seekTo(state.seekDuration * target.toDouble()) }
            }, state.seekDuration.inWholeMilliseconds > 0 && role != JamRole.Guest,
                stringResource(Res.string.player_seek_label), Modifier.weight(1f))
            Text(formatPlayerTime(state.displayDuration), color = ink.copy(.8f), fontSize = 12.sp)
        }
        ZhinGlass(Modifier.widthIn(max = 268.dp).fillMaxWidth().height(58.dp)) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                ZhinAction(Iconsax.IconsaxPrevious, stringResource(Res.string.player_previous_content_description),
                    enabled = role != JamRole.Guest) { scope.launch { audio.skipToPrevious() } }
                ZhinAction(if (playing) Iconsax.IconsaxPause else Iconsax.IconsaxPlay,
                    stringResource(if (playing) Res.string.player_pause_content_description else Res.string.player_play_content_description),
                    Modifier.size(48.dp).background(ink, CircleShape),
                    tint = if (isLightAppearance()) Color.White else Color.Black) {
                    scope.launch { if (playing) audio.pause() else audio.play() }
                }
                ZhinAction(Iconsax.IconsaxNext, stringResource(Res.string.player_next_content_description),
                    enabled = role != JamRole.Guest) { scope.launch { audio.skipToNext() } }
            }
        }
    }
}
