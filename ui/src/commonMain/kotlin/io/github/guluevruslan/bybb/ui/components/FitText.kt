package io.github.guluevruslan.bybb.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

internal data class FittedText(
    val style: TextStyle,
    val heightPx: Int,
)

internal fun fitTextStyle(
    textMeasurer: TextMeasurer,
    text: String,
    widthPx: Int,
    maxHeightPx: Int,
    style: TextStyle,
    minFontSize: TextUnit,
    maxFontSize: TextUnit,
    maxLines: Int,
    keepWordsWhole: Boolean,
): FittedText {
    val words = if (keepWordsWhole) {
        text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    } else {
        listOf(text)
    }
    val minSp = minFontSize.value
    val sizes = buildList {
        var size = maxFontSize.value
        while (size > minSp) {
            add(size)
            size -= 1f
        }
        add(minSp)
    }
    for (size in sizes) {
        val candidate = style.copy(fontSize = size.sp)
        val wordsFit = words.all { word ->
            textMeasurer.measure(
                text = AnnotatedString(word),
                style = candidate,
                maxLines = 1,
                softWrap = false,
                constraints = Constraints(),
            ).size.width <= widthPx
        }
        if (!wordsFit) continue
        val layout = textMeasurer.measure(
            text = AnnotatedString(text),
            style = candidate,
            maxLines = maxLines,
            constraints = Constraints(maxWidth = widthPx),
        )
        if (layout.hasVisualOverflow) continue
        if (layout.size.height > maxHeightPx) continue
        return FittedText(candidate, layout.size.height)
    }
    val fallback = style.copy(fontSize = minFontSize)
    val layout = textMeasurer.measure(
        text = AnnotatedString(text),
        style = fallback,
        maxLines = maxLines,
        constraints = Constraints(maxWidth = widthPx),
    )
    return FittedText(fallback, layout.size.height)
}
