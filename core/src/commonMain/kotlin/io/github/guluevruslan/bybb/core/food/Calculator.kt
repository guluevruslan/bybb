package io.github.guluevruslan.bybb.core.food

import io.github.guluevruslan.bybb.core.body.HEIGHT_MAX_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.HEIGHT_MIN_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.Sex
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** Daily activity levels and their multipliers. */
enum class Activity(val factor: Double) {
    LOW(1.2),
    LIGHT(1.375),
    MEDIUM(1.55),
    HIGH(1.725),
}

/** Resting energy formulas. Katch-McArdle needs the body fat percentage. */
enum class Formula {
    MIFFLIN,
    HARRIS,
    KATCH,
}

/**
 * Input of the calorie calculator.
 *
 * [heightMillimetres] is millimetres, [weightTenthsKg] and [goalWeightTenthsKg] are
 * tenths of a kilogram, [bodyFatTenthsPercent] is tenths of a percent and
 * [tempoHundredthsKgPerWeek] is hundredths of a kilogram per week.
 */
data class CalculatorInput(
    val sex: Sex,
    val ageYears: Int,
    val heightMillimetres: Int,
    val weightTenthsKg: Int,
    val bodyFatTenthsPercent: Int? = null,
    val activity: Activity,
    val formula: Formula,
    val goalWeightTenthsKg: Int,
    val tempoHundredthsKgPerWeek: Int,
) {
    init {
        require(ageYears in MIN_AGE_YEARS..MAX_AGE_YEARS) { "age out of range: $ageYears" }
        require(weightTenthsKg in MIN_WEIGHT_TENTHS..MAX_WEIGHT_TENTHS) {
            "weight out of range: $weightTenthsKg"
        }
        require(heightMillimetres in HEIGHT_MIN_MILLIMETRES..HEIGHT_MAX_MILLIMETRES) {
            "height out of range: $heightMillimetres"
        }
        require(bodyFatTenthsPercent == null || bodyFatTenthsPercent in MIN_FAT_TENTHS..MAX_FAT_TENTHS) {
            "body fat out of range: $bodyFatTenthsPercent"
        }
        require(goalWeightTenthsKg in MIN_WEIGHT_TENTHS..MAX_WEIGHT_TENTHS) {
            "goal weight out of range: $goalWeightTenthsKg"
        }
        require(tempoHundredthsKgPerWeek >= 0) { "tempo must not be negative: $tempoHundredthsKgPerWeek" }
        require(formula != Formula.KATCH || bodyFatTenthsPercent != null) {
            "Katch-McArdle needs the body fat percentage"
        }
    }

    companion object {
        const val MIN_AGE_YEARS = 10
        const val MAX_AGE_YEARS = 120
        const val MIN_WEIGHT_TENTHS = 300 // 30 kg
        const val MAX_WEIGHT_TENTHS = 3000 // 300 kg
        const val MIN_FAT_TENTHS = 30 // 3 %
        const val MAX_FAT_TENTHS = 700 // 70 %
    }
}

/**
 * Result of the calculator. [minor] is true for an age below 18 and [limited] is true
 * when resting stopped the target (maintain + change < resting).
 */
data class CalculatorResult(
    val restingKcal: Int,
    val maintainKcal: Int,
    val targetKcal: Int,
    val macros: Macros,
    val weeks: Int?,
    val minor: Boolean = false,
    val limited: Boolean = false,
)

/** Calorie and macro calculator. Doubles inside, rounding only in the result. */
object Calculator {
    /** Kilocalories in one kilogram per week of pace. */
    const val KCAL_PER_KG_PER_WEEK = 1100.0

    /** The smallest pace that gives a number of weeks. */
    const val MIN_PACE_KG_PER_WEEK = 0.05

    /** The smallest share of the target calories that carbohydrates always get. */
    const val MIN_CARBS_SHARE = 0.25

