package io.github.guluevruslan.bybb.ui.figure

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import kotlin.math.min

data class FigureColors(
    val body: Color,
    val far: Color,
    val accent: Color,
    val plate: Color,
)

@Composable
fun Figure(
    move: FigureMove,
    colors: FigureColors,
    animated: Boolean = true,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    t: Float? = null,
) {
    if (!animated || t != null || move == FigureMove.NONE) {
        val phase = if (move == FigureMove.NONE) 0f else (t ?: 0f)
        FigureCanvas(move, colors, contentDescription, modifier) { phase }
    } else {
        val transition = rememberInfiniteTransition(label = "figure")
        val phase = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = FIGURE_CYCLE_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "figure phase",
        )
        FigureCanvas(move, colors, contentDescription, modifier) { cosineEase(phase.value) }
    }
}

@Composable
private fun FigureCanvas(
    move: FigureMove,
    colors: FigureColors,
    description: String?,
    modifier: Modifier,
    phase: () -> Float,
) {
    val semanticsModifier = if (description != null) {
        Modifier.semantics {
            this.contentDescription = description
            role = Role.Image
        }
    } else {
        Modifier
    }
    Canvas(
        modifier = modifier
            .then(semanticsModifier)
            .clipToBounds(),
    ) {
        if (move == FigureMove.NONE) {
            drawPlaceholder(colors)
        } else {
            val geometry = figureGeometry(move, phase())
            drawFigure(geometry, colors)
        }
    }
}

private fun DrawScope.drawPlaceholder(colors: FigureColors) {
    val side = min(size.width, size.height)
    val iconSize = side / 2f
    if (iconSize <= 0f) return
    val iconScale = iconSize / 24f
    val left = (size.width - iconSize) / 2f
    val top = (size.height - iconSize) / 2f
    val path = PathParser().parsePathString(BybbIconKind.BARBELL.path).toPath()
    withTransform({
        translate(left, top)
        scale(iconScale, iconScale, pivot = Offset.Zero)
    }) {
        drawPath(
            path = path,
            color = colors.body,
            style = Stroke(
                width = 2.2f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

private fun DrawScope.drawFigure(geometry: FigureGeometry, colors: FigureColors) {
    val vb = geometry.viewBox
    val scale = min(size.width / vb.width, size.height / vb.height)
    val offsetX = (size.width - vb.width * scale) / 2f
    val offsetY = (size.height - vb.height * scale) / 2f
    val tx = offsetX - vb.x * scale
    val ty = offsetY - vb.y * scale

    fun mapX(x: Float) = x * scale + tx
    fun mapY(y: Float) = y * scale + ty
    fun map(point: Point) = Offset(mapX(point.x), mapY(point.y))
    fun strokeWidth(width: Float) = width * scale

    fun drawPolyline(points: List<Point>, color: Color, width: Float) {
        if (points.isEmpty()) return
        val path = Path()
        val first = map(points.first())
        path.moveTo(first.x, first.y)
        for (i in 1 until points.size) {
            val point = map(points[i])
            path.lineTo(point.x, point.y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidth(width),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }

    val rigPath = Path()
    geometry.rig.forEach { command ->
        when (command) {
            is MoveTo -> rigPath.moveTo(mapX(command.x), mapY(command.y))
            is LineTo -> rigPath.lineTo(mapX(command.x), mapY(command.y))
            is QuadTo -> rigPath.quadraticTo(
                mapX(command.cx),
                mapY(command.cy),
                mapX(command.x),
                mapY(command.y),
            )
            is ArcTo -> {
                val rect = Rect(
                    left = mapX(command.cx - command.rx),
                    top = mapY(command.cy - command.ry),
                    right = mapX(command.cx + command.rx),
                    bottom = mapY(command.cy + command.ry),
                )
                rigPath.arcTo(
                    rect = rect,
                    startAngleDegrees = command.startAngleDegrees,
                    sweepAngleDegrees = command.sweepAngleDegrees,
                    forceMoveTo = false,
                )
            }
        }
    }
    drawPath(
        path = rigPath,
        color = colors.body.copy(alpha = 0.45f),
        style = Stroke(
            width = strokeWidth(5f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )

    drawPolyline(geometry.farLeg, colors.far, 13f)
    drawPolyline(geometry.farArm, colors.far, 9f)

    val plateCenter = Offset(mapX(geometry.plate.x), mapY(geometry.plate.y))
    if (geometry.plate.radius > 0f) {
        drawCircle(
            color = colors.plate,
            radius = geometry.plate.radius * scale,
            center = plateCenter,
        )
        drawCircle(
            color = colors.body.copy(alpha = 0.55f),
            radius = geometry.plate.ringRadius * scale,
            center = plateCenter,
            style = Stroke(width = strokeWidth(2f)),
        )
    }

    drawPolyline(geometry.torso, colors.body, 23f)
    drawPolyline(geometry.leg, colors.body, 15f)
    drawCircle(
        color = colors.body,
        radius = 11.5f * scale,
        center = map(geometry.head),
    )

    geometry.hot.forEach { drawPolyline(it, colors.accent, 9f) }

    drawPolyline(geometry.arm, colors.far, 14f)
    drawPolyline(geometry.arm, colors.body, 10.5f)
    geometry.hotArm.forEach { drawPolyline(it, colors.accent, 7f) }

    if (geometry.plate.gripRadius > 0f) {
        drawCircle(
            color = colors.far,
            radius = geometry.plate.gripRadius * scale,
            center = plateCenter,
        )
    }
}
