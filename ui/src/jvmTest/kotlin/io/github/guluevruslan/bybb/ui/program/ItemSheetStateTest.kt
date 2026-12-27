package io.github.guluevruslan.bybb.ui.program

import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ItemSheetStateTest {
    private fun draft(exerciseId: String = "row") = ItemDraft(exerciseId, ItemKind.WEIGHT)

    @Test
    fun changeIgnoredWithoutSheetAndForAnotherExercise() {
        val state = ItemSheetState()
        val first = draft()
        state.change(first)
        assertNull(state.draft)

        state.open(first, isNew = true)
        state.change(first.copy(exerciseId = "squat").withRest(60))
        assertEquals(first, state.draft)

        val changed = first.withRest(60)
        state.change(changed)
        assertEquals(changed, state.draft)
        assertTrue(state.isNew)
    }

    @Test
    fun takeKeepsTheSheetWhenDraftCannotBeSaved() {
        val invalid = draft().withOwnStep("1,")
        assertFalse(invalid.canSave)
        val state = ItemSheetState(draft = invalid, isNew = true, restOpen = true)

        assertNull(state.take())
        assertEquals(invalid, state.draft)
        assertTrue(state.isNew)
        assertTrue(state.restOpen)

        val valid = draft()
        state.open(valid, isNew = true)
        assertEquals(valid, state.take())
        assertNull(state.draft)
        assertFalse(state.isNew)
        assertFalse(state.restOpen)
    }

    @Test
    fun openResetsRestQuestion() {
        val state = ItemSheetState(draft = draft(), restOpen = true)
        val next = draft("squat")
        state.open(next, isNew = false)
        assertEquals(next, state.draft)
        assertFalse(state.isNew)
        assertFalse(state.restOpen)
    }

    @Test
    fun closeResetsAll() {
        val state = ItemSheetState(draft = draft(), isNew = true, restOpen = true)
        state.close()
        assertNull(state.draft)
        assertFalse(state.isNew)
        assertFalse(state.restOpen)
    }

    @Test
    fun restQuestionOpensAndCloses() {
        val state = ItemSheetState()
        state.openRest()
        assertTrue(state.restOpen)
        state.closeRest()
        assertFalse(state.restOpen)
    }
}
