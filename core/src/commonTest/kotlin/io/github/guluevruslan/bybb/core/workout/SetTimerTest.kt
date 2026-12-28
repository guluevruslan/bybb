package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SetTimerTest {
    private val t0 = Instant.fromEpochSeconds(1_700_000_000)

    private fun timer(
        prep: Int = 5,
        goal: Int = 60,
        meters: Int? = null,
        warmUp: Boolean = false,
    ) = SetTimer.start(t0, prep, goal, meters, warmUp)

    @Test
    fun kindDependsOnMetersAndGoalAtOnCountsFrom() {
        val time = timer(goal = 60)
        assertEquals(SetKind.TIME, time.kind)
        assertEquals(t0 + 5.seconds, time.countsFrom)
        assertEquals(t0 + 65.seconds, time.goalAt)

        val distance = timer(goal = 300, meters = 1000)
        assertEquals(SetKind.DISTANCE_TIME, distance.kind)
        assertEquals(t0 + 305.seconds, distance.goalAt)
    }

    @Test
    fun zeroPreparationStartsCountingImmediately() {
        val timer = timer(prep = 0, goal = 30)
        assertEquals(t0, timer.countsFrom)
        assertFalse(timer.isPreparing(t0))
        assertEquals(0, timer.prepLeft(t0))
        assertEquals(0, timer.elapsedSeconds(t0))
        assertNull(timer.values(t0))
        assertEquals(1, timer.elapsedSeconds(t0 + 1.seconds))
    }

    @Test
    fun preparationAndExactCountsFromBoundary() {
        val timer = timer(prep = 5, goal = 30)
        val start = t0
        val countsFrom = start + 5.seconds

        assertTrue(timer.isPreparing(start))
        assertEquals(5, timer.prepLeft(start))
        assertEquals(0, timer.elapsedSeconds(start))
        assertNull(timer.values(start))

        assertTrue(timer.isPreparing(countsFrom - 1.milliseconds))
        assertEquals(1, timer.prepLeft(countsFrom - 1.milliseconds))
        assertEquals(0, timer.elapsedSeconds(countsFrom - 1.milliseconds))

        assertFalse(timer.isPreparing(countsFrom))
        assertEquals(0, timer.prepLeft(countsFrom))
        assertEquals(0, timer.elapsedSeconds(countsFrom))
        assertNull(timer.values(countsFrom))
        assertFalse(timer.goalReached(countsFrom))
    }

    @Test
    fun prepLeftRoundsUpAndElapsedRoundsDown() {
        val timer = timer(prep = 5, goal = 30)
        val countsFrom = t0 + 5.seconds

        // 4.2 s left rounds up to 5.
        assertEquals(5, timer.prepLeft(countsFrom - 4200.milliseconds))
        assertEquals(4, timer.prepLeft(countsFrom - 4.seconds))
        assertEquals(1, timer.prepLeft(countsFrom - 200.milliseconds))

        assertEquals(0, timer.elapsedSeconds(countsFrom + 999.milliseconds))
        assertNull(timer.values(countsFrom + 999.milliseconds))
        assertEquals(1, timer.elapsedSeconds(countsFrom + 1.seconds))
        assertEquals(1, timer.elapsedSeconds(countsFrom + 1999.milliseconds))
        assertEquals(2, timer.elapsedSeconds(countsFrom + 2.seconds))
    }

    @Test
    fun goalReachedAtGoalAndValuesCarryMeters() {
        val timer = timer(prep = 0, goal = 30)
        assertFalse(timer.goalReached(t0 + 29.seconds))
        assertFalse(timer.goalReached(t0 + 29_999.milliseconds))
        assertTrue(timer.goalReached(t0 + 30.seconds))
        assertTrue(timer.goalReached(t0 + 300.seconds))
        assertEquals(SetValues(seconds = 30), timer.values(t0 + 30.seconds))

        val distance = timer(prep = 0, goal = 60, meters = 400)
        assertEquals(SetValues(seconds = 10, meters = 400), distance.values(t0 + 10.seconds))
    }

    @Test
    fun elapsedIsCappedAtMaxSeconds() {
        val timer = timer(prep = 0, goal = 60)
        assertEquals(SetValues.MAX_SECONDS, timer.elapsedSeconds(t0 + (SetValues.MAX_SECONDS + 500).seconds))
        assertEquals(
            SetValues(seconds = SetValues.MAX_SECONDS),
            timer.values(t0 + (SetValues.MAX_SECONDS + 500).seconds),
        )
    }

    @Test
    fun skipPrepDuringPreparationStartsNowAndAfterwardsIsUnchanged() {
        val timer = timer(prep = 10, goal = 30)
        val early = t0 + 3.seconds
        val skipped = timer.skipPrep(early)
        assertEquals(early, skipped.countsFrom)
        assertEquals(0, skipped.prepLeft(early))
        assertFalse(skipped.isPreparing(early))
        assertEquals(1, skipped.elapsedSeconds(early + 1.seconds))
        // The goal moves with the new start.
        assertEquals(early + 30.seconds, skipped.goalAt)

        // After the preparation skipPrep does nothing.
        val running = t0 + 12.seconds
        val after = timer.skipPrep(running)
        assertEquals(timer, after)
    }

    @Test
    fun clockMovedBackNeverGivesNegativeOrExtraElapsed() {
        val timer = timer(prep = 5, goal = 30)
        val countsFrom = t0 + 5.seconds
        val back = countsFrom - 20.seconds
        assertEquals(0, timer.elapsedSeconds(back))
        assertEquals(20, timer.prepLeft(back))
        assertFalse(timer.goalReached(back))
        assertNull(timer.values(back))

        // Moved back a little while running: elapsed stops at zero.
        val justBack = countsFrom + 10.seconds
        val timerAtJustBack = timer.copy(countsFrom = justBack)
        val earlier = justBack - 30.seconds
        assertEquals(0, timerAtJustBack.elapsedSeconds(earlier))
        assertNull(timerAtJustBack.values(earlier))
    }

    @Test
    fun startRequiresValidArguments() {
        assertFailsWith<IllegalArgumentException> { SetTimer.start(t0, -1, 60, null, false) }
        assertFailsWith<IllegalArgumentException> { SetTimer.start(t0, 61, 60, null, false) }
        assertFailsWith<IllegalArgumentException> { SetTimer.start(t0, 0, 0, null, false) }
        assertFailsWith<IllegalArgumentException> { SetTimer.start(t0, 0, SetValues.MAX_SECONDS + 1, null, false) }
        assertFailsWith<IllegalArgumentException> { SetTimer.start(t0, 0, 60, 0, false) }
        assertFailsWith<IllegalArgumentException> { SetTimer.start(t0, 0, 60, SetValues.MAX_METERS + 1, false) }

        val max = SetTimer.start(t0, 60, SetValues.MAX_SECONDS, SetValues.MAX_METERS, true)
        assertEquals(SetValues.MAX_SECONDS, max.goalSeconds)
        assertEquals(SetValues.MAX_METERS, max.meters)
        assertTrue(max.warmUp)
        assertEquals(t0 + 60.seconds, max.countsFrom)
        assertEquals(SetTimer.DEFAULT_PREP_SECONDS, 5)
    }
}
