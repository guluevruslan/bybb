package io.github.guluevruslan.bybb.core.figure

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FigureGeometryTest {
    private fun assertClose(expected: Float, actual: Float, message: String) {
        assertTrue(abs(expected - actual) < 0.05f, "$message: expected $expected, was $actual")
    }

    @Test
    fun cosineEaseCoversCycle() {
        assertClose(0f, cosineEase(0f), "phase 0")
        assertClose(1f, cosineEase(0.5f), "phase 0.5")
        assertClose(0f, cosineEase(1f), "phase 1")
        assertClose(0.5f, cosineEase(0.25f), "phase 0.25")
        assertEquals(2800, FIGURE_CYCLE_MS)
    }
}
