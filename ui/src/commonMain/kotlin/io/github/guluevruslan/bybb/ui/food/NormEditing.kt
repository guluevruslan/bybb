package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.NormDays
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/**
 * The state of the norm editor: the open norm with its schedule sheet and questions.
 * It holds values only; the screen of the Food tab stays in FoodState.
 */
@Stable
class NormEditing(editor: NormEditorState? = null) {
    /** The open norm editor, or null when it is closed. */
    var editor: NormEditorState? by mutableStateOf(editor)
        private set

    fun open(editor: NormEditorState) {
        this.editor = editor
    }

    fun close() {
        editor = null
    }

    fun changeName(text: String) {
        update { it.copy(name = text.take(NORM_NAME_MAX)) }
    }

    fun selectColor(color: Int) {
        if (color !in NORM_COLORS) return
        update { it.copy(color = color) }
    }

    fun changeProtein(text: String) {
        update { it.copy(proteinText = cleanNormGramsInput(text)) }
    }

    fun changeFat(text: String) {
        update { it.copy(fatText = cleanNormGramsInput(text)) }
    }

    fun changeCarbs(text: String) {
        update { it.copy(carbsText = cleanNormGramsInput(text)) }
    }

    fun stepMacro(index: Int, direction: Int) {
        update { editor ->
            when (index) {
                0 -> editor.copy(proteinText = stepNormGrams(editor.proteinText, direction))
                1 -> editor.copy(fatText = stepNormGrams(editor.fatText, direction))
                2 -> editor.copy(carbsText = stepNormGrams(editor.carbsText, direction))
                else -> editor
            }
        }
    }

    /** Chooses the meal list of the norm; null means no list. */
    fun selectMealList(id: String?) {
        update { it.copy(mealListId = id) }
    }

    fun openScheduleSheet() {
        update { editor ->
            if (editor.scheduleSheet) {
                editor
            } else {
                editor.copy(
                    scheduleSheet = true,
                    scheduleDraft = scheduleDraftOf(editor.days),
                    scheduleMonth = "",
                )
            }
        }
    }

    fun closeScheduleSheet() {
        update { editor ->
            editor.copy(scheduleSheet = false, scheduleDraft = null, scheduleMonth = "")
        }
    }

    fun selectScheduleKind(kind: ScheduleOptionKind) {
        update { editor ->
            val draft = editor.scheduleDraft
            if (!editor.scheduleSheet || draft == null) {
                editor
            } else {
                editor.copy(scheduleDraft = draft.copy(kind = kind))
            }
        }
    }

    fun toggleScheduleWeekday(day: DayOfWeek) {
        update { editor ->
            val draft = editor.scheduleDraft
            if (!editor.scheduleSheet || draft == null || draft.kind != ScheduleOptionKind.WEEKDAYS) {
                editor
            } else {
                val next = if (day in draft.weekdays) draft.weekdays - day else draft.weekdays + day
                editor.copy(scheduleDraft = draft.copy(weekdays = next))
            }
        }
    }

    fun toggleScheduleTraining() {
        update { editor ->
            val draft = editor.scheduleDraft
            if (
                !editor.scheduleSheet || draft == null ||
                draft.kind != ScheduleOptionKind.BY_TRAINING
            ) {
                editor
            } else {
                editor.copy(scheduleDraft = draft.copy(training = !draft.training))
            }
        }
    }

    fun toggleScheduleRest() {
        update { editor ->
            val draft = editor.scheduleDraft
            if (
                !editor.scheduleSheet || draft == null ||
                draft.kind != ScheduleOptionKind.BY_TRAINING
            ) {
                editor
            } else {
                editor.copy(scheduleDraft = draft.copy(rest = !draft.rest))
            }
        }
    }

    fun toggleScheduleDate(date: LocalDate, today: LocalDate) {
        if (date < today) return
        update { editor ->
            val draft = editor.scheduleDraft
            if (!editor.scheduleSheet || draft == null || draft.kind != ScheduleOptionKind.DATES) {
                editor
            } else {
                val next = if (date in draft.dates) draft.dates - date else draft.dates + date
                editor.copy(scheduleDraft = draft.copy(dates = next))
            }
        }
    }

    fun shiftScheduleMonth(delta: Int, today: LocalDate) {
        update { editor ->
            if (!editor.scheduleSheet) {
                editor
            } else {
                val draft = editor.scheduleDraft ?: scheduleDraftOf(editor.days)
                val shown = scheduleMonthOf(editor.copy(scheduleDraft = draft), today)
                val target = scheduleMonthShift(shown, delta, today)
                editor.copy(scheduleDraft = draft, scheduleMonth = encodeScheduleMonth(target))
            }
        }
    }

    /** Puts the choice of the schedule sheet into the draft of the norm and closes the sheet. */
    fun finishSchedule() {
        val editor = editor ?: return
        if (!editor.scheduleSheet) return
        val draft = editor.scheduleDraft ?: return
        val days = scheduleDraftDays(draft) ?: return
        this.editor = editor.copy(
            days = days,
            scheduleSheet = false,
            scheduleDraft = null,
            scheduleMonth = "",
        )
    }

    /** Shows the question about days taken by other norms after "Сохранить". */
    fun openClash() {
        update { if (it.clashAsk) it else it.copy(clashAsk = true) }
    }

    fun closeClash() {
        update { if (!it.clashAsk) it else it.copy(clashAsk = false) }
    }

    /** Closes the clash question and opens the schedule sheet to choose other days. */
    fun chooseOtherDays() {
        update { editor ->
            editor.copy(
                clashAsk = false,
                scheduleSheet = true,
                scheduleDraft = scheduleDraftOf(editor.days),
                scheduleMonth = "",
            )
        }
    }

    fun selectDays(days: NormDays) {
        update { editor ->
            editor.copy(
                days = days,
                scheduleSheet = false,
                scheduleDraft = null,
                scheduleMonth = "",
            )
        }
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

    /** Fills the open norm editor with the calculated macros. */
    fun applyMacros(macros: Macros) {
        update { normEditorWithMacros(it, macros) }
    }

    /**
     * Closes the top overlay of the norm editor on Back: the clash question, the schedule
     * sheet, the delete question, the unsaved question, then asks about unsaved changes when
     * the editor is dirty. True when something was closed or asked.
     */
    fun backQuestion(): Boolean {
        val current = editor ?: return false
        when {
            current.clashAsk -> closeClash()
            current.scheduleSheet -> closeScheduleSheet()
            current.deleteAsk -> cancelDelete()
            current.unsavedAsk -> closeUnsaved()
            normEditorDirty(current) -> openUnsaved()
            else -> return false
        }
        return true
    }

    private fun update(block: (NormEditorState) -> NormEditorState) {
        val current = editor ?: return
        editor = block(current)
    }
}
