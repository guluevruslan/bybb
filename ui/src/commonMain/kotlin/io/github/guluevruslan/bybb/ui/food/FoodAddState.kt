package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.DishAmounts
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.amountOf
import io.github.guluevruslan.bybb.core.food.countOf
import io.github.guluevruslan.bybb.data.FoodLogEntry
import kotlinx.datetime.LocalDate

/** The default name of a numbers entry when the name field is empty. */
fun untitledFood(language: String): String =
    if (isRussian(language)) "Без названия" else "Unnamed"

/** Keeps only digits and one decimal separator, up to [maxLength] characters. */
fun cleanDecimalInput(text: String, maxLength: Int = 8): String {
    val out = StringBuilder()
    var separator = false
    for (c in text) {
        if (c in '0'..'9') {
            if (out.length < maxLength) out.append(c)
        } else if ((c == ',' || c == '.') && !separator) {
            separator = true
            if (out.length < maxLength) out.append(c)
        }
    }
    return out.toString()
}

/** Parses a decimal with up to two fractional digits into hundredths; null when invalid. */
fun parseFoodCount(text: String): Int? {
    val parts = splitDecimal(text) ?: return null
    val (wholeText, fracText) = parts
    if (fracText.length > 2) return null
    val whole = if (wholeText.isEmpty()) 0L else wholeText.toLongOrNull() ?: return null
    if (whole > 99999L) return null
    val padded = fracText.padEnd(2, '0')
    val fraction = if (padded.isEmpty()) 0 else padded.toInt()
    val count = whole * 100L + fraction
    if (count > MAX_FOOD_COUNT) return null
    return count.toInt()
}

private fun splitDecimal(text: String): Pair<String, String>? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val normalized = trimmed.replace(',', '.')
    if (normalized.count { it == '.' } > 1) return null
    val parts = normalized.split('.')
    if (parts.size > 2) return null
    val whole = parts[0]
    val fraction = if (parts.size == 2) parts[1] else ""
    if (whole.any { it !in '0'..'9' }) return null
    if (fraction.any { it !in '0'..'9' }) return null
    if (whole.isEmpty() && fraction.isEmpty()) return null
    return whole to fraction
}

/** Formats without thousands groups so the text can be read back from an input field. */
private fun formatScaled(value: Int, scale: Int, language: String): String {
    val whole = value / scale
    val fraction = value % scale
    val wholeText = whole.toString()
    if (fraction == 0) return wholeText
    val digits = if (scale == 100) 2 else 1
    val fracText = fraction.toString().padStart(digits, '0').trimEnd('0')
    val separator = if (isRussian(language)) ',' else '.'
    return "$wholeText$separator$fracText"
}

/** Formats hundredths of a unit or a gram: 250 -> "2,5" in Russian. */
fun formatFoodCount(count: Int, language: String): String = formatScaled(count, 100, language)

/** Formats tenths of a gram: 126 -> "12,6" in Russian. */
fun formatTenths(tenths: Int, language: String): String = formatScaled(tenths, 10, language)

private const val MAX_FOOD_COUNT = 9_999_999

/** The largest hundredths count whose amount stays within [FoodLimits.MAX_AMOUNT]. */
fun maxFoodCount(unit: FoodUnit): Int {
    val max = (((FoodLimits.MAX_AMOUNT + 1L) * 100L - 51L) / unit.amount).toInt()
    return max.coerceAtLeast(1)
}

/** One half of a unit or 10 g, in hundredths of the unit. */
fun foodCountStep(unit: FoodUnit): Int =
    if (unit.kind == FoodUnitKind.GRAM) 1000 else 50

/**
 * Moves the typed count by one step ([direction] -1 or +1). Minus never goes below one
 * step: at or below a step the value stays at that step.
 */
fun stepFoodCount(unit: FoodUnit, countText: String, direction: Int, language: String): String {
    val current = parseFoodCount(countText) ?: 0
    val step = foodCountStep(unit)
    val next = if (direction < 0) {
        (current - step).coerceAtLeast(step)
    } else {
        (current + step).coerceAtMost(maxFoodCount(unit))
    }
    return formatFoodCount(next, language)
}

/**
 * Switches the typed count to [to]. Between natural units the number stays as typed
 * (limited by the new unit); to grams the weight is shown; from grams a number is kept
 * only when it is exactly a whole or half number of units, otherwise one is shown.
 * An empty or zero count becomes 1 for a unit and stays empty for grams.
 */
