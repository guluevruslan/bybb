package io.github.guluevruslan.bybb.app.signal

import io.github.guluevruslan.bybb.data.WorkoutSignal
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The processor is kept awake for a signal no longer than one hour. */
val WAKE_LOCK_LIMIT: Duration = 60.minutes

/** The safety alarm of a signal that keeps a wake lock comes this much later. */
val SIGNAL_ALARM_SAFETY_DELAY: Duration = 1.minutes

/** An alarm this much later than its signal still delivers it. */
val SIGNAL_ALARM_LATE_LIMIT: Duration = 15.minutes

/** How a workout signal keeps the processor until its instant. */
enum class SignalWake {
    /** A wake lock until the signal, as before. */
    WAKE_LOCK,

    /** No wake lock; an ordinary alarm at the signal is the safety net. */
    ALARM,
}

/** Chooses between a wake lock and an alarm for a signal at [signalAt] at [now]. */
fun signalWake(signalAt: Instant, now: Instant): SignalWake =
    if (signalAt - now <= WAKE_LOCK_LIMIT) SignalWake.WAKE_LOCK else SignalWake.ALARM

/**
 * When the safety alarm of a signal at [signalAt] goes off. A signal within
 * the wake lock hour gets it one minute after its instant, in case the process
 * was killed; a later signal gets it at its instant.
 */
fun signalAlarmAt(signalAt: Instant, now: Instant): Instant =
    when (signalWake(signalAt, now)) {
        SignalWake.WAKE_LOCK -> signalAt + SIGNAL_ALARM_SAFETY_DELAY
        SignalWake.ALARM -> signalAt
    }

/**
 * Whether an alarm that goes off at [now] delivers a signal at [signalAt]:
 * only if it was not delivered yet, is not early and is at most fifteen
 * minutes late.
 */
fun alarmDelivers(signalAt: Instant, now: Instant, delivered: Boolean): Boolean =
    !delivered && now >= signalAt && now - signalAt <= SIGNAL_ALARM_LATE_LIMIT

/** One alarm to set for [signal] at [at]. */
data class PlannedSignalAlarm(val signal: WorkoutSignal, val at: Instant)

/** The safety alarms of every signal in [signals] at [now]. */
fun signalAlarms(signals: List<WorkoutSignal>, now: Instant): List<PlannedSignalAlarm> =
    signals.map { PlannedSignalAlarm(it, signalAlarmAt(it.at, now)) }
