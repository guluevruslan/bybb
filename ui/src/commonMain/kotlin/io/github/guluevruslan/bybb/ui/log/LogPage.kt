package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.common.BusyFlag
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.home.figureMove
import io.github.guluevruslan.bybb.ui.past.normalizedSetValues
import io.github.guluevruslan.bybb.ui.workout.setText
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

private const val NoteSaveNanos = 500_000_000L

@Composable
internal fun LogPage(
    draft: LogDraft,
    workout: Workout,
    item: WorkoutItem,
    entry: CatalogExercise,
    state: AppState,
    session: LogSession,
    logToken: Int,
    pending: PendingWorkout,
    localeLanguage: String,
    today: LocalDate,
    extendSeconds: Int,
    logBusy: BusyFlag,
    restBusy: BusyFlag,
    scope: CoroutineScope,
    writes: Mutex,
    writeRunner: WriteRunner,
    workoutActions: WorkoutActions,
    saveChangesFailed: String,
    showMessage: (String) -> Unit,
    now: () -> Instant,
) {
    val itemId = item.id
    val exerciseId = item.exerciseId
    val kind = entry.kind
    val effectiveSets = pending.effective(item)
    val slots = buildLogSlots(
        logged = effectiveSets.map { set ->
            LoggedSlotItem(
                setId = set.id,
                text = setText(kind, set.values, unit = draft.unit),
                warmUp = set.warmUp,
            )
        },
        nextWorkingNumber = nextWorkingSetNumber(effectiveSets),
        correctingSetId = draft.correction?.setId,
    )
    val screenState = LogState(
        name = entry.name(localeLanguage),
        move = figureMove(entry.move),
        last = logLastText(kind, item.last, today, draft.unit),
        header = LogHeader(workout.name, workout.startedAt),
        slots = slots,
        draft = draft,
        canCorrect = effectiveSets.isNotEmpty(),
        note = session.noteText,
        rest = workout.rest,
        canFinish = effectiveSets.any { !it.warmUp },
        timer = item.timer,
        prepSeconds = item.prepSeconds ?: SetTimer.DEFAULT_PREP_SECONDS,
        extendSeconds = extendSeconds,
        showWarmUp = showWarmUpButton(effectiveSets, draft),
    )
    val lastSets = item.last?.sets.orEmpty()
    val stopCorrectionDirty = draft.correction?.afterStop == true && draft.changed
    SideEffect {
        session.stopDirty = stopCorrectionDirty
        session.stopDraft = if (stopCorrectionDirty) draft else null
    }

    suspend fun saveStoppedCorrection(target: LogDraft) {
        val correction = target.correction ?: return
        if (!correction.afterStop || !target.changed) return
        val corrected = WorkoutSet(
            id = correction.setId,
            values = normalizedSetValues(kind, target.values),
            warmUp = target.warmUp,
        )
        writes.withLock {
            withContext(NonCancellable) {
                workoutActions.correctSet(
                    correction.setId,
                    kind,
                    target.values,
                    target.warmUp,
                )
            }
            pending.replace(itemId, corrected)
        }
    }

    LaunchedEffect(logToken, session.noteDirty, session.noteText, exerciseId) {
        if (!session.noteDirty) return@LaunchedEffect
        val text = session.noteText
        var start: Long? = null
        while (true) {
            val time = withFrameNanos { it }
            if (start == null) start = time
            if (time - start >= NoteSaveNanos) break
        }
        try {
            writes.withLock {
                withContext(NonCancellable) {
                    workoutActions.setExerciseNote(exerciseId, text)
                }
            }
            if (state.logId == logToken && session.noteText == text) {
                session.noteDirty = false
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            showMessage(saveChangesFailed)
        }
    }

    DisposableEffect(logToken, exerciseId) {
        onDispose {
            if (session.noteDirty) {
                val text = session.noteText
                session.noteDirty = false
                CoroutineScope(scope.coroutineContext + NonCancellable).launch {
                    try {
                        writes.withLock {
                            withContext(NonCancellable) {
                                workoutActions.setExerciseNote(exerciseId, text)
                            }
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        if (state.logId == logToken && session.noteText == text) {
                            session.noteDirty = true
                        }
                        showMessage(saveChangesFailed)
                    }
                }
            }
        }
    }

    DisposableEffect(logToken, exerciseId) {
        onDispose {
            val savedDraft = session.stopDraft
            if (session.stopDirty && savedDraft != null) {
                val left = state.logId != logToken ||
                    AppScreen.Log !in state.screens
                if (left) {
                    session.stopDirty = false
                    session.stopDraft = null
                    CoroutineScope(scope.coroutineContext + NonCancellable).launch {
                        try {
                            saveStoppedCorrection(savedDraft)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            showMessage(saveChangesFailed)
                        }
                    }
                }
            }
        }
    }

    LogScreen(
        state = screenState,
        onBack = state::back,
        onCard = { state.openCardFromLog(exerciseId) },
        onDraft = { next ->
            if (state.log?.itemId == itemId) state.log = next
        },
        onLog = logClick@{
            val latest = state.log ?: return@logClick
            if (logBusy.on || latest.itemId != itemId || latest.problem != null) {
                return@logClick
            }
            val correction = latest.correction
            val values = latest.values
            val warmUp = latest.warmUp
            val knownNow = effectiveSets
            if (correction != null && correction.afterStop && !latest.changed) {
                val current = state.log
                if (
                    current != null &&
                    current.itemId == itemId &&
                    current.correction?.setId == correction.setId
                ) {
                    state.log = current.afterLog(knownNow, lastSets)
                }
                return@logClick
            }
            logBusy.on = true
            scope.launch {
                try {
                    if (correction != null) {
                        writes.withLock {
                            withContext(NonCancellable) {
                                workoutActions.correctSet(
                                    correction.setId,
                                    kind,
                                    values,
                                    warmUp,
                                )
                            }
                        }
                        val corrected = WorkoutSet(
                            id = correction.setId,
                            values = normalizedSetValues(kind, values),
                            warmUp = warmUp,
                        )
                        val correctedNow = knownNow.map { set ->
                            if (set.id == correction.setId) corrected else set
                        }
                        pending.replace(itemId, corrected)
                        val current = state.log
                        if (
                            current != null &&
                            current.itemId == itemId &&
                            current.correction?.setId == correction.setId
                        ) {
                            state.log = current.afterLog(correctedNow, lastSets)
                        }
                    } else {
                        val setId = writes.withLock {
                            val id = withContext(NonCancellable) {
                                workoutActions.logSet(
                                    itemId,
                                    kind,
                                    values,
                                    warmUp,
                                )
                            }
                            if (knownNow.none { it.id == id }) {
                                val added = WorkoutSet(
                                    id = id,
                                    values = normalizedSetValues(kind, values),
                                    warmUp = warmUp,
                                )
                                pending.add(itemId, added)
                            }
                            id
                        }
                        val newSet = WorkoutSet(
                            id = setId,
                            values = normalizedSetValues(kind, values),
                            warmUp = warmUp,
                        )
                        val merged = if (knownNow.any { it.id == setId }) {
                            knownNow
                        } else {
                            knownNow + newSet
                        }
                        val current = state.log
                        if (
                            current != null &&
                            current.itemId == itemId &&
                            current.correction == null
                        ) {
                            state.log = current.afterLog(merged, lastSets)
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    logBusy.on = false
                }
            }
        },
        onCorrect = correctClick@{
            val current = state.log ?: return@correctClick
            if (
                logBusy.on ||
                current.itemId != itemId ||
                current.correction != null
            ) {
                return@correctClick
            }
            val previous = effectiveSets.lastOrNull() ?: return@correctClick
            state.log = current.startCorrection(previous)
        },
        onCorrectSet = correctSetClick@{ setId ->
            val current = state.log ?: return@correctSetClick
            if (
                logBusy.on ||
                current.itemId != itemId ||
                current.correction?.afterStop == true ||
                item.timer != null
            ) {
                return@correctSetClick
            }
            if (current.correction?.setId == setId) {
                state.log = current.cancelCorrection()
                return@correctSetClick
            }
            val target = effectiveSets.firstOrNull { it.id == setId }
                ?: return@correctSetClick
            val base = if (current.correction != null) {
                current.cancelCorrection()
            } else {
                current
            }
            state.log = base.startCorrection(target)
        },
        onNote = { text ->
            if (state.log?.itemId == itemId) {
                session.noteText = text
                session.noteEdited = true
                session.noteDirty = true
            }
        },
        onExtend = {
            val workoutId = workout.id
            writeRunner.launch(
                restBusy,
                write = { workoutActions.extendRest(workoutId) },
            )
        },
        onSkip = {
            val workoutId = workout.id
            writeRunner.launch(
                restBusy,
                write = { workoutActions.skipRest(workoutId) },
            )
        },
        onFinish = finishClick@{
            val current = state.log ?: return@finishClick
            if (logBusy.on || current.itemId != itemId) return@finishClick
            logBusy.on = true
            val correction = current.correction
                ?.takeIf { it.afterStop && current.changed }
            val values = current.values
            val warmUp = current.warmUp
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            if (correction != null) {
                                workoutActions.correctSet(
                                    correction.setId,
                                    kind,
                                    values,
                                    warmUp,
                                )
                            }
                            workoutActions.setDone(itemId, true)
                        }
                        if (correction != null) {
                            val corrected = WorkoutSet(
                                id = correction.setId,
                                values = normalizedSetValues(kind, values),
                                warmUp = warmUp,
                            )
                            pending.replace(itemId, corrected)
                        }
                    }
                    if (state.log?.itemId == itemId) {
                        session.stopDirty = false
                        session.stopDraft = null
                        state.closeLog()
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    logBusy.on = false
                }
            }
        },
        onStartTimer = startTimerClick@{
            val latest = state.log ?: return@startTimerClick
            if (
                logBusy.on ||
                latest.itemId != itemId ||
                latest.problem != null ||
                latest.correction != null
            ) {
                return@startTimerClick
            }
            val goal = latest.values.seconds ?: return@startTimerClick
            val meters = if (latest.kind == SetKind.DISTANCE_TIME) {
                latest.values.meters
            } else {
                null
            }
            val warmUp = latest.warmUp
            writeRunner.launch(
                logBusy,
                write = {
                    workoutActions.startTimer(
                        itemId,
                        goal,
                        meters,
                        warmUp,
                    )
                },
            )
        },
        onStopTimer = stopTimerClick@{
            val latest = state.log ?: return@stopTimerClick
            if (logBusy.on || latest.itemId != itemId) return@stopTimerClick
            logBusy.on = true
            val knownNow = effectiveSets
            scope.launch {
                try {
                    var stopped: WorkoutSet? = null
                    writes.withLock {
                        val set = withContext(NonCancellable) {
                            workoutActions.stopTimer(itemId)
                        }
                        if (set != null) {
                            stopped = set
                            if (knownNow.none { it.id == set.id }) {
                                pending.replace(itemId, set)
                            }
                        }
                    }
                    val set = stopped
                    if (set != null) {
                        val current = state.log
                        if (
                            current != null &&
                            current.itemId == itemId &&
                            current.correction == null
                        ) {
                            val merged = if (knownNow.any { it.id == set.id }) {
                                knownNow.map { if (it.id == set.id) set else it }
                            } else {
                                knownNow + set
                            }
                            state.log = current.afterStop(set, merged, lastSets)
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    logBusy.on = false
                }
            }
        },
        onSkipPrep = skipPrepClick@{
            val latest = state.log ?: return@skipPrepClick
            if (logBusy.on || latest.itemId != itemId) return@skipPrepClick
            writeRunner.launch(
                logBusy,
                write = { workoutActions.skipTimerPrep(itemId) },
            )
        },
        onCancelTimer = cancelTimerClick@{
            val latest = state.log ?: return@cancelTimerClick
            if (logBusy.on || latest.itemId != itemId) return@cancelTimerClick
            writeRunner.launch(
                logBusy,
                write = { workoutActions.cancelTimer(itemId) },
            )
        },
        onPrep = prepClick@{
            val latest = state.log ?: return@prepClick
            if (
                logBusy.on || latest.itemId != itemId ||
                state.prepDraft != null
            ) {
                return@prepClick
            }
            state.prepDraft = item.prepSeconds ?: SetTimer.DEFAULT_PREP_SECONDS
        },
        onDeleteStopped = deleteClick@{
            val current = state.log ?: return@deleteClick
            val correction = current.correction ?: return@deleteClick
            if (
                logBusy.on ||
                current.itemId != itemId ||
                !correction.afterStop
            ) {
                return@deleteClick
            }
            logBusy.on = true
            val setId = correction.setId
            val workoutId = workout.id
            val knownNow = effectiveSets
            scope.launch {
                try {
                    writes.withLock {
                        withContext(NonCancellable) {
                            workoutActions.deleteSet(setId)
                            workoutActions.skipRest(workoutId)
                        }
                    }
                    pending.hide(itemId, setId)
                    val remaining = knownNow.filterNot { it.id == setId }
                    val latest = state.log
                    if (
                        latest != null &&
                        latest.itemId == itemId &&
                        latest.correction?.setId == setId
                    ) {
                        val next = latest.copy(
                            correction = null,
                            field = null,
                            input = null,
                        )
                        state.log = next.afterLog(remaining, lastSets)
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    showMessage(saveChangesFailed)
                } finally {
                    logBusy.on = false
                }
            }
        },
        now = now,
        modifier = Modifier.hiddenWhen(state.prepDraft != null),
    )
    val prepSeconds = state.prepDraft
    if (prepSeconds != null) {
        PrepSheet(
            name = entry.name(localeLanguage),
            seconds = prepSeconds,
            onSeconds = { next ->
                if (state.log?.itemId == itemId && state.prepDraft != null) {
                    state.prepDraft = next
                }
            },
            onDone = doneClick@{
                val seconds = state.prepDraft ?: return@doneClick
                if (logBusy.on) return@doneClick
                writeRunner.launch(
                    logBusy,
                    write = { workoutActions.setPrep(itemId, seconds) },
                    after = {
                        if (
                            state.log?.itemId == itemId &&
                            state.prepDraft == seconds
                        ) {
                            state.prepDraft = null
                        }
                    },
                )
            },
            onClose = state::back,
        )
    }
}
