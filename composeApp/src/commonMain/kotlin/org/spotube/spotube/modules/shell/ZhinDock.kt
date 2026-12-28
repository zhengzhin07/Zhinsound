package org.spotube.spotube.modules.shell

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.lerp
import org.spotube.spotube.core.ui.theming.isLightAppearance
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.spotube.spotube.NavigationItem
import org.spotube.spotube.bottombarTabs
import org.spotube.spotube.core.audioplayer.crossfade.NowPlayingDisplay
import org.spotube.spotube.core.navigation.*
import org.spotube.spotube.core.ui.component.*
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.resources.iconsax.*
import spotube.composeapp.generated.resources.*

internal val LocalDockProgress = compositionLocalOf { 0f }

@Composable
internal fun AppShellViewModel.dockState(): CompactChromeUiState {
    val chrome by compactChromeUiState.collectAsState()
    if (LocalZhin.current == null) return chrome
    val track by koinInject<NowPlayingDisplay>().entry.collectAsState()
    return if (track == null) chrome.copy(hideFloatingPlayer = true, collapsed = false) else chrome
}

internal class DockScrollConnection(
    private val threshold: Float,
    private val onChange: (Boolean) -> Unit
) : NestedScrollConnection {
    private val travel = DockTravel(threshold, onChange)
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || consumed.y == 0f) return Offset.Zero
        travel.consume(consumed.y)
        return Offset.Zero
    }
}

