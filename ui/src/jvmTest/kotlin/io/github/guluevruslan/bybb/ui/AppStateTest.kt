package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.color.ProgramColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AppStateTest {
    @Test
    fun startsOnHomeAndBackDoesNothing() {
        val state = AppState()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
    }

    @Test
    fun openNewProgramPushesScreenWithEmptyDraft() {
        val state = AppState()
        state.name = "Old"
        state.color = ProgramColor.MAIN[2]
        state.colorSheet = true

        state.openNewProgram()

        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.canGoBack)
        assertEquals("", state.name)
        assertEquals(ProgramColor.MAIN.first(), state.color)
        assertFalse(state.colorSheet)
    }

    @Test
    fun everyOpenStartsWithAnEmptyDraft() {
        val state = AppState()
        state.openNewProgram()
        state.name = "Legs"
        state.color = ProgramColor.MAIN[3]
        state.back()
        assertEquals(AppScreen.Home, state.screen)

        state.openNewProgram()

        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals("", state.name)
        assertEquals(ProgramColor.MAIN.first(), state.color)
        assertFalse(state.colorSheet)
    }

    @Test
    fun backClosesColorSheetFirstThenLeavesScreen() {
        val state = AppState()
        state.openNewProgram()
        state.colorSheet = true

        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.canGoBack)
        assertFalse(state.colorSheet)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun openNewProgramTwiceKeepsOneFormAndDraftId() {
        val state = AppState()
        state.openNewProgram()
        val draftId = state.draftId
        state.name = "Ноги"

        state.openNewProgram()

        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(draftId, state.draftId)
        assertEquals("Ноги", state.name)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun finishNewProgramClosesOnlyItsOwnDraft() {
        val state = AppState()
        state.openNewProgram()
        val firstDraftId = state.draftId
        state.back()

        state.openNewProgram()
        val secondDraftId = state.draftId
        assertTrue(secondDraftId != firstDraftId)
        state.colorSheet = true

        // A stale completion does nothing, not even closing the sheet.
        state.finishNewProgram(firstDraftId)
        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.colorSheet)

        state.finishNewProgram(secondDraftId)
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertFalse(state.colorSheet)

        // On Home any completion is ignored.
        state.finishNewProgram(secondDraftId)
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun saverKeepsDraftId() {
        val state = AppState()
        state.openNewProgram()
        val draftId = state.draftId

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(draftId, restored.draftId)
        restored.finishNewProgram(draftId)
        assertEquals(AppScreen.Home, restored.screen)
    }

    @Test
    fun saverKeepsScreenDraftAndColorSheet() {
        val state = AppState()
        state.openNewProgram()
        state.name = "Ноги"
        state.color = ProgramColor.MAIN[4]
        state.colorSheet = true

        val saved = save(state)
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))

        assertEquals(AppScreen.NewProgram, restored.screen)
        assertTrue(restored.canGoBack)
        assertEquals("Ноги", restored.name)
        assertEquals(ProgramColor.MAIN[4], restored.color)
        assertTrue(restored.colorSheet)

        restored.back()
        assertEquals(AppScreen.NewProgram, restored.screen)
        assertFalse(restored.colorSheet)
        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
    }

    @Test
    fun saverKeepsHomeScreen() {
        val state = AppState()
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.Home, restored.screen)
        assertFalse(restored.canGoBack)
        assertEquals("", restored.name)
        assertEquals(ProgramColor.MAIN.first(), restored.color)
        assertFalse(restored.colorSheet)
    }

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }
}
