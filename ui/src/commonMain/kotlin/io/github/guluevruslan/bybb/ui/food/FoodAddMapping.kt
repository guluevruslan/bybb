package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodEntry
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.MealKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.core.food.eaten
import io.github.guluevruslan.bybb.core.food.frequentFood
import io.github.guluevruslan.bybb.core.food.mealKind
import io.github.guluevruslan.bybb.core.food.startAmount
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.OwnProduct
import kotlinx.datetime.LocalDate

/** One suggested food in the frequent or search list. */
data class FoodAddRow(
    val ref: String,
    val name: String,
    val state: String?,
    val title: String,
    val subtitle: String,
    val nutrients: Nutrients,
    val units: List<FoodUnit>,
    val amount: Int,
    val checked: Boolean,
    val unitKind: FoodUnitKind? = null,
)

/** One recorded food of the meal. */
data class FoodRecordRow(
    val id: String,
    val ref: String?,
    val title: String,
    val subtitle: String,
    val units: List<FoodUnit>,
    val entry: FoodLogEntry,
)

/** The offer to repeat the same meal of the previous day. */
data class RepeatMeal(
    val title: String,
    val subtitle: String,
)

/** Everything the add-food screen shows without a query. */
data class FoodAddView(
    val meal: String,
    val query: String,
    val searching: Boolean,
    val hasNorm: Boolean,
    val repeat: RepeatMeal?,
    val recorded: List<FoodRecordRow>,
    val frequentTitle: String,
    val frequent: List<FoodAddRow>,
    val resultsTitle: String,
    val results: List<FoodAddRow>,
    val notFound: Boolean,
    val addOwnText: String,
    val totalKcal: Int,
    val doneText: String,
)

data class AmountChip(
    val kind: FoodUnitKind,
    val label: String,
    val selected: Boolean,
)

data class NutrientCell(
    val value: String,
    val label: String,
)

data class AmountView(
    val title: String,
    val chips: List<AmountChip>,
    val countText: String,
    val hint: String,
    val nutrients: List<NutrientCell>,
    val confirmText: String,
    val removable: Boolean,
    val canConfirm: Boolean,
    val isTotals: Boolean,
)

data class NumbersView(
    val name: String,
    val protein: String,
    val fat: String,
    val carbs: String,
    val kcalText: String,
    val canConfirm: Boolean,
)

fun foodAddMealKey(name: String): String = name.trim().lowercase()

/** The visible name: the state is a part of it. */
fun foodDisplayName(name: String, state: String?, language: String): String {
    val parts = listOfNotNull(
        name.trim().takeIf { it.isNotEmpty() },
        state?.trim()?.takeIf { it.isNotEmpty() },
    )
    return parts.joinToString(" ").ifEmpty { untitledFood(language) }
}

private fun kcalWord(language: String): String = if (isRussian(language)) "ккал" else "kcal"

private fun kcalLine(kcal: Int, language: String): String =
    "${numberText(kcal, language)}\u00A0${kcalWord(language)}"

private fun ownProductUnits(): List<FoodUnit> = listOf(FoodUnit.GRAM)

private fun dishUnits(): List<FoodUnit> = listOf(FoodUnit.GRAM)

/** All foods the search looks in for [language]: built-in, own products and dishes. */
fun foodEntries(
    language: String,
    products: List<OwnProduct>,
    dishes: List<Dish>,
): List<FoodEntry> {
    val builtIn = FoodBase.all.map { it.toEntry(language) }
    val own = products.filterNot { it.archived }.map { product ->
        FoodEntry(
            ref = product.id,
            name = product.name,
            state = null,
            otherNames = "",
            nutrients = product.nutrients,
            units = ownProductUnits(),
            own = true,
        )
    }
    val ownDishes = dishes.filterNot { it.archived }.map { dish ->
        FoodEntry(
            ref = dish.id,
            name = dish.name,
            state = null,
            otherNames = "",
            nutrients = dish.nutrients,
            units = dishUnits(),
            own = true,
        )
    }
    return builtIn + own + ownDishes
}

private fun unitsForRef(
    ref: String?,
    allEntries: List<FoodEntry>,
): List<FoodUnit> {
    if (ref == null) return listOf(FoodUnit.GRAM)
    return allEntries.firstOrNull { it.ref == ref }?.units ?: listOf(FoodUnit.GRAM)
}

/** The amount and unit a food starts with. */
data class FoodStart(
    val amount: Int,
    val unit: FoodUnitKind?,
)

/** The unit [kind] when the product still has it, otherwise null for grams. */
fun startUnitKind(kind: FoodUnitKind?, units: List<FoodUnit>): FoodUnitKind? =
    safeUnitKind(kind, units).takeIf { it != FoodUnitKind.GRAM }

