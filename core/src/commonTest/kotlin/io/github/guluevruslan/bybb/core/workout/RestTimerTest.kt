package io.github.guluevruslan.bybb.core.workout

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RestTimerTest {
    private val t0 = Instant.fromEpochSeconds(1_700_000_000)

    @Test
    fun idleTimerHasNoEndAndZeroRemaining() {
        val timer = RestTimer()
        assertNull(timer.endsAt)
        assertFalse(timer.isActive)
        assertFalse(timer.isRunning(t0))
        assertEquals(Duration.ZERO, timer.remaining(t0))
    }

    @Test
    fun startSetsEndsAtAndRemaining() {
        val timer = RestTimer().start(t0, 90)
        assertEquals(t0 + 90.seconds, timer.endsAt)
        assertTrue(timer.isActive)
        assertTrue(timer.isRunning(t0))
        assertEquals(90.seconds, timer.remaining(t0))
        assertEquals(60.seconds, timer.remaining(t0 + 30.seconds))
        assertEquals(0.seconds, timer.remaining(t0 + 90.seconds))
        assertFalse(timer.isRunning(t0 + 90.seconds))
    }

    @Test
    fun remainingNeverGoesBelowZero() {
        val timer = RestTimer().start(t0, 60)
        assertEquals(Duration.ZERO, timer.remaining(t0 + 120.seconds))
    }

    @Test
    fun extendAddsGivenSeconds() {
        val timer = RestTimer().start(t0, 60)
        val extended = timer.extend(RestTimer.DEFAULT_EXTEND_SECONDS)
        assertEquals(t0 + 70.seconds, extended.endsAt)
        assertEquals(70.seconds, extended.remaining(t0))

        val longer = timer.extend(15)
        assertEquals(t0 + 75.seconds, longer.endsAt)
        assertEquals(75.seconds, longer.remaining(t0))

        // Extending an idle timer does nothing.
        val idle = RestTimer().extend(10)
        assertNull(idle.endsAt)
    }

    @Test
    fun extendRequiresPositiveSeconds() {
        val timer = RestTimer().start(t0, 60)
        assertFailsWith<IllegalArgumentException> { timer.extend(0) }
        assertFailsWith<IllegalArgumentException> { timer.extend(-5) }
        assertFailsWith<IllegalArgumentException> { RestTimer().extend(0) }
        assertEquals(10, RestTimer.DEFAULT_EXTEND_SECONDS)
    }

    @Test
    fun skipClearsTimer() {
        val timer = RestTimer().start(t0, 60).skip()
        assertNull(timer.endsAt)
        assertFalse(timer.isActive)
        assertEquals(Duration.ZERO, timer.remaining(t0))
    }

    @Test
    fun zeroDurationLeavesNoTimer() {
        val timer = RestTimer().start(t0, 0)
        assertNull(timer.endsAt)
        assertEquals(Duration.ZERO, timer.remaining(t0))
    }

    @Test
    fun negativeDurationIsRejected() {
        assertFailsWith<IllegalArgumentException> { RestTimer().start(t0, -1) }
    }

    @Test
    fun restUsesExerciseSettings() {
        val settings = ExerciseSettings(restSeconds = 120, weightStepGrams = 500)
        val timer = RestTimer().start(t0, settings.restSeconds)
        assertEquals(t0 + 120.seconds, timer.endsAt)
    }
}
