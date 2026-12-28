package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.ui.body.BodyMetricScreen
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.body_basic
import io.github.guluevruslan.bybb.ui.generated.resources.body_composition
import io.github.guluevruslan.bybb.ui.generated.resources.body_girth
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

internal fun bodyRecord(metric: BodyMetric, day: LocalDate, value: Int) =
    BodyRecord(metric = metric, day = day, value = value)

@Composable
internal fun bodyPartTitle(part: BodyPart): String = when (part) {
    BodyPart.BASIC -> stringResource(Res.string.body_basic)
    BodyPart.COMPOSITION -> stringResource(Res.string.body_composition)
    BodyPart.GIRTH -> stringResource(Res.string.body_girth)
}

@Composable
internal fun BodyMetricScreenshotContent(
    metric: BodyMetric,
    records: List<BodyRecord>,
    today: LocalDate,
    period: BodyPeriod = BodyPeriod.THREE_MONTHS,
    locale: String = "ru",
    bottomInset: Dp = 0.dp,
) {
    val separator = if (locale == "en") '.' else ','
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BybbTheme.colors.background),
    ) {
        BodyMetricScreen(
            metric = metric,
            records = records,
            today = today,
            period = period,
            selectedDay = null,
            decimalSeparator = separator,
            backTitle = bodyPartTitle(metric.part),
            onBack = {},
            onPeriod = {},
            onSelectDay = {},
            onAdd = {},
            onEdit = { _, _ -> },
            modifier = Modifier.padding(bottom = bottomInset),
        )
    }
}
