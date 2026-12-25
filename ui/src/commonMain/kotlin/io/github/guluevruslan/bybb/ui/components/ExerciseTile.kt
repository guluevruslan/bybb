package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.figure.Figure
import io.github.guluevruslan.bybb.ui.figure.FigureColors
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

@Composable
fun ExerciseTile(
    move: FigureMove,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = modifier
            .size(60.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.field)
            .padding(4.dp),
    ) {
        Figure(
            move = move,
            colors = FigureColors(
                body = colors.text,
                far = colors.figureFar,
                accent = colors.workingMuscle,
                plate = colors.restTimer,
            ),
            animated = false,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
