package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodEntry
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.dishPartWeight
import io.github.guluevruslan.bybb.core.food.eaten
import io.github.guluevruslan.bybb.core.food.searchFood
import io.github.guluevruslan.bybb.core.food.startAmount
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
import io.github.guluevruslan.bybb.ui.common.russianPlural

/** One number row of an own food screen: the label, its hint and the step descriptions. */
data class StepField(
    val label: String,
    val labelHint: String?,
    val value: String,
    val placeholder: String,
    val suffix: String,
    val lessLabel: String,
    val moreLabel: String,
    val inputLabel: String,
)

/** One chip of the switch between the calories and the macros of a product. */
data class OwnSideChip(
    val label: String,
    val calories: Boolean,
    val selected: Boolean,
)

/** Everything the product editor shows. */
data class OwnProductView(
    val parentTitle: String,
    val namePlaceholder: String,
    val name: String,
    val brandLabel: String,
    val brandPlaceholder: String,
    val brand: String,
    val plain: Boolean,
    val sectionTitle: String,
    val sideChips: List<OwnSideChip>,
    val kcalRow: StepField?,
    val kcalLabel: String,
    val kcalValueText: String,
    val macros: List<StepField>,
    val limitText: String?,
    val deleteText: String?,
    val saveText: String,
    val canSave: Boolean,
)

/** One product row of the dish editor. */
data class OwnDishPartView(
    val index: Int,
    val title: String,
    val kcalText: String,
    val value: String,
    val suffix: String,
    val chips: List<AmountChip>,
    val focus: Boolean,
    val lessLabel: String,
    val moreLabel: String,
    val inputLabel: String,
    val removeLabel: String,
    val mark: String? = null,
    val brand: String? = null,
)

/** Everything the dish editor shows. */
data class OwnDishView(
    val parentTitle: String,
    val namePlaceholder: String,
    val name: String,
    val productsTitle: String,
    val parts: List<OwnDishPartView>,
    val addProductText: String,
    val cookedTitle: String,
    val yieldHint: String,
    val weight: StepField,
    val servings: StepField,
    val nutrientsTitle: String,
    val nutrients: List<NutrientCell>,
    val totalLine: String,
    val limitText: String?,
    val deleteText: String?,
    val saveText: String,
    val canSave: Boolean,
)

/** One row of the product search sheet of a dish. */
data class OwnSearchRow(
    val ref: String,
    val title: String,
    val subtitle: String,
    val mark: String? = null,
    val brand: String? = null,
)

/** The product search sheet of a dish. */
data class OwnSearchView(
    val title: String,
    val placeholder: String,
    val searchDescription: String,
    val rows: List<OwnSearchRow>,
    val empty: Boolean,
    val addText: String,
)

/** The action that creates an own product from [query]: the name is a part of the label. */
fun addOwnProductText(query: String, language: String): String {
    val name = query.trim()
    return when {
        name.isEmpty() -> if (isRussian(language)) "Добавить свой продукт" else "Add own product"
        isRussian(language) -> "Добавить свой продукт «$name»"
        else -> "Add own product “$name”"
    }
}

/** The action that creates an own dish from [query]: the name is a part of the label. */
fun addOwnDishText(query: String, language: String): String {
    val name = query.trim()
    return when {
        name.isEmpty() -> if (isRussian(language)) "Добавить своё блюдо" else "Add own dish"
        isRussian(language) -> "Добавить своё блюдо «$name»"
        else -> "Add own dish “$name”"
    }
}

/** One row of "Own products and dishes". */
data class MineRow(
    val id: String,
    val kind: OwnKind,
    val title: String,
    val subtitle: String,
    val brand: String? = null,
)

/** One collapsible block of "Own products and dishes": products or dishes. */
data class MineSection(
    val kind: OwnKind,
    val title: String,
    val count: Int,
    val expanded: Boolean,
    val rows: List<MineRow>,
    val addLabel: String,
    val emptyText: String,
)

