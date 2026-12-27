package io.github.guluevruslan.bybb.ui.past

import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.testing.NoWorkoutActions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.UtcOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class PastEditControllerTest {
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val library = ExerciseLibrary()
    private val lastMessage = "last entry"

    private fun set(
        id: String,
        weightGrams: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        meters: Int? = null,
        warmUp: Boolean = false,
    ) = WorkoutSet(id, SetValues(weightGrams, reps, seconds, meters), warmUp)

    private fun item(
        id: String,
        exerciseId: String,
        sets: List<WorkoutSet> = emptyList(),
        plannedMinutes: Int? = null,
    ) = WorkoutItem(
        id = id,
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = plannedMinutes,
        done = true,
        sets = sets,
        last = null,
    )

    private fun finished(
        items: List<WorkoutItem> = emptyList(),
        minutes: Int = 61,
    ) = FinishedWorkout(
        id = "w1",
        programId = null,
        name = "Back",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        finishedAt = startedAt + minutes.minutes,
        offset = UtcOffset(seconds = 0),
        note = "",
        items = items,
    )

    private class FakeActions : WorkoutActions by NoWorkoutActions {
        val calls = mutableListOf<String>()
        var gate: CompletableDeferred<Unit>? = null
        var fail: Boolean = false
        var deleteResult: Boolean = true

        private suspend fun pause() {
            gate?.await()
            if (fail) error("boom")
        }

        override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) {
            calls += "setFinishedMinutes:$workoutId:$minutes"
            pause()
        }

        override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String {
            calls += "addFinishedItem:$workoutId:$exerciseId"
            pause()
            return "new-item"
        }

        override suspend fun addFinishedSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String {
            calls += "addFinishedSet:$itemId:$kind:${values.weightGrams}:${values.reps}:$warmUp"
            pause()
            return "new-set"
        }

        override suspend fun correctFinishedSet(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ) {
            calls += "correctFinishedSet:$setId:${values.weightGrams}:${values.reps}:$warmUp"
            pause()
        }

        override suspend fun setFinishedActivity(itemId: String, seconds: Int) {
            calls += "setFinishedActivity:$itemId:$seconds"
            pause()
        }

        override suspend fun deleteFinishedSet(setId: String): Boolean {
            calls += "deleteFinishedSet:$setId"
            pause()
            return deleteResult
        }
    }

    private fun openEdit(): AppState {
        val state = AppState()
        state.openHistory()
        state.openPastWorkout("w1")
        state.openEditPast()
        return state
    }

    private fun controller(
        state: AppState,
        actions: FakeActions,
        scope: CoroutineScope,
        shown: MutableList<String>,
    ) = PastEditController(
        state = state,
        actions = { actions },
        writer = WriteRunner(scope, Mutex(), onFailed = { shown += "failed" }),
        lastEntryMessage = { lastMessage },
        showMessage = { shown += it },
        unit = { WeightUnit.KG },
    )

    private fun setDraft(
        itemId: String,
        weightGrams: Int,
        reps: Int,
        warmUp: Boolean = false,
    ) = LogDraft(
        itemId = itemId,
        kind = SetKind.WEIGHT_REPS,
        weightStepGrams = null,
        values = SetValues(weightGrams = weightGrams, reps = reps),
        warmUp = warmUp,
        unit = WeightUnit.KG,
    )

    @Test
    fun newExerciseWritesItemThenSetAndScrolls() {
        runTest {
            val state = openEdit()
            val workout = finished()
            state.openPicker()
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, actions, scope, shown)

            controller.choose(workout, library, "row")
            assertEquals(AppScreen.EditPast, state.screen)
            assertEquals(PastTarget.New("row"), state.pastEdit?.target)
            val draft = state.pastEdit?.draft ?: error("no draft")
            state.changePastDraft(draft.copy(values = SetValues(weightGrams = 60_000, reps = 8)))

            controller.save(workout, library)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    "addFinishedItem:w1:row",
                    "addFinishedSet:new-item:WEIGHT_REPS:60000:8:false",
                ),
                actions.calls,
            )
            assertNull(state.pastEdit)
            assertEquals(1, state.pastScrollId)
            assertEquals(AppScreen.EditPast, state.screen)
            assertEquals(emptyList(), shown)
        }
    }

    @Test
    fun unchangedSetWritesNothingAndCloses() {
        runTest {
            val workout = finished(
                listOf(item("i-row", "row", listOf(set("s1", weightGrams = 60_000, reps = 8)))),
            )
            val state = openEdit()
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, actions, scope, shown)

            controller.openSet(workout, library, "i-row", "s1")
            assertEquals(PastTarget.Set("i-row", "s1"), state.pastEdit?.target)
            controller.save(workout, library)
            advanceUntilIdle()

            assertEquals(emptyList(), actions.calls)
            assertNull(state.pastEdit)
            assertEquals(0, state.pastScrollId)
            assertEquals(emptyList(), shown)
        }
    }

    @Test
    fun secondTapOnSameSheetWritesOnce() {
        runTest {
            val workout = finished(listOf(item("i-row", "row")))
            val state = openEdit()
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, actions, scope, shown)
            state.openPastEdit(PastTarget.Set("i-row", null), setDraft("i-row", 60_000, 8))
            val gate = CompletableDeferred<Unit>()
            actions.gate = gate

            controller.save(workout, library)
            runCurrent()
            controller.save(workout, library)
            runCurrent()
            assertEquals(1, actions.calls.size)

            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(
                listOf("addFinishedSet:i-row:WEIGHT_REPS:60000:8:false"),
                actions.calls,
            )
            assertNull(state.pastEdit)
        }
    }

    @Test
    fun newSheetSavesWhileOldWriteRunsAndOldEndDoesNotCloseIt() {
        runTest {
            val workout = finished(listOf(item("i-row", "row")))
            val state = openEdit()
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, actions, scope, shown)
            state.openPastEdit(PastTarget.Set("i-row", null), setDraft("i-row", 60_000, 8))
            val oldToken = state.pastId
            val oldGate = CompletableDeferred<Unit>()
            actions.gate = oldGate

            controller.save(workout, library)
            runCurrent()
            assertEquals(1, actions.calls.size)

            state.openPastEdit(
                PastTarget.Set("i-row", null),
                setDraft("i-row", 62_500, 5),
            )
            val newToken = state.pastId
            assertEquals(oldToken + 1, newToken)
            val newGate = CompletableDeferred<Unit>()
            actions.gate = newGate
            controller.save(workout, library)
            runCurrent()
            assertEquals(1, actions.calls.size)

            oldGate.complete(Unit)
            runCurrent()
            assertEquals(PastTarget.Set("i-row", null), state.pastEdit?.target)
            assertEquals(newToken, state.pastId)
            assertEquals(2, actions.calls.size)
            assertEquals("addFinishedSet:i-row:WEIGHT_REPS:60000:8:false", actions.calls[0])
            assertEquals("addFinishedSet:i-row:WEIGHT_REPS:62500:5:false", actions.calls[1])

            newGate.complete(Unit)
            advanceUntilIdle()
            assertNull(state.pastEdit)
            assertEquals(emptyList(), shown)
        }
    }

    @Test
    fun failedWriteKeepsSheetAndShowsError() {
        runTest {
            val workout = finished(listOf(item("i-row", "row")))
            val state = openEdit()
            val actions = FakeActions().apply { fail = true }
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, actions, scope, shown)
            state.openPastEdit(PastTarget.Set("i-row", null), setDraft("i-row", 60_000, 8))

            controller.save(workout, library)
            advanceUntilIdle()

            assertEquals(1, actions.calls.size)
            assertEquals(PastTarget.Set("i-row", null), state.pastEdit?.target)
            assertEquals(listOf("failed"), shown)
        }
    }

    @Test
    fun deleteOfLastEntryClosesSheetAndShowsMessage() {
        runTest {
            for ((result, expected) in listOf(
                false to listOf(lastMessage),
                true to emptyList<String>(),
            )) {
                val workout = finished(
                    listOf(item("i-yoga", "yoga", listOf(set("s1", seconds = 1800)))),
                )
                val state = openEdit()
                val actions = FakeActions().apply { deleteResult = result }
                val shown = mutableListOf<String>()
                val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
                val controller = controller(state, actions, scope, shown)
                controller.openSet(workout, library, "i-yoga", "s1")

                controller.delete(workout)
                advanceUntilIdle()

                assertEquals(listOf("deleteFinishedSet:s1"), actions.calls)
                assertNull(state.pastEdit)
                assertEquals(expected, shown)
            }
        }
    }

    @Test
    fun draftWithProblemWritesNothing() {
        runTest {
            val workout = finished()
            val state = openEdit()
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, actions, scope, shown)
            state.openPastEdit(
                PastTarget.Duration,
                LogDraft(
                    itemId = workout.id,
                    kind = SetKind.REPS,
                    weightStepGrams = null,
                    values = SetValues(),
                    minutes = MinutesDraft.of(null),
                    unit = WeightUnit.KG,
                ),
            )

            controller.save(workout, library)
            advanceUntilIdle()

            assertEquals(emptyList(), actions.calls)
            assertEquals(PastTarget.Duration, state.pastEdit?.target)
            assertEquals(emptyList(), shown)
        }
    }
}
