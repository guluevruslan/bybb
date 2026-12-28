package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.intake.validRemindBeforeMinutes
import io.github.guluevruslan.bybb.ui.common.SavedValues
import io.github.guluevruslan.bybb.ui.common.savedMap
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/**
 * Saves the intake state as named maps instead of a positional list, so a new
 * field cannot shift the values of another object.
 */
internal object IntakeStateSaver : Saver<IntakeState, Any> {
    override fun SaverScope.save(value: IntakeState): Any? = saveIntakeState(value)

    override fun restore(value: Any): IntakeState? = restoreIntakeState(value as? Map<*, *>)
}

internal fun saveIntakeState(state: IntakeState): HashMap<String, Any> = savedMap(
    "selectedDay" to state.selectedDay?.toString(),
    "sheet" to state.sheet?.let(::saveSheet),
    "pages" to state.pages.map(::encodeIntakePage),
    "addQuery" to state.addQuery,
    "editor" to state.editor?.let { draft -> saveDraft(draft, includeInitial = true) },
    "editorTimeId" to state.editorTimeId,
    "editorTimeError" to state.editorTimeError,
    "editorMealId" to state.editorMealId,
    "editorAsk" to state.editorAsk,
    "editorReminders" to state.editorReminders,
    "editorStartCalendar" to state.editorStartCalendar,
    "repeatSheet" to state.repeatSheet?.let(::saveRepeatSheet),
    "courseSheet" to state.courseSheet?.let(::saveCourseSheet),
    "leadSheet" to state.leadSheet?.let(::saveLeadSheet),
    "itemMonth" to state.itemMonth?.let(::formatYearMonth),
    "itemAsk" to state.itemAsk?.name,
    "rootDay" to state.rootDay?.toString(),
    "itemFromCalendar" to state.itemFromCalendar,
    "calendar" to savedMap(
        "month" to state.calendarMonth?.let(::formatYearMonth),
        "day" to state.calendarDay?.toString(),
        "hasReturn" to state.hasCalendarReturn,
        "returnSelectedDay" to state.returnSelectedDay?.toString(),
        "returnPages" to state.returnPages.map(::encodeIntakePage),
        "returnRootDay" to state.returnRootDay?.toString(),
    ),
)

internal fun restoreIntakeState(values: Map<*, *>?): IntakeState {
    if (values == null || values.isEmpty()) return IntakeState()
    val root = SavedValues(values)
    val sheet = root.childOrNull("sheet")?.let(::restoreSheet)
    val savedPages = root.list("pages")
        ?.mapNotNull { name -> (name as? String)?.let(::decodeIntakePage) }
        .orEmpty()
    val savedEditor = root.childOrNull("editor")?.let(::restoreDraft)
    var restoredPages = savedPages.ifEmpty { listOf(IntakePage.DAY) }
    if (restoredPages.first() != IntakePage.DAY) {
        restoredPages = listOf(IntakePage.DAY) + restoredPages
    }
    if (restoredPages.last() == IntakePage.EDITOR && savedEditor == null) {
        restoredPages = restoredPages.dropLast(1).ifEmpty { listOf(IntakePage.DAY) }
    }
    val page = restoredPages.last()
    val editor = if (page == IntakePage.EDITOR) savedEditor else null
    val savedTimeId = root.int("editorTimeId")
    val timeId = if (editor != null && savedTimeId != null && editor.times.any { it.id == savedTimeId }) {
        savedTimeId
    } else {
        null
    }
    val timeError = timeId != null && (root.boolean("editorTimeError") ?: false)
    val savedMealId = root.int("editorMealId")
    val mealId = if (editor != null && savedMealId != null && editor.times.any { it.id == savedMealId }) {
        savedMealId
    } else {
        null
    }
    val ask = editor != null && (root.boolean("editorAsk") ?: false)
    val reminders = editor != null && (root.boolean("editorReminders") ?: false)
    val restoredRepeat = if (editor != null) {
        root.childOrNull("repeatSheet")?.let(::restoreRepeatSheet)
    } else {
        null
    }
    val restoredCourse = if (editor != null && restoredRepeat == null) {
        root.childOrNull("courseSheet")?.let(::restoreCourseSheet)
    } else {
        null
    }
    val restoredLead = if (editor != null && reminders && restoredRepeat == null && restoredCourse == null) {
        root.childOrNull("leadSheet")?.let(::restoreLeadSheet)
    } else {
        null
    }
    val startCalendar = editor != null &&
        restoredRepeat == null &&
        restoredCourse == null &&
        (root.boolean("editorStartCalendar") ?: false)
    val hasItem = restoredPages.any { it is IntakePage.ITEM }
    val itemMonth = if (hasItem) root.yearMonth("itemMonth") else null
    val itemAsk = if (page is IntakePage.ITEM) root.enumOf<IntakeItemAsk>("itemAsk") else null
    val calendar = root.child("calendar")
    val returnPages = calendar.list("returnPages")
        ?.mapNotNull { name -> (name as? String)?.let(::decodeIntakePage) }
        .orEmpty()
        .ifEmpty { listOf(IntakePage.DAY) }
    return IntakeState(
        selectedDay = root.date("selectedDay"),
        sheet = sheet,
        pages = restoredPages,
        addQuery = if (page == IntakePage.ADD || page == IntakePage.EDITOR) {
            root.string("addQuery") ?: ""
        } else {
            ""
        },
        editor = editor,
        editorTimeId = timeId,
        editorTimeError = timeError,
        editorMealId = mealId,
        editorAsk = ask,
        repeatSheet = restoredRepeat,
        courseSheet = restoredCourse,
        leadSheet = restoredLead,
        itemMonth = itemMonth,
        itemAsk = itemAsk,
        rootDay = root.date("rootDay"),
        editorReminders = reminders,
        editorStartCalendar = startCalendar,
        calendarMonth = calendar.yearMonth("month"),
        calendarDay = calendar.date("day"),
        hasCalendarReturn = calendar.boolean("hasReturn") ?: false,
        returnSelectedDay = calendar.date("returnSelectedDay"),
        returnPages = returnPages,
        returnRootDay = calendar.date("returnRootDay"),
        itemFromCalendar = (root.boolean("itemFromCalendar") ?: false) &&
            restoredPages.size >= 2 &&
            restoredPages[1] is IntakePage.ITEM,
    )
}

