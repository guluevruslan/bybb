package io.github.guluevruslan.bybb.ui.food

import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NormEditingTest {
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
    fun changesWithoutAnEditorDoNothing() {
        val state = NormEditing()
        val today = LocalDate(2026, 12, 24)
        state.changeName("a")
        state.selectColor(0xFFC61A)
        state.changeProtein("1")
        state.changeFat("1")
        state.changeCarbs("1")
        state.stepMacro(0, 1)
        state.selectMealList("ml1")
        state.selectMealList(null)
        state.openScheduleSheet()
        state.closeScheduleSheet()
        state.selectScheduleKind(ScheduleOptionKind.WEEKDAYS)
        state.toggleScheduleWeekday(DayOfWeek.MONDAY)
        state.toggleScheduleTraining()
        state.toggleScheduleRest()
        state.toggleScheduleDate(today, today)
        state.shiftScheduleMonth(1, today)
        state.finishSchedule()
        state.openClash()
        state.closeClash()
        state.chooseOtherDays()
        state.selectDays(NormDays.None)
        state.askDelete()
        state.cancelDelete()
        state.openUnsaved()
        state.closeUnsaved()
        state.applyMacros(Macros(122, 61, 96))
        state.close()

        assertNull(state.editor)
        assertFalse(state.backQuestion())
    }

    @Test
    fun openReplacesTheEditorAndCloseClearsIt() {
        val state = NormEditing()
        val first = newNormEditor(NormOrigin.SETTINGS, "ml1", true, emptyList())
        val second = normEditorOf(norm, NormOrigin.SETTINGS)
        state.open(first)
        assertEquals(first, state.editor)
        state.open(second)
        assertEquals(second, state.editor)
        state.close()
        assertNull(state.editor)
    }

    @Test
    fun backQuestionClosesInTheFullOrder() {
        val state = NormEditing()
        val editor = normEditorOf(norm, NormOrigin.SETTINGS).copy(
            clashAsk = true,
            scheduleSheet = true,
            scheduleDraft = scheduleDraftOf(norm.days),
            deleteAsk = true,
            unsavedAsk = true,
        )
        state.open(editor)

        // Clash, then the schedule sheet, then the delete question, then the unsaved question.
        assertTrue(state.backQuestion())
        assertFalse(assertNotNull(state.editor).clashAsk)
        assertTrue(assertNotNull(state.editor).scheduleSheet)
        assertTrue(assertNotNull(state.editor).deleteAsk)
        assertTrue(assertNotNull(state.editor).unsavedAsk)

        assertTrue(state.backQuestion())
        assertFalse(assertNotNull(state.editor).scheduleSheet)
        assertTrue(assertNotNull(state.editor).deleteAsk)
        assertTrue(assertNotNull(state.editor).unsavedAsk)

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
        val state = NormEditing()
        state.open(newNormEditor(NormOrigin.SETTINGS, "ml1", true, emptyList()))
        assertFalse(state.backQuestion())

        state.changeName("Новое имя")
        assertTrue(state.backQuestion())
        assertTrue(assertNotNull(state.editor).unsavedAsk)
    }

    @Test
    fun applyMacrosWithoutAnEditorDoesNothingAndWithOneFillsTheFields() {
        val state = NormEditing()
        state.applyMacros(Macros(122, 61, 96))
        assertNull(state.editor)

        state.open(normEditorOf(norm, NormOrigin.SETTINGS))
        state.applyMacros(Macros(122, 61, 96))
        val editor = assertNotNull(state.editor)
        assertEquals("122", editor.proteinText)
        assertEquals("61", editor.fatText)
        assertEquals("96", editor.carbsText)
    }
}
