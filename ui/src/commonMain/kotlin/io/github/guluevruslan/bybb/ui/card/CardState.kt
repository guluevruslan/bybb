package io.github.guluevruslan.bybb.ui.card

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The state of the exercise card: the open exercise, where it was opened from,
 * and its note sheet. It holds values only; the stack of screens stays in AppState.
 */
@Stable
class CardState(
    id: String? = null,
    fromSheet: Boolean = false,
    noteOpen: Boolean = false,
    noteDraft: String = "",
    noteExerciseId: String? = null,
) {
    var id: String? by mutableStateOf(id)
        private set

    var fromSheet: Boolean by mutableStateOf(fromSheet)
        private set

    var noteOpen: Boolean by mutableStateOf(noteOpen)
        private set

    var noteDraft: String by mutableStateOf(noteDraft)
        private set

    var noteExerciseId: String? by mutableStateOf(noteExerciseId)
        private set

    /** Opens the card of [id] and drops the note of a previous card. */
    fun open(id: String, fromSheet: Boolean) {
        this.id = id
        this.fromSheet = fromSheet
        resetNote()
    }

    /** Opens the note sheet with [note]; nothing happens without a card exercise. */
    fun openNote(note: String) {
        val id = id ?: return
        noteExerciseId = id
        noteDraft = note
        noteOpen = true
    }

    fun changeNote(text: String) {
        noteDraft = text
    }

    /** Hides the note sheet; the draft and the exercise id stay for the save effect. */
    fun closeNote() {
        noteOpen = false
    }

    fun close() {
        id = null
        fromSheet = false
        resetNote()
    }

    private fun resetNote() {
        noteOpen = false
        noteDraft = ""
        noteExerciseId = null
    }
}
