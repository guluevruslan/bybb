package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.amountOf
import io.github.guluevruslan.bybb.core.food.countOf
import io.github.guluevruslan.bybb.core.food.dishNutrients
import io.github.guluevruslan.bybb.core.food.dishWeightFits
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
import io.github.guluevruslan.bybb.core.food.DishPart as CoreDishPart

/** Which editor of the own food screens is open. */
enum class OwnKind {
    PRODUCT,
    DISH,
}

/** The longest name of a product or a dish. */
const val OWN_NAME_MAX = 60

/** The longest brand of an own product. */
const val OWN_BRAND_MAX = 40

/** One product in a dish editor with its raw amount and unit (null = grams). */
data class OwnPart(
    val ref: String,
    val title: String,
    val nutrients: Nutrients,
    val amountText: String,
    val unit: FoodUnitKind? = null,
    val units: List<FoodUnit> = listOf(FoodUnit.GRAM),
)

/** A part of a saved dish. */
data class OwnSnapshotPart(
    val ref: String,
    val title: String,
    val nutrients: Nutrients,
    val amount: Int,
    val unit: FoodUnitKind? = null,
)

/** What an existing product or dish looked like when its editor opened. */
data class OwnOriginal(
    val name: String,
    val kcal: Int,
    val protein: Int?,
    val fat: Int?,
    val carbs: Int?,
    val totalWeight: Int?,
    val parts: List<OwnSnapshotPart>,
    val nutrients: Nutrients,
    val servings: Int? = null,
    val brand: String? = null,
)

/** The open "recalculate past entries?" sheet with the counts of the affected entries. */
data class RecalcSheet(
    val counts: EntryCounts,
    val choice: Recalculate,
)

/**
 * The open screen of an own product or dish. [target] is the meal it is created from,
 * null when it is opened from the nutrition settings. [original] is null for a new one.
 */
data class OwnEditor(
    val kind: OwnKind,
    val editId: String? = null,
    val target: FoodAddTarget? = null,
    val plain: Boolean = false,
    val name: String = "",
    val brand: String = "",
    val kcalText: String = "",
    val proteinText: String = "",
    val fatText: String = "",
    val carbsText: String = "",
    val parts: List<OwnPart> = emptyList(),
    val focusPart: Int? = null,
    val weightText: String = "",
    val servingsText: String = "",
    val searchOpen: Boolean = false,
    val searchQuery: String = "",
    val deleteAsk: Boolean = false,
    val recalc: RecalcSheet? = null,
    val unsavedAsk: Boolean = false,
    val original: OwnOriginal? = null,
)

/** Keeps digits and one decimal separator, at most one fraction digit and five whole digits. */
fun cleanOwnInput(text: String, language: String? = null): String {
    val targetSeparator = when (language) {
        null -> null
        "ru" -> ','
        else -> '.'
    }
    val out = StringBuilder()
    var separator = false
    var fraction = 0
    var whole = 0
    for (c in text) {
        if (c in '0'..'9') {
            if (separator) {
                if (fraction < 1 && out.length < 8) {
                    out.append(c)
                    fraction++
                }
            } else if (whole < 5) {
                out.append(c)
                whole++
            }
        } else if ((c == ',' || c == '.') && !separator) {
            separator = true
            out.append(targetSeparator ?: c)
        }
    }
    return out.toString()
}

private fun parseOwnDecimal(text: String): Int? {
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
    val fraction = if (fracText.isEmpty()) 0L else (fracText[0] - '0').toLong()
    val value = whole * 10L + fraction
    if (value > Int.MAX_VALUE) return null
    return value.toInt()
}

/** Parses grams with up to one decimal into tenths; null when invalid or out of limits. */
fun parseGramText(text: String): Int? =
    parseOwnDecimal(text)?.takeIf { it in FoodLimits.MIN_AMOUNT..FoodLimits.MAX_AMOUNT }

/** Parses calories per 100 g with up to one decimal into tenths. */
fun parseKcalText(text: String): Int? =
    parseOwnDecimal(text)?.takeIf { it in 0..Nutrients.MAX_KCAL }

/** Moves grams by 1 g; minus never goes below zero. */
fun stepGramText(text: String, direction: Int, language: String): String {
    val current = parseOwnDecimal(text) ?: 0
    val next = (current + direction * 10).coerceIn(0, FoodLimits.MAX_AMOUNT)
    return formatTenths(next, language)
}

