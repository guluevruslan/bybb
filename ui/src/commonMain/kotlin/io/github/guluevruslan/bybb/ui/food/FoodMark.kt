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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/**
 * The index where [title] ends with the trimmed [brand] after a space, ignoring case.
 * Null when there is no brand, the title is only the brand, or the brand is inside a word.
 */
fun brandStart(title: String, brand: String?): Int? {
    val cleanBrand = brand?.trim().orEmpty()
    if (cleanBrand.isEmpty()) return null
    if (title.length <= cleanBrand.length) return null
    if (!title.endsWith(cleanBrand, ignoreCase = true)) return null
    val start = title.length - cleanBrand.length
    if (title[start - 1] != ' ') return null
    return start
}

/**
 * The title of a food with the small person mark of an own food after the last word.
 * [mark] is the screen reader text of the row; null shows a plain title without the mark.
 * The tail of [title] that is [brand] is drawn thinner and in the secondary colour.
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
    brand: String? = null,
) {
    val brandAt = brandStart(title, brand)
    if (mark == null && brandAt == null) {
        Text(
            text = title,
            modifier = modifier,
            style = style,
            color = color,
        )
        return
    }
    val colors = BybbTheme.colors
    val inlineContent: Map<String, InlineTextContent>
    if (mark != null) {
        val density = LocalDensity.current
        val fontScale = density.fontScale.coerceAtMost(1.5f)
        val iconSize = 16.dp * fontScale
        val gap = 6.dp
        val placeholderWidth = with(density) { (iconSize + gap).toSp() }
        val placeholderHeight = with(density) { iconSize.toSp() }
        inlineContent = remember(placeholderWidth, placeholderHeight, iconSize, gap, colors.secondaryText) {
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
    } else {
        inlineContent = emptyMap()
    }
    Text(
        text = buildAnnotatedString {
            if (brandAt != null) {
                append(title.substring(0, brandAt))
                withStyle(SpanStyle(fontWeight = FontWeight.W400, color = colors.secondaryText)) {
                    append(title.substring(brandAt))
                }
            } else {
                append(title)
            }
            if (mark != null) {
                appendInlineContent("ownMark")
            }
        },
        inlineContent = inlineContent,
        modifier = modifier,
        style = style,
        color = color,
    )
}
