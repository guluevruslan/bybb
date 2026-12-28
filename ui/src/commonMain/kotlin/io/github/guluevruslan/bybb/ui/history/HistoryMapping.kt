package io.github.guluevruslan.bybb.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.MonthGrid
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.core.schedule.plannedDays
import io.github.guluevruslan.bybb.core.schedule.timeOn
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.calendar_day_empty
import io.github.guluevruslan.bybb.ui.generated.resources.calendar_day_empty_past
import io.github.guluevruslan.bybb.ui.generated.resources.calendar_day_planned
import io.github.guluevruslan.bybb.ui.generated.resources.calendar_day_removed
import io.github.guluevruslan.bybb.ui.generated.resources.history_day_finished
import io.github.guluevruslan.bybb.ui.generated.resources.history_day_planned_part
import io.github.guluevruslan.bybb.ui.generated.resources.history_day_removed_part
import io.github.guluevruslan.bybb.ui.generated.resources.history_planned_day
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.months_nominative
import io.github.guluevruslan.bybb.ui.generated.resources.planned_time
import io.github.guluevruslan.bybb.ui.generated.resources.time_hm
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_short
import io.github.guluevruslan.bybb.ui.generated.resources.workouts_count
import io.github.guluevruslan.bybb.ui.home.formatDate
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

private const val MaxSegments = 5

data class HistorySegment(
    val color: ProgramColor,
    val planned: Boolean,
    val workoutId: String? = null,
)

data class HistoryDay(
    val day: Int,
    val date: LocalDate,
    val segments: List<HistorySegment>,
    val description: String,
    val selected: Boolean = false,
    val hasRemoved: Boolean = false,
    val isToday: Boolean = false,
)

data class HistoryRow(
    val id: String,
    val name: String,
    val subtitle: String,
    val color: ProgramColor,
)

data class HistoryCardRow(
    val workoutId: String?,
    val name: String,
    val subtitle: String,
    val color: ProgramColor,
    val programId: String? = null,
    val removed: Boolean = false,
)

data class HistoryDayCard(
    val date: LocalDate,
    val title: String,
    val rows: List<HistoryCardRow>,
    val emptyText: String?,
)

data class HistoryState(
    val month: YearMonth,
    val today: LocalDate,
    val title: String,
    val countText: String?,
    val canPrevious: Boolean,
    val canNext: Boolean,
    val leadingEmpty: Int,
    val days: List<HistoryDay>,
    val rows: List<HistoryRow>,
    val selectedDay: LocalDate?,
    val card: HistoryDayCard?,
    val showEmptyAll: Boolean,
    val showEmptyMonth: Boolean,
    val showPlannedHint: Boolean,
    val showExport: Boolean,
)

private data class PlannedDay(
    val order: Int,
    val programId: String,
    val name: String,
    val color: ProgramColor,
    val time: LocalTime?,
    val removed: Boolean = false,
)

private data class HistoryDayCalc(
    val day: Int,
    val date: LocalDate,
    val segments: List<HistorySegment>,
    val finished: List<HistoryWorkout>,
    val planned: List<PlannedDay>,
    val removed: List<PlannedDay>,
    val selected: Boolean,
    val isToday: Boolean,
)

private data class HistoryMonthCalc(
    val grid: MonthGrid,
    val monthWorkouts: List<HistoryWorkout>,
    val finishedByDay: Map<Int, List<HistoryWorkout>>,
    val plannedByDay: Map<Int, List<PlannedDay>>,
    val removedByDay: Map<Int, List<PlannedDay>>,
    val selected: LocalDate?,
    val days: List<HistoryDayCalc>,
    val rows: List<HistoryWorkout>,
    val canPrevious: Boolean,
    val canNext: Boolean,
    val showEmptyAll: Boolean,
    val showEmptyMonth: Boolean,
    val showPlannedHint: Boolean,
    val showExport: Boolean,
)