/** Keeps digits only, at most two of them, for the number of parts of a dish. */
fun cleanServingsInput(text: String): String =
    text.filter { it in '0'..'9' }.take(2)

/** Parses the number of parts (1..99); an empty or wrong text is null. */
fun parseServingsText(text: String): Int? =
    text.trim().toIntOrNull()?.takeIf { it in FoodLimits.MIN_SERVINGS..FoodLimits.MAX_SERVINGS }

/** Moves the number of parts by 1; minus at 1 clears the field, empty = not given. */
fun stepServingsText(text: String, direction: Int): String {
    val current = parseServingsText(text) ?: 0
    return if (direction < 0) {
        if (current <= 1) "" else (current - 1).toString()
    } else {
        if (current >= FoodLimits.MAX_SERVINGS) FoodLimits.MAX_SERVINGS.toString() else (current + 1).toString()
    }
}

/** Moves typed calories by 1 kcal; minus never goes below zero. */
fun stepKcalText(text: String, direction: Int, language: String): String {
    val current = parseOwnDecimal(text) ?: 0
    val next = (current + direction * 10).coerceIn(0, Nutrients.MAX_KCAL)
    return formatTenths(next, language)
}

/** Moves a macro for 100 g by 1 g; minus never goes below zero. */
fun stepMacro100Text(text: String, direction: Int, language: String): String {
    val current = parseMacroTenths(text) ?: 0
    val next = (current + direction * 10).coerceIn(0, Nutrients.MAX_MACRO)
    return formatTenths(next, language)
}

/** Cleans the typed amount of [part]: grams keep one decimal, natural units keep two. */
fun cleanOwnPartInput(part: OwnPart, text: String): String =
    if (ownPartUnitKind(part) == FoodUnitKind.GRAM) cleanOwnInput(text) else cleanDecimalInput(text)

/** The unit of [part] when its product still has it, otherwise grams. */
fun ownPartUnitKind(part: OwnPart): FoodUnitKind {
    val requested = part.unit?.takeIf { it != FoodUnitKind.GRAM } ?: return FoodUnitKind.GRAM
    return if (part.units.any { it.kind == requested }) requested else FoodUnitKind.GRAM
}

/** The weight of one unit of [part], or a gram when the unit is missing. */
fun ownPartUnit(part: OwnPart): FoodUnit =
    part.units.firstOrNull { it.kind == ownPartUnitKind(part) } ?: FoodUnit.GRAM

/** The weight of [part] in tenths of a gram, or null when its amount is empty or invalid. */
fun ownPartWeight(part: OwnPart): Int? {
    if (part.amountText.isBlank()) return null
    val kind = ownPartUnitKind(part)
    if (kind == FoodUnitKind.GRAM) return parseGramText(part.amountText)
    val count = parseFoodCount(part.amountText)?.takeIf { it > 0 } ?: return null
    return amountOf(ownPartUnit(part), count)
}

/** The sum of the parsed amounts of [parts] in tenths, or null when a part is invalid or empty. */
fun ownPartsSum(parts: List<OwnPart>): Int? {
    var sum = 0
    for (part in parts) {
        val amount = ownPartWeight(part) ?: return null
        sum += amount
    }
    return sum
}

/** The valid values of the product editor. [nutrients] is null when invalid. */
data class OwnProductValues(
    val name: String,
    val nutrients: Nutrients?,
    val limitError: Boolean,
    val canSave: Boolean,
    val brand: String = "",
)

/** The valid values of the dish editor. */
data class OwnDishValues(
    val name: String,
    val parts: List<OwnSnapshotPart>,
    val totalWeight: Int?,
    val weightValue: Int?,
    val nutrients: Nutrients?,
    val weightFits: Boolean,
    val limitError: Boolean,
    val canSave: Boolean,
    val servings: Int? = null,
    val servingsError: Boolean = false,
)

/** The calories from the valid macros of the editor, rounded as shown, or empty when there are none. */
fun ownCalculatedKcalText(editor: OwnEditor): String {
    val protein = parseMacroTenths(editor.proteinText) ?: return ""
    val fat = parseMacroTenths(editor.fatText) ?: return ""
    val carbs = parseMacroTenths(editor.carbsText) ?: return ""
    val sum = protein + fat + carbs
    if (sum <= 0 || sum > Nutrients.MAX_MACRO) return ""
    val rounded = (4 * protein + 9 * fat + 4 * carbs + 5) / 10
    return if (rounded > 0) rounded.toString() else ""
}