/** Everything the list "Own products and dishes" shows. */
data class MineView(
    val parentTitle: String,
    val title: String,
    val emptyText: String,
    val query: String,
    val searchPlaceholder: String,
    val searching: Boolean,
    val sections: List<MineSection>,
    val nothingText: String,
    val addProductText: String,
    val addDishText: String,
)

/** One choice of the recalculate sheet. */
data class RecalcOption(
    val choice: Recalculate,
    val title: String,
    val subtitle: String,
    val selected: Boolean,
)

/** The recalculate sheet view. */
data class RecalcView(
    val title: String,
    val body: String,
    val options: List<RecalcOption>,
    val confirmText: String,
)

/** The weight of 100 g in tenths of a gram. */
private const val PER_100_G = 1000

/** True when [ref] is an own product or an own dish rather than a built-in product. */
internal fun isOwnFoodRef(ref: String?): Boolean =
    !ref.isNullOrEmpty() && FoodBase.find(ref) == null

/** What a screen reader says for the mark of an own food, or null for a built-in food. */
fun ownFoodMark(own: Boolean, dish: Boolean, language: String): String? {
    if (!own) return null
    val ru = isRussian(language)
    return when {
        dish -> if (ru) "своё блюдо" else "own dish"
        else -> if (ru) "свой продукт" else "own product"
    }
}

/** The name of the food the editor edits, with the brand of a product. */
fun ownDisplayName(editor: OwnEditor, language: String): String = when (editor.kind) {
    OwnKind.PRODUCT -> foodDisplayName(
        editor.name,
        editor.brand.trim().takeIf { it.isNotEmpty() },
        language,
    )
    OwnKind.DISH -> editor.name.trim().ifEmpty { untitledFood(language) }
}

private fun gramsUnit(language: String): String = if (isRussian(language)) "г" else "g"

private fun kcalUnit(language: String): String = if (isRussian(language)) "ккал" else "kcal"

private fun stepField(
    label: String,
    hint: String?,
    value: String,
    suffix: String,
    language: String,
    placeholder: String = "0",
): StepField {
    val ru = isRussian(language)
    return StepField(
        label = label,
        labelHint = hint,
        value = value,
        placeholder = placeholder,
        suffix = suffix,
        lessLabel = "$label: ${if (ru) "меньше" else "less"}",
        moreLabel = "$label: ${if (ru) "больше" else "more"}",
        inputLabel = "$label, ${if (ru) "число" else "number"}",
    )
}

private fun wasText(original: Int, language: String, unit: String): String {
    val number = formatTenths(original, language)
    return if (isRussian(language)) "было $number $unit" else "was $number $unit"
}

private fun kcalRounded(tenths: Int): Int = (tenths + 5) / 10

private fun macroGrams(tenths: Int): Int = (tenths + 5) / 10

