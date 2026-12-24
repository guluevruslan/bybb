package io.github.guluevruslan.bybb.core.workout

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues

/**
 * Rest between sets and weight step of one exercise in a program or workout.
 * It is never read from the global settings.
 */
data class ExerciseSettings(
    val restSeconds: Int,
    val weightStepGrams: Int?,
) {
    init {
        require(restSeconds in 0..MAX_REST_SECONDS && restSeconds % REST_STEP_SECONDS == 0) {
            "restSeconds must be 0..$MAX_REST_SECONDS in steps of $REST_STEP_SECONDS, was $restSeconds"
        }
        require(
            weightStepGrams == null ||
                (weightStepGrams in MIN_STEP_GRAMS..MAX_STEP_GRAMS &&
                    weightStepGrams % STEP_GRANULARITY_GRAMS == 0),
        ) {
            "weightStepGrams must be null or $MIN_STEP_GRAMS..$MAX_STEP_GRAMS in multiples of " +
                "$STEP_GRANULARITY_GRAMS, was $weightStepGrams"
        }
    }

    companion object {
        const val MAX_REST_SECONDS = 600
        const val REST_STEP_SECONDS = 15
        const val MIN_STEP_GRAMS = 100
        const val MAX_STEP_GRAMS = 50_000
        const val STEP_GRANULARITY_GRAMS = 10
        val PRESET_STEPS_GRAMS: List<Int> = listOf(500, 1000, 1250, 2500, 5000)
    }
}

/**
 * One logged set. A warm-up set has no number and is not counted.
 */
data class LoggedSet(
    val values: SetValues,
    val warmUp: Boolean = false,
)

enum class ExerciseStatus {
    PENDING,
    IN_PROGRESS,
}

/**
 * State of the prepared values for the next set of one exercise.
 *
 * Working sets are numbered in order, skipping warm-up sets: the number of a
 * set is one plus the number of working sets before it.
 */
@ConsistentCopyVisibility
data class SetEditor private constructor(
    val kind: SetKind,
    val settings: ExerciseSettings,
    val sets: List<LoggedSet>,
    val lastTimeSets: List<LoggedSet>,
    val preparedValues: SetValues,
    val preparedWarmUp: Boolean,
    val correction: Correction?,
) {
    data class Correction(
        val index: Int,
        val savedPreparedValues: SetValues,
        val savedPreparedWarmUp: Boolean,
    )

    val status: ExerciseStatus
        get() = if (sets.isEmpty()) ExerciseStatus.PENDING else ExerciseStatus.IN_PROGRESS

    val isCorrecting: Boolean
        get() = correction != null

    /** Whether the prepared values are valid for this exercise's set kind. */
    val canSave: Boolean
        get() = preparedValues.isValid(kind)

    val canCorrectPrevious: Boolean
        get() = correction == null && sets.isNotEmpty()

    /** The number the next working set would get. */
    val nextSetNumber: Int
        get() = workingCount(sets) + 1

    /** Typing or stepping values never affects the rest timer. */
    fun withPreparedValues(values: SetValues): SetEditor = copy(preparedValues = values)

    /** Marking or unmarking the next set as warm-up never affects the rest timer. */
    fun withWarmUp(warmUp: Boolean): SetEditor = copy(preparedWarmUp = warmUp)

    fun toggleWarmUp(): SetEditor = copy(preparedWarmUp = !preparedWarmUp)

    /**
     * Logs the prepared values as a new set. The caller starts the rest timer
     * only for this transition.
     */
    fun logSet(): SetEditor {
        require(correction == null) { "cannot log a set while correcting" }
        require(canSave) { "prepared values $preparedValues are not valid for $kind" }
        val logged = sets + LoggedSet(preparedValues, preparedWarmUp)
        return copy(
            sets = logged,
            preparedValues = preferredValues(logged, lastTimeSets, workingCount(logged) + 1),
            preparedWarmUp = false,
            correction = null,
        )
    }

    /**
     * Starts correcting the previous (last) set. The prepared values and
     * warm-up flag are remembered and restored after saving or cancelling.
     */
    fun startCorrection(): SetEditor {
        require(correction == null) { "already correcting" }
        require(sets.isNotEmpty()) { "nothing to correct" }
        val index = sets.lastIndex
        val target = sets[index]
        return copy(
            preparedValues = target.values,
            preparedWarmUp = target.warmUp,
            correction = Correction(index, preparedValues, preparedWarmUp),
        )
    }

    /** Replaces the corrected set in place and restores the prepared values. */
    fun saveCorrection(): SetEditor {
        val c = correction ?: return this
        require(canSave) { "prepared values $preparedValues are not valid for $kind" }
        val updated = sets.toMutableList()
        updated[c.index] = LoggedSet(preparedValues, preparedWarmUp)
        return copy(
            sets = updated,
            preparedValues = c.savedPreparedValues,
            preparedWarmUp = c.savedPreparedWarmUp,
            correction = null,
        )
    }

    /** Leaves the sets as they were and restores the prepared values. */
    fun cancelCorrection(): SetEditor {
        val c = correction ?: return this
        return copy(
            preparedValues = c.savedPreparedValues,
            preparedWarmUp = c.savedPreparedWarmUp,
            correction = null,
        )
    }

    /**
     * Deletes a logged set. Deleting the only set makes the exercise pending again.
     */
    fun deleteSet(index: Int): SetEditor {
        require(index in sets.indices) { "no set at index $index" }
        val c = correction
        // Deleting the corrected set itself leaves the correction first; its
        // saved prepared values are the ones prepared before the correction.
        val base = if (c != null && c.index == index) cancelCorrection() else this
        val deleted = base.sets[index]
        val remaining = base.sets.toMutableList().also { it.removeAt(index) }
        val recomputed = if (deleted.warmUp) {
            null
        } else {
            preferredValues(remaining, lastTimeSets, workingCount(remaining) + 1)
        }
        val active = base.correction
        return when {
            active == null -> base.copy(
                sets = remaining,
                preparedValues = recomputed ?: base.preparedValues,
            )
            active.index > index -> base.copy(
                sets = remaining,
                correction = active.copy(
                    index = active.index - 1,
                    savedPreparedValues = recomputed ?: active.savedPreparedValues,
                ),
            )
            else -> base.copy(
                sets = remaining,
                correction = active.copy(
                    savedPreparedValues = recomputed ?: active.savedPreparedValues,
                ),
            )
        }
    }

    companion object {
        fun create(
            kind: SetKind,
            settings: ExerciseSettings,
            sets: List<LoggedSet> = emptyList(),
            lastTimeSets: List<LoggedSet> = emptyList(),
        ): SetEditor = SetEditor(
            kind = kind,
            settings = settings,
            sets = sets,
            lastTimeSets = lastTimeSets,
            preparedValues = preferredValues(sets, lastTimeSets, workingCount(sets) + 1),
            preparedWarmUp = false,
            correction = null,
        )

        private fun workingCount(sets: List<LoggedSet>): Int = sets.count { !it.warmUp }

        private fun preferredValues(
            sets: List<LoggedSet>,
            lastTimeSets: List<LoggedSet>,
            number: Int,
        ): SetValues {
            val fromLastTime = lastTimeSets.filter { !it.warmUp }
                .getOrNull(number - 1)
                ?.values
            if (fromLastTime != null) return fromLastTime
            return sets.lastOrNull()?.values ?: SetValues()
        }
    }
}
