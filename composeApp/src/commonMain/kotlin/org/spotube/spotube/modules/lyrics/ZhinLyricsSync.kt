// SPDX-License-Identifier: AGPL-3.0-or-later
package org.spotube.spotube.modules.lyrics

import org.spotube.spotube.modules.settings.LyricsSettings
import org.spotube.spotube.modules.settings.LYRICS_OFFSET_RANGE

internal const val MAX_RECORDING_OFFSET = 10_000

internal fun LyricsSettings.withRecordingOffset(id: String, offset: Int): LyricsSettings {
    if (id.isBlank()) return this
    val values = recordingOffsetsMs.toMutableMap()
    values.remove(id)
    if (offset != 0) values[id] = offset.coerceIn(-MAX_RECORDING_OFFSET, MAX_RECORDING_OFFSET)
    while (values.size > 150) values.remove(values.keys.first())
    return copy(recordingOffsetsMs = values)
}

internal fun LyricsSettings.timingOffset(id: String?): Int =
    offsetMs.coerceIn(LYRICS_OFFSET_RANGE) +
        (recordingOffsetsMs[id] ?: 0).coerceIn(-MAX_RECORDING_OFFSET, MAX_RECORDING_OFFSET)

/** Interpolate only between confirmed positions. Seeks and pauses snap immediately. */
internal fun confirmedLyricMs(from: Long, to: Long, elapsedMs: Long, playing: Boolean): Long {
    val delta = to - from
    if (!playing || delta !in 1L..550L) return to
    val span = minOf(85L, delta)
    return from + delta * elapsedMs.coerceIn(0L, span) / span
}