private fun formatYearMonth(month: YearMonth): String = "${month.year}-${month.month}"

private fun minutesToTime(minutes: Int): LocalTime = LocalTime(minutes / 60, minutes % 60)

private fun saveSheet(sheet: IntakeSheetDraft): HashMap<String, Any> = savedMap(
    "itemId" to sheet.itemId,
    "day" to sheet.day.toString(),
    "time" to sheet.time.hour * 60 + sheet.time.minute,
    "amount" to sheet.amount,
    "takenAt" to sheet.takenAt?.let { time -> time.hour * 60 + time.minute },
    "timeOpen" to sheet.timeOpen,
)

private fun restoreSheet(values: SavedValues): IntakeSheetDraft? {
    val itemId = values.string("itemId") ?: ""
    val day = values.date("day") ?: return null
    val minutes = values.int("time")?.takeIf { it in 0..1439 } ?: return null
    if (itemId.isEmpty()) return null
    val takenAt = values.int("takenAt")?.takeIf { it in 0..1439 }?.let(::minutesToTime)
    return IntakeSheetDraft(
        itemId = itemId,
        day = day,
        time = minutesToTime(minutes),
        amount = values.string("amount") ?: "",
        takenAt = takenAt,
        timeOpen = values.boolean("timeOpen") ?: false,
    )
}

private fun saveRepeatSheet(sheet: RepeatSheetDraft): HashMap<String, Any> = savedMap(
    "kind" to sheet.kind.name,
    "weekdays" to sheet.weekdays.sortedBy { it.ordinal }.map { it.ordinal },
    "everyDays" to sheet.everyDays,
    "breakOn" to sheet.breakOn,
    "breakOff" to sheet.breakOff,
    "breakUnit" to sheet.breakUnit.name,
)

private fun restoreRepeatSheet(values: SavedValues): RepeatSheetDraft? {
    val kind = values.enumOf<RepeatKind>("kind") ?: return null
    val days = values.list("weekdays")
        ?.mapNotNull { value ->
            val ordinal = value as? Int ?: return@mapNotNull null
            DayOfWeek.entries.getOrNull(ordinal)
        }
        ?.toSet()
        .orEmpty()
    return RepeatSheetDraft(
        kind = kind,
        weekdays = days,
        everyDays = values.string("everyDays") ?: "2",
        breakOn = values.string("breakOn") ?: "10",
        breakOff = values.string("breakOff") ?: "5",
        breakUnit = values.enumOf<PeriodUnit>("breakUnit") ?: PeriodUnit.DAY,
    )
}

private fun saveLeadSheet(sheet: LeadSheetDraft): HashMap<String, Any> = savedMap(
    "minutes" to sheet.minutes,
    "own" to sheet.own,
    "ownOpen" to sheet.ownOpen,
)

