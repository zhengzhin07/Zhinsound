// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules

import kotlin.test.*
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.spotube.plugin_interfaces.plugin_apis.lyrics.LyricsResponse
import org.spotube.spotube.core.server.ZhinAudioRotation
import org.spotube.spotube.core.server.zhinAudioOrder
import org.spotube.spotube.modules.plugin.*

class ZhinBundledTest {
    private val audio = PluginAbility.AUDIO
    private val meta = PluginAbility.METADATA
    private val lyrics = PluginAbility.LYRICS
    private val history = PluginAbility.SCROBBLE
    private fun plugin(name: String, author: String, vararg roles: PluginAbility) =
        NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN.copy(name = name, author = author, abilities = roles.toList())
    private val yt = plugin("YouTube Music", "Piper Plumber", meta)
    private val spotify = plugin("Spotify", "Sonic Liberation", meta)
    private val cloud = plugin("SoundCloud Audio", "artemkaVG", audio)
    private val spicy = plugin("Spicy Lyrics", "nilscrafthd", lyrics)
    private val sound = plugin("SoundCloud", "artemkaVG", meta)
    private val qq = plugin("QQ Music Metadata", "zgy342", meta)
    private val cn = plugin("CN Metadata", "zgy342", meta)
    private val jelly = plugin("Jellyfin", "durkimat", audio, meta, lyrics, history)
    private val mine = plugin("Custom", "Listener", audio, meta, lyrics, history)
    private val data = PluginManagerStates.Data(
        plugins = BUILT_IN_PLUGINS + listOf(yt, spotify, cloud, spicy, sound, qq, cn, jelly, mine,
            plugin("LastFM", "Spotube Team", history), plugin("ListenBrainz", "Spotube Team", history),
            plugin("TwinScrobble (ListenBrainz + Last.fm)", "io.github.joaosnet.spotube.twinscrobble", history)),
        selectedPlugins = mapOf(audio to cloud, meta to yt, lyrics to spicy))

    @Test fun hideBundledAndPreserveManualSelection() {
        assertEquals(listOf(mine), data.plugins.filterNot { it.zhinBundled })
        val chosen = data.copy(selectedPlugins = mapOf(audio to mine, meta to mine, lyrics to mine))
        assertTrue(chosen.zhinAudioOrder(mine.id).isEmpty())
        assertTrue(chosen.catalogBackups(mine.id, null).isEmpty())
        assertTrue(chosen.lyricProviders(mine.id).isEmpty())
        assertTrue(ZhinCatalog.entries.none { it.shouldSelect(chosen) })
    }

    @Test fun historyIsNeverAutomaticallySelected() {
        assertNull(data.zhinDefault(history))
        assertTrue(ZhinCatalog.entries.filter { it.ability == history }.none { it.shouldSelect(data) })
        assertEquals(cloud, data.zhinDefault(audio))
        assertEquals(spicy, data.zhinDefault(lyrics))
        assertEquals(yt, data.zhinDefault(meta))
    }

    @Test fun serverProvidersIgnoreStartupPreferences() {
        val piped = plugin("Piped", "IceDBorn", audio, meta)
        assertFalse(piped.hasRequiredSetup(audio) { it == "region" })
        assertTrue(piped.hasRequiredSetup(audio) { it == "piped.playback.instance" })
        assertFalse(piped.hasRequiredSetup(meta) { it == "piped.playback.instance" })
        assertTrue(piped.hasRequiredSetup(meta) { it == "piped.instance" })
        assertFalse(jelly.hasRequiredSetup(lyrics) { it == "device" })
        assertTrue(jelly.hasRequiredSetup(lyrics) { it == "session" })
        assertTrue(cloud.hasRequiredSetup(audio) { false })
    }

    @Test fun separateAudioMetadataAndLyricsPasses() {
        assertEquals(listOf(cloud, NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN, jelly), data.zhinAudioOrder(cloud.id))
        assertEquals(listOf(spotify, sound, qq, cn, jelly), data.catalogBackups(yt.id, null))
        assertEquals(listOf(spicy, LRCLIB_BUILT_IN_PLUGIN, jelly), data.lyricProviders(spicy.id))
    }

    @Test fun missingBackupDoesNotBlockRemainingSources() {
        val partial = data.copy(plugins = data.plugins - setOf(qq, spotify, jelly))
        assertEquals(listOf(sound, cn), partial.catalogBackups(yt.id, null))
        assertEquals(listOf(spicy, LRCLIB_BUILT_IN_PLUGIN), partial.lyricProviders(spicy.id))
        assertEquals(listOf(cloud, NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN), partial.zhinAudioOrder(cloud.id))
    }

    @Test fun lyricsTimeoutAndBlankResultAdvanceWhileRetainingAttribution() = runTest {
        val expected = LyricsResponse(null, "fixture", listOf("credit"))
        val tried = mutableListOf<PluginEntry>()
        val result = firstAvailableLyrics(data.lyricProviders(spicy.id), { true }) {
            tried += it
            when (it) {
                spicy -> awaitCancellation()
                LRCLIB_BUILT_IN_PLUGIN -> LyricsResponse(emptyList(), " ")
                else -> expected
            }
        }
        assertEquals(listOf(spicy, LRCLIB_BUILT_IN_PLUGIN, jelly), tried)
        assertSame(expected, result)
    }

    @Test fun lateLyricsAreDiscardedAfterSongChange() = runTest {
        var sameTrack = true
        var calls = 0
        assertNull(firstAvailableLyrics(data.lyricProviders(spicy.id), { sameTrack }) {
            calls++
            sameTrack = false
            LyricsResponse(null, "previous")
        })
        assertEquals(1, calls)
    }

    @Test fun allSevenAudioSourcesCanRecoverInOrderAndStop() = runTest {
        val extras = listOf(plugin("YouTube Audio", "mklamaral", audio),
            plugin("Bilibili Audio", "蓝色大肥鱼", audio), plugin("JioSaavn", "Piper Plumber", audio, meta),
            plugin("Piped", "IceDBorn", audio, meta, history))
        val providers = data.copy(plugins = data.plugins + extras).zhinAudioOrder(cloud.id)
        assertEquals(listOf(cloud, extras[0], NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN, extras[1],
            extras[2], extras[3], jelly), providers)
        val rotation = ZhinAudioRotation()
        val tried = mutableListOf<PluginEntry>()
        assertEquals(jelly, rotation.resolve(providers, false, { true }) {
            tried += it
            it.takeIf { it == jelly }
        })
        assertEquals(providers, tried)
        assertNull(rotation.resolve(providers, true, { true }) { it })
    }
}
