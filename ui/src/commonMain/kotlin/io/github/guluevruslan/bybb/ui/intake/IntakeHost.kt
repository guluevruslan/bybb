package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.finishOn
import io.github.guluevruslan.bybb.core.intake.pauseFrom
import io.github.guluevruslan.bybb.core.intake.phaseOn
import io.github.guluevruslan.bybb.core.intake.resumeOn
import io.github.guluevruslan.bybb.core.intake.takenMoment
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.intake_add_title
import io.github.guluevruslan.bybb.ui.generated.resources.intake_my_list
import io.github.guluevruslan.bybb.ui.generated.resources.menu_supplements
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

/** The records of one day, kept together with the day they belong to. */
private data class DayRecords(
    val day: LocalDate,
    val records: List<IntakeRecord>,
)

/** The records of the whole time of the finished items. */
private data class FinishedRecords(
    val from: LocalDate,
    val to: LocalDate,
    val records: List<IntakeRecord>,
)

/** The records of one month of an item. */
private data class MonthRecords(
    val month: YearMonth,
    val records: List<IntakeRecord>,
)

/**
 * The host of the intake screens: collects the items, the records of the opened day and
 * the records the list and item pages need, runs the writes and shows the day, the list,
 * an item, the add page or the editor with the sheets above.
 */
