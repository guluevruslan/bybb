package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Nutrients
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class FoodAddStateTest {
    private val today = LocalDate(2026, 12, 24)

    private fun eggSheet(language: String = "ru"): PortionSheet = newPortionSheet(
        day = today,
        meal = "Завтрак",
        ref = "egg-boiled",
        name = "Яйцо",
        state = "варёное",
        nutrients = Nutrients(1550, 126, 106, 11),
        units = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM),
        amount = 1000,
        language = language,
    )

    @Test
    fun addQueryPortionAndNumbersAreSaved() {
        val state = FoodState()
        state.openAdd(today, "Завтрак")
        state.changeAddQuery("яйцо")
        val sheet = eggSheet()
        state.showPortion(sheet)
        state.changePortionText("2,5")
        state.stepPortion(1, "ru")
        state.selectPortionUnit(FoodUnitKind.GRAM, "ru")

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(FoodAddTarget(today, "Завтрак"), restored.addTarget)
        assertEquals("яйцо", restored.addQuery)
        val portion = assertNotNull(restored.portion)
        assertEquals(sheet.entryId, portion.entryId)
        assertEquals(today, portion.day)
        assertEquals("Завтрак", portion.meal)
        assertEquals("egg-boiled", portion.ref)
        assertEquals("Яйцо", portion.name)
        assertEquals("варёное", portion.state)
        assertEquals(sheet.nutrients, portion.nutrients)
        assertNull(portion.totals)
        assertEquals(sheet.units, portion.units)
        assertEquals(FoodUnitKind.GRAM, portion.unitKind)
        assertTrue(portion.countText.isNotEmpty())
        assertFalse(restored.saving)
    }

    @Test
    fun numbersSheetIsSavedAndRestored() {
        val state = FoodState()
        state.openAdd(today, "Обед")
        state.openNumbers(today, "Обед")
        state.changeNumbersName("Омлет")
        state.changeNumbersProtein("20")
        state.changeNumbersFat("10,5")
        state.changeNumbersCarbs("30")
        state.stepNumbersProtein(1, "ru")

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        val numbers = assertNotNull(restored.numbers)
        assertEquals(today, numbers.day)
        assertEquals("Обед", numbers.meal)
        assertEquals("Омлет", numbers.name)
        assertEquals("21", numbers.protein)
        assertEquals("10,5", numbers.fat)
        assertEquals("30", numbers.carbs)
    }

    @Test
    fun backClosesPortionThenNumbersThenAddScreen() {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.openAdd(today, "Обед")
        state.showPortion(eggSheet())
        assertTrue(state.back())
        assertNull(state.portion)
        assertEquals(FoodAddTarget(today, "Обед"), state.addTarget)

        state.openNumbers(today, "Обед")
        assertTrue(state.back())
        assertNull(state.numbers)
        assertEquals(FoodAddTarget(today, "Обед"), state.addTarget)

        assertTrue(state.back())
        assertNull(state.addTarget)
        assertEquals(FoodScreen.DIARY, state.screen)
        assertFalse(state.back())
    }

    @Test
    fun openingAddResetsInputAndClosingClearsEverything() {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.openAdd(today, "Завтрак")
        state.changeAddQuery("рис")
        state.showPortion(eggSheet())
        state.openNumbers(today, "Завтрак")

        state.openAdd(today, "Обед")
        assertEquals("", state.addQuery)
        assertNull(state.portion)
        assertNull(state.numbers)
        assertEquals(FoodAddTarget(today, "Обед"), state.addTarget)

        state.changeAddQuery("x".repeat(100))
        assertEquals(60, state.addQuery.length)

        state.closeAdd()
        assertNull(state.addTarget)
        assertEquals("", state.addQuery)
    }

    @Test
    fun portionTextKeepsDigitsAndOneSeparator() {
        val state = FoodState()
        state.openAdd(today, "Завтрак")
        state.showPortion(eggSheet())
        state.changePortionText("a2,5.3")
        assertEquals("2,53", state.portion?.countText)
        state.changePortionText("2,5")
        assertEquals(250, state.portion?.parsedCount())
        assertEquals(1250, state.portion?.amount())
        state.changePortionText("")
        assertNull(state.portion?.amount())
    }
}
