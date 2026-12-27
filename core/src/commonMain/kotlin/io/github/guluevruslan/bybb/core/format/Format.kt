package io.github.guluevruslan.bybb.core.format

object Format {
    fun weight(
        grams: Int,
        decimalSeparator: Char = '.',
        unit: WeightUnit = WeightUnit.KG,
    ): String = formatHundredths(unit.gramsToHundredths(grams.toLong()), decimalSeparator)

    fun set(
        weightGrams: Int,
        reps: Int,
        decimalSeparator: Char = '.',
        unit: WeightUnit = WeightUnit.KG,
    ): String = "${weight(weightGrams, decimalSeparator, unit)}×$reps"

    /** Formats thousandths of a unit as a number, for distances in kilometres. */
    fun thousandths(thousandths: Int, decimalSeparator: Char = '.'): String {
        val negative = thousandths < 0
        val abs = if (negative) -(thousandths.toLong()) else thousandths.toLong()
        val whole = abs / 1000
        val remainder = abs % 1000
        val hundredths = (remainder + 5) / 10
        val carriedWhole = whole + hundredths / 100
        val fraction = hundredths % 100
        val number = if (fraction == 0L) {
            carriedWhole.toString()
        } else {
            val fracText = fraction.toString().padStart(2, '0').trimEnd('0')
            "$carriedWhole$decimalSeparator$fracText"
        }
        return if (negative && number != "0") "-$number" else number
    }

    private fun formatHundredths(hundredths: Long, decimalSeparator: Char): String {
        val negative = hundredths < 0L
        val abs = if (negative) -hundredths else hundredths
        val whole = abs / 100L
        val fraction = abs % 100L
        val number = if (fraction == 0L) {
            whole.toString()
        } else {
            val fracText = fraction.toString().padStart(2, '0').trimEnd('0')
            "$whole$decimalSeparator$fracText"
        }
        return if (negative && number != "0") "-$number" else number
    }

    fun duration(seconds: Int): String {
        val total = if (seconds < 0) 0 else seconds
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val secs = total % 60
        return if (hours > 0) {
            "$hours:${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
        } else {
            "$minutes:${secs.toString().padStart(2, '0')}"
        }
    }
}
