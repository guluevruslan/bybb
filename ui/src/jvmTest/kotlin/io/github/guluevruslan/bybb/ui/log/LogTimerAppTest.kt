package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.fakeWorkout
import io.github.guluevruslan.bybb.ui.testing.fakeWorkoutItem
import io.github.guluevruslan.bybb.ui.testing.hasMessageBar
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.openLogScene
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.waitUntil
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.testing.workoutNow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred

class LogTimerAppTest {
    @Test
    fun timerStartPrepSkipStopAndDone() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-plank", "plank", restSeconds = 60, prepSeconds = 5)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(seconds = 75))
            clock.render(scene)

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.startTimerCalls == 1 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            val timer = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertEquals(75, timer.goalSeconds)
            assertNull(timer.meters)
            assertFalse(timer.warmUp)
            assertEquals(currentTime + 5.seconds, timer.countsFrom)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Приготовьтесь" })

            currentTime = currentTime + 2.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Начать сразу"))
            waitUntil(clock, scene) { workoutActions.skipPrepCalls == 1 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.timer?.countsFrom == currentTime
            }
            repeat(5) { clock.render(scene) }
            val counting = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertEquals(currentTime, counting.countsFrom)

            currentTime = counting.countsFrom + 10.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:10" })
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { workoutActions.stopTimerCalls == 1 }
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }

            val set = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.sets?.single())
            assertEquals(SetValues(seconds = 10), set.values)
            assertFalse(set.warmUp)
            assertEquals(set.id, state.log?.correction?.setId)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Готово" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Получилось" })

            // Done without a change writes nothing and prepares the next set.
            clickNode(scene, clock, scene.nodeByText("Готово"))
            repeat(5) { clock.render(scene) }
            assertEquals(0, workoutActions.correctCalls)
            assertNull(state.log?.correction)
            assertEquals(SetValues(seconds = 10), state.log?.values)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun stopThenDoneWithChangeCorrectsTheStoredSet() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            assertEquals(10, state.log?.values?.seconds)

            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)
            assertEquals(11, state.log?.values?.seconds)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(
                SetValues(seconds = 11),
                workoutActions.workoutFlow.value?.items?.single()?.sets?.single()?.values,
            )
            assertEquals(1, workoutActions.correctCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleStartAndDoubleStopWriteOnlyOnce() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, restSeconds = null)
        val startGate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            startTimerGate = startGate
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            val start = scene.nodeByText("Запустить таймер")
            clickNode(scene, clock, start)
            clickNode(scene, clock, start)
            assertEquals(1, workoutActions.startTimerCalls, "Double start called startTimer twice")
            assertNull(workoutActions.workoutFlow.value?.items?.single()?.timer)

            startGate.complete(Unit)
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            assertEquals(1, workoutActions.startTimerCalls)

            currentTime = currentTime + 5.seconds
            workoutActions.now = currentTime
            workoutActions.deferEmits = true
            val stopGate = CompletableDeferred<Unit>()
            workoutActions.stopTimerGate = stopGate
            repeat(5) { clock.render(scene) }
            val stop = scene.nodeByText("Стоп и записать")
            clickNode(scene, clock, stop)
            clickNode(scene, clock, stop)
            assertEquals(1, workoutActions.stopTimerCalls, "Double tap on stop called stopTimer twice")
            stopGate.complete(Unit)
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            repeat(5) { clock.render(scene) }
            val firstCorrection = assertNotNull(state.log?.correction)
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            // The flow still shows the old timer; a second stop does nothing.
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            repeat(5) { clock.render(scene) }
            assertEquals(2, workoutActions.stopTimerCalls)
            assertEquals(firstCorrection, state.log?.correction)
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertEquals(firstCorrection, state.log?.correction)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun correctionByOneSecondIsSavedByBackArrowSystemBackAndFinish() = withLocale(ru) {
        for (mode in listOf("arrow", "system", "finish")) {
            var currentTime = workoutNow
            val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
            val item = fakeWorkoutItem("i-plank", "plank", restSeconds = null, prepSeconds = 0, timer = timer)
            val workoutActions = FakeWorkoutActions().apply {
                now = currentTime
                workoutFlow.value = fakeWorkout("w1", items = listOf(item))
            }
            val state = AppState().apply {
                openWorkout("w1")
                openLog(item, SetKind.TIME)
            }
            val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
            try {
                repeat(5) { clock.render(scene) }
                clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
                waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
                waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
                repeat(5) { clock.render(scene) }
                clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
                clock.render(scene)
                assertEquals(11, state.log?.values?.seconds)

                when (mode) {
                    "arrow" -> clickNode(scene, clock, scene.nodeByText("Ноги"))
                    "system" -> state.back()
                    "finish" -> clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
                }
                waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
                repeat(5) { clock.render(scene) }
                assertEquals(AppScreen.Workout, state.screen)
                assertNull(state.log)
                assertEquals(1, workoutActions.correctCalls)
                if (mode == "finish") {
                    assertEquals(1, workoutActions.doneCalls)
                    val order = workoutActions.callOrder
                    assertTrue(
                        order.indexOf("correct") in 0 until order.indexOf("done"),
                        "Correction was not saved before setDone: $order",
                    )
                } else {
                    assertEquals(0, workoutActions.doneCalls)
                }
                assertEquals(
                    SetValues(seconds = 11),
                    workoutActions.workoutFlow.value?.items?.single()?.sets?.single()?.values,
                )

                clock.settle(scene)
                clickNode(scene, clock, scene.nodeContaining("Планка"))
                waitUntil(clock, scene) { state.screen == AppScreen.Log }
                repeat(5) { clock.render(scene) }
                assertNull(state.log?.correction)
                assertEquals(SetValues(seconds = 11), state.log?.values)
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun leavingWithoutAChangeWritesNothing() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            repeat(5) { clock.render(scene) }
            state.back()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(0, workoutActions.correctCalls)
            assertNull(state.log)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardAndSaverKeepStoppedDraftWithoutSaving() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)
            val draft = assertNotNull(state.log)

            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals(draft, state.log)
            assertEquals(0, workoutActions.correctCalls)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertEquals(draft, state.log)
            assertEquals(0, workoutActions.correctCalls)

            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(draft, restored.log)
            assertTrue(restored.log?.correction?.afterStop == true)
            assertEquals(11, restored.log?.values?.seconds)
            assertEquals(0, workoutActions.correctCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun deleteWithLateFlowHidesSetAndPreparesNext() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", restSeconds = 60, prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:10" })
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.deferEmits = true
            workoutActions.deleteError = IllegalStateException("Delete failed")
            clickNode(scene, clock, scene.nodeByText("Удалить подход"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.deleteCalls)
            assertNotNull(state.log?.correction)
            assertTrue(clock.render(scene).hasMessageBar(), "Delete error message is not shown")

            workoutActions.deleteError = null
            clickNode(scene, clock, scene.nodeByText("Удалить подход"))
            waitUntil(clock, scene) { workoutActions.deleteCalls == 2 && workoutActions.skipCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(SetValues(seconds = 60), state.log?.values)
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertNull(scene.nodes().firstOrNull { it.text() == "0:10" })
            val order = workoutActions.callOrder
            assertTrue(order.indexOf("delete") in 0 until order.indexOf("skipRest"))

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertNull(state.log?.correction)
            assertNull(scene.nodes().firstOrNull { it.text() == "0:10" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun preparationSheetSavesChangesOnDoneAndBackClosesIt() = withLocale(ru) {
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = null)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("Подготовка 5 с: изменить"))
            clock.settle(scene)
            assertEquals(5, state.prepDraft)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Подготовка" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Планка" })
            assertNull(scene.nodes().firstOrNull { it.text() == "Запустить таймер" })

            clickNode(scene, clock, scene.nodeByDescription("Подготовка больше на секунду"))
            clock.render(scene)
            assertEquals(6, state.prepDraft)

            workoutActions.setPrepError = IllegalStateException("Prep failed")
            clickNode(scene, clock, scene.nodeByText("Готово"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.setPrepCalls)
            assertEquals(6, state.prepDraft)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Prep error message is not shown")

            workoutActions.setPrepError = null
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { workoutActions.setPrepCalls == 2 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.prepSeconds == 6 }
            clock.settle(scene)
            assertNull(state.prepDraft)
            assertEquals("i-plank" to 6, workoutActions.savedPreps.last())
            assertNotNull(scene.nodes().firstOrNull { it.description() == "Подготовка 6 с: изменить" })

            // Closing without Done changes nothing.
            clickNode(scene, clock, scene.nodeByDescription("Подготовка 6 с: изменить"))
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Подготовка больше на секунду"))
            clock.render(scene)
            assertEquals(7, state.prepDraft)
            state.back()
            clock.settle(scene)
            assertNull(state.prepDraft)
            assertEquals(AppScreen.Log, state.screen)
            assertEquals(2, workoutActions.setPrepCalls)
            assertEquals(6, workoutActions.workoutFlow.value?.items?.single()?.prepSeconds)

            // The Saver keeps the open sheet, and system back closes it.
            clickNode(scene, clock, scene.nodeByDescription("Подготовка 6 с: изменить"))
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Подготовка больше на секунду"))
            clock.render(scene)
            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(7, restored.prepDraft)
            assertEquals(AppScreen.Log, restored.screen)
            state.back()
            clock.render(scene)
            assertNull(state.prepDraft)
            assertEquals(AppScreen.Log, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun timerWriteErrorsShowMessageAndChangeNothing() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 5)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(seconds = 75))
            clock.render(scene)

            workoutActions.startTimerError = IllegalStateException("Start failed")
            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.startTimerCalls)
            assertNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Start timer error message is not shown")
            workoutActions.startTimerError = null

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            val started = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            currentTime = currentTime + 2.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }

            workoutActions.skipPrepError = IllegalStateException("Skip failed")
            clickNode(scene, clock, scene.nodeByText("Начать сразу"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.skipPrepCalls)
            assertEquals(started, workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertTrue(clock.render(scene).hasMessageBar(), "Skip prep error message is not shown")
            workoutActions.skipPrepError = null

            clickNode(scene, clock, scene.nodeByText("Начать сразу"))
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.timer?.countsFrom == currentTime
            }
            repeat(5) { clock.render(scene) }

            workoutActions.cancelTimerError = IllegalStateException("Cancel failed")
            clickNode(scene, clock, scene.nodeByText("Отменить"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.cancelTimerCalls)
            assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertTrue(clock.render(scene).hasMessageBar(), "Cancel timer error message is not shown")
            workoutActions.cancelTimerError = null

            clickNode(scene, clock, scene.nodeByText("Отменить"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            currentTime = currentTime + 6.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }

            workoutActions.stopTimerError = IllegalStateException("Stop failed")
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.stopTimerCalls)
            assertNull(state.log?.correction)
            assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.timer)
            assertTrue(clock.render(scene).hasMessageBar(), "Stop timer error message is not shown")
            workoutActions.stopTimerError = null

            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }

            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)
            workoutActions.correctError = IllegalStateException("Correct failed")
            clickNode(scene, clock, scene.nodeByText("Готово"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.correctCalls)
            assertTrue(state.log?.correction?.afterStop == true)
            assertTrue(clock.render(scene).hasMessageBar(), "Stop correction error message is not shown")
            workoutActions.correctError = null

            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 2 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishAndLeavingWriteErrorsShowMessage() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)

            workoutActions.correctError = IllegalStateException("Correct failed")
            clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.correctCalls)
            assertEquals(0, workoutActions.doneCalls)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(state.log?.correction?.afterStop == true)
            assertTrue(clock.render(scene).hasMessageBar(), "Finish correction error message is not shown")
            workoutActions.correctError = null

            workoutActions.doneError = IllegalStateException("Done failed")
            clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
            repeat(3) { clock.render(scene) }
            assertEquals(2, workoutActions.correctCalls)
            assertEquals(1, workoutActions.doneCalls)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Finish done error message is not shown")
            workoutActions.doneError = null

            clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
            waitUntil(clock, scene) { workoutActions.doneCalls == 2 }
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(workoutActions.workoutFlow.value?.items?.single()?.done == true)
        } finally {
            scene.closeFrames()
        }

        var lateTime = workoutNow
        val lateTimer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = lateTime - 10.seconds)
        val lateItem = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = lateTimer)
        val lateActions = FakeWorkoutActions().apply {
            now = lateTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(lateItem))
        }
        val lateState = AppState().apply {
            openWorkout("w1")
            openLog(lateItem, SetKind.TIME)
        }
        val (lateScene, lateClock) = openLogScene(lateState, lateActions, now = { lateTime })
        try {
            repeat(5) { lateClock.render(lateScene) }
            clickNode(lateScene, lateClock, lateScene.nodeByText("Стоп и записать"))
            waitUntil(lateClock, lateScene) { lateState.log?.correction?.afterStop == true }
            waitUntil(lateClock, lateScene) { lateActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { lateClock.render(lateScene) }
            clickNode(lateScene, lateClock, lateScene.nodeByDescription("Получилось: Больше"))
            lateClock.render(lateScene)
            lateActions.correctError = IllegalStateException("Correct failed")
            lateState.back()
            repeat(5) { lateClock.render(lateScene) }
            assertEquals(1, lateActions.correctCalls)
            assertEquals(AppScreen.Workout, lateState.screen)
            assertTrue(lateClock.render(lateScene).hasMessageBar(), "Leaving correction error is not shown")
        } finally {
            lateScene.closeFrames()
        }
    }

    @Test
    fun leavingWhileTimerRunsAndComingBackKeepsMeasuredTime() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-plank",
            "plank",
            restSeconds = null,
            prepSeconds = 0,
            weightStepGrams = null,
        )
        val keep = mutableListOf<Boolean>()
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { currentTime },
            onKeepScreenOn = { keep += it },
        )
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(seconds = 75))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true), keep)

            currentTime = currentTime + 30.seconds
            workoutActions.now = currentTime
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("Идёт таймер") })
            assertEquals(listOf(true, false), keep)

            clickNode(scene, clock, scene.nodeContaining("Планка"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            clock.settle(scene)
            assertEquals(listOf(true, false, true), keep)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:30" })

            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            repeat(5) { clock.render(scene) }
            val set = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.sets?.single())
            assertEquals(SetValues(seconds = 30), set.values)
            assertEquals(listOf(true, false, true, false), keep)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun workoutTimerInPreparationCancelsAndCountedTimerFinishes() = withLocale(ru) {
        var currentTime = workoutNow
        val prepTimer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime + 5.seconds)
        val prepItem = fakeWorkoutItem("i-plank", "plank", prepSeconds = 5, timer = prepTimer)
        val prepActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(prepItem))
        }
        val prepState = AppState().apply { openWorkout("w1") }
        val (prepScene, prepClock) = openLogScene(prepState, prepActions, now = { currentTime })
        try {
            repeat(5) { prepClock.render(prepScene) }
            assertNotNull(prepScene.nodes().firstOrNull { it.text() == "Отменить тренировку" })
            assertNull(prepScene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            assertNotNull(prepScene.nodes().firstOrNull { it.text().contains("Идёт таймер") })
            clickNode(prepScene, prepClock, prepScene.nodeByText("Отменить тренировку"))
            waitUntil(prepClock, prepScene) { prepActions.cancelCalls == 1 }
            repeat(5) { prepClock.render(prepScene) }
            assertEquals(AppScreen.Home, prepState.screen)
        } finally {
            prepScene.closeFrames()
        }

        var runningTime = workoutNow
        val runningTimer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = runningTime)
        val runningItem = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = runningTimer)
        val runningActions = FakeWorkoutActions().apply {
            now = runningTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(runningItem))
        }
        val runningState = AppState().apply { openWorkout("w1") }
        val (runningScene, runningClock) = openLogScene(runningState, runningActions, now = { runningTime })
        try {
            repeat(5) { runningClock.render(runningScene) }
            assertNotNull(runningScene.nodes().firstOrNull { it.text() == "Отменить тренировку" })

            runningTime = runningTime + 1.seconds
            runningActions.now = runningTime
            repeat(5) { runningClock.render(runningScene) }
            assertNotNull(runningScene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            assertNull(runningScene.nodes().firstOrNull { it.text() == "Отменить тренировку" })

            clickNode(runningScene, runningClock, runningScene.nodeByText("Завершить тренировку"))
            waitUntil(runningClock, runningScene) { runningActions.finishCalls == 1 }
            waitUntil(runningClock, runningScene) { runningState.screen == AppScreen.Summary }
            waitUntil(runningClock, runningScene) {
                runningScene.nodes().any { it.text() == "Готово" }
            }
            runningClock.settle(runningScene)
            clickNode(runningScene, runningClock, runningScene.nodeByText("Готово"))
            waitUntil(runningClock, runningScene) { runningState.screen == AppScreen.Home }
            val finished = assertNotNull(runningActions.finishedWorkout)
            val set = assertNotNull(finished.items.single().sets.single())
            assertEquals(SetValues(seconds = 1), set.values)
        } finally {
            runningScene.closeFrames()
        }
    }

    @Test
    fun cancellingWorkoutAfterTimerCountedAsksAndDeletesSets() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 5.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply { openWorkout("w1") }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            state.openProgramMenu()
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            clock.settle(scene)
            assertEquals(ProgramMenu.ASK_DELETE, state.menu)
            assertEquals(0, workoutActions.cancelCalls)
            clickNode(scene, clock, scene.nodeByText("Удалить подходы и выйти"))
            waitUntil(clock, scene) { workoutActions.cancelCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishingWithTimerInPreparationKeepsExistingSetsAndClearsTimer() = withLocale(ru) {
        var currentTime = workoutNow
        val set = WorkoutSet("s1", SetValues(seconds = 30), warmUp = false)
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime + 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", sets = listOf(set), prepSeconds = 10, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply { openWorkout("w1") }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))
            waitUntil(clock, scene) { workoutActions.finishCalls == 1 }
            repeat(5) { clock.render(scene) }
            val finished = assertNotNull(workoutActions.finishedWorkout)
            assertEquals(1, finished.items.single().sets.size)
            assertNull(finished.items.single().timer)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun timerGoalSignalsOncePerTimerOnAnyScreen() = withLocale(ru) {
        var currentTime = workoutNow
        val first = fakeWorkoutItem(
            "i-plank-a",
            "plank",
            prepSeconds = 0,
            timer = SetTimer(goalSeconds = 10, meters = null, warmUp = false, countsFrom = currentTime),
        )
        val second = fakeWorkoutItem(
            "i-plank-b",
            "plank",
            prepSeconds = 0,
            timer = SetTimer(goalSeconds = 20, meters = null, warmUp = false, countsFrom = currentTime),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(first, second))
        }
        val state = AppState()
        var goals = 0
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { currentTime },
            onTimerGoal = { goals += 1 },
        )
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(0, goals)

            currentTime = workoutNow + 9.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(0, goals)

            currentTime = workoutNow + 10.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(1, goals)

            currentTime = workoutNow + 15.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(1, goals)

            currentTime = workoutNow + 20.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(2, goals)

            currentTime = workoutNow + 30.seconds
            repeat(10) { clock.render(scene) }
            assertEquals(2, goals)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun timerGoalSignalIsNotCalledAfterRestartPastGoalOrLateNotice() = withLocale(ru) {
        var pastTime = workoutNow
        val pastItem = fakeWorkoutItem(
            "i-plank",
            "plank",
            prepSeconds = 0,
            timer = SetTimer(goalSeconds = 10, meters = null, warmUp = false, countsFrom = pastTime - 20.seconds),
        )
        val pastActions = FakeWorkoutActions().apply {
            now = pastTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(pastItem))
        }
        var pastGoals = 0
        val (pastScene, pastClock) = openLogScene(
            AppState(),
            pastActions,
            now = { pastTime },
            onTimerGoal = { pastGoals += 1 },
        )
        try {
            repeat(20) { pastClock.render(pastScene) }
            assertEquals(0, pastGoals)
        } finally {
            pastScene.closeFrames()
        }

        var lateTime = workoutNow
        val lateItem = fakeWorkoutItem(
            "i-plank",
            "plank",
            prepSeconds = 0,
            timer = SetTimer(goalSeconds = 10, meters = null, warmUp = false, countsFrom = lateTime),
        )
        val lateActions = FakeWorkoutActions().apply {
            now = lateTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(lateItem))
        }
        var lateGoals = 0
        val (lateScene, lateClock) = openLogScene(
            AppState(),
            lateActions,
            now = { lateTime },
            onTimerGoal = { lateGoals += 1 },
        )
        try {
            repeat(5) { lateClock.render(lateScene) }
            lateTime = workoutNow + 14.seconds
            repeat(10) { lateClock.render(lateScene) }
            assertEquals(0, lateGoals, "A crossing noticed more than 3 seconds late must be silent")
        } finally {
            lateScene.closeFrames()
        }
    }

    @Test
    fun keepScreenOnOnlyWhileLogShowsRunningTimer() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-plank", "plank", restSeconds = null, prepSeconds = 5)
        val keep = mutableListOf<Boolean>()
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { currentTime },
            onKeepScreenOn = { keep += it },
        )
        var closed = false
        try {
            repeat(5) { clock.render(scene) }
            assertTrue(keep.isEmpty(), "Keep screen on was called without a timer: $keep")

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true), keep)

            clickNode(scene, clock, scene.nodeByText("Отменить"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true, false), keep)

            clickNode(scene, clock, scene.nodeByText("Запустить таймер"))
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer != null }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true, false, true), keep)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(listOf(true, false, true, false), keep)

            clickNode(scene, clock, scene.nodeContaining("Планка"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(true, false, true, false, true), keep)

            scene.closeFrames()
            closed = true
            assertEquals(listOf(true, false, true, false, true, false), keep)
        } finally {
            if (!closed) scene.closeFrames()
        }
    }

    @Test
    fun systemBackClosesKeypadBeforeLeavingAndSavingStoppedSet() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.timer == null }
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("Получилось: Больше"))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("0:11"))
            clock.render(scene)
            assertEquals(LogField.SECOND, state.log?.field)

            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertNull(state.log?.field)
            assertEquals(0, workoutActions.correctCalls)

            state.back()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(1, workoutActions.correctCalls)
            assertEquals(11, workoutActions.workoutFlow.value?.items?.single()?.sets?.single()?.values?.seconds)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun invalidStoppedValueWritesNothingOnLeaving() = withLocale(ru) {
        var currentTime = workoutNow
        val timer = SetTimer(goalSeconds = 75, meters = null, warmUp = false, countsFrom = currentTime - 10.seconds)
        val item = fakeWorkoutItem("i-plank", "plank", prepSeconds = 0, timer = timer)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.TIME)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Стоп и записать"))
            waitUntil(clock, scene) { state.log?.correction?.afterStop == true }
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(seconds = null))
            clock.render(scene)
            state.back()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(0, workoutActions.correctCalls)
        } finally {
            scene.closeFrames()
        }
    }
}
