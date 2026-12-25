package io.github.guluevruslan.bybb.core.body

object BodyInput {
    private const val MAX_DIGITS = 5

    /**
     * Parses text into the smallest unit of [metric].
     * Accepts '.', ',' or no separator, and at most one digit after the separator.
     * The range is a separate check, see [inRange].
     */
    fun parse(text: String, metric: BodyMetric): Int? {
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
        val scale = unitScale(metric)
        val whole = if (intPart.isEmpty()) 0L else intPart.toString().toLongOrNull() ?: return null
        val frac = if (fracPart.isEmpty()) 0L else (fracPart[0] - '0').toLong()
        val total = whole * scale + frac * (scale / 10)
        if (total > Int.MAX_VALUE) return null
        return total.toInt()
    }

    /** Formats a value in the smallest unit without a trailing '.0'. */
    fun format(value: Int, metric: BodyMetric, decimalSeparator: Char = '.'): String {
        val scale = unitScale(metric)
        val negative = value < 0
        val absValue = if (negative) -value.toLong() else value.toLong()
        val tenths = (absValue * 10 + scale / 2) / scale
        val whole = tenths / 10
        val fraction = (tenths % 10).toInt()
        val sign = if (negative && tenths != 0L) "-" else ""
        return if (fraction == 0) "$sign$whole" else "$sign$whole$decimalSeparator$fraction"
    }

    /**
     * Filters a text field while typing: digits only and one separator,
     * at most 5 digits in all and at most one after the separator.
     */
    fun clean(text: String): String {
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
                result.append(c)
            }
        }
        return result.toString()
    }

    fun inRange(metric: BodyMetric, value: Int): Boolean = value in metric.min..metric.max

    /**
     * Adds or subtracts one step of [metric] when [direction] is positive or negative.
     * The result stays in the range; null starts at the minimum.
     */
    fun stepped(value: Int?, metric: BodyMetric, direction: Int): Int {
        val base = (value ?: metric.min).toLong()
        val delta = when {
            direction > 0 -> metric.step.toLong()
            direction < 0 -> -metric.step.toLong()
            else -> 0L
        }
        return (base + delta).coerceIn(metric.min.toLong(), metric.max.toLong()).toInt()
    }

    private fun unitScale(metric: BodyMetric): Int = when (metric.unit) {
        BodyUnit.KILOGRAM -> 1_000
        BodyUnit.PERCENT -> 10
        BodyUnit.CENTIMETRE -> 10
    }
}