/** Checks the product editor: name and limits of the macros. */
fun ownProductValues(editor: OwnEditor): OwnProductValues {
    val name = editor.name.trim()
    val brand = editor.brand.trim()
    val nameOk = name.isNotEmpty() && name.length <= OWN_NAME_MAX
    if (editor.plain) {
        val kcal = parseKcalText(editor.kcalText)?.takeIf { it > 0 }
        val nutrients = kcal?.let { Nutrients(it) }
        return OwnProductValues(
            name = name,
            nutrients = nutrients,
            limitError = false,
            canSave = nameOk && nutrients != null,
            brand = brand,
        )
    }
    val protein = parseMacroTenths(editor.proteinText)
    val fat = parseMacroTenths(editor.fatText)
    val carbs = parseMacroTenths(editor.carbsText)
    if (protein == null || fat == null || carbs == null) {
        return OwnProductValues(name, null, false, false, brand)
    }
    val sum = protein + fat + carbs
    val over = sum > Nutrients.MAX_MACRO
    val ok = !over && sum > 0
    val nutrients = if (ok) Nutrients(4 * protein + 9 * fat + 4 * carbs, protein, fat, carbs) else null
    return OwnProductValues(
        name = name,
        nutrients = nutrients,
        limitError = over,
        canSave = nameOk && nutrients != null,
        brand = brand,
    )
}

/** Checks the dish editor: name, parts and cooked weight. */
fun ownDishValues(editor: OwnEditor): OwnDishValues {
    val name = editor.name.trim()
    val nameOk = name.isNotEmpty() && name.length <= OWN_NAME_MAX
    val snapshots = mutableListOf<OwnSnapshotPart>()
    var partsOk = editor.parts.isNotEmpty()
    for (part in editor.parts) {
        val amount = ownPartWeight(part)
        if (amount == null) {
            partsOk = false
            break
        }
        val unit = ownPartUnitKind(part).takeIf { it != FoodUnitKind.GRAM }
        snapshots += OwnSnapshotPart(part.ref, part.title, part.nutrients, amount, unit)
    }
    val weightText = editor.weightText.trim()
    val override = if (weightText.isEmpty()) null else parseGramText(weightText)
    val weightTextOk = weightText.isEmpty() || override != null
    val servingsRaw = editor.servingsText.trim()
    val servings = if (servingsRaw.isEmpty()) null else parseServingsText(servingsRaw)
    val servingsOk = servingsRaw.isEmpty() || servings != null
    val hasParts = partsOk && weightTextOk
    val coreParts = if (hasParts) snapshots.map { CoreDishPart(it.nutrients, it.amount) } else emptyList()
    val nutrients: Nutrients?
    val weightFits: Boolean
    if (hasParts) {
        nutrients = runCatching {
            if (override != null) dishNutrients(coreParts, override) else dishNutrients(coreParts)
        }.getOrNull()
        weightFits = dishWeightFits(coreParts, override)
    } else {
        nutrients = null
        weightFits = false
    }
    val effectiveWeight = if (!hasParts) {
        null
    } else {
        override ?: snapshots.sumOf { it.amount }
    }
    val canSave = nameOk && hasParts && servingsOk && nutrients != null && weightFits
    return OwnDishValues(
        name = name,
        parts = if (partsOk) snapshots else emptyList(),
        totalWeight = override,
        weightValue = effectiveWeight,
        nutrients = nutrients,
        weightFits = weightFits,
        limitError = hasParts && !weightFits,
        canSave = canSave,
        servings = if (servingsOk) servings else null,
        servingsError = !servingsOk,
    )
}

/** A new product editor; it always opens on the macros side. */
fun newOwnProductEditor(target: FoodAddTarget?, name: String): OwnEditor =
    OwnEditor(
        kind = OwnKind.PRODUCT,
        target = target,
        name = name.take(OWN_NAME_MAX),
    )

