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
import io.github.guluevruslan.bybb.core.figure.ArcTo
import io.github.guluevruslan.bybb.core.figure.CubicTo
import io.github.guluevruslan.bybb.core.figure.FIGURE_CYCLE_MS
import io.github.guluevruslan.bybb.core.figure.FigureGeometry
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.figure.FigurePathCommand
import io.github.guluevruslan.bybb.core.figure.LineTo
import io.github.guluevruslan.bybb.core.figure.MoveTo
import io.github.guluevruslan.bybb.core.figure.QuadTo
import io.github.guluevruslan.bybb.core.figure.cosineEase
import io.github.guluevruslan.bybb.core.figure.figureGeometry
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

private fun buildFigurePath(
    commands: List<FigurePathCommand>,
    scale: Float,
    tx: Float,
    ty: Float,
): Path {
    val path = Path()
    fun mapX(x: Float) = x * scale + tx
    fun mapY(y: Float) = y * scale + ty

    commands.forEach { command ->
        when (command) {
            is MoveTo -> path.moveTo(mapX(command.x), mapY(command.y))
            is LineTo -> path.lineTo(mapX(command.x), mapY(command.y))
            is QuadTo -> path.quadraticTo(
                mapX(command.cx),
                mapY(command.cy),
                mapX(command.x),
                mapY(command.y),
            )
            is CubicTo -> path.cubicTo(
                mapX(command.c1x),
                mapY(command.c1y),
                mapX(command.c2x),
                mapY(command.c2y),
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
                path.arcTo(
                    rect = rect,
                    startAngleDegrees = command.startAngleDegrees,
                    sweepAngleDegrees = command.sweepAngleDegrees,
                    forceMoveTo = false,
                )
            }
        }
    }
    return path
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

    fun drawCommands(commands: List<FigurePathCommand>, color: Color, width: Float) {
        if (commands.isEmpty()) return
        drawPath(
            path = buildFigurePath(commands, scale, tx, ty),
            color = color,
            style = Stroke(
                width = width * scale,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }

    drawCommands(geometry.rig, colors.body.copy(alpha = 0.45f), 5f)
    drawCommands(geometry.farLeg, colors.far, 13f)
    drawCommands(geometry.farArm, colors.far, 9f)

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
            style = Stroke(
                width = 2f * scale,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }

    drawCommands(geometry.torso, colors.body, 23f)
    drawCommands(geometry.leg, colors.body, 15f)
    drawCircle(
        color = colors.body,
        radius = 11.5f * scale,
        center = Offset(mapX(geometry.head.x), mapY(geometry.head.y)),
    )
    drawCommands(geometry.hot, colors.accent, 9f)
    drawCommands(geometry.bar, colors.far, 5f)
    drawCommands(geometry.plates, colors.plate, 10f)
    drawCommands(geometry.arm, colors.far, 14f)
    drawCommands(geometry.arm, colors.body, 10.5f)
    drawCommands(geometry.hotArm, colors.accent, 7f)

    if (geometry.plate.gripRadius > 0f) {
        drawCircle(
            color = colors.far,
            radius = geometry.plate.gripRadius * scale,
            center = plateCenter,
        )
    }
}
