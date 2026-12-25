package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class FoodOwnMappingTest {
    private val today = LocalDate(2026, 12, 24)

    private fun product(
        id: String = "own:1",
        name: String = "Творог домашний",
        nutrients: Nutrients = Nutrients(1490, 140, 90, 30),
        portion: Int = 2000,
    ) = OwnProduct(id = id, name = name, nutrients = nutrients, portion = portion)

    @Test
    fun cleanInputKeepsOneDecimalAndLimitsWholeDigits() {
        assertEquals("14,5", cleanOwnInput("14,55"))
        assertEquals("12.3", cleanOwnInput("12.34"))
        assertEquals("14,5", cleanOwnInput("a1b4,c5"))
        assertEquals("99999,9", cleanOwnInput("99999,99"))
        assertEquals("", cleanOwnInput("abc"))
        assertEquals(",5", cleanOwnInput(",5"))
    }

    @Test
    fun parseAndStepGramsCaloriesAndMacros() {
        assertEquals(2000, parseGramText("200"))
        assertEquals(145, parseGramText("14,5"))
        assertEquals(145, parseGramText("14.5"))
        assertNull(parseGramText(""))
        assertNull(parseGramText("0"))
        assertNull(parseGramText("14,55"))
        assertNull(parseGramText("10000"))
        assertEquals(99999, parseGramText("9999,9"))

        assertEquals(510, parseKcalText("51"))
        assertNull(parseKcalText("901"))
        assertNull(parseKcalText(""))

        assertEquals("201", stepGramText("200", 1, "ru"))
        assertEquals("199", stepGramText("200", -1, "ru"))
        assertEquals("0", stepGramText("", -1, "ru"))
        assertEquals("15,5", stepGramText("14,5", 1, "ru"))
        assertEquals("52", stepKcalText("51", 1, "ru"))
        assertEquals("0", stepKcalText("0", -1, "ru"))
        assertEquals("1", stepMacro100Text("", 1, "ru"))
        assertEquals("100", stepMacro100Text("99", 1, "ru"))
        assertEquals("100", stepMacro100Text("100", 1, "ru"))
        assertEquals("0", stepMacro100Text("0", -1, "ru"))
    }

    @Test
    fun productValuesCheckNameLimitsAndCalories() {
        val plain = newOwnProductEditor(null, plain = true, name = "Кефир")
            .copy(kcalText = "51", portionText = "200")
        val plainValues = ownProductValues(plain)
        assertEquals("Кефир", plainValues.name)
        assertEquals(Nutrients(510), plainValues.nutrients)
        assertEquals(2000, plainValues.portion)
        assertFalse(plainValues.limitError)
        assertTrue(plainValues.canSave)

        assertFalse(ownProductValues(plain.copy(kcalText = "")).canSave)
        assertFalse(ownProductValues(plain.copy(kcalText = "0")).canSave)
        assertFalse(ownProductValues(plain.copy(name = "  ")).canSave)
        assertFalse(ownProductValues(plain.copy(portionText = "0")).canSave)

        val full = newOwnProductEditor(null, plain = false, name = "Творог")
            .copy(proteinText = "14", fatText = "9", carbsText = "3", portionText = "200")
        val fullValues = ownProductValues(full)
        assertEquals(1490, fullValues.nutrients?.kcal)
        assertEquals(140, fullValues.nutrients?.protein)
        assertEquals(90, fullValues.nutrients?.fat)
        assertEquals(30, fullValues.nutrients?.carbs)
        assertTrue(fullValues.canSave)

        // 60 + 20 + 20 = exactly 100 g is allowed.
        val exact = full.copy(proteinText = "60", fatText = "20", carbsText = "20")
        assertFalse(ownProductValues(exact).limitError)
        assertEquals(5000, ownProductValues(exact).nutrients?.kcal)
        assertTrue(ownProductValues(exact).canSave)

        // 80 + 20 + 10 = 110 g is over the limit and hides the nutrients.
        val over = full.copy(proteinText = "80", fatText = "20", carbsText = "10")
        val overValues = ownProductValues(over)
        assertTrue(overValues.limitError)
        assertNull(overValues.nutrients)
        assertFalse(overValues.canSave)

        // Empty macros are zero, but all three empty cannot be saved.
        assertFalse(ownProductValues(full.copy(proteinText = "", fatText = "", carbsText = "")).canSave)
        assertTrue(ownProductValues(full.copy(proteinText = "10", fatText = "", carbsText = "")).canSave)
    }

    @Test
    fun dishValuesUseSumAsDefaultWeightAndOverrideIt() {
        val editor = newOwnDishEditor(null, "Плов").copy(
            parts = listOf(
                OwnPart("chicken-breast-raw", "Куриная грудка, сырая", Nutrients(1200, 225, 26, 0), "500"),
                OwnPart("rice-dry", "Рис, сухой", Nutrients(3650, 71, 7, 800), "300"),
            ),
            portionText = "300",
        )
        val values = ownDishValues(editor)
        assertTrue(values.canSave)
        assertNull(values.totalWeight)
        assertEquals(8000, values.weightValue)
        assertEquals(3000, values.portion)
        assertTrue(values.weightFits)
        val nutrients = assertNotNull(values.nutrients)
        assertEquals(2119, nutrients.kcal)
        assertEquals(167, nutrients.protein)
        assertEquals(19, nutrients.fat)
        assertEquals(300, nutrients.carbs)

        val overridden = ownDishValues(editor.copy(weightText = "1500"))
        assertEquals(15000, overridden.weightValue)
        assertEquals(15000, overridden.totalWeight)
        assertEquals(1130, overridden.nutrients?.kcal)

        val tooSmall = ownDishValues(editor.copy(weightText = "1"))
        assertFalse(tooSmall.weightFits)
        assertTrue(tooSmall.limitError)
        assertFalse(tooSmall.canSave)

        val noParts = ownDishValues(editor.copy(parts = emptyList()))
        assertNull(noParts.nutrients)
        assertNull(noParts.weightValue)
        assertFalse(noParts.limitError)
        assertFalse(noParts.canSave)

        val badPart = ownDishValues(editor.copy(parts = editor.parts + OwnPart("x", "X", Nutrients(100), "")))
        assertFalse(badPart.canSave)
        assertEquals(emptyList(), badPart.parts)
    }

    @Test
    fun productViewShowsChangedNumbersAndCalculatedCalories() {
        val editor = ownProductEditor(product(), "ru")
        val view = ownProductView(editor, "ru")
        assertEquals("Свои продукты и блюда", view.parentTitle)
        assertEquals("Название продукта", view.namePlaceholder)
        assertEquals("На 100 г", view.sectionTitle)
        assertFalse(view.plain)
        assertNull(view.kcalRow)
        assertEquals("Калории", view.kcalLabel)
        assertEquals("149\u00A0ккал", view.kcalValueText)
        assertEquals(listOf("Белки", "Жиры", "Углеводы"), view.macros.map { it.label })
        assertEquals(listOf(null, null, null), view.macros.map { it.labelHint })
        assertEquals("Белки: меньше", view.macros[0].lessLabel)
        assertEquals("Белки: больше", view.macros[0].moreLabel)
        assertEquals("Белки, число", view.macros[0].inputLabel)
        assertNull(view.setMacrosText)
        assertNull(view.limitText)
        assertEquals("Обычная порция", view.portionTitle)
        assertEquals("Вес порции", view.portion.label)
        assertEquals("200", view.portion.value)
        assertNull(view.portion.labelHint)
        assertEquals("Удалить продукт", view.deleteText)
        assertEquals("Сохранить", view.saveText)
        assertTrue(view.canSave)

        val edited = ownProductView(editor.copy(proteinText = "17", portionText = "250"), "ru")
        assertEquals("было 14 г", edited.macros[0].labelHint)
        assertNull(edited.macros[1].labelHint)
        assertEquals("161\u00A0ккал", edited.kcalValueText)
        assertEquals("было 200 г", edited.portion.labelHint)

        val created = ownProductView(newOwnProductEditor(null, plain = false, name = ""), "ru")
        assertNull(created.deleteText)
        assertFalse(created.canSave)
        assertEquals("0\u00A0ккал", created.kcalValueText)
    }

    @Test
    fun plainProductViewShowsCaloriesOnlyAndTheSetMacrosLink() {
        val editor = ownProductEditor(product(name = "Кефир", nutrients = Nutrients(510), portion = 2000), "ru")
        assertTrue(editor.plain)
        assertEquals("51", editor.kcalText)
        val view = ownProductView(editor, "ru")
        assertTrue(view.plain)
        val row = assertNotNull(view.kcalRow)
        assertEquals("Калории", row.label)
        assertEquals("51", row.value)
        assertEquals("ккал", row.suffix)
        assertEquals("Калории, число", row.inputLabel)
        assertTrue(view.macros.isEmpty())
        assertEquals("Указать БЖУ", view.setMacrosText)
        assertNull(row.labelHint)

        val edited = ownProductView(editor.copy(kcalText = "60"), "ru")
        assertEquals("было 51 ккал", edited.kcalRow?.labelHint)

        val english = ownProductView(editor.copy(kcalText = "60"), "en")
        assertEquals("Calories", english.kcalRow?.label)
        assertEquals("was 51 kcal", english.kcalRow?.labelHint)
        assertEquals("Set P/F/C", english.setMacrosText)
        assertEquals("Калории", view.kcalLabel)
    }

    @Test
    fun dishViewShowsPartsWeightPortionsAndNutrients() {
        val editor = newOwnDishEditor(FoodAddTarget(today, "Завтрак"), "Плов").copy(
            parts = listOf(
                OwnPart("chicken-breast-raw", "Куриная грудка, сырая", Nutrients(1200, 225, 26, 0), "500"),
                OwnPart("rice-dry", "Рис, сухой", Nutrients(3650, 71, 7, 800), "300"),
            ),
            portionText = "300",
        )
        val view = ownDishView(editor, "ru")
        assertEquals("Завтрак", view.parentTitle)
        assertEquals("Название блюда", view.namePlaceholder)
        assertEquals("Продукты", view.productsTitle)
        assertEquals(2, view.parts.size)
        assertEquals("Куриная грудка, сырая", view.parts[0].title)
        assertEquals("600\u00A0ккал", view.parts[0].kcalText)
        assertEquals("500", view.parts[0].value)
        assertEquals("Куриная грудка, сырая: меньше", view.parts[0].lessLabel)
        assertEquals("Куриная грудка, сырая, число", view.parts[0].inputLabel)
        assertEquals("Убрать: Куриная грудка, сырая", view.parts[0].removeLabel)
        assertEquals("Продукт", view.addProductText)
        assertEquals("Готовое блюдо", view.cookedTitle)
        assertEquals("Вес готового", view.weight.label)
        assertEquals("", view.weight.value)
        assertEquals("800", view.weight.placeholder)
        assertEquals("г", view.weight.suffix)
        assertEquals("Моя порция", view.portion.label)
        assertEquals("300", view.portion.value)
        assertEquals("Порций в блюде: 2,7", view.portion.labelHint)
        assertEquals(listOf("ккал", "белки", "жиры", "углеводы"), view.nutrients.map { it.label })
        assertEquals(listOf("636", "50,1", "5,7", "90"), view.nutrients.map { it.value })
        assertTrue(view.note.startsWith("Калории и БЖУ на одну порцию."))
        assertNull(view.limitText)
        assertNull(view.deleteText)
        assertEquals("Сохранить блюдо", view.saveText)
        assertTrue(view.canSave)

        val withWeight = ownDishView(editor.copy(weightText = "1500"), "ru")
        assertEquals("1500", withWeight.weight.value)
        assertEquals("Порций в блюде: 5", withWeight.portion.labelHint)

        val empty = ownDishView(newOwnDishEditor(null, ""), "ru")
        assertEquals("", empty.weight.value)
        assertEquals("0", empty.weight.placeholder)
        assertNull(empty.portion.labelHint)
        assertTrue(empty.nutrients.isEmpty())
        assertFalse(empty.canSave)

        val badWeight = ownDishView(editor.copy(weightText = "1"), "ru")
        assertEquals("Состав не помещается в 100 г продукта", badWeight.limitText)
        assertFalse(badWeight.canSave)
    }

    @Test
    fun editorsMapFromAndToData() {
        val savedProduct = product()
        val productEditor = ownProductEditor(savedProduct, "ru")
        assertFalse(ownDirty(productEditor))
        assertFalse(ownNutrientsChanged(productEditor, ownProductValues(productEditor).nutrients))
        assertEquals(savedProduct, ownProductFrom(productEditor, ownProductValues(productEditor)))

        val plainProduct = product(id = "own:2", name = "Кефир", nutrients = Nutrients(510), portion = 2000)
        val plainEditor = ownProductEditor(plainProduct, "ru")
        assertEquals(plainProduct, ownProductFrom(plainEditor, ownProductValues(plainEditor)))
        assertFalse(ownDirty(plainEditor))

        val savedDish = Dish(
            id = "dish:1",
            name = "Яйца",
            totalWeight = null,
            portion = 3000,
            parts = listOf(
                DishPart(
                    foodRef = "egg-boiled",
                    name = "Яйцо варёное",
                    amount = 500,
                    nutrients = Nutrients(1550, 126, 106, 11),
                ),
            ),
        )
        val dishEditor = ownDishEditor(savedDish, "ru")
        assertEquals("50", dishEditor.parts[0].amountText)
        assertEquals("300", dishEditor.portionText)
        assertEquals("", dishEditor.weightText)
        assertFalse(ownDirty(dishEditor))
        assertEquals(savedDish, ownDishFrom(dishEditor, ownDishValues(dishEditor)))

        val weightedDish = savedDish.copy(totalWeight = 1000)
        val weightedEditor = ownDishEditor(weightedDish, "ru")
        assertEquals("100", weightedEditor.weightText)
        assertFalse(ownDirty(weightedEditor))
        assertEquals(weightedDish, ownDishFrom(weightedEditor, ownDishValues(weightedEditor)))
    }

    @Test
    fun dirtyChecksEveryEditableField() {
        val untouchedProduct = newOwnProductEditor(null, plain = true, name = "")
        assertFalse(ownDirty(untouchedProduct))
        assertTrue(ownDirty(untouchedProduct.copy(name = "Кекс")))
        assertTrue(ownDirty(untouchedProduct.copy(kcalText = "10")))
        assertTrue(ownDirty(untouchedProduct.copy(portionText = "150")))

        val untouchedDish = newOwnDishEditor(null, "")
        assertFalse(ownDirty(untouchedDish))
        assertTrue(ownDirty(untouchedDish.copy(name = "Плов")))
        assertTrue(ownDirty(untouchedDish.copy(weightText = "500")))
        assertTrue(ownDirty(untouchedDish.copy(portionText = "150")))

        val productEditor = ownProductEditor(product(), "ru")
        assertFalse(ownDirty(productEditor))
        assertFalse(ownDirty(productEditor.copy(name = " Творог домашний ")))
        assertTrue(ownDirty(productEditor.copy(name = "Творог")))
        assertTrue(ownDirty(productEditor.copy(proteinText = "15")))
        assertTrue(ownDirty(productEditor.copy(portionText = "250")))
        assertFalse(ownDirty(productEditor.copy(portionText = "200,0")))
        assertFalse(ownDirty(productEditor.copy(fatText = "9,0")))

        val plainEditor = ownProductEditor(product(nutrients = Nutrients(510)), "ru")
        assertTrue(ownDirty(plainEditor.copy(kcalText = "60")))

        val dish = Dish(
            id = "dish:1",
            name = "Яйца",
            totalWeight = 1000,
            portion = 3000,
            parts = listOf(
                DishPart("egg-boiled", "Яйцо варёное", 500, Nutrients(1550, 126, 106, 11)),
            ),
        )
        val dishEditor = ownDishEditor(dish, "ru")
        assertFalse(ownDirty(dishEditor))
        assertTrue(ownDirty(dishEditor.copy(weightText = "")))
        assertTrue(ownDirty(dishEditor.copy(weightText = "200")))
        assertTrue(ownDirty(dishEditor.copy(parts = emptyList())))
        assertTrue(ownDirty(dishEditor.copy(parts = dishEditor.parts + dishEditor.parts[0])))
        assertTrue(
            ownDirty(
                dishEditor.copy(
                    parts = listOf(dishEditor.parts[0].copy(amountText = "60")),
                ),
            ),
        )
        assertFalse(
            ownDirty(
                dishEditor.copy(
                    parts = listOf(dishEditor.parts[0].copy(amountText = "50,0")),
                ),
            ),
        )

        val noWeightDish = ownDishEditor(dish.copy(totalWeight = null), "ru")
        assertFalse(ownDirty(noWeightDish))
        assertTrue(ownDirty(noWeightDish.copy(weightText = "100")))
    }

    @Test
    fun nutrientChangeDetectsOnlyNutrientEdits() {
        val editor = ownProductEditor(product(), "ru")
        assertFalse(ownNutrientsChanged(editor, ownProductValues(editor.copy(name = "Другое")).nutrients))
        assertFalse(ownNutrientsChanged(editor, ownProductValues(editor.copy(portionText = "250")).nutrients))
        assertTrue(ownNutrientsChanged(editor, ownProductValues(editor.copy(proteinText = "17")).nutrients))
        assertFalse(ownNutrientsChanged(newOwnProductEditor(null, true, "Новое"), Nutrients(100)))
    }

    @Test
    fun mineRowsListSortedFoodsWithSubtitles() {
        val products = listOf(
            product(),
            OwnProduct(id = "own:2", name = "Кефир", nutrients = Nutrients(510), portion = 2000),
        )
        val dish = Dish(
            id = "dish:1",
            name = "Плов с курицей",
            totalWeight = null,
            portion = 3000,
            parts = listOf(
                DishPart("chicken-breast-raw", "Куриная грудка, сырая", 5000, Nutrients(1650, 310, 36, 0)),
                DishPart("rice-dry", "Рис, сухой", 3000, Nutrients(3600, 70, 10, 780)),
            ),
        )
        val rows = mineRows(products, listOf(dish), "ru")
        assertEquals(listOf("Кефир", "Плов с курицей", "Творог домашний"), rows.map { it.title })
        assertEquals(OwnKind.PRODUCT, rows[0].kind)
        assertEquals("продукт, на 100 г 51\u00A0ккал", rows[0].subtitle)
        assertEquals(OwnKind.DISH, rows[1].kind)
        assertEquals("блюдо, на 100 г 238\u00A0ккал, Б 22 Ж 3 У 29", rows[1].subtitle)
        assertEquals("продукт, на 100 г 149\u00A0ккал, Б 14 Ж 9 У 3", rows[2].subtitle)
        assertEquals("dish:1", rows[1].id)

        val english = mineRows(products, listOf(dish), "en")
        assertEquals("product, per 100 g 149\u00A0kcal, P 14 F 9 C 3", english.last().subtitle)
        assertEquals("dish, per 100 g 238\u00A0kcal, P 22 F 3 C 29", english[1].subtitle)

        val view = mineView(products, listOf(dish), "ru")
        assertEquals("Настройка питания", view.parentTitle)
        assertEquals("Свои продукты и блюда", view.title)
        assertEquals("Свой продукт", view.addProductText)
        assertEquals("Своё блюдо", view.addDishText)
        assertTrue(view.emptyText.startsWith("Здесь будут ваши продукты и блюда."))
        assertEquals("Всего: 3", ownFoodSummary(products, listOf(dish), "ru"))
        assertEquals("Total: 3", ownFoodSummary(products, listOf(dish), "en"))
    }

    @Test
    fun recalcViewOffersOnlyPeriodsWithEntries() {
        val counts = EntryCounts(sevenDays = 3, thirtyDays = 11, allTime = 26)
        val view = recalcView(RecalcSheet(counts, Recalculate.DAYS7), "Творог домашний", "ru")
        assertEquals("Пересчитать прошлые записи?", view.title)
        assertEquals(
            "Вы изменили состав: Творог домашний. Итоги дней изменятся вместе с записями.",
            view.body,
        )
        assertEquals(
            listOf(Recalculate.NOT, Recalculate.DAYS7, Recalculate.DAYS30, Recalculate.ALL),
            view.options.map { it.choice },
        )
        assertEquals(listOf("Не менять", "За 7 дней", "За 30 дней", "За всё время"), view.options.map { it.title })
        assertEquals(
            listOf("Исправление только для новых записей", "3 записи", "11 записей", "26 записей"),
            view.options.map { it.subtitle },
        )
        assertEquals(listOf(false, true, false, false), view.options.map { it.selected })
        assertEquals("Пересчитать", view.confirmText)

        val sparse = recalcView(RecalcSheet(EntryCounts(sevenDays = 0, thirtyDays = 0, allTime = 1), Recalculate.ALL), "Плов", "ru")
        assertEquals(listOf(Recalculate.NOT, Recalculate.ALL), sparse.options.map { it.choice })
        assertEquals(listOf("Исправление только для новых записей", "1 запись"), sparse.options.map { it.subtitle })

        val not = recalcView(RecalcSheet(counts, Recalculate.NOT), "Творог домашний", "ru")
        assertEquals("Сохранить", not.confirmText)
        assertTrue(not.options[0].selected)

        val english = recalcView(RecalcSheet(counts, Recalculate.DAYS30), "Curd", "en")
        assertEquals("Recalculate past entries?", english.title)
        assertEquals(
            listOf("Don't change", "Last 7 days", "Last 30 days", "All time"),
            english.options.map { it.title },
        )
        assertEquals(listOf("3 entries", "11 entries", "26 entries"), english.options.drop(1).map { it.subtitle })
        assertEquals("Recalculate", english.confirmText)
    }

    @Test
    fun recordsTextUsesRussianPlurals() {
        assertEquals("1 запись", recordsText(1, "ru"))
        assertEquals("2 записи", recordsText(2, "ru"))
        assertEquals("3 записи", recordsText(3, "ru"))
        assertEquals("5 записей", recordsText(5, "ru"))
        assertEquals("11 записей", recordsText(11, "ru"))
        assertEquals("21 запись", recordsText(21, "ru"))
        assertEquals("22 записи", recordsText(22, "ru"))
        assertEquals("1 entry", recordsText(1, "en"))
        assertEquals("2 entries", recordsText(2, "en"))
    }

    @Test
    fun defaultRecalcIsTheSmallestPeriodWithEntries() {
        assertEquals(Recalculate.DAYS7, defaultRecalc(EntryCounts(1, 2, 3)))
        assertEquals(Recalculate.DAYS30, defaultRecalc(EntryCounts(0, 2, 3)))
        assertEquals(Recalculate.ALL, defaultRecalc(EntryCounts(0, 0, 3)))
        assertEquals(Recalculate.NOT, defaultRecalc(EntryCounts(0, 0, 0)))
    }

    @Test
    fun searchRowsAddProductSheetsAndMessages() {
        val products = listOf(product())
        val entries = foodEntries("ru", products, emptyList())
        val results = entries.filter { it.ref == "own:1" }
        val rows = ownSearchRows(results, "ru")
        assertEquals(1, rows.size)
        assertEquals("Творог домашний", rows[0].title)
        assertEquals("1\u00A0порция, 298\u00A0ккал", rows[0].subtitle)

        val editor = newOwnDishEditor(null, "Плов").copy(searchOpen = true, searchQuery = "щщ")
        val empty = ownSearchView(editor, emptyList(), "ru", resultsReady = true)
        assertTrue(empty.empty)
        assertEquals("Продукт", empty.title)
        assertEquals("Название продукта", empty.placeholder)
        assertEquals("Поиск продукта", empty.searchDescription)

        val filled = ownSearchView(editor.copy(searchQuery = "творог"), results, "ru", resultsReady = true)
        assertFalse(filled.empty)

        assertEquals("Продукт: Творог домашний", ownUnsavedSubtitle(ownProductEditor(product(), "ru"), "ru"))
        assertEquals("Product: Homemade curd", ownUnsavedSubtitle(newOwnProductEditor(null, false, "Homemade curd"), "en"))
        assertEquals("Продукт: Без названия", ownUnsavedSubtitle(newOwnProductEditor(null, true, "  "), "ru"))
        assertEquals(
            "Блюдо: Плов",
            ownUnsavedSubtitle(newOwnDishEditor(null, "Плов"), "ru"),
        )
        assertNull(ownSaveBlocker(ownProductEditor(product(), "ru"), "ru"))
        assertEquals("Укажите название", ownSaveBlocker(newOwnProductEditor(null, false, ""), "ru"))
        assertEquals("Enter a name", ownSaveBlocker(newOwnProductEditor(null, false, ""), "en"))
        assertEquals(
            "Добавьте продукты",
            ownSaveBlocker(newOwnDishEditor(null, "Плов"), "ru"),
        )
        assertEquals("Удалить продукт?", ownDeleteQuestion(OwnKind.PRODUCT, "ru"))
        assertEquals("Удалить блюдо?", ownDeleteQuestion(OwnKind.DISH, "ru"))
        assertEquals("Прошлые записи останутся в дневнике.", ownDeleteNote("ru"))
        assertEquals(
            "Добавлено в Завтрак: Творог домашний, 200\u00A0г",
            addedToMealText("Завтрак", "Творог домашний", 2000, "ru"),
        )
        assertEquals(
            "Added to Breakfast: Curd, 200\u00A0g",
            addedToMealText("Breakfast", "Curd", 2000, "en"),
        )
    }
}
