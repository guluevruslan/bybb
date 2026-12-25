package io.github.guluevruslan.bybb.core.figure

import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

const val FIGURE_CYCLE_MS = 2800

fun cosineEase(phase: Float): Float =
    (0.5 - 0.5 * cos(phase.toDouble() * 2.0 * PI)).toFloat()

data class Point(val x: Float, val y: Float)

data class ViewBox(val x: Float, val y: Float, val width: Float, val height: Float)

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
    val farLeg: List<FigurePathCommand>,
    val farArm: List<FigurePathCommand>,
    val torso: List<FigurePathCommand>,
    val leg: List<FigurePathCommand>,
    val hot: List<FigurePathCommand>,
    val bar: List<FigurePathCommand>,
    val plates: List<FigurePathCommand>,
    val arm: List<FigurePathCommand>,
    val hotArm: List<FigurePathCommand>,
    val head: Point,
    val plate: Plate,
)

internal data class Vec(val x: Double, val y: Double)

private const val DEG = PI / 180.0

private val defaultRig = parseFigurePath("M30 190 L170 190")

private fun addPolyline(out: MutableList<FigurePathCommand>, points: List<Vec>) {
    if (points.isEmpty()) return
    out += MoveTo(points[0].x.toFloat(), points[0].y.toFloat())
    for (i in 1 until points.size) {
        out += LineTo(points[i].x.toFloat(), points[i].y.toFloat())
    }
}

private fun polyline(points: List<Vec>): List<FigurePathCommand> =
    buildList { addPolyline(this, points) }

private fun along(a: Vec, b: Vec, k: Double) =
    Vec(a.x + (b.x - a.x) * k, a.y + (b.y - a.y) * k)

private fun shift(points: List<Vec>, dx: Double) =
    points.map { Vec(it.x + dx, it.y - 1.0) }

private fun ik(a: Vec, b: Vec, l1: Double, l2: Double, s: Double): List<Vec> {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val d = max(4.0, min(hypot(dx, dy), l1 + l2 - 0.01))
    val k = acos(max(-1.0, min(1.0, (l1 * l1 + d * d - l2 * l2) / (2.0 * l1 * d))))
    val g = atan2(dy, dx)
    val joint = Vec(a.x + l1 * cos(g + s * k), a.y + l1 * sin(g + s * k))
    val end = Vec(a.x + d * cos(g), a.y + d * sin(g))
    return listOf(a, joint, end)
}

private fun limb(origin: Vec, angles: MixPoint, t: Double, tail: Double?): List<Vec> {
    val a = angles.at(t)
    val knee = Vec(
        origin.x + 42.0 * cos(a.x * DEG),
        origin.y + 42.0 * sin(a.x * DEG),
    )
    val end = Vec(
        knee.x + 41.0 * cos(a.y * DEG),
        knee.y + 41.0 * sin(a.y * DEG),
    )
    val length = tail ?: 13.0
    val angle = if (tail != null && tail != 0.0) a.y else a.y - 82.0
    val toe = Vec(
        end.x + length * cos(angle * DEG),
        end.y + length * sin(angle * DEG),
    )
    return listOf(origin, knee, end, toe)
}

private fun safeLength(dx: Double, dy: Double): Double {
    val length = hypot(dx, dy)
    return if (length == 0.0) 1.0 else length
}

fun figureGeometry(move: FigureMove, t: Float): FigureGeometry {
    require(move != FigureMove.NONE) { "NONE has no figure geometry" }
    val data = findMoveData(move)
    val phase = t.toDouble()
    return when (data) {
        is SideView -> sideGeometry(move, data, phase)
        is FrontView -> frontGeometry(data, phase)
    }
}

