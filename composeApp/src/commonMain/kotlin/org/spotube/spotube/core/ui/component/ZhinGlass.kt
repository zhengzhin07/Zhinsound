package org.spotube.spotube.core.ui.component

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.settings_screen_title
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.isLightAppearance

/** Installed by the iOS host. Other platforms continue using their existing layout. */
internal interface ZhinDesign {
    val reviewPlayer: Boolean get() = false
    val reviewLyrics: Boolean get() = false
    val marketingVersion: String? get() = null
    val reduceMotion: Boolean
    val reduceTransparency: Boolean
    val tintedGlass: Boolean get() = true
    val clearGlass: Boolean get() = false
    fun feedback()
    @Composable fun Material(modifier: Modifier)
}

/** SwiftUI owns only these controls. Navigation and player state stay in Compose. */
internal interface ZhinSettingsHost {
    @Composable
    fun Search(modifier: Modifier, catalog: String, query: String, light: Boolean, onChange: (String, Int) -> Unit)
}

internal val LocalZhinExpand = staticCompositionLocalOf<() -> Unit> { {} }

internal interface ZhinVideoHost {
    fun localVisual(audioPath: String): String?
    @Composable
    fun Visual(modifier: Modifier, url: String, playing: Boolean, elapsed: Double, fail: () -> Unit)
}

internal interface ZhinMiniHost {
    @Composable
    fun Mini(modifier: Modifier, title: String, artist: String, cover: Any?, playing: Boolean,
             tight: Boolean, light: Boolean, canSkip: Boolean, toggleText: String, nextText: String,
             elapsed: () -> Float, buffered: () -> Float, onAction: (Int) -> Unit)
}

internal val LocalZhinPlayerSettled = compositionLocalOf { false }

internal interface ZhinLyricsHost {
    @Composable
    fun LyricsControls(modifier: Modifier, labels: List<String>, playing: Boolean, guest: Boolean,
        position: Float, buffered: Float, durationMs: Long, onAction: (Int) -> Unit, onSeek: (Float) -> Unit)
}

internal interface ZhinIslandHost {
    @Composable
    fun Transport(modifier: Modifier, flags: Int, labels: List<String>, onAction: (Int) -> Unit)

    @Composable
    fun PlayerSurface(modifier: Modifier, toggle: Boolean, playing: Boolean, labels: List<String>, onAction: (Int) -> Unit)

    @Composable
    fun Island(modifier: Modifier, toolbar: Boolean, selected: Int, labels: List<String>,
               light: Boolean, onAction: (Int) -> Unit)
}

internal val LocalZhin = staticCompositionLocalOf<ZhinDesign?> { null }
// A native control rendered above Metal must leave hit testing when a sheet covers the page.
internal val LocalZhinCovered = compositionLocalOf { false }
internal val LocalZhinPlayerActive = compositionLocalOf { true }
@Composable
internal fun glassAccent(): Color = when {
    LocalZhin.current?.tintedGlass == false -> if (isLightAppearance()) Color(0xFF171D26) else Color.White
    isLightAppearance() -> Color(0xFF006AB6)
    else -> Color(0xFF59CFFF)
}

internal val ZhinAccent = Color(0xFF097CCD)
internal val ZhinSky = Brush.verticalGradient(
    0f to Color(0xFF073968), 0.35f to Color(0xFF071C35), 1f to Color(0xFF03070D)
)

private val LocalGlassGroup = compositionLocalOf { false }

@Composable
internal fun Modifier.zhinLens(selected: Boolean = false, light: Boolean = isLightAppearance()): Modifier {
    val design = LocalZhin.current ?: return this
    if (LocalGlassGroup.current) return this
    val edge = if (light) Color(0xFF234C71) else Color.White
    val tint = when {
        selected -> if (light) Color(0xFF07213C) else Color(0xFFE9F7FF)
        light -> Color(0xFFF2F6FA)
        design.tintedGlass -> Color(0xFF103451)
        else -> Color(0xFF232833)
    }
    val alpha = when {
        design.reduceTransparency -> 1f
        selected -> .93f
        light -> .81f
        design.clearGlass -> .30f
        else -> .53f
    }
    val shine = remember(light, tint, alpha) {
        Brush.verticalGradient(0f to androidx.compose.ui.graphics.lerp(tint, Color.White, .26f).copy(alpha),
            .45f to tint.copy(alpha), 1f to tint.copy(alpha))
    }
    val rim = remember(edge) { Brush.linearGradient(listOf(edge.copy(.37f), edge.copy(.09f), edge.copy(.23f))) }
    return this.clip(CircleShape).background(shine).border(.7.dp, rim, CircleShape)
}

