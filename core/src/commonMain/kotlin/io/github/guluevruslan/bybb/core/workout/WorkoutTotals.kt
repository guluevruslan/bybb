package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind

/** An exercise or activity of a workout with its kind and its logged sets. */
data class ExerciseResult(
    val exerciseId: String,
    val kind: SetKind,
    val activity: Boolean,
    val sets: List<LoggedSet>,
)

/** Totals of a finished workout. Warm-ups and activities never count as sets or volume. */
data class WorkoutTotals(
    val sets: Int,
    val volumeGrams: Long,
    val hasWeight: Boolean,
    val activities: Int,
)

/** A working set better than all earlier working sets of the exercise. */
data class Record(
    val exerciseId: String,
    val kind: SetKind,
    val value: Int,
    val previous: Int,
)

fun workoutTotals(results: List<ExerciseResult>): WorkoutTotals {
    var sets = 0
    var volumeGrams = 0L
    var hasWeight = false
    var activities = 0
    for (result in results) {
        if (result.activity) {
            if (result.sets.isNotEmpty()) activities += 1
            continue
        }
        for (set in result.sets) {
            if (set.warmUp) continue
            sets += 1
            if (result.kind == SetKind.WEIGHT_REPS) {
                hasWeight = true
                val weight = set.values.weightGrams ?: 0
                val reps = set.values.reps ?: 0
                volumeGrams += weight.toLong() * reps.toLong()
            }
        }
    }
    return WorkoutTotals(
        sets = sets,
        volumeGrams = volumeGrams,
        hasWeight = hasWeight,
        activities = activities,
    )
}

/**
 * Records of the workout in the order of its exercises. [best] holds the best
 * working value of each exercise before this workout; an exercise without an
 * entry is done for the first time and gets no record. Distance and activities
 * never get records.
 */
fun records(results: List<ExerciseResult>, best: Map<String, Int>): List<Record> {
    val records = mutableListOf<Record>()
    for (result in results) {
        if (result.activity) continue
        if (result.kind != SetKind.WEIGHT_REPS && result.kind != SetKind.REPS && result.kind != SetKind.TIME) {
            continue
        }
        val value = workingBest(result) ?: continue
        val previous = best[result.exerciseId] ?: continue
        if (value > previous) {
            records += Record(
                exerciseId = result.exerciseId,
                kind = result.kind,
                value = value,
                previous = previous,
            )
        }
    }
    return records
}

/** Best working value of an exercise: the weight in grams, the reps or the seconds. */
fun workingBest(result: ExerciseResult): Int? {
    if (result.activity) return null
    val values = result.sets
        .filter { !it.warmUp }
        .mapNotNull { set ->
            when (result.kind) {
                SetKind.WEIGHT_REPS -> set.values.weightGrams
                SetKind.REPS -> set.values.reps
                SetKind.TIME -> set.values.seconds
                SetKind.DISTANCE_TIME -> null
            }
        }
    return values.maxOrNull()
}
