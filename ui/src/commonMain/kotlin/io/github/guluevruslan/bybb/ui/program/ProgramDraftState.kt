package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.ui.components.moved
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import kotlin.uuid.Uuid

/**
 * The draft of a program form: its name, color, figure, chosen exercises and schedule.
 * It holds values only; the stack of screens stays in AppState.
 */
@Stable
class ProgramDraftState(
    id: Int = 0,
    newProgramId: String = Uuid.random().toString(),
    name: String = "",
    color: ProgramColor = ProgramColor.MAIN.first(),
    figure: String? = null,
    pictureOpen: Boolean = false,
    notifyDuring: Boolean? = null,
    items: List<ItemDraft> = emptyList(),
    schedule: ScheduleDraft = ScheduleDraft(),
) {
    var id: Int = id

    /** The id the new program will be created with; a repeated save finds the same program. */
    var newProgramId: String by mutableStateOf(newProgramId)

    var name: String by mutableStateOf(name)

    var color: ProgramColor by mutableStateOf(color)

    var figure: String? by mutableStateOf(figure)

    var pictureOpen: Boolean by mutableStateOf(pictureOpen)

    var notifyDuring: Boolean? by mutableStateOf(notifyDuring)

    var items: List<ItemDraft> by mutableStateOf(items)
        private set

    var schedule: ScheduleDraft by mutableStateOf(schedule)

    /** Starts a new draft with a fresh id; the schedule is not part of the common part. */
    fun start(
        name: String,
        color: ProgramColor,
        items: List<ItemDraft>,
        notifyDuring: Boolean? = null,
        figure: String? = null,
    ) {
        id += 1
        newProgramId = Uuid.random().toString()
        this.name = name
        this.color = color
        this.figure = figure
        pictureOpen = false
        this.notifyDuring = notifyDuring
        this.items = items
    }

    fun moveItem(from: Int, to: Int) {
        items = items.moved(from, to)
    }

    fun removeItem(exerciseId: String) {
        items = items.filterNot { it.exerciseId == exerciseId }
    }

    /** Replaces the exercise with the same id in place, or appends it when it is new. */
    fun putItem(draft: ItemDraft) {
        val index = items.indexOfFirst { it.exerciseId == draft.exerciseId }
        items = if (index >= 0) {
            items.toMutableList().also { it[index] = draft }
        } else {
            items + draft
        }
    }

    /** Drops the values of a saved form; the name and color stay because the page is still drawn. */
    fun finish() {
        figure = null
        pictureOpen = false
        items = emptyList()
        notifyDuring = null
    }

    /** Finishes a new program: like [finish] and also drops the schedule of the form. */
    fun finishNew() {
        finish()
        schedule = ScheduleDraft()
    }

    /** Drops the form values when the user leaves it by Back; the schedule stays. */
    fun leave() {
        name = ""
        color = ProgramColor.MAIN.first()
        figure = null
        pictureOpen = false
        notifyDuring = null
        items = emptyList()
    }

    /** Drops the whole draft; notifyDuring stays because no form owns it any more. */
    fun clear() {
        name = ""
        color = ProgramColor.MAIN.first()
        figure = null
        pictureOpen = false
        items = emptyList()
        schedule = ScheduleDraft()
    }
}
