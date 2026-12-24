package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Timer of an exercise set on time or distance stored as instants, so it
 * survives closing the app. Counting starts at [countsFrom]: the start plus
 * the preparation. While now is before [countsFrom] the timer is preparing.
 */
data class SetTimer(
    val goalSeconds: Int,
    val meters: Int?,
    val warmUp: Boolean,
    val countsFrom: Instant,
) {
    val kind: SetKind
        get() = if (meters != null) SetKind.DISTANCE_TIME else SetKind.TIME

    val goalAt: Instant
        get() = countsFrom + goalSeconds.seconds

    fun isPreparing(now: Instant): Boolean = now < countsFrom

    /** Whole seconds left of the preparation, rounded up; zero after it. */
    fun prepLeft(now: Instant): Int {
        if (!isPreparing(now)) return 0
        val left = countsFrom - now
        val millis = left.inWholeMilliseconds + if (left > left.inWholeMilliseconds.milliseconds) 1 else 0
        return ((millis + 999) / 1000).toInt()
    }

    /** Whole seconds since counting started, rounded down; zero during the preparation. */
    fun elapsedSeconds(now: Instant): Int {
        if (now <= countsFrom) return 0
        val elapsed = (now - countsFrom).inWholeSeconds
        return elapsed.coerceIn(0L, SetValues.MAX_SECONDS.toLong()).toInt()
    }

    fun goalReached(now: Instant): Boolean = elapsedSeconds(now) >= goalSeconds

    /** During the preparation counting starts at now; afterwards the timer is unchanged. */
    fun skipPrep(now: Instant): SetTimer =
        if (isPreparing(now)) copy(countsFrom = now) else this

    /** Values of the set to log now, or null while less than one second has elapsed. */
    fun values(now: Instant): SetValues? {
        val seconds = elapsedSeconds(now)
        if (seconds < 1) return null
        return SetValues(seconds = seconds, meters = if (kind == SetKind.DISTANCE_TIME) meters else null)
    }

    companion object {
        const val DEFAULT_PREP_SECONDS = 5
        const val MAX_PREP_SECONDS = 60

        fun start(
            now: Instant,
            prepSeconds: Int,
            goalSeconds: Int,
            meters: Int?,
            warmUp: Boolean,
        ): SetTimer {
            require(prepSeconds in 0..MAX_PREP_SECONDS) {
                "prepSeconds must be in 0..$MAX_PREP_SECONDS, was $prepSeconds"
            }
            require(goalSeconds in 1..SetValues.MAX_SECONDS) {
                "goalSeconds must be in 1..${SetValues.MAX_SECONDS}, was $goalSeconds"
            }
            require(meters == null || meters in 1..SetValues.MAX_METERS) {
                "meters must be null or in 1..${SetValues.MAX_METERS}, was $meters"
            }
            return SetTimer(
                goalSeconds = goalSeconds,
                meters = meters,
                warmUp = warmUp,
                countsFrom = now + prepSeconds.seconds,
            )
        }
    }
}
