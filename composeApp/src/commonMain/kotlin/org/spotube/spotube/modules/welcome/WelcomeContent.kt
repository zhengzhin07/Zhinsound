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

package org.spotube.spotube.modules.welcome

import org.jetbrains.compose.resources.StringResource
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.settings_section_appearance
import spotube.composeapp.generated.resources.welcome_get_started
import spotube.composeapp.generated.resources.welcome_lets_go
import spotube.composeapp.generated.resources.welcome_next
import spotube.composeapp.generated.resources.welcome_step_guide
import spotube.composeapp.generated.resources.welcome_step_plugins
import spotube.composeapp.generated.resources.welcome_step_welcome

// iOS provisions bundled sources before showing the app. Its fallback welcome
// flow only needs the introduction and appearance pages.
internal fun welcomeLabels(ios: Boolean): List<Pair<StringResource, StringResource>> = buildList {
    add(Res.string.welcome_step_welcome to Res.string.welcome_lets_go)
    add(Res.string.settings_section_appearance to
        if (ios) Res.string.welcome_get_started else Res.string.welcome_next)
    if (!ios) {
        add(Res.string.welcome_step_plugins to Res.string.welcome_next)
        add(Res.string.welcome_step_guide to Res.string.welcome_get_started)
    }
}

private val pages by lazy { welcomeLabels(org.spotube.spotube.modules.plugin.zhinIOS) }
internal val welcomePrimaryLabels by lazy { pages.map { it.second } }
internal val welcomeStepLabels by lazy { pages.map { it.first } }
