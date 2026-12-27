package io.github.guluevruslan.bybb.core.input

import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.SetValues

class NumberDraft private constructor(
    val text: String,
    private val minValue: Int,
    private val maxValue: Int,
    private val maxDecimals: Int,
    private val unitScale: Int,
    private val replaced: Boolean,
    private val weightUnit: WeightUnit? = null,
) {
    val value: Int?
        get() {
            val raw = parseRaw(text) ?: return null
            val external = externalOf(raw)
            if (external < Int.MIN_VALUE || external > Int.MAX_VALUE) return null
            return external.toInt()
        }

    fun digit(c: Char): NumberDraft {
        if (c !in '0'..'9') return this
        val candidate = when {
            text.isEmpty() -> c.toString()
            !replaced -> c.toString()
            text == "0" -> c.toString()
            else -> text + c
        }
        return if (accepts(candidate)) copyText(candidate, replaced = true) else this
    }

    fun separator(): NumberDraft {
        if (maxDecimals == 0) return this
        if (text.isEmpty() || !replaced) {
            return copyText("0.", replaced = true)
        }
        if (text.contains('.')) return this
        return copyText("$text.", replaced = true)
    }

    fun erase(): NumberDraft {
        if (text.isEmpty()) return this
        return copyText(text.dropLast(1), replaced = true)
    }

    fun plus(step: Int): NumberDraft = stepped(step.toLong())

    fun minus(step: Int): NumberDraft = stepped(-step.toLong())

    private fun copyText(next: String, replaced: Boolean): NumberDraft =
        NumberDraft(next, minValue, maxValue, maxDecimals, unitScale, replaced, weightUnit)

    /**
     * Steps by [delta] in the external unit (grams for weight) and clamps to
     * the limits. Stepping itself happens in hundredths of the shown unit for
     * weights, so the shown number stays exact.
     */
    private fun stepped(delta: Long): NumberDraft {
        val currentRaw = parseRaw(text) ?: 0L
        val deltaRaw = if (weightUnit != null) {
            weightUnit.gramsToHundredths(delta)
        } else {
            delta
        }
        val (minRaw, maxRaw) = rawBounds()
        val target = (currentRaw + deltaRaw).coerceIn(minRaw, maxRaw)
        val nextText = formatUnits(target, unitScale, maxDecimals)
        return copyText(nextText, replaced = false)
    }

    private fun rawBounds(): Pair<Long, Long> {
        val unit = weightUnit ?: return minValue.toLong() to maxValue.toLong()
        val min = minValue.toLong()
        val max = maxValue.toLong()
        var low = unit.gramsToHundredths(min)
        while (low > 0L && unit.hundredthsToGrams(low) > min) low -= 1
        while (unit.hundredthsToGrams(low) < min) low += 1
        var high = unit.gramsToHundredths(max)
        while (high > 0L && unit.hundredthsToGrams(high) > max) high -= 1
        while (unit.hundredthsToGrams(high + 1) <= max) high += 1
        return low to high
    }

    private fun accepts(candidate: String): Boolean {
        val dot = candidate.indexOf('.')
        if (dot >= 0) {
            if (candidate.indexOf('.', dot + 1) >= 0) return false
            if (candidate.length - dot - 1 > maxDecimals) return false
        }
        val raw = parseRaw(candidate) ?: return false
        val external = externalOf(raw)
        return external in minValue.toLong()..maxValue.toLong()
    }

    private fun externalOf(raw: Long): Long =
        if (weightUnit != null) weightUnit.hundredthsToGrams(raw) else raw

    private fun parseRaw(input: String): Long? {
        if (input.isEmpty()) return null
        val dot = input.indexOf('.')
        if (dot >= 0 && input.indexOf('.', dot + 1) >= 0) return null
        val intPartText = if (dot >= 0) input.substring(0, dot) else input
        val fracPartText = if (dot >= 0) input.substring(dot + 1) else ""
        if (intPartText.any { it !in '0'..'9' }) return null
        if (fracPartText.any { it !in '0'..'9' }) return null
        if (fracPartText.length > maxDecimals) return null
        if (intPartText.isEmpty() && fracPartText.isEmpty()) return null
        val intPart = if (intPartText.isEmpty()) 0L else intPartText.toLongOrNull() ?: return null
        if (intPart > Int.MAX_VALUE / unitScale) return null
        var frac = 0L
        for (ch in fracPartText) frac = frac * 10 + (ch - '0')
        repeat(maxDecimals - fracPartText.length) { frac *= 10 }
        var scalePow = 1L
        repeat(maxDecimals) { scalePow *= 10 }
        val fractionScale = unitScale / scalePow
        val total = intPart * unitScale + frac * fractionScale
        if (total > Int.MAX_VALUE) return null
        return total
    }

    companion object {
        fun weight(
            initialGrams: Int? = null,
            unit: WeightUnit = WeightUnit.KG,
        ): NumberDraft {
            val grams = initialGrams?.coerceIn(0, SetValues.MAX_WEIGHT_GRAMS)
            val text = if (grams == null) {
                ""
            } else {
                formatUnits(unit.gramsToHundredths(grams.toLong()), 100, 2)
            }
            return NumberDraft(
                text = text,
                minValue = 0,
                maxValue = SetValues.MAX_WEIGHT_GRAMS,
                maxDecimals = 2,
                unitScale = 100,
                replaced = false,
                weightUnit = unit,
            )
        }

        fun reps(initial: Int? = null): NumberDraft {
            val count = initial?.coerceIn(1, SetValues.MAX_REPS)
            val text = count?.toString() ?: ""
            return NumberDraft(text, 1, SetValues.MAX_REPS, 0, 1, replaced = false)
        }

        fun seconds(initial: Int? = null): NumberDraft {
            val value = initial?.coerceIn(1, SetValues.MAX_SECONDS)
            val text = value?.toString() ?: ""
            return NumberDraft(text, 1, SetValues.MAX_SECONDS, 0, 1, replaced = false)
        }

        fun meters(initial: Int? = null): NumberDraft {
            val value = initial?.coerceIn(1, SetValues.MAX_METERS)
            val text = value?.toString() ?: ""
            return NumberDraft(text, 1, SetValues.MAX_METERS, 0, 1, replaced = false)
        }

        private fun formatUnits(total: Long, unitScale: Int, maxDecimals: Int): String {
            if (maxDecimals == 0) return total.toString()
            val whole = total / unitScale
            val remainder = total % unitScale
            if (remainder == 0L) return whole.toString()
            var scalePow = 1L
            repeat(maxDecimals) { scalePow *= 10 }
            val fraction = (remainder * scalePow + unitScale / 2) / unitScale
            val fracText = fraction.toString().padStart(maxDecimals, '0').trimEnd('0')
            return if (fracText.isEmpty()) whole.toString() else "$whole.$fracText"
        }
    }
}
