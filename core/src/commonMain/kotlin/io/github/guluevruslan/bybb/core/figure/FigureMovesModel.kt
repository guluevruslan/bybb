package io.github.guluevruslan.bybb.core.figure

internal data class MixNumber(val from: Double, val to: Double) {
    fun at(t: Double): Double = from + (to - from) * t
}

internal fun number(value: Number) = MixNumber(value.toDouble(), value.toDouble())

internal fun movingNumber(from: Number, to: Number) =
    MixNumber(from.toDouble(), to.toDouble())

internal data class MixPoint(
    val fromX: Double,
    val fromY: Double,
    val toX: Double,
    val toY: Double,
) {
    fun at(t: Double): Vec =
        Vec(fromX + (toX - fromX) * t, fromY + (toY - fromY) * t)
}

internal fun point(x: Number, y: Number) =
    MixPoint(x.toDouble(), y.toDouble(), x.toDouble(), y.toDouble())

internal fun movingPoint(x1: Number, y1: Number, x2: Number, y2: Number) =
    MixPoint(x1.toDouble(), y1.toDouble(), x2.toDouble(), y2.toDouble())

internal fun vb(x: Number, y: Number, width: Number, height: Number) =
    ViewBox(x.toFloat(), y.toFloat(), width.toFloat(), height.toFloat())

internal enum class SideHot { BACK, TRAP, CHEST, BELLY, THIGH, CALF, GLUTE, HAM, DELT, FARM, UARM }

internal enum class FrontHot { THIGH, GLUTE, INNER, CHEST, DELT, BELLY }

internal data class Ski(val start: Double, val end: Double, val angleDegrees: Double)

internal sealed interface MoveData

internal data class SideView(
    val viewBox: ViewBox,
    val hip: MixPoint,
    val lean: MixNumber,
    val hand: MixPoint? = null,
    val hand2: MixPoint? = null,
    val rel: MixPoint? = null,
    val hd: Double? = null,
    val aa: MixNumber? = null,
    val foot: MixPoint? = null,
    val foot2: MixPoint? = null,
    val legs: MixPoint? = null,
    val la: MixPoint? = null,
    val la2: MixPoint? = null,
    val tl: Double? = null,
    val tip: MixPoint? = null,
    val tilt: MixNumber? = null,
    val sled: Boolean = false,
    val knee: MixPoint? = null,
    val knee2: MixPoint? = null,
    val end2: MixPoint? = null,
    val flat: Boolean = false,
    val elb: MixPoint? = null,
    val rig: List<FigurePathCommand>? = null,
    val cable: MixPoint? = null,
    val ankle: Boolean = false,
    val back: Int? = null,
    val pole: MixPoint? = null,
    val pole2: MixPoint? = null,
    val ski: Ski? = null,
    val racket: MixNumber? = null,
    val kpad: Boolean = false,
    val pad: Double? = null,
    val ball: MixPoint? = null,
    val bar: Boolean = false,
    val pack: Boolean = false,
    val same: Boolean = false,
    val head: MixPoint? = null,
    val hx2: Double? = null,
    val rise: MixNumber? = null,
    val plateRadius: Double = 0.0,
    val hot: List<SideHot> = emptyList(),
) : MoveData

internal data class FrontView(
    val viewBox: ViewBox,
    val center: Double,
    val hip: MixNumber,
    val torso: MixNumber,
    val hand: MixPoint,
    val hand2: MixPoint? = null,
    val foot: MixPoint,
    val foot2: MixPoint? = null,
    val knee: MixPoint? = null,
    val knee2: MixPoint? = null,
    val elb: MixPoint? = null,
    val elb2: MixPoint? = null,
    val armAngle: MixNumber? = null,
    val rope: MixNumber? = null,
    val bar: Boolean = false,
    val bell: Boolean = false,
    val ball: Boolean = false,
    val db: Boolean = false,
    val hpads: Boolean = false,
    val pads: Double? = null,
    val cab: MixPoint? = null,
    val cab1: MixPoint? = null,
    val one: Boolean = false,
    val rig: List<FigurePathCommand>? = null,
    val hot: FrontHot? = null,
) : MoveData

internal fun findMoveData(move: FigureMove): MoveData =
    FigureMoves1.moves[move]
        ?: FigureMoves2.moves[move]
        ?: FigureMoves3.moves[move]
        ?: FigureMoves4.moves[move]
        ?: error("No figure data for ${move.key}")
