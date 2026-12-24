package io.github.guluevruslan.bybb.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WheelMathTest {
    @Test
    fun wrapKeepsValuesInRange() {
        assertEquals(0, WheelMath.wrap(0, 24))
        assertEquals(23, WheelMath.wrap(23, 24))
        assertEquals(0, WheelMath.wrap(24, 24))
        assertEquals(1, WheelMath.wrap(25, 24))
        assertEquals(23, WheelMath.wrap(-1, 24))
        assertEquals(0, WheelMath.wrap(-24, 24))
        assertEquals(0, WheelMath.wrap(0, 60))
        assertEquals(59, WheelMath.wrap(59, 60))
        assertEquals(0, WheelMath.wrap(60, 60))
    }

    @Test
    fun valueAtRoundsTheNearestPosition() {
        assertEquals(0, WheelMath.valueAt(0f, 24))
        assertEquals(0, WheelMath.valueAt(0.4f, 24))
        assertEquals(1, WheelMath.valueAt(0.6f, 24))
        assertEquals(0, WheelMath.valueAt(-0.4f, 24))
        assertEquals(23, WheelMath.valueAt(-0.6f, 24))
        assertEquals(0, WheelMath.valueAt(24f, 24))
        assertEquals(59, WheelMath.valueAt(119.4f, 60))
        assertEquals(0, WheelMath.valueAt(119.6f, 60))
    }

    @Test
    fun nearestPositionTakesTheShorterWayAround() {
        assertEquals(24f, WheelMath.nearestPosition(0, 23f, 24))
        assertEquals(-1f, WheelMath.nearestPosition(23, 0f, 24))
        assertEquals(5f, WheelMath.nearestPosition(5, 4.6f, 24))
        assertEquals(24f, WheelMath.nearestPosition(0, 25f, 24))
        assertEquals(-1f, WheelMath.nearestPosition(59, 0f, 60))
        assertEquals(60f, WheelMath.nearestPosition(0, 59f, 60))
        assertEquals(12f, WheelMath.nearestPosition(12, 0f, 24))
        assertEquals(0f, WheelMath.nearestPosition(0, 0f, 24))
    }

    @Test
    fun settleTargetDecaysAndRoundsToWholeRow() {
        assertEquals(3f, WheelMath.settleTarget(3f, 0f))
        assertEquals(4f, WheelMath.settleTarget(3.6f, 0f))
        assertEquals(3f, WheelMath.settleTarget(3.4f, 0f))
        assertEquals(9f, WheelMath.settleTarget(3f, 20f))
        assertEquals(-3f, WheelMath.settleTarget(3f, -20f))
        assertEquals(33f, WheelMath.settleTarget(3f, 100f))
        assertEquals(43f, WheelMath.settleTarget(3f, 100_000f))
        assertEquals(40f, WheelMath.settleTarget(0f, 100_000f))
    }

    @Test
    fun settleTargetCapsTheFlingDistance() {
        val forward = WheelMath.settleTarget(0f, 100_000f)
        assertTrue(forward <= WheelMath.MAX_FLING_ROWS.toFloat())
        assertTrue(forward >= WheelMath.MAX_FLING_ROWS.toFloat() - 1f)
        val backward = WheelMath.settleTarget(0f, -100_000f)
        assertTrue(backward >= -WheelMath.MAX_FLING_ROWS.toFloat())
        assertTrue(backward <= -WheelMath.MAX_FLING_ROWS.toFloat() + 1f)
    }
}
