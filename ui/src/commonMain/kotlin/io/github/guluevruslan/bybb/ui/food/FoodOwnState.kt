package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.DishPart as CoreDishPart
import io.github.guluevruslan.bybb.core.food.FoodLimits
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.dishNutrients
import io.github.guluevruslan.bybb.core.food.dishWeightFits
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate

/** Which editor of the own food screens is open. */
enum class OwnKind {
    PRODUCT,
    DISH,
}

/** The default portion weight of a new product or dish, in grams. */
const val DEFAULT_PORTION_TEXT = "100"

/** The longest name of a product or a dish. */
const val OWN_NAME_MAX = 60

/** One product in a dish editor with its raw amount. */
data class OwnPart(
    val ref: String,
    val title: String,
    val nutrients: Nutrients,
    val amountText: String,
)

/** A part of a saved dish. */
data class OwnSnapshotPart(
    val ref: String,
    val title: String,
    val nutrients: Nutrients,
    val amount: Int,
)

/** What an existing product or dish looked like when its editor opened. */
data class OwnOriginal(
    val name: String,
    val kcal: Int,
    val protein: Int?,
    val fat: Int?,
    val carbs: Int?,
    val portion: Int,
    val totalWeight: Int?,
    val parts: List<OwnSnapshotPart>,
    val nutrients: Nutrients,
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
    val kcalText: String = "",
    val proteinText: String = "",
    val fatText: String = "",
    val carbsText: String = "",
    val portionText: String = DEFAULT_PORTION_TEXT,
    val parts: List<OwnPart> = emptyList(),
    val weightText: String = "",
    val searchOpen: Boolean = false,
    val searchQuery: String = "",
    val deleteAsk: Boolean = false,
    val recalc: RecalcSheet? = null,
    val unsavedAsk: Boolean = false,
    val original: OwnOriginal? = null,
)

