package io.github.guluevruslan.bybb.ui.body

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPair
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.ChartScale
import io.github.guluevruslan.bybb.core.body.chartScale
import io.github.guluevruslan.bybb.core.body.pairOf
import io.github.guluevruslan.bybb.core.body.within
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_chart_description
import io.github.guluevruslan.bybb.ui.generated.resources.body_chart_selected
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** A point of the chart: the day, its place on the axes (0..1) and the value. */
data class ChartPoint(
    val day: LocalDate,
    val x: Float,
    val y: Float,
    val value: Int,
)

/** The plotted records of one metric or pair inside a period. */
data class BodyChartData(
    val right: List<ChartPoint>,
    val left: List<ChartPoint>,
    val days: List<LocalDate>,
    val scale: ChartScale,
    val pair: BodyPair?,
)

/** Days since 1970-01-01 by the proleptic Gregorian calendar. */
internal fun chartDayNumber(date: LocalDate): Int {
    var year = date.year
    val month = date.month.ordinal + 1
    val day = date.day
    if (month <= 2) year -= 1
    val era = (if (year >= 0) year else year - 399) / 400
    val yearOfEra = year - era * 400
    val dayOfYear = (153 * (month + if (month > 2) -3 else 9) + 2) / 5 + day - 1
    val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
    return era * 146097 + dayOfEra - 719468
}

/** The place of [day] on the x axis, 0 at [first] and 1 at [last]; the middle for one day. */
internal fun chartDayFraction(day: LocalDate, first: LocalDate, last: LocalDate): Float {
    val span = chartDayNumber(last) - chartDayNumber(first)
    if (span <= 0) return 0.5f
    return (chartDayNumber(day) - chartDayNumber(first)).toFloat() / span.toFloat()
}

/** The place of [value] on the y axis, 0 at the bottom and 1 at the top. */
internal fun chartValueFraction(value: Int, scale: ChartScale): Float {
    val span = scale.high - scale.low
    if (span <= 0) return 0f
    return (value - scale.low).toFloat() / span.toFloat()
}

/** The hairlines of the axis: the low and high borders and the middle when it is on a step. */
internal fun chartGridValues(scale: ChartScale): List<Int> {
    val mid = scale.low + (scale.high - scale.low) / 2
    val aligned = mid > scale.low && mid < scale.high && mid % scale.step == 0
    return if (aligned) listOf(scale.low, mid, scale.high) else listOf(scale.low, scale.high)
}

/**
 * The chart of [metric] inside [period], or null when the period has fewer than
 * two days with records. A pair has two series; a side missing on a day has no point.
 */
internal fun bodyChartData(
    records: List<BodyRecord>,
    metric: BodyMetric,
    period: BodyPeriod,
    today: LocalDate,
    unit: WeightUnit = WeightUnit.KG,
): BodyChartData? {
    val pair = pairOf(metric)
    val rightMetric = pair?.right ?: metric
    val rightRecords = records.within(rightMetric, period, today)
    val leftRecords = pair?.let { records.within(it.left, period, today) } ?: emptyList()
    val days = (rightRecords.map { it.day } + leftRecords.map { it.day }).distinct().sorted()
    if (days.size < 2) return null
    val first = days.first()
    val last = days.last()
    val scale = chartScale(
        rightRecords.map { it.value } + leftRecords.map { it.value },
        rightMetric,
        unit,
    )
    fun point(record: BodyRecord) = ChartPoint(
        day = record.day,
        x = chartDayFraction(record.day, first, last),
        y = chartValueFraction(record.value, scale),
        value = record.value,
    )
    return BodyChartData(
        right = rightRecords.map(::point),
        left = leftRecords.map(::point),
        days = days,
        scale = scale,
        pair = pair,
    )
}

/** The day of [data] nearest to [fraction] of the x axis; an equal distance takes the earlier day. */
internal fun nearestChartDay(data: BodyChartData, fraction: Float): LocalDate? {
    val first = data.days.firstOrNull() ?: return null
    val last = data.days.last()
    val clamped = fraction.coerceIn(0f, 1f)
    var best = first
    var bestDistance = Float.MAX_VALUE
    for (day in data.days) {
        val distance = abs(chartDayFraction(day, first, last) - clamped)
        if (distance < bestDistance) {
            bestDistance = distance
            best = day
        }
    }
    return best
}

