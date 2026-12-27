package io.github.guluevruslan.bybb.ui.settings

import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.format.stepIn
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.ui.item.parseWeightStepGrams

/** The open sheet of the Exercises settings screen. */
enum class SettingsSheet {
    NONE,
    REST,
    EXTEND,
    STEP,
    PREP,
}

/** The open sheet of the App settings screen. */
enum class SettingsAppSheet {
    NONE,
    LOCK,
    LANGUAGE,
    WEIGHT_UNIT,
    THEME,
}

/**
 * Draft values of the open settings sheet. Nothing is written to the stored
 * settings until the sheet is saved; closing it drops this draft.
 */
data class SettingsDraft(
    val sheet: SettingsSheet = SettingsSheet.NONE,
    val wheel: Boolean = false,
    val restSeconds: Int = AppSettings.DEFAULT_REST_SECONDS,
    val restBeforeOff: Int? = null,
    val extendPreset: Int? = null,
    val extendOwn: String = "",
    val stepGrams: Int = AppSettings.DEFAULT_WEIGHT_STEP_GRAMS,
    val ownStep: String? = null,
    val prepSeconds: Int = AppSettings.DEFAULT_PREP_SECONDS,
    val unit: WeightUnit = WeightUnit.KG,
    val storedStepGrams: Int? = null,
) {
    /** The added rest time of the draft, or null when the own value is invalid. */
    val extendValue: Int?
        get() = extendPreset ?: parseExtendOwn(extendOwn)

    val extendValid: Boolean
        get() = extendValue != null

    /** The weight step of the draft in grams, or null when the own value is invalid. */
    val stepValue: Int?
        get() {
            storedStepGrams?.let { return it }
            return if (ownStep != null) parseWeightStepGrams(ownStep, unit) else stepGrams
        }

    val stepValid: Boolean
        get() = stepValue != null

    fun restBy(direction: Int): SettingsDraft {
        val next = when {
            direction > 0 -> ((restSeconds / REST_STEP_SECONDS) + 1) * REST_STEP_SECONDS
            direction < 0 -> if (restSeconds <= 0) {
                MIN_REST_SECONDS
            } else {
                ((restSeconds - 1) / REST_STEP_SECONDS) * REST_STEP_SECONDS
            }
            else -> restSeconds
        }
        return copy(restSeconds = next.coerceIn(MIN_REST_SECONDS, MAX_REST_SECONDS))
    }

    fun withRest(seconds: Int): SettingsDraft = when {
        seconds <= 0 -> if (restSeconds == 0) {
            this
        } else {
            copy(restSeconds = 0, restBeforeOff = restSeconds)
        }
        else -> copy(restSeconds = seconds.coerceIn(1, MAX_REST_SECONDS))
    }

    fun withRestTimer(on: Boolean): SettingsDraft = when {
        on && restSeconds == 0 -> {
            val remembered = restBeforeOff ?: AppSettings.DEFAULT_REST_SECONDS
            copy(restSeconds = remembered.coerceIn(1, MAX_REST_SECONDS))
        }
        !on && restSeconds > 0 -> copy(restSeconds = 0, restBeforeOff = restSeconds)
        else -> this
    }

    fun withExtendPreset(seconds: Int): SettingsDraft = copy(extendPreset = seconds)

    fun withExtendOwn(text: String): SettingsDraft = copy(extendPreset = null, extendOwn = text)

    fun withStepPreset(grams: Int): SettingsDraft =
        copy(stepGrams = grams, ownStep = null, storedStepGrams = null)

    fun withOwnStep(text: String): SettingsDraft = copy(ownStep = text, storedStepGrams = null)

    fun prepBy(delta: Int): SettingsDraft = copy(
        prepSeconds = (prepSeconds + delta).coerceIn(
            AppSettings.MIN_PREP_SECONDS,
            AppSettings.MAX_PREP_SECONDS,
        ),
    )

    companion object {
        private const val REST_STEP_SECONDS = 10
        private const val MIN_REST_SECONDS = AppSettings.MIN_REST_SECONDS
        private const val MAX_REST_SECONDS = AppSettings.MAX_REST_SECONDS

        private fun parseExtendOwn(text: String): Int? =
            text.trim().toIntOrNull()?.takeIf {
                it in AppSettings.MIN_EXTEND_SECONDS..AppSettings.MAX_EXTEND_SECONDS
            }

        fun forRest(settings: AppSettings): SettingsDraft = SettingsDraft(
            sheet = SettingsSheet.REST,
            restSeconds = settings.restSeconds,
        )

        fun forExtend(settings: AppSettings): SettingsDraft {
            val preset = settings.extendSeconds.takeIf { it in AppSettings.EXTEND_PRESETS }
            return SettingsDraft(
                sheet = SettingsSheet.EXTEND,
                extendPreset = preset,
                extendOwn = if (preset == null) settings.extendSeconds.toString() else "",
            )
        }

        fun forStep(
            settings: AppSettings,
            decimalSeparator: Char,
            unit: WeightUnit = settings.weightUnit,
        ): SettingsDraft {
            val step = stepIn(settings.weightStepGrams, unit)
            val known = step in unit.presetStepsGrams
            return SettingsDraft(
                sheet = SettingsSheet.STEP,
                stepGrams = if (known) step else unit.defaultStepGrams,
                ownStep = if (known) null else Format.weight(step, decimalSeparator, unit),
                unit = unit,
                storedStepGrams = settings.weightStepGrams,
            )
        }

        fun forPrep(settings: AppSettings): SettingsDraft = SettingsDraft(
            sheet = SettingsSheet.PREP,
            prepSeconds = settings.prepSeconds,
        )
    }
}
