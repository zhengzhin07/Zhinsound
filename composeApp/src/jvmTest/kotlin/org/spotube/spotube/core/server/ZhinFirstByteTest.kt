// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.server

import co.touchlab.kermit.Logger
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.URI
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*
import kotlin.time.TimeSource
import kotlinx.coroutines.*
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.spotube.plugin_interfaces.plugin_apis.audio.StreamProtocol
import org.spotube.spotube.modules.plugin.NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN

class ZhinFirstByteTest {
    @Test fun tapToFirstProxiedByte() = runBlocking {
        runCatching { stopKoin() }
        startKoin { modules(module { factory { (tag: String?) -> Logger.withTag(tag ?: "test") } }) }
        val requests = AtomicInteger()
        val origin = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        try {
            val payload = ByteArray(65536) { 42 }
            origin.createContext("/") { exchange ->
                requests.incrementAndGet()
                Thread.sleep(100)
                exchange.responseHeaders.add("Content-Type", "audio/mpeg")
                exchange.sendResponseHeaders(200, payload.size.toLong())
                exchange.responseBody.use { it.write(payload) }
            }
            origin.start()
            val url = "http://127.0.0.1:" + origin.address.port + "/fixture"
            val pool = ZhinWarmPool<String, String>()
            val calls = AtomicInteger()
            val main = NEWPIPE_YOUTUBE_BUILT_IN_PLUGIN
            val backup = main.copy(name = "Backup")
            val ids = listOf("prime", "cold", "ready", "cold2", "ready2")
            val streams = ids.associateWith { url to StreamProtocol.PROGRESSIVE }
            ProxyHarness(streams, beforeLookup = { id ->
                val result = ZhinAudioRotation().resolve<String>(
                    listOf(main, backup), false, { true }, overlap = true, hedgeMs = 75
                ) { candidate ->
                    if (candidate == main) {
                        pool.take(id) ?: awaitCancellation()
                    } else {
                        calls.incrementAndGet()
                        delay(350)
                        url
                    }
                }
                check(result == url)
            }).use { proxy ->
                for (id in ids) {
                    val before = requests.get()
                    val backups = calls.get()
                    if (id.startsWith("ready")) pool.prepare(id) { delay(350); url }
                    assertEquals(before, requests.get())
                    val start = TimeSource.Monotonic.markNow()
                    val request = URI(proxy.baseUrl + "/stream/" + id).toURL().openConnection()
                    request.connectTimeout = 5000
                    request.readTimeout = 5000
                    val first = request.getInputStream().use { it.read() }
                    val elapsed = start.elapsedNow().inWholeMilliseconds
                    assertEquals(42, first)
                    assertTrue(requests.get() > before)
                    assertEquals(if (id.startsWith("ready")) 0 else 1, calls.get() - backups)
                    println("ZHIN_FIRST_BYTE mode=" + id + " elapsedMs=" + elapsed)
                }
            }
        } finally {
            origin.stop(0)
            stopKoin()
        }
    }
}
