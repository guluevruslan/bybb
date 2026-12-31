package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.color.fill
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import io.github.guluevruslan.bybb.core.color.figureColors as coreFigureColors

/** The colors of the workout in progress, as on the card of its program. */
@Immutable
internal data class WorkoutColors(
    val fill: Color,
    val text: Color,
    val figure: FigureColors,
)

@Composable
@ReadOnlyComposable
internal fun workoutColors(color: ProgramColor): WorkoutColors {
    val palette = coreFigureColors(color)
    return WorkoutColors(
        fill = color.fill(BybbTheme.colors == DarkBybbColors).toColor(),
        text = palette.text.toColor(),
        figure = FigureColors(
            body = palette.body.toColor(),
            far = palette.far.toColor(),
            accent = palette.accent.toColor(),
            plate = palette.plate.toColor(),
        ),
    )
}

private fun ProgramColor.toColor(): Color = Color(0xFF000000L or rgb.toLong())
