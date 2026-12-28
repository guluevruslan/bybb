package io.github.guluevruslan.bybb.ui.log

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.common.BusyFlag
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import io.github.guluevruslan.bybb.ui.past.normalizedSetValues
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The values the callbacks of the log screen capture from the composition. */
internal class LogTarget(
    val item: WorkoutItem,
    val kind: SetKind,
    val sets: List<WorkoutSet>,
) {
    val lastSets: List<WorkoutSet>
        get() = item.last?.sets.orEmpty()
}

/**
 * Writes the sets of the log screen. A mistake here loses a set of the user,
 * so every guard uses the draft and the sets of the current composition.
 */
internal class LogController(
    private val state: AppState,
    private val pending: PendingWorkout,
    private val actions: () -> WorkoutActions,
    private val writer: WriteRunner,
    private val busy: BusyFlag,
) {
    fun log(target: LogTarget) {
        val itemId = target.item.id
        val latest = state.log ?: return
        if (busy.on || latest.itemId != itemId || latest.problem != null) return
        val correction = latest.correction
        val values = latest.values
        val warmUp = latest.warmUp
        val knownNow = target.sets
        if (correction != null && correction.afterStop && !latest.changed) {
            val current = state.log
            if (
                current != null &&
                current.itemId == itemId &&
                current.correction?.setId == correction.setId
            ) {
                state.log = current.afterLog(knownNow, target.lastSets)
            }
            return
        }
        if (correction != null) {
            writer.launch(
                busy,
                write = {
                    actions().correctSet(
                        correction.setId,
                        target.kind,
                        values,
                        warmUp,
                    )
                },
                after = {
                    val corrected = correctedSet(correction.setId, target.kind, values, warmUp)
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
                        state.log = current.afterLog(correctedNow, target.lastSets)
                    }
                },
            )
        } else {
            writer.launch(
                busy,
                write = {
                    val id = actions().logSet(
                        itemId,
                        target.kind,
                        values,
                        warmUp,
                    )
                    if (knownNow.none { it.id == id }) {
                        val added = correctedSet(id, target.kind, values, warmUp)
                        pending.add(itemId, added)
                    }
                    id
                },
                after = { setId ->
                    val newSet = correctedSet(setId, target.kind, values, warmUp)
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
                        state.log = current.afterLog(merged, target.lastSets)
                    }
                },
            )
        }
    }

    fun correctLast(target: LogTarget) {
        val itemId = target.item.id
        val current = state.log ?: return
        if (
            busy.on ||
            current.itemId != itemId ||
            current.correction != null
        ) {
            return
        }
        val previous = target.sets.lastOrNull() ?: return
        state.log = current.startCorrection(previous)
    }

    fun correctSet(target: LogTarget, setId: String) {
        val itemId = target.item.id
        val current = state.log ?: return
        if (
            busy.on ||
            current.itemId != itemId ||
            current.correction?.afterStop == true ||
            target.item.timer != null
        ) {
            return
        }
        if (current.correction?.setId == setId) {
            state.log = current.cancelCorrection()
            return
        }
        val selected = target.sets.firstOrNull { it.id == setId } ?: return
        val base = if (current.correction != null) {
            current.cancelCorrection()
        } else {
            current
        }
        state.log = base.startCorrection(selected)
    }

    fun startTimer(target: LogTarget) {
        val itemId = target.item.id
        val latest = state.log ?: return
        if (
            busy.on ||
            latest.itemId != itemId ||
            latest.problem != null ||
            latest.correction != null
        ) {
            return
        }
        val goal = latest.values.seconds ?: return
        val meters = if (latest.kind == SetKind.DISTANCE_TIME) {
            latest.values.meters
        } else {
            null
        }
        val warmUp = latest.warmUp
        writer.launch(
            busy,
            write = {
                actions().startTimer(
                    itemId,
                    goal,
                    meters,
                    warmUp,
                )
            },
        )
    }

    fun stopTimer(target: LogTarget) {
        val itemId = target.item.id
        val latest = state.log ?: return
        if (busy.on || latest.itemId != itemId) return
        val knownNow = target.sets
        writer.launch(
            busy,
            write = {
                val set = actions().stopTimer(itemId)
                if (set != null && knownNow.none { it.id == set.id }) {
                    pending.replace(itemId, set)
                }
                set
            },
            after = { set ->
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
                        state.log = current.afterStop(set, merged, target.lastSets)
                    }
                }
            },
        )
    }

    fun skipPrep(target: LogTarget) {
        val itemId = target.item.id
        val latest = state.log ?: return
        if (busy.on || latest.itemId != itemId) return
        writer.launch(
            busy,
            write = { actions().skipTimerPrep(itemId) },
        )
    }

    fun cancelTimer(target: LogTarget) {
        val itemId = target.item.id
        val latest = state.log ?: return
        if (busy.on || latest.itemId != itemId) return
        writer.launch(
            busy,
            write = { actions().cancelTimer(itemId) },
        )
    }

    fun openPrep(target: LogTarget) {
        val itemId = target.item.id
        val latest = state.log ?: return
        if (
            busy.on || latest.itemId != itemId ||
            state.prepDraft != null
        ) {
            return
        }
        state.prepDraft = target.item.prepSeconds ?: SetTimer.DEFAULT_PREP_SECONDS
    }

    fun savePrep(target: LogTarget) {
        val itemId = target.item.id
        val seconds = state.prepDraft ?: return
        if (busy.on) return
        writer.launch(
            busy,
            write = { actions().setPrep(itemId, seconds) },
            after = {
                if (
                    state.log?.itemId == itemId &&
                    state.prepDraft == seconds
                ) {
                    state.prepDraft = null
                }
            },
        )
    }

    /** Deletes the set of the open correction, ordinary or after a stopped timer. */
    fun deleteCorrection(target: LogTarget) {
        val itemId = target.item.id
        val current = state.log ?: return
        val correction = current.correction ?: return
        if (busy.on || current.itemId != itemId) return
        val setId = correction.setId
        val afterStop = correction.afterStop
        val knownNow = target.sets
        writer.launch(
            busy,
            write = { actions().deleteSet(setId) },
            after = {
                pending.hide(itemId, setId)
                val remaining = knownNow.filterNot { it.id == setId }
                val latest = state.log
                if (
                    latest != null &&
                    latest.itemId == itemId &&
                    latest.correction?.setId == setId
                ) {
                    state.log = if (afterStop) {
                        latest.copy(
                            correction = null,
                            field = null,
                            input = null,
                        ).afterLog(remaining, target.lastSets)
                    } else {
                        latest.afterDelete(knownNow, setId, target.lastSets)
                    }
                }
            },
        )
    }

    fun finish(target: LogTarget, session: LogSession) {
        val itemId = target.item.id
        val current = state.log ?: return
        if (busy.on || current.itemId != itemId) return
        val problem = current.problem
        if (current.correction != null && problem != null) {
            if (current.field != problem) state.log = current.open(problem)
            return
        }
        val correction = current.correction?.takeIf { current.changed }
        val values = current.values
        val warmUp = current.warmUp
        writer.launch(
            busy,
            write = {
                if (correction != null) {
                    actions().correctSetAndDone(
                        correction.setId,
                        target.kind,
                        values,
                        warmUp,
                        itemId,
                    )
                    val corrected = correctedSet(correction.setId, target.kind, values, warmUp)
                    pending.replace(itemId, corrected)
                } else {
                    actions().setDone(itemId, true)
                }
            },
            after = {
                if (state.log?.itemId == itemId) {
                    session.stopDirty = false
                    session.stopDraft = null
                    state.closeLog()
                }
            },
        )
    }

    /**
     * Saves the correction of a set left open after a timer stop when the page is left.
     * It runs in the caller's non-cancellable coroutine and writes under the lock itself,
     * because the write must outlive the page and its scope.
     */
    suspend fun saveStoppedCorrection(target: LogDraft, writes: Mutex) {
        val correction = target.correction ?: return
        if (!correction.afterStop || !target.changed) return
        val corrected = correctedSet(correction.setId, target.kind, target.values, target.warmUp)
        writes.withLock {
            withContext(NonCancellable) {
                actions().correctSet(
                    correction.setId,
                    target.kind,
                    target.values,
                    target.warmUp,
                )
            }
            pending.replace(target.itemId, corrected)
        }
    }

    private fun correctedSet(
        id: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean,
    ) = WorkoutSet(
        id = id,
        values = normalizedSetValues(kind, values),
        warmUp = warmUp,
    )
}
