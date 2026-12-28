package io.github.guluevruslan.bybb.app.signal

import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSignal
import io.github.guluevruslan.bybb.data.signals
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** Keeps the signals that were delivered across the death of the process. */
interface DeliveredSignalStore {
    fun load(): Set<WorkoutSignal>

    fun save(signals: Set<WorkoutSignal>)
}

/**
 * Decides which workout signal comes next and which ones already fired.
 * Pure Kotlin, so it is covered by JVM unit tests.
 */
class SignalSchedule(
    private val lateAfter: Duration = 60.seconds,
    private val store: DeliveredSignalStore? = null,
) {
    // The public flow is firedSignals; the backing field keeps the short name.
    @Suppress("ktlint:standard:backing-property-naming")
    private val _fired = MutableStateFlow(store?.load() ?: emptySet())
    private val fired: Set<WorkoutSignal> get() = _fired.value
    private var previous: Workout? = null

    /** The signals delivered so far, so a waiter notices a claim made elsewhere. */
    val firedSignals: StateFlow<Set<WorkoutSignal>> = _fired.asStateFlow()

    internal val firedCount: Int get() = fired.size

    @Synchronized
    fun wasFired(signal: WorkoutSignal): Boolean = signal in fired

    @Synchronized
    fun markFired(signal: WorkoutSignal) {
        val current = _fired.value
        if (signal in current) return
        _fired.value = current + signal
        persist()
    }

    /**
     * Marks [signal] delivered and says whether this call did it. Only the
     * caller that gets true may deliver the signal.
     */
    @Synchronized
    fun claimFired(signal: WorkoutSignal): Boolean {
        val current = _fired.value
        if (signal in current) return false
        _fired.value = current + signal
        persist()
        return true
    }

    private fun persist() {
        val target = store ?: return
        try {
            target.save(_fired.value)
        } catch (_: Throwable) {
            // A failed write must not stop the signal from being delivered.
        }
    }

    /** A signal noticed later than [lateAfter] after its instant is not fired. */
    fun isLate(signal: WorkoutSignal, now: Instant): Boolean = now - signal.at > lateAfter

    /**
     * Signals still worth acting on at [now]: the ones ahead and the ones at
     * most [lateAfter] behind, without the signals that already fired.
     */
    @Synchronized
    fun pending(
        workout: Workout,
        now: Instant,
        enabled: Boolean = true,
    ): List<WorkoutSignal> {
        if (!enabled) return emptyList()
        // A late alarm can still deliver a signal up to SIGNAL_ALARM_LATE_LIMIT
        // after its instant, so a delivered one is kept until then plus a minute.
        val forgetBefore = now - (SIGNAL_ALARM_LATE_LIMIT + FIRED_REMEMBER_EXTRA)
        val current = fired
        val kept = current.filterNot { it.at < forgetBefore }.toSet()
        if (kept.size != current.size) {
            _fired.value = kept
            persist()
        }
        val windowStart = now - lateAfter
        return workout.signals(windowStart).filterNot { it in kept }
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

    private companion object {
        /** Kept a little longer than the late limit so an alarm cannot revive a signal. */
        val FIRED_REMEMBER_EXTRA: Duration = 1.minutes
    }
}
