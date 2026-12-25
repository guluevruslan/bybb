package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPair
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.before
import io.github.guluevruslan.bybb.core.body.latest
import io.github.guluevruslan.bybb.core.body.pairOf
import io.github.guluevruslan.bybb.core.body.within
import io.github.guluevruslan.bybb.core.history.YearMonth
import kotlinx.datetime.LocalDate

/** The metric of the page that shows [metric]: a pair opens at its right side. */
fun bodyPageTargetMetric(metric: BodyMetric): BodyMetric = pairOf(metric)?.right ?: metric

/** Whether [records] hold at least one record of [metric] or of either side of its pair. */
fun bodyMetricHasRecords(records: List<BodyRecord>, metric: BodyMetric): Boolean {
    val pair = pairOf(metric)
    return if (pair == null) {
        records.any { it.metric == metric }
    } else {
        records.any { it.metric == pair.right || it.metric == pair.left }
    }
}

/** The day of the latest record of the page of [metric]. */
fun bodyMetricLatestDay(records: List<BodyRecord>, metric: BodyMetric): LocalDate? {
    val pair = pairOf(metric)
    return if (pair == null) {
        records.latest(metric)?.day
    } else {
        listOfNotNull(records.latest(pair.right), records.latest(pair.left))
            .maxOfOrNull { it.day }
    }
}

/**
 * The change of [metric] inside [period]: the last record of the period minus the
 * first one. Null when the period has fewer than two records.
 */
fun bodyMetricPeriodChange(
    records: List<BodyRecord>,
    metric: BodyMetric,
    period: BodyPeriod,
    today: LocalDate,
): Int? {
    val list = records.within(metric, period, today)
    if (list.size < 2) return null
    return list.last().value - list.first().value
}

/**
 * The draft of the measurement sheet: a new measurement of one metric or of a
 * pair ([editing] = false), or the correction of one record ([editing] = true).
 */
data class BodyMeasureDraft(
    val metric: BodyMetric,
    val editing: Boolean,
    val day: LocalDate,
    val values: Map<BodyMetric, String> = emptyMap(),
    val touched: Set<BodyMetric> = emptySet(),
    val saved: Map<BodyMetric, Int> = emptyMap(),
    val calendarOpen: Boolean = false,
    val calendarMonth: YearMonth? = null,
)

/** The pair of a new measurement, or null for a single metric and for corrections. */
val BodyMeasureDraft.pair: BodyPair?
    get() = if (editing) null else pairOf(metric)

/** The rows of the sheet: both sides of a new pair, otherwise the single metric. */
val BodyMeasureDraft.metrics: List<BodyMetric>
    get() = pair?.let { listOf(it.right, it.left) } ?: listOf(metric)

/** The value of [metric] on [day], else the last one before it, else the last one ever. */
fun bodyMeasurePrefillValue(
    records: List<BodyRecord>,
    metric: BodyMetric,
    day: LocalDate,
): Int? = records.firstOrNull { it.metric == metric && it.day == day }?.value
    ?: records.before(metric, day)?.value
    ?: records.latest(metric)?.value

private fun prefillText(
    records: List<BodyRecord>,
    metric: BodyMetric,
    day: LocalDate,
    decimalSeparator: Char,
): String = bodyMeasurePrefillValue(records, metric, day)
    ?.let { BodyInput.format(it, metric, decimalSeparator) }
    .orEmpty()

private fun savedOn(
    records: List<BodyRecord>,
    metrics: List<BodyMetric>,
    day: LocalDate,
): Map<BodyMetric, Int> = records
    .filter { it.day == day && it.metric in metrics }
    .associate { it.metric to it.value }

/** A new measurement of [metric] started on [today]. A pair starts with both sides. */
fun newBodyMeasureDraft(
    metric: BodyMetric,
    today: LocalDate,
    records: List<BodyRecord>,
    decimalSeparator: Char,
): BodyMeasureDraft {
    val target = bodyPageTargetMetric(metric)
    val pair = pairOf(target)
    val metrics = pair?.let { listOf(it.right, it.left) } ?: listOf(target)
    return BodyMeasureDraft(
        metric = target,
        editing = false,
        day = today,
        values = metrics.associateWith { prefillText(records, it, today, decimalSeparator) },
        saved = savedOn(records, metrics, today),
    )
}

