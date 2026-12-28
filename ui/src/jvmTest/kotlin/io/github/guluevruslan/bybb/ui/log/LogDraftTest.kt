package io.github.guluevruslan.bybb.ui.log

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.WorkoutSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LogDraftTest {
    private fun draft(
        kind: SetKind = SetKind.WEIGHT_REPS,
        values: SetValues = SetValues(weightGrams = 60_000, reps = 8),
        step: Int? = 2500,
        warmUp: Boolean = false,
    ) = LogDraft(
        itemId = "item",
        kind = kind,
        weightStepGrams = step,
        values = values,
        warmUp = warmUp,
    )

    private fun set(id: String, values: SetValues, warmUp: Boolean = false) =
        WorkoutSet(id = id, values = values, warmUp = warmUp)

    @Test
    fun weightStepsByItemStepAndNeverBelowZero() {
        assertEquals(62_500, draft().plus(LogField.FIRST).values.weightGrams)
        assertEquals(57_500, draft().minus(LogField.FIRST).values.weightGrams)
        assertEquals(61_000, draft(step = 1000).plus(LogField.FIRST).values.weightGrams)
        assertEquals(62_500, draft(step = null).plus(LogField.FIRST).values.weightGrams)
        assertEquals(
            0,
            draft(values = SetValues(weightGrams = 1000, reps = 8)).minus(LogField.FIRST).values.weightGrams,
        )
        assertEquals(
            1_000_000,
            draft(values = SetValues(weightGrams = 999_000, reps = 8)).plus(LogField.FIRST).values.weightGrams,
        )
        assertEquals(
            2500,
            draft(values = SetValues(weightGrams = null, reps = 8)).plus(LogField.FIRST).values.weightGrams,
        )
    }

    @Test
    fun repsStepByOneAndStayAtLeastOne() {
        val weightReps = draft()
        assertEquals(9, weightReps.plus(LogField.SECOND).values.reps)
        assertEquals(7, weightReps.minus(LogField.SECOND).values.reps)
        assertEquals(8, weightReps.plus(LogField.FIRST).values.reps)
        assertEquals(1, draft(values = SetValues(weightGrams = 60_000, reps = 1)).minus(LogField.SECOND).values.reps)
        val reps = draft(kind = SetKind.REPS, values = SetValues(reps = 10))
        assertEquals(11, reps.plus(LogField.SECOND).values.reps)
        assertEquals(9, reps.minus(LogField.SECOND).values.reps)
        assertEquals(1, draft(kind = SetKind.REPS, values = SetValues(reps = null)).plus(LogField.SECOND).values.reps)
    }

    @Test
    fun secondsStepByFiveAndStayAtLeastOne() {
        val time = draft(kind = SetKind.TIME, values = SetValues(seconds = 60))
        assertEquals(65, time.plus(LogField.SECOND).values.seconds)
        assertEquals(55, time.minus(LogField.SECOND).values.seconds)
        assertEquals(
            5,
            draft(kind = SetKind.TIME, values = SetValues(seconds = null)).plus(LogField.SECOND).values.seconds,
        )
        assertEquals(
            1,
            draft(kind = SetKind.TIME, values = SetValues(seconds = 1)).minus(LogField.SECOND).values.seconds,
        )
        assertEquals(
            6,
            draft(kind = SetKind.TIME, values = SetValues(seconds = 1)).plus(LogField.SECOND).values.seconds,
        )
        assertEquals(
            1,
            draft(kind = SetKind.TIME, values = SetValues(seconds = 2)).minus(LogField.SECOND).values.seconds,
        )
    }

    @Test
    fun metresStepToTheNextMultipleOfFiftyAtLeastOne() {
        val distance = draft(
            kind = SetKind.DISTANCE_TIME,
            values = SetValues(meters = 500, seconds = 120),
        )
        assertEquals(550, distance.plus(LogField.FIRST).values.meters)
        assertEquals(450, distance.minus(LogField.FIRST).values.meters)
        assertEquals(550, distance.copy(values = distance.values.copy(meters = 501)).plus(LogField.FIRST).values.meters)
        assertEquals(
            500,
            distance.copy(values = distance.values.copy(meters = 517)).minus(LogField.FIRST).values.meters,
        )
        assertEquals(50, distance.copy(values = distance.values.copy(meters = null)).plus(LogField.FIRST).values.meters)
        assertEquals(1, distance.copy(values = distance.values.copy(meters = 17)).minus(LogField.FIRST).values.meters)
        assertEquals(1, distance.copy(values = distance.values.copy(meters = 1)).minus(LogField.FIRST).values.meters)
        assertEquals(120, distance.plus(LogField.FIRST).values.seconds)
    }

    @Test
    fun plusAndMinusDiscardTypedInput() {
        val typed = draft().open(LogField.FIRST).digit('7')
        assertEquals(7000, typed.values.weightGrams)
        assertNotNull(typed.input)
        val stepped = typed.plus(LogField.FIRST)
        assertNull(stepped.input)
        assertEquals(LogField.FIRST, stepped.field)
        assertEquals(9500, stepped.values.weightGrams)
        assertEquals("9.5", stepped.text(LogField.FIRST))
    }

    @Test
    fun openTogglesAndNextMovesThenCloses() {
        val opened = draft().open(LogField.FIRST)
        assertEquals(LogField.FIRST, opened.field)
        assertNull(opened.open(LogField.FIRST).field)
        assertEquals(LogField.SECOND, opened.next().field)
        assertNull(opened.next().next().field)
        // With no first field, the only field is SECOND and next closes it.
        val reps = draft(kind = SetKind.REPS, values = SetValues(reps = 10))
        assertEquals(reps, reps.open(LogField.FIRST))
        assertEquals(LogField.SECOND, reps.open(LogField.SECOND).field)
        assertNull(reps.open(LogField.SECOND).next().field)
    }

    @Test
    fun typingReplacesOldValueAndFollowsInput() {
        val weight = draft()
        val typed = weight
            .open(LogField.FIRST)
            .digit('6')
            .digit('1')
            .separator()
        assertEquals(61000, typed.values.weightGrams)
        assertEquals("61,", typed.text(LogField.FIRST, ','))
        val done = typed.digit('2').digit('5')
        assertEquals(61250, done.values.weightGrams)
        assertEquals("61,25", done.text(LogField.FIRST, ','))
        assertEquals("61.25", done.text(LogField.FIRST, '.'))
        assertEquals(8, done.values.reps)

        val reps = draft(kind = SetKind.REPS, values = SetValues(reps = 10))
        val typedReps = reps.open(LogField.SECOND).digit('1').digit('2')
        assertEquals(12, typedReps.values.reps)
        assertEquals("12", typedReps.text(LogField.SECOND))
    }

    @Test
    fun separatorIsWeightOnly() {
        val reps = draft(kind = SetKind.REPS, values = SetValues(reps = 10)).open(LogField.SECOND)
        assertEquals(reps, reps.separator())
        val weight = draft().open(LogField.FIRST).digit('6').separator()
        assertEquals("6,", weight.text(LogField.FIRST, ','))
        val seconds = draft(kind = SetKind.TIME, values = SetValues(seconds = 60)).open(LogField.SECOND)
        assertEquals(seconds, seconds.separator())
    }

    @Test
    fun eraseWalksBackAndEmptyInputLeavesFieldNull() {
        val weight = draft().open(LogField.FIRST).erase().erase()
        assertNull(weight.values.weightGrams)
        assertEquals("0", weight.text(LogField.FIRST))
        assertEquals(5000, weight.digit('5').values.weightGrams)

        val typed = draft()
            .open(LogField.FIRST)
            .digit('6')
            .digit('1')
            .separator()
            .digit('2')
        val erased = typed.erase()
        assertEquals("61,", erased.text(LogField.FIRST, ','))
        val erasedAgain = erased.erase().erase()
        assertEquals("6", erasedAgain.text(LogField.FIRST))
        assertEquals(6000, erasedAgain.values.weightGrams)

        val time = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
            .open(LogField.SECOND)
            .digit('3')
            .digit('0')
        assertEquals(30, time.values.seconds)
        assertEquals("0:30", time.text(LogField.SECOND))
        assertEquals("0:03", time.erase().text(LogField.SECOND))
        assertEquals(3, time.erase().values.seconds)
        val empty = time.erase().erase().erase()
        assertNull(empty.values.seconds)
        assertEquals("0:00", empty.text(LogField.SECOND))
    }

    @Test
    fun textFormatsValuesAndEmptyValues() {
        val weight = draft(values = SetValues(weightGrams = 61250, reps = 8))
        assertEquals("61,25", weight.text(LogField.FIRST, ','))
        assertEquals("61.25", weight.text(LogField.FIRST, '.'))
        assertEquals("8", weight.text(LogField.SECOND))
        assertEquals("0", weight.copy(values = SetValues(weightGrams = null, reps = null)).text(LogField.FIRST))
        val time = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
        assertEquals("1:15", time.text(LogField.SECOND))
        assertEquals("0:00", time.copy(values = SetValues(seconds = null)).text(LogField.SECOND))
        val distance = draft(kind = SetKind.DISTANCE_TIME, values = SetValues(meters = 500, seconds = 120))
        assertEquals("500", distance.text(LogField.FIRST))
        assertEquals("2:00", distance.text(LogField.SECOND))
    }

    @Test
    fun problemReportsFirstInvalidField() {
        val weight = draft(values = SetValues(weightGrams = 60_000, reps = 8))
        assertNull(weight.problem)
        assertEquals(
            LogField.SECOND,
            weight.copy(values = SetValues(weightGrams = 60_000, reps = null)).problem,
        )
        assertEquals(
            LogField.FIRST,
            weight.copy(values = SetValues(weightGrams = null, reps = null)).problem,
        )
        // A zero weight is valid.
        assertNull(weight.copy(values = SetValues(weightGrams = 0, reps = 8)).problem)
        val distance = draft(kind = SetKind.DISTANCE_TIME, values = SetValues(meters = 500, seconds = 120))
        assertNull(distance.problem)
        assertEquals(LogField.FIRST, distance.copy(values = SetValues(meters = null, seconds = 120)).problem)
        assertEquals(LogField.FIRST, distance.copy(values = SetValues(meters = 0, seconds = null)).problem)
        assertEquals(LogField.SECOND, distance.copy(values = SetValues(meters = 500, seconds = null)).problem)
        val reps = draft(kind = SetKind.REPS, values = SetValues(reps = 10))
        assertNull(reps.problem)
        assertEquals(LogField.SECOND, reps.copy(values = SetValues(reps = 0)).problem)
        val time = draft(kind = SetKind.TIME, values = SetValues(seconds = 60))
        assertNull(time.problem)
        assertEquals(LogField.SECOND, time.copy(values = SetValues(seconds = null)).problem)
    }

    @Test
    fun toggleWarmUpClosesKeypad() {
        val toggled = draft().open(LogField.FIRST).digit('5').toggleWarmUp()
        assertTrue(toggled.warmUp)
        assertNull(toggled.field)
        assertNull(toggled.input)
        assertFalse(toggled.toggleWarmUp().warmUp)
    }

    @Test
    fun correctionSavesAndRestoresValuesAndWarmUp() {
        val before = draft(values = SetValues(weightGrams = 60_000, reps = 8), warmUp = true)
            .open(LogField.FIRST)
            .digit('5')
        val correcting = before.startCorrection(
            set("s1", SetValues(weightGrams = 50_000, reps = 10), warmUp = false),
        )
        assertTrue(correcting.warmUp.not())
        assertEquals(SetValues(weightGrams = 50_000, reps = 10), correcting.values)
        assertNotNull(correcting.correction)
        assertEquals("s1", correcting.correction?.setId)
        assertNull(correcting.field)
        assertNull(correcting.input)

        val edited = correcting.open(LogField.FIRST).digit('7')
        val saved = edited.afterCorrection()
        assertNull(saved.correction)
        assertEquals(before.values, saved.values)
        assertTrue(saved.warmUp)
        assertNull(saved.field)
        assertNull(saved.input)

        val cancelled = edited.cancelCorrection()
        assertNull(cancelled.correction)
        assertEquals(before.values, cancelled.values)
        assertTrue(cancelled.warmUp)
    }

    @Test
    fun startCorrectionKeepsAnOpenCorrectionUntilCancelled() {
        val first = set("s1", SetValues(weightGrams = 60_000, reps = 8))
        val second = set("s2", SetValues(weightGrams = 65_000, reps = 6))
        val prepared = draft(values = SetValues(weightGrams = 70_000, reps = 5))
        val open = prepared.startCorrection(first)
        val ignored = open.startCorrection(second)
        assertEquals("s1", ignored.correction?.setId)
        assertEquals(SetValues(weightGrams = 60_000, reps = 8), ignored.values)

        val switched = open.cancelCorrection().startCorrection(second)
        assertEquals("s2", switched.correction?.setId)
        assertEquals(SetValues(weightGrams = 65_000, reps = 6), switched.values)
        val cancelled = switched.cancelCorrection()
        assertNull(cancelled.correction)
        assertEquals(SetValues(weightGrams = 70_000, reps = 5), cancelled.values)
    }

    @Test
    fun afterLogPreparesNextValuesAndClearsWarmUp() {
        val d = draft(
            values = SetValues(weightGrams = 60_000, reps = 8),
            warmUp = true,
        ).open(LogField.SECOND).digit('9')
        val after = d.afterLog(
            sets = listOf(
                set("s1", SetValues(weightGrams = 65_000, reps = 8)),
                set("s2", SetValues(weightGrams = 65_000, reps = 6), warmUp = true),
            ),
            last = listOf(
                set("l1", SetValues(weightGrams = 60_000, reps = 8)),
                set("l2", SetValues(weightGrams = 62_500, reps = 10)),
            ),
        )
        // Weight stays at today's last working weight; reps come from set 2 last time.
        assertEquals(SetValues(weightGrams = 65_000, reps = 10), after.values)
        assertFalse(after.warmUp)
        assertNull(after.field)
        assertNull(after.input)
        assertNull(after.correction)
    }

    @Test
    fun afterLogOnCorrectionRestoresSavedValues() {
        val d = draft(values = SetValues(weightGrams = 60_000, reps = 8), warmUp = true)
        val correcting = d.startCorrection(set("s1", SetValues(weightGrams = 55_000, reps = 9)))
            .open(LogField.FIRST)
            .digit('7')
        val after = correcting.afterLog(
            sets = listOf(set("s1", SetValues(weightGrams = 70_000, reps = 9))),
            last = emptyList(),
        )
        assertEquals(d.values, after.values)
        assertTrue(after.warmUp)
        assertNull(after.correction)
        assertNull(after.field)
        assertNull(after.input)
    }

    @Test
    fun correctingTheMistypedWeightPreparesTheNextSetFromTheCorrectedOne() {
        val last = listOf(set("l1", SetValues(weightGrams = 600_000, reps = 8)))
        val d = draft(values = SetValues(weightGrams = 600_000, reps = 8))
        val correcting = d
            .startCorrection(set("s1", SetValues(weightGrams = 600_000, reps = 8)))
            .open(LogField.FIRST)
            .digit('6')
            .digit('0')
        assertEquals(60_000, correcting.values.weightGrams)
        val after = correcting.afterLog(
            sets = listOf(set("s1", SetValues(weightGrams = 60_000, reps = 8))),
            last = last,
        )
        assertEquals(SetValues(weightGrams = 60_000, reps = 8), after.values)
        assertFalse(after.warmUp)
        assertNull(after.correction)
    }

    @Test
    fun correctingKeepsValuesTheUserHadChangedBeforeCorrecting() {
        val last = listOf(set("l1", SetValues(weightGrams = 600_000, reps = 8)))
        val d = draft(values = SetValues(weightGrams = 62_500, reps = 8))
        val correcting = d
            .startCorrection(set("s1", SetValues(weightGrams = 600_000, reps = 8)))
            .copy(values = SetValues(weightGrams = 60_000, reps = 8))
        val after = correcting.afterLog(
            sets = listOf(set("s1", SetValues(weightGrams = 60_000, reps = 8))),
            last = last,
        )
        assertEquals(SetValues(weightGrams = 62_500, reps = 8), after.values)
    }

    @Test
    fun afterDeleteRepreparesValuesFromRemainingSets() {
        val first = set("s1", SetValues(weightGrams = 10_000, reps = 10))
        val second = set("s2", SetValues(weightGrams = 10_000, reps = 10))
        val accidental = set("s3", SetValues(weightGrams = 1000, reps = 10))
        val prepared = draft(values = SetValues(weightGrams = 1000, reps = 10))
            .startCorrection(accidental)
        val after = prepared.afterDelete(listOf(first, second, accidental), "s3", emptyList())
        assertEquals(SetValues(weightGrams = 10_000, reps = 10), after.values)
        assertFalse(after.warmUp)
        assertNull(after.correction)
        assertNull(after.field)
        assertNull(after.input)
    }

    @Test
    fun afterDeleteOfOnlySetUsesFirstSetValuesFromLastTime() {
        val only = set("s1", SetValues(weightGrams = 60_000, reps = 8))
        val last = listOf(set("l1", SetValues(weightGrams = 50_000, reps = 10)))
        // The draft prepared from the only set: weight and reps from today.
        val prepared = draft(values = SetValues(weightGrams = 60_000, reps = 8))
            .startCorrection(only)
        val after = prepared.afterDelete(listOf(only), "s1", last)
        assertEquals(SetValues(weightGrams = 50_000, reps = 10), after.values)
        assertFalse(after.warmUp)
        assertNull(after.correction)
    }

    @Test
    fun afterDeleteKeepsValuesTheUserHadChanged() {
        val only = set("s1", SetValues(weightGrams = 60_000, reps = 8))
        val last = listOf(set("l1", SetValues(weightGrams = 50_000, reps = 10)))
        val prepared = draft(values = SetValues(weightGrams = 70_000, reps = 6))
            .startCorrection(only)
        val after = prepared.afterDelete(listOf(only), "s1", last)
        assertEquals(SetValues(weightGrams = 70_000, reps = 6), after.values)
        assertNull(after.correction)
    }

    @Test
    fun afterStopOpensLoggedSetAndSavesNextPreparedValues() {
        val d = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
        val logged = set("s3", SetValues(seconds = 77))
        val sets = listOf(
            set("s1", SetValues(seconds = 75)),
            set("s2", SetValues(seconds = 75)),
            logged,
        )
        val last = listOf(
            set("l1", SetValues(seconds = 80)),
            set("l2", SetValues(seconds = 85)),
            set("l3", SetValues(seconds = 90)),
            set("l4", SetValues(seconds = 95)),
        )
        val stopped = d.afterStop(logged, sets, last)
        assertEquals(SetValues(seconds = 77), stopped.values)
        assertFalse(stopped.warmUp)
        assertNull(stopped.field)
        assertNull(stopped.input)
        val correction = assertNotNull(stopped.correction)
        assertEquals("s3", correction.setId)
        assertEquals(SetValues(seconds = 95), correction.savedValues)
        assertFalse(correction.savedWarmUp)
        assertTrue(correction.afterStop)
        // The same result whether the logged set is already in sets or not.
        val withoutLogged = d.afterStop(logged, sets.dropLast(1), last)
        assertEquals(correction, withoutLogged.correction)

        val warmUp = set("s4", SetValues(seconds = 30), warmUp = true)
        val stoppedWarmUp = d.afterStop(
            warmUp,
            listOf(set("s1", SetValues(seconds = 75)), warmUp),
            last,
        )
        assertEquals(SetValues(seconds = 30), stoppedWarmUp.values)
        assertTrue(stoppedWarmUp.warmUp)
        // A warm-up is not counted, so the next working set keeps number 2.
        assertEquals(SetValues(seconds = 85), assertNotNull(stoppedWarmUp.correction).savedValues)
        assertFalse(assertNotNull(stoppedWarmUp.correction).savedWarmUp)
    }

    @Test
    fun stepsByOneSecondOnlyAfterStop() {
        val logged = set("s3", SetValues(seconds = 77))
        val time = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
            .afterStop(logged, listOf(logged), emptyList())
        assertEquals(78, time.plus(LogField.SECOND).values.seconds)
        assertEquals(76, time.minus(LogField.SECOND).values.seconds)
        assertEquals(
            80,
            draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
                .plus(LogField.SECOND).values.seconds,
        )

        val distanceSet = set("s3", SetValues(meters = 500, seconds = 120))
        val distance = draft(
            kind = SetKind.DISTANCE_TIME,
            values = SetValues(meters = 500, seconds = 120),
        ).afterStop(distanceSet, listOf(distanceSet), emptyList())
        assertEquals(121, distance.plus(LogField.SECOND).values.seconds)
        assertEquals(550, distance.plus(LogField.FIRST).values.meters)
    }

    @Test
    fun changedReportsValidEditsOfACorrection() {
        val logged = set("s3", SetValues(seconds = 77))
        val stopped = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
            .afterStop(logged, listOf(logged), emptyList())
        assertFalse(stopped.changed)
        assertTrue(stopped.plus(LogField.SECOND).changed)
        assertTrue(stopped.toggleWarmUp().changed)
        assertTrue(stopped.open(LogField.SECOND).digit('9').changed)
        val empty = stopped.open(LogField.SECOND).erase().erase().erase()
        assertNull(empty.values.seconds)
        assertFalse(empty.changed, "An invalid value is not a change to save")
        val cancelled = stopped
        assertFalse(cancelled.cancelCorrection().changed)

        val correcting = draft(values = SetValues(weightGrams = 60_000, reps = 8))
            .startCorrection(set("s1", SetValues(weightGrams = 60_000, reps = 8)))
        assertFalse(correcting.changed)
        assertTrue(correcting.plus(LogField.FIRST).changed)
        val invalid = correcting.open(LogField.SECOND).erase().erase()
        assertNull(invalid.values.reps)
        assertFalse(invalid.changed)
    }

    @Test
    fun afterLogAfterStopPreparesNextSetFromCorrectedSets() {
        val logged = set("s3", SetValues(seconds = 77))
        val last = listOf(
            set("l1", SetValues(seconds = 80)),
            set("l2", SetValues(seconds = 85)),
        )
        val sets = listOf(
            set("s1", SetValues(seconds = 75)),
            set("s2", SetValues(seconds = 75)),
            logged,
        )
        val stopped = draft(kind = SetKind.TIME, values = SetValues(seconds = 75))
            .afterStop(logged, sets, last)
        assertEquals(77, assertNotNull(stopped.correction).savedValues.seconds)
        val corrected = stopped.copy(values = SetValues(seconds = 70))
        assertTrue(corrected.changed)
        val after = corrected.afterLog(
            sets = listOf(
                set("s1", SetValues(seconds = 75)),
                set("s2", SetValues(seconds = 75)),
                set("s3", SetValues(seconds = 70)),
            ),
            last = last,
        )
        assertEquals(70, after.values.seconds)
        assertFalse(after.warmUp)
        assertNull(after.correction)
    }

    @Test
    fun warmUpCorrectedIntoWorkingSetPreparesWorkingValues() {
        val d = draft(values = SetValues(weightGrams = 20_000, reps = 10), warmUp = false)
        val correcting = d
            .startCorrection(set("s1", SetValues(weightGrams = 20_000, reps = 10), warmUp = true))
            .copy(
                values = SetValues(weightGrams = 60_000, reps = 8),
                warmUp = false,
            )
        val after = correcting.afterLog(
            sets = listOf(set("s1", SetValues(weightGrams = 60_000, reps = 8), warmUp = false)),
            last = emptyList(),
        )
        assertEquals(SetValues(weightGrams = 60_000, reps = 8), after.values)
        assertFalse(after.warmUp)
    }
}
