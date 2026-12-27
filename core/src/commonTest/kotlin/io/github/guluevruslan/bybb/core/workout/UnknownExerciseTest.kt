package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import kotlin.test.Test
import kotlin.test.assertEquals

class UnknownExerciseTest {
    @Test
    fun kindFollowsStoredSets() {
        assertEquals(
            SetKind.WEIGHT_REPS,
            unknownExerciseKind(listOf(SetValues(weightGrams = 60_000, reps = 8))),
        )
        assertEquals(
            SetKind.DISTANCE_TIME,
            unknownExerciseKind(listOf(SetValues(meters = 500, seconds = 130))),
        )
        assertEquals(
            SetKind.TIME,
            unknownExerciseKind(listOf(SetValues(seconds = 45))),
        )
        assertEquals(
            SetKind.REPS,
            unknownExerciseKind(listOf(SetValues(reps = 12))),
        )
    }

    @Test
    fun kindWithoutSetsIsWeightAndReps() {
        assertEquals(SetKind.WEIGHT_REPS, unknownExerciseKind(emptyList()))
    }

    @Test
    fun weightWinsOverOtherFields() {
        assertEquals(
            SetKind.WEIGHT_REPS,
            unknownExerciseKind(
                listOf(SetValues(seconds = 45), SetValues(weightGrams = 20_000, reps = 10)),
            ),
        )
    }
}