private fun historyMonthCalc(
    history: List<HistoryWorkout>?,
    month: YearMonth,
    today: LocalDate,
    programs: List<Program>,
    selectedDay: LocalDate?,
): HistoryMonthCalc {
    val loaded = history != null
    val workouts = history.orEmpty()
    val monthWorkouts = workouts.filter { YearMonth.of(it.date) == month }
    val grid = monthGrid(month)
    val finishedByDay = monthWorkouts.groupBy { it.date.day }.mapValues { (_, dayWorkouts) ->
        dayWorkouts.sortedBy { it.startedAt }
    }
    val firstDate = LocalDate(month.year, month.month, 1)
    val lastDate = LocalDate(month.year, month.month, grid.days)
    val plannedByDay = mutableMapOf<Int, MutableList<PlannedDay>>()
    val removedByDay = mutableMapOf<Int, MutableList<PlannedDay>>()
    programs.forEachIndexed { index, program ->
        val schedule = program.schedule ?: return@forEachIndexed
        val skipped = program.skippedDays
        plannedDays(schedule, firstDate, lastDate, today, program.lastWorkout, skipped).forEach { date ->
            if (program.lastWorkout == date) return@forEach
            plannedByDay.getOrPut(date.day) { mutableListOf() } += PlannedDay(
                order = index,
                programId = program.id,
                name = program.name,
                color = program.color,
                time = schedule.timeOn(date),
            )
        }
        skipped.filter { date ->
            date >= today &&
                date >= firstDate &&
                date <= lastDate &&
                date in plannedDays(
                    schedule,
                    firstDate,
                    lastDate,
                    today,
                    program.lastWorkout,
                    skipped - date,
                )
        }.forEach { date ->
            removedByDay.getOrPut(date.day) { mutableListOf() } += PlannedDay(
                order = index,
                programId = program.id,
                name = program.name,
                color = program.color,
                time = schedule.timeOn(date),
                removed = true,
            )
        }
    }
    val plannedDaysByDay = plannedByDay.mapValues { (_, entries) -> entries.sortedWith(plannedOrder) }
    val removedDaysByDay = removedByDay.mapValues { (_, entries) -> entries.sortedWith(plannedOrder) }
    val currentMonth = YearMonth.of(today)
    val selected = when {
        selectedDay != null -> selectedDay.takeIf { YearMonth.of(it) == month }
        month == currentMonth -> today
        else -> null
    }
    val days = (1..grid.days).map { day ->
        val date = LocalDate(month.year, month.month, day)
        val finished = finishedByDay[day].orEmpty()
        val planned = plannedDaysByDay[day].orEmpty()
        val removed = removedDaysByDay[day].orEmpty()
        val shownFinished = if (finished.size > MaxSegments) {
            finished.takeLast(MaxSegments)
        } else {
            finished
        }
        val finishedSegments = shownFinished.map { workout ->
            HistorySegment(color = workout.color, planned = false, workoutId = workout.id)
        }
        val plannedSegments = planned
            .take((MaxSegments - finishedSegments.size).coerceAtLeast(0))
            .map { entry -> HistorySegment(color = entry.color, planned = true, workoutId = null) }
        HistoryDayCalc(
            day = day,
            date = date,
            segments = finishedSegments + plannedSegments,
            finished = finished,
            planned = planned,
            removed = removed,
            selected = date == selected,
            isToday = date == today,
        )
    }
    val rows = monthWorkouts.sortedByDescending { it.startedAt }
    val latestMonth = workouts.firstOrNull()?.let { YearMonth.of(it.date) } ?: currentMonth
    val earliestMonth = workouts.lastOrNull()?.let { YearMonth.of(it.date) } ?: currentMonth
    val aheadLimit = if (programs.any { it.schedule != null }) {
        plusMonths(currentMonth, 12)
    } else {
        currentMonth
    }
    val nextLimit = maxOf(latestMonth, aheadLimit)
    val previousLimit = if (earliestMonth < currentMonth) earliestMonth else currentMonth
    val future = month > currentMonth
    return HistoryMonthCalc(
        grid = grid,
        monthWorkouts = monthWorkouts,
        finishedByDay = finishedByDay,
        plannedByDay = plannedDaysByDay,
        removedByDay = removedDaysByDay,
        selected = selected,
        days = days,
        rows = rows,
        canPrevious = month > previousLimit,
        canNext = month < nextLimit,
        showEmptyAll = loaded && workouts.isEmpty() && !future,
        showEmptyMonth = loaded && workouts.isNotEmpty() && monthWorkouts.isEmpty() && !future,
        showPlannedHint = days.any { day -> day.segments.any { it.planned } },
        showExport = workouts.isNotEmpty(),
    )
}

