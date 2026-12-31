package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.fakeWeightSet
import io.github.guluevruslan.bybb.ui.testing.fakeWorkout
import io.github.guluevruslan.bybb.ui.testing.fakeWorkoutItem
import io.github.guluevruslan.bybb.ui.testing.hasMessageBar
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.noteFieldText
import io.github.guluevruslan.bybb.ui.testing.openLogScene
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.setNoteText
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.waitUntil
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.testing.workoutNow
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class LogAppTest {
    private fun scrollSlotsLeft(scene: ImageComposeScene, clock: Clock, anchor: Offset) {
        repeat(30) {
            scene.sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = anchor,
                scrollDelta = Offset(-40f, 0f),
            )
            clock.render(scene)
        }
    }

    @Test
    fun logFullWorkoutPath() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(
                program(
                    "Ноги",
                    items = listOf(ProgramItem("i-row", "row", null, 2500, null, null)),
                ),
            ),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(
                        fakeWorkoutItem(
                            id = "i-row",
                            exerciseId = "row",
                            restSeconds = null,
                            weightStepGrams = 2500,
                        ),
                    ),
                )
            }
        }
        val state = AppState()
        val (scene, clock) = openLogScene(state, workoutActions, actions)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeContaining("Тяга штанги в наклоне"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            scene.nodeByText("Записать подход 1")

            // Warm-up set.
            clock.click(scene, scene.nodeByText("Разминка").center().x, scene.nodeByText("Разминка").center().y)
            clock.render(scene)
            assertTrue(state.log?.warmUp == true)
            clickNode(scene, clock, scene.nodeByText("Записать разминку"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 1 }
            repeat(5) { clock.render(scene) }

            // First working set: 60 kg x 8.
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            scene.nodeByText("Записать подход 1")
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 2 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 2 }
            repeat(5) { clock.render(scene) }
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)

            // Second working set: step the weight up by 2.5 kg.
            clickNode(scene, clock, scene.nodeByDescription("Вес, кг: Больше"))
            clock.render(scene)
            assertEquals(62_500, state.log?.values?.weightGrams)
            scene.nodeByText("Записать подход 2")
            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            waitUntil(clock, scene) { workoutActions.logCalls == 3 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 3 }
            repeat(5) { clock.render(scene) }

            // Third working set, then correct it.
            clickNode(scene, clock, scene.nodeByText("Записать подход 3"))
            waitUntil(clock, scene) { workoutActions.logCalls == 4 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 4 }
            repeat(5) { clock.render(scene) }
            val restBefore = workoutActions.workoutFlow.value?.rest

            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertEquals("set-3", state.log?.correction?.setId)
            clickNode(scene, clock, scene.nodeByDescription("Повторы: Меньше"))
            clock.render(scene)
            assertEquals(7, state.log?.values?.reps)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(restBefore, workoutActions.workoutFlow.value?.rest)
            val corrected = workoutActions.workoutFlow.value?.items?.single()?.sets?.last()
            assertEquals(SetValues(weightGrams = 62_500, reps = 7), corrected?.values)

            // Finish the exercise and return to the workout.
            clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals(1, workoutActions.doneCalls)
            assertTrue(workoutActions.workoutFlow.value?.items?.single()?.done == true)

            // Finish the workout; the stored sets are kept without loss or doubling.
            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Summary }
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.finishCalls)
            assertTrue(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            assertEquals(4, workoutActions.logCalls)
            val stored = workoutActions.finishedWorkout
            assertNotNull(stored)
            val sets = stored.items.single().sets
            assertEquals(4, sets.size)
            assertEquals(
                listOf(
                    Triple(SetValues(weightGrams = 20_000, reps = 10), true, "set-0"),
                    Triple(SetValues(weightGrams = 60_000, reps = 8), false, "set-1"),
                    Triple(SetValues(weightGrams = 62_500, reps = 8), false, "set-2"),
                    Triple(SetValues(weightGrams = 62_500, reps = 7), false, "set-3"),
                ),
                sets.map { Triple(it.values, it.warmUp, it.id) },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun warmUpButtonHidesAfterWorkingSetAndReturnsDuringCorrection(): Unit = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }

            // Before any working set the button is there.
            scene.nodeByText("Разминка")

            // A warm-up alone never hides it.
            clickNode(scene, clock, scene.nodeByText("Разминка"))
            clock.render(scene)
            assertTrue(state.log?.warmUp == true)
            clickNode(scene, clock, scene.nodeByText("Записать разминку"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 1
            }
            repeat(5) { clock.render(scene) }
            scene.nodeByText("Разминка")

            // The first working set hides it and the correction button takes the whole width.
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 2 }
            waitUntil(clock, scene) {
                workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 2
            }
            repeat(5) { clock.render(scene) }
            assertFalse(scene.nodes().any { it.text() == "Разминка" })
            val correctRect = scene.nodeByText("Исправить прошлый").boundsInRoot
            assertEquals(16f, correctRect.left, 1f)
            assertEquals(374f, correctRect.right, 1f)

            // A correction brings the warm-up button back; cancelling hides it again.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            scene.nodeByText("Разминка")
            clickNode(scene, clock, scene.nodeByText("Не исправлять"))
            clock.render(scene)
            assertFalse(scene.nodes().any { it.text() == "Разминка" })

            // A wrongly logged working set can be changed to a warm-up.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Разминка"))
            clock.render(scene)
            assertTrue(state.log?.warmUp == true)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertTrue(
                workoutActions.workoutFlow.value?.items?.single()?.sets?.all { it.warmUp } == true,
            )
            scene.nodeByText("Разминка")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tapOnFirstLoggedSetCorrectsItInPlaceAndKeepsPreparedValues(): Unit = withLocale(ru) {
        val sets = listOf(
            fakeWeightSet("set-1", 60_000, 8),
            fakeWeightSet("set-2", 62_500, 8),
            fakeWeightSet("set-3", 65_000, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
            log = log!!.copy(values = SetValues(weightGrams = 70_000, reps = 6))
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("60×8: исправить"))
            clock.render(scene)
            assertEquals("set-1", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)
            clickNode(scene, clock, scene.nodeByDescription("Повторы: Меньше"))
            clock.render(scene)
            assertEquals(7, state.log?.values?.reps)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)
            val corrected = workoutActions.workoutFlow.value!!.items.single().sets
            assertEquals(listOf("set-1", "set-2", "set-3"), corrected.map { it.id })
            assertEquals(
                listOf(
                    SetValues(weightGrams = 60_000, reps = 7),
                    SetValues(weightGrams = 62_500, reps = 8),
                    SetValues(weightGrams = 65_000, reps = 8),
                ),
                corrected.map { it.values },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tappingSameSlotCancelsAndAnotherSlotSwitchesWithoutSaving(): Unit = withLocale(ru) {
        val sets = listOf(
            fakeWeightSet("set-1", 60_000, 8),
            fakeWeightSet("set-2", 62_500, 8),
            fakeWeightSet("set-3", 65_000, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
            log = log!!.copy(values = SetValues(weightGrams = 70_000, reps = 6))
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("60×8: исправить"))
            clock.render(scene)
            assertEquals("set-1", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)

            // The same slot cancels the correction and restores the prepared values.
            clickNode(scene, clock, scene.nodeByDescription("60×8: исправить"))
            clock.render(scene)
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)

            // Another slot replaces the open correction without saving it.
            clickNode(scene, clock, scene.nodeByDescription("62,5×8: исправить"))
            clock.render(scene)
            assertEquals("set-2", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 62_500, reps = 8), state.log?.values)
            clickNode(scene, clock, scene.nodeByDescription("65×8: исправить"))
            clock.render(scene)
            assertEquals("set-3", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 65_000, reps = 8), state.log?.values)

            clickNode(scene, clock, scene.nodeByText("Не исправлять"))
            clock.render(scene)
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)
            assertEquals(0, workoutActions.correctCalls)
            val unchanged = workoutActions.workoutFlow.value!!.items.single().sets
            assertEquals(sets, unchanged)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun warmUpSlotCanBeCorrectedByTap(): Unit = withLocale(ru) {
        val sets = listOf(
            WorkoutSet("set-1", SetValues(weightGrams = 20_000, reps = 10), warmUp = true),
            fakeWeightSet("set-2", 60_000, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("20×10, разминка: исправить"))
            clock.render(scene)
            assertEquals("set-1", state.log?.correction?.setId)
            assertTrue(state.log?.warmUp == true)
            clickNode(scene, clock, scene.nodeByDescription("Повторы: Больше"))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            val corrected = workoutActions.workoutFlow.value!!.items.single().sets
            assertEquals(listOf("set-1", "set-2"), corrected.map { it.id })
            assertEquals(SetValues(weightGrams = 20_000, reps = 11), corrected[0].values)
            assertTrue(corrected[0].warmUp)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun slotsAreNotClickableWithRunningTimerOrAfterStopInTheApp(): Unit = withLocale(ru) {
        val timerItem = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = listOf(fakeWeightSet("set-1", 60_000, 8)),
            timer = SetTimer(
                goalSeconds = 75,
                meters = null,
                warmUp = false,
                countsFrom = workoutNow - 10.seconds,
            ),
        )
        val timerActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(timerItem))
        }
        val timerState = AppState().apply {
            openWorkout("w1")
            openLog(timerItem, SetKind.WEIGHT_REPS)
        }
        val (timerScene, timerClock) = openLogScene(timerState, timerActions)
        try {
            repeat(5) { timerClock.render(timerScene) }
            timerScene.nodeByText("Стоп и записать")
            assertFalse(timerScene.nodes().any { it.description() == "60×8: исправить" })
            val slot = timerScene.nodeByText("60×8")
            clickNode(timerScene, timerClock, slot)
            timerClock.render(timerScene)
            assertNull(timerState.log?.correction)
        } finally {
            timerScene.closeFrames()
        }

        val timeSets = listOf(
            WorkoutSet("s1", SetValues(seconds = 75), warmUp = false),
            WorkoutSet("s2", SetValues(seconds = 76), warmUp = false),
            WorkoutSet("s3", SetValues(seconds = 77), warmUp = false),
        )
        val plank = fakeWorkoutItem(id = "i-plank", exerciseId = "plank", sets = timeSets)
        val stoppedActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(plank))
        }
        val stoppedState = AppState().apply {
            openWorkout("w1")
            openLog(plank, SetKind.TIME)
            log = log!!.afterStop(timeSets.last(), timeSets, emptyList())
        }
        val (stoppedScene, stoppedClock) = openLogScene(stoppedState, stoppedActions)
        try {
            repeat(5) { stoppedClock.render(stoppedScene) }
            stoppedScene.nodeByText("Удалить подход")
            assertFalse(stoppedScene.nodes().any { it.description() == "1:17: исправить" })
            val slot = stoppedScene.nodeByText("1:16")
            clickNode(stoppedScene, stoppedClock, slot)
            stoppedClock.render(stoppedScene)
            assertEquals("s3", stoppedState.log?.correction?.setId)
        } finally {
            stoppedScene.closeFrames()
        }
    }

    @Test
    fun correctPreviousButtonStillCorrectsTheLastSet(): Unit = withLocale(ru) {
        val sets = listOf(
            fakeWeightSet("set-1", 60_000, 8),
            fakeWeightSet("set-2", 62_500, 8),
            fakeWeightSet("set-3", 65_000, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertEquals("set-3", state.log?.correction?.setId)
            assertEquals(SetValues(weightGrams = 65_000, reps = 8), state.log?.values)
            clickNode(scene, clock, scene.nodeByText("Не исправлять"))
            clock.render(scene)
            assertNull(state.log?.correction)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun sixSetsScrollToCurrentAndFirstSetIsCorrectable(): Unit = withLocale(ru) {
        val sets = (1..6).map { index ->
            fakeWeightSet("set-$index", 57_500 + index * 2500, 8)
        }
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            val current = scene.nodeByText("7")
            assertTrue(current.boundsInRoot.width > 0f, "CURRENT is not visible at first")
            assertFalse(
                scene.nodes().any {
                    it.description() == "60×8: исправить" && it.boundsInRoot.width > 0f
                },
                "The first set is visible before scrolling",
            )
            val anchor = current.center()
            scrollSlotsLeft(scene, clock, anchor)
            val first = scene.nodes().firstOrNull {
                it.description() == "60×8: исправить" &&
                    it.boundsInRoot.width > 0f &&
                    kotlin.math.abs(it.boundsInRoot.width - it.size.width) < 1f
            } ?: error("The first set did not become visible after scrolling")
            clickNode(scene, clock, first)
            clock.render(scene)
            assertEquals("set-1", state.log?.correction?.setId)
            clickNode(scene, clock, scene.nodeByText("Не исправлять"))
            clock.render(scene)
            assertNull(state.log?.correction)

            // The button scrolls its slot into view after the row was scrolled away.
            scrollSlotsLeft(scene, clock, anchor)
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            repeat(8) { clock.render(scene) }
            assertEquals("set-6", state.log?.correction?.setId)
            val last = scene.nodes().firstOrNull {
                it.description() == "72,5×8: исправить" &&
                    it.boundsInRoot.width > 0f &&
                    kotlin.math.abs(it.boundsInRoot.width - it.size.width) < 1f
            } ?: error("The corrected slot was not scrolled into view")
            assertTrue(last.boundsInRoot.right <= 374f + 1f)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun loggingInDoneExerciseMakesItNotDone() = withLocale(ru) {
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
            done = true,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(true, workoutActions.workoutFlow.value?.items?.single()?.done)
            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 2 }
            repeat(3) { clock.render(scene) }
            assertEquals(false, workoutActions.workoutFlow.value?.items?.single()?.done)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapLogsOneSetWithLateFlow() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", restSeconds = 90, weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            deferEmits = true
            logGate = CompletableDeferred()
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            val logButton = scene.nodeByText("Записать подход 1")
            clickNode(scene, clock, logButton)
            clickNode(scene, clock, logButton)
            assertEquals(1, workoutActions.logCalls, "Double tap logged more than one set")
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.logGate?.complete(Unit)
            repeat(5) { clock.render(scene) }
            assertEquals(1, workoutActions.logCalls)
            // The flow is still late, but the prepared number is already the next one.
            scene.nodeByText("Записать подход 2")
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.deliver()
            repeat(5) { clock.render(scene) }
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            scene.nodeByText("Записать подход 2")
            assertEquals(1, workoutActions.logCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failedLogAndCorrectionShowMessageAndKeepDraft() = withLocale(ru) {
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
            logError = IllegalStateException("Write failed")
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            val before = state.log
            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.logCalls)
            assertEquals(before, state.log)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Log error message is not shown")

            workoutActions.logError = null
            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            waitUntil(clock, scene) { workoutActions.logCalls == 2 }
            waitUntil(clock, scene) { workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 2 }
            repeat(5) { clock.render(scene) }

            // A failed correction keeps the correction draft open.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertEquals("set-0", state.log?.correction?.setId)
            workoutActions.correctError = IllegalStateException("Correct failed")
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.correctCalls)
            assertEquals("set-0", state.log?.correction?.setId)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(clock.render(scene).hasMessageBar(), "Correction error message is not shown")

            workoutActions.correctError = null
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 2 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateFlowDoesNotJumpAndKeepsTypedValues() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            deferEmits = true
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)
            scene.nodeByText("Записать подход 2")
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            // Type a new weight before the flow delivers the logged set.
            clickNode(scene, clock, scene.nodeByText("60"))
            clock.render(scene)
            assertEquals(LogField.FIRST, state.log?.field)
            clickNode(scene, clock, scene.nodeByText("7"))
            clickNode(scene, clock, scene.nodeByText("0"))
            clock.render(scene)
            assertEquals(70_000, state.log?.values?.weightGrams)
            scene.nodeByText("70")

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            assertEquals(1, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)
            assertEquals(70_000, state.log?.values?.weightGrams)
            assertEquals(LogField.FIRST, state.log?.field)
            assertNotNull(state.log?.input)
            scene.nodeByText("70")
            scene.nodeByText("Записать подход 2")
            assertEquals(
                1,
                scene.nodes().count { node ->
                    node.text() == "60×8" && node.boundsInRoot.width > 0f
                },
                "The delivered set is shown twice",
            )

            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            waitUntil(clock, scene) { workoutActions.logCalls == 2 }
            workoutActions.deliver()
            repeat(5) { clock.render(scene) }
            val sets = workoutActions.workoutFlow.value?.items?.single()?.sets.orEmpty()
            assertEquals(2, sets.size)
            assertEquals(
                listOf(
                    SetValues(weightGrams = 60_000, reps = 8),
                    SetValues(weightGrams = 70_000, reps = 8),
                ),
                sets.map { it.values },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun keypadAndSystemBackOrderOnLog() = withLocale(ru) {
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("60"))
            clock.render(scene)
            assertEquals(LogField.FIRST, state.log?.field)

            // System back closes the keypad first.
            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertNull(state.log?.field)
            assertNull(state.log?.input)

            // Then back cancels the correction.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertNotNull(state.log?.correction)
            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)

            // And only then leaves the screen.
            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertNull(state.log)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun statusBarIconsFollowTheColoredTop() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", "p1", "Ноги", listOf(item)).copy(color = ProgramColor(0xFFC61A))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertTrue(state.darkStatusBarIcons(darkTheme = true, locked = false), "Yellow top in the dark theme")
            assertFalse(state.darkStatusBarIcons(darkTheme = true, locked = true), "The lock hides the yellow top")

            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(state.darkStatusBarIcons(darkTheme = false, locked = false), "Blue top in the light theme")

            state.back()
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(state.darkStatusBarIcons(darkTheme = false, locked = false), "No top in the light theme")
            assertFalse(state.darkStatusBarIcons(darkTheme = true, locked = false), "No top in the dark theme")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun draftSurvivesCardFromLog() = withLocale(ru) {
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", "p1", "Ноги", listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            val draft = state.log!!.copy(
                values = SetValues(weightGrams = 62_500, reps = 8),
                warmUp = true,
            )
            state.log = draft
            clock.render(scene)

            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("row", state.card.id)
            assertTrue(state.card.fromSheet)
            assertEquals(draft, state.log)
            assertTrue(
                scene.nodes().none { it.text() == "Добавить в программу" },
                "The card opened from the log must not offer Add",
            )
            assertTrue(
                scene.nodes().any { it.text() == "Тяга штанги в наклоне" },
                "The card back title must name the exercise",
            )
            assertTrue(scene.nodes().none { it.text() == "Упражнения" })

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertNull(state.card.id)
            assertFalse(state.card.fromSheet)
            assertEquals(draft, state.log)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restBarFollowsWorkoutAndSurvivesLeavingAndRestart() = withLocale(ru) {
        var currentTime = Instant.parse("2026-12-24T18:24:00Z")
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            restSeconds = 90,
            weightStepGrams = 2500,
        )
        val workoutFlow = MutableStateFlow<Workout?>(
            fakeWorkout("w1", items = listOf(item)),
        )
        val workoutActions = FakeWorkoutActions(workoutFlow).apply { now = currentTime }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(5) { clock.render(scene) }
            scene.nodeByDescription("Отдых 1:30, прибавить 10 секунд")

            // Leaving the log screen and coming back keeps the rest.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(
                scene.nodes().none { it.description().startsWith("Отдых ") },
                "Workout has a rest bar",
            )
            clickNode(scene, clock, scene.nodeContaining("Тяга штанги в наклоне"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            repeat(5) { clock.render(scene) }
            scene.nodeByDescription("Отдых 1:30, прибавить 10 секунд")
        } finally {
            scene.closeFrames()
        }

        // A fresh AppState and scene see the same rest from the workout flow.
        val restarted = AppState().apply { openWorkout("w1") }
        val (secondScene, secondClock) = openLogScene(restarted, workoutActions, now = { currentTime })
        try {
            repeat(5) { secondClock.render(secondScene) }
            clickNode(secondScene, secondClock, secondScene.nodeContaining("Тяга штанги в наклоне"))
            waitUntil(secondClock, secondScene) { restarted.screen == AppScreen.Log }
            secondClock.settle(secondScene)
            secondScene.nodeByDescription("Отдых 1:30, прибавить 10 секунд")

            // The clock ticks with a changing now.
            currentTime = Instant.parse("2026-12-24T18:24:30Z")
            workoutActions.now = currentTime
            repeat(5) { secondClock.render(secondScene) }
            secondScene.nodeByDescription("Отдых 1:00, прибавить 10 секунд")

            clickNode(
                secondScene,
                secondClock,
                secondScene.nodeByDescription("Отдых 1:00, прибавить 10 секунд"),
            )
            waitUntil(secondClock, secondScene) { workoutActions.extendCalls == 1 }
            repeat(5) { secondClock.render(secondScene) }
            assertEquals(
                RestTimer(Instant.parse("2026-12-24T18:25:40Z")),
                workoutActions.workoutFlow.value?.rest,
            )
            secondScene.nodeByDescription("Отдых 1:10, прибавить 10 секунд")

            clickNode(secondScene, secondClock, secondScene.nodeByText("Продолжить"))
            waitUntil(secondClock, secondScene) { workoutActions.skipCalls == 1 }
            repeat(5) { secondClock.render(secondScene) }
            assertTrue(secondScene.nodes().none { it.description().startsWith("Отдых ") })
            assertTrue(secondScene.nodes().any { it.text() == "Закончить упражнение" })
        } finally {
            secondScene.closeFrames()
        }
    }

    @Test
    fun loggingASetWithRestZeroStartsNoRestBar() = withLocale(ru) {
        var currentTime = Instant.parse("2026-12-24T18:24:00Z")
        val item = fakeWorkoutItem(
            "i-row",
            "row",
            restSeconds = 0,
            weightStepGrams = 2500,
        )
        val workoutFlow = MutableStateFlow<Workout?>(
            fakeWorkout("w1", items = listOf(item)),
        )
        val workoutActions = FakeWorkoutActions(workoutFlow).apply { now = currentTime }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions, now = { currentTime })
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(workoutActions.workoutFlow.value?.rest?.endsAt)
            assertTrue(
                scene.nodes().none { it.description().startsWith("Отдых ") } &&
                    scene.nodes().none { "+10" in it.text() },
                "Rest bar appeared for an exercise without a rest timer",
            )
            assertTrue(scene.nodes().any { it.text() == "Закончить упражнение" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restBarInBybbAppUsesSettingsExtendSeconds(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(AppSettings(extendSeconds = 15))
        val item = fakeWorkoutItem("i-row", "row", restSeconds = 60, weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item)).let { workout ->
                workout.copy(rest = RestTimer(workoutNow + 72.seconds))
            }
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(
            state,
            workoutActions,
            now = { workoutNow },
            settings = settingsFlow,
        )
        try {
            repeat(5) { clock.render(scene) }
            val button = scene.nodeByDescription("Отдых 1:12, прибавить 15 секунд")
            assertTrue("+15" in button.text())
            assertTrue(scene.nodes().none { "+10" in it.text() })
            clickNode(scene, clock, button)
            waitUntil(clock, scene) { workoutActions.extendCalls == 1 }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noteIsTypedDelayedSavedOnLeavingAndIgnoresLateFlow() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            assertEquals("", scene.noteFieldText())

            // A late note from the flow fills the empty field.
            workoutActions.notesFlow.value = mapOf("row" to "Из базы")
            repeat(3) { clock.render(scene) }
            assertEquals("Из базы", scene.noteFieldText())

            // Typing is kept when the flow arrives late again.
            scene.setNoteText("Локти")
            clock.render(scene)
            workoutActions.notesFlow.value = mapOf("row" to "Другое")
            repeat(3) { clock.render(scene) }
            assertEquals("Локти", scene.noteFieldText())
            assertEquals(0, workoutActions.noteCalls)

            // It is saved about 500 ms after the last change.
            repeat(10) { clock.render(scene) }
            assertEquals(0, workoutActions.noteCalls, "Note was saved too early")
            repeat(40) { clock.render(scene) }
            assertEquals(1, workoutActions.noteCalls)
            assertEquals("row" to "Локти", workoutActions.savedNotes.last())

            // Leaving the screen saves at once without waiting for the delay.
            scene.setNoteText("Спина")
            clock.render(scene)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals(2, workoutActions.noteCalls)
            assertEquals("row" to "Спина", workoutActions.savedNotes.last())

            // Opening the card from the log also saves the typed note and keeps it.
            clickNode(scene, clock, scene.nodeContaining("Тяга штанги в наклоне"))
            waitUntil(clock, scene) { state.screen == AppScreen.Log }
            clock.settle(scene)
            assertEquals("Спина", scene.noteFieldText())
            scene.setNoteText("Ноги")
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals(3, workoutActions.noteCalls)
            assertEquals("row" to "Ноги", workoutActions.savedNotes.last())

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertEquals("Ноги", scene.noteFieldText())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateCorrectionShowsCorrectedSlotAndPreparesFromCorrectedSet() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            deferEmits = true
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            state.log = state.log!!.copy(values = SetValues(weightGrams = 600_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(5) { clock.render(scene) }
            scene.nodeByText("600×8")

            // Correct 600 kg into 60 kg while the workout flow is still late.
            clickNode(scene, clock, scene.nodeByText("Исправить прошлый"))
            clock.render(scene)
            assertEquals("set-0", state.log?.correction?.setId)
            state.log = state.log!!.copy(values = SetValues(weightGrams = 60_000, reps = 8))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Сохранить исправление"))
            waitUntil(clock, scene) { workoutActions.correctCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)
            scene.nodeByText("60×8")
            assertTrue(scene.nodes().none { it.text() == "600×8" })
            assertEquals(0, workoutActions.workoutFlow.value?.items?.single()?.sets?.size)

            workoutActions.deliver()
            repeat(8) { clock.render(scene) }
            val sets = workoutActions.workoutFlow.value?.items?.single()?.sets.orEmpty()
            assertEquals(1, sets.size)
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), sets.single().values)
            assertEquals(
                1,
                scene.nodes().count { node -> node.text() == "60×8" && node.boundsInRoot.width > 0f },
                "The corrected set is shown twice",
            )
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), state.log?.values)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noteTypedAndSceneClosedBeforeDelayIsSavedOnce() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        var closed = false
        try {
            repeat(5) { clock.render(scene) }
            scene.setNoteText("Локти")
            clock.render(scene)
            assertEquals(0, workoutActions.noteCalls)
            scene.closeFrames()
            closed = true
            assertEquals(1, workoutActions.noteCalls, "The note was not saved on dispose")
            assertEquals("row" to "Локти", workoutActions.savedNotes.last())
        } finally {
            if (!closed) scene.closeFrames()
        }
    }

    @Test
    fun suspendedLogSetCompletesAfterSceneIsClosed() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val gate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
            logGate = gate
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        var closed = false
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            assertEquals(1, workoutActions.logCalls)
            scene.closeFrames()
            closed = true
            gate.complete(Unit)

            var completed = false
            repeat(100) {
                if (workoutActions.workoutFlow.value?.items?.single()?.sets?.size == 1) {
                    completed = true
                    return@repeat
                }
                Thread.sleep(5)
            }
            assertTrue(completed, "logSet did not complete after the scene was closed")
            assertEquals(1, workoutActions.logCalls)
        } finally {
            if (!closed) scene.closeFrames()
        }
    }

    @Test
    fun removedItemReturnsFromLogToWorkout() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Log, state.screen)
            workoutActions.workoutFlow.value = fakeWorkout("w1", items = emptyList())
            repeat(8) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertNull(state.log)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun changedCorrectionIsSavedWithFinish(): Unit = withLocale(ru) {
        val sets = listOf(
            fakeWeightSet("set-1", 50_000, 8),
            fakeWeightSet("set-2", 60_000, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("50×8: исправить"))
            clock.render(scene)
            assertEquals("set-1", state.log?.correction?.setId)
            clickNode(scene, clock, scene.nodeByDescription("Повторы: Больше"))
            clock.render(scene)
            assertTrue(state.log?.changed == true)

            clickNode(scene, clock, scene.nodeByText("Закончить упражнение"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            repeat(3) { clock.render(scene) }

            assertEquals(1, workoutActions.correctCalls)
            assertEquals(1, workoutActions.doneCalls)
            val order = workoutActions.callOrder
            assertTrue(
                order.indexOf("correct") in 0 until order.indexOf("done"),
                "Correction was not saved before setDone: $order",
            )
            val corrected = workoutActions.workoutFlow.value!!.items.single()
            assertEquals(
                SetValues(weightGrams = 50_000, reps = 9),
                corrected.sets.first().values,
            )
            assertTrue(corrected.done)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun setBeingWrittenIsStoredBeforeFinish(): Unit = withLocale(ru) {
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            logGate = CompletableDeferred()
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Записать подход 2"))
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.logCalls)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))
            repeat(5) { clock.render(scene) }
            assertEquals(0, workoutActions.finishCalls, "Finish ran before the set write")

            workoutActions.logGate?.complete(Unit)
            waitUntil(clock, scene) { workoutActions.finishCalls == 1 }
            val order = workoutActions.callOrder
            assertTrue(
                order.indexOf("logSet") in 0 until order.indexOf("finish"),
                "The set was not stored before the workout finished: $order",
            )
            assertEquals(
                2,
                workoutActions.finishedWorkout?.items?.single()?.sets?.size,
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ordinaryCorrectionDeleteRemovesSetAndRestoresDraft(): Unit = withLocale(ru) {
        val sets = listOf(
            fakeWeightSet("set-1", 60_000, 8),
            fakeWeightSet("set-2", 62_500, 8),
        )
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
            restSeconds = 60,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
            log = log!!.copy(values = SetValues(weightGrams = 70_000, reps = 6))
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("62,5×8: исправить"))
            clock.render(scene)
            assertEquals("set-2", state.log?.correction?.setId)
            assertTrue(scene.nodes().any { it.text() == "Удалить подход" })

            clickNode(scene, clock, scene.nodeByText("Удалить подход"))
            waitUntil(clock, scene) { workoutActions.deleteCalls == 1 }
            repeat(5) { clock.render(scene) }

            assertEquals(0, workoutActions.skipCalls)
            assertNull(state.log?.correction)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)
            assertFalse(scene.nodes().any { it.description() == "62,5×8: исправить" })
            assertTrue(scene.nodes().any { it.text() == "Записать подход 2" })
            assertNull(workoutActions.workoutFlow.value?.rest?.endsAt)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun deletingCorrectionWithInvalidValueRestoresDraft(): Unit = withLocale(ru) {
        val sets = listOf(fakeWeightSet("set-1", 60_000, 8))
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
            log = log!!.copy(values = SetValues(weightGrams = 70_000, reps = 6))
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("60×8: исправить"))
            clock.render(scene)
            state.log = state.log!!.copy(
                values = SetValues(weightGrams = 60_000, reps = 0),
                field = LogField.SECOND,
            )
            clock.render(scene)
            state.log = state.log!!.copy(field = null)
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Удалить подход"))
            waitUntil(clock, scene) { workoutActions.deleteCalls == 1 }
            repeat(5) { clock.render(scene) }

            assertEquals(0, workoutActions.skipCalls)
            assertNull(state.log?.correction)
            assertNull(state.log?.field)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapDeleteDeletesOneSet(): Unit = withLocale(ru) {
        val sets = listOf(fakeWeightSet("set-1", 60_000, 8))
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
            deleteGate = CompletableDeferred()
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("60×8: исправить"))
            clock.render(scene)
            val delete = scene.nodeByText("Удалить подход")
            clickNode(scene, clock, delete)
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Удалить подход"))
            clock.render(scene)
            workoutActions.deleteGate?.complete(Unit)
            waitUntil(clock, scene) { workoutActions.deleteCalls == 1 }
            repeat(5) { clock.render(scene) }
            assertEquals(1, workoutActions.deleteCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun deletingFirstAndOnlySetKeepsUserChangedValues(): Unit = withLocale(ru) {
        val sets = listOf(fakeWeightSet("set-1", 60_000, 8))
        val item = fakeWorkoutItem(
            id = "i-row",
            exerciseId = "row",
            sets = sets,
            weightStepGrams = 2500,
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
            log = log!!.copy(values = SetValues(weightGrams = 70_000, reps = 6))
        }
        val base = state.log!!
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByDescription("60×8: исправить"))
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Удалить подход"))
            waitUntil(clock, scene) { workoutActions.deleteCalls == 1 }
            repeat(5) { clock.render(scene) }

            assertEquals(0, workoutActions.skipCalls)
            assertEquals(base, state.log)
            assertEquals(SetValues(weightGrams = 70_000, reps = 6), state.log?.values)
            assertTrue(scene.nodes().any { it.text() == "Записать подход 1" })
            assertFalse(scene.nodes().any { it.description() == "60×8: исправить" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun appLogRu() = screenshots("app-log-ru", screens = listOf(TestScreen.NORMAL)) {
        val dark = BybbTheme.colors == DarkBybbColors
        val item = WorkoutItem(
            id = "i-row",
            exerciseId = "row",
            restSeconds = 90,
            weightStepGrams = 2500,
            prepSeconds = null,
            plannedMinutes = null,
            done = false,
            sets = listOf(
                WorkoutSet("s1", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
                WorkoutSet("s2", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
            ),
            last = LastResult(
                date = LocalDate(2026, 12, 21),
                sets = listOf(
                    WorkoutSet("l1", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
                ),
            ),
        )
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
        val workoutActions = remember {
            FakeWorkoutActions().apply {
                now = Instant.parse("2026-12-24T18:34:00Z")
                workoutFlow.value = fakeWorkout("w1", name = "Спина и ноги", items = listOf(item))
            }
        }
        val state = remember {
            AppState().apply {
                openWorkout("w1")
                openLog(item, SetKind.WEIGHT_REPS)
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            exerciseNotes = workoutActions.notesFlow,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = workoutActions.workoutFlow,
            workoutActions = workoutActions,
            now = { Instant.parse("2026-12-24T18:34:00Z") },
        )
    }
}