/** The editor of a product as the product screen shows it. [waitingDish] is the dish below it. */
fun ownProductView(
    editor: OwnEditor,
    language: String,
    waitingDish: OwnEditor? = null,
): OwnProductView {
    val ru = isRussian(language)
    val values = ownProductValues(editor)
    val grams = gramsUnit(language)
    val original = editor.original
    val proteinLabel = if (ru) "Белки" else "Protein"
    val fatLabel = if (ru) "Жиры" else "Fat"
    val carbsLabel = if (ru) "Углеводы" else "Carbs"
    val caloriesLabel = if (ru) "Калории" else "Calories"

    val kcalRow: StepField?
    val macros: List<StepField>
    val kcalValue: Int
    if (editor.plain) {
        val kcalHint = original?.let { orig ->
            val current = parseKcalText(editor.kcalText)
            if (current != null && current != orig.kcal) wasText(orig.kcal, language, kcalUnit(language)) else null
        }
        kcalRow = stepField(caloriesLabel, kcalHint, editor.kcalText, kcalUnit(language), language)
        macros = emptyList()
        kcalValue = parseKcalText(editor.kcalText) ?: 0
    } else {
        val protein = parseMacroTenths(editor.proteinText)
        val fat = parseMacroTenths(editor.fatText)
        val carbs = parseMacroTenths(editor.carbsText)
        kcalRow = null
        macros = listOf(
            stepField(
                proteinLabel,
                macroWas(original, editor.proteinText, original?.protein, language),
                editor.proteinText,
                grams,
                language,
            ),
            stepField(
                fatLabel,
                macroWas(original, editor.fatText, original?.fat, language),
                editor.fatText,
                grams,
                language,
            ),
            stepField(
                carbsLabel,
                macroWas(original, editor.carbsText, original?.carbs, language),
                editor.carbsText,
                grams,
                language,
            ),
        )
        kcalValue = if (protein != null && fat != null && carbs != null) {
            4 * protein + 9 * fat + 4 * carbs
        } else {
            0
        }
    }
    return OwnProductView(
        parentTitle = ownParentTitle(editor, language, waitingDish),
        namePlaceholder = if (ru) "Название продукта" else "Product name",
        name = editor.name,
        brandLabel = if (ru) "Бренд" else "Brand",
        brandPlaceholder = if (ru) "Необязательно, например Heinz" else "Optional, for example Heinz",
        brand = editor.brand,
        plain = editor.plain,
        sectionTitle = if (ru) "На 100 г" else "Per 100 g",
        sideChips = listOf(
            OwnSideChip(label = caloriesLabel, calories = true, selected = editor.plain),
            OwnSideChip(label = if (ru) "БЖУ" else "P/F/C", calories = false, selected = !editor.plain),
        ),
        kcalRow = kcalRow,
        kcalLabel = caloriesLabel,
        kcalValueText = kcalText(kcalRounded(kcalValue), language),
        macros = macros,
        limitText = if (values.limitError) {
            if (ru) {
                "Белки, жиры и углеводы вместе не больше 100 г"
            } else {
                "Protein, fat and carbs together must not exceed 100 g"
            }
        } else {
            null
        },
        deleteText = if (editor.editId != null) (if (ru) "Удалить продукт" else "Delete product") else null,
        saveText = if (ru) "Сохранить" else "Save",
        canSave = values.canSave,
    )
}

private fun macroWas(
    original: OwnOriginal?,
    text: String,
    saved: Int?,
    language: String,
): String? {
    if (original == null || saved == null) return null
    val current = parseMacroTenths(text) ?: return null
    if (current == saved) return null
    return wasText(saved, language, gramsUnit(language))
}