/**
 * The amount and unit a food starts with: the latest entry in a meal of [kind], otherwise
 * the latest entry in any meal, otherwise [startAmount] of [units] in grams.
 * A unit the product no longer has falls back to grams with the same weight.
 */
fun lastUsedStart(
    history: List<UsedFood>,
    ref: String,
    kind: MealKind,
    units: List<FoodUnit>,
): FoodStart {
    var sameMeal: UsedFood? = null
    var anyMeal: UsedFood? = null
    for (item in history) {
        if (item.ref != ref) continue
        if (item.amount !in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT) continue
        if (anyMeal == null || item.day > anyMeal.day) anyMeal = item
        if (mealKind(item.mealKind) != kind) continue
        if (sameMeal == null || item.day > sameMeal.day) sameMeal = item
    }
    val last = sameMeal ?: anyMeal ?: return FoodStart(startAmount(units), null)
    return FoodStart(last.amount, startUnitKind(last.unit, units))
}

/** The amount a food starts with: the latest amount in a meal of [kind], otherwise the latest amount in any meal. */
fun lastUsedAmount(
    history: List<UsedFood>,
    ref: String,
    kind: MealKind,
    units: List<FoodUnit>,
): Int = lastUsedStart(history, ref, kind, units).amount

/** The line under a food name: amount, calories and, with a norm, macros. */
fun foodItemSubtitle(
    nutrients: Nutrients,
    amount: Int,
    language: String,
    hasNorm: Boolean,
    unitKind: FoodUnitKind? = null,
    units: List<FoodUnit> = listOf(FoodUnit.GRAM),
): String {
    val safeAmount = amount.coerceIn(FoodLimits.MIN_AMOUNT, FoodLimits.MAX_AMOUNT)
    val eatenFood = eaten(nutrients, safeAmount)
    val base = "${foodAmountText(safeAmount, unitKind, units, language)}, " +
        kcalLine(eatenFood.kcalRounded(), language)
    return if (hasNorm && nutrients.complete) {
        "$base, ${macrosText(eatenFood, language)}"
    } else {
        base
    }
}

private fun foodEntrySubtitle(
    entry: FoodLogEntry,
    units: List<FoodUnit>,
    language: String,
    hasNorm: Boolean,
): String {
    val amount = entry.amount
    val nutrients = entry.nutrients
    if (amount != null && nutrients != null) {
        return foodItemSubtitle(nutrients, amount, language, hasNorm, entry.unit, units)
    }
    val eatenFood = entry.eaten
    val kcal = kcalLine(eatenFood.kcalRounded(), language)
    val complete = entry.totals?.complete == true
    return if (hasNorm && complete) {
        "$kcal, ${macrosText(eatenFood, language)}"
    } else {
        kcal
    }
}

/** The recorded food of [meal] in position order. */
fun mealEntries(day: FoodDay?, meal: String): List<FoodLogEntry> {
    val key = foodAddMealKey(meal)
    return day?.entries
        .orEmpty()
        .filter { foodAddMealKey(it.meal) == key }
        .sortedBy { it.position }
}

/** The repeat card when the meal is empty and the previous day has food in this meal. */
fun repeatOffer(
    day: LocalDate,
    today: LocalDate,
    data: FoodDay,
    previous: FoodDay?,
    meal: String,
    language: String,
): RepeatMeal? {
    if (mealEntries(data, meal).isNotEmpty()) return null
    if (previous == null) return null
    val previousEntries = mealEntries(previous, meal)
    if (previousEntries.isEmpty()) return null
    val prefix = copyMealPrefix(day, today, previous.day, language)
    val kcal = Eaten.sum(previousEntries.map { it.eaten }).kcalRounded()
    val title = "$prefix, ${kcalLine(kcal, language)}"
    val subtitle = previousEntries
        .map { lowerFirst(foodDisplayName(it.name, it.state, language)) }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .take(3)
        .joinToString(", ")
    return RepeatMeal(title = title, subtitle = subtitle)
}

/** The built-in foods that fill the frequent list of a meal kind. */
fun defaultFoodKeys(kind: MealKind): List<String> = when (kind) {
    MealKind.BREAKFAST -> listOf("egg-boiled", "oatmeal", "curd-5", "banana", "buckwheat", "coffee")
    MealKind.LUNCH, MealKind.DINNER -> listOf(
        "chicken-breast",
        "rice",
        "buckwheat",
        "beef-stewed",
        "cod",
        "cucumber",
    )
    MealKind.SNACK -> listOf("apple", "almonds", "banana", "yogurt-plain", "curd-5", "carrot")
}

