package io.github.guluevruslan.bybb.core.schedule

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ScheduleSkippedDaysTest {
    private fun date(year: Int, month: Int, day: Int) = LocalDate(year, month, day)

    private fun dateTime(year: Int, month: Int, day: Int, hour: Int, minute: Int) =
        LocalDateTime(date(year, month, day), LocalTime(hour, minute))

    @Test
    fun weeklySkipsTodayFutureAndPastDays() {
        val schedule = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.MONDAY to null, DayOfWeek.THURSDAY to null)),
        )
        // 1 January 2026 is a Thursday.
        val today = date(2026, 1, 1)
        assertEquals(date(2026, 1, 5), nextDay(schedule, today, null, setOf(today)))
        assertEquals(today, nextDay(schedule, today, null, setOf(date(2026, 1, 5))))
        assertEquals(today, nextDay(schedule, today, null, setOf(date(2025, 12, 29))))
        assertEquals(
            listOf(today, date(2026, 1, 8), date(2026, 1, 12), date(2026, 1, 15)),
            plannedDays(
                schedule,
                date(2025, 12, 1),
                date(2026, 1, 15),
                today,
                null,
                setOf(date(2026, 1, 5)),
            ),
        )
        // A skipped day before today is not planned any more.
        assertEquals(
            listOf(date(2026, 1, 5), date(2026, 1, 8)),
            plannedDays(
                schedule,
                date(2026, 1, 1),
                date(2026, 1, 8),
                date(2026, 1, 2),
                null,
                setOf(today),
            ),
        )
    }

    @Test
    fun monthlySkipsTodayFutureAndPastDays() {
        val schedule = Schedule(Repeat.Monthly(setOf(1, 15)))
        val today = date(2026, 1, 1)
        assertEquals(date(2026, 1, 15), nextDay(schedule, today, null, setOf(today)))
        assertEquals(today, nextDay(schedule, today, null, setOf(date(2026, 1, 15))))
        assertEquals(today, nextDay(schedule, today, null, setOf(date(2025, 12, 15))))
        assertEquals(
            listOf(today, date(2026, 2, 1), date(2026, 2, 15)),
            plannedDays(
                schedule,
                date(2026, 1, 1),
                date(2026, 2, 15),
                today,
                null,
                setOf(date(2026, 1, 15)),
            ),
        )
    }

    @Test
    fun everyDaysUsesLatestSkippedDayAndSkipsFutureDays() {
        val three = Schedule(Repeat.EveryDays(3))
        val today = date(2026, 1, 20)
        // Today skipped: the count starts anew today, and tomorrow it is not overdue.
        assertEquals(date(2026, 1, 23), nextDay(three, today, date(2026, 1, 17), setOf(today)))
        assertEquals(
            date(2026, 1, 23),
            nextDay(three, date(2026, 1, 21), date(2026, 1, 17), setOf(today)),
        )
        // No workout and today skipped: today + n.
        assertEquals(date(2026, 1, 23), nextDay(three, today, null, setOf(today)))
        // A past skipped day later than the last workout starts the count.
        assertEquals(
            date(2026, 1, 21),
            nextDay(three, today, date(2026, 1, 17), setOf(date(2026, 1, 18))),
        )
        // A future skipped day is left out, the following days keep their places.
        assertEquals(
            date(2026, 1, 23),
            nextDay(three, date(2026, 1, 18), date(2026, 1, 17), setOf(date(2026, 1, 20))),
        )
        assertEquals(
            listOf(date(2026, 1, 23), date(2026, 1, 26), date(2026, 1, 29)),
            plannedDays(
                three,
                date(2026, 1, 18),
                date(2026, 1, 31),
                date(2026, 1, 18),
                date(2026, 1, 17),
                setOf(date(2026, 1, 20)),
            ),
        )
    }

    @Test
    fun everyDaysAfterSkippingTodayAndTomorrow() {
        val three = Schedule(Repeat.EveryDays(3))
        val today = date(2026, 1, 20)
        val skipped = setOf(date(2026, 1, 20), date(2026, 1, 21))
        assertEquals(date(2026, 1, 23), nextDay(three, today, null, skipped))
        assertEquals(date(2026, 1, 24), nextDay(three, date(2026, 1, 21), null, skipped))
        assertEquals(date(2026, 1, 24), nextDay(three, date(2026, 1, 22), null, skipped))
        assertEquals(date(2026, 1, 24), nextDay(three, date(2026, 1, 23), null, skipped))
        assertEquals(
            listOf(date(2026, 1, 23), date(2026, 1, 26), date(2026, 1, 29)),
            plannedDays(
                three,
                date(2026, 1, 20),
                date(2026, 1, 31),
                today,
                null,
                skipped,
            ),
        )
    }

    @Test
    fun severalSkippedDaysInARow() {
        val weekly = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.MONDAY to null, DayOfWeek.THURSDAY to null)),
        )
        val today = date(2026, 1, 1)
        val skipped = setOf(today, date(2026, 1, 5), date(2026, 1, 8), date(2026, 1, 12))
        assertEquals(date(2026, 1, 15), nextDay(weekly, today, null, skipped))
        assertEquals(
            listOf(date(2026, 1, 15), date(2026, 1, 19)),
            plannedDays(weekly, today, date(2026, 1, 19), today, null, skipped),
        )

        val monthly = Schedule(Repeat.Monthly(setOf(1, 15)))
        assertEquals(
            date(2026, 2, 15),
            nextDay(
                monthly,
                date(2026, 1, 1),
                null,
                setOf(date(2026, 1, 1), date(2026, 1, 15), date(2026, 2, 1)),
            ),
        )

        val two = Schedule(Repeat.EveryDays(2))
        assertEquals(
            date(2026, 1, 26),
            nextDay(
                two,
                date(2026, 1, 20),
                date(2026, 1, 18),
                setOf(date(2026, 1, 20), date(2026, 1, 22), date(2026, 1, 24)),
            ),
        )
    }

    @Test
    fun manySkippedDaysStillTerminate() {
        val start = date(2026, 1, 1)
        val many = (0 until 800).map { start + DatePeriod(days = it) }.toSet()

        val weekly = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
            Reminder.HourBefore,
        )
        val next = nextDay(weekly, start, null, many)
        assertTrue(next !in many)
        assertEquals(DayOfWeek.THURSDAY, next.dayOfWeek)

        val reminder = nextPlannedReminder(weekly, dateTime(2026, 1, 1, 8, 0), null, many)
        assertNotNull(reminder)
        assertTrue(reminder.day !in many)
        assertEquals(DayOfWeek.THURSDAY, reminder.day.dayOfWeek)

        val monthly = Schedule(Repeat.Monthly(setOf(1)))
        val nextMonthly = nextDay(monthly, start, null, many)
        assertTrue(nextMonthly !in many)
        assertEquals(1, nextMonthly.day)
    }

    @Test
    fun reminderBeforeStartSkipsDay() {
        val schedule = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
            Reminder.HourBefore,
        )
        val thursday = date(2026, 1, 1)
        assertEquals(
            dateTime(2026, 1, 8, 9, 0),
            nextReminder(schedule, dateTime(2026, 1, 1, 8, 0), null, setOf(thursday)),
        )
        assertEquals(
            dateTime(2026, 1, 8, 9, 0),
            nextReminder(schedule, dateTime(2026, 1, 1, 9, 0), null, setOf(thursday)),
        )
    }

    @Test
    fun reminderAtTimeSkipsDay() {
        val schedule = Schedule(Repeat.Monthly(setOf(1), LocalTime(9, 0)), Reminder.AtStart)
        assertEquals(
            dateTime(2026, 2, 1, 9, 0),
            nextReminder(schedule, dateTime(2026, 1, 1, 8, 0), null, setOf(date(2026, 1, 1))),
        )
    }

    @Test
    fun reminderOnTheEveningBeforeSkipsSkippedPlannedDay() {
        val schedule = Schedule(Repeat.Monthly(setOf(1)), Reminder.DayBeforeAtTwenty)
        val skipped = date(2026, 2, 1)
        assertEquals(
            PlannedReminder(dateTime(2026, 2, 28, 20, 0), date(2026, 3, 1)),
            nextPlannedReminder(
                schedule,
                dateTime(2026, 1, 31, 12, 0),
                null,
                setOf(skipped),
            ),
        )
        assertEquals(
            dateTime(2026, 2, 28, 20, 0),
            nextReminder(schedule, dateTime(2026, 1, 31, 19, 0), null, setOf(skipped)),
        )

        val night = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(0, 30))),
            Reminder.HourBefore,
        )
        val thursday = date(2026, 1, 1)
        assertEquals(
            dateTime(2026, 1, 7, 23, 30),
            nextReminder(night, dateTime(2025, 12, 31, 22, 0), null, setOf(thursday)),
        )
    }

    @Test
    fun everyDaysReminderSkipsToday() {
        val schedule = Schedule(
            Repeat.EveryDays(3, LocalTime(10, 0)),
            Reminder.HalfHourBefore,
        )
        assertEquals(
            dateTime(2026, 1, 23, 9, 30),
            nextReminder(
                schedule,
                dateTime(2026, 1, 20, 8, 0),
                date(2026, 1, 17),
                setOf(date(2026, 1, 20)),
            ),
        )
    }

    @Test
    fun overdueEveryDaysReminderMovesByStepsOverSkippedDay() {
        val schedule = Schedule(
            Repeat.EveryDays(3, LocalTime(10, 0)),
            Reminder.HalfHourBefore,
        )
        val skipped = setOf(date(2026, 1, 20))
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 23, 9, 30), date(2026, 1, 23)),
            nextPlannedReminder(
                schedule,
                dateTime(2026, 1, 19, 12, 0),
                date(2026, 1, 10),
                skipped,
            ),
        )
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 23, 9, 30), date(2026, 1, 23)),
            nextPlannedReminder(
                schedule,
                dateTime(2026, 1, 20, 8, 0),
                date(2026, 1, 10),
                skipped,
            ),
        )
    }
}