fun changeFoodUnit(
    units: List<FoodUnit>,
    from: FoodUnitKind,
    countText: String,
    to: FoodUnitKind,
    language: String,
): String {
    if (from == to) return countText
    val oldUnit = units.firstOrNull { it.kind == from } ?: FoodUnit.GRAM
    val newUnit = units.firstOrNull { it.kind == to } ?: FoodUnit.GRAM
    val count = parseFoodCount(countText)
    val emptyOrZero = count == null || count <= 0
    if (to == FoodUnitKind.GRAM) {
        if (emptyOrZero) return ""
        val amount = amountOf(oldUnit, count)
        val grams = countOf(FoodUnit.GRAM, amount)
        return formatFoodCount(grams, language)
    }
    if (emptyOrZero) return "1"
    val next = when {
        from == FoodUnitKind.GRAM -> {
            val amount = amountOf(FoodUnit.GRAM, count)
            val unitsCount = countOf(newUnit, amount)
            val exact = unitsCount >= 100 && unitsCount % 50 == 0 && amountOf(newUnit, unitsCount) == amount
            if (exact) unitsCount else 100
        }
        else -> count
    }
    return formatFoodCount(next.coerceAtMost(maxFoodCount(newUnit)), language)
}

/** The short name of a unit on a chip. */
fun foodUnitLabel(kind: FoodUnitKind, language: String): String {
    val ru = isRussian(language)
    return when (kind) {
        FoodUnitKind.PIECE -> if (ru) "шт" else "pc"
        FoodUnitKind.SLICE -> if (ru) "ломтик" else "slice"
        FoodUnitKind.TABLESPOON -> if (ru) "ст. л." else "tbsp"
        FoodUnitKind.TEASPOON -> if (ru) "ч. л." else "tsp"
        FoodUnitKind.GLASS -> if (ru) "стакан" else "glass"
        FoodUnitKind.CUP -> if (ru) "чашка" else "cup"
        FoodUnitKind.GRAM -> if (ru) "г" else "g"
        FoodUnitKind.PART -> if (ru) "часть" else "part"
        FoodUnitKind.WHOLE -> if (ru) "блюдо" else "dish"
    }
}

/** Parses grams with up to one fractional digit into tenths; an empty field is 0. */
fun parseMacroTenths(text: String): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return 0
    val parts = splitDecimal(trimmed) ?: return null
    val (wholeText, fracText) = parts
    if (fracText.length > 1) return null
    val whole = if (wholeText.isEmpty()) 0L else wholeText.toLongOrNull() ?: return null
    val fraction = if (fracText.isEmpty()) 0L else (fracText[0] - '0').toLong()
    val value = whole * 10L + fraction
    if (value > FoodTotals.MAX_MACRO) return null
    return value.toInt()
}

/** The totals of a numbers entry: 4 kcal per gram of protein and carbs, 9 per fat. */
fun numbersTotals(proteinText: String, fatText: String, carbsText: String): FoodTotals? {
    val protein = parseMacroTenths(proteinText) ?: return null
    val fat = parseMacroTenths(fatText) ?: return null
    val carbs = parseMacroTenths(carbsText) ?: return null
    val kcal = 4 * protein + 9 * fat + 4 * carbs
    if (kcal > FoodTotals.MAX_KCAL) return null
    return FoodTotals(kcal, protein, fat, carbs)
}

/** True when the numbers fields hold at least one positive macro and fit the limits. */
fun numbersHasValue(proteinText: String, fatText: String, carbsText: String): Boolean {
    val totals = numbersTotals(proteinText, fatText, carbsText) ?: return false
    return (totals.protein ?: 0) + (totals.fat ?: 0) + (totals.carbs ?: 0) > 0
}

/** Moves a typed macro by 1 g ([direction] -1 or +1). */
fun stepMacroText(text: String, direction: Int, language: String): String {
    val current = parseMacroTenths(text) ?: 0
    val next = (current + direction * 10).coerceIn(0, FoodTotals.MAX_MACRO)
    return formatTenths(next, language)
}

/** What an amount sheet edits: a new food or a recorded amount; totals entries can only be removed. */
data class AmountSheet(
    val entryId: String? = null,
    val day: LocalDate,
    val meal: String,
    val ref: String? = null,
    val name: String,
    val state: String? = null,
    val nutrients: Nutrients? = null,
    val totals: FoodTotals? = null,
    val units: List<FoodUnit> = listOf(FoodUnit.GRAM),
    val unitKind: FoodUnitKind = FoodUnitKind.GRAM,
    val countText: String = "",
    val dishServings: Int? = null,
    val dishCookedWeight: Int? = null,
    val stalePart: Boolean = false,
    val stalePartWeighted: Boolean = true,
) {
    val isTotals: Boolean get() = totals != null

    /** True when the sheet edits a dish with parts or a whole dish. */
    val isDish: Boolean
        get() = dishServings != null || dishCookedWeight != null ||
            units.any { it.kind == FoodUnitKind.PART || it.kind == FoodUnitKind.WHOLE }

    fun unit(): FoodUnit =
        units.firstOrNull { it.kind == unitKind }
            ?: units.firstOrNull { it.kind == FoodUnitKind.GRAM }
            ?: FoodUnit.GRAM

    fun parsedCount(): Int? = parseFoodCount(countText)

    fun amount(): Int? {
        val count = parsedCount() ?: return null
        if (count <= 0) return null
        return amountOf(unit(), count)
    }
}

