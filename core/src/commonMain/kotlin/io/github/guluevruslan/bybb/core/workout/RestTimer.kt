package io.github.guluevruslan.bybb.core.workout

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Rest timer stored as the instant when the rest ends, so it survives closing
 * the app. Only logging a new set starts it; the user's +10 s or skip change it.
 */
data class RestTimer(
    val endsAt: Instant? = null,
) {
    val isActive: Boolean
        get() = endsAt != null

    fun isRunning(now: Instant): Boolean = endsAt?.let { now < it } ?: false

    /**
     * Starts the timer for [durationSeconds]. A zero duration clears the timer:
     * the exercise is configured without rest.
     */
    fun start(now: Instant, durationSeconds: Int): RestTimer {
        require(durationSeconds >= 0) { "durationSeconds must not be negative, was $durationSeconds" }
        return if (durationSeconds == 0) RestTimer(null) else RestTimer(now + durationSeconds.seconds)
    }

    /** Adds [seconds] to a running timer; a positive duration is required. */
    fun extend(seconds: Int): RestTimer {
        require(seconds > 0) { "seconds must be positive, was $seconds" }
        return endsAt?.let { RestTimer(it + seconds.seconds) } ?: this
    }

    fun skip(): RestTimer = RestTimer(null)

    /** Time left until the end; zero when there is no timer or it has ended. */
    fun remaining(now: Instant): Duration {
        val end = endsAt ?: return Duration.ZERO
        val left = end - now
        return if (left.isNegative()) Duration.ZERO else left
    }

    companion object {
        const val DEFAULT_EXTEND_SECONDS = 10
    }
}
