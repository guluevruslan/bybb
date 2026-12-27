package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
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

class OwnFoodStateTest {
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
    fun openingDoesNotReplaceAnOpenEditorAndReturnsFalse() {
        val state = OwnFoodState()
        assertTrue(state.openProduct(newOwnProductEditor(null, "Первый")))
        assertFalse(state.openProduct(newOwnProductEditor(null, "Второй")))
        assertFalse(state.openDish(newOwnDishEditor(null, "Блюдо")))
        state.openProductEdit(savedProduct, "ru")
        state.openDishEdit(savedDish, "ru")
        val editor = assertNotNull(state.editor)
        assertEquals(OwnKind.PRODUCT, editor.kind)
        assertEquals("Первый", editor.name)
        assertNull(state.waitingDish)
    }

    @Test
    fun productFromDishWaitsAndReturnsToTheDishOnClose() {
        val state = OwnFoodState()
        state.openDish(newOwnDishEditor(null, "Борщ"))
        state.showPartSearch()
        state.changePartQuery("  томатная паста  ")
        state.openProductFromDish()

        val waiting = assertNotNull(state.waitingDish)
        assertEquals(OwnKind.DISH, waiting.kind)
        assertTrue(waiting.searchOpen)
        assertEquals("  томатная паста  ", waiting.searchQuery)
        val product = assertNotNull(state.editor)
        assertEquals(OwnKind.PRODUCT, product.kind)
        assertEquals("томатная паста", product.name)
        assertNull(product.target)

        // The prefilled name is not a change, so Back closes the product without asking.
        assertTrue(state.back())
        assertNull(state.waitingDish)
        val dish = assertNotNull(state.editor)
        assertEquals(OwnKind.DISH, dish.kind)
        assertEquals("Борщ", dish.name)
        assertTrue(dish.searchOpen)
        assertEquals("  томатная паста  ", dish.searchQuery)

        state.openProductFromDish()
        assertNotNull(state.waitingDish)
        state.close()
        assertNull(state.waitingDish)
        assertEquals(OwnKind.DISH, assertNotNull(state.editor).kind)
    }

    @Test
    fun finishDishProductAddsThePartAndTheFocus() {
        val state = OwnFoodState()
        state.openDish(newOwnDishEditor(null, "Борщ"))
        state.showPartSearch()
        state.addPart("beef-lean-raw", "Говядина", Nutrients(1300, 208, 45, 0), listOf(FoodUnit.GRAM), "ru")
        state.showPartSearch()
        state.changePartQuery("томатная паста")
        state.openProductFromDish()
        assertNotNull(state.waitingDish)

        state.finishDishProduct("own:1", "томатная паста", Nutrients(820))
        assertNull(state.waitingDish)
        val dish = assertNotNull(state.editor)
        assertEquals(OwnKind.DISH, dish.kind)
        assertFalse(dish.searchOpen)
        assertEquals("", dish.searchQuery)
        assertEquals(2, dish.parts.size)
        assertEquals(1, dish.focusPart)
        val part = dish.parts.last()
        assertEquals("own:1", part.ref)
        assertEquals("томатная паста", part.title)
        assertEquals(Nutrients(820), part.nutrients)
        assertEquals("", part.amountText)
        assertNull(part.unit)
        assertEquals(listOf(FoodUnit.GRAM), part.units)
    }

    @Test
    fun backClosesInTheFullOrder() {
        val state = OwnFoodState()
        state.openDishEdit(savedDish, "ru")
        state.showPartSearch()
        state.changePartQuery("рис")
        state.askDelete()
        state.openRecalc(EntryCounts(sevenDays = 1, thirtyDays = 2, allTime = 3))
        state.openUnsaved()
        assertTrue(assertNotNull(state.editor).searchOpen)
        assertTrue(assertNotNull(state.editor).deleteAsk)
        assertNotNull(assertNotNull(state.editor).recalc)
        assertEquals(Recalculate.DAYS7, state.editor?.recalc?.choice)
        assertTrue(assertNotNull(state.editor).unsavedAsk)

        // Search, then the delete question, then the recalculation.
        assertTrue(state.back())
        assertFalse(assertNotNull(state.editor).searchOpen)
        assertTrue(assertNotNull(state.editor).deleteAsk)
        assertNotNull(state.editor?.recalc)
        assertTrue(state.back())
        assertFalse(assertNotNull(state.editor).deleteAsk)
        assertNotNull(state.editor?.recalc)
        assertTrue(state.back())
        assertNull(state.editor?.recalc)
        assertTrue(assertNotNull(state.editor).unsavedAsk)

        // Then the unsaved question, and the clean editor closes on the next Back.
        assertTrue(state.back())
        assertFalse(assertNotNull(state.editor).unsavedAsk)
        assertTrue(state.back())
        assertNull(state.editor)
        assertFalse(state.back())
    }

    @Test
    fun dirtyEditorAsksTheUnsavedQuestion() {
        val state = OwnFoodState()
        state.openDish(newOwnDishEditor(null, "Борщ"))
        state.changeName("Новое имя")
        assertTrue(state.back())
        assertTrue(assertNotNull(state.editor).unsavedAsk)
        state.closeUnsaved()
        state.close()
        assertNull(state.editor)
    }

    @Test
    fun changesWithoutAnEditorDoNothing() {
        val state = OwnFoodState()
        val nutrients = Nutrients(820)
        state.openProductFromDish()
        state.openProductEdit(savedProduct, "ru")
        state.openDishEdit(savedDish, "ru")
        state.productCreated("own:1", savedProduct)
        state.dishCreated("dish:1", savedDish)
        state.finishDishProduct("own:1", "томатная паста", nutrients)
        state.changeName("a")
        state.changeBrand("b")
        state.changeKcal("1")
        state.changeProtein("1")
        state.changeFat("1")
        state.changeCarbs("1")
        state.changeWeight("1")
        state.changeServings("1")
        state.stepServings(1)
        state.stepKcal(1, "ru")
        state.stepProtein(1, "ru")
        state.stepFat(1, "ru")
        state.stepCarbs(1, "ru")
        state.stepWeight(1, "ru")
        state.changePartAmount(0, "1")
        state.stepPartAmount(0, 1, "ru")
        state.selectPartUnit(0, FoodUnitKind.PIECE, "ru")
        state.clearPartFocus(0)
        state.removePart(0)
        state.showPartSearch()
        state.changePartQuery("x")
        state.closePartSearch()
        state.addPart("own:1", "Т", nutrients, listOf(FoodUnit.GRAM), "ru")
        state.showCalories()
        state.showMacros()
        state.askDelete()
        state.cancelDelete()
        state.openUnsaved()
        state.closeUnsaved()
        state.openRecalc(EntryCounts(sevenDays = 1, thirtyDays = 2, allTime = 3))
        state.selectRecalc(Recalculate.ALL)
        state.closeRecalc()
        state.close()
        state.back()

        assertNull(state.editor)
        assertNull(state.waitingDish)
        assertFalse(state.back())
    }
}
