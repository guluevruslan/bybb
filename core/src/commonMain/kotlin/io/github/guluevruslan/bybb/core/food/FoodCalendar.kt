package io.github.guluevruslan.bybb.core.food

import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import kotlinx.datetime.LocalDate

/** What the nutrition calendar shows for one day. */
sealed interface CalendarCell {
    /** A day up to today with logged food: its calories and state against the norm. */
    data class Logged(val kcal: Int, val state: DayState) : CalendarCell

    /** A future day with its planned norm in kilocalories. */
    data class Planned(val normKcal: Int) : CalendarCell

    /** A day with no records (up to today) or no planned norm (in the future). */
    data object Nothing : CalendarCell
}

/** A month of the nutrition calendar: [leadingEmpty] cells before the first day, then one cell per day. */
data class MonthCalendar(
    val month: YearMonth,
    val leadingEmpty: Int,
    val days: List<CalendarCell>,
)

/**
 * The nutrition calendar of [month].
 *
 * [days] are the days with food or a norm snapshot. A day up to [today] with records is
 * [CalendarCell.Logged]; a day after [today] takes the planned norm from [plannedNormKcal]
 * and is [CalendarCell.Planned] or [CalendarCell.Nothing]; everything else is
 * [CalendarCell.Nothing].
 */
fun foodCalendar(
    month: YearMonth,
    today: LocalDate,
    days: List<DayFood>,
    plannedNormKcal: (LocalDate) -> Int?,
): MonthCalendar {
    val grid = monthGrid(month)
    val byDay = days.associateBy { it.day }
    val cells = mutableListOf<CalendarCell>()
    for (dayNumber in 1..grid.days) {
        val date = LocalDate(month.year, month.month, dayNumber)
        cells.add(
            if (date > today) {
                val normKcal = plannedNormKcal(date)
                if (normKcal == null) CalendarCell.Nothing else CalendarCell.Planned(normKcal)
            } else {
                val entry = byDay[date]
                if (entry == null || !entry.hasRecords) {
                    CalendarCell.Nothing
                } else {
                    val norm = entry.norm
                    val target = norm?.let {
                        DayTarget(normId = null, name = it.name, color = it.color, macros = it.macros)
                    }
                    CalendarCell.Logged(
                        kcal = entry.eaten.kcalRounded(),
                        state = dayState(target, entry.eaten),
                    )
                }
            },
        )
    }
    return MonthCalendar(month = month, leadingEmpty = grid.leadingEmpty, days = cells)
}
