package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/** The green circle with a white check that marks something done. */
@Composable
fun DoneMark(
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2.2f,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.done),
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = BybbIconKind.CHECK,
            contentDescription = null,
            size = iconSize,
            color = colors.onDone,
            strokeWidth = strokeWidth,
        )
    }
}
