// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.ui.component.*
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.isLightAppearance
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.modules.shell.ConnectStatusBanner
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import org.spotube.spotube.resources.iconsax.*
import spotube.composeapp.generated.resources.*
import kotlin.math.absoluteValue

internal val LocalReviewSong = staticCompositionLocalOf<ChartSong?> { null }
internal val LocalReviewZing =
    staticCompositionLocalOf<kotlinx.coroutines.flow.MutableStateFlow<List<ChartSong>>?> { null }

@Composable
internal fun VietHomeScreen(model: VietHomeViewModel = koinViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val fixture = LocalReviewSong.current
    val expand = LocalZhinExpand.current
    val commands = koinInject<NavigationCommands>()
    var tools by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(model) {
        model.refresh(false)
        onPauseOrDispose { }
    }
    Column(Modifier.fillMaxSize().appBackground()) {
        val design = LocalZhin.current
        val settingsLabel = stringResource(Res.string.settings_screen_title)
        BoxWithConstraints(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
            val narrow = maxWidth < 350.dp
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(13.dp))
                    .clickable(role = Role.Button, onClickLabel = settingsLabel) {
                        design?.feedback()
                        commands.navigateTo(Routes.Settings)
                    }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Image(painterResource(Res.drawable.zhin_mark), null,
                        Modifier.size(37.dp).clip(RoundedCornerShape(11.dp)))
                    Text("Zhinsound", fontSize = if (narrow && tools) 16.sp else 25.sp, lineHeight = 30.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = (-.8).sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, color = AppTheme.colors.onSurface,
                        modifier = Modifier.semantics { heading() })
                }
                if (design is ZhinIslandHost) {
                    design.Island(Modifier.width(if (narrow && !tools) 52.dp else 156.dp).height(50.dp),
                        true, if (tools) 1 else 0,
                        listOf(stringResource(Res.string.zhin_glass_tint), stringResource(Res.string.zhin_glass_clear),
                            stringResource(if (tools) Res.string.common_close else Res.string.zhin_glass_options)),
                        isLightAppearance()) { tools = !tools }
                } else {
                    ZhinGlass {
                        ZhinAction(if (tools) Iconsax.IconsaxCloseSquare else Iconsax.IconsaxFilterSearch,
                            stringResource(Res.string.zhin_filter)) { tools = !tools }
                    }
                }
            }
        }
        if (tools) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                ZhinAction(Iconsax.IconsaxMirrorScreenRegular, stringResource(Res.string.devices_title)) {
                    commands.navigateTo(Routes.Devices)
                }
                ZhinAction(Iconsax.IconsaxSoundTwotone, stringResource(Res.string.jam_screen_title)) {
                    commands.navigateTo(Routes.Jam)
                }
                ZhinAction(Iconsax.IconsaxRefreshRight, stringResource(Res.string.zhin_refresh)) {
                    model.refresh()
                    tools = false
                }
                ZhinAvatar()

            }
        }
        ConnectStatusBanner(onOpenRemote = { commands.navigateTo(Routes.RemoteControl) },
            onOpenJam = { commands.navigateTo(Routes.Jam) })
        state.songs.firstOrNull { it.id == state.pending }?.let { pending ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ZhinBars(glassAccent(), Modifier.size(17.dp))
                Text(stringResource(Res.string.common_loading) + " " + pending.title, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, color = AppTheme.colors.onSurface,
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        state.notice?.let { reason ->
            val message = when (reason) {
                ChartNotice.Offline -> Res.string.zhin_offline
                ChartNotice.Unavailable -> Res.string.zhin_unavailable
                ChartNotice.NoMatch -> Res.string.zhin_no_match
                ChartNotice.Blocked -> Res.string.zhin_blocked
                ChartNotice.PlaybackError -> Res.string.zhin_play_error
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                .fillMaxWidth().background(AppTheme.colors.onSurface.copy(alpha = .10f), RoundedCornerShape(16.dp))
                .padding(start = 14.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(message), color = AppTheme.colors.onSurface,
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                    fontSize = 14.sp, lineHeight = 19.sp)
                if (reason == ChartNotice.Offline || reason == ChartNotice.Unavailable) {
                    ZhinAction(Iconsax.IconsaxRefreshRight, stringResource(Res.string.common_retry)) { model.refresh() }
                }
                if (state.songs.isNotEmpty()) ZhinAction(Iconsax.IconsaxCloseSquare,
                    stringResource(Res.string.common_close), onClick = model::dismiss)
            }
        }
        ZhinRefresh(refreshing = state.loading && state.songs.isNotEmpty(),
            onRefresh = { model.refresh() }) {
            val visible = if (fixture == null) state else state.copy(loading = false, songs = listOf(fixture))
            VietChartContent(visible, model::choose) { song, enqueue ->
                model.pick(song, enqueue, lookupCatalog = fixture == null, onResume = expand)
            }
        }
    }
}

