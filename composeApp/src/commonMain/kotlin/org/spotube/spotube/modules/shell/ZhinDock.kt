package org.spotube.spotube.modules.shell

import androidx.compose.foundation.background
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
    val shell = LocalAppShellViewModel.current
    val items = bottombarTabs.filterIsInstance<NavigationItem.Tab<*>>().filter { it.route != Routes.Settings }
    @Composable fun tab(item: NavigationItem.Tab<*>, target: Modifier) {
        val selected = item.route == navigationState.topLevelRoute
        Box(target, contentAlignment = Alignment.Center) {
            ZhinAction(item.icon, stringResource(item.title),
                Modifier.fillMaxSize().clip(CircleShape)
                    .background(if (selected) ZhinAccent.copy(alpha = 0.24f) else Color.Transparent),
                active = selected, tint = if (!selected) AppTheme.colors.onSurface else if (org.spotube.spotube.core.ui.theming.isLightAppearance()) Color(0xFF721F97) else Color(0xFFD995FF)
            ) {
                shell?.setCollapsed(false)
                navigator.navigate(item.route)
            }
            if (item.route == Routes.Library) Box(Modifier.align(Alignment.TopEnd)) { badge() }
        }
    }
    Box(modifier.navigationBarsPadding().height(68.dp).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center) {
        if (fraction < 0.5f) {
            ZhinGlass(Modifier.widthIn(max = 308.dp).fillMaxWidth(0.89f - 0.44f * fraction).height(56.dp)) {
                Row(Modifier.fillMaxSize().padding(4.dp)) {
                    items.forEach { tab(it, Modifier.weight(1f).fillMaxHeight()) }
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
    state: PlayerUiState, modifier: Modifier, canSkip: Boolean, onToggle: () -> Unit, onNext: () -> Unit
) {
    val tight = LocalDockProgress.current > 0.45f
    val playing = state.isPlaying || state.isBuffering
    val ink = AppTheme.colors.onSurface
    ZhinGlass(modifier.fillMaxWidth().height(56.dp)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(if (tight) 36.dp else 42.dp).clip(CircleShape).background(ZhinSky),
                contentAlignment = Alignment.Center) {
                AppIcon(Iconsax.IconsaxMusic, null, Modifier.size(20.dp), tint = Color(0xFFE4B4FA))
                state.coverModel?.let { AsyncImage(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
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
        PlayerLinearProgressBar(state.progress, state.bufferedProgress, state.isBuffering,
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 20.dp).height(2.dp))
    }
}
