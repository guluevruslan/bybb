package io.github.guluevruslan.bybb.core.workout

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Timer of an activity: accumulated seconds plus the instant when it was
 * last started, so it keeps running while the user leaves the screen.
 */
data class ActivityTimer(
    val accumulatedSeconds: Int = 0,
    val runningSince: Instant? = null,
) {
    val isRunning: Boolean
        get() = runningSince != null

    fun start(now: Instant): ActivityTimer =
        if (runningSince != null) this else copy(runningSince = now)

    fun pause(now: Instant): ActivityTimer {
        val since = runningSince ?: return this
        val added = (now - since).inWholeSeconds.coerceAtLeast(0)
        return copy(accumulatedSeconds = accumulatedSeconds + added.toInt(), runningSince = null)
    }

    /** Adds or removes minutes from the elapsed time; the result never goes below zero. */
    fun addMinutes(minutes: Int, now: Instant): ActivityTimer {
        val seconds = elapsed(now).inWholeSeconds + minutes * 60L
        val clamped = seconds.coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        return ActivityTimer(
            accumulatedSeconds = clamped,
            runningSince = if (runningSince != null) now else null,
        )
    }

    fun elapsed(now: Instant): Duration {
        val since = runningSince ?: return accumulatedSeconds.seconds
        val running = (now - since).coerceAtLeast(Duration.ZERO)
        return accumulatedSeconds.seconds + running
    }
}
