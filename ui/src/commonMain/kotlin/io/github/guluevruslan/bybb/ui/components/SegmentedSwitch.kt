package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

private val PlatePadding = 4.dp
private val SegmentSidePadding = 6.dp
private val SegmentVerticalPadding = 8.dp

/**
 * A one-line segmented control on a rounded field plate. The segments share the width
 * equally; when a label needs more than its share the widths follow the texts, and when
 * the sum does not fit the row scrolls and brings the selected segment into view.
 */
@Composable
internal fun SegmentedSwitch(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val textStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    )
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val viewport = maxWidth
        val count = options.size
        val equalWidth = viewport / count.toFloat()
        val needed = options.map { label ->
            val widthPx = remember(label, textStyle, density, textMeasurer) {
                textMeasurer.measure(
                    text = AnnotatedString(label),
                    style = textStyle,
                    maxLines = 1,
                    softWrap = false,
                    constraints = Constraints(),
                ).size.width
            }
            with(density) { widthPx.toDp() } +
                SegmentSidePadding * 2f +
                PlatePadding * 2f
        }
        val fitsEqual = needed.all { it <= equalWidth }
        val widths: List<Dp> = if (fitsEqual) {
            List(count) { equalWidth }
        } else {
            val sum = needed.fold(0.dp) { acc, width -> acc + width }
            if (sum <= viewport) {
                val extra = (viewport - sum) / count.toFloat()
                needed.map { it + extra }
            } else {
                needed
            }
        }
        val total = widths.fold(0.dp) { acc, width -> acc + width }
        val scrollable = total > viewport
        val scroll = rememberScrollState()
        val widthsPx = widths.map { width -> with(density) { width.toPx() } }
        LaunchedEffect(selectedIndex, widthsPx, scroll.maxValue, viewport, density) {
            val maxValue = scroll.maxValue
            if (maxValue <= 0 || maxValue == Int.MAX_VALUE) return@LaunchedEffect
            val before = widthsPx.take(selectedIndex).sum()
            val viewportPx = with(density) { viewport.toPx() }
            val target = (before + widthsPx[selectedIndex] / 2f - viewportPx / 2f)
                .toInt()
                .coerceIn(0, maxValue)
            scroll.scrollTo(target)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.field)
                .then(if (scrollable) Modifier.horizontalScroll(scroll) else Modifier)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .width(widths[index])
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onSelect(index) },
                        )
                        .padding(PlatePadding)
                        .then(
                            if (selected) {
                                Modifier.background(colors.text, RoundedCornerShape(20.dp))
                            } else {
                                Modifier
                            },
                        )
                        .padding(
                            horizontal = SegmentSidePadding,
                            vertical = SegmentVerticalPadding,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = textStyle,
                        color = if (selected) colors.background else colors.text,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