@Composable
internal fun ZhinGlass(
    modifier: Modifier = Modifier,
    radius: Dp = 40.dp,
    darkSurface: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val design = LocalZhin.current
    val light = !darkSurface && isLightAppearance()
    val shape = RoundedCornerShape(radius)
    val edge = if (light) Color(0xFF44617D) else Color(0xFFE9FAFF)
    val glint = Brush.linearGradient(listOf(edge.copy(alpha = .38f),
        edge.copy(alpha = .10f), edge.copy(alpha = .22f)))
    Box(modifier.shadow(10.dp, shape, clip = false, ambientColor = Color(0x29040310),
        spotColor = Color(0x55050312)).clip(shape).border(.75.dp, glint, shape)) {
        if (design != null && !design.reduceTransparency) {
            val clear = design.clearGlass
            val ocean = design.tintedGlass
            // UIKit underlays punch through the Metal canvas. Controls inside a player
            // sheet must sample only its own blurred art, never the collection below.
            if (!darkSurface) key(clear, ocean, light) { design.Material(Modifier.matchParentSize()) }
            else Box(Modifier.matchParentSize().background(Color(0xFF0D1827).copy(if (clear) .43f else .62f)))
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                (if (light) Color.White else if (ocean) Color(0xFF1F5482) else Color(0xFF373E49))
                    .copy(alpha = if (clear) .21f else .46f),
                (if (light) Color(0xFFECF6FF) else if (ocean) Color(0xFF05172D) else Color(0xFF10141A))
                    .copy(alpha = if (clear) .44f else .68f)
            ))))
            // Specular light along the upper rim.
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                0f to Color.White.copy(if (light) .45f else .13f), .42f to Color.Transparent)))
        } else {
            Box(Modifier.matchParentSize().background(if (light) Color(0xFFF2F2F7) else Color(0xFF25252D)))
        }
        CompositionLocalProvider(LocalGlassGroup provides true) { content() }
    }
}

@Composable
internal fun ZhinAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    active: Boolean? = null,
    enabled: Boolean = true,
    tint: Color = AppTheme.colors.onSurface,
    iconSize: Dp = 23.dp,
    onClick: () -> Unit
) {
    val design = LocalZhin.current
    val presses = remember { MutableInteractionSource() }
    val down by presses.collectIsPressedAsState()
    val scale by animateFloatAsState(if (down && design?.reduceMotion != true) .93f else 1f,
        if (design?.reduceMotion == true) snap() else spring(dampingRatio = .73f, stiffness = 550f))
    Box(
        modifier.defaultMinSize(44.dp, 44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape)
            .zhinLens(light = isLightAppearance() && tint != Color.White && tint.red < .7f)
            .semantics { if (active != null) selected = active }
            .clickable(interactionSource = presses, indication = null, enabled = enabled, role = if (active == null) Role.Button else Role.Tab) {
                design?.feedback()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        AppIcon(icon, contentDescription = label, tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier.size(iconSize))
    }
}

@Composable
internal fun ZhinHeading(title: String, statusBar: Boolean = true, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().then(if (statusBar) Modifier.statusBarsPadding() else Modifier)
        .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = AppTheme.colors.onSurface,
            fontFamily = FontFamily.Default, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp,
            letterSpacing = (-.5).sp, lineHeight = 40.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        trailing()
    }
}

@Composable
internal fun ZhinAvatar() {
    val commands = koinInject<NavigationCommands>()
    val settings = stringResource(Res.string.settings_screen_title)
    val appearance = LocalZhin.current
    Box(Modifier.size(44.dp).clip(CircleShape).semantics { contentDescription = settings }
        .clickable(role = Role.Button) {
            appearance?.feedback()
            commands.navigateTo(Routes.Settings)
        }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(34.dp).clip(CircleShape).background(
            Brush.linearGradient(listOf(Color(0xFF95E6FF), Color(0xFF067ECD), Color(0xFF0B346C))))) {
            val d = size.minDimension
            drawCircle(Color.White, d * .18f, Offset(d / 2, d * .36f))
            drawCircle(Color.White, d * .35f, Offset(d / 2, d * .96f))
        }
    }
}

internal val LocalZhinCardWidth = compositionLocalOf<Dp?> { null }

/** Small active indicator. The resting mark never starts a repeating animation. */
@Composable
internal fun ZhinBars(tint: Color, modifier: Modifier = Modifier, animated: Boolean = true) {
    val phase = if (animated && LocalZhin.current?.reduceMotion != true) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "indicator")
            .animateFloat(
                initialValue = 0f, targetValue = 6.2831855f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    androidx.compose.animation.core.tween(1040, easing = androidx.compose.animation.core.LinearEasing)
                ), label = "bars"
            )
    } else null
    Canvas(modifier) {
        val step = size.width / 5
        repeat(5) { index ->
            val x = step * (index + .5f)
            val fraction = phase?.let { .57f + .31f * kotlin.math.sin(it.value + index * 1.4f) }
                ?: when (index) { 1 -> .93f; 2 -> .59f; 3 -> .77f; else -> .32f }
            val offset = size.height * fraction * .4f
            drawLine(tint, Offset(x, center.y - offset), Offset(x, center.y + offset), step * .60f,
                androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}
