package io.github.guluevruslan.bybb.core.food

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PeriodTotalsTest {
    private val norm = SavedNorm("Norm", 0, Macros(100, 40, 60)) // 1000 kcal

    private fun eaten(kcal: Int = 0, protein: Int = 0, fat: Int = 0, carbs: Int = 0) = Eaten(
        kcal = kcal * 10_000L,
        protein = protein * 10_000L,
        fat = fat * 10_000L,
        carbs = carbs * 10_000L,
        incomplete = 0,
    )

    @Test
    fun weekIsMondayToSunday() {
        val week = period(PeriodKind.WEEK, LocalDate(2026, 12, 23))
        assertEquals(LocalDate(2026, 12, 21), week.start)
        assertEquals(LocalDate(2026, 12, 27), week.end)
        assertEquals(7, periodTotals(week, emptyList(), LocalDate(2026, 12, 25)).days.size)
    }

    @Test
    fun weekOverNewYear() {
        val week = period(PeriodKind.WEEK, LocalDate(2025, 12, 31))
        assertEquals(LocalDate(2025, 12, 29), week.start)
        assertEquals(LocalDate(2026, 1, 4), week.end)
        assertEquals(
            TotalsPeriod(PeriodKind.WEEK, LocalDate(2025, 12, 22), LocalDate(2025, 12, 28)),
            week.previous(),
        )
        assertEquals(
            TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11)),
            week.next(LocalDate(2026, 1, 5)),
        )
        assertNull(week.next(LocalDate(2026, 1, 4)))
        val next = week.next(LocalDate(2026, 1, 5))!!
        assertEquals(7, periodTotals(next, emptyList(), LocalDate(2026, 1, 5)).days.size)
        assertEquals(LocalDate(2026, 1, 5), periodTotals(next, emptyList(), LocalDate(2026, 1, 5)).days[0].day)
        assertEquals(LocalDate(2026, 1, 11), periodTotals(next, emptyList(), LocalDate(2026, 1, 5)).days[6].day)
    }

    @Test
    fun februaryAndMonthPeriods() {
        val february = period(PeriodKind.MONTH, LocalDate(2026, 2, 14))
        assertEquals(LocalDate(2026, 2, 1), february.start)
        assertEquals(LocalDate(2026, 2, 28), february.end)
        assertEquals(28, periodTotals(february, emptyList(), LocalDate(2026, 2, 14)).days.size)

        val leap = period(PeriodKind.MONTH, LocalDate(2024, 2, 10))
        assertEquals(LocalDate(2024, 2, 1), leap.start)
        assertEquals(LocalDate(2024, 2, 29), leap.end)
        assertEquals(29, periodTotals(leap, emptyList(), LocalDate(2024, 2, 10)).days.size)

        assertEquals(
            TotalsPeriod(PeriodKind.MONTH, LocalDate(2026, 1, 1), LocalDate(2026, 1, 31)),
            february.previous(),
        )
        assertEquals(
            TotalsPeriod(PeriodKind.MONTH, LocalDate(2026, 3, 1), LocalDate(2026, 3, 31)),
            february.next(LocalDate(2026, 3, 1)),
        )
        assertNull(february.next(LocalDate(2026, 2, 28)))
    }

    @Test
    fun todayAndFutureDaysDoNotChangeTheAverage() {
        val week = TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11))
        val today = LocalDate(2026, 1, 8)
        val entries = listOf(
            DayFood(LocalDate(2026, 1, 5), eaten(1000, 80, 30, 50), norm),
            DayFood(LocalDate(2026, 1, 6), eaten(2000, 120, 60, 100), norm),
            DayFood(LocalDate(2026, 1, 8), eaten(5000, 300, 200, 100), norm),
            DayFood(LocalDate(2026, 1, 9), eaten(4000, 200, 100, 200), norm),
        )
        val totals = periodTotals(week, entries, today)
        assertEquals(7, totals.days.size)
        assertEquals(1500.0, totals.averageKcal)
        assertEquals(100.0, totals.averageProtein)
        assertEquals(45.0, totals.averageFat)
        assertEquals(75.0, totals.averageCarbs)

        val monday = totals.days[0]
        assertEquals(LocalDate(2026, 1, 5), monday.day)
        assertEquals(1000, monday.kcal)
        assertEquals(1000, monday.normKcal)
        assertEquals(DayStatus.WITHIN, monday.status)
        assertEquals(false, monday.isToday)
        assertTrue(monday.hasRecords)

        val thursday = totals.days[3]
        assertTrue(thursday.isToday)
        assertEquals(5000, thursday.kcal)
        assertEquals(false, totals.days[4].isToday)

        val emptyDay = totals.days[2]
        assertEquals(false, emptyDay.hasRecords)
        assertEquals(0, emptyDay.kcal)
        assertNull(emptyDay.normKcal)
        assertEquals(DayStatus.NONE, emptyDay.status)
    }

    @Test
    fun emptyDayWithSavedNormIsNotCountedAndNotInAverage() {
        val week = TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11))
        val today = LocalDate(2026, 1, 8)
        val entries = listOf(
            DayFood(LocalDate(2026, 1, 5), eaten(1000, 80, 30, 50), norm),
            DayFood(LocalDate(2026, 1, 6), eaten(1050, 80, 30, 60), norm),
            DayFood(LocalDate(2026, 1, 7), Eaten.ZERO, norm, hasRecords = false),
        )
        val totals = periodTotals(week, entries, today)
        assertEquals(1025.0, totals.averageKcal)
        assertEquals(0, totals.below)
        assertEquals(2, totals.within)
        assertEquals(0, totals.above)
        assertEquals(norm.macros, totals.averageNorm)
    }

    @Test
    fun averageNormRoundsHalfUpOverFinishedDaysWithRecordsAndNorm() {
        val week = TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11))
        val today = LocalDate(2026, 1, 8)
        val normA = SavedNorm("A", 0, Macros(100, 40, 60))
        val normB = SavedNorm("B", 0, Macros(101, 41, 61))
        val big = SavedNorm("Big", 0, Macros(300, 200, 100))
        val entries = listOf(
            DayFood(LocalDate(2026, 1, 5), eaten(1000, 10, 10, 10), normA),
            DayFood(LocalDate(2026, 1, 6), eaten(1000, 10, 10, 10), normB),
            // A finished day with food but no norm is left out.
            DayFood(LocalDate(2026, 1, 7), eaten(1000, 10, 10, 10), norm = null),
            // Today and future days are left out.
            DayFood(LocalDate(2026, 1, 8), eaten(5000, 10, 10, 10), big),
            DayFood(LocalDate(2026, 1, 9), eaten(5000, 10, 10, 10), big),
        )
        val totals = periodTotals(week, entries, today)
        assertEquals(Macros(101, 41, 61), totals.averageNorm)
    }

    @Test
    fun averageNormIgnoresFinishedDaysWithNormAndNoRecords() {
        val week = TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11))
        val today = LocalDate(2026, 1, 8)
        val normA = SavedNorm("A", 0, Macros(100, 40, 60))
        val normB = SavedNorm("B", 0, Macros(200, 100, 150))
        val entries = listOf(
            DayFood(LocalDate(2026, 1, 5), eaten(1000, 10, 10, 10), normA),
            DayFood(LocalDate(2026, 1, 6), Eaten.ZERO, normB, hasRecords = false),
        )
        val totals = periodTotals(week, entries, today)
        assertEquals(normA.macros, totals.averageNorm)
        assertEquals(1, totals.within)
        assertEquals(0, totals.below)
    }

    @Test
    fun averageNormIsNullWithoutFinishedDaysWithNormAndRecords() {
        val week = TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11))
        val today = LocalDate(2026, 1, 8)
        val entries = listOf(
            DayFood(LocalDate(2026, 1, 5), eaten(500, 10, 10, 10), norm = null),
            DayFood(LocalDate(2026, 1, 6), Eaten.ZERO, norm, hasRecords = false),
            DayFood(today, eaten(1200, 10, 10, 10), norm),
        )
        val totals = periodTotals(week, entries, today)
        assertNull(totals.averageNorm)
        assertEquals(0, totals.below)
        assertEquals(0, totals.within)
        assertEquals(0, totals.above)
    }

    @Test
    fun countsAndAverageDeviation() {
        val week = TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11))
        val today = LocalDate(2026, 1, 8)
        val entries = listOf(
            DayFood(LocalDate(2026, 1, 5), eaten(900, 10, 10, 10), norm), // -10 %
            DayFood(LocalDate(2026, 1, 6), eaten(1000, 10, 10, 10), norm), // 0 %
            DayFood(LocalDate(2026, 1, 7), eaten(1200, 10, 10, 10), norm), // +20 %
        )
        val totals = periodTotals(week, entries, today)
        assertEquals(1, totals.below)
        assertEquals(1, totals.within)
        assertEquals(1, totals.above)
        assertEquals(norm.macros, totals.averageNorm)
        assertEquals(((-10.0 + 0.0 + 20.0) / 3.0), totals.averageDeviationPercent!!, 1e-9)
    }

    @Test
    fun weekWithNoFinishedDaysHasNullAverage() {
        val week = TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11))
        val today = LocalDate(2026, 1, 5)
        val entries = listOf(
            DayFood(LocalDate(2026, 1, 5), eaten(1200, 10, 10, 10), norm),
            DayFood(LocalDate(2026, 1, 6), eaten(1300, 10, 10, 10), norm),
        )
        val totals = periodTotals(week, entries, today)
        assertNull(totals.averageKcal)
        assertNull(totals.averageProtein)
        assertNull(totals.averageFat)
        assertNull(totals.averageCarbs)
        assertNull(totals.averageNorm)
        assertNull(totals.averageDeviationPercent)
        assertEquals(0, totals.below)
        assertEquals(0, totals.within)
        assertEquals(0, totals.above)
        assertTrue(totals.scale.top >= 1300)
    }

    @Test
    fun dayWithoutNormIsInAverageButNotInCounts() {
        val week = TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11))
        val today = LocalDate(2026, 1, 8)
        val entries = listOf(
            DayFood(LocalDate(2026, 1, 5), eaten(800, 20, 10, 10), norm = null),
            DayFood(LocalDate(2026, 1, 6), eaten(1200, 20, 10, 10), norm = null),
        )
        val totals = periodTotals(week, entries, today)
        assertEquals(1000.0, totals.averageKcal)
        assertEquals(0, totals.below)
        assertEquals(0, totals.within)
        assertEquals(0, totals.above)
        assertNull(totals.averageDeviationPercent)
        assertNull(totals.averageNorm)
        assertEquals(DayStatus.NONE, totals.days[0].status)
        assertNull(totals.days[0].normKcal)
    }

    @Test
    fun scaleForZero() {
        val scale = chartScale(0)
        assertEquals(100, scale.step)
        assertEquals(200, scale.top)
        assertEquals(3, scale.lines)
    }

    @Test
    fun scaleForSixThousand() {
        val scale = chartScale(6000)
        assertEquals(2000, scale.step)
        assertEquals(6000, scale.top)
        assertEquals(4, scale.lines)
    }

    @Test
    fun scaleHasRoundStepAndThreeOrFourLines() {
        for (max in listOf(1, 7, 10, 100, 999, 1000, 1500, 2100, 2500, 6000, 9000, 12345)) {
            val scale = chartScale(max)
            assertTrue(scale.top >= max, "top ${scale.top} covers $max")
            assertEquals(0, scale.top % scale.step)
            assertTrue(scale.lines in 3..4, "lines ${scale.lines} for $max")
            val first = scale.step.toString().first()
            assertTrue(first == '1' || first == '2' || first == '5', "round step ${scale.step}")
        }
    }

    @Test
    fun scaleCoversTheLargestOfEatenAndNorm() {
        val week = TotalsPeriod(PeriodKind.WEEK, LocalDate(2026, 1, 5), LocalDate(2026, 1, 11))
        val today = LocalDate(2026, 1, 8)
        val bigNorm = SavedNorm("Big", 0, Macros(200, 300, 100)) // 3900 kcal
        val normOnly = periodTotals(
            week,
            listOf(DayFood(LocalDate(2026, 1, 5), eaten(1000), bigNorm)),
            today,
        )
        assertTrue(normOnly.scale.top >= 3900)

        val eatenOnly = periodTotals(
            week,
            listOf(DayFood(LocalDate(2026, 1, 5), eaten(5100), norm)),
            today,
        )
        assertTrue(eatenOnly.scale.top >= 5100)
    }
}