/** What a saved product looks like, used to tell whether the editor changed it. */
fun ownProductOriginal(product: OwnProduct): OwnOriginal {
    val nutrients = product.nutrients
    return OwnOriginal(
        name = product.name,
        kcal = nutrients.kcal,
        protein = nutrients.protein,
        fat = nutrients.fat,
        carbs = nutrients.carbs,
        totalWeight = null,
        parts = emptyList(),
        nutrients = nutrients,
        brand = product.brand?.trim()?.takeIf { it.isNotEmpty() },
    )
}

/** What a saved dish looks like, used to tell whether the editor changed it. */
fun ownDishOriginal(dish: Dish): OwnOriginal {
    val nutrients = dish.nutrients
    return OwnOriginal(
        name = dish.name,
        kcal = nutrients.kcal,
        protein = nutrients.protein,
        fat = nutrients.fat,
        carbs = nutrients.carbs,
        totalWeight = dish.totalWeight,
        parts = dish.parts.map { part ->
            OwnSnapshotPart(
                ref = part.foodRef,
                title = part.name,
                nutrients = part.nutrients,
                amount = part.amount,
                unit = part.unit?.takeIf { it != FoodUnitKind.GRAM },
            )
        },
        nutrients = nutrients,
        servings = dish.servings?.takeIf {
            it in FoodLimits.MIN_SERVINGS..FoodLimits.MAX_SERVINGS
        },
    )
}

/** The editor of an existing product; a product without macros opens in the plain form. */
fun ownProductEditor(product: OwnProduct, language: String): OwnEditor {
    val nutrients = product.nutrients
    val plain = !nutrients.complete
    return OwnEditor(
        kind = OwnKind.PRODUCT,
        editId = product.id,
        plain = plain,
        name = product.name,
        brand = product.brand.orEmpty(),
        kcalText = if (plain) formatTenths(nutrients.kcal, language) else "",
        proteinText = nutrients.protein?.let { formatTenths(it, language) }.orEmpty(),
        fatText = nutrients.fat?.let { formatTenths(it, language) }.orEmpty(),
        carbsText = nutrients.carbs?.let { formatTenths(it, language) }.orEmpty(),
        original = ownProductOriginal(product),
    )
}

/** A new dish editor. */
fun newOwnDishEditor(target: FoodAddTarget?, name: String): OwnEditor =
    OwnEditor(
        kind = OwnKind.DISH,
        target = target,
        name = name.take(OWN_NAME_MAX),
    )

private fun dishPartUnits(ref: String, unitsByRef: Map<String, List<FoodUnit>>): List<FoodUnit> {
    val provided = unitsByRef[ref].orEmpty()
    return when {
        provided.isEmpty() -> listOf(FoodUnit.GRAM)
        provided.any { it.kind == FoodUnitKind.GRAM } -> provided
        else -> provided + FoodUnit.GRAM
    }
}

private fun availablePartUnit(kind: FoodUnitKind?, units: List<FoodUnit>): FoodUnitKind? =
    kind?.takeIf { it != FoodUnitKind.GRAM }?.takeIf { requested -> units.any { it.kind == requested } }

/** The editor of an existing dish. [unitsByRef] are the units of the products today. */
fun ownDishEditor(
    dish: Dish,
    language: String,
    unitsByRef: Map<String, List<FoodUnit>> = emptyMap(),
): OwnEditor {
    val parts = dish.parts.map { part ->
        val units = dishPartUnits(part.foodRef, unitsByRef)
        val unit = availablePartUnit(part.unit, units)
        val amountText = if (unit == null) {
            formatTenths(part.amount, language)
        } else {
            val foodUnit = units.first { it.kind == unit }
            formatFoodCount(countOf(foodUnit, part.amount), language)
        }
        OwnPart(
            ref = part.foodRef,
            title = part.name,
            nutrients = part.nutrients,
            amountText = amountText,
            unit = unit,
            units = units,
        )
    }
    val original = ownDishOriginal(dish).let { orig ->
        orig.copy(
            parts = orig.parts.map { part ->
                part.copy(unit = availablePartUnit(part.unit, dishPartUnits(part.ref, unitsByRef)))
            },
        )
    }
    return OwnEditor(
        kind = OwnKind.DISH,
        editId = dish.id,
        name = dish.name,
        parts = parts,
        weightText = dish.totalWeight?.let { formatTenths(it, language) }.orEmpty(),
        servingsText = dish.servings
            ?.takeIf { it in FoodLimits.MIN_SERVINGS..FoodLimits.MAX_SERVINGS }
            ?.toString()
            .orEmpty(),
        original = original,
    )
}

