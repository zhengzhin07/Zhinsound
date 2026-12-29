package org.spotube.spotube.modules.shell

import compose.icons.FeatherIcons
import compose.icons.feathericons.Image
import compose.icons.feathericons.Video
import org.spotube.spotube.core.audioplayer.QueueEntry
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import org.spotube.spotube.core.ui.image.coverSources
import org.spotube.spotube.core.ui.image.DetailedCover
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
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

internal fun directVisual(url: String?): String? {
    val value = url?.trim() ?: return null
    if (!value.startsWith("https://") || value.any { it.isWhitespace() }) return null
    val host = value.substringAfter("https://").substringBefore('/')
    if ('@' in host || '.' !in host || host.endsWith(".local") || host.lastOrNull()?.isLetter() != true) return null
    val suffix = value.substringBefore('?').substringBefore('#').substringAfterLast('.').lowercase()
    return value.takeIf { suffix in setOf("mp4", "mov", "m4v", "m3u8") }
}

@Composable
internal fun ZhinPlayer(
    state: PlayerUiState, guest: Boolean, position: Float, controlsCovered: Boolean,
    onSeek: (Float) -> Unit, onSeekEnd: () -> Unit, onSeekCancel: () -> Unit, onVolume: (Float) -> Unit,
    close: () -> Unit, menu: () -> Unit, artist: (String) -> Unit, shuffle: () -> Unit,
    previous: () -> Unit, play: () -> Unit, next: () -> Unit, repeat: () -> Unit,
    lyrics: () -> Unit, queue: () -> Unit
) {
    val white = Color.White
    val muted = white.copy(alpha = .8f)
    val appearance = LocalZhin.current
    val controls = if (LocalZhinPlayerSettled.current && LocalZhinPlayerActive.current && !controlsCovered) {
        appearance as? ZhinIslandHost
    } else null
    val closeText = stringResource(Res.string.player_collapse_content_description)
    val playing = state.isPlaying || state.isBuffering
    val covers = remember(state.currentQueueEntry) { state.currentQueueEntry?.coverSources().orEmpty() }
    var fullBleed by rememberSaveable { mutableStateOf(false) }
    val host = appearance as? ZhinVideoHost
    val entry = state.currentQueueEntry
    val visual = remember(entry, host) {
        when (entry) {
            is QueueEntry.StreamingTrack -> directVisual(entry.track.videoUrl) ?: directVisual(entry.track.externalUri)
            is QueueEntry.LocalTrack -> host?.localVisual(entry.url)
            null -> null
        }
    }
    var failed by remember(entry, visual) { mutableStateOf(false) }
    var showVideo by remember(entry, visual) { mutableStateOf(false) }
    val canShow = host != null && !failed && visual != null
    val framed = showVideo || !fullBleed || covers.isEmpty()
    val playerTag = if (LocalZhinPlayerSettled.current && LocalZhinPlayerActive.current)
        Modifier.testTag("zhin-player-expanded") else Modifier
    Box(Modifier.fillMaxSize().then(playerTag).background(ZhinSky)) {
        if (!framed) {
            DetailedCover(covers, Modifier.matchParentSize(), crop = true)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color(0x99000000), .27f to Color.Transparent,
                .55f to Color(0xCA0E0E10), 1f to Color(0xFE0E0E10))))
        } else if (appearance?.reduceTransparency != true) {
            ZhinFlowBackground(state.coverModel, playing && LocalZhinPlayerActive.current, Modifier.matchParentSize())
        }
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val height = maxHeight
            val short = height < 680.dp
            val artSpace = (height - (if (short) 385.dp else 443.dp)).coerceIn(138.dp, 490.dp)
            Column(Modifier.align(Alignment.TopCenter).widthIn(max = 610.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).heightIn(min = height)
                .padding(horizontal = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.padding(top = 6.dp, bottom = 8.dp).size(46.dp, 5.dp).background(muted.copy(.54f), CircleShape))
                Box(Modifier.fillMaxWidth().padding(bottom = if (short) 10.dp else 18.dp),
                    contentAlignment = Alignment.Center) {
                    ZhinGlass(Modifier.align(Alignment.CenterStart), darkSurface = true) {
                        ZhinAction(Iconsax.IconsaxArrowDown4, closeText, tint = white, onClick = close)
                    }
                    Text(stringResource(Res.string.player_now_playing).uppercase(), fontSize = 11.sp, letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Bold, color = white, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("zhin-now-playing-title").padding(horizontal = 52.dp))
                    Box(Modifier.align(Alignment.CenterEnd)) { PlayerHeartButton(glass = true) }
                }
                PlayerSleeve(covers, artSpace, framed, playing, stringResource(Res.string.zhin_tap_cover),
                    change = { if (showVideo) showVideo = false else fullBleed = !fullBleed },
                    back = previous, forward = next, allowSkip = !guest,
                    visual = if (host != null && visual != null && showVideo && controls != null) ({
                        host.Visual(Modifier.fillMaxSize(), visual, state.isPlaying,
                            state.seekDuration.inWholeMilliseconds * position.toDouble() / 1000.0) {
                            failed = true
                            showVideo = false
                        }
                    }) else null)
                Column(Modifier.fillMaxWidth().padding(top = if (short) 13.dp else 21.dp)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(state.title, fontWeight = FontWeight.Bold, fontSize = if (short) 22.sp else 27.sp,
                            lineHeight = if (short) 26.sp else 31.sp, modifier = Modifier.padding(horizontal = 48.dp),
                            color = white, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                        if (canShow) ZhinAction(if (showVideo) FeatherIcons.Image else FeatherIcons.Video,
                            stringResource(if (showVideo) Res.string.zhin_cover else Res.string.zhin_video),
                            Modifier.align(Alignment.CenterStart), tint = white) { showVideo = !showVideo }
                        ZhinAction(Iconsax.Iconsax3DotsMore, stringResource(Res.string.player_options_content_description),
                            Modifier.align(Alignment.CenterEnd), tint = white, onClick = menu)
                    }
                    val style = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, color = muted)
                    if (state.artistList.isEmpty()) {
                        Text(state.artists, style = style, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        PlayerArtistsText(state.artistList, artist, style, muted, Modifier.fillMaxWidth(), TextAlign.Center)
                    }
                    Spacer(Modifier.height(if (short) 4.dp else 10.dp))
                    ZhinSlider(position, onSeek, stringResource(Res.string.player_seek_label), Modifier.fillMaxWidth(),
                        onValueChangeFinished = onSeekEnd, onValueChangeCancelled = onSeekCancel,
                        enabled = state.seekDuration.inWholeMilliseconds > 0,
                        buffered = state.bufferedProgress, height = 6.dp,
                        leading = formatPlayerTime(state.seekDuration * position.toDouble()),
                        trailing = formatPlayerTime(state.displayDuration))
                    ZhinTransport(state, guest, playing, short, shuffle, previous, play, next, repeat,
                        Modifier.padding(vertical = if (short) 8.dp else 16.dp), controls = controls)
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
                    if (controls != null) {
                        controls.PlayerSurface(Modifier.fillMaxWidth().height(54.dp), false, false,
                            listOf(stringResource(Res.string.player_lyrics),
                                stringResource(Res.string.player_audio_output_content_description),
                                stringResource(Res.string.queue_title))) { code ->
                            if (code == 0) lyrics() else if (code == 2) queue()
                        }
                    } else ZhinGlass(Modifier.fillMaxWidth(), darkSurface = true) {
                        Row(Modifier.fillMaxWidth().height(54.dp).padding(horizontal = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            PlayerShortcut(stringResource(Res.string.player_lyrics), Iconsax.IconsaxMusic,
                                Modifier.weight(1f), lyrics)
                            if (appearance is ZhinIslandHost) Spacer(Modifier.size(44.dp))
                            else AudioOutputButton(Modifier.size(44.dp))
                            PlayerShortcut(stringResource(Res.string.queue_title), Iconsax.IconsaxMusicFilter,
                                Modifier.weight(1f), queue)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

/** The center control retains the active queue and delegates to the existing audio engine. */
@Composable
internal fun ZhinTransport(
    state: PlayerUiState, guest: Boolean, playing: Boolean, short: Boolean, shuffle: () -> Unit,
    previous: () -> Unit, play: () -> Unit, next: () -> Unit, repeat: () -> Unit, modifier: Modifier = Modifier,
    controls: ZhinIslandHost? = null
) {
    val diameter = if (short) 60.dp else 70.dp
    if (controls != null) {
        val flags = (if (playing) 1 else 0) + (if (state.isShuffling) 2 else 0) +
            (when (state.loopState) { LoopState.NONE -> 0; LoopState.ONE -> 4; LoopState.ALL -> 8 }) +
            (if (guest) 16 else 0)
        controls.Transport(modifier.fillMaxWidth().height(diameter), flags, listOf(
            stringResource(if (state.isShuffling) Res.string.player_disable_shuffle_content_description
                else Res.string.player_enable_shuffle_content_description),
            stringResource(Res.string.player_previous_content_description),
            stringResource(if (playing) Res.string.player_pause_content_description
                else Res.string.player_play_content_description),
            stringResource(Res.string.player_next_content_description),
            stringResource(when (state.loopState) {
                LoopState.NONE -> Res.string.player_loop_mode_none
                LoopState.ONE -> Res.string.player_loop_mode_one
                LoopState.ALL -> Res.string.player_loop_mode_all
            }))) { index ->
            when (index) {
                0 -> if (!guest) shuffle()
                1 -> if (!guest) previous()
                2 -> play()
                3 -> if (!guest) next()
                4 -> if (!guest) repeat()
            }
        }
        return
    }
    val ocean = LocalZhin.current?.tintedGlass != false
    val accent = if (ocean) Color(0xFF65D8FF) else Color.White
    val inactive = Color.White.copy(.71f)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        ZhinAction(Iconsax.IconsaxShuffle, stringResource(if (state.isShuffling)
            Res.string.player_disable_shuffle_content_description else Res.string.player_enable_shuffle_content_description),
            enabled = !guest, tint = if (state.isShuffling) accent else inactive, onClick = shuffle)
        ZhinAction(Iconsax.IconsaxPrevious, stringResource(Res.string.player_previous_content_description),
            enabled = !guest, tint = Color.White, iconSize = 28.dp, onClick = previous)
        ZhinGlass(Modifier.size(diameter), darkSurface = true) {
            ZhinAction(if (playing) Iconsax.IconsaxPause else Iconsax.IconsaxPlay,
                stringResource(if (playing) Res.string.player_pause_content_description
                    else Res.string.player_play_content_description),
                Modifier.fillMaxSize().background(if (ocean) ZhinAccent.copy(.55f) else Color.Black.copy(.32f), CircleShape),
                tint = Color.White, iconSize = 32.dp, onClick = play)
        }
        ZhinAction(Iconsax.IconsaxNext, stringResource(Res.string.player_next_content_description),
            enabled = !guest, tint = Color.White, iconSize = 28.dp, onClick = next)
        ZhinAction(when (state.loopState) {
            LoopState.NONE -> Iconsax.IconsaxRepeateMusic
            LoopState.ONE -> Iconsax.IconsaxRepeateOne
            LoopState.ALL -> Iconsax.IconsaxRepeatMusic
        }, stringResource(when (state.loopState) {
            LoopState.NONE -> Res.string.player_loop_mode_none
            LoopState.ONE -> Res.string.player_loop_mode_one
            LoopState.ALL -> Res.string.player_loop_mode_all
        }), enabled = !guest, tint = if (state.loopState == LoopState.NONE) inactive else accent,
            onClick = repeat)
    }
}
