package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodCalcStateTest {
    private val norm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0xFFC61A,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    @Test
    fun calculatorStateIsSavedAtTheEndOfFoodStateAndRestored() {
        val state = FoodState(screen = FoodScreen.SETUP)
        state.openCalc(CalcOrigin.SETUP, CalcSeed(Sex.FEMALE, "30", "168", "68"))
        assertEquals(FoodScreen.CALC, state.screen)
        state.selectCalcSource(CalcSource.HAND)
        state.changeCalcAge("31")
        state.changeCalcHeight("169,5")
        state.changeCalcWeight("69,2")
        state.changeCalcGoal("63")
        state.setCalcUpdateParams(false)
        state.selectCalcActivity(Activity.HIGH)
        state.selectCalcTempo(CalcTempo.FAST)
        state.selectCalcFormula(Formula.HARRIS)

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as List<*>
        assertTrue(values.last() is List<*>)
        val restored = assertNotNull(FoodState.Saver.restore(saved))
        assertEquals(FoodScreen.CALC, restored.screen)
        val calc = assertNotNull(restored.calc)
        assertEquals(CalcOrigin.SETUP, calc.origin)
        assertEquals(CalcSource.HAND, calc.source)
        assertEquals(Sex.FEMALE, calc.sex)
        assertEquals("31", calc.ageText)
        assertEquals("169,5", calc.heightText)
        assertEquals("69,2", calc.weightText)
        assertEquals("63", calc.goalWeightText)
        assertFalse(calc.updateParams)
        assertEquals(Activity.HIGH, calc.activity)
        assertEquals(CalcTempo.FAST, calc.tempo)
        assertEquals(Formula.HARRIS, calc.formula)

        assertTrue(restored.back())
        assertEquals(FoodScreen.SETUP, restored.screen)
        assertNull(restored.calc)
    }

    @Test
    fun appStateSaverKeepsTheCalculatorAsTheLastFoodElement() {
        val state = AppState()
        state.openFood()
        state.food.openCalc(CalcOrigin.NORM, null)
        state.food.selectCalcSource(CalcSource.HAND)
        state.food.changeCalcAge("17")
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as List<*>
        val foodValues = values[values.lastIndex - 1] as List<*>
        assertTrue(foodValues.last() is List<*>)
        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.Food, restored.screen)
        assertEquals(state.food.calc, restored.food.calc)
        assertEquals(FoodScreen.CALC, restored.food.screen)
    }

    @Test
    fun backFromCalculatorReturnsToItsOriginWithoutApplying() {
        val state = FoodState(screen = FoodScreen.NORM).apply {
            openNormEdit(norm, NormOrigin.SETTINGS)
            openCalc(CalcOrigin.NORM, null)
            selectCalcSource(CalcSource.HAND)
            changeCalcWeight("90")
        }
        assertEquals(FoodScreen.CALC, state.screen)
        assertTrue(state.back())
        assertEquals(FoodScreen.NORM, state.screen)
        assertNull(state.calc)
        val editor = assertNotNull(state.normUi.editor)
        assertEquals("140", editor.proteinText)
        assertEquals("70", editor.fatText)
        assertEquals("230", editor.carbsText)
        assertFalse(normEditorDirty(editor))
    }

    @Test
    fun applyFromSetupOpensANewNormWithCalculatedMacros() {
        val state = FoodState(screen = FoodScreen.SETUP)
        state.openCalc(CalcOrigin.SETUP, CalcSeed(Sex.FEMALE, "30", "168", "68"))
        state.applyCalc(Macros(122, 61, 96), "ml1", firstNorm = true, usedColors = emptyList())
        assertNull(state.calc)
        assertEquals(FoodScreen.NORM, state.screen)
        val editor = assertNotNull(state.normUi.editor)
        assertNull(editor.editId)
        assertEquals(NormOrigin.SETUP, editor.origin)
        assertEquals("122", editor.proteinText)
        assertEquals("61", editor.fatText)
        assertEquals("96", editor.carbsText)
        assertEquals("ml1", editor.mealListId)
        assertEquals(NormDays.EveryDay, editor.days)
        assertEquals(NORM_COLORS.first(), editor.color)
        assertTrue(normEditorDirty(editor))
    }

    @Test
    fun applyFromNormScreenFillsTheOpenEditor() {
        val state = FoodState(screen = FoodScreen.SETTINGS)
        state.openNormEdit(norm, NormOrigin.SETTINGS)
        state.openCalc(CalcOrigin.NORM, null)
        state.applyCalc(Macros(122, 61, 96), "ml2", firstNorm = false, usedColors = listOf(0xFFC61A))
        assertNull(state.calc)
        assertEquals(FoodScreen.NORM, state.screen)
        val editor = assertNotNull(state.normUi.editor)
        assertEquals("n1", editor.editId)
        assertEquals("Обычная", editor.name)
        assertEquals("122", editor.proteinText)
        assertEquals("61", editor.fatText)
        assertEquals("96", editor.carbsText)
        assertEquals(0xFFC61A, editor.color)
        assertEquals("ml1", editor.mealListId)
        assertTrue(normEditorDirty(editor))
    }

    @Test
    fun switchingToHandDropsKatchAndFieldsStayEmptyWhenCleared() {
        val state = FoodState(screen = FoodScreen.SETUP)
        state.openCalc(CalcOrigin.SETUP, CalcSeed(Sex.MALE, "40", "180", "90"))
        assertEquals(CalcSource.PARAMS, assertNotNull(state.calc).source)
        assertEquals("40", assertNotNull(state.calc).ageText)
        state.selectCalcFormula(Formula.KATCH)
        assertEquals(Formula.KATCH, assertNotNull(state.calc).formula)
        state.selectCalcSource(CalcSource.HAND)
        assertEquals(CalcSource.HAND, assertNotNull(state.calc).source)
        assertEquals(Formula.MIFFLIN, assertNotNull(state.calc).formula)
        state.changeCalcGoal("")
        assertEquals("", assertNotNull(state.calc).goalWeightText)
        state.stepCalcGoal(1, "ru", "90")
        assertEquals("91", assertNotNull(state.calc).goalWeightText)
        state.changeCalcAge("")
        state.stepCalcAge(-1)
        assertEquals("30", assertNotNull(state.calc).ageText)
        assertEquals("", cleanCalcInt("abc"))
        state.selectCalcSex(Sex.MALE)
        assertEquals(Sex.MALE, assertNotNull(state.calc).sex)
    }

    @Test
    fun unknownSexStaysUnselectedAndIsSavedAsEmpty() {
        val state = FoodState(screen = FoodScreen.SETUP)
        state.openCalc(CalcOrigin.SETUP, CalcSeed(ageText = "30", heightText = "168", weightText = "68"))
        assertNull(assertNotNull(state.calc).sex)
        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as List<*>
        val calcValues = values[21] as List<*>
        assertEquals("", calcValues[2])
        val restored = assertNotNull(FoodState.Saver.restore(saved))
        assertNull(assertNotNull(restored.calc).sex)
    }
}
