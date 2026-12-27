package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.history.YearMonth
import kotlinx.datetime.LocalDate

/** The open totals board: its period kind, a day inside the period and the selected day. */
data class StatsUi(
    val kind: PeriodKind,
    val anchor: LocalDate,
    val selectedDay: LocalDate? = null,
    val fromCalendar: Boolean = false,
)

/** The nutrition calendar month and the day selected in it. */
data class FoodCalendarUi(
    val month: YearMonth? = null,
    val selectedDay: LocalDate? = null,
)
