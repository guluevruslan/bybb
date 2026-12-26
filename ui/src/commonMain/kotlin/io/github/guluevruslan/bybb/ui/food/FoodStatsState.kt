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

/** The saved values of the totals and calendar state, nested at the end of the food state. */
data class FoodExtras(
    val stats: StatsUi? = null,
    val diaryBackToTotals: Boolean = false,
    val diaryFromCalendar: Boolean = false,
    val calendar: FoodCalendarUi = FoodCalendarUi(),
)

internal fun encodeFoodExtras(extras: FoodExtras): ArrayList<Any?> = arrayListOf(
    extras.stats != null,
    extras.stats?.kind?.name ?: "",
    extras.stats?.anchor?.toString() ?: "",
    extras.stats?.selectedDay?.toString() ?: "",
    extras.stats?.fromCalendar ?: false,
    extras.diaryBackToTotals,
    extras.diaryFromCalendar,
    extras.calendar.month?.let { "${it.year}-${it.month}" } ?: "",
    extras.calendar.selectedDay?.toString() ?: "",
)

internal fun decodeFoodExtras(value: Any?): FoodExtras {
    val raw = value as? List<*> ?: return FoodExtras()
    val hasStats = raw.getOrNull(0) as? Boolean ?: false
    val kind = (raw.getOrNull(1) as? String)
        ?.let { name -> PeriodKind.entries.firstOrNull { it.name == name } }
    val anchor = parseDay(raw.getOrNull(2))
    val stats = if (hasStats && kind != null && anchor != null) {
        StatsUi(
            kind = kind,
            anchor = anchor,
            selectedDay = parseDay(raw.getOrNull(3)),
            fromCalendar = raw.getOrNull(4) as? Boolean ?: false,
        )
    } else {
        null
    }
    return FoodExtras(
        stats = stats,
        diaryBackToTotals = raw.getOrNull(5) as? Boolean ?: false,
        diaryFromCalendar = raw.getOrNull(6) as? Boolean ?: false,
        calendar = FoodCalendarUi(
            month = parseYearMonth(raw.getOrNull(7) as? String),
            selectedDay = parseDay(raw.getOrNull(8)),
        ),
    )
}

private fun parseDay(value: Any?): LocalDate? {
    val text = value as? String ?: return null
    if (text.isEmpty()) return null
    return runCatching { LocalDate.parse(text) }.getOrNull()
}

private fun parseYearMonth(value: String?): YearMonth? {
    if (value.isNullOrEmpty()) return null
    val parts = value.split("-", limit = 2)
    if (parts.size != 2) return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull() ?: return null
    if (month !in 1..12) return null
    return YearMonth(year, month)
}
