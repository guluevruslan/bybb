package io.github.guluevruslan.bybb.ui.program

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProgramDraftStateTest {
    private fun draft(exerciseId: String = "row") = ItemDraft(exerciseId, ItemKind.WEIGHT)

    private fun filled() = ProgramDraftState(
        id = 4,
        name = "Legs",
        color = ProgramColor.MAIN[3],
        figure = "squat",
        pictureOpen = true,
        notifyDuring = true,
        items = listOf(draft("row"), draft("squat")),
        schedule = ScheduleDraft(mode = ScheduleMode.EVERY),
    )

    @Test
    fun startRaisesIdAndLoadsValues() {
        val state = ProgramDraftState()
        state.start(
            name = "Push",
            color = ProgramColor.MAIN[2],
            items = listOf(draft("row")),
            notifyDuring = false,
            figure = "press",
        )

        assertEquals(1, state.id)
        assertEquals("Push", state.name)
        assertEquals(ProgramColor.MAIN[2], state.color)
        assertEquals(listOf(draft("row")), state.items)
        assertEquals(false, state.notifyDuring)
        assertEquals("press", state.figure)
        assertFalse(state.pictureOpen)
        assertEquals(ScheduleDraft(), state.schedule)

        state.start(name = "", color = ProgramColor.MAIN.first(), items = emptyList())

        assertEquals(2, state.id)
        assertEquals("", state.name)
        assertEquals(ProgramColor.MAIN.first(), state.color)
        assertNull(state.figure)
        assertNull(state.notifyDuring)
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun putItemReplacesInPlaceAndAppendsNew() {
        val state = ProgramDraftState(
            items = listOf(draft("row"), draft("squat"), draft("plank")),
        )
        val changed = draft("squat").restBy(10)
        state.putItem(changed)
        assertEquals(listOf(draft("row"), changed, draft("plank")), state.items)

        val added = draft("yoga")
        state.putItem(added)
        assertEquals(
            listOf(draft("row"), changed, draft("plank"), added),
            state.items,
        )
    }

    @Test
    fun removeItemDropsOnlyMatchingExercise() {
        val state = ProgramDraftState(
            items = listOf(draft("row"), draft("squat"), draft("plank")),
        )
        state.removeItem("squat")
        assertEquals(listOf(draft("row"), draft("plank")), state.items)
        state.removeItem("missing")
        assertEquals(listOf(draft("row"), draft("plank")), state.items)
    }

    @Test
    fun moveItemReordersList() {
        val state = ProgramDraftState(
            items = listOf(draft("row"), draft("squat"), draft("plank")),
        )
        state.moveItem(0, 2)
        assertEquals(
            listOf(draft("squat"), draft("plank"), draft("row")),
            state.items,
        )
        state.moveItem(1, 1)
        assertEquals(
            listOf(draft("squat"), draft("plank"), draft("row")),
            state.items,
        )
    }

    @Test
    fun finishKeepsNameColorScheduleAndId() {
        val state = filled()
        state.finish()

        assertEquals(4, state.id)
        assertEquals("Legs", state.name)
        assertEquals(ProgramColor.MAIN[3], state.color)
        assertEquals(ScheduleDraft(mode = ScheduleMode.EVERY), state.schedule)
        assertNull(state.figure)
        assertFalse(state.pictureOpen)
        assertNull(state.notifyDuring)
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun finishNewAlsoClearsSchedule() {
        val state = filled()
        state.finishNew()

        assertEquals(4, state.id)
        assertEquals("Legs", state.name)
        assertEquals(ProgramColor.MAIN[3], state.color)
        assertNull(state.figure)
        assertFalse(state.pictureOpen)
        assertNull(state.notifyDuring)
        assertTrue(state.items.isEmpty())
        assertEquals(ScheduleDraft(), state.schedule)
    }

    @Test
    fun leaveClearsFormAndKeepsSchedule() {
        val state = filled()
        state.leave()

        assertEquals(4, state.id)
        assertEquals("", state.name)
        assertEquals(ProgramColor.MAIN.first(), state.color)
        assertNull(state.figure)
        assertFalse(state.pictureOpen)
        assertNull(state.notifyDuring)
        assertTrue(state.items.isEmpty())
        assertEquals(ScheduleDraft(mode = ScheduleMode.EVERY), state.schedule)
    }

    @Test
    fun clearKeepsNotifyDuringAndId() {
        val state = filled()
        state.clear()

        assertEquals(4, state.id)
        assertEquals("", state.name)
        assertEquals(ProgramColor.MAIN.first(), state.color)
        assertNull(state.figure)
        assertFalse(state.pictureOpen)
        assertEquals(true, state.notifyDuring)
        assertTrue(state.items.isEmpty())
        assertEquals(ScheduleDraft(), state.schedule)
    }
}
