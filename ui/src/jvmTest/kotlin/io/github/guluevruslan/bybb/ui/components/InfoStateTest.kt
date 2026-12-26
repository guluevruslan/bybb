package io.github.guluevruslan.bybb.ui.components

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.food.CalcOrigin
import io.github.guluevruslan.bybb.ui.food.CalcSeed
import io.github.guluevruslan.bybb.ui.food.FoodScreen
import io.github.guluevruslan.bybb.ui.food.FoodState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InfoStateTest {
    @Test
    fun openCloseAndBackClosesOnlyTheSheet() {
        val state = AppState()
        state.openNewProgram()
        state.openInfo(InfoTopic.PACE)
        assertEquals(InfoTopic.PACE, state.info)
        assertTrue(state.canGoBack)

        // A double tap keeps the same single value.
        state.openInfo(InfoTopic.PACE)
        assertEquals(InfoTopic.PACE, state.info)

        state.back()
        assertNull(state.info)
        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.canGoBack)

        state.openInfo(InfoTopic.FORMULA)
        state.closeInfo()
        assertNull(state.info)
        assertEquals(AppScreen.NewProgram, state.screen)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.info)
    }

    @Test
    fun saverKeepsInfoAtTheEndAndRestoresIt() {
        val state = AppState()
        state.openFood()
        state.food = FoodState(screen = FoodScreen.SETUP).apply {
            openCalc(CalcOrigin.SETUP, CalcSeed())
        }
        state.openInfo(InfoTopic.FORMULA)

        val saved = assertNotNull(save(state)) as List<*>
        assertEquals("FORMULA", saved.last())

        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(InfoTopic.FORMULA, restored.info)
        assertEquals(AppScreen.Food, restored.screen)
        assertEquals(FoodScreen.CALC, restored.food.screen)
        assertNotNull(restored.food.calc)

        restored.back()
        assertNull(restored.info)
        assertEquals(AppScreen.Food, restored.screen)
        assertEquals(FoodScreen.CALC, restored.food.screen)
    }

    @Test
    fun olderSavedListRestoresWithoutInfoAndKeepsFood() {
        val state = AppState()
        state.openFood()
        state.food = FoodState(screen = FoodScreen.SETUP).apply {
            openCalc(CalcOrigin.SETUP, CalcSeed())
        }
        state.openInfo(InfoTopic.ACTIVITY)

        val saved = assertNotNull(save(state)) as List<*>
        val older = assertNotNull(AppState.Saver.restore(saved.dropLast(1)))

        assertNull(older.info)
        assertEquals(AppScreen.Food, older.screen)
        assertEquals(FoodScreen.CALC, older.food.screen)
        assertNotNull(older.food.calc)
    }

    @Test
    fun leavingTheScreenClearsInfo() {
        val state = AppState()
        state.openFood()
        state.openInfo(InfoTopic.PACE)
        state.goHome()
        assertNull(state.info)
        assertEquals(AppScreen.Home, state.screen)

        val program = AppState()
        program.openProgram("p1")
        program.openInfo(InfoTopic.FORMULA)
        program.leaveProgram("p1")
        assertNull(program.info)
        assertEquals(AppScreen.Home, program.screen)
    }

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }
}
