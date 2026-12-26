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

    private fun eggSheet(language: String = "ru"): AmountSheet = newAmountSheet(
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
    fun addQueryAmountAndNumbersAreSaved(): Unit {
        val state = FoodState()
        state.openAdd(today, "Завтрак")
        state.changeAddQuery("яйцо")
        val sheet = eggSheet()
        state.showAmount(sheet)
        state.changeAmountText("2,5")
        state.stepAmount(1, "ru")
        state.selectAmountUnit(FoodUnitKind.GRAM, "ru")

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(FoodAddTarget(today, "Завтрак"), restored.addTarget)
        assertEquals("яйцо", restored.addQuery)
        val amount = assertNotNull(restored.amount)
        assertEquals(sheet.entryId, amount.entryId)
        assertEquals(today, amount.day)
        assertEquals("Завтрак", amount.meal)
        assertEquals("egg-boiled", amount.ref)
        assertEquals("Яйцо", amount.name)
        assertEquals("варёное", amount.state)
        assertEquals(sheet.nutrients, amount.nutrients)
        assertNull(amount.totals)
        assertEquals(sheet.units, amount.units)
        assertEquals(FoodUnitKind.GRAM, amount.unitKind)
        assertTrue(amount.countText.isNotEmpty())
        assertFalse(restored.saving)
    }

    @Test
    fun oldAmountSheetWithOldUnitRestoresWithoutCrash(): Unit {
        val state = FoodState()
        state.openAdd(today, "Завтрак")
        state.showAmount(eggSheet())
        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved as? List<*>).toMutableList()
        values[17] = arrayListOf(
            "",
            today.toString(),
            "Завтрак",
            "egg-boiled",
            "Яйцо",
            "варёное",
            1550,
            126,
            106,
            11,
            -1,
            -1,
            -1,
            -1,
            arrayListOf("PORTION:600", "GRAM:10"),
            "PORTION",
            "1",
        )
        val restored = assertNotNull(FoodState.Saver.restore(values))
        // Either grams with the same weight or a closed sheet is fine; it never crashes.
        val amount = restored.amount
        if (amount != null) {
            assertEquals(FoodUnitKind.GRAM, amount.unitKind)
            assertEquals(600, amount.amount())
        }
    }

    @Test
    fun numbersSheetIsSavedAndRestored(): Unit {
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
    fun backClosesAmountThenNumbersThenAddScreen(): Unit {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.openAdd(today, "Обед")
        state.showAmount(eggSheet())
        assertTrue(state.back())
        assertNull(state.amount)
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
    fun openingAddResetsInputAndClosingClearsEverything(): Unit {
        val state = FoodState(screen = FoodScreen.DIARY)
        state.openAdd(today, "Завтрак")
        state.changeAddQuery("рис")
        state.showAmount(eggSheet())
        state.openNumbers(today, "Завтрак")

        state.openAdd(today, "Обед")
        assertEquals("", state.addQuery)
        assertNull(state.amount)
        assertNull(state.numbers)
        assertEquals(FoodAddTarget(today, "Обед"), state.addTarget)

        state.changeAddQuery("x".repeat(100))
        assertEquals(60, state.addQuery.length)

        state.closeAdd()
        assertNull(state.addTarget)
        assertEquals("", state.addQuery)
    }

    @Test
    fun stalePartFlagsAreSavedAndRestored(): Unit {
        val state = FoodState()
        state.openAdd(today, "Завтрак")
        state.showAmount(
            eggSheet().copy(
                dishServings = 8,
                stalePart = true,
                stalePartWeighted = false,
            ),
        )
        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        val amount = assertNotNull(restored.amount)
        assertEquals(8, amount.dishServings)
        assertTrue(amount.stalePart)
        assertFalse(amount.stalePartWeighted)
    }

    @Test
    fun amountTextKeepsDigitsAndOneSeparator(): Unit {
        val state = FoodState()
        state.openAdd(today, "Завтрак")
        state.showAmount(eggSheet())
        state.selectAmountUnit(FoodUnitKind.PIECE, "ru")
        state.changeAmountText("a2,5.3")
        assertEquals("2,53", state.amount?.countText)
        state.changeAmountText("2,5")
        assertEquals(250, state.amount?.parsedCount())
        assertEquals(1250, state.amount?.amount())
        state.changeAmountText("")
        assertNull(state.amount?.amount())
    }
}
