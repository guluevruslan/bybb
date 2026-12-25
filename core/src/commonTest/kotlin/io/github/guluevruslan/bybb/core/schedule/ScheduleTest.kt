package io.github.guluevruslan.bybb.core.schedule

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScheduleTest {
    private fun date(year: Int, month: Int, day: Int) = LocalDate(year, month, day)

    private fun dateTime(year: Int, month: Int, day: Int, hour: Int, minute: Int) =
        LocalDateTime(LocalDate(year, month, day), LocalTime(hour, minute))

    @Test
    fun monthlyDates30And31GiveOneLastDayInFebruary() {
        val schedule = Schedule(Repeat.Monthly(setOf(30, 31)))
        assertEquals(date(2026, 2, 28), nextDay(schedule, date(2026, 2, 1), null))
        assertEquals(date(2028, 2, 29), nextDay(schedule, date(2028, 2, 1), null))
        assertEquals(date(2026, 2, 28), nextDay(schedule, date(2026, 2, 10), null))
        // After the last day of February the next date is March 30, without duplicates.
        assertEquals(date(2026, 3, 30), nextDay(schedule, date(2026, 2, 28), date(2026, 2, 28)))
        // April 30 is one day even though both dates fall on it.
        assertEquals(date(2026, 4, 30), nextDay(schedule, date(2026, 4, 1), null))
    }

    @Test
    fun monthlyDate31AlsoWorksInThirtyDayMonths() {
        val schedule = Schedule(Repeat.Monthly(setOf(31)))
        assertEquals(date(2026, 4, 30), nextDay(schedule, date(2026, 4, 1), null))
        assertEquals(date(2026, 5, 31), nextDay(schedule, date(2026, 4, 30), date(2026, 4, 30)))
        assertEquals(date(2027, 2, 28), nextDay(schedule, date(2027, 1, 31), date(2027, 1, 31)))
    }

    @Test
    fun everyThreeDaysWhenLastWorkoutWasTenDaysAgoIsDueToday() {
        val schedule = Schedule(Repeat.EveryDays(3))
        assertEquals(date(2026, 1, 20), nextDay(schedule, date(2026, 1, 20), date(2026, 1, 10)))
        // Exactly on the planned day.
        assertEquals(date(2026, 1, 20), nextDay(schedule, date(2026, 1, 20), date(2026, 1, 17)))
        // In the future.
        assertEquals(date(2026, 1, 20), nextDay(schedule, date(2026, 1, 18), date(2026, 1, 17)))
        // Never done: due today.
        assertEquals(date(2026, 1, 20), nextDay(schedule, date(2026, 1, 20), null))
        // Done today: the count starts anew.
        assertEquals(date(2026, 1, 23), nextDay(schedule, date(2026, 1, 20), date(2026, 1, 20)))
    }

    @Test
    fun weeklyMondayAndThursdayDoneOnThursdayNextIsMonday() {
        val schedule = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.MONDAY to null,
                    DayOfWeek.THURSDAY to null,
                ),
            ),
        )
        val thursday = date(2026, 1, 1)
        assertEquals(date(2026, 1, 5), nextDay(schedule, thursday, thursday))
        assertEquals(thursday, nextDay(schedule, thursday, null))
        assertEquals(thursday, nextDay(schedule, thursday, date(2025, 12, 29)))
        assertEquals(date(2026, 1, 5), nextDay(schedule, date(2026, 1, 2), null))
    }

    @Test
    fun defaultReminderIsNone() {
        val schedule = Schedule(Repeat.EveryDays(1, LocalTime(10, 0)))
        assertEquals(Reminder.None, schedule.reminder)
        assertNull(nextReminder(schedule, dateTime(2026, 1, 1, 8, 0), null))
    }

    @Test
    fun atReminderIsOnThePlannedDay() {
        val schedule = Schedule(Repeat.Monthly(setOf(1)), Reminder.At(LocalTime(20, 0)))
        // The planned day is 1 February; the reminder is on 1 February at 20:00.
        assertEquals(
            dateTime(2026, 2, 1, 20, 0),
            nextReminder(schedule, dateTime(2026, 1, 31, 19, 59), null),
        )
        // Strictly after now: the reminder at 20:00 is already gone.
        assertEquals(
            dateTime(2026, 3, 1, 20, 0),
            nextReminder(schedule, dateTime(2026, 2, 1, 20, 0), null),
        )
        // Year boundary too.
        val january = Schedule(Repeat.Monthly(setOf(1)), Reminder.At(LocalTime(20, 0)))
        assertEquals(
            dateTime(2026, 1, 1, 20, 0),
            nextReminder(january, dateTime(2025, 12, 31, 12, 0), null),
        )
    }

    @Test
    fun atReminderOnTimedScheduleIsBeforeTheStart() {
        val schedule = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
            Reminder.At(LocalTime(9, 0)),
        )
        assertEquals(
            dateTime(2026, 1, 1, 9, 0),
            nextReminder(schedule, dateTime(2025, 12, 31, 12, 0), null),
        )
        assertEquals(
            dateTime(2026, 1, 8, 9, 0),
            nextReminder(schedule, dateTime(2026, 1, 1, 9, 0), null),
        )
    }

    @Test
    fun atReminderAtOrAfterTheStartGivesNoReminderForThatDay() {
        val weekly = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
            Reminder.At(LocalTime(10, 0)),
        )
        assertNull(nextReminder(weekly, dateTime(2026, 1, 1, 8, 0), null))
        val later = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
            Reminder.At(LocalTime(10, 1)),
        )
        assertNull(nextReminder(later, dateTime(2026, 1, 1, 8, 0), null))
    }

    @Test
    fun weeklyDifferentTimesOnlyOneDayAllowsTheAtReminder() {
        val schedule = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.MONDAY to LocalTime(8, 0),
                    DayOfWeek.THURSDAY to LocalTime(10, 0),
                ),
            ),
            Reminder.At(LocalTime(9, 0)),
        )
        // 2026-01-05 is Monday: its start at 08:00 is before the reminder time, so it is
        // skipped and the next reminder belongs to Thursday 8 January.
        assertEquals(
            dateTime(2026, 1, 8, 9, 0),
            nextReminder(schedule, dateTime(2026, 1, 5, 7, 0), null),
        )
        // On Thursday itself the reminder is still ahead.
        assertEquals(
            dateTime(2026, 1, 8, 9, 0),
            nextReminder(schedule, dateTime(2026, 1, 8, 8, 0), null),
        )
        // And after it the next one is a week later.
        assertEquals(
            dateTime(2026, 1, 15, 9, 0),
            nextReminder(schedule, dateTime(2026, 1, 8, 9, 0), null),
        )
    }

    @Test
    fun atReminderThatNeverFitsReturnsNullWithoutLooping() {
        val weekly = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.MONDAY to LocalTime(8, 0),
                    DayOfWeek.THURSDAY to LocalTime(9, 0),
                ),
            ),
            Reminder.At(LocalTime(9, 0)),
        )
        assertNull(nextReminder(weekly, dateTime(2026, 1, 1, 8, 0), null))
        val monthly = Schedule(
            Repeat.Monthly(setOf(1, 15), LocalTime(9, 0)),
            Reminder.At(LocalTime(9, 0)),
        )
        assertNull(nextReminder(monthly, dateTime(2026, 1, 1, 8, 0), null))
        val every = Schedule(
            Repeat.EveryDays(2, LocalTime(9, 0)),
            Reminder.At(LocalTime(10, 0)),
        )
        assertNull(nextReminder(every, dateTime(2026, 1, 1, 8, 0), null))
    }

    @Test
    fun atReminderOnDayOnlyScheduleWorksOnEveryRepeat() {
        val weekly = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to null)),
            Reminder.At(LocalTime(9, 0)),
        )
        assertEquals(
            dateTime(2026, 1, 1, 9, 0),
            nextReminder(weekly, dateTime(2026, 1, 1, 8, 0), null),
        )
        val every = Schedule(Repeat.EveryDays(3), Reminder.At(LocalTime(9, 0)))
        assertEquals(
            dateTime(2026, 1, 4, 9, 0),
            nextReminder(every, dateTime(2026, 1, 2, 10, 0), date(2026, 1, 1)),
        )
    }

    @Test
    fun noReminderForADayOnWhichTheProgramWasDone() {
        val thursday = date(2026, 1, 1)
        val timed = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
            Reminder.Before(60),
        )
        // Thursday was done today, so the next reminder is next Thursday.
        assertEquals(
            dateTime(2026, 1, 8, 9, 0),
            nextReminder(timed, dateTime(2026, 1, 1, 8, 0), thursday),
        )
        // Same for a day-only reminder.
        val dayOnly = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to null)),
            Reminder.At(LocalTime(9, 0)),
        )
        assertEquals(
            dateTime(2026, 1, 8, 9, 0),
            nextReminder(dayOnly, dateTime(2026, 1, 1, 8, 0), thursday),
        )
    }

    @Test
    fun timedReminderCrossesMidnight() {
        val schedule = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(0, 30))),
            Reminder.Before(60),
        )
        // 1 January 2026 is Thursday; an hour before 00:30 is on 31 December at 23:30.
        assertEquals(
            dateTime(2025, 12, 31, 23, 30),
            nextReminder(schedule, dateTime(2025, 12, 31, 12, 0), null),
        )
        // At the reminder time itself, the next one is a week later.
        assertEquals(
            dateTime(2026, 1, 7, 23, 30),
            nextReminder(schedule, dateTime(2025, 12, 31, 23, 30), null),
        )
    }

    @Test
    fun timedReminderBeforeStart() {
        val schedule = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to LocalTime(10, 0))),
            Reminder.Before(0),
        )
        assertEquals(
            dateTime(2026, 1, 1, 10, 0),
            nextReminder(schedule, dateTime(2026, 1, 1, 9, 59), null),
        )
        val thirty = schedule.copy(reminder = Reminder.Before(30))
        assertEquals(
            dateTime(2026, 1, 1, 9, 30),
            nextReminder(thirty, dateTime(2026, 1, 1, 9, 0), null),
        )
        val hour = schedule.copy(reminder = Reminder.Before(60))
        assertEquals(
            dateTime(2026, 1, 8, 9, 0),
            nextReminder(hour, dateTime(2026, 1, 1, 9, 0), null),
        )
        assertEquals(
            dateTime(2026, 1, 1, 9, 0),
            nextReminder(hour, dateTime(2026, 1, 1, 8, 59), null),
        )
    }

    @Test
    fun customRemindersAreAccepted() {
        val timed = Schedule(
            Repeat.EveryDays(2, LocalTime(12, 0)),
            Reminder.Before(1439),
        )
        // 1439 minutes before noon is 12:01 on the previous day.
        assertEquals(
            dateTime(2026, 1, 18, 12, 1),
            nextReminder(timed, dateTime(2026, 1, 18, 12, 0), date(2026, 1, 17)),
        )
        val timedOneMinute = Schedule(
            Repeat.EveryDays(2, LocalTime(12, 0)),
            Reminder.Before(1),
        )
        assertEquals(
            dateTime(2026, 1, 20, 11, 59),
            nextReminder(timedOneMinute, dateTime(2026, 1, 19, 12, 0), date(2026, 1, 18)),
        )
        val ownTime = Schedule(
            Repeat.Monthly(setOf(1)),
            Reminder.At(LocalTime(23, 59)),
        )
        assertEquals(
            dateTime(2026, 2, 1, 23, 59),
            nextReminder(ownTime, dateTime(2026, 1, 31, 12, 0), null),
        )
    }

    @Test
    fun everyDaysReminder() {
        val timed = Schedule(
            Repeat.EveryDays(3, LocalTime(10, 0)),
            Reminder.Before(30),
        )
        // Never done: due today at 10:00.
        assertEquals(
            dateTime(2026, 1, 20, 9, 30),
            nextReminder(timed, dateTime(2026, 1, 20, 9, 0), null),
        )
        // The reminder of the due-today workout has passed; the program shifts to the next day.
        assertEquals(
            dateTime(2026, 1, 21, 9, 30),
            nextReminder(timed, dateTime(2026, 1, 20, 9, 30), null),
        )
        // Overdue: still due today.
        assertEquals(
            dateTime(2026, 1, 20, 9, 30),
            nextReminder(timed, dateTime(2026, 1, 20, 8, 0), date(2026, 1, 10)),
        )
        assertEquals(
            dateTime(2026, 1, 21, 9, 30),
            nextReminder(timed, dateTime(2026, 1, 20, 10, 0), date(2026, 1, 10)),
        )
        // Future planned day.
        assertEquals(
            dateTime(2026, 1, 22, 9, 30),
            nextReminder(timed, dateTime(2026, 1, 20, 12, 0), date(2026, 1, 19)),
        )
        // Done today: the reminder is in three days.
        assertEquals(
            dateTime(2026, 1, 23, 9, 30),
            nextReminder(timed, dateTime(2026, 1, 20, 12, 0), date(2026, 1, 20)),
        )

        val dayOnly = Schedule(
            Repeat.EveryDays(3),
            Reminder.At(LocalTime(20, 0)),
        )
        // Last workout was 1 January, the planned day is 4 January.
        assertEquals(
            dateTime(2026, 1, 4, 20, 0),
            nextReminder(dayOnly, dateTime(2026, 1, 3, 10, 0), date(2026, 1, 1)),
        )
        // Before the reminder of 4 January it is still due on 4 January.
        assertEquals(
            dateTime(2026, 1, 4, 20, 0),
            nextReminder(dayOnly, dateTime(2026, 1, 4, 10, 0), date(2026, 1, 1)),
        )
        // After the reminder of 4 January the plan shifts to 5 January.
        assertEquals(
            dateTime(2026, 1, 5, 20, 0),
            nextReminder(dayOnly, dateTime(2026, 1, 4, 20, 0), date(2026, 1, 1)),
        )
    }

    @Test
    fun reminderNoneReturnsNull() {
        val schedule = Schedule(Repeat.EveryDays(1, LocalTime(10, 0)))
        assertNull(nextReminder(schedule, dateTime(2026, 1, 1, 8, 0), null))
    }

    @Test
    fun schedulesValidateThemselves() {
        assertFailsWith<IllegalArgumentException> { Repeat.Weekly(emptyMap()) }
        assertFailsWith<IllegalArgumentException> {
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.MONDAY to LocalTime(10, 0),
                    DayOfWeek.TUESDAY to null,
                ),
            )
        }
        assertFailsWith<IllegalArgumentException> { Repeat.EveryDays(0) }
        assertFailsWith<IllegalArgumentException> { Repeat.EveryDays(31) }
        assertFailsWith<IllegalArgumentException> { Repeat.Monthly(emptySet()) }
        assertFailsWith<IllegalArgumentException> { Repeat.Monthly(setOf(0)) }
        assertFailsWith<IllegalArgumentException> { Repeat.Monthly(setOf(32)) }
        assertFailsWith<IllegalArgumentException> { Reminder.Before(-1) }
        assertFailsWith<IllegalArgumentException> { Reminder.Before(1440) }

        // A before-start reminder needs a time.
        assertFailsWith<IllegalArgumentException> {
            Schedule(Repeat.EveryDays(1), Reminder.Before(60))
        }
        assertFailsWith<IllegalArgumentException> {
            Schedule(Repeat.Weekly(mapOf(DayOfWeek.MONDAY to null)), Reminder.Before(15))
        }
    }

    @Test
    fun atRemindersAreAcceptedWithAndWithoutATime() {
        Schedule(Repeat.EveryDays(1, LocalTime(10, 0)), Reminder.At(LocalTime(9, 0)))
        Schedule(Repeat.EveryDays(1), Reminder.At(LocalTime(9, 0)))
        Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.MONDAY to LocalTime(10, 0))),
            Reminder.At(LocalTime(9, 0)),
        )
        Schedule(
            Repeat.Monthly(setOf(1), LocalTime(10, 0)),
            Reminder.At(LocalTime(9, 0)),
        )
        Schedule(Repeat.Monthly(setOf(1)), Reminder.At(LocalTime(9, 0)))
    }

    @Test
    fun validBoundariesAreAccepted() {
        Schedule(Repeat.EveryDays(30, LocalTime(0, 0)), Reminder.Before(1439))
        Schedule(Repeat.EveryDays(1, LocalTime(23, 59)), Reminder.Before(0))
        Schedule(Repeat.EveryDays(1), Reminder.At(LocalTime(0, 0)))
        Schedule(Repeat.Monthly(setOf(1, 31)), Reminder.None)
        assertTrue(Reminder.Before(1).minutes == 1)
    }
}
