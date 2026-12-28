// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.ui.theming

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.spotube.millennium.composables.MillenniumButtonThemeProperties
import org.spotube.millennium.composables.MillenniumIconButtonThemeProperties
import org.spotube.millennium.theme.MillenniumControlStateProperty
import org.spotube.millennium.theme.MillenniumThemeComponents

// Draw controls in Metal inside scrolling lists, dialogs and sheets. A native backdrop
// for every cell would sample the screen underneath a sheet and cover its hit targets.
internal class ZhinControls(private val dark: Boolean, ocean: Boolean, private val opaque: Boolean) {
    private val surface = when {
        !dark -> Color(0xFFF3F8FF)
        ocean -> Color(0xFF102C46)
        else -> Color(0xFF20232B)
    }
    private val highlight = if (dark) Color.White else Color(0xFF12365C)
    private val edge = highlight.copy(if (dark) .22f else .19f)
    private val sheen = Color.White.copy(if (dark) .21f else .62f)
    private fun face(role: Int, state: String): Pair<Brush,Color> {
        val selected = state == "Selected" || state == "Checked"
        val accent = role > 0 || selected
        val base = when {
            role == 2 -> Color(0xFFAB2341)
            accent -> Color(0xFF075AAB)
            else -> surface
        }
        val strength = when {
            opaque || state == "Pressed" -> 1f
            accent -> .92f
            !dark -> .87f
            role == -1 -> .51f
            else -> .70f
        }
        val bright = androidx.compose.ui.graphics.lerp(base, Color.White,
            if (state == "Pressed") .23f else if (accent) .13f else .19f)
        return Brush.verticalGradient(0f to bright.copy(strength),
            .49f to base.copy(strength), 1f to base.copy(if (opaque) 1f else strength * .91f)) to
            (if (accent || dark) Color.White else Color(0xFF102032))
    }
    private fun button(src: MillenniumControlStateProperty<MillenniumButtonThemeProperties>, role: Int) =
        MillenniumControlStateProperty.resolveWith { state ->
            val (fill, ink) = face(role, state.name)
            src.resolve(state).copy(background = fill, foreground = ink, borderWidth = .75.dp,
                borderColor = edge, shape = CircleShape, innerGlowColor = sheen, innerGlowWidth = 1.dp,
                bottomRimColor = edge, shadowElevation = 1.dp, innerGlowFollowsShape = true)
        }
    private fun icon(src: MillenniumControlStateProperty<MillenniumIconButtonThemeProperties>, role: Int) =
        MillenniumControlStateProperty.resolveWith { state ->
            val (fill, ink) = face(role, state.name)
            src.resolve(state).copy(background = fill, foreground = ink, shape = CircleShape, orb = false,
                borderWidth = .75.dp, borderColor = edge, innerGlowColor = sheen, bottomRimColor = edge,
                shadowElevation = 1.dp)
        }

    fun apply(c: MillenniumThemeComponents) = c.copy(
        buttonTheme = with(c.buttonTheme) { copy(primary = button(primary,1), secondary = button(secondary,0),
            quiet = button(quiet,-1), danger = button(danger,2)) },
        iconButtonTheme = with(c.iconButtonTheme) { copy(primary = icon(primary,1), secondary = icon(secondary,0),
            quiet = icon(quiet,-1), danger = icon(danger,2)) },
        segmentedButtonTheme = c.segmentedButtonTheme.copy(
            states = MillenniumControlStateProperty.resolveWith { state ->
                val (fill, ink) = face(0, state.name)
                c.segmentedButtonTheme.states.resolve(state).copy(background = fill, foreground = ink,
                    borderWidth = .75.dp, borderColor = edge, innerGlowColor = sheen)
            })
    )
}
