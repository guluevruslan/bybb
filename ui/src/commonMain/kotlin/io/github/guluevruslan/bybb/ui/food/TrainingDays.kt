package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.schedule.plannedDays
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.Program
import kotlinx.datetime.LocalDate

/**
 * The pure training-day rule shared by the app's repositories and the food diary.
 *
 * A training day has a planned workout in the calendar or a finished workout. A day
 * removed from the plan by hand is not a training day.
 */
fun trainingDaysRule(
    today: LocalDate,
    programs: List<Program>,
    history: List<HistoryWorkout>,
): (LocalDate) -> Boolean {
    val doneDays = history.map { it.date }.toSet()
    return { day ->
        day in doneDays || programs.any { program ->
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
