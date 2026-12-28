package org.spotube.spotube.modules.shell

import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import org.spotube.spotube.core.ui.image.coverSources
import org.spotube.spotube.core.ui.image.DetailedCover
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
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
    val bright = Color(0xFFD6B0FA)
    val appearance = LocalZhin.current
    val closeText = stringResource(Res.string.player_collapse_content_description)
    val playing = state.isPlaying || state.isBuffering
    val covers = remember(state.currentQueueEntry) { state.currentQueueEntry?.coverSources().orEmpty() }
    var fullBleed by rememberSaveable { mutableStateOf(false) }
    val framed = !fullBleed || covers.isEmpty()
    Box(Modifier.fillMaxSize().background(ZhinSky)) {
        if (!framed) {
            DetailedCover(covers, Modifier.matchParentSize(), crop = true)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color(0x99000000), .27f to Color.Transparent,
                .55f to Color(0xCA0E0E10), 1f to Color(0xFE0E0E10))))
        } else if (appearance?.reduceTransparency != true) {
            ZhinFlowBackground(state.coverModel, playing, Modifier.matchParentSize())
        }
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
                    ZhinSlider(position, onSeek, stringResource(Res.string.player_seek_label), Modifier.fillMaxWidth(),
                        onValueChangeFinished = onSeekEnd,
                        enabled = state.seekDuration.inWholeMilliseconds > 0,
                        buffered = state.bufferedProgress,
                        leading = formatPlayerTime(state.seekDuration * position.toDouble()),
                        trailing = formatPlayerTime(state.displayDuration))
                    ZhinTransport(state, guest, playing, short, shuffle, previous, play, next, repeat,
                        Modifier.padding(vertical = if (short) 8.dp else 16.dp))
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
                        ZhinSlider(state.volume, onVolume, stringResource(Res.string.player_volume_label),
                            Modifier.weight(1f), height = 10.dp)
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

/** Shuffle and repeat on dim squircles around one white capsule, as in YesPlayMusic. */
@Composable
internal fun ZhinTransport(
    state: PlayerUiState, guest: Boolean, playing: Boolean, short: Boolean, shuffle: () -> Unit,
    previous: () -> Unit, play: () -> Unit, next: () -> Unit, repeat: () -> Unit, modifier: Modifier = Modifier
) {
    val height = if (short) 56.dp else 64.dp
    val side = Modifier.size(48.dp).background(Color.White.copy(.13f), RoundedCornerShape(17.dp))
    val accent = Color(0xFFD6B0FA)
    val dark = Color(0xFF111114)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ZhinAction(Iconsax.IconsaxShuffle, stringResource(if (state.isShuffling)
            Res.string.player_disable_shuffle_content_description else Res.string.player_enable_shuffle_content_description),
            side, enabled = !guest, tint = if (state.isShuffling) accent else Color.White, onClick = shuffle)
        Row(Modifier.weight(1f).height(height).background(Color.White, RoundedCornerShape(24.dp)),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
            ZhinAction(Iconsax.IconsaxPrevious, stringResource(Res.string.player_previous_content_description),
                enabled = !guest, tint = dark, iconSize = 29.dp, onClick = previous)
            ZhinAction(if (playing) Iconsax.IconsaxPause else Iconsax.IconsaxPlay,
                stringResource(if (playing) Res.string.player_pause_content_description
                    else Res.string.player_play_content_description),
                Modifier.size(56.dp), tint = dark, iconSize = 36.dp, onClick = play)
            ZhinAction(Iconsax.IconsaxNext, stringResource(Res.string.player_next_content_description),
                enabled = !guest, tint = dark, iconSize = 29.dp, onClick = next)
        }
        ZhinAction(when (state.loopState) {
            LoopState.NONE -> Iconsax.IconsaxRepeateMusic
            LoopState.ONE -> Iconsax.IconsaxRepeateOne
            LoopState.ALL -> Iconsax.IconsaxRepeatMusic
        }, stringResource(when (state.loopState) {
            LoopState.NONE -> Res.string.player_loop_mode_none
            LoopState.ONE -> Res.string.player_loop_mode_one
            LoopState.ALL -> Res.string.player_loop_mode_all
        }), side, enabled = !guest, tint = if (state.loopState == LoopState.NONE) Color.White else accent,
            onClick = repeat)
    }
}
