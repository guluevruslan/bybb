package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.own.OwnDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleMode
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.fakeFinished
import io.github.guluevruslan.bybb.ui.testing.fakeWeightSet
import io.github.guluevruslan.bybb.ui.testing.fakeWorkout
import io.github.guluevruslan.bybb.ui.testing.fakeWorkoutItem
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.openAskScene
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.waitUntil
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.testing.workoutNow
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class StartWorkoutAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun startRequestStartsAWorkoutOnceAndRepeatsAfterNull() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
        }
        val state = AppState()
        val request = mutableStateOf<String?>("id-Ноги")
        val handled = mutableListOf<String>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { request.value?.let { handled += it } },
        )
        try {
            waitUntil(clock, scene) {
                state.screen == AppScreen.Workout && handled.size == 1
            }
            clock.settle(scene)
            assertEquals("w1", state.workoutId)
            assertEquals(1, workoutActions.startCalls)
            assertEquals("id-Ноги", workoutActions.startedProgram)
            assertEquals(listOf("id-Ноги"), handled)

            // Back from the workout leads to Home.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(1, handled.size)

            // The same id comes again after null: it is a new request.
            request.value = null
            repeat(5) { clock.render(scene) }
            assertEquals(1, handled.size)
            request.value = "id-Ноги"
            waitUntil(clock, scene) { handled.size == 2 }
            clock.settle(scene)
            // A workout is running, so its screen is opened and no second one starts.
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun startRequestOverAMenuClosesIt() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
        }
        val state = AppState()
        val request = mutableStateOf<String?>(null)
        val handled = mutableListOf<String?>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += request.value },
        )
        try {
            waitForContent(scene, clock)
            state.openProgram("id-Ноги")
            clock.settle(scene)
            state.openProgramMenu()
            clock.settle(scene)
            assertEquals(ProgramMenu.MAIN, state.menu)

            request.value = "id-Ноги"
            waitUntil(clock, scene) { state.screen == AppScreen.Workout && handled.size == 1 }
            clock.settle(scene)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertEquals(1, workoutActions.startCalls)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun startRequestInAnyFormLeavesItLikeHome() = withLocale(ru) {
        fun case(open: (AppState) -> Unit) {
            val flow = MutableStateFlow(
                listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
            )
            val actions = FakeActions(flow)
            val workoutActions = FakeWorkoutActions().apply {
                newWorkout = { id, programId ->
                    fakeWorkout(
                        id = id,
                        programId = programId,
                        name = "Ноги",
                        items = listOf(fakeWorkoutItem("i-row", "row")),
                    )
                }
            }
            val state = AppState()
            val request = mutableStateOf<String?>(null)
            val (scene, clock) = openAskScene(
                state = state,
                workoutActions = workoutActions,
                actions = actions,
                startProgramId = { request.value },
            )
            try {
                waitForContent(scene, clock)
                open(state)
                repeat(5) { clock.render(scene) }
                request.value = "id-Ноги"
                waitUntil(clock, scene) {
                    state.screen == AppScreen.Workout && workoutActions.startCalls == 1
                }
                clock.settle(scene)
                assertEquals("", state.program.name)
                assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
                assertEquals(OwnDraft(), state.own)
                state.back()
                clock.settle(scene)
                assertEquals(AppScreen.Home, state.screen)
                assertFalse(state.canGoBack)
            } finally {
                scene.closeFrames()
            }
        }

        case { it.openNewProgram(); it.program.name = "Черновик" }
        case {
            it.openNewProgram()
            it.program.name = "Черновик"
            it.openSchedule(it.program.schedule)
            it.scheduleEdit.draft = ScheduleDraft(mode = ScheduleMode.EVERY)
        }
        case {
            it.openProgram("id-Ноги")
            it.openEditProgram("Ноги", ProgramColor.MAIN.first(), emptyList())
            it.program.name = "Другое"
        }
        case {
            it.openNewProgram()
            it.openPicker()
            it.openOwn()
            it.own = it.own.copy(name = "Моё")
        }
    }

    @Test
    fun startRequestWithRunningWorkoutOpensIt() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                "w1",
                programId = "id-Ноги",
                name = "Ноги",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState()
        val request = mutableStateOf<String?>(null)
        val handled = mutableListOf<String?>()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += request.value },
        )
        try {
            waitForContent(scene, clock)
            state.openProgram("id-Ноги")
            clock.settle(scene)
            state.openProgramMenu()
            clock.settle(scene)

            request.value = "id-Ноги"
            waitUntil(clock, scene) { state.screen == AppScreen.Workout && handled.size == 1 }
            clock.settle(scene)
            assertEquals("w1", state.workoutId)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertEquals(0, workoutActions.startCalls)

            // Over the workout menu of the same workout the menu is closed too.
            request.value = null
            repeat(5) { clock.render(scene) }
            state.openProgramMenu()
            clock.settle(scene)
            assertEquals(ProgramMenu.MAIN, state.menu)
            request.value = "id-Ноги"
            waitUntil(clock, scene) { handled.size == 2 }
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)
            assertEquals("w1", state.workoutId)
            assertEquals(ProgramMenu.NONE, state.menu)
            assertEquals(0, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun startRequestOverRotationIsHandledOnce() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            newWorkout = { id, programId ->
                fakeWorkout(
                    id = id,
                    programId = programId,
                    name = "Ноги",
                    items = listOf(fakeWorkoutItem("i-row", "row")),
                )
            }
        }
        val state = AppState()
        val request = mutableStateOf<String?>("id-Ноги")
        var handled = 0
        val (firstScene, firstClock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += 1 },
        )
        var saved: Any? = null
        try {
            waitUntil(firstClock, firstScene) {
                state.screen == AppScreen.Workout && handled == 1
            }
            firstClock.settle(firstScene)
            saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
        } finally {
            firstScene.closeFrames()
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals("id-Ноги", restored.handledStartId)
        assertEquals("w1", restored.workoutId)
        var restoredHandled = 0
        val (secondScene, secondClock) = openAskScene(
            state = restored,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { "id-Ноги" },
            onStartProgramHandled = { restoredHandled += 1 },
        )
        try {
            repeat(20) { secondClock.render(secondScene) }
            assertEquals(0, restoredHandled)
            assertEquals(1, handled)
            assertEquals(1, workoutActions.startCalls)
            assertEquals(AppScreen.Workout, restored.screen)
            assertEquals("w1", restored.workoutId)
        } finally {
            secondScene.closeFrames()
        }
    }

    @Test
    fun startRequestForDeletedProgramShowsFailure() = withLocale(ru) {
        val flow = MutableStateFlow(
            listOf(program("Ноги", items = listOf(ProgramItem("i-row", "row", null, null, null, null)))),
        )
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            startError = IllegalArgumentException("Program id-deleted does not exist")
        }
        val state = AppState()
        val request = mutableStateOf<String?>("id-deleted")
        var handled = 0
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += 1 },
        )
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) {
                handled == 1 && scene.nodes().any { it.text() == "Не удалось начать тренировку" }
            }
            assertEquals(1, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
            assertFalse(state.canGoBack)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failedHistoryShowsStartMessageAndNextTapStarts(): Unit = withLocale(ru) {
        val programs = MutableStateFlow(listOf(repeatProgram("Ноги")))
        val actions = FakeActions(programs)
        val workoutActions = FakeWorkoutActions()
        var historyOk = false
        val history = flow<List<HistoryWorkout>> {
            if (!historyOk) error("history failed")
            emit(emptyList())
        }
        val state = AppState()
        val (scene, clock) = repeatScene(programs, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "Не удалось начать тренировку" }
            }
            clock.settle(scene)
            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)

            historyOk = true
            clickNode(scene, clock, scene.nodeByDescription("Ноги: начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    private fun historyAt(
        id: String,
        programId: String? = null,
        name: String = "Спина",
        date: LocalDate = today,
        hour: Int = 18,
    ): HistoryWorkout {
        val hourText = hour.toString().padStart(2, '0')
        val startedAt = Instant.parse("${date}T$hourText:00:00Z")
        return HistoryWorkout(
            id = id,
            programId = programId,
            name = name,
            color = ProgramColor.MAIN.first(),
            startedAt = startedAt,
            finishedAt = startedAt + 40.minutes,
            offset = UtcOffset(seconds = 0),
        )
    }

    private fun repeatScene(
        flow: MutableStateFlow<List<Program>>,
        actions: FakeActions,
        workoutActions: FakeWorkoutActions,
        history: Flow<List<HistoryWorkout>>,
        state: AppState = AppState(),
        startProgramId: () -> String? = { null },
        onStartProgramHandled: () -> Unit = {},
        todayValue: () -> LocalDate = { today },
    ): Pair<ImageComposeScene, Clock> {
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = todayValue(),
                dark = false,
                workout = workoutActions.workoutFlow,
                exerciseNotes = workoutActions.notesFlow,
                workoutActions = workoutActions,
                now = { workoutNow },
                finishedWorkout = workoutActions::finishedWorkout,
                bestBefore = workoutActions::bestBefore,
                history = history,
                startProgramId = startProgramId(),
                onStartProgramHandled = onStartProgramHandled,
            )
        }
        return scene to clock
    }

    private fun repeatProgram(name: String): Program =
        program(name, items = listOf(ProgramItem("i-row", "row", null, null, null, null)))

    private fun checkRepeatSheet(
        programName: String,
        play: String,
        title: String,
        edit: String,
        another: String,
    ) {
        val flow = MutableStateFlow(listOf(repeatProgram(programName)))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(listOf(historyAt("w1", programId = "id-$programName")))
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription(play))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == title } }
            clock.settle(scene)
            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
            assertEquals("id-$programName", state.repeatProgramId)
            assertTrue(scene.nodes().any { it.text() == edit })
            val again = scene.nodeByText(another)

            clickNode(scene, clock, again)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals(1, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
            assertFalse(scene.nodes().any { it.text() == title })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun repeatWorkoutSheetRu(): Unit = withLocale(ru) {
        checkRepeatSheet(
            programName = "Спина",
            play = "Спина: начать тренировку",
            title = "«Спина» сегодня уже сделана",
            edit = "Изменить сделанную",
            another = "Начать ещё одну",
        )
    }

    @Test
    fun repeatWorkoutSheetEn(): Unit = withLocale(Locale.ENGLISH) {
        checkRepeatSheet(
            programName = "Back",
            play = "Back: start the workout",
            title = "\"Back\" is already done today",
            edit = "Edit the finished one",
            another = "Start another one",
        )
    }

    @Test
    fun repeatSheetEditOpensLatestFinishedWorkoutOfProgramToday(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        workoutActions.finishedFlow.value = fakeFinished(
            id = "w-new",
            programId = "id-Спина",
            name = "Спина",
            items = listOf(
                fakeWorkoutItem(
                    "i-row",
                    "row",
                    sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    done = true,
                ),
            ),
        )
        val history = MutableStateFlow(
            listOf(
                historyAt("w-old", programId = "id-Спина", hour = 8),
                historyAt("w-new", programId = "id-Спина", hour = 18),
                historyAt("w-other", programId = "id-p2", hour = 20),
            ),
        )
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByText("Изменить сделанную"))
            waitUntil(clock, scene) { state.screen == AppScreen.EditPast }
            clock.settle(scene)

            assertEquals(0, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
            assertEquals("w-new", state.summaryWorkoutId)
            assertEquals(
                listOf(
                    "Home",
                    "Home/History",
                    "Home/History/Summary:w-new",
                    "Home/History/Summary:w-new/EditPast:w-new",
                ),
                state.screenPaths,
            )

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Summary, state.screen)
            assertEquals(listOf("Home", "Home/History", "Home/History/Summary:w-new"), state.screenPaths)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.History, state.screen)
            assertEquals(listOf("Home", "Home/History"), state.screenPaths)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(listOf("Home"), state.screenPaths)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun repeatSheetBackAndOutsideTapCloseWithoutStarting(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)
            state.back()
            clock.settle(scene)
            assertNull(state.repeatProgramId)
            assertEquals(0, workoutActions.startCalls)
            assertFalse(scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" })

            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)
            clock.click(scene, 20f, 20f)
            clock.settle(scene)
            assertNull(state.repeatProgramId)
            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
            assertFalse(scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programStartAndReminderUseTheRepeatSheet(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            clickNode(scene, clock, scene.nodeByText("Начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)
            assertEquals(0, workoutActions.startCalls)
            assertEquals("id-Спина", state.repeatProgramId)

            clickNode(scene, clock, scene.nodeByText("Начать ещё одну"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }

        val flow2 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions2 = FakeActions(flow2)
        val workoutActions2 = FakeWorkoutActions()
        val history2 = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state2 = AppState()
        val request = mutableStateOf<String?>("id-Спина")
        val handled = mutableListOf<String>()
        val (scene2, clock2) = repeatScene(
            flow2,
            actions2,
            workoutActions2,
            history2,
            state2,
            startProgramId = { request.value },
            onStartProgramHandled = { request.value?.let { handled += it } },
        )
        try {
            waitForContent(scene2, clock2)
            waitUntil(clock2, scene2) {
                handled == listOf("id-Спина") &&
                    scene2.nodes().any { it.text() == "«Спина» сегодня уже сделана" }
            }
            clock2.settle(scene2)
            assertEquals(AppScreen.Home, state2.screen)
            assertEquals("id-Спина", state2.repeatProgramId)
            assertEquals(0, workoutActions2.startCalls)
        } finally {
            scene2.closeFrames()
        }
    }

    @Test
    fun fourWorkoutsTodayStartAndFiveShowTheLimit(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, programId = "id-other") },
        )
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
        } finally {
            scene.closeFrames()
        }

        val flow2 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions2 = FakeActions(flow2)
        val workoutActions2 = FakeWorkoutActions()
        val history2 = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, programId = "id-other") } +
                historyAt("w5", programId = "id-Спина"),
        )
        val state2 = AppState()
        val (scene2, clock2) = repeatScene(flow2, actions2, workoutActions2, history2, state2)
        try {
            waitForContent(scene2, clock2)
            clock2.settle(scene2)
            clickNode(scene2, clock2, scene2.nodeByDescription("Спина: начать тренировку"))
            val limit = "Сегодня уже 5 тренировок. Больше за день добавить нельзя."
            waitUntil(clock2, scene2) { scene2.nodes().any { it.text() == limit } }
            clock2.settle(scene2)
            assertEquals(0, workoutActions2.startCalls)
            assertEquals(AppScreen.Home, state2.screen)
            assertNull(state2.repeatProgramId)
            assertFalse(scene2.nodes().any { it.text() == "«Спина» сегодня уже сделана" })
        } finally {
            scene2.closeFrames()
        }
    }

    @Test
    fun dailyLimitMessageInEnglish(): Unit = withLocale(Locale.ENGLISH) {
        val flow = MutableStateFlow(listOf(repeatProgram("Back")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4", "w5").map { historyAt(it, programId = "id-other") },
        )
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Back: start the workout"))
            val limit = "You already have 5 workouts today. No more can be added."
            waitUntil(clock, scene) { scene.nodes().any { it.text() == limit } }
            assertEquals(0, workoutActions.startCalls)
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun yesterdayWorkoutsDoNotCount(): Unit = withLocale(ru) {
        val yesterday = LocalDate(2026, 12, 23)
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, date = yesterday) } +
                historyAt("w5", programId = "id-Спина", date = yesterday),
        )
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
            assertFalse(scene.nodes().any { it.text().contains("Больше за день") })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun deletedWorkoutDoesNotCount(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        workoutActions.finishedFlow.value = fakeFinished(
            id = "w5",
            programId = "id-Спина",
            name = "Спина",
            items = listOf(
                fakeWorkoutItem(
                    "i-row",
                    "row",
                    sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    done = true,
                ),
            ),
        )
        val gate = CompletableDeferred<Unit>()
        workoutActions.deleteFinishedGate = gate
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, programId = "id-other") } +
                historyAt("w5", programId = "id-Спина"),
        )
        val state = AppState().apply {
            openHistory()
            openPastWorkout("w5")
        }
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Что сделано" } }
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByDescription("Меню"))
            waitUntil(clock, scene) { state.menu == ProgramMenu.MAIN }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Удалить тренировку"))
            waitUntil(clock, scene) { state.menu == ProgramMenu.ASK_DELETE }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Удалить"))
            clock.render(scene)
            assertEquals(1, workoutActions.deleteFinishedCalls)
            assertTrue(history.value.any { it.id == "w5" }, "History still has the workout")

            state.goHome()
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            clock.settle(scene)
            assertEquals(0, workoutActions.startCalls, "Start ran while the deletion was in flight")

            gate.complete(Unit)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals(1, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
            assertEquals(1, workoutActions.deleteFinishedCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun runningWorkoutOpensWithoutQuestionFromReminder(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout(
                id = "w-run",
                programId = "id-Спина",
                name = "Спина",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val history = MutableStateFlow(
            listOf("w1", "w2", "w3", "w4").map { historyAt(it, programId = "id-other") } +
                historyAt("w5", programId = "id-Спина"),
        )
        val state = AppState()
        val request = mutableStateOf<String?>("id-Спина")
        var handled = 0
        val (scene, clock) = repeatScene(
            flow,
            actions,
            workoutActions,
            history,
            state,
            startProgramId = { request.value },
            onStartProgramHandled = { handled += 1 },
        )
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { handled == 1 && state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals("w-run", state.workoutId)
            assertEquals(0, workoutActions.startCalls)
            assertNull(state.repeatProgramId)
            assertFalse(
                scene.nodes().any { it.text() == "Сегодня уже 5 тренировок. Больше за день добавить нельзя." },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateHistoryKeepsTapAndStartsOnce(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableSharedFlow<List<HistoryWorkout>>(replay = 1)
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            val play = scene.nodeByDescription("Спина: начать тренировку")
            clickNode(scene, clock, play)
            clickNode(scene, clock, play)
            repeat(10) { clock.render(scene) }
            assertEquals(0, workoutActions.startCalls, "Started before the history arrived")
            assertEquals(AppScreen.Home, state.screen)

            history.tryEmit(emptyList())
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            clock.settle(scene)
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateHistoryShowsTheRepeatSheetAfterArrival(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableSharedFlow<List<HistoryWorkout>>(replay = 1)
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            repeat(10) { clock.render(scene) }
            assertEquals(0, workoutActions.startCalls)
            assertNull(state.repeatProgramId)

            history.tryEmit(listOf(historyAt("w1", programId = "id-Спина")))
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" }
            }
            clock.settle(scene)
            assertEquals(0, workoutActions.startCalls)
            assertEquals("id-Спина", state.repeatProgramId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun repeatSheetSurvivesRestore(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val historyList = listOf(historyAt("w1", programId = "id-Спина"))
        val state = AppState()
        val (scene, clock) = repeatScene(flow, actions, workoutActions, flowOf(historyList), state)
        var saved: Any? = null
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Спина: начать тренировку"))
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "«Спина» сегодня уже сделана" } }
            clock.settle(scene)
            saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
        } finally {
            scene.closeFrames()
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals("id-Спина", restored.repeatProgramId)
        val flow2 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions2 = FakeActions(flow2)
        val (scene2, clock2) = repeatScene(
            flow2,
            actions2,
            workoutActions,
            flowOf(historyList),
            restored,
        )
        try {
            waitForContent(scene2, clock2)
            waitUntil(clock2, scene2) {
                scene2.nodes().any { it.text() == "«Спина» сегодня уже сделана" }
            }
            clock2.settle(scene2)
            clickNode(scene2, clock2, scene2.nodeByText("Начать ещё одну"))
            waitUntil(clock2, scene2) { restored.screen == AppScreen.Workout }
            assertEquals(1, workoutActions.startCalls)
        } finally {
            scene2.closeFrames()
        }
    }

    @Test
    fun repeatSheetClosesWhenProgramWorkoutOrDayDisappears(): Unit = withLocale(ru) {
        val title = "«Спина» сегодня уже сделана"
        val flow = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val history = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state = AppState().apply { showRepeatWorkout("id-Спина") }
        val (scene, clock) = repeatScene(flow, actions, workoutActions, history, state)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == title } }
            clock.settle(scene)

            flow.value = emptyList()
            clock.settle(scene)
            assertNull(state.repeatProgramId)
            assertFalse(scene.nodes().any { it.text() == title })
        } finally {
            scene.closeFrames()
        }

        val flow2 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions2 = FakeActions(flow2)
        val history2 = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state2 = AppState().apply { showRepeatWorkout("id-Спина") }
        val (scene2, clock2) = repeatScene(flow2, actions2, workoutActions, history2, state2)
        try {
            waitForContent(scene2, clock2)
            waitUntil(clock2, scene2) { scene2.nodes().any { it.text() == title } }
            clock2.settle(scene2)

            history2.value = emptyList()
            clock2.settle(scene2)
            assertNull(state2.repeatProgramId)
            assertFalse(scene2.nodes().any { it.text() == title })
        } finally {
            scene2.closeFrames()
        }

        val flow3 = MutableStateFlow(listOf(repeatProgram("Спина")))
        val actions3 = FakeActions(flow3)
        val history3 = MutableStateFlow(listOf(historyAt("w1", programId = "id-Спина")))
        val state3 = AppState().apply { showRepeatWorkout("id-Спина") }
        val currentToday = mutableStateOf(today)
        val (scene3, clock3) = repeatScene(
            flow3,
            actions3,
            workoutActions,
            history3,
            state3,
            todayValue = { currentToday.value },
        )
        try {
            waitForContent(scene3, clock3)
            waitUntil(clock3, scene3) { scene3.nodes().any { it.text() == title } }
            clock3.settle(scene3)

            currentToday.value = LocalDate(2026, 12, 25)
            clock3.settle(scene3)
            assertNull(state3.repeatProgramId)
            assertFalse(scene3.nodes().any { it.text() == title })
        } finally {
            scene3.closeFrames()
        }
    }

    @Test
    fun repeatWorkoutRu() = screenshots("repeat-workout-ru") {
        RepeatWorkoutContent("Спина")
    }

    @Test
    fun repeatWorkoutEn() = screenshots(
        name = "repeat-workout-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        RepeatWorkoutContent("Back")
    }

    @Test
    fun repeatWorkoutLongRu() = screenshots(
        name = "repeat-workout-long-ru",
        screens = listOf(TestScreen.NARROW, TestScreen.NORMAL),
    ) {
        RepeatWorkoutContent("Спина, ноги и пресс: длинная тренировка на всю неделю")
    }

    @Composable
    private fun RepeatWorkoutContent(programName: String) {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember {
            MutableStateFlow(listOf(repeatProgram(programName)))
        }
        val actions = remember { FakeActions(flow) }
        val workoutActions = remember { FakeWorkoutActions() }
        val history = remember {
            flowOf(listOf(historyAt("w1", programId = "id-$programName", name = programName)))
        }
        val state = remember { AppState().apply { showRepeatWorkout("id-$programName") } }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = workoutActions.workoutFlow,
            exerciseNotes = workoutActions.notesFlow,
            workoutActions = workoutActions,
            now = { workoutNow },
            history = history,
        )
    }
}
