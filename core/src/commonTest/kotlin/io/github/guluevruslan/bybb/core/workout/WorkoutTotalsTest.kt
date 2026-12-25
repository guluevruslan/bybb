package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WorkoutTotalsTest {
    private fun set(
        weightGrams: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        meters: Int? = null,
        warmUp: Boolean = false,
    ) = LoggedSet(SetValues(weightGrams, reps, seconds, meters), warmUp)

    private fun exercise(
        id: String,
        kind: SetKind = SetKind.WEIGHT_REPS,
        sets: List<LoggedSet>,
    ) = ExerciseResult(id, kind, activity = false, sets = sets)

    private fun activity(id: String, sets: List<LoggedSet>) =
        ExerciseResult(id, SetKind.TIME, activity = true, sets = sets)

    @Test
    fun totalsSumWorkingWeightSetsAndIgnoreWarmUps() {
        val totals = workoutTotals(
            listOf(
                exercise(
                    "row",
                    sets = listOf(
                        set(weightGrams = 40_000, reps = 10, warmUp = true),
                        set(weightGrams = 60_000, reps = 8),
                        set(weightGrams = 62_500, reps = 5),
                    ),
                ),
                exercise("pullup", kind = SetKind.REPS, sets = listOf(set(reps = 12), set(reps = 10))),
                exercise("plank", kind = SetKind.TIME, sets = listOf(set(seconds = 80))),
            ),
        )
        assertEquals(5, totals.sets)
        assertEquals(60_000L * 8 + 62_500L * 5, totals.volumeGrams)
        assertTrue(totals.hasWeight)
        assertEquals(0, totals.activities)
    }

    @Test
    fun volumeIsLongAndSurvivesManyHeavySets() {
        val heavy = (1..30).map { set(weightGrams = 1_000_000, reps = 1000) }
        val totals = workoutTotals(listOf(exercise("row", sets = heavy)))
        assertEquals(30, totals.sets)
        assertEquals(30_000_000_000L, totals.volumeGrams)
    }

    @Test
    fun noWeightSetsReportNoWeight() {
        val totals = workoutTotals(
            listOf(
                exercise("pullup", kind = SetKind.REPS, sets = listOf(set(reps = 10))),
                exercise("row", sets = listOf(set(weightGrams = 0, reps = 5, warmUp = true))),
            ),
        )
        assertEquals(1, totals.sets)
        assertEquals(0L, totals.volumeGrams)
        assertFalse(totals.hasWeight)
    }

    @Test
    fun zeroWeightWorkingSetStillCountsAsWeight() {
        val totals = workoutTotals(
            listOf(exercise("row", sets = listOf(set(weightGrams = 0, reps = 8)))),
        )
        assertEquals(1, totals.sets)
        assertEquals(0L, totals.volumeGrams)
        assertTrue(totals.hasWeight)
    }

    @Test
    fun activitiesWithResultCountOnlyAsActivities() {
        val totals = workoutTotals(
            listOf(
                activity("yoga", listOf(set(seconds = 1800))),
                activity("run", listOf(set(seconds = 600))),
                activity("walk", emptyList()),
            ),
        )
        assertEquals(0, totals.sets)
        assertEquals(0L, totals.volumeGrams)
        assertFalse(totals.hasWeight)
        assertEquals(2, totals.activities)
    }

    @Test
    fun emptyWorkoutHasZeroTotals() {
        val totals = workoutTotals(emptyList())
        assertEquals(0, totals.sets)
        assertEquals(0L, totals.volumeGrams)
        assertFalse(totals.hasWeight)
        assertEquals(0, totals.activities)
    }

    @Test
    fun recordsUseTheKindValueAndRequireAnEarlierBest() {
        val results = listOf(
            exercise(
                "row",
                sets = listOf(
                    set(weightGrams = 80_000, reps = 8, warmUp = true),
                    set(weightGrams = 62_500, reps = 5),
                    set(weightGrams = 60_000, reps = 8),
                ),
            ),
            exercise("pullup", kind = SetKind.REPS, sets = listOf(set(reps = 12))),
            exercise("plank", kind = SetKind.TIME, sets = listOf(set(seconds = 80))),
            exercise("run", kind = SetKind.DISTANCE_TIME, sets = listOf(set(seconds = 300, meters = 1000))),
            activity("yoga", listOf(set(seconds = 1800))),
            exercise("squat", sets = listOf(set(weightGrams = 100_000, reps = 5))),
        )
        val records = records(
            results,
            best = mapOf(
                "row" to 60_000,
                "pullup" to 10,
                "plank" to 75,
                "run" to 200,
                "yoga" to 600,
                "squat" to 100_000,
            ),
        )
        assertEquals(
            listOf(
                Record("row", SetKind.WEIGHT_REPS, 62_500, 60_000),
                Record("pullup", SetKind.REPS, 12, 10),
                Record("plank", SetKind.TIME, 80, 75),
            ),
            records,
        )
    }

    @Test
    fun exerciseDoneFirstTimeHasNoRecord() {
        val results = listOf(
            exercise("row", sets = listOf(set(weightGrams = 60_000, reps = 8))),
            exercise("pullup", kind = SetKind.REPS, sets = listOf(set(reps = 10))),
        )
        assertEquals(emptyList(), records(results, emptyMap()))
    }

    @Test
    fun equalAndLowerValuesAreNotRecords() {
        val results = listOf(
            exercise("row", sets = listOf(set(weightGrams = 60_000, reps = 8))),
            exercise("pullup", kind = SetKind.REPS, sets = listOf(set(reps = 9))),
        )
        assertEquals(
            emptyList(),
            records(results, mapOf("row" to 60_000, "pullup" to 10)),
        )
    }

    @Test
    fun warmUpsNeverMakeARecordOrRaiseTheValue() {
        val results = listOf(
            exercise(
                "row",
                sets = listOf(
                    set(weightGrams = 100_000, reps = 5, warmUp = true),
                    set(weightGrams = 60_000, reps = 8),
                ),
            ),
            exercise("plank", kind = SetKind.TIME, sets = listOf(set(seconds = 100, warmUp = true))),
        )
        assertEquals(emptyList(), records(results, mapOf("row" to 60_000, "plank" to 10)))
    }

    @Test
    fun recordsKeepTheOrderOfExercises() {
        val results = listOf(
            exercise("plank", kind = SetKind.TIME, sets = listOf(set(seconds = 90))),
            exercise("row", sets = listOf(set(weightGrams = 70_000, reps = 5))),
        )
        val records = records(results, mapOf("row" to 60_000, "plank" to 80))
        assertEquals(listOf("plank", "row"), records.map { it.exerciseId })
    }
}
