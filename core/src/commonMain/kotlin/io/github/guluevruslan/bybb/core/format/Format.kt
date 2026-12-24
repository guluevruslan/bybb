package io.github.guluevruslan.bybb.core.format

object Format {
    fun weight(grams: Int, decimalSeparator: Char = '.'): String {
        val negative = grams < 0
        val abs = if (negative) -(grams.toLong()) else grams.toLong()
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

    fun set(weightGrams: Int, reps: Int, decimalSeparator: Char = '.'): String =
        "${weight(weightGrams, decimalSeparator)}×$reps"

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
