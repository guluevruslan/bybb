package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.dishNutrients
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import io.github.guluevruslan.bybb.core.food.DishPart as CoreDishPart

class FoodOwnMappingTest {
    private val today = LocalDate(2026, 12, 24)

    private fun product(
        id: String = "own:1",
        name: String = "Творог домашний",
        nutrients: Nutrients = Nutrients(1490, 140, 90, 30),
    ) = OwnProduct(id = id, name = name, nutrients = nutrients)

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
        val plain = newOwnProductEditor(null, name = "Кефир")
            .copy(plain = true, kcalText = "51")
        val plainValues = ownProductValues(plain)
        assertEquals("Кефир", plainValues.name)
        assertEquals(Nutrients(510), plainValues.nutrients)
        assertFalse(plainValues.limitError)
        assertTrue(plainValues.canSave)

        assertFalse(ownProductValues(plain.copy(kcalText = "")).canSave)
        assertFalse(ownProductValues(plain.copy(kcalText = "0")).canSave)
        assertFalse(ownProductValues(plain.copy(name = "  ")).canSave)

        val full = newOwnProductEditor(null, name = "Творог")
            .copy(proteinText = "14", fatText = "9", carbsText = "3")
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

        // Only the open side is saved: the calories alone or the macros.
        val bothSides = full.copy(kcalText = "51")
        assertEquals(Nutrients(510), ownProductValues(bothSides.copy(plain = true)).nutrients)
        assertEquals(Nutrients(1490, 140, 90, 30), ownProductValues(bothSides.copy(plain = false)).nutrients)
    }

    @Test
    fun dishValuesUseSumAsDefaultWeightAndOverrideIt() {
        val editor = newOwnDishEditor(null, "Плов").copy(
            parts = listOf(
                OwnPart("chicken-breast-raw", "Куриная грудка, сырая", Nutrients(1200, 225, 26, 0), "500"),
                OwnPart("rice-dry", "Рис, сухой", Nutrients(3650, 71, 7, 800), "300"),
            ),
        )
        val values = ownDishValues(editor)
        assertTrue(values.canSave)
        assertNull(values.totalWeight)
        assertEquals(8000, values.weightValue)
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
        assertEquals(listOf("Калории", "БЖУ"), view.sideChips.map { it.label })
        assertEquals(listOf(false, true), view.sideChips.map { it.selected })
        assertEquals(listOf(true, false), view.sideChips.map { it.calories })
        assertNull(view.limitText)
        assertEquals("Удалить продукт", view.deleteText)
        assertEquals("Сохранить", view.saveText)
        assertTrue(view.canSave)

        val edited = ownProductView(editor.copy(proteinText = "17"), "ru")
        assertEquals("было 14 г", edited.macros[0].labelHint)
        assertNull(edited.macros[1].labelHint)
        assertEquals("161\u00A0ккал", edited.kcalValueText)

        val created = ownProductView(newOwnProductEditor(null, name = ""), "ru")
        assertNull(created.deleteText)
        assertFalse(created.canSave)
        assertEquals("0\u00A0ккал", created.kcalValueText)
    }

    @Test
    fun plainProductViewShowsCaloriesAndBothSideChips() {
        val editor = ownProductEditor(product(name = "Кефир", nutrients = Nutrients(510)), "ru")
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
        assertEquals(listOf("Калории", "БЖУ"), view.sideChips.map { it.label })
        assertEquals(listOf(true, false), view.sideChips.map { it.selected })
        assertEquals(listOf(true, false), view.sideChips.map { it.calories })
        assertNull(row.labelHint)

        val edited = ownProductView(editor.copy(kcalText = "60"), "ru")
        assertEquals("было 51 ккал", edited.kcalRow?.labelHint)

        val english = ownProductView(editor.copy(kcalText = "60"), "en")
        assertEquals("Calories", english.kcalRow?.label)
        assertEquals("was 51 kcal", english.kcalRow?.labelHint)
        assertEquals(listOf("Calories", "P/F/C"), english.sideChips.map { it.label })
        assertEquals(listOf(true, false), english.sideChips.map { it.selected })
        assertEquals("Калории", view.kcalLabel)
    }

    @Test
    fun dishViewShowsPartsWeightAndNutrientsPer100Grams() {
        val editor = newOwnDishEditor(FoodAddTarget(today, "Завтрак"), "Плов").copy(
            parts = listOf(
                OwnPart("chicken-breast-raw", "Куриная грудка, сырая", Nutrients(1200, 225, 26, 0), "500"),
                OwnPart("rice-dry", "Рис, сухой", Nutrients(3650, 71, 7, 800), "300"),
            ),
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
        assertEquals("Сколько получилось", view.cookedTitle)
        assertEquals("Заполните что-то одно, оба поля или ничего", view.yieldHint)
        assertEquals("Готовый вес", view.weight.label)
        assertEquals("без кастрюли", view.weight.labelHint)
        assertEquals("", view.weight.value)
        assertEquals("800", view.weight.placeholder)
        assertEquals("г", view.weight.suffix)
        assertEquals("На сколько частей", view.servings.label)
        assertEquals("например, тарелок", view.servings.labelHint)
        assertEquals("", view.servings.value)
        assertEquals("На 100 г готового блюда", view.nutrientsTitle)
        assertEquals(listOf("ккал", "белки", "жиры", "углеводы"), view.nutrients.map { it.label })
        assertEquals(listOf("212", "16,7", "1,9", "30"), view.nutrients.map { it.value })
        assertEquals("Всё блюдо: 1\u00A0695\u00A0ккал", view.totalLine)
        assertNull(view.limitText)
        assertNull(view.deleteText)
        assertEquals("Сохранить блюдо", view.saveText)
        assertTrue(view.canSave)

        val withWeight = ownDishView(editor.copy(weightText = "1500"), "ru")
        assertEquals("1500", withWeight.weight.value)
        assertEquals("На 100 г готового блюда", withWeight.nutrientsTitle)
        assertEquals(listOf("113", "8,9", "1", "16"), withWeight.nutrients.map { it.value })
        assertEquals("Всё блюдо: 1\u00A0695\u00A0ккал. На 100 г: 113\u00A0ккал", withWeight.totalLine)

        val empty = ownDishView(newOwnDishEditor(null, ""), "ru")
        assertEquals("", empty.weight.value)
        assertEquals("0", empty.weight.placeholder)
        assertEquals("", empty.nutrientsTitle)
        assertTrue(empty.nutrients.isEmpty())
        assertFalse(empty.canSave)

        val badWeight = ownDishView(editor.copy(weightText = "1"), "ru")
        assertEquals("Состав не помещается в 100 г продукта", badWeight.limitText)
        assertFalse(badWeight.canSave)
    }

    @Test
    fun dishPartsWithMixedUnitsCalculateWeightNutrientsAndLines() {
        val eggUnits = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM)
        val chicken = OwnPart(
            ref = "chicken-breast-raw",
            title = "Куриная грудка, сырая",
            nutrients = Nutrients(1200, 225, 26, 0),
            amountText = "100",
        )
        val egg = OwnPart(
            ref = "egg-boiled",
            title = "Яйцо варёное",
            nutrients = Nutrients(1550, 126, 106, 11),
            amountText = "1",
            unit = FoodUnitKind.PIECE,
            units = eggUnits,
        )
        val editor = newOwnDishEditor(null, "Плов").copy(parts = listOf(chicken, egg))
        assertEquals(1500, ownPartsSum(editor.parts))
        val values = ownDishValues(editor)
        assertTrue(values.canSave)
        assertEquals(1500, values.weightValue)
        assertEquals(listOf(1000, 500), values.parts.map { it.amount })
        assertEquals(listOf(null, FoodUnitKind.PIECE), values.parts.map { it.unit })
        assertEquals(
            dishNutrients(
                listOf(
                    CoreDishPart(Nutrients(1200, 225, 26, 0), 1000),
                    CoreDishPart(Nutrients(1550, 126, 106, 11), 500),
                ),
            ),
            values.nutrients,
        )

        val view = ownDishView(editor, "ru")
        assertEquals("120\u00A0ккал", view.parts[0].kcalText)
        assertEquals("50\u00A0г, 78\u00A0ккал", view.parts[1].kcalText)
        assertEquals("г", view.parts[0].suffix)
        assertEquals("шт", view.parts[1].suffix)
        assertTrue(view.parts[0].chips.isEmpty())
        assertEquals(listOf("шт, 50\u00A0г", "г"), view.parts[1].chips.map { it.label })
        assertEquals(listOf(true, false), view.parts[1].chips.map { it.selected })
    }

    @Test
    fun emptyDishPartBlocksSaveAndNamesTheProduct() {
        val eggUnits = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM)
        val emptyBeet = OwnPart(
            ref = "beet",
            title = "Свёкла сырая",
            nutrients = Nutrients(430, 16, 2, 96),
            amountText = "",
        )
        val egg = OwnPart(
            ref = "egg-boiled",
            title = "Яйцо варёное",
            nutrients = Nutrients(1550, 126, 106, 11),
            amountText = "1",
            unit = FoodUnitKind.PIECE,
            units = eggUnits,
        )
        val editor = newOwnDishEditor(null, "Салат").copy(parts = listOf(emptyBeet, egg))
        val values = ownDishValues(editor)
        assertFalse(values.canSave)
        assertNull(values.nutrients)
        assertNull(values.weightValue)
        assertTrue(values.parts.isEmpty())
        assertEquals("Укажите вес: Свёкла сырая", ownSaveBlocker(editor, "ru"))
        assertEquals(
            "Enter the weight: Beetroot raw",
            ownSaveBlocker(editor.copy(parts = listOf(emptyBeet.copy(title = "Beetroot raw"), egg)), "en"),
        )
        // A non-empty invalid amount keeps the existing message.
        assertEquals(
            "Проверьте вес продуктов",
            ownSaveBlocker(editor.copy(parts = listOf(emptyBeet.copy(amountText = "0"), egg)), "ru"),
        )
        val view = ownDishView(editor, "ru")
        assertEquals("", view.parts[0].kcalText)
        assertEquals("50\u00A0г, 78\u00A0ккал", view.parts[1].kcalText)
        assertTrue(view.nutrients.isEmpty())
        assertEquals("", view.nutrientsTitle)
        assertEquals("0", view.weight.placeholder)
    }

    @Test
    fun unitChangeMakesDishDirtyWithoutChangingNutrients() {
        val eggUnits = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM)
        val savedDish = Dish(
            id = "dish:1",
            name = "Яйца",
            parts = listOf(
                DishPart(
                    "egg-boiled",
                    "Яйцо варёное",
                    500,
                    Nutrients(1550, 126, 106, 11),
                    FoodUnitKind.PIECE,
                ),
            ),
        )
        val editor = ownDishEditor(savedDish, "ru", mapOf("egg-boiled" to eggUnits))
        assertEquals("1", editor.parts[0].amountText)
        assertEquals(FoodUnitKind.PIECE, editor.parts[0].unit)
        assertFalse(ownDirty(editor))
        val savedNutrients = ownDishValues(editor).nutrients

        val inGrams = editor.copy(
            parts = editor.parts.map { it.copy(unit = null, amountText = "50") },
        )
        assertTrue(ownDirty(inGrams))
        assertEquals(500, ownPartWeight(inGrams.parts[0]))
        assertEquals(savedNutrients, ownDishValues(inGrams).nutrients)
        assertFalse(ownNutrientsChanged(inGrams, ownDishValues(inGrams).nutrients))

        // A product that no longer has the unit opens in grams with the same weight.
        val withoutPiece = ownDishEditor(savedDish, "ru", mapOf("egg-boiled" to listOf(FoodUnit.GRAM)))
        assertEquals("50", withoutPiece.parts[0].amountText)
        assertNull(withoutPiece.parts[0].unit)
        assertFalse(ownDirty(withoutPiece))
    }

    @Test
    fun editorsMapFromAndToData() {
        val savedProduct = product()
        val productEditor = ownProductEditor(savedProduct, "ru")
        assertFalse(ownDirty(productEditor))
        assertFalse(ownNutrientsChanged(productEditor, ownProductValues(productEditor).nutrients))
        assertEquals(savedProduct, ownProductFrom(productEditor, ownProductValues(productEditor)))

        val plainProduct = product(id = "own:2", name = "Кефир", nutrients = Nutrients(510))
        val plainEditor = ownProductEditor(plainProduct, "ru")
        assertEquals(plainProduct, ownProductFrom(plainEditor, ownProductValues(plainEditor)))
        assertFalse(ownDirty(plainEditor))

        val savedDish = Dish(
            id = "dish:1",
            name = "Яйца",
            totalWeight = null,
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
        val untouchedProduct = newOwnProductEditor(null, name = "").copy(plain = true)
        assertFalse(ownDirty(untouchedProduct))
        assertTrue(ownDirty(untouchedProduct.copy(name = "Кекс")))
        assertTrue(ownDirty(untouchedProduct.copy(kcalText = "10")))

        val untouchedDish = newOwnDishEditor(null, "")
        assertFalse(ownDirty(untouchedDish))
        assertTrue(ownDirty(untouchedDish.copy(name = "Плов")))
        assertTrue(ownDirty(untouchedDish.copy(weightText = "500")))

        val productEditor = ownProductEditor(product(), "ru")
        assertFalse(ownDirty(productEditor))
        assertFalse(ownDirty(productEditor.copy(name = " Творог домашний ")))
        assertTrue(ownDirty(productEditor.copy(name = "Творог")))
        assertTrue(ownDirty(productEditor.copy(proteinText = "15")))
        assertFalse(ownDirty(productEditor.copy(fatText = "9,0")))

        val plainEditor = ownProductEditor(product(nutrients = Nutrients(510)), "ru")
        assertTrue(ownDirty(plainEditor.copy(kcalText = "60")))

        val dish = Dish(
            id = "dish:1",
            name = "Яйца",
            totalWeight = 1000,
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
        assertTrue(ownNutrientsChanged(editor, ownProductValues(editor.copy(proteinText = "17")).nutrients))
        assertFalse(ownNutrientsChanged(newOwnProductEditor(null, "Новое"), Nutrients(100)))
    }

    @Test
    fun mineRowsListSortedFoodsWithSubtitles() {
        val products = listOf(
            product(),
            OwnProduct(id = "own:2", name = "Кефир", nutrients = Nutrients(510)),
        )
        val dish = Dish(
            id = "dish:1",
            name = "Плов с курицей",
            totalWeight = null,
            parts = listOf(
                DishPart("chicken-breast-raw", "Куриная грудка, сырая", 5000, Nutrients(1650, 310, 36, 0)),
                DishPart("rice-dry", "Рис, сухой", 3000, Nutrients(3600, 70, 10, 780)),
            ),
        )
        val rows = mineRows(products, listOf(dish), "ru")
        assertEquals(listOf("Кефир", "Плов с курицей", "Творог домашний"), rows.map { it.title })
        assertEquals(OwnKind.PRODUCT, rows[0].kind)
        assertEquals("на 100 г: 51\u00A0ккал", rows[0].subtitle)
        assertEquals(OwnKind.DISH, rows[1].kind)
        assertEquals("на 100 г: 238\u00A0ккал, Б\u00A022 Ж\u00A03 У\u00A029", rows[1].subtitle)
        assertEquals("на 100 г: 149\u00A0ккал, Б\u00A014 Ж\u00A09 У\u00A03", rows[2].subtitle)
        assertEquals("dish:1", rows[1].id)

        val english = mineRows(products, listOf(dish), "en")
        assertEquals("per 100 g: 149\u00A0kcal, P\u00A014 F\u00A09 C\u00A03", english.last().subtitle)
        assertEquals("per 100 g: 238\u00A0kcal, P\u00A022 F\u00A03 C\u00A029", english[1].subtitle)

        val view = mineView(products, listOf(dish), "ru")
        assertEquals("Настройка питания", view.parentTitle)
        assertEquals("Свои продукты и блюда", view.title)
        assertEquals("Свой продукт", view.addProductText)
        assertEquals("Своё блюдо", view.addDishText)
        assertEquals("", view.query)
        assertEquals("Найти среди своих", view.searchPlaceholder)
        assertFalse(view.searching)
        assertEquals("Среди своих ничего нет", view.nothingText)
        assertTrue(view.emptyText.startsWith("Здесь будут ваши продукты и блюда."))
        assertEquals(listOf(OwnKind.PRODUCT, OwnKind.DISH), view.sections.map { it.kind })
        assertEquals(listOf("Продукты", "Блюда"), view.sections.map { it.title })
        assertEquals(listOf(2, 1), view.sections.map { it.count })
        assertEquals(listOf(false, false), view.sections.map { it.expanded })
        assertEquals(listOf("Добавить продукт", "Добавить блюдо"), view.sections.map { it.addLabel })
        assertEquals(listOf("Пока ничего", "Пока ничего"), view.sections.map { it.emptyText })
        assertEquals(listOf("Кефир", "Творог домашний"), view.sections[0].rows.map { it.title })
        assertEquals(listOf("Плов с курицей"), view.sections[1].rows.map { it.title })
        assertEquals("Всего: 3", ownFoodSummary(products, listOf(dish), "ru"))
        assertEquals("Total: 3", ownFoodSummary(products, listOf(dish), "en"))

        val englishView = mineView(products, listOf(dish), "en", productsOpen = true)
        assertEquals("Search your own", englishView.searchPlaceholder)
        assertEquals("Nothing among your own", englishView.nothingText)
        assertEquals(listOf("Products", "Dishes"), englishView.sections.map { it.title })
        assertEquals(listOf(true, false), englishView.sections.map { it.expanded })
        assertEquals(listOf("Add product", "Add dish"), englishView.sections.map { it.addLabel })
        assertEquals(listOf("Nothing yet", "Nothing yet"), englishView.sections.map { it.emptyText })
    }

    @Test
    fun dishSubtitlesShowPartAndGramsOrPerHundred() {
        val part = DishPart("x", "X", 3750, Nutrients(730))
        val withServings = Dish(
            id = "dish:1",
            name = "Суп",
            totalWeight = 3750,
            parts = listOf(part),
            servings = 1,
        )
        assertEquals(
            "1\u00A0часть, 375\u00A0г: 274\u00A0ккал",
            dishRowSubtitle(withServings, "ru"),
        )
        assertEquals(
            "1\u00A0part, 375\u00A0g: 274\u00A0kcal",
            dishRowSubtitle(withServings, "en"),
        )

        // Known macros are shown for the part too.
        val full = withServings.copy(parts = listOf(part.copy(nutrients = Nutrients(730, 40, 20, 80))))
        assertEquals(
            "1\u00A0часть, 375\u00A0г: 274\u00A0ккал, Б\u00A015 Ж\u00A08 У\u00A030",
            dishRowSubtitle(full, "ru"),
        )

        // No cooked weight: the grams are not real and are left out.
        val withoutWeight = withServings.copy(totalWeight = null)
        assertEquals("1\u00A0часть: 274\u00A0ккал", dishRowSubtitle(withoutWeight, "ru"))
        assertEquals("1\u00A0part: 274\u00A0kcal", dishRowSubtitle(withoutWeight, "en"))

        // No servings: the same form as a product.
        val withoutServings = withServings.copy(servings = null)
        assertEquals("на 100 г: 73\u00A0ккал", dishRowSubtitle(withoutServings, "ru"))
        assertEquals("per 100 g: 73\u00A0kcal", dishRowSubtitle(withoutServings, "en"))

        val rows = mineRows(emptyList(), listOf(withServings), "ru")
        assertEquals("1\u00A0часть, 375\u00A0г: 274\u00A0ккал", rows.single().subtitle)
    }

    @Test
    fun mineViewShowsSectionsFromTheOpenState() {
        val products = listOf(
            product(),
            OwnProduct(id = "own:2", name = "Кефир", nutrients = Nutrients(510)),
        )
        val dish = Dish(
            id = "dish:1",
            name = "Плов",
            parts = listOf(DishPart("x", "X", 1000, Nutrients(1000))),
        )
        val view = mineView(
            products = products,
            dishes = listOf(dish),
            language = "ru",
            productsOpen = true,
            dishesOpen = false,
        )
        assertFalse(view.searching)
        assertEquals(listOf(true, false), view.sections.map { it.expanded })
        assertEquals(listOf(2, 1), view.sections.map { it.count })

        val empty = mineView(emptyList(), emptyList(), "ru", productsOpen = true)
        assertEquals(listOf(OwnKind.PRODUCT, OwnKind.DISH), empty.sections.map { it.kind })
        assertEquals(listOf(0, 0), empty.sections.map { it.count })
        assertTrue(empty.sections.all { it.rows.isEmpty() })
        assertEquals(listOf(true, false), empty.sections.map { it.expanded })
    }

    @Test
    fun mineViewSearchFindsOwnFoodsByNameAndBrandInBothKinds() {
        val branded = OwnProduct(
            id = "own:1",
            name = "Кетчуп",
            nutrients = Nutrients(1010, 10, 1, 274),
            brand = "Heinz",
        )
        val curd = OwnProduct(id = "own:2", name = "Творог", nutrients = Nutrients(1490, 140, 90, 30))
        val ketchupDish = Dish(
            id = "dish:1",
            name = "Соус с кетчупом",
            parts = listOf(DishPart("own:1", "Кетчуп Heinz", 1000, Nutrients(1010, 10, 1, 274))),
        )
        val otherDish = Dish(
            id = "dish:2",
            name = "Плов",
            parts = listOf(DishPart("x", "X", 1000, Nutrients(1500))),
        )
        val archived = OwnProduct(
            id = "own:3",
            name = "Кетчуп старый",
            nutrients = Nutrients(500),
            archived = true,
        )
        val archivedDish = ketchupDish.copy(id = "dish:3", name = "Старый кетчуп", archived = true)

        // By name: a product and a dish match, both blocks are open.
        val byName = mineView(listOf(branded, curd), listOf(ketchupDish, otherDish), "ru", query = "кетчуп")
        assertTrue(byName.searching)
        assertEquals(listOf(OwnKind.PRODUCT, OwnKind.DISH), byName.sections.map { it.kind })
        assertEquals(listOf(1, 1), byName.sections.map { it.count })
        assertEquals(listOf(true, true), byName.sections.map { it.expanded })
        assertEquals(listOf("Кетчуп Heinz"), byName.sections[0].rows.map { it.title })
        assertEquals(listOf("Соус с кетчупом"), byName.sections[1].rows.map { it.title })
        assertEquals("Добавить свой продукт «кетчуп»", byName.addProductText)
        assertEquals("Добавить своё блюдо «кетчуп»", byName.addDishText)

        // By brand: the branded product is found; archived foods never show.
        val byBrand = mineView(
            listOf(branded, curd, archived),
            listOf(ketchupDish, archivedDish),
            "ru",
            query = "heinz",
        )
        assertEquals(listOf(OwnKind.PRODUCT), byBrand.sections.map { it.kind })
        assertEquals(listOf("Кетчуп Heinz"), byBrand.sections.single().rows.map { it.title })

        // A match only among dishes shows one block.
        val dishOnly = mineView(listOf(branded, curd), listOf(ketchupDish, otherDish), "ru", query = "плов")
        assertEquals(listOf(OwnKind.DISH), dishOnly.sections.map { it.kind })
        assertEquals(listOf("Плов"), dishOnly.sections.single().rows.map { it.title })

        // Nothing found: no sections and both add actions.
        val nothing = mineView(listOf(branded, curd), listOf(ketchupDish), "ru", query = "кекс")
        assertTrue(nothing.searching)
        assertTrue(nothing.sections.isEmpty())
        assertEquals("Среди своих ничего нет", nothing.nothingText)
        assertEquals("Добавить свой продукт «кекс»", nothing.addProductText)
        assertEquals("Добавить своё блюдо «кекс»", nothing.addDishText)

        val english = mineView(listOf(branded), emptyList(), "en", query = "кекс")
        assertEquals("Add own product “кекс”", english.addProductText)
        assertEquals("Add own dish “кекс”", english.addDishText)
        assertEquals("Nothing among your own", english.nothingText)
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

        val sparse = recalcView(
            RecalcSheet(EntryCounts(sevenDays = 0, thirtyDays = 0, allTime = 1), Recalculate.ALL),
            "Плов",
            "ru",
        )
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
    fun dishYieldExampleShowsPartAndWholeCalories() {
        val editor = newOwnDishEditor(null, "Жаркое").copy(
            parts = listOf(
                OwnPart("beef-lean-raw", "Говядина", Nutrients(1300, 208, 45, 0), "500"),
                OwnPart("potato-raw", "Картофель", Nutrients(770, 20, 1, 175), "400"),
                OwnPart("oil-sunflower", "Масло", Nutrients(9000, 0, 1000, 0), "28"),
            ),
            weightText = "3000",
            servingsText = "8",
        )
        val values = ownDishValues(editor)
        assertTrue(values.canSave)
        assertEquals(8, values.servings)
        assertFalse(values.servingsError)
        val view = ownDishView(editor, "ru")
        assertEquals("Сколько получилось", view.cookedTitle)
        assertEquals("Заполните что-то одно, оба поля или ничего", view.yieldHint)
        assertEquals("Готовый вес", view.weight.label)
        assertEquals("без кастрюли", view.weight.labelHint)
        assertEquals("На сколько частей", view.servings.label)
        assertEquals("например, тарелок", view.servings.labelHint)
        assertEquals("8", view.servings.value)
        assertEquals("Одна часть, 375\u00A0г", view.nutrientsTitle)
        assertEquals("151", view.nutrients[0].value)
        assertEquals("ккал", view.nutrients[0].label)
        assertEquals("Всё блюдо: 1\u00A0210\u00A0ккал. На 100 г: 40\u00A0ккал", view.totalLine)

        // Without a cooked weight the part heading has no grams and the whole line has no per-100 part.
        val noWeight = ownDishView(editor.copy(weightText = ""), "ru")
        assertEquals("Одна часть", noWeight.nutrientsTitle)
        assertEquals("Всё блюдо: 1\u00A0210\u00A0ккал", noWeight.totalLine)
        assertEquals("151", noWeight.nutrients[0].value)

        // Without parts the editor shows the nutrients per 100 g as before.
        val noParts = ownDishView(editor.copy(servingsText = ""), "ru")
        assertEquals("На 100 г готового блюда", noParts.nutrientsTitle)
        assertEquals("40", noParts.nutrients[0].value)
        assertEquals("Всё блюдо: 1\u00A0210\u00A0ккал. На 100 г: 40\u00A0ккал", noParts.totalLine)

        val english = ownDishView(editor, "en")
        assertEquals("How much came out", english.cookedTitle)
        assertEquals("Fill in one of them, both or nothing", english.yieldHint)
        assertEquals("Cooked weight", english.weight.label)
        assertEquals("without the pot", english.weight.labelHint)
        assertEquals("Number of parts", english.servings.label)
        assertEquals("for example plates", english.servings.labelHint)
        assertEquals("One part, 375\u00A0g", english.nutrientsTitle)
        assertEquals("Whole dish: 1,210\u00A0kcal. Per 100 g: 40\u00A0kcal", english.totalLine)
    }

    @Test
    fun dishServingsStepAndValidation() {
        assertEquals("12", cleanServingsInput("12a3"))
        assertEquals("08", cleanServingsInput("08"))
        assertEquals(8, parseServingsText("8"))
        assertNull(parseServingsText(""))
        assertNull(parseServingsText("0"))
        assertNull(parseServingsText("100"))
        assertEquals("", stepServingsText("1", -1))
        assertEquals("", stepServingsText("", -1))
        assertEquals("1", stepServingsText("", 1))
        assertEquals("7", stepServingsText("8", -1))
        assertEquals("9", stepServingsText("8", 1))
        assertEquals("99", stepServingsText("99", 1))

        val editor = newOwnDishEditor(null, "Суп").copy(
            parts = listOf(OwnPart("egg", "Яйцо", Nutrients(1550, 126, 106, 11), "500")),
            weightText = "3000",
            servingsText = "8",
        )
        val values = ownDishValues(editor)
        assertEquals(8, values.servings)
        assertTrue(values.canSave)
        val bad = ownDishValues(editor.copy(servingsText = "0"))
        assertTrue(bad.servingsError)
        assertNull(bad.servings)
        assertFalse(bad.canSave)
        assertEquals("Частей: от 1 до 99", ownSaveBlocker(editor.copy(servingsText = "0"), "ru"))
        assertEquals("Parts: from 1 to 99", ownSaveBlocker(editor.copy(servingsText = "0"), "en"))
    }

    @Test
    fun dishServingsCountAsAChangeWithoutChangingNutrients() {
        val dish = Dish(
            id = "dish:1",
            name = "Суп",
            totalWeight = 30000,
            parts = listOf(DishPart("egg", "Яйцо", 5000, Nutrients(1550, 126, 106, 11))),
            servings = 8,
        )
        val editor = ownDishEditor(dish, "ru")
        assertEquals("8", editor.servingsText)
        assertFalse(ownDirty(editor))
        assertFalse(ownNutrientsChanged(editor, ownDishValues(editor).nutrients))
        val changed = editor.copy(servingsText = "9")
        assertTrue(ownDirty(changed))
        assertEquals(8, ownDishOriginal(dish).servings)
        val newNutrients = ownDishValues(changed).nutrients
        assertEquals(ownDishValues(editor).nutrients, newNutrients)
        assertFalse(ownNutrientsChanged(changed, newNutrients))
        assertEquals(9, ownDishFrom(changed, ownDishValues(changed)).servings)
        assertFalse(ownDirty(editor.copy(servingsText = "8")))
        assertTrue(ownDirty(editor.copy(servingsText = "")))
        assertEquals(dish, ownDishFrom(editor, ownDishValues(editor)))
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
        assertEquals("100\u00A0г, 149\u00A0ккал, Б\u00A014 Ж\u00A09 У\u00A03", rows[0].subtitle)

        val editor = newOwnDishEditor(null, "Плов").copy(searchOpen = true, searchQuery = "щщ")
        val empty = ownSearchView(editor, emptyList(), "ru", resultsReady = true)
        assertTrue(empty.empty)
        assertEquals("Продукт", empty.title)
        assertEquals("Название продукта", empty.placeholder)
        assertEquals("Поиск продукта", empty.searchDescription)
        assertEquals("Добавить свой продукт «щщ»", empty.addText)

        val filled = ownSearchView(editor.copy(searchQuery = "творог"), results, "ru", resultsReady = true)
        assertFalse(filled.empty)
        assertEquals("Добавить свой продукт «творог»", filled.addText)
        assertEquals("Добавить свой продукт", addOwnProductText("  ", "ru"))
        assertEquals("Add own product “tomato paste”", addOwnProductText(" tomato paste ", "en"))

        // A product above a waiting dish takes the dish name as its back label.
        val dish = newOwnDishEditor(null, "Борщ")
        val product = newOwnProductEditor(null, "томатная паста")
        assertEquals("Борщ", ownProductView(product, "ru", dish).parentTitle)
        val untitledDish = newOwnDishEditor(null, "  ")
        assertEquals("Блюдо", ownProductView(product, "ru", untitledDish).parentTitle)
        assertEquals("Dish", ownProductView(product, "en", untitledDish).parentTitle)
        assertEquals("Свои продукты и блюда", ownParentTitle(editor, "ru"))

        assertEquals("Продукт: Творог домашний", ownUnsavedSubtitle(ownProductEditor(product(), "ru"), "ru"))
        assertEquals("Product: Homemade curd", ownUnsavedSubtitle(newOwnProductEditor(null, "Homemade curd"), "en"))
        assertEquals(
            "Продукт: Без названия",
            ownUnsavedSubtitle(newOwnProductEditor(null, "  ").copy(plain = true), "ru"),
        )
        assertEquals(
            "Блюдо: Плов",
            ownUnsavedSubtitle(newOwnDishEditor(null, "Плов"), "ru"),
        )
        assertNull(ownSaveBlocker(ownProductEditor(product(), "ru"), "ru"))
        assertEquals("Укажите название", ownSaveBlocker(newOwnProductEditor(null, ""), "ru"))
        assertEquals("Enter a name", ownSaveBlocker(newOwnProductEditor(null, ""), "en"))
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

    @Test
    fun brandIsShownInTheEditorMineRowsAndSearchRowsWithTheOwnMark() {
        val branded = OwnProduct(
            id = "own:1",
            name = "Кетчуп",
            nutrients = Nutrients(1010, 10, 1, 274),
            brand = "Heinz",
        )
        val editor = ownProductEditor(branded, "ru")
        assertEquals("Heinz", editor.brand)
        assertEquals("Heinz", editor.original?.brand)
        val ruView = ownProductView(editor, "ru")
        assertEquals("Бренд", ruView.brandLabel)
        assertEquals("Необязательно, например Heinz", ruView.brandPlaceholder)
        assertEquals("Heinz", ruView.brand)
        val enView = ownProductView(editor, "en")
        assertEquals("Brand", enView.brandLabel)
        assertEquals("Optional, for example Heinz", enView.brandPlaceholder)
        assertEquals("Продукт: Кетчуп Heinz", ownUnsavedSubtitle(editor, "ru"))
        assertEquals("Product: Кетчуп Heinz", ownUnsavedSubtitle(editor, "en"))
        assertEquals("Кетчуп Heinz", ownDisplayName(editor, "ru"))

        val rows = mineRows(listOf(branded), emptyList(), "ru")
        assertEquals("Кетчуп Heinz", rows.single().title)

        val entries = foodEntries("ru", listOf(branded), emptyList())
        val ownRow = ownSearchRows(entries.filter { it.ref == "own:1" }, "ru").single()
        assertEquals("Кетчуп Heinz", ownRow.title)
        assertEquals("свой продукт", ownRow.mark)
        val builtInRow = ownSearchRows(entries.filter { it.ref == "ketchup" }, "ru").single()
        assertEquals("Кетчуп", builtInRow.title)
        assertNull(builtInRow.mark)

        // Dish parts take the mark from their reference.
        val dish = Dish(
            id = "dish:1",
            name = "Соус",
            totalWeight = null,
            parts = listOf(
                DishPart("own:1", "Кетчуп Heinz", 500, Nutrients(1010, 10, 1, 274)),
                DishPart("ketchup", "Кетчуп", 500, Nutrients(1010, 10, 1, 274)),
            ),
        )
        val dishView = ownDishView(ownDishEditor(dish, "ru"), "ru")
        assertEquals("свой продукт", dishView.parts[0].mark)
        assertNull(dishView.parts[1].mark)
    }

    @Test
    fun brandIsMappedForMineRowsSearchRowsAndDishParts() {
        val branded = OwnProduct(
            id = "own:1",
            name = "Кетчуп",
            nutrients = Nutrients(1010, 10, 1, 274),
            brand = "Heinz",
        )
        val plain = OwnProduct(
            id = "own:2",
            name = "Кефир",
            nutrients = Nutrients(510),
        )
        val dish = Dish(
            id = "dish:1",
            name = "Соус",
            totalWeight = null,
            parts = listOf(DishPart("own:1", "Кетчуп Heinz", 500, Nutrients(1010, 10, 1, 274))),
        )
        val mine = mineRows(listOf(branded, plain), listOf(dish), "ru").associateBy { it.id }
        assertEquals("Heinz", assertNotNull(mine["own:1"]).brand)
        assertNull(assertNotNull(mine["own:2"]).brand)
        assertNull(assertNotNull(mine["dish:1"]).brand)

        val entries = foodEntries("ru", listOf(branded), emptyList())
        val ownRow = ownSearchRows(entries.filter { it.ref == "own:1" }, "ru").single()
        assertEquals("Heinz", ownRow.brand)
        val builtInRow = ownSearchRows(entries.filter { it.ref == "ketchup" }, "ru").single()
        assertNull(builtInRow.brand)
        assertEquals("Кетчуп", builtInRow.title)

        val editor = ownDishEditor(dish, "ru")
        val withBrand = ownDishView(editor, "ru", mapOf("own:1" to "Heinz"))
        assertEquals("Heinz", withBrand.parts.single().brand)
        assertEquals("Кетчуп Heinz", withBrand.parts.single().title)
        // The default map gives no brand, and a changed brand no longer matches the part title.
        assertNull(ownDishView(editor, "ru").parts.single().brand)
        val changed = ownDishView(editor, "ru", mapOf("own:1" to "Махеевъ"))
        assertEquals("Махеевъ", changed.parts.single().brand)
        assertNull(brandStart(changed.parts.single().title, changed.parts.single().brand))
    }
}
