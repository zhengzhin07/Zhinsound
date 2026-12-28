// Zhinmusic • SPDX-License-Identifier: AGPL-3.0-or-later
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
import kotlin.time.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.spotube.millennium.composables.MillenniumPullToRefreshBox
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

@Composable
internal fun VietHomeScreen(model: VietHomeViewModel = koinViewModel()) {
    val state by model.state.collectAsStateWithLifecycle()
    val commands = koinInject<NavigationCommands>()
    var tools by rememberSaveable { mutableStateOf(false) }
    LifecycleResumeEffect(model) {
        model.refresh(false)
        onPauseOrDispose { }
    }
    Column(Modifier.fillMaxSize().appBackground()) {
        val moment = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()) }
        Text(stringResource(when (moment.hour) {
            in 5..10 -> Res.string.zhin_greet_morning
            in 11..17 -> Res.string.zhin_greet_afternoon
            else -> Res.string.zhin_greet_evening
        }), color = AppTheme.colors.onSurface.copy(.6f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.statusBarsPadding().padding(start = 16.dp, top = 6.dp))
        ZhinHeading(stringResource(Res.string.nav_home), statusBar = false) {
            ZhinGlass {
                Row {
                    ZhinAction(if (tools) Iconsax.IconsaxCloseSquare else Iconsax.IconsaxFilterSearch,
                        stringResource(Res.string.zhin_filter)) { tools = !tools }
                    ZhinAvatar()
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
                Spacer(Modifier.weight(1f))
                Text(stringResource(Res.string.zhin_sources), color = AppTheme.colors.onSurface,
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(CircleShape).background(ZhinAccent.copy(alpha = .25f))
                        .clickable(role = Role.Button) { commands.navigateTo(Routes.Plugins) }
                        .padding(horizontal = 14.dp, vertical = 12.dp))
            }
        }
        ConnectStatusBanner(onOpenRemote = { commands.navigateTo(Routes.RemoteControl) },
            onOpenJam = { commands.navigateTo(Routes.Jam) })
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
        MillenniumPullToRefreshBox(isRefreshing = state.loading && state.songs.isNotEmpty(),
            onRefresh = { model.refresh() }, modifier = Modifier.fillMaxSize()) {
            VietChartContent(state, model::choose, model::pick)
        }
    }
}

@Composable
private fun shelfName(filter: VietShelf): String = when (filter) {
    VietShelf.Popular -> stringResource(Res.string.zhin_hot)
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
    val highlight = if (isLightAppearance()) Color(0xFF7D268E) else Color(0xFFDEB1FF)
    LaunchedEffect(state.selection) { list.scrollToItem(0) }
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
            item("filters") {
                LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(state.shelves, key = { it.name }) { shelf ->
                        val selected = shelf == state.selection
                        val shape = RoundedCornerShape(24.dp)
                        val chosen = if (isLightAppearance()) Color(0xFF111114) else Color.White
                        val chosenText = if (isLightAppearance()) Color.White else Color(0xFF111114)
                        Box(Modifier.heightIn(min = 44.dp).semantics { this.selected = selected }
                            .clip(shape).clickable(role = Role.Tab) { design?.feedback(); choose(shelf) },
                            contentAlignment = Alignment.Center) {
                            Text(shelfName(shelf), fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                color = if (selected) chosenText else ink.copy(.85f),
                                modifier = Modifier.background(if (selected) chosen else ink.copy(.085f), shape).padding(horizontal = 16.dp, vertical = 9.dp))
                        }
                    }
                }
            }
            item("spotlight") {
                key(state.selection) { ChartSpotlight(state.songs.take(5), state.pending) { pick(it, false) } }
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
            items(state.songs, key = { it.id }) { song ->
                val play = stringResource(Res.string.player_play_content_description)
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(15.dp))
                    .background(if (song.id == state.pending) ZhinAccent.copy(.19f) else Color.Transparent)
                    .clickable(role = Role.Button, onClickLabel = play) { design?.feedback(); pick(song, false) }
                    .padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(song.rank.toString().padStart(2,'0'), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, color = if (song.rank < 4) highlight else ink.copy(.62f),
                        modifier = Modifier.widthIn(min = 33.dp).padding(start = 3.dp, end = 6.dp))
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
            item("source") {
                Text(stringResource(Res.string.zhin_chart_source), fontSize = 12.sp, lineHeight = 18.sp,
                    color = ink.copy(.62f), modifier = Modifier.padding(18.dp))
            }
        }
    }
}

