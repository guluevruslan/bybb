package io.github.guluevruslan.bybb.core.body

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

data class BodyRecord(
    val metric: BodyMetric,
    val day: LocalDate,
    val value: Int,
)

enum class BodyPeriod { THREE_MONTHS, YEAR, ALL }

fun List<BodyRecord>.latest(metric: BodyMetric): BodyRecord? =
    filter { it.metric == metric }.maxByOrNull { it.day }

/** The last record of [metric] strictly before [day]. */
fun List<BodyRecord>.before(metric: BodyMetric, day: LocalDate): BodyRecord? =
    filter { it.metric == metric && it.day < day }.maxByOrNull { it.day }

/** Latest minus the previous record of [metric], null with fewer than two records. */
fun List<BodyRecord>.change(metric: BodyMetric): Int? {
    val sorted = filter { it.metric == metric }.sortedBy { it.day }
    if (sorted.size < 2) return null
    return sorted[sorted.size - 1].value - sorted[sorted.size - 2].value
}

fun List<BodyRecord>.onDay(day: LocalDate): Map<BodyMetric, Int> =
    filter { it.day == day }.associate { it.metric to it.value }

/**
 * Records of [metric] inside [period] relative to [today], sorted by day ascending.
 * The border day of the period belongs to it.
 */
fun List<BodyRecord>.within(
    metric: BodyMetric,
    period: BodyPeriod,
    today: LocalDate,
): List<BodyRecord> {
    val cutoff = when (period) {
        BodyPeriod.THREE_MONTHS -> today - DatePeriod(months = 3)
        BodyPeriod.YEAR -> today - DatePeriod(years = 1)
        BodyPeriod.ALL -> null
    }
    return filter { it.metric == metric && (cutoff == null || it.day >= cutoff) }
        .sortedBy { it.day }
}
