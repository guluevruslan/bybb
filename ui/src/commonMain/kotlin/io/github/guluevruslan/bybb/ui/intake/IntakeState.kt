package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.ui.food.FIRST_FOOD_DAY
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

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
    editorMealId: Int? = null,
    editorAsk: Boolean = false,
    repeatSheet: RepeatSheetDraft? = null,
    courseSheet: CourseSheetDraft? = null,
    leadSheet: LeadSheetDraft? = null,
    itemMonth: YearMonth? = null,
    itemAsk: IntakeItemAsk? = null,
    rootDay: LocalDate? = null,
    editorReminders: Boolean = false,
    calendarMonth: YearMonth? = null,
    calendarDay: LocalDate? = null,
    hasCalendarReturn: Boolean = false,
    returnSelectedDay: LocalDate? = null,
    returnPages: List<IntakePage> = listOf(IntakePage.DAY),
    returnRootDay: LocalDate? = null,
    itemFromCalendar: Boolean = false,
    editorStartCalendar: Boolean = false,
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

    /** The time whose relation to food sheet is open in the editor, or null. */
    var editorMealId: Int? by mutableStateOf(editorMealId)
        private set

    /** True when the unsaved changes sheet of the editor is open. */
    var editorAsk: Boolean by mutableStateOf(editorAsk)
        private set

    /** True when the start calendar of the editor is open. */
    var editorStartCalendar: Boolean by mutableStateOf(editorStartCalendar)
        private set

    /** The open "Repeat" sheet with its working values, or null when closed. */
    var repeatSheet: RepeatSheetDraft? by mutableStateOf(repeatSheet)
        private set

    /** The open "How long to take" sheet with its working values, or null when closed. */
    var courseSheet: CourseSheetDraft? by mutableStateOf(courseSheet)
        private set

    /** The open "How long before" sheet of a supplement reminder, or null when closed. */
    var leadSheet: LeadSheetDraft? by mutableStateOf(leadSheet)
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

    /** True while the reminders page of the open editor draft is shown. */
    var editorReminders: Boolean by mutableStateOf(editorReminders)
        private set

    /** The month of the intakes calendar; null means the current month. */
    var calendarMonth: YearMonth? by mutableStateOf(calendarMonth)
        private set

    /** The selected day of the intakes calendar, or null when none is selected. */
    var calendarDay: LocalDate? by mutableStateOf(calendarDay)
        private set

    // Transient cache of the calendar data, so that returning from an item page draws
    // the same list at once and keeps the scroll position through the first frame.
    internal var calendarItemsCache: List<IntakeItem>? = null
    internal var calendarRecordsCache: List<IntakeRecord>? = null
    internal var calendarRecordsMonth: YearMonth? = null

    /** True when the day page was opened from the calendar and a return state is kept. */
    internal var hasCalendarReturn: Boolean = hasCalendarReturn
        private set

    internal var returnSelectedDay: LocalDate? = returnSelectedDay
        private set

    internal var returnPages: List<IntakePage> = returnPages
        private set

    internal var returnRootDay: LocalDate? = returnRootDay
        private set

    /** True when the item page on top of the day was opened from the calendar. */
    internal var itemFromCalendar: Boolean by mutableStateOf(itemFromCalendar)
        private set

    /** True while a write is in flight; a second tap must not write again. */
    var saving: Boolean by mutableStateOf(false)
        private set

    /** The shown page. */
    val page: IntakePage get() = pages.lastOrNull() ?: IntakePage.DAY

    /** True when a mark may be written for [day]: today or earlier. */
    fun canWriteMark(day: LocalDate, today: LocalDate): Boolean = day <= today

    /** The day the screen shows: today while no other day is opened. */
    fun day(today: LocalDate): LocalDate = selectedDay ?: today

    /** Returns to today, which then follows midnight again. */
    fun backToToday() {
        selectedDay = null
    }

    /** Opens the previous day; never goes before [FIRST_FOOD_DAY]. */
    fun previous(today: LocalDate) {
        val current = day(today)
        if (current <= FIRST_FOOD_DAY) return
        selectedDay = LocalDate.fromEpochDays(current.toEpochDays() - 1)
    }

    /** Opens the next day up to 12 months ahead; coming back to today follows it again. */
    fun next(today: LocalDate) {
        val current = day(today)
        val limit = intakeFutureDayLimit(today)
        if (current >= limit) return
        val nextDay = LocalDate.fromEpochDays(current.toEpochDays() + 1)
        selectedDay = if (nextDay == today) null else nextDay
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

    /** Shows [target] in the intakes calendar; never more than 12 months ahead, and clears the day. */
    fun changeCalendarMonth(target: YearMonth, today: LocalDate) {
        val current = YearMonth.of(today)
        if (target > intakeFutureMonthLimit(today)) return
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

    /**
     * Opens the page of [itemId] from the intakes calendar on top of it. Leaving keeps
     * the calendar as it is; [leave] restores the day that was open under the calendar.
     */
    fun openItemFromCalendar(itemId: String) {
        if (itemId.isEmpty()) return
        hasCalendarReturn = true
        returnSelectedDay = selectedDay
        returnPages = pages
        returnRootDay = rootDay
        clearCurrent()
        pages = listOf(IntakePage.DAY, IntakePage.ITEM(itemId))
        itemMonth = null
        itemAsk = null
        itemFromCalendar = true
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

    /** Opens the editor with a new or stored draft from the add, day or item page. */
    fun openEditor(draft: IntakeDraft) {
        if (editor != null) return
        val allowed = when (page) {
            IntakePage.ADD, is IntakePage.ITEM -> true
            IntakePage.DAY -> sheet == null
            else -> false
        }
        if (!allowed) return
        editor = draft
        editorTimeId = null
        editorTimeError = false
        editorMealId = null
        editorAsk = false
        repeatSheet = null
        courseSheet = null
        leadSheet = null
        pages = pages + IntakePage.EDITOR
        editorReminders = false
        editorStartCalendar = false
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
        leadSheet = null
    }

    /** Opens the lead sheet of the reminders page with the stored or default lead time. */
    fun openLeadSheet() {
        val current = editor ?: return
        if (page != IntakePage.EDITOR || !editorReminders) return
        if (
            leadSheet != null || repeatSheet != null || courseSheet != null ||
            editorTimeId != null || editorMealId != null || editorAsk ||
            editorStartCalendar
        ) {
            return
        }
        val before = current.reminder.beforeMinutes
        val minutes = before ?: LEAD_DEFAULT_MINUTES
        leadSheet = LeadSheetDraft(
            minutes = minutes.coerceIn(1, LEAD_MINUTES_MAX),
            own = before != null && before !in LEAD_PRESET_MINUTES,
        )
    }

    /** Closes the lead sheet without changing the draft. */
    fun closeLeadSheet() {
        leadSheet = null
    }

    /** Chooses a preset lead time in the open lead sheet. */
    fun changeLeadMinutes(minutes: Int) {
        val current = leadSheet ?: return
        leadSheet = current.copy(
            minutes = minutes.coerceIn(1, LEAD_MINUTES_MAX),
            own = false,
            ownOpen = false,
        )
    }

    /** Opens the duration wheels of the own lead time. */
    fun openLeadOwnTime() {
        val current = leadSheet ?: return
        if (!current.ownOpen) leadSheet = current.copy(ownOpen = true)
    }

    /** Closes the duration wheels of the own lead time without changing the sheet. */
    fun closeLeadOwnTime() {
        val current = leadSheet ?: return
        if (current.ownOpen) leadSheet = current.copy(ownOpen = false)
    }

    /** Stores the own lead time chosen in the wheels and returns to the chips. */
    fun setLeadOwnTime(minutes: Int) {
        val current = leadSheet ?: return
        leadSheet = current.copy(
            minutes = minutes.coerceIn(1, LEAD_MINUTES_MAX),
            own = true,
            ownOpen = false,
        )
    }

    /** Puts the lead time of the sheet into the editor reminder and closes the sheet. */
    fun finishLeadSheet() {
        val current = editor ?: return
        if (page != IntakePage.EDITOR) return
        val sheet = leadSheet ?: return
        if (sheet.ownOpen) return
        editor = current.copy(
            reminder = current.reminder.copy(
                beforeMinutes = sheet.minutes.coerceIn(1, LEAD_MINUTES_MAX),
            ),
        )
        leadSheet = null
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

    fun changeEditorUnit(unit: DoseUnit) {
        val current = editor ?: return
        if (current.itemId != null) return
        changeEditor(changeIntakeUnit(current, unit))
    }

    /** Changes the relation to food of the time [id] of the editor draft. */
    fun changeEditorMeal(id: Int, meal: MealRelation) {
        val current = editor ?: return
        changeEditor(changeDraftMeal(current, id, meal))
    }

    /** Opens the relation to food sheet of the time [id] of the editor. */
    fun openEditorMeal(id: Int) {
        val current = editor ?: return
        if (page != IntakePage.EDITOR) return
        if (
            editorMealId != null ||
            editorTimeId != null ||
            repeatSheet != null ||
            courseSheet != null ||
            leadSheet != null
        ) return
        if (current.times.none { it.id == id }) return
        if (editorStartCalendar) return
        editorMealId = id
    }

    /** Closes the relation to food sheet without changing the draft. */
    fun closeEditorMeal() {
        editorMealId = null
    }

    /** Saves [meal] into the time whose relation sheet is open and closes the sheet. */
    fun setEditorMeal(meal: MealRelation) {
        val current = editor ?: return
        val id = editorMealId ?: return
        if (page != IntakePage.EDITOR) return
        editorMealId = null
        if (current.times.none { it.id == id }) return
        changeEditor(changeDraftMeal(current, id, meal))
    }

    fun changeEditorAmount(id: Int, text: String, language: String = "ru") {
        val current = editor ?: return
        changeEditor(changeDraftAmount(current, id, text, language))
    }

    fun addEditorTime() {
        val current = editor ?: return
        val next = addDraftTime(current) ?: return
        changeEditor(next)
    }

    fun openEditorTime(id: Int) {
        val current = editor ?: return
        if (
            editorTimeId != null ||
            editorMealId != null ||
            repeatSheet != null ||
            courseSheet != null ||
            leadSheet != null
        ) return
        if (current.times.none { it.id == id }) return
        if (editorStartCalendar) return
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
        if (
            repeatSheet != null || courseSheet != null || leadSheet != null || editorTimeId != null ||
            editorMealId != null || editorStartCalendar
        ) {
            return
        }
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
        if (
            repeatSheet != null || courseSheet != null || leadSheet != null || editorTimeId != null ||
            editorMealId != null || editorStartCalendar
        ) {
            return
        }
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

    /** Opens the start calendar of the editor. */
    fun openEditorStartCalendar() {
        val current = editor ?: return
        if (page != IntakePage.EDITOR) return
        if (
            editorStartCalendar || repeatSheet != null || courseSheet != null || leadSheet != null ||
            editorTimeId != null || editorMealId != null || editorAsk
        ) {
            return
        }
        editorStartCalendar = true
    }

    /** Closes the start calendar without changing the draft. */
    fun closeEditorStartCalendar() {
        if (editorStartCalendar) editorStartCalendar = false
    }

    /** Stores the chosen start in the editor draft; an "until" date before it moves to it. */
    fun changeEditorStart(day: LocalDate, today: LocalDate) {
        val current = editor ?: return
        if (page != IntakePage.EDITOR) return
        if (day !in courseStartRange(today)) return
        editor = current.copy(
            start = day,
            end = courseEndWithStart(current.end, day),
        )
        editorStartCalendar = false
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
        editorMealId = null
        editorAsk = false
        repeatSheet = null
        courseSheet = null
        leadSheet = null
        editorReminders = false
        editorStartCalendar = false
    }

    /** Chooses the shown month of an item page inside [first]..[last]; null means [current]. */
    fun selectItemMonth(
        month: YearMonth,
        first: YearMonth,
        current: YearMonth,
        last: YearMonth = current,
    ) {
        if (page !is IntakePage.ITEM) return
        val clamped = when {
            month < first -> first
            month > last -> last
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

    /** Leaves the page of an item after it was deleted. */
    fun finishItemDeleted(itemId: String) {
        if (page != IntakePage.ITEM(itemId)) return
        itemAsk = null
        itemMonth = null
        itemFromCalendar = false
        if (pages.size > 1) pages = pages.dropLast(1)
    }

    /** Opens the day page of [day] from an item page; Back returns to the item. */
    fun openDayFromItem(day: LocalDate, today: LocalDate) {
        if (page !is IntakePage.ITEM) return
        if (day > intakeFutureDayLimit(today)) return
        rootDay = selectedDay
        selectedDay = if (day == today) null else day
        pages = pages + IntakePage.DAY
    }

    private fun popEditor() {
        if (pages.lastOrNull() == IntakePage.EDITOR && pages.size > 1) {
            pages = pages.dropLast(1)
        }
        editor = null
        editorTimeId = null
        editorTimeError = false
        editorMealId = null
        editorAsk = false
        repeatSheet = null
        courseSheet = null
        leadSheet = null
        editorReminders = false
        editorStartCalendar = false
    }

    /** Opens the sheet of one intake; a second open while it is open is ignored. */
    fun openSheet(
        itemId: String,
        day: LocalDate,
        time: LocalTime,
        amount: String,
        takenAt: LocalTime?,
        today: LocalDate? = null,
    ) {
        if (sheet != null) return
        if (today != null && day > today) return
        if (page != IntakePage.DAY && page !is IntakePage.ITEM) return
        if (page is IntakePage.ITEM && itemAsk != null) return
        sheet = IntakeSheetDraft(
            itemId = itemId,
            day = day,
            time = time,
            amount = amount,
            takenAt = takenAt,
            timeOpen = false,
        )
    }

    fun changeAmount(text: String, unit: DoseUnit? = null, language: String = "ru") {
        val current = sheet ?: return
        sheet = current.copy(
            amount = cleanIntakeAmountInput(
                text,
                language = language,
                digitsOnly = unit == DoseUnit.CAPSULE,
            ),
        )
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
        sheet != null || repeatSheet != null || courseSheet != null || leadSheet != null ||
            editorStartCalendar ||
            editorTimeId != null || editorMealId != null || editorAsk || itemAsk != null || pages.size > 1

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
        val currentLead = leadSheet
        if (currentLead != null) {
            if (currentLead.ownOpen) {
                leadSheet = currentLead.copy(ownOpen = false)
            } else {
                leadSheet = null
            }
            return true
        }
        if (editorStartCalendar) {
            editorStartCalendar = false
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
        if (editorMealId != null) {
            closeEditorMeal()
            return true
        }
        if (editorAsk) {
            editorAsk = false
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
                if (itemFromCalendar && pages.size == 2) {
                    itemFromCalendar = false
                    return false
                }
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
        itemFromCalendar = false
        addQuery = ""
        editor = null
        editorTimeId = null
        editorTimeError = false
        editorMealId = null
        editorAsk = false
        repeatSheet = null
        courseSheet = null
        leadSheet = null
        itemMonth = null
        itemAsk = null
        rootDay = null
        editorReminders = false
        editorStartCalendar = false
    }

    fun beginWrite(): Boolean {
        if (saving) return false
        saving = true
        return true
    }

    fun endWrite() {
        saving = false
    }

    /** The state as named maps. */
    fun saveValues(): HashMap<String, Any> = saveIntakeState(this)

    companion object {
        val Saver: Saver<IntakeState, Any> = IntakeStateSaver

        fun restore(values: Map<*, *>?): IntakeState = restoreIntakeState(values)
    }
}