private fun rowFor(
    entry: FoodEntry,
    amount: Int,
    unitKind: FoodUnitKind?,
    language: String,
    hasNorm: Boolean,
    recordedRefs: Set<String>,
): FoodAddRow {
    val safeAmount = amount.coerceIn(FoodLimits.MIN_AMOUNT, FoodLimits.MAX_AMOUNT)
    val safeKind = startUnitKind(unitKind, entry.units)
    return FoodAddRow(
        ref = entry.ref,
        name = entry.name,
        state = entry.state,
        title = foodDisplayName(entry.name, entry.state, language),
        subtitle = foodItemSubtitle(
            nutrients = entry.nutrients,
            amount = safeAmount,
            language = language,
            hasNorm = hasNorm,
            unitKind = safeKind,
            units = entry.units,
        ),
        nutrients = entry.nutrients,
        units = entry.units,
        amount = safeAmount,
        checked = entry.ref in recordedRefs,
        unitKind = safeKind,
    )
}

/** The frequent list of a meal kind: history first, then built-in foods up to 6. */
fun frequentRows(
    history: List<UsedFood>,
    kind: MealKind,
    today: LocalDate,
    allEntries: List<FoodEntry>,
    language: String,
    hasNorm: Boolean,
    recordedRefs: Set<String>,
): List<FoodAddRow> {
    val entriesByRef = allEntries.associateBy { it.ref }
    val rows = mutableListOf<FoodAddRow>()
    val seen = mutableSetOf<String>()
    for (item in frequentFood(history, kind, today, FREQUENT_LIMIT)) {
        if (!seen.add(item.ref)) continue
        val entry = entriesByRef[item.ref] ?: continue
        rows += rowFor(entry, item.amount, item.unit, language, hasNorm, recordedRefs)
    }
    for (key in defaultFoodKeys(kind)) {
        if (rows.size >= FREQUENT_LIMIT) break
        if (!seen.add(key)) continue
        val product = FoodBase.find(key) ?: continue
        val entry = entriesByRef[key] ?: product.toEntry(language)
        val start = lastUsedStart(history, entry.ref, kind, entry.units)
        rows += rowFor(
            entry = entry,
            amount = start.amount,
            unitKind = start.unit,
            language = language,
            hasNorm = hasNorm,
            recordedRefs = recordedRefs,
        )
    }
    return rows
}

/** The search results with the usual or last used amount and unit. */
fun searchRows(
    results: List<FoodEntry>,
    history: List<UsedFood>,
    kind: MealKind,
    language: String,
    hasNorm: Boolean,
    recordedRefs: Set<String>,
): List<FoodAddRow> = results.map { entry ->
    val start = lastUsedStart(history, entry.ref, kind, entry.units)
    rowFor(entry, start.amount, start.unit, language, hasNorm, recordedRefs)
}

/** The recorded rows of a meal. */
fun recordRows(
    entries: List<FoodLogEntry>,
    allEntries: List<FoodEntry>,
    language: String,
    hasNorm: Boolean,
): List<FoodRecordRow> = entries.map { entry ->
    val units = unitsForRef(entry.foodRef, allEntries)
    FoodRecordRow(
        id = entry.id,
        ref = entry.foodRef,
        title = foodDisplayName(entry.name, entry.state, language),
        subtitle = foodEntrySubtitle(entry, units, language, hasNorm),
        units = units,
        entry = entry,
    )
}

/**
 * The whole add-food screen for [meal] of [day]. [searchResults] comes from [searchFood]
 * for [query] and is computed outside composition; [resultsReady] is false while they
 * still belong to the previous query.
 */
fun foodAddView(
    day: LocalDate,
    meal: String,
    data: FoodDay,
    previous: FoodDay?,
    today: LocalDate,
    hasNorm: Boolean,
    allEntries: List<FoodEntry>,
    history: List<UsedFood>,
    query: String,
    searchResults: List<FoodEntry>,
    language: String,
    resultsReady: Boolean = true,
): FoodAddView {
    val entries = mealEntries(data, meal)
    val recorded = recordRows(entries, allEntries, language, hasNorm)
    val recordedRefs = entries.mapNotNull { it.foodRef }.toSet()
    val searching = query.isNotBlank()
    val kind = mealKind(meal)
    val ru = isRussian(language)
    val results = if (searching) {
        searchRows(searchResults, history, kind, language, hasNorm, recordedRefs)
    } else {
        emptyList()
    }
    val frequent = if (searching) {
        emptyList()
    } else {
        frequentRows(history, kind, today, allEntries, language, hasNorm, recordedRefs)
    }
    val repeat = if (searching) null else repeatOffer(day, today, data, previous, meal, language)
    val totalKcal = Eaten.sum(entries.map { it.eaten }).kcalRounded()
    val doneText = if (entries.isEmpty()) {
        if (ru) "Готово" else "Done"
    } else {
        if (ru) {
            "Готово, ${kcalLine(totalKcal, language)}"
        } else {
            "Done, ${kcalLine(totalKcal, language)}"
        }
    }
    val frequentTitle = if (ru) {
        "Часто на ${meal.trim().lowercase()}"
    } else {
        "Frequent for ${meal.trim().lowercase()}"
    }
    return FoodAddView(
        meal = meal,
        query = query,
        searching = searching,
        hasNorm = hasNorm,
        repeat = repeat,
        recorded = recorded,
        frequentTitle = frequentTitle,
        frequent = frequent,
        resultsTitle = if (ru) "Нашлось" else "Found",
        results = results,
        notFound = searching && resultsReady && results.isEmpty(),
        addOwnText = addOwnProductText(query, language),
        totalKcal = totalKcal,
        doneText = doneText,
    )
}

