package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.ui.item.ItemDraft

/**
 * The state of the exercise sheet: its draft, whether the exercise is new for the
 * program, and the rest time question. It holds values only; the stack of screens
 * stays in AppState.
 */
@Stable
class ItemSheetState(
    draft: ItemDraft? = null,
    isNew: Boolean = false,
    restOpen: Boolean = false,
) {
    var draft: ItemDraft? by mutableStateOf(draft)
        private set

    var isNew: Boolean by mutableStateOf(isNew)
        private set

    var restOpen: Boolean by mutableStateOf(restOpen)
        private set

    /** Opens the sheet with [draft] and closes the rest question of a previous sheet. */
    fun open(draft: ItemDraft, isNew: Boolean) {
        this.draft = draft
        this.isNew = isNew
        restOpen = false
    }

    /** Changes the draft of the open sheet; another exercise cannot replace it. */
    fun change(draft: ItemDraft) {
        val current = this.draft ?: return
        if (current.exerciseId != draft.exerciseId) return
        this.draft = draft
    }

    /** Closes the sheet and returns its draft, or keeps it when the draft cannot be saved. */
    fun take(): ItemDraft? {
        val current = draft ?: return null
        if (!current.canSave) return null
        close()
        return current
    }

    fun close() {
        draft = null
        isNew = false
        restOpen = false
    }

    fun openRest() {
        restOpen = true
    }

    fun closeRest() {
        restOpen = false
    }
}
