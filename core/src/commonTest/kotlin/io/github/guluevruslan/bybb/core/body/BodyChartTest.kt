package io.github.guluevruslan.bybb.core.body

import io.github.guluevruslan.bybb.core.format.WeightUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BodyChartTest {
    private fun assertGoodScale(
        values: List<Int>,
        metric: BodyMetric,
        unit: WeightUnit = WeightUnit.KG,
    ): ChartScale {
        val scale = chartScale(values, metric, unit)
        assertTrue(scale.low < scale.high, "low < high for $values on ${metric.name}")
        assertTrue(scale.step > 0, "step > 0")
        if (metric.unit == BodyUnit.KILOGRAM && unit == WeightUnit.LB) {
            val factor = listOf(5, 10, 20, 50, 100, 200, 500, 1000, 2000, 5000)
                .firstOrNull { factor ->
                    WeightUnit.LB.hundredthsToGrams(factor * 10L) == scale.step.toLong()
                }
            assertTrue(factor != null, "round pound step ${scale.step}")
            assertEquals(0, (scale.high - scale.low) % scale.step, "whole steps")
            assertTrue((scale.high - scale.low) / scale.step <= 3, "at most 3 steps: $scale")
            val lowTenths = poundTenths(scale.low)
            val highTenths = poundTenths(scale.high)
            assertEquals(0, lowTenths % factor!!, "round low label $lowTenths")
            assertEquals(0, (highTenths - lowTenths) % factor, "round high label $highTenths")
        } else {
            val unitStep = when (metric.unit) {
                BodyUnit.KILOGRAM -> 100
                BodyUnit.PERCENT -> 1
                BodyUnit.CENTIMETRE -> 1
            }
            assertTrue(isRoundFactor(scale.step / unitStep), "round step ${scale.step}")
            assertEquals(0, (scale.high - scale.low) % scale.step, "whole steps")
            assertTrue((scale.high - scale.low) / scale.step <= 3, "at most 3 steps: $scale")
        }
        if (values.isNotEmpty()) {
            val min = values.min()
            val max = values.max()
            assertTrue(scale.low <= min, "fits min: $scale for $values")
            assertTrue(scale.high >= max, "fits max: $scale for $values")
        }
        return scale
    }

    private fun poundTenths(grams: Int): Int =
        ((WeightUnit.LB.gramsToHundredths(grams.toLong()) + 5L) / 10L).toInt()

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
        assertEquals(
            ChartScale(low = 67_500, high = 68_000, step = 500),
            chartScale(listOf(67_600), BodyMetric.WEIGHT, WeightUnit.KG),
        )
        assertGoodScale(listOf(67_600), BodyMetric.WEIGHT, WeightUnit.KG)
        assertGoodScale(listOf(67_600, 67_600), BodyMetric.WEIGHT, WeightUnit.KG)
        assertGoodScale(listOf(235), BodyMetric.FAT, WeightUnit.KG)
        assertGoodScale(listOf(235, 235), BodyMetric.FAT, WeightUnit.KG)
        assertGoodScale(listOf(805), BodyMetric.CHEST, WeightUnit.KG)
    }

    @Test
    fun alignedEqualValuesDoNotCollapse() {
        val aligned = assertGoodScale(listOf(68_000), BodyMetric.WEIGHT, WeightUnit.KG)
        assertEquals(ChartScale(low = 68_000, high = 68_500, step = 500), aligned)

        val atMin = assertGoodScale(listOf(BodyMetric.WEIGHT.min), BodyMetric.WEIGHT, WeightUnit.KG)
        assertEquals(ChartScale(low = 20_000, high = 20_500, step = 500), atMin)

        val atMax = assertGoodScale(listOf(BodyMetric.WEIGHT.max), BodyMetric.WEIGHT, WeightUnit.KG)
        assertEquals(ChartScale(low = 399_500, high = 400_000, step = 500), atMax)
        assertTrue(atMax.low < atMax.high)
    }

    @Test
    fun rangeChoosesTheSmallestRoundStepThatFitsThreeSteps() {
        val values = listOf(67_000, 68_600)
        val scale = assertGoodScale(values, BodyMetric.WEIGHT, WeightUnit.KG)
        assertEquals(ChartScale(low = 67_000, high = 69_000, step = 1_000), scale)
        assertEquals(
            ChartScale(low = 67_000, high = 69_000, step = 1_000),
            chartScale(values.reversed(), BodyMetric.WEIGHT, WeightUnit.KG),
        )

        val percent = assertGoodScale(listOf(200, 263), BodyMetric.FAT, WeightUnit.KG)
        assertEquals(ChartScale(low = 200, high = 300, step = 50), percent)

        val girth = assertGoodScale(listOf(805, 834), BodyMetric.CHEST, WeightUnit.KG)
        assertEquals(ChartScale(low = 800, high = 840, step = 20), girth)
    }

    @Test
    fun girthAndPercentUseHalfUnitSteps() {
        val percent = assertGoodScale(listOf(231), BodyMetric.FAT, WeightUnit.KG)
        assertEquals(5, percent.step)
        val girth = assertGoodScale(listOf(805), BodyMetric.CHEST, WeightUnit.KG)
        assertEquals(5, girth.step)
    }

    @Test
    fun wholeMetricRangeFitsIntoThreeSteps() {
        for (metric in BodyMetric.entries) {
            val scale = assertGoodScale(listOf(metric.min, metric.max), metric)
            assertTrue(scale.high >= metric.max, metric.name)
            assertTrue(scale.low <= metric.min, metric.name)
        }
        val weight = assertGoodScale(listOf(20_000, 400_000), BodyMetric.WEIGHT, WeightUnit.KG)
        assertEquals(200_000, weight.step)
    }

    @Test
    fun poundsUseRoundTenthsOfAPound() {
        val scale = chartScale(listOf(80_000), BodyMetric.WEIGHT, WeightUnit.LB)
        assertEquals("176", BodyInput.format(scale.low, BodyMetric.WEIGHT, WeightUnit.LB, '.'))
        assertEquals(227, scale.step)
        assertEquals(0, (scale.high - scale.low) % scale.step)

        // Round pounds, not converted round kilograms: 149 and 152 lb with 1 lb steps.
        val range = chartScale(listOf(68_000, 68_400, 68_600), BodyMetric.WEIGHT, WeightUnit.LB)
        assertEquals(ChartScale(low = 67_585, high = 68_947, step = 454), range)
        assertEquals("149", BodyInput.format(range.low, BodyMetric.WEIGHT, WeightUnit.LB, '.'))
        assertEquals("152", BodyInput.format(range.high, BodyMetric.WEIGHT, WeightUnit.LB, '.'))
        assertGoodScale(listOf(68_000, 68_400), BodyMetric.WEIGHT, WeightUnit.LB)
        assertGoodScale(listOf(67_000, 68_600), BodyMetric.WEIGHT, WeightUnit.LB)
        assertGoodScale(listOf(20_000, 400_000), BodyMetric.WEIGHT, WeightUnit.LB)
        for (metric in listOf(BodyMetric.WEIGHT, BodyMetric.MUSCLE)) {
            assertGoodScale(listOf(metric.min, metric.max), metric, WeightUnit.LB)
            assertGoodScale(emptyList(), metric, WeightUnit.LB)
            assertGoodScale(listOf((metric.min + metric.max) / 2), metric, WeightUnit.LB)
        }
        // Percent and centimetres ignore the unit.
        assertEquals(
            chartScale(listOf(200, 263), BodyMetric.FAT, WeightUnit.KG),
            chartScale(listOf(200, 263), BodyMetric.FAT, WeightUnit.LB),
        )
        assertEquals(
            chartScale(listOf(805), BodyMetric.CHEST, WeightUnit.KG),
            chartScale(listOf(805), BodyMetric.CHEST, WeightUnit.LB),
        )
    }

    @Test
    fun emptyValuesGiveAValidScale() {
        for (metric in BodyMetric.entries) {
            assertGoodScale(emptyList(), metric, WeightUnit.KG)
        }
    }
}
