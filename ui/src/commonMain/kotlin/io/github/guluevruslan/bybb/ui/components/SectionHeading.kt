package io.github.guluevruslan.bybb.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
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
    SectionHeadingText(text = AnnotatedString(text), modifier = modifier)
}

/** The same heading with spans, for a title followed by a quieter count. */
@Composable
fun SectionHeading(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
) {
    SectionHeadingText(text = text, modifier = modifier)
}

@Composable
private fun SectionHeadingText(
    text: AnnotatedString,
    modifier: Modifier,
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
