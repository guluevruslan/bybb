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
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.intake_add_title
import io.github.guluevruslan.bybb.ui.generated.resources.menu_supplements
import io.github.guluevruslan.bybb.ui.generated.resources.save_changes_failed
import io.github.guluevruslan.bybb.ui.generated.resources.screen_not_ready
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/** The records of one day, kept together with the day they belong to. */
private data class DayRecords(
    val day: LocalDate,
    val records: List<IntakeRecord>,
)

/**
 * The host of the intake screens: collects the items and the records of the opened day,
 * runs the writes and shows the day, the add page or the editor with the sheets above.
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
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val scope = rememberCoroutineScope()
    val notReady = stringResource(Res.string.screen_not_ready)
    val saveFailed = stringResource(Res.string.save_changes_failed)
    val addTitle = stringResource(Res.string.intake_add_title)
    val menuTitle = stringResource(Res.string.menu_supplements)

    val itemsFlow = remember(source) {
        source.items.map<List<IntakeItem>, List<IntakeItem>?> { it }
    }
    val itemsState by itemsFlow.collectAsState(initial = null)
    val day = state.day(today)
    val recordsFlow = remember(source, day) {
        source.records(day, day).map<List<IntakeRecord>, DayRecords> { DayRecords(day, it) }
    }
    val recordsState by recordsFlow.collectAsState(initial = null)
    val items = itemsState
    if (items == null) {
        Box(modifier = modifier.fillMaxSize().background(colors.background))
        return
    }
    val contentReady = recordsState?.day == day
    val records = if (contentReady) recordsState?.records ?: emptyList() else emptyList()
    val view = remember(items, records, day, today, language) {
        intakeDayView(items, records, day, today, language)
    }
    val sheet = state.sheet
    val sheetView = if (sheet != null && contentReady) {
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

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        when (state.page) {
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
                        onMyList = { onMessage(notReady) },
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
                    )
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
                    onContraceptive = { onMessage(notReady) },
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
                    onUsed = { item ->
                        state.openEditor(intakeDraftFromItem(item, today, language))
                    },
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
                    val backLabel = if (draft.itemId == null || previous == IntakePage.ADD) {
                        addTitle
                    } else {
                        menuTitle
                    }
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
