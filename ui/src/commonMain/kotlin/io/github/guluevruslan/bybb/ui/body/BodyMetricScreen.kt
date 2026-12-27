package io.github.guluevruslan.bybb.ui.body

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPair
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.latest
import io.github.guluevruslan.bybb.core.body.pairOf
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.ChoiceChip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_all_measurements
import io.github.guluevruslan.bybb.ui.generated.resources.body_metric_change_sub
import io.github.guluevruslan.bybb.ui.generated.resources.body_no_changes
import io.github.guluevruslan.bybb.ui.generated.resources.body_no_measurements
import io.github.guluevruslan.bybb.ui.generated.resources.body_pair_sub
import io.github.guluevruslan.bybb.ui.generated.resources.body_period_3m
import io.github.guluevruslan.bybb.ui.generated.resources.body_period_3m_since
import io.github.guluevruslan.bybb.ui.generated.resources.body_period_all
import io.github.guluevruslan.bybb.ui.generated.resources.body_period_all_since
import io.github.guluevruslan.bybb.ui.generated.resources.body_period_year
import io.github.guluevruslan.bybb.ui.generated.resources.body_period_year_since
import io.github.guluevruslan.bybb.ui.generated.resources.body_record_measurement
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private data class MetricRowData(
    val metric: BodyMetric,
    val day: LocalDate,
    val title: String,
    val subtitle: String,
    val value: String,
)

@Composable
fun BodyMetricScreen(
    metric: BodyMetric,
    records: List<BodyRecord>,
    today: LocalDate,
    period: BodyPeriod,
    selectedDay: LocalDate?,
    decimalSeparator: Char,
    backTitle: String,
    onBack: () -> Unit,
    onPeriod: (BodyPeriod) -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    onAdd: () -> Unit,
    onEdit: (BodyMetric, LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    unit: WeightUnit = WeightUnit.KG,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val target = bodyPageTargetMetric(metric)
    val pair = pairOf(target)
    val unitLabel = unitText(target.unit, unit)
    val title = metricName(target)
    val latestDay = bodyMetricLatestDay(records, target)
    val value = if (pair != null) {
        pairValueText(
            records.latest(pair.right)?.value,
            records.latest(pair.left)?.value,
            pair,
            decimalSeparator,
            unit,
        )
    } else {
        records.latest(target)?.value
            ?.let { BodyInput.format(it, target, unit, decimalSeparator) }
            ?: "–"
    }
    val subtitle = if (latestDay == null) {
        stringResource(Res.string.body_no_measurements)
    } else {
        val dateText = bodyRelativeDate(latestDay, today)
        if (pair != null) {
            stringResource(Res.string.body_pair_sub, dateText)
        } else {
            val change = bodyMetricPeriodChange(records, target, period, today)
            if (change == null) {
                dateText
            } else {
                val changeText = if (change == 0) {
                    stringResource(Res.string.body_no_changes)
                } else {
                    signedChangeText(change, target, decimalSeparator, unit)
                        ?.let { "$it $unitLabel" }
                        .orEmpty()
                }
                stringResource(
                    Res.string.body_metric_change_sub,
                    dateText,
                    changeText,
                    periodSince(period),
                )
            }
        }
    }
    val chart = bodyChartData(records, target, period, today, unit)
    val rows = metricRows(records, target, pair, today, decimalSeparator, unit)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ScreenHeader(
                title = backTitle,
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 42.sp,
                            lineHeight = 42.sp,
                        ),
                        color = colors.text,
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row {
                            Text(
                                text = value,
                                modifier = Modifier.alignByBaseline(),
                                style = TextStyle(
                                    fontFamily = typography.headingFont,
                                    fontWeight = FontWeight.W800,
                                    fontSize = 56.sp,
                                    lineHeight = 53.sp,
                                ),
                                color = colors.text,
                            )
                            Text(
                                text = unitLabel,
                                modifier = Modifier
                                    .alignByBaseline()
                                    .padding(start = 8.dp),
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W700,
                                    fontSize = 16.sp,
                                    lineHeight = 21.6.sp,
                                ),
                                color = colors.text,
                            )
                        }
                        Text(
                            text = subtitle,
                            modifier = Modifier.padding(top = 4.dp),
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BodyPeriod.entries.forEach { entry ->
                            ChoiceChip(
                                text = periodLabel(entry),
                                selected = entry == period,
                                onClick = { onPeriod(entry) },
                                minHeight = 44.dp,
                                corner = 22.dp,
                                horizontalPadding = 16.dp,
                            )
                        }
                    }
                    if (chart != null) {
                        BodyChart(
                            data = chart,
                            metric = target,
                            selected = selectedDay,
                            today = today,
                            decimalSeparator = decimalSeparator,
                            onSelect = onSelectDay,
                            unit = unit,
                        )
                    }
                    Text(
                        text = bodyMetricHint(target),
                        modifier = Modifier.fillMaxWidth(),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 16.sp,
                            lineHeight = 21.6.sp,
                        ),
                        color = colors.secondaryText,
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(Res.string.body_all_measurements),
                            modifier = Modifier.padding(vertical = 6.dp),
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W700,
                                fontSize = 18.sp,
                                lineHeight = 24.3.sp,
                            ),
                            color = colors.text,
                        )
                        rows.forEach { row ->
                            MetricValueRow(
                                row = row,
                                onClick = { onEdit(row.metric, row.day) },
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            ) {
                PrimaryButton(
                    text = stringResource(Res.string.body_record_measurement),
                    onClick = onAdd,
                )
            }
        }
    }
}

