package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.MealRelation
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** The pages of the intake section: the day, the search of what to add and the editor. */
enum class IntakePage { DAY, ADD, EDITOR }

/** The open sheet of one intake with its draft values. */
data class IntakeSheetDraft(
    val itemId: String,
    val day: LocalDate,
    val time: LocalTime,
    val amount: String,
    val takenAt: LocalTime?,
    val timeOpen: Boolean = false,
)

/**
 * The state of the intake screens: the opened day, the page stack, the search of the add
 * page, the editor draft and the sheet of one intake. The write guard is transient and
 * is not saved.
 */
@Stable
class IntakeState(
    selectedDay: LocalDate? = null,
    sheet: IntakeSheetDraft? = null,
    pages: List<IntakePage> = listOf(IntakePage.DAY),
    addQuery: String = "",
    editor: IntakeDraft? = null,
    editorTimeId: Int? = null,
    editorTimeError: Boolean = false,
    editorAsk: Boolean = false,
) {
    /** The opened day; null means today, so that midnight moves it. */
    var selectedDay: LocalDate? by mutableStateOf(selectedDay)
        private set

    /** The open sheet, or null when it is closed. */
    var sheet: IntakeSheetDraft? by mutableStateOf(sheet)
        private set

    /** The stack of open pages, the last one is shown. */
    var pages: List<IntakePage> by mutableStateOf(pages)
        private set

    /** The query of the add page. */
    var addQuery: String by mutableStateOf(addQuery)
        private set

    /** The open editor draft, or null when the editor is closed. */
    var editor: IntakeDraft? by mutableStateOf(editor)
        private set

    /** The time whose TimeSheet is open in the editor, or null. */
    var editorTimeId: Int? by mutableStateOf(editorTimeId)
        private set

    /** True when the last chosen time in the editor was already there. */
    var editorTimeError: Boolean by mutableStateOf(editorTimeError)
        private set

    /** True when the unsaved changes sheet of the editor is open. */
    var editorAsk: Boolean by mutableStateOf(editorAsk)
        private set

    /** True while a write is in flight; a second tap must not write again. */
    var saving: Boolean by mutableStateOf(false)
        private set

    /** The shown page. */
    val page: IntakePage get() = pages.lastOrNull() ?: IntakePage.DAY

    /** The day the screen shows: today while no other day is opened. */
    fun day(today: LocalDate): LocalDate {
        val selected = selectedDay ?: return today
        return if (selected > today) today else selected
    }

    /** Opens the previous day. */
    fun previous(today: LocalDate) {
        val current = day(today)
        selectedDay = LocalDate.fromEpochDays(current.toEpochDays() - 1)
    }

    /** Opens the next day; never goes after today, and coming back to today follows it again. */
    fun next(today: LocalDate) {
        val current = day(today)
        if (current >= today) return
        val nextDay = LocalDate.fromEpochDays(current.toEpochDays() + 1)
        selectedDay = if (nextDay >= today) null else nextDay
    }

    /** Opens the add page from the day. */
    fun openAdd() {
        if (page != IntakePage.DAY || sheet != null) return
        addQuery = ""
        pages = pages + IntakePage.ADD
    }

    fun changeAddQuery(text: String) {
        if (page == IntakePage.ADD) addQuery = text
    }

    /** Opens the editor with a new or stored draft from the add page. */
    fun openEditor(draft: IntakeDraft) {
        if (page != IntakePage.ADD || editor != null) return
        editor = draft
        editorTimeId = null
        editorTimeError = false
        editorAsk = false
        pages = pages + IntakePage.EDITOR
    }

    fun changeEditor(draft: IntakeDraft) {
        if (page != IntakePage.EDITOR || editor == null) return
        editor = draft
    }

    fun changeEditorName(text: String) {
        val current = editor ?: return
        val oneLine = text.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        changeEditor(current.copy(name = oneLine.take(INTAKE_NAME_LIMIT)))
    }

    fun changeEditorUnit(unit: DoseUnit) {
        val current = editor ?: return
        if (current.itemId != null) return
        changeEditor(changeIntakeUnit(current, unit))
    }

    fun changeEditorMeal(meal: MealRelation) {
        val current = editor ?: return
        changeEditor(current.copy(meal = meal))
    }

    fun changeEditorAmount(id: Int, text: String) {
        val current = editor ?: return
        changeEditor(changeDraftAmount(current, id, text))
    }

    fun addEditorTime() {
        val current = editor ?: return
        val next = addDraftTime(current) ?: return
        changeEditor(next)
    }

    fun openEditorTime(id: Int) {
        val current = editor ?: return
        if (editorTimeId != null) return
        if (current.times.none { it.id == id }) return
        editorTimeId = id
        editorTimeError = false
    }

    fun closeEditorTime() {
        editorTimeId = null
        editorTimeError = false
    }

    /** Sets the time of the open TimeSheet; false when another time is already there. */
    fun setEditorTime(hour: Int, minute: Int): Boolean {
        val current = editor ?: return false
        val id = editorTimeId ?: return false
        val time = LocalTime(hour, minute)
        if (draftHasTime(current, id, time)) {
            editorTimeError = true
            return false
        }
        changeEditor(changeDraftTime(current, id, time))
        editorTimeId = null
        editorTimeError = false
        return true
    }

    fun removeEditorTime(id: Int) {
        val current = editor ?: return
        val next = removeDraftTime(current, id) ?: return
        changeEditor(next)
        if (editorTimeId == id) {
            editorTimeId = null
            editorTimeError = false
        }
    }

    /** Shows the unsaved changes sheet when the editor has changes. */
    fun askEditorLeave() {
        if (page == IntakePage.EDITOR) editorAsk = true
    }

    fun closeEditorAsk() {
        if (editorAsk) editorAsk = false
    }

    /** Drops the draft and returns to the page below the editor. */
    fun discardEditor() {
        if (page != IntakePage.EDITOR) return
        editorAsk = false
        popEditor()
    }

    /** Closes the editor after saving: a new item returns to the day, a stored one back. */
    fun finishEditor() {
        if (page != IntakePage.EDITOR) return
        val isNew = editor?.itemId == null
        editorAsk = false
        pages = if (isNew) {
            listOf(IntakePage.DAY)
        } else if (pages.size > 1) {
            pages.dropLast(1)
        } else {
            pages
        }
        editor = null
        editorTimeId = null
        editorTimeError = false
    }

    private fun popEditor() {
        if (pages.lastOrNull() == IntakePage.EDITOR && pages.size > 1) {
            pages = pages.dropLast(1)
        }
        editor = null
        editorTimeId = null
        editorTimeError = false
        editorAsk = false
    }

    /** Opens the sheet of one intake; a second open while it is open is ignored. */
    fun openSheet(
        itemId: String,
        day: LocalDate,
        time: LocalTime,
        amount: String,
        takenAt: LocalTime?,
    ) {
        if (sheet != null || page != IntakePage.DAY) return
        sheet = IntakeSheetDraft(
            itemId = itemId,
            day = day,
            time = time,
            amount = amount,
            takenAt = takenAt,
            timeOpen = false,
        )
    }

    fun changeAmount(text: String) {
        val current = sheet ?: return
        sheet = current.copy(amount = cleanIntakeAmountInput(text))
    }

    fun openTime() {
        val current = sheet ?: return
        if (!current.timeOpen) sheet = current.copy(timeOpen = true)
    }

    fun closeTime() {
        val current = sheet ?: return
        if (current.timeOpen) sheet = current.copy(timeOpen = false)
    }

    fun setTakenAt(time: LocalTime) {
        val current = sheet ?: return
        sheet = current.copy(takenAt = time, timeOpen = false)
    }

    fun closeSheet() {
        if (sheet != null) sheet = null
    }

    /** True when Back would close a sheet or leave the current page. */
    fun canGoBack(): Boolean =
        sheet != null || editorTimeId != null || editorAsk || pages.size > 1

    /**
     * Closes the time sheet of an intake, then the intake sheet, then the editor TimeSheet
     * and unsaved sheet, then leaves the page. False on the day without a sheet.
     */
    fun back(): Boolean {
        val currentSheet = sheet
        if (currentSheet != null) {
            if (currentSheet.timeOpen) {
                sheet = currentSheet.copy(timeOpen = false)
            } else {
                sheet = null
            }
            return true
        }
        if (editorTimeId != null) {
            closeEditorTime()
            return true
        }
        if (editorAsk) {
            editorAsk = false
            return true
        }
        when (page) {
            IntakePage.EDITOR -> {
                val current = editor
                if (current != null && current.changed) {
                    editorAsk = true
                } else {
                    popEditor()
                }
                return true
            }
            IntakePage.ADD -> {
                pages = pages.dropLast(1)
                addQuery = ""
                return true
            }
            IntakePage.DAY -> return false
        }
    }

    /** Whether the person can leave by the bar: the day is open and no sheet is open. */
    fun canLeaveByBar(): Boolean = sheet == null && page == IntakePage.DAY

    /** Resets the screen when it is left: the day is today, pages and drafts are dropped. */
    fun leave() {
        sheet = null
        selectedDay = null
        pages = listOf(IntakePage.DAY)
        addQuery = ""
        editor = null
        editorTimeId = null
        editorTimeError = false
        editorAsk = false
    }

    fun beginWrite(): Boolean {
        if (saving) return false
        saving = true
        return true
    }

    fun endWrite() {
        saving = false
    }

    /** The state as one saveable list. */
    fun saveValues(): List<Any> = listOf(
        selectedDay?.toString() ?: "",
        sheet?.let { draft ->
            arrayListOf<Any>(
                draft.itemId,
                draft.day.toString(),
                draft.time.hour,
                draft.time.minute,
                draft.amount,
                draft.takenAt?.hour ?: -1,
                draft.takenAt?.minute ?: -1,
                draft.timeOpen,
            )
        } ?: arrayListOf<Any>(),
        ArrayList(pages.map { it.name }),
        addQuery,
        editor != null,
        editor?.let { draftValues(it) } ?: emptyList<Any>(),
        editor?.initial?.let { draftValues(it) } ?: emptyList<Any>(),
        editorTimeId ?: -1,
        editorTimeError,
        editorAsk,
    )

    companion object {
        val Saver: Saver<IntakeState, Any> = listSaver(
            save = { it.saveValues() },
            restore = { values -> restore(values) },
        )

        fun restore(values: List<*>): IntakeState {
            val selectedText = values.getOrNull(0) as? String ?: ""
            val selectedDay = selectedText
                .takeIf { it.isNotEmpty() }
                ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
            val raw = values.getOrNull(1) as? List<*>
            val sheet = if (raw != null && raw.size >= 8) {
                val itemId = raw[0] as? String ?: ""
                val day = (raw[1] as? String)
                    ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
                val hour = raw[2] as? Int
                val minute = raw[3] as? Int
                val amount = raw[4] as? String ?: ""
                val takenHour = raw[5] as? Int ?: -1
                val takenMinute = raw[6] as? Int ?: -1
                val timeOpen = raw[7] as? Boolean ?: false
                if (
                    itemId.isNotEmpty() && day != null && hour != null && minute != null &&
                    hour in 0..23 && minute in 0..59
                ) {
                    val takenAt = if (takenHour in 0..23 && takenMinute in 0..59) {
                        LocalTime(takenHour, takenMinute)
                    } else {
                        null
                    }
                    IntakeSheetDraft(
                        itemId = itemId,
                        day = day,
                        time = LocalTime(hour, minute),
                        amount = amount,
                        takenAt = takenAt,
                        timeOpen = timeOpen,
                    )
                } else {
                    null
                }
            } else {
                null
            }
            val pageNames = (values.getOrNull(2) as? List<*>)
                ?.mapNotNull { name -> name as? String }
                .orEmpty()
            val savedPages = pageNames.mapNotNull { name ->
                IntakePage.entries.firstOrNull { it.name == name }
            }
            val addQuery = values.getOrNull(3) as? String ?: ""
            val hasEditor = values.getOrNull(4) as? Boolean ?: false
            val editorRaw = values.getOrNull(5) as? List<*>
            val initialRaw = values.getOrNull(6) as? List<*>
            val restoredEditor = if (hasEditor && editorRaw != null) {
                val base = draftFromValues(editorRaw)
                if (base != null) {
                    base.copy(initial = initialRaw?.let { draftFromValues(it) })
                } else {
                    null
                }
            } else {
                null
            }
            var restoredPages = listOf(IntakePage.DAY)
            if (savedPages.contains(IntakePage.ADD) || savedPages.contains(IntakePage.EDITOR)) {
                restoredPages = listOf(IntakePage.DAY, IntakePage.ADD)
            }
            if (savedPages.lastOrNull() == IntakePage.EDITOR && restoredEditor != null) {
                restoredPages = restoredPages + IntakePage.EDITOR
            }
            val page = restoredPages.last()
            val savedTimeId = (values.getOrNull(7) as? Int)?.takeIf { it >= 0 }
            val timeId = if (
                page == IntakePage.EDITOR &&
                restoredEditor != null &&
                savedTimeId != null &&
                restoredEditor.times.any { it.id == savedTimeId }
            ) {
                savedTimeId
            } else {
                null
            }
            val timeError = timeId != null && (values.getOrNull(8) as? Boolean ?: false)
            val ask = page == IntakePage.EDITOR && restoredEditor != null &&
                (values.getOrNull(9) as? Boolean ?: false)
            return IntakeState(
                selectedDay = selectedDay,
                sheet = sheet,
                pages = restoredPages,
                addQuery = if (page == IntakePage.ADD || page == IntakePage.EDITOR) addQuery else "",
                editor = if (page == IntakePage.EDITOR) restoredEditor else null,
                editorTimeId = timeId,
                editorTimeError = timeError,
                editorAsk = ask,
            )
        }

        private fun draftValues(draft: IntakeDraft): ArrayList<Any> = arrayListOf(
            draft.itemId.orEmpty(),
            draft.kind.name,
            draft.name,
            draft.unit.name,
            draft.meal.name,
            encodeRepeat(draft.repeat),
            draft.start.toString(),
            encodeCourseEnd(draft.end),
            ArrayList(draft.times.map { it.id }),
            ArrayList(draft.times.map { it.time.hour * 60 + it.time.minute }),
            ArrayList(draft.times.map { it.amount }),
            ArrayList(draft.editedTimes.sorted()),
        )

        private fun draftFromValues(raw: List<*>): IntakeDraft? {
            if (raw.size < 12) return null
            val itemId = (raw[0] as? String)?.ifEmpty { null }
            val kind = (raw[1] as? String)
                ?.let { name -> IntakeKind.entries.firstOrNull { it.name == name } }
                ?: return null
            val name = raw[2] as? String ?: ""
            val unit = (raw[3] as? String)
                ?.let { name -> DoseUnit.entries.firstOrNull { it.name == name } }
                ?: return null
            val meal = (raw[4] as? String)
                ?.let { name -> MealRelation.entries.firstOrNull { it.name == name } }
                ?: MealRelation.ANY
            val repeat = decodeRepeat(raw[5] as? String ?: "")
            val start = (raw[6] as? String)
                ?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }
                ?: return null
            val end = decodeCourseEnd(raw[7] as? String ?: "") ?: return null
            val ids = (raw[8] as? List<*>)?.mapNotNull { it as? Int }.orEmpty()
            val minutes = (raw[9] as? List<*>)?.mapNotNull { it as? Int }.orEmpty()
            val amounts = (raw[10] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
            if (ids.isEmpty() || ids.size != minutes.size || ids.size != amounts.size) return null
            val times = ids.indices.map { index ->
                val minuteOfDay = minutes[index]
                if (minuteOfDay !in 0..1439) return null
                DraftTime(
                    id = ids[index],
                    time = LocalTime(minuteOfDay / 60, minuteOfDay % 60),
                    amount = amounts[index],
                )
            }
            val edited = (raw[11] as? List<*>)
                ?.mapNotNull { it as? Int }
                ?.toSet()
                .orEmpty()
            return IntakeDraft(
                itemId = itemId,
                kind = kind,
                name = name,
                unit = unit,
                times = times,
                meal = meal,
                repeat = repeat,
                start = start,
                end = end,
                initial = null,
                editedTimes = edited,
            )
        }
    }
}
