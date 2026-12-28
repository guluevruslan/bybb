package io.github.guluevruslan.bybb.core.body

import io.github.guluevruslan.bybb.core.format.WeightUnit

object BodyInput {
    private const val MAX_DIGITS = 5
    private const val TENTH_HUNDREDTHS = 10L

    /**
     * Parses text into the smallest unit of [metric]: grams for kilograms (in [unit]),
     * tenths of a percent and millimetres for centimetres.
     * Accepts '.', ',' or no separator, and at most one digit after the separator.
     * The range is a separate check, see [inRange].
     */
    fun parse(text: String, metric: BodyMetric, unit: WeightUnit): Int? {
        if (text.isEmpty()) return null
        val intPart = StringBuilder()
        val fracPart = StringBuilder()
        var seenSeparator = false
        for (c in text) {
            when {
                c in '0'..'9' -> if (seenSeparator) fracPart.append(c) else intPart.append(c)
                c == '.' || c == ',' -> {
                    if (seenSeparator) return null
                    seenSeparator = true
                }
                else -> return null
            }
        }
        if (intPart.isEmpty() && fracPart.isEmpty()) return null
        if (fracPart.length > 1) return null
        val whole = if (intPart.isEmpty()) 0L else intPart.toString().toLongOrNull() ?: return null
        if (whole > Int.MAX_VALUE.toLong()) return null
        val frac = if (fracPart.isEmpty()) 0L else (fracPart[0] - '0').toLong()
        val total = when (metric.unit) {
            BodyUnit.KILOGRAM -> {
                val tenths = whole * 10L + frac
                unit.hundredthsToGrams(tenths * TENTH_HUNDREDTHS)
            }
            BodyUnit.PERCENT, BodyUnit.CENTIMETRE -> whole * 10L + frac
        }
        if (total > Int.MAX_VALUE) return null
        return total.toInt()
    }

    /** Formats a value in the smallest unit without a trailing '.0'. */
    fun format(
        value: Int,
        metric: BodyMetric,
        unit: WeightUnit,
        decimalSeparator: Char = '.',
    ): String {
        val negative = value < 0
        val absValue = if (negative) -value.toLong() else value.toLong()
        val tenths = when (metric.unit) {
            BodyUnit.KILOGRAM -> when (unit) {
                WeightUnit.KG -> (absValue + 50L) / 100L
                WeightUnit.LB -> (unit.gramsToHundredths(absValue) + 5L) / 10L
            }
            BodyUnit.PERCENT, BodyUnit.CENTIMETRE -> absValue
        }
        val whole = tenths / 10
        val fraction = (tenths % 10).toInt()
        val sign = if (negative && tenths != 0L) "-" else ""
        return if (fraction == 0) "$sign$whole" else "$sign$whole$decimalSeparator$fraction"
    }

    /**
     * Filters a text field while typing: digits only and one separator,
     * at most 5 digits in all and at most one after the separator.
     * A typed '.' or ',' takes [decimalSeparator] when it is given.
     */
    fun clean(text: String, decimalSeparator: Char? = null): String {
        val result = StringBuilder()
        var digits = 0
        var afterSeparator = 0
        var hasSeparator = false
        for (c in text) {
            if (c in '0'..'9') {
                if (digits >= MAX_DIGITS) continue
                if (hasSeparator) {
                    if (afterSeparator >= 1) continue
                    afterSeparator += 1
                }
                result.append(c)
                digits += 1
            } else if ((c == '.' || c == ',') && !hasSeparator && digits < MAX_DIGITS) {
                hasSeparator = true
                result.append(decimalSeparator ?: c)
            }
        }
        return result.toString()
    }

    /** Limits are checked in grams (or the smallest unit of the metric). */
    fun inRange(metric: BodyMetric, value: Int): Boolean =
        value in metric.min..metric.max

    /**
     * Adds or subtracts one step of [metric] in [unit] when [direction] is positive or
     * negative. The step is 0.1 of the shown unit, for pounds 45 g. The result stays
     * in the range; null starts at the minimum.
     */
    fun stepped(value: Int?, metric: BodyMetric, unit: WeightUnit, direction: Int): Int {
        val base = (value ?: metric.min).toLong()
        val step = when (metric.unit) {
            BodyUnit.KILOGRAM -> when (unit) {
                WeightUnit.KG -> metric.step.toLong()
                WeightUnit.LB -> unit.hundredthsToGrams(TENTH_HUNDREDTHS)
            }
            BodyUnit.PERCENT, BodyUnit.CENTIMETRE -> metric.step.toLong()
        }
        val delta = when {
            direction > 0 -> step
            direction < 0 -> -step
            else -> 0L
        }
        return (base + delta).coerceIn(metric.min.toLong(), metric.max.toLong()).toInt()
    }

    /**
     * The stored values of [metric] that can be typed in tenths of [unit] and are
     * accepted: the limits rounded inwards, so a shown limit is always accepted.
     */
    fun acceptedRange(metric: BodyMetric, unit: WeightUnit): IntRange {
        if (metric.unit != BodyUnit.KILOGRAM || unit == WeightUnit.KG) {
            return metric.min..metric.max
        }
        var minTenths = unit.gramsToHundredths(metric.min.toLong()) / 10L
        while (unit.hundredthsToGrams(minTenths * TENTH_HUNDREDTHS) < metric.min) minTenths += 1
        while (
            minTenths > 0L &&
            unit.hundredthsToGrams((minTenths - 1L) * TENTH_HUNDREDTHS) >= metric.min
        ) {
            minTenths -= 1
        }
        var maxTenths = unit.gramsToHundredths(metric.max.toLong()) / 10L
        while (unit.hundredthsToGrams(maxTenths * TENTH_HUNDREDTHS) > metric.max) maxTenths -= 1
        while (
            unit.hundredthsToGrams((maxTenths + 1L) * TENTH_HUNDREDTHS) <= metric.max
        ) {
            maxTenths += 1
        }
        val low = unit.hundredthsToGrams(minTenths * TENTH_HUNDREDTHS).toInt()
        val high = unit.hundredthsToGrams(maxTenths * TENTH_HUNDREDTHS).toInt()
        return low..high
    }
}
