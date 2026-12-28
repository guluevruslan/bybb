package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.CalendarCell
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.DayFood
import io.github.guluevruslan.bybb.core.food.DayStatus
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.MonthCalendar
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.foodCalendar
import io.github.guluevruslan.bybb.core.food.resolveDay
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.data.FoodDaySum
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** The choice of the calendar tab: workouts, nutrition or intakes. */
enum class CalendarKind {
    WORKOUTS,
    NUTRITION,
    INTAKES,
    ;

    companion object {
        /** Parses a stored value; a missing or unknown one gives [WORKOUTS]. */
        fun fromStored(raw: String?): CalendarKind =
            entries.firstOrNull { it.name == raw } ?: WORKOUTS
    }
}

/** The colour tone of one day cell of the nutrition calendar. */
enum class CalendarTone {
    BELOW,
    WITHIN,
    ABOVE,
    NEUTRAL,
    PLANNED,
    EMPTY,
}

/** The norm of a calendar day as the calendar shows it: its name and colour. */
data class CalendarNorm(val name: String, val color: Int)

/** The nutrition calendar data: the core month grid, the norm calories and the norms of each day. */
data class CalendarData(
    val month: YearMonth,
    val calendar: MonthCalendar,
    val normKcalByDay: Map<LocalDate, Int>,
    val normByDay: Map<LocalDate, CalendarNorm>,
)

/** One day cell of the nutrition calendar. */
data class CalendarCellView(
    val date: LocalDate,
    val dayNumber: Int,
    val tone: CalendarTone,
    val secondaryText: String,
    val description: String,
    val selected: Boolean,
    val isToday: Boolean = false,
    val norm: CalendarNorm? = null,
)

/** The card under the nutrition calendar for the selected day. */
data class CalendarCardView(
    val day: LocalDate,
    val title: String,
    val value: String,
    val subtitle: String,
    val canOpen: Boolean,
)

/** Everything the nutrition calendar month shows. */
data class FoodCalendarView(
    val month: YearMonth,
    val monthTitle: String,
    val leadingEmpty: Int,
    val cells: List<CalendarCellView>,
    val card: CalendarCardView?,
    val canPrevious: Boolean,
    val canNext: Boolean,
    val normLegend: List<CalendarNorm> = emptyList(),
)

internal fun calendarNoRecordsText(language: String): String =
    if (isRussian(language)) "нет записей" else "no records"

private fun calendarBelow(diff: Int, language: String): String =
    if (isRussian(language)) {
        "меньше на ${kcalText(diff, language)}"
    } else {
        "${kcalText(diff, language)} under"
    }

private fun calendarAbove(diff: Int, language: String): String =
    if (isRussian(language)) {
        "больше на ${kcalText(diff, language)}"
    } else {
        "${kcalText(diff, language)} over"
    }

private fun todayText(language: String): String =
    if (isRussian(language)) "Сегодня" else "Today"

/**
 * Builds the nutrition calendar of [month] from the stored day sums, the norms and the
 * choice of [today]. Past days use their saved norm (and have no norm without records),
 * today has no status colour because the day is still going, and future days get their
 * planned norm.
 */
fun calendarData(
    month: YearMonth,
    today: LocalDate,
    sums: List<FoodDaySum>,
    todayChoice: DayChoice?,
    norms: List<Norm>,
    isTraining: (LocalDate) -> Boolean,
): CalendarData {
    val grid = monthGrid(month)
    val byDay = sums.associateBy { it.day }
    val entries = mutableListOf<DayFood>()
    val normKcalByDay = mutableMapOf<LocalDate, Int>()
    val normByDay = mutableMapOf<LocalDate, CalendarNorm>()
    var date = LocalDate(month.year, month.month, 1)
    val end = LocalDate(month.year, month.month, grid.days)
    while (date <= end) {
        when {
            date < today -> {
                val sum = byDay[date]
                if (sum != null) {
                    val norm = savedNormOf(sum.saved)
                    if (norm != null && sum.eaten != Eaten.ZERO) {
                        normKcalByDay[date] = norm.macros.kcal
                        normByDay[date] = CalendarNorm(norm.name, norm.color)
                    }
                    entries += DayFood(day = date, eaten = sum.eaten, norm = norm)
                }
            }
            date == today -> {
                val eaten = byDay[today]?.eaten ?: Eaten.ZERO
                val target = resolveDay(
                    day = today,
                    today = today,
                    choice = todayChoice,
                    saved = null,
                    norms = norms,
                    isTraining = isTraining,
                )
                if (target != null) {
                    normKcalByDay[today] = target.macros.kcal
                    normByDay[today] = CalendarNorm(target.name, target.color)
                }
                if (eaten != Eaten.ZERO) {
                    entries += DayFood(day = today, eaten = eaten, norm = null)
                }
            }
            else -> {
                val target = resolveDay(
                    day = date,
                    today = today,
                    choice = null,
                    saved = null,
                    norms = norms,
                    isTraining = isTraining,
                )
                if (target != null) {
                    normKcalByDay[date] = target.macros.kcal
                    normByDay[date] = CalendarNorm(target.name, target.color)
                }
            }
        }
        date = date.plus(DatePeriod(days = 1))
    }
    val calendar = foodCalendar(
        month = month,
        today = today,
        days = entries,
        plannedNormKcal = { day -> normKcalByDay[day] },
    )
    return CalendarData(
        month = month,
        calendar = calendar,
        normKcalByDay = normKcalByDay,
        normByDay = normByDay,
    )
}

private fun dayPrefix(date: LocalDate, today: LocalDate, language: String): String =
    if (date == today) todayText(language) else calendarDateText(date, language)

