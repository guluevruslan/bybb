package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.countOf
import io.github.guluevruslan.bybb.core.food.startAmount
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate

/**
 * The state of the own food editor: the open product or dish editor and the dish
 * that waits below a product created from its search sheet. It holds values only;
 * the screen of the Food tab stays in FoodState.
 */
@Stable
class OwnFoodState(
    editor: OwnEditor? = null,
    waitingDish: OwnEditor? = null,
) {
    /** The open screen of an own product or dish, or null when it is closed. */
    var editor: OwnEditor? by mutableStateOf(editor)
        private set

    /** The dish editor waiting below a product created from its search sheet, or null. */
    var waitingDish: OwnEditor? by mutableStateOf(waitingDish)
        private set

    /** Opens a new product editor unless another editor is already open. */
    fun openProduct(editor: OwnEditor): Boolean {
        if (this.editor != null) return false
        this.editor = editor
        return true
    }

    /** Opens a new dish editor unless another editor is already open. */
    fun openDish(editor: OwnEditor): Boolean {
        if (this.editor != null) return false
        this.editor = editor
        return true
    }

    /**
     * Opens a new product editor above the dish that waits with its open search sheet.
     * The name is prefilled with the trimmed query as typed, and the product has no meal target.
     */
    fun openProductFromDish() {
        val dish = editor ?: return
        if (waitingDish != null || dish.kind != OwnKind.DISH || !dish.searchOpen) return
        val name = dish.searchQuery.trim().take(OWN_NAME_MAX)
        waitingDish = dish
        editor = newOwnProductEditor(target = null, name = name)
    }

    /** Opens an existing product for correction from the settings. */
    fun openProductEdit(product: OwnProduct, language: String) {
        if (editor != null) return
        editor = ownProductEditor(product, language)
    }

    /** Opens an existing dish for correction from the settings. */
    fun openDishEdit(
        dish: Dish,
        language: String,
        unitsByRef: Map<String, List<FoodUnit>> = emptyMap(),
    ) {
        if (editor != null) return
        editor = ownDishEditor(dish, language, unitsByRef)
    }

    /**
     * Remembers the product just saved by the editor. If adding it to the meal fails,
     * the next save updates this product instead of creating a second one.
     */
    fun productCreated(id: String, product: OwnProduct) {
        update { editor ->
            if (editor.kind != OwnKind.PRODUCT || (editor.editId != null && editor.editId != id)) {
                editor
            } else {
                editor.copy(editId = id, original = ownProductOriginal(product))
            }
        }
    }

    /** Remembers the dish just saved by the editor, for a retry after a failed add. */
    fun dishCreated(id: String, dish: Dish) {
        update { editor ->
            if (editor.kind != OwnKind.DISH || (editor.editId != null && editor.editId != id)) {
                editor
            } else {
                editor.copy(editId = id, original = ownDishOriginal(dish))
            }
        }
    }

    /** Closes the open editor; a product above a dish returns to that dish instead. */
    fun close() {
        val waiting = waitingDish
        if (waiting != null) {
            editor = waiting
            waitingDish = null
        } else {
            editor = null
        }
    }

    /**
     * Adds the product just created from the search sheet of [waitingDish] as its last part
     * and returns to the dish with the search sheet closed. Nothing goes to the meal.
     */
    fun finishDishProduct(id: String, title: String, nutrients: Nutrients) {
        val dish = waitingDish ?: return
        if (dish.kind != OwnKind.DISH) return
        val part = OwnPart(
            ref = id,
            title = title,
            nutrients = nutrients,
            amountText = "",
            unit = null,
            units = listOf(FoodUnit.GRAM),
        )
        waitingDish = null
        editor = dish.copy(
            parts = dish.parts + part,
            focusPart = dish.parts.size,
            searchOpen = false,
            searchQuery = "",
        )
    }

    private fun update(block: (OwnEditor) -> OwnEditor) {
        val current = editor ?: return
        editor = block(current)
    }

    fun changeName(text: String) {
        update { it.copy(name = text.take(OWN_NAME_MAX)) }
    }

    fun changeBrand(text: String) {
        update { it.copy(brand = text.take(OWN_BRAND_MAX)) }
    }

    fun changeKcal(text: String) {
        update { it.copy(kcalText = cleanOwnInput(text)) }
    }

    fun changeProtein(text: String) {
        update { it.copy(proteinText = cleanOwnInput(text)) }
    }

    fun changeFat(text: String) {
        update { it.copy(fatText = cleanOwnInput(text)) }
    }

    fun changeCarbs(text: String) {
        update { it.copy(carbsText = cleanOwnInput(text)) }
    }

    fun changeWeight(text: String) {
        update { it.copy(weightText = cleanOwnInput(text)) }
    }

    fun changeServings(text: String) {
        update { it.copy(servingsText = cleanServingsInput(text)) }
    }

    fun stepServings(direction: Int) {
        update { it.copy(servingsText = stepServingsText(it.servingsText, direction)) }
    }

    fun changePartAmount(index: Int, text: String) {
        update { editor ->
            if (index !in editor.parts.indices) return@update editor
            editor.copy(
                parts = editor.parts.mapIndexed { i, part ->
                    if (i == index) part.copy(amountText = cleanOwnPartInput(part, text)) else part
                },
            )
        }
    }

    fun stepKcal(direction: Int, language: String) {
        update { it.copy(kcalText = stepKcalText(it.kcalText, direction, language)) }
    }

    fun stepProtein(direction: Int, language: String) {
        update { it.copy(proteinText = stepMacro100Text(it.proteinText, direction, language)) }
    }

    fun stepFat(direction: Int, language: String) {
        update { it.copy(fatText = stepMacro100Text(it.fatText, direction, language)) }
    }

    fun stepCarbs(direction: Int, language: String) {
        update { it.copy(carbsText = stepMacro100Text(it.carbsText, direction, language)) }
    }

    fun stepWeight(direction: Int, language: String) {
        update { editor ->
            val current = editor.weightText.ifBlank {
                ownPartsSum(editor.parts)?.let { formatTenths(it, language) }.orEmpty()
            }
            editor.copy(weightText = stepGramText(current, direction, language))
        }
    }

    fun stepPartAmount(index: Int, direction: Int, language: String) {
        update { editor ->
            if (index !in editor.parts.indices) return@update editor
            editor.copy(
                parts = editor.parts.mapIndexed { i, part ->
                    if (i == index) {
                        val next = if (ownPartUnitKind(part) == FoodUnitKind.GRAM) {
                            stepGramText(part.amountText, direction, language)
                        } else {
                            stepFoodCount(ownPartUnit(part), part.amountText, direction, language)
                        }
                        part.copy(amountText = next)
                    } else {
                        part
                    }
                },
            )
        }
    }

    /** Switches a part between grams and a natural unit, keeping its weight. */
    fun selectPartUnit(index: Int, kind: FoodUnitKind, language: String) {
        update { editor ->
            if (index !in editor.parts.indices) return@update editor
            editor.copy(
                parts = editor.parts.mapIndexed { i, part ->
                    if (i != index) return@mapIndexed part
                    val from = ownPartUnitKind(part)
                    val next = if (kind == FoodUnitKind.GRAM || part.units.any { it.kind == kind }) {
                        kind
                    } else {
                        FoodUnitKind.GRAM
                    }
                    if (from == next) return@mapIndexed part
                    val converted = changeFoodUnit(part.units, from, part.amountText, next, language)
                    part.copy(
                        unit = next.takeIf { it != FoodUnitKind.GRAM },
                        amountText = converted,
                    )
                },
            )
        }
    }

    /** Clears the one-time focus request of a part once its field got the focus. */
    fun clearPartFocus(index: Int) {
        update { editor ->
            if (editor.focusPart == index) editor.copy(focusPart = null) else editor
        }
    }

    fun removePart(index: Int) {
        update { editor ->
            if (index !in editor.parts.indices) {
                editor
            } else {
                editor.copy(parts = editor.parts.filterIndexed { i, _ -> i != index })
            }
        }
    }

    fun showPartSearch() {
        update { editor ->
            if (editor.kind != OwnKind.DISH) editor else editor.copy(searchOpen = true, searchQuery = "")
        }
    }

    fun changePartQuery(text: String) {
        update { editor ->
            if (!editor.searchOpen) editor else editor.copy(searchQuery = text.take(SEARCH_MAX_LENGTH))
        }
    }

    fun closePartSearch() {
        update { it.copy(searchOpen = false, searchQuery = "") }
    }

    /** Adds a product as a new part of the dish; the same product can be added again. */
    fun addPart(
        ref: String,
        title: String,
        nutrients: Nutrients,
        units: List<FoodUnit>,
        language: String,
    ) {
        update { editor ->
            if (!editor.searchOpen || editor.kind != OwnKind.DISH) return@update editor
            val safeUnits = units.ifEmpty { listOf(FoodUnit.GRAM) }
            val natural = safeUnits.firstOrNull { it.kind != FoodUnitKind.GRAM }
            val count = natural?.let { countOf(it, startAmount(safeUnits)) }
            val part = OwnPart(
                ref = ref,
                title = title,
                nutrients = nutrients,
                amountText = if (count == null) "" else formatFoodCount(count, language),
                unit = natural?.kind,
                units = safeUnits,
            )
            editor.copy(
                parts = editor.parts + part,
                focusPart = if (natural == null) editor.parts.size else null,
                searchOpen = false,
                searchQuery = "",
            )
        }
    }

    /** Shows the calories side of the product editor, offering the calculated calories when empty. */
    fun showCalories() {
        update { editor ->
            if (editor.kind != OwnKind.PRODUCT || editor.plain) {
                editor
            } else {
                val kcal = if (editor.kcalText.isEmpty()) ownCalculatedKcalText(editor) else editor.kcalText
                editor.copy(plain = true, kcalText = kcal)
            }
        }
    }

    /** Shows the macros side of the product editor without changing the typed numbers. */
    fun showMacros() {
        update { editor ->
            if (editor.kind != OwnKind.PRODUCT || !editor.plain) editor else editor.copy(plain = false)
        }
    }

    fun askDelete() {
        update { editor -> if (editor.editId == null) editor else editor.copy(deleteAsk = true) }
    }

    fun cancelDelete() {
        update { it.copy(deleteAsk = false) }
    }

    fun openUnsaved() {
        update { editor -> if (editor.unsavedAsk) editor else editor.copy(unsavedAsk = true) }
    }

    fun closeUnsaved() {
        update { it.copy(unsavedAsk = false) }
    }

    /** Opens the recalculate sheet after a correction changed the nutrients. */
    fun openRecalc(counts: EntryCounts) {
        update { editor ->
            if (editor.editId == null) {
                editor
            } else {
                editor.copy(
                    unsavedAsk = false,
                    recalc = RecalcSheet(counts = counts, choice = defaultRecalc(counts)),
                )
            }
        }
    }

    fun selectRecalc(choice: Recalculate) {
        update { editor ->
            val sheet = editor.recalc ?: return@update editor
            editor.copy(recalc = sheet.copy(choice = choice))
        }
    }

    fun closeRecalc() {
        update { it.copy(recalc = null) }
    }

    /**
     * Closes the top editor overlay on Back: the search, the delete question, the
     * recalculation, the unsaved question, then the editor when it has no changes.
     * True when something was closed.
     */
    fun back(): Boolean {
        val current = editor ?: return false
        when {
            current.searchOpen -> closePartSearch()
            current.deleteAsk -> cancelDelete()
            current.recalc != null -> closeRecalc()
            current.unsavedAsk -> closeUnsaved()
            ownDirty(current, waitingDish) -> openUnsaved()
            else -> close()
        }
        return true
    }
}

private const val SEARCH_MAX_LENGTH = 60
