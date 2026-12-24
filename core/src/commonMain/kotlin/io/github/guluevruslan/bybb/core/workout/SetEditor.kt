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
        require(restSeconds in 0..MAX_REST_SECONDS) {
            "restSeconds must be 0..$MAX_REST_SECONDS, was $restSeconds"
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
            preparedValues = preparedValues(kind, logged, lastTimeSets),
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
            preparedValues(kind, remaining, lastTimeSets)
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
            preparedValues = preparedValues(kind, sets, lastTimeSets),
            preparedWarmUp = false,
            correction = null,
        )

        const val DEFAULT_WEIGHT_GRAMS = 20_000
        const val DEFAULT_REPS = 10
        const val DEFAULT_TIME_SECONDS = 60
        const val DEFAULT_DISTANCE_METERS = 500
        const val DEFAULT_DISTANCE_SECONDS = 120

        private fun workingCount(sets: List<LoggedSet>): Int = sets.count { !it.warmUp }

        /**
         * Values offered for the next set of [kind].
         *
         * Weight and metres prefer the last working set of today, so a weight
         * raised today stays for the next sets; reps and seconds prefer the
         * working set with the same number of the last time. Both fall back to
         * the last working set of the last time, the last warm-up of today and
         * finally the defaults. Only the fields of [kind] are filled.
         */
        fun preparedValues(
            kind: SetKind,
            sets: List<LoggedSet>,
            lastTimeSets: List<LoggedSet>,
        ): SetValues {
            val number = workingCount(sets) + 1
            val todayWorking = sets.filter { !it.warmUp }
            val lastTimeWorking = lastTimeSets.filter { !it.warmUp }
            val sameNumberLastTime = lastTimeWorking.getOrNull(number - 1)?.values
            val lastTodayWorking = todayWorking.lastOrNull()?.values
            val lastLastTimeWorking = lastTimeWorking.lastOrNull()?.values
            val lastWarmUpToday = sets.lastOrNull { it.warmUp }?.values

            fun weight(): Int =
                lastTodayWorking?.weightGrams
                    ?: sameNumberLastTime?.weightGrams
                    ?: lastLastTimeWorking?.weightGrams
                    ?: lastWarmUpToday?.weightGrams
                    ?: DEFAULT_WEIGHT_GRAMS

            fun meters(): Int =
                lastTodayWorking?.meters
                    ?: sameNumberLastTime?.meters
                    ?: lastLastTimeWorking?.meters
                    ?: lastWarmUpToday?.meters
                    ?: DEFAULT_DISTANCE_METERS

            fun reps(): Int =
                sameNumberLastTime?.reps
                    ?: lastTodayWorking?.reps
                    ?: lastLastTimeWorking?.reps
                    ?: lastWarmUpToday?.reps
                    ?: DEFAULT_REPS

            fun seconds(default: Int): Int =
                sameNumberLastTime?.seconds
                    ?: lastTodayWorking?.seconds
                    ?: lastLastTimeWorking?.seconds
                    ?: lastWarmUpToday?.seconds
                    ?: default

            return when (kind) {
                SetKind.WEIGHT_REPS -> SetValues(weightGrams = weight(), reps = reps())
                SetKind.REPS -> SetValues(reps = reps())
                SetKind.TIME -> SetValues(seconds = seconds(DEFAULT_TIME_SECONDS))
                SetKind.DISTANCE_TIME -> SetValues(
                    seconds = seconds(DEFAULT_DISTANCE_SECONDS),
                    meters = meters(),
                )
            }
        }
    }
}
