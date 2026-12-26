package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.DayFood
import io.github.guluevruslan.bybb.core.food.DayStatus
import io.github.guluevruslan.bybb.core.food.DayTarget
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.food.PeriodTotals
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.food.TotalsDay
import io.github.guluevruslan.bybb.core.food.TotalsPeriod
import io.github.guluevruslan.bybb.core.food.periodTotals
import io.github.guluevruslan.bybb.core.food.resolveDay
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.data.FoodDaySum
import kotlin.math.roundToInt
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

internal val RU_MONTH_GENITIVE = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)

internal val EN_MONTH_SHORT = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

internal val RU_WEEKDAYS_SHORT = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
internal val EN_WEEKDAYS_SHORT = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/** The weekday name of [date] in the short form of [language]. */
internal fun weekdayShort(date: LocalDate, language: String): String {
    val index = date.dayOfWeek.ordinal
    return if (isRussian(language)) RU_WEEKDAYS_SHORT[index] else EN_WEEKDAYS_SHORT[index]
}

/** The date as the calendar names it: "Пт, 1 января" or "Fri, Jan 1". */
internal fun calendarDateText(date: LocalDate, language: String): String {
    val weekday = weekdayShort(date, language)
    val month = if (isRussian(language)) {
        RU_MONTH_GENITIVE[date.month.ordinal]
    } else {
        EN_MONTH_SHORT[date.month.ordinal]
    }
    return if (isRussian(language)) {
        "$weekday, ${date.day} $month"
    } else {
        "$weekday, $month ${date.day}"
    }
}

/** The norm snapshot of a saved day, or null when the day had no norm. */
internal fun savedNormOf(saved: SavedDay?): SavedNorm? =
    (saved as? SavedDay.WithNorm)?.norm

internal fun targetNormOf(target: DayTarget?): SavedNorm? =
    target?.let { SavedNorm(name = it.name, color = it.color, macros = it.macros) }

/**
 * The core day entries of [period] from the stored day sums of the range, the choice of
 * [today] and the norms. Past days use their saved norm only, today uses its current
 * norm, and future days get their planned norm with no records.
 */
fun totalsEntries(
    period: TotalsPeriod,
    today: LocalDate,
    sums: List<FoodDaySum>,
    todayChoice: DayChoice?,
    norms: List<Norm>,
    isTraining: (LocalDate) -> Boolean,
    counting: Boolean,
): List<DayFood> {
    val byDay = sums.associateBy { it.day }
    val result = mutableListOf<DayFood>()
    var date = period.start
    while (date <= period.end) {
        when {
            date < today -> {
                val sum = byDay[date]
                if (sum != null) {
                    result += DayFood(
                        day = date,
                        eaten = sum.eaten,
                        norm = savedNormOf(sum.saved),
                    )
                }
            }
            date == today -> {
                val eaten = byDay[today]?.eaten ?: Eaten.ZERO
                val norm = targetNormOf(
                    resolveDay(
                        day = today,
                        today = today,
                        choice = todayChoice,
                        saved = null,
                        norms = norms,
                        isTraining = isTraining,
                        counting = counting,
                    ),
                )
                if (eaten != Eaten.ZERO || norm != null) {
                    result += DayFood(day = today, eaten = eaten, norm = norm)
                }
            }
            else -> {
                val norm = targetNormOf(
                    resolveDay(
                        day = date,
                        today = today,
                        choice = null,
                        saved = null,
                        norms = norms,
                        isTraining = isTraining,
                        counting = counting,
                    ),
                )
                if (norm != null) {
                    result += DayFood(day = date, eaten = Eaten.ZERO, norm = norm)
                }
            }
        }
        date = date.plus(DatePeriod(days = 1))
    }
    return result
}

/** One drawn bar of the totals chart. */
data class StatsBarView(
    val day: LocalDate,
    val label: String,
    val description: String,
    val blueFraction: Float,
    val overFraction: Float,
    val normFraction: Float?,
    val selected: Boolean,
)

/** One labelled line of the chart axis. */
data class StatsAxisLine(
    val fraction: Float,
    val label: String,
)

/** One of the three average macro bars. */
data class StatsMacroView(
    val label: String,
    val fraction: Float,
    val valueText: String,
    val detailText: String,
)

