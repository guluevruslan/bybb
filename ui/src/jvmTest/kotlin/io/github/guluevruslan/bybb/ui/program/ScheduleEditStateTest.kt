package io.github.guluevruslan.bybb.ui.program

import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleMode
import io.github.guluevruslan.bybb.ui.schedule.ScheduleSheet
import io.github.guluevruslan.bybb.ui.schedule.ScheduleSheetState
import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduleEditStateTest {
    @Test
    fun openRaisesIdAndSetsDraftWithoutSheet() {
        val state = ScheduleEditState(
            sheet = ScheduleSheetState(ScheduleSheet.LEAD),
            id = 2,
        )
        val draft = ScheduleDraft(mode = ScheduleMode.EVERY)
        state.open(draft)

        assertEquals(draft, state.draft)
        assertEquals(ScheduleSheetState.None, state.sheet)
        assertEquals(3, state.id)

        state.open(ScheduleDraft())

        assertEquals(4, state.id)
    }

    @Test
    fun closeClearsDraftAndSheetAndKeepsId() {
        val state = ScheduleEditState(
            draft = ScheduleDraft(mode = ScheduleMode.EVERY),
            sheet = ScheduleSheetState(ScheduleSheet.LEAD),
            id = 5,
        )
        state.close()

        assertEquals(ScheduleDraft(), state.draft)
        assertEquals(ScheduleSheetState.None, state.sheet)
        assertEquals(5, state.id)
    }
}
