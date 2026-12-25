package io.github.guluevruslan.bybb.core.food

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** The length of a totals period: a week from Monday to Sunday or a calendar month. */
enum class PeriodKind {
    WEEK,
    MONTH,
}

/** A closed range of days [start]..[end] of one [kind]. */
data class TotalsPeriod(
    val kind: PeriodKind,
    val start: LocalDate,
    val end: LocalDate,
) {
    init {
        require(start <= end) { "Period $start..$end is reversed" }
    }

    /** The period of the same kind right before this one. */
    fun previous(): TotalsPeriod = period(kind, start.minus(DatePeriod(days = 1)))

    /**
     * The period of the same kind right after this one, or null when it would be later
     * than the period of [today].
     */
    fun next(today: LocalDate): TotalsPeriod? {
        val candidate = period(kind, end.plus(DatePeriod(days = 1)))
        val current = period(kind, today)
        return if (candidate.start > current.start) null else candidate
    }
}

/** The week from Monday to Sunday or the calendar month that contains [date]. */
fun period(kind: PeriodKind, date: LocalDate): TotalsPeriod = when (kind) {
    PeriodKind.WEEK -> {
        val start = date.minus(DatePeriod(days = date.dayOfWeek.isoDayNumber - 1))
        TotalsPeriod(kind, start, start.plus(DatePeriod(days = 6)))
    }
    PeriodKind.MONTH -> {
        val start = LocalDate(date.year, date.month, 1)
        val nextMonth = start.plus(DatePeriod(months = 1))
        TotalsPeriod(kind, start, nextMonth.minus(DatePeriod(days = 1)))
    }
}

/** One day of the diary as the totals need it: exact [eaten], norm snapshot and whether food was logged. */
data class DayFood(
    val day: LocalDate,
    val eaten: Eaten,
    val norm: SavedNorm? = null,
    val hasRecords: Boolean = eaten != Eaten.ZERO,
)

/** The numbers of one day of a totals period. */
data class TotalsDay(
    val day: LocalDate,
    val kcal: Int,
    val normKcal: Int?,
    val state: DayState,
    val isToday: Boolean,
    val hasRecords: Boolean,
) {
    val status: DayStatus get() = state.status
}

/** The labels of the chart axis: lines at 0, [step], 2*[step] ... [top]. */
data class ChartScale(
    val step: Int,
    val top: Int,
) {
    /** The number of lines, including the zero line. */
    val lines: Int get() = top / step + 1
}

/**
 * A round axis step of 1, 2 or 5 times a power of ten, with 3 or 4 lines, that covers [max].
 * A zero [max] gives the step 100 and the lines 0, 100, 200.
 */
fun chartScale(max: Int): ChartScale {
    if (max <= 0) return ChartScale(step = 100, top = 200)
    val step = niceCeil((max + 2) / 3)
    val intervals = maxOf(2, (max + step - 1) / step)
    return ChartScale(step = step, top = step * intervals)
}

/** The smallest number 1, 2 or 5 times a power of ten that is at least [value] (value >= 1). */
private fun niceCeil(value: Int): Int {
    var factor = 1
    while (true) {
        for (base in intArrayOf(1, 2, 5)) {
            val candidate = base * factor
            if (candidate >= value) return candidate
        }
        if (factor > Int.MAX_VALUE / 10) return Int.MAX_VALUE
        factor *= 10
    }
}

/** The totals of a period, its days in order and the chart axis scale. */
data class PeriodTotals(
    val period: TotalsPeriod,
    val days: List<TotalsDay>,
    val averageKcal: Double?,
    val averageProtein: Double?,
    val averageFat: Double?,
    val averageCarbs: Double?,
    val averageNorm: Macros?,
    val below: Int,
    val within: Int,
    val above: Int,
    val averageDeviationPercent: Double?,
    val scale: ChartScale,
)

/**
 * The totals of [period].
 *
 * [entries] are the days with food or a norm snapshot; days without an entry have no
 * records and no norm. The average calories and macros use finished days ([today]
 * exclusive) with records, so today and empty days do not change them. The average norm
 * is the average of the norm macros (rounded half up to whole grams) over finished days
 * with records and a norm; it is null when there are no such days. The counts below,
 * within and above the norm use finished days with a norm and records. The average
 * deviation is the signed average of (eaten - norm) * 100 / norm in percent over finished
 * days with a norm and records; it is null when there are no such days.
 */
fun periodTotals(
    period: TotalsPeriod,
    entries: List<DayFood>,
    today: LocalDate,
): PeriodTotals {
    val byDay = entries.associateBy { it.day }
    val days = mutableListOf<TotalsDay>()
    var date = period.start
    while (date <= period.end) {
        val entry = byDay[date]
        val eaten = entry?.eaten ?: Eaten.ZERO
        val norm = entry?.norm
        val target = norm?.let { DayTarget(normId = null, name = it.name, color = it.color, macros = it.macros) }
        days.add(
            TotalsDay(
                day = date,
                kcal = eaten.kcalRounded(),
                normKcal = norm?.macros?.kcal,
                state = dayState(target, eaten),
                isToday = date == today,
                hasRecords = entry?.hasRecords ?: false,
            ),
        )
        date = date.plus(DatePeriod(days = 1))
    }

    val finished = days.filter { it.day < today }
    val recorded = finished.filter { it.hasRecords }
    val withNorm = recorded.filter { it.normKcal != null }

    var sumKcal = 0L
    var sumProtein = 0L
    var sumFat = 0L
    var sumCarbs = 0L
    for (day in recorded) {
        val eaten = byDay.getValue(day.day).eaten
        sumKcal += day.kcal
        sumProtein += eaten.proteinGrams()
        sumFat += eaten.fatGrams()
        sumCarbs += eaten.carbsGrams()
    }
    val count = recorded.size
    fun average(sum: Long): Double? = if (count == 0) null else sum.toDouble() / count

    var normProtein = 0L
    var normFat = 0L
    var normCarbs = 0L
    for (day in withNorm) {
        val macros = byDay.getValue(day.day).norm?.macros ?: continue
        normProtein += macros.protein
        normFat += macros.fat
        normCarbs += macros.carbs
    }
    val averageNorm = if (withNorm.isEmpty()) {
        null
    } else {
        Macros(
            protein = averageGrams(normProtein, withNorm.size),
            fat = averageGrams(normFat, withNorm.size),
            carbs = averageGrams(normCarbs, withNorm.size),
        )
    }

    var deviationSum = 0.0
    var deviationCount = 0
    for (day in withNorm) {
        val normKcal = day.normKcal ?: continue
        if (normKcal <= 0) continue
        deviationSum += (day.kcal - normKcal) * 100.0 / normKcal
        deviationCount += 1
    }

    val maxValue = days.maxOfOrNull { maxOf(it.kcal, it.normKcal ?: 0) } ?: 0

    return PeriodTotals(
        period = period,
        days = days,
        averageKcal = average(sumKcal),
        averageProtein = average(sumProtein),
        averageFat = average(sumFat),
        averageCarbs = average(sumCarbs),
        averageNorm = averageNorm,
        below = withNorm.count { it.status == DayStatus.BELOW },
        within = withNorm.count { it.status == DayStatus.WITHIN },
        above = withNorm.count { it.status == DayStatus.ABOVE },
        averageDeviationPercent = if (deviationCount == 0) null else deviationSum / deviationCount,
        scale = chartScale(maxValue),
    )
}

/** [sum] divided by [count] rounded half up to whole grams; [count] must be positive. */
private fun averageGrams(sum: Long, count: Int): Int =
    ((sum * 2L + count) / (2L * count)).toInt()
