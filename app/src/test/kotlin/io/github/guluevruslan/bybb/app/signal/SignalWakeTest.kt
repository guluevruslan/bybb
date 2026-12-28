package io.github.guluevruslan.bybb.app.signal

import io.github.guluevruslan.bybb.data.SignalKind
import io.github.guluevruslan.bybb.data.WorkoutSignal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SignalWakeTest {
    private val t0 = Instant.parse("2026-12-28T18:00:00Z")

    @Test
    fun signalWithinAnHourKeepsAWakeLockAndALaterOneDoesNot() {
        assertEquals(SignalWake.WAKE_LOCK, signalWake(t0 + 60.minutes, t0))
        assertEquals(
            SignalWake.ALARM,
            signalWake(t0 + 60.minutes + 1.milliseconds, t0),
        )
        assertEquals(SignalWake.WAKE_LOCK, signalWake(t0 + 1.minutes, t0))
        assertEquals(SignalWake.WAKE_LOCK, signalWake(t0, t0))
        // A signal already in the past still takes the short wake lock path.
        assertEquals(SignalWake.WAKE_LOCK, signalWake(t0 - 1.minutes, t0))
    }

    @Test
    fun alarmOfAShortSignalComesOneMinuteLaterAndOfALongOneAtTheSignal() {
        val short = t0 + 30.minutes
        val long = t0 + 6 * 60.minutes
        assertEquals(short + 1.minutes, signalAlarmAt(short, t0))
        assertEquals(long, signalAlarmAt(long, t0))
        // Exactly at the hour boundary the signal still keeps the wake lock.
        assertEquals(t0 + 61.minutes, signalAlarmAt(t0 + 60.minutes, t0))
        // Every signal of a workout gets its own alarm.
        val signals = listOf(
            WorkoutSignal(SignalKind.REST_END, "a", short),
            WorkoutSignal(SignalKind.ACTIVITY_PLAN, "b", long),
        )
        assertEquals(
            listOf(
                PlannedSignalAlarm(signals[0], short + 1.minutes),
                PlannedSignalAlarm(signals[1], long),
            ),
            signalAlarms(signals, t0),
        )
    }

    @Test
    fun alarmDeliversOnceUpToFifteenMinutesLate() {
        val at = t0 + 30.minutes
        assertFalse(alarmDelivers(at, at - 1.milliseconds, delivered = false))
        assertTrue(alarmDelivers(at, at, delivered = false))
        assertTrue(alarmDelivers(at, at + 15.minutes, delivered = false))
        assertFalse(alarmDelivers(at, at + 15.minutes + 1.milliseconds, delivered = false))
        assertFalse(alarmDelivers(at, at, delivered = true))
        assertFalse(alarmDelivers(at, at + 1.minutes, delivered = true))
    }

    @Test
    fun deliveredSignalSurvivesANewScheduleFromTheSameStore() {
        var saved = emptySet<WorkoutSignal>()
        val store = object : DeliveredSignalStore {
            override fun load(): Set<WorkoutSignal> = saved

            override fun save(signals: Set<WorkoutSignal>) {
                saved = signals
            }
        }
        val signal = WorkoutSignal(SignalKind.REST_END, "a", t0 + 10.minutes)
        val first = SignalSchedule(store = store)
        assertFalse(first.wasFired(signal))
        assertTrue(first.claimFired(signal))
        assertFalse(first.claimFired(signal))
        // A new schedule after process death still knows the signal was delivered.
        val second = SignalSchedule(store = store)
        assertTrue(second.wasFired(signal))
        assertFalse(second.claimFired(signal))
    }

    @Test
    fun deliveredSignalsRoundTripThroughTheFileFormat() {
        val signals = setOf(
            WorkoutSignal(SignalKind.REST_END, "a", t0 + 10.minutes),
            WorkoutSignal(SignalKind.TIMER_GOAL, null, t0 + 20.minutes),
            WorkoutSignal(SignalKind.ACTIVITY_PLAN, "b", t0 + 30.minutes),
        )
        assertEquals(signals, decodeDeliveredSignals(encodeDeliveredSignals(signals)))
        assertEquals(emptySet(), decodeDeliveredSignals(""))
        assertEquals(emptySet(), decodeDeliveredSignals("broken|line\nREST_END|not-a-long|null"))
    }
}