private fun restoreLeadSheet(values: SavedValues): LeadSheetDraft? {
    val minutes = values.int("minutes")?.takeIf { it in 1..LEAD_MINUTES_MAX } ?: return null
    return LeadSheetDraft(
        minutes = minutes,
        own = values.boolean("own") ?: false,
        ownOpen = values.boolean("ownOpen") ?: false,
    )
}

private fun saveCourseSheet(sheet: CourseSheetDraft): HashMap<String, Any> = savedMap(
    "kind" to sheet.kind.name,
    "start" to sheet.start.toString(),
    "length" to sheet.length,
    "unit" to sheet.unit.name,
    "until" to sheet.until.toString(),
    "calendar" to sheet.calendar?.name,
)

private fun restoreCourseSheet(values: SavedValues): CourseSheetDraft? {
    val kind = values.enumOf<CourseKind>("kind") ?: return null
    val start = values.date("start") ?: return null
    val until = values.date("until") ?: return null
    return CourseSheetDraft(
        kind = kind,
        start = start,
        length = values.string("length") ?: "30",
        unit = values.enumOf<PeriodUnit>("unit") ?: PeriodUnit.DAY,
        until = if (until < start) start else until,
        calendar = values.enumOf<CourseCalendar>("calendar"),
    )
}

private fun saveDraft(draft: IntakeDraft, includeInitial: Boolean): HashMap<String, Any> = savedMap(
    "itemId" to draft.itemId?.ifEmpty { null },
    "name" to draft.name,
    "unit" to draft.unit.name,
    "times" to draft.times.map { time ->
        savedMap(
            "id" to time.id,
            "minutes" to time.time.hour * 60 + time.time.minute,
            "amount" to time.amount,
            "meal" to time.meal.name,
        )
    },
    "repeat" to encodeRepeat(draft.repeat),
    "start" to draft.start.toString(),
    "end" to encodeCourseEnd(draft.end),
    "initial" to if (includeInitial) {
        draft.initial?.let { initial -> saveDraft(initial, includeInitial = false) }
    } else {
        null
    },
    "editedTimes" to draft.editedTimes.sorted(),
    "restartOnSave" to draft.restartOnSave,
    "reminder" to savedMap(
        "on" to draft.reminder.on,
        "mode" to draft.reminder.mode?.let(::encodeDraftReminderMode),
        "nightRepeats" to draft.reminder.nightRepeats,
        "showName" to draft.reminder.showName,
        "beforeMinutes" to draft.reminder.beforeMinutes,
    ),
)

private fun restoreDraft(values: SavedValues): IntakeDraft? {
    val itemId = values.string("itemId")?.ifEmpty { null }
    val name = values.string("name") ?: ""
    val unit = values.enumOf<DoseUnit>("unit") ?: return null
    val timeItems = values.list("times") ?: return null
    if (timeItems.isEmpty()) return null
    val times = timeItems.map { item -> restoreDraftTime(item) ?: return null }
    val start = values.date("start") ?: return null
    val end = decodeCourseEnd(values.string("end") ?: "") ?: return null
    val editedTimes = values.list("editedTimes")
        ?.mapNotNull { it as? Int }
        ?.toSet()
        .orEmpty()
    val reminder = values.child("reminder")
    return IntakeDraft(
        itemId = itemId,
        name = name,
        unit = unit,
        times = times,
        repeat = decodeRepeat(values.string("repeat") ?: ""),
        start = start,
        end = end,
        initial = values.childOrNull("initial")?.let(::restoreDraft),
        editedTimes = editedTimes,
        restartOnSave = values.boolean("restartOnSave") ?: false,
        reminder = IntakeReminder(
            on = reminder.boolean("on") ?: true,
            mode = decodeDraftReminderMode(reminder.string("mode")),
            nightRepeats = reminder.boolean("nightRepeats") ?: false,
            showName = reminder.boolean("showName") ?: false,
            beforeMinutes = validRemindBeforeMinutes(reminder.int("beforeMinutes")),
        ),
    )
}

private fun restoreDraftTime(item: Any?): DraftTime? {
    val values = SavedValues(item as? Map<*, *>)
    val id = values.int("id") ?: return null
    val minutes = values.int("minutes")?.takeIf { it in 0..1439 } ?: return null
    val amount = values.string("amount") ?: return null
    val meal = values.string("meal")?.let(::decodeMealRelation) ?: MealRelation.ANY
    return DraftTime(
        id = id,
        time = minutesToTime(minutes),
        amount = amount,
        meal = meal,
    )
}

private fun decodeMealRelation(name: String): MealRelation =
    MealRelation.entries.firstOrNull { it.name == name } ?: MealRelation.ANY

private fun encodeDraftReminderMode(mode: ReminderMode): String = when (mode) {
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