@Composable
fun IntakeHost(
    state: IntakeState,
    source: IntakeSource,
    language: String,
    today: LocalDate,
    currentTime: () -> LocalTime,
    onMessage: (String) -> Unit,
    onCalendar: () -> Unit,
    onBackToCalendar: () -> Unit = {},
    notifications: NotificationSettings = NotificationSettings(),
    notificationsEnabled: Boolean = true,
    onOpenNotificationSettings: () -> Unit = {},
    onReminderChosen: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scope = rememberCoroutineScope()
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val addTitle = stringResource(Res.string.intake_add_title)
    val menuTitle = stringResource(Res.string.menu_supplements)
    val myListTitle = stringResource(Res.string.intake_my_list)
    val calendarTitle = stringResource(Res.string.history)

    val itemsFlow = remember(source) {
        source.items.map<List<IntakeItem>, List<IntakeItem>?> { it }
    }
    val itemsState by itemsFlow.collectAsState(initial = null)
    val day = state.day(today)
    val recordsFlow = remember(source, day) {
        source.records(day, day).map<List<IntakeRecord>, DayRecords> { DayRecords(day, it) }
    }
    val recordsState by recordsFlow.collectAsState(initial = null)
    val todayRecordsFlow = remember(source, today) {
        source.records(today, today).map<List<IntakeRecord>, DayRecords> {
            DayRecords(today, it)
        }
    }
    val todayRecordsState by todayRecordsFlow.collectAsState(initial = null)
    val items = itemsState
    if (items == null) {
        Box(modifier = modifier.fillMaxSize().background(colors.background))
        return
    }
    val contentReady = recordsState?.day == day
    val records = if (contentReady) recordsState?.records ?: emptyList() else emptyList()
    val todayReady = todayRecordsState?.day == today
    val todayRecords = if (todayReady) todayRecordsState?.records ?: emptyList() else emptyList()

    val finishedItems = remember(items, today) {
        items.filter { item -> item.phaseOn(today) is DayPhase.Finished }
    }
    val finishedRange = remember(finishedItems, today) {
        if (finishedItems.isEmpty()) {
            null
        } else {
            var from: LocalDate? = null
            var to: LocalDate? = null
            for (item in finishedItems) {
                val start = item.plans.first().start
                val phase = item.phaseOn(today) as? DayPhase.Finished
                val rawLast = phase?.last
                    ?: item.finishedOn?.plus(DatePeriod(days = -1))
                    ?: today
                val last = if (rawLast < start) start else rawLast
                from = if (from == null) start else minOf(from, start)
                to = if (to == null) last else maxOf(to, last)
            }
            val start = from
            val end = to
            if (start != null && end != null && start <= end) start to end else null
        }
    }
    val finishedFlow: Flow<FinishedRecords?> = remember(source, finishedRange) {
        val range = finishedRange
        if (range == null) {
            flowOf(null)
        } else {
            source.records(range.first, range.second).map { list: List<IntakeRecord> ->
                FinishedRecords(range.first, range.second, list) as FinishedRecords?
            }
        }
    }
    val finishedState by finishedFlow.collectAsState(initial = null)
    val finishedReady = finishedRange == null || (
        finishedState?.from == finishedRange.first && finishedState?.to == finishedRange.second
        )
    val finishedRecords = if (finishedReady) finishedState?.records ?: emptyList() else emptyList()

    val itemPage = state.page as? IntakePage.ITEM
    val item = itemPage?.let { page -> items.firstOrNull { it.id == page.itemId } }
    val month: YearMonth? = if (item == null) {
        null
    } else {
        val first = YearMonth.of(item.plans.first().from)
        val current = YearMonth.of(today)
        val limit = intakeFutureMonthLimit(today)
        val chosen = state.itemMonth ?: current
        when {
            chosen < first -> first
            chosen > limit -> limit
            else -> chosen
        }
    }
    val monthFlow: Flow<MonthRecords?> = remember(source, month) {
        val value = month
        if (value == null) {
            flowOf(null)
        } else {
            val first = LocalDate(value.year, value.month, 1)
            val last = LocalDate(value.year, value.month, monthGrid(value).days)
            source.records(first, last).map { list: List<IntakeRecord> ->
                MonthRecords(value, list) as MonthRecords?
            }
        }
    }
    val monthState by monthFlow.collectAsState(initial = null)
    val monthReady = month == null || monthState?.month == month
    val monthRecords = if (monthReady) monthState?.records ?: emptyList() else emptyList()

    val view = remember(items, records, day, today, language) {
        intakeDayView(items, records, day, today, language)
    }
    val listView = remember(items, finishedRecords, today, language) {
        intakeListView(items, finishedRecords, today, language)
    }
    val itemView = remember(item, monthRecords, finishedRecords, month, today, language) {
        if (item != null && month != null) {
            intakeItemView(item, monthRecords, finishedRecords, month, today, language)
        } else {
            null
        }
    }
    val sheet = state.sheet
    val sheetDayReady = if (sheet != null) sheet.day == day && contentReady else false
    val sheetView = if (sheet != null && sheetDayReady) {
        remember(sheet, items, records, today, language) {
            intakeSheetView(sheet, items, records, today, language)
        }
    } else {
        null
    }

    fun runWrite(block: suspend () -> Unit) {
        if (!state.beginWrite()) return
        scope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    fun toggleMark(row: IntakeRowView) {
        val currentDay = day
        if (!state.canWriteMark(currentDay, today)) return
        if (row.mark == IntakeMark.TAKEN) {
            runWrite { source.clearMark(row.itemId, currentDay, row.time) }
        } else {
            val takenAt = if (currentDay == today) {
                LocalDateTime(currentDay, currentTime())
            } else {
                null
            }
            val record = IntakeRecord(
                itemId = row.itemId,
                day = currentDay,
                time = row.time,
                status = IntakeStatus.TAKEN,
                amountMilli = row.amountMilli,
                takenAt = takenAt,
            )
            runWrite { source.mark(record) }
        }
    }

    fun takeAll(group: IntakeGroupView) {
        if (!group.canTakeAll) return
        val currentDay = day
        if (!state.canWriteMark(currentDay, today)) return
        val takenAt = if (currentDay == today) {
            LocalDateTime(currentDay, currentTime())
        } else {
            null
        }
        val recordsToMark = group.rows
            .filter { it.mark == IntakeMark.UNMARKED || it.mark == IntakeMark.WAITING }
            .map { row ->
                IntakeRecord(
                    itemId = row.itemId,
                    day = currentDay,
                    time = row.time,
                    status = IntakeStatus.TAKEN,
                    amountMilli = row.amountMilli,
                    takenAt = takenAt,
                )
            }
        if (recordsToMark.isEmpty()) return
        runWrite { source.markAll(recordsToMark) }
    }

    fun openSheet(row: IntakeRowView) {
        if (!state.canWriteMark(day, today)) return
        val start = row.takenAt?.time ?: if (day == today) currentTime() else row.time
        state.openSheet(
            itemId = row.itemId,
            day = day,
            time = row.time,
            amount = row.amountText,
            takenAt = start,
            today = today,
        )
    }

    fun confirmTaken(draft: IntakeSheetDraft) {
        if (!state.canWriteMark(draft.day, today)) return
        val amount = parseIntakeAmount(draft.amount) ?: return
        val takenAt = draft.takenAt?.let { typed -> takenMoment(draft.day, draft.time, typed) }
        val record = IntakeRecord(
            itemId = draft.itemId,
            day = draft.day,
            time = draft.time,
            status = IntakeStatus.TAKEN,
            amountMilli = amount,
            takenAt = takenAt,
        )
        runWrite {
            source.mark(record)
            state.closeSheet()
        }
    }

    fun confirmSkip(draft: IntakeSheetDraft, sheetView: IntakeSheetView) {
        if (!state.canWriteMark(draft.day, today)) return
        val record = IntakeRecord(
            itemId = draft.itemId,
            day = draft.day,
            time = draft.time,
            status = IntakeStatus.SKIPPED,
            amountMilli = sheetView.skipAmountMilli,
            takenAt = null,
        )
        runWrite {
            source.mark(record)
            state.closeSheet()
        }
    }

    fun clearSheetMark(draft: IntakeSheetDraft) {
        if (!state.canWriteMark(draft.day, today)) return
        runWrite {
            source.clearMark(draft.itemId, draft.day, draft.time)
            state.closeSheet()
        }
    }

    fun saveEditor() {
        val draft = state.editor ?: return
        if (!draft.canSave) return
        if (!state.beginWrite()) return
        val stored = draft.itemId?.let { id -> items.firstOrNull { it.id == id } }
        val item = runCatching { toItem(draft, stored, today) }.getOrNull()
        if (item == null) {
            state.endWrite()
            return
        }
        scope.launch {
            try {
                source.saveItem(item)
                state.finishEditor()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onMessage(saveFailed)
            } finally {
                state.endWrite()
            }
        }
    }

    fun pauseItem(target: IntakeItem) {
        runWrite { source.saveItem(target.pauseFrom(today)) }
    }

    fun resumeItem(target: IntakeItem) {
        runWrite { source.saveItem(target.resumeOn(today)) }
    }

    fun confirmFinish(target: IntakeItem) {
        val markedToday = todayRecords.any { record -> record.itemId == target.id }
        val finishDay = if (markedToday) today.plus(DatePeriod(days = 1)) else today
        runWrite {
            source.saveItem(target.finishOn(finishDay))
            state.closeItemAsk()
        }
    }

    fun confirmDelete(target: IntakeItem) {
        val fromCalendar = state.itemFromCalendar &&
            state.pages == listOf(IntakePage.DAY, IntakePage.ITEM(target.id))
        runWrite {
            source.deleteItem(target.id)
            state.finishItemDeleted(target.id)
            if (fromCalendar) onBackToCalendar()
        }
    }

    fun shiftMonth(delta: Int) {
        val target = item ?: return
        val shown = month ?: return
        val next = if (delta < 0) shown.previous() else shown.next()
        state.selectItemMonth(
            next,
            YearMonth.of(target.plans.first().from),
            YearMonth.of(today),
            intakeFutureMonthLimit(today),
        )
    }

    val itemBackLabel = when (state.pages.dropLast(1).lastOrNull()) {
        IntakePage.LIST -> myListTitle
        IntakePage.ADD -> addTitle
        IntakePage.DAY ->
            if (state.itemFromCalendar && state.pages.size == 2) calendarTitle else menuTitle
        is IntakePage.ITEM -> {
            val previous = state.pages.dropLast(1).lastOrNull() as? IntakePage.ITEM
            items.firstOrNull { it.id == previous?.itemId }?.name ?: menuTitle
        }
        else -> menuTitle
    }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        when (val page = state.page) {
            IntakePage.DAY -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (sheet != null && sheetView != null) {
                                Modifier.clearAndSetSemantics {}
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    IntakeDayScreen(
                        view = view,
                        contentReady = contentReady,
                        onPrevious = { state.previous(today) },
                        onNext = { state.next(today) },
                        onBackToToday = state::backToToday,
                        onMyList = { state.openList() },
                        onCalendar = onCalendar,
                        onAdd = { state.openAdd() },
                        onRow = ::openSheet,
                        onMark = ::toggleMark,
                        onTakeAll = ::takeAll,
                    )
                }
                if (sheet != null && sheetView != null) {
                    IntakeMarkSheet(
                        view = sheetView,
                        draft = sheet,
                        saving = state.saving,
                        onClose = state::closeSheet,
                        onAmount = state::changeAmount,
                        onStep = { direction ->
                            state.changeAmount(
                                stepIntakeAmount(sheet.amount, sheetView.unit, direction, language),
                            )
                        },
                        onOpenTime = state::openTime,
                        onCloseTime = state::closeTime,
                        onTime = { hour, minute -> state.setTakenAt(LocalTime(hour, minute)) },
                        onTaken = { confirmTaken(sheet) },
                        onSkip = { confirmSkip(sheet, sheetView) },
                        onUnmark = { clearSheetMark(sheet) },
                        onOpenItem = {
                            val itemId = sheet.itemId
                            state.closeSheet()
                            state.openItem(itemId)
                        },
                        onEditItem = {
                            val itemId = sheet.itemId
                            val current = items.firstOrNull { it.id == itemId }
                            state.closeSheet()
                            if (current != null) {
                                state.openEditor(intakeDraftFromItem(current, today, language))
                            }
                        },
                    )
                }
            }

            IntakePage.LIST -> {
                IntakeListScreen(
                    view = listView,
                    contentReady = finishedReady,
                    onBack = { state.back() },
                    onRow = { itemId -> state.openItem(itemId) },
                    onAdd = { state.openAdd() },
                )
            }

            is IntakePage.ITEM -> {
                val currentItem = item
                val currentView = itemView
                if (currentItem != null && currentView != null) {
                    val itemFinished = currentItem.phaseOn(today) is DayPhase.Finished
                    val itemReady = todayReady && monthReady && (!itemFinished || finishedReady)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (state.itemAsk != null) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        IntakeItemScreen(
                            view = currentView,
                            contentReady = itemReady,
                            backLabel = itemBackLabel,
                            saving = state.saving,
                            onBack = { state.back() },
                            onEdit = {
                                state.openEditor(intakeDraftFromItem(currentItem, today, language))
                            },
                            onPreviousMonth = { shiftMonth(-1) },
                            onNextMonth = { shiftMonth(1) },
                            onDay = { date -> state.openDayFromItem(date, today) },
                            onPause = { pauseItem(currentItem) },
                            onResume = { resumeItem(currentItem) },
                            onFinishAsk = state::askFinish,
                            onTakeAgain = {
                                state.openEditor(takeAgainDraft(currentItem, today, language))
                            },
                            onDeleteAsk = state::askDelete,
                        )
                    }
                    val ask = state.itemAsk
                    if (ask != null) {
                        IntakeItemAskSheet(
                            ask = ask,
                            saving = state.saving,
                            onClose = state::closeItemAsk,
                            onConfirmFinish = { confirmFinish(currentItem) },
                            onConfirmDelete = { confirmDelete(currentItem) },
                        )
                    }
                }
            }

            IntakePage.ADD -> {
                IntakeAddScreen(
                    items = items,
                    query = state.addQuery,
                    language = language,
                    onBack = { state.back() },
                    onQuery = state::changeAddQuery,
                    onOwn = { query ->
                        state.openEditor(newIntakeDraft(query, today))
                    },
                    onCommon = { entry ->
                        state.openEditor(
                            newIntakeDraft(
                                name = commonSupplementName(entry, language),
                                today = today,
                                unit = entry.unit,
                            ),
                        )
                    },
                    onUsed = { used -> state.openItem(used.id) },
                )
            }

            IntakePage.EDITOR -> {
                val draft = state.editor
                if (draft != null) {
                    val previous = state.pages.dropLast(1).lastOrNull()
                    val backLabel = when {
                        draft.itemId == null || previous == IntakePage.ADD -> addTitle
                        previous == IntakePage.LIST -> myListTitle
                        previous is IntakePage.ITEM -> {
                            items.firstOrNull { it.id == draft.itemId }?.name ?: draft.name
                        }
                        else -> menuTitle
                    }
                    if (state.editorReminders) {
                        IntakeRemindersScreen(
                            draft = draft,
                            backTitle = backLabel,
                            notifications = notifications,
                            onBack = { state.back() },
                            onDone = state::closeEditorReminders,
                            onReminder = { next ->
                                val wasOn = state.editor?.reminder?.on == true
                                state.changeEditorReminder(next)
                                if (!wasOn && next.on) onReminderChosen()
                            },
                            onOpenNotificationSettings = onOpenNotificationSettings,
                            notificationsEnabled = notificationsEnabled,
                        )
                    } else {
                        IntakeEditorScreen(
                            draft = draft,
                            backLabel = backLabel,
                            today = today,
                            language = language,
                            saving = state.saving,
                            timeOpenId = state.editorTimeId,
                            timeError = state.editorTimeError,
                            mealOpenId = state.editorMealId,
                            askOpen = state.editorAsk,
                            repeatSheet = state.repeatSheet,
                            courseSheet = state.courseSheet,
                            onBack = { state.back() },
                            onName = state::changeEditorName,
                            onUnit = state::changeEditorUnit,
                            onAmount = state::changeEditorAmount,
                            onAddTime = state::addEditorTime,
                            onOpenTime = state::openEditorTime,
                            onRemoveTime = state::removeEditorTime,
                            onCloseTime = state::closeEditorTime,
                            onSetTime = { hour, minute -> state.setEditorTime(hour, minute) },
                            onOpenMeal = state::openEditorMeal,
                            onCloseMeal = state::closeEditorMeal,
                            onMeal = state::setEditorMeal,
                            onOpenRepeat = state::openRepeatSheet,
                            onCloseRepeat = state::closeRepeatSheet,
                            onRepeatKind = state::changeRepeatKind,
                            onRepeatWeekday = state::toggleRepeatWeekday,
                            onRepeatEveryDays = state::changeRepeatEveryDays,
                            onRepeatEveryDaysStep = state::stepRepeatEveryDays,
                            onRepeatBreakOn = state::changeRepeatBreakOn,
                            onRepeatBreakOnStep = state::stepRepeatBreakOn,
                            onRepeatBreakOff = state::changeRepeatBreakOff,
                            onRepeatBreakOffStep = state::stepRepeatBreakOff,
                            onRepeatBreakUnit = state::selectRepeatBreakUnit,
                            onFinishRepeat = state::finishRepeatSheet,
                            onOpenCourse = state::openCourseSheet,
                            onCloseCourse = state::closeCourseSheet,
                            onCourseKind = state::changeCourseKind,
                            onOpenCourseCalendar = state::openCourseCalendar,
                            onCloseCourseCalendar = state::closeCourseCalendar,
                            onCourseStart = { day -> state.changeCourseStart(day, today) },
                            onCourseUntil = { day -> state.changeCourseUntil(day, today) },
                            onCourseLength = state::changeCourseLength,
                            onCourseLengthStep = state::stepCourseLength,
                            onCourseUnit = state::selectCourseUnit,
                            onFinishCourse = state::finishCourseSheet,
                            onReminders = state::openEditorReminders,
                            onSave = {
                                state.closeEditorAsk()
                                saveEditor()
                            },
                            onDiscard = state::discardEditor,
                            onStay = state::closeEditorAsk,
                            notifications = notifications,
                            notificationsEnabled = notificationsEnabled,
                            onOpenNotificationSettings = onOpenNotificationSettings,
                        )
                    }
                }
            }
        }
    }
}
