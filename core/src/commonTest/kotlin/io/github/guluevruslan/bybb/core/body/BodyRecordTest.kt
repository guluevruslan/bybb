package io.github.guluevruslan.bybb.core.body

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BodyRecordTest {
    private val day1 = LocalDate(2026, 1, 10)
    private val day2 = LocalDate(2026, 2, 10)
    private val day3 = LocalDate(2026, 3, 10)

    private val records = listOf(
        BodyRecord(BodyMetric.WEIGHT, day2, 68_000),
        BodyRecord(BodyMetric.WEIGHT, day1, 67_500),
        BodyRecord(BodyMetric.WEIGHT, day3, 67_800),
        BodyRecord(BodyMetric.FAT, day2, 235),
        BodyRecord(BodyMetric.FAT, day1, 240),
    )

    @Test
    fun latestIsTheNewestRecordOfTheMetric() {
        assertEquals(BodyRecord(BodyMetric.WEIGHT, day3, 67_800), records.latest(BodyMetric.WEIGHT))
        assertEquals(BodyRecord(BodyMetric.FAT, day2, 235), records.latest(BodyMetric.FAT))
        assertNull(records.latest(BodyMetric.WATER))
        assertNull(emptyList<BodyRecord>().latest(BodyMetric.WEIGHT))
    }

    @Test
    fun beforeIsStrictlyBeforeTheDay() {
        assertEquals(BodyRecord(BodyMetric.WEIGHT, day2, 68_000), records.before(BodyMetric.WEIGHT, day3))
        assertEquals(BodyRecord(BodyMetric.WEIGHT, day1, 67_500), records.before(BodyMetric.WEIGHT, day2))
        assertNull(records.before(BodyMetric.WEIGHT, day1))
        assertNull(records.before(BodyMetric.WATER, day3))
    }

    @Test
    fun changeIsLatestMinusPrevious() {
        assertEquals(-200, records.change(BodyMetric.WEIGHT))
        assertEquals(-5, records.change(BodyMetric.FAT))
        assertNull(records.change(BodyMetric.WATER))

        val single = listOf(BodyRecord(BodyMetric.WEIGHT, day1, 67_500))
        assertNull(single.change(BodyMetric.WEIGHT))

        val equal = listOf(
            BodyRecord(BodyMetric.WEIGHT, day1, 67_500),
            BodyRecord(BodyMetric.WEIGHT, day2, 67_500),
        )
        assertEquals(0, equal.change(BodyMetric.WEIGHT))
    }

    @Test
    fun onDayMapsMetricsOfThatDay() {
        assertEquals(
            mapOf(BodyMetric.WEIGHT to 68_000, BodyMetric.FAT to 235),
            records.onDay(day2),
        )
        assertEquals(emptyMap(), records.onDay(LocalDate(2026, 4, 1)))
        assertEquals(
            mapOf(BodyMetric.WEIGHT to 67_500, BodyMetric.FAT to 240),
            records.onDay(day1),
        )
    }

    @Test
    fun withinThreeMonthsIncludesBorderAndSortsByDay() {
        val today = LocalDate(2026, 6, 15)
        val border = LocalDate(2026, 3, 15)
        val justBefore = LocalDate(2026, 3, 14)
        val list = listOf(
            BodyRecord(BodyMetric.WEIGHT, today, 67_000),
            BodyRecord(BodyMetric.WEIGHT, justBefore, 67_100),
            BodyRecord(BodyMetric.WEIGHT, border, 67_200),
            BodyRecord(BodyMetric.FAT, border, 230),
        )
        val result = list.within(BodyMetric.WEIGHT, BodyPeriod.THREE_MONTHS, today)
        assertEquals(listOf(border, today), result.map { it.day })
        assertEquals(listOf(67_200, 67_000), result.map { it.value })
    }

    @Test
    fun withinThreeMonthsClampsMonthEnd() {
        val today = LocalDate(2026, 5, 31)
        val border = LocalDate(2026, 2, 28)
        val justBefore = LocalDate(2026, 2, 27)
        val list = listOf(
            BodyRecord(BodyMetric.WEIGHT, justBefore, 67_000),
            BodyRecord(BodyMetric.WEIGHT, border, 67_100),
        )
        assertEquals(listOf(border), list.within(BodyMetric.WEIGHT, BodyPeriod.THREE_MONTHS, today).map { it.day })
    }

    @Test
    fun withinYearIncludesBorder() {
        val today = LocalDate(2026, 6, 15)
        val border = LocalDate(2025, 6, 15)
        val justBefore = LocalDate(2025, 6, 14)
        val list = listOf(
            BodyRecord(BodyMetric.WEIGHT, justBefore, 67_000),
            BodyRecord(BodyMetric.WEIGHT, border, 67_100),
            BodyRecord(BodyMetric.WEIGHT, today, 67_200),
        )
        val result = list.within(BodyMetric.WEIGHT, BodyPeriod.YEAR, today)
        assertEquals(listOf(border, today), result.map { it.day })
    }

    @Test
    fun withinAllKeepsEverythingOfTheMetricSorted() {
        val today = LocalDate(2026, 6, 15)
        val list = listOf(
            BodyRecord(BodyMetric.WEIGHT, LocalDate(2020, 1, 1), 70_000),
            BodyRecord(BodyMetric.WEIGHT, today, 67_000),
            BodyRecord(BodyMetric.FAT, today, 230),
            BodyRecord(BodyMetric.WEIGHT, LocalDate(2024, 1, 1), 68_000),
        )
        val result = list.within(BodyMetric.WEIGHT, BodyPeriod.ALL, today)
        assertEquals(
            listOf(LocalDate(2020, 1, 1), LocalDate(2024, 1, 1), today),
            result.map { it.day },
        )
        assertEquals(3, result.size)
        assertEquals(emptyList(), list.within(BodyMetric.WATER, BodyPeriod.ALL, today))
    }
}
