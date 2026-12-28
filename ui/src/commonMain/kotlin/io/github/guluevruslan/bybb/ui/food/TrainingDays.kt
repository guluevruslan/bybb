package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.schedule.plannedDays
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.Program
import kotlinx.datetime.LocalDate

/** A program that makes [day] a training day: planned or removed from the plan. */
data class TrainingProgram(
    val programId: String,
    val name: String,
)

/** What makes [day] a training day: planned programs, removed ones and finished workouts. */
data class DayTrainingInfo(
    val planned: List<TrainingProgram> = emptyList(),
    val removed: List<TrainingProgram> = emptyList(),
    val done: List<String> = emptyList(),
)

/**
 * The training-day sources of [day]. A removed planned day is listed in [removed]
 * instead of [planned]; a finished workout of the day is listed in [done]. Days before
 * [today] can only be training days through [done].
 */
fun dayTrainingInfo(
    day: LocalDate,
    today: LocalDate,
    programs: List<Program>,
    history: List<HistoryWorkout>,
): DayTrainingInfo {
    val done = history
        .filter { it.date == day }
        .sortedBy { it.startedAt }
        .map { it.name }
    if (day < today) return DayTrainingInfo(done = done)
    val planned = mutableListOf<TrainingProgram>()
    val removed = mutableListOf<TrainingProgram>()
    for (program in programs) {
        val schedule = program.schedule ?: continue
        if (program.lastWorkout == day) continue
        val withoutSkip = plannedDays(
            schedule = schedule,
            from = day,
            to = day,
            today = today,
            lastWorkout = program.lastWorkout,
            skipped = program.skippedDays - day,
        )
        if (day !in withoutSkip) continue
        val entry = TrainingProgram(program.id, program.name)
        if (day in program.skippedDays) removed += entry else planned += entry
    }
    return DayTrainingInfo(planned = planned, removed = removed, done = done)
}
