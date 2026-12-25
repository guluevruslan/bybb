package io.github.guluevruslan.bybb.ui.figure

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FigurePoseTest {
    private val sampleTs = listOf(0f, 0.1f, 0.25f, 0.5f, 0.75f, 0.9f, 1f)

    private fun distance(a: Point, b: Point): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }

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

    @Test
    fun limbLengthsStayConstant() {
        for (move in FigureMove.entries.filter { it != FigureMove.NONE }) {
            for (t in sampleTs) {
                val geometry = figureGeometry(move, t)

                assertClose(30f, distance(geometry.arm[0], geometry.arm[1]), "$move arm upper at t=$t")
                assertClose(29f, distance(geometry.arm[1], geometry.arm[2]), "$move arm lower at t=$t")

                assertClose(30f, distance(geometry.farArm[0], geometry.farArm[1]), "$move far arm upper at t=$t")
                assertClose(29f, distance(geometry.farArm[1], geometry.farArm[2]), "$move far arm lower at t=$t")

                if (move != FigureMove.MEDITATION) {
                    assertClose(42f, distance(geometry.leg[0], geometry.leg[1]), "$move leg upper at t=$t")
                    assertClose(41f, distance(geometry.leg[1], geometry.leg[2]), "$move leg lower at t=$t")
                    assertClose(42f, distance(geometry.farLeg[0], geometry.farLeg[1]), "$move far leg upper at t=$t")
                    assertClose(41f, distance(geometry.farLeg[1], geometry.farLeg[2]), "$move far leg lower at t=$t")
                }
            }
        }
    }

    @Test
    fun figureStaysInsideViewBox() {
        for (move in FigureMove.entries.filter { it != FigureMove.NONE }) {
            for (t in listOf(0f, 1f)) {
                val geometry = figureGeometry(move, t)
                val vb = geometry.viewBox
                val minX = vb.x
                val minY = vb.y
                val maxX = vb.x + vb.width
                val maxY = vb.y + vb.height

                fun check(point: Point, label: String) {
                    assertTrue(
                        point.x >= minX - 0.01f && point.x <= maxX + 0.01f &&
                            point.y >= minY - 0.01f && point.y <= maxY + 0.01f,
                        "$move $label at t=$t is (${point.x}, ${point.y}) outside $vb",
                    )
                }

                geometry.farLeg.forEach { check(it, "far leg") }
                geometry.farArm.forEach { check(it, "far arm") }
                geometry.torso.forEach { check(it, "torso") }
                geometry.leg.forEach { check(it, "leg") }
                geometry.arm.forEach { check(it, "arm") }
                geometry.hot.flatten().forEach { check(it, "hot") }
                geometry.hotArm.flatten().forEach { check(it, "hot arm") }

                check(
                    Point(geometry.head.x - 11.5f, geometry.head.y - 11.5f),
                    "head top left",
                )
                check(
                    Point(geometry.head.x + 11.5f, geometry.head.y + 11.5f),
                    "head bottom right",
                )
                check(
                    Point(
                        geometry.plate.x - geometry.plate.radius,
                        geometry.plate.y - geometry.plate.radius,
                    ),
                    "plate top left",
                )
                check(
                    Point(
                        geometry.plate.x + geometry.plate.radius,
                        geometry.plate.y + geometry.plate.radius,
                    ),
                    "plate bottom right",
                )
            }
        }
    }

    @Test
    fun allMovementsProducePlateGripWhenWeighted() {
        for (move in FigureMove.entries.filter { it != FigureMove.NONE }) {
            val geometry = figureGeometry(move, 0f)
            assertTrue(geometry.arm.size == 3, "$move arm points")
            assertTrue(geometry.leg.size >= 3, "$move leg points")
            assertTrue(geometry.farLeg.size >= 3, "$move far leg points")
            assertTrue(geometry.farArm.size == 3, "$move far arm points")
            assertTrue(geometry.torso.size == 2, "$move torso points")
            if (geometry.plate.radius > 0f) {
                assertEquals(4f, geometry.plate.gripRadius, "$move grip")
            } else {
                assertEquals(0f, geometry.plate.gripRadius, "$move grip")
            }
        }
    }
}