    /** Grams of protein per kilogram of the macro weight. */
    const val PROTEIN_G_PER_KG = 1.8

    /** Grams of fat per kilogram of the macro weight. */
    const val FAT_G_PER_KG = 0.9

    fun calculate(input: CalculatorInput): CalculatorResult {
        val weightKg = input.weightTenthsKg / 10.0
        val heightCm = input.heightMillimetres / 10.0
        val age = input.ageYears.toDouble()
        val resting = restingKcal(input.sex, age, heightCm, weightKg, input.bodyFatTenthsPercent, input.formula)
        val maintain = resting * input.activity.factor
        val tempoKgPerWeek = input.tempoHundredthsKgPerWeek / 100.0
        val direction = when {
            input.goalWeightTenthsKg > input.weightTenthsKg -> 1
            input.goalWeightTenthsKg < input.weightTenthsKg -> -1
            else -> 0
        }
        val rawTarget = maintain + direction * tempoKgPerWeek * KCAL_PER_KG_PER_WEEK
        val target = maxOf(rawTarget, resting)
        val goalKg = input.goalWeightTenthsKg / 10.0
        // Protein and fat follow the goal weight when losing weight, otherwise the current weight.
        val macroWeightKg = if (input.goalWeightTenthsKg < input.weightTenthsKg) goalKg else weightKg
        var protein = PROTEIN_G_PER_KG * macroWeightKg
        var fat = FAT_G_PER_KG * macroWeightKg
        val proteinFatKcal = 4.0 * protein + 9.0 * fat
        val maxMacroKcal = (1.0 - MIN_CARBS_SHARE) * target
        if (proteinFatKcal > maxMacroKcal) {
            val factor = maxMacroKcal / proteinFatKcal
            protein *= factor
            fat *= factor
        }
        val targetKcal = target.roundToInt()
        val proteinGrams = floorMacros(protein)
        val fatGrams = floorMacros(fat)
        val carbs = ((targetKcal - 4 * proteinGrams - 9 * fatGrams) / 4.0).coerceAtLeast(0.0)
        val realPace = abs(target - maintain) / KCAL_PER_KG_PER_WEEK
        val weeks = if (direction == 0 || realPace <= MIN_PACE_KG_PER_WEEK) {
            null
        } else {
            ceil(abs(goalKg - weightKg) / realPace - 1e-9).toInt()
        }
        return CalculatorResult(
            restingKcal = resting.roundToInt(),
            maintainKcal = maintain.roundToInt(),
            targetKcal = targetKcal,
            macros = Macros(
                protein = proteinGrams,
                fat = fatGrams,
                carbs = roundMacros(carbs),
            ),
            weeks = weeks,
            minor = input.ageYears < ADULT_AGE,
            limited = rawTarget < resting,
        )
    }

    private const val ADULT_AGE = 18

    private fun restingKcal(
        sex: Sex,
        age: Double,
        heightCm: Double,
        weightKg: Double,
        bodyFatTenthsPercent: Int?,
        formula: Formula,
    ): Double = when (formula) {
        Formula.MIFFLIN -> 10.0 * weightKg + 6.25 * heightCm - 5.0 * age + if (sex == Sex.MALE) 5.0 else -161.0
        Formula.HARRIS -> if (sex == Sex.MALE) {
            88.362 + 13.397 * weightKg + 4.799 * heightCm - 5.677 * age
        } else {
            447.593 + 9.247 * weightKg + 3.098 * heightCm - 4.330 * age
        }
        Formula.KATCH -> {
            val fatPercent = bodyFatTenthsPercent!! / 10.0
            370.0 + 21.6 * weightKg * (1.0 - fatPercent / 100.0)
        }
    }

    private fun roundMacros(value: Double): Int = value.roundToInt().coerceIn(Macros.MIN, Macros.MAX)

    private fun floorMacros(value: Double): Int = floor(value).toInt().coerceIn(Macros.MIN, Macros.MAX)
}
