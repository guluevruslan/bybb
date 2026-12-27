package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues

/** Kind of an exercise whose id the library does not know, derived from its stored sets. */
fun unknownExerciseKind(sets: List<SetValues>): SetKind = when {
    sets.any { it.weightGrams != null } -> SetKind.WEIGHT_REPS
    sets.any { it.meters != null } -> SetKind.DISTANCE_TIME
    sets.any { it.seconds != null } -> SetKind.TIME
    sets.isNotEmpty() -> SetKind.REPS
    else -> SetKind.WEIGHT_REPS
}
