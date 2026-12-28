package io.github.guluevruslan.bybb.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/** The one chevron of the app: 20 dp, body stroke and the text color by default. */
@Composable
fun Chevron(
    modifier: Modifier = Modifier,
    icon: BybbIconKind = BybbIconKind.NEXT,
    contentDescription: String? = null,
    color: Color? = null,
) {
    BybbIcon(
        icon = icon,
        contentDescription = contentDescription,
        modifier = modifier,
        size = 20.dp,
        color = color ?: BybbTheme.colors.text,
    )
}
