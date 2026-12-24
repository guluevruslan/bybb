package io.github.guluevruslan.bybb.core.input

import io.github.guluevruslan.bybb.core.model.SetValues

class DurationDraft private constructor(
    private val typed: String?,
    private val fixed: Int?,
) {
    val text: String
        get() {
            if (typed != null) {
                if (typed.isEmpty()) return "0:00"
                val padded = typed.padStart(3, '0')
                return "${padded.dropLast(2)}:${padded.takeLast(2)}"
            }
            val total = fixed ?: 0
            return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
        }

    val value: Int?
        get() {
            if (typed != null) {
                val total = typedValue(typed)
                return if (total == 0) null else total
            }
            return fixed
        }

    fun digit(c: Char): DurationDraft {
        if (c !in '0'..'9') return this
        val current = typed ?: ""
        val candidate = (current + c).trimStart('0')
        if (candidate.length > MAX_DIGITS) return this
        if (typedValue(candidate) > SetValues.MAX_SECONDS) return this
        return DurationDraft(candidate, null)
    }

    fun erase(): DurationDraft {
        if (typed != null) {
            if (typed.isEmpty()) return this
            return DurationDraft(typed.dropLast(1), null)
        }
        val current = fixed ?: return this
        val digits = text.replace(":", "").trimStart('0')
        return DurationDraft(digits.dropLast(1), null)
    }

    fun plus(step: Int): DurationDraft = stepped(step.toLong())

    fun minus(step: Int): DurationDraft = stepped(-step.toLong())

    private fun stepped(delta: Long): DurationDraft {
        val current = (value ?: 0).toLong()
        val target = (current + delta).coerceIn(1L, SetValues.MAX_SECONDS.toLong()).toInt()
        return DurationDraft(null, target)
    }

    companion object {
        private const val MAX_DIGITS = 6

        fun of(initialSeconds: Int? = null): DurationDraft {
            val initial = initialSeconds?.coerceIn(1, SetValues.MAX_SECONDS)
            return DurationDraft(null, initial)
        }

        private fun typedValue(digits: String): Int {
            if (digits.isEmpty()) return 0
            val padded = digits.padStart(3, '0')
            val seconds = padded.takeLast(2).toInt()
            val minutes = padded.dropLast(2).toInt()
            return minutes * 60 + seconds
        }
    }
}
