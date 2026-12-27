package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.core.intake.DayResult
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeLine
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.dayResult
import io.github.guluevruslan.bybb.core.intake.intakeDay
import kotlinx.datetime.LocalDate

/** The card of the selected day of the intakes calendar. */
data class IntakeCalendarCardView(
    val day: LocalDate,
    val title: String,
    val subtitle: String,
    val lines: List<String> = emptyList(),
    val canOpen: Boolean = true,
)

/** Everything the intakes calendar month shows. */
data class IntakeCalendarView(
    val month: YearMonth,
    val title: String,
    val leadingEmpty: Int,
    val cells: List<IntakeMonthCellView>,
    val card: IntakeCalendarCardView?,
    val canPrevious: Boolean,
    val canNext: Boolean,
)

private fun calendarCardTitle(date: LocalDate, today: LocalDate, language: String): String {
    val longDate = formatLongDate(date, language)
    if (date != today) return longDate
    return if (language == "ru") "Сегодня, $longDate" else "Today, $longDate"
}

private fun calendarCardSubtitle(
    taken: Int,
    total: Int,
    skipped: Int,
    language: String,
): String {
    val base = if (language == "ru") {
        "Принято $taken из $total"
    } else {
        "Taken $taken of $total"
    }
    if (skipped <= 0) return base
    val suffix = if (language == "ru") "пропущено $skipped" else "$skipped skipped"
    return "$base, $suffix"
}

private fun calendarCardView(
    date: LocalDate,
    lines: List<IntakeLine>,
    today: LocalDate,
    language: String,
): IntakeCalendarCardView {
    if (date > today) {
        return IntakeCalendarCardView(
            day = date,
            title = calendarCardTitle(date, today, language),
            subtitle = intakePlannedText(lines.size, language),
            lines = lines.map { line ->
                "${formatIntakeTime(line.time)} ${line.item.name}, " +
                    doseText(line.item.unit, line.amountMilli, language)
            },
            canOpen = false,
        )
    }
    val taken = lines.count { it.mark == IntakeMark.TAKEN }
    val skipped = lines.count { it.mark == IntakeMark.SKIPPED }
    return IntakeCalendarCardView(
        day = date,
        title = calendarCardTitle(date, today, language),
        subtitle = calendarCardSubtitle(taken, lines.size, skipped, language),
    )
}

/**
 * Builds the intakes calendar of [month] over all [items] from the [records] of that
 * month. A day is coloured when its planned lines were all taken or not; a future day
 * and a day without lines stay neutral and cannot be opened.
 */
fun intakeCalendarView(
    items: List<IntakeItem>,
    records: List<IntakeRecord>,
    month: YearMonth,
    today: LocalDate,
    selectedDay: LocalDate?,
    language: String,
): IntakeCalendarView {
    val grid = monthGrid(month)
    val selected = selectedDay?.takeIf { YearMonth.of(it) == month }
    val linesByDate = mutableMapOf<LocalDate, List<IntakeLine>>()
    val cells = (1..grid.days).map { dayNumber ->
        val date = LocalDate(month.year, month.month, dayNumber)
        val lines = intakeDay(items, records, date, today)
        linesByDate[date] = lines
        val result = dayResult(lines, date, today)
        val taken = lines.count { it.mark == IntakeMark.TAKEN }
        val total = lines.size
        val tone = if (date > today && total > 0) {
            IntakeMonthTone.PLANNED
        } else {
            when (result) {
                DayResult.ALL_TAKEN -> IntakeMonthTone.TAKEN
                DayResult.NOT_ALL -> IntakeMonthTone.MISSED
                DayResult.NOTHING, DayResult.OPEN -> IntakeMonthTone.NONE
            }
        }
        val label = if (tone == IntakeMonthTone.MISSED) {
            if (taken == 0) "×" else "$taken/$total"
        } else {
            ""
        }
        IntakeMonthCellView(
            date = date,
            dayNumber = dayNumber,
            tone = tone,
            label = label,
            description = cellDescription(date, taken, total, language, future = date > today),
            future = date > today,
            isToday = date == today && selected == null,
            enabled = total > 0,
            selected = date == selected,
        )
    }
    val card = selected?.let { date ->
        val cell = cells.getOrNull(date.day - 1)
        if (cell == null || !cell.enabled) {
            null
        } else {
            calendarCardView(date, linesByDate[date].orEmpty(), today, language)
        }
    }
    val earliest = items.minOfOrNull { it.plans.first().from }
    val canPrevious = items.isNotEmpty() && earliest != null && month > YearMonth.of(earliest)
    val canNext = items.isNotEmpty() && month < intakeFutureMonthLimit(today)
    return IntakeCalendarView(
        month = month,
        title = intakeMonthTitle(month.year, month.month, language),
        leadingEmpty = grid.leadingEmpty,
        cells = cells,
        card = card,
        canPrevious = canPrevious,
        canNext = canNext,
    )
}
