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

/** One planned intake row under the intakes calendar. */
data class IntakeCalendarRowView(
    val itemId: String,
    val time: String,
    val name: String,
    val subtitle: String,
    val mark: IntakeMark,
    val stateText: String?,
)

/** The list of intakes of the shown calendar day. */
data class IntakeCalendarDayView(
    val day: LocalDate,
    val title: String,
    val summary: String?,
    val canOpen: Boolean,
    val emptyText: String?,
    val rows: List<IntakeCalendarRowView>,
)

/** Everything the intakes calendar month shows. */
data class IntakeCalendarView(
    val month: YearMonth,
    val title: String,
    val leadingEmpty: Int,
    val cells: List<IntakeMonthCellView>,
    val day: IntakeCalendarDayView?,
    val canPrevious: Boolean,
    val canNext: Boolean,
)

private fun calendarDayTitle(date: LocalDate, today: LocalDate, language: String): String {
    val longDate = formatLongDate(date, language)
    if (date != today) return longDate
    return if (language == "ru") "Сегодня, $longDate" else "Today, $longDate"
}

private fun calendarDaySummary(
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

private fun calendarDayView(
    date: LocalDate,
    lines: List<IntakeLine>,
    today: LocalDate,
    language: String,
): IntakeCalendarDayView {
    val future = date > today
    val title = calendarDayTitle(date, today, language)
    val rows = lines.map { line ->
        IntakeCalendarRowView(
            itemId = line.item.id,
            time = formatIntakeTime(line.time),
            name = line.item.name,
            subtitle = intakeLineDetails(line, language),
            mark = line.mark,
            stateText = intakeMarkText(line.mark, line.takenAt, date, language),
        )
    }
    if (lines.isEmpty()) {
        return IntakeCalendarDayView(
            day = date,
            title = title,
            summary = null,
            canOpen = !future,
            emptyText = intakeEmptyDayText(date, today, language),
            rows = emptyList(),
        )
    }
    val summary = if (future) {
        intakePlannedText(lines.size, language)
    } else {
        val taken = lines.count { it.mark == IntakeMark.TAKEN }
        val skipped = lines.count { it.mark == IntakeMark.SKIPPED }
        calendarDaySummary(taken, lines.size, skipped, language)
    }
    return IntakeCalendarDayView(
        day = date,
        title = title,
        summary = summary,
        canOpen = !future,
        emptyText = null,
        rows = rows,
    )
}

/**
 * Builds the intakes calendar of [month] over all [items] from the [records] of that
 * month. A day is coloured when its planned lines were all taken or not; a future day
 * without intakes stays neutral and cannot be opened. The list under the legend shows
 * the selected day, or today while no day is selected and the month of today is shown.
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
            enabled = items.isNotEmpty() && (total > 0 || date <= today),
            selected = date == selected,
        )
    }
    val shownDay = when {
        items.isEmpty() -> null
        selected != null -> selected
        selectedDay != null -> null
        month == YearMonth.of(today) -> today
        else -> null
    }
    val day = shownDay?.let { date ->
        val cell = cells.getOrNull(date.day - 1)
        if (cell == null || !cell.enabled) {
            null
        } else {
            calendarDayView(date, linesByDate[date].orEmpty(), today, language)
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
        day = day,
        canPrevious = canPrevious,
        canNext = canNext,
    )
}
