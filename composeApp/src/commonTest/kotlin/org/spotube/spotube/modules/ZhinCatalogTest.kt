// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.spotube.spotube.modules.plugin.*
import org.spotube.spotube.modules.settings.CountryCode
import org.spotube.spotube.modules.settings.iosDefaultCountry

class ZhinCatalogTest {
    private val primary = NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN.copy(
        name = "YouTube Music", author = "Piper Plumber", abilities = listOf(PluginAbility.METADATA))
    private val secondary = primary.copy(name = "Spotify", author = "Sonic Liberation")
    private val initial = PluginManagerStates.Data(
        plugins = BUILT_IN_PLUGINS + primary + secondary,
        selectedPlugins = mapOf(PluginAbility.AUDIO to NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN,
            PluginAbility.LYRICS to LRCLIB_BUILT_IN_PLUGIN))

    @Test fun deviceRegionSuppliesInitialCountry() {
        assertEquals(CountryCode.VN, iosDefaultCountry("vi_VN"))
        assertEquals(CountryCode.VN, iosDefaultCountry("vi"))
        assertEquals(CountryCode.US, iosDefaultCountry("en-US@calendar=gregorian"))
        assertEquals(CountryCode.TW, iosDefaultCountry("zh-Hant-TW"))
        assertEquals(CountryCode.BD, iosDefaultCountry("bn_BD"))
    }

    @Test fun onlyOneDefault() {
        assertEquals(listOf(ZhinCatalog.YouTubeMusic), ZhinCatalog.entries.filter { it.shouldSelect(initial) })
        assertEquals(secondary, ZhinCatalog.Spotify.installedIn(initial))
    }

    @Test fun existingChoiceIsPreserved() {
        val existing = initial.copy(selectedPlugins = initial.selectedPlugins + (PluginAbility.METADATA to secondary))
        assertFalse(ZhinCatalog.YouTubeMusic.shouldSelect(existing))
    }

    @Test fun nameAloneDoesNotMatch() {
        val other = initial.copy(plugins = listOf(primary.copy(author = "other")))
        assertNull(ZhinCatalog.YouTubeMusic.installedIn(other))
        assertFalse(ZhinCatalog.YouTubeMusic.shouldSelect(other))
    }

    @Test fun missingMetadataCannotBeSelected() {
        val other = initial.copy(plugins = listOf(primary.copy(abilities = listOf(PluginAbility.LYRICS))))
        assertFalse(ZhinCatalog.YouTubeMusic.shouldSelect(other))
    }

    @Test fun corruptPackagesAreRejected() {
        for (source in ZhinCatalog.entries) {
            assertFailsWith<IllegalArgumentException> { source.verify(byteArrayOf(0, 1, 2)) }
        }
        assertTrue(ZhinCatalog.YouTubeMusic.provisioned != ZhinCatalog.Spotify.provisioned)
    }
}
