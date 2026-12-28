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
    fun calculatorStateIsSavedInFoodStateAndRestored() {
        val state = FoodState(screen = FoodScreen.SETUP)
        state.openCalc(CalcOrigin.SETUP, CalcSeed(Sex.FEMALE, "30", "168", "68"))
        assertEquals(FoodScreen.CALC, state.screen)
        state.calc.selectSource(CalcSource.HAND)
        state.calc.changeAge("31")
        state.calc.changeHeight("169,5")
        state.calc.changeWeight("69,2")
        state.calc.changeGoal("63")
        state.calc.setUpdateParams(false)
        state.calc.selectActivity(Activity.HIGH)
        state.calc.selectTempo(CalcTempo.FAST)
        state.calc.selectFormula(Formula.HARRIS)

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as Map<*, *>
        assertTrue(values["calc"] is Map<*, *>)
        val restored = assertNotNull(FoodState.Saver.restore(saved))
        assertEquals(FoodScreen.CALC, restored.screen)
        val calc = assertNotNull(restored.calc.ui)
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
        assertNull(restored.calc.ui)
    }

    @Test
    fun appStateSaverKeepsTheCalculator() {
        val state = AppState()
        state.openFood()
        state.food.openCalc(CalcOrigin.NORM, null)
        state.food.calc.selectSource(CalcSource.HAND)
        state.food.calc.changeAge("17")
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as Map<*, *>
        val foodValues = values["food"] as Map<*, *>
        assertTrue(foodValues["calc"] is Map<*, *>)
        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.Food, restored.screen)
        assertEquals(state.food.calc.ui, restored.food.calc.ui)
        assertEquals(FoodScreen.CALC, restored.food.screen)
    }

    @Test
    fun backFromCalculatorReturnsToItsOriginWithoutApplying() {
        val state = FoodState(screen = FoodScreen.NORM).apply {
            openNormEdit(this@FoodCalcStateTest.norm, NormOrigin.SETTINGS)
            openCalc(CalcOrigin.NORM, null)
            calc.selectSource(CalcSource.HAND)
            calc.changeWeight("90")
        }
        assertEquals(FoodScreen.CALC, state.screen)
        assertTrue(state.back())
        assertEquals(FoodScreen.NORM, state.screen)
        assertNull(state.calc.ui)
        val editor = assertNotNull(state.norm.editor)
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
        assertNull(state.calc.ui)
        assertEquals(FoodScreen.NORM, state.screen)
        val editor = assertNotNull(state.norm.editor)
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
        assertNull(state.calc.ui)
        assertEquals(FoodScreen.NORM, state.screen)
        val editor = assertNotNull(state.norm.editor)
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
        assertEquals(CalcSource.PARAMS, assertNotNull(state.calc.ui).source)
        assertEquals("40", assertNotNull(state.calc.ui).ageText)
        state.calc.selectFormula(Formula.KATCH)
        assertEquals(Formula.KATCH, assertNotNull(state.calc.ui).formula)
        state.calc.selectSource(CalcSource.HAND)
        assertEquals(CalcSource.HAND, assertNotNull(state.calc.ui).source)
        assertEquals(Formula.MIFFLIN, assertNotNull(state.calc.ui).formula)
        state.calc.changeGoal("")
        assertEquals("", assertNotNull(state.calc.ui).goalWeightText)
        state.calc.stepGoal(1, "ru", "90")
        assertEquals("91", assertNotNull(state.calc.ui).goalWeightText)
        state.calc.changeAge("")
        state.calc.stepAge(-1)
        assertEquals("30", assertNotNull(state.calc.ui).ageText)
        assertEquals("", cleanCalcInt("abc"))
        state.calc.selectSex(Sex.MALE)
        assertEquals(Sex.MALE, assertNotNull(state.calc.ui).sex)
    }

    @Test
    fun unknownSexStaysUnselectedAndIsNotSaved() {
        val state = FoodState(screen = FoodScreen.SETUP)
        state.openCalc(CalcOrigin.SETUP, CalcSeed(ageText = "30", heightText = "168", weightText = "68"))
        assertNull(assertNotNull(state.calc.ui).sex)
        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val foodValues = assertNotNull(saved) as Map<*, *>
        val calcValues = assertNotNull(foodValues["calc"] as? Map<*, *>)
        assertNull(calcValues["sex"])
        val restored = assertNotNull(FoodState.Saver.restore(saved))
        assertNull(assertNotNull(restored.calc.ui).sex)
    }

    @Test
    fun bodyFatFieldSeparatorAndKatchSurviveSave() {
        val state = FoodState(screen = FoodScreen.SETUP)
        state.openCalc(
            CalcOrigin.SETUP,
            CalcSeed(Sex.FEMALE, "30", "168", "68", "25"),
        )
        val opened = assertNotNull(state.calc.ui)
        assertEquals("25", opened.bodyFatText)
        state.calc.selectSource(CalcSource.HAND)
        assertEquals(Formula.MIFFLIN, assertNotNull(state.calc.ui).formula)
        state.calc.selectFormula(Formula.KATCH)
        state.calc.changeBodyFat("25,5", "ru")
        assertEquals("25,5", assertNotNull(state.calc.ui).bodyFatText)
        state.calc.stepBodyFat(1, "ru")
        assertEquals("26,5", assertNotNull(state.calc.ui).bodyFatText)
        state.calc.changeWeight("82.7", "ru")
        assertEquals("82,7", assertNotNull(state.calc.ui).weightText)
        state.calc.changeWeight("82,7", "en")
        assertEquals("82.7", assertNotNull(state.calc.ui).weightText)

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        val calc = assertNotNull(restored.calc.ui)
        assertEquals("26,5", calc.bodyFatText)
        assertEquals("82.7", calc.weightText)
        assertEquals(Formula.KATCH, calc.formula)
        assertEquals(CalcSource.HAND, calc.source)
    }
}
