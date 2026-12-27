package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/** The pages of the intake section: the day, the list, an item, the search of what to add and the editor. */
sealed interface IntakePage {
    data object DAY : IntakePage
    data object LIST : IntakePage
    data class ITEM(val itemId: String) : IntakePage
    data object ADD : IntakePage
    data object EDITOR : IntakePage
}

/** The question sheet open on the page of an item. */
enum class IntakeItemAsk { FINISH, DELETE }

internal fun encodeIntakePage(page: IntakePage): String = when (page) {
    IntakePage.DAY -> "DAY"
    IntakePage.LIST -> "LIST"
    is IntakePage.ITEM -> "ITEM:${page.itemId}"
    IntakePage.ADD -> "ADD"
    IntakePage.EDITOR -> "EDITOR"
}

internal fun decodeIntakePage(text: String): IntakePage? = when {
    text == "DAY" -> IntakePage.DAY
    text == "LIST" -> IntakePage.LIST
    text.startsWith("ITEM:") -> text.removePrefix("ITEM:")
        .takeIf { it.isNotEmpty() }
        ?.let { IntakePage.ITEM(it) }
    text == "ADD" -> IntakePage.ADD
    text == "EDITOR" -> IntakePage.EDITOR
    else -> null
}

/** The open sheet of one intake with its draft values. */
data class IntakeSheetDraft(
    val itemId: String,
    val day: LocalDate,
    val time: LocalTime,
    val amount: String,
    val takenAt: LocalTime?,
    val timeOpen: Boolean = false,
)