/** Keeps digits and one decimal separator, at most one fraction digit and five whole digits. */
fun cleanOwnInput(text: String): String {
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
            out.append(c)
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

/** The sum of the parsed amounts of [parts] in tenths, or null when a part is invalid. */
fun ownPartsSum(parts: List<OwnPart>): Int? {
    var sum = 0
    for (part in parts) {
        val amount = parseGramText(part.amountText) ?: return null
        sum += amount
    }
    return sum
}

/** The valid values of the product editor. [nutrients] and [portion] are null when invalid. */
data class OwnProductValues(
    val name: String,
    val nutrients: Nutrients?,
    val portion: Int?,
    val limitError: Boolean,
    val canSave: Boolean,
)

/** The valid values of the dish editor. */
data class OwnDishValues(
    val name: String,
    val parts: List<OwnSnapshotPart>,
    val totalWeight: Int?,
    val weightValue: Int?,
    val portion: Int?,
    val nutrients: Nutrients?,
    val weightFits: Boolean,
    val limitError: Boolean,
    val canSave: Boolean,
)

/** Checks the product editor: name, limits of the macros and the portion. */
fun ownProductValues(editor: OwnEditor): OwnProductValues {
    val name = editor.name.trim()
    val nameOk = name.isNotEmpty() && name.length <= OWN_NAME_MAX
    val portion = parseGramText(editor.portionText)
    if (editor.plain) {
        val kcal = parseKcalText(editor.kcalText)?.takeIf { it > 0 }
        val nutrients = kcal?.let { Nutrients(it) }
        return OwnProductValues(
            name = name,
            nutrients = nutrients,
            portion = portion,
            limitError = false,
            canSave = nameOk && portion != null && nutrients != null,
        )
    }
    val protein = parseMacroTenths(editor.proteinText)
    val fat = parseMacroTenths(editor.fatText)
    val carbs = parseMacroTenths(editor.carbsText)
    if (protein == null || fat == null || carbs == null) {
        return OwnProductValues(name, null, portion, false, false)
    }
    val sum = protein + fat + carbs
    val over = sum > Nutrients.MAX_MACRO
    val ok = !over && sum > 0
    val nutrients = if (ok) Nutrients(4 * protein + 9 * fat + 4 * carbs, protein, fat, carbs) else null
    return OwnProductValues(
        name = name,
        nutrients = nutrients,
        portion = portion,
        limitError = over,
        canSave = nameOk && portion != null && nutrients != null,
    )
}

/** Checks the dish editor: name, parts, cooked weight and portion. */
fun ownDishValues(editor: OwnEditor): OwnDishValues {
    val name = editor.name.trim()
    val nameOk = name.isNotEmpty() && name.length <= OWN_NAME_MAX
    val portion = parseGramText(editor.portionText)
    val snapshots = mutableListOf<OwnSnapshotPart>()
    var partsOk = editor.parts.isNotEmpty()
    for (part in editor.parts) {
        val amount = parseGramText(part.amountText)
        if (amount == null) {
            partsOk = false
            break
        }
        snapshots += OwnSnapshotPart(part.ref, part.title, part.nutrients, amount)
    }
    val weightText = editor.weightText.trim()
    val override = if (weightText.isEmpty()) null else parseGramText(weightText)
    val weightTextOk = weightText.isEmpty() || override != null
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
    val canSave = nameOk && hasParts && portion != null && nutrients != null && weightFits
    return OwnDishValues(
        name = name,
        parts = if (partsOk) snapshots else emptyList(),
        totalWeight = override,
        weightValue = effectiveWeight,
        portion = portion,
        nutrients = nutrients,
        weightFits = weightFits,
        limitError = hasParts && !weightFits,
        canSave = canSave,
    )
}

/** A new product editor; [plain] shows only calories with the link to the full form. */
fun newOwnProductEditor(target: FoodAddTarget?, plain: Boolean, name: String): OwnEditor =
    OwnEditor(
        kind = OwnKind.PRODUCT,
        target = target,
        plain = plain,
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
        portion = product.portion,
        totalWeight = null,
        parts = emptyList(),
        nutrients = nutrients,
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
        portion = dish.portion,
        totalWeight = dish.totalWeight,
        parts = dish.parts.map { part ->
            OwnSnapshotPart(
                ref = part.foodRef,
                title = part.name,
                nutrients = part.nutrients,
                amount = part.amount,
            )
        },
        nutrients = nutrients,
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
        kcalText = if (plain) formatTenths(nutrients.kcal, language) else "",
        proteinText = nutrients.protein?.let { formatTenths(it, language) }.orEmpty(),
        fatText = nutrients.fat?.let { formatTenths(it, language) }.orEmpty(),
        carbsText = nutrients.carbs?.let { formatTenths(it, language) }.orEmpty(),
        portionText = formatTenths(product.portion, language),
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

/** The editor of an existing dish. */
fun ownDishEditor(dish: Dish, language: String): OwnEditor {
    val parts = dish.parts.map { part ->
        OwnPart(
            ref = part.foodRef,
            title = part.name,
            nutrients = part.nutrients,
            amountText = formatTenths(part.amount, language),
        )
    }
    return OwnEditor(
        kind = OwnKind.DISH,
        editId = dish.id,
        name = dish.name,
        portionText = formatTenths(dish.portion, language),
        parts = parts,
        weightText = dish.totalWeight?.let { formatTenths(it, language) }.orEmpty(),
        original = ownDishOriginal(dish),
    )
}

/** True when the editor has unsaved changes; a new untouched editor is not dirty. */
fun ownDirty(editor: OwnEditor): Boolean {
    val original = editor.original
    if (original == null) {
        if (editor.name.isNotBlank()) return true
        return when (editor.kind) {
            OwnKind.PRODUCT -> editor.kcalText.isNotEmpty() || editor.proteinText.isNotEmpty() ||
                editor.fatText.isNotEmpty() || editor.carbsText.isNotEmpty() ||
                editor.portionText != DEFAULT_PORTION_TEXT
            OwnKind.DISH -> editor.parts.isNotEmpty() || editor.weightText.isNotEmpty() ||
                editor.portionText != DEFAULT_PORTION_TEXT
        }
    }
    if (editor.name.trim() != original.name) return true
    if (parseGramText(editor.portionText) != original.portion) return true
    return when (editor.kind) {
        OwnKind.PRODUCT -> {
            if (editor.plain) {
                parseKcalText(editor.kcalText) != original.kcal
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
                if (parseGramText(part.amountText) != saved.amount) return true
            }
            if (editor.weightText.isBlank()) {
                original.totalWeight != null
            } else {
                parseGramText(editor.weightText) != original.totalWeight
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
    portion = requireNotNull(values.portion),
)

/** The dish to save from the editor. */
fun ownDishFrom(editor: OwnEditor, values: OwnDishValues): Dish = Dish(
    id = editor.editId.orEmpty(),
    name = values.name,
    totalWeight = values.totalWeight,
    portion = requireNotNull(values.portion),
    parts = values.parts.map { part ->
        DishPart(
            foodRef = part.ref,
            name = part.title,
            amount = part.amount,
            nutrients = part.nutrients,
        )
    },
)

/** The default choice of the recalculate sheet: the first period with entries. */
fun defaultRecalc(counts: EntryCounts): Recalculate = when {
    counts.sevenDays > 0 -> Recalculate.DAYS7
    counts.thirtyDays > 0 -> Recalculate.DAYS30
    counts.allTime > 0 -> Recalculate.ALL
    else -> Recalculate.NOT
}
