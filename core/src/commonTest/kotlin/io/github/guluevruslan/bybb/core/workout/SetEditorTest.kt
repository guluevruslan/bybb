package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SetEditorTest {
    private val settings = ExerciseSettings(restSeconds = 90, weightStepGrams = 2500)
    private val kind = SetKind.WEIGHT_REPS

    private fun values(kg: Int, reps: Int) = SetValues(weightGrams = kg * 1000, reps = reps)

    @Test
    fun exerciseSettingsAcceptsValidValues() {
        assertEquals(0, ExerciseSettings(0, null).restSeconds)
        assertEquals(600, ExerciseSettings(600, 50_000).restSeconds)
        assertEquals(10, ExerciseSettings(10, 500).restSeconds)
        assertEquals(91, ExerciseSettings(91, 500).restSeconds)
        assertEquals(100, ExerciseSettings(15, 100).weightStepGrams)
        for (preset in listOf(500, 1000, 1250, 2500, 5000)) {
            assertEquals(preset, ExerciseSettings(60, preset).weightStepGrams)
        }
        assertNull(ExerciseSettings(60, null).weightStepGrams)
        assertEquals(listOf(500, 1000, 1250, 2500, 5000), ExerciseSettings.PRESET_STEPS_GRAMS)
    }

    @Test
    fun exerciseSettingsRejectsInvalidValues() {
        assertFailsWith<IllegalArgumentException> { ExerciseSettings(-1, 500) }
        assertFailsWith<IllegalArgumentException> { ExerciseSettings(601, 500) }
        assertFailsWith<IllegalArgumentException> { ExerciseSettings(60, 90) }
        assertFailsWith<IllegalArgumentException> { ExerciseSettings(60, 50_010) }
        assertFailsWith<IllegalArgumentException> { ExerciseSettings(60, 125) }
        assertFailsWith<IllegalArgumentException> { ExerciseSettings(60, 0) }
    }

    @Test
    fun initialValuesComeFromSameNumberLastTime() {
        val lastTime = listOf(LoggedSet(values(60, 8)), LoggedSet(values(65, 6)))
        val editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        assertEquals(values(60, 8), editor.preparedValues)
        assertEquals(1, editor.nextSetNumber)
        assertFalse(editor.preparedWarmUp)
    }

    @Test
    fun nextValuesComeFromLastTimeSameNumberBeforePreviousSetToday() {
        val lastTime = listOf(LoggedSet(values(60, 8)), LoggedSet(values(65, 6)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        editor = editor.logSet()
        assertEquals(values(65, 6), editor.preparedValues)
        assertEquals(2, editor.nextSetNumber)
        // No third set last time: fall back to the previous set today.
        editor = editor.withPreparedValues(values(70, 5)).logSet()
        assertEquals(values(70, 5), editor.preparedValues)
        assertEquals(3, editor.nextSetNumber)
    }

    @Test
    fun previousSetTodayIsUsedWhenLastTimeHasNoSuchNumber() {
        val lastTime = listOf(LoggedSet(values(60, 8)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        editor = editor.logSet()
        assertEquals(values(60, 8), editor.preparedValues)
        editor = editor.withPreparedValues(values(62, 7)).logSet()
        assertEquals(values(62, 7), editor.preparedValues)
        assertEquals(3, editor.nextSetNumber)
    }

    @Test
    fun emptyWorkoutStartsWithEmptyValues() {
        val editor = SetEditor.create(kind, settings)
        assertEquals(SetValues(), editor.preparedValues)
        assertEquals(ExerciseStatus.PENDING, editor.status)
    }

    @Test
    fun warmUpSetDoesNotChangeNextSetNumber() {
        val lastTime = listOf(LoggedSet(values(60, 8)), LoggedSet(values(65, 6)), LoggedSet(values(70, 5)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        assertEquals(values(60, 8), editor.preparedValues)

        // First working set.
        editor = editor.logSet()
        assertEquals(2, editor.nextSetNumber)
        assertEquals(values(65, 6), editor.preparedValues)

        // Warm-up set before the second working set.
        editor = editor.toggleWarmUp().logSet()
        assertEquals(2, editor.nextSetNumber)
        assertEquals(values(65, 6), editor.preparedValues)
        assertFalse(editor.preparedWarmUp)
        assertTrue(editor.sets.last().warmUp)

        // Second working set still gets number 2, and the third still gets 3.
        editor = editor.logSet()
        assertEquals(3, editor.nextSetNumber)
        assertEquals(values(70, 5), editor.preparedValues)
    }

    @Test
    fun warmUpSetIsNotCountedWhenLastTimeHasNoMatchingSet() {
        val lastTime = listOf(LoggedSet(values(60, 8)), LoggedSet(values(65, 6)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        editor = editor.withPreparedValues(values(40, 10)).toggleWarmUp().logSet()
        assertEquals(1, editor.nextSetNumber)
        assertEquals(values(60, 8), editor.preparedValues)
        assertFalse(editor.preparedWarmUp)
    }

    @Test
    fun correctionReplacesSetAndRestoresPreparedValues() {
        val lastTime = listOf(LoggedSet(values(60, 8)), LoggedSet(values(65, 6)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        editor = editor.withPreparedValues(values(61, 8)).logSet()
        assertEquals(values(65, 6), editor.preparedValues)
        editor = editor.withWarmUp(true)
        assertTrue(editor.preparedWarmUp)

        editor = editor.startCorrection()
        assertTrue(editor.isCorrecting)
        assertEquals(values(61, 8), editor.preparedValues)
        assertFalse(editor.preparedWarmUp)

        editor = editor.withPreparedValues(values(62, 9)).saveCorrection()
        assertFalse(editor.isCorrecting)
        assertEquals(listOf(LoggedSet(values(62, 9), warmUp = false)), editor.sets)
        assertEquals(values(65, 6), editor.preparedValues)
        assertTrue(editor.preparedWarmUp)
    }

    @Test
    fun correctingWarmUpSetKeepsWarmUpFlag() {
        var editor = SetEditor.create(kind, settings)
        editor = editor.withPreparedValues(values(40, 10)).withWarmUp(true).logSet()
        editor = editor.withPreparedValues(values(60, 8)).logSet()
        assertEquals(2, editor.sets.size)

        editor = editor.startCorrection()
        assertEquals(values(60, 8), editor.preparedValues)
        assertFalse(editor.preparedWarmUp)
        // The previous set is the working one; correct it.
        editor = editor.withPreparedValues(values(62, 8)).saveCorrection()
        assertEquals(values(62, 8), editor.sets[1].values)
        assertTrue(editor.sets[0].warmUp)
        assertEquals(values(60, 8), editor.preparedValues)
    }

    @Test
    fun cancelCorrectionChangesNothing() {
        val lastTime = listOf(LoggedSet(values(60, 8)), LoggedSet(values(65, 6)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        editor = editor.withPreparedValues(values(61, 8)).logSet()
        val before = editor

        editor = editor.startCorrection().withPreparedValues(values(99, 1)).toggleWarmUp()
        editor = editor.cancelCorrection()

        assertFalse(editor.isCorrecting)
        assertEquals(before.sets, editor.sets)
        assertEquals(before.preparedValues, editor.preparedValues)
        assertEquals(before.preparedWarmUp, editor.preparedWarmUp)
    }

    @Test
    fun correctingDuringRestLeavesTimerUnchanged() {
        val t0 = Instant.fromEpochSeconds(1_000)
        var editor = SetEditor.create(kind, settings)
        editor = editor.withPreparedValues(values(60, 8))

        // Logging a new set is the only action that starts the timer.
        val timer = RestTimer().start(t0, editor.settings.restSeconds)
        assertEquals(t0 + 90.seconds, timer.endsAt)

        // Logging the set and then correcting it: the timer object is untouched.
        editor = editor.logSet()
        editor = editor.startCorrection()
        editor = editor.withPreparedValues(values(62, 8))
        val afterTyping = editor.withWarmUp(true).toggleWarmUp()
        editor = afterTyping.saveCorrection()

        assertEquals(t0 + 90.seconds, timer.endsAt)
        assertEquals(90.seconds, timer.remaining(t0))
        assertEquals(listOf(LoggedSet(values(62, 8), warmUp = false)), editor.sets)
    }

    @Test
    fun warmUpSetsLastTimeAreSkippedWhenNumbering() {
        val lastTime = listOf(
            LoggedSet(values(40, 10), warmUp = true),
            LoggedSet(values(60, 8)),
            LoggedSet(values(40, 10), warmUp = true),
            LoggedSet(values(65, 6)),
        )
        val editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        assertEquals(values(60, 8), editor.preparedValues)
        assertEquals(2, editor.logSet().nextSetNumber)
        assertEquals(values(65, 6), editor.logSet().preparedValues)
    }

    @Test
    fun exerciseBecomesInProgressWithFirstSetAndPendingWhenOnlySetDeleted() {
        var editor = SetEditor.create(kind, settings)
        assertEquals(ExerciseStatus.PENDING, editor.status)

        editor = editor.withPreparedValues(values(60, 8)).logSet()
        assertEquals(ExerciseStatus.IN_PROGRESS, editor.status)

        editor = editor.withPreparedValues(values(65, 8)).logSet()
        editor = editor.deleteSet(0)
        assertEquals(1, editor.sets.size)
        assertEquals(ExerciseStatus.IN_PROGRESS, editor.status)

        editor = editor.deleteSet(0)
        assertTrue(editor.sets.isEmpty())
        assertEquals(ExerciseStatus.PENDING, editor.status)
    }

    @Test
    fun emptyEditorCannotSave() {
        val editor = SetEditor.create(kind, settings)
        assertFalse(editor.canSave)
        assertFailsWith<IllegalArgumentException> { editor.logSet() }
    }

    @Test
    fun validPreparedValuesCanSaveForEverySetKind() {
        val cases = listOf(
            SetKind.WEIGHT_REPS to SetValues(weightGrams = 60_000, reps = 8),
            SetKind.REPS to SetValues(reps = 10),
            SetKind.TIME to SetValues(seconds = 60),
            SetKind.DISTANCE_TIME to SetValues(seconds = 300, meters = 1000),
        )
        for ((setKind, values) in cases) {
            val editor = SetEditor.create(setKind, settings).withPreparedValues(values)
            assertTrue(editor.canSave, "values $values should be valid for $setKind")
            assertEquals(listOf(LoggedSet(values)), editor.logSet().sets)
        }
    }

    @Test
    fun invalidCorrectionCannotBeSavedAndSetStaysUnchanged() {
        var editor = SetEditor.create(kind, settings).withPreparedValues(values(60, 8)).logSet()
        editor = editor.startCorrection().withPreparedValues(SetValues(weightGrams = 60_000, reps = null))
        assertFalse(editor.canSave)
        assertFailsWith<IllegalArgumentException> { editor.saveCorrection() }
        assertEquals(values(60, 8), editor.sets.last().values)
    }

    @Test
    fun deletingWorkingSetRecomputesPreparedValues() {
        val lastTime = listOf(LoggedSet(values(60, 8)), LoggedSet(values(65, 6)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        editor = editor.logSet()
        assertEquals(values(65, 6), editor.preparedValues)

        editor = editor.deleteSet(0)
        assertEquals(1, editor.nextSetNumber)
        assertEquals(values(60, 8), editor.preparedValues)
    }

    @Test
    fun deletingWarmUpSetKeepsPreparedValues() {
        var editor = SetEditor.create(kind, settings)
        editor = editor.withPreparedValues(values(40, 10)).toggleWarmUp().logSet()
        editor = editor.withPreparedValues(values(60, 8)).logSet()
        val prepared = editor.preparedValues
        val warmUpFlag = editor.toggleWarmUp().preparedWarmUp

        editor = editor.toggleWarmUp().deleteSet(0)
        assertEquals(1, editor.sets.size)
        assertEquals(prepared, editor.preparedValues)
        assertEquals(warmUpFlag, editor.preparedWarmUp)
    }

    @Test
    fun deletingWorkingSetDuringCorrectionRecomputesSavedValues() {
        val lastTime = listOf(LoggedSet(values(60, 8)), LoggedSet(values(65, 6)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        editor = editor.logSet()
        editor = editor.withPreparedValues(values(70, 5)).logSet()
        // Sets: [60x8, 70x5], correcting the last one (70x5).
        editor = editor.startCorrection().withPreparedValues(values(62, 8))
        assertEquals(values(62, 8), editor.preparedValues)

        editor = editor.deleteSet(0)
        assertTrue(editor.isCorrecting)
        assertEquals(values(62, 8), editor.preparedValues)
        assertEquals(listOf(LoggedSet(values(70, 5))), editor.sets)
        assertEquals(values(65, 6), editor.cancelCorrection().preparedValues)
    }

    @Test
    fun deletingCorrectedSetLeavesCorrectionWithRecomputedValues() {
        val lastTime = listOf(LoggedSet(values(60, 8)), LoggedSet(values(65, 6)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        editor = editor.logSet()
        editor = editor.withPreparedValues(values(70, 5)).logSet()
        editor = editor.startCorrection().withPreparedValues(values(62, 8))

        editor = editor.deleteSet(1)
        assertFalse(editor.isCorrecting)
        assertEquals(listOf(LoggedSet(values(60, 8))), editor.sets)
        assertEquals(values(65, 6), editor.preparedValues)
    }

    @Test
    fun deletingWarmUpSetDuringCorrectionKeepsSavedValues() {
        val lastTime = listOf(LoggedSet(values(60, 8)))
        var editor = SetEditor.create(kind, settings, lastTimeSets = lastTime)
        editor = editor.withPreparedValues(values(40, 10)).withWarmUp(true).logSet()
        editor = editor.withPreparedValues(values(61, 8)).logSet()
        editor = editor.startCorrection().withPreparedValues(values(62, 8))

        editor = editor.deleteSet(0)
        assertTrue(editor.isCorrecting)
        assertEquals(values(62, 8), editor.preparedValues)
        assertEquals(values(61, 8), editor.cancelCorrection().preparedValues)
    }
}
