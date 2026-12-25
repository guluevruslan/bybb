package io.github.guluevruslan.bybb.core.schedule

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class SchedulePlannedDaysTest {
    private fun date(year: Int, month: Int, day: Int) = LocalDate(year, month, day)

    @Test
    fun weeklyPlannedDays() {
        val schedule = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.MONDAY to null, DayOfWeek.THURSDAY to null)),
        )
        // 24 December 2026 is a Thursday.
        val today = date(2026, 12, 24)
        assertEquals(
            listOf(
                date(2026, 12, 24),
                date(2026, 12, 28),
                date(2026, 12, 31),
                date(2027, 1, 4),
            ),
            plannedDays(schedule, date(2026, 12, 1), date(2027, 1, 5), today, null),
        )
        // Done today: today is skipped.
        assertEquals(
            listOf(date(2026, 12, 28), date(2026, 12, 31), date(2027, 1, 4)),
            plannedDays(schedule, date(2026, 12, 1), date(2027, 1, 5), today, today),
        )
        // No workout yet and today is not a matching day: starts at the next match.
        assertEquals(
            listOf(date(2026, 12, 28), date(2026, 12, 31)),
            plannedDays(schedule, date(2026, 12, 1), date(2026, 12, 31), date(2026, 12, 26), null),
        )
    }

    @Test
    fun monthlyPlannedDays() {
        val schedule = Schedule(Repeat.Monthly(setOf(15, 31)))
        val today = date(2026, 12, 24)
        assertEquals(
            listOf(
                date(2026, 12, 31),
                date(2027, 1, 15),
                date(2027, 1, 31),
                date(2027, 2, 15),
                date(2027, 2, 28),
            ),
            plannedDays(schedule, date(2026, 12, 1), date(2027, 2, 28), today, null),
        )
        // Done today on the planned day: the next one is in January.
        assertEquals(
            listOf(date(2027, 1, 15), date(2027, 1, 31)),
            plannedDays(
                schedule,
                date(2026, 12, 31),
                date(2027, 1, 31),
                date(2026, 12, 31),
                date(2026, 12, 31),
            ),
        )
    }

    @Test
    fun monthlyDates29To31InFebruary() {
        val schedule = Schedule(Repeat.Monthly(setOf(29, 30, 31)))
        assertEquals(
            listOf(date(2026, 2, 28)),
            plannedDays(schedule, date(2026, 2, 1), date(2026, 2, 28), date(2026, 2, 1), null),
        )
        assertEquals(
            listOf(date(2026, 2, 28), date(2026, 3, 29), date(2026, 3, 30), date(2026, 3, 31)),
            plannedDays(schedule, date(2026, 2, 1), date(2026, 3, 31), date(2026, 2, 1), null),
        )
        assertEquals(
            listOf(date(2028, 2, 29)),
            plannedDays(schedule, date(2028, 2, 1), date(2028, 2, 29), date(2028, 2, 1), null),
        )
    }

    @Test
    fun everyDaysPlannedDays() {
        val three = Schedule(Repeat.EveryDays(3))
        val today = date(2026, 12, 24)
        assertEquals(
            listOf(
                date(2026, 12, 24),
                date(2026, 12, 27),
                date(2026, 12, 30),
                date(2027, 1, 2),
                date(2027, 1, 5),
            ),
            plannedDays(three, date(2026, 12, 1), date(2027, 1, 5), today, date(2026, 12, 20)),
        )
        // Overdue: the due day is before today, so the plan starts today.
        assertEquals(
            listOf(date(2026, 12, 24), date(2026, 12, 27), date(2026, 12, 30)),
            plannedDays(three, date(2026, 12, 1), date(2026, 12, 31), today, date(2026, 12, 10)),
        )
        // Done today: the next day is in three days.
        assertEquals(
            listOf(date(2026, 12, 27), date(2026, 12, 30)),
            plannedDays(three, date(2026, 12, 1), date(2026, 12, 31), today, today),
        )
        // n = 1: every day from today.
        val one = Schedule(Repeat.EveryDays(1))
        assertEquals(
            (24..31).map { date(2026, 12, it) },
            plannedDays(one, date(2026, 12, 1), date(2026, 12, 31), today, date(2026, 12, 10)),
        )
        // n = 30: crosses the year boundary.
        val thirty = Schedule(Repeat.EveryDays(30))
        assertEquals(
            listOf(date(2026, 12, 31), date(2027, 1, 30), date(2027, 3, 1)),
            plannedDays(thirty, date(2026, 12, 31), date(2027, 3, 10), date(2026, 12, 31), null),
        )
    }

    @Test
    fun rangeLimits() {
        val weekly = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.MONDAY to null, DayOfWeek.THURSDAY to null)),
        )
        val today = date(2026, 12, 24)
        // The range starts after today: earlier planned days are dropped.
        assertEquals(
            listOf(date(2027, 1, 4), date(2027, 1, 7)),
            plannedDays(weekly, date(2027, 1, 1), date(2027, 1, 10), today, null),
        )
        // The every-n-days sequence keeps its phase from the first planned day.
        val five = Schedule(Repeat.EveryDays(5))
        assertEquals(
            listOf(date(2027, 1, 3), date(2027, 1, 8)),
            plannedDays(five, date(2027, 1, 1), date(2027, 1, 10), today, date(2026, 12, 14)),
        )
        // Empty range: from is after to.
        assertEquals(
            emptyList(),
            plannedDays(weekly, date(2027, 1, 10), date(2027, 1, 1), today, null),
        )
        // The range ends before today.
        assertEquals(
            emptyList(),
            plannedDays(weekly, date(2026, 12, 1), date(2026, 12, 23), today, null),
        )
        // The range starts inside the plan.
        assertEquals(
            listOf(date(2026, 12, 31)),
            plannedDays(weekly, date(2026, 12, 29), date(2026, 12, 31), today, null),
        )
    }
}