/** The editor of a dish as the dish screen shows it. */
fun ownDishView(
    editor: OwnEditor,
    language: String,
    brands: Map<String, String> = emptyMap(),
): OwnDishView {
    val ru = isRussian(language)
    val values = ownDishValues(editor)
    val grams = gramsUnit(language)
    val sum = ownPartsSum(editor.parts)
    val sumText = if (sum == null) "" else formatTenths(sum, language)
    val weight = stepField(
        label = if (ru) "Готовый вес" else "Cooked weight",
        hint = if (ru) "без кастрюли" else "without the pot",
        value = editor.weightText,
        suffix = grams,
        language = language,
        placeholder = sumText.ifEmpty { "0" },
    )
    val servings = stepField(
        label = if (ru) "На сколько частей" else "Number of parts",
        hint = if (ru) "например, тарелок" else "for example plates",
        value = editor.servingsText,
        suffix = "",
        language = language,
    )
    val parts = editor.parts.mapIndexed { index, part ->
        val weight = ownPartWeight(part)
        val kind = ownPartUnitKind(part)
        val kcalLine = weight?.let { kcalText(eaten(part.nutrients, it).kcalRounded(), language) }.orEmpty()
        val detail = if (weight != null && kind != FoodUnitKind.GRAM) {
            "${gramsText(weight, language)}, $kcalLine"
        } else {
            kcalLine
        }
        val natural = part.units.filter { it.kind != FoodUnitKind.GRAM }
        val gram = part.units.firstOrNull { it.kind == FoodUnitKind.GRAM } ?: FoodUnit.GRAM
        val chips = if (natural.isEmpty()) {
            emptyList()
        } else {
            (natural + gram).map { unit ->
                AmountChip(
                    kind = unit.kind,
                    label = amountChipLabel(unit, language),
                    selected = unit.kind == kind,
                )
            }
        }
        OwnDishPartView(
            index = index,
            title = part.title,
            kcalText = detail,
            value = part.amountText,
            suffix = foodUnitLabel(kind, language),
            chips = chips,
            focus = editor.focusPart == index,
            lessLabel = "${part.title}: ${if (ru) "меньше" else "less"}",
            moreLabel = "${part.title}: ${if (ru) "больше" else "more"}",
            inputLabel = "${part.title}, ${if (ru) "число" else "number"}",
            removeLabel = if (ru) "Убрать: ${part.title}" else "Remove: ${part.title}",
            mark = ownFoodMark(isOwnFoodRef(part.ref), dish = false, language = language),
            brand = brands[part.ref]?.trim()?.takeIf { it.isNotEmpty() },
        )
    }
    val dishWeight = values.weightValue
    val totalEaten = if (values.parts.isNotEmpty()) {
        Eaten.sum(values.parts.map { eaten(it.nutrients, it.amount) })
    } else {
        Eaten.ZERO
    }
    val partWeight = if (values.servings != null && dishWeight != null) {
        dishPartWeight(dishWeight, values.servings)
    } else {
        null
    }
    val nutrientsTitle: String
    val nutrients: List<NutrientCell>
    if (values.servings != null && values.nutrients != null) {
        val headingGrams = if (values.totalWeight != null && partWeight != null) {
            ", ${gramsText(partWeight, language)}"
        } else {
            ""
        }
        nutrientsTitle = (if (ru) "Одна часть" else "One part") + headingGrams
        nutrients = if (partWeight != null) {
            dishShareCells(values.parts, values.servings, language)
        } else {
            emptyList()
        }
    } else {
        nutrients = dishNutrientsCells(values.nutrients, PER_100_G, language)
        nutrientsTitle = if (nutrients.isEmpty()) {
            ""
        } else if (ru) {
            "На 100 г готового блюда"
        } else {
            "Per 100 g of the cooked dish"
        }
    }
    val totalLine = if (values.nutrients != null && dishWeight != null) {
        val head = if (ru) "Всё блюдо: " else "Whole dish: "
        val per100 = if (values.totalWeight != null) {
            val tail = if (ru) ". На 100 г: " else ". Per 100 g: "
            tail + kcalText(kcalRounded(values.nutrients.kcal), language)
        } else {
            ""
        }
        head + kcalText(totalEaten.kcalRounded(), language) + per100
    } else {
        ""
    }
    return OwnDishView(
        parentTitle = ownParentTitle(editor, language),
        namePlaceholder = if (ru) "Название блюда" else "Dish name",
        name = editor.name,
        productsTitle = if (ru) "Продукты" else "Products",
        parts = parts,
        addProductText = if (ru) "Продукт" else "Product",
        cookedTitle = if (ru) "Сколько получилось" else "How much came out",
        yieldHint = if (ru) {
            "Заполните что-то одно, оба поля или ничего"
        } else {
            "Fill in one of them, both or nothing"
        },
        weight = weight,
        servings = servings,
        nutrientsTitle = nutrientsTitle,
        nutrients = nutrients,
        totalLine = totalLine,
        limitText = if (values.limitError) {
            if (ru) "Состав не помещается в 100 г продукта" else "The dish gives values above the limits per 100 g"
        } else {
            null
        },
        deleteText = if (editor.editId != null) (if (ru) "Удалить блюдо" else "Delete dish") else null,
        saveText = if (ru) "Сохранить блюдо" else "Save dish",
        canSave = values.canSave,
    )
}

