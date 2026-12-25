package io.github.guluevruslan.bybb.core.history

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** A calendar month: [month] is 1 for January and 12 for December. */
data class YearMonth(val year: Int, val month: Int) : Comparable<YearMonth> {
    init {
        require(month in 1..12) { "Month must be in 1..12, was $month" }
    }

    fun previous(): YearMonth =
        if (month == 1) YearMonth(year - 1, 12) else YearMonth(year, month - 1)

    fun next(): YearMonth =
        if (month == 12) YearMonth(year + 1, 1) else YearMonth(year, month + 1)

    override fun compareTo(other: YearMonth): Int =
        compareValuesBy(this, other, { it.year }, { it.month })

    companion object {
        fun of(date: LocalDate): YearMonth = YearMonth(date.year, date.month.ordinal + 1)
    }
}

/** [leadingEmpty] cells before day 1 when weeks start on Monday, and the number of days. */
data class MonthGrid(
    val leadingEmpty: Int,
    val days: Int,
)

fun monthGrid(month: YearMonth): MonthGrid {
    val first = LocalDate(month.year, month.month, 1)
    val leadingEmpty = when (first.dayOfWeek) {
        DayOfWeek.MONDAY -> 0
        DayOfWeek.TUESDAY -> 1
        DayOfWeek.WEDNESDAY -> 2
        DayOfWeek.THURSDAY -> 3
        DayOfWeek.FRIDAY -> 4
        DayOfWeek.SATURDAY -> 5
        DayOfWeek.SUNDAY -> 6
    }
    var date = first
    var days = 0
    while (date.year == first.year && date.month == first.month) {
        days += 1
        date += DatePeriod(days = 1)
    }
    return MonthGrid(leadingEmpty = leadingEmpty, days = days)
}
