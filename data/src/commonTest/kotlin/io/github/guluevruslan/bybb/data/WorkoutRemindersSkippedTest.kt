package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class WorkoutRemindersSkippedTest {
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

    @Test
    fun skippedDayHasNoNextReminderAndIsNotDue() {
        val thursday = date(2026, 1, 1)
        val weekly = program(
            "weekly",
            Schedule(
                Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
                Reminder.HourBefore,
            ),
            skippedDays = setOf(thursday),
        )
        assertEquals(
            instant("2026-01-08T09:00:00Z"),
            listOf(weekly).nextReminderAt(instant("2026-01-01T07:00:00Z"), utc),
        )
        assertTrue(
            listOf(weekly).remindersDue(
                instant("2025-12-31T12:00:00Z"),
                instant("2026-01-01T12:00:00Z"),
                utc,
            ).isEmpty(),
        )
    }

    @Test
    fun eveningBeforeReminderOfSkippedDayIsNotDue() {
        val monthly = program(
            "monthly",
            Schedule(Repeat.Monthly(setOf(1)), Reminder.DayBeforeAtTwenty),
            skippedDays = setOf(date(2026, 2, 1)),
        )
        assertTrue(
            listOf(monthly).remindersDue(
                instant("2026-01-31T00:00:00Z"),
                instant("2026-01-31T23:00:00Z"),
                utc,
            ).isEmpty(),
        )
        assertEquals(
            instant("2026-02-28T20:00:00Z"),
            listOf(monthly).nextReminderAt(instant("2026-01-31T12:00:00Z"), utc),
        )
        val due = listOf(monthly).remindersDue(
            instant("2026-02-27T00:00:00Z"),
            instant("2026-02-28T21:00:00Z"),
            utc,
        ).single()
        assertEquals(instant("2026-02-28T20:00:00Z"), due.at)
        assertEquals(date(2026, 3, 1), due.day)
    }

    @Test
    fun everyDaysSkippedTodayDoesNotRemindTodayOrTomorrow() {
        val every = program(
            "every",
            Schedule(Repeat.EveryDays(3, LocalTime(10, 0)), Reminder.HalfHourBefore),
            lastWorkout = date(2026, 1, 17),
            skippedDays = setOf(date(2026, 1, 20)),
        )
        assertEquals(
            instant("2026-01-23T09:30:00Z"),
            listOf(every).nextReminderAt(instant("2026-01-20T08:00:00Z"), utc),
        )
        assertTrue(
            listOf(every).remindersDue(
                instant("2026-01-20T00:00:00Z"),
                instant("2026-01-20T12:00:00Z"),
                utc,
            ).isEmpty(),
        )
        assertTrue(
            listOf(every).remindersDue(
                instant("2026-01-20T12:00:00Z"),
                instant("2026-01-21T12:00:00Z"),
                utc,
            ).isEmpty(),
        )
        assertEquals(
            instant("2026-01-23T09:30:00Z"),
            listOf(every).nextReminderAt(instant("2026-01-21T08:00:00Z"), utc),
        )
    }

    @Test
    fun overdueEveryDaysReminderWalksByStepsOverSkippedDay() {
        val every = program(
            "every",
            Schedule(Repeat.EveryDays(3, LocalTime(10, 0)), Reminder.HalfHourBefore),
            lastWorkout = date(2026, 1, 10),
            skippedDays = setOf(date(2026, 1, 20)),
        )
        assertEquals(
            instant("2026-01-23T09:30:00Z"),
            listOf(every).nextReminderAt(instant("2026-01-20T08:00:00Z"), utc),
        )
        assertTrue(
            listOf(every).remindersDue(
                instant("2026-01-20T08:00:00Z"),
                instant("2026-01-22T23:00:00Z"),
                utc,
            ).isEmpty(),
        )
    }
}