@Composable
internal fun ZhinTabs(
    navigator: Navigator, navigationState: NavigationState, modifier: Modifier,
    badge: @Composable () -> Unit
) {
    val fraction = LocalDockProgress.current
    val design = LocalZhin.current
    val light = isLightAppearance()
    val shell = LocalAppShellViewModel.current
    val items = bottombarTabs.filterIsInstance<NavigationItem.Tab<*>>().filter { it.route != Routes.Settings }
        .sortedBy { when (it.route) { Routes.Home -> 0; Routes.Library -> 1; else -> 2 } }
    @Composable fun tab(item: NavigationItem.Tab<*>, target: Modifier) {
        val selected = item.route == navigationState.topLevelRoute
        Box(target, contentAlignment = Alignment.Center) {
            ZhinAction(item.icon, stringResource(item.title),
                Modifier.fillMaxSize().clip(CircleShape)
                    .background(if (selected) ZhinAccent.copy(alpha = 0.24f) else Color.Transparent),
                active = selected, tint = if (!selected) AppTheme.colors.onSurface else glassAccent()
            ) {
                shell?.setCollapsed(false)
                navigator.navigate(item.route)
            }
            if (item.route == Routes.Library) Box(Modifier.align(Alignment.TopEnd)) { badge() }
        }
    }
    Box(modifier.navigationBarsPadding().height(68.dp).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center) dock@{
        if (fraction < 0.5f) {
            val selectedIndex = items.indexOfFirst { it.route == navigationState.topLevelRoute }
            if (design is ZhinIslandHost && items.size == 3) {
                Box(Modifier.widthIn(max = 360.dp).fillMaxWidth(.96f - .28f * fraction).height(64.dp)) {
                    design.Island(Modifier.fillMaxSize(), false, selectedIndex,
                        listOf(stringResource(items[0].title), stringResource(items[1].title), stringResource(items[2].title)),
                        light) { index ->
                        items.getOrNull(index)?.let {
                            shell?.setCollapsed(false)
                            navigator.navigate(it.route)
                        }
                    }
                    Box(Modifier.align(Alignment.TopEnd).offset(y = (-4).dp).padding(end = 90.dp)) { badge() }
                }
                return@dock
            }
            val cursor by animateFloatAsState(selectedIndex.coerceAtLeast(0).toFloat(),
                if (design?.reduceMotion == true) snap() else spring(dampingRatio = .81f, stiffness = 430f))
            ZhinGlass(Modifier.widthIn(max = 360.dp).fillMaxWidth(.96f - .28f * fraction).height(60.dp)) {
                BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp)) {
                    val tabWidth = maxWidth / items.size
                    if (selectedIndex >= 0) {
                        Box(Modifier.offset(x = tabWidth * cursor).width(tabWidth).fillMaxHeight()
                            .background(Brush.linearGradient(listOf(
                                Color(0xFF43B7FA).copy(.55f), Color(0xFF1479CC).copy(.30f))), CircleShape))
                    }
                    Row(Modifier.fillMaxSize()) {
                        items.forEachIndexed { index, item ->
                            val current = index == selectedIndex
                            val tint = when {
                                current && !light -> Color.White
                                current -> Color(0xFF0C3466)
                                else -> AppTheme.colors.onSurface.copy(.81f)
                            }
                            Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                                .semantics { selected = current }
                                .clickable(role = Role.Tab) {
                                    design?.feedback()
                                    shell?.setCollapsed(false)
                                    navigator.navigate(item.route)
                                }, contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    AppIcon(item.icon, null, Modifier.size(21.dp), tint = tint)
                                    Text(stringResource(item.title), color = tint, fontSize = 11.sp, lineHeight = 14.sp,
                                        fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (item.route == Routes.Library) Box(Modifier.align(Alignment.TopEnd)) { badge() }
                            }
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                items.filter { it.route == Routes.Home || it.route == Routes.Search }.forEach {
                    ZhinGlass(Modifier.size(52.dp)) { tab(it, Modifier.fillMaxSize()) }
                }
            }
        }
    }
}

@Composable
internal fun ZhinMiniPlayer(
    state: PlayerUiState, modifier: Modifier, canSkip: Boolean, onToggle: () -> Unit, onNext: () -> Unit,
    onPrevious: (() -> Unit)? = null,
    elapsed: () -> Float = { state.progress },
    buffered: () -> Float = { state.bufferedProgress }
) {
    val tight = LocalDockProgress.current > 0.45f
    val playing = state.isPlaying || state.isBuffering
    val ink = AppTheme.colors.onSurface
    val progress = LocalDockProgress.current.coerceIn(0f, 1f)
    val artSize = lerp(43.dp, 36.dp, progress)
    val accent = glassAccent()
    val design = LocalZhin.current
    if (design is ZhinMiniHost) {
        val expand = LocalZhinExpand.current
        design.Mini(modifier.fillMaxWidth().height(56.dp), state.title, state.artists,
            state.coverModel, playing, tight, isLightAppearance(), canSkip,
            stringResource(if (playing) Res.string.player_pause_content_description
                else Res.string.player_play_content_description),
            stringResource(Res.string.player_next_content_description), elapsed, buffered) { code ->
            when (code) {
                0 -> expand()
                1 -> onToggle()
                2 -> if (canSkip) onNext()
                3 -> if (canSkip) onPrevious?.invoke()
            }
        }
        return
    }
    val forward by rememberUpdatedState(onNext)
    val back by rememberUpdatedState(onPrevious)
    val swipe = if (!canSkip) Modifier else Modifier.pointerInput(state.currentQueueEntry) {
        val limit = 45.dp.toPx()
        var travel = 0f
        detectHorizontalDragGestures(
            onDragStart = { travel = 0f },
            onDragEnd = {
                if (travel < -limit) {
                    design?.feedback()
                    forward()
                } else if (travel > limit) {
                    design?.feedback()
                    back?.invoke()
                }
            }
        ) { change, delta ->
            change.consume()
            travel += delta
        }
    }
    ZhinGlass(modifier.fillMaxWidth().height(56.dp), 28.dp) {
        Row(Modifier.fillMaxSize().then(swipe).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(artSize).drawBehind {
                val line = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(ink.copy(.19f), style = line)
                drawArc(accent.copy(.36f), -90f, buffered().coerceIn(0f, 1f) * 360f, false, style = line)
                drawArc(accent, -90f, elapsed().coerceIn(0f, 1f) * 360f, false, style = line)
            }.padding(1.dp).clip(CircleShape).background(ZhinSky),
                contentAlignment = Alignment.Center) {
                AppIcon(Iconsax.IconsaxMusic, null, Modifier.size(20.dp), tint = Color.White)
                state.coverModel?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
            if (playing && !tight) {
                ZhinBars(accent, Modifier.padding(start = 8.dp).size(15.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 9.dp)) {
                Text(state.title, color = ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                    lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!tight) Text(state.artists, color = ink.copy(alpha = .77f), fontSize = 13.sp,
                    lineHeight = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            ZhinAction(if (playing) Iconsax.IconsaxPause else Iconsax.IconsaxPlay,
                stringResource(if (playing) Res.string.player_pause_content_description
                    else Res.string.player_play_content_description), onClick = onToggle)
            if (!tight) ZhinAction(Iconsax.IconsaxNext, stringResource(Res.string.player_next_content_description),
                enabled = canSkip, onClick = onNext)
        }
    }
}