/**
 * True when the editor has unsaved changes; a new untouched editor is not dirty.
 * The name prefilled from the search query of [waitingDish] is not a change by itself.
 */
fun ownDirty(editor: OwnEditor, waitingDish: OwnEditor? = null): Boolean {
    val original = editor.original
    if (original == null) {
        val prefilled = waitingDish?.searchQuery?.trim()?.take(OWN_NAME_MAX).orEmpty()
        if (editor.name != prefilled && (editor.name.isNotBlank() || prefilled.isNotBlank())) return true
        return when (editor.kind) {
            OwnKind.PRODUCT -> editor.brand.isNotBlank() || editor.kcalText.isNotEmpty() ||
                editor.proteinText.isNotEmpty() || editor.fatText.isNotEmpty() ||
                editor.carbsText.isNotEmpty()
            OwnKind.DISH -> editor.parts.isNotEmpty() || editor.weightText.isNotEmpty() ||
                editor.servingsText.isNotEmpty()
        }
    }
    if (editor.name.trim() != original.name) return true
    return when (editor.kind) {
        OwnKind.PRODUCT -> {
            if (editor.brand.trim() != original.brand?.trim().orEmpty()) return true
            if (editor.plain) {
                val kcal = parseKcalText(editor.kcalText)
                val saved = kcal?.takeIf { it > 0 }?.let { Nutrients(it) }
                saved != original.nutrients
            } else {
                val protein = parseMacroTenths(editor.proteinText)
                val fat = parseMacroTenths(editor.fatText)
                val carbs = parseMacroTenths(editor.carbsText)
                protein != (original.protein ?: 0) ||
                    fat != (original.fat ?: 0) ||
                    carbs != (original.carbs ?: 0)
            }
        }
        OwnKind.DISH -> {
            if (editor.parts.size != original.parts.size) return true
            for (index in editor.parts.indices) {
                val part = editor.parts[index]
                val saved = original.parts[index]
                if (part.ref != saved.ref) return true
                val unit = ownPartUnitKind(part).takeIf { it != FoodUnitKind.GRAM }
                if (unit != saved.unit?.takeIf { it != FoodUnitKind.GRAM }) return true
                if (ownPartWeight(part) != saved.amount) return true
            }
            if (editor.weightText.isBlank()) {
                if (original.totalWeight != null) return true
            } else if (parseGramText(editor.weightText) != original.totalWeight) {
                return true
            }
            if (editor.servingsText.isBlank()) {
                original.servings != null
            } else {
                parseServingsText(editor.servingsText) != original.servings ||
                    parseServingsText(editor.servingsText) == null
            }
        }
    }
}

/** True when saving [nutrients] changes the nutrients per 100 g of an existing food. */
fun ownNutrientsChanged(editor: OwnEditor, nutrients: Nutrients?): Boolean {
    val original = editor.original ?: return false
    if (nutrients == null) return false
    val old = original.nutrients
    return nutrients.kcal != old.kcal ||
        nutrients.protein != old.protein ||
        nutrients.fat != old.fat ||
        nutrients.carbs != old.carbs
}

/** The product to save from the editor. */
fun ownProductFrom(editor: OwnEditor, values: OwnProductValues): OwnProduct = OwnProduct(
    id = editor.editId.orEmpty(),
    name = values.name,
    nutrients = requireNotNull(values.nutrients),
    brand = values.brand.trim().takeIf { it.isNotEmpty() },
)

/** The dish to save from the editor. */
fun ownDishFrom(editor: OwnEditor, values: OwnDishValues): Dish = Dish(
    id = editor.editId.orEmpty(),
    name = values.name,
    totalWeight = values.totalWeight,
    parts = values.parts.map { part ->
        DishPart(
            foodRef = part.ref,
            name = part.title,
            amount = part.amount,
            nutrients = part.nutrients,
            unit = part.unit?.takeIf { it != FoodUnitKind.GRAM },
        )
    },
    servings = values.servings,
)

/** The default choice of the recalculate sheet: the first period with entries. */
fun defaultRecalc(counts: EntryCounts): Recalculate = when {
    counts.sevenDays > 0 -> Recalculate.DAYS7
    counts.thirtyDays > 0 -> Recalculate.DAYS30
    counts.allTime > 0 -> Recalculate.ALL
    else -> Recalculate.NOT
}
