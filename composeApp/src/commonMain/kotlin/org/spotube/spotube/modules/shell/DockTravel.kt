package org.spotube.spotube.modules.shell

/** Accumulate only actual list movement and discard any distance on direction changes. */
internal class DockTravel(private val threshold: Float, private val onChange: (Boolean) -> Unit) {
    private var travel = 0f

    fun consume(delta: Float) {
        if (!delta.isFinite() || delta == 0f) return
        if (travel * delta < 0f) travel = 0f
        travel += delta
        if (kotlin.math.abs(travel) >= threshold) {
            onChange(travel < 0f)
            travel = 0f
        }
    }
}