@Composable
fun historyState(
    history: List<HistoryWorkout>?,
    month: YearMonth,
    today: LocalDate,
    programs: List<Program> = emptyList(),
    selectedDay: LocalDate? = null,
): HistoryState {
    val calc = remember(history, month, today, programs, selectedDay) {
        historyMonthCalc(history, month, today, programs, selectedDay)
    }
    val days = calc.days.map { day ->
        val dateText = formatDate(day.date, today)
        val finished = day.finished
        val planned = day.planned
        val removed = day.removed
        val segments = day.segments
        val description = when {
            segments.isEmpty() && removed.isEmpty() -> day.day.toString()
            else -> {
                val base = when {
                    segments.isEmpty() -> dateText
                    finished.isEmpty() -> stringResource(
                        Res.string.history_planned_day,
                        dateText,
                        planned.joinToString(", ") { it.name },
                    )
                    planned.isEmpty() && finished.size == 1 -> "$dateText, ${finished.first().name}"
                    else -> {
                        val finishedText = stringResource(
                            Res.string.history_day_finished,
                            dateText,
                            finished.joinToString(", ") { it.name },
                        )
                        if (planned.isEmpty()) {
                            finishedText
                        } else {
                            stringResource(
                                Res.string.history_day_planned_part,
                                finishedText,
                                planned.joinToString(", ") { it.name },
                            )
                        }
                    }
                }
                if (removed.isEmpty()) {
                    base
                } else {
                    stringResource(
                        Res.string.history_day_removed_part,
                        base,
                        removed.joinToString(", ") { it.name },
                    )
                }
            }
        }
        HistoryDay(
            day = day.day,
            date = day.date,
            segments = segments,
            description = description,
            selected = day.selected,
            hasRemoved = removed.isNotEmpty(),
            isToday = day.isToday,
        )
    }
    val rows = calc.rows.map { workout ->
        HistoryRow(
            id = workout.id,
            name = workout.name,
            subtitle = "${formatDate(workout.date, today)}, " +
                pluralStringResource(Res.plurals.minutes_count, workout.minutes, workout.minutes),
            color = workout.color,
        )
    }
    val selected = calc.selected
    val card = if (selected != null) {
        val finished = calc.finishedByDay[selected.day].orEmpty()
        val planned = calc.plannedByDay[selected.day].orEmpty()
        val removed = calc.removedByDay[selected.day].orEmpty()
        val cardRows = finished.map { workout ->
            HistoryCardRow(
                workoutId = workout.id,
                name = workout.name,
                subtitle = pluralStringResource(
                    Res.plurals.minutes_count,
                    workout.minutes,
                    workout.minutes,
                ),
                color = workout.color,
            )
        } + (planned + removed).sortedWith(plannedOrder).map { entry ->
            HistoryCardRow(
                workoutId = null,
                name = entry.name,
                subtitle = if (entry.removed) {
                    stringResource(Res.string.calendar_day_removed)
                } else {
                    plannedSubtitle(entry.time)
                },
                color = entry.color,
                programId = entry.programId,
                removed = entry.removed,
            )
        }
        val weekdays = stringArrayResource(Res.array.weekdays_short)
        val weekday = weekdays[weekdayIndex(selected.dayOfWeek)]
        val emptyText = if (cardRows.isEmpty()) {
            stringResource(
                if (selected < today) Res.string.calendar_day_empty_past else Res.string.calendar_day_empty,
            )
        } else {
            null
        }
        HistoryDayCard(
            date = selected,
            title = "$weekday, ${formatDate(selected, today)}",
            rows = cardRows,
            emptyText = emptyText,
        )
    } else {
        null
    }
    val monthName = stringArrayResource(Res.array.months_nominative)[month.month - 1]
    val yearText = if (month.year != today.year) " ${month.year}" else ""
    val countText = if (calc.monthWorkouts.isNotEmpty()) {
        pluralStringResource(
            Res.plurals.workouts_count,
            calc.monthWorkouts.size,
            calc.monthWorkouts.size,
        )
    } else {
        null
    }
    return HistoryState(
        month = month,
        today = today,
        title = monthName + yearText,
        countText = countText,
        canPrevious = calc.canPrevious,
        canNext = calc.canNext,
        leadingEmpty = calc.grid.leadingEmpty,
        days = days,
        rows = rows,
        selectedDay = selected,
        card = card,
        showEmptyAll = calc.showEmptyAll,
        showEmptyMonth = calc.showEmptyMonth,
        showPlannedHint = calc.showPlannedHint,
        showExport = calc.showExport,
    )
}

@Composable
private fun plannedSubtitle(time: LocalTime?): String {
    val planned = stringResource(Res.string.calendar_day_planned)
    if (time == null) return planned
    val minutes = time.minute.toString().padStart(2, '0')
    val clock = stringResource(Res.string.time_hm, time.hour, minutes)
    return stringResource(Res.string.planned_time, planned, clock)
}

private fun weekdayIndex(day: DayOfWeek): Int = when (day) {
    DayOfWeek.MONDAY -> 0
    DayOfWeek.TUESDAY -> 1
    DayOfWeek.WEDNESDAY -> 2
    DayOfWeek.THURSDAY -> 3
    DayOfWeek.FRIDAY -> 4
    DayOfWeek.SATURDAY -> 5
    DayOfWeek.SUNDAY -> 6
}

private val plannedOrder: Comparator<PlannedDay> =
    compareBy<PlannedDay> { it.time == null }
        .thenBy { it.time ?: LocalTime(0, 0) }
        .thenBy { it.order }

private fun plusMonths(month: YearMonth, count: Int): YearMonth {
    val index = month.year * 12 + (month.month - 1) + count
    return YearMonth(index / 12, index % 12 + 1)
}
