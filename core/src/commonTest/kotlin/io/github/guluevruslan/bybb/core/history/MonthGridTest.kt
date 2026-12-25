package io.github.guluevruslan.bybb.core.history

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MonthGridTest {
    @Test
    fun leapFebruaryHas29Days() {
        val grid = monthGrid(YearMonth(2024, 2))
        assertEquals(29, grid.days)
        // 2024-02-01 is a Thursday.
        assertEquals(3, grid.leadingEmpty)
        assertEquals(28, monthGrid(YearMonth(2026, 2)).days)
    }

    @Test
    fun monthStartingOnMondayHasNoLeadingCells() {
        assertEquals(0, monthGrid(YearMonth(2024, 1)).leadingEmpty)
        assertEquals(31, monthGrid(YearMonth(2024, 1)).days)
        // 2024-01-01 is a Monday.
        assertEquals(kotlinx.datetime.DayOfWeek.MONDAY, LocalDate(2024, 1, 1).dayOfWeek)
    }

    @Test
    fun monthStartingOnSundayHasSixLeadingCells() {
        // 2026-11-01 is a Sunday.
        assertEquals(kotlinx.datetime.DayOfWeek.SUNDAY, LocalDate(2026, 11, 1).dayOfWeek)
        assertEquals(6, monthGrid(YearMonth(2026, 11)).leadingEmpty)
        assertEquals(30, monthGrid(YearMonth(2026, 11)).days)
    }

    @Test
    fun yearChangesInBothDirections() {
        assertEquals(YearMonth(2025, 12), YearMonth(2026, 1).previous())
        assertEquals(YearMonth(2027, 1), YearMonth(2026, 12).next())
        assertEquals(YearMonth(2026, 6), YearMonth(2026, 7).previous())
        assertEquals(YearMonth(2026, 6), YearMonth(2026, 5).next())

        // 2027-01-01 is a Friday.
        val january = monthGrid(YearMonth(2027, 1))
        assertEquals(4, january.leadingEmpty)
        assertEquals(31, january.days)
        val december = monthGrid(YearMonth(2025, 12))
        assertEquals(31, december.days)
        // 2025-12-01 is a Monday.
        assertEquals(0, december.leadingEmpty)
    }

    @Test
    fun comparesByYearThenMonth() {
        assertEquals(YearMonth(2026, 1), YearMonth.of(LocalDate(2026, 1, 31)))
        assertEquals(true, YearMonth(2025, 12) < YearMonth(2026, 1))
        assertEquals(true, YearMonth(2026, 11) < YearMonth(2026, 12))
        assertEquals(true, YearMonth(2026, 12) <= YearMonth(2026, 12))
        assertFailsWith<IllegalArgumentException> { YearMonth(2026, 0) }
        assertFailsWith<IllegalArgumentException> { YearMonth(2026, 13) }
    }
}
