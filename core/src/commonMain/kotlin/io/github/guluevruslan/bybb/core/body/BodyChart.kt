package io.github.guluevruslan.bybb.core.body

import io.github.guluevruslan.bybb.core.format.WeightUnit

data class ChartScale(
    val low: Int,
    val high: Int,
    val step: Int,
)

/**
 * A chart axis for [values] in the smallest unit of [metric].
 * Steps are round for a reader (0.5, 1, 2, 5, 10, 20, 50 units and so on),
 * all values fit, and the range takes at most three steps. For pounds the
 * ticks are round tenths of a pound, not converted round kilograms.
 */
fun chartScale(values: List<Int>, metric: BodyMetric, unit: WeightUnit): ChartScale {
    if (metric.unit == BodyUnit.KILOGRAM && unit == WeightUnit.LB) {
        return poundChartScale(values, metric)
    }
    val dataMin = values.minOrNull() ?: metric.min
    val dataMax = values.maxOrNull() ?: metric.min
    val unitStep = when (metric.unit) {
        BodyUnit.KILOGRAM -> 100
        BodyUnit.PERCENT -> 1
        BodyUnit.CENTIMETRE -> 1
    }
    var factor = 5
    while (true) {
        val step = factor * unitStep
        var low = dataMin / step * step
        var high = (dataMax + step - 1) / step * step
        if (high == low) {
            if (high + step <= metric.max) {
                high += step
            } else {
                low = maxOf(metric.min, low - step)
                if (high == low) high += step
            }
        }
        if ((high - low) / step <= 3) {
            return ChartScale(low = low, high = high, step = step)
        }
        factor = nextFactor(factor)
    }
}

private fun nextFactor(factor: Int): Int = when (factor.toString().first()) {
    '2' -> factor * 5 / 2
    else -> factor * 2
}

private fun poundChartScale(values: List<Int>, metric: BodyMetric): ChartScale {
    val dataMin = values.minOrNull() ?: metric.min
    val dataMax = values.maxOrNull() ?: metric.min
    fun gramsAt(tenths: Int): Int =
        WeightUnit.LB.hundredthsToGrams(tenths.toLong() * 10L).toInt()
    fun lowerTenths(grams: Int): Int {
        var tenths = (WeightUnit.LB.gramsToHundredths(grams.toLong()) / 10L).toInt()
        while (gramsAt(tenths) > grams) tenths -= 1
        while (gramsAt(tenths + 1) <= grams) tenths += 1
        return tenths
    }
    fun upperTenths(grams: Int): Int {
        var tenths = lowerTenths(grams)
        if (gramsAt(tenths) < grams) tenths += 1
        return tenths
    }
    val minTenths = lowerTenths(dataMin)
    val maxTenths = upperTenths(dataMax)
    var factor = 5
    while (true) {
        val step = gramsAt(factor)
        var low = gramsAt(minTenths / factor * factor)
        if (low > dataMin) low = dataMin
        val highTenths = ((maxTenths + factor - 1) / factor) * factor
        var steps = ((gramsAt(highTenths) - low + step - 1) / step).coerceAtLeast(1)
        var high = low + steps * step
        if (high < dataMax) {
            steps += (dataMax - high + step - 1) / step
            high = low + steps * step
        }
        if (high > low && steps <= 3) {
            return ChartScale(low = low, high = high, step = step)
        }
        factor = nextFactor(factor)
        if (factor > 10_000) {
            return ChartScale(low = low, high = low + step, step = step)
        }
    }
}
