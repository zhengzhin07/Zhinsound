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

package org.spotube.spotube.modules.settings


import com.composeunstyled.currentWindowWidthBreakpoint
import org.spotube.millennium.adaptive.WindowBreakpoints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import org.spotube.spotube.core.ui.theming.isLightAppearance
import org.spotube.spotube.core.ui.theming.AppTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import com.composeunstyled.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.spotube.spotube.PlatformType
import org.spotube.spotube.getPlatform
import org.spotube.spotube.core.discovery.rememberLocalNetworkPermissionRequester
import org.spotube.spotube.core.remote.RemoteControlService
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.ui.component.ApplicationMainBar
import org.spotube.spotube.core.ui.component.*
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.component.verticalScrollbar
import spotube.composeapp.generated.resources.*
import org.spotube.spotube.modules.settings.sections.appearanceSection
import org.spotube.spotube.modules.settings.sections.cacheSection
import org.spotube.spotube.modules.settings.sections.desktopSection
import org.spotube.spotube.modules.settings.sections.developersSection
import org.spotube.spotube.modules.settings.sections.downloadsSection
import org.spotube.spotube.modules.settings.sections.jamSection
import org.spotube.spotube.modules.settings.sections.languageRegionSection
import org.spotube.spotube.modules.settings.sections.playbackSection
import org.spotube.spotube.modules.settings.sections.pluginsSection
import org.spotube.spotube.modules.settings.sections.supportSection
import org.spotube.spotube.modules.settings.sections.updatesSection
import org.spotube.spotube.modules.shell.LocalAppShellBottomInset
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/**
 * Minimum width of the settings content area required to show the settings as an
 * overlay dialog instead of a full-screen destination.
 */
private val SettingsDialogMinWidth = 720.dp

/**
 * On large screens settings is presented as a modal overlay so it does not sit next to
 * the main navigation sidebar. On smaller screens it stays a full-screen destination.
 */
@Composable
fun SettingsScreen(settingsViewModel: SettingsViewModel) {
    val navigatorCommands: NavigationCommands = koinInject()

    Box(modifier = Modifier.fillMaxSize()) {
        if (currentWindowWidthBreakpoint() isAtLeast WindowBreakpoints.Expanded) {
            SettingsDialog(
                settingsViewModel = settingsViewModel,
                onDismiss = { navigatorCommands.pop(Routes.Settings) })
        } else {
            CompactSettingsScreen(settingsViewModel = settingsViewModel)
        }
    }
}

@Composable
private fun CompactSettingsScreen(settingsViewModel: SettingsViewModel) {
    val navigatorCommands = koinInject<NavigationCommands>()
    val settingsState by settingsViewModel.settingsState.collectAsStateWithLifecycle()
    val shellBottomInset = LocalAppShellBottomInset.current
    val remoteControlService: RemoteControlService = koinInject()
    val requestLocalNetworkPermission =
        rememberLocalNetworkPermissionRequester(onAnswered = remoteControlService::retryAdvertising)
    val contentPadding = remember(shellBottomInset) {
        PaddingValues(top = 16.dp, bottom = 16.dp + shellBottomInset)
    }

    val ios = LocalZhin.current != null
    Column(modifier = Modifier.fillMaxSize().then(if (ios) Modifier.appBackground() else Modifier)) {
        if (ios) {
            ZhinHeading(stringResource(Res.string.settings_screen_title)) {
                ZhinGlass { ApplicationBackButton() }
            }
            val host = LocalZhin.current as? ZhinSettingsHost
            if (host != null) {
                val filter by settingsViewModel.sectionFilter.collectAsStateWithLifecycle()
                host.Search(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(104.dp),
                    settingsSearchCatalog(), filter.query, isLightAppearance(), settingsViewModel::filterSections)
            }
        } else ApplicationMainBar(
            title = {
                Text(stringResource(Res.string.settings_screen_title))
            },
            backButton = false
        )
        CompactSettingsContent(
            settings = settingsState,
            settingsViewModel = settingsViewModel,
            navigatorCommands = navigatorCommands,
            requestLocalNetworkPermission = requestLocalNetworkPermission,
            contentPadding = contentPadding,
            modifier = Modifier.weight(1f))
    }
}

