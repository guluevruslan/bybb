package io.github.guluevruslan.bybb.core.workout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ActivityTimerTest {
    private val t0 = Instant.fromEpochSeconds(1_700_000_000)

    @Test
    fun idleTimerIsZero() {
        val timer = ActivityTimer()
        assertEquals(0, timer.accumulatedSeconds)
        assertNull(timer.runningSince)
        assertFalse(timer.isRunning)
        assertEquals(Duration.ZERO, timer.elapsed(t0))
    }

    @Test
    fun runningTimerGrowsWithTime() {
        val timer = ActivityTimer().start(t0)
        assertTrue(timer.isRunning)
        assertEquals(t0, timer.runningSince)
        assertEquals(30.seconds, timer.elapsed(t0 + 30.seconds))
        assertEquals(5.minutes, timer.elapsed(t0 + 5.minutes))
    }

    @Test
    fun pausedTimerDoesNotGrow() {
        val running = ActivityTimer().start(t0)
        val paused = running.pause(t0 + 60.seconds)
        assertFalse(paused.isRunning)
        assertEquals(60, paused.accumulatedSeconds)
        assertEquals(60.seconds, paused.elapsed(t0 + 120.seconds))
        assertEquals(60.seconds, paused.elapsed(t0 + 3600.seconds))
    }

    @Test
    fun resumeContinuesFromAccumulatedTime() {
        val timer = ActivityTimer().start(t0)
            .pause(t0 + 60.seconds)
            .start(t0 + 120.seconds)
        assertEquals(60.seconds, timer.elapsed(t0 + 120.seconds))
        assertEquals(90.seconds, timer.elapsed(t0 + 150.seconds))
        assertEquals(120, timer.pause(t0 + 180.seconds).accumulatedSeconds)
    }

    @Test
    fun startWhileRunningDoesNotReset() {
        val timer = ActivityTimer().start(t0)
        assertEquals(timer, timer.start(t0 + 30.seconds))
    }

    @Test
    fun pauseWhilePausedDoesNothing() {
        val timer = ActivityTimer(accumulatedSeconds = 30)
        assertEquals(timer, timer.pause(t0))
    }

    @Test
    fun addAndRemoveFiveMinutes() {
        val timer = ActivityTimer().addMinutes(5, t0)
        assertEquals(300, timer.accumulatedSeconds)
        assertEquals(300.seconds, timer.elapsed(t0))

        assertEquals(0, timer.addMinutes(-5, t0).accumulatedSeconds)
    }

    @Test
    fun removingFromThreeMinutesGivesZero() {
        val timer = ActivityTimer(accumulatedSeconds = 180)
        assertEquals(0, timer.addMinutes(-5, t0).accumulatedSeconds)
    }

    @Test
    fun addMinutesKeepsTimerRunning() {
        val timer = ActivityTimer().start(t0).addMinutes(5, t0)
        assertTrue(timer.isRunning)
        assertEquals(5.minutes + 10.seconds, timer.elapsed(t0 + 10.seconds))
    }

    @Test
    fun removeMinutesWhileRunningCountsElapsedTime() {
        val timer = ActivityTimer().start(t0).addMinutes(-5, t0 + 12.minutes)
        assertTrue(timer.isRunning)
        assertEquals(7.minutes, timer.elapsed(t0 + 12.minutes))
        assertEquals(7.minutes + 10.seconds, timer.elapsed(t0 + 12.minutes + 10.seconds))
    }

    @Test
    fun removeMinutesWhileRunningNeverGoesBelowZero() {
        val timer = ActivityTimer().start(t0).addMinutes(-5, t0 + 3.minutes)
        assertTrue(timer.isRunning)
        assertEquals(0.seconds, timer.elapsed(t0 + 3.minutes))
        assertEquals(10.seconds, timer.elapsed(t0 + 3.minutes + 10.seconds))
    }
}
