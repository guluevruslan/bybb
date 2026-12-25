package io.github.guluevruslan.bybb.ui.past

import io.github.guluevruslan.bybb.core.input.NumberDraft

/**
 * Whole minutes in 1..1000 for the workout duration and activity time.
 * Stepping rounds to multiples of five and never goes below one:
 * 6 -> 5 -> 1 -> 5 -> 10.
 */
data class MinutesDraft(
    val value: Int?,
    val input: NumberDraft? = null,
) {
    val valid: Boolean
        get() = value != null && value in MIN..MAX

    fun text(): String = input?.text?.ifEmpty { "0" } ?: (value ?: 0).toString()

    fun digit(c: Char): MinutesDraft {
        val draft = input ?: NumberDraft.reps(value)
        val next = draft.digit(c)
        return MinutesDraft(next.value, next)
    }

    fun erase(): MinutesDraft {
        val draft = input ?: NumberDraft.reps(value)
        val next = draft.erase()
        return MinutesDraft(next.value, next)
    }

    fun plus(): MinutesDraft = MinutesDraft(step(value ?: 0, up = true), null)

    fun minus(): MinutesDraft = MinutesDraft(step(value ?: 0, up = false), null)

    companion object {
        const val MIN = 1
        const val MAX = 1000
        const val STEP = 5

        fun of(value: Int?): MinutesDraft = MinutesDraft(value?.coerceIn(MIN, MAX), null)

        private fun step(current: Int, up: Boolean): Int {
            val next = if (up) {
                if (current % STEP == 0) current + STEP else ((current / STEP) + 1) * STEP
            } else {
                if (current % STEP == 0) current - STEP else (current / STEP) * STEP
            }
            return next.coerceIn(MIN, MAX)
        }
    }
}
