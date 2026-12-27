/*
 * Provider adapter for Zhinsound's SwiftUI host.
 * Distributed under the GNU Affero General Public License, version 3 or later.
 */
package org.spotube.spotube

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okio.FileSystem
import okio.Path.Companion.toPath
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.spotube.plugin_interfaces.plugin_apis.metadata.search.MetadataSearchResult
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.db.Database
import org.spotube.spotube.core.navigation.NavigationCommands
import org.spotube.spotube.core.network.HttpClientFactory
import org.spotube.spotube.core.network.github.GitHubCacheStore
import org.spotube.spotube.core.network.github.GitHubClient
import org.spotube.spotube.core.paths.Paths
import org.spotube.spotube.core.webview.WebViewController
import org.spotube.spotube.core.zipline.PluginService
import org.spotube.spotube.core.zipline.permissions.PublicSuffixListRepository
import org.spotube.spotube.modules.plugin.PluginAbility
import org.spotube.spotube.modules.plugin.PluginCapability
import org.spotube.spotube.modules.plugin.PluginEntry
import org.spotube.spotube.modules.plugin.PluginManager
import org.spotube.spotube.modules.plugin.PluginManagerStates
import org.spotube.spotube.modules.plugin.displayedCookieDomains
import org.spotube.spotube.modules.plugin.isBuiltIn
import kotlin.io.encoding.Base64
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class ZhinsoundProviderInfo internal constructor(
    val id: String,
    val name: String,
    val requiresLogin: Boolean,
    val isSignedIn: Boolean
)

class ZhinsoundProviderPackage internal constructor(
    val name: String,
    val author: String,
    val version: String,
    val permissions: List<String>,
    val cookieDomains: List<String>
)

class ZhinsoundProviderTrack internal constructor(
    val id: String,
    val title: String,
    val artist: String
)

class ZhinsoundProviderError(message: String) : Exception(message)

/** Same plugin installation, permissions and account store as the upstream iOS host. */
class ZhinsoundProviderBridge : KoinComponent {
    private val manager: PluginManager by inject()
    private val web: WebViewController by inject()

    // Keep catalog credentials and installation state separate from older IPA builds.
    private fun startProviderRuntime() {
        if (started) return
        val catalogPaths = Paths("ZhinsoundCatalog")
        FileSystem.SYSTEM.createDirectories(catalogPaths.getApplicationDataDirPath().toPath())
        FileSystem.SYSTEM.createDirectories(catalogPaths.getApplicationCacheDirPath().toPath())
        startKoin {
            modules(module {
                factory { (tag: String?) -> Logger.withTag(tag ?: "Zhinsound") }
                single { catalogPaths }
                single { Database(get()) }
                single { HttpClientFactory() }
                single { NavigationCommands() }
                single { WebViewController(get()) }
                single { PublicSuffixListRepository.create(get(), get()) }
                single { PluginManager(get(), get(), get(), includeBuiltIns = false) }
                single {
                    GitHubClient(
                        httpClient = get<HttpClientFactory>().default,
                        store = GitHubCacheStore(get<Database>().githubCacheDataStore),
                        userAgent = "Zhinsound/${AppBuildInfo.VERSION}"
                    )
                }
            })
        }
        started = true
    }

    @Throws(ZhinsoundProviderError::class, CancellationException::class)
    suspend fun selectProvider(repository: String): ZhinsoundProviderInfo? = onMain("Không đọc được nguồn nhạc.") {
        val state = manager.state.filterIsInstance<PluginManagerStates.Data>().first()
        val entry = state.plugins.firstOrNull { it.supported && it.repository == repository }
            ?: return@onMain null
        if (state.selectedPlugins[PluginAbility.METADATA]?.id != entry.id) {
            manager.setSelectedPlugin(PluginAbility.METADATA, entry)
        }
        readInfo(entry, activeService(entry))
    }

    @Throws(ZhinsoundProviderError::class, CancellationException::class)
    suspend fun reviewPackage(base64: String): ZhinsoundProviderPackage =
        onMain("Không đọc được tệp plugin Spotube.") {
            manager.dismissInstall()
            manager.preparePlugin(Base64.decode(base64))
            val pending = manager.pendingPlugin.value
                ?: throw ZhinsoundProviderError("Plugin thiếu thông tin cài đặt.")
            val entry = pending.entry
            if (!entry.supported || pending.bytes == null) {
                manager.dismissInstall()
                throw ZhinsoundProviderError(
                    "Plugin này không nằm trong danh sách nguồn danh mục đã xác minh."
                )
            }
            ZhinsoundProviderPackage(
                entry.name, entry.author, entry.version,
                entry.capabilities.map {
                    when (it) {
                        PluginCapability.PERSISTENT_STORAGE -> "Lưu dữ liệu phiên trong Zhinsound"
                        PluginCapability.NETWORK_REQUESTS -> "Kết nối mạng"
                        PluginCapability.WEBVIEW -> "Mở trang đăng nhập của nhà cung cấp"
                        PluginCapability.NEWPIPE -> "Trích xuất bằng NewPipe"
                    }
                },
                entry.displayedCookieDomains
            )
        }

    fun cancelInstall() {
        if (started) manager.dismissInstall()
    }