@Composable
private fun shelfName(filter: VietShelf): String = when (filter) {
    VietShelf.Popular -> stringResource(Res.string.zhin_hot)
    VietShelf.Zing -> "Zing MP3"
    VietShelf.Recent -> stringResource(Res.string.zhin_new)
    VietShelf.Pop -> "Pop"
    VietShelf.Rap -> "Hip-Hop"
    VietShelf.Soul -> "R&B"
}

@Composable
internal fun VietChartContent(
    state: VietHomeState, choose: (VietShelf) -> Unit, pick: (ChartSong, Boolean) -> Unit
) {
    val list = rememberLazyListState()
    val ink = AppTheme.colors.onSurface
    val design = LocalZhin.current
    val highlight = glassAccent()
    val probe = LocalReviewZing.current
    LaunchedEffect(state.selection, probe, state.shelves) {
        if (probe != null && VietShelf.Zing in state.shelves) {
            if (state.selection != VietShelf.Zing) {
                choose(VietShelf.Zing)
            } else if (state.songs.isNotEmpty()) {
                list.scrollToItem(if (state.discoveries.isEmpty()) 1 else 2)
                probe.value = state.songs
            }
        } else list.scrollToItem(0)
    }
    LazyColumn(Modifier.fillMaxSize(), state = list,
        contentPadding = PaddingValues(bottom = LocalAppShellBottomInset.current + 32.dp)) {
        if (state.loading && state.songs.isEmpty()) {
            item {
                Column(Modifier.padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(Res.string.zhin_ready), color = ink.copy(alpha = .8f))
                    Box(Modifier.fillMaxWidth().height(220.dp).background(ink.copy(.09f), RoundedCornerShape(24.dp)))
                    repeat(4) { Box(Modifier.fillMaxWidth().height(64.dp).background(ink.copy(.06f), RoundedCornerShape(15.dp))) }
                }
            }
        }
        if (state.songs.isNotEmpty()) {
            item("spotlight") {
                key(state.selection) { ChartSpotlight(state.highlights, state.pending, state.playingId) { pick(it, false) } }
            }
            if (state.discoveries.isNotEmpty()) {
                item("discoveries") {
                    Text(stringResource(Res.string.zhin_discover_more), fontWeight = FontWeight.Bold, fontSize = 22.sp,
                        lineHeight = 28.sp, color = ink, modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 12.dp)
                            .semantics { heading() })
                    LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(state.discoveries, key = { it.id }) { song ->
                            Column(Modifier.width(146.dp).clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.Button) { design?.feedback(); pick(song, false) }.padding(bottom = 12.dp)) {
                                Box {
                                    ChartArtwork(song, Modifier.size(146.dp), 17)
                                    if (song.id == state.pending) ZhinBars(Color.White,
                                        Modifier.align(Alignment.BottomEnd).padding(8.dp).size(36.dp)
                                            .background(Color.Black.copy(.7f), CircleShape).padding(8.dp))
                                }
                                Text(song.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ink,
                                    modifier = Modifier.padding(top = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist, fontSize = 13.sp, color = ink.copy(.72f), modifier = Modifier.padding(top = 3.dp),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            item("filters") {
                LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(state.shelves, key = { it.name }) { shelf ->
                        val selected = shelf == state.selection
                        val shape = RoundedCornerShape(24.dp)
                        val chosenText = if (isLightAppearance()) Color.White else Color(0xFF111114)
                        Box(Modifier.heightIn(min = 44.dp).semantics { this.selected = selected }
                            .clip(shape).clickable(role = Role.Tab) { design?.feedback(); choose(shelf) },
                            contentAlignment = Alignment.Center) {
                            Text(shelfName(shelf), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                color = if (selected) chosenText else ink.copy(.85f),
                                modifier = Modifier.zhinLens(selected).padding(horizontal = 16.dp, vertical = 9.dp))
                        }
                    }
                }
            }
            item("heading") {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 11.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(if (state.selection == VietShelf.Recent) Res.string.zhin_new
                        else Res.string.zhin_chart), color = ink, fontWeight = FontWeight.Bold,
                        fontSize = 23.sp, lineHeight = 28.sp, modifier = Modifier.weight(1f).semantics { heading() })
                    Text(state.songs.size.toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = highlight,
                        modifier = Modifier.background(highlight.copy(.12f), CircleShape).padding(horizontal = 11.dp, vertical = 5.dp))
                }
            }
            item("source") {
                val source = when {
                    state.selection != VietShelf.Zing -> Res.string.zhin_chart_source
                    state.songs.firstOrNull()?.bundledChart == true -> Res.string.zhin_zing_saved
                    else -> Res.string.zhin_zing_source
                }
                Text(stringResource(source), fontSize = 12.sp, lineHeight = 17.sp,
                    color = ink.copy(.72f), modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp))
            }
            items(state.songs, key = { it.id }) { song ->
                val play = stringResource(if (song.id == state.playingId) Res.string.player_pause_content_description else Res.string.player_play_content_description)
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(15.dp))
                    .background(if (song.id == state.pending) ZhinAccent.copy(.19f) else Color.Transparent)
                    .clickable(role = Role.Button, onClickLabel = play) { design?.feedback(); pick(song, false) }
                    .padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(song.sourceRank.toString().padStart(2,'0'), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, color = if (song.sourceRank < 4) highlight else ink.copy(.62f),
                        modifier = Modifier.widthIn(min = 40.dp).padding(start = 3.dp, end = 6.dp))
                    ChartArtwork(song, Modifier.size(55.dp), 12)
                    Column(Modifier.padding(start = 12.dp, end = 3.dp).weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(song.title, color = ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song.artist, color = ink.copy(alpha = .68f), fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (song.id == state.pending) {
                        ZhinBars(highlight, Modifier.size(44.dp).padding(12.dp))
                    } else {
                        ZhinAction(if (state.acknowledged == song.id) Iconsax.IconsaxCheckCircle else Iconsax.IconsaxAdd,
                            stringResource(Res.string.player_add_to_queue_content_description),
                            tint = ink.copy(.8f), iconSize = 21.dp) { pick(song, true) }
                    }
                }
            }

        }
    }
}