private fun sideGeometry(move: FigureMove, m: SideView, t: Double): FigureGeometry {
    val hip = m.hip.at(t)
    val lean = m.lean.at(t) * DEG
    val up = Vec(sin(lean), -cos(lean))
    val forward = Vec(cos(lean), sin(lean))
    val shoulderHeight = 50.0 + (m.rise?.at(t) ?: 0.0)
    val shoulder = Vec(
        hip.x + shoulderHeight * up.x,
        hip.y + shoulderHeight * up.y,
    )

    val hand = when {
        m.rel != null -> {
            val rel = m.rel.at(t)
            Vec(shoulder.x + rel.x, shoulder.y + rel.y)
        }
        m.hd != null -> Vec(shoulder.x + 3.0, shoulder.y + m.hd)
        m.aa != null -> {
            val angle = m.aa.at(t) * DEG
            Vec(shoulder.x + 58.0 * cos(angle), shoulder.y + 58.0 * sin(angle))
        }
        else -> requireNotNull(m.hand).at(t)
    }

    val near = m.la?.let { limb(hip, it, t, m.tl) }
    val foot = when {
        near != null -> near[2]
        m.legs != null -> {
            val offset = m.legs.at(t)
            Vec(hip.x + offset.x, hip.y + offset.y)
        }
        else -> requireNotNull(m.foot).at(t)
    }
    val leg = when {
        near != null -> near.take(3)
        m.knee != null -> listOf(hip, m.knee.at(t), foot)
        else -> ik(hip, foot, 42.0, 41.0, -1.0)
    }
    val arm = if (m.elb != null) {
        listOf(shoulder, m.elb.at(t), hand)
    } else {
        ik(shoulder, hand, 30.0, 29.0, 1.0)
    }
    val toe = when {
        m.tip != null -> m.tip.at(t)
        m.tilt != null -> {
            val angle = m.tilt.at(t) * DEG
            Vec(foot.x + 13.0 * cos(angle), foot.y + 13.0 * sin(angle))
        }
        m.sled -> Vec(foot.x - 9.0, foot.y - 9.0)
        near != null -> near[3]
        m.knee != null -> Vec(foot.x - 8.0, foot.y + 1.0)
        m.legs != null -> Vec(leg[2].x - 10.0, leg[2].y + 5.0)
        move == FigureMove.PLANK -> Vec(leg[2].x + 3.0, leg[2].y + 9.0)
        else -> Vec(leg[2].x + 13.0, leg[2].y + 2.0)
    }
    val legs = leg + toe

    val hipOffsetX = m.hx2 ?: 5.0
    val leg2 = m.foot2?.let {
        ik(Vec(hip.x + hipOffsetX, hip.y), it.at(t), 42.0, 41.0, -1.0)
    }
    val far2: List<Vec>? = when {
        m.knee2 != null -> {
            val end = requireNotNull(m.end2).at(t)
            listOf(
                Vec(hip.x + 4.0, hip.y),
                m.knee2.at(t),
                end,
                Vec(
                    end.x + (if (m.flat) 13.0 else 2.0),
                    end.y + (if (m.flat) 2.0 else 11.0),
                ),
            )
        }
        m.la2 != null -> limb(Vec(hip.x + hipOffsetX, hip.y), m.la2, t, m.tl)
        leg2 != null -> leg2 + Vec(leg2[2].x + 13.0, leg2[2].y + 2.0)
        else -> null
    }
    val arm2 = m.hand2?.let {
        ik(Vec(shoulder.x + 4.0, shoulder.y), it.at(t), 30.0, 29.0, 1.0)
    }

    fun sidePoint(depth: Double, a: Double, b: Double): List<Vec> =
        listOf(a, b).map { q ->
            Vec(
                hip.x + 50.0 * q * up.x + depth * forward.x,
                hip.y + 50.0 * q * up.y + depth * forward.y,
            )
        }

    val hotSegments = mutableListOf<List<Vec>>()
    val hotArmSegments = mutableListOf<List<Vec>>()

    val thighStart = leg[0]
    val thighEnd = leg[1]
    val thighLength = safeLength(thighEnd.x - thighStart.x, thighEnd.y - thighStart.y)
    var thighNormal = Vec(
        (thighEnd.y - thighStart.y) / thighLength,
        -(thighEnd.x - thighStart.x) / thighLength,
    )
    if (thighNormal.x * forward.x + thighNormal.y * forward.y > 0.0) {
        thighNormal = Vec(-thighNormal.x, -thighNormal.y)
    }
    fun thighOffset(k: Double, d: Double): Vec {
        val z = along(thighStart, thighEnd, k)
        return Vec(z.x + thighNormal.x * d, z.y + thighNormal.y * d)
    }

    for (part in m.hot) {
        when (part) {
            SideHot.BACK -> hotSegments += sidePoint(-6.0, 0.38, 0.98)
            SideHot.TRAP -> hotSegments += listOf(
                Vec(shoulder.x - 7.0 * forward.x - 16.0 * up.x, shoulder.y - 7.0 * forward.y - 16.0 * up.y),
                Vec(shoulder.x - 4.0 * forward.x + 3.0 * up.x, shoulder.y - 4.0 * forward.y + 3.0 * up.y),
            )
            SideHot.CHEST -> hotSegments += sidePoint(6.0, 0.62, 0.95)
            SideHot.BELLY -> hotSegments += sidePoint(6.0, 0.1, 0.62)
            SideHot.THIGH -> hotSegments += listOf(
                along(leg[0], leg[1], 0.15),
                along(leg[0], leg[1], 0.85),
            )
            SideHot.CALF -> {
                val a = leg[1]
                val b = leg[2]
                val width = safeLength(b.x - a.x, b.y - a.y)
                val e = Vec(-(b.y - a.y) / width, (b.x - a.x) / width)
                fun calfPoint(k: Double, d: Double): Vec {
                    val z = along(a, b, k)
                    return Vec(z.x + e.x * d, z.y + e.y * d)
                }
                hotSegments += listOf(calfPoint(0.15, 2.5), calfPoint(0.62, 2.5))
            }
            SideHot.GLUTE -> hotSegments += listOf(
                Vec(hip.x + 9.0 * up.x - 5.0 * forward.x, hip.y + 9.0 * up.y - 5.0 * forward.y),
                Vec(hip.x - 5.0 * forward.x, hip.y - 5.0 * forward.y),
                thighOffset(0.24, 3.0),
            )
            SideHot.HAM -> hotSegments += listOf(
                thighOffset(0.42, 2.5),
                thighOffset(0.88, 2.0),
            )
            SideHot.DELT -> hotArmSegments += listOf(
                arm[0],
                along(arm[0], arm[1], 0.45),
            )
            SideHot.FARM -> hotArmSegments += listOf(
                along(arm[1], arm[2], 0.1),
                along(arm[1], arm[2], 0.75),
            )
            SideHot.UARM -> hotArmSegments += listOf(
                along(arm[0], arm[1], 0.15),
                along(arm[0], arm[1], 0.8),
            )
        }
    }

    val rig = mutableListOf<FigurePathCommand>()
    rig += m.rig ?: defaultRig
    m.cable?.let { cable ->
        addPolyline(rig, listOf(cable.at(t), if (m.ankle) leg[2] else arm[2]))
    }

    val lower = leg[2]
    val upper = leg[1]
    val shinLength = safeLength(lower.x - upper.x, lower.y - upper.y)
    val shinNormal = Vec(
        -(lower.y - upper.y) / shinLength,
        (lower.x - upper.x) / shinLength,
    )

    if (m.back == 1) {
        addPolyline(
            rig,
            listOf(
                Vec(hip.x - 15.0 * forward.x - 4.0 * up.x, hip.y - 15.0 * forward.y - 4.0 * up.y),
                Vec(hip.x - 15.0 * forward.x + 58.0 * up.x, hip.y - 15.0 * forward.y + 58.0 * up.y),
            ),
        )
    }
    m.pole?.let { pole ->
        addPolyline(rig, listOf(arm[2], pole.at(t)))
    }
    m.pole2?.let { pole2 ->
        addPolyline(rig, listOf(requireNotNull(arm2)[2], pole2.at(t)))
    }
    m.ski?.let { ski ->
        val angle = ski.angleDegrees * DEG
        val feet = if (far2 != null) listOf(leg[2], far2[2]) else listOf(leg[2])
        for (end in feet) {
            val origin = Vec(end.x - 10.0 * sin(angle), end.y + 11.0 * cos(angle))
            addPolyline(
                rig,
                listOf(
                    Vec(origin.x + ski.start * cos(angle), origin.y + ski.start * sin(angle)),
                    Vec(origin.x + ski.end * cos(angle), origin.y + ski.end * sin(angle)),
                ),
            )
        }
    }
    m.racket?.let { racket ->
        val angle = racket.at(t) * DEG
        val handle = arm[2]
        addPolyline(
            rig,
            listOf(
                handle,
                Vec(handle.x + 21.0 * cos(angle), handle.y + 21.0 * sin(angle)),
            ),
        )
        val head = Vec(handle.x + 34.0 * cos(angle), handle.y + 34.0 * sin(angle))
        val startX = head.x - 13.0
        rig += MoveTo(startX.toFloat(), head.y.toFloat())
        rig += arcToCommand(
            startX, head.y, startX + 26.0, head.y,
            13.0, 13.0, 0.0, true, false,
        )
        rig += arcToCommand(
            startX + 26.0, head.y, startX, head.y,
            13.0, 13.0, 0.0, true, false,
        )
    }
    if (m.back == 2) {
        addPolyline(rig, listOf(Vec(46.0, 62.0), Vec(shoulder.x - 17.0, shoulder.y - 5.0)))
    }

    val tiltShift = m.tilt?.let { tilt ->
        val angle = tilt.at(t) * DEG
        13.0 * (cos(angle) - sin(angle)) / 2.0
    } ?: 0.0
    if (m.sled) {
        val base = Vec(foot.x - 1.0 + tiltShift, foot.y - 1.0 - tiltShift)
        addPolyline(rig, listOf(Vec(base.x - 17.0, base.y - 17.0), Vec(base.x + 19.0, base.y + 19.0)))
    }

    val pads = when {
        m.kpad -> polyline(listOf(Vec(upper.x - 16.0, upper.y - 13.0), Vec(upper.x + 6.0, upper.y - 13.0)))
        m.back == 2 -> polyline(
            listOf(
                Vec(shoulder.x - 17.0, shoulder.y - 5.0),
                Vec(shoulder.x - 8.0, shoulder.y - 9.0),
            ),
        )
        else -> emptyList()
    }
    val plateCenter = when {
        m.pad != null -> {
            val pad = m.pad
            Vec(
                lower.x - shinNormal.x * 14.0 * pad - (lower.x - upper.x) / shinLength * 7.0,
                lower.y - shinNormal.y * 14.0 * pad - (lower.y - upper.y) / shinLength * 7.0,
            )
        }
        m.ball != null -> m.ball.at(t)
        m.sled -> Vec(foot.x + 14.0 + tiltShift, foot.y - 14.0 - tiltShift)
        m.bar -> Vec(shoulder.x - 7.0 * forward.x, shoulder.y - 7.0 * forward.y - 6.0)
        else -> arm[2]
    }
    val radius = m.plateRadius

    val hotCommands = mutableListOf<FigurePathCommand>()
    for (segment in hotSegments) addPolyline(hotCommands, segment)
    val hotArmCommands = mutableListOf<FigurePathCommand>()
    for (segment in hotArmSegments) addPolyline(hotArmCommands, segment)

    val legCommands = mutableListOf<FigurePathCommand>()
    addPolyline(legCommands, legs)
    if (m.same) addPolyline(legCommands, requireNotNull(far2))
    val farLegCommands = if (m.same) {
        emptyList()
    } else {
        polyline(far2 ?: shift(legs, 7.0))
    }
    val farArmCommands = if (m.same) {
        emptyList()
    } else {
        polyline(arm2 ?: shift(arm, 6.0))
    }
    val headPosition = m.head?.at(t) ?: Vec(
        shoulder.x + 19.0 * up.x + 2.0 * forward.x,
        shoulder.y + 19.0 * up.y + 2.0 * forward.y,
    )
    val plateCommands = if (m.pack) polyline(sidePoint(-17.0, 0.42, 0.86)) else pads

    return FigureGeometry(
        viewBox = m.viewBox,
        rig = rig,
        farLeg = farLegCommands,
        farArm = farArmCommands,
        torso = polyline(
            listOf(
                hip,
                Vec(hip.x + 44.0 * up.x, hip.y + 44.0 * up.y),
            ),
        ),
        leg = legCommands,
        hot = hotCommands,
        bar = emptyList(),
        plates = plateCommands,
        arm = polyline(arm),
        hotArm = hotArmCommands,
        head = Point(headPosition.x.toFloat(), headPosition.y.toFloat()),
        plate = Plate(
            x = plateCenter.x.toFloat(),
            y = plateCenter.y.toFloat(),
            radius = radius.toFloat(),
            ringRadius = max(0.0, radius * 0.62).toFloat(),
            gripRadius = if (radius != 0.0) 4f else 0f,
        ),
    )
}

