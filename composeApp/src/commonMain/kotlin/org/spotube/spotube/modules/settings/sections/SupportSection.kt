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

package org.spotube.spotube.modules.settings.sections

import androidx.compose.foundation.lazy.LazyListScope
import org.jetbrains.compose.resources.stringResource
import org.spotube.spotube.modules.settings.components.SettingCardItem
import org.spotube.spotube.modules.support.LocalSupportPrompt
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxInformation
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.project_info_summary
import spotube.composeapp.generated.resources.project_info_title

internal fun LazyListScope.supportSection(includeHeader: Boolean = true) {
    if (includeHeader) {
        settingsSectionHeader(Res.string.project_info_title)
    }
    settingsSectionCard(
        items = listOf {
            val openProjectInfo = LocalSupportPrompt.current
            val title = stringResource(Res.string.project_info_title)
            SettingCardItem(
                title = title,
                subtitle = stringResource(Res.string.project_info_summary),
                icon = {
                    SettingsItemIcon(
                        imageVector = Iconsax.IconsaxInformation,
                        contentDescription = title)
                },
                onClick = openProjectInfo)
        })
}
