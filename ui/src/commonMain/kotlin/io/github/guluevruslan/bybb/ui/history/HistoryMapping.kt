package io.github.guluevruslan.bybb.ui.history

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.core.schedule.plannedDays
import io.github.guluevruslan.bybb.core.schedule.timeOn
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.history_planned_day
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.months_nominative
import io.github.guluevruslan.bybb.ui.generated.resources.workouts_count
import io.github.guluevruslan.bybb.ui.home.formatDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

data class HistoryDay(
    val day: Int,
    val workoutId: String?,
    val color: ProgramColor?,
    val description: String,
    val planned: Boolean = false,
)

data class HistoryRow(
    val id: String,
    val name: String,
    val subtitle: String,
    val color: ProgramColor,
)

data class HistoryState(
    val month: YearMonth,
    val title: String,
    val canPrevious: Boolean,
    val canNext: Boolean,
    val leadingEmpty: Int,
    val days: List<HistoryDay>,
    val rows: List<HistoryRow>,
    val showEmptyAll: Boolean,
    val showEmptyMonth: Boolean,
    val showPlannedHint: Boolean,
    val showExport: Boolean,
)

private data class PlannedDay(
    val order: Int,
    val name: String,
    val color: ProgramColor,
    val time: LocalTime?,
)

@Composable
fun historyState(
    history: List<HistoryWorkout>?,
    month: YearMonth,
    today: LocalDate,
    programs: List<Program> = emptyList(),
): HistoryState {
    val loaded = history != null
    val workouts = history.orEmpty()
    val monthWorkouts = workouts.filter { YearMonth.of(it.date) == month }
    val grid = monthGrid(month)
    val latestByDay = monthWorkouts.groupBy { it.date.day }.mapValues { (_, dayWorkouts) ->
        dayWorkouts.first()
    }
    val firstDate = LocalDate(month.year, month.month, 1)
    val lastDate = LocalDate(month.year, month.month, grid.days)
    val plannedByDay = mutableMapOf<Int, MutableList<PlannedDay>>()
    programs.forEachIndexed { index, program ->
        val schedule = program.schedule ?: return@forEachIndexed
        plannedDays(schedule, firstDate, lastDate, today, program.lastWorkout).forEach { date ->
            plannedByDay.getOrPut(date.day) { mutableListOf() } += PlannedDay(
                order = index,
                name = program.name,
                color = program.color,
                time = schedule.timeOn(date),
            )
        }
    }
    val days = (1..grid.days).map { day ->
        val workout = latestByDay[day]
        if (workout != null) {
            val date = LocalDate(month.year, month.month, day)
            HistoryDay(
                day = day,
                workoutId = workout.id,
                color = workout.color,
                description = "${formatDate(date, today)}, ${workout.name}",
            )
        } else {
            val entries = plannedByDay[day]?.sortedWith(plannedOrder).orEmpty()
            if (entries.isEmpty()) {
                HistoryDay(day = day, workoutId = null, color = null, description = day.toString())
            } else {
                val date = LocalDate(month.year, month.month, day)
                HistoryDay(
                    day = day,
                    workoutId = null,
                    color = entries.first().color,
                    description = stringResource(
                        Res.string.history_planned_day,
                        formatDate(date, today),
                        entries.joinToString(", ") { it.name },
                    ),
                    planned = true,
                )
            }
        }
    }
    val rows = monthWorkouts.map { workout ->
        HistoryRow(
            id = workout.id,
            name = workout.name,
            subtitle = "${formatDate(workout.date, today)}, " +
                pluralStringResource(Res.plurals.minutes_count, workout.minutes, workout.minutes),
            color = workout.color,
        )
    }
    val currentMonth = YearMonth.of(today)
    val monthName = stringArrayResource(Res.array.months_nominative)[month.month - 1]
    val yearText = if (month.year != today.year) " ${month.year}" else ""
    val countText = if (monthWorkouts.isNotEmpty()) {
        ", " + pluralStringResource(Res.plurals.workouts_count, monthWorkouts.size, monthWorkouts.size)
    } else {
        ""
    }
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
    return HistoryState(
        month = month,
        title = monthName + yearText + countText,
        canPrevious = month > previousLimit,
        canNext = month < nextLimit,
        leadingEmpty = grid.leadingEmpty,
        days = days,
        rows = rows,
        showEmptyAll = loaded && workouts.isEmpty() && !future,
        showEmptyMonth = loaded && workouts.isNotEmpty() && monthWorkouts.isEmpty() && !future,
        showPlannedHint = days.any { it.planned },
        showExport = workouts.isNotEmpty(),
    )
}

private val plannedOrder: Comparator<PlannedDay> =
    compareBy<PlannedDay> { it.time == null }
        .thenBy { it.time ?: LocalTime(0, 0) }
        .thenBy { it.order }

private fun plusMonths(month: YearMonth, count: Int): YearMonth {
    val index = month.year * 12 + (month.month - 1) + count
    return YearMonth(index / 12, index % 12 + 1)
}
