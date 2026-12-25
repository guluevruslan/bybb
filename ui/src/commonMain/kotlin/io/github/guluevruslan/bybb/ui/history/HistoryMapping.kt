package io.github.guluevruslan.bybb.ui.history

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.months_nominative
import io.github.guluevruslan.bybb.ui.generated.resources.workouts_count
import io.github.guluevruslan.bybb.ui.home.formatDate
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringArrayResource

data class HistoryDay(
    val day: Int,
    val workoutId: String?,
    val color: ProgramColor?,
    val description: String,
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
    val showExport: Boolean,
)

@Composable
fun historyState(
    history: List<HistoryWorkout>?,
    month: YearMonth,
    today: LocalDate,
): HistoryState {
    val loaded = history != null
    val workouts = history.orEmpty()
    val monthWorkouts = workouts.filter { YearMonth.of(it.date) == month }
    val grid = monthGrid(month)
    val latestByDay = monthWorkouts.groupBy { it.date.day }.mapValues { (_, dayWorkouts) ->
        dayWorkouts.first()
    }
    val days = (1..grid.days).map { day ->
        val workout = latestByDay[day]
        if (workout == null) {
            HistoryDay(day = day, workoutId = null, color = null, description = day.toString())
        } else {
            val date = LocalDate(month.year, month.month, day)
            HistoryDay(
                day = day,
                workoutId = workout.id,
                color = workout.color,
                description = "${formatDate(date, today)}, ${workout.name}",
            )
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
    val nextLimit = if (latestMonth > currentMonth) latestMonth else currentMonth
    val previousLimit = if (earliestMonth < currentMonth) earliestMonth else currentMonth
    return HistoryState(
        month = month,
        title = monthName + yearText + countText,
        canPrevious = month > previousLimit,
        canNext = month < nextLimit,
        leadingEmpty = grid.leadingEmpty,
        days = days,
        rows = rows,
        showEmptyAll = loaded && workouts.isEmpty(),
        showEmptyMonth = loaded && workouts.isNotEmpty() && monthWorkouts.isEmpty(),
        showExport = workouts.isNotEmpty(),
    )
}