/** The open sheet of an unmarked past pill of a pack. */
data class MissedPillDraft(
    val itemId: String,
    val day: LocalDate,
    val pillNumber: Int,
    val time: LocalTime,
    val amountMilli: Int,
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
    repeatSheet: RepeatSheetDraft? = null,
    courseSheet: CourseSheetDraft? = null,
    itemMonth: YearMonth? = null,
    itemAsk: IntakeItemAsk? = null,
    rootDay: LocalDate? = null,
    packCalendar: Boolean = false,
    packAsk: Boolean = false,
    missedPill: MissedPillDraft? = null,
    editorReminders: Boolean = false,
    calendarMonth: YearMonth? = null,
    calendarDay: LocalDate? = null,
    hasCalendarReturn: Boolean = false,
    returnSelectedDay: LocalDate? = null,
    returnPages: List<IntakePage> = listOf(IntakePage.DAY),
    returnRootDay: LocalDate? = null,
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

    /** The open "Repeat" sheet with its working values, or null when closed. */
    var repeatSheet: RepeatSheetDraft? by mutableStateOf(repeatSheet)
        private set

    /** The open "How long to take" sheet with its working values, or null when closed. */
    var courseSheet: CourseSheetDraft? by mutableStateOf(courseSheet)
        private set

    /** The chosen month of an item page; null means the current month. */
    var itemMonth: YearMonth? by mutableStateOf(itemMonth)
        private set

    /** The open question sheet of an item: finishing or deleting it. */
    var itemAsk: IntakeItemAsk? by mutableStateOf(itemAsk)
        private set

    /** The day of the root page while a day page is open above it; null means today. */
    var rootDay: LocalDate? by mutableStateOf(rootDay)
        private set

    /** True when the start date sheet of the scheme page is open. */
    var packCalendar: Boolean by mutableStateOf(packCalendar)
        private set

    /** True when the question sheet of starting a new pack earlier is open. */
    var packAsk: Boolean by mutableStateOf(packAsk)
        private set

    /** The open sheet of an unmarked pill of a pack, or null when it is closed. */
    var missedPill: MissedPillDraft? by mutableStateOf(missedPill)
        private set

    /** True while the reminders page of the open editor draft is shown. */
    var editorReminders: Boolean by mutableStateOf(editorReminders)
        private set

    /** The month of the intakes calendar; null means the current month. */
    var calendarMonth: YearMonth? by mutableStateOf(calendarMonth)
        private set

    /** The selected day of the intakes calendar, or null when none is selected. */
    var calendarDay: LocalDate? by mutableStateOf(calendarDay)
        private set

    /** True when the day page was opened from the calendar and a return state is kept. */
    private var hasCalendarReturn: Boolean = hasCalendarReturn

    private var returnSelectedDay: LocalDate? = returnSelectedDay

    private var returnPages: List<IntakePage> = returnPages

    private var returnRootDay: LocalDate? = returnRootDay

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

    /** Opens [day] on the day page, dropping sheets and other pages. */
    fun openDay(day: LocalDate) {
        clearCalendarReturn()
        clearCurrent()
        selectedDay = day
    }

    /** Selects [day] on the intakes calendar; a second tap clears the selection. */
    fun selectCalendarDay(day: LocalDate) {
        calendarDay = if (calendarDay == day) null else day
    }

    /** Shows [target] in the intakes calendar; never after [today], and clears the day. */
    fun changeCalendarMonth(target: YearMonth, today: LocalDate) {
        val current = YearMonth.of(today)
        if (target > current) return
        calendarMonth = if (target == current) null else target
        calendarDay = null
    }

    /** Clears the month and the day of the intakes calendar. */
    fun resetCalendar() {
        calendarMonth = null
        calendarDay = null
    }

    /**
     * Opens the day page of [day] from the calendar on top of it. Leaving keeps the
     * calendar as it is; [leave] restores the day that was open under the calendar.
     */
    fun openDayFromCalendar(day: LocalDate, today: LocalDate) {
        if (day > today) return
        hasCalendarReturn = true
        returnSelectedDay = selectedDay
        returnPages = pages
        returnRootDay = rootDay
        clearCurrent()
        selectedDay = if (day >= today) null else day
    }

    /** Opens the list from the day. */
    fun openList() {
        if (page != IntakePage.DAY || sheet != null) return
        pages = pages + IntakePage.LIST
    }

    /** Opens the page of [itemId] from the list, the day sheet or the add page. */
    fun openItem(itemId: String) {
        if (itemId.isEmpty() || editor != null) return
        val allowed = when (page) {
            IntakePage.LIST, IntakePage.ADD -> true
            IntakePage.DAY -> sheet == null
            else -> false
        }
        if (!allowed) return
        pages = pages + IntakePage.ITEM(itemId)
        itemMonth = null
        itemAsk = null
        packAsk = false
        missedPill = null
    }

    /** Opens the add page from the day or the list. */
    fun openAdd() {
        if (sheet != null || editor != null) return
        if (page != IntakePage.DAY && page != IntakePage.LIST) return
        addQuery = ""
        pages = pages + IntakePage.ADD
    }

    fun changeAddQuery(text: String) {
        if (page == IntakePage.ADD) addQuery = text
    }

    /** Opens the editor with a new or stored draft from the add page or an item page. */
    fun openEditor(draft: IntakeDraft) {
        if ((page != IntakePage.ADD && page !is IntakePage.ITEM) || editor != null) return
        editor = draft
        editorTimeId = null
        editorTimeError = false
        editorAsk = false
        repeatSheet = null
        courseSheet = null
        pages = pages + IntakePage.EDITOR
        packCalendar = false
        packAsk = false
        missedPill = null
        editorReminders = false
    }

    fun changeEditor(draft: IntakeDraft) {
        if (page != IntakePage.EDITOR || editor == null) return
        editor = draft
    }

    /** Opens the reminders page of the editor draft. */
    fun openEditorReminders() {
        if (page != IntakePage.EDITOR || editor == null || editorReminders) return
        editorReminders = true
    }

    /** Returns from the reminders page to the editor keeping the choices in the draft. */
    fun closeEditorReminders() {
        if (editorReminders) editorReminders = false
    }

    fun changeEditorReminder(reminder: IntakeReminder) {
        val current = editor ?: return
        if (page != IntakePage.EDITOR) return
        changeEditor(current.copy(reminder = reminder))
    }

    fun changeEditorName(text: String) {
        val current = editor ?: return
        val oneLine = text.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        changeEditor(current.copy(name = oneLine.take(INTAKE_NAME_LIMIT)))
    }

    /** Chooses a scheme on the scheme page. */
    fun changePackScheme(scheme: PackScheme) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        val repeat = packSchemeRepeat(
            scheme,
            current.packActive,
            current.packEmpty,
            current.packOff,
        )
        changeEditor(
            current.copy(
                packScheme = scheme,
                repeat = repeat ?: current.repeat,
            ),
        )
    }

    fun changePackActive(text: String) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        val next = current.copy(packActive = cleanSheetNumber(text))
        changeEditor(next.copy(repeat = packRepeatOf(next) ?: next.repeat))
    }

    fun stepPackActive(direction: Int) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        val value = stepSheetNumber(current.packActive, direction, PACK_ACTIVE_RANGE)
        val next = current.copy(packActive = value)
        changeEditor(next.copy(repeat = packRepeatOf(next) ?: next.repeat))
    }

    fun changePackEmpty(text: String) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        val next = current.copy(packEmpty = cleanSheetNumber(text))
        changeEditor(next.copy(repeat = packRepeatOf(next) ?: next.repeat))
    }

    fun stepPackEmpty(direction: Int) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        val value = stepSheetNumber(current.packEmpty, direction, PACK_EMPTY_RANGE)
        val next = current.copy(packEmpty = value)
        changeEditor(next.copy(repeat = packRepeatOf(next) ?: next.repeat))
    }

    fun changePackOff(text: String) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        val next = current.copy(packOff = cleanSheetNumber(text))
        changeEditor(next.copy(repeat = packRepeatOf(next) ?: next.repeat))
    }

    fun stepPackOff(direction: Int) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        val value = stepSheetNumber(current.packOff, direction, PACK_OFF_RANGE)
        val next = current.copy(packOff = value)
        changeEditor(next.copy(repeat = packRepeatOf(next) ?: next.repeat))
    }

    fun changePackMode(mode: PackMode) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        changeEditor(current.copy(packMode = mode))
    }

    fun changePackPill(text: String) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        changeEditor(current.copy(packPill = cleanSheetNumber(text)))
    }

    fun stepPackPill(direction: Int) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        val value = stepSheetNumber(current.packPill, direction, packPillRange(current))
        changeEditor(current.copy(packPill = value))
    }

    /** Opens the start date sheet of the scheme page. */
    fun openPackCalendar() {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        if (current.packMode != PackMode.STARTING) return
        if (page != IntakePage.EDITOR || packCalendar) return
        if (repeatSheet != null || courseSheet != null || editorTimeId != null) return
        packCalendar = true
    }

    fun closePackCalendar() {
        if (packCalendar) packCalendar = false
    }

    /** Sets the start day of a new pack; only today or up to 31 days ahead is allowed. */
    fun setPackStart(day: LocalDate, today: LocalDate) {
        val current = editor ?: return
        if (current.kind != IntakeKind.CONTRACEPTIVE) return
        val last = today.plus(DatePeriod(days = PACK_START_DAYS))
        if (day < today || day > last) return
        changeEditor(current.copy(start = day))
        packCalendar = false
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
        if (editorTimeId != null || repeatSheet != null || courseSheet != null || packCalendar) return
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

    /** Opens the "Repeat" sheet of the editor with its working values. */
    fun openRepeatSheet() {
        val current = editor ?: return
        if (page != IntakePage.EDITOR) return
        if (repeatSheet != null || courseSheet != null || editorTimeId != null) return
        repeatSheet = newRepeatSheetDraft(current.repeat)
    }

    /** Closes the "Repeat" sheet without changing the draft. */
    fun closeRepeatSheet() {
        repeatSheet = null
    }

    fun changeRepeatKind(kind: RepeatKind) {
        val current = repeatSheet ?: return
        repeatSheet = current.copy(kind = kind)
    }

    fun toggleRepeatWeekday(day: DayOfWeek) {
        val current = repeatSheet ?: return
        if (current.kind != RepeatKind.WEEKDAYS) return
        val days = if (day in current.weekdays) current.weekdays - day else current.weekdays + day
        repeatSheet = current.copy(weekdays = days)
    }

    fun changeRepeatEveryDays(text: String) {
        val current = repeatSheet ?: return
        repeatSheet = current.copy(everyDays = cleanSheetNumber(text))
    }

    fun stepRepeatEveryDays(direction: Int) {
        val current = repeatSheet ?: return
        repeatSheet = current.copy(
            everyDays = stepSheetNumber(current.everyDays, direction, EVERY_DAYS_RANGE),
        )
    }

    fun changeRepeatBreakOn(text: String) {
        val current = repeatSheet ?: return
        repeatSheet = current.copy(breakOn = cleanSheetNumber(text))
    }

    fun stepRepeatBreakOn(direction: Int) {
        val current = repeatSheet ?: return
        repeatSheet = current.copy(
            breakOn = stepSheetNumber(current.breakOn, direction, BREAK_RANGE),
        )
    }

    fun changeRepeatBreakOff(text: String) {
        val current = repeatSheet ?: return
        repeatSheet = current.copy(breakOff = cleanSheetNumber(text))
    }

    fun stepRepeatBreakOff(direction: Int) {
        val current = repeatSheet ?: return
        repeatSheet = current.copy(
            breakOff = stepSheetNumber(current.breakOff, direction, BREAK_RANGE),
        )
    }

    fun selectRepeatBreakUnit(unit: PeriodUnit) {
        val current = repeatSheet ?: return
        if (current.breakUnit == unit) return
        repeatSheet = current.copy(breakUnit = unit)
    }

    /** Puts the choice of the "Repeat" sheet into the editor draft and closes the sheet. */
    fun finishRepeatSheet() {
        val current = editor ?: return
        if (page != IntakePage.EDITOR) return
        val sheet = repeatSheet ?: return
        val repeat = repeatFromSheet(sheet) ?: return
        editor = current.copy(repeat = repeat)
        repeatSheet = null
    }

    /** Opens the "How long to take" sheet of the editor with its working values. */
    fun openCourseSheet() {
        val current = editor ?: return
        if (page != IntakePage.EDITOR) return
        if (repeatSheet != null || courseSheet != null || editorTimeId != null) return
        courseSheet = newCourseSheetDraft(current.start, current.end)
    }

    /** Closes the "How long to take" sheet without changing the draft. */
    fun closeCourseSheet() {
        courseSheet = null
    }

    fun changeCourseKind(kind: CourseKind) {
        val current = courseSheet ?: return
        courseSheet = current.copy(kind = kind, calendar = null)
    }

    fun openCourseCalendar(target: CourseCalendar) {
        val current = courseSheet ?: return
        if (target == CourseCalendar.UNTIL && current.kind != CourseKind.UNTIL) return
        courseSheet = current.copy(calendar = target)
    }

    fun closeCourseCalendar() {
        val current = courseSheet ?: return
        if (current.calendar != null) courseSheet = current.copy(calendar = null)
    }

    fun changeCourseStart(day: LocalDate, today: LocalDate) {
        val current = courseSheet ?: return
        if (day !in courseStartRange(today)) return
        courseSheet = courseSheetWithStart(current, day).copy(calendar = null)
    }

    fun changeCourseLength(text: String) {
        val current = courseSheet ?: return
        courseSheet = current.copy(length = cleanSheetNumber(text))
    }

    fun stepCourseLength(direction: Int) {
        val current = courseSheet ?: return
        courseSheet = current.copy(
            length = stepSheetNumber(current.length, direction, courseLengthRange(current.unit)),
        )
    }

    fun selectCourseUnit(unit: PeriodUnit) {
        val current = courseSheet ?: return
        courseSheet = courseSheetWithUnit(current, unit)
    }

    fun changeCourseUntil(day: LocalDate, today: LocalDate) {
        val current = courseSheet ?: return
        if (current.kind != CourseKind.UNTIL) return
        if (day !in courseUntilRange(current.start, today)) return
        courseSheet = courseSheetWithUntil(current, day).copy(calendar = null)
    }

    /** Puts the start and end of the "How long to take" sheet into the draft and closes it. */
    fun finishCourseSheet() {
        val current = editor ?: return
        if (page != IntakePage.EDITOR) return
        val sheet = courseSheet ?: return
        val end = courseEndFromSheet(sheet) ?: return
        editor = current.copy(start = sheet.start, end = end)
        courseSheet = null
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

    /** Closes the editor after saving: a new item returns to the day or the list, a stored one back. */
    fun finishEditor() {
        if (page != IntakePage.EDITOR) return
        val isNew = editor?.itemId == null
        editorAsk = false
        pages = if (isNew) {
            if (pages.contains(IntakePage.LIST)) {
                listOf(IntakePage.DAY, IntakePage.LIST)
            } else {
                listOf(IntakePage.DAY)
            }
        } else if (pages.size > 1) {
            pages.dropLast(1)
        } else {
            pages
        }
        editor = null
        editorTimeId = null
        editorTimeError = false
        repeatSheet = null
        courseSheet = null
        packCalendar = false
        editorReminders = false
    }

    /** Chooses the shown month of an item page inside [first]..[current]. */
    fun selectItemMonth(month: YearMonth, first: YearMonth, current: YearMonth) {
        if (page !is IntakePage.ITEM) return
        val clamped = when {
            month < first -> first
            month > current -> current
            else -> month
        }
        itemMonth = if (clamped == current) null else clamped
    }

    /** Opens the question sheet of finishing an item. */
    fun askFinish() {
        if (page is IntakePage.ITEM && itemAsk == null) itemAsk = IntakeItemAsk.FINISH
    }

    /** Opens the question sheet of deleting an item. */
    fun askDelete() {
        if (page is IntakePage.ITEM && itemAsk == null) itemAsk = IntakeItemAsk.DELETE
    }

    fun closeItemAsk() {
        if (itemAsk != null) itemAsk = null
    }

    /** Opens the question sheet of starting a new pack earlier. */
    fun askNewPack() {
        if (page !is IntakePage.ITEM) return
        if (packAsk || itemAsk != null || sheet != null || missedPill != null) return
        packAsk = true
    }

    fun closeNewPackAsk() {
        if (packAsk) packAsk = false
    }

    /** Opens the sheet of an unmarked past pill of a pack. */
    fun openMissedPill(draft: MissedPillDraft) {
        if (page !is IntakePage.ITEM) return
        if (missedPill != null || packAsk || itemAsk != null || sheet != null) return
        missedPill = draft
    }

    fun closeMissedPill() {
        if (missedPill != null) missedPill = null
    }

    /** Leaves the page of an item after it was deleted. */
    fun finishItemDeleted(itemId: String) {
        if (page != IntakePage.ITEM(itemId)) return
        itemAsk = null
        itemMonth = null
        packAsk = false
        missedPill = null
        if (pages.size > 1) pages = pages.dropLast(1)
    }

    /** Opens the day page of [day] from an item page; Back returns to the item. */
    fun openDayFromItem(day: LocalDate, today: LocalDate) {
        if (page !is IntakePage.ITEM) return
        rootDay = selectedDay
        selectedDay = if (day >= today) null else day
        pages = pages + IntakePage.DAY
    }

    private fun popEditor() {
        if (pages.lastOrNull() == IntakePage.EDITOR && pages.size > 1) {
            pages = pages.dropLast(1)
        }
        editor = null
        editorTimeId = null
        editorTimeError = false
        editorAsk = false
        repeatSheet = null
        courseSheet = null
        packCalendar = false
        editorReminders = false
    }

    /** Opens the sheet of one intake; a second open while it is open is ignored. */
    fun openSheet(
        itemId: String,
        day: LocalDate,
        time: LocalTime,
        amount: String,
        takenAt: LocalTime?,
    ) {
        if (sheet != null) return
        if (page != IntakePage.DAY && page !is IntakePage.ITEM) return
        if (page is IntakePage.ITEM && (itemAsk != null || packAsk || missedPill != null)) return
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
        sheet != null || repeatSheet != null || courseSheet != null ||
            editorTimeId != null || editorAsk || itemAsk != null ||
            packCalendar || packAsk || missedPill != null || pages.size > 1

    /**
     * Closes the time sheet of an intake, then the intake sheet, then the editor sheets
     * (a calendar first), the editor TimeSheet and unsaved sheet, then leaves the page.
     * False on the day without a sheet.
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
        val currentCourse = courseSheet
        if (currentCourse != null) {
            if (currentCourse.calendar != null) {
                courseSheet = currentCourse.copy(calendar = null)
            } else {
                courseSheet = null
            }
            return true
        }
        if (repeatSheet != null) {
            repeatSheet = null
            return true
        }
        if (editorTimeId != null) {
            closeEditorTime()
            return true
        }
        if (packCalendar) {
            packCalendar = false
            return true
        }
        if (editorAsk) {
            editorAsk = false
            return true
        }
        if (packAsk) {
            packAsk = false
            return true
        }
        if (missedPill != null) {
            missedPill = null
            return true
        }
        if (itemAsk != null) {
            itemAsk = null
            return true
        }
        when (page) {
            IntakePage.EDITOR -> {
                val current = editor
                if (editorReminders) {
                    editorReminders = false
                } else if (current != null && current.changed) {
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
            IntakePage.LIST -> {
                if (pages.size > 1) pages = pages.dropLast(1)
                return true
            }
            is IntakePage.ITEM -> {
                if (pages.size > 1) pages = pages.dropLast(1)
                itemMonth = null
                itemAsk = null
                return true
            }
            IntakePage.DAY -> {
                if (pages.size > 1) {
                    pages = pages.dropLast(1)
                    selectedDay = rootDay
                    rootDay = null
                    return true
                }
                return false
            }
        }
    }

    /** Whether the person can leave by the bar: the day is open and no sheet is open. */
    fun canLeaveByBar(): Boolean = sheet == null && page == IntakePage.DAY

    /** Resets the screen completely when it is left for Home, the menu or another tab. */
    fun leave() {
        clearCalendarReturn()
        clearCurrent()
    }

    /**
     * Leaves the day opened from the calendar on Back: restores the day, the pages and
     * the root day that were under the calendar.
     */
    fun leaveToCalendar() {
        val restore = hasCalendarReturn
        val savedDay = returnSelectedDay
        val savedPages = returnPages
        val savedRootDay = returnRootDay
        clearCalendarReturn()
        clearCurrent()
        if (restore) {
            selectedDay = savedDay
            pages = savedPages
            rootDay = savedRootDay
        }
    }

    private fun clearCalendarReturn() {
        hasCalendarReturn = false
        returnSelectedDay = null
        returnPages = listOf(IntakePage.DAY)
        returnRootDay = null
    }

    private fun clearCurrent() {
        sheet = null
        selectedDay = null
        pages = listOf(IntakePage.DAY)
        addQuery = ""
        editor = null
        editorTimeId = null
        editorTimeError = false
        editorAsk = false
        repeatSheet = null
        courseSheet = null
        itemMonth = null
        itemAsk = null
        rootDay = null
        packCalendar = false
        packAsk = false
        missedPill = null
        editorReminders = false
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
        ArrayList(pages.map { page -> encodeIntakePage(page) }),
        addQuery,
        editor != null,
        editor?.let { draftValues(it) } ?: emptyList<Any>(),
        editor?.initial?.let { draftValues(it) } ?: emptyList<Any>(),
        editorTimeId ?: -1,
        editorTimeError,
        editorAsk,
        repeatSheet?.let { sheet -> repeatSheetValues(sheet) } ?: emptyList<Any>(),
        courseSheet?.let { sheet -> courseSheetValues(sheet) } ?: emptyList<Any>(),
        itemMonth?.let { month -> "${month.year}-${month.month}" } ?: "",
        itemAsk?.name ?: "",
        rootDay?.toString() ?: "",
        packCalendar,
        packAsk,
        missedPill?.let { list ->
            arrayListOf<Any>(
                list.itemId,
                list.day.toString(),
                list.pillNumber,
                list.time.hour,
                list.time.minute,
                list.amountMilli,
            )
        } ?: arrayListOf<Any>(),
        editorReminders,
        calendarMonth?.let { month -> "${month.year}-${month.month}" } ?: "",
        calendarDay?.toString() ?: "",
        hasCalendarReturn,
        returnSelectedDay?.toString() ?: "",
        ArrayList(returnPages.map { page -> encodeIntakePage(page) }),
        returnRootDay?.toString() ?: "",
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
            val savedPages = pageNames.mapNotNull { name -> decodeIntakePage(name) }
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
            var restoredPages = savedPages.ifEmpty { listOf(IntakePage.DAY) }
            if (restoredPages.first() != IntakePage.DAY) {
                restoredPages = listOf(IntakePage.DAY) + restoredPages
            }
            if (restoredPages.last() == IntakePage.EDITOR && restoredEditor == null) {
                restoredPages = restoredPages.dropLast(1).ifEmpty { listOf(IntakePage.DAY) }
            }
            val page = restoredPages.last()
            val hasItem = restoredPages.any { it is IntakePage.ITEM }
            val itemMonth = if (hasItem) {
                (values.getOrNull(12) as? String)?.let { text -> parseYearMonth(text) }
            } else {
                null
            }
            val itemAsk = if (page is IntakePage.ITEM) {
                (values.getOrNull(13) as? String)
                    ?.let { name -> IntakeItemAsk.entries.firstOrNull { it.name == name } }
            } else {
                null
            }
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
            val sheetAllowed = page == IntakePage.EDITOR && restoredEditor != null
            val restoredRepeat = if (sheetAllowed) {
                (values.getOrNull(10) as? List<*>)?.let { repeatSheetFromValues(it) }
            } else {
                null
            }
            val restoredCourse = if (sheetAllowed && restoredRepeat == null) {
                (values.getOrNull(11) as? List<*>)?.let { courseSheetFromValues(it) }
            } else {
                null
            }
            val restoredPackCalendar = page == IntakePage.EDITOR &&
                restoredEditor?.kind == IntakeKind.CONTRACEPTIVE &&
                restoredEditor.packMode == PackMode.STARTING &&
                (values.getOrNull(15) as? Boolean ?: false)
            val restoredPackAsk = page is IntakePage.ITEM &&
                sheet == null &&
                restoredPackCalendar.not() &&
                (values.getOrNull(16) as? Boolean ?: false)
            val restoredMissed = if (
                page is IntakePage.ITEM &&
                sheet == null &&
                itemAsk == null &&
                !restoredPackCalendar &&
                !restoredPackAsk
            ) {
                (values.getOrNull(17) as? List<*>)?.let { missedPillFromValues(it) }
            } else {
                null
            }
            val savedCalendarMonth = (values.getOrNull(19) as? String)
                ?.takeIf { it.isNotEmpty() }
                ?.let { text -> parseYearMonth(text) }
            val savedCalendarDay = parseLocalDate(values.getOrNull(20))
            val savedHasReturn = values.getOrNull(21) as? Boolean ?: false
            val savedReturnDay = parseLocalDate(values.getOrNull(22))
            val savedReturnPages = (values.getOrNull(23) as? List<*>)
                ?.mapNotNull { name -> (name as? String)?.let(::decodeIntakePage) }
                .orEmpty()
                .ifEmpty { listOf(IntakePage.DAY) }
            val savedReturnRootDay = parseLocalDate(values.getOrNull(24))
            return IntakeState(
                selectedDay = selectedDay,
                sheet = sheet,
                pages = restoredPages,
                addQuery = if (page == IntakePage.ADD || page == IntakePage.EDITOR) addQuery else "",
                editor = if (page == IntakePage.EDITOR) restoredEditor else null,
                editorTimeId = timeId,
                editorTimeError = timeError,
                editorAsk = ask,
                repeatSheet = restoredRepeat,
                courseSheet = restoredCourse,
                itemMonth = itemMonth,
                itemAsk = itemAsk,
                rootDay = parseLocalDate(values.getOrNull(14)),
                packCalendar = restoredPackCalendar,
                packAsk = restoredPackAsk,
                missedPill = restoredMissed,
                editorReminders = page == IntakePage.EDITOR &&
                    restoredEditor != null &&
                    (values.getOrNull(18) as? Boolean ?: false),
                calendarMonth = savedCalendarMonth,
                calendarDay = savedCalendarDay,
                hasCalendarReturn = savedHasReturn,
                returnSelectedDay = savedReturnDay,
                returnPages = savedReturnPages,
                returnRootDay = savedReturnRootDay,
            )
        }

        private fun missedPillFromValues(raw: List<*>): MissedPillDraft? {
            if (raw.size < 6) return null
            val itemId = raw[0] as? String ?: return null
            val day = parseLocalDate(raw[1]) ?: return null
            val number = raw[2] as? Int ?: return null
            val hour = raw[3] as? Int ?: return null
            val minute = raw[4] as? Int ?: return null
            val amount = raw[5] as? Int ?: return null
            if (itemId.isEmpty() || number < 1 || hour !in 0..23 || minute !in 0..59) return null
            if (amount < 1) return null
            return MissedPillDraft(itemId, day, number, LocalTime(hour, minute), amount)
        }

        private fun parseLocalDate(value: Any?): LocalDate? =
            (value as? String)?.let { text -> runCatching { LocalDate.parse(text) }.getOrNull() }

        private fun parseYearMonth(text: String): YearMonth? {
            val parts = text.split("-")
            if (parts.size != 2) return null
            val year = parts[0].toIntOrNull() ?: return null
            val month = parts[1].toIntOrNull() ?: return null
            if (month !in 1..12 || year !in 1..9999) return null
            return YearMonth(year, month)
        }

        private fun repeatSheetValues(sheet: RepeatSheetDraft): ArrayList<Any> = arrayListOf(
            sheet.kind.name,
            ArrayList(sheet.weekdays.sortedBy { it.ordinal }.map { it.ordinal }),
            sheet.everyDays,
            sheet.breakOn,
            sheet.breakOff,
            sheet.breakUnit.name,
        )

        private fun repeatSheetFromValues(raw: List<*>): RepeatSheetDraft? {
            if (raw.size < 6) return null
            val kind = RepeatKind.entries.firstOrNull { it.name == raw[0] as? String } ?: return null
            val dayValues: List<*> = (raw[1] as? List<*>) ?: emptyList<Any?>()
            val days = dayValues
                .mapNotNull { value ->
                    val ordinal = value as? Int ?: return@mapNotNull null
                    DayOfWeek.entries.getOrNull(ordinal)
                }
                .toSet()
            val unit = PeriodUnit.entries.firstOrNull { it.name == raw[5] as? String }
                ?: PeriodUnit.DAY
            return RepeatSheetDraft(
                kind = kind,
                weekdays = days,
                everyDays = raw[2] as? String ?: "2",
                breakOn = raw[3] as? String ?: "10",
                breakOff = raw[4] as? String ?: "5",
                breakUnit = unit,
            )
        }

        private fun courseSheetValues(sheet: CourseSheetDraft): ArrayList<Any> = arrayListOf(
            sheet.kind.name,
            sheet.start.toString(),
            sheet.length,
            sheet.unit.name,
            sheet.until.toString(),
            sheet.calendar?.name.orEmpty(),
        )

        private fun courseSheetFromValues(raw: List<*>): CourseSheetDraft? {
            if (raw.size < 6) return null
            val kind = CourseKind.entries.firstOrNull { it.name == raw[0] as? String } ?: return null
            val start = parseLocalDate(raw[1]) ?: return null
            val unit = PeriodUnit.entries.firstOrNull { it.name == raw[3] as? String }
                ?: PeriodUnit.DAY
            val until = parseLocalDate(raw[4]) ?: return null
            val calendar = (raw[5] as? String)?.takeIf { it.isNotEmpty() }
                ?.let { name -> CourseCalendar.entries.firstOrNull { it.name == name } }
            return CourseSheetDraft(
                kind = kind,
                start = start,
                length = raw[2] as? String ?: "30",
                unit = unit,
                until = if (until < start) start else until,
                calendar = calendar,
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
            draft.restartOnSave,
            draft.packScheme?.name.orEmpty(),
            draft.packActive,
            draft.packEmpty,
            draft.packOff,
            draft.packMode.name,
            draft.packPill,
            draft.reminder.on,
            encodeDraftReminderMode(draft.reminder.mode),
            draft.reminder.nightRepeats,
            draft.reminder.showName,
        )

        private fun encodeDraftReminderMode(mode: ReminderMode?): String = when (mode) {
            null -> ""
            ReminderMode.Once -> "once"
            is ReminderMode.Repeat -> mode.minutes.toString()
        }

        private fun decodeDraftReminderMode(text: String?): ReminderMode? = when {
            text.isNullOrEmpty() -> null
            text == "once" -> ReminderMode.Once
            else -> text.toIntOrNull()?.let { minutes ->
                runCatching { ReminderMode.Repeat(minutes) }.getOrNull()
            }
        }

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
            val packScheme = (raw.getOrNull(13) as? String)
                ?.takeIf { it.isNotEmpty() }
                ?.let { value -> PackScheme.entries.firstOrNull { it.name == value } }
            val packMode = (raw.getOrNull(17) as? String)
                ?.let { value -> PackMode.entries.firstOrNull { it.name == value } }
                ?: PackMode.STARTING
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
                restartOnSave = raw.getOrNull(12) as? Boolean ?: false,
                packScheme = packScheme,
                packActive = raw.getOrNull(14) as? String ?: "21",
                packEmpty = raw.getOrNull(15) as? String ?: "0",
                packOff = raw.getOrNull(16) as? String ?: "0",
                packMode = packMode,
                packPill = raw.getOrNull(18) as? String ?: "1",
                reminder = IntakeReminder(
                    on = raw.getOrNull(19) as? Boolean ?: true,
                    mode = decodeDraftReminderMode(raw.getOrNull(20) as? String),
                    nightRepeats = raw.getOrNull(21) as? Boolean ?: false,
                    showName = raw.getOrNull(22) as? Boolean ?: false,
                ),
            )
        }
    }
}
