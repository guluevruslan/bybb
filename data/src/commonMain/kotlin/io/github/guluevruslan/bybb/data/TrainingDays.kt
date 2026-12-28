package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.schedule.plannedDays
import kotlinx.datetime.LocalDate
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * The pure training-day rule shared by the app's repositories and the food diary.
 *
 * A training day has a planned workout in the calendar, a finished workout or the
 * start day of the running workout. A day removed from the plan by hand is not a
 * training day.
 */
fun trainingDaysRule(
    today: LocalDate,
    programs: List<Program>,
    history: List<HistoryWorkout>,
    running: Workout? = null,
): (LocalDate) -> Boolean {
    val doneDays = history.map { it.date }.toSet()
    val runningDay = running?.let { workout ->
        workout.startedAt.toLocalDateTime(workout.offset.asTimeZone()).date
    }
    return { day ->
        day in doneDays || day == runningDay || programs.any { program ->
            val schedule = program.schedule ?: return@any false
            program.lastWorkout != day &&
                plannedDays(
                    schedule = schedule,
                    from = day,
                    to = day,
                    today = today,
                    lastWorkout = program.lastWorkout,
                    skipped = program.skippedDays,
                ).contains(day)
        }
    }
}
