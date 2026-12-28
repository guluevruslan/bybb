package io.github.guluevruslan.bybb.data.reminder

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.schedule.WorkoutSnooze
import io.github.guluevruslan.bybb.core.schedule.timeOn
import io.github.guluevruslan.bybb.data.Program
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class ReminderPlannerTest {
    private val utc = TimeZone.UTC

    private fun instant(text: String): Instant = Instant.parse(text)

    private fun date(year: Int, month: Int, day: Int) = LocalDate(year, month, day)

    private fun program(
        id: String,
        schedule: Schedule? = null,
        lastWorkout: LocalDate? = null,
        skippedDays: Set<LocalDate> = emptySet(),
    ) = Program(
        id = id,
        name = id,
        color = ProgramColor.MAIN.first(),
        schedule = schedule,
        items = emptyList(),
        lastWorkout = lastWorkout,
        skippedDays = skippedDays,
    )

    private fun daily(time: LocalTime, reminder: Reminder = Reminder.Before(0)) =
        Schedule(Repeat.EveryDays(1, time), reminder)

    @Test
    fun dueIsEmptyWithoutCheckTimeWhileWorkoutRunsOrWhenClockMovedBack() {
        val schedule = daily(LocalTime(20, 0))
        val training = program("p", schedule)
        val now = instant("2026-01-02T20:00:00Z")

        assertTrue(
            ReminderPlanner.due(
                programs = listOf(training),
                known = null,
                checkedAt = null,
                now = now,
                zone = utc,
                workoutRunning = false,
            ).isEmpty(),
        )
        assertTrue(
            ReminderPlanner.due(
                programs = listOf(training),
                known = null,
                checkedAt = instant("2026-01-02T19:00:00Z"),
                now = now,
                zone = utc,
                workoutRunning = true,
            ).isEmpty(),
        )
        assertTrue(
            ReminderPlanner.due(
                programs = listOf(training),
                known = null,
                checkedAt = instant("2026-01-02T21:00:00Z"),
                now = now,
                zone = utc,
                workoutRunning = false,
            ).isEmpty(),
        )
    }

    @Test
    fun dueShowsRemindersSinceLastCheck() {
        val schedule = daily(LocalTime(20, 0))
        val training = program("p", schedule)
        val now = instant("2026-01-02T20:05:00Z")
        val due = ReminderPlanner.due(
            programs = listOf(training),
            known = null,
            checkedAt = instant("2026-01-02T19:00:00Z"),
            now = now,
            zone = utc,
            workoutRunning = false,
        )
        assertEquals(1, due.size)
        assertEquals("p", due.single().program.id)
        assertEquals(instant("2026-01-02T20:00:00Z"), due.single().at)
        assertEquals(date(2026, 1, 2), due.single().day)
        assertEquals(LocalTime(20, 0), due.single().time)
    }

    @Test
    fun dueLooksBackAtMostThreeHours() {
        val training = program("p", daily(LocalTime(8, 0)))
        val now = instant("2026-01-02T11:30:00Z")

        // The reminder at 08:00 is 3.5 hours back.
        assertTrue(
            ReminderPlanner.due(
                programs = listOf(training),
                known = null,
                checkedAt = instant("2026-01-01T10:00:00Z"),
                now = now,
                zone = utc,
                workoutRunning = false,
            ).isEmpty(),
        )
        // Less than three hours back is inside the window.
        val due = ReminderPlanner.due(
            programs = listOf(training),
            known = null,
            checkedAt = instant("2026-01-01T10:00:00Z"),
            now = instant("2026-01-02T10:59:00Z"),
            zone = utc,
            workoutRunning = false,
        )
        assertEquals(listOf(instant("2026-01-02T08:00:00Z")), due.map { it.at })
    }

    @Test
    fun dueSkipsNewAndChangedSchedules() {
        val now = instant("2026-01-02T12:00:00Z")
        val checkedAt = instant("2026-01-02T10:00:00Z")
        val planned = program("p", daily(LocalTime(11, 30)))
        val before = program("p", Schedule(Repeat.EveryDays(1, LocalTime(11, 30)), Reminder.None))

        // A new process knows nothing of the last check.
        assertEquals(
            1,
            ReminderPlanner.due(
                programs = listOf(planned),
                known = null,
                checkedAt = checkedAt,
                now = now,
                zone = utc,
                workoutRunning = false,
            ).size,
        )
        // The schedule was changed after the reminder time had passed.
        assertTrue(
            ReminderPlanner.due(
                programs = listOf(planned),
                known = listOf(before),
                checkedAt = checkedAt,
                now = now,
                zone = utc,
                workoutRunning = false,
            ).isEmpty(),
        )
        // A program that did not exist at the last check.
        assertTrue(
            ReminderPlanner.due(
                programs = listOf(planned),
                known = emptyList(),
                checkedAt = checkedAt,
                now = now,
                zone = utc,
                workoutRunning = false,
            ).isEmpty(),
        )
    }

    @Test
    fun lateReminderStillShownWhenAnotherProgramChanges() {
        val unchanged = program("a", daily(LocalTime(20, 0)))
        val changed = program("b", daily(LocalTime(19, 30)))
        val changedBefore = program("b", Schedule(Repeat.EveryDays(1, LocalTime(21, 0)), Reminder.None))
        val due = ReminderPlanner.due(
            programs = listOf(unchanged, changed),
            known = listOf(unchanged, changedBefore),
            checkedAt = instant("2026-01-02T19:00:00Z"),
            now = instant("2026-01-02T20:05:00Z"),
            zone = utc,
            workoutRunning = false,
        )
        assertEquals(listOf("a"), due.map { it.program.id })
    }

    @Test
    fun lateReminderStillShownWhenLastWorkoutChangesButScheduleDoesNot() {
        val schedule = daily(LocalTime(20, 0))
        val before = program("a", schedule, lastWorkout = date(2025, 12, 30))
        val after = program("a", schedule, lastWorkout = date(2026, 1, 1))
        val due = ReminderPlanner.due(
            programs = listOf(after),
            known = listOf(before),
            checkedAt = instant("2026-01-02T19:00:00Z"),
            now = instant("2026-01-02T20:05:00Z"),
            zone = utc,
            workoutRunning = false,
        )
        assertEquals(listOf("a"), due.map { it.program.id })

        // Done on the planned day: no reminder.
        val done = program("a", schedule, lastWorkout = date(2026, 1, 2))
        assertTrue(
            ReminderPlanner.due(
                programs = listOf(done),
                known = listOf(before),
                checkedAt = instant("2026-01-02T19:00:00Z"),
                now = instant("2026-01-02T20:05:00Z"),
                zone = utc,
                workoutRunning = false,
            ).isEmpty(),
        )
    }

    @Test
    fun splitSnoozesKeepsWaitingAndRecentDueOnly() {
        val day = date(2026, 1, 2)
        val schedule = daily(LocalTime(20, 0))
        val programs = listOf(
            program("waiting", schedule),
            program("due", schedule),
            program("edge", schedule),
            program("now", schedule),
            program("old", schedule),
            program("done", schedule, lastWorkout = day),
        )
        val now = instant("2026-01-02T20:00:00Z")
        val snoozes = listOf(
            WorkoutSnooze("waiting", day, now + 30.minutes),
            WorkoutSnooze("due", day, now - 1.minutes),
            WorkoutSnooze("edge", day, now - 3.hours),
            WorkoutSnooze("now", day, now),
            WorkoutSnooze("old", day, now - 3.hours - 1.minutes),
            WorkoutSnooze("missing", day, now - 1.minutes),
            WorkoutSnooze("done", day, now - 1.minutes),
        )

        val split = ReminderPlanner.splitSnoozes(snoozes, programs, now)
        assertEquals(listOf("waiting"), split.waiting.map { it.programId })
        assertEquals(listOf("due", "edge", "now"), split.due.map { it.programId })
    }

    @Test
    fun snoozedIsWantedOnlyWhileProgramExistsNotDoneAndNoWorkoutRuns() {
        val schedule = daily(LocalTime(20, 0))
        val day = date(2026, 1, 2)
        val programs = listOf(
            program("p", schedule),
            program("done", schedule, lastWorkout = day),
        )
        val now = instant("2026-01-02T20:15:00Z")

        val wanted = ReminderPlanner.snoozed(
            programs = programs,
            programId = "p",
            day = day,
            now = now,
            workoutRunning = false,
        )
        assertNotNull(wanted)
        assertEquals(day, wanted.day)
        assertEquals(LocalTime(20, 0), wanted.time)

        assertNull(
            ReminderPlanner.snoozed(
                programs = programs,
                programId = "missing",
                day = day,
                now = now,
                workoutRunning = false,
            ),
        )
        assertNull(
            ReminderPlanner.snoozed(
                programs = programs,
                programId = "done",
                day = day,
                now = now,
                workoutRunning = false,
            ),
        )
        assertNull(
            ReminderPlanner.snoozed(
                programs = programs,
                programId = "p",
                day = day,
                now = now,
                workoutRunning = true,
            ),
        )
    }

    @Test
    fun splitSnoozesDropsSkippedDaysAndProgramsWithoutSchedule() {
        val day = date(2026, 1, 2)
        val schedule = daily(LocalTime(20, 0))
        val now = instant("2026-01-02T20:00:00Z")
        val programs = listOf(
            program("ok", schedule),
            program("skipped", schedule, skippedDays = setOf(day)),
            program("noSchedule", schedule = null),
        )
        val snoozes = listOf(
            WorkoutSnooze("ok", day, now + 30.minutes),
            WorkoutSnooze("skipped", day, now + 30.minutes),
            WorkoutSnooze("noSchedule", day, now - 1.minutes),
        )
        val split = ReminderPlanner.splitSnoozes(snoozes, programs, now)
        assertEquals(listOf("ok"), split.waiting.map { it.programId })
        assertTrue(split.due.isEmpty())
    }

    @Test
    fun snoozedIsDroppedForSkippedDayAndNoSchedule() {
        val day = date(2026, 1, 2)
        val schedule = daily(LocalTime(20, 0))
        val programs = listOf(
            program("ok", schedule),
            program("skipped", schedule, skippedDays = setOf(day)),
            program("noSchedule", schedule = null),
        )
        val now = instant("2026-01-02T20:15:00Z")
        val wanted = ReminderPlanner.snoozed(
            programs = programs,
            programId = "ok",
            day = day,
            now = now,
            workoutRunning = false,
        )
        assertNotNull(wanted)
        assertNull(
            ReminderPlanner.snoozed(
                programs = programs,
                programId = "skipped",
                day = day,
                now = now,
                workoutRunning = false,
            ),
        )
        assertNull(
            ReminderPlanner.snoozed(
                programs = programs,
                programId = "noSchedule",
                day = day,
                now = now,
                workoutRunning = false,
            ),
        )
    }

    @Test
    fun staleShownRemindersTakeBackGoneDoneSkippedAndSwitchedOff() {
        val day = date(2026, 1, 2)
        val schedule = daily(LocalTime(20, 0))
        val programs = listOf(
            program("ok", schedule),
            program("done", schedule, lastWorkout = day),
            program("skipped", schedule, skippedDays = setOf(day)),
            program("noSchedule", schedule = null),
        )
        val shown = listOf(
            ShownWorkoutReminder("ok", day),
            ShownWorkoutReminder("gone", day),
            ShownWorkoutReminder("done", day),
            ShownWorkoutReminder("skipped", day),
            ShownWorkoutReminder("noSchedule", day),
        )
        assertEquals(
            listOf("gone", "done", "skipped", "noSchedule"),
            ReminderPlanner.staleShownReminders(shown, programs, enabled = true),
        )
        assertEquals(
            listOf("ok", "gone", "done", "skipped", "noSchedule"),
            ReminderPlanner.staleShownReminders(shown, programs, enabled = false),
        )
        // Without a known day an existing program with a schedule keeps its reminder.
        assertEquals(
            emptyList<String>(),
            ReminderPlanner.staleShownReminders(
                listOf(ShownWorkoutReminder("ok", null)),
                programs,
                enabled = true,
            ),
        )
    }

    @Test
    fun switchedOffWorkoutRemindersGiveNothing() {
        val training = program("p", daily(LocalTime(20, 0)))
        val due = ReminderPlanner.due(
            programs = listOf(training),
            known = null,
            checkedAt = instant("2026-01-02T19:00:00Z"),
            now = instant("2026-01-02T20:05:00Z"),
            zone = utc,
            workoutRunning = false,
            enabled = false,
        )
        assertTrue(due.isEmpty())
    }

    @Test
    fun titleKindsForTodayTomorrowOverdueAndPassedTime() {
        val now = instant("2026-01-02T12:00:00Z")
        val today = date(2026, 1, 2)
        val tomorrow = date(2026, 1, 3)

        assertEquals(
            ReminderTitle.TODAY_AT_TIME,
            ReminderPlanner.title(today, LocalTime(20, 0), now, utc),
        )
        assertEquals(
            ReminderTitle.TODAY,
            ReminderPlanner.title(today, null, now, utc),
        )
        assertEquals(
            ReminderTitle.TOMORROW_AT_TIME,
            ReminderPlanner.title(tomorrow, LocalTime(20, 0), now, utc),
        )
        assertEquals(
            ReminderTitle.TOMORROW,
            ReminderPlanner.title(tomorrow, null, now, utc),
        )
        // The time of today has passed.
        assertEquals(
            ReminderTitle.NOW,
            ReminderPlanner.title(today, LocalTime(11, 0), now, utc),
        )
        // Exactly the planned time has just come, not passed yet.
        assertEquals(
            ReminderTitle.TODAY_AT_TIME,
            ReminderPlanner.title(today, LocalTime(12, 0), now, utc),
        )
        // A snoozed reminder whose day is over after midnight.
        assertEquals(
            ReminderTitle.NOW,
            ReminderPlanner.title(date(2026, 1, 1), LocalTime(20, 0), now, utc),
        )
        // A weekly day-only schedule has no time.
        val dayOnly = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.FRIDAY to null)),
            Reminder.At(LocalTime(9, 0)),
        )
        assertEquals(null, dayOnly.timeOn(today))
    }
}