    @Throws(ZhinsoundProviderError::class, CancellationException::class)
    suspend fun install(): ZhinsoundProviderInfo = onMain("Cài plugin thất bại.") {
        val pending = manager.pendingPlugin.value?.takeIf { it.entry.supported }
            ?: throw ZhinsoundProviderError("Hãy xem lại quyền của plugin trước khi cài.")
        val bytes = pending.bytes
            ?: throw ZhinsoundProviderError("Không có tệp plugin để cài.")
        val before = manager.state.filterIsInstance<PluginManagerStates.Data>().first()
        try {
            manager.addPluginFromByteArray(
                bytes,
                allowReplacingInstalled = pending.kind != PluginManager.InstallPromptKind.INSTALL,
                expectedPluginId = pending.entry.id
            )
        } finally {
            manager.dismissInstall()
        }
        val installed = withTimeoutOrNull(10.seconds) {
            manager.state.filterIsInstance<PluginManagerStates.Data>()
                .first { state ->
                    state.generation != before.generation &&
                        state.plugins.any { it.id == pending.entry.id }
                }
                .plugins.first { it.id == pending.entry.id }
        } ?: throw ZhinsoundProviderError("Chưa cập nhật được trạng thái cài plugin.")
        manager.setSelectedPlugin(PluginAbility.METADATA, installed)
        readInfo(installed, activeService(installed))
    }

    @Throws(ZhinsoundProviderError::class, CancellationException::class)
    suspend fun signIn(): ZhinsoundProviderInfo = accountAction(signOut = false)

    @Throws(ZhinsoundProviderError::class, CancellationException::class)
    suspend fun signOut(): ZhinsoundProviderInfo = accountAction(signOut = true)

    private suspend fun accountAction(signOut: Boolean): ZhinsoundProviderInfo =
        onMain(if (signOut) "Không đăng xuất được." else "Đăng nhập chưa hoàn tất.") {
            val entry = currentEntry()
            val service = activeService(entry)
            val keepSession = withTimeoutOrNull(5.minutes) {
                service.use { if (signOut) coreAPI.logout() else coreAPI.login() }
                true
            }
            if (keepSession != true) {
                throw ZhinsoundProviderError("Phiên xác thực đã hết thời gian.")
            }
            if (service.use { coreAPI.requiresAuthentication }) {
                val updated = withTimeoutOrNull(3.seconds) {
                    service.loggedInFlow.first { it != signOut }
                    true
                }
                if (updated != true) {
                    throw ZhinsoundProviderError(if (signOut) "Phiên vẫn còn hoạt động." else "Nhà cung cấp chưa xác nhận đăng nhập.")
                }
            }
            readInfo(entry, service)
        }

    @Throws(ZhinsoundProviderError::class, CancellationException::class)
    suspend fun findTracks(query: String): List<ZhinsoundProviderTrack> =
        onMain("Không tìm được bài. Kiểm tra mạng và phiên đăng nhập.") {
            val entry = currentEntry()
            val service = activeService(entry)
            service.use {
                requireAccount(coreAPI.requiresAuthentication, service.loggedInFlow.value)
                val results = withTimeoutOrNull(20.seconds) { metadataSearchAPI.search(query.trim()) }
                    ?: throw ZhinsoundProviderError("Nguồn tìm kiếm phản hồi chậm. Hãy thử lại.")
                results
                    .filterIsInstance<MetadataSearchResult.Track>()
                    .map { it.data.toProviderTrack() }
                    .distinctBy { it.id }
                    .take(60)
            }
        }

    fun activeLoginPage(): Int = if (!started || web.currentPluginId == null) 0 else web.currentSession

    fun loginViewController(session: Int) = zhinsoundLoginViewController(web, session)

    fun closeLoginPage(session: Int) {
        if (started && web.currentSession == session && web.currentPluginId != null) web.closeWebview()
    }

    private suspend fun currentEntry(): PluginEntry =
        manager.state.filterIsInstance<PluginManagerStates.Data>().first().selectedPlugins[PluginAbility.METADATA]
            ?.takeIf { it.supported } ?: throw ZhinsoundProviderError("Hãy cài nguồn nhạc trước.")

    private suspend fun activeService(entry: PluginEntry): PluginService =
        withTimeoutOrNull(25.seconds) {
            manager.ziplineServices.first {
                it?.get(PluginAbility.METADATA)?.pluginId == entry.id
            }?.get(PluginAbility.METADATA)
        } ?: throw ZhinsoundProviderError("Plugin chưa khởi động được. Hãy kiểm tra phiên bản của nguồn nhạc.")

    private suspend fun readInfo(entry: PluginEntry, service: PluginService): ZhinsoundProviderInfo =
        service.use {
            ZhinsoundProviderInfo(entry.id, entry.name, coreAPI.requiresAuthentication, service.loggedInFlow.value)
        }

    private fun requireAccount(required: Boolean, signedIn: Boolean) {
        if (required && !signedIn) throw ZhinsoundProviderError("Hãy đăng nhập lại để dùng nguồn nhạc.")
    }

    private suspend fun <T> onMain(message: String, block: suspend () -> T): T = withContext(Dispatchers.Main) {
        try {
            startProviderRuntime()
            block()
        } catch (error: CancellationException) {
            throw error
        } catch (error: ZhinsoundProviderError) {
            throw error
        } catch (_: Exception) {
            throw ZhinsoundProviderError(message)
        }
    }

    private val PluginEntry.supported: Boolean
        get() = !isBuiltIn && PluginCapability.NEWPIPE !in capabilities &&
            PluginAbility.METADATA in abilities && PluginAbility.AUDIO !in abilities &&
            repository in catalogRepositories

    private fun MetadataTrack.toProviderTrack() = ZhinsoundProviderTrack(
        id, title, artists.joinToString { it.name }
    )

    private companion object {
        var started = false
        val catalogRepositories = setOf(
            "https://github.com/sonic-liberation/spotube-plugin-spotify",
            "https://github.com/piper-plumber/spotube-plugin-youtube-music"
        )
    }
}
