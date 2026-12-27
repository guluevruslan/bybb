package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class FoodOwnStateTest {
    private val today = LocalDate(2026, 12, 24)

    private val savedProduct = OwnProduct(
        id = "own:1",
        name = "Творог домашний",
        nutrients = Nutrients(1490, 140, 90, 30),
    )

    private val savedDish = Dish(
        id = "dish:1",
        name = "Плов",
        totalWeight = null,
        parts = listOf(
            DishPart("egg-boiled", "Яйцо варёное", 500, Nutrients(1550, 126, 106, 11)),
        ),
    )

    @Test
    fun newProductFromMealClosesBackWithoutAskingUntilEdited() {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.openAdd(today, "Завтрак")
        state.changeAddQuery("")
        state.openOwnProduct(state.addTarget, name = state.addQuery.trim())
        val editor = assertNotNull(state.own)
        assertEquals(OwnKind.PRODUCT, editor.kind)
        assertEquals("", editor.name)
        assertEquals(FoodAddTarget(today, "Завтрак"), editor.target)
        assertFalse(editor.plain)
        assertFalse(ownDirty(editor))

        assertTrue(state.back())
        assertNull(state.own)
        assertEquals(FoodAddTarget(today, "Завтрак"), state.addTarget)

        // A name typed as the search query is already unsaved input.
        state.changeAddQuery("Творог")
        state.openOwnProduct(state.addTarget, name = state.addQuery.trim())
        val prefilled = assertNotNull(state.own)
        assertEquals("Творог", prefilled.name)
        assertFalse(prefilled.plain)
        assertTrue(ownDirty(prefilled))
        state.showOwnCalories()
        state.changeOwnKcal("51")
        assertTrue(state.back())
        assertTrue(assertNotNull(state.own).unsavedAsk)
        assertTrue(state.back())
        assertFalse(assertNotNull(state.own).unsavedAsk)
        assertNotNull(state.own)
        state.closeOwn()
        assertNull(state.own)
    }

    @Test
    fun fieldsAreCleanedSteppedAndLimitedToOneDecimal() {
        val state = FoodState()
        state.openOwnProduct(null, name = "")
        state.changeOwnName("a".repeat(70))
        assertEquals(OWN_NAME_MAX, assertNotNull(state.own).name.length)
        state.changeOwnProtein("14,55")
        assertEquals("14,5", state.own?.proteinText)
        state.changeOwnFat("9.25")
        assertEquals("9.2", state.own?.fatText)
        state.stepOwnProtein(1, "ru")
        assertEquals("15,5", state.own?.proteinText)
        state.stepOwnCarbs(1, "ru")
        assertEquals("1", state.own?.carbsText)
        state.stepOwnCarbs(-1, "ru")
        assertEquals("0", state.own?.carbsText)

        state.showOwnCalories()
        assertTrue(assertNotNull(state.own).plain)
        state.changeOwnKcal("51")
        state.stepOwnKcal(1, "ru")
        assertEquals("52", state.own?.kcalText)
    }

    @Test
    fun sideSwitchWorksBothWaysAndKeepsTypedText() {
        val state = FoodState()
        state.openOwnProduct(null, name = "Кефир")
        state.changeOwnProtein("3")
        state.changeOwnFat("3")
        state.changeOwnCarbs("4")

        // The calories are offered from the valid macros when the field is empty.
        state.showOwnCalories()
        val calories = assertNotNull(state.own)
        assertTrue(calories.plain)
        assertEquals("55", calories.kcalText)
        assertEquals("3", calories.proteinText)
        assertEquals("3", calories.fatText)
        assertEquals("4", calories.carbsText)

        // Typed calories stay, and the macros come back as typed.
        state.changeOwnKcal("60")
        state.showOwnMacros()
        val macros = assertNotNull(state.own)
        assertFalse(macros.plain)
        assertEquals("60", macros.kcalText)
        assertEquals(listOf("3", "3", "4"), listOf(macros.proteinText, macros.fatText, macros.carbsText))

        // Back to the calories: the typed text is kept, nothing is refilled.
        state.showOwnCalories()
        val back = assertNotNull(state.own)
        assertTrue(back.plain)
        assertEquals("60", back.kcalText)
        assertEquals(listOf("3", "3", "4"), listOf(back.proteinText, back.fatText, back.carbsText))
    }

    @Test
    fun caloriesPrefillNeedsValidMacrosWithMoreThanZero() {
        val state = FoodState()
        state.openOwnProduct(null, name = "")

        // Nothing typed: nothing to calculate.
        state.showOwnCalories()
        assertEquals("", assertNotNull(state.own).kcalText)

        state.showOwnMacros()
        state.changeOwnProtein("0")
        state.changeOwnFat("0")
        state.changeOwnCarbs("0")
        state.showOwnCalories()
        assertEquals("", assertNotNull(state.own).kcalText)

        // Over the limit the macros are not valid, so no calories are offered.
        state.showOwnMacros()
        state.changeOwnProtein("80")
        state.changeOwnFat("20")
        state.changeOwnCarbs("10")
        state.showOwnCalories()
        assertEquals("", assertNotNull(state.own).kcalText)
    }

    @Test
    fun sideSwitchIsADirtyChangeOnlyWhenSavedNutrientsDiffer() {
        val state = FoodState()
        state.openOwnProductEdit(savedProduct, "ru")
        assertFalse(ownDirty(assertNotNull(state.own)))

        // Saving the calories of a full product would drop its macros.
        state.showOwnCalories()
        assertTrue(ownDirty(assertNotNull(state.own)))
        state.showOwnMacros()
        assertFalse(ownDirty(assertNotNull(state.own)))

        // A product with calories only: switching there and back is not a change.
        state.closeOwn()
        state.openOwnProductEdit(OwnProduct(id = "own:2", name = "Кефир", nutrients = Nutrients(510)), "ru")
        assertFalse(ownDirty(assertNotNull(state.own)))
        state.showOwnMacros()
        assertFalse(ownDirty(assertNotNull(state.own)))
        state.showOwnCalories()
        assertFalse(ownDirty(assertNotNull(state.own)))

        // Correcting the calories is a change.
        state.changeOwnKcal("52")
        assertTrue(ownDirty(assertNotNull(state.own)))
    }

    @Test
    fun saverKeepsBothSidesAndTheChosenOne() {
        val state = FoodState()
        state.openOwnProduct(null, name = "Кефир")
        state.changeOwnProtein("3")
        state.changeOwnFat("3")
        state.changeOwnCarbs("4")
        state.showOwnCalories()
        state.changeOwnKcal("60")

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        val calories = assertNotNull(restored.own)
        assertTrue(calories.plain)
        assertEquals("60", calories.kcalText)
        assertEquals(listOf("3", "3", "4"), listOf(calories.proteinText, calories.fatText, calories.carbsText))

        // The chosen side and both texts survive the switch after the restore too.
        restored.showOwnMacros()
        val macros = assertNotNull(restored.own)
        assertFalse(macros.plain)
        assertEquals("60", macros.kcalText)
        assertEquals(listOf("3", "3", "4"), listOf(macros.proteinText, macros.fatText, macros.carbsText))
    }

    @Test
    fun dishPartsAllowRepeatsAndRemoveOneByOne() {
        val state = FoodState()
        state.openOwnDish(null, "Плов")
        assertTrue(state.own?.parts?.isEmpty() == true)
        // Adding needs the search sheet to be open.
        state.addOwnPart("own:1", "Творог домашний", Nutrients(1490, 140, 90, 30), listOf(FoodUnit.GRAM), "ru")
        assertTrue(state.own?.parts?.isEmpty() == true)

        state.showOwnPartSearch()
        assertTrue(assertNotNull(state.own).searchOpen)
        state.changeOwnPartQuery("творог")
        assertEquals("творог", state.own?.searchQuery)
        state.addOwnPart("own:1", "Творог домашний", Nutrients(1490, 140, 90, 30), listOf(FoodUnit.GRAM), "ru")
        var editor = assertNotNull(state.own)
        assertFalse(editor.searchOpen)
        assertEquals("", editor.searchQuery)
        assertEquals(1, editor.parts.size)
        assertEquals("", editor.parts[0].amountText)
        assertEquals(0, editor.focusPart)
        assertEquals("Творог домашний", editor.parts[0].title)

        state.showOwnPartSearch()
        state.addOwnPart("own:1", "Творог домашний", Nutrients(1490, 140, 90, 30), listOf(FoodUnit.GRAM), "ru")
        editor = assertNotNull(state.own)
        assertEquals(2, editor.parts.size)
        assertEquals(listOf("", ""), editor.parts.map { it.amountText })

        state.stepOwnPartAmount(0, 1, "ru")
        assertEquals(listOf("1", ""), state.own?.parts?.map { it.amountText })
        state.changeOwnPartAmount(1, "300")
        assertEquals(listOf("1", "300"), state.own?.parts?.map { it.amountText })

        // The weight starts from the sum of the parts and can be stepped or typed.
        state.stepOwnWeight(1, "ru")
        assertEquals("302", state.own?.weightText)
        state.changeOwnWeight("1500")
        assertEquals("1500", state.own?.weightText)
        state.stepOwnWeight(-1, "ru")
        assertEquals("1499", state.own?.weightText)

        state.removeOwnPart(0)
        assertEquals(listOf("300"), state.own?.parts?.map { it.amountText })
        state.removeOwnPart(5)
        assertEquals(1, state.own?.parts?.size)
    }

    @Test
    fun backClosesSheetsBeforeTheEditorAndAsksWhenDirty() {
        val state = FoodState()
        state.openOwnDishEdit(savedDish, "ru")
        state.showOwnPartSearch()
        assertTrue(state.back())
        assertFalse(assertNotNull(state.own).searchOpen)

        state.askOwnDelete()
        assertTrue(assertNotNull(state.own).deleteAsk)
        assertTrue(state.back())
        assertFalse(assertNotNull(state.own).deleteAsk)
        assertNotNull(state.own)

        state.openRecalc(EntryCounts(sevenDays = 0, thirtyDays = 2, allTime = 5))
        assertEquals(Recalculate.DAYS30, state.own?.recalc?.choice)
        state.selectRecalc(Recalculate.ALL)
        assertEquals(Recalculate.ALL, state.own?.recalc?.choice)
        assertTrue(state.back())
        assertNull(state.own?.recalc)
        assertNotNull(state.own)

        // Unchanged: the next Back closes the editor.
        assertTrue(state.back())
        assertNull(state.own)
    }

    @Test
    fun newEditorAsksDeleteOnlyForSavedFood() {
        val state = FoodState()
        state.openOwnProduct(null, "Новый")
        state.askOwnDelete()
        assertFalse(assertNotNull(state.own).deleteAsk)
        state.closeOwn()
        state.openOwnProductEdit(savedProduct, "ru")
        assertNotNull(state.own?.editId)
        assertNull(state.own?.target)
        state.askOwnDelete()
        assertTrue(assertNotNull(state.own).deleteAsk)
        state.cancelOwnDelete()
        assertFalse(assertNotNull(state.own).deleteAsk)
    }

    @Test
    fun mineOpensFromSettingsAndClosesBackToSettings() {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.openMine()
        assertEquals(FoodScreen.DIARY, state.screen)
        state.showSettings()
        assertEquals(FoodScreen.SETTINGS, state.screen)
        state.openMine()
        assertEquals(FoodScreen.MINE, state.screen)
        assertTrue(state.back())
        assertEquals(FoodScreen.SETTINGS, state.screen)
        assertTrue(state.back())
        assertEquals(FoodScreen.DIARY, state.screen)
    }

    @Test
    fun createdFoodKeepsItsIdForRetryAndSaver() {
        val state = FoodState()
        state.openOwnProduct(null, "Кекс")
        state.changeOwnProtein("10")
        val editor = assertNotNull(state.own)
        val product = ownProductFrom(editor, ownProductValues(editor)).copy(id = "own:1")
        state.ownProductCreated("own:1", product)
        val marked = assertNotNull(state.own)
        assertEquals("own:1", marked.editId)
        assertFalse(ownDirty(marked))

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals("own:1", restored.own?.editId)
        assertFalse(ownDirty(assertNotNull(restored.own)))
    }

    @Test
    fun saverKeepsProductEditorWithOriginalAndRecalc() {
        val state = FoodState()
        state.openOwnProductEdit(savedProduct, "ru")
        state.changeOwnProtein("17")
        state.openRecalc(EntryCounts(sevenDays = 3, thirtyDays = 11, allTime = 26))
        state.selectRecalc(Recalculate.DAYS30)

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(state.own, restored.own)
        val editor = assertNotNull(restored.own)
        assertEquals("Творог домашний", editor.name)
        assertEquals("17", editor.proteinText)
        assertEquals(140, editor.original?.protein)
        assertEquals("14", formatTenths(editor.original?.protein ?: 0, "ru"))
        assertEquals(Recalculate.DAYS30, editor.recalc?.choice)
        assertEquals(26, editor.recalc?.counts?.allTime)
    }

    @Test
    fun newPartsStartEmptyInGramsOrWithTheFirstNaturalUnit() {
        val state = FoodState()
        state.openOwnDish(null, "Блюдо")
        fun addByKey(key: String) {
            val product = assertNotNull(FoodBase.find(key))
            state.showOwnPartSearch()
            state.addOwnPart(product.key, product.nameRu, product.nutrients, product.units, "ru")
        }

        addByKey("beef-lean-raw")
        var editor = assertNotNull(state.own)
        assertEquals("", editor.parts[0].amountText)
        assertNull(editor.parts[0].unit)
        assertEquals(0, editor.focusPart)

        addByKey("egg")
        editor = assertNotNull(state.own)
        assertEquals("1", editor.parts[1].amountText)
        assertEquals(FoodUnitKind.PIECE, editor.parts[1].unit)
        assertNull(editor.focusPart)

        addByKey("oil-sunflower")
        editor = assertNotNull(state.own)
        assertEquals("1", editor.parts[2].amountText)
        assertEquals(FoodUnitKind.TEASPOON, editor.parts[2].unit)

        addByKey("almonds")
        editor = assertNotNull(state.own)
        assertEquals("10", editor.parts[3].amountText)
        assertEquals(FoodUnitKind.PIECE, editor.parts[3].unit)

        state.clearOwnPartFocus(3)
        assertNull(state.own?.focusPart)
    }

    @Test
    fun partUnitsConvertKeepWeightAndAnEmptyNumberGetsOneForUnits() {
        val state = FoodState()
        val egg = assertNotNull(FoodBase.find("egg-boiled"))
        state.openOwnDish(null, "Блюдо")
        state.showOwnPartSearch()
        state.addOwnPart(egg.key, egg.nameRu, egg.nutrients, egg.units, "ru")
        assertEquals("1", state.own?.parts?.get(0)?.amountText)

        state.selectOwnPartUnit(0, FoodUnitKind.GRAM, "ru")
        assertEquals("50", state.own?.parts?.get(0)?.amountText)
        assertNull(state.own?.parts?.get(0)?.unit)
        state.selectOwnPartUnit(0, FoodUnitKind.PIECE, "ru")
        assertEquals("1", state.own?.parts?.get(0)?.amountText)
        assertEquals(FoodUnitKind.PIECE, state.own?.parts?.get(0)?.unit)

        // Natural units step by half a unit as in the amount sheet; grams keep 1 g.
        state.stepOwnPartAmount(0, 1, "ru")
        assertEquals("1,5", state.own?.parts?.get(0)?.amountText)
        state.selectOwnPartUnit(0, FoodUnitKind.GRAM, "ru")
        assertEquals("75", state.own?.parts?.get(0)?.amountText)
        state.stepOwnPartAmount(0, 1, "ru")
        assertEquals("76", state.own?.parts?.get(0)?.amountText)

        state.changeOwnPartAmount(0, "")
        assertEquals("", state.own?.parts?.get(0)?.amountText)
        state.selectOwnPartUnit(0, FoodUnitKind.PIECE, "ru")
        assertEquals("1", state.own?.parts?.get(0)?.amountText)
        assertEquals(FoodUnitKind.PIECE, state.own?.parts?.get(0)?.unit)
        state.selectOwnPartUnit(0, FoodUnitKind.GRAM, "ru")
        assertEquals("50", state.own?.parts?.get(0)?.amountText)

        // A gram part steps by 1 g and starts at 1 g from empty.
        val beef = assertNotNull(FoodBase.find("beef-lean-raw"))
        state.showOwnPartSearch()
        state.addOwnPart(beef.key, beef.nameRu, beef.nutrients, beef.units, "ru")
        state.stepOwnPartAmount(1, 1, "ru")
        assertEquals("1", state.own?.parts?.get(1)?.amountText)
        state.stepOwnPartAmount(1, -1, "ru")
        assertEquals("0", state.own?.parts?.get(1)?.amountText)
    }

    @Test
    fun emptyGramPartSwitchedToSpoonsGetsOne() {
        val state = FoodState()
        val paste = assertNotNull(FoodBase.find("tomato-paste"))
        state.openOwnDish(null, "Блюдо")
        state.showOwnPartSearch()
        state.addOwnPart(paste.key, paste.nameRu, paste.nutrients, paste.units, "ru")
        assertEquals("1", state.own?.parts?.get(0)?.amountText)
        assertEquals(FoodUnitKind.TEASPOON, state.own?.parts?.get(0)?.unit)

        state.selectOwnPartUnit(0, FoodUnitKind.GRAM, "ru")
        assertEquals("5", state.own?.parts?.get(0)?.amountText)
        state.changeOwnPartAmount(0, "")
        state.selectOwnPartUnit(0, FoodUnitKind.TABLESPOON, "ru")
        assertEquals("1", state.own?.parts?.get(0)?.amountText)
        assertEquals(FoodUnitKind.TABLESPOON, state.own?.parts?.get(0)?.unit)

        state.changeOwnPartAmount(0, "0")
        state.selectOwnPartUnit(0, FoodUnitKind.TEASPOON, "ru")
        assertEquals("1", state.own?.parts?.get(0)?.amountText)
        assertEquals(FoodUnitKind.TEASPOON, state.own?.parts?.get(0)?.unit)
    }

    @Test
    fun saverKeepsEmptyAmountsUnitsAndMissingUnitsRestoreAsGrams() {
        val state = FoodState()
        val beef = assertNotNull(FoodBase.find("beef-lean-raw"))
        val egg = assertNotNull(FoodBase.find("egg-boiled"))
        state.openOwnDish(null, "Блюдо")
        state.showOwnPartSearch()
        state.addOwnPart(beef.key, beef.nameRu, beef.nutrients, beef.units, "ru")
        state.showOwnPartSearch()
        state.addOwnPart(egg.key, egg.nameRu, egg.nutrients, egg.units, "ru")

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as Map<*, *>
        val restored = assertNotNull(FoodState.Saver.restore(values))
        val editor = assertNotNull(restored.own)
        assertEquals("", editor.parts[0].amountText)
        assertNull(editor.parts[0].unit)
        assertEquals("1", editor.parts[1].amountText)
        assertEquals(FoodUnitKind.PIECE, editor.parts[1].unit)
        assertEquals(egg.units, editor.parts[1].units)
        assertNull(editor.focusPart)

        // A part without saved units reads as grams.
        val ownValues = HashMap(values["own"] as Map<*, *>)
        val parts = (ownValues["parts"] as List<*>).map { item ->
            HashMap(item as Map<*, *>).also {
                it.remove("units")
                it.remove("unit")
            }
        }
        ownValues["parts"] = parts
        val old = HashMap(values).also { it["own"] = ownValues }
        val oldEditor = assertNotNull(assertNotNull(FoodState.Saver.restore(old)).own)
        assertTrue(oldEditor.parts.all { it.unit == null })
        assertTrue(oldEditor.parts.all { it.units == listOf(FoodUnit.GRAM) })
        assertEquals(listOf("", "1"), oldEditor.parts.map { it.amountText })
    }

    @Test
    fun saverKeepsDishEditorWithPartsAndSearch() {
        val state = FoodState(screen = FoodScreen.DIARY)
        val eggUnits = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM)
        state.openAdd(today, "Завтрак")
        state.openOwnDish(state.addTarget, "Плов")
        state.showOwnPartSearch()
        state.addOwnPart("egg-boiled", "Яйцо варёное", Nutrients(1550, 126, 106, 11), eggUnits, "ru")
        state.showOwnPartSearch()
        state.addOwnPart("egg-boiled", "Яйцо варёное", Nutrients(1550, 126, 106, 11), eggUnits, "ru")
        state.changeOwnPartAmount(0, "2")
        state.changeOwnWeight("500")
        state.showOwnPartSearch()
        state.changeOwnPartQuery("рис")

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(state.own, restored.own)
        val editor = assertNotNull(restored.own)
        assertEquals(OwnKind.DISH, editor.kind)
        assertEquals(FoodAddTarget(today, "Завтрак"), editor.target)
        assertEquals(listOf("2", "1"), editor.parts.map { it.amountText })
        assertEquals(listOf(FoodUnitKind.PIECE, FoodUnitKind.PIECE), editor.parts.map { it.unit })
        assertEquals(eggUnits, editor.parts[0].units)
        assertEquals("500", editor.weightText)
        assertTrue(editor.searchOpen)
        assertEquals("рис", editor.searchQuery)
    }

    @Test
    fun appStateSaverKeepsFoodOwnEditor() {
        val state = AppState()
        state.openFood()
        state.food.openOwnProductEdit(savedProduct, "ru")
        state.food.changeOwnProtein("17")
        state.food.openOwnUnsaved()

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as Map<*, *>
        val foodValues = values["food"] as Map<*, *>
        assertTrue(foodValues["own"] is Map<*, *>)

        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.Food, restored.screen)
        assertEquals(state.food.own, restored.food.own)
        assertTrue(assertNotNull(restored.food.own).unsavedAsk)
    }

    @Test
    fun dishSearchOpensOwnProductFromQueryAndSaveReturnsItAsTheLastPart() {
        val state = FoodState()
        val beef = assertNotNull(FoodBase.find("beef-lean-raw"))
        state.openOwnDish(null, "Борщ")
        state.showOwnPartSearch()
        state.addOwnPart(beef.key, beef.nameRu, beef.nutrients, listOf(FoodUnit.GRAM), "ru")
        state.changeOwnPartAmount(0, "200")
        state.showOwnPartSearch()
        state.changeOwnPartQuery("  томатная паста  ")
        state.openOwnProductFromDish()

        val waiting = assertNotNull(state.ownDish)
        assertEquals(OwnKind.DISH, waiting.kind)
        assertTrue(waiting.searchOpen)
        assertEquals("  томатная паста  ", waiting.searchQuery)
        assertEquals("200", waiting.parts.single().amountText)

        val product = assertNotNull(state.own)
        assertEquals(OwnKind.PRODUCT, product.kind)
        assertEquals("томатная паста", product.name)
        assertFalse(product.plain)
        assertNull(product.target)
        assertFalse(ownDirty(product, state.ownDish))
        // Only one level: a second product does not replace the first one.
        state.openOwnProductFromDish()
        assertEquals(OwnKind.PRODUCT, assertNotNull(state.own).kind)
        assertEquals("томатная паста", state.own?.name)

        state.showOwnCalories()
        state.changeOwnKcal("82")
        assertTrue(ownDirty(assertNotNull(state.own), state.ownDish))
        state.finishDishProduct("own:1", "томатная паста", Nutrients(820))
        assertNull(state.ownDish)
        val dish = assertNotNull(state.own)
        assertEquals(OwnKind.DISH, dish.kind)
        assertEquals("Борщ", dish.name)
        assertFalse(dish.searchOpen)
        assertEquals("", dish.searchQuery)
        assertEquals(2, dish.parts.size)
        val part = dish.parts.last()
        assertEquals("own:1", part.ref)
        assertEquals("томатная паста", part.title)
        assertEquals(Nutrients(820), part.nutrients)
        assertEquals("", part.amountText)
        assertNull(part.unit)
        assertEquals(listOf(FoodUnit.GRAM), part.units)
        assertEquals(1, dish.focusPart)
    }

    @Test
    fun productAboveDishPrefilledNameIsNotDirtyAndBackReturnsToSearch() {
        val state = FoodState()
        state.openOwnDish(null, "Борщ")
        state.showOwnPartSearch()
        state.changeOwnPartQuery("томатная паста")
        state.openOwnProductFromDish()
        assertFalse(ownDirty(assertNotNull(state.own), state.ownDish))

        // Without changes Back returns to the dish with its search sheet and query.
        assertTrue(state.back())
        assertNull(state.ownDish)
        val dish = assertNotNull(state.own)
        assertEquals(OwnKind.DISH, dish.kind)
        assertTrue(dish.searchOpen)
        assertEquals("томатная паста", dish.searchQuery)

        // Any typed value asks the unsaved question.
        state.openOwnProductFromDish()
        state.changeOwnProtein("5")
        assertTrue(ownDirty(assertNotNull(state.own), state.ownDish))
        assertTrue(state.back())
        assertTrue(assertNotNull(state.own).unsavedAsk)
        assertNotNull(state.ownDish)
        assertTrue(state.back())
        assertFalse(assertNotNull(state.own).unsavedAsk)
        assertNotNull(state.ownDish)

        // Closing the product while the dish waits brings the dish back untouched.
        state.closeOwnUnsaved()
        state.closeOwn()
        assertNull(state.ownDish)
        val returned = assertNotNull(state.own)
        assertEquals(OwnKind.DISH, returned.kind)
        assertTrue(returned.searchOpen)
        assertEquals("томатная паста", returned.searchQuery)
    }

    @Test
    fun waitingDishAndProductSurviveRestoreAndMissingDishRestoresNull() {
        val state = FoodState()
        state.openOwnDish(null, "Борщ")
        state.showOwnPartSearch()
        state.changeOwnPartQuery("томатная паста")
        state.openOwnProductFromDish()
        state.showOwnCalories()
        state.changeOwnKcal("82")

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as Map<*, *>
        assertTrue(values.containsKey("ownDish"))
        val restored = assertNotNull(FoodState.Saver.restore(values))
        assertEquals(state.own, restored.own)
        assertEquals(state.ownDish, restored.ownDish)

        // Without the waiting dish key the product stays and the dish is null.
        val older = HashMap(values).also { it.remove("ownDish") }
        val old = assertNotNull(FoodState.Saver.restore(older))
        assertEquals(state.own, old.own)
        assertNull(old.ownDish)

        // After the restore the prefilled name is still not a change and Back returns to search.
        restored.changeOwnKcal("")
        assertFalse(ownDirty(assertNotNull(restored.own), restored.ownDish))
        assertTrue(restored.back())
        val dish = assertNotNull(restored.own)
        assertEquals(OwnKind.DISH, dish.kind)
        assertEquals("Борщ", dish.name)
        assertTrue(dish.searchOpen)
        assertEquals("томатная паста", dish.searchQuery)
    }

    @Test
    fun brandIsLimitedTrimmedAndMakesOnlyTheEditorDirty() {
        val product = OwnProduct(
            id = "own:1",
            name = "Кетчуп",
            nutrients = Nutrients(1145, 10, 1, 274),
            brand = "Heinz",
        )
        val state = FoodState()
        state.openOwnProductEdit(product, "ru")
        assertEquals("Heinz", assertNotNull(state.own).brand)
        assertFalse(ownDirty(assertNotNull(state.own)))

        // Changing only the brand is dirty but does not change the nutrients.
        state.changeOwnBrand("Махеевъ")
        val changed = assertNotNull(state.own)
        assertTrue(ownDirty(changed))
        assertFalse(ownNutrientsChanged(changed, ownProductValues(changed).nutrients))

        // At most 40 characters are kept and the saved brand is trimmed.
        state.changeOwnBrand("x".repeat(50))
        assertEquals(OWN_BRAND_MAX, assertNotNull(state.own).brand.length)
        val spaced = changed.copy(brand = "  Махеевъ  ")
        val values = ownProductValues(spaced)
        assertEquals("Махеевъ", values.brand)
        assertEquals("Махеевъ", ownProductFrom(spaced, values).brand)
        val blank = changed.copy(brand = "   ")
        assertNull(ownProductFrom(blank, ownProductValues(blank)).brand)

        // A new product with only a brand typed is already a change.
        state.closeOwn()
        state.openOwnProduct(null, name = "")
        assertFalse(ownDirty(assertNotNull(state.own)))
        state.changeOwnBrand("Heinz")
        assertTrue(ownDirty(assertNotNull(state.own)))
    }

    @Test
    fun saverKeepsBrandAndMissingBrandRestoresEmpty() {
        val product = OwnProduct(
            id = "own:1",
            name = "Кетчуп",
            nutrients = Nutrients(1145, 10, 1, 274),
            brand = "Heinz",
        )
        val state = FoodState()
        state.openOwnProductEdit(product, "ru")
        state.changeOwnBrand("Махеевъ")

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as Map<*, *>
        val editorValues = assertNotNull(values["own"] as? Map<*, *>)
        assertEquals("Махеевъ", editorValues["brand"])
        assertEquals("Heinz", (editorValues["original"] as? Map<*, *>)?.get("brand"))

        val restored = assertNotNull(FoodState.Saver.restore(values))
        assertEquals(state.own, restored.own)
        val editor = assertNotNull(restored.own)
        assertEquals("Махеевъ", editor.brand)
        assertEquals("Heinz", editor.original?.brand)

        // Without the brand keys the editor and its original have no brand.
        val oldEditorValues = HashMap(editorValues).also { map ->
            map.remove("brand")
            val original = HashMap(map["original"] as Map<*, *>)
            original.remove("brand")
            map["original"] = original
        }
        val oldValues = HashMap(values).also { it["own"] = oldEditorValues }
        val oldEditor = assertNotNull(assertNotNull(FoodState.Saver.restore(oldValues)).own)
        assertEquals("", oldEditor.brand)
        assertNull(oldEditor.original?.brand)
    }

    @Test
    fun mineStateResetsTogglesAndOpensTheCreatedBlock() {
        val state = FoodState(screen = FoodScreen.SETTINGS)
        state.changeMineQuery("кот")
        state.toggleMine(OwnKind.PRODUCT)
        state.toggleMine(OwnKind.DISH)
        assertEquals("кот", state.mineQuery)
        assertTrue(state.mineProductsOpen)
        assertTrue(state.mineDishesOpen)

        state.openMine()
        assertEquals(FoodScreen.MINE, state.screen)
        assertEquals("", state.mineQuery)
        assertFalse(state.mineProductsOpen)
        assertFalse(state.mineDishesOpen)

        state.toggleMine(OwnKind.PRODUCT)
        assertTrue(state.mineProductsOpen)
        assertFalse(state.mineDishesOpen)
        state.toggleMine(OwnKind.PRODUCT)
        assertFalse(state.mineProductsOpen)

        state.changeMineQuery("x".repeat(70))
        assertEquals(60, state.mineQuery.length)

        state.changeMineQuery("суп")
        state.mineCreated(OwnKind.DISH)
        assertEquals("", state.mineQuery)
        assertTrue(state.mineDishesOpen)
        assertFalse(state.mineProductsOpen)

        state.changeMineQuery("сыр")
        state.mineCreated(OwnKind.PRODUCT)
        assertEquals("", state.mineQuery)
        assertTrue(state.mineProductsOpen)
        assertTrue(state.mineDishesOpen)

        // Opening and closing an editor keeps the query and the open blocks.
        state.toggleMine(OwnKind.DISH)
        state.changeMineQuery("творог")
        state.openOwnProduct(target = null, name = "")
        state.closeOwn()
        assertEquals("творог", state.mineQuery)
        assertTrue(state.mineProductsOpen)
        assertFalse(state.mineDishesOpen)
    }

    @Test
    fun saverKeepsMineQueryAndOpenBlocksAndMissingMineUsesDefaults() {
        val state = FoodState(screen = FoodScreen.SETTINGS)
        state.openMine()
        state.changeMineQuery("кот")
        state.toggleMine(OwnKind.PRODUCT)
        state.toggleMine(OwnKind.DISH)

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as Map<*, *>
        assertEquals(
            mapOf("query" to "кот", "productsOpen" to true, "dishesOpen" to true),
            values["mine"],
        )
        val restored = assertNotNull(FoodState.Saver.restore(values))
        assertEquals(FoodScreen.MINE, restored.screen)
        assertEquals("кот", restored.mineQuery)
        assertTrue(restored.mineProductsOpen)
        assertTrue(restored.mineDishesOpen)

        // Without the mine map the defaults come back.
        val old = HashMap(values).also { it.remove("mine") }
        val oldRestored = assertNotNull(FoodState.Saver.restore(old))
        assertEquals("", oldRestored.mineQuery)
        assertFalse(oldRestored.mineProductsOpen)
        assertFalse(oldRestored.mineDishesOpen)
    }
}
