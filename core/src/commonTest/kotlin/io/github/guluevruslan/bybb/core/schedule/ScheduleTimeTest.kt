package io.github.guluevruslan.bybb.core.schedule

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScheduleTimeTest {
    @Test
    fun weeklyWithDifferentTimesReturnsTimeOfThatWeekday() {
        val monday = LocalTime(8, 30)
        val thursday = LocalTime(19, 0)
        val schedule = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.MONDAY to monday,
                    DayOfWeek.THURSDAY to thursday,
                ),
            ),
        )
        // 2026-01-01 is a Thursday.
        assertEquals(thursday, schedule.timeOn(LocalDate(2026, 1, 1)))
        assertEquals(monday, schedule.timeOn(LocalDate(2026, 1, 5)))
        assertNull(schedule.timeOn(LocalDate(2026, 1, 6)))
    }

    @Test
    fun everyDaysReturnsItsTime() {
        val time = LocalTime(7, 15)
        val timed = Schedule(Repeat.EveryDays(3, time))
        val dayOnly = Schedule(Repeat.EveryDays(3))
        assertEquals(time, timed.timeOn(LocalDate(2026, 1, 10)))
        assertNull(dayOnly.timeOn(LocalDate(2026, 1, 10)))
    }

    @Test
    fun monthlyReturnsItsTime() {
        val time = LocalTime(21, 45)
        val timed = Schedule(Repeat.Monthly(setOf(1, 15), time))
        val dayOnly = Schedule(Repeat.Monthly(setOf(1, 15)))
        assertEquals(time, timed.timeOn(LocalDate(2026, 2, 1)))
        assertNull(dayOnly.timeOn(LocalDate(2026, 2, 1)))
    }

    @Test
    fun dailyScheduleWithoutTimeReturnsNull() {
        val schedule = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.MONDAY to null,
                    DayOfWeek.FRIDAY to null,
                ),
            ),
        )
        assertNull(schedule.timeOn(LocalDate(2026, 1, 5)))
    }
}
