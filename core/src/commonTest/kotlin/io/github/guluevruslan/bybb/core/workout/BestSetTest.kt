package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BestSetTest {
    private fun set(
        weightGrams: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        meters: Int? = null,
        warmUp: Boolean = false,
    ) = LoggedSet(SetValues(weightGrams, reps, seconds, meters), warmUp)

    @Test
    fun weightRepsChooseGreatestWeightThenMostReps() {
        val sets = listOf(
            set(weightGrams = 80_000, reps = 1, warmUp = true),
            set(weightGrams = 60_000, reps = 8),
            set(weightGrams = 62_500, reps = 5),
            set(weightGrams = 62_500, reps = 7),
            set(weightGrams = 60_000, reps = 12),
        )
        assertEquals(
            SetValues(weightGrams = 62_500, reps = 7),
            bestSet(SetKind.WEIGHT_REPS, sets),
        )
    }

    @Test
    fun repsChooseMostRepsAndTimeTheLongest() {
        val sets = listOf(
            set(reps = 8),
            set(reps = 12),
            set(reps = 10),
        )
        assertEquals(SetValues(reps = 12), bestSet(SetKind.REPS, sets))

        val timed = listOf(
            set(seconds = 80),
            set(seconds = 120),
            set(seconds = 95),
        )
        assertEquals(SetValues(seconds = 120), bestSet(SetKind.TIME, timed))
    }

    @Test
    fun warmUpsOnlyDistanceAndEmptyHaveNoBestSet() {
        assertNull(bestSet(SetKind.WEIGHT_REPS, emptyList()))
        assertNull(bestSet(SetKind.WEIGHT_REPS, listOf(set(weightGrams = 80_000, reps = 5, warmUp = true))))
        assertNull(bestSet(SetKind.REPS, listOf(set(reps = 10, warmUp = true))))
        assertNull(
            bestSet(
                SetKind.DISTANCE_TIME,
                listOf(set(seconds = 600, meters = 3000)),
            ),
        )
        assertNull(bestSet(SetKind.TIME, listOf(set(seconds = 60, warmUp = true))))
    }

    @Test
    fun setsWithoutTheKindValueAreIgnored() {
        assertNull(bestSet(SetKind.WEIGHT_REPS, listOf(set(reps = 10))))
        assertNull(bestSet(SetKind.REPS, listOf(set(weightGrams = 60_000))))
        assertEquals(
            SetValues(seconds = 90),
            bestSet(SetKind.TIME, listOf(set(seconds = null), set(seconds = 90))),
        )
    }

    @Test
    fun equalValuesAreInTheMiddleOfTheChart() {
        val points = chartPoints(listOf(50_000, 50_000, 50_000))
        assertEquals(3, points.size)
        assertEquals(0f, points[0].x)
        assertEquals(0.5f, points[1].x)
        assertEquals(1f, points[2].x)
        assertEquals(listOf(0.5f, 0.5f, 0.5f), points.map { it.y })
    }

    @Test
    fun chartSpansTheLeastToTheGreatestAtEqualDistances() {
        val points = chartPoints(listOf(50_000, 60_000, 55_000, 70_000))
        assertEquals(listOf(0f, 1f / 3f, 2f / 3f, 1f), points.map { it.x })
        assertEquals(listOf(0f, 0.5f, 0.25f, 1f), points.map { it.y })
    }

    @Test
    fun chartOfOnePointAndEmptyList() {
        assertEquals(listOf(ChartPoint(0.5f, 0.5f)), chartPoints(listOf(42)))
        assertEquals(emptyList(), chartPoints(emptyList()))
    }
}
