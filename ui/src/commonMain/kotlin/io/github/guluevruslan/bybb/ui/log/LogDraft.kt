package io.github.guluevruslan.bybb.ui.log

import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.format.stepIn
import io.github.guluevruslan.bybb.core.input.DurationDraft
import io.github.guluevruslan.bybb.core.input.NumberDraft
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.LoggedSet
import io.github.guluevruslan.bybb.core.workout.SetEditor
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.past.MinutesDraft

/** The two value fields of a set: weight or metres, then reps or seconds. */
enum class LogField {
    FIRST,
    SECOND,
}

/** The keypad draft of the field that is being typed. */
sealed interface LogInput {
    data class Number(val draft: NumberDraft) : LogInput
    data class Duration(val draft: DurationDraft) : LogInput
}

/**
 * The set being corrected, its stored values and the values that were
 * prepared before the correction started.
 */
data class LogCorrection(
    val setId: String,
    val savedValues: SetValues,
    val savedWarmUp: Boolean,
    val originalValues: SetValues = SetValues(),
    val originalWarmUp: Boolean = false,
    val afterStop: Boolean = false,
)

/**
 * Immutable state of the log screen's values and keypad. Every action returns
 * a new draft, so the screen stays a pure function of its state.
 */
data class LogDraft(
    val itemId: String,
    val kind: SetKind,
    val weightStepGrams: Int?,
    val values: SetValues,
    val warmUp: Boolean = false,
    val field: LogField? = null,
    val input: LogInput? = null,
    val correction: LogCorrection? = null,
    /** Whole minutes of a past workout's duration or activity; null for a set. */
    val minutes: MinutesDraft? = null,
    /** The unit of weight the draft shows and steps in; restored drafts keep their unit. */
    val unit: WeightUnit = WeightUnit.KG,
) {
    private val hasFirst: Boolean
        get() = kind == SetKind.WEIGHT_REPS || kind == SetKind.DISTANCE_TIME

    private fun hasField(field: LogField): Boolean = field == LogField.SECOND || hasFirst

    private fun isWeight(field: LogField): Boolean =
        field == LogField.FIRST && kind == SetKind.WEIGHT_REPS

    private fun isMetres(field: LogField): Boolean =
        field == LogField.FIRST && kind == SetKind.DISTANCE_TIME

    private fun isReps(field: LogField): Boolean =
        field == LogField.SECOND && (kind == SetKind.WEIGHT_REPS || kind == SetKind.REPS)

    private fun isSeconds(field: LogField): Boolean =
        field == LogField.SECOND && (kind == SetKind.TIME || kind == SetKind.DISTANCE_TIME)

    private fun valueOf(field: LogField): Int? = when {
        isWeight(field) -> values.weightGrams
        isMetres(field) -> values.meters
        isReps(field) -> values.reps
        isSeconds(field) -> values.seconds
        else -> null
    }

    private fun valuesWith(field: LogField, value: Int?): SetValues = when {
        isWeight(field) -> values.copy(weightGrams = value)
        isMetres(field) -> values.copy(meters = value)
        isReps(field) -> values.copy(reps = value)
        isSeconds(field) -> values.copy(seconds = value)
        else -> values
    }

    private fun isValid(field: LogField): Boolean {
        val value = valueOf(field) ?: return false
        return when {
            isWeight(field) -> value in 0..SetValues.MAX_WEIGHT_GRAMS
            isMetres(field) -> value in 1..SetValues.MAX_METERS
            isReps(field) -> value in 1..SetValues.MAX_REPS
            isSeconds(field) -> value in 1..SetValues.MAX_SECONDS
            else -> true
        }
    }

    /** The first field whose value is not valid, or null when the set can be logged. */
    val problem: LogField?
        get() = if (minutes != null) {
            if (minutes.valid) null else LogField.SECOND
        } else {
            when {
                hasFirst && !isValid(LogField.FIRST) -> LogField.FIRST
                !isValid(LogField.SECOND) -> LogField.SECOND
                else -> null
            }
        }

    /** Steps the field down, discarding typed input. */
    fun minus(field: LogField): LogDraft = step(field, up = false)

    /** Steps the field up, discarding typed input. */
    fun plus(field: LogField): LogDraft = step(field, up = true)

    private fun step(field: LogField, up: Boolean): LogDraft {
        if (!hasField(field)) return this
        val currentMinutes = minutes
        if (currentMinutes != null) {
            if (field != LogField.SECOND) return this
            val next = if (up) currentMinutes.plus() else currentMinutes.minus()
            return copy(minutes = next, input = null)
        }
        val next: Int = when {
            isWeight(field) -> {
                val step = stepIn(weightStepGrams ?: DEFAULT_WEIGHT_STEP_GRAMS, unit)
                val draft = NumberDraft.weight(values.weightGrams, unit)
                val stepped = if (up) draft.plus(step) else draft.minus(step)
                stepped.value ?: 0
            }

            isReps(field) -> {
                val draft = NumberDraft.reps(values.reps)
                val stepped = if (up) draft.plus(1) else draft.minus(1)
                stepped.value ?: 1
            }

            isSeconds(field) -> {
                val draft = DurationDraft.of(values.seconds)
                val step = if (correction?.afterStop == true) AFTER_STOP_SECONDS_STEP else SECONDS_STEP
                val stepped = if (up) draft.plus(step) else draft.minus(step)
                stepped.value ?: 1
            }

            isMetres(field) -> stepMetres(values.meters, up)
            else -> return this
        }
        return copy(values = valuesWith(field, next), input = null)
    }

    private fun stepMetres(current: Int?, up: Boolean): Int {
        val value = current ?: 0
        val next = if (up) {
            ((value / METERS_STEP) + 1L) * METERS_STEP
        } else {
            (((value - 1L).coerceAtLeast(0L)) / METERS_STEP) * METERS_STEP
        }
        return next.coerceIn(1L, SetValues.MAX_METERS.toLong()).toInt()
    }

    /** Opens the keypad for [field]; opening the open field again closes it. */
    fun open(field: LogField): LogDraft {
        if (!hasField(field)) return this
        return if (this.field == field) {
            copy(field = null, input = null)
        } else {
            copy(field = field, input = null)
        }
    }

    /** Moves from the first field to the second; from the second closes the keypad. */
    fun next(): LogDraft = when (field) {
        null -> this
        LogField.FIRST -> if (hasField(LogField.SECOND)) {
            copy(field = LogField.SECOND, input = null)
        } else {
            copy(field = null, input = null)
        }

        LogField.SECOND -> copy(field = null, input = null)
    }

    fun digit(c: Char): LogDraft {
        val currentField = field ?: return this
        if (!hasField(currentField)) return this
        val currentMinutes = minutes
        if (currentMinutes != null) {
            if (currentField != LogField.SECOND) return this
            return copy(minutes = currentMinutes.digit(c))
        }
        if (isSeconds(currentField)) {
            val draft = (input as? LogInput.Duration)?.draft ?: DurationDraft.of(values.seconds)
            val next = draft.digit(c)
            return copy(
                values = valuesWith(currentField, next.value),
                input = LogInput.Duration(next),
            )
        }
        val draft = (input as? LogInput.Number)?.draft ?: numberDraftFor(currentField)
        val next = draft.digit(c)
        return copy(
            values = valuesWith(currentField, next.value),
            input = LogInput.Number(next),
        )
    }

    /** Adds the decimal separator; only the weight field accepts it. */
    fun separator(): LogDraft {
        val currentField = field ?: return this
        if (minutes != null) return this
        if (!isWeight(currentField)) return this
        val draft = (input as? LogInput.Number)?.draft ?: numberDraftFor(currentField)
        val next = draft.separator()
        return copy(
            values = valuesWith(currentField, next.value),
            input = LogInput.Number(next),
        )
    }

    fun erase(): LogDraft {
        val currentField = field ?: return this
        if (!hasField(currentField)) return this
        val currentMinutes = minutes
        if (currentMinutes != null) {
            if (currentField != LogField.SECOND) return this
            return copy(minutes = currentMinutes.erase())
        }
        if (isSeconds(currentField)) {
            val draft = (input as? LogInput.Duration)?.draft ?: DurationDraft.of(values.seconds)
            val next = draft.erase()
            return copy(
                values = valuesWith(currentField, next.value),
                input = LogInput.Duration(next),
            )
        }
        val draft = (input as? LogInput.Number)?.draft ?: numberDraftFor(currentField)
        val next = draft.erase()
        return copy(
            values = valuesWith(currentField, next.value),
            input = LogInput.Number(next),
        )
    }

    private fun numberDraftFor(field: LogField): NumberDraft = when {
        isWeight(field) -> NumberDraft.weight(values.weightGrams, unit)
        isMetres(field) -> NumberDraft.meters(values.meters)
        isReps(field) -> NumberDraft.reps(values.reps)
        else -> NumberDraft.reps(values.reps)
    }

    /** The big number in a value block. */
    fun text(field: LogField, decimalSeparator: Char = '.'): String {
        if (!hasField(field)) return "0"
        val currentMinutes = minutes
        if (currentMinutes != null) {
            return if (field == LogField.SECOND) currentMinutes.text() else "0"
        }
        if (this.field == field && input != null) {
            return when (val typed = input) {
                is LogInput.Number -> {
                    val text = typed.draft.text.ifEmpty { "0" }
                    if (decimalSeparator == '.') text else text.replace('.', decimalSeparator)
                }

                is LogInput.Duration -> typed.draft.text
            }
        }
        return when {
            isWeight(field) -> Format.weight(values.weightGrams ?: 0, decimalSeparator, unit)
            isMetres(field) -> (values.meters ?: 0).toString()
            isReps(field) -> (values.reps ?: 0).toString()
            isSeconds(field) -> Format.duration(values.seconds ?: 0)
            else -> "0"
        }
    }

    fun toggleWarmUp(): LogDraft = copy(warmUp = !warmUp, field = null, input = null)

    /**
     * Whether a correction has been changed and is valid: its values or its
     * warm-up mark differ from the original set and can be saved.
     */
    val changed: Boolean
        get() {
            val saved = correction ?: return false
            if (values == saved.originalValues && warmUp == saved.originalWarmUp) return false
            return problem == null
        }

    /**
     * Called after a timer is stopped and [set] is already logged: its values
     * stay open for correction, while the values prepared for the next set
     * with this set counted and a cleared warm-up mark are saved for later.
     */
    fun afterStop(set: WorkoutSet, sets: List<WorkoutSet>, last: List<WorkoutSet>): LogDraft {
        val counted = if (sets.any { it.id == set.id }) sets else sets + set
        val nextValues = SetEditor.preparedValues(
            kind,
            counted.map { LoggedSet(it.values, it.warmUp) },
            last.map { LoggedSet(it.values, it.warmUp) },
        )
        return copy(
            values = set.values,
            warmUp = set.warmUp,
            correction = LogCorrection(
                setId = set.id,
                savedValues = nextValues,
                savedWarmUp = false,
                originalValues = set.values,
                originalWarmUp = set.warmUp,
                afterStop = true,
            ),
            field = null,
            input = null,
        )
    }

    /** Starts correcting [set]: its values fill the fields, the old ones are saved. */
    fun startCorrection(set: WorkoutSet): LogDraft {
        if (correction != null) return copy(field = null, input = null)
        return copy(
            values = set.values,
            warmUp = set.warmUp,
            correction = LogCorrection(
                setId = set.id,
                savedValues = values,
                savedWarmUp = warmUp,
                originalValues = set.values,
                originalWarmUp = set.warmUp,
            ),
            field = null,
            input = null,
        )
    }

    /** Leaves the corrected set as it was and restores the saved values. */
    fun cancelCorrection(): LogDraft = restoreCorrection()

    /** Called after saving a correction: the saved values and warm-up mark return. */
    fun afterCorrection(): LogDraft = restoreCorrection()

    private fun restoreCorrection(): LogDraft {
        val saved = correction
        return if (saved == null) {
            copy(field = null, input = null)
        } else {
            copy(
                values = saved.savedValues,
                warmUp = saved.savedWarmUp,
                correction = null,
                field = null,
                input = null,
            )
        }
    }

    /**
     * Called after a set is logged: a warm-up flag resets and the prepared
     * values follow the rule with the just logged set counted. After a
     * correction [sets] are the sets with the corrected one already replaced:
     * if the saved values were still the prepared ones, they are prepared anew
     * from these sets; if the user had changed them, the saved values return.
     */
    fun afterLog(sets: List<WorkoutSet>, last: List<WorkoutSet>): LogDraft {
        val saved = correction
        if (saved != null) {
            val lastTime = last.map { LoggedSet(it.values, it.warmUp) }
            val before = sets.map { set ->
                val original = if (set.id == saved.setId) {
                    set.copy(values = saved.originalValues, warmUp = saved.originalWarmUp)
                } else {
                    set
                }
                LoggedSet(original.values, original.warmUp)
            }
            val nextValues = restoredOrPrepared(
                saved,
                before,
                sets.map { LoggedSet(it.values, it.warmUp) },
                lastTime,
            )
            return copy(
                values = nextValues,
                warmUp = saved.savedWarmUp,
                correction = null,
                field = null,
                input = null,
            )
        }
        val today = sets.map { LoggedSet(it.values, it.warmUp) }
        val lastTime = last.map { LoggedSet(it.values, it.warmUp) }
        return copy(
            values = SetEditor.preparedValues(kind, today, lastTime),
            warmUp = false,
            correction = null,
            field = null,
            input = null,
        )
    }

    /**
     * Called after the corrected set is deleted: [before] are the sets with
     * the deleted one in its original values. Like [afterLog], prepared values
     * are calculated anew, while values the user had changed stay.
     */
    fun afterDelete(before: List<WorkoutSet>, setId: String, last: List<WorkoutSet>): LogDraft {
        val saved = correction ?: return restoreCorrection()
        val original = WorkoutSet(
            id = setId,
            values = saved.originalValues,
            warmUp = saved.originalWarmUp,
        )
        val withOriginal = if (before.any { it.id == setId }) {
            before.map { if (it.id == setId) original else it }
        } else {
            before + original
        }
        val remaining = withOriginal.filterNot { it.id == setId }
        val lastTime = last.map { LoggedSet(it.values, it.warmUp) }
        val nextValues = restoredOrPrepared(
            saved,
            withOriginal.map { LoggedSet(it.values, it.warmUp) },
            remaining.map { LoggedSet(it.values, it.warmUp) },
            lastTime,
        )
        return copy(
            values = nextValues,
            warmUp = saved.savedWarmUp,
            correction = null,
            field = null,
            input = null,
        )
    }

    private fun restoredOrPrepared(
        saved: LogCorrection,
        before: List<LoggedSet>,
        after: List<LoggedSet>,
        lastTime: List<LoggedSet>,
    ): SetValues {
        val preparedBefore = SetEditor.preparedValues(kind, before, lastTime)
        return if (saved.savedValues == preparedBefore) {
            SetEditor.preparedValues(kind, after, lastTime)
        } else {
            saved.savedValues
        }
    }

    companion object {
        const val DEFAULT_WEIGHT_STEP_GRAMS = 2500
        const val SECONDS_STEP = 5
        const val AFTER_STOP_SECONDS_STEP = 1
        const val METERS_STEP = 50
    }
}