private fun frontGeometry(m: FrontView, t: Double): FigureGeometry {
    val c = m.center
    val hipY = m.hip.at(t)
    val shoulderY = hipY - m.torso.at(t)

    val rig = mutableListOf<FigurePathCommand>()
    rig += m.rig ?: defaultRig
    val legs = mutableListOf<FigurePathCommand>()
    val arms = mutableListOf<FigurePathCommand>()
    val hot = mutableListOf<FigurePathCommand>()
    val pads = mutableListOf<FigurePathCommand>()
    val hotArm = mutableListOf<FigurePathCommand>()
    val ends = mutableListOf<Vec>()

    for (s in listOf(1.0, -1.0)) {
        val handMix = if (s < 0) (m.hand2 ?: m.hand) else m.hand
        val footMix = if (s < 0) (m.foot2 ?: m.foot) else m.foot
        val kneeMix = if (s < 0) (m.knee2 ?: m.knee) else m.knee
        val elbMix = if (s < 0) (m.elb2 ?: m.elb) else m.elb

        fun atHand(): Vec {
            if (m.armAngle != null) {
                val angle = m.armAngle.at(t) * DEG
                return Vec(
                    c + s * (15.0 + 58.0 * cos(angle)),
                    shoulderY + 1.0 + 58.0 * sin(angle),
                )
            }
            val v = handMix.at(t)
            return Vec(c + s * v.x, v.y)
        }
        fun atPoint(p: MixPoint): Vec {
            val v = p.at(t)
            return Vec(c + s * v.x, v.y)
        }

        val hipPoint = Vec(c + s * 8.0, hipY)
        val leg = if (kneeMix != null) {
            listOf(hipPoint, atPoint(kneeMix), atPoint(footMix))
        } else {
            ik(hipPoint, atPoint(footMix), 42.0, 41.0, -s)
        }
        ends += leg[2]
        addPolyline(legs, leg + Vec(leg[2].x + s * 8.0, leg[2].y + 3.0))

        val shoulderPoint = Vec(c + s * 15.0, shoulderY + 1.0)
        val arm = if (elbMix != null) {
            listOf(shoulderPoint, atPoint(elbMix), atHand())
        } else {
            ik(shoulderPoint, atHand(), 30.0, 29.0, -s)
        }
        addPolyline(arms, arm)

        val handPoint = atHand()
        when (m.hot) {
            FrontHot.THIGH -> addPolyline(
                hot,
                listOf(
                    along(leg[0], leg[1], 0.25),
                    along(leg[0], leg[1], 0.85),
                ),
            )
            FrontHot.GLUTE -> if (!(m.one && s > 0)) {
                addPolyline(
                    hot,
                    listOf(
                        Vec(c + s * 12.0, hipY - 13.0),
                        Vec(c + s * 12.0, hipY - 1.0),
                        along(leg[0], leg[1], 0.4),
                    ),
                )
            }
            FrontHot.INNER -> addPolyline(
                hot,
                listOf(Vec(c + s * 7.0, hipY + 3.0), along(leg[0], leg[1], 0.8)),
            )
            FrontHot.CHEST -> addPolyline(
                hot,
                listOf(Vec(c + s * 5.0, shoulderY + 15.0), Vec(c + s * 15.0, shoulderY + 11.0)),
            )
            FrontHot.DELT -> if (!(m.one && s < 0)) {
                addPolyline(
                    hotArm,
                    listOf(
                        shoulderPoint,
                        along(shoulderPoint, atPoint(requireNotNull(elbMix)), 0.5),
                    ),
                )
            }
            FrontHot.BELLY -> if (s > 0) {
                addPolyline(hot, listOf(Vec(c, hipY - 36.0), Vec(c, hipY - 10.0)))
            }
            null -> Unit
        }

        if (m.cab1 != null && s > 0) {
            val cab1 = m.cab1.at(t)
            addPolyline(rig, listOf(Vec(cab1.x, cab1.y), handPoint))
        }
        if (m.db) {
            addPolyline(
                pads,
                listOf(Vec(handPoint.x, handPoint.y - 9.0), Vec(handPoint.x, handPoint.y + 9.0)),
            )
        }
        if (m.hpads) {
            addPolyline(
                pads,
                listOf(
                    Vec(handPoint.x - s * 7.0, handPoint.y - 2.0),
                    Vec(handPoint.x - s * 7.0, handPoint.y + 20.0),
                ),
            )
        }
        if (m.cab != null) {
            val cab = m.cab.at(t)
            addPolyline(rig, listOf(Vec(c + s * cab.x, cab.y), handPoint))
        }
        if (m.pads != null) {
            val px = leg[1].x + s * 13.0 * m.pads
            addPolyline(
                pads,
                listOf(Vec(px, leg[1].y + 4.0), Vec(px, leg[1].y + 26.0)),
            )
        }
    }

    if (m.rope != null) {
        val v = m.hand.at(t)
        val y = m.rope.at(t)
        rig += MoveTo((c - v.x).toFloat(), v.y.toFloat())
        rig += CubicTo(
            (c - 78.0).toFloat(),
            y.toFloat(),
            (c + 78.0).toFloat(),
            y.toFloat(),
            (c + v.x).toFloat(),
            v.y.toFloat(),
        )
    }

    val handY = m.hand.at(t).y
    val bar = if (m.bar) {
        polyline(listOf(Vec(16.0, handY), Vec(184.0, handY)))
    } else {
        emptyList()
    }
    val plates = if (m.bar) {
        polyline(listOf(Vec(28.0, handY - 20.0), Vec(28.0, handY + 20.0))) +
            polyline(listOf(Vec(172.0, handY - 20.0), Vec(172.0, handY + 20.0)))
    } else {
        pads.toList()
    }
    val torso = polyline(
        listOf(
            Vec(c - 6.0, shoulderY + 5.0),
            Vec(c + 6.0, shoulderY + 5.0),
            Vec(c + 1.0, hipY),
            Vec(c - 1.0, hipY),
            Vec(c - 6.0, shoulderY + 5.0),
        ),
    )
    val hasPlate = m.bell || m.ball
    val plateRadius = if (hasPlate) 13.0 else 0.0
    val plateX = c + (if (m.ball) m.hand.at(t).x else 0.0)
    val plateY = handY + (if (m.ball) 0.0 else 10.0)

    return FigureGeometry(
        viewBox = m.viewBox,
        rig = rig,
        farLeg = emptyList(),
        farArm = emptyList(),
        torso = torso,
        leg = legs,
        hot = hot,
        bar = bar,
        plates = plates,
        arm = arms,
        hotArm = hotArm,
        head = Point(c.toFloat(), (shoulderY - 19.0).toFloat()),
        plate = Plate(
            x = plateX.toFloat(),
            y = plateY.toFloat(),
            radius = plateRadius.toFloat(),
            ringRadius = (if (hasPlate) 8.0 else 0.0).toFloat(),
            gripRadius = 0f,
        ),
    )
}