/** The correction of the record of [metric] on [day]. */
fun newBodyMeasureEdit(
    metric: BodyMetric,
    day: LocalDate,
    records: List<BodyRecord>,
    decimalSeparator: Char,
): BodyMeasureDraft {
    val stored = records.firstOrNull { it.metric == metric && it.day == day }?.value
    val text = stored?.let { BodyInput.format(it, metric, decimalSeparator) }
        ?: prefillText(records, metric, day, decimalSeparator)
    return BodyMeasureDraft(
        metric = metric,
        editing = true,
        day = day,
        values = if (text.isEmpty()) emptyMap() else mapOf(metric to text),
        saved = if (stored != null) mapOf(metric to stored) else emptyMap(),
    )
}

/**
 * Changes the chosen day of a new measurement. Rows the user has not touched
 * take the record of the new day, else the last value before it.
 */
fun changeBodyMeasureDay(
    draft: BodyMeasureDraft,
    day: LocalDate,
    records: List<BodyRecord>,
    decimalSeparator: Char,
): BodyMeasureDraft {
    val metrics = draft.metrics
    val values = mutableMapOf<BodyMetric, String>()
    metrics.forEach { metric ->
        if (metric in draft.touched) {
            values[metric] = draft.values[metric].orEmpty()
        } else {
            values[metric] = prefillText(records, metric, day, decimalSeparator)
        }
    }
    return draft.copy(
        day = day,
        values = values,
        saved = savedOn(records, metrics, day),
        calendarOpen = false,
    )
}

/** Stores the cleaned text of the field of [metric]. */
fun bodyMeasureSetText(
    draft: BodyMeasureDraft,
    metric: BodyMetric,
    text: String,
): BodyMeasureDraft = draft.copy(
    values = draft.values + (metric to BodyInput.clean(text)),
    touched = draft.touched + metric,
)

/** Changes the field of [metric] by one step of the metric inside its range. */
fun bodyMeasureStep(
    draft: BodyMeasureDraft,
    metric: BodyMetric,
    direction: Int,
    decimalSeparator: Char,
): BodyMeasureDraft {
    val current = BodyInput.parse(draft.values[metric].orEmpty(), metric)
    val next = BodyInput.stepped(current, metric, direction)
    return draft.copy(
        values = draft.values + (metric to BodyInput.format(next, metric, decimalSeparator)),
        touched = draft.touched + metric,
    )
}

/** Non-empty texts of the sheet rows. */
fun bodyMeasureFilledTexts(draft: BodyMeasureDraft): Map<BodyMetric, String> =
    draft.metrics.mapNotNull { metric ->
        val text = draft.values[metric].orEmpty()
        if (text.isEmpty()) null else metric to text
    }.toMap()

/** Whether a non-empty text is not a value inside the range of [metric]. */
fun bodyMeasureFieldError(text: String, metric: BodyMetric): Boolean {
    if (text.isEmpty()) return false
    val value = BodyInput.parse(text, metric) ?: return true
    return !BodyInput.inRange(metric, value)
}

fun bodyMeasureHasErrors(draft: BodyMeasureDraft): Boolean =
    bodyMeasureFilledTexts(draft).any { (metric, text) -> bodyMeasureFieldError(text, metric) }

/** Only the filled valid rows, parsed into the smallest unit of each metric. */
fun bodyMeasureSaveValues(draft: BodyMeasureDraft): Map<BodyMetric, Int> =
    bodyMeasureFilledTexts(draft).mapNotNull { (metric, text) ->
        BodyInput.parse(text, metric)?.let { metric to it }
    }.toMap()

/** Days that have a record of the metric or pair of [draft]. */
fun bodyMeasureMarkedDays(records: List<BodyRecord>, draft: BodyMeasureDraft): Set<LocalDate> {
    val metrics = draft.metrics
    return records.filter { it.metric in metrics }.map { it.day }.toSet()
}