/** The fields of the "only numbers" sheet. */
data class NumbersSheet(
    val day: LocalDate,
    val meal: String,
    val name: String = "",
    val protein: String = "",
    val fat: String = "",
    val carbs: String = "",
)

/**
 * An amount sheet for a food that is not recorded yet; it opens in [unitKind] when the
 * product has that unit, otherwise in grams at [amount] tenths of a gram.
 */
fun newAmountSheet(
    day: LocalDate,
    meal: String,
    ref: String?,
    name: String,
    state: String?,
    nutrients: Nutrients,
    units: List<FoodUnit>,
    amount: Int,
    language: String,
    unitKind: FoodUnitKind? = null,
    dish: DishAmounts? = null,
): AmountSheet {
    val safeUnits = units.ifEmpty { listOf(FoodUnit.GRAM) }
    val safeKind = safeUnitKind(unitKind, safeUnits)
    val safeAmount = amount.coerceIn(FoodLimits.MIN_AMOUNT, FoodLimits.MAX_AMOUNT)
    val unit = safeUnits.firstOrNull { it.kind == safeKind } ?: FoodUnit.GRAM
    val count = countOf(unit, safeAmount)
    return AmountSheet(
        entryId = null,
        day = day,
        meal = meal,
        ref = ref,
        name = name,
        state = state,
        nutrients = nutrients,
        totals = null,
        units = safeUnits,
        unitKind = safeKind,
        countText = formatFoodCount(count, language),
        dishServings = dish?.servings,
        dishCookedWeight = dish?.cookedWeight,
    )
}

/** An amount sheet for a recorded entry in its unit, or in grams when the entry has none. */
fun entryAmountSheet(
    entry: FoodLogEntry,
    day: LocalDate,
    meal: String,
    units: List<FoodUnit>,
    language: String,
    dish: DishAmounts? = null,
): AmountSheet {
    val totals = entry.totals
    val amount = entry.amount
    val nutrients = entry.nutrients
    if (totals != null || amount == null || nutrients == null) {
        return AmountSheet(
            entryId = entry.id,
            day = day,
            meal = meal,
            ref = entry.foodRef,
            name = entry.name,
            state = entry.state,
            nutrients = null,
            totals = totals,
            units = listOf(FoodUnit.GRAM),
            unitKind = FoodUnitKind.GRAM,
            countText = "",
            dishServings = dish?.servings,
            dishCookedWeight = dish?.cookedWeight,
        )
    }
    val entryKind = entry.unit?.takeIf { it != FoodUnitKind.GRAM }
    val baseUnits = units.ifEmpty { listOf(FoodUnit.GRAM) }
    var safeUnits = baseUnits
    var safeKind = safeUnitKind(entry.unit, safeUnits)
    var stalePart = false
    if ((entryKind == FoodUnitKind.PART || entryKind == FoodUnitKind.WHOLE) && safeKind == entryKind) {
        // An old entry keeps the weight of its unit at logging time.
        val old = entry.unitAmount?.takeIf { it in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT }
        if (old != null) {
            val todayPart = baseUnits.firstOrNull { it.kind == entryKind }?.amount
            stalePart = entryKind == FoodUnitKind.PART && todayPart != null && todayPart != old
            safeUnits = safeUnits.map { if (it.kind == entryKind) FoodUnit(entryKind, old) else it }
        }
    }
    val safeAmount = amount.coerceIn(FoodLimits.MIN_AMOUNT, FoodLimits.MAX_AMOUNT)
    val unit = safeUnits.firstOrNull { it.kind == safeKind } ?: FoodUnit.GRAM
    val count = countOf(unit, safeAmount)
    return AmountSheet(
        entryId = entry.id,
        day = day,
        meal = meal,
        ref = entry.foodRef,
        name = entry.name,
        state = entry.state,
        nutrients = nutrients,
        totals = null,
        units = safeUnits,
        unitKind = safeKind,
        countText = formatFoodCount(count, language),
        dishServings = dish?.servings,
        dishCookedWeight = dish?.cookedWeight,
        stalePart = stalePart,
        stalePartWeighted = entry.unitWeighted,
    )
}

/** The unit [kind] when [units] has it, otherwise grams. */
fun safeUnitKind(kind: FoodUnitKind?, units: List<FoodUnit>): FoodUnitKind {
    if (kind == null || kind == FoodUnitKind.GRAM) return FoodUnitKind.GRAM
    return if (units.any { it.kind == kind }) kind else FoodUnitKind.GRAM
}
