package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.Formula
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CalcEditingTest {
    @Test
    fun changesWithoutAUiDoNothing() {
        val state = CalcEditing()
        state.selectSource(CalcSource.HAND)
        state.selectSex(Sex.MALE)
        state.changeAge("30")
        state.changeHeight("170")
        state.changeWeight("70")
        state.changeGoal("65")
        state.stepAge(1)
        state.stepHeight(1, "ru")
        state.stepWeight(1, "ru")
        state.stepGoal(1, "ru", "70")
        state.setUpdateParams(false)
        state.selectActivity(Activity.HIGH)
        state.selectTempo(CalcTempo.FAST)
        state.selectFormula(Formula.KATCH)
        state.close()

        assertNull(state.ui)
    }

    @Test
    fun openReplacesTheUiAndCloseClearsIt() {
        val state = CalcEditing()
        val first = CalcUi(origin = CalcOrigin.SETUP)
        val second = CalcUi(origin = CalcOrigin.NORM)
        state.open(first)
        assertEquals(first, state.ui)
        state.open(second)
        assertEquals(second, state.ui)
        state.close()
        assertNull(state.ui)
    }

    @Test
    fun sourceHandReplacesKatchWithMifflin() {
        val state = CalcEditing(CalcUi(origin = CalcOrigin.SETUP, formula = Formula.KATCH))
        state.selectSource(CalcSource.HAND)
        val hand = assertNotNull(state.ui)
        assertEquals(CalcSource.HAND, hand.source)
        assertEquals(Formula.MIFFLIN, hand.formula)

        state.selectFormula(Formula.KATCH)
        state.selectSource(CalcSource.PARAMS)
        assertEquals(Formula.KATCH, assertNotNull(state.ui).formula)
        state.selectSource(CalcSource.HAND)
        assertEquals(Formula.MIFFLIN, assertNotNull(state.ui).formula)
    }
}
