package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class IntakePackStateTest {
    private val today = LocalDate(2026, 12, 24)

    private fun roundTrip(state: IntakeState): IntakeState {
        val saved = with(IntakeState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        return assertNotNull(IntakeState.Saver.restore(assertNotNull(saved)))
    }

    @Test
    fun schemeDraftSurvivesSaveAndRestore() {
        val state = IntakeState().apply {
            openAdd()
            openEditor(newContraceptiveDraft("Противозачаточные", today))
            changeEditorName("Мои таблетки")
            changePackScheme(PackScheme.OWN)
            changePackActive("24")
            changePackEmpty("4")
            changePackOff("0")
            changePackMode(PackMode.ALREADY)
            changePackPill("12")
        }
        val restored = roundTrip(state)
        assertEquals(IntakePage.EDITOR, restored.page)
        val draft = assertNotNull(restored.editor)
        assertEquals("Мои таблетки", draft.name)
        assertEquals(PackScheme.OWN, draft.packScheme)
        assertEquals("24", draft.packActive)
        assertEquals("4", draft.packEmpty)
        assertEquals("0", draft.packOff)
        assertEquals(PackMode.ALREADY, draft.packMode)
        assertEquals("12", draft.packPill)
        assertEquals(today, draft.start)
        val initial = assertNotNull(restored.editor?.initial)
        assertNull(initial.packScheme)
        assertTrue(restored.editor?.changed == true)
        assertFalse(restored.packCalendar)
        val oldValues = state.saveValues().take(15).toMutableList()
        oldValues[5] = (oldValues[5] as List<*>).take(13) as Any
        oldValues[6] = (oldValues[6] as List<*>).take(13) as Any
        val old = assertNotNull(IntakeState.Saver.restore(oldValues))
        assertEquals(IntakePage.EDITOR, old.page)
        assertNull(old.editor?.packScheme)
        assertEquals(PackMode.STARTING, old.editor?.packMode)
        assertFalse(old.packCalendar)
        assertFalse(old.packAsk)
        assertNull(old.missedPill)
    }

    @Test
    fun openCalendarSurvivesSaveAndRestore() {
        val state = IntakeState().apply {
            openAdd()
            openEditor(newContraceptiveDraft("Противозачаточные", today))
            changePackScheme(PackScheme.P28)
            openPackCalendar()
            setPackStart(LocalDate(2026, 12, 28), today)
        }
        assertEquals(LocalDate(2026, 12, 28), state.editor?.start)
        assertFalse(state.packCalendar)
        state.openPackCalendar()
        val restored = roundTrip(state)
        assertTrue(restored.packCalendar)
        assertEquals(LocalDate(2026, 12, 28), restored.editor?.start)
        assertTrue(restored.back())
        assertFalse(restored.packCalendar)
    }

    @Test
    fun itemSheetsSurviveSaveAndRestore() {
        val missed = MissedPillDraft(
            itemId = "p1",
            day = LocalDate(2026, 12, 22),
            pillNumber = 3,
            time = LocalTime(21, 0),
            amountMilli = 1000,
        )
        val state = IntakeState().apply {
            openList()
            openItem("p1")
            openMissedPill(missed)
        }
        val restored = roundTrip(state)
        assertEquals(IntakePage.ITEM("p1"), restored.page)
        assertEquals(missed, restored.missedPill)
        assertFalse(restored.packAsk)
        restored.back()
        assertNull(restored.missedPill)

        val ask = IntakeState().apply {
            openList()
            openItem("p1")
            askNewPack()
        }
        val restoredAsk = roundTrip(ask)
        assertTrue(restoredAsk.packAsk)
        assertNull(restoredAsk.missedPill)
        restoredAsk.back()
        assertFalse(restoredAsk.packAsk)
    }

    @Test
    fun pillNumberAndStartGuards() {
        val state = IntakeState().apply {
            openAdd()
            openEditor(newContraceptiveDraft("Противозачаточные", today))
            changePackScheme(PackScheme.P21_7_EMPTY)
            changePackMode(PackMode.ALREADY)
            changePackPill("30")
            stepPackPill(1)
        }
        assertEquals("28", state.editor?.packPill)
        state.stepPackPill(-1)
        assertEquals("27", state.editor?.packPill)

        state.changePackMode(PackMode.STARTING)
        state.openPackCalendar()
        assertTrue(state.packCalendar)
        state.setPackStart(LocalDate(2026, 12, 23), today)
        assertEquals(today, state.editor?.start)
        state.setPackStart(LocalDate(2027, 1, 25), today)
        assertEquals(today, state.editor?.start)
        state.setPackStart(LocalDate(2027, 1, 24), today)
        assertEquals(LocalDate(2027, 1, 24), state.editor?.start)

        state.changePackMode(PackMode.ALREADY)
        state.openPackCalendar()
        assertFalse(state.packCalendar)
    }
}
