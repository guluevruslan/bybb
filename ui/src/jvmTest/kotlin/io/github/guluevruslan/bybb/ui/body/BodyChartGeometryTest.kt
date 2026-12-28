package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyInput
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.ChartScale
import io.github.guluevruslan.bybb.core.format.WeightUnit
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BodyChartGeometryTest {
    private val today = LocalDate(2026, 12, 22)
    private val day1 = LocalDate(2026, 12, 1)
    private val day2 = LocalDate(2026, 12, 10)
    private val day3 = LocalDate(2026, 12, 19)

    @Test
    fun oneDayGivesNoChartAndTheMiddleX() {
        val records = listOf(BodyRecord(BodyMetric.WEIGHT, day1, 68_000))
        assertNull(bodyChartData(records, BodyMetric.WEIGHT, BodyPeriod.THREE_MONTHS, today))
        assertNull(bodyChartData(emptyList(), BodyMetric.WEIGHT, BodyPeriod.ALL, today))
        assertEquals(0.5f, chartDayFraction(day1, day1, day1))
        val pairSameDay = listOf(
            BodyRecord(BodyMetric.BICEPS_RIGHT, day1, 295),
            BodyRecord(BodyMetric.BICEPS_LEFT, day1, 290),
        )
        assertNull(bodyChartData(pairSameDay, BodyMetric.BICEPS_RIGHT, BodyPeriod.ALL, today))
    }

    @Test
    fun equalValuesShareTheSameHeightAndKeepAnAxis() {
        val records = listOf(
            BodyRecord(BodyMetric.WEIGHT, day1, 68_000),
            BodyRecord(BodyMetric.WEIGHT, day3, 68_000),
        )
        val data = assertNotNull(
            bodyChartData(records, BodyMetric.WEIGHT, BodyPeriod.THREE_MONTHS, today),
        )
        assertEquals(listOf(day1, day3), data.days)
        assertEquals(2, data.right.size)
        assertEquals(data.right[0].y, data.right[1].y)
        assertTrue(data.scale.low < data.scale.high)
        assertTrue(data.scale.low <= 68_000 && data.scale.high >= 68_000)
        assertEquals(0f, chartDayFraction(day1, day1, day3))
        assertEquals(1f, chartDayFraction(day3, day1, day3))
        val middle = chartDayFraction(LocalDate(2026, 12, 10), day1, day3)
        assertTrue(middle > 0.45f && middle < 0.55f, "middle x is $middle")
    }

    @Test
    fun pairWithAMissingSideKeepsOnlyTheRecordedPoints() {
        val records = listOf(
            BodyRecord(BodyMetric.BICEPS_RIGHT, day1, 290),
            BodyRecord(BodyMetric.BICEPS_RIGHT, day3, 295),
            BodyRecord(BodyMetric.BICEPS_LEFT, day1, 288),
        )
        val data = assertNotNull(
            bodyChartData(records, BodyMetric.BICEPS_RIGHT, BodyPeriod.THREE_MONTHS, today),
        )
        assertEquals(listOf(day1, day3), data.days)
        assertEquals(2, data.right.size)
        assertEquals(listOf(day1, day3), data.right.map { it.day })
        assertEquals(1, data.left.size)
        assertEquals(day1, data.left.single().day)
        assertEquals(0f, data.left.single().x)
        assertEquals(1f, data.right.last().x)
        assertTrue(data.pair != null)
        assertTrue(data.left.single().value == 288)
    }

    @Test
    fun xAxisIsProportionalToDays() {
        val records = listOf(
            BodyRecord(BodyMetric.WEIGHT, day1, 68_000),
            BodyRecord(BodyMetric.WEIGHT, day2, 68_100),
            BodyRecord(BodyMetric.WEIGHT, day3, 68_200),
        )
        val data = assertNotNull(
            bodyChartData(records, BodyMetric.WEIGHT, BodyPeriod.THREE_MONTHS, today),
        )
        assertEquals(0f, data.right[0].x)
        assertEquals(1f, data.right[2].x)
        val middle = data.right[1].x
        assertTrue(middle > 0.45f && middle < 0.55f, "middle x is $middle")
    }

    @Test
    fun nearestDayTakesTheClosestAndTheEarlierOnATie() {
        val records = listOf(
            BodyRecord(BodyMetric.WEIGHT, day1, 68_000),
            BodyRecord(BodyMetric.WEIGHT, day2, 68_100),
            BodyRecord(BodyMetric.WEIGHT, day3, 68_200),
        )
        val data = assertNotNull(
            bodyChartData(records, BodyMetric.WEIGHT, BodyPeriod.THREE_MONTHS, today),
        )
        assertEquals(day1, nearestChartDay(data, -0.5f))
        assertEquals(day1, nearestChartDay(data, 0.1f))
        assertEquals(day3, nearestChartDay(data, 0.99f))
        assertEquals(day3, nearestChartDay(data, 1.5f))
        val d1 = data.right[0].x
        val d2 = data.right[1].x
        assertEquals(day1, nearestChartDay(data, (d1 + d2) / 2f))
        assertEquals(day2, nearestChartDay(data, d2))
        assertNull(
            nearestChartDay(BodyChartData(emptyList(), emptyList(), emptyList(), ChartScale(0, 1, 1), null), 0.5f),
        )
    }

    @Test
    fun weightChartLabelsAreRoundPoundsNotKilograms() {
        val records = listOf(
            BodyRecord(BodyMetric.WEIGHT, day1, 68_000),
            BodyRecord(BodyMetric.WEIGHT, day2, 68_400),
            BodyRecord(BodyMetric.WEIGHT, day3, 68_600),
        )
        val pounds = assertNotNull(
            bodyChartData(records, BodyMetric.WEIGHT, BodyPeriod.THREE_MONTHS, today, WeightUnit.LB),
        )
        // The axis is round pounds: 149 and 152 lb with one pound per step.
        assertEquals(ChartScale(low = 67_585, high = 68_947, step = 454), pounds.scale)
        assertEquals(
            "149",
            BodyInput.format(pounds.scale.low, BodyMetric.WEIGHT, WeightUnit.LB, ','),
        )
        assertEquals(
            "152",
            BodyInput.format(pounds.scale.high, BodyMetric.WEIGHT, WeightUnit.LB, ','),
        )
        // The same records in kilograms keep the round kilogram axis.
        val kilograms = assertNotNull(
            bodyChartData(records, BodyMetric.WEIGHT, BodyPeriod.THREE_MONTHS, today, WeightUnit.KG),
        )
        assertEquals(ChartScale(low = 68_000, high = 69_000, step = 500), kilograms.scale)
        assertEquals(
            "68",
            BodyInput.format(kilograms.scale.low, BodyMetric.WEIGHT, WeightUnit.KG, ','),
        )
    }

    @Test
    fun gridHasTwoOrThreeHairlines() {
        val three = chartGridValues(ChartScale(low = 67_000, high = 69_000, step = 1_000))
        assertEquals(listOf(67_000, 68_000, 69_000), three)
        val two = chartGridValues(ChartScale(low = 68_000, high = 68_500, step = 500))
        assertEquals(listOf(68_000, 68_500), two)
        for (scale in listOf(
            ChartScale(200, 300, 50),
            ChartScale(67_500, 68_000, 500),
            ChartScale(205, 275, 5),
        )) {
            val lines = chartGridValues(scale)
            assertTrue(lines.size in 2..3, "lines for $scale: $lines")
            assertEquals(scale.low, lines.first())
            assertEquals(scale.high, lines.last())
        }
    }
}
