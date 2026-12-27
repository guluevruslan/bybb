package io.github.guluevruslan.bybb.core.retry

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RetryScheduleTest {
    @Test
    fun processDelayGrowsThenStaysAtFifteenMinutes() {
        assertEquals(1.seconds, RetrySchedule.processDelay(1))
        assertEquals(10.seconds, RetrySchedule.processDelay(2))
        assertEquals(60.seconds, RetrySchedule.processDelay(3))
        assertEquals(15.minutes, RetrySchedule.processDelay(4))
        assertEquals(15.minutes, RetrySchedule.processDelay(5))
        assertEquals(15.minutes, RetrySchedule.processDelay(100))
    }

    @Test
    fun nonPositiveFailuresUseTheFirstDelay() {
        assertEquals(1.seconds, RetrySchedule.processDelay(0))
        assertEquals(1.seconds, RetrySchedule.processDelay(-3))
    }

    @Test
    fun alarmDelayIsFifteenMinutes() {
        assertEquals(15.minutes, RetrySchedule.alarmDelay())
    }
}
