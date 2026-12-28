package io.github.guluevruslan.bybb.ui.log

import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.input.NumberDraft
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.common.BusyFlag
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import io.github.guluevruslan.bybb.ui.testing.NoWorkoutActions
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LogControllerTest {
    private fun set(
        id: String,
        weightGrams: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        meters: Int? = null,
        warmUp: Boolean = false,
    ) = WorkoutSet(id, SetValues(weightGrams, reps, seconds, meters), warmUp)

    private fun item(
        id: String = "i1",
        exerciseId: String = "row",
        sets: List<WorkoutSet> = emptyList(),
    ) = WorkoutItem(
        id = id,
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
        done = false,
        sets = sets,
        last = null,
    )

    private fun draft(
        itemId: String = "i1",
        values: SetValues = SetValues(weightGrams = 60_000, reps = 8),
        warmUp: Boolean = false,
        correction: LogCorrection? = null,
    ) = LogDraft(
        itemId = itemId,
        kind = SetKind.WEIGHT_REPS,
        weightStepGrams = 2500,
        values = values,
        warmUp = warmUp,
        correction = correction,
        unit = WeightUnit.KG,
    )

    private fun openState(draft: LogDraft, item: WorkoutItem): AppState {
        val state = AppState()
        state.openWorkout("w1")
        state.openLog(item, SetKind.WEIGHT_REPS)
        state.log = draft
        return state
    }

    private fun target(
        item: WorkoutItem,
        pending: PendingWorkout,
        sets: List<WorkoutSet> = pending.effective(item),
    ) = LogTarget(
        item = item,
        kind = SetKind.WEIGHT_REPS,
        sets = sets,
    )

    private class FakeActions : WorkoutActions by NoWorkoutActions {
        val calls = mutableListOf<String>()
        var gate: CompletableDeferred<Unit>? = null
        var fail: Boolean = false
        var logSetResult: String = "s1"
        var stoppedSet: WorkoutSet? = null

        private suspend fun pause() {
            gate?.await()
            if (fail) error("boom")
        }

        override suspend fun logSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String {
            calls += "logSet:$itemId:$kind:$values:$warmUp"
            pause()
            return logSetResult
        }

        override suspend fun correctSet(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ) {
            calls += "correctSet:$setId:$kind:$values:$warmUp"
            pause()
        }

        override suspend fun deleteSet(setId: String) {
            calls += "deleteSet:$setId"
            pause()
        }

        override suspend fun correctSetAndDone(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
            itemId: String,
        ) {
            correctSet(setId, kind, values, warmUp)
            setDone(itemId, true)
        }

        override suspend fun skipRest(workoutId: String) {
            calls += "skipRest:$workoutId"
            pause()
        }

        override suspend fun setDone(itemId: String, done: Boolean) {
            calls += "setDone:$itemId:$done"
            pause()
        }

        override suspend fun stopTimer(itemId: String): WorkoutSet? {
            calls += "stopTimer:$itemId"
            pause()
            return stoppedSet
        }

        override suspend fun startTimer(
            itemId: String,
            goalSeconds: Int,
            meters: Int?,
            warmUp: Boolean,
        ) {
            calls += "startTimer:$itemId:$goalSeconds:$meters:$warmUp"
            pause()
        }

        override suspend fun skipTimerPrep(itemId: String) {
            calls += "skipTimerPrep:$itemId"
            pause()
        }

        override suspend fun cancelTimer(itemId: String) {
            calls += "cancelTimer:$itemId"
            pause()
        }

        override suspend fun setPrep(itemId: String, seconds: Int) {
            calls += "setPrep:$itemId:$seconds"
            pause()
        }
    }

    private fun controller(
        state: AppState,
        pending: PendingWorkout,
        actions: FakeActions,
        scope: CoroutineScope,
        shown: MutableList<String>,
        busy: BusyFlag,
    ) = LogController(
        state = state,
        pending = pending,
        actions = { actions },
        writer = WriteRunner(scope, Mutex(), onFailed = { shown += "failed" }),
        busy = busy,
    )

    @Test
    fun newSetIsWrittenStoredAsPendingAndDraftMovesOn() {
        runTest {
            val workoutItem = item()
            val pending = PendingWorkout()
            val base = draft()
            val state = openState(base, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.log(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(
                listOf("logSet:i1:WEIGHT_REPS:SetValues(weightGrams=60000, reps=8, seconds=null, meters=null):false"),
                actions.calls,
            )
            val written = WorkoutSet("s1", SetValues(weightGrams = 60_000, reps = 8), false)
            assertEquals(listOf(written), pending.sets["i1"])
            assertEquals(base.afterLog(listOf(written), emptyList()), state.log)
            assertFalse(busy.on)
            assertEquals(emptyList(), shown)
        }
    }

    @Test
    fun deliveredSetIdIsNotAddedTwice() {
        runTest {
            val delivered = set("s1", weightGrams = 60_000, reps = 8)
            val workoutItem = item(sets = listOf(delivered))
            val pending = PendingWorkout()
            val base = draft()
            val state = openState(base, workoutItem)
            val actions = FakeActions().apply { logSetResult = "s1" }
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.log(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(1, actions.calls.size)
            assertEquals(emptyList(), pending.sets["i1"].orEmpty())
            assertEquals(base.afterLog(listOf(delivered), emptyList()), state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun correctionReplacesPendingSetAndLeavesCorrectionMode() {
        runTest {
            val stored = set("s1", weightGrams = 50_000, reps = 8)
            val workoutItem = item(sets = listOf(stored))
            val pending = PendingWorkout()
            val base = draft()
            val correcting = base.startCorrection(stored)
                .copy(values = SetValues(weightGrams = 62_500, reps = 5))
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.log(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(
                listOf(
                    "correctSet:s1:WEIGHT_REPS:SetValues(weightGrams=62500, reps=5, seconds=null, meters=null):false",
                ),
                actions.calls,
            )
            val corrected = WorkoutSet("s1", SetValues(weightGrams = 62_500, reps = 5), false)
            assertEquals(listOf(corrected), pending.sets["i1"])
            val updated = state.log ?: error("no draft")
            assertNull(updated.correction)
            assertEquals(correcting.afterLog(listOf(corrected), emptyList()), updated)
            assertFalse(busy.on)
        }
    }

    @Test
    fun secondTapWhileWriteRunsWritesOnce() {
        runTest {
            val workoutItem = item()
            val pending = PendingWorkout()
            val base = draft()
            val state = openState(base, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)
            val gate = CompletableDeferred<Unit>()
            actions.gate = gate

            controller.log(target(workoutItem, pending))
            runCurrent()
            controller.log(target(workoutItem, pending))
            runCurrent()
            assertEquals(1, actions.calls.size)

            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(1, actions.calls.size)
            assertFalse(busy.on)
        }
    }

    @Test
    fun failedWriteKeepsDraftAddsNoPendingSetFreesBusyAndShowsError() {
        runTest {
            val workoutItem = item()
            val pending = PendingWorkout()
            val base = draft()
            val state = openState(base, workoutItem)
            val actions = FakeActions().apply { fail = true }
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.log(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(1, actions.calls.size)
            assertEquals(emptyList(), pending.sets["i1"].orEmpty())
            assertEquals(base, state.log)
            assertFalse(busy.on)
            assertEquals(listOf("failed"), shown)
        }
    }

    @Test
    fun itemChangedWhileWriteRunsLeavesOtherDraftAndStoresPendingSet() {
        runTest {
            val workoutItem = item()
            val pending = PendingWorkout()
            val base = draft()
            val other = draft(itemId = "i2")
            val state = openState(base, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)
            val gate = CompletableDeferred<Unit>()
            actions.gate = gate

            controller.log(target(workoutItem, pending))
            runCurrent()
            state.log = other
            gate.complete(Unit)
            advanceUntilIdle()

            val written = WorkoutSet("s1", SetValues(weightGrams = 60_000, reps = 8), false)
            assertEquals(listOf(written), pending.sets["i1"])
            assertEquals(other, state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun correctionAfterStopWithoutChangeWritesNothing() {
        runTest {
            val stopped = set("s1", weightGrams = 60_000, reps = 8)
            val workoutItem = item(sets = listOf(stopped))
            val pending = PendingWorkout()
            val base = draft()
            val draftAfterStop = base.afterStop(stopped, listOf(stopped), emptyList())
            assertFalse(draftAfterStop.changed)
            val state = openState(draftAfterStop, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.log(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(emptyList(), actions.calls)
            assertEquals(emptyList(), pending.sets["i1"].orEmpty())
            assertEquals(
                draftAfterStop.afterLog(listOf(stopped), emptyList()),
                state.log,
            )
            assertFalse(busy.on)
        }
    }

    @Test
    fun stopTimerStoresStoppedSetAndOpensItsCorrection() {
        runTest {
            val workoutItem = item()
            val pending = PendingWorkout()
            val base = draft()
            val state = openState(base, workoutItem)
            val stopped = set("s1", weightGrams = 60_000, reps = 8)
            val actions = FakeActions().apply { stoppedSet = stopped }
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.stopTimer(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(listOf("stopTimer:i1"), actions.calls)
            assertEquals(listOf(stopped), pending.sets["i1"])
            val updated = state.log ?: error("no draft")
            assertEquals(stopped.id, updated.correction?.setId)
            assertTrue(updated.correction?.afterStop == true)
            assertEquals(base.afterStop(stopped, listOf(stopped), emptyList()), updated)
            assertFalse(busy.on)
        }
    }

    @Test
    fun stopTimerReturningNullChangesNothing() {
        runTest {
            val workoutItem = item()
            val pending = PendingWorkout()
            val base = draft()
            val state = openState(base, workoutItem)
            val actions = FakeActions().apply { stoppedSet = null }
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.stopTimer(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(listOf("stopTimer:i1"), actions.calls)
            assertEquals(emptyList(), pending.sets["i1"].orEmpty())
            assertEquals(base, state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun deleteAfterStopHidesSetWithoutSkipRest() {
        runTest {
            val stopped = set("s1", weightGrams = 60_000, reps = 8)
            val workoutItem = item(sets = listOf(stopped))
            val pending = PendingWorkout()
            val base = draft()
            val draftAfterStop = base.afterStop(stopped, listOf(stopped), emptyList())
            val state = openState(draftAfterStop, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.deleteCorrection(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(listOf("deleteSet:s1"), actions.calls)
            assertTrue("s1" in pending.hiddenIds)
            assertEquals(emptyList(), pending.sets["i1"].orEmpty())
            val next = draftAfterStop.copy(correction = null, field = null, input = null)
            assertEquals(next.afterLog(emptyList(), emptyList()), state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun deletingOrdinaryCorrectionRestoresDraftValuesAndHidesSet() {
        runTest {
            val first = set("s1", weightGrams = 60_000, reps = 8)
            val second = set("s2", weightGrams = 62_500, reps = 8)
            val workoutItem = item(sets = listOf(first, second))
            val pending = PendingWorkout()
            val base = draft(values = SetValues(weightGrams = 70_000, reps = 6))
            val correcting = base.startCorrection(second)
                .copy(values = SetValues(weightGrams = 65_000, reps = 10))
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.deleteCorrection(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(listOf("deleteSet:s2"), actions.calls)
            assertTrue("s2" in pending.hiddenIds)
            assertEquals(emptyList(), pending.sets["i1"].orEmpty())
            assertEquals(base, state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun deletingOnlySetKeepsUserChangedValues() {
        runTest {
            val only = set("s1", weightGrams = 60_000, reps = 8)
            val last = set("last", weightGrams = 50_000, reps = 10)
            val workoutItem = item(sets = listOf(only)).copy(
                last = LastResult(
                    date = LocalDate(2026, 12, 21),
                    sets = listOf(last),
                ),
            )
            val pending = PendingWorkout()
            val base = draft(values = SetValues(weightGrams = 70_000, reps = 6))
            val correcting = base.startCorrection(only)
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.deleteCorrection(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(listOf("deleteSet:s1"), actions.calls)
            assertTrue("s1" in pending.hiddenIds)
            assertEquals(base, state.log)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)
            assertFalse(busy.on)
        }
    }

    @Test
    fun deletingOnlySetWithUnchangedDraftPreparesFirstSetFromLastTime() {
        runTest {
            val only = set("s1", weightGrams = 60_000, reps = 8)
            val last = set("last", weightGrams = 50_000, reps = 10)
            val workoutItem = item(sets = listOf(only)).copy(
                last = LastResult(
                    date = LocalDate(2026, 12, 21),
                    sets = listOf(last),
                ),
            )
            val pending = PendingWorkout()
            val base = draft(values = SetValues(weightGrams = 60_000, reps = 8))
            val correcting = base.startCorrection(only)
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.deleteCorrection(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(listOf("deleteSet:s1"), actions.calls)
            assertEquals(
                SetValues(weightGrams = 50_000, reps = 10),
                state.log?.values,
            )
            assertNull(state.log?.correction)
            assertFalse(busy.on)
        }
    }

    @Test
    fun deletingAccidentalSetRepreparesValuesFromRemainingSets() {
        runTest {
            val first = set("s1", weightGrams = 10_000, reps = 10)
            val second = set("s2", weightGrams = 10_000, reps = 10)
            val accidental = set("s3", weightGrams = 1000, reps = 10)
            val workoutItem = item(sets = listOf(first, second, accidental))
            val pending = PendingWorkout()
            val base = draft(values = SetValues(weightGrams = 1000, reps = 10))
            val correcting = base.startCorrection(accidental)
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.deleteCorrection(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(listOf("deleteSet:s3"), actions.calls)
            assertTrue("s3" in pending.hiddenIds)
            assertEquals(
                SetValues(weightGrams = 10_000, reps = 10),
                state.log?.values,
            )
            assertNull(state.log?.correction)
            assertFalse(busy.on)
        }
    }

    @Test
    fun deletingOrdinaryCorrectionWithInvalidTypedNumberClosesKeypad() {
        runTest {
            val stored = set("s1", weightGrams = 60_000, reps = 8)
            val workoutItem = item(sets = listOf(stored))
            val pending = PendingWorkout()
            val base = draft()
            val correcting = base.startCorrection(stored)
                .copy(
                    values = SetValues(weightGrams = 60_000, reps = 0),
                    field = LogField.SECOND,
                    input = LogInput.Number(NumberDraft.reps(0)),
                )
            assertNotNull(correcting.problem)
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.deleteCorrection(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(listOf("deleteSet:s1"), actions.calls)
            assertTrue("s1" in pending.hiddenIds)
            val next = assertNotNull(state.log)
            assertNull(next.correction)
            assertNull(next.field)
            assertNull(next.input)
            assertEquals(SetValues(weightGrams = 20_000, reps = 10), next.values)
            assertFalse(busy.on)
        }
    }

    @Test
    fun secondTapWhileDeleteRunsDeletesOnce() {
        runTest {
            val first = set("s1", weightGrams = 60_000, reps = 8)
            val second = set("s2", weightGrams = 62_500, reps = 8)
            val workoutItem = item(sets = listOf(first, second))
            val pending = PendingWorkout()
            val base = draft()
            val correcting = base.startCorrection(second)
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)
            val gate = CompletableDeferred<Unit>()
            actions.gate = gate

            controller.deleteCorrection(target(workoutItem, pending))
            runCurrent()
            controller.deleteCorrection(target(workoutItem, pending))
            runCurrent()
            assertEquals(1, actions.calls.size)

            gate.complete(Unit)
            advanceUntilIdle()
            assertEquals(listOf("deleteSet:s2"), actions.calls)
            assertFalse(busy.on)
        }
    }

    @Test
    fun finishWithChangedCorrectionWritesCorrectionBeforeSetDoneAndClosesLog() {
        runTest {
            val stopped = set("s1", weightGrams = 60_000, reps = 8)
            val workoutItem = item(sets = listOf(stopped))
            val pending = PendingWorkout()
            val base = draft()
            val correctedDraft = base.afterStop(stopped, listOf(stopped), emptyList())
                .copy(values = SetValues(weightGrams = 62_500, reps = 5))
            assertTrue(correctedDraft.changed)
            val state = openState(correctedDraft, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)
            val session = LogSession("").apply {
                stopDirty = true
                stopDraft = correctedDraft
            }

            controller.finish(target(workoutItem, pending), session)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    "correctSet:s1:WEIGHT_REPS:SetValues(weightGrams=62500, reps=5, seconds=null, meters=null):false",
                    "setDone:i1:true",
                ),
                actions.calls,
            )
            val corrected = WorkoutSet("s1", SetValues(weightGrams = 62_500, reps = 5), false)
            assertEquals(listOf(corrected), pending.sets["i1"])
            assertNull(state.log)
            assertFalse(session.stopDirty)
            assertNull(session.stopDraft)
            assertFalse(busy.on)
        }
    }

    @Test
    fun finishWithoutCorrectionOnlyCallsSetDone() {
        runTest {
            val workoutItem = item()
            val pending = PendingWorkout()
            val base = draft()
            val state = openState(base, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)
            val session = LogSession("")

            controller.finish(target(workoutItem, pending), session)
            advanceUntilIdle()

            assertEquals(listOf("setDone:i1:true"), actions.calls)
            assertNull(state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun draftWithProblemWritesNothing() {
        runTest {
            val workoutItem = item()
            val pending = PendingWorkout()
            val base = draft(values = SetValues())
            val state = openState(base, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.log(target(workoutItem, pending))
            advanceUntilIdle()

            assertEquals(emptyList(), actions.calls)
            assertEquals(emptyList(), pending.sets["i1"].orEmpty())
            assertEquals(base, state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun stoppedCorrectionIsSavedEvenWhenScopeIsCancelledRightAfterLaunch() {
        runTest {
            val stopped = set("s1", weightGrams = 60_000, reps = 8)
            val workoutItem = item(sets = listOf(stopped))
            val pending = PendingWorkout()
            val base = draft()
            val changed = base.afterStop(stopped, listOf(stopped), emptyList())
                .copy(values = SetValues(weightGrams = 62_500, reps = 5))
            assertTrue(changed.changed)
            val state = openState(changed, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val writes = Mutex()
            val controller = LogController(
                state = state,
                pending = pending,
                actions = { actions },
                writer = WriteRunner(scope, writes, onFailed = { shown += "failed" }),
                busy = busy,
            )

            CoroutineScope(scope.coroutineContext + NonCancellable).launch {
                controller.saveStoppedCorrection(changed, writes)
            }
            scope.cancel()
            advanceUntilIdle()

            assertEquals(
                listOf(
                    "correctSet:s1:WEIGHT_REPS:SetValues(weightGrams=62500, reps=5, seconds=null, meters=null):false",
                ),
                actions.calls,
            )
            val corrected = WorkoutSet("s1", SetValues(weightGrams = 62_500, reps = 5), false)
            assertEquals(listOf(corrected), pending.sets["i1"])
            assertEquals(emptyList(), shown)
            assertFalse(busy.on)
        }
    }

    @Test
    fun unchangedStoppedCorrectionWritesNothing() {
        runTest {
            val stopped = set("s1", weightGrams = 60_000, reps = 8)
            val workoutItem = item(sets = listOf(stopped))
            val pending = PendingWorkout()
            val base = draft()
            val draftAfterStop = base.afterStop(stopped, listOf(stopped), emptyList())
            assertFalse(draftAfterStop.changed)
            val state = openState(draftAfterStop, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.saveStoppedCorrection(draftAfterStop, Mutex())
            advanceUntilIdle()

            assertEquals(emptyList(), actions.calls)
            assertEquals(emptyList(), pending.sets["i1"].orEmpty())
            assertEquals(draftAfterStop, state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun finishWithChangedEarlierCorrectionWritesCorrectionAndDone() {
        runTest {
            val stored = set("s1", weightGrams = 50_000, reps = 8)
            val workoutItem = item(sets = listOf(stored))
            val pending = PendingWorkout()
            val base = draft()
            val correcting = base.startCorrection(stored)
                .copy(values = SetValues(weightGrams = 62_500, reps = 5))
            assertTrue(correcting.changed)
            assertFalse(correcting.correction!!.afterStop)
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)
            val session = LogSession("")

            controller.finish(target(workoutItem, pending), session)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    "correctSet:s1:WEIGHT_REPS:SetValues(weightGrams=62500, reps=5, seconds=null, meters=null):false",
                    "setDone:i1:true",
                ),
                actions.calls,
            )
            val corrected = WorkoutSet("s1", SetValues(weightGrams = 62_500, reps = 5), false)
            assertEquals(listOf(corrected), pending.sets["i1"])
            assertNull(state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun finishWithInvalidCorrectionKeepsPageOpenAndWritesNothing() {
        runTest {
            val stored = set("s1", weightGrams = 50_000, reps = 8)
            val workoutItem = item(sets = listOf(stored))
            val pending = PendingWorkout()
            val base = draft()
            val correcting = base.startCorrection(stored)
                .copy(values = SetValues(weightGrams = 50_000, reps = 0))
            val problem = assertNotNull(correcting.problem)
            assertFalse(correcting.changed)
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)
            val session = LogSession("")

            controller.finish(target(workoutItem, pending), session)
            advanceUntilIdle()

            assertEquals(emptyList(), actions.calls)
            assertEquals(problem, state.log?.field)
            assertEquals(correcting.open(problem), state.log)
            assertFalse(busy.on)

            controller.finish(target(workoutItem, pending), session)
            advanceUntilIdle()

            assertEquals(emptyList(), actions.calls)
            assertEquals(problem, state.log?.field)
            assertEquals(correcting.open(problem), state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun finishWithInvalidDraftAndNoCorrectionWritesDoneAndCloses() {
        runTest {
            val stored = set("s1", weightGrams = 50_000, reps = 8)
            val workoutItem = item(sets = listOf(stored))
            val pending = PendingWorkout()
            val base = draft(values = SetValues(weightGrams = 60_000, reps = 0))
            val problem = assertNotNull(base.problem)
            assertNull(base.correction)
            val state = openState(base, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)
            val session = LogSession("")

            controller.finish(target(workoutItem, pending), session)
            advanceUntilIdle()

            assertEquals(listOf("setDone:i1:true"), actions.calls)
            assertNull(state.log)
            assertFalse(busy.on)
        }
    }

    @Test
    fun correctionNotAfterStopWritesNothingOnLeave() {
        runTest {
            val stored = set("s1", weightGrams = 50_000, reps = 8)
            val workoutItem = item(sets = listOf(stored))
            val pending = PendingWorkout()
            val base = draft()
            val correcting = base.startCorrection(stored)
                .copy(values = SetValues(weightGrams = 62_500, reps = 5))
            assertTrue(correcting.changed)
            val state = openState(correcting, workoutItem)
            val actions = FakeActions()
            val shown = mutableListOf<String>()
            val busy = BusyFlag()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = controller(state, pending, actions, scope, shown, busy)

            controller.saveStoppedCorrection(correcting, Mutex())
            advanceUntilIdle()

            assertEquals(emptyList(), actions.calls)
            assertEquals(emptyList(), pending.sets["i1"].orEmpty())
            assertEquals(correcting, state.log)
            assertFalse(busy.on)
        }
    }
}