private fun normSuffix(norm: CalendarNorm?, language: String): String = when {
    norm == null -> ""
    isRussian(language) -> ", норма «${norm.name}»"
    else -> ", norm “${norm.name}”"
}

private fun cellDescription(
    date: LocalDate,
    cell: CalendarCell,
    norm: CalendarNorm?,
    today: LocalDate,
    language: String,
): String {
    val prefix = dayPrefix(date, today, language)
    val base = when (cell) {
        is CalendarCell.Logged -> {
            if (date == today) {
                "$prefix: ${kcalText(cell.kcal, language)}, ${dayInProgressText(language)}"
            } else {
                when (cell.state.status) {
                    DayStatus.BELOW -> {
                        "$prefix: ${kcalText(cell.kcal, language)}, " +
                            calendarBelow(cell.state.remainingKcal, language)
                    }
                    DayStatus.ABOVE -> {
                        "$prefix: ${kcalText(cell.kcal, language)}, " +
                            calendarAbove(-cell.state.remainingKcal, language)
                    }
                    DayStatus.WITHIN -> {
                        "$prefix: ${kcalText(cell.kcal, language)}, ${withinText(language)}"
                    }
                    DayStatus.NONE -> {
                        "$prefix: ${kcalText(cell.kcal, language)}, ${withoutNormText(language)}"
                    }
                }
            }
        }
        is CalendarCell.Planned -> "$prefix: ${kcalText(cell.normKcal, language)}"
        CalendarCell.Nothing -> "$prefix: ${calendarNoRecordsText(language)}"
    }
    return base + normSuffix(norm, language)
}

private fun cardView(
    date: LocalDate,
    cell: CalendarCell,
    normKcal: Int?,
    today: LocalDate,
    language: String,
): CalendarCardView {
    val prefix = dayPrefix(date, today, language)
    val value = when (cell) {
        is CalendarCell.Logged -> kcalText(cell.kcal, language)
        is CalendarCell.Planned -> kcalText(cell.normKcal, language)
        CalendarCell.Nothing -> calendarNoRecordsText(language)
    }
    val subtitle = when (cell) {
        is CalendarCell.Logged -> when {
            date == today -> if (normKcal != null) {
                "${normWord(language)} ${numberText(normKcal, language)}, " +
                    dayInProgressText(language)
            } else {
                capitalizeText(dayInProgressText(language))
            }
            normKcal == null -> capitalizeText(withoutNormText(language))
            cell.state.status == DayStatus.BELOW -> {
                "${normWord(language)} ${numberText(normKcal, language)}, " +
                    calendarBelow(cell.state.remainingKcal, language)
            }
            cell.state.status == DayStatus.ABOVE -> {
                "${normWord(language)} ${numberText(normKcal, language)}, " +
                    calendarAbove(-cell.state.remainingKcal, language)
            }
            cell.state.status == DayStatus.WITHIN -> {
                "${normWord(language)} ${numberText(normKcal, language)}, ${withinText(language)}"
            }
            else -> capitalizeText(withoutNormText(language))
        }
        is CalendarCell.Planned -> {
            if (isRussian(language)) "Плановая норма" else "Planned norm"
        }
        CalendarCell.Nothing -> if (normKcal != null) {
            "${normWord(language)} ${numberText(normKcal, language)}"
        } else {
            capitalizeText(withoutNormText(language))
        }
    }
    return CalendarCardView(
        day = date,
        title = prefix,
        value = value,
        subtitle = subtitle,
        canOpen = date <= today,
    )
}

/** Builds the nutrition calendar view of the data of [month]. */
fun calendarView(
    data: CalendarData,
    today: LocalDate,
    selectedDay: LocalDate?,
    language: String,
): FoodCalendarView {
    val month = data.month
    val currentMonth = YearMonth.of(today)
    val selected = when {
        selectedDay != null && YearMonth.of(selectedDay) == month -> selectedDay
        month == currentMonth -> today
        else -> null
    }
    val normLegend = mutableListOf<CalendarNorm>()
    val cells = data.calendar.days.mapIndexed { index, cell ->
        val date = LocalDate(month.year, month.month, index + 1)
        val norm = data.normByDay[date]
        if (norm != null && norm !in normLegend) normLegend += norm
        val tone = when (cell) {
            is CalendarCell.Logged -> when (cell.state.status) {
                DayStatus.BELOW -> CalendarTone.BELOW
                DayStatus.WITHIN -> CalendarTone.WITHIN
                DayStatus.ABOVE -> CalendarTone.ABOVE
                DayStatus.NONE -> CalendarTone.NEUTRAL
            }
            is CalendarCell.Planned -> CalendarTone.PLANNED
            CalendarCell.Nothing -> CalendarTone.EMPTY
        }
        val secondary = when (cell) {
            is CalendarCell.Logged -> {
                val arrow = when (cell.state.status) {
                    DayStatus.BELOW -> "↓"
                    DayStatus.ABOVE -> "↑"
                    else -> ""
                }
                arrow + numberText(cell.kcal, language)
            }
            is CalendarCell.Planned, CalendarCell.Nothing -> ""
        }
        CalendarCellView(
            date = date,
            dayNumber = index + 1,
            tone = tone,
            secondaryText = secondary,
            description = cellDescription(date, cell, norm, today, language),
            selected = date == selected,
            isToday = date == today,
            norm = norm,
        )
    }
    val card = selected?.let { date ->
        val index = date.day - 1
        val cell = data.calendar.days.getOrNull(index) ?: return@let null
        cardView(date, cell, data.normKcalByDay[date], today, language)
    }
    return FoodCalendarView(
        month = month,
        monthTitle = monthTitle(month, language),
        leadingEmpty = data.calendar.leadingEmpty,
        cells = cells,
        card = card,
        canPrevious = true,
        canNext = true,
        normLegend = normLegend,
    )
}
