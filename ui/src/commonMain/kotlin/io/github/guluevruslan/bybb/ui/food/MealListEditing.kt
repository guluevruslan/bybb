package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.food.MealList

/**
 * The state of the meal list editor: the open list with its delete and unsaved
 * questions. It holds values only; the screen of the Food tab stays in FoodState.
 */
@Stable
class MealListEditing(editor: MealListEditorState? = null) {
    /** The open meal list editor, or null when it is closed. */
    var editor: MealListEditorState? by mutableStateOf(editor)
        private set

    fun open(editor: MealListEditorState) {
        this.editor = editor
    }

    fun close() {
        editor = null
    }

    fun changeName(text: String) {
        update { it.copy(name = text.take(MealList.MAX_MEAL_NAME)) }
    }

    fun applyPreset(count: Int, language: String) {
        update { mealListWithPreset(it, count, language) }
    }

    fun changeRow(id: String, text: String) {
        update { mealListWithRowText(it, id, text) }
    }

    fun removeRow(id: String) {
        update { mealListWithoutRow(it, id) }
    }

    fun moveRow(from: Int, to: Int) {
        update { mealListWithMovedRow(it, from, to) }
    }

    fun moveRowById(id: String, delta: Int) {
        update { mealListWithMovedRowById(it, id, delta) }
    }

    fun addRow() {
        update { mealListWithAddedRow(it) }
    }

    fun askDelete() {
        update { if (it.editId == null) it else it.copy(deleteAsk = true) }
    }

    fun cancelDelete() {
        update { it.copy(deleteAsk = false) }
    }

    fun openUnsaved() {
        update { if (it.unsavedAsk) it else it.copy(unsavedAsk = true) }
    }

    fun closeUnsaved() {
        update { it.copy(unsavedAsk = false) }
    }

    /**
     * Closes the top overlay of the meal list editor on Back: the delete question, the
     * unsaved question, then asks about unsaved changes when the editor is dirty. True
     * when something was closed or asked.
     */
    fun backQuestion(): Boolean {
        val current = editor ?: return false
        when {
            current.deleteAsk -> cancelDelete()
            current.unsavedAsk -> closeUnsaved()
            mealListDirty(current) -> openUnsaved()
            else -> return false
        }
        return true
    }

    private fun update(block: (MealListEditorState) -> MealListEditorState) {
        val current = editor ?: return
        editor = block(current)
    }
}
