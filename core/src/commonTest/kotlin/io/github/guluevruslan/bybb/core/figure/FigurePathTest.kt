package io.github.guluevruslan.bybb.core.figure

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FigurePathTest {
    @Test
    fun parsesMoveAndLine() {
        assertEquals(
            listOf(MoveTo(10f, 20f), LineTo(30f, 40f)),
            parseFigurePath("M10 20 L30 40"),
        )
    }

    @Test
    fun parsesNegativeAndDecimalNumbers() {
        assertEquals(
            listOf(MoveTo(-2.5f, 0.5f), LineTo(3f, -4f)),
            parseFigurePath("M-2.5 .5 L3 -4"),
        )
    }

    @Test
    fun repeatsCoordinatesAfterOneLetter() {
        assertEquals(
            listOf(MoveTo(0f, 0f), LineTo(10f, 10f), LineTo(20f, 20f)),
            parseFigurePath("M0 0 10 10 20 20"),
        )
        assertEquals(
            listOf(
                MoveTo(0f, 0f),
                QuadTo(0f, 10f, 10f, 10f),
                QuadTo(20f, 0f, 30f, 10f),
            ),
            parseFigurePath("M0 0 Q0 10 10 10 20 0 30 10"),
        )
        assertEquals(
            listOf(MoveTo(0f, 0f), CubicTo(1f, 2f, 3f, 4f, 5f, 6f), CubicTo(7f, 8f, 9f, 10f, 11f, 12f)),
            parseFigurePath("M0 0 C1 2 3 4 5 6 7 8 9 10 11 12"),
        )
    }

    @Test
    fun reflectsQuadControlAfterQ() {
        assertEquals(
            listOf(
                MoveTo(0f, 0f),
                QuadTo(10f, 20f, 20f, 30f),
                QuadTo(30f, 40f, 40f, 30f),
            ),
            parseFigurePath("M0 0 Q10 20 20 30 T40 30"),
        )
    }

    @Test
    fun usesCurrentPointAsControlForTWithoutQ() {
        assertEquals(
            listOf(MoveTo(5f, 5f), QuadTo(5f, 5f, 10f, 20f)),
            parseFigurePath("M5 5 T10 20"),
        )
        assertEquals(
            listOf(LineTo(5f, 5f), QuadTo(5f, 5f, 10f, 20f)),
            parseFigurePath("L5 5 T10 20"),
        )
    }

    @Test
    fun parsesAbsoluteArc() {
        val commands = parseFigurePath("M0 0 A10 10 0 0 1 20 0")
        assertEquals(2, commands.size)
        val arc = commands[1] as ArcTo
        assertNear(10f, arc.cx)
        assertNear(0f, arc.cy)
        assertNear(10f, arc.rx)
        assertNear(10f, arc.ry)
        assertNear(180f, arc.startAngleDegrees)
        assertNear(180f, arc.sweepAngleDegrees)
    }

    @Test
    fun parsesRelativeArcAndRepeatsIt() {
        val commands = parseFigurePath("M10 10 a5 5 0 0 1 10 0 a5 5 0 0 1 10 0")
        assertEquals(3, commands.size)
        val first = commands[1] as ArcTo
        val second = commands[2] as ArcTo
        assertNear(15f, first.cx)
        assertNear(10f, first.cy)
        assertNear(5f, first.rx)
        assertNear(180f, first.startAngleDegrees)
        assertNear(180f, first.sweepAngleDegrees)
        assertNear(25f, second.cx)
        assertNear(10f, second.cy)
        assertNear(5f, second.rx)
    }

    @Test
    fun parsesCubicAfterMove() {
        val commands = parseFigurePath("M54.0 102.0 C22.0 -30.0 178.0 -30.0 146.0 102.0")
        assertEquals(
            listOf(
                MoveTo(54f, 102f),
                CubicTo(22f, -30f, 178f, -30f, 146f, 102f),
            ),
            commands,
        )
    }

    @Test
    fun parsesEmptyStringAsNothing() {
        assertTrue(parseFigurePath("").isEmpty())
    }

    private fun assertNear(expected: Float, actual: Float, tolerance: Float = 0.01f) {
        assertTrue(
            abs(expected - actual) <= tolerance,
            "expected $expected but was $actual",
        )
    }
}
