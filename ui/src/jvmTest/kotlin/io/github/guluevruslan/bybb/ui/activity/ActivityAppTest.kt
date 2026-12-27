package io.github.guluevruslan.bybb.ui.activity

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.closeFrames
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

class ActivityAppTest {
    @Test
    fun activityRowOpensActivityScreenAndBackKeepsTimerRunning() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(runningSince = currentTime - 30.seconds),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply { openWorkout("w1") }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("Идёт таймер") })
            clickNode(scene, clock, scene.nodeContaining("Йога"))
            waitUntil(clock, scene) { state.screen == AppScreen.Activity }
            assertEquals("i-yoga", state.activityItemId)
            repeat(5) { clock.render(scene) }
            clock.settle(scene)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:30" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Пауза" })

            clickNode(scene, clock, scene.nodeByText("Ноги"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertNull(state.activityItemId)
            assertEquals(0, workoutActions.pauseActivityCalls)
            clock.settle(scene)
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("Идёт таймер") })
            Unit
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityStartPauseContinueAndErrors() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem("i-yoga", "yoga", plannedMinutes = 30)
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            workoutActions.startActivityError = IllegalStateException("Start failed")
            clickNode(scene, clock, scene.nodeByText("Начать"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.startActivityCalls)
            assertFalse(workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning ?: true)
            assertTrue(clock.render(scene).hasMessageBar(), "Start activity error is not shown")
            workoutActions.startActivityError = null

            clickNode(scene, clock, scene.nodeByText("Начать"))
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning == true
            }
            repeat(5) { clock.render(scene) }
            assertEquals(2, workoutActions.startActivityCalls)
            val started = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.activity)
            assertEquals(currentTime, started.runningSince)
            assertFalse(workoutActions.workoutFlow.value?.items?.single()?.done ?: true)

            currentTime = currentTime + 10.seconds
            workoutActions.now = currentTime
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:10" })
            workoutActions.pauseActivityError = IllegalStateException("Pause failed")
            clickNode(scene, clock, scene.nodeByText("Пауза"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.pauseActivityCalls)
            assertTrue(workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning == true)
            assertTrue(clock.render(scene).hasMessageBar(), "Pause activity error is not shown")
            workoutActions.pauseActivityError = null

            clickNode(scene, clock, scene.nodeByText("Пауза"))
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning == false
            }
            repeat(5) { clock.render(scene) }
            assertEquals(2, workoutActions.pauseActivityCalls)
            assertEquals(10, workoutActions.workoutFlow.value?.items?.single()?.activity?.accumulatedSeconds)

            clickNode(scene, clock, scene.nodeByText("Продолжить"))
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.isRunning == true
            }
            repeat(5) { clock.render(scene) }
            assertEquals(3, workoutActions.startActivityCalls)
            val continued = assertNotNull(workoutActions.workoutFlow.value?.items?.single()?.activity)
            assertEquals(10, continued.accumulatedSeconds)
            assertEquals(currentTime, continued.runningSince)

            // Three fast taps on +5 are queued and all count.
            val addGate = CompletableDeferred<Unit>()
            workoutActions.addActivityGate = addGate
            val plus = scene.nodeByDescription("Больше на 5 минут")
            clickNode(scene, clock, plus)
            clickNode(scene, clock, plus)
            clickNode(scene, clock, plus)
            assertEquals(1, workoutActions.addActivityCalls)
            addGate.complete(Unit)
            waitUntil(clock, scene) { workoutActions.addActivityCalls == 3 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.accumulatedSeconds == 910
            }
            clock.settle(scene)
            assertEquals(
                listOf("i-yoga" to 5, "i-yoga" to 5, "i-yoga" to 5),
                workoutActions.addedMinutes,
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityMinusFiveBelowZeroStaysAtZero() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 120),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "2:00" })
            clickNode(scene, clock, scene.nodeByDescription("Меньше на 5 минут"))
            waitUntil(clock, scene) { workoutActions.addActivityCalls == 1 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.activity?.accumulatedSeconds == 0
            }
            repeat(5) { clock.render(scene) }
            assertEquals(listOf("i-yoga" to -5), workoutActions.addedMinutes)
            assertNotNull(scene.nodes().firstOrNull { it.text() == "0:00" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Записать" })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Запустите таймер или прибавьте минуты" })
            Unit
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityLogWithLateFlowReturnsToWorkoutWithRowDone() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 720),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Записать 12 минут" })
            workoutActions.deferEmits = true
            clickNode(scene, clock, scene.nodeByText("Записать 12 минут"))
            waitUntil(clock, scene) { workoutActions.logActivityCalls == 1 }
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertNull(state.activityItemId)
            repeat(5) { clock.render(scene) }
            // The flow still has the old item, but the pending set shows the row as done.
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("12 минут") })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Готово 1 из 1" })
            assertEquals(1, workoutActions.logActivityCalls)

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("12 минут") })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Готово 1 из 1" })
            val delivered = assertNotNull(workoutActions.workoutFlow.value?.items?.single())
            assertEquals(1, delivered.sets.size)
            assertEquals(SetValues(seconds = 720), delivered.sets.single().values)
            assertTrue(delivered.done)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityLogDoubleTapWritesOnceAndErrorStays() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 60),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            val label = scene.nodes().map { it.text() }.firstOrNull { it.startsWith("Записать 1 ") }
                ?: error("No one-minute log button: " + scene.nodes().map { it.text() })
            assertEquals("Записать 1 минута", label)
            workoutActions.logActivityError = IllegalStateException("Log failed")
            clickNode(scene, clock, scene.nodeByText(label))
            waitUntil(clock, scene) { workoutActions.logActivityCalls == 1 }
            repeat(3) { clock.render(scene) }
            assertEquals(AppScreen.Activity, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Log activity error is not shown")
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size ?: 0)
            workoutActions.logActivityError = null

            val gate = CompletableDeferred<Unit>()
            workoutActions.logActivityGate = gate
            val log = scene.nodeByText(label)
            clickNode(scene, clock, log)
            clickNode(scene, clock, log)
            assertEquals(2, workoutActions.logActivityCalls)
            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            repeat(5) { clock.render(scene) }
            assertEquals(2, workoutActions.logActivityCalls)
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("1 минута") })
            Unit
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityCardSaverAndDisappearingItem() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(runningSince = currentTime - 30.seconds),
        )
        val keep = mutableListOf<Boolean>()
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openActivity(item.id)
        }
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { currentTime },
            onKeepScreenOn = { keep += it },
        )
        try {
            repeat(5) { clock.render(scene) }
            assertTrue(keep.isEmpty(), "Activity screen must not keep the screen on: $keep")
            val token = state.activityId

            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("yoga", state.card.id)
            assertTrue(state.card.fromSheet)
            assertEquals("Home/Workout:w1/Activity:$token/Card:yoga", state.screenPaths.last())

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Activity, state.screen)
            assertEquals("i-yoga", state.activityItemId)

            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(AppScreen.Activity, restored.screen)
            assertEquals("i-yoga", restored.activityItemId)
            assertEquals(token, restored.activityId)
            assertEquals("Home/Workout:w1/Activity:$token", restored.screenPaths.last())
            restored.back()
            assertEquals(AppScreen.Workout, restored.screen)
            assertNull(restored.activityItemId)

            // Removing the item from the running workout answers back from the activity.
            workoutActions.workoutFlow.value = fakeWorkout("w1", items = emptyList())
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertNull(state.activityItemId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityUnloggedTimeCountsForFinishAndCancel() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 30),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply { openWorkout("w1") }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            assertNotNull(scene.nodes().firstOrNull { it.text().contains("На паузе, 0:30") })
            assertNotNull(scene.nodes().firstOrNull { it.text() == "Завершить тренировку" })
            assertNull(scene.nodes().firstOrNull { it.text() == "Отменить тренировку" })

            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))
            waitUntil(clock, scene) { workoutActions.finishCalls == 1 && state.screen == AppScreen.Summary }
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "занятие" } }
            assertTrue(scene.nodes().any { it.text() == "Готово" })
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
        } finally {
            scene.closeFrames()
        }

        var cancelTime = workoutNow
        val cancelItem = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(accumulatedSeconds = 30),
        )
        val cancelActions = FakeWorkoutActions().apply {
            now = cancelTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(cancelItem))
        }
        val cancelState = AppState().apply { openWorkout("w1") }
        val (cancelScene, cancelClock) = openLogScene(
            cancelState,
            cancelActions,
            now = { cancelTime },
        )
        try {
            repeat(5) { cancelClock.render(cancelScene) }
            cancelState.openProgramMenu()
            cancelClock.settle(cancelScene)
            clickNode(cancelScene, cancelClock, cancelScene.nodeByText("Отменить тренировку"))
            cancelClock.settle(cancelScene)
            assertEquals(ProgramMenu.ASK_DELETE, cancelState.menu)
            assertEquals(0, cancelActions.cancelCalls)
            clickNode(cancelScene, cancelClock, cancelScene.nodeByText("Удалить подходы и выйти"))
            waitUntil(cancelClock, cancelScene) {
                cancelActions.cancelCalls == 1 && cancelState.screen == AppScreen.Home
            }
        } finally {
            cancelScene.closeFrames()
        }
    }

    @Test
    fun activityGoalSignalsOnceWhenRunningReachesPlan() = withLocale(ru) {
        var currentTime = workoutNow
        val item = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 1,
            activity = ActivityTimer(runningSince = currentTime),
        )
        val workoutActions = FakeWorkoutActions().apply {
            now = currentTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        var goals = 0
        val (scene, clock) = openLogScene(
            AppState(),
            workoutActions,
            now = { currentTime },
            onTimerGoal = { goals += 1 },
        )
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(0, goals)
            currentTime = workoutNow + 59.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(0, goals)
            currentTime = workoutNow + 60.seconds
            repeat(5) { clock.render(scene) }
            assertEquals(1, goals)
            currentTime = workoutNow + 70.seconds
            repeat(10) { clock.render(scene) }
            assertEquals(1, goals)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activityGoalIsSilentWhenPassedBeforeStartLateOrJumpedOver() = withLocale(ru) {
        // Already passed before the timer is observed.
        val passedActions = FakeWorkoutActions().apply {
            now = workoutNow
            workoutFlow.value = fakeWorkout("w1", items = listOf(
                fakeWorkoutItem(
                    "i-yoga",
                    "yoga",
                    plannedMinutes = 1,
                    activity = ActivityTimer(accumulatedSeconds = 120, runningSince = workoutNow),
                ),
            ))
        }
        var passedGoals = 0
        val (passedScene, passedClock) = openLogScene(
            AppState(),
            passedActions,
            now = { workoutNow },
            onTimerGoal = { passedGoals += 1 },
        )
        try {
            repeat(20) { passedClock.render(passedScene) }
            assertEquals(0, passedGoals)
        } finally {
            passedScene.closeFrames()
        }

        // Jumped over the plan with +5 minutes.
        var jumpTime = workoutNow
        val jumpItem = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 1,
            activity = ActivityTimer(runningSince = jumpTime),
        )
        val jumpActions = FakeWorkoutActions().apply {
            now = jumpTime
            workoutFlow.value = fakeWorkout("w1", items = listOf(jumpItem))
        }
        var jumpGoals = 0
        val (jumpScene, jumpClock) = openLogScene(
            AppState(),
            jumpActions,
            now = { jumpTime },
            onTimerGoal = { jumpGoals += 1 },
        )
        try {
            repeat(5) { jumpClock.render(jumpScene) }
            jumpTime = workoutNow + 10.seconds
            jumpActions.now = jumpTime
            jumpActions.workoutFlow.value = fakeWorkout("w1", items = listOf(
                jumpItem.copy(activity = ActivityTimer(accumulatedSeconds = 70, runningSince = jumpTime)),
            ))
            repeat(10) { jumpClock.render(jumpScene) }
            assertEquals(0, jumpGoals)
        } finally {
            jumpScene.closeFrames()
        }

        // Noticed more than three seconds after the goal.
        var lateTime = workoutNow
        val lateItem = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 1,
            activity = ActivityTimer(runningSince = lateTime),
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
            lateTime = workoutNow + 64.seconds
            repeat(10) { lateClock.render(lateScene) }
            assertEquals(0, lateGoals, "A crossing noticed more than 3 seconds late must be silent")
        } finally {
            lateScene.closeFrames()
        }
    }
}
