package io.github.guluevruslan.bybb.app.signal

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.SignalKind
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSignal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class SignalScheduleTest {
    private val t0 = Instant.parse("2026-12-24T18:00:00Z")

    private fun item(
        id: String,
        done: Boolean = false,
        timer: SetTimer? = null,
        plannedMinutes: Int? = null,
        activity: ActivityTimer = ActivityTimer(),
    ) = WorkoutItem(
        id = id,
        exerciseId = "e-$id",
        restSeconds = 60,
        weightStepGrams = 2500,
        prepSeconds = 5,
        plannedMinutes = plannedMinutes,
        done = done,
        sets = emptyList(),
        last = null,
        timer = timer,
        activity = activity,
    )

    private fun workout(
        items: List<WorkoutItem>,
        rest: RestTimer = RestTimer(),
        lastLoggedItemId: String? = null,
    ) = Workout(
        id = "w1",
        programId = "p1",
        name = "Push",
        color = ProgramColor.MAIN.first(),
        startedAt = t0,
        note = "",
        rest = rest,
        items = items,
        lastLoggedItemId = lastLoggedItemId,
    )

    @Test
    fun nextFollowsTheOrderAndSkipsFiredSignals() {
        val rest = RestTimer(t0 + 60.seconds)
        val timer = SetTimer(30, null, false, t0)
        val w = workout(
            items = listOf(item("a", timer = timer)),
            rest = rest,
            lastLoggedItemId = "a",
        )
        val schedule = SignalSchedule()
        val restEnd = WorkoutSignal(SignalKind.REST_END, "a", t0 + 60.seconds)
        val timerGoal = WorkoutSignal(SignalKind.TIMER_GOAL, "a", t0 + 30.seconds)

        assertEquals(timerGoal, schedule.next(w, t0))
        assertFalse(schedule.wasFired(timerGoal))
        schedule.markFired(timerGoal)
        assertTrue(schedule.wasFired(timerGoal))
        assertEquals(restEnd, schedule.next(w, t0))
        // The flow delivers the same workout again: a fired signal stays fired.
        assertEquals(restEnd, schedule.next(w, t0))
        schedule.markFired(restEnd)
        assertNull(schedule.next(w, t0))
    }

    @Test
    fun signalSignalsOnlyWithinTheLateWindow() {
        val rest = RestTimer(t0 + 60.seconds)
        val w = workout(listOf(item("a")), rest = rest, lastLoggedItemId = "a")
        val signal = WorkoutSignal(SignalKind.REST_END, "a", t0 + 60.seconds)
        val schedule = SignalSchedule()

        // A signal at its instant is not late.
        assertEquals(signal, schedule.next(w, t0 + 60.seconds))
        assertFalse(schedule.isLate(signal, t0 + 60.seconds))
        // Exactly 60 seconds late is still not late.
        assertEquals(signal, schedule.next(w, t0 + 120.seconds))
        assertFalse(schedule.isLate(signal, t0 + 120.seconds))
        // More than 60 seconds late it is neither late-checked nor pending.
        assertTrue(schedule.isLate(signal, t0 + 120.seconds + 1.milliseconds))
        assertNull(schedule.next(w, t0 + 120.seconds + 1.milliseconds))
    }

    @Test
    fun newRestOrTimerBeganCatchesOnlyNewOnes() {
        val schedule = SignalSchedule()
        val base = workout(listOf(item("a")))
        val rest = base.copy(rest = RestTimer(t0 + 60.seconds))
        assertTrue(schedule.newRestOrTimerBegan(base, rest, t0))
        // Extending a running rest is not a new rest.
        val extended = rest.copy(rest = RestTimer(t0 + 90.seconds))
        assertFalse(schedule.newRestOrTimerBegan(rest, extended, t0 + 10.seconds))
        // Once the old rest is over, a new one is new.
        val nextRest = rest.copy(rest = RestTimer(t0 + 30.seconds))
        assertTrue(schedule.newRestOrTimerBegan(rest, nextRest, t0 + 90.seconds))

        val timer = base.copy(items = listOf(item("a", timer = SetTimer(30, null, false, t0))))
        assertTrue(schedule.newRestOrTimerBegan(base, timer, t0))
        assertFalse(schedule.newRestOrTimerBegan(timer, timer, t0))
        val moved = timer.copy(items = listOf(item("a", timer = SetTimer(30, null, false, t0 + 5.seconds))))
        assertTrue(schedule.newRestOrTimerBegan(timer, moved, t0 + 5.seconds))

        val activity = base.copy(items = listOf(item("a", plannedMinutes = 30, activity = ActivityTimer(0, t0))))
        assertTrue(schedule.newRestOrTimerBegan(base, activity, t0))
        assertFalse(schedule.newRestOrTimerBegan(activity, activity, t0))
        val paused = activity.copy(
            items = listOf(item("a", plannedMinutes = 30, activity = ActivityTimer(10))),
        )
        assertFalse(schedule.newRestOrTimerBegan(activity, paused, t0 + 10.seconds))
        val continued = paused.copy(
            items = listOf(item("a", plannedMinutes = 30, activity = ActivityTimer(10, t0 + 10.seconds))),
        )
        assertTrue(schedule.newRestOrTimerBegan(paused, continued, t0 + 10.seconds))
        // With no previous workout nothing can be called new.
        assertFalse(schedule.newRestOrTimerBegan(null, rest, t0))
    }

    @Test
    fun aFiredRestEndIsNotFiredAgainAfterTheServiceRestarts() {
        val schedule = SignalSchedule()
        val restWorkout = workout(
            listOf(item("a")),
            rest = RestTimer(t0 + 60.seconds),
            lastLoggedItemId = "a",
        )
        val restSignal = WorkoutSignal(SignalKind.REST_END, "a", t0 + 60.seconds)
        assertEquals(restSignal, schedule.next(restWorkout, t0 + 60.seconds))
        schedule.markFired(restSignal)
        assertNull(schedule.next(restWorkout, t0 + 60.seconds))

        // The service stopped; ten seconds later a new one starts with a set timer.
        val later = t0 + 70.seconds
        val timerWorkout = workout(
            listOf(item("a", timer = SetTimer(30, null, false, later))),
            rest = RestTimer(),
            lastLoggedItemId = "a",
        )
        assertEquals(
            WorkoutSignal(SignalKind.TIMER_GOAL, "a", later + 30.seconds),
            schedule.next(timerWorkout, later),
        )
        assertTrue(schedule.wasFired(restSignal))
    }

    @Test
    fun firedSignalsOlderThanTheWindowAreDropped() {
        val schedule = SignalSchedule()
        val signal = WorkoutSignal(SignalKind.REST_END, "a", t0)
        schedule.markFired(signal)
        assertEquals(1, schedule.firedCount)
        val empty = workout(emptyList())
        // The pending window stays one minute, but a delivered signal must stay
        // remembered while a late alarm could still come: 15 minutes plus one.
        assertNull(schedule.next(empty, t0 + 60.seconds))
        assertEquals(1, schedule.firedCount)
        assertNull(schedule.next(empty, t0 + 16.minutes))
        assertEquals(1, schedule.firedCount)
        assertNull(schedule.next(empty, t0 + 16.minutes + 1.milliseconds))
        assertEquals(0, schedule.firedCount)
    }

    @Test
    fun aDeliveredSignalIsNotForgottenBeforeALateAlarmCouldCome() {
        var saved = emptySet<WorkoutSignal>()
        val store = object : DeliveredSignalStore {
            override fun load(): Set<WorkoutSignal> = saved

            override fun save(signals: Set<WorkoutSignal>) {
                saved = signals
            }
        }
        val restAt = t0 + 60.seconds
        val signal = WorkoutSignal(SignalKind.REST_END, "a", restAt)
        val w = workout(listOf(item("a")), rest = RestTimer(restAt), lastLoggedItemId = "a")
        val service = SignalSchedule(store = store)
        assertTrue(service.claimFired(signal))

        // The process dies; a restarted service runs pending() 61 seconds later.
        val restarted = SignalSchedule(store = store)
        assertNull(restarted.next(w, restAt + 61.seconds))
        assertTrue(restarted.wasFired(signal))
        assertEquals(1, restarted.firedCount)

        // The alarm comes up to fifteen minutes late and must not deliver it again.
        val alarmNow = restAt + 10.minutes
        assertFalse(alarmDelivers(signal.at, alarmNow, restarted.wasFired(signal)))
        assertFalse(restarted.claimFired(signal))
        assertEquals(1, restarted.firedCount)
    }

    @Test
    fun switchedOffDuringWorkoutSignalsArePending() {
        val rest = RestTimer(t0 + 60.seconds)
        val w = workout(listOf(item("a")), rest = rest, lastLoggedItemId = "a")
        val schedule = SignalSchedule()
        assertTrue(schedule.pending(w, t0, enabled = false).isEmpty())
        assertNull(schedule.next(w, t0, enabled = false))
        assertEquals(
            WorkoutSignal(SignalKind.REST_END, "a", t0 + 60.seconds),
            schedule.next(w, t0, enabled = true),
        )
    }

    @Test
    fun trackNewRestOrTimerKeepsThePreviousWorkoutAcrossRestarts() {
        val schedule = SignalSchedule()
        val base = workout(listOf(item("a")), lastLoggedItemId = "a")
        assertFalse(schedule.trackNewRestOrTimer(base, t0))
        // A new rest starts: true once.
        val resting = base.copy(rest = RestTimer(t0 + 60.seconds))
        assertTrue(schedule.trackNewRestOrTimer(resting, t0))
        assertFalse(schedule.trackNewRestOrTimer(resting, t0))
        // The same rest is delivered again after a restart of the loop.
        assertFalse(schedule.trackNewRestOrTimer(resting, t0 + 10.seconds))
        // A timer starts on the item: true.
        val timed = resting.copy(
            items = listOf(item("a", timer = SetTimer(30, null, false, t0 + 60.seconds))),
        )
        assertTrue(schedule.trackNewRestOrTimer(timed, t0 + 60.seconds))
        assertFalse(schedule.trackNewRestOrTimer(timed, t0 + 60.seconds))
        schedule.forgetWorkout()
        assertFalse(schedule.trackNewRestOrTimer(timed, t0 + 60.seconds))
    }
}
