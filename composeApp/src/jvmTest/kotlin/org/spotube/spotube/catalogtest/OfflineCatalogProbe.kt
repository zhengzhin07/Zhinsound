// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.catalogtest

import java.io.File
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
                val requested = mutableListOf<String>()
                val ready = manager.provisionZhinCatalogs { source ->
                    requested.add(source.name)
                    File("native/Plugins/" + source.name + ".smplug").readBytes()
                }
                val snapshot = manager.state.filterIsInstance<PluginManagerStates.Data>().first()
                println("PROBE resources=" + requested + " generation=" + snapshot.generation +
                    " selected=" + snapshot.selectedPlugins.mapValues { it.value.name })
                check(ready)
                check(requested.size == if (args[0] == "first") ZhinCatalog.entries.size else 0)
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
                for (catalog in ZhinCatalog.entries.filter { it.ability == PluginAbility.AUDIO }) {
                    val plugin = checkNotNull(catalog.installedIn(snapshot))
                    check(plugin.zhinBundled)
                    manager.withPluginService(plugin) { audioAPI }
                    println("PROBE audio API ready " + catalog.name)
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
