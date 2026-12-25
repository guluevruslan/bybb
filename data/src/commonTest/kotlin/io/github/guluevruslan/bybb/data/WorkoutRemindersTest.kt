package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class WorkoutRemindersTest {
    private val utc = TimeZone.UTC
    private val berlin = TimeZone.of("Europe/Berlin")
    private val tokyo = TimeZone.of("Asia/Tokyo")

    private fun instant(text: String): Instant = Instant.parse(text)

    private fun date(year: Int, month: Int, day: Int) = LocalDate(year, month, day)

    private fun program(
        id: String,
        schedule: Schedule? = null,
        lastWorkout: LocalDate? = null,
    ) = Program(
        id = id,
        name = id,
        color = ProgramColor.MAIN.first(),
        schedule = schedule,
        items = emptyList(),
        lastWorkout = lastWorkout,
    )

    @Test
    fun nextReminderAtTakesTheEarliestReminderStrictlyAfterNow() {
        val weekly = program(
            "weekly",
            Schedule(
                Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
                Reminder.Before(60),
            ),
        )
        val daily = program(
            "daily",
            Schedule(Repeat.EveryDays(1, LocalTime(8, 0)), Reminder.Before(0)),
        )
        val programs = listOf(weekly, daily)
        // 2026-01-01 is Thursday.
        assertEquals(
            instant("2026-01-01T08:00:00Z"),
            programs.nextReminderAt(instant("2026-01-01T07:00:00Z"), utc),
        )
        // Exactly at the daily reminder the next one is the weekly at 09:00.
        assertEquals(
            instant("2026-01-01T09:00:00Z"),
            programs.nextReminderAt(instant("2026-01-01T08:00:00Z"), utc),
        )
        // After the weekly reminder the next one is the daily of the next day.
        assertEquals(
            instant("2026-01-02T08:00:00Z"),
            programs.nextReminderAt(instant("2026-01-01T09:00:00Z"), utc),
        )
        // The daily program alone.
        assertEquals(
            instant("2026-01-02T08:00:00Z"),
            listOf(daily).nextReminderAt(instant("2026-01-01T09:00:00Z"), utc),
        )
    }

    @Test
    fun remindersWithoutSchedulesOrWithReminderNoneGiveNothing() {
        val programs = listOf(
            program("none"),
            program("off", Schedule(Repeat.EveryDays(1, LocalTime(10, 0)), Reminder.None)),
        )
        assertNull(programs.nextReminderAt(instant("2026-01-01T00:00:00Z"), utc))
        assertTrue(
            programs.remindersDue(
                instant("2025-12-31T00:00:00Z"),
                instant("2026-01-02T00:00:00Z"),
                utc,
            ).isEmpty(),
        )
    }

    @Test
    fun remindersDueOrdersByAtThenByListOrder() {
        val first = program("first", Schedule(Repeat.EveryDays(1, LocalTime(9, 0)), Reminder.Before(0)))
        val second = program("second", Schedule(Repeat.EveryDays(1, LocalTime(8, 0)), Reminder.Before(0)))
        val third = program("third", Schedule(Repeat.EveryDays(1, LocalTime(9, 0)), Reminder.Before(0)))
        val due = listOf(first, second, third).remindersDue(
            instant("2026-01-01T00:00:00Z"),
            instant("2026-01-01T12:00:00Z"),
            utc,
        )
        assertEquals(listOf("second", "first", "third"), due.map { it.program.id })
        assertEquals(instant("2026-01-01T08:00:00Z"), due[0].at)
        assertEquals(instant("2026-01-01T09:00:00Z"), due[1].at)
        assertEquals(instant("2026-01-01T09:00:00Z"), due[2].at)
        assertEquals(date(2026, 1, 1), due[0].day)
        assertEquals(LocalTime(8, 0), due[0].time)
        assertEquals(LocalTime(9, 0), due[1].time)
    }

    @Test
    fun remindersDueIsStrictlyAfterAfterAndAtMostNow() {
        val programs = listOf(
            program("daily", Schedule(Repeat.EveryDays(1, LocalTime(10, 0)), Reminder.Before(0))),
        )
        assertTrue(
            programs.remindersDue(
                instant("2026-01-01T09:00:00Z"),
                instant("2026-01-01T09:59:00Z"),
                utc,
            ).isEmpty(),
            "A reminder after now is not due yet",
        )
        assertTrue(
            programs.remindersDue(
                instant("2026-01-01T10:00:00Z"),
                instant("2026-01-01T12:00:00Z"),
                utc,
            ).isEmpty(),
            "At exactly after the reminder is not due",
        )
        assertTrue(
            programs.remindersDue(
                instant("2026-01-01T10:00:00Z"),
                instant("2026-01-01T10:00:00Z"),
                utc,
            ).isEmpty(),
            "An empty window gives nothing",
        )
        val due = programs.remindersDue(
            instant("2026-01-01T09:00:00Z"),
            instant("2026-01-01T10:00:00Z"),
            utc,
        )
        assertEquals(instant("2026-01-01T10:00:00Z"), due.single().at)
    }

    @Test
    fun programDoneOnThePlannedDayHasNoReminder() {
        val thursday = date(2026, 1, 1)
        val weekly = program(
            "weekly",
            Schedule(
                Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
                Reminder.Before(60),
            ),
            lastWorkout = thursday,
        )
        // Thursday 1 January was done; its reminder at 09:00 gives nothing.
        assertTrue(
            listOf(weekly).remindersDue(
                instant("2025-12-31T12:00:00Z"),
                instant("2026-01-01T12:00:00Z"),
                utc,
            ).isEmpty(),
        )
        // And the next reminder is next Thursday.
        assertEquals(
            instant("2026-01-08T09:00:00Z"),
            listOf(weekly).nextReminderAt(instant("2026-01-01T08:00:00Z"), utc),
        )

        val monthly = program(
            "monthly",
            Schedule(Repeat.Monthly(setOf(1)), Reminder.At(LocalTime(20, 0))),
            lastWorkout = date(2026, 2, 1),
        )
        assertTrue(
            listOf(monthly).remindersDue(
                instant("2026-01-31T00:00:00Z"),
                instant("2026-02-01T23:00:00Z"),
                utc,
            ).isEmpty(),
        )
        assertTrue(monthly.isDoneOn(date(2026, 2, 1)))
        assertFalse(monthly.isDoneOn(date(2026, 1, 31)))
    }

    @Test
    fun missedEveryDaysDayRemindsTheLatestDay() {
        val missed = program(
            "missed",
            Schedule(Repeat.EveryDays(3, LocalTime(10, 0)), Reminder.Before(30)),
            lastWorkout = date(2026, 1, 1),
        )
        // Due 4 January. Not yet at 09:00.
        assertTrue(
            listOf(missed).remindersDue(
                instant("2026-01-01T12:00:00Z"),
                instant("2026-01-04T09:00:00Z"),
                utc,
            ).isEmpty(),
        )
        // At 10:00 the due reminder of 4 January is reported once.
        val due = listOf(missed).remindersDue(
            instant("2026-01-01T12:00:00Z"),
            instant("2026-01-04T10:00:00Z"),
            utc,
        )
        val reminder = due.single()
        assertEquals(instant("2026-01-04T09:30:00Z"), reminder.at)
        assertEquals(date(2026, 1, 4), reminder.day)
        assertEquals(LocalTime(10, 0), reminder.time)

        // The missed day shifts the plan: on 5 January the daily reminder is the latest.
        val later = listOf(missed).remindersDue(
            instant("2026-01-01T12:00:00Z"),
            instant("2026-01-05T12:00:00Z"),
            utc,
        )
        val latest = later.single()
        assertEquals(instant("2026-01-05T09:30:00Z"), latest.at)
        assertEquals(date(2026, 1, 5), latest.day)
    }

    @Test
    fun longGapGivesOnlyTheLatestReminder() {
        val daily = program(
            "daily",
            Schedule(Repeat.EveryDays(1, LocalTime(10, 0)), Reminder.Before(0)),
        )
        val due = listOf(daily).remindersDue(
            instant("2026-01-01T00:00:00Z"),
            instant("2026-01-15T12:00:00Z"),
            utc,
        )
        val reminder = due.single()
        assertEquals(instant("2026-01-15T10:00:00Z"), reminder.at)
        assertEquals(date(2026, 1, 15), reminder.day)
        assertEquals(LocalTime(10, 0), reminder.time)
    }

    @Test
    fun reminderBeforeStartOverMidnightKeepsThePlannedDay() {
        val schedule = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(0, 30))),
            Reminder.Before(60),
        )
        val program = program("night", schedule)
        // 1 January 2026 is Thursday; the reminder is on 31 December at 23:30.
        val due = listOf(program).remindersDue(
            instant("2025-12-30T00:00:00Z"),
            instant("2026-01-01T00:00:00Z"),
            utc,
        )
        val reminder = due.single()
        assertEquals(instant("2025-12-31T23:30:00Z"), reminder.at)
        assertEquals(date(2026, 1, 1), reminder.day)
        assertEquals(LocalTime(0, 30), reminder.time)
    }

    @Test
    fun springForwardGapDoesNotCrashLoopOrRemindTwice() {
        // Europe/Berlin switches to summer time on 2027-03-28: 02:00 becomes 03:00.
        val daily = program(
            "daily",
            Schedule(Repeat.EveryDays(1, LocalTime(2, 30)), Reminder.Before(0)),
        )
        // 02:30 does not exist that day; the reminder is shifted forward to 03:30 CEST.
        val next = listOf(daily).nextReminderAt(instant("2027-03-28T00:00:00Z"), berlin)
        assertEquals(instant("2027-03-28T01:30:00Z"), next)
        // After the shifted reminder the next one is on the next day at 02:30 CEST.
        assertEquals(
            instant("2027-03-29T00:30:00Z"),
            listOf(daily).nextReminderAt(instant("2027-03-28T01:30:00Z"), berlin),
        )

        assertTrue(
            listOf(daily).remindersDue(
                instant("2027-03-27T12:00:00Z"),
                instant("2027-03-28T01:00:00Z"),
                berlin,
            ).isEmpty(),
        )
        val due = listOf(daily).remindersDue(
            instant("2027-03-27T12:00:00Z"),
            instant("2027-03-28T12:00:00Z"),
            berlin,
        )
        val reminder = due.single()
        assertEquals(instant("2027-03-28T01:30:00Z"), reminder.at)
        assertEquals(date(2027, 3, 28), reminder.day)
        assertEquals(LocalTime(2, 30), reminder.time)
    }

    @Test
    fun fallBackOverlapRemindsOnlyOnce() {
        // Europe/Berlin switches back to winter time on 2027-10-31: 03:00 becomes 02:00,
        // so 02:30 exists twice.
        val daily = program(
            "daily",
            Schedule(Repeat.EveryDays(1, LocalTime(2, 30)), Reminder.Before(0)),
        )
        val all = listOf(daily)
        val first = all.remindersDue(
            instant("2027-10-30T12:00:00Z"),
            instant("2027-10-31T00:30:00Z"),
            berlin,
        )
        val second = all.remindersDue(
            instant("2027-10-31T00:30:00Z"),
            instant("2027-10-31T23:00:00Z"),
            berlin,
        )
        assertEquals(1, first.size + second.size, "The repeated hour must remind once")
        val reminder = (first + second).single()
        assertEquals(
            instant("2027-10-31T00:30:00Z"),
            reminder.at,
            "The earlier of the two instants is used",
        )
        assertEquals(date(2027, 10, 31), reminder.day)
        assertEquals(LocalTime(2, 30), reminder.time)

        // The next reminder after the repeated time is the next day at 02:30 CET.
        assertEquals(
            instant("2027-11-01T01:30:00Z"),
            all.nextReminderAt(instant("2027-10-31T00:30:00Z"), berlin),
        )
    }

    @Test
    fun anotherTimeZoneShiftsTheInstantAndTheDayBoundary() {
        val schedule = Schedule(Repeat.EveryDays(1, LocalTime(22, 0)), Reminder.Before(0))
        val program = program("tokyo", schedule)
        val programs = listOf(program)
        // 22:00 in Tokyo is 13:00 UTC of the same date.
        assertEquals(
            instant("2026-01-01T13:00:00Z"),
            programs.nextReminderAt(instant("2026-01-01T12:00:00Z"), tokyo),
        )
        assertEquals(
            instant("2026-01-02T13:00:00Z"),
            programs.nextReminderAt(instant("2026-01-01T13:00:00Z"), tokyo),
        )
        val due = programs.remindersDue(
            instant("2026-01-01T12:00:00Z"),
            instant("2026-01-01T13:00:00Z"),
            tokyo,
        )
        val reminder = due.single()
        assertEquals(instant("2026-01-01T13:00:00Z"), reminder.at)
        assertEquals(date(2026, 1, 1), reminder.day)
        assertEquals(LocalTime(22, 0), reminder.time)

        // In UTC the same schedule reminds at 22:00 UTC, a different time.
        assertEquals(
            instant("2026-01-01T22:00:00Z"),
            programs.nextReminderAt(instant("2026-01-01T12:00:00Z"), utc),
        )
    }
}
