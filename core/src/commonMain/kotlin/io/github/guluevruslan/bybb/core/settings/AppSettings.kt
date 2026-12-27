package io.github.guluevruslan.bybb.core.settings

import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.workout.ExerciseSettings
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer

/** The theme chosen by the user. [SYSTEM] follows the system setting. */
enum class ThemeChoice {
    SYSTEM,
    LIGHT,
    DARK,
}

/** The interface language chosen by the user. [SYSTEM] follows the system locale. */
enum class LanguageChoice {
    SYSTEM,
    RU,
    EN,
}

/**
 * Application-wide defaults.
 *
 * @property restSeconds rest between sets, in seconds, for a new exercise
 *   ([MIN_REST_SECONDS]..[MAX_REST_SECONDS]).
 * @property extendSeconds time added to a running rest by the "+" action,
 *   in seconds ([MIN_EXTEND_SECONDS]..[MAX_EXTEND_SECONDS]).
 * @property weightStepGrams weight step of a new weight exercise, in grams
 *   ([MIN_WEIGHT_STEP_GRAMS]..[MAX_WEIGHT_STEP_GRAMS]).
 * @property prepSeconds preparation before a new timed exercise, in seconds
 *   ([MIN_PREP_SECONDS]..[MAX_PREP_SECONDS]).
 * @property theme chosen theme.
 * @property weightUnit unit of weight shown to the user.
 */
data class AppSettings(
    val restSeconds: Int = DEFAULT_REST_SECONDS,
    val extendSeconds: Int = DEFAULT_EXTEND_SECONDS,
    val weightStepGrams: Int = DEFAULT_WEIGHT_STEP_GRAMS,
    val prepSeconds: Int = DEFAULT_PREP_SECONDS,
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val weightUnit: WeightUnit = WeightUnit.KG,
) {
    init {
        require(restSeconds in MIN_REST_SECONDS..MAX_REST_SECONDS) {
            "restSeconds must be in $MIN_REST_SECONDS..$MAX_REST_SECONDS, was $restSeconds"
        }
        require(extendSeconds in MIN_EXTEND_SECONDS..MAX_EXTEND_SECONDS) {
            "extendSeconds must be in $MIN_EXTEND_SECONDS..$MAX_EXTEND_SECONDS, was $extendSeconds"
        }
        require(weightStepGrams in MIN_WEIGHT_STEP_GRAMS..MAX_WEIGHT_STEP_GRAMS) {
            "weightStepGrams must be in $MIN_WEIGHT_STEP_GRAMS..$MAX_WEIGHT_STEP_GRAMS, " +
                "was $weightStepGrams"
        }
        require(prepSeconds in MIN_PREP_SECONDS..MAX_PREP_SECONDS) {
            "prepSeconds must be in $MIN_PREP_SECONDS..$MAX_PREP_SECONDS, was $prepSeconds"
        }
    }

    companion object {
        const val MIN_REST_SECONDS = 0
        const val MAX_REST_SECONDS = ExerciseSettings.MAX_REST_SECONDS
        const val DEFAULT_REST_SECONDS = 90

        const val MIN_EXTEND_SECONDS = 1
        const val MAX_EXTEND_SECONDS = 300
        const val DEFAULT_EXTEND_SECONDS = RestTimer.DEFAULT_EXTEND_SECONDS
        val EXTEND_PRESETS: List<Int> = listOf(5, 10, 15, 20, 30)

        const val MIN_WEIGHT_STEP_GRAMS = ExerciseSettings.MIN_STEP_GRAMS
        const val MAX_WEIGHT_STEP_GRAMS = ExerciseSettings.MAX_STEP_GRAMS
        const val DEFAULT_WEIGHT_STEP_GRAMS = 2500
        val WEIGHT_STEP_PRESETS: List<Int> = ExerciseSettings.PRESET_STEPS_GRAMS

        const val MIN_PREP_SECONDS = 0
        const val MAX_PREP_SECONDS = SetTimer.MAX_PREP_SECONDS
        const val DEFAULT_PREP_SECONDS = SetTimer.DEFAULT_PREP_SECONDS

        /** Parses a stored rest value; a missing, broken or out-of-range one gives the default. */
        fun restSecondsOr(raw: String?): Int {
            val value = raw?.toIntOrNull() ?: return DEFAULT_REST_SECONDS
            return if (value in MIN_REST_SECONDS..MAX_REST_SECONDS) value else DEFAULT_REST_SECONDS
        }

        /** Parses a stored extend value; a missing, broken or out-of-range one gives the default. */
        fun extendSecondsOr(raw: String?): Int {
            val value = raw?.toIntOrNull() ?: return DEFAULT_EXTEND_SECONDS
            return if (value in MIN_EXTEND_SECONDS..MAX_EXTEND_SECONDS) value else DEFAULT_EXTEND_SECONDS
        }

        /** Parses a stored step; a missing, broken or out-of-range one gives the default. */
        fun weightStepGramsOr(raw: String?): Int {
            val value = raw?.toIntOrNull() ?: return DEFAULT_WEIGHT_STEP_GRAMS
            return if (value in MIN_WEIGHT_STEP_GRAMS..MAX_WEIGHT_STEP_GRAMS) {
                value
            } else {
                DEFAULT_WEIGHT_STEP_GRAMS
            }
        }

        /** Parses a stored prep value; a missing, broken or out-of-range one gives the default. */
        fun prepSecondsOr(raw: String?): Int {
            val value = raw?.toIntOrNull() ?: return DEFAULT_PREP_SECONDS
            return if (value in MIN_PREP_SECONDS..MAX_PREP_SECONDS) value else DEFAULT_PREP_SECONDS
        }

        /** Parses a stored theme name; a missing or unknown one gives [ThemeChoice.SYSTEM]. */
        fun themeOr(raw: String?): ThemeChoice =
            ThemeChoice.entries.firstOrNull { it.name == raw } ?: ThemeChoice.SYSTEM

        /** Parses a stored weight unit name; a missing or unknown one gives [WeightUnit.KG]. */
        fun weightUnitOr(raw: String?): WeightUnit =
            WeightUnit.entries.firstOrNull { it.name == raw } ?: WeightUnit.KG
    }
}
