package io.github.guluevruslan.bybb.app.signal

import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSignal
import io.github.guluevruslan.bybb.data.signals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Decides which workout signal comes next and which ones already fired.
 * Pure Kotlin, so it is covered by JVM unit tests.
 */
class SignalSchedule(
    private val lateAfter: Duration = 60.seconds,
) {
    private val fired = mutableSetOf<WorkoutSignal>()
    private var previous: Workout? = null

    internal val firedCount: Int get() = fired.size

    fun wasFired(signal: WorkoutSignal): Boolean = signal in fired

    fun markFired(signal: WorkoutSignal) {
        fired += signal
    }

    /** A signal noticed later than [lateAfter] after its instant is not fired. */
    fun isLate(signal: WorkoutSignal, now: Instant): Boolean = now - signal.at > lateAfter

    /**
     * Signals still worth acting on at [now]: the ones ahead and the ones at
     * most [lateAfter] behind, without the signals that already fired.
     */
    fun pending(
        workout: Workout,
        now: Instant,
        enabled: Boolean = true,
    ): List<WorkoutSignal> {
        if (!enabled) return emptyList()
        val windowStart = now - lateAfter
        fired.removeAll { it.at < windowStart }
        return workout.signals(windowStart).filterNot { it in fired }
    }

    /** The next signal to wait for or fire, or null when nothing is left. */
    fun next(
        workout: Workout,
        now: Instant,
        enabled: Boolean = true,
    ): WorkoutSignal? = pending(workout, now, enabled).firstOrNull()

    /**
     * Remembers [workout] as the previous one for the next call and tells
     * whether it started a rest or a timer that the previous workout did not
     * have. The previous workout survives restarts of the waiting loop.
     */
    fun trackNewRestOrTimer(workout: Workout, now: Instant): Boolean {
        val before = previous
        previous = workout
        return newRestOrTimerBegan(before, workout, now)
    }

    /** Forgets the previous workout when no workout is running. */
    fun forgetWorkout() {
        previous = null
    }

    /** True when [current] started a rest or a timer that [previous] did not have. */
    fun newRestOrTimerBegan(previous: Workout?, current: Workout, now: Instant): Boolean {
        if (previous == null) return false
        val previousRest = previous.rest.endsAt
        val rest = current.rest.endsAt
        if (rest != null && rest != previousRest && (previousRest == null || previousRest <= now)) {
            return true
        }
        val previousItems = previous.items.associateBy { it.id }
        for (item in current.items) {
            val before = previousItems[item.id]
            val timer = item.timer
            if (timer != null) {
                val beforeTimer = before?.timer
                if (
                    beforeTimer == null ||
                    beforeTimer.countsFrom != timer.countsFrom ||
                    beforeTimer.goalSeconds != timer.goalSeconds
                ) {
                    return true
                }
            }
            val activity = item.activity
            val beforeActivity = before?.activity
            if (
                activity.isRunning &&
                (
                    beforeActivity == null ||
                        !beforeActivity.isRunning ||
                        beforeActivity.runningSince != activity.runningSince
                    )
            ) {
                return true
            }
        }
        return false
    }
}
