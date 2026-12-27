package io.github.guluevruslan.bybb.ui.item

import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.settings.AppSettings

enum class ItemKind {
    WEIGHT,
    REPS,
    TIMED,
    ACTIVITY,
}

fun itemKind(section: CatalogSection, kind: SetKind): ItemKind = when {
    section == CatalogSection.ACTIVITY -> ItemKind.ACTIVITY
    kind == SetKind.WEIGHT_REPS -> ItemKind.WEIGHT
    kind == SetKind.REPS -> ItemKind.REPS
    else -> ItemKind.TIMED
}

data class ItemDraft(
    val exerciseId: String,
    val kind: ItemKind,
    val restSeconds: Int = AppSettings.DEFAULT_REST_SECONDS,
    val stepGrams: Int = AppSettings.DEFAULT_WEIGHT_STEP_GRAMS,
    val ownStep: String? = null,
    val prepSeconds: Int = AppSettings.DEFAULT_PREP_SECONDS,
    val minutes: Int = 30,
    val restBeforeOff: Int? = null,
    val unit: WeightUnit = WeightUnit.KG,
    val storedStepGrams: Int? = null,
    /** Set for a draft of an id the library does not know: saving keeps the stored item as is. */
    val preserveStored: Boolean = false,
) {
    fun restBy(direction: Int): ItemDraft {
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

    fun withRest(seconds: Int): ItemDraft = when {
        seconds <= 0 -> if (restSeconds == 0) {
            this
        } else {
            copy(restSeconds = 0, restBeforeOff = restSeconds)
        }
        else -> copy(restSeconds = seconds.coerceIn(1, MAX_REST_SECONDS))
    }

    fun withRestTimer(
        on: Boolean,
        defaultRestSeconds: Int = AppSettings.DEFAULT_REST_SECONDS,
    ): ItemDraft = when {
        on && restSeconds == 0 -> {
            val remembered = restBeforeOff ?: defaultRestSeconds
                .takeIf { it in 1..MAX_REST_SECONDS }
                ?: AppSettings.DEFAULT_REST_SECONDS
            copy(restSeconds = remembered.coerceIn(1, MAX_REST_SECONDS))
        }
        !on && restSeconds > 0 -> copy(restSeconds = 0, restBeforeOff = restSeconds)
        else -> this
    }

    fun prepBy(delta: Int): ItemDraft = copy(
        prepSeconds = (prepSeconds + delta).coerceIn(0, MAX_PREP_SECONDS),
    )

    fun minutesBy(delta: Int): ItemDraft = copy(
        minutes = (minutes + delta).coerceIn(MIN_MINUTES, MAX_MINUTES),
    )

    fun withStep(grams: Int): ItemDraft =
        copy(stepGrams = grams, ownStep = null, storedStepGrams = null)

    fun withOwnStep(text: String): ItemDraft = copy(ownStep = text, storedStepGrams = null)

    val weightStepGrams: Int?
        get() {
            if (kind != ItemKind.WEIGHT) return null
            storedStepGrams?.let { return it }
            val own = ownStep ?: return stepGrams
            return parseOwnStep(own, unit)
        }

    val canSave: Boolean
        get() = kind != ItemKind.WEIGHT || weightStepGrams != null

    companion object {
        private const val MAX_REST_SECONDS = AppSettings.MAX_REST_SECONDS
        private const val MIN_REST_SECONDS = AppSettings.MIN_REST_SECONDS
        private const val REST_STEP_SECONDS = 10
        private const val MAX_PREP_SECONDS = AppSettings.MAX_PREP_SECONDS
        private const val MIN_MINUTES = 5
        private const val MAX_MINUTES = 600

        private fun parseOwnStep(text: String, unit: WeightUnit): Int? =
            parseWeightStepGrams(text, unit)
    }
}

/**
 * Parses a typed weight step in [unit] with an optional comma or dot and up to
 * two decimals. Returns grams within the allowed range of the unit, or null.
 */
fun parseWeightStepGrams(text: String, unit: WeightUnit = WeightUnit.KG): Int? {
    val separator = text.indexOfFirst { it == ',' || it == '.' }
    val wholeText = if (separator < 0) text else text.substring(0, separator)
    val fractionText = if (separator < 0) "" else text.substring(separator + 1)
    if (separator >= 0 && fractionText.isEmpty()) return null
    if (fractionText.any { it !in '0'..'9' }) return null
    if (wholeText.length !in 1..3 || wholeText.any { it !in '0'..'9' }) return null
    if (fractionText.length > 2) return null
    val whole = wholeText.toInt()
    val fraction = if (fractionText.isEmpty()) 0 else fractionText.padEnd(2, '0').toInt()
    val hundredths = whole.toLong() * 100L + fraction
    if (hundredths !in unit.minOwnStepHundredths..unit.maxOwnStepHundredths) return null
    val grams = unit.hundredthsToGrams(hundredths)
    return if (
        grams in AppSettings.MIN_WEIGHT_STEP_GRAMS.toLong()..
            AppSettings.MAX_WEIGHT_STEP_GRAMS.toLong()
    ) {
        grams.toInt()
    } else {
        null
    }
}