/** One row of the day or week list of the totals. */
data class StatsRowView(
    val label: String,
    val detail: String,
    val value: String,
)

/** The numbers of the selected day of the totals. */
data class StatsSelectedDay(
    val day: LocalDate,
    val title: String,
    val subtitle: String,
    val canOpen: Boolean,
)

/** The number of days within, above and below the norm. */
data class StatsCounts(
    val within: Int,
    val above: Int,
    val below: Int,
)

/** Everything the totals board shows for one period. */
data class StatsView(
    val kind: PeriodKind,
    val period: TotalsPeriod,
    val title: String,
    val averageNumber: String?,
    val averageCaption: String,
    val hasNormLines: Boolean,
    val empty: Boolean,
    val axisLines: List<StatsAxisLine>,
    val bars: List<StatsBarView>,
    val selected: StatsSelectedDay?,
    val counts: StatsCounts?,
    val macros: List<StatsMacroView>,
    val rows: List<StatsRowView>,
    val canNext: Boolean,
)

private fun monthGenitive(month: Int, language: String): String = RU_MONTH_GENITIVE[month - 1]

/** "18–24 января" or "Январь 2027"; English "Jan 18–24" and "January 2027". */
internal fun periodTitle(period: TotalsPeriod, language: String): String {
    if (period.kind == PeriodKind.MONTH) {
        return monthTitle(YearMonth.of(period.start), language)
    }
    val start = period.start
    val end = period.end
    return rangeLabel(start, end, language)
}

/** A short range inside one month: "18–24 января" or "Jan 18–24". */
internal fun rangeLabel(start: LocalDate, end: LocalDate, language: String): String {
    val ru = isRussian(language)
    if (start == end) {
        return if (ru) {
            "${start.day} ${monthGenitive(start.month.ordinal + 1, language)}"
        } else {
            "${EN_MONTH_SHORT[start.month.ordinal]} ${start.day}"
        }
    }
    if (start.month == end.month && start.year == end.year) {
        return if (ru) {
            "${start.day}–${end.day} ${monthGenitive(start.month.ordinal + 1, language)}"
        } else {
            "${EN_MONTH_SHORT[start.month.ordinal]} ${start.day}–${end.day}"
        }
    }
    return if (ru) {
        val left = "${start.day} ${monthGenitive(start.month.ordinal + 1, language)}"
        val right = "${end.day} ${monthGenitive(end.month.ordinal + 1, language)}"
        "$left – $right"
    } else {
        "${EN_MONTH_SHORT[start.month.ordinal]} ${start.day} – " +
            "${EN_MONTH_SHORT[end.month.ordinal]} ${end.day}"
    }
}

internal fun recordedDaysCaption(count: Int, language: String): String {
    if (!isRussian(language)) {
        return if (count == 1) {
            "Over 1 day with records, today excluded"
        } else {
            "Over $count days with records, today excluded"
        }
    }
    val word = when {
        count % 10 == 1 && count % 100 != 11 -> "дню"
        else -> "дням"
    }
    return "По $count $word с записями, без сегодняшнего"
}

internal fun noRecordsText(language: String): String =
    if (isRussian(language)) "не записано" else "not logged"

internal fun dayInProgressText(language: String): String =
    if (isRussian(language)) "день идёт" else "day in progress"

internal fun withoutNormText(language: String): String =
    if (isRussian(language)) "без нормы" else "no norm"

internal fun withinText(language: String): String =
    if (isRussian(language)) "в норме" else "within norm"

internal fun normWord(language: String): String =
    if (isRussian(language)) "Норма" else "Norm"

/** The first letter of a standalone text in upper case. */
internal fun capitalizeText(text: String): String =
    if (text.isEmpty()) "" else text[0].uppercaseChar() + text.substring(1)

private fun belowText(diff: Int, language: String): String =
    if (isRussian(language)) {
        "меньше на ${numberText(diff, language)}"
    } else {
        "${numberText(diff, language)} under"
    }

private fun aboveText(diff: Int, language: String): String =
    if (isRussian(language)) {
        "больше на ${numberText(diff, language)}"
    } else {
        "${numberText(diff, language)} over"
    }

