package io.github.guluevruslan.bybb.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModelTest {
    @Test
    fun enumsHaveRequiredValues() {
        assertEquals(
            listOf("BACK", "CHEST", "LEGS", "SHOULDERS", "ARMS", "ABS", "CARDIO"),
            MuscleGroup.entries.map { it.name },
        )
        assertEquals(
            listOf("WEIGHT_REPS", "REPS", "TIME", "DISTANCE_TIME"),
            SetKind.entries.map { it.name },
        )
        assertEquals(
            listOf("BLUE", "RED", "YELLOW", "GREEN", "BLACK", "LIGHT"),
            PlateColor.entries.map { it.name },
        )
    }

    @Test
    fun weightRepsValidatesWeightAndReps() {
        assertTrue(SetValues(weightGrams = 61_250, reps = 10).isValid(SetKind.WEIGHT_REPS))
        assertTrue(SetValues(weightGrams = 0, reps = 1).isValid(SetKind.WEIGHT_REPS))
        assertTrue(SetValues(weightGrams = 1_000_000, reps = 1000).isValid(SetKind.WEIGHT_REPS))
        assertFalse(SetValues(weightGrams = 1_000_010, reps = 10).isValid(SetKind.WEIGHT_REPS))
        assertFalse(SetValues(weightGrams = -10, reps = 10).isValid(SetKind.WEIGHT_REPS))
        assertFalse(SetValues(weightGrams = 60_000, reps = 0).isValid(SetKind.WEIGHT_REPS))
        assertFalse(SetValues(weightGrams = 60_000, reps = 1001).isValid(SetKind.WEIGHT_REPS))
        assertFalse(SetValues(weightGrams = 60_000).isValid(SetKind.WEIGHT_REPS))
        assertFalse(SetValues(reps = 10).isValid(SetKind.WEIGHT_REPS))
    }

    @Test
    fun zeroRepsAreRejected() {
        assertFalse(SetValues(reps = 0).isValid(SetKind.REPS))
        assertFalse(SetValues(weightGrams = 60_000, reps = 0).isValid(SetKind.WEIGHT_REPS))
        assertFalse(SetValues(reps = -1).isValid(SetKind.REPS))
        assertFalse(SetValues().isValid(SetKind.REPS))
    }

    @Test
    fun repsKindValidatesRepsOnly() {
        assertTrue(SetValues(reps = 1).isValid(SetKind.REPS))
        assertTrue(SetValues(reps = 1000).isValid(SetKind.REPS))
        assertFalse(SetValues(reps = 1001).isValid(SetKind.REPS))
        assertFalse(SetValues(reps = 0).isValid(SetKind.REPS))
    }

    @Test
    fun timeAndDistanceTimeKindsValidateTheirFields() {
        assertTrue(SetValues(seconds = 75).isValid(SetKind.TIME))
        assertTrue(SetValues(seconds = 86_400).isValid(SetKind.TIME))
        assertFalse(SetValues(seconds = 0).isValid(SetKind.TIME))
        assertFalse(SetValues(seconds = 86_401).isValid(SetKind.TIME))
        assertFalse(SetValues(seconds = -1).isValid(SetKind.TIME))
        assertFalse(SetValues().isValid(SetKind.TIME))

        assertTrue(SetValues(seconds = 300, meters = 1000).isValid(SetKind.DISTANCE_TIME))
        assertTrue(SetValues(seconds = 1, meters = 1).isValid(SetKind.DISTANCE_TIME))
        assertTrue(SetValues(seconds = 86_400, meters = 1_000_000).isValid(SetKind.DISTANCE_TIME))
        assertFalse(SetValues(seconds = 0, meters = 1000).isValid(SetKind.DISTANCE_TIME))
        assertFalse(SetValues(seconds = 300, meters = 0).isValid(SetKind.DISTANCE_TIME))
        assertFalse(SetValues(seconds = 86_401, meters = 1000).isValid(SetKind.DISTANCE_TIME))
        assertFalse(SetValues(seconds = 300, meters = 1_000_001).isValid(SetKind.DISTANCE_TIME))
        assertFalse(SetValues(seconds = 300).isValid(SetKind.DISTANCE_TIME))
        assertFalse(SetValues(meters = 1000).isValid(SetKind.DISTANCE_TIME))
        assertFalse(SetValues(seconds = 300, meters = -1).isValid(SetKind.DISTANCE_TIME))
    }
}
