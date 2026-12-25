package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.body.HEIGHT_MAX_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.HEIGHT_MIN_MILLIMETRES
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.CalculatorInput
import io.github.guluevruslan.bybb.core.food.Formula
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

/**
 * The pace of the goal. The core calculator takes tenths of a kilogram per week;
 * 0.25 and 0.75 kg round to the nearest tenth there.
 */
enum class CalcTempo(val hundredthsKgPerWeek: Int) {
    SLOW(25),
    NORMAL(50),
    FAST(75),
    ;

    val tenthsKgPerWeek: Int get() = (hundredthsKgPerWeek + 5) / 10
}

/** The body values copied into the manual form when the calculator opens. */
data class CalcSeed(
    val sex: Sex? = null,
    val ageText: String = "",
    val heightText: String = "",
    val weightText: String = "",
)

/** The open calculator with all its input. */
data class CalcUi(
    val origin: CalcOrigin,
    val source: CalcSource = CalcSource.PARAMS,
    val sex: Sex = Sex.FEMALE,
    val ageText: String = "",
    val heightText: String = "",
    val weightText: String = "",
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

/** Parses weight in kilograms with up to one decimal into tenths of a kilogram. */
fun parseCalcWeightTenths(text: String): Int? =
    rawCalcTenths(text)?.takeIf { it in CalculatorInput.MIN_WEIGHT_TENTHS..CalculatorInput.MAX_WEIGHT_TENTHS }

fun stepCalcAge(text: String, direction: Int): String {
    val current = text.trim().toIntOrNull() ?: 0
    val next = (current + direction).coerceIn(0, CalculatorInput.MAX_AGE_YEARS)
    if (text.isBlank() && next == 0) return ""
    return next.toString()
}

fun stepCalcHeightMm(text: String, direction: Int, language: String): String {
    val current = rawCalcTenths(text) ?: 0
    val next = (current + direction * 10).coerceIn(0, HEIGHT_MAX_MILLIMETRES)
    if (text.isBlank() && next == 0) return ""
    return formatTenths(next, language)
}

fun stepCalcWeightTenths(text: String, direction: Int, language: String): String {
    val current = rawCalcTenths(text) ?: 0
    val next = (current + direction * 10).coerceIn(0, CalculatorInput.MAX_WEIGHT_TENTHS)
    if (text.isBlank() && next == 0) return ""
    return formatTenths(next, language)
}

/** The birth date that gives [age] full years on [today]; 29 February becomes 28 February. */
fun birthDateForAge(age: Int, today: LocalDate): LocalDate {
    val year = today.year - age
    val month = today.month.ordinal + 1
    return runCatching { LocalDate(year, month, today.day) }
        .getOrElse { LocalDate(year, 2, 28) }
}

internal fun saveCalcUi(ui: CalcUi?): ArrayList<Any> {
    if (ui == null) return ArrayList()
    return arrayListOf(
        ui.origin.name,
        ui.source.name,
        ui.sex.name,
        ui.ageText,
        ui.heightText,
        ui.weightText,
        ui.goalWeightText,
        ui.updateParams,
        ui.activity.name,
        ui.tempo.name,
        ui.formula.name,
    )
}

internal fun restoreCalcUi(value: Any?): CalcUi? {
    val raw = value as? List<*> ?: return null
    if (raw.size < 11) return null
    val origin = CalcOrigin.entries.firstOrNull { it.name == raw[0] as? String } ?: return null
    val source = CalcSource.entries.firstOrNull { it.name == raw[1] as? String } ?: CalcSource.PARAMS
    val sex = Sex.entries.firstOrNull { it.name == raw[2] as? String } ?: Sex.FEMALE
    val activity = Activity.entries.firstOrNull { it.name == raw[8] as? String } ?: Activity.LIGHT
    val tempo = CalcTempo.entries.firstOrNull { it.name == raw[9] as? String } ?: CalcTempo.NORMAL
    val formula = Formula.entries.firstOrNull { it.name == raw[10] as? String } ?: Formula.MIFFLIN
    return CalcUi(
        origin = origin,
        source = source,
        sex = sex,
        ageText = raw[3] as? String ?: "",
        heightText = raw[4] as? String ?: "",
        weightText = raw[5] as? String ?: "",
        goalWeightText = raw[6] as? String ?: "",
        updateParams = raw[7] as? Boolean ?: true,
        activity = activity,
        tempo = tempo,
        formula = if (source == CalcSource.HAND && formula == Formula.KATCH) {
            Formula.MIFFLIN
        } else {
            formula
        },
    )
}
