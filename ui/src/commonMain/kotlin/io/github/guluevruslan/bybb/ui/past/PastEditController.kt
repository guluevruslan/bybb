package io.github.guluevruslan.bybb.ui.past

import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.LoggedSet
import io.github.guluevruslan.bybb.core.workout.SetEditor
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.common.BusyFlag
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import io.github.guluevruslan.bybb.ui.log.LogDraft

/**
 * Opens and writes the correction sheets of a past workout. Busy is tracked per
 * sheet, so a new sheet may save while the write of the previous one is still
 * running, and the end of that write leaves the new sheet alone.
 */
internal class PastEditController(
    private val state: AppState,
    private val actions: () -> WorkoutActions,
    private val writer: WriteRunner,
    private val lastEntryMessage: () -> String,
    private val showMessage: (String) -> Unit,
    private val unit: () -> WeightUnit,
) {
    private var busyId: Int? = null
    private var busyFlag = BusyFlag()

    private fun busyFor(token: Int): BusyFlag {
        if (busyId != token) {
            busyId = token
            busyFlag = BusyFlag()
        }
        return busyFlag
    }

    fun openDuration(workout: FinishedWorkout) {
        state.openPastEdit(
            PastTarget.Duration,
            LogDraft(
                itemId = workout.id,
                kind = SetKind.REPS,
                weightStepGrams = null,
                values = SetValues(),
                minutes = MinutesDraft.of(workout.minutes),
                unit = unit(),
            ),
        )
    }

    fun openSet(
        workout: FinishedWorkout,
        library: ExerciseLibrary,
        itemId: String,
        setId: String,
    ) {
        val item = workout.items.firstOrNull { it.id == itemId } ?: return
        val entry = library.byId(item.exerciseId) ?: return
        val set = item.sets.firstOrNull { it.id == setId } ?: return
        if (entry.section == CatalogSection.ACTIVITY) {
            state.openPastEdit(
                PastTarget.Activity(item.id),
                LogDraft(
                    itemId = item.id,
                    kind = entry.kind,
                    weightStepGrams = null,
                    values = SetValues(),
                    minutes = MinutesDraft.of(activityMinutes(set.values.seconds ?: 0)),
                    unit = unit(),
                ),
            )
        } else {
            state.openPastEdit(
                PastTarget.Set(item.id, set.id),
                LogDraft(
                    itemId = item.id,
                    kind = entry.kind,
                    weightStepGrams = item.weightStepGrams,
                    values = set.values,
                    warmUp = set.warmUp,
                    unit = unit(),
                ),
            )
        }
    }

    fun openAdd(workout: FinishedWorkout, library: ExerciseLibrary, itemId: String) {
        val item = workout.items.firstOrNull { it.id == itemId } ?: return
        val entry = library.byId(item.exerciseId) ?: return
        val (target, draft) = addDraft(item, entry)
        state.openPastEdit(target, draft)
    }

    fun choose(workout: FinishedWorkout, library: ExerciseLibrary, exerciseId: String) {
        val entry = library.byId(exerciseId) ?: return
        val item = workout.items.firstOrNull { it.exerciseId == exerciseId }
        if (item == null) {
            state.choosePastExercise(
                PastTarget.New(exerciseId),
                newPastDraft(
                    exerciseId,
                    entry.kind,
                    entry.section == CatalogSection.ACTIVITY,
                    unit(),
                ),
            )
        } else {
            val (target, draft) = addDraft(item, entry)
            state.choosePastExercise(target, draft)
        }
    }

    fun save(workout: FinishedWorkout, library: ExerciseLibrary) {
        val current = state.pastEdit ?: return
        val token = state.pastId
        val busy = busyFor(token)
        if (busy.on) return
        val target = current.target
        val draft = current.draft
        if (draft.problem != null) return
        when (target) {
            PastTarget.Duration -> {
                val minutes = draft.minutes?.value ?: return
                if (minutes == workout.minutes) {
                    if (state.pastId == token) state.closePastEdit()
                    return
                }
                write(busy, token) {
                    actions().setFinishedMinutes(workout.id, minutes)
                }
            }

            is PastTarget.New -> {
                val entry = library.byId(target.exerciseId) ?: return
                if (entry.section == CatalogSection.ACTIVITY) {
                    val minutes = draft.minutes?.value ?: return
                    write(busy, token, scrollToNew = true) {
                        val itemId = actions().addFinishedItem(workout.id, target.exerciseId)
                        actions().setFinishedActivity(itemId, minutes * 60)
                    }
                } else {
                    val values = normalizedSetValues(entry.kind, draft.values)
                    write(busy, token, scrollToNew = true) {
                        val itemId = actions().addFinishedItem(workout.id, target.exerciseId)
                        actions().addFinishedSet(itemId, entry.kind, values, draft.warmUp)
                    }
                }
            }

            is PastTarget.Set -> {
                val item = workout.items.firstOrNull { it.id == target.itemId } ?: return
                val entry = library.byId(item.exerciseId) ?: return
                val values = normalizedSetValues(entry.kind, draft.values)
                val setId = target.setId
                if (setId == null) {
                    write(busy, token) {
                        actions().addFinishedSet(item.id, entry.kind, values, draft.warmUp)
                    }
                } else {
                    val stored = item.sets.firstOrNull { it.id == setId } ?: return
                    if (stored.values == values && stored.warmUp == draft.warmUp) {
                        if (state.pastId == token) state.closePastEdit()
                        return
                    }
                    write(busy, token) {
                        actions().correctFinishedSet(setId, entry.kind, values, draft.warmUp)
                    }
                }
            }

            is PastTarget.Activity -> {
                val item = workout.items.firstOrNull { it.id == target.itemId } ?: return
                val minutes = draft.minutes?.value ?: return
                val existing = item.sets.lastOrNull()?.values?.seconds
                if (existing != null && activityMinutes(existing) == minutes) {
                    if (state.pastId == token) state.closePastEdit()
                    return
                }
                write(busy, token) {
                    actions().setFinishedActivity(item.id, minutes * 60)
                }
            }
        }
    }

    fun delete(workout: FinishedWorkout) {
        val current = state.pastEdit ?: return
        val token = state.pastId
        val busy = busyFor(token)
        if (busy.on) return
        val setId = when (val target = current.target) {
            is PastTarget.Set -> target.setId ?: return
            is PastTarget.Activity -> {
                val item = workout.items.firstOrNull { it.id == target.itemId } ?: return
                item.sets.lastOrNull()?.id ?: return
            }

            PastTarget.Duration -> return
            is PastTarget.New -> return
        }
        writer.launch(
            busy,
            write = { actions().deleteFinishedSet(setId) },
            after = { deleted ->
                if (state.pastId == token) state.closePastEdit()
                if (!deleted) showMessage(lastEntryMessage())
            },
        )
    }

    private fun write(
        busy: BusyFlag,
        token: Int,
        scrollToNew: Boolean = false,
        write: suspend () -> Unit,
    ) {
        writer.launch(
            busy,
            write = write,
            after = {
                if (state.pastId == token) {
                    state.closePastEdit()
                    if (scrollToNew) state.scrollPastToNew()
                }
            },
        )
    }

    /** The draft of a new set or a new activity time of an item already in the workout. */
    private fun addDraft(item: WorkoutItem, entry: CatalogExercise): Pair<PastTarget, LogDraft> {
        if (entry.section == CatalogSection.ACTIVITY) {
            val existing = item.sets.lastOrNull()?.values?.seconds
            val minutes = if (existing != null) {
                activityMinutes(existing)
            } else {
                item.plannedMinutes ?: 30
            }
            return PastTarget.Activity(item.id) to LogDraft(
                itemId = item.id,
                kind = entry.kind,
                weightStepGrams = null,
                values = SetValues(),
                minutes = MinutesDraft.of(minutes),
                unit = unit(),
            )
        }
        val prepared = SetEditor.preparedValues(
            entry.kind,
            item.sets.map { LoggedSet(it.values, it.warmUp) },
            emptyList(),
        )
        return PastTarget.Set(item.id, null) to LogDraft(
            itemId = item.id,
            kind = entry.kind,
            weightStepGrams = item.weightStepGrams,
            values = prepared,
            warmUp = false,
            unit = unit(),
        )
    }
}
