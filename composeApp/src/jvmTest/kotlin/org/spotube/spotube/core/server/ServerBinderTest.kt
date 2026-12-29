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


package org.spotube.spotube.core.server

import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import co.touchlab.kermit.Logger
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.audioplayer.*
import org.spotube.spotube.modules.settings.UserSettings
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ServerBinderTest {
    private val host = "127.0.0.1"

    private fun health(port: Int) =
        URI("http://$host:$port/health").toURL().readText()

    @Test
    fun playerUsesBoundPortOnConflict() = runBlocking {
        startKoin { modules(module { factory { (tag: String?) -> Logger.withTag(tag ?: "test") } }) }
        try {
            ServerSocket(0, 1, InetAddress.getByName(host)).use { blocker ->
                val requested = blocker.localPort
                val bound = startServerWithPortFallback(host, requested) {
                    routing { get("/stream/probe") { call.respondText("local fixture") } }
                }
                try {
                    val player = FakeAudioPlayer()
                    val settings = FakeSettingsProvider(UserSettings(playbackProxyServerPort = requested))
                    val endpoint = PlaybackProxyEndpoint()
                    val queue = DeviceAudioPlayerQueue(player, settings, FakeAudioPlayerQueueRepository(),
                        FakePluginProvider(), FakeBlacklistRepository(), endpoint.port)
                    val song = MetadataTrack("probe", "probe", 4000, null, null, emptyList(), null,
                        null, null, null, null, null)
                    val loading = async(start = CoroutineStart.UNDISPATCHED) {
                        queue.load(listOf(QueueEntry.StreamingTrack(song, url = "")))
                    }
                    assertTrue(!loading.isCompleted)
                    endpoint.bound.value = bound.port
                    loading.await()
                    val target = URI(player.lastLoadPlaylist!!.single().url)
                    assertEquals(bound.port, target.port)
                    assertEquals("local fixture", target.toURL().readText())
                    queue.load(listOf(QueueEntry.StreamingTrack(song, url = proxyTrackUrl(requested, song.id))))
                    assertEquals(target.toString(), player.lastLoadPlaylist!!.single().url)
                } finally {
                    bound.engine.stop(0, 500)
                }
            }
        } finally {
            stopKoin()
        }
    }

    @Test
    fun usesPreferredPortWhenFree() = runBlocking {
        val free = ServerSocket(0, 1, InetAddress.getByName(host)).use { it.localPort }
        val bound = startServerWithPortFallback(host, free) {
            routing { get("/health") { call.respondText("ok") } }
        }
        try {
            assertEquals(free, bound.port)
            assertTrue(!bound.usedFallback)
            assertEquals("ok", health(bound.port))
        } finally {
            bound.engine.stop(0, 500)
        }
    }

    @Test
    fun fallsBackToAnotherPortWhenPreferredIsTaken() = runBlocking {
        ServerSocket(0, 1, InetAddress.getByName(host)).use { blocker ->
            val taken = blocker.localPort
            val failures = mutableListOf<Int>()
            val bound = startServerWithPortFallback(host, taken, { port, _ -> failures += port }) {
                routing { get("/health") { call.respondText("ok") } }
            }
            try {
                assertNotEquals(taken, bound.port)
                assertTrue(bound.usedFallback)
                assertEquals(listOf(taken), failures)
                assertEquals("ok", health(bound.port))
            } finally {
                bound.engine.stop(0, 500)
            }
        }
    }
}
