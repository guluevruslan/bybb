package io.github.guluevruslan.bybb.core.body

data class ChartScale(
    val low: Int,
    val high: Int,
    val step: Int,
)

/**
 * A chart axis for [values] in the smallest unit of [metric].
 * Steps are round for a reader (0.5, 1, 2, 5, 10, 20, 50 units and so on),
 * all values fit, and the range takes at most three steps.
 */
fun chartScale(values: List<Int>, metric: BodyMetric): ChartScale {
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
        factor = when (factor.toString().first()) {
            '2' -> factor * 5 / 2
            else -> factor * 2
        }
    }
}
