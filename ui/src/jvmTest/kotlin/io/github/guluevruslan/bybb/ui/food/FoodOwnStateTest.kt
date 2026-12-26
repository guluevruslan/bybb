package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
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
        portion = 2000,
    )

    private val savedDish = Dish(
        id = "dish:1",
        name = "Плов",
        totalWeight = null,
        portion = 3000,
        parts = listOf(
            DishPart("egg-boiled", "Яйцо варёное", 500, Nutrients(1550, 126, 106, 11)),
        ),
    )

    @Test
    fun newProductFromMealClosesBackWithoutAskingUntilEdited() {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.openAdd(today, "Завтрак")
        state.changeAddQuery("")
        state.openOwnProduct(state.addTarget, plain = false, name = state.addQuery.trim())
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
        state.openOwnProduct(state.addTarget, plain = true, name = state.addQuery.trim())
        val prefilled = assertNotNull(state.own)
        assertEquals("Творог", prefilled.name)
        assertTrue(prefilled.plain)
        assertTrue(ownDirty(prefilled))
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
        state.openOwnProduct(null, plain = false, name = "")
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
        state.changeOwnPortion("200")
        state.stepOwnPortion(1, "ru")
        assertEquals("201", state.own?.portionText)
        state.stepOwnPortion(-1, "ru")
        assertEquals("200", state.own?.portionText)

        state.setOwnPlain()
        assertFalse(assertNotNull(state.own).plain)
        state.changeOwnKcal("51")
        state.stepOwnKcal(1, "ru")
        assertEquals("52", state.own?.kcalText)
    }

    @Test
    fun plainProductSwitchesToFullForm() {
        val state = FoodState()
        state.openOwnProduct(null, plain = true, name = "Кефир")
        state.changeOwnKcal("51")
        state.setOwnPlain()
        val editor = assertNotNull(state.own)
        assertFalse(editor.plain)
        assertEquals("51", editor.kcalText)
        assertEquals("", editor.proteinText)
        // The switch works only once and only for a product.
        state.setOwnPlain()
        assertFalse(assertNotNull(state.own).plain)
        state.closeOwn()
        state.openOwnDish(null, "Плов")
        state.setOwnPlain()
        assertEquals(OwnKind.DISH, assertNotNull(state.own).kind)
    }

    @Test
    fun dishPartsAllowRepeatsAndRemoveOneByOne() {
        val state = FoodState()
        state.openOwnDish(null, "Плов")
        assertTrue(state.own?.parts?.isEmpty() == true)
        // Adding needs the search sheet to be open.
        state.addOwnPart("own:1", "Творог домашний", Nutrients(1490, 140, 90, 30), 2000, "ru")
        assertTrue(state.own?.parts?.isEmpty() == true)

        state.showOwnPartSearch()
        assertTrue(assertNotNull(state.own).searchOpen)
        state.changeOwnPartQuery("творог")
        assertEquals("творог", state.own?.searchQuery)
        state.addOwnPart("own:1", "Творог домашний", Nutrients(1490, 140, 90, 30), 2000, "ru")
        var editor = assertNotNull(state.own)
        assertFalse(editor.searchOpen)
        assertEquals("", editor.searchQuery)
        assertEquals(1, editor.parts.size)
        assertEquals("200", editor.parts[0].amountText)
        assertEquals("Творог домашний", editor.parts[0].title)

        state.showOwnPartSearch()
        state.addOwnPart("own:1", "Творог домашний", Nutrients(1490, 140, 90, 30), 2000, "ru")
        editor = assertNotNull(state.own)
        assertEquals(2, editor.parts.size)
        assertEquals(listOf("200", "200"), editor.parts.map { it.amountText })

        state.stepOwnPartAmount(0, 1, "ru")
        assertEquals(listOf("201", "200"), state.own?.parts?.map { it.amountText })
        state.changeOwnPartAmount(1, "300")
        assertEquals(listOf("201", "300"), state.own?.parts?.map { it.amountText })

        // The weight starts from the sum of the parts and can be stepped or typed.
        state.stepOwnWeight(1, "ru")
        assertEquals("502", state.own?.weightText)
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
        state.openOwnProduct(null, false, "Новый")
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
        state.openOwnProduct(null, false, "Кекс")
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
    fun saverKeepsDishEditorWithPartsAndSearch() {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.openAdd(today, "Завтрак")
        state.openOwnDish(state.addTarget, "Плов")
        state.showOwnPartSearch()
        state.addOwnPart("egg-boiled", "Яйцо варёное", Nutrients(1550, 126, 106, 11), 500, "ru")
        state.showOwnPartSearch()
        state.addOwnPart("egg-boiled", "Яйцо варёное", Nutrients(1550, 126, 106, 11), 500, "ru")
        state.changeOwnPartAmount(0, "100")
        state.changeOwnWeight("500")
        state.changeOwnPortion("150")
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
        assertEquals(listOf("100", "50"), editor.parts.map { it.amountText })
        assertEquals("500", editor.weightText)
        assertEquals("150", editor.portionText)
        assertTrue(editor.searchOpen)
        assertEquals("рис", editor.searchQuery)
    }

    @Test
    fun appStateSaverKeepsFoodOwnEditorInTheLastElement() {
        val state = AppState()
        state.openFood()
        state.food.openOwnProductEdit(savedProduct, "ru")
        state.food.changeOwnProtein("17")
        state.food.openOwnUnsaved()

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as List<*>
        val foodValues = values[values.lastIndex - 1] as List<*>
        assertTrue(foodValues.last() is List<*>)

        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.Food, restored.screen)
        assertEquals(state.food.own, restored.food.own)
        assertTrue(assertNotNull(restored.food.own).unsavedAsk)
    }
}