private fun dishNutrientsCells(
    nutrients: Nutrients?,
    amount: Int,
    language: String,
): List<NutrientCell> {
    if (nutrients == null) return emptyList()
    val eatenFood = eaten(nutrients, amount)
    val ru = isRussian(language)
    val cells = mutableListOf(
        NutrientCell(value = numberText(eatenFood.kcalRounded(), language), label = kcalUnit(language)),
    )
    if (nutrients.complete) {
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
    return cells
}

/** The nutrients of one of [count] parts, from the exact sum of the raw parts. */
private fun dishShareCells(
    parts: List<OwnSnapshotPart>,
    count: Int,
    language: String,
): List<NutrientCell> {
    if (parts.isEmpty() || count <= 0) return emptyList()
    val total = Eaten.sum(parts.map { eaten(it.nutrients, it.amount) })
    val ru = isRussian(language)
    val divisor = count.toLong()
    val kcal = ((total.kcal + 5000L * divisor) / (10_000L * divisor)).toInt()
    val cells = mutableListOf(
        NutrientCell(value = numberText(kcal, language), label = kcalUnit(language)),
    )
    if (parts.all { it.nutrients.complete }) {
        fun tenths(value: Long): Int =
            ((value + 500L * divisor) / (1000L * divisor)).toInt()
        cells += NutrientCell(
            value = formatTenths(tenths(total.protein), language),
            label = if (ru) "белки" else "protein",
        )
        cells += NutrientCell(
            value = formatTenths(tenths(total.fat), language),
            label = if (ru) "жиры" else "fat",
        )
        cells += NutrientCell(
            value = formatTenths(tenths(total.carbs), language),
            label = if (ru) "углеводы" else "carbs",
        )
    }
    return cells
}

/** The parent screen title of the editor: the dish, the meal or the list of own food. */
fun ownParentTitle(
    editor: OwnEditor,
    language: String,
    waitingDish: OwnEditor? = null,
): String {
    if (waitingDish != null && editor.kind == OwnKind.PRODUCT) {
        return waitingDish.name.trim().ifEmpty { if (isRussian(language)) "Блюдо" else "Dish" }
    }
    return editor.target?.meal
        ?: if (isRussian(language)) "Свои продукты и блюда" else "Own products and dishes"
}

/** The rows of the product search sheet of a dish. */
fun ownSearchRows(results: List<FoodEntry>, language: String): List<OwnSearchRow> = results.map { entry ->
    val amount = startAmount(entry.units)
    OwnSearchRow(
        ref = entry.ref,
        title = foodDisplayName(entry.name, entry.state, language),
        subtitle = foodItemSubtitle(
            nutrients = entry.nutrients,
            amount = amount,
            language = language,
        ),
        mark = ownFoodMark(entry.own, entry.dish != null, language),
        brand = foodEntryBrand(entry),
    )
}

/** The product search sheet view for the current query and its results. */
fun ownSearchView(
    editor: OwnEditor,
    results: List<FoodEntry>,
    language: String,
    resultsReady: Boolean,
): OwnSearchView {
    val ru = isRussian(language)
    val rows = ownSearchRows(results, language)
    return OwnSearchView(
        title = if (ru) "Продукт" else "Product",
        placeholder = if (ru) "Название продукта" else "Product name",
        searchDescription = if (ru) "Поиск продукта" else "Product search",
        rows = rows,
        empty = editor.searchQuery.isNotBlank() && resultsReady && rows.isEmpty(),
        addText = addOwnProductText(editor.searchQuery, language),
    )
}

/** The subtitle of a product in "Own products and dishes". */
fun productRowSubtitle(nutrients: Nutrients, language: String): String =
    foodRowSubtitle(nutrients, language)

/** The subtitle of a dish without servings in "Own products and dishes". */
fun dishRowSubtitle(nutrients: Nutrients, language: String): String =
    foodRowSubtitle(nutrients, language)

/**
 * The subtitle of a dish in "Own products and dishes": one part with its grams when the
 * dish has servings, otherwise the values per 100 g.
 */
fun dishRowSubtitle(dish: Dish, language: String): String {
    val nutrients = runCatching { dish.nutrients }.getOrNull() ?: return ""
    val start = dishStartLog(dish)
    val part = start.units.firstOrNull { it.kind == FoodUnitKind.PART }
        ?.takeIf { start.unit == FoodUnitKind.PART }
    if (part != null) {
        val amountText = foodAmountText(
            amount = start.amount,
            unitKind = start.unit,
            units = start.units,
            language = language,
            unitAmount = start.unitAmount,
            unitWeighted = start.unitWeighted,
        )
        val eatenPart = eaten(nutrients, part.amount)
        val head = "$amountText: ${kcalText(eatenPart.kcalRounded(), language)}"
        return if (nutrients.complete) "$head, ${macrosText(eatenPart, language)}" else head
    }
    return foodRowSubtitle(nutrients, language)
}

private fun foodRowSubtitle(nutrients: Nutrients, language: String): String {
    val ru = isRussian(language)
    val per100 = if (ru) "на 100 г" else "per 100 g"
    val kcal = kcalText(kcalRounded(nutrients.kcal), language)
    val head = "$per100: $kcal"
    val protein = nutrients.protein
    val fat = nutrients.fat
    val carbs = nutrients.carbs
    if (protein == null || fat == null || carbs == null) return head
    val names = shortMacroNames(language)
    val macros = "${names.first}\u00A0${numberText(macroGrams(protein), language)} " +
        "${names.second}\u00A0${numberText(macroGrams(fat), language)} " +
        "${names.third}\u00A0${numberText(macroGrams(carbs), language)}"
    return "$head, $macros"
}

/** The rows of "Own products and dishes": dishes and products sorted by name. */
fun mineRows(products: List<OwnProduct>, dishes: List<Dish>, language: String): List<MineRow> {
    val rows = mutableListOf<MineRow>()
    for (product in products) {
        if (product.archived) continue
        val brand = product.brand?.trim()?.takeIf { it.isNotEmpty() }
        rows += MineRow(
            id = product.id,
            kind = OwnKind.PRODUCT,
            title = foodDisplayName(product.name, brand, language),
            subtitle = productRowSubtitle(product.nutrients, language),
            brand = brand,
        )
    }
    for (dish in dishes) {
        if (dish.archived) continue
        val nutrients = runCatching { dish.nutrients }.getOrNull() ?: continue
        rows += MineRow(
            id = dish.id,
            kind = OwnKind.DISH,
            title = dish.name,
            subtitle = dishRowSubtitle(dish, language),
        )
    }
    return rows.sortedWith(compareBy({ it.title.lowercase() }, { it.id }))
}

private fun mineSection(
    kind: OwnKind,
    rows: List<MineRow>,
    expanded: Boolean,
    language: String,
): MineSection {
    val ru = isRussian(language)
    return MineSection(
        kind = kind,
        title = when (kind) {
            OwnKind.PRODUCT -> if (ru) "Продукты" else "Products"
            OwnKind.DISH -> if (ru) "Блюда" else "Dishes"
        },
        count = rows.size,
        expanded = expanded,
        rows = rows,
        addLabel = when (kind) {
            OwnKind.PRODUCT -> if (ru) "Добавить продукт" else "Add product"
            OwnKind.DISH -> if (ru) "Добавить блюдо" else "Add dish"
        },
        emptyText = if (ru) "Пока ничего" else "Nothing yet",
    )
}

/**
 * The list "Own products and dishes" as its screen shows it. Without a query both blocks
 * are shown, products first, with the open state of the blocks; a query searches own
 * products and dishes and shows only the blocks with matches.
 */
fun mineView(
    products: List<OwnProduct>,
    dishes: List<Dish>,
    language: String,
    query: String = "",
    productsOpen: Boolean = false,
    dishesOpen: Boolean = false,
): MineView {
    val ru = isRussian(language)
    val searching = query.isNotBlank()
    val allRows = mineRows(products, dishes, language)
    val productRows = allRows.filter { it.kind == OwnKind.PRODUCT }
    val dishRows = allRows.filter { it.kind == OwnKind.DISH }
    val sections: List<MineSection>
    if (searching) {
        val ownEntries = foodEntries(language, products, dishes).filter { it.own }
        val byId = allRows.associateBy { it.id }
        val matched = searchFood(ownEntries, query).mapNotNull { entry -> byId[entry.ref] }
        val matchedProducts = matched.filter { it.kind == OwnKind.PRODUCT }
        val matchedDishes = matched.filter { it.kind == OwnKind.DISH }
        sections = buildList {
            if (matchedProducts.isNotEmpty()) {
                add(mineSection(OwnKind.PRODUCT, matchedProducts, expanded = true, language = language))
            }
            if (matchedDishes.isNotEmpty()) {
                add(mineSection(OwnKind.DISH, matchedDishes, expanded = true, language = language))
            }
        }
    } else {
        sections = listOf(
            mineSection(OwnKind.PRODUCT, productRows, expanded = productsOpen, language = language),
            mineSection(OwnKind.DISH, dishRows, expanded = dishesOpen, language = language),
        )
    }
    return MineView(
        parentTitle = if (ru) "Настройка питания" else "Nutrition settings",
        title = if (ru) "Свои продукты и блюда" else "Own products and dishes",
        emptyText = if (ru) {
            "Здесь будут ваши продукты и блюда. Продукт задаётся калориями или БЖУ на 100 г. " +
                "Блюдо собирается из продуктов и записывается в граммах."
        } else {
            "Your products and dishes will be here. A product is set by calories or macros per 100 g. " +
                "A dish is made of products and logged in grams."
        },
        query = query,
        searchPlaceholder = if (ru) "Найти среди своих" else "Search your own",
        searching = searching,
        sections = sections,
        nothingText = if (ru) "Среди своих ничего нет" else "Nothing among your own",
        addProductText = if (searching) {
            addOwnProductText(query, language)
        } else {
            if (ru) "Свой продукт" else "Own product"
        },
        addDishText = if (searching) {
            addOwnDishText(query, language)
        } else {
            if (ru) "Своё блюдо" else "Own dish"
        },
    )
}

/** The value under "Own products and dishes" in the nutrition settings. */
fun ownFoodSummary(products: List<OwnProduct>, dishes: List<Dish>, language: String): String {
    val count = products.count { !it.archived } + dishes.count { !it.archived }
    return if (isRussian(language)) "Всего: $count" else "Total: $count"
}

/** The number of entries with the Russian plural of "запись". */
fun recordsText(count: Int, language: String): String {
    if (isRussian(language)) {
        return "$count ${russianPlural(count, "запись", "записи", "записей")}"
    }
    return if (count == 1) "1 entry" else "$count entries"
}

/** The recalculate sheet: only the periods with entries are offered. */
fun recalcView(sheet: RecalcSheet, name: String, language: String): RecalcView {
    val ru = isRussian(language)
    val counts: EntryCounts = sheet.counts
    val options = mutableListOf(
        RecalcOption(
            choice = Recalculate.NOT,
            title = if (ru) "Не менять" else "Don't change",
            subtitle = if (ru) "Исправление только для новых записей" else "Correction for new entries only",
            selected = sheet.choice == Recalculate.NOT,
        ),
    )
    if (counts.sevenDays > 0) {
        options += RecalcOption(
            choice = Recalculate.DAYS7,
            title = if (ru) "За 7 дней" else "Last 7 days",
            subtitle = recordsText(counts.sevenDays, language),
            selected = sheet.choice == Recalculate.DAYS7,
        )
    }
    if (counts.thirtyDays > 0) {
        options += RecalcOption(
            choice = Recalculate.DAYS30,
            title = if (ru) "За 30 дней" else "Last 30 days",
            subtitle = recordsText(counts.thirtyDays, language),
            selected = sheet.choice == Recalculate.DAYS30,
        )
    }
    if (counts.allTime > 0) {
        options += RecalcOption(
            choice = Recalculate.ALL,
            title = if (ru) "За всё время" else "All time",
            subtitle = recordsText(counts.allTime, language),
            selected = sheet.choice == Recalculate.ALL,
        )
    }
    return RecalcView(
        title = if (ru) "Пересчитать прошлые записи?" else "Recalculate past entries?",
        body = if (ru) {
            "Вы изменили состав: $name. Итоги дней изменятся вместе с записями."
        } else {
            "You changed the values: $name. Day totals will change with the entries."
        },
        options = options,
        confirmText = if (sheet.choice == Recalculate.NOT) {
            if (ru) "Сохранить" else "Save"
        } else {
            if (ru) "Пересчитать" else "Recalculate"
        },
    )
}

/** The subtitle of the "Save changes?" sheet: the kind and the name. */
fun ownUnsavedSubtitle(editor: OwnEditor, language: String): String {
    val ru = isRussian(language)
    val kind = when (editor.kind) {
        OwnKind.PRODUCT -> if (ru) "Продукт" else "Product"
        OwnKind.DISH -> if (ru) "Блюдо" else "Dish"
    }
    val shown = ownDisplayName(editor, language)
    return "$kind: $shown"
}

/** A short line about what is missing when the editor cannot be saved, or null when it can. */
fun ownSaveBlocker(editor: OwnEditor, language: String): String? {
    val ru = isRussian(language)
    return when (editor.kind) {
        OwnKind.PRODUCT -> {
            val values = ownProductValues(editor)
            when {
                values.name.isEmpty() ->
                    if (ru) "Укажите название" else "Enter a name"
                editor.plain && values.nutrients == null ->
                    if (ru) "Укажите калории" else "Enter calories"
                values.limitError ->
                    if (ru) {
                        "Белки, жиры и углеводы вместе не больше 100 г"
                    } else {
                        "Protein, fat and carbs together must not exceed 100 g"
                    }
                values.nutrients == null ->
                    if (ru) "Заполните белки, жиры и углеводы" else "Enter protein, fat and carbs"
                else -> null
            }
        }
        OwnKind.DISH -> {
            val values = ownDishValues(editor)
            when {
                values.name.isEmpty() ->
                    if (ru) "Укажите название" else "Enter a name"
                editor.parts.isEmpty() ->
                    if (ru) "Добавьте продукты" else "Add products"
                editor.parts.any { it.amountText.isBlank() } -> {
                    val title = editor.parts.first { it.amountText.isBlank() }.title
                    if (ru) "Укажите вес: $title" else "Enter the weight: $title"
                }
                values.parts.isEmpty() ->
                    if (ru) "Проверьте вес продуктов" else "Check the product amounts"
                editor.weightText.isNotBlank() && parseGramText(editor.weightText) == null ->
                    if (ru) "Проверьте вес готового блюда" else "Check the cooked weight"
                editor.servingsText.isNotBlank() && parseServingsText(editor.servingsText) == null ->
                    if (ru) "Частей: от 1 до 99" else "Parts: from 1 to 99"
                values.limitError ->
                    if (ru) {
                        "Состав не помещается в 100 г продукта"
                    } else {
                        "The dish gives values above the limits per 100 g"
                    }
                values.nutrients == null ->
                    if (ru) "Проверьте вес готового блюда" else "Check the cooked weight"
                else -> null
            }
        }
    }
}

/** The question of the delete confirmation sheet. */
fun ownDeleteQuestion(kind: OwnKind, language: String): String {
    val ru = isRussian(language)
    return when (kind) {
        OwnKind.PRODUCT -> if (ru) "Удалить продукт?" else "Delete product?"
        OwnKind.DISH -> if (ru) "Удалить блюдо?" else "Delete dish?"
    }
}

/** The note of the delete confirmation sheet: old entries stay. */
fun ownDeleteNote(language: String): String =
    if (isRussian(language)) "Прошлые записи останутся в дневнике." else "Past entries stay in the diary."

/** The message after an own product or dish is saved and added to [meal]. */
fun addedToMealText(
    meal: String,
    displayName: String,
    amount: Int,
    language: String,
    unitKind: FoodUnitKind? = null,
    units: List<FoodUnit> = emptyList(),
    unitAmount: Int? = null,
    unitWeighted: Boolean = true,
): String {
    val amountText = foodAmountText(amount, unitKind, units, language, unitAmount, unitWeighted)
    return if (isRussian(language)) {
        "Добавлено в $meal: $displayName, $amountText"
    } else {
        "Added to $meal: $displayName, $amountText"
    }
}
