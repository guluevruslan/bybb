package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.body.HEIGHT_MAX_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.HEIGHT_MIN_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.CalculatorInput
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.format.WeightUnit
import kotlinx.datetime.LocalDate

/** Where the calculator returns after it closes. */
enum class CalcOrigin {
    SETUP,
    NORM,
}

/** Where the calculator takes its numbers from. */
enum class CalcSource {
    PARAMS,
    HAND,
}

/** The pace of the goal in hundredths of a kilogram per week. */
enum class CalcTempo(val hundredthsKgPerWeek: Int) {
    SLOW(25),
    NORMAL(50),
    FAST(75),
}

/** The body values copied into the manual form when the calculator opens. */
data class CalcSeed(
    val sex: Sex? = null,
    val ageText: String = "",
    val heightText: String = "",
    val weightText: String = "",
    val bodyFatText: String = "",
)

/** The open calculator with all its input. */
data class CalcUi(
    val origin: CalcOrigin,
    val source: CalcSource = CalcSource.PARAMS,
    val sex: Sex? = null,
    val ageText: String = "",
    val heightText: String = "",
    val weightText: String = "",
    val bodyFatText: String = "",
    val goalWeightText: String = "",
    val updateParams: Boolean = true,
    val activity: Activity = Activity.LIGHT,
    val tempo: CalcTempo = CalcTempo.NORMAL,
    val formula: Formula = Formula.MIFFLIN,
)

/** Keeps digits only, at most three of them. */
fun cleanCalcInt(text: String): String {
    val out = StringBuilder()
    for (c in text) {
        if (c in '0'..'9' && out.length < 3) out.append(c)
    }
    return out.toString()
}

private fun rawCalcTenths(text: String): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val normalized = trimmed.replace(',', '.')
    if (normalized.count { it == '.' } > 1) return null
    val parts = normalized.split('.')
    val wholeText = parts[0]
    val fracText = if (parts.size == 2) parts[1] else ""
    if (wholeText.any { it !in '0'..'9' }) return null
    if (fracText.any { it !in '0'..'9' }) return null
    if (wholeText.isEmpty() && fracText.isEmpty()) return null
    if (fracText.length > 1) return null
    val whole = if (wholeText.isEmpty()) 0L else wholeText.toLongOrNull() ?: return null
    if (whole > 99_999L) return null
    val fraction = if (fracText.isEmpty()) 0L else (fracText[0] - '0').toLong()
    return (whole * 10L + fraction).toInt()
}

/** Parses whole years; null when empty, broken or outside 10..120. */
fun parseCalcAge(text: String): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty() || trimmed.length > 3) return null
    if (trimmed.any { it !in '0'..'9' }) return null
    val value = trimmed.toIntOrNull() ?: return null
    return value.takeIf { it in CalculatorInput.MIN_AGE_YEARS..CalculatorInput.MAX_AGE_YEARS }
}

/** Parses height in centimetres with up to one decimal into millimetres. */
fun parseCalcHeightMm(text: String): Int? =
    rawCalcTenths(text)?.takeIf { it in HEIGHT_MIN_MILLIMETRES..HEIGHT_MAX_MILLIMETRES }

/** Parses weight in [unit] with up to one decimal into tenths of a kilogram. */
fun parseCalcWeightTenths(text: String, unit: WeightUnit = WeightUnit.KG): Int? =
    parseCalcWeightGrams(text, unit)?.let { (it + 50) / 100 }

/** Parses body fat with up to one decimal into tenths of a percent; null when empty or out of range. */
fun parseCalcBodyFatTenths(text: String): Int? =
    rawCalcTenths(text)?.takeIf {
        it in CalculatorInput.MIN_FAT_TENTHS..CalculatorInput.MAX_FAT_TENTHS
    }

private const val DEFAULT_CALC_AGE = 30
private const val DEFAULT_CALC_HEIGHT_MM = 1700
internal const val DEFAULT_CALC_WEIGHT_TENTHS = 700
private const val DEFAULT_CALC_BODY_FAT_TENTHS = 200

fun stepCalcAge(text: String, direction: Int): String {
    val current = text.trim().takeIf { it.isNotEmpty() && it.all { c -> c in '0'..'9' } }?.toIntOrNull()
    val next = if (current == null) DEFAULT_CALC_AGE else current + direction
    return next.coerceIn(CalculatorInput.MIN_AGE_YEARS, CalculatorInput.MAX_AGE_YEARS).toString()
}

fun stepCalcHeightMm(text: String, direction: Int, language: String): String {
    val current = rawCalcTenths(text)
    val next = if (current == null) DEFAULT_CALC_HEIGHT_MM else current + direction * 10
    return formatTenths(next.coerceIn(HEIGHT_MIN_MILLIMETRES, HEIGHT_MAX_MILLIMETRES), language)
}

fun stepCalcWeightTenths(
    text: String,
    direction: Int,
    language: String,
    unit: WeightUnit = WeightUnit.KG,
): String {
    val current = rawCalcTenths(text)
    val range = calcWeightTenthsRange(unit)
    val next = if (current == null) {
        defaultCalcWeightTenths(unit)
    } else {
        current + direction * 10
    }
    return formatTenths(next.coerceIn(range.first, range.last), language)
}

/** Steps the goal; an empty goal starts from the weight shown in its placeholder. */
fun stepCalcGoalTenths(
    text: String,
    placeholder: String,
    direction: Int,
    language: String,
    unit: WeightUnit = WeightUnit.KG,
): String {
    val range = calcWeightTenthsRange(unit)
    val fallback = rawCalcTenths(placeholder)
        ?.takeIf { it in range }
        ?: defaultCalcWeightTenths(unit)
    val current = rawCalcTenths(text)
    val next = if (current == null) {
        fallback + direction * 10
    } else {
        current + direction * 10
    }
    return formatTenths(next.coerceIn(range.first, range.last), language)
}

/** Steps body fat by one percent; an empty field starts at 20 percent. */
fun stepCalcBodyFatTenths(text: String, direction: Int, language: String): String {
    val current = rawCalcTenths(text)
    val next = if (current == null) DEFAULT_CALC_BODY_FAT_TENTHS else current + direction * 10
    return formatTenths(
        next.coerceIn(CalculatorInput.MIN_FAT_TENTHS, CalculatorInput.MAX_FAT_TENTHS),
        language,
    )
}

/** The birth date that gives [age] full years on [today]; 29 February becomes 28 February. */
fun birthDateForAge(age: Int, today: LocalDate): LocalDate {
    val year = today.year - age
    val month = today.month.ordinal + 1
    return runCatching { LocalDate(year, month, today.day) }
        .getOrElse { LocalDate(year, 2, 28) }
}

