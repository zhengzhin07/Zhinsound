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

package org.spotube.spotube

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import com.yushosei.newpipe.extractor.NewPipe
import com.yushosei.newpipe.util.DefaultDownloaderImpl
import org.spotube.spotube.core.di.initKoin
import org.spotube.spotube.core.diagnostics.IosDiagnostics
import org.spotube.spotube.core.webview.SafariUserAgent
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.SYSTEM
import org.koin.compose.koinInject
import org.spotube.spotube.modules.plugin.PluginAbility
import org.spotube.spotube.modules.plugin.PluginManager
import org.spotube.spotube.modules.plugin.PluginManagerStates
import org.spotube.spotube.modules.plugin.ZhinCatalog
import org.spotube.spotube.modules.plugin.provisionZhinCatalogs
import org.spotube.spotube.modules.welcome.WelcomeRepository
import platform.Foundation.NSBundle

fun MainViewController(appearance: ZhinAppearance) = ComposeUIViewController(configure = {
    // Before anything else, so that startup crashes are recorded
    IosDiagnostics.install()
    initKoin()
    SafariUserAgent.prime()
}) {
    androidx.compose.runtime.CompositionLocalProvider(
        org.spotube.spotube.core.ui.component.LocalZhin provides appearance.design
    ) {
        InitNewPipe {
            App(reviewScene = appearance.review)
            appearance.review?.let { VerifyCatalogServices(it) }
        }
    }
}

@Composable
fun InitNewPipe(
    content: @Composable () -> Unit
) {
    val manager = koinInject<PluginManager>()
    val welcome = koinInject<WelcomeRepository>()
    var isInitialized by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        NewPipe.init(DefaultDownloaderImpl.initDefault())
        try {
            val ready = manager.provisionZhinCatalogs { catalog ->
                val path = checkNotNull(NSBundle.mainBundle.pathForResource(catalog.name, "smplug"))
                FileSystem.SYSTEM.read(path.toPath()) { readByteArray() }
            }
            if (ready && welcome.shouldShowOnboarding.value) {
                welcome.completeOnboarding()
                welcome.shouldShowOnboarding.first { !it }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The original setup and plugin screens remain usable if a package is damaged.
            Logger.withTag("ZhinCatalog").e(e) { "Local catalog setup failed" }
        }
        isInitialized = true
    }

    if (isInitialized) {
        content()
    }
}

/** Simulator review only. Resolve interfaces without starting playback or logging account data. */
@Composable
private fun VerifyCatalogServices(scene: String) {
    val manager = koinInject<PluginManager>()
    LaunchedEffect(scene) {
        val result = runCatching {
            withTimeout(60_000) {
                val data = manager.state.filterIsInstance<PluginManagerStates.Data>().first()
                val primary = checkNotNull(ZhinCatalog.YouTubeMusic.installedIn(data))
                val alternative = checkNotNull(ZhinCatalog.Spotify.installedIn(data))
                check(data.selectedPlugins[PluginAbility.METADATA]?.id == primary.id)
                check(data.plugins.count { PluginAbility.METADATA in it.abilities } == 2)
                manager.selectedMetadataPlugin.first { it?.pluginId == primary.id }!!.use {
                    metadataBrowseAPI
                    check(metadataSearchAPI.supportedSearchTypes.isNotEmpty())
                }
                manager.selectedAudioPlugin.first { it != null }!!.use { audioAPI }
                manager.selectedLyricsPlugin.first { it != null }!!.use { lyricsAPI }
                if (scene == "first" || scene == "home") {
                    manager.withPluginService(alternative) {
                        metadataBrowseAPI
                        check(metadataSearchAPI.supportedSearchTypes.isNotEmpty())
                    }
                }
                "ready generation=" + data.generation
            }
        }.getOrElse { "failed " + it::class.simpleName }
        // Allow Compose to finish a frame before the external test captures this screen.
        androidx.compose.runtime.withFrameNanos { }
        val path = manager.paths.getApplicationCacheDirPath().toPath() / "zhin-$scene.txt"
        FileSystem.SYSTEM.write(path) { writeUtf8(result) }
    }
}
