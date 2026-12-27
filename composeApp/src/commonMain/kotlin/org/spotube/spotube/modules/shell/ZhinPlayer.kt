package org.spotube.spotube.modules.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumSlider
import org.spotube.spotube.core.audioplayer.LoopState
import org.spotube.spotube.core.ui.component.*
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.modules.shell.output.AudioOutputButton
import org.spotube.spotube.resources.iconsax.*
import spotube.composeapp.generated.resources.*

@Composable
internal fun ZhinPlayer(
    state: PlayerUiState, guest: Boolean, position: Float,
    onSeek: (Float) -> Unit, onSeekEnd: () -> Unit, onVolume: (Float) -> Unit,
    close: () -> Unit, menu: () -> Unit, artist: (String) -> Unit, shuffle: () -> Unit,
    previous: () -> Unit, play: () -> Unit, next: () -> Unit, repeat: () -> Unit,
    lyrics: () -> Unit, queue: () -> Unit
) {
    val white = Color.White
    val muted = white.copy(alpha = .8f)
    val bright = Color(0xFFE7A7FF)
    val appearance = LocalZhin.current
    val closeText = stringResource(Res.string.player_collapse_content_description)
    val playing = state.isPlaying || state.isBuffering
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Box(Modifier.fillMaxSize().background(ZhinSky)) {
            AppIcon(Iconsax.IconsaxMusic, null,
                Modifier.align(Alignment.TopCenter).fillMaxWidth(.28f).fillMaxHeight(.48f),
                tint = Color(0xFF9B84BC))
        }
        state.coverModel?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0x66000000), .24f to Color.Transparent, .55f to Color(0x99000000),
            .7f to Color(0xDE030309), 1f to Color(0xFF040308))))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(510.dp)
            .background(Brush.verticalGradient(0f to Color.Transparent, .28f to Color(0x99030307), 1f to Color(0xE604040A))))
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val height = maxHeight
            val short = height < 565.dp
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = 610.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).heightIn(min = height)
                .padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(90.dp, 44.dp).clickable(role = Role.Button, onClickLabel = closeText) {
                    appearance?.feedback()
                    close()
                }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(58.dp, 5.dp).background(muted, CircleShape))
                }
                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(state.title, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp,
                                color = white, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val style = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, color = muted)
                            if (state.artistList.isEmpty()) {
                                Text(state.artists, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                PlayerArtistsText(state.artistList, artist, style, muted)
                            }
                        }
                        PlayerHeartButton()
                        ZhinAction(Iconsax.Iconsax3DotsMore, stringResource(Res.string.player_options_content_description),
                            tint = white, onClick = menu)
                    }
                    Spacer(Modifier.height(if (short) 6.dp else 18.dp))
                    PlayerSeekBar(position, state.bufferedProgress, state.isBuffering,
                        onSeek, onSeekEnd, state.seekDuration.inWholeMilliseconds > 0,
                        stringResource(Res.string.player_seek_label), Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatPlayerTime(state.seekDuration * position.toDouble()), color = muted, fontSize = 12.sp)
                        Text(formatPlayerTime(state.displayDuration), color = muted, fontSize = 12.sp)
                    }
                    Row(Modifier.fillMaxWidth().height(if (short) 68.dp else 94.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        ZhinAction(Iconsax.IconsaxShuffle, stringResource(if (state.isShuffling)
                            Res.string.player_disable_shuffle_content_description else Res.string.player_enable_shuffle_content_description),
                            enabled = !guest, tint = if (state.isShuffling) bright else white, onClick = shuffle)
                        ZhinAction(Iconsax.IconsaxPrevious, stringResource(Res.string.player_previous_content_description),
                            enabled = !guest, tint = white, iconSize = 30.dp, onClick = previous)
                        ZhinAction(if (playing) Iconsax.IconsaxPause else Iconsax.IconsaxPlay,
                            stringResource(if (playing) Res.string.player_pause_content_description
                                else Res.string.player_play_content_description),
                            Modifier.size(60.dp), tint = white, iconSize = 46.dp, onClick = play)
                        ZhinAction(Iconsax.IconsaxNext, stringResource(Res.string.player_next_content_description),
                            enabled = !guest, tint = white, iconSize = 30.dp, onClick = next)
                        ZhinAction(when (state.loopState) {
                            LoopState.NONE -> Iconsax.IconsaxRepeateMusic
                            LoopState.ONE -> Iconsax.IconsaxRepeateOne
                            LoopState.ALL -> Iconsax.IconsaxRepeatMusic
                        }, stringResource(when (state.loopState) {
                            LoopState.NONE -> Res.string.player_loop_mode_none
                            LoopState.ONE -> Res.string.player_loop_mode_one
                            LoopState.ALL -> Res.string.player_loop_mode_all
                        }), enabled = !guest, tint = if (state.loopState == LoopState.NONE) white else bright, onClick = repeat)
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        var restore by remember { mutableFloatStateOf(.65f) }
                        ZhinAction(if (state.volume > 0f) Iconsax.IconsaxVolumeLow else Iconsax.IconsaxVolumeCross,
                            stringResource(if (state.volume > 0f) Res.string.player_mute_content_description
                                else Res.string.player_unmute_content_description), tint = muted) {
                            if (state.volume == 0f) onVolume(restore)
                            else {
                                restore = state.volume
                                onVolume(0f)
                            }
                        }
                        MillenniumSlider(value = state.volume, onValueChange = onVolume,
                            label = stringResource(Res.string.player_volume_label), modifier = Modifier.weight(1f))
                        AppIcon(Iconsax.IconsaxVolumeHigh, null, modifier = Modifier.padding(start = 10.dp).size(20.dp), tint = muted)
                    }
                    Row(Modifier.fillMaxWidth().height(if (short) 48.dp else 68.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        ZhinAction(Iconsax.IconsaxMusic, stringResource(Res.string.player_lyrics), tint = white, onClick = lyrics)
                        AudioOutputButton(Modifier.size(44.dp))
                        ZhinAction(Iconsax.IconsaxMusicFilter, stringResource(Res.string.queue_title), tint = white, onClick = queue)
                    }
                }
            }
        }
    }
}
