package org.spotube.spotube.modules.settings.components

import org.spotube.spotube.core.ui.component.zhinLens
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composeunstyled.Text
import org.spotube.spotube.core.ui.component.LocalZhin
import org.spotube.spotube.core.ui.component.ZhinAccent
import org.spotube.spotube.core.ui.theming.AppTheme

@Composable
internal fun ZhinPreference(
    title: String, subtitle: String?, icon: (@Composable () -> Unit)?,
    checked: Boolean, change: (Boolean) -> Unit
) {
    val appearance = LocalZhin.current
    val position by animateFloatAsState(if (checked) 1f else 0f,
        if (appearance?.reduceMotion == true) snap() else spring(dampingRatio = .9f, stiffness = 620f))
    val ink = AppTheme.colors.onSurface
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp)
        .toggleable(checked, role = Role.Switch) {
            appearance?.feedback()
            change(it)
        }.padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        icon?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium,
                color = ink, overflow = TextOverflow.Clip)
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = ink.copy(alpha = .73f),
                fontSize = 13.sp, lineHeight = 18.sp)
        }
        Box(Modifier.size(51.dp, 31.dp).zhinLens().background(if (checked) ZhinAccent.copy(.86f) else ink.copy(alpha = .08f),
            CircleShape).padding(3.dp)) {
            Box(Modifier.offset(x = 20.dp * position).size(25.dp).background(Color.White, CircleShape))
        }
    }
}
