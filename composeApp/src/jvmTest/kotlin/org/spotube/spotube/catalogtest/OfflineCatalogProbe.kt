// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.catalogtest

import java.io.File
import androidx.datastore.preferences.core.edit
import okio.Path.Companion.toPath
import org.spotube.spotube.core.zipline.permissions.PublicSuffixListRepository
import co.touchlab.kermit.Logger
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.spotube.spotube.core.db.Database
import org.spotube.spotube.core.paths.Paths
import org.spotube.spotube.core.webview.WebViewController
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.modules.plugin.*
import kotlin.system.exitProcess

/** A fresh process for each transition. Run with zhinsound-build/qa/catalogs.sh on Linux. */
fun main(args: Array<String>) {
    try {
        require(args.size == 2)
        val base = File(checkNotNull(System.getenv("XDG_DATA_HOME")))
        val cache = File(checkNotNull(System.getenv("XDG_CACHE_HOME")))
        val home = File(System.getProperty("user.home"))
        check(home.name.startsWith("zhin-catalogs.") && home.isDirectory)
        check(base.parentFile == home && cache.parentFile == home)
        val paths = Paths()
        check(File(paths.getApplicationDataDirPath()).toPath().startsWith(base.toPath()))
        check(File(paths.getApplicationCacheDirPath()).toPath().startsWith(cache.toPath()))
        val db = Database(paths)
        val factory = HttpClientFactory()
        startKoin {
            modules(module {
                factory { (tag: String) -> Logger.withTag(tag) }
                single { db }
                single {
                    PublicSuffixListRepository({ cache.path.toPath() }, {
                        PublicSuffixListRepository.Download.Fetched(
                            File("composeApp/src/commonMain/composeResources/files/public_suffix_list.dat").readText(), null)
                    })
                }
                single { paths }
                single { factory }
                single { WebViewController(NavigationCommands()) }
            })
        }
        runBlocking {
            withTimeout(20_000) {
                val manager = PluginManager(db,paths,factory)
                // The first eight packages lived in native/Plugins before build 22.
                // Seed the on-disk database and quit so the upgrade runs in a fresh process.
                val previous = ZhinCatalog.entries.filter { File("native/Plugins", it.name + ".smplug").isFile }
                if (args[0] == "seed21") {
                    check(previous.size == 8)
                    val snapshots = manager.state.filterIsInstance<PluginManagerStates.Data>()
                    snapshots.first()
                    for (catalog in previous) {
                        val bytes = File("native/Plugins", catalog.name + ".smplug").readBytes()
                        manager.addPluginFromByteArray(catalog.verify(bytes))
                        val state = snapshots.first { catalog.installedIn(it) != null }
                        if (catalog in listOf(ZhinCatalog.Spotify, ZhinCatalog.SoundCloudAudio, ZhinCatalog.SpicyLyrics)) {
                            val entry = checkNotNull(catalog.installedIn(state))
                            manager.setSelectedPlugin(catalog.ability, entry)
                            snapshots.first { it.selectedPlugins[catalog.ability]?.id == entry.id }
                        }
                        db.settingsDataStore.edit { it[catalog.provisioned] = true }
                    }
                    println("PROBE PASS seed21")
                    return@withTimeout
                }
                val requested = mutableListOf<String>()
                val ready = manager.provisionZhinCatalogs { source ->
                    requested.add(source.name)
                    listOf("native/Plugins", "iosApp/Plugins").map { File(it, source.name + ".smplug") }
                        .single { it.isFile }.readBytes()
                }
                val snapshot = manager.state.filterIsInstance<PluginManagerStates.Data>().first()
                println("PROBE resources=" + requested + " generation=" + snapshot.generation +
                    " selected=" + snapshot.selectedPlugins.mapValues { it.value.name })
                check(ready)
                val expected = when (args[0]) {
                    "first" -> ZhinCatalog.entries.toList()
                    "upgrade" -> ZhinCatalog.entries - previous.toSet()
                    else -> emptyList()
                }
                check(requested.sorted() == expected.map { it.name }.sorted())
                check(snapshot.generation == ZhinCatalog.entries.size.toLong())
                check(snapshot.selectedPlugins[PluginAbility.METADATA]?.name == args[1])
                manager.selectedMetadataPlugin.first { it != null }!!.use {
                    metadataBrowseAPI
                    check(metadataSearchAPI.supportedSearchTypes.isNotEmpty())
                    Unit
                }
                val audioId = ZhinCatalog.SoundCloudAudio.installedIn(snapshot)!!.id
                val lyricsId = ZhinCatalog.SpicyLyrics.installedIn(snapshot)!!.id
                manager.selectedAudioPlugin.first { it?.pluginId == audioId }!!.use { audioAPI }
                manager.selectedLyricsPlugin.first { it?.pluginId == lyricsId }!!.use { lyricsAPI }
                check(PluginAbility.SCROBBLE !in snapshot.selectedPlugins)
                for (catalog in ZhinCatalog.entries.filter { it != ZhinCatalog.YouTubeMusic && it != ZhinCatalog.Spotify && it != ZhinCatalog.SpicyLyrics }) {
                    val plugin = checkNotNull(catalog.installedIn(snapshot))
                    check(plugin.zhinBundled)
                    if (catalog == ZhinCatalog.Piped || catalog == ZhinCatalog.Jellyfin) {
                        check(!manager.hasProviderSetup(plugin))
                    }
                    manager.withPluginService(plugin) {
                        for (role in plugin.abilities) when (role) {
                            PluginAbility.AUDIO -> audioAPI
                            PluginAbility.METADATA -> metadataSearchAPI
                            PluginAbility.LYRICS -> lyricsAPI
                            PluginAbility.SCROBBLE -> scrobbleAPI
                        }
                        Unit
                    }
                    println("PROBE API ready " + catalog.name)
                }
                println("PROBE selected API ready")
                val spotify = ZhinCatalog.Spotify.installedIn(snapshot)!!
                if (args[0] == "switch") {
                    manager.setSelectedPlugin(PluginAbility.METADATA, spotify)
                    manager.selectedMetadataPlugin.first { it?.pluginId == spotify.id }!!.use {
                        metadataBrowseAPI
                        check(metadataSearchAPI.supportedSearchTypes.isNotEmpty())
                        Unit
                    }
                    println("PROBE Spotify active")
                }
                if (args[0] == "remove") {
                    manager.removePlugin(ZhinCatalog.YouTubeMusic.installedIn(snapshot)!!)
                    manager.state.filterIsInstance<PluginManagerStates.Data>().first { ZhinCatalog.YouTubeMusic.installedIn(it) == null }
                }
                if (args[0] == "removed") {
                    check(ZhinCatalog.YouTubeMusic.installedIn(snapshot) == null)
                }
                println("PROBE PASS " + args[0])
            }
        }
        exitProcess(0)
    } catch (e: Throwable) {
        e.printStackTrace()
        exitProcess(1)
    }
}
