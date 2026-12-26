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
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.finishOn
import io.github.guluevruslan.bybb.core.intake.pauseFrom
import io.github.guluevruslan.bybb.core.intake.phaseOn
import io.github.guluevruslan.bybb.core.intake.resumeOn
import io.github.guluevruslan.bybb.core.intake.startNewPack
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.generated.resources.Res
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

/** The records of the current pack of an item. */
private data class PackRecords(
    val from: LocalDate,
    val to: LocalDate,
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
    notifications: NotificationSettings = NotificationSettings(),
    onOpenNotificationSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scope = rememberCoroutineScope()
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val addTitle = stringResource(Res.string.intake_add_title)
    val menuTitle = stringResource(Res.string.menu_supplements)
    val myListTitle = stringResource(Res.string.intake_my_list)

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
        val chosen = state.itemMonth ?: current
        when {
            chosen < first -> first
            chosen > current -> current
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

    val isPackItem = item != null && item.kind == IntakeKind.CONTRACEPTIVE
    val packRange = if (isPackItem && item != null) packRangeOf(item, today) else null
    val packFlow: Flow<PackRecords?> = remember(source, packRange) {
        val range = packRange
        if (range == null) {
            flowOf(null)
        } else {
            source.records(range.first, range.second).map { list: List<IntakeRecord> ->
                PackRecords(range.first, range.second, list) as PackRecords?
            }
        }
    }
    val packState by packFlow.collectAsState(initial = null)
    val packReady = packRange == null || (
        packState?.from == packRange.first && packState?.to == packRange.second
        )
    val packRecords = if (packReady && isPackItem) packState?.records ?: emptyList() else emptyList()

    val view = remember(items, records, day, today, language) {
        intakeDayView(items, records, day, today, language)
    }
    val listView = remember(items, finishedRecords, today, language) {
        intakeListView(items, finishedRecords, today, language)
    }
    val itemView = remember(item, monthRecords, finishedRecords, month, today, language) {
        if (item != null && month != null && item.kind != IntakeKind.CONTRACEPTIVE) {
            intakeItemView(item, monthRecords, finishedRecords, month, today, language)
        } else {
            null
        }
    }
    val packView = remember(item, packRecords, finishedRecords, today, language) {
        if (item != null && item.kind == IntakeKind.CONTRACEPTIVE) {
            intakePackView(item, packRecords, finishedRecords, today, language)
        } else {
            null
        }
    }
    val sheet = state.sheet
    val sheetDayReady = if (sheet != null) {
        if (sheet.day == day) {
            contentReady
        } else {
            isPackItem && packReady &&
                packRange != null &&
                sheet.day >= packRange.first &&
                sheet.day <= packRange.second
        }
    } else {
        false
    }
    val sheetRecords = if (sheet != null && sheet.day != day) packRecords else records
    val sheetView = if (sheet != null && sheetDayReady) {
        remember(sheet, items, sheetRecords, today, language) {
            intakeSheetView(sheet, items, sheetRecords, today, language)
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
        if (row.mark == IntakeMark.TAKEN) {
            runWrite { source.clearMark(row.itemId, currentDay, row.time) }
        } else {
            val takenAt = if (currentDay == today) currentTime() else null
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
        val takenAt = if (currentDay == today) currentTime() else null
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
        val start = row.takenAt ?: if (day == today) currentTime() else row.time
        state.openSheet(
            itemId = row.itemId,
            day = day,
            time = row.time,
            amount = row.amountText,
            takenAt = start,
        )
    }

    fun confirmTaken(draft: IntakeSheetDraft, sheetView: IntakeSheetView) {
        val amount = if (sheetView.showDose) {
            parseIntakeAmount(draft.amount) ?: return
        } else {
            sheetView.skipAmountMilli
        }
        val record = IntakeRecord(
            itemId = draft.itemId,
            day = draft.day,
            time = draft.time,
            status = IntakeStatus.TAKEN,
            amountMilli = amount,
            takenAt = draft.takenAt,
        )
        runWrite {
            source.mark(record)
            state.closeSheet()
        }
    }

    fun confirmSkip(draft: IntakeSheetDraft, sheetView: IntakeSheetView) {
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
        runWrite {
            source.clearMark(draft.itemId, draft.day, draft.time)
            state.closeSheet()
        }
    }

    fun saveEditor() {
        val draft = state.editor ?: return
        val canSave = if (draft.kind == IntakeKind.CONTRACEPTIVE) draft.packCanSave else draft.canSave
        if (!canSave) return
        if (!state.beginWrite()) return
        val stored = draft.itemId?.let { id -> items.firstOrNull { it.id == id } }
        val item = runCatching {
            if (draft.kind == IntakeKind.CONTRACEPTIVE) {
                toContraceptiveItem(draft, stored, today, language)
            } else {
                toItem(draft, stored, today)
            }
        }.getOrNull()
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
        runWrite {
            source.deleteItem(target.id)
            state.finishItemDeleted(target.id)
        }
    }

    fun takePackToday(target: IntakeItem, view: IntakePackView) {
        val record = IntakeRecord(
            itemId = target.id,
            day = today,
            time = view.time,
            status = IntakeStatus.TAKEN,
            amountMilli = view.amountMilli,
            takenAt = currentTime(),
        )
        runWrite { source.mark(record) }
    }

    fun unmarkPackToday(target: IntakeItem, view: IntakePackView) {
        runWrite { source.clearMark(target.id, today, view.unmarkTime) }
    }

    fun confirmMissedTaken(target: IntakeItem, draft: MissedPillDraft) {
        val record = IntakeRecord(
            itemId = target.id,
            day = draft.day,
            time = draft.time,
            status = IntakeStatus.TAKEN,
            amountMilli = draft.amountMilli,
            takenAt = if (draft.day == today) currentTime() else null,
        )
        runWrite {
            source.mark(record)
            state.closeMissedPill()
        }
    }

    fun confirmMissedSkipped(target: IntakeItem, draft: MissedPillDraft) {
        val record = IntakeRecord(
            itemId = target.id,
            day = draft.day,
            time = draft.time,
            status = IntakeStatus.SKIPPED,
            amountMilli = draft.amountMilli,
            takenAt = null,
        )
        runWrite {
            source.mark(record)
            state.closeMissedPill()
        }
    }

    fun confirmNewPack(target: IntakeItem, tomorrow: Boolean) {
        val day = if (tomorrow) today.plus(DatePeriod(days = 1)) else today
        runWrite {
            source.saveItem(target.startNewPack(day))
            state.closeNewPackAsk()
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
        )
    }

    val itemBackLabel = when (state.pages.dropLast(1).lastOrNull()) {
        IntakePage.LIST -> myListTitle
        IntakePage.ADD -> addTitle
        IntakePage.DAY -> menuTitle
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
                        onTaken = { confirmTaken(sheet, sheetView) },
                        onSkip = { confirmSkip(sheet, sheetView) },
                        onUnmark = { clearSheetMark(sheet) },
                        onOpenItem = {
                            val itemId = sheet.itemId
                            state.closeSheet()
                            state.openItem(itemId)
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
                val currentPack = packView
                if (currentItem != null && currentItem.kind == IntakeKind.CONTRACEPTIVE &&
                    currentPack != null
                ) {
                    val itemFinished = currentItem.phaseOn(today) is DayPhase.Finished
                    val itemReady = todayReady && packReady && (!itemFinished || finishedReady)
                    val missed = state.missedPill
                    val packAsk = state.packAsk
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (
                                    state.itemAsk != null || (sheet != null && sheetView != null) ||
                                    missed != null || packAsk
                                ) {
                                    Modifier.clearAndSetSemantics {}
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        IntakePackScreen(
                            view = currentPack,
                            contentReady = itemReady,
                            backLabel = itemBackLabel,
                            language = language,
                            saving = state.saving,
                            onBack = { state.back() },
                            onEdit = {
                                state.openEditor(
                                    contraceptiveDraftFromItem(currentItem, today, language),
                                )
                            },
                            onTake = { takePackToday(currentItem, currentPack) },
                            onUnmark = { unmarkPackToday(currentItem, currentPack) },
                            onPill = { pill ->
                                val takenAt = pill.takenAt
                                    ?: if (pill.date == today) currentTime() else pill.time
                                state.openSheet(
                                    itemId = currentItem.id,
                                    day = pill.date,
                                    time = pill.time,
                                    amount = formatIntakeAmount(pill.amountMilli, language),
                                    takenAt = takenAt,
                                )
                            },
                            onCheckUnmarked = { row ->
                                state.openMissedPill(
                                    MissedPillDraft(
                                        itemId = currentItem.id,
                                        day = row.day,
                                        pillNumber = row.pillNumber,
                                        time = row.time,
                                        amountMilli = row.amountMilli,
                                    ),
                                )
                            },
                            onStartEarlier = state::askNewPack,
                            onPause = { pauseItem(currentItem) },
                            onResume = { resumeItem(currentItem) },
                            onFinishAsk = state::askFinish,
                            onTakeAgain = {
                                state.openEditor(
                                    contraceptiveTakeAgainDraft(currentItem, today, language),
                                )
                            },
                            onDeleteAsk = state::askDelete,
                        )
                    }
                    if (sheet != null && sheetView != null && sheet.itemId == currentItem.id) {
                        IntakeMarkSheet(
                            view = sheetView,
                            draft = sheet,
                            saving = state.saving,
                            onClose = state::closeSheet,
                            onAmount = state::changeAmount,
                            onStep = { direction ->
                                state.changeAmount(
                                    stepIntakeAmount(
                                        sheet.amount,
                                        sheetView.unit,
                                        direction,
                                        language,
                                    ),
                                )
                            },
                            onOpenTime = state::openTime,
                            onCloseTime = state::closeTime,
                            onTime = { hour, minute -> state.setTakenAt(LocalTime(hour, minute)) },
                            onTaken = { confirmTaken(sheet, sheetView) },
                            onSkip = { confirmSkip(sheet, sheetView) },
                            onUnmark = { clearSheetMark(sheet) },
                            onOpenItem = { state.closeSheet() },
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
                    if (missed != null) {
                        IntakeMissedPillSheet(
                            pillNumber = missed.pillNumber,
                            day = missed.day,
                            language = language,
                            saving = state.saving,
                            onClose = state::closeMissedPill,
                            onTaken = { confirmMissedTaken(currentItem, missed) },
                            onSkipped = { confirmMissedSkipped(currentItem, missed) },
                        )
                    }
                    if (packAsk) {
                        val markedToday = todayRecords.any { record ->
                            record.itemId == currentItem.id
                        }
                        IntakeNewPackAskSheet(
                            tomorrow = markedToday,
                            saving = state.saving,
                            onClose = state::closeNewPackAsk,
                            onConfirm = { confirmNewPack(currentItem, markedToday) },
                        )
                    }
                } else if (currentItem != null && currentView != null) {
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
                    onMedicine = {
                        state.openEditor(
                            newIntakeDraft(IntakeKind.MEDICINE, "", today),
                        )
                    },
                    onContraceptive = {
                        state.openEditor(
                            newContraceptiveDraft(defaultContraceptiveName(language), today),
                        )
                    },
                    onCommon = { entry ->
                        state.openEditor(
                            newIntakeDraft(
                                kind = IntakeKind.SUPPLEMENT,
                                name = commonSupplementName(entry, language),
                                today = today,
                                unit = entry.unit,
                            ),
                        )
                    },
                    onUsed = { used -> state.openItem(used.id) },
                    onAddSupplement = { query ->
                        state.openEditor(
                            newIntakeDraft(IntakeKind.SUPPLEMENT, query, today),
                        )
                    },
                    onAddMedicine = { query ->
                        state.openEditor(
                            newIntakeDraft(IntakeKind.MEDICINE, query, today),
                        )
                    },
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
                            askOpen = state.editorAsk,
                            onBack = { state.back() },
                            onDone = state::closeEditorReminders,
                            onReminder = state::changeEditorReminder,
                            onOpenNotificationSettings = onOpenNotificationSettings,
                            onSave = {
                                state.closeEditorAsk()
                                saveEditor()
                            },
                            onDiscard = state::discardEditor,
                            onStay = state::closeEditorAsk,
                        )
                    } else if (draft.kind == IntakeKind.CONTRACEPTIVE) {
                        IntakePackEditorScreen(
                            draft = draft,
                            backLabel = backLabel,
                            today = today,
                            language = language,
                            saving = state.saving,
                            timeOpenId = state.editorTimeId,
                            timeError = state.editorTimeError,
                            askOpen = state.editorAsk,
                            calendarOpen = state.packCalendar,
                            onBack = { state.back() },
                            onName = state::changeEditorName,
                            onScheme = state::changePackScheme,
                            onActive = state::changePackActive,
                            onActiveStep = state::stepPackActive,
                            onEmpty = state::changePackEmpty,
                            onEmptyStep = state::stepPackEmpty,
                            onOff = state::changePackOff,
                            onOffStep = state::stepPackOff,
                            onMode = state::changePackMode,
                            onPill = state::changePackPill,
                            onPillStep = state::stepPackPill,
                            onOpenCalendar = state::openPackCalendar,
                            onCloseCalendar = state::closePackCalendar,
                            onStart = { day -> state.setPackStart(day, today) },
                            onOpenTime = { state.openEditorTime(draft.times.firstOrNull()?.id ?: 1) },
                            onCloseTime = state::closeEditorTime,
                            onSetTime = { hour, minute -> state.setEditorTime(hour, minute) },
                            onReminders = state::openEditorReminders,
                            onSave = {
                                state.closeEditorAsk()
                                saveEditor()
                            },
                            onDiscard = state::discardEditor,
                            onStay = state::closeEditorAsk,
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
                        onMeal = state::changeEditorMeal,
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
                    )
                    }
                }
            }
        }
    }
}