/** The accessible text of one totals bar. */
fun barDescription(day: TotalsDay, today: LocalDate, language: String): String {
    val title = dayTitle(day.day, today, language)
    if (!day.hasRecords) {
        if (day.isToday) return "$title: ${dayInProgressText(language)}"
        return "$title: ${noRecordsText(language)}"
    }
    if (day.isToday) return "$title: ${kcalText(day.kcal, language)}, ${dayInProgressText(language)}"
    val normKcal = day.normKcal
    if (normKcal == null) return "$title: ${kcalText(day.kcal, language)}, ${withoutNormText(language)}"
    val detail = when (day.status) {
        DayStatus.BELOW -> belowText(day.state.remainingKcal, language)
        DayStatus.ABOVE -> aboveText(-day.state.remainingKcal, language)
        DayStatus.WITHIN -> withinText(language)
        DayStatus.NONE -> withoutNormText(language)
    }
    return "$title: ${kcalText(day.kcal, language)}, $detail"
}

private fun selectedDayView(day: TotalsDay, today: LocalDate, language: String): StatsSelectedDay {
    val titleDay = dayTitle(day.day, today, language)
    val title = if (day.hasRecords) {
        "$titleDay: ${kcalText(day.kcal, language)}"
    } else if (day.isToday) {
        "$titleDay: ${dayInProgressText(language)}"
    } else {
        "$titleDay: ${noRecordsText(language)}"
    }
    val norm = day.normKcal
    val subtitle = when {
        day.isToday && norm != null -> {
            "${normWord(language)} ${numberText(norm, language)}, ${dayInProgressText(language)}"
        }
        day.isToday -> capitalizeText(dayInProgressText(language))
        norm == null -> capitalizeText(withoutNormText(language))
        !day.hasRecords -> "${normWord(language)} ${numberText(norm, language)}"
        else -> when (day.status) {
            DayStatus.BELOW -> {
                "${normWord(language)} ${numberText(norm, language)}, " +
                    belowText(day.state.remainingKcal, language)
            }
            DayStatus.ABOVE -> {
                "${normWord(language)} ${numberText(norm, language)}, " +
                    aboveText(-day.state.remainingKcal, language)
            }
            DayStatus.WITHIN -> {
                "${normWord(language)} ${numberText(norm, language)}, ${withinText(language)}"
            }
            DayStatus.NONE -> capitalizeText(withoutNormText(language))
        }
    }
    return StatsSelectedDay(
        day = day.day,
        title = title,
        subtitle = subtitle,
        canOpen = day.day <= today,
    )
}