@Composable
private fun CompactSettingsContent(
    settings: UserSettings?,
    settingsViewModel: SettingsViewModel,
    navigatorCommands: NavigationCommands,
    requestLocalNetworkPermission: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier) {
    val platformType = remember { getPlatform().type }
    val isDesktopPlatform = platformType == PlatformType.Windows ||
            platformType == PlatformType.Linux ||
            platformType == PlatformType.MacOS

    val listState = rememberLazyListState()
    val selection by settingsViewModel.sectionFilter.collectAsStateWithLifecycle()
    val selected = if (LocalZhin.current is ZhinSettingsHost) selection else SettingsViewModel.SectionFilter()
    LaunchedEffect(selected.mask) { listState.scrollToItem(0) }
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 1280.dp)
                .align(Alignment.TopCenter)
                .verticalScrollbar(listState),
            contentPadding = contentPadding) {
            if (selected.mask == 0) item {
                Text(stringResource(Res.string.zhin_no_settings), color = AppTheme.colors.onSurface,
                    modifier = Modifier.padding(20.dp))
            }
            if (selected.includes(ZhinSettingsGroup.Plugins.ordinal)) pluginsSection(
                navigatorCommands = navigatorCommands)
            if (settings != null) {
                if (selected.includes(ZhinSettingsGroup.Language.ordinal)) languageRegionSection(
                    settings = settings,
                    settingsViewModel = settingsViewModel)
                if (selected.includes(ZhinSettingsGroup.Appearance.ordinal)) appearanceSection(
                    settings = settings,
                    settingsViewModel = settingsViewModel,
                    themesPageNavigation = navigatorCommands)
                if (selected.includes(ZhinSettingsGroup.Playback.ordinal)) playbackSection(
                    settings = settings,
                    settingsViewModel = settingsViewModel,
                    navigatorCommands = navigatorCommands,
                    requestLocalNetworkPermission = requestLocalNetworkPermission)
                if (platformType != PlatformType.IOS) jamSection(
                    settings = settings,
                    navigationCommands = navigatorCommands)
                if (selected.includes(ZhinSettingsGroup.Cache.ordinal)) cacheSection(
                    settings = settings,
                    settingsViewModel = settingsViewModel)
                if (selected.includes(ZhinSettingsGroup.Downloads.ordinal)) downloadsSection(
                    settings = settings,
                    settingsViewModel = settingsViewModel)
                if (isDesktopPlatform) {
                    desktopSection(
                        settings = settings,
                        settingsViewModel = settingsViewModel)
                }
                if (selected.includes(ZhinSettingsGroup.Updates.ordinal)) updatesSection(
                    settings = settings,
                    settingsViewModel = settingsViewModel)
            }
            if (selected.includes(ZhinSettingsGroup.About.ordinal)) supportSection()
            // On other platforms the log viewer remains reachable even if settings fail to load.
            if (platformType != PlatformType.IOS) developersSection(navigationCommands = navigatorCommands)
        }
    }
}

// The same enum controls the Swift search mask and Compose section visibility.
internal enum class ZhinSettingsGroup(vararg val terms: org.jetbrains.compose.resources.StringResource) {
    Plugins(Res.string.settings_section_plugins,
        Res.string.settings_plugins_manage_title,
        Res.string.zhin_sources),
    Language(Res.string.settings_section_language_region,
        Res.string.settings_language_title,
        Res.string.settings_country_title),
    Appearance(Res.string.settings_section_appearance,
        Res.string.settings_appearance_title,
        Res.string.settings_theme_title,
        Res.string.settings_accent_title,
        Res.string.settings_palette_title),
    Playback(Res.string.settings_section_playback,
        Res.string.settings_streaming_format_title,
        Res.string.settings_streaming_quality_title,
        Res.string.settings_enable_endless_playback_title,
        Res.string.settings_crossfade_title,
        Res.string.settings_loudness_normalization_title,
        Res.string.settings_smart_transitions_title,
        Res.string.player_equalizer),
    Cache(Res.string.settings_section_caching,
        Res.string.settings_cache_folder_title,
        Res.string.settings_cache_size_limit_title,
        Res.string.settings_enable_music_caching_title),
    Downloads(Res.string.settings_section_downloads,
        Res.string.settings_download_folder_title,
        Res.string.settings_download_format_title,
        Res.string.settings_download_quality_title,
        Res.string.settings_download_storage_title,
        Res.string.settings_local_media_folders_title),
    Updates(Res.string.settings_section_updates,
        Res.string.settings_updates_auto_check_title),
    About(Res.string.settings_section_about,
        Res.string.project_info_title),
}

@Composable
private fun settingsSearchCatalog(): String {
    val header = listOf(stringResource(Res.string.zhin_find_settings),
        stringResource(Res.string.common_cancel), stringResource(Res.string.zhin_clear))
    val groups = listOf(header) + ZhinSettingsGroup.entries.map { group ->
        group.terms.map { stringResource(it) }
    }
    return groups.joinToString("\n") { group ->
        group.joinToString("\t") { it.replace('\n', ' ').replace('\t', ' ') }
    }
}
