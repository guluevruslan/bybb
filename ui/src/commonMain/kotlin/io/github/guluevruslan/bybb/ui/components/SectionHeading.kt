package io.github.guluevruslan.bybb.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/** The one section heading inside a screen: body font, 700, 20 sp. */
@Composable
fun SectionHeading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = TextStyle(
            fontFamily = BybbTheme.typography.bodyFont,
            fontWeight = FontWeight.W700,
            fontSize = 20.sp,
            lineHeight = 27.sp,
        ),
        color = BybbTheme.colors.text,
    )
}
