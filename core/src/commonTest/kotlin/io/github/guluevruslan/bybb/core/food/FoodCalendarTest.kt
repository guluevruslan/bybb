package io.github.guluevruslan.bybb.core.food

import io.github.guluevruslan.bybb.core.history.YearMonth
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FoodCalendarTest {
    private val norm = SavedNorm("Norm", 0, Macros(100, 40, 60)) // 1000 kcal

    private fun eaten(kcal: Int = 0, protein: Int = 0, fat: Int = 0, carbs: Int = 0) = Eaten(
        kcal = kcal * 10_000L,
        protein = protein * 10_000L,
        fat = fat * 10_000L,
        carbs = carbs * 10_000L,
        incomplete = 0,
    )

    @Test
    fun monthGridCellsForPastTodayAndFuture() {
        val month = YearMonth(2026, 2)
        val today = LocalDate(2026, 2, 15)
        val days = listOf(
            DayFood(LocalDate(2026, 2, 10), eaten(950, 80, 30, 50), norm),
            DayFood(LocalDate(2026, 2, 15), eaten(500, 20, 10, 20), norm = null),
            DayFood(LocalDate(2026, 2, 16), eaten(100), norm),
        )
        val calendar = foodCalendar(month, today, days) { date ->
            if (date == LocalDate(2026, 2, 17)) 1800 else null
        }
        assertEquals(month, calendar.month)
        // 1 February 2026 is a Sunday, so 6 empty cells before the first day.
        assertEquals(6, calendar.leadingEmpty)
        assertEquals(28, calendar.days.size)

        val day10 = calendar.days[9]
        assertTrue(day10 is CalendarCell.Logged)
        assertEquals(950, day10.kcal)
        assertEquals(DayStatus.WITHIN, day10.state.status)

        // 1 February has no records.
        assertEquals(CalendarCell.Nothing, calendar.days[0])

        val todayCell = calendar.days[14]
        assertTrue(todayCell is CalendarCell.Logged)
        assertEquals(500, todayCell.kcal)
        assertEquals(DayStatus.NONE, todayCell.state.status)

        // 16 February is a future day: records in the input are ignored, no planned norm -> nothing.
        assertEquals(CalendarCell.Nothing, calendar.days[15])

        // A future day shows the planned norm.
        val future = calendar.days[16]
        assertTrue(future is CalendarCell.Planned)
        assertEquals(1800, future.normKcal)

        assertEquals(CalendarCell.Nothing, calendar.days[17])
        assertEquals(CalendarCell.Nothing, calendar.days[27])
    }

    @Test
    fun loggedDayWithoutNormHasNoneStateAndOverNormIsAbove() {
        val month = YearMonth(2026, 1)
        val today = LocalDate(2026, 1, 20)
        val days = listOf(
            DayFood(LocalDate(2026, 1, 5), eaten(1200), norm),
            DayFood(LocalDate(2026, 1, 6), eaten(300), norm = null),
        )
        val calendar = foodCalendar(month, today, days) { null }
        val over = calendar.days[4] as CalendarCell.Logged
        assertEquals(DayStatus.ABOVE, over.state.status)
        assertEquals(-200, over.state.remainingKcal)
        val noNorm = calendar.days[5] as CalendarCell.Logged
        assertEquals(DayStatus.NONE, noNorm.state.status)
    }
}
