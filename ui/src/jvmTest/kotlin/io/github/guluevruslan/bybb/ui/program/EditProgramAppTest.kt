package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.programFigureGroups
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.home.homeState
import io.github.guluevruslan.bybb.ui.item.toDraft
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.NotificationSettingActions
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.clockClickStartFromHome
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.fakeWorkout
import io.github.guluevruslan.bybb.ui.testing.fakeWorkoutItem
import io.github.guluevruslan.bybb.ui.testing.hasMessageBar
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noNow
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.noWorkout
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.openAskScene
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.runAction
import io.github.guluevruslan.bybb.ui.testing.screenshotItems
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.setTextFieldText
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.waitUntil
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EditProgramAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun editProgramRenamesMovesRemovesAddsAndSaves() = withLocale(ru) {
        val items = listOf(
            ProgramItem("i-row", "row", 90, 2500, null, null),
            ProgramItem("i-squat", "squat", 90, 2500, null, null),
        )
        val flow = MutableStateFlow(listOf(program("Спина", items = items)))
        val actions = FakeActions(flow)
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
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)
            assertEquals("Спина", state.program.name)
            assertEquals(listOf("row", "squat"), state.program.items.map { it.exerciseId })

            state.program.name = "  Ноги  "
            clock.render(scene)

            val handle = scene.nodes().first { "место 1 из 2" in it.description() }
            handle.runAction("Переместить ниже")
            clock.render(scene)
            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })

            val remove = scene.nodes().first { it.description().endsWith(": убрать") }
            clock.click(scene, remove.center().x, remove.center().y)
            clock.render(scene)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            val addMore = scene.nodeByText("Добавить ещё")
            clock.click(scene, addMore.center().x, addMore.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertFalse(state.pickerForProgram)

            val add = scene.nodes().first { it.description().startsWith("Добавить:") }
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            val addedId = assertNotNull(state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            val addToProgram = scene.nodeByText("Добавить в программу")
            clock.click(scene, addToProgram.center().x, addToProgram.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf("row", addedId), state.program.items.map { it.exerciseId })
            assertEquals(0, actions.programChangeCalls)

            val done = scene.nodeByText("Готово, выбрано:", prefix = true)
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.programChangeCalls)
            assertEquals(AppScreen.Program, state.screen)
            val saved = flow.value.single()
            assertEquals("Ноги", saved.name)
            assertEquals(listOf("row", addedId), saved.items.map { it.exerciseId })
            assertEquals("i-row", saved.items[0].id)
            assertTrue(state.program.items.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun editProgramBackDiscardsDraft() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow)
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
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)

            state.program.name = "Другое"
            clock.render(scene)
            val remove = scene.nodes().first { it.description().endsWith(": убрать") }
            clock.click(scene, remove.center().x, remove.center().y)
            clock.render(scene)
            assertTrue(state.program.items.isEmpty())

            clock.click(scene, 15f, 34f)
            clock.settle(scene)

            assertEquals(AppScreen.Program, state.screen)
            assertEquals(0, actions.programChangeCalls)
            assertEquals("Спина", flow.value.single().name)
            assertEquals(listOf("row"), flow.value.single().items.map { it.exerciseId })
            assertTrue(state.program.items.isEmpty())
            assertEquals("", state.program.name)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun addingFromEditPickerWritesNothingBeforeSave() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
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
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)

            state.program.name = "Ноги"
            clock.render(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertFalse(state.pickerForProgram)
            assertFalse(state.editsProgramDirectly)
            assertTrue(scene.nodes().any { it.text() == "Изменить программу" })
            assertTrue(scene.nodes().any { it.text() == "Для программы «Ноги»" })

            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val add = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            val addToProgram = scene.nodeByText("Добавить в программу")
            clock.click(scene, addToProgram.center().x, addToProgram.center().y)
            clock.settle(scene)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertEquals(0, actions.programChangeCalls)
            assertTrue(actions.changes.isEmpty())
            assertTrue(flow.value.single().items.isEmpty())

            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)

            // With a blank draft name the picker shows the saved program name.
            state.program.name = "   "
            clock.render(scene)
            val addMore = scene.nodeByText("Добавить ещё")
            clock.click(scene, addMore.center().x, addMore.center().y)
            clock.settle(scene)
            assertTrue(scene.nodes().any { it.text() == "Для программы «Спина»" })
            assertEquals(0, actions.programChangeCalls)
            assertTrue(actions.changes.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingEditSaveKeepsDraftAndStays() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow).apply {
            programChangeError = IllegalStateException("Save failed")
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
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(3) { clock.render(scene) }

            assertEquals(1, actions.programChangeCalls)
            assertEquals(AppScreen.EditProgram, state.screen)
            assertEquals("Ноги", state.program.name)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertEquals("Спина", flow.value.single().name)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnEditSaveWritesOnce() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { programChangeGate = gate }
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
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.click(scene, save.center().x, save.center().y)
            assertEquals(1, actions.programChangeCalls)
            assertEquals(AppScreen.EditProgram, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Program) break
            }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(1, actions.programChangeCalls)
            assertEquals("Ноги", flow.value.single().name)
            assertTrue(state.program.items.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun appEditProgramRu() = screenshots(
        name = "app-edit-program-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember {
            MutableStateFlow(
                listOf(program("Спина", ProgramColor(0x1F3FD6), screenshotItems)),
            )
        }
        val actions = remember { FakeActions(flow) }
        val state = remember {
            AppState().apply {
                openProgram("id-Спина")
                openEditProgram(
                    "Спина",
                    ProgramColor(0x1F3FD6),
                    screenshotItems.mapNotNull { it.toDraft(ExerciseLibrary(), ',') },
                )
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    @Test
    fun appEditProgramEn() = screenshots(
        name = "app-edit-program-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val flow = remember {
            MutableStateFlow(
                listOf(program("Back", ProgramColor(0x1F3FD6), screenshotItems)),
            )
        }
        val actions = remember { FakeActions(flow) }
        val state = remember {
            AppState().apply {
                openProgram("id-Back")
                openEditProgram(
                    "Back",
                    ProgramColor(0x1F3FD6),
                    screenshotItems.mapNotNull { it.toDraft(ExerciseLibrary(), '.') },
                )
            }
        }
        BybbApp(
            state = state,
            programs = flow,
            ownExercises = noOwn,
            actions = actions,
            createExercise = noCreateExercise,
            today = today,
            dark = dark,
            workout = noWorkout,
            exerciseNotes = noWorkoutActions.notesFlow,
            workoutActions = noWorkoutActions,
            now = noNow,
        )
    }

    private fun ImageComposeScene.notifySwitchNode(): SemanticsNode =
        nodes().firstOrNull { node ->
            val title = "Уведомления во время тренировки"
            val texts = node.config.valueOrNull(SemanticsProperties.Text)
                ?.joinToString(" ") { it.text } ?: ""
            title in texts &&
                node.config.valueOrNull(SemanticsProperties.ToggleableState) != null &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("The workout notifications switch was not found")

    private fun ImageComposeScene.notifySwitchState(): ToggleableState =
        notifySwitchNode().config[SemanticsProperties.ToggleableState]

    @Test
    fun programNotifyDuringShownValueInThreeStates() = withLocale(ru) {
        data class Case(
            val name: String,
            val choice: Boolean?,
            val settings: NotificationSettings,
            val expected: ToggleableState,
            val note: Boolean,
        )
        val cases = listOf(
            Case("no choice, kind off", null, NotificationSettings(), ToggleableState.Off, false),
            Case(
                "no choice, kind on",
                null,
                NotificationSettings(workouts = true),
                ToggleableState.On,
                false,
            ),
            Case(
                "explicit off, kind on",
                false,
                NotificationSettings(workouts = true),
                ToggleableState.Off,
                false,
            ),
            Case("explicit on, kind off", true, NotificationSettings(), ToggleableState.On, true),
        )
        for (case in cases) {
            val state = AppState().apply {
                openNewProgram()
                program.notifyDuring = case.choice
            }
            val (scene, clock) = openAskScene(
                state = state,
                workoutActions = FakeWorkoutActions(),
                notifications = flowOf(case.settings),
                notificationsEnabled = { true },
            )
            try {
                waitForContent(scene, clock)
                clock.render(scene)
                assertEquals(case.expected, scene.notifySwitchState(), case.name)
                val texts = scene.nodes().map { it.text() }
                assertEquals(
                    case.note,
                    texts.any { "Уведомления о тренировках выключены в настройках" in it },
                    case.name,
                )
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun programNotifyDuringTapAsksOnceAndKeepsChoiceWithNote() = withLocale(ru) {
        val notifications = MutableStateFlow(NotificationSettings(workouts = false))
        val settingActions = NotificationSettingActions(notifications)
        val state = AppState().apply {
            openNewProgram()
            program.name = "Ноги"
        }
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = FakeWorkoutActions(),
            notifications = notifications,
            notificationsEnabled = { false },
            settingActions = settingActions,
        )
        try {
            waitForContent(scene, clock)
            clock.render(scene)
            assertEquals(ToggleableState.Off, scene.notifySwitchState())
            clickNode(scene, clock, scene.notifySwitchNode())
            repeat(10) { clock.render(scene) }
            assertEquals(true, state.program.notifyDuring)
            assertTrue(state.notificationsSheet)
            assertTrue(scene.nodes().any { it.text() == "Включить уведомления?" })
            assertTrue(
                scene.nodes().any {
                    it.text() == "Сигнал об окончании отдыха придёт, даже если экран выключен."
                },
            )

            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Не сейчас"))
            clock.settle(scene)
            assertFalse(state.notificationsSheet)
            assertEquals(true, state.program.notifyDuring)
            assertEquals(ToggleableState.On, scene.notifySwitchState())
            assertTrue(
                scene.nodes().any {
                    "Уведомления о тренировках выключены в настройках" in it.text()
                },
            )
            val openSettings = scene.nodeByText("Открыть настройки")
            clickNode(scene, clock, openSettings)
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.SettingsNotifications, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programNotifyDuringEnableTurnsTheKindOn() = withLocale(ru) {
        val notifications = MutableStateFlow(NotificationSettings(workouts = false))
        val settingActions = NotificationSettingActions(notifications)
        val state = AppState().apply { openNewProgram() }
        var enabledAsked = false
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = FakeWorkoutActions(),
            notifications = notifications,
            notificationsEnabled = { false },
            settingActions = settingActions,
            onEnableNotifications = { enabledAsked = true },
        )
        try {
            waitForContent(scene, clock)
            clock.render(scene)
            clickNode(scene, clock, scene.notifySwitchNode())
            repeat(10) { clock.render(scene) }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Включить"))
            clock.settle(scene)
            waitUntil(clock, scene) {
                "notify_workouts:true" in settingActions.calls && enabledAsked
            }
            assertEquals(true, notifications.value.duringWorkoutOn)
            assertEquals(true, state.program.notifyDuring)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programNotifyDuringEditIsSavedAndBackDiscardsDraft() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(
            listOf(
                Program(
                    id = "id-Спина",
                    name = "Спина",
                    color = ProgramColor.MAIN.first(),
                    schedule = null,
                    items = listOf(item),
                    lastWorkout = null,
                    notifyDuring = true,
                ),
            ),
        )
        val actions = FakeActions(flow)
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
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
                notifications = flowOf(NotificationSettings(workouts = true)),
                notificationsEnabled = true,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByText("Изменить"))
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)
            assertEquals(true, state.program.notifyDuring)
            clock.render(scene)
            assertEquals(ToggleableState.On, scene.notifySwitchState())

            clickNode(scene, clock, scene.notifySwitchNode())
            repeat(5) { clock.render(scene) }
            assertEquals(false, state.program.notifyDuring)
            assertEquals(0, actions.notifyCalls)
            assertEquals(true, flow.value.single().notifyDuring)

            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            clock.settle(scene)
            assertEquals(1, actions.notifyCalls)
            assertEquals("id-Спина" to false, actions.notifies.single())
            assertEquals(false, flow.value.single().notifyDuring)
            assertEquals(AppScreen.Program, state.screen)
            clock.settle(scene)

            clickNode(scene, clock, scene.nodeByText("Изменить"))
            clock.settle(scene)
            clickNode(scene, clock, scene.notifySwitchNode())
            repeat(5) { clock.render(scene) }
            assertEquals(true, state.program.notifyDuring)
            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertNull(state.program.notifyDuring)
            assertEquals(1, actions.notifyCalls)
            assertEquals(false, flow.value.single().notifyDuring)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programNotifyDuringDraftSurvivesSavedState() = withLocale(ru) {
        val state = AppState().apply {
            openNewProgram()
            program.notifyDuring = true
        }
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(true, restored.program.notifyDuring)

        val unset = AppState().apply { openNewProgram() }
        assertEquals(null, unset.program.notifyDuring)
        val savedUnset = with(AppState.Saver) {
            with(SaverScope { true }) { save(unset) }
        }
        val restoredUnset = assertNotNull(AppState.Saver.restore(assertNotNull(savedUnset)))
        assertEquals(null, restoredUnset.program.notifyDuring)
    }

    @Test
    fun firstWorkoutQuestionNotShownForProgramWithNotificationsOff() = withLocale(ru) {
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
                    notifyDuring = false,
                )
            }
        }
        val state = AppState()
        val (scene, clock) = openAskScene(
            state = state,
            workoutActions = workoutActions,
            actions = actions,
            askNotifications = { true },
            onNotificationsAnswer = {},
        )
        try {
            waitForContent(scene, clock)
            clockClickStartFromHome(scene, clock)
            waitUntil(clock, scene) { state.screen == AppScreen.Workout }
            repeat(10) { clock.render(scene) }
            assertFalse(state.notificationsSheet)
            assertFalse(scene.nodes().any { it.text() == "Включить уведомления?" })
            assertFalse(state.notificationsAnswered)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramPictureIsUnsavedThenSavedAndShownOnHomeCard() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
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
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            val option = programFigureGroups().first().options.first()
            val figureName = option.exercise.nameRu

            val createCard = scene.nodeByText("Создать программу")
            clock.click(scene, createCard.center().x, createCard.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            // Choose a picture, then leave the form: the choice is only a draft.
            val picture = scene.nodeByDescription("Выбрать картинку")
            clock.click(scene, picture.center().x, picture.center().y)
            clock.settle(scene)
            assertTrue(state.program.pictureOpen)
            val tile = scene.nodeByDescription(figureName)
            clock.click(scene, tile.center().x, tile.center().y)
            clock.settle(scene)
            assertFalse(state.program.pictureOpen)
            assertEquals(option.move.key, state.program.figure)
            assertTrue(scene.nodes().all { it.description() != figureName }, "Grid did not close")

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.program.figure)

            val createAgain = scene.nodeByText("Создать программу")
            clock.click(scene, createAgain.center().x, createAgain.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertNull(state.program.figure)
            state.program.name = "Ноги"
            clock.render(scene)

            val pictureAgain = scene.nodeByDescription("Выбрать картинку")
            clock.click(scene, pictureAgain.center().x, pictureAgain.center().y)
            clock.settle(scene)
            val tileAgain = scene.nodeByDescription(figureName)
            clock.click(scene, tileAgain.center().x, tileAgain.center().y)
            clock.settle(scene)
            val create = scene.nodeByText("Создать программу")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals(option.move.key, actions.created.single().figure)
            assertEquals(AppScreen.Program, state.screen)
            val saved = flow.value.single()
            assertEquals(option.move.key, saved.figure)
            assertEquals(option.move, homeState(flow.value, today, ExerciseLibrary()).programs.single().move)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun editProgramPictureCanBeChosenAndSetBackToAutomatic() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(
            listOf(program("Спина", items = listOf(item)).copy(figure = "curl")),
        )
        val actions = FakeActions(flow)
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
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val edit = scene.nodeByText("Изменить")
            clock.click(scene, edit.center().x, edit.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.EditProgram, state.screen)
            assertEquals("curl", state.program.figure)

            val picture = scene.nodeByDescription("Выбрать картинку")
            clock.click(scene, picture.center().x, picture.center().y)
            clock.settle(scene)
            // Leaving the grid with back keeps the old choice.
            val title = scene.nodeByText("Картинка")
            clock.click(scene, title.boundsInRoot.left + 20f, title.center().y)
            clock.settle(scene)
            assertEquals("curl", state.program.figure)
            assertFalse(state.program.pictureOpen)

            val pictureAgain = scene.nodeByDescription("Выбрать картинку")
            clock.click(scene, pictureAgain.center().x, pictureAgain.center().y)
            clock.settle(scene)
            val automatic = scene.nodeByDescription("Автоматически. По первому упражнению")
            clock.click(scene, automatic.center().x, automatic.center().y)
            clock.settle(scene)
            assertNull(state.program.figure)

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertTrue(actions.figures.isNotEmpty())
            assertNull(actions.figures.last().second)
            assertNull(flow.value.single().figure)
        } finally {
            scene.closeFrames()
        }
    }
}
