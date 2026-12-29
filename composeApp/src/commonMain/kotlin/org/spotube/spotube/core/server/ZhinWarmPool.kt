// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.core.server

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.TimeSource

/**
 * Small separate cache for visible results. A tap can join a pending lookup, but a speculative
 * failure is never a playback failure. A hint cannot save history, a preferred match or a URL
 * in the playback cache. A rejected, expired or already consumed URL cannot be handed out again.
 */
internal class ZhinWarmPool<K, V : Any>(
    private val limit: Int = 12,
    private val ttlMs: Long = 60_000,
    private val time: TimeSource = TimeSource.Monotonic
) {
    private class Slot<V>(val created: kotlin.time.TimeMark) {
        val ready = CompletableDeferred<V?>()
    }
    private val lock = Mutex()
    private val slots = mutableMapOf<K, Slot<V>>()

    suspend fun prepare(key: K, lookup: suspend () -> V?) {
        val slot = lock.withLock {
            slots.entries.removeAll { it.value.created.elapsedNow().inWholeMilliseconds >= ttlMs }
            if (key in slots || slots.size >= limit) return
            Slot<V>(time.markNow()).also { slots[key] = it }
        }
        try {
            slot.ready.complete(lookup())
        } finally {
            // Also release a listener when scrolling or backgrounding cancels this lookup.
            slot.ready.complete(null)
        }
    }

    suspend fun take(key: K): V? {
        val slot = lock.withLock { slots[key] } ?: return null
        if (slot.created.elapsedNow().inWholeMilliseconds >= ttlMs) return null
        val value = slot.ready.await() ?: return null
        return lock.withLock {
            if (slot.created.elapsedNow().inWholeMilliseconds >= ttlMs || slots[key] !== slot) return null
            slots.remove(key)
            value
        }
    }

    suspend fun invalidate(matches: (K) -> Boolean) = lock.withLock {
        slots.entries.removeAll { matches(it.key) }
    }
}
