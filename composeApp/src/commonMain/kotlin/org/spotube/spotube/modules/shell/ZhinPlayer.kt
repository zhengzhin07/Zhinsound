package org.spotube.spotube.modules.shell

import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import org.spotube.spotube.core.ui.image.coverSources
import org.spotube.spotube.core.ui.image.DetailedCover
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
    val covers = remember(state.currentQueueEntry) { state.currentQueueEntry?.coverSources().orEmpty() }
    var fullBleed by rememberSaveable { mutableStateOf(false) }
    val framed = !fullBleed || covers.isEmpty()
    Box(Modifier.fillMaxSize().background(ZhinSky)) {
        if (!framed) {
            DetailedCover(covers, Modifier.matchParentSize(), crop = true)
        } else if (appearance?.reduceTransparency != true) {
            AsyncImage(state.coverModel, null, Modifier.matchParentSize().blur(36.dp), contentScale = ContentScale.Crop)
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0x99080516), .27f to if (framed) Color(0x6005090F) else Color.Transparent,
            .55f to Color(0xCA100C1A), 1f to Color(0xFE08070D))))
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val height = maxHeight
            val short = height < 680.dp
            val artSpace = (height - (if (short) 349.dp else 393.dp)).coerceIn(138.dp, 490.dp)
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = 610.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).heightIn(min = height)
                .padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(100.dp, 35.dp).clickable(role = Role.Button, onClickLabel = closeText) {
                    appearance?.feedback()
                    close()
                }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(52.dp, 5.dp).background(muted, CircleShape))
                }
                PlayerSleeve(covers, artSpace, framed, playing, stringResource(Res.string.zhin_tap_cover),
                    change = { fullBleed = !fullBleed },
                    back = previous, forward = next, allowSkip = !guest)
                Column(Modifier.fillMaxWidth().padding(top = if (short) 13.dp else 21.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(state.title, fontWeight = FontWeight.Bold, fontSize = if (short) 22.sp else 25.sp, lineHeight = if (short) 26.sp else 30.sp,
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
                    Spacer(Modifier.height(if (short) 4.dp else 10.dp))
                    PlayerSeekBar(position, state.bufferedProgress, state.isBuffering,
                        onSeek, onSeekEnd, state.seekDuration.inWholeMilliseconds > 0,
                        stringResource(Res.string.player_seek_label), Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatPlayerTime(state.seekDuration * position.toDouble()), color = muted, fontSize = 12.sp)
                        Text(formatPlayerTime(state.displayDuration), color = muted, fontSize = 12.sp)
                    }
                    Row(Modifier.fillMaxWidth().height(if (short) 72.dp else 90.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        ZhinAction(Iconsax.IconsaxShuffle, stringResource(if (state.isShuffling)
                            Res.string.player_disable_shuffle_content_description else Res.string.player_enable_shuffle_content_description),
                            enabled = !guest, tint = if (state.isShuffling) bright else white, onClick = shuffle)
                        ZhinAction(Iconsax.IconsaxPrevious, stringResource(Res.string.player_previous_content_description),
                            enabled = !guest, tint = white, iconSize = 30.dp, onClick = previous)
                        ZhinAction(if (playing) Iconsax.IconsaxPause else Iconsax.IconsaxPlay,
                            stringResource(if (playing) Res.string.player_pause_content_description
                                else Res.string.player_play_content_description),
                            Modifier.size(if (short) 60.dp else 68.dp)
                                .shadow(16.dp, CircleShape).background(white, CircleShape),
                            tint = Color(0xFF100D18), iconSize = 32.dp, onClick = play)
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
                    Spacer(Modifier.height(if (short) 3.dp else 10.dp))
                    Row(Modifier.fillMaxWidth().height(54.dp)
                        .background(white.copy(.11f), CircleShape).padding(horizontal = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        PlayerShortcut(stringResource(Res.string.player_lyrics), Iconsax.IconsaxMusic,
                            Modifier.weight(1f), lyrics)
                        AudioOutputButton(Modifier.size(44.dp))
                        PlayerShortcut(stringResource(Res.string.queue_title), Iconsax.IconsaxMusicFilter,
                            Modifier.weight(1f), queue)
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}
