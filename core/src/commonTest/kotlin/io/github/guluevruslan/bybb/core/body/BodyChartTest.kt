package io.github.guluevruslan.bybb.core.body

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BodyChartTest {
    private fun assertGoodScale(values: List<Int>, metric: BodyMetric): ChartScale {
        val scale = chartScale(values, metric)
        val unitStep = when (metric.unit) {
            BodyUnit.KILOGRAM -> 100
            BodyUnit.PERCENT -> 1
            BodyUnit.CENTIMETRE -> 1
        }
        assertTrue(scale.low < scale.high, "low < high for $values on ${metric.name}")
        assertTrue(scale.step > 0, "step > 0")
        assertTrue(isRoundFactor(scale.step / unitStep), "round step ${scale.step}")
        assertEquals(0, (scale.high - scale.low) % scale.step, "whole steps")
        assertTrue((scale.high - scale.low) / scale.step <= 3, "at most 3 steps: $scale")
        if (values.isNotEmpty()) {
            val min = values.min()
            val max = values.max()
            assertTrue(scale.low <= min, "fits min: $scale for $values")
            assertTrue(scale.high >= max, "fits max: $scale for $values")
        }
        return scale
    }

    private fun isRoundFactor(factor: Int): Boolean {
        if (factor < 5) return false
        var current = 5
        while (current < factor) {
            current = when (current.toString().first()) {
                '2' -> current * 5 / 2
                else -> current * 2
            }
        }
        return current == factor
    }

    @Test
    fun equalValuesStillGiveAnAxis() {
        assertEquals(ChartScale(low = 67_500, high = 68_000, step = 500), chartScale(listOf(67_600), BodyMetric.WEIGHT))
        assertGoodScale(listOf(67_600), BodyMetric.WEIGHT)
        assertGoodScale(listOf(67_600, 67_600), BodyMetric.WEIGHT)
        assertGoodScale(listOf(235), BodyMetric.FAT)
        assertGoodScale(listOf(235, 235), BodyMetric.FAT)
        assertGoodScale(listOf(805), BodyMetric.CHEST)
    }

    @Test
    fun alignedEqualValuesDoNotCollapse() {
        val aligned = assertGoodScale(listOf(68_000), BodyMetric.WEIGHT)
        assertEquals(ChartScale(low = 68_000, high = 68_500, step = 500), aligned)

        val atMin = assertGoodScale(listOf(BodyMetric.WEIGHT.min), BodyMetric.WEIGHT)
        assertEquals(ChartScale(low = 20_000, high = 20_500, step = 500), atMin)

        val atMax = assertGoodScale(listOf(BodyMetric.WEIGHT.max), BodyMetric.WEIGHT)
        assertEquals(ChartScale(low = 399_500, high = 400_000, step = 500), atMax)
        assertTrue(atMax.low < atMax.high)
    }

    @Test
    fun rangeChoosesTheSmallestRoundStepThatFitsThreeSteps() {
        val values = listOf(67_000, 68_600)
        val scale = assertGoodScale(values, BodyMetric.WEIGHT)
        assertEquals(ChartScale(low = 67_000, high = 69_000, step = 1_000), scale)
        assertEquals(ChartScale(low = 67_000, high = 69_000, step = 1_000), chartScale(values.reversed(), BodyMetric.WEIGHT))

        val percent = assertGoodScale(listOf(200, 263), BodyMetric.FAT)
        assertEquals(ChartScale(low = 200, high = 300, step = 50), percent)

        val girth = assertGoodScale(listOf(805, 834), BodyMetric.CHEST)
        assertEquals(ChartScale(low = 800, high = 840, step = 20), girth)
    }

    @Test
    fun girthAndPercentUseHalfUnitSteps() {
        val percent = assertGoodScale(listOf(231), BodyMetric.FAT)
        assertEquals(5, percent.step)
        val girth = assertGoodScale(listOf(805), BodyMetric.CHEST)
        assertEquals(5, girth.step)
    }

    @Test
    fun wholeMetricRangeFitsIntoThreeSteps() {
        for (metric in BodyMetric.entries) {
            val scale = assertGoodScale(listOf(metric.min, metric.max), metric)
            assertTrue(scale.high >= metric.max, metric.name)
            assertTrue(scale.low <= metric.min, metric.name)
        }
        val weight = assertGoodScale(listOf(20_000, 400_000), BodyMetric.WEIGHT)
        assertEquals(200_000, weight.step)
    }

    @Test
    fun emptyValuesGiveAValidScale() {
        for (metric in BodyMetric.entries) {
            assertGoodScale(emptyList(), metric)
        }
    }
}
