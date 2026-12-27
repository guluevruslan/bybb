package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusManager
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.workout.correctedStart
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

@Composable
internal fun EditWorkoutPage(
    workout: Workout,
    state: AppState,
    library: ExerciseLibrary,
    localeLanguage: String,
    pendingSets: Map<String, List<WorkoutSet>>,
    hiddenSetIds: Set<String>,
    zone: TimeZone,
    now: () -> Instant,
    saveChangesFailed: String,
    focusManager: FocusManager,
    scope: CoroutineScope,
    writes: Mutex,
    workoutActions: WorkoutActions,
    showMessage: (String) -> Unit,
    writeRunner: WriteRunner,
) {
    val storedIds = workout.items.map { it.id }
    var order by remember(workout.id) { mutableStateOf<List<String>?>(null) }
    val removedLocally = remember(workout.id) { mutableStateMapOf<String, Boolean>() }
    LaunchedEffect(storedIds) {
        removedLocally.keys
            .filterNot { it in storedIds }
            .forEach(removedLocally::remove)
    }
    var startError by remember(workout.id) { mutableStateOf(false) }
    var noteWasOpen by remember(workout.id) {
        mutableStateOf(state.editNoteOpen)
    }
    fun currentOrder(): List<String> {
        val base = order ?: storedIds
        val known = base.filter { it in storedIds }
        val knownIds = known.toSet()
        val appended = storedIds.filterNot {
            it in knownIds || it in removedLocally
        }
        return (known + appended).filterNot { it in removedLocally }
    }
    val itemIds = currentOrder()
    val visibleWorkout = workout.copy(
        items = workout.items.filterNot { it.id in removedLocally },
    )
    val baseState = editWorkoutState(
        workout = visibleWorkout,
        library = library,
        language = localeLanguage,
        pendingSets = pendingSets,
        hiddenSetIds = hiddenSetIds,
        order = itemIds,
        zone = zone,
    )
    val editState = baseState.copy(
        startSheet = state.editStartSheet,
        startError = startError,
        noteOpen = state.editNoteOpen,
        noteDraft = state.editNoteDraft,
    )
    LaunchedEffect(state.editNoteOpen) {
        if (state.editNoteOpen) {
            noteWasOpen = true
        } else if (noteWasOpen) {
            noteWasOpen = false
            val draft = state.editNoteDraft.trim()
            if (draft != workout.note) {
                val workoutId = workout.id
                writeRunner.launch(write = { workoutActions.setNote(workoutId, draft) })
            }
        }
    }
    EditWorkoutScreen(
        state = editState,
        onBack = state::back,
        onStart = {
            startError = false
            state.openEditStart()
        },
        onStartDone = { hour, minute ->
            val at = correctedStart(LocalTime(hour, minute), now(), zone)
            if (at == null) {
                startError = true
            } else {
                startError = false
                state.closeEditStart()
                val workoutId = workout.id
                writeRunner.launch(write = { workoutActions.setStart(workoutId, at) })
            }
        },
        onStartCancel = state::closeEditStart,
        onNote = {
            noteWasOpen = true
            state.openEditNote(workout.note)
        },
        onNoteDraft = { state.editNoteDraft = it },
        onNoteClose = state::closeEditNote,
        onMoveItem = { itemId, delta ->
            val ids = currentOrder()
            val current = ids.indexOf(itemId)
            if (current >= 0) {
                val target = (current + delta).coerceIn(0, ids.lastIndex)
                if (target != current) {
                    val moved = ids.toMutableList().also {
                        it.removeAt(current)
                        it.add(target, itemId)
                    }
                    order = moved
                    scope.launch {
                        try {
                            writes.withLock {
                                withContext(NonCancellable) {
                                    workoutActions.moveItem(itemId, target)
                                }
                            }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            order = null
                            showMessage(saveChangesFailed)
                        }
                    }
                }
            }
        },
        onRemove = { itemId ->
            val ids = currentOrder()
            if (itemId in ids) {
                order = ids.filterNot { it == itemId }
                removedLocally[itemId] = true
                scope.launch {
                    try {
                        writes.withLock {
                            withContext(NonCancellable) {
                                workoutActions.removeItem(itemId)
                            }
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        order = null
                        removedLocally.remove(itemId)
                        showMessage(saveChangesFailed)
                    }
                }
            }
        },
        onAdd = {
            focusManager.clearFocus()
            state.openPicker()
        },
    )
}