@Composable
private fun metricRows(
    records: List<BodyRecord>,
    target: BodyMetric,
    pair: BodyPair?,
    today: LocalDate,
    decimalSeparator: Char,
    unit: WeightUnit,
): List<MetricRowData> {
    val metrics = pair?.let { listOf(it.right, it.left) } ?: listOf(target)
    val legend = pair?.let { bodyPairLegendLabels(it) }
    val unitLabel = unitText(target.unit, unit)
    val entries = buildList {
        metrics.forEach { metric ->
            records.forEach { record ->
                if (record.metric == metric) add(metric to record)
            }
        }
    }
    return entries
        .sortedWith(
            compareByDescending<Pair<BodyMetric, BodyRecord>> { it.second.day }
                .thenBy { metrics.indexOf(it.first) },
        )
        .map { (metric, record) ->
            val subtitle = when {
                pair == null -> ""
                metric == pair.right -> legend?.first.orEmpty()
                else -> legend?.second.orEmpty()
            }
            MetricRowData(
                metric = metric,
                day = record.day,
                title = bodyRelativeDate(record.day, today),
                subtitle = subtitle,
                value = "${BodyInput.format(record.value, metric, unit, decimalSeparator)} " +
                    unitLabel,
            )
        }
}

@Composable
private fun MetricValueRow(
    row: MetricRowData,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = row.title,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                )
                if (row.subtitle.isNotEmpty()) {
                    Text(
                        text = row.subtitle,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                        ),
                        color = colors.secondaryText,
                    )
                }
            }
            Text(
                text = row.value,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            BybbIcon(
                icon = BybbIconKind.NEXT,
                contentDescription = null,
                size = 20.dp,
                color = colors.text,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@Composable
private fun periodLabel(period: BodyPeriod): String = when (period) {
    BodyPeriod.THREE_MONTHS -> stringResource(Res.string.body_period_3m)
    BodyPeriod.YEAR -> stringResource(Res.string.body_period_year)
    BodyPeriod.ALL -> stringResource(Res.string.body_period_all)
}

@Composable
private fun periodSince(period: BodyPeriod): String = when (period) {
    BodyPeriod.THREE_MONTHS -> stringResource(Res.string.body_period_3m_since)
    BodyPeriod.YEAR -> stringResource(Res.string.body_period_year_since)
    BodyPeriod.ALL -> stringResource(Res.string.body_period_all_since)
}
