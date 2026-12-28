// Zhinsound • SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.spotube.spotube.PlatformType
import org.spotube.spotube.modules.settings.SettingsTab
import org.spotube.spotube.modules.settings.SettingsViewModel
import org.spotube.spotube.modules.settings.ZhinSettingsGroup
import org.spotube.spotube.modules.settings.visibleSettingsTabs
import org.spotube.spotube.modules.welcome.welcomeLabels
import spotube.composeapp.generated.resources.*

class ZhinSettingsMenuTest {
    @Test fun hiddenItemsAreNotIndexedInAnyLanguage() {
        val terms = ZhinSettingsGroup.entries.flatMap { it.terms.asList() }.toSet()
        val removed = setOf(Res.string.settings_section_plugins, Res.string.settings_plugins_manage_title,
            Res.string.settings_allow_remote_control_title,
            Res.string.settings_remote_device_name_title, Res.string.settings_playback_port_title,
            Res.string.settings_blacklist_title, Res.string.settings_section_jam,
            Res.string.settings_jam_server_title, Res.string.settings_section_developers,
            Res.string.logs_title, Res.string.logs_action_report)
        assertTrue(terms.intersect(removed).isEmpty())
        assertTrue(Res.string.settings_enable_endless_playback_title in terms)
        assertTrue(Res.string.settings_download_storage_title in terms)
        assertTrue(Res.string.project_info_title in terms)
    }

    @Test fun filteringStillOpensTheCorrectGroupAfterPlayback() {
        assertEquals(7, ZhinSettingsGroup.entries.size)
        assertEquals(2, ZhinSettingsGroup.Playback.ordinal)
        assertEquals(0, ZhinSettingsGroup.Language.ordinal)
        val mask = SettingsViewModel.SectionFilter(mask = 1 shl 3)
        assertTrue(mask.includes(ZhinSettingsGroup.Cache.ordinal))
        assertFalse(mask.includes(ZhinSettingsGroup.Downloads.ordinal))
        assertEquals(Res.string.settings_section_caching, ZhinSettingsGroup.Cache.terms.first())
    }

    @Test fun noPluginPromptInFallbackOnboarding() {
        val ios = welcomeLabels(ios = true)
        assertEquals(listOf(Res.string.welcome_step_welcome, Res.string.settings_section_appearance),
            ios.map { it.first })
        assertEquals(Res.string.welcome_get_started, ios.last().second)
        assertEquals(Res.string.welcome_step_plugins, welcomeLabels(ios = false)[2].first)
    }

    @Test fun wideScreenCannotRestoreTheRemovedTabsOnIOS() {
        val excluded = setOf(SettingsTab.Plugins, SettingsTab.GroupJam, SettingsTab.Developers, SettingsTab.Blacklist)
        val ios = visibleSettingsTabs(PlatformType.IOS)
        assertTrue(ios.intersect(excluded).isEmpty())
        assertTrue(SettingsTab.Playback in ios && SettingsTab.Downloads in ios && SettingsTab.About in ios)
        assertTrue(visibleSettingsTabs(PlatformType.Android).containsAll(excluded))
    }
}
