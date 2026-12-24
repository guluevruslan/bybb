package io.github.guluevruslan.bybb.ui.figure

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

const val FIGURE_CYCLE_MS = 2800

fun cosineEase(phase: Float): Float =
    (0.5 - 0.5 * cos(phase.toDouble() * 2.0 * PI)).toFloat()

data class Point(val x: Float, val y: Float)

data class ViewBox(val x: Float, val y: Float, val width: Float, val height: Float)

enum class FigureMove(val key: String, val displayName: String) {
    ROW("row", "Тяга штанги в наклоне"),
    SQUAT("squat", "Приседание со штангой"),
    PULLUP("pullup", "Подтягивание"),
    BENCH("bench", "Жим лёжа"),
    CURL("curl", "Сгибание на бицепс"),
    PLANK("plank", "Планка"),
    PULLDOWN("pulldown", "Тяга верхнего блока"),
    CABLEROW("cablerow", "Тяга нижнего блока"),
    DEADLIFT("deadlift", "Становая тяга"),
    PRESS("press", "Жим стоя"),
    YOGA("yoga", "Йога"),
    MEDITATION("meditation", "Медитация"),
    STRETCH("stretch", "Растяжка"),
    RUN("run", "Бег"),
    WALK("walk", "Ходьба"),
    BIKE("bike", "Велосипед"),
    SWIM("swim", "Плавание"),
}

sealed interface FigurePathCommand

data class MoveTo(val x: Float, val y: Float) : FigurePathCommand

data class LineTo(val x: Float, val y: Float) : FigurePathCommand

data class QuadTo(val cx: Float, val cy: Float, val x: Float, val y: Float) : FigurePathCommand

data class ArcTo(
    val cx: Float,
    val cy: Float,
    val rx: Float,
    val ry: Float,
    val startAngleDegrees: Float,
    val sweepAngleDegrees: Float,
) : FigurePathCommand

data class Plate(
    val x: Float,
    val y: Float,
    val radius: Float,
    val ringRadius: Float,
    val gripRadius: Float,
)

data class FigureGeometry(
    val viewBox: ViewBox,
    val rig: List<FigurePathCommand>,
    val farLeg: List<Point>,
    val farArm: List<Point>,
    val plate: Plate,
    val torso: List<Point>,
    val leg: List<Point>,
    val head: Point,
    val hot: List<List<Point>>,
    val arm: List<Point>,
    val hotArm: List<List<Point>>,
)

private enum class HotPart { BACK, CHEST, BELLY, THIGH, UARM }

private val defaultRig = "M30 190 L170 190"

private data class Movement(
    val viewBox: ViewBox,
    val hip: Pair<Point, Point>,
    val lean: Pair<Float, Float>,
    val hand: Pair<Point, Point>? = null,
    val hand2: Pair<Point, Point>? = null,
    val rel: Point? = null,
    val foot: Pair<Point, Point>? = null,
    val foot2: Pair<Point, Point>? = null,
    val legs: Point? = null,
    val knee: Point? = null,
    val plateRadius: Float = 0f,
    val bar: Boolean = false,
    val hot: List<HotPart> = emptyList(),
    val rig: String? = null,
    val cable: Point? = null,
)

private fun p(x: Number, y: Number) = Point(x.toFloat(), y.toFloat())

private fun pair(x1: Number, y1: Number, x2: Number, y2: Number) =
    p(x1, y1) to p(x2, y2)

private fun same(x: Number, y: Number) = p(x, y) to p(x, y)

private fun viewBox(x: Number, y: Number, width: Number, height: Number) =
    ViewBox(x.toFloat(), y.toFloat(), width.toFloat(), height.toFloat())