/** The hint under the amount: grams, or the chosen unit and the grams it means. */
fun amountHint(unit: FoodUnit, amount: Int, language: String): String {
    val grams = gramsText(amount, language)
    return if (unit.kind == FoodUnitKind.GRAM) {
        grams
    } else {
        val label = foodUnitLabel(unit.kind, language)
        if (isRussian(language)) "$label, это $grams" else "$label, $grams"
    }
}

/** The label of a unit chip: grams stay "г", a natural unit names its weight. */
fun amountChipLabel(unit: FoodUnit, language: String): String {
    val label = foodUnitLabel(unit.kind, language)
    if (unit.kind == FoodUnitKind.GRAM) return label
    return "$label, ${gramsText(unit.amount, language)}"
}

/** The amount sheet view for the open sheet. */
fun amountView(sheet: AmountSheet, hasNorm: Boolean, language: String): AmountView {
    val ru = isRussian(language)
    val totals = sheet.totals
    val eatenFood: Eaten
    val complete: Boolean
    if (totals != null) {
        eatenFood = totals.toEaten()
        complete = totals.complete
    } else {
        val amount = sheet.amount()
        val nutrients = sheet.nutrients
        if (amount != null && nutrients != null) {
            eatenFood = eaten(nutrients, amount)
            complete = nutrients.complete
        } else {
            eatenFood = Eaten.ZERO
            complete = false
        }
    }
    val cells = mutableListOf(
        NutrientCell(
            value = numberText(eatenFood.kcalRounded(), language),
            label = kcalWord(language),
        ),
    )
    if (hasNorm && complete) {
        cells += NutrientCell(
            value = formatTenths(eatenFood.proteinTenths(), language),
            label = if (ru) "белки" else "protein",
        )
        cells += NutrientCell(
            value = formatTenths(eatenFood.fatTenths(), language),
            label = if (ru) "жиры" else "fat",
        )
        cells += NutrientCell(
            value = formatTenths(eatenFood.carbsTenths(), language),
            label = if (ru) "углеводы" else "carbs",
        )
    }
    val isTotals = sheet.isTotals
    val amount = sheet.amount()
    val chips = if (isTotals || sheet.units.none { it.kind != FoodUnitKind.GRAM }) {
        emptyList()
    } else {
        val selectedKind = sheet.unit().kind
        val gram = sheet.units.firstOrNull { it.kind == FoodUnitKind.GRAM } ?: FoodUnit.GRAM
        val ordered = listOf(gram) + sheet.units.filter { it.kind != FoodUnitKind.GRAM }
        ordered.map { unit ->
            AmountChip(
                kind = unit.kind,
                label = amountChipLabel(unit, language),
                selected = unit.kind == selectedKind,
            )
        }
    }
    val hint = if (!isTotals && amount != null) amountHint(sheet.unit(), amount, language) else ""
    val confirmText = when {
        isTotals -> ""
        sheet.entryId != null -> if (ru) "Сохранить" else "Save"
        else -> if (ru) "Добавить" else "Add"
    }
    val count = parseFoodCount(sheet.countText)
    return AmountView(
        title = foodDisplayName(sheet.name, sheet.state, language),
        chips = chips,
        countText = sheet.countText,
        hint = hint,
        nutrients = cells,
        confirmText = confirmText,
        removable = sheet.entryId != null,
        canConfirm = !isTotals && amount != null && (count ?: 0) > 0,
        isTotals = isTotals,
    )
}

/** The "only numbers" sheet view with the calculated calories. */
fun numbersView(
    sheet: NumbersSheet,
    language: String,
    ready: Boolean,
): NumbersView {
    val totals = numbersTotals(sheet.protein, sheet.fat, sheet.carbs)
    val kcal = totals?.toEaten()?.kcalRounded() ?: 0
    return NumbersView(
        name = sheet.name,
        protein = sheet.protein,
        fat = sheet.fat,
        carbs = sheet.carbs,
        kcalText = kcalLine(kcal, language),
        canConfirm = ready && numbersHasValue(sheet.protein, sheet.fat, sheet.carbs),
    )
}

private const val FREQUENT_LIMIT = 6
