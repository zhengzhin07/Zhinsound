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
    val title: String, private val author: String, private val digest: String
) {
    YouTubeMusic("YouTube Music", "Piper Plumber",
        "8f13d727a048be4fafb350026414a889e70cc7325ff5618fd8a5dbd25296faf3"),
    Spotify("Spotify", "Sonic Liberation",
        "5d83f273d425b18288c9d0bad37f1c4b357182a8f8625a71f161942cb211082e");

    val provisioned = booleanPreferencesKey("zhin_catalog_v1_$name")

    fun installedIn(state: PluginManagerStates.Data): PluginEntry? =
        state.plugins.firstOrNull { it.name == title && it.author == author && PluginAbility.METADATA in it.abilities }

    fun shouldSelect(state: PluginManagerStates.Data): Boolean =
        this == YouTubeMusic && PluginAbility.METADATA !in state.selectedPlugins && installedIn(state) != null

    fun verify(bytes: ByteArray): ByteArray {
        require(bytes.toByteString().sha256().hex() == digest) { "Unexpected catalog package: $name" }
        return bytes
    }
}

private val provisioning = Mutex()

/**
 * Install once through the regular archive, API and domain checks. A marker survives
 * deliberate plugin removal. Never replace an installed build or change a selection.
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
    for (catalog in listOf(ZhinCatalog.Spotify, ZhinCatalog.YouTubeMusic)) {
        if (preferences.data.first()[catalog.provisioned] == true) continue
        try {
            if (catalog.installedIn(current) == null) {
                val bytes = withContext(Dispatchers.IO) { catalog.verify(readResource(catalog)) }
                addPluginFromByteArray(bytes)
                current = withTimeoutOrNull(5_000) {
                    snapshots.first { catalog.installedIn(it) != null }
                } ?: break
                if (catalog.shouldSelect(current)) {
                    val selected = checkNotNull(catalog.installedIn(current))
                    setSelectedPlugin(PluginAbility.METADATA, selected)
                    current = withTimeoutOrNull(5_000) {
                        snapshots.first { it.selectedPlugins[PluginAbility.METADATA]?.id == selected.id }
                    } ?: break
                }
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
