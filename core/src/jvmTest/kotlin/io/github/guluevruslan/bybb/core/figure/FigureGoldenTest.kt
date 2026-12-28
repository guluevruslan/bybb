package io.github.guluevruslan.bybb.core.figure

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.fail

class FigureGoldenTest {
    private data class GoldenRow(
        val move: String,
        val t: Float,
        val viewBox: List<Float>,
        val layers: List<String>,
        val plateNumbers: List<Float>,
    )

    @Test
    fun matchesGoldenGeometry() {
        val resource = FigureGoldenTest::class.java.getResourceAsStream("/figure-golden.txt")
            ?: fail("figure-golden.txt is missing from the classpath")
        val lines = resource.bufferedReader().use { it.readLines() }
            .filter { it.isNotBlank() }
        val header = lines.first()
        check(header.startsWith("#"))
        val rows = lines.drop(1)

        val differences = mutableListOf<String>()
        if (rows.size != 348) {
            differences += "file: expected 348 lines, actual ${rows.size}"
        }

        val seenMoves = mutableSetOf<FigureMove>()
        for (line in rows) {
            val parts = line.split('|')
            if (parts.size != 14) {
                differences += "line: expected 14 columns, actual ${parts.size}: $line"
                continue
            }
            val row = GoldenRow(
                move = parts[0],
                t = parts[1].toFloat(),
                viewBox = parts[2].trim().split(Regex("\\s+")).map { it.toFloat() },
                layers = parts.subList(3, 13),
                plateNumbers = parts[13].trim().split(Regex("\\s+")).map { it.toFloat() },
            )
            val move = FigureMove.byKey(row.move)
            if (move == FigureMove.NONE) {
                differences += "${row.move} ${row.t}: unknown movement"
                continue
            }
            seenMoves += move
            val actual = figureGeometry(move, row.t)
            val prefix = "${row.move} ${row.t}"

            val expectedViewBox = listOf(
                actual.viewBox.x,
                actual.viewBox.y,
                actual.viewBox.width,
                actual.viewBox.height,
            )
            if (
                row.viewBox.size != 4 ||
                !row.viewBox.indices.all { near(row.viewBox[it], expectedViewBox[it], 0.15f) }
            ) {
                differences += "$prefix viewBox: expected ${row.viewBox} actual $expectedViewBox"
            }

            val actualLayers = listOf(
                "rig" to actual.rig,
                "farLeg" to actual.farLeg,
                "farArm" to actual.farArm,
                "torso" to actual.torso,
                "leg" to actual.leg,
                "hot" to actual.hot,
                "bar" to actual.bar,
                "plates" to actual.plates,
                "arm" to actual.arm,
                "hotArm" to actual.hotArm,
            )
            for (i in actualLayers.indices) {
                val (name, actualCommands) = actualLayers[i]
                val expectedCommands = parseGoldenLayer(row.layers[i])
                val difference = compareLayer(expectedCommands, actualCommands)
                if (difference != null) {
                    differences += "$prefix $name: expected ${row.layers[i]} " +
                        "actual ${commandsText(actualCommands)} ($difference)"
                }
            }

            val actualNumbers = listOf(
                actual.head.x,
                actual.head.y,
                actual.plate.x,
                actual.plate.y,
                actual.plate.radius,
                actual.plate.ringRadius,
                actual.plate.gripRadius,
            )
            if (row.plateNumbers.size != 7 ||
                !row.plateNumbers.indices.all { near(row.plateNumbers[it], actualNumbers[it], 0.1f) }
            ) {
                differences += "$prefix head/plate: expected ${row.plateNumbers} actual $actualNumbers"
            }
        }

        val allMoves = FigureMove.entries.filter { it != FigureMove.NONE }.toSet()
        val missing = allMoves - seenMoves
        if (missing.isNotEmpty()) {
            differences += "file: missing movements ${missing.map { it.key }}"
        }

        if (differences.isNotEmpty()) {
            fail(
                "${differences.size} differences:\n" +
                    differences.take(40).joinToString("\n"),
            )
        }
    }

    private fun parseGoldenLayer(text: String): List<FigurePathCommand> =
        if (text.trim() == "M0 0") emptyList() else parseFigurePath(text)

    private fun compareLayer(
        expected: List<FigurePathCommand>,
        actual: List<FigurePathCommand>,
    ): String? {
        if (expected.size != actual.size) {
            return "expected ${expected.size} commands, actual ${actual.size}"
        }
        for (i in expected.indices) {
            val e = expected[i]
            val a = actual[i]
            if (e::class != a::class) {
                return "command $i: expected $e actual $a"
            }
            val mismatch = when (e) {
                is MoveTo -> !near(e.x, (a as MoveTo).x, 0.15f) || !near(e.y, a.y, 0.15f)
                is LineTo -> !near(e.x, (a as LineTo).x, 0.15f) || !near(e.y, a.y, 0.15f)
                is QuadTo -> !near(e.cx, (a as QuadTo).cx, 0.15f) ||
                    !near(e.cy, a.cy, 0.15f) ||
                    !near(e.x, a.x, 0.15f) ||
                    !near(e.y, a.y, 0.15f)
                is CubicTo -> !near(e.c1x, (a as CubicTo).c1x, 0.15f) ||
                    !near(e.c1y, a.c1y, 0.15f) ||
                    !near(e.c2x, a.c2x, 0.15f) ||
                    !near(e.c2y, a.c2y, 0.15f) ||
                    !near(e.x, a.x, 0.15f) ||
                    !near(e.y, a.y, 0.15f)
                is ArcTo -> !near(e.cx, (a as ArcTo).cx, 0.15f) ||
                    !near(e.cy, a.cy, 0.15f) ||
                    !near(e.rx, a.rx, 0.15f) ||
                    !near(e.ry, a.ry, 0.15f) ||
                    !nearAngle(e.startAngleDegrees, a.startAngleDegrees, 0.5f) ||
                    !nearAngle(e.sweepAngleDegrees, a.sweepAngleDegrees, 0.5f)
            }
            if (mismatch) {
                return "command $i: expected $e actual $a"
            }
        }
        return null
    }

    private fun near(expected: Float, actual: Float, tolerance: Float): Boolean {
        if (expected.isNaN() || actual.isNaN()) return false
        return abs(expected - actual) <= tolerance
    }

    private fun nearAngle(expected: Float, actual: Float, tolerance: Float): Boolean {
        if (expected.isNaN() || actual.isNaN()) return false
        val raw = abs(expected - actual) % 360f
        val difference = minOf(raw, 360f - raw)
        return difference <= tolerance
    }

    private fun commandsText(commands: List<FigurePathCommand>): String =
        if (commands.isEmpty()) "M0 0" else commands.joinToString(" ")
}
