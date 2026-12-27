package io.github.guluevruslan.bybb.ui.card

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CardStateTest {
    @Test
    fun openNoteWithoutIdDoesNothing() {
        val state = CardState()
        state.openNote("Text")
        assertFalse(state.noteOpen)
        assertEquals("", state.noteDraft)
        assertNull(state.noteExerciseId)
    }

    @Test
    fun closeNoteKeepsDraftAndExerciseId() {
        val state = CardState(id = "row")
        state.openNote("Old")
        assertTrue(state.noteOpen)
        assertEquals("Old", state.noteDraft)
        assertEquals("row", state.noteExerciseId)

        state.closeNote()
        assertFalse(state.noteOpen)
        assertEquals("Old", state.noteDraft)
        assertEquals("row", state.noteExerciseId)
    }

    @Test
    fun openResetsNote() {
        val state = CardState(id = "row", fromSheet = true)
        state.openNote("Old")
        state.changeNote("Changed")
        state.open("squat", fromSheet = false)

        assertEquals("squat", state.id)
        assertFalse(state.fromSheet)
        assertFalse(state.noteOpen)
        assertEquals("", state.noteDraft)
        assertNull(state.noteExerciseId)
    }

    @Test
    fun closeResetsAll() {
        val state = CardState(
            id = "row",
            fromSheet = true,
            noteOpen = true,
            noteDraft = "Old",
            noteExerciseId = "row",
        )
        state.close()
        assertNull(state.id)
        assertFalse(state.fromSheet)
        assertFalse(state.noteOpen)
        assertEquals("", state.noteDraft)
        assertNull(state.noteExerciseId)
    }

    @Test
    fun changeNoteUpdatesDraft() {
        val state = CardState(id = "row")
        state.openNote("Old")
        state.changeNote("Typed")
        assertEquals("Typed", state.noteDraft)
        assertTrue(state.noteOpen)
    }
}
