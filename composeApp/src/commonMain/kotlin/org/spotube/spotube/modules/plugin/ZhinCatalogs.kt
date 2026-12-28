// Zhinsound iOS. SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.plugin

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okio.ByteString.Companion.toByteString

/** Only these exact resources from the signed application are first-run defaults. */
internal enum class ZhinCatalog(
    val title: String, private val author: String, private val digest: String,
    val ability: PluginAbility = PluginAbility.METADATA
) {
    YouTubeMusic("YouTube Music", "Piper Plumber",
        "8f13d727a048be4fafb350026414a889e70cc7325ff5618fd8a5dbd25296faf3"),
    Spotify("Spotify", "Sonic Liberation",
        "5d83f273d425b18288c9d0bad37f1c4b357182a8f8625a71f161942cb211082e"),
    SoundCloudAudio("SoundCloud Audio", "artemkaVG",
        "119618bade64f3128942827f1a12da991565ae209f8f218279b40d9f04a68710", PluginAbility.AUDIO),
    YouTubeAudio("YouTube Audio", "mklamaral",
        "7c87af44df9e1a1fd87cdc46008f9e7a7ea498e75582feb849cbb28ef1b6adc7", PluginAbility.AUDIO),
    Piped("Piped", "IceDBorn",
        "740731cb1896504d37d56f468871199ed2e165319288837cba7964fd40228daa", PluginAbility.AUDIO),
    BilibiliAudio("Bilibili Audio", "蓝色大肥鱼",
        "405b904fc117f75e8ccac4d06999af098eab383b895aad945e600a76cffc02be", PluginAbility.AUDIO),
    JioSaavn("JioSaavn", "Piper Plumber",
        "0fd57de014747b41f68f770e45a74593d610755fd865a827c9798c1b75349858", PluginAbility.AUDIO),
    SoundCloud("SoundCloud", "artemkaVG",
        "16530f96e32c3cc9f08a9b658e0e5357c7ccdf05985cdb0883f1c24967cb750c", PluginAbility.METADATA),
    QQMusic("QQ Music Metadata", "zgy342",
        "6f4b4bded88ce0ff1d81110a73f5fa40c4e99ce9bcc0d4587abef9561eb6cea4", PluginAbility.METADATA),
    CNMetadata("CN Metadata", "zgy342",
        "8abc201ffeeb2f477d3a83ab42748e759d7207e7f5b7c3764b6cc7d4d53154d4", PluginAbility.METADATA),
    Jellyfin("Jellyfin", "durkimat",
        "1f3ae2d5c2b869f509779f5383ca6f6ded1fa27fa9c1447b3124512e71860b09", PluginAbility.AUDIO),
    ListenBrainz("ListenBrainz", "Spotube Team",
        "542173b18d5d3642db0b9927534946aa45f2c7d2faf49de8f762eb339948ef14", PluginAbility.SCROBBLE),
    LastFM("LastFM", "Spotube Team",
        "62b61074c075f881c5237719c68ed41a7cc2f3983d718b77034e5622ffa1781c", PluginAbility.SCROBBLE),
    TwinScrobble("TwinScrobble (ListenBrainz + Last.fm)", "io.github.joaosnet.spotube.twinscrobble",
        "d332638a221fabc077373d01e521b0023ccac92f3a4862c833af3c4049cd5eb2", PluginAbility.SCROBBLE),
    SpicyLyrics("Spicy Lyrics", "nilscrafthd",
        "b836c13a13cd1c0d5bd74d47b0c604886b1d4be77d7892f4acc7f71d6f491610", PluginAbility.LYRICS);

    val provisioned = booleanPreferencesKey("zhin_catalog_v1_$name")

    fun installedIn(state: PluginManagerStates.Data): PluginEntry? =
        state.plugins.firstOrNull(::matches)

    fun matches(plugin: PluginEntry) =
        plugin.name == title && plugin.author == author && ability in plugin.abilities

    fun shouldSelect(state: PluginManagerStates.Data): Boolean =
        installedIn(state) != null && when (this) {
            YouTubeMusic -> ability !in state.selectedPlugins
            SoundCloudAudio, SpicyLyrics -> state.selectedPlugins[ability]?.isBuiltIn != false
            else -> false
        }

    fun verify(bytes: ByteArray): ByteArray {
        require(bytes.toByteString().sha256().hex() == digest) { "Unexpected catalog package: $name" }
        return bytes
    }
}

internal val PluginEntry.zhinBundled: Boolean
    get() = isBuiltIn || ZhinCatalog.entries.any { it.matches(this) }

private val provisioning = Mutex()

/**
 * Install once through the regular archive, API and domain checks. A marker survives
 * deliberate plugin removal. Never replace an installed build or replace a custom selection.
 * Wait for each DataStore emission before installing the next package, because the
 * manager derives its next state from the most recently published snapshot.
 */
internal suspend fun PluginManager.provisionZhinCatalogs(
    readResource: (ZhinCatalog) -> ByteArray
): Boolean = provisioning.withLock {
    val preferences = database.settingsDataStore
    val snapshots = state.filterIsInstance<PluginManagerStates.Data>()
    var current = snapshots.first()
    // Add the alternate first so the default service starts only once.
    val defaults = listOf(ZhinCatalog.Spotify, ZhinCatalog.YouTubeMusic,
        ZhinCatalog.SoundCloudAudio, ZhinCatalog.SpicyLyrics)
    for (catalog in defaults + ZhinCatalog.entries.filterNot { it in defaults }) {
        if (preferences.data.first()[catalog.provisioned] == true) continue
        try {
            if (catalog.installedIn(current) == null) {
                val bytes = withContext(Dispatchers.IO) { catalog.verify(readResource(catalog)) }
                addPluginFromByteArray(bytes)
                current = withTimeoutOrNull(5_000) {
                    snapshots.first { catalog.installedIn(it) != null }
                } ?: continue
            }
            if (catalog.shouldSelect(current)) {
                val selected = checkNotNull(catalog.installedIn(current))
                setSelectedPlugin(catalog.ability, selected)
                current = withTimeoutOrNull(5_000) {
                    snapshots.first { it.selectedPlugins[catalog.ability]?.id == selected.id }
                } ?: continue
            }
            preferences.edit { it[catalog.provisioned] = true }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.withTag("ZhinCatalog").e(e) { "Could not provision ${catalog.name}" }
            current = snapshots.first()
        }
    }
    PluginAbility.METADATA in current.selectedPlugins
}
