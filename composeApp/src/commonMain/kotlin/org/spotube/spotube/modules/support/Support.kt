/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.support

import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.composeunstyled.Text
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.composables.MillenniumDialog
import org.spotube.millennium.composables.MillenniumDialogBody
import org.spotube.millennium.composables.MillenniumDialogClose
import org.spotube.millennium.composables.MillenniumDialogDescription
import org.spotube.millennium.composables.MillenniumDialogFooter
import org.spotube.millennium.composables.MillenniumDialogHeader
import org.spotube.millennium.composables.MillenniumDialogTitle
import org.spotube.spotube.openUrlInBrowser
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.project_info_notice
import spotube.composeapp.generated.resources.project_info_title
import spotube.composeapp.generated.resources.project_info_view_license

val LocalSupportPrompt = staticCompositionLocalOf { {} }

@Composable
fun SupportDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit
) {
    MillenniumDialog(
        visible = visible,
        onDismissRequest = onDismissRequest,
        modifier = Modifier.safeDrawingPadding()
    ) {
        MillenniumDialogHeader {
            MillenniumDialogTitle(stringResource(Res.string.project_info_title))
            MillenniumDialogClose()
        }
        MillenniumDialogBody {
            org.spotube.spotube.core.ui.component.LocalZhin.current?.marketingVersion?.let {
                Text("Zhinsound v$it")
            }
            MillenniumDialogDescription(stringResource(Res.string.project_info_notice))
            if (org.spotube.spotube.modules.plugin.zhinIOS) {
                MillenniumButton(onClick = {
                    openUrlInBrowser("https://github.com/zhengzhin07/Zhinsound/tree/build/night")
                }, style = MillenniumButtonStyle.Secondary) { Text("Zhinsound · GitHub") }
            }
        }
        MillenniumDialogFooter {
            MillenniumButton(
                onClick = { openUrlInBrowser("https://www.gnu.org/licenses/agpl-3.0.html") },
                style = MillenniumButtonStyle.Secondary
            ) {
                Text(stringResource(Res.string.project_info_view_license))
            }
        }
    }
}
