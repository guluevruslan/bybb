package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.fakeWeightSet
import io.github.guluevruslan.bybb.ui.testing.fakeWorkout
import io.github.guluevruslan.bybb.ui.testing.fakeWorkoutItem
import io.github.guluevruslan.bybb.ui.testing.hasMessageBar
import io.github.guluevruslan.bybb.ui.testing.isBackgroundOnly
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.openLogScene
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.waitUntil
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.testing.workoutNow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun startFromProgramOpensWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }

            assertEquals(1, workoutActions.startCalls)
            assertEquals(flow.value.single().id, workoutActions.startedProgram)
            assertEquals("w1", state.workoutId)
            assertEquals(listOf("Home", "Home/Workout:w1"), state.screenPaths)
            assertTrue(scene.nodes().any { it.text() == "Отменить тренировку" })
            assertFalse(scene.nodes().any { it.text() == "Завершить тренировку" })
            assertTrue(scene.nodes().any { it.text() == "Ноги" })
            assertTrue(
                scene.nodes().any { it.text() == "Тренировки" },
                "Workout header must name the screen that back opens",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnStartStartsOneWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val startNode = scene.nodeByText("Начать тренировку")

            clickNode(scene, clock, startNode)
            clickNode(scene, clock, startNode)
            assertEquals(1, workoutActions.startCalls, "Double tap started more than one workout")
            assertEquals(AppScreen.Program, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertEquals("w1", state.workoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun startErrorShowsMessageAndStaysOnProgram() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startError = IllegalStateException("Start failed") }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            repeat(5) { clock.render(scene) }

            assertEquals(1, workoutActions.startCalls)
            assertEquals(AppScreen.Program, state.screen)
            assertNull(state.workoutId)
            assertTrue(clock.render(scene).hasMessageBar(), "Start error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun homePlayButtonStartsWorkoutWithoutOpeningProgram() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }

            assertEquals(1, workoutActions.startCalls)
            assertEquals(flow.value.single().id, workoutActions.startedProgram)
            assertEquals("w1", state.workoutId)
            assertNull(state.programId)
            assertEquals(listOf("Home", "Home/Workout:w1"), state.screenPaths)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.workoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnHomePlayStartsOneWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            val play = scene.nodeByDescription("Ноги: начать тренировку")
            clickNode(scene, clock, play)
            clickNode(scene, clock, play)
            assertEquals(1, workoutActions.startCalls, "Double tap started more than one workout")
            assertEquals(AppScreen.Home, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertEquals("w1", state.workoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tapsOnTwoHomeCardsStartOneWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(
                program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null))),
                program("Спина", items = listOf(ProgramItem("i-squat", "squat", null, null, null, null))),
            ),
        )
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            assertEquals(1, workoutActions.startCalls, "Two cards started more than one workout")
            assertEquals(AppScreen.Home, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertEquals(flow.value[0].id, workoutActions.startedProgram)
            assertEquals("w1", state.workoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingHomeStartShowsMessageAndStaysOnHome() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { startError = IllegalStateException("Start failed") }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
            repeat(5) { clock.render(scene) }

            assertEquals(1, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.workoutId)
            assertTrue(clock.render(scene).hasMessageBar(), "Start error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun tapOnHomeCardStillOpensProgram() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)

            assertEquals(AppScreen.Program, state.screen)
            assertEquals(flow.value.single().id, state.programId)
            assertEquals(0, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noPlayButtonWhileWorkoutRuns() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)

            assertTrue(
                scene.nodes().any {
                    it.description() == "Ноги: начать тренировку"
                }.not(),
                "Play button shown while a workout runs",
            )
            assertTrue(scene.nodes().any { it.text() == "Сейчас идёт" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateWorkoutFlowShowsNothingUntilItArrives() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply { deferStartEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            repeat(5) { clock.render(scene) }

            assertEquals("w1", state.workoutId)
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(
                isBackgroundOnly(clock.render(scene)),
                "Workout screen must show nothing while the workout flow is late",
            )

            val programId = flow.value.single().id
            workoutActions.workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = programId,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.Workout, state.screen)
            assertFalse(isBackgroundOnly(clock.render(scene)))
            assertTrue(scene.nodes().any { it.text() == "Отменить тренировку" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun backToHomeAndResumeWorkout() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(
                program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null))),
                program("Спина"),
            ),
        )
        val actions = FakeActions(flow)
        val legsId = flow.value[0].id
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(
                        fakeWorkoutItem(
                            "i-row",
                            "row",
                            sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                            done = true,
                        ),
                    ),
                )
            }
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            repeat(5) { clock.render(scene) }

            state.back()
            clock.settle(scene)

            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.workoutId)
            assertFalse(state.canGoBack)
            val homeTexts = scene.nodes().map { it.text() }.filter { it.isNotEmpty() }
            assertTrue(
                homeTexts.any { it.startsWith("Идёт") },
                "Running minutes are missing: $homeTexts",
            )
            assertTrue(scene.nodes().any { it.text() == "Сейчас идёт" }, "Running program card status is missing")
            assertNotNull(flow.value.firstOrNull { it.id == legsId })

            clickNode(scene, clock, scene.nodeContaining("Продолжить тренировку"))
            clock.settle(scene)

            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishOnceLeadsToSummaryAndDoneGoesHome() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val gate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            finishGate = gate
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
                finishedWorkout = workoutActions::finishedWorkout,
                bestBefore = workoutActions::bestBefore,
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            val finishNode = scene.nodeByText("Завершить тренировку")

            clickNode(scene, clock, finishNode)
            clickNode(scene, clock, finishNode)
            assertEquals(1, workoutActions.finishCalls, "Double tap finished more than once")
            assertEquals(AppScreen.Workout, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Summary }
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "Что сделано" } &&
                    scene.nodes().any { it.text() == "Готово" }
            }
            repeat(3) { clock.render(scene) }

            assertEquals(1, workoutActions.finishCalls)
            assertNull(state.workoutId)
            assertEquals("w1", state.summaryWorkoutId)
            val texts = scene.nodes().map { it.text() }
            assertTrue("24 декабря, тренировка завершена" in texts)
            assertTrue("Ноги" in texts)
            assertTrue("1" in texts)
            assertTrue("подход" in texts)
            assertTrue("480" in texts)
            assertTrue("кг поднято" in texts)
            assertTrue("24" in texts)
            assertTrue("минуты" in texts)
            assertTrue("Тяга штанги в наклоне" in texts)
            assertTrue("60×8" in texts)
            assertTrue("Тренировка сохранена" !in texts, "Saved message is no longer shown")

            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            assertNull(state.summaryWorkoutId)
            assertFalse(scene.nodes().any { it.text() == "Завершить тренировку" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun workoutGoneDuringFinishKeepsScreenUntilSummary() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val gate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            finishGate = gate
            clearBeforeFinishGate = true
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
                finishedWorkout = workoutActions::finishedWorkout,
                bestBefore = workoutActions::bestBefore,
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            assertTrue(
                scene.nodes().any { it.text().contains("Тяга штанги в наклоне") },
                "The workout content is missing before finishing",
            )
            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))

            // The workout flow delivers null while finish() is still suspended.
            assertNull(workoutActions.workoutFlow.value)
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(
                scene.nodes().any { it.text().contains("Тяга штанги в наклоне") },
                "The workout content disappeared while finishing",
            )
            assertNull(state.summaryWorkoutId)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Summary }
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
            assertEquals(AppScreen.Summary, state.screen)
            assertEquals("w1", state.summaryWorkoutId)

            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Готово"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishErrorShowsMessageAndStays() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            finishError = IllegalStateException("Finish failed")
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Завершить тренировку"))
            repeat(5) { clock.render(scene) }

            assertEquals(1, workoutActions.finishCalls)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertTrue(clock.render(scene).hasMessageBar(), "Save changes error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cancelWorkoutThroughMenu() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }

            clickNode(scene, clock, scene.nodeByDescription("Меню"))
            clock.settle(scene)
            assertEquals(ProgramMenu.MAIN, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Тренировка «Ноги»" })
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            clock.settle(scene)
            assertEquals(ProgramMenu.ASK_DELETE, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Отменить тренировку?" })
            assertTrue(scene.nodes().any { it.text() == "Удалить подходы и выйти" })

            clickNode(scene, clock, scene.nodeByText("Удалить подходы и выйти"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            repeat(3) { clock.render(scene) }

            assertEquals(1, workoutActions.cancelCalls)
            assertNull(state.workoutId)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Тренировка отменена" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cancelWorkoutWithoutSetsCancelsAtOnce() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            repeat(3) { clock.render(scene) }

            assertEquals(1, workoutActions.cancelCalls)
            assertNull(state.workoutId)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Тренировка отменена" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapCancelWorkoutWithoutSetsCancelsOnce() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val gate = CompletableDeferred<Unit>()
        val workoutActions = FakeWorkoutActions().apply {
            cancelGate = gate
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            val cancel = scene.nodeByText("Отменить тренировку")
            clickNode(scene, clock, cancel)
            clickNode(scene, clock, cancel)
            assertEquals(1, workoutActions.cancelCalls, "Double tap cancelled more than once")
            assertEquals(AppScreen.Workout, state.screen)

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            repeat(3) { clock.render(scene) }
            assertEquals(1, workoutActions.cancelCalls)
            assertNull(state.workoutId)
            assertTrue(scene.nodes().any { it.text() == "Тренировка отменена" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cancelWorkoutErrorKeepsWorkoutAndShowsMessage() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            cancelError = IllegalStateException("Cancel failed")
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            repeat(5) { clock.render(scene) }

            assertEquals(1, workoutActions.cancelCalls)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertTrue(clock.render(scene).hasMessageBar(), "Cancel error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun pendingSetLateDeliveryShowsFinishAndMenuAsks() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, 2500, null, null)))),
        )
        val actions = FakeActions(flow)
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            deferEmits = true
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(item),
            )
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions, actions)
        try {
            repeat(5) { clock.render(scene) }
            clickNode(scene, clock, scene.nodeByText("Записать подход 1"))
            waitUntil(clock, scene) { workoutActions.logCalls == 1 }
            repeat(3) { clock.render(scene) }
            assertEquals(emptyList(), workoutActions.workoutFlow.value?.items?.single()?.sets)

            // Back to the workout: the pending set shows as a set, not as an empty workout.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Завершить тренировку" })
            assertFalse(scene.nodes().any { it.text() == "Отменить тренировку" })

            // Cancelling through the menu asks instead of cancelling at once.
            clickNode(scene, clock, scene.nodeByDescription("Меню"))
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Отменить тренировку"))
            clock.settle(scene)
            assertEquals(ProgramMenu.ASK_DELETE, state.menu)
            assertTrue(scene.nodes().any { it.text() == "Отменить тренировку?" })
            assertEquals(0, workoutActions.cancelCalls)

            // Even if it is confirmed, nothing is lost while the set is pending.
            workoutActions.deferEmits = false
            workoutActions.deliver()
            repeat(5) { clock.render(scene) }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun workoutDisappearingReturnsHome() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = flow.value.single().id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply { openWorkout("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Workout, state.screen)

            workoutActions.workoutFlow.value = null
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            repeat(3) { clock.render(scene) }

            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.workoutId)
            assertFalse(state.canGoBack)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun runningOtherProgramShowsHintAndContinuesItsWorkout() = withLocale(ru) {
        val legs = program("Ноги", items = listOf(ProgramItem("i1", "row", null, null, null, null)))
        val back = program("Спина", items = listOf(ProgramItem("i2", "row", null, null, null, null)))
        val flow = MutableStateFlow(listOf(legs, back))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = back.id,
                name = "Спина",
                items = listOf(fakeWorkoutItem("i2", "row")),
            )
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            state.openProgram(legs.id)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            assertTrue(scene.nodes().any { it.text() == "Продолжить тренировку" })
            assertTrue(
                scene.nodes().any { it.text() == "Сейчас идёт «Спина», сначала завершите её" },
                "Running other hint is missing",
            )
            clickNode(scene, clock, scene.nodeByText("Продолжить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }

            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertEquals(listOf("Home", "Home/Workout:w1"), state.screenPaths)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun emptyProgramStillContinuesRunningWorkout() = withLocale(ru) {
        val legs = program("Ноги", items = listOf(ProgramItem("i1", "row", null, null, null, null)))
        val empty = program("Спина")
        val flow = MutableStateFlow(listOf(legs, empty))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w1",
                programId = legs.id,
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i1", "row")),
            )
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
            )
        }
        try {
            waitForContent(scene, clock)
            state.openProgram(legs.id)
            clock.settle(scene)

            actions.replaceStored(listOf(legs.copy(items = emptyList()), empty))
            repeat(5) { clock.render(scene) }

            assertTrue(scene.nodes().any { it.text() == "Продолжить тренировку" })
            assertTrue(scene.nodes().any { it.text() == "Тренировка по этой программе уже идёт" })
            clickNode(scene, clock, scene.nodeByText("Продолжить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals("w1", state.workoutId)

            state.back()
            clock.settle(scene)
            state.openProgram(empty.id)
            clock.settle(scene)

            assertTrue(scene.nodes().any { it.text() == "Продолжить тренировку" })
            assertTrue(scene.nodes().any { it.text() == "Сейчас идёт «Ноги», сначала завершите её" })
            clickNode(scene, clock, scene.nodeByText("Продолжить тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals("w1", state.workoutId)
            assertEquals(0, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failedHistoryShowsStartErrorAndFreesStart(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = flow<List<io.github.guluevruslan.bybb.data.HistoryWorkout>> {
            throw IllegalStateException("history failed")
        }
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
                history = history,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { clock.render(scene).hasMessageBar() }
            repeat(3) { clock.render(scene) }
            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Program, state.screen)

            // The button works again after the failure.
            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { clock.render(scene).hasMessageBar() }
            repeat(3) { clock.render(scene) }
            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Program, state.screen)
        } finally {
            scene.closeFrames()
        }
    }
}
