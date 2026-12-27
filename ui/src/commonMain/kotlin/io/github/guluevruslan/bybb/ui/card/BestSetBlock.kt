package io.github.guluevruslan.bybb.ui.card

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.LoggedSet
import io.github.guluevruslan.bybb.core.workout.bestSet
import io.github.guluevruslan.bybb.core.workout.bestSetValue
import io.github.guluevruslan.bybb.core.workout.chartPoints
import io.github.guluevruslan.bybb.data.BestSet
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.card_best_set
import io.github.guluevruslan.bybb.ui.generated.resources.card_best_set_chart_description
import io.github.guluevruslan.bybb.ui.generated.resources.card_best_set_weight
import io.github.guluevruslan.bybb.ui.generated.resources.card_best_set_weight_reps
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.reps_word
import io.github.guluevruslan.bybb.ui.generated.resources.result_reps
import io.github.guluevruslan.bybb.ui.home.formatDate
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.workout.LocalWeightUnit
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val CHART_WORKOUTS = 20

@Composable
internal fun BestSetBlock(
    kind: SetKind,
    bestSets: List<BestSet>,
    today: LocalDate,
) {
    if (kind == SetKind.DISTANCE_TIME) return
    val working = bestSets.filter { bestSetValue(kind, it.values) != null }
    if (working.isEmpty()) return
    val best = bestSet(kind, working.map { LoggedSet(it.values, warmUp = false) }) ?: return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BestSetRow(kind = kind, values = best)
        val recent = working.takeLast(CHART_WORKOUTS)
        if (recent.size >= 2) {
            BestSetChart(kind = kind, recent = recent, today = today)
        }
    }
}

@Composable
private fun BestSetRow(kind: SetKind, values: SetValues) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val headingStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    val valueStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 32.sp,
        lineHeight = 32.sp,
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(Res.string.card_best_set),
            modifier = Modifier.alignByBaseline(),
            style = headingStyle,
            color = colors.text,
        )
        Text(
            text = bestSetText(kind, values),
            modifier = Modifier.alignByBaseline(),
            style = valueStyle,
            color = colors.text,
        )
    }
}

@Composable
private fun BestSetChart(
    kind: SetKind,
    recent: List<BestSet>,
    today: LocalDate,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val values = recent.map { bestSetValue(kind, it.values) ?: 0 }
    val points = chartPoints(values)
    val first = recent.first()
    val last = recent.last()
    val firstValueText = bestValueText(kind, first.values)
    val lastValueText = bestValueText(kind, last.values)
    val firstDate = formatDate(first.date, today)
    val lastDate = formatDate(last.date, today)
    val description = stringResource(
        Res.string.card_best_set_chart_description,
        firstValueText,
        firstDate,
        lastValueText,
        lastDate,
    )
    val valueStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    )
    val dateStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    )
    val lineColor = colors.primaryFill
    val baseColor = colors.line
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            if (values.first() != values.last()) {
                Text(
                    text = firstValueText,
                    modifier = Modifier.weight(1f),
                    style = valueStyle,
                    color = colors.text,
                    textAlign = TextAlign.Start,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
            Text(
                text = lastValueText,
                modifier = Modifier.weight(1f),
                style = valueStyle,
                color = colors.text,
                textAlign = TextAlign.End,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
        ) {
            val radius = if (points.size > 10) 3.dp.toPx() else 5.dp.toPx()
            val baseY = size.height - 1.dp.toPx()
            drawLine(
                color = baseColor,
                start = Offset(0f, baseY),
                end = Offset(size.width, baseY),
                strokeWidth = 2.dp.toPx(),
            )
            val horizontalPad = radius + 2.dp.toPx()
            val verticalPad = radius + 9.dp.toPx()
            val plotLeft = horizontalPad
            val plotRight = (size.width - horizontalPad).coerceAtLeast(plotLeft)
            val plotTop = verticalPad
            val plotBottom = (baseY - verticalPad).coerceAtLeast(plotTop)
            val positions = points.map { point ->
                Offset(
                    x = plotLeft + point.x * (plotRight - plotLeft),
                    y = plotBottom - point.y * (plotBottom - plotTop),
                )
            }
            if (positions.size > 1) {
                val path = Path()
                positions.forEachIndexed { index, position ->
                    if (index == 0) path.moveTo(position.x, position.y)
                    else path.lineTo(position.x, position.y)
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(
                        width = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
            positions.forEach { position ->
                drawCircle(color = lineColor, radius = radius, center = position)
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = firstDate,
                modifier = Modifier.weight(1f),
                style = dateStyle,
                color = colors.secondaryText,
                textAlign = TextAlign.Start,
            )
            Text(
                text = lastDate,
                modifier = Modifier.weight(1f),
                style = dateStyle,
                color = colors.secondaryText,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun bestSetText(kind: SetKind, values: SetValues): String {
    val separator = stringResource(Res.string.decimal_separator).first()
    val unit = LocalWeightUnit.current
    return when (kind) {
        SetKind.WEIGHT_REPS -> stringResource(
            Res.string.card_best_set_weight_reps,
            Format.weight(values.weightGrams ?: 0, separator, unit),
            weightUnitLabel(unit),
            values.reps ?: 0,
        )
        SetKind.REPS -> {
            val reps = values.reps ?: 0
            stringResource(
                Res.string.result_reps,
                reps.toString(),
                pluralStringResource(Res.plurals.reps_word, reps),
            )
        }
        SetKind.TIME -> Format.duration(values.seconds ?: 0)
        SetKind.DISTANCE_TIME -> ""
    }
}

@Composable
private fun bestValueText(kind: SetKind, values: SetValues): String {
    val separator = stringResource(Res.string.decimal_separator).first()
    val unit = LocalWeightUnit.current
    return when (kind) {
        SetKind.WEIGHT_REPS -> stringResource(
            Res.string.card_best_set_weight,
            Format.weight(values.weightGrams ?: 0, separator, unit),
            weightUnitLabel(unit),
        )
        SetKind.REPS -> {
            val reps = values.reps ?: 0
            stringResource(
                Res.string.result_reps,
                reps.toString(),
                pluralStringResource(Res.plurals.reps_word, reps),
            )
        }
        SetKind.TIME -> Format.duration(values.seconds ?: 0)
        SetKind.DISTANCE_TIME -> ""
    }
}
