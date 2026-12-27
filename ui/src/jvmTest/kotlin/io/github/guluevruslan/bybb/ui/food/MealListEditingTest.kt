package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.MealList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MealListEditingTest {
    private val list = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))

    @Test
    fun changesWithoutAnEditorDoNothing() {
        val state = MealListEditing()
        state.changeName("a")
        state.applyPreset(3, "ru")
        state.changeRow("m0", "Второй завтрак")
        state.removeRow("m0")
        state.moveRow(0, 1)
        state.moveRowById("m0", 1)
        state.addRow()
        state.askDelete()
        state.cancelDelete()
        state.openUnsaved()
        state.closeUnsaved()
        state.close()

        assertNull(state.editor)
        assertFalse(state.backQuestion())
    }

    @Test
    fun openReplacesTheEditorAndCloseClearsIt() {
        val state = MealListEditing()
        val first = newMealListEditor(MealListOrigin.SETTINGS, "ru")
        val second = mealListEditorOf(list, MealListOrigin.NORM)
        state.open(first)
        assertEquals(first, state.editor)
        state.open(second)
        assertEquals(second, state.editor)
        state.close()
        assertNull(state.editor)
    }

    @Test
    fun backQuestionClosesInTheFullOrder() {
        val state = MealListEditing()
        state.open(
            mealListEditorOf(list, MealListOrigin.NORM).copy(
                deleteAsk = true,
                unsavedAsk = true,
            ),
        )

        // The delete question, then the unsaved question.
        assertTrue(state.backQuestion())
        assertFalse(assertNotNull(state.editor).deleteAsk)
        assertTrue(assertNotNull(state.editor).unsavedAsk)

        assertTrue(state.backQuestion())
        assertFalse(assertNotNull(state.editor).unsavedAsk)

        // The editor is clean, so Back asks nothing.
        assertFalse(state.backQuestion())
        assertFalse(assertNotNull(state.editor).unsavedAsk)
    }

    @Test
    fun cleanEditorAndDirtyEditorOnBack() {
        val state = MealListEditing()
        state.open(newMealListEditor(MealListOrigin.SETTINGS, "ru"))
        assertFalse(state.backQuestion())

        state.changeName("Два обеда")
        assertTrue(state.backQuestion())
        assertTrue(assertNotNull(state.editor).unsavedAsk)
        state.closeUnsaved()
        state.close()
        assertNull(state.editor)
    }
}
