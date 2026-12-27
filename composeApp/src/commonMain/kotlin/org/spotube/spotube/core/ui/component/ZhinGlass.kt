package org.spotube.spotube.core.ui.component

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
    val reduceMotion: Boolean
    val reduceTransparency: Boolean
    fun feedback()
    @Composable fun Material(modifier: Modifier)
}

internal val LocalZhin = staticCompositionLocalOf<ZhinDesign?> { null }
internal val ZhinAccent = Color(0xFF9B35C8)
internal val ZhinSky = Brush.verticalGradient(
    0f to Color(0xFF151F42), 0.24f to Color(0xFF080D1F), 0.54f to Color.Black
)

@Composable
internal fun ZhinGlass(
    modifier: Modifier = Modifier,
    radius: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val design = LocalZhin.current
    val light = isLightAppearance()
    val shape = RoundedCornerShape(radius)
    val edge = if (light) Color.Black else Color.White
    Box(modifier.clip(shape).border(0.7.dp, edge.copy(alpha = 0.19f), shape)) {
        if (design != null && !design.reduceTransparency) {
            design.Material(Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
                Color.White.copy(alpha = if (light) 0.48f else 0.13f),
                if (light) Color(0x80F2F2F7) else Color(0x55252530)
            ))))
        } else {
            Box(Modifier.matchParentSize().background(if (light) Color(0xFFF2F2F7) else Color(0xFF25252D)))
        }
        content()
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
    Box(
        modifier.defaultMinSize(44.dp, 44.dp).clip(CircleShape)
            .semantics { if (active != null) selected = active }
            .clickable(enabled = enabled, role = if (active == null) Role.Button else Role.Tab) {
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
internal fun ZhinHeading(title: String, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), color = AppTheme.colors.onSurface,
            fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 32.sp,
            lineHeight = 39.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
            Brush.linearGradient(listOf(Color(0xFF7655CE), Color(0xFF481A63))))) {
            val d = size.minDimension
            drawCircle(Color.White, d * .18f, Offset(d / 2, d * .36f))
            drawCircle(Color.White, d * .35f, Offset(d / 2, d * .96f))
        }
    }
}

internal val LocalZhinCardWidth = compositionLocalOf<Dp?> { null }
