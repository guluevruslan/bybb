package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.before
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.history.YearMonth
import kotlinx.datetime.LocalDate

/** Records of [part] on [day] as values in the smallest unit of each metric. */
fun bodyPartRecords(
    records: List<BodyRecord>,
    part: BodyPart,
    day: LocalDate,
): Map<BodyMetric, Int> = records
    .filter { it.day == day && it.metric.part == part }
    .associate { it.metric to it.value }

/** Days that have at least one record of [part]. */
fun bodyMarkedDays(records: List<BodyRecord>, part: BodyPart): Set<LocalDate> =
    records.filter { it.metric.part == part }.map { it.day }.toSet()

/** The metrics of [part] in the declaration order of [BodyMetric]. */
fun bodyPartMetrics(part: BodyPart): List<BodyMetric> =
    BodyMetric.entries.filter { it.part == part }

/** The last record value of [metric] strictly before [day], or null. */
fun bodyPreviousValue(
    records: List<BodyRecord>,
    metric: BodyMetric,
    day: LocalDate,
): Int? = records.before(metric, day)?.value

/**
 * The draft of the entry screen of one part: the chosen day, the texts of the
 * fields, the texts shown when the screen was opened, the fields the user has
 * changed, the records stored on the day, and the state of the date sheet and
 * the save question.
 */
data class BodyEntryDraft(
    val part: BodyPart,
    val day: LocalDate,
    val values: Map<BodyMetric, String> = emptyMap(),
    val touched: Set<BodyMetric> = emptySet(),
    val saved: Map<BodyMetric, Int> = emptyMap(),
    val ask: Boolean = false,
    val calendarOpen: Boolean = false,
    val calendarMonth: YearMonth? = null,
    val opened: Map<BodyMetric, String> = emptyMap(),
)

private fun fieldText(
    value: Int,
    metric: BodyMetric,
    decimalSeparator: Char,
    unit: WeightUnit,
): String = BodyInput.format(value, metric, unit, decimalSeparator)

private fun valuesOfDay(
    records: List<BodyRecord>,
    part: BodyPart,
    day: LocalDate,
    decimalSeparator: Char,
    unit: WeightUnit,
): Map<BodyMetric, String> = bodyPartRecords(records, part, day)
    .mapValues { (metric, value) -> fieldText(value, metric, decimalSeparator, unit) }

/** Starts with [today]; records of the day, if any, are already filled in. */
fun newBodyEntryDraft(
    part: BodyPart,
    today: LocalDate,
    records: List<BodyRecord>,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): BodyEntryDraft {
    val saved = bodyPartRecords(records, part, today)
    val values = valuesOfDay(records, part, today, decimalSeparator, unit)
    return BodyEntryDraft(
        part = part,
        day = today,
        values = values,
        saved = saved,
        opened = values,
    )
}

/**
 * Changes the chosen day. Fields the user has not touched take the records of
 * the new day; typed fields stay as they are.
 */
fun changeBodyEntryDay(
    draft: BodyEntryDraft,
    day: LocalDate,
    records: List<BodyRecord>,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): BodyEntryDraft {
    val saved = bodyPartRecords(records, draft.part, day)
    val nextValues = mutableMapOf<BodyMetric, String>()
    val nextOpened = mutableMapOf<BodyMetric, String>()
    bodyPartMetrics(draft.part).forEach { metric ->
        saved[metric]?.let { value ->
            nextOpened[metric] = fieldText(value, metric, decimalSeparator, unit)
        }
        if (metric in draft.touched) {
            val typed = draft.values[metric].orEmpty()
            if (typed.isNotEmpty()) nextValues[metric] = typed
        } else {
            saved[metric]?.let { value ->
                nextValues[metric] = fieldText(value, metric, decimalSeparator, unit)
            }
        }
    }
    return draft.copy(
        day = day,
        values = nextValues,
        saved = saved,
        opened = nextOpened,
        calendarOpen = false,
    )
}

/** Stores the cleaned text of a field and marks the field as touched. */
fun bodyEntrySetText(
    draft: BodyEntryDraft,
    metric: BodyMetric,
    text: String,
    decimalSeparator: Char? = null,
): BodyEntryDraft {
    val cleaned = BodyInput.clean(text, decimalSeparator)
    val values = if (cleaned.isEmpty()) {
        draft.values - metric
    } else {
        draft.values + (metric to cleaned)
    }
    return draft.copy(values = values, touched = draft.touched + metric)
}

/** Value of the text of [metric], or null when the text is not a number. */
fun bodyEntryParsed(
    text: String,
    metric: BodyMetric,
    unit: WeightUnit = WeightUnit.KG,
): Int? = BodyInput.parse(text, metric, unit)

/** Whether a non-empty text is not a valid value inside the range of [metric]. */
fun bodyEntryFieldError(
    text: String,
    metric: BodyMetric,
    unit: WeightUnit = WeightUnit.KG,
): Boolean {
    if (text.isEmpty()) return false
    val value = BodyInput.parse(text, metric, unit) ?: return true
    return !BodyInput.inRange(metric, value)
}

/** The metrics of the part that hold a number to save. */
fun bodyEntryFilledMetrics(draft: BodyEntryDraft): List<BodyMetric> =
    bodyPartMetrics(draft.part).filter { draft.values[it].orEmpty().isNotEmpty() }

fun bodyEntryFilledCount(draft: BodyEntryDraft): Int = bodyEntryFilledMetrics(draft).size

fun bodyEntryHasErrors(draft: BodyEntryDraft, unit: WeightUnit = WeightUnit.KG): Boolean =
    bodyEntryFilledMetrics(draft).any { metric ->
        bodyEntryFieldError(draft.values[metric].orEmpty(), metric, unit)
    }

/**
 * Only the filled fields, in the smallest unit of each metric. A field whose text
 * is still what was shown at the opening keeps its stored grams.
 */
fun bodyEntrySaveValues(
    draft: BodyEntryDraft,
    unit: WeightUnit = WeightUnit.KG,
): Map<BodyMetric, Int> =
    bodyEntryFilledMetrics(draft).mapNotNull { metric ->
        val text = draft.values[metric].orEmpty()
        val stored = draft.saved[metric]
        if (stored != null && draft.opened[metric] == text) {
            metric to stored
        } else {
            bodyEntryParsed(text, metric, unit)?.let { metric to it }
        }
    }.toMap()

/** Typed non-empty values that differ from the texts shown on the chosen day. */
fun bodyEntryDirty(draft: BodyEntryDraft): Boolean =
    draft.touched.any { metric ->
        val text = draft.values[metric].orEmpty()
        if (text.isEmpty()) {
            false
        } else {
            val stored = draft.saved[metric]
            stored == null || draft.opened[metric] != text
        }
    }