private fun macroViews(totals: PeriodTotals, language: String): List<StatsMacroView> {
    val names = macroNames(language)
    val ru = isRussian(language)
    val unit = if (ru) "г" else "g"
    val averages = listOf(totals.averageProtein, totals.averageFat, totals.averageCarbs)
    val norm = totals.averageNorm
    val targets = listOf(norm?.protein, norm?.fat, norm?.carbs)
    val calorieParts = listOf(
        (totals.averageProtein ?: 0.0) * 4.0,
        (totals.averageFat ?: 0.0) * 9.0,
        (totals.averageCarbs ?: 0.0) * 4.0,
    )
    val calorieTotal = calorieParts.sum()
    val labels = listOf(names.first, names.second, names.third)
    return labels.indices.map { index ->
        val average = averages[index]
        val target = targets[index]
        if (average == null) {
            StatsMacroView(
                label = labels[index],
                fraction = 0f,
                valueText = "—",
                detailText = "",
            )
        } else if (target != null && target > 0) {
            StatsMacroView(
                label = labels[index],
                fraction = (average / target).toFloat().coerceIn(0f, 1f),
                valueText = numberText(average.roundToInt(), language),
                detailText = if (ru) {
                    " из\u00A0$target\u00A0$unit"
                } else {
                    " of\u00A0$target\u00A0$unit"
                },
            )
        } else {
            val fraction = if (calorieTotal > 0.0) {
                (calorieParts[index] / calorieTotal).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            StatsMacroView(
                label = labels[index],
                fraction = fraction,
                valueText = numberText(average.roundToInt(), language),
                detailText = "\u00A0$unit",
            )
        }
    }
}

private fun rowDetail(day: TotalsDay, language: String): String = when {
    day.isToday -> dayInProgressText(language)
    !day.hasRecords -> noRecordsText(language)
    day.normKcal == null -> withoutNormText(language)
    day.status == DayStatus.BELOW -> belowText(day.state.remainingKcal, language)
    day.status == DayStatus.ABOVE -> aboveText(-day.state.remainingKcal, language)
    day.status == DayStatus.WITHIN -> withinText(language)
    else -> ""
}

private fun dayRows(totals: PeriodTotals, today: LocalDate, language: String): List<StatsRowView> =
    totals.days.filter { it.hasRecords || it.isToday }.map { day ->
        StatsRowView(
            label = dayTitle(day.day, today, language),
            detail = rowDetail(day, language),
            value = numberText(day.kcal, language),
        )
    }

private fun weekRows(
    period: TotalsPeriod,
    days: List<DayFood>,
    today: LocalDate,
    language: String,
): List<StatsRowView> {
    val rows = mutableListOf<StatsRowView>()
    val firstMonday = period.start.minus(
        DatePeriod(days = period.start.dayOfWeek.isoDayNumber - 1),
    )
    var weekStart = firstMonday
    val averageWord = if (isRussian(language)) "в среднем" else "average"
    while (weekStart <= period.end) {
        val clippedStart = maxOf(weekStart, period.start)
        val weekEnd = weekStart.plus(DatePeriod(days = 6))
        val clippedEnd = minOf(weekEnd, period.end)
        val weekPeriod = TotalsPeriod(PeriodKind.WEEK, clippedStart, clippedEnd)
        val average = periodTotals(weekPeriod, days, today).averageKcal
        if (average != null) {
            rows += StatsRowView(
                label = rangeLabel(clippedStart, clippedEnd, language),
                detail = averageWord,
                value = numberText(average.roundToInt(), language),
            )
        }
        weekStart = weekStart.plus(DatePeriod(days = 7))
    }
    return rows
}

/** Builds the totals board of [period] from the core entries [days]. */
fun statsView(
    period: TotalsPeriod,
    days: List<DayFood>,
    today: LocalDate,
    selectedDay: LocalDate?,
    language: String,
): StatsView {
    val totals = periodTotals(period, days, today)
    val hasNormLines = totals.days.any { it.normKcal != null }
    val top = totals.scale.top.toFloat().coerceAtLeast(1f)
    val axisLines = (0 until totals.scale.lines).map { index ->
        val value = index * totals.scale.step
        StatsAxisLine(
            fraction = (value / top).coerceIn(0f, 1f),
            label = numberText(value, language),
        )
    }
    val bars = totals.days.map { day ->
        val norm = day.normKcal
        val blueValue = if (norm != null) minOf(day.kcal, norm) else day.kcal
        val overValue = if (norm != null) (day.kcal - norm).coerceAtLeast(0) else 0
        val label = if (period.kind == PeriodKind.WEEK) {
            weekdayShort(day.day, language)
        } else if (day.day.day == 1 || day.day.day % 5 == 0) {
            day.day.day.toString()
        } else {
            ""
        }
        StatsBarView(
            day = day.day,
            label = label,
            description = barDescription(day, today, language),
            blueFraction = (blueValue / top).coerceIn(0f, 1f),
            overFraction = (overValue / top).coerceIn(0f, 1f),
            normFraction = norm?.let { (it / top).coerceIn(0f, 1f) },
            selected = day.day == selectedDay,
        )
    }
    val selected = selectedDay
        ?.let { day -> totals.days.firstOrNull { it.day == day } }
        ?.let { day -> selectedDayView(day, today, language) }
    val counts = if (hasNormLines) {
        StatsCounts(within = totals.within, above = totals.above, below = totals.below)
    } else {
        null
    }
    val rows = if (period.kind == PeriodKind.WEEK) {
        dayRows(totals, today, language)
    } else {
        weekRows(period, days, today, language)
    }
    return StatsView(
        kind = period.kind,
        period = period,
        title = periodTitle(period, language),
        averageNumber = totals.averageKcal?.roundToInt()?.let { numberText(it, language) },
        averageCaption = recordedDaysCaption(
            totals.days.count { it.day < today && it.hasRecords },
            language,
        ),
        hasNormLines = hasNormLines,
        empty = totals.days.none { it.hasRecords },
        axisLines = axisLines,
        bars = bars,
        selected = selected,
        counts = counts,
        macros = macroViews(totals, language),
        rows = rows,
        canNext = period.next(today) != null,
    )
}
