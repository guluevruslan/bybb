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
import io.github.guluevruslan.bybb.core.format.WeightUnit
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
 * [opened] keeps the texts shown when the sheet opened and [origin] the stored
 * grams behind them, so an untouched value is not rewritten.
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
    val opened: Map<BodyMetric, String> = emptyMap(),
    val origin: Map<BodyMetric, Int> = emptyMap(),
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
    unit: WeightUnit = WeightUnit.KG,
): BodyMeasureDraft {
    val target = bodyPageTargetMetric(metric)
    val pair = pairOf(target)
    val metrics = pair?.let { listOf(it.right, it.left) } ?: listOf(target)
    val values = mutableMapOf<BodyMetric, String>()
    val opened = mutableMapOf<BodyMetric, String>()
    val origin = mutableMapOf<BodyMetric, Int>()
    metrics.forEach { item ->
        val value = bodyMeasurePrefillValue(records, item, today)
        if (value != null) {
            val text = BodyInput.format(value, item, unit, decimalSeparator)
            values[item] = text
            opened[item] = text
            origin[item] = value
        } else {
            values[item] = ""
        }
    }
    return BodyMeasureDraft(
        metric = target,
        editing = false,
        day = today,
        values = values,
        saved = savedOn(records, metrics, today),
        opened = opened,
        origin = origin,
    )
}

/** The correction of the record of [metric] on [day]. */
fun newBodyMeasureEdit(
    metric: BodyMetric,
    day: LocalDate,
    records: List<BodyRecord>,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): BodyMeasureDraft {
    val stored = records.firstOrNull { it.metric == metric && it.day == day }?.value
    val value = stored ?: bodyMeasurePrefillValue(records, metric, day)
    val text = value?.let { BodyInput.format(it, metric, unit, decimalSeparator) }.orEmpty()
    return BodyMeasureDraft(
        metric = metric,
        editing = true,
        day = day,
        values = if (text.isEmpty()) emptyMap() else mapOf(metric to text),
        saved = if (stored != null) mapOf(metric to stored) else emptyMap(),
        opened = if (text.isEmpty()) emptyMap() else mapOf(metric to text),
        origin = if (value == null) emptyMap() else mapOf(metric to value),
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
    unit: WeightUnit = WeightUnit.KG,
): BodyMeasureDraft {
    val metrics = draft.metrics
    val values = mutableMapOf<BodyMetric, String>()
    val opened = mutableMapOf<BodyMetric, String>()
    val origin = mutableMapOf<BodyMetric, Int>()
    metrics.forEach { metric ->
        if (metric in draft.touched) {
            values[metric] = draft.values[metric].orEmpty()
        } else {
            val value = bodyMeasurePrefillValue(records, metric, day)
            if (value != null) {
                val text = BodyInput.format(value, metric, unit, decimalSeparator)
                values[metric] = text
                opened[metric] = text
                origin[metric] = value
            } else {
                values[metric] = ""
            }
        }
    }
    return draft.copy(
        day = day,
        values = values,
        opened = opened,
        origin = origin,
        saved = savedOn(records, metrics, day),
        calendarOpen = false,
    )
}

/** Stores the cleaned text of the field of [metric]. */
fun bodyMeasureSetText(
    draft: BodyMeasureDraft,
    metric: BodyMetric,
    text: String,
    decimalSeparator: Char? = null,
): BodyMeasureDraft = draft.copy(
    values = draft.values + (metric to BodyInput.clean(text, decimalSeparator)),
    touched = draft.touched + metric,
)

/** Changes the field of [metric] by one step of the metric inside its range. */
fun bodyMeasureStep(
    draft: BodyMeasureDraft,
    metric: BodyMetric,
    direction: Int,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): BodyMeasureDraft {
    val current = BodyInput.parse(draft.values[metric].orEmpty(), metric, unit)
    val next = BodyInput.stepped(current, metric, unit, direction)
    return draft.copy(
        values = draft.values + (metric to BodyInput.format(next, metric, unit, decimalSeparator)),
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
fun bodyMeasureFieldError(
    text: String,
    metric: BodyMetric,
    unit: WeightUnit = WeightUnit.KG,
): Boolean {
    if (text.isEmpty()) return false
    val value = BodyInput.parse(text, metric, unit) ?: return true
    return !BodyInput.inRange(metric, value)
}

fun bodyMeasureHasErrors(draft: BodyMeasureDraft, unit: WeightUnit = WeightUnit.KG): Boolean =
    bodyMeasureFilledTexts(draft).any { (metric, text) -> bodyMeasureFieldError(text, metric, unit) }

/**
 * Only the filled valid rows, parsed into the smallest unit of each metric.
 * A text that still matches what was shown at the opening keeps its stored grams.
 */
fun bodyMeasureSaveValues(
    draft: BodyMeasureDraft,
    unit: WeightUnit = WeightUnit.KG,
): Map<BodyMetric, Int> =
    bodyMeasureFilledTexts(draft).mapNotNull { (metric, text) ->
        val stored = draft.origin[metric]
        if (stored != null && draft.opened[metric] == text) {
            metric to stored
        } else {
            BodyInput.parse(text, metric, unit)?.let { metric to it }
        }
    }.toMap()

/** Days that have a record of the metric or pair of [draft]. */
fun bodyMeasureMarkedDays(records: List<BodyRecord>, draft: BodyMeasureDraft): Set<LocalDate> {
    val metrics = draft.metrics
    return records.filter { it.metric in metrics }.map { it.day }.toSet()
}
