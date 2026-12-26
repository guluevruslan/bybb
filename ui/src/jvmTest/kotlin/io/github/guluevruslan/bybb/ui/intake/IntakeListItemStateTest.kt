package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntakeListItemStateTest {
    private val today = LocalDate(2026, 12, 24)

    private fun storedItem(finished: Boolean = false): IntakeItem = IntakeItem(
        id = "i1",
        name = "Железо",
        kind = IntakeKind.SUPPLEMENT,
        unit = DoseUnit.TABLET,
        meal = MealRelation.ANY,
        plans = listOf(
            IntakePlan(
                from = LocalDate(2026, 12, 1),
                start = LocalDate(2026, 12, 1),
                repeat = IntakeRepeat.EveryDay,
                end = if (finished) {
                    CourseEnd.Length(14, PeriodUnit.DAY)
                } else {
                    CourseEnd.Never
                },
                times = listOf(IntakeTime(LocalTime(8, 0), 1000)),
            ),
        ),
    )

    private fun savedValues(state: IntakeState): List<*> {
        val saved = with(IntakeState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        return assertNotNull(saved) as List<*>
    }

    @Test
    fun pageStackListItemEditorAndBack() {
        val state = IntakeState()
        state.openList()
        assertEquals(IntakePage.LIST, state.page)
        assertEquals(listOf(IntakePage.DAY, IntakePage.LIST), state.pages)
        assertFalse(state.canLeaveByBar())

        state.openItem("i1")
        assertEquals(IntakePage.ITEM("i1"), state.page)
        assertEquals(
            listOf(IntakePage.DAY, IntakePage.LIST, IntakePage.ITEM("i1")),
            state.pages,
        )

        state.openEditor(intakeDraftFromItem(storedItem(), today, "ru"))
        assertEquals(IntakePage.EDITOR, state.page)
        assertEquals(
            listOf(
                IntakePage.DAY,
                IntakePage.LIST,
                IntakePage.ITEM("i1"),
                IntakePage.EDITOR,
            ),
            state.pages,
        )
        assertTrue(state.back())
        assertEquals(IntakePage.ITEM("i1"), state.page)

        assertTrue(state.back())
        assertEquals(IntakePage.LIST, state.page)
        assertTrue(state.back())
        assertEquals(IntakePage.DAY, state.page)
        assertFalse(state.back())
        assertTrue(state.canLeaveByBar())
    }

    @Test
    fun addFromListAndNewItemReturnsToList() {
        val state = IntakeState()
        state.openList()
        state.openAdd()
        assertEquals(IntakePage.ADD, state.page)
        assertEquals(listOf(IntakePage.DAY, IntakePage.LIST, IntakePage.ADD), state.pages)
        state.openEditor(newIntakeDraft(IntakeKind.SUPPLEMENT, "Омега-3", today))
        state.finishEditor()
        assertEquals(listOf(IntakePage.DAY, IntakePage.LIST), state.pages)
        assertEquals(IntakePage.LIST, state.page)

        state.openAdd()
        state.openEditor(intakeDraftFromItem(storedItem(), today, "ru"))
        state.finishEditor()
        assertEquals(listOf(IntakePage.DAY, IntakePage.LIST, IntakePage.ADD), state.pages)
    }

    @Test
    fun itemOpensEditorAndDayPage() {
        val state = IntakeState()
        state.openList()
        state.openItem("i1")
        state.openEditor(takeAgainDraft(storedItem(finished = true), today, "ru"))
        val draft = assertNotNull(state.editor)
        assertEquals(today, draft.start)
        assertEquals(CourseEnd.Length(14, PeriodUnit.DAY), draft.end)
        assertTrue(draft.restartOnSave)
        assertFalse(draft.changed)
        state.finishEditor()
        assertEquals(IntakePage.ITEM("i1"), state.page)

        val day = LocalDate(2026, 12, 19)
        state.openDayFromItem(day, today)
        assertEquals(IntakePage.DAY, state.page)
        assertEquals(day, state.day(today))
        assertEquals(
            listOf(
                IntakePage.DAY,
                IntakePage.LIST,
                IntakePage.ITEM("i1"),
                IntakePage.DAY,
            ),
            state.pages,
        )
        assertTrue(state.back())
        assertEquals(IntakePage.ITEM("i1"), state.page)
    }

    @Test
    fun dayOpenedFromItemReturnsToTheRootDay() {
        val state = IntakeState()
        val rootDay = LocalDate(2026, 12, 23)
        state.previous(today)
        assertEquals(rootDay, state.day(today))
        state.openList()
        state.openItem("i1")
        val shown = LocalDate(2026, 12, 5)
        state.openDayFromItem(shown, today)
        assertEquals(IntakePage.DAY, state.page)
        assertEquals(shown, state.day(today))
        assertTrue(state.back())
        assertEquals(IntakePage.ITEM("i1"), state.page)
        assertTrue(state.back())
        assertEquals(IntakePage.LIST, state.page)
        assertTrue(state.back())
        assertEquals(IntakePage.DAY, state.page)
        assertEquals(rootDay, state.day(today))

        val second = IntakeState()
        second.previous(today)
        second.openList()
        second.openItem("i1")
        second.openDayFromItem(shown, today)
        val restored = assertNotNull(IntakeState.Saver.restore(savedValues(second)))
        assertEquals(IntakePage.DAY, restored.page)
        assertEquals(shown, restored.day(today))
        assertEquals(
            listOf(IntakePage.DAY, IntakePage.LIST, IntakePage.ITEM("i1"), IntakePage.DAY),
            restored.pages,
        )
        assertTrue(restored.back())
        assertTrue(restored.back())
        assertTrue(restored.back())
        assertEquals(IntakePage.DAY, restored.page)
        assertEquals(rootDay, restored.day(today))
    }

    @Test
    fun itemSheetsAndMonthSurviveSaveAndRestore() {
        val state = IntakeState()
        state.openList()
        state.openItem("i1")
        state.selectItemMonth(
            YearMonth(2026, 11),
            first = YearMonth(2026, 11),
            current = YearMonth(2026, 12),
        )
        assertEquals(YearMonth(2026, 11), state.itemMonth)
        state.askFinish()
        assertEquals(IntakeItemAsk.FINISH, state.itemAsk)

        val restoredAsk = assertNotNull(IntakeState.Saver.restore(savedValues(state)))
        assertEquals(IntakePage.ITEM("i1"), restoredAsk.page)
        assertEquals(
            listOf(IntakePage.DAY, IntakePage.LIST, IntakePage.ITEM("i1")),
            restoredAsk.pages,
        )
        assertEquals(YearMonth(2026, 11), restoredAsk.itemMonth)
        assertEquals(IntakeItemAsk.FINISH, restoredAsk.itemAsk)
        assertTrue(restoredAsk.back())
        assertNull(restoredAsk.itemAsk)
        assertEquals(IntakePage.ITEM("i1"), restoredAsk.page)

        restoredAsk.openEditor(takeAgainDraft(storedItem(finished = true), today, "ru"))
        val restoredEditor = assertNotNull(IntakeState.Saver.restore(savedValues(restoredAsk)))
        assertEquals(IntakePage.EDITOR, restoredEditor.page)
        assertEquals(
            listOf(
                IntakePage.DAY,
                IntakePage.LIST,
                IntakePage.ITEM("i1"),
                IntakePage.EDITOR,
            ),
            restoredEditor.pages,
        )
        assertEquals(YearMonth(2026, 11), restoredEditor.itemMonth)
        assertNull(restoredEditor.itemAsk)
        val draft = assertNotNull(restoredEditor.editor)
        assertEquals("i1", draft.itemId)
        assertTrue(draft.restartOnSave)
        assertEquals(today, draft.start)
        assertEquals(CourseEnd.Length(14, PeriodUnit.DAY), draft.end)

        val deleteAsk = IntakeState()
        deleteAsk.openItem("i1")
        deleteAsk.askDelete()
        val restoredDelete = assertNotNull(IntakeState.Saver.restore(savedValues(deleteAsk)))
        assertEquals(IntakeItemAsk.DELETE, restoredDelete.itemAsk)
        restoredDelete.finishItemDeleted("i1")
        assertEquals(listOf(IntakePage.DAY), restoredDelete.pages)
        assertNull(restoredDelete.itemAsk)
    }

    @Test
    fun oldSavedStateWithoutItemValuesStillOpens() {
        val state = IntakeState()
        state.openList()
        state.openItem("i1")
        state.askDelete()
        val values = savedValues(state)
        val older = assertNotNull(IntakeState.Saver.restore(values.take(12)))
        assertEquals(IntakePage.ITEM("i1"), older.page)
        assertEquals(
            listOf(IntakePage.DAY, IntakePage.LIST, IntakePage.ITEM("i1")),
            older.pages,
        )
        assertNull(older.itemMonth)
        assertNull(older.itemAsk)

        val oldest = IntakeState.restore(listOf("2026-12-24", emptyList<Any>()))
        assertEquals(IntakePage.DAY, oldest.page)
        assertNull(oldest.itemMonth)
        assertNull(oldest.itemAsk)
    }

    @Test
    fun leaveResetsListAndItemState() {
        val state = IntakeState()
        state.openList()
        state.openItem("i1")
        state.selectItemMonth(
            YearMonth(2026, 11),
            first = YearMonth(2026, 11),
            current = YearMonth(2026, 12),
        )
        state.askDelete()
        state.leave()
        assertEquals(listOf(IntakePage.DAY), state.pages)
        assertNull(state.itemMonth)
        assertNull(state.itemAsk)
        assertTrue(state.canLeaveByBar())
    }
}