private val movements: Map<FigureMove, Movement> = mapOf(
    FigureMove.ROW to Movement(
        viewBox = viewBox(28, 50, 144, 144),
        hip = pair(78, 104, 78, 104),
        lean = 62f to 58f,
        hand = pair(124, 136, 106, 106),
        foot = same(92, 180),
        plateRadius = 21f,
        hot = listOf(HotPart.BACK),
    ),
    FigureMove.SQUAT to Movement(
        viewBox = viewBox(18, 10, 166, 184),
        hip = pair(98, 100, 66, 142),
        lean = 4f to 42f,
        rel = p(8, 6),
        foot = same(100, 180),
        plateRadius = 23f,
        bar = true,
        hot = listOf(HotPart.THIGH),
    ),
    FigureMove.PULLUP to Movement(
        viewBox = viewBox(6, 8, 186, 186),
        hip = pair(96, 130, 86, 90),
        lean = 2f to 8f,
        hand = same(100, 22),
        legs = p(-30, 52),
        hot = listOf(HotPart.BACK),
        rig = "M60 22 L140 22",
    ),
    FigureMove.BENCH to Movement(
        viewBox = viewBox(10, 40, 164, 154),
        hip = pair(122, 124, 122, 124),
        lean = -90f to -90f,
        hand = pair(72, 67, 78, 108),
        foot = same(152, 180),
        plateRadius = 22f,
        hot = listOf(HotPart.CHEST),
        rig = "M42 141 L134 141 M56 141 L56 186 M120 141 L120 186",
    ),
    FigureMove.CURL to Movement(
        viewBox = viewBox(10, 10, 184, 184),
        hip = pair(96, 100, 96, 100),
        lean = 2f to -2f,
        hand = pair(108, 104, 124, 64),
        foot = same(98, 180),
        plateRadius = 10f,
        hot = listOf(HotPart.UARM),
    ),
    FigureMove.PLANK to Movement(
        viewBox = viewBox(6, 88, 188, 106),
        hip = pair(96, 146, 96, 142),
        lean = 80f to 82f,
        hand = same(176, 172),
        foot = same(16, 170),
        hot = listOf(HotPart.BELLY),
    ),
    FigureMove.PULLDOWN to Movement(
        viewBox = viewBox(0, -6, 200, 200),
        hip = pair(84, 136, 84, 136),
        lean = 2f to -10f,
        hand = pair(104, 30, 102, 84),
        foot = same(124, 180),
        hot = listOf(HotPart.BACK),
        cable = p(104, -20),
        rig = "M66 154 L104 154 M84 154 L84 186",
    ),
    FigureMove.CABLEROW to Movement(
        viewBox = viewBox(36, 50, 162, 144),
        hip = pair(66, 142, 66, 142),
        lean = 16f to -5f,
        hand = pair(134, 106, 92, 118),
        foot = same(138, 156),
        hot = listOf(HotPart.BACK),
        cable = p(192, 110),
        rig = "M44 160 L104 160 M56 160 L56 186 M150 134 L150 178",
    ),
    FigureMove.DEADLIFT to Movement(
        viewBox = viewBox(10, 10, 184, 184),
        hip = pair(62, 128, 90, 100),
        lean = 56f to 0f,
        hand = pair(106, 159, 98, 106),
        foot = same(92, 180),
        plateRadius = 23f,
        hot = listOf(HotPart.BACK, HotPart.THIGH),
    ),
    FigureMove.PRESS to Movement(
        viewBox = viewBox(-8, -34, 216, 228),
        hip = pair(96, 100, 96, 100),
        lean = 0f to 0f,
        hand = pair(116, 46, 100, -8),
        foot = same(98, 180),
        plateRadius = 18f,
        hot = listOf(HotPart.UARM),
    ),
    FigureMove.YOGA to Movement(
        viewBox = viewBox(20, 62, 172, 134),
        hip = pair(98, 112, 94, 104),
        lean = 128f to 134f,
        hand = same(168, 184),
        foot = same(50, 180),
        hot = listOf(HotPart.BACK),
    ),
    FigureMove.MEDITATION to Movement(
        viewBox = viewBox(24, 78, 152, 118),
        hip = pair(84, 174, 84, 172),
        lean = 1f to -1f,
        hand = same(122, 162),
        knee = p(128, 172),
        foot = same(98, 183),
    ),
    FigureMove.STRETCH to Movement(
        viewBox = viewBox(16, 76, 160, 120),
        hip = pair(56, 170, 56, 170),
        lean = 8f to 58f,
        hand = pair(106, 132, 138, 164),
        foot = same(138, 176),
        hot = listOf(HotPart.THIGH),
    ),
    FigureMove.RUN to Movement(
        viewBox = viewBox(4, 10, 184, 184),
        hip = pair(94, 104, 94, 98),
        lean = 14f to 14f,
        hand = pair(134, 74, 76, 98),
        hand2 = pair(76, 98, 134, 74),
        foot = pair(54, 158, 122, 174),
        foot2 = pair(122, 174, 54, 158),
        hot = listOf(HotPart.THIGH),
    ),
    FigureMove.WALK to Movement(
        viewBox = viewBox(6, 10, 184, 184),
        hip = pair(96, 102, 96, 102),
        lean = 4f to 4f,
        hand = pair(118, 100, 80, 106),
        hand2 = pair(80, 106, 118, 100),
        foot = pair(72, 178, 122, 178),
        foot2 = pair(122, 178, 72, 178),
        hot = listOf(HotPart.THIGH),
    ),
    FigureMove.BIKE to Movement(
        viewBox = viewBox(4, 24, 192, 172),
        hip = pair(74, 96, 74, 96),
        lean = 42f to 42f,
        hand = same(142, 96),
        foot = pair(98, 172, 102, 142),
        foot2 = pair(102, 142, 98, 172),
        hot = listOf(HotPart.THIGH),
        rig = "M20 164 A26 26 0 1 0 72 164 A26 26 0 1 0 20 164 " +
            "M128 164 A26 26 0 1 0 180 164 A26 26 0 1 0 128 164 " +
            "M46 164 L74 112 L136 112 L100 158 L46 164 M142 98 L154 164 M66 110 L84 110",
    ),
    FigureMove.SWIM to Movement(
        viewBox = viewBox(-16, 56, 232, 100),
        hip = pair(84, 104, 84, 106),
        lean = 84f to 88f,
        hand = pair(186, 86, 118, 140),
        legs = p(-78, 6),
        hot = listOf(HotPart.BACK),
        rig = "M-12 136 Q8 126 28 136 T60 136 T92 136 T124 136 T156 136 T188 136 T204 136",
    ),
)