private val moods = listOf(0xFF7134AC, 0xFF31588F, 0xFF8D3566, 0xFF1A6878, 0xFF99512D).map { Color(it) }

@Composable
private fun ChartArtwork(song: ChartSong, modifier: Modifier, radius: Int) {
    Box(modifier.clip(RoundedCornerShape(radius.dp)).background(moods[song.rank % moods.size]),
        contentAlignment = Alignment.Center) {
        AppIcon(Iconsax.IconsaxMusic, null, Modifier.fillMaxSize(.38f), tint = Color.White.copy(.72f))
        song.cover?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

@Composable
private fun ChartSpotlight(songs: List<ChartSong>, pending: String?, onPlay: (ChartSong) -> Unit) {
    val pager = rememberPagerState { songs.size }
    val design = LocalZhin.current
    val playLabel = stringResource(Res.string.player_play_content_description)
    HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().padding(top = 9.dp),
        contentPadding = PaddingValues(horizontal = 16.dp), pageSpacing = 10.dp, key = { songs[it].id }) { page ->
        val song = songs[page]
        val color = moods[page % moods.size]
        val shape = RoundedCornerShape(25.dp)
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 214.dp)
            .graphicsLayer {
                if (design?.reduceMotion != true) {
                    val distance = ((pager.currentPage - page) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                    scaleY = 1f - distance * .07f
                }
            }.clip(shape).background(Brush.linearGradient(listOf(color, Color(0xFF141423))))
            .border(.8.dp, Color.White.copy(.2f), shape)
            .clickable(role = Role.Button, onClickLabel = playLabel) { design?.feedback(); onPlay(song) }) {
            val width = maxWidth
            val square = (width * .42f).coerceIn(94.dp, 190.dp)
            if (design?.reduceTransparency != true) song.cover?.let {
                AsyncImage(it, null, Modifier.matchParentSize().alpha(.66f).blur(35.dp), contentScale = ContentScale.Crop)
            }
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                0f to Color(0xCE100B20), .49f to Color(0x8E150C21), 1f to Color.Transparent)))
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 18.dp).size(square)) {
                Canvas(Modifier.matchParentSize().offset(x = square * .26f)) {
                    val half = size.minDimension / 2
                    drawCircle(Brush.sweepGradient(listOf(Color(0xFF090910), Color(0xFF484854),
                        Color(0xFF101019), Color(0xFF373746), Color(0xFF090910))))
                    repeat(14) { n ->
                        drawCircle(Color.White.copy(.10f), radius = half * (.42f + n * .041f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = .6.dp.toPx()))
                    }
                    drawCircle(color, half * .29f)
                }
                ChartArtwork(song, Modifier.fillMaxSize().rotate(5f)
                    .shadow(15.dp, RoundedCornerShape(15.dp)), 15)
            }
            Column(Modifier.width(width - square - 23.dp).heightIn(min = 214.dp)
                .padding(start = 18.dp, end = 6.dp, top = 19.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ZhinBars(Color(0xFFE9C9FF), Modifier.size(16.dp), song.id == pending)
                    Text(stringResource(Res.string.zhin_lead), fontSize = 11.sp, letterSpacing = 1.25.sp,
                        fontWeight = FontWeight.Bold, color = Color(0xFFF6DFFF), maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(song.title, fontSize = if (width < 338.dp) 22.sp else 25.sp,
                        lineHeight = 29.sp, fontWeight = FontWeight.Bold, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, color = Color.White)
                    Text(song.artist, fontSize = 14.sp, lineHeight = 18.sp, color = Color.White.copy(.84f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(Modifier.background(Color.White, CircleShape).padding(horizontal = 17.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (pending == song.id) ZhinBars(Color.Black, Modifier.size(18.dp))
                    else AppIcon(Iconsax.IconsaxPlay, null, Modifier.size(18.dp), tint = Color(0xFF160F21))
                    Text(playLabel, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = Color(0xFF160F21), fontWeight = FontWeight.Bold)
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
