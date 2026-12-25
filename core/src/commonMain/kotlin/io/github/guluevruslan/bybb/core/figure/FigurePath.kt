package io.github.guluevruslan.bybb.core.figure

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

sealed interface FigurePathCommand

data class MoveTo(val x: Float, val y: Float) : FigurePathCommand

data class LineTo(val x: Float, val y: Float) : FigurePathCommand

data class QuadTo(val cx: Float, val cy: Float, val x: Float, val y: Float) : FigurePathCommand

data class CubicTo(
    val c1x: Float,
    val c1y: Float,
    val c2x: Float,
    val c2y: Float,
    val x: Float,
    val y: Float,
) : FigurePathCommand

data class ArcTo(
    val cx: Float,
    val cy: Float,
    val rx: Float,
    val ry: Float,
    val startAngleDegrees: Float,
    val sweepAngleDegrees: Float,
) : FigurePathCommand

private val pathToken = Regex("[MLQTACa]|[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?")

fun parseFigurePath(d: String): List<FigurePathCommand> {
    val tokens = pathToken.findAll(d).map { it.value }.toList()
    val result = mutableListOf<FigurePathCommand>()
    var index = 0
    var command = ' '
    var currentX = 0.0
    var currentY = 0.0
    var lastQuadX: Double? = null
    var lastQuadY: Double? = null

    fun number(): Double = tokens[index++].toDouble()

    while (index < tokens.size) {
        val token = tokens[index]
        if (token.length == 1 && token[0] in "MLQTACa") {
            command = token[0]
            index++
        }
        when (command) {
            'M' -> {
                val x = number()
                val y = number()
                result += MoveTo(x.toFloat(), y.toFloat())
                currentX = x
                currentY = y
                lastQuadX = null
                lastQuadY = null
                command = 'L'
            }
            'L' -> {
                val x = number()
                val y = number()
                result += LineTo(x.toFloat(), y.toFloat())
                currentX = x
                currentY = y
                lastQuadX = null
                lastQuadY = null
            }
            'Q' -> {
                val cx = number()
                val cy = number()
                val x = number()
                val y = number()
                result += QuadTo(cx.toFloat(), cy.toFloat(), x.toFloat(), y.toFloat())
                lastQuadX = cx
                lastQuadY = cy
                currentX = x
                currentY = y
            }
            'T' -> {
                val x = number()
                val y = number()
                val controlX = lastQuadX?.let { 2.0 * currentX - it } ?: currentX
                val controlY = lastQuadY?.let { 2.0 * currentY - it } ?: currentY
                result += QuadTo(controlX.toFloat(), controlY.toFloat(), x.toFloat(), y.toFloat())
                lastQuadX = controlX
                lastQuadY = controlY
                currentX = x
                currentY = y
            }
            'C' -> {
                val c1x = number()
                val c1y = number()
                val c2x = number()
                val c2y = number()
                val x = number()
                val y = number()
                result += CubicTo(
                    c1x.toFloat(),
                    c1y.toFloat(),
                    c2x.toFloat(),
                    c2y.toFloat(),
                    x.toFloat(),
                    y.toFloat(),
                )
                currentX = x
                currentY = y
                lastQuadX = null
                lastQuadY = null
            }
            'A' -> {
                val rx = number()
                val ry = number()
                val rotation = number()
                val largeArc = number() != 0.0
                val sweep = number() != 0.0
                val x = number()
                val y = number()
                result += arcToCommand(currentX, currentY, x, y, rx, ry, rotation, largeArc, sweep)
                currentX = x
                currentY = y
                lastQuadX = null
                lastQuadY = null
            }
            'a' -> {
                val rx = number()
                val ry = number()
                val rotation = number()
                val largeArc = number() != 0.0
                val sweep = number() != 0.0
                val x = currentX + number()
                val y = currentY + number()
                result += arcToCommand(currentX, currentY, x, y, rx, ry, rotation, largeArc, sweep)
                currentX = x
                currentY = y
                lastQuadX = null
                lastQuadY = null
            }
        }
    }
    return result
}

internal fun arcToCommand(
    startX: Double,
    startY: Double,
    x2: Double,
    y2: Double,
    rxIn: Double,
    ryIn: Double,
    rotationDegrees: Double,
    largeArc: Boolean,
    sweep: Boolean,
): FigurePathCommand {
    var rx = abs(rxIn)
    var ry = abs(ryIn)
    if (rx == 0.0 || ry == 0.0) return LineTo(x2.toFloat(), y2.toFloat())

    val phi = rotationDegrees * PI / 180.0
    val cosPhi = cos(phi)
    val sinPhi = sin(phi)
    val dx2 = (startX - x2) / 2.0
    val dy2 = (startY - y2) / 2.0
    val x1p = cosPhi * dx2 + sinPhi * dy2
    val y1p = -sinPhi * dx2 + cosPhi * dy2

    val lambda = x1p * x1p / (rx * rx) + y1p * y1p / (ry * ry)
    if (lambda > 1.0) {
        val factor = sqrt(lambda)
        rx *= factor
        ry *= factor
    }

    val numerator = rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p
    val denominator = rx * rx * y1p * y1p + ry * ry * x1p * x1p
    val sign = if (largeArc != sweep) 1.0 else -1.0
    val coefficient = sign * sqrt(max(0.0, numerator / denominator))
    val cxp = coefficient * (rx * y1p / ry)
    val cyp = coefficient * (-ry * x1p / rx)
    val cx = cosPhi * cxp - sinPhi * cyp + (startX + x2) / 2.0
    val cy = sinPhi * cxp + cosPhi * cyp + (startY + y2) / 2.0

    val ux = (x1p - cxp) / rx
    val uy = (y1p - cyp) / ry
    val vx = (-x1p - cxp) / rx
    val vy = (-y1p - cyp) / ry

    val startAngle = atan2(uy, ux)
    var sweepAngle = atan2(ux * vy - uy * vx, ux * vx + uy * vy)
    if (!sweep && sweepAngle > 0) sweepAngle -= 2.0 * PI
    if (sweep && sweepAngle < 0) sweepAngle += 2.0 * PI

    return ArcTo(
        cx = cx.toFloat(),
        cy = cy.toFloat(),
        rx = rx.toFloat(),
        ry = ry.toFloat(),
        startAngleDegrees = (startAngle * 180.0 / PI).toFloat(),
        sweepAngleDegrees = (sweepAngle * 180.0 / PI).toFloat(),
    )
}