private fun lerp(a: Point, b: Point, t: Float) =
    Point(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun lerp(a: Pair<Point, Point>, t: Float) = lerp(a.first, a.second, t)

private fun lerp(a: Pair<Float, Float>, t: Float) = a.first + (a.second - a.first) * t

private fun ik(a: Point, b: Point, l1: Float, l2: Float, s: Float): List<Point> {
    val dx = (b.x - a.x).toDouble()
    val dy = (b.y - a.y).toDouble()
    val l1d = l1.toDouble()
    val l2d = l2.toDouble()
    val d = max(4.0, min(sqrt(dx * dx + dy * dy), l1d + l2d - 0.01))
    val k = acos(max(-1.0, min(1.0, (l1d * l1d + d * d - l2d * l2d) / (2.0 * l1d * d))))
    val g = atan2(dy, dx)
    val sd = s.toDouble()
    val joint = Point(
        (a.x + l1d * cos(g + sd * k)).toFloat(),
        (a.y + l1d * sin(g + sd * k)).toFloat(),
    )
    val end = Point(
        (a.x + d * cos(g)).toFloat(),
        (a.y + d * sin(g)).toFloat(),
    )
    return listOf(a, joint, end)
}

private fun along(a: Point, b: Point, k: Float) =
    Point(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)

private fun shift(points: List<Point>, dx: Float, dy: Float) =
    points.map { Point(it.x + dx, it.y + dy) }

fun figureGeometry(move: FigureMove, t: Float): FigureGeometry {
    val m = movements.getValue(move)

    val hip = lerp(m.hip, t)
    val angle = lerp(m.lean, t) * PI.toFloat() / 180f
    val u = Point(sin(angle), -cos(angle))
    val f = Point(cos(angle), sin(angle))
    val sh = Point(hip.x + 50f * u.x, hip.y + 50f * u.y)

    val hand = m.rel?.let { Point(sh.x + it.x, sh.y + it.y) }
        ?: lerp(requireNotNull(m.hand), t)
    val foot = m.legs?.let { Point(hip.x + it.x, hip.y + it.y) }
        ?: lerp(requireNotNull(m.foot), t)

    val leg = m.knee?.let { listOf(hip, it, foot) }
        ?: ik(hip, foot, 42f, 41f, -1f)
    val arm = ik(sh, hand, 30f, 29f, 1f)

    val toe = when {
        m.knee != null -> Point(foot.x - 8f, foot.y + 1f)
        m.legs != null -> Point(leg[2].x - 10f, leg[2].y + 5f)
        move == FigureMove.PLANK -> Point(leg[2].x + 3f, leg[2].y + 9f)
        else -> Point(leg[2].x + 13f, leg[2].y + 2f)
    }
    val legPath = leg + toe

    val farLeg = if (m.foot2 != null) {
        val leg2 = ik(Point(hip.x + 5f, hip.y), lerp(m.foot2, t), 42f, 41f, -1f)
        leg2 + Point(leg2[2].x + 13f, leg2[2].y + 2f)
    } else {
        shift(legPath, 7f, -1f)
    }

    val farArm = if (m.hand2 != null) {
        ik(Point(sh.x + 4f, sh.y), lerp(m.hand2, t), 30f, 29f, 1f)
    } else {
        shift(arm, 6f, -1f)
    }

    fun side(k: Float, a: Float, b: Float): List<Point> =
        listOf(a, b).map { q ->
            Point(
                hip.x + 50f * q * u.x + k * f.x,
                hip.y + 50f * q * u.y + k * f.y,
            )
        }

    val hot = mutableListOf<List<Point>>()
    val hotArm = mutableListOf<List<Point>>()
    m.hot.forEach { part ->
        when (part) {
            HotPart.BACK -> hot += side(-6f, 0.38f, 0.98f)
            HotPart.CHEST -> hot += side(6f, 0.62f, 0.95f)
            HotPart.BELLY -> hot += side(6f, 0.1f, 0.62f)
            HotPart.THIGH -> hot += listOf(
                along(leg[0], leg[1], 0.15f),
                along(leg[0], leg[1], 0.85f),
            )
            HotPart.UARM -> hotArm += listOf(
                along(arm[0], arm[1], 0.15f),
                along(arm[0], arm[1], 0.8f),
            )
        }
    }

    val rig = parseFigurePath(m.rig ?: defaultRig).toMutableList()
    m.cable?.let { cable ->
        rig += MoveTo(cable.x, cable.y)
        rig += LineTo(arm[2].x, arm[2].y)
    }

    val plateCenter = if (m.bar) {
        Point(sh.x - 7f * f.x, sh.y - 7f * f.y - 6f)
    } else {
        arm[2]
    }
    val pr = m.plateRadius
    val plate = Plate(
        x = plateCenter.x,
        y = plateCenter.y,
        radius = pr,
        ringRadius = max(0f, pr * 0.62f),
        gripRadius = if (pr > 0f) 4f else 0f,
    )

    return FigureGeometry(
        viewBox = m.viewBox,
        rig = rig,
        farLeg = farLeg,
        farArm = farArm,
        plate = plate,
        torso = listOf(hip, Point(hip.x + 44f * u.x, hip.y + 44f * u.y)),
        leg = legPath,
        head = Point(sh.x + 19f * u.x + 2f * f.x, sh.y + 19f * u.y + 2f * f.y),
        hot = hot,
        arm = arm,
        hotArm = hotArm,
    )
}

private val rigToken = Regex("[MLQTA]|[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?")

internal fun parseFigurePath(d: String): List<FigurePathCommand> {
    val tokens = rigToken.findAll(d).map { it.value }.toList()
    val result = mutableListOf<FigurePathCommand>()
    var index = 0
    var command = ' '
    var current = Point(0f, 0f)
    var lastQuadControl: Point? = null

    fun number(): Float = tokens[index++].toFloat()

    while (index < tokens.size) {
        val token = tokens[index]
        if (token.length == 1 && token[0] in "MLQTA") {
            command = token[0]
            index++
        }
        when (command) {
            'M' -> {
                val x = number()
                val y = number()
                result += MoveTo(x, y)
                current = Point(x, y)
                lastQuadControl = null
                command = 'L'
            }
            'L' -> {
                val x = number()
                val y = number()
                result += LineTo(x, y)
                current = Point(x, y)
                lastQuadControl = null
            }
            'Q' -> {
                val cx = number()
                val cy = number()
                val x = number()
                val y = number()
                result += QuadTo(cx, cy, x, y)
                lastQuadControl = Point(cx, cy)
                current = Point(x, y)
            }
            'T' -> {
                val x = number()
                val y = number()
                val control = lastQuadControl?.let {
                    Point(2f * current.x - it.x, 2f * current.y - it.y)
                } ?: current
                result += QuadTo(control.x, control.y, x, y)
                lastQuadControl = control
                current = Point(x, y)
            }
            'A' -> {
                val rx = number()
                val ry = number()
                val rotation = number()
                val largeArc = number() != 0f
                val sweep = number() != 0f
                val x = number()
                val y = number()
                result += arcToCommand(current, x, y, rx, ry, rotation, largeArc, sweep)
                current = Point(x, y)
                lastQuadControl = null
            }
        }
    }
    return result
}

private fun arcToCommand(
    start: Point,
    x2: Float,
    y2: Float,
    rxIn: Float,
    ryIn: Float,
    rotationDegrees: Float,
    largeArc: Boolean,
    sweep: Boolean,
): FigurePathCommand {
    var rx = abs(rxIn.toDouble())
    var ry = abs(ryIn.toDouble())
    val x1 = start.x.toDouble()
    val y1 = start.y.toDouble()
    val ex = x2.toDouble()
    val ey = y2.toDouble()
    if (rx == 0.0 || ry == 0.0) return LineTo(x2, y2)

    val phi = rotationDegrees.toDouble() * PI / 180.0
    val cosPhi = cos(phi)
    val sinPhi = sin(phi)
    val dx2 = (x1 - ex) / 2.0
    val dy2 = (y1 - ey) / 2.0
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
    val cx = cosPhi * cxp - sinPhi * cyp + (x1 + ex) / 2.0
    val cy = sinPhi * cxp + cosPhi * cyp + (y1 + ey) / 2.0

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
