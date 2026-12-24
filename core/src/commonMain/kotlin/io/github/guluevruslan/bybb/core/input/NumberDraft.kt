package io.github.guluevruslan.bybb.core.input

import io.github.guluevruslan.bybb.core.model.SetValues

class NumberDraft private constructor(
    val text: String,
    private val minValue: Int,
    private val maxValue: Int,
    private val maxDecimals: Int,
    private val unitScale: Int,
    private val replaced: Boolean,
) {
    val value: Int?
        get() = parse(text)

    fun digit(c: Char): NumberDraft {
        if (c !in '0'..'9') return this
        val candidate = when {
            text.isEmpty() -> c.toString()
            !replaced -> c.toString()
            text == "0" -> c.toString()
            else -> text + c
        }
        return if (accepts(candidate)) {
            NumberDraft(candidate, minValue, maxValue, maxDecimals, unitScale, replaced = true)
        } else {
            this
        }
    }

    fun separator(): NumberDraft {
        if (maxDecimals == 0) return this
        if (text.isEmpty() || !replaced) {
            return NumberDraft("0.", minValue, maxValue, maxDecimals, unitScale, replaced = true)
        }
        if (text.contains('.')) return this
        return NumberDraft("$text.", minValue, maxValue, maxDecimals, unitScale, replaced = true)
    }

    fun erase(): NumberDraft {
        if (text.isEmpty()) return this
        val candidate = text.dropLast(1)
        return NumberDraft(candidate, minValue, maxValue, maxDecimals, unitScale, replaced = true)
    }

    fun plus(step: Int): NumberDraft = stepped(step.toLong())

    fun minus(step: Int): NumberDraft = stepped(-step.toLong())

    private fun stepped(delta: Long): NumberDraft {
        val current = value ?: 0
        val target = (current.toLong() + delta).coerceIn(minValue.toLong(), maxValue.toLong()).toInt()
        val nextText = formatUnits(target, unitScale, maxDecimals)
        return NumberDraft(nextText, minValue, maxValue, maxDecimals, unitScale, replaced = false)
    }

    private fun accepts(candidate: String): Boolean {
        val dot = candidate.indexOf('.')
        if (dot >= 0) {
            if (candidate.indexOf('.', dot + 1) >= 0) return false
            if (candidate.length - dot - 1 > maxDecimals) return false
        }
        val parsed = parse(candidate) ?: return false
        return parsed in minValue..maxValue
    }

    private fun parse(input: String): Int? {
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
        var frac = 0L
        for (ch in fracPartText) frac = frac * 10 + (ch - '0')
        repeat(maxDecimals - fracPartText.length) { frac *= 10 }
        var scalePow = 1L
        repeat(maxDecimals) { scalePow *= 10 }
        val fractionScale = unitScale / scalePow
        val total = intPart * unitScale + frac * fractionScale
        if (total > Int.MAX_VALUE) return null
        return total.toInt()
    }

    companion object {
        fun weight(initialGrams: Int? = null): NumberDraft {
            val grams = initialGrams?.coerceIn(0, SetValues.MAX_WEIGHT_GRAMS)
            val text = if (grams == null) "" else formatUnits(grams, 1000, 2)
            return NumberDraft(text, 0, SetValues.MAX_WEIGHT_GRAMS, 2, 1000, replaced = false)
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

        private fun formatUnits(total: Int, unitScale: Int, maxDecimals: Int): String {
            if (maxDecimals == 0) return total.toString()
            val whole = total / unitScale
            val remainder = total % unitScale
            if (remainder == 0) return whole.toString()
            var scalePow = 1
            repeat(maxDecimals) { scalePow *= 10 }
            val fraction = (remainder.toLong() * scalePow + unitScale / 2) / unitScale
            val fracText = fraction.toInt().toString().padStart(maxDecimals, '0').trimEnd('0')
            return if (fracText.isEmpty()) whole.toString() else "$whole.$fracText"
        }
    }
}
