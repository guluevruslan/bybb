package io.github.guluevruslan.bybb.core.retry

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Delays before the next try after a failure. Pure Kotlin, so it is covered
 * by JVM unit tests.
 */
object RetrySchedule {
    private val growing = listOf(1.seconds, 10.seconds, 60.seconds)
    private val longDelay = 15.minutes

    /**
     * Delay before the next try after [failures] consecutive failures (1-based):
     * 1 s, 10 s, 60 s, then 15 minutes for every further failure.
     */
    fun processDelay(failures: Int): Duration =
        if (failures <= 0) growing.first() else growing.getOrElse(failures - 1) { longDelay }

    /** Delay before the next alarm when a reminder check failed. */
    fun alarmDelay(): Duration = longDelay
}
