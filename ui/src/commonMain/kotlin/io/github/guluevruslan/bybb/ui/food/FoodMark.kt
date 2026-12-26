package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/**
 * The title of a food with the small person mark of an own food after the last word.
 * [mark] is the screen reader text of the row; null shows a plain title without the mark.
 * The mark stays on the line of the last word when the title wraps and follows the font
 * scale up to 1.5.
 */
@Composable
internal fun OwnMarkedTitle(
    title: String,
    mark: String?,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    if (mark == null) {
        Text(
            text = title,
            modifier = modifier,
            style = style,
            color = color,
        )
        return
    }
    val colors = BybbTheme.colors
    val density = LocalDensity.current
    val fontScale = density.fontScale.coerceAtMost(1.5f)
    val iconSize = 16.dp * fontScale
    val gap = 6.dp
    val placeholderWidth = with(density) { (iconSize + gap).toSp() }
    val placeholderHeight = with(density) { iconSize.toSp() }
    val inlineContent = remember(placeholderWidth, placeholderHeight, iconSize, gap, colors.secondaryText) {
        mapOf(
            "ownMark" to InlineTextContent(
                Placeholder(
                    width = placeholderWidth,
                    height = placeholderHeight,
                    placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = gap),
                    contentAlignment = Alignment.Center,
                ) {
                    BybbIcon(
                        icon = BybbIconKind.PERSON,
                        contentDescription = null,
                        size = iconSize,
                        color = colors.secondaryText,
                    )
                }
            },
        )
    }
    Text(
        text = buildAnnotatedString {
            append(title)
            appendInlineContent("ownMark")
        },
        inlineContent = inlineContent,
        modifier = modifier,
        style = style,
        color = color,
    )
}