@Composable
private fun BodyChartPlot(
    data: BodyChartData,
    metric: BodyMetric,
    selected: LocalDate?,
    today: LocalDate,
    decimalSeparator: Char,
    unit: WeightUnit,
    onSelect: (LocalDate) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val dark = colors.background.luminance() < 0.5f
    val rightColor = if (dark) Color(0xFF4A66F0) else Color(0xFF1F3FD6)
    val leftColor = Color(0xFFE0651A)
    val unitLabel = unitText(metric.unit, unit)
    val firstDay = data.days.first()
    val lastDay = data.days.last()
    val selectedDay = selected?.takeIf { it in data.days } ?: lastDay
    val grid = chartGridValues(data.scale)

    fun valueAt(day: LocalDate): String {
        val pair = data.pair
        val right = data.right.firstOrNull { it.day == day }?.value
        val left = data.left.firstOrNull { it.day == day }?.value
        return if (pair != null) {
            "${pairValueText(right, left, pair, decimalSeparator, unit)} $unitLabel"
        } else {
            val value = right ?: left ?: return ""
            "${BodyInput.format(value, metric, unit, decimalSeparator)} $unitLabel"
        }
    }

    val firstText = valueAt(firstDay)
    val lastText = valueAt(lastDay)
    val firstDate = formatDate(firstDay, today)
    val lastDate = formatDate(lastDay, today)
    val description = stringResource(
        Res.string.body_chart_description,
        firstText,
        firstDate,
        lastText,
        lastDate,
    )
    val selectedText = stringResource(
        Res.string.body_chart_selected,
        formatDate(selectedDay, today),
        valueAt(selectedDay),
    )
    val currentOnSelect by rememberUpdatedState(onSelect)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .semantics { contentDescription = description }
                .pointerInput(data, today) {
                    detectTapGestures { offset ->
                        val plotLeft = 40.dp.toPx()
                        val plotWidth = (size.width - plotLeft - 14.dp.toPx()).coerceAtLeast(1f)
                        val fraction = ((offset.x - plotLeft) / plotWidth).coerceIn(0f, 1f)
                        val day = nearestChartDay(data, fraction)
                        if (day != null) currentOnSelect(day)
                    }
                },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 40.dp, end = 14.dp),
            ) {
                val verticalPad = 8.dp.toPx()
                val plotHeight = (size.height - verticalPad * 2).coerceAtLeast(1f)
                fun yOf(fraction: Float): Float = verticalPad + plotHeight * (1f - fraction)
                grid.forEach { value ->
                    val y = yOf(chartValueFraction(value, data.scale))
                    drawLine(
                        color = colors.line,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                val selectedX = size.width * chartDayFraction(selectedDay, firstDay, lastDay)
                drawLine(
                    color = colors.secondaryText,
                    start = Offset(selectedX, verticalPad),
                    end = Offset(selectedX, verticalPad + plotHeight),
                    strokeWidth = 1.dp.toPx(),
                )
                fun drawSeries(points: List<ChartPoint>, color: Color) {
                    if (points.size < 2) return
                    val path = Path()
                    points.forEachIndexed { index, point ->
                        val x = size.width * point.x
                        val y = yOf(point.y)
                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
                drawSeries(data.left, leftColor)
                drawSeries(data.right, rightColor)
                fun drawDots(points: List<ChartPoint>, color: Color) {
                    points.forEach { point ->
                        val center = Offset(size.width * point.x, yOf(point.y))
                        drawCircle(colors.background, radius = 6.dp.toPx(), center = center)
                        drawCircle(color, radius = 4.dp.toPx(), center = center)
                    }
                }
                drawDots(data.left, leftColor)
                drawDots(data.right, rightColor)
            }
            grid.forEach { value ->
                val fraction = chartValueFraction(value, data.scale)
                val offsetY = 8.dp + 164.dp * (1f - fraction) - 7.5.dp
                Text(
                    text = BodyInput.format(value, metric, unit, decimalSeparator),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(y = offsetY)
                        .width(32.dp),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                    ),
                    color = colors.secondaryText,
                    textAlign = TextAlign.End,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 40.dp, end = 14.dp, top = 8.dp),
        ) {
            Text(
                text = firstDate,
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 13.sp,
                    lineHeight = 17.5.sp,
                ),
                color = colors.secondaryText,
            )
            Text(
                text = lastDate,
                modifier = Modifier.weight(1f),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 13.sp,
                    lineHeight = 17.5.sp,
                ),
                color = colors.secondaryText,
                textAlign = TextAlign.End,
            )
        }
        val pair = data.pair
        if (pair != null) {
            val labels = bodyPairLegendLabels(pair)
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendItem(color = rightColor, label = labels.first)
                LegendItem(color = leftColor, label = labels.second)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.field)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                text = selectedText,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = colors.text,
        )
    }
}

@Composable
internal fun BodyChart(
    data: BodyChartData,
    metric: BodyMetric,
    selected: LocalDate?,
    today: LocalDate,
    decimalSeparator: Char,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    unit: WeightUnit = WeightUnit.KG,
) {
    Box(modifier = modifier) {
        BodyChartPlot(
            data = data,
            metric = metric,
            selected = selected,
            today = today,
            decimalSeparator = decimalSeparator,
            unit = unit,
            onSelect = onSelect,
        )
    }
}
