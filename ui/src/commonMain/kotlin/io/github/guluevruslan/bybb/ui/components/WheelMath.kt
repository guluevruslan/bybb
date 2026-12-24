package io.github.guluevruslan.bybb.ui.components

import kotlin.math.roundToInt

/**
 * Pure arithmetic of an endless wheel. A position is measured in rows as Float;
 * the integer position nearest to it holds the number in the middle of the wheel.
 */
object WheelMath {
    const val FLING_DECAY_SECONDS = 0.3f
    const val MAX_FLING_ROWS = 40

    fun wrap(value: Int, size: Int): Int {
        require(size > 0) { "Wheel size must be positive: $size" }
        val remainder = value % size
        return if (remainder < 0) remainder + size else remainder
    }

    fun valueAt(position: Float, size: Int): Int = wrap(position.roundToInt(), size)

    /**
     * The position of [value] closest to [position], taking the shorter way around the wheel.
     */
    fun nearestPosition(value: Int, position: Float, size: Int): Float {
        val target = wrap(value, size)
        val base = position.roundToInt()
        val current = wrap(base, size)
        var delta = wrap(target - current, size)
        if (delta > size / 2) delta -= size
        return (base + delta).toFloat()
    }

    /**
     * Position where a fling with [velocity] in rows per second comes to rest.
     * The decay distance is limited to [MAX_FLING_ROWS] rows and the result is a whole row.
     */
    fun settleTarget(position: Float, velocity: Float): Float {
        val distance = (velocity * FLING_DECAY_SECONDS)
            .coerceIn(-MAX_FLING_ROWS.toFloat(), MAX_FLING_ROWS.toFloat())
        return (position + distance).roundToInt().toFloat()
    }
}
