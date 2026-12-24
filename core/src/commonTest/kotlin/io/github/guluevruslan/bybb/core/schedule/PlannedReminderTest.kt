package io.github.guluevruslan.bybb.core.schedule

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PlannedReminderTest {
    private fun date(year: Int, month: Int, day: Int) = LocalDate(year, month, day)

    private fun dateTime(year: Int, month: Int, day: Int, hour: Int, minute: Int) =
        LocalDateTime(date(year, month, day), LocalTime(hour, minute))

    @Test
    fun beforeReminderOverMidnightBelongsToTheNextDay() {
        // 1 January 2026 is Thursday; an hour before 00:30 is on 31 December.
        val schedule = Schedule(
            Repeat.Weekly(
                mapOf(
                    kotlinx.datetime.DayOfWeek.THURSDAY to LocalTime(0, 30),
                    kotlinx.datetime.DayOfWeek.SATURDAY to LocalTime(0, 15),
                ),
            ),
            Reminder.HourBefore,
        )
        assertEquals(
            PlannedReminder(dateTime(2025, 12, 31, 23, 30), date(2026, 1, 1)),
            nextPlannedReminder(schedule, dateTime(2025, 12, 31, 12, 0), null),
        )
        // The next one crosses midnight of Friday into Saturday.
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 2, 23, 15), date(2026, 1, 3)),
            nextPlannedReminder(schedule, dateTime(2025, 12, 31, 23, 30), null),
        )
        // At the reminder itself the next reminder is a week later.
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 7, 23, 30), date(2026, 1, 8)),
            nextPlannedReminder(schedule, dateTime(2026, 1, 2, 23, 15), null),
        )
        // The time is the same as before.
        assertEquals(
            dateTime(2025, 12, 31, 23, 30),
            nextReminder(schedule, dateTime(2025, 12, 31, 12, 0), null),
        )
    }

    @Test
    fun atDayBeforeBelongsToThePlannedDay() {
        val schedule = Schedule(Repeat.Monthly(setOf(1)), Reminder.DayBeforeAtTwenty)
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 31, 20, 0), date(2026, 2, 1)),
            nextPlannedReminder(schedule, dateTime(2026, 1, 31, 19, 59), null),
        )
        // Across a year boundary.
        assertEquals(
            PlannedReminder(dateTime(2025, 12, 31, 20, 0), date(2026, 1, 1)),
            nextPlannedReminder(schedule, dateTime(2025, 12, 31, 12, 0), null),
        )
        // A program done on the planned day has no reminder.
        assertEquals(
            PlannedReminder(dateTime(2026, 2, 28, 20, 0), date(2026, 3, 1)),
            nextPlannedReminder(schedule, dateTime(2026, 2, 1, 8, 0), date(2026, 2, 1)),
        )
    }

    @Test
    fun weeklyReminderKeepsItsPlannedDay() {
        val schedule = Schedule(
            Repeat.Weekly(
                mapOf(
                    kotlinx.datetime.DayOfWeek.MONDAY to LocalTime(10, 0),
                    kotlinx.datetime.DayOfWeek.THURSDAY to LocalTime(19, 0),
                ),
            ),
            Reminder.HalfHourBefore,
        )
        // 1 January 2026 is Thursday.
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 1, 18, 30), date(2026, 1, 1)),
            nextPlannedReminder(schedule, dateTime(2026, 1, 1, 8, 0), null),
        )
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 5, 9, 30), date(2026, 1, 5)),
            nextPlannedReminder(schedule, dateTime(2026, 1, 5, 9, 29), null),
        )
    }

    @Test
    fun everyDaysReminderKeepsItsPlannedDay() {
        val schedule = Schedule(
            Repeat.EveryDays(3, LocalTime(10, 0)),
            Reminder.HalfHourBefore,
        )
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 20, 9, 30), date(2026, 1, 20)),
            nextPlannedReminder(schedule, dateTime(2026, 1, 20, 9, 0), null),
        )
        // The reminder of the due-today workout has passed; the plan shifts to the next day.
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 21, 9, 30), date(2026, 1, 21)),
            nextPlannedReminder(schedule, dateTime(2026, 1, 20, 9, 30), null),
        )
        // Last workout 1 January: due 4 January.
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 4, 9, 30), date(2026, 1, 4)),
            nextPlannedReminder(schedule, dateTime(2026, 1, 3, 10, 0), date(2026, 1, 1)),
        )

        val dayOnly = Schedule(
            Repeat.EveryDays(3),
            Reminder.DayBeforeAtTwenty,
        )
        assertEquals(
            PlannedReminder(dateTime(2026, 1, 3, 20, 0), date(2026, 1, 4)),
            nextPlannedReminder(dayOnly, dateTime(2026, 1, 3, 10, 0), date(2026, 1, 1)),
        )
    }

    @Test
    fun monthlyReminderKeepsItsPlannedDay() {
        val schedule = Schedule(
            Repeat.Monthly(setOf(31), LocalTime(9, 0)),
            Reminder.HourBefore,
        )
        // February has no 31st, so the last day of February is planned.
        assertEquals(
            PlannedReminder(dateTime(2027, 2, 28, 8, 0), date(2027, 2, 28)),
            nextPlannedReminder(schedule, dateTime(2027, 2, 27, 12, 0), null),
        )
        assertEquals(
            PlannedReminder(dateTime(2027, 3, 31, 8, 0), date(2027, 3, 31)),
            nextPlannedReminder(schedule, dateTime(2027, 2, 28, 8, 0), null),
        )
    }

    @Test
    fun noReminderGivesNull() {
        val schedule = Schedule(Repeat.EveryDays(1, LocalTime(10, 0)))
        assertNull(nextPlannedReminder(schedule, dateTime(2026, 1, 1, 8, 0), null))
    }
}
