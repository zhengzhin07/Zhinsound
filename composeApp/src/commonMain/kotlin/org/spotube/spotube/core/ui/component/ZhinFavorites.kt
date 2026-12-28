// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.resources.iconsax.*
import spotube.composeapp.generated.resources.*

@Composable
internal fun ZhinFavorites(
    modifier: Modifier, title: String, caption: String, active: Boolean, starting: Boolean, adding: Boolean,
    open: () -> Unit, play: () -> Unit, enqueue: () -> Unit
) {
    val design = LocalZhin.current
    val ink = AppTheme.colors.onSurface
    val shape = RoundedCornerShape(20.dp)
    Row(modifier.clip(shape).background(Brush.linearGradient(listOf(
        Color(0x526D56D6), Color(0x339A53C8), ink.copy(.06f))))
        .border(.7.dp, ink.copy(.14f), shape)
        .clickable(role = Role.Button) { design?.feedback(); open() }
        .padding(start = 11.dp, top = 12.dp, bottom = 12.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(56.dp).background(Brush.linearGradient(
            listOf(Color(0xFF0566D3), Color(0xFF139FE7), Color(0xFF5BE0FF))), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center) {
            AppIcon(Iconsax.IconsaxHeart2, null, Modifier.size(29.dp), tint = Color.White)
        }
        Column(Modifier.padding(horizontal = 10.dp).weight(1f)) {
            Text(title, color = ink, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 19.sp)
            Text(caption, color = ink.copy(.74f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        ZhinAction(Iconsax.IconsaxAdd, stringResource(Res.string.player_add_to_queue_content_description),
            enabled = !adding, onClick = enqueue)
        if (starting) ZhinBars(ink, Modifier.size(44.dp).padding(12.dp)) else {
            ZhinAction(if (active) Iconsax.IconsaxPauseCircle else Iconsax.IconsaxPlayCircle,
                stringResource(if (active) Res.string.player_pause_content_description
                    else Res.string.player_play_content_description), iconSize = 33.dp, onClick = play)
        }
    }
}
