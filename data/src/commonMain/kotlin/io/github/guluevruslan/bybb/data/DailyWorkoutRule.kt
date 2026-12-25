package io.github.guluevruslan.bybb.data

import kotlinx.datetime.LocalDate

/** The most finished workouts that can be done on one day. */
const val MAX_WORKOUTS_PER_DAY = 5

/** What happens when the user asks to start a program. */
enum class StartWorkoutDecision {
    START,
    LIMIT_REACHED,
    REPEAT_PROGRAM,
}

/** Finished workouts of [today] that are not hidden as deleted. */
fun workoutsToday(
    history: List<HistoryWorkout>,
    today: LocalDate,
    deletedIds: Set<String> = emptySet(),
): List<HistoryWorkout> = history.filter { it.date == today && it.id !in deletedIds }

/**
 * Whether [programId] may start on [today]: the daily limit is checked first,
 * then a finished workout of the same program on the same day.
 */
fun startWorkoutDecision(
    history: List<HistoryWorkout>,
    today: LocalDate,
    programId: String,
    deletedIds: Set<String> = emptySet(),
): StartWorkoutDecision {
    val todayWorkouts = workoutsToday(history, today, deletedIds)
    return when {
        todayWorkouts.size >= MAX_WORKOUTS_PER_DAY -> StartWorkoutDecision.LIMIT_REACHED
        todayWorkouts.any { it.programId == programId } -> StartWorkoutDecision.REPEAT_PROGRAM
        else -> StartWorkoutDecision.START
    }
}

/** The latest finished workout of [programId] done on [today]. */
fun latestWorkoutToday(
    history: List<HistoryWorkout>,
    today: LocalDate,
    programId: String,
    deletedIds: Set<String> = emptySet(),
): HistoryWorkout? = workoutsToday(history, today, deletedIds)
    .filter { it.programId == programId }
    .maxWithOrNull(compareBy<HistoryWorkout> { it.startedAt }.thenBy { it.finishedAt })