private val moods = listOf(0xFF7134AC, 0xFF31588F, 0xFF8D3566, 0xFF1A6878, 0xFF99512D).map { Color(it) }

@Composable
private fun ChartArtwork(song: ChartSong, modifier: Modifier, radius: Int) {
    val track = remember(song) { song.asChartTrack() }
    Box(modifier.prepareSong(track, priority = if (radius == 29) 0 else 1)
        .clip(RoundedCornerShape(radius.dp)).background(moods[song.rank % moods.size]),
        contentAlignment = Alignment.Center) {
        AppIcon(Iconsax.IconsaxMusic, null, Modifier.fillMaxSize(.38f), tint = Color.White.copy(.72f))
        song.cover?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

@Composable
private fun ChartSpotlight(songs: List<ChartSong>, pending: String?, playingId: String?, onPlay: (ChartSong) -> Unit) {
    val pager = rememberPagerState { songs.size }
    val design = LocalZhin.current
    HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
        contentPadding = PaddingValues(horizontal = 16.dp), pageSpacing = 10.dp, key = { songs[it].id }) { page ->
        val song = songs[page]
        val active = playingId == song.id
        val playLabel = stringResource(if (active) Res.string.player_pause_content_description else Res.string.player_play_content_description)
        val shape = RoundedCornerShape(29.dp)
        BoxWithConstraints(Modifier.fillMaxWidth().graphicsLayer {
            if (design?.reduceMotion != true) {
                val distance = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                scaleY = 1f - distance * .07f
            }
        }.clip(shape).border(.85.dp, Color.White.copy(.22f), shape)
            .testTag("zhin-featured-play")
            .clickable(role = Role.Button, onClickLabel = playLabel) { design?.feedback(); onPlay(song) }) {
            val height = ((maxWidth + 32.dp) * .75f).coerceIn(204.dp, 335.dp)
            val narrow = maxWidth < 325.dp
            ChartArtwork(song, Modifier.fillMaxWidth().height(height), 29)
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color.Transparent, .35f to Color.Black.copy(.12f),
                .70f to Color.Black.copy(.70f), 1f to Color.Black.copy(.94f))))
            Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(if (narrow) 16.dp else 20.dp),
                verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ZhinBars(Color.White, Modifier.size(15.dp), active || song.id == pending)
                        Text(stringResource(Res.string.zhin_lead), fontSize = 11.sp, letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(song.title, fontSize = if (narrow) 24.sp else 30.sp,
                        lineHeight = if (narrow) 28.sp else 34.sp, fontWeight = FontWeight.Bold, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, color = Color.White)
                    Text(song.artist, fontSize = 15.sp, lineHeight = 19.sp, color = Color.White.copy(.88f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                ZhinGlass(Modifier.size(56.dp).testTag("zhin-play-button")
                    .clickable(role = Role.Button, onClickLabel = playLabel) {
                        design?.feedback()
                        onPlay(song)
                    }, darkSurface = true) {
                    Box(Modifier.fillMaxSize().background(if (design?.tintedGlass != false)
                        ZhinAccent.copy(.56f) else Color.Black.copy(.30f)), contentAlignment = Alignment.Center) {
                        if (pending == song.id) ZhinBars(Color.White, Modifier.size(21.dp))
                        else AppIcon(if (active) Iconsax.IconsaxPause else Iconsax.IconsaxPlay, null, Modifier.size(25.dp), tint = Color.White)
                    }
                }
            }
        }
    }
    if (songs.size > 1) Row(Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
        repeat(songs.size) { index ->
            val current = index == pager.currentPage
            Box(Modifier.size(if (current) 20.dp else 6.dp, 5.dp).background(
                if (current) AppTheme.colors.onSurface.copy(.92f) else AppTheme.colors.onSurface.copy(.24f), CircleShape))
        }
    }
}
