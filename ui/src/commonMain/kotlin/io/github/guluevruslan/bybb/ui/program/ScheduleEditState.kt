package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleSheetState

/**
 * The state of the schedule editor: its draft, open sheet and a token for the
 * screen instance. It holds values only; the stack of screens stays in AppState.
 */
@Stable
class ScheduleEditState(
    draft: ScheduleDraft = ScheduleDraft(),
    sheet: ScheduleSheetState = ScheduleSheetState.None,
    id: Int = 0,
) {
    var draft: ScheduleDraft by mutableStateOf(draft)

    var sheet: ScheduleSheetState by mutableStateOf(sheet)

    var id: Int = id

    /** Opens the editor on [draft] with a fresh token and no sheet. */
    fun open(draft: ScheduleDraft) {
        this.draft = draft
        sheet = ScheduleSheetState.None
        id += 1
    }

    /** Drops the draft and the sheet; the token stays. */
    fun close() {
        draft = ScheduleDraft()
        sheet = ScheduleSheetState.None
    }
}
