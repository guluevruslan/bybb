package io.github.guluevruslan.bybb.ui.card

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.fakeFinished
import io.github.guluevruslan.bybb.ui.testing.fakeWorkout
import io.github.guluevruslan.bybb.ui.testing.fakeWorkoutItem
import io.github.guluevruslan.bybb.ui.testing.hasMessageBar
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noNow
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.noWorkout
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.noteFieldText
import io.github.guluevruslan.bybb.ui.testing.openLogScene
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.runAction
import io.github.guluevruslan.bybb.ui.testing.setNoteText
import io.github.guluevruslan.bybb.ui.testing.setTextFieldText
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.textFieldText
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.waitUntil
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CardAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun cardFromFormPickerAddsEditsAndReturns() = withLocale(ru) {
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
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)

            val rowName = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, rowName.center().x, rowName.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("row", state.card.id)
            assertFalse(state.card.fromSheet)
            assertTrue(scene.nodes().any { it.text() == "Упражнения" })
            assertTrue(scene.nodes().any { it.text() == "Широчайшие, середина спины" })
            assertTrue(scene.nodes().any { it.text() == "Штанга" })
            assertTrue(scene.nodes().any { it.text() == "Наклонитесь, спина прямая, колени чуть согнуты." })

            // Add opens the item sheet.
            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)

            val sheetAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, sheetAdd.center().x, sheetAdd.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertEquals(100, state.program.items.single().restSeconds)
            assertTrue(scene.nodes().any { "Добавлено" in it.text() })
            assertTrue(scene.nodes().any { "Отдых 1:40, шаг 2,5 кг" in it.text() })

            // The Added row opens the sheet of the saved item.
            val added = scene.nodeContaining("Добавлено")
            clock.click(scene, added.center().x, added.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)

            // Done returns to the picker.
            val done = scene.nodeByText("Готово")
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertNull(state.card.id)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardFromProgramPickerAddsAndEdits() = withLocale(ru) {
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
            assertEquals(AppScreen.Program, state.screen)

            val addAction = scene.nodeByText("Упражнение или занятие")
            clock.click(scene, addAction.center().x, addAction.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.pickerForProgram)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)

            val rowName = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, rowName.center().x, rowName.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(state.pickerForProgram)
            assertTrue(scene.nodes().any { it.text() == "Упражнения" })

            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)

            val sheetAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, sheetAdd.center().x, sheetAdd.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(1, actions.changeCalls)
            val saved = flow.value.single().items.single()
            assertEquals("row", saved.exerciseId)
            assertEquals(100, saved.restSeconds)
            assertTrue(scene.nodes().any { "Добавлено" in it.text() })
            assertTrue(scene.nodes().any { "Отдых 1:40, шаг 2,5 кг" in it.text() })

            // Edit from the card.
            val added = scene.nodeContaining("Добавлено")
            clock.click(scene, added.center().x, added.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)
            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.settle(scene)
            assertEquals(2, actions.changeCalls)
            assertEquals(110, flow.value.single().items.single().restSeconds)
            assertTrue(scene.nodes().any { "Отдых 1:50, шаг 2,5 кг" in it.text() })

            // Done returns to the picker.
            val done = scene.nodeByText("Готово")
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertNull(state.card.id)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun editRestWithWheelsAndCancelKeepsOldValue() = withLocale(ru) {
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
            assertEquals(AppScreen.Program, state.screen)

            // Open the item sheet and tap the rest number.
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            val restButton = scene.nodes().first { it.description() == "Отдых 1:30, изменить" }
            clock.click(scene, restButton.center().x, restButton.center().y)
            clock.settle(scene)
            assertTrue(state.itemSheet.restOpen)
            // The item sheet is hidden while the wheels are open.
            assertFalse(scene.nodes().any { it.description() == "Отдых 1:30, изменить" })
            assertTrue(scene.nodes().any { it.text() == "Отдых между подходами" })

            // Turn the seconds wheel by one and confirm.
            val seconds = scene.nodes().first { it.description() == "Секунды" }
            seconds.runAction("Больше на один")
            repeat(20) { clock.render(scene) }
            assertEquals(
                "31",
                scene.nodes().first { it.description() == "Секунды" }
                    .config.valueOrNull(SemanticsProperties.StateDescription),
            )
            val done = scene.nodeByText("Готово")
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertFalse(state.itemSheet.restOpen)
            assertEquals(91, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })

            // Closing the sheet by the dimmed area after turning keeps the draft as it was.
            val restButtonAgain = scene.nodes().first { it.description() == "Отдых 1:31, изменить" }
            clock.click(scene, restButtonAgain.center().x, restButtonAgain.center().y)
            clock.settle(scene)
            assertTrue(state.itemSheet.restOpen)
            val secondsAgain = scene.nodes().first { it.description() == "Секунды" }
            secondsAgain.runAction("Больше на один")
            repeat(20) { clock.render(scene) }
            clock.click(scene, 195f, 40f)
            clock.settle(scene)
            assertFalse(state.itemSheet.restOpen)
            assertEquals(91, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })

            // Save writes the chosen value into the program.
            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(1, actions.changeCalls)
            assertEquals(91, flow.value.single().items.single().restSeconds)
            assertNull(state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun howToFromSheetKeepsEnteredRestAndBackReturnsToSheet() = withLocale(ru) {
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
            assertEquals(AppScreen.Program, state.screen)

            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)

            val how = scene.nodeByText("Как делать")
            clock.click(scene, how.center().x, how.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(state.card.fromSheet)
            assertEquals("row", state.card.id)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            // The sheet is hidden, the card has no bottom action, and the back title is the program.
            assertFalse(scene.nodes().any { it.text() == "Как делать" })
            assertFalse(scene.nodes().any { it.text() == "Отдых между подходами" })
            assertFalse(scene.nodes().any { it.text() == "Добавить в программу" })
            assertFalse(scene.nodes().any { it.text() == "Добавлено" })
            assertTrue(scene.nodes().any { it.text() == "Спина" })

            // Back leaves the card and shows the sheet with the entered values.
            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(state.card.fromSheet)
            assertNull(state.card.id)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(scene.nodes().any { it.text() == "Как делать" })
            assertTrue(scene.nodes().any { it.text() == "1:40" })

            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.settle(scene)
            assertEquals(1, actions.changeCalls)
            assertNull(state.itemSheet.draft)
            assertEquals(100, flow.value.single().items.single().restSeconds)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun activitySheetHasNoHowTo() = withLocale(ru) {
        val item = ProgramItem("i-yoga", "yoga", null, null, null, 30)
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
            val yoga = scene.nodeContaining("Йога")
            clock.click(scene, yoga.center().x, yoga.center().y)
            clock.settle(scene)
            assertEquals("yoga", state.itemSheet.draft?.exerciseId)
            assertFalse(scene.nodes().any { it.text() == "Как делать" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardFromActivityPickerShowsTimeAndAdds() = withLocale(ru) {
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
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            val activities = scene.nodeByText("Занятия")
            clock.click(scene, activities.center().x, activities.center().y)
            clock.settle(scene)
            scene.setTextFieldText("Найти упражнение", "Йога")
            clock.settle(scene)
            val yoga = scene.nodeContaining("Йога")
            clock.click(scene, yoga.center().x, yoga.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("yoga", state.card.id)
            assertTrue(scene.nodes().any { it.text() == "Занятие, по времени" })
            assertFalse(scene.nodes().any { it.text() == "1." })
            assertTrue(scene.nodes().any { it.text() == "Занятия" })

            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals("yoga", state.itemSheet.draft?.exerciseId)
            val sheetAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, sheetAdd.center().x, sheetAdd.center().y)
            clock.settle(scene)
            assertEquals(listOf("yoga"), state.program.items.map { it.exerciseId })
            assertTrue(scene.nodes().any { "30 минут" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateProgramListOnCardReopensSheetWithSavedValues() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply { deferDelivery = true }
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
            val addAction = scene.nodeByText("Упражнение или занятие")
            clock.click(scene, addAction.center().x, addAction.center().y)
            clock.settle(scene)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val rowName = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, rowName.center().x, rowName.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)

            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
            clock.render(scene)
            val sheetAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, sheetAdd.center().x, sheetAdd.center().y)
            clock.settle(scene)
            assertEquals(1, actions.changeCalls)
            assertEquals(100, actions.stored.single().items.single().restSeconds)
            assertTrue(flow.value.single().items.isEmpty())

            // The button may still say Add; a second tap keeps the saved values.
            val addAgain = scene.nodeByText("Добавить в программу")
            clock.click(scene, addAgain.center().x, addAgain.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            state.back()
            clock.settle(scene)
            assertEquals(1, actions.changeCalls)

            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertTrue(scene.nodes().any { "Добавлено" in it.text() })
            assertTrue(scene.nodes().any { "Отдых 1:40, шаг 2,5 кг" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programDeletedWhileCardOpenLeadsHome() = withLocale(ru) {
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
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            val how = scene.nodeByText("Как делать")
            clock.click(scene, how.center().x, how.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(state.card.fromSheet)

            actions.replaceStored(emptyList())
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
            assertNull(state.card.id)
            assertFalse(state.card.fromSheet)
            assertFalse(state.canGoBack)
            assertNull(state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    private fun openCardNoteSheet(scene: ImageComposeScene, clock: Clock) {
        val node = scene.nodes().firstOrNull { it.text().contains("Моя заметка") }
            ?: scene.nodeByText("Добавить заметку")
        clickNode(scene, clock, node)
        waitUntil(clock, scene) { scene.nodes().any { it.text() == "Заметка к упражнению" } }
        clock.settle(scene)
    }

    private fun saveCardNote(scene: ImageComposeScene, clock: Clock, text: String) {
        scene.setTextFieldText("Заметка к упражнению", text)
        clock.render(scene)
        clickNode(scene, clock, scene.nodeByText("Сохранить"))
        clock.settle(scene)
    }

    private fun hasCardNote(scene: ImageComposeScene, note: String): Boolean =
        scene.nodes().any { node ->
            node.text().contains("Моя заметка") && node.text().contains(note)
        }

    @Test
    fun cardNoteAddedChangedDeletedUnchangedBackOutsideAndError(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val workoutActions = FakeWorkoutActions()
        val state = AppState()
        val (scene, clock) = openLogScene(state, workoutActions, actions)
        try {
            waitForContent(scene, clock)
            state.openProgram(flow.value.single().id)
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openCard("row")
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)

            // No note: the add action is shown.
            scene.nodeByText("Добавить заметку")
            assertFalse(scene.nodes().any { it.text().contains("Моя заметка") })

            // A new note is trimmed and shown on the card.
            openCardNoteSheet(scene, clock)
            assertTrue(state.card.noteOpen)
            assertEquals("Заметка к упражнению", scene.nodeByText("Заметка к упражнению").text())
            // The card behind the sheet is hidden from semantics.
            assertFalse(scene.nodes().any { it.text() == "Добавить заметку" })
            assertFalse(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
            saveCardNote(scene, clock, "  Локти ближе\nк корпусу  ")
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            assertEquals(listOf("row" to "Локти ближе\nк корпусу"), workoutActions.savedNotes)
            assertFalse(state.card.noteOpen)
            assertTrue(hasCardNote(scene, "Локти ближе\nк корпусу"))
            assertFalse(scene.nodes().any { it.text() == "Добавить заметку" })

            // Changing the note keeps one write per closing.
            openCardNoteSheet(scene, clock)
            assertEquals("Локти ближе\nк корпусу", scene.textFieldText("Заметка к упражнению"))
            saveCardNote(scene, clock, "Спина прямо")
            waitUntil(clock, scene) { workoutActions.noteCalls == 2 }
            clock.settle(scene)
            assertEquals("row" to "Спина прямо", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Спина прямо"))

            // Back closes only the sheet and saves the draft.
            openCardNoteSheet(scene, clock)
            scene.setTextFieldText("Заметка к упражнению", "Через назад")
            clock.render(scene)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(state.card.noteOpen)
            waitUntil(clock, scene) { workoutActions.noteCalls == 3 }
            clock.settle(scene)
            assertEquals("row" to "Через назад", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Через назад"))

            // A tap outside the sheet saves too.
            openCardNoteSheet(scene, clock)
            scene.setTextFieldText("Заметка к упражнению", "Снаружи")
            clock.render(scene)
            clock.click(scene, 195f, 60f)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(state.card.noteOpen)
            waitUntil(clock, scene) { workoutActions.noteCalls == 4 }
            clock.settle(scene)
            assertEquals("row" to "Снаружи", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Снаружи"))

            // An unchanged text writes nothing.
            openCardNoteSheet(scene, clock)
            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            clock.settle(scene)
            repeat(35) { clock.render(scene) }
            assertEquals(4, workoutActions.noteCalls)
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(state.card.noteOpen)

            // An empty text deletes the note.
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "   ")
            waitUntil(clock, scene) { workoutActions.noteCalls == 5 }
            clock.settle(scene)
            assertEquals("row" to "", workoutActions.savedNotes.last())
            assertNull(workoutActions.notesFlow.value["row"])
            assertFalse(scene.nodes().any { it.text().contains("Моя заметка") })
            scene.nodeByText("Добавить заметку")

            // A failed save is reported and does not repeat.
            workoutActions.noteError = IllegalStateException("Note failed")
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "Не сохранится")
            waitUntil(clock, scene) { workoutActions.noteCalls == 6 }
            repeat(5) { clock.render(scene) }
            assertEquals(6, workoutActions.noteCalls)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(state.card.noteOpen)
            scene.nodeByText("Добавить заметку")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteOnRunningWorkoutActivityPastAndItemSheet(): Unit = withLocale(ru) {
        val row = fakeWorkoutItem("i-row", "row")
        val yoga = fakeWorkoutItem(
            "i-yoga",
            "yoga",
            plannedMinutes = 30,
            activity = ActivityTimer(),
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(row, yoga))
            notesFlow.value = mapOf("yoga" to "Дышать ровно")
        }
        val state = AppState().apply {
            openWorkout("w1")
            openPicker()
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            state.openCard("row")
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("Home/Workout:w1/Picker/Card:row", state.screenPaths.last())

            // The card from the picker of a running workout edits the note.
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "Для тренировки")
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            assertEquals("row" to "Для тренировки", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Для тренировки"))

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Workout, state.screen)

            // The activity card shows the same note and edits it too.
            state.openActivity(yoga.id)
            waitUntil(clock, scene) { state.screen == AppScreen.Activity }
            clock.settle(scene)
            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            waitUntil(clock, scene) { state.screen == AppScreen.Card }
            clock.settle(scene)
            assertEquals("yoga", state.card.id)
            assertTrue(hasCardNote(scene, "Дышать ровно"))
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "Ровный темп")
            waitUntil(clock, scene) { workoutActions.noteCalls == 2 }
            clock.settle(scene)
            assertEquals("yoga" to "Ровный темп", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Ровный темп"))
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Activity, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteFromPastPickerAndItemSheet(): Unit = withLocale(ru) {
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(
                "w1",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply {
            openHistory()
            openPastWorkout("w1")
            openEditPast()
            openPicker()
            openCard("row")
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(state.pickerForPast)
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "Из прошлой")
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            assertEquals("row" to "Из прошлой", workoutActions.savedNotes.last())
            assertTrue(hasCardNote(scene, "Из прошлой"))
        } finally {
            scene.closeFrames()
        }

        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val sheetNotes = FakeWorkoutActions()
        val sheetState = AppState().apply {
            openProgram(flow.value.single().id)
            itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = true)
            openCardFromSheet()
        }
        val (sheetScene, sheetClock) = openLogScene(sheetState, sheetNotes, actions)
        try {
            waitUntil(sheetClock, sheetScene) { sheetScene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            sheetClock.settle(sheetScene)
            assertEquals(AppScreen.Card, sheetState.screen)
            assertTrue(sheetState.card.fromSheet)
            sheetScene.nodeByText("Добавить заметку")
            openCardNoteSheet(sheetScene, sheetClock)
            saveCardNote(sheetScene, sheetClock, "Из листа")
            waitUntil(sheetClock, sheetScene) { sheetNotes.noteCalls == 1 }
            sheetClock.settle(sheetScene)
            assertEquals("row" to "Из листа", sheetNotes.savedNotes.last())
            assertTrue(hasCardNote(sheetScene, "Из листа"))
            sheetState.back()
            sheetClock.settle(sheetScene)
            assertEquals(AppScreen.Program, sheetState.screen)
            assertNotNull(sheetState.itemSheet.draft)
        } finally {
            sheetScene.closeFrames()
        }
    }

    @Test
    fun cardNoteSavedOnceWhenTheCardDisappears(): Unit = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row")
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
        }
        val state = AppState().apply {
            openWorkout("w1")
            openPicker()
            openCard("row")
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            openCardNoteSheet(scene, clock)
            scene.setTextFieldText("Заметка к упражнению", "Пропажа")
            clock.render(scene)
            assertTrue(state.card.noteOpen)

            // The running workout is deleted while the note sheet is open.
            workoutActions.workoutFlow.value = null
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            repeat(30) { clock.render(scene) }
            assertEquals(listOf("row" to "Пропажа"), workoutActions.savedNotes)
            assertEquals(1, workoutActions.noteCalls)
            assertFalse(state.card.noteOpen)
            assertNull(state.card.id)
            assertEquals("Пропажа", workoutActions.notesFlow.value["row"])
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteSavedOnceWhenThePastWorkoutDisappears(): Unit = withLocale(ru) {
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(
                "w1",
                items = listOf(fakeWorkoutItem("i-row", "row")),
            )
        }
        val state = AppState().apply {
            openHistory()
            openPastWorkout("w1")
            openEditPast()
            openPicker()
            openCard("row")
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Тяга штанги в наклоне" } }
            clock.settle(scene)
            openCardNoteSheet(scene, clock)
            scene.setTextFieldText("Заметка к упражнению", "Удалённая тренировка")
            clock.render(scene)
            assertTrue(state.card.noteOpen)

            workoutActions.finishedFlow.value = null
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            repeat(30) { clock.render(scene) }
            assertEquals(listOf("row" to "Удалённая тренировка"), workoutActions.savedNotes)
            assertEquals(1, workoutActions.noteCalls)
            assertFalse(state.card.noteOpen)
            assertNull(state.card.id)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteRestoredWithOpenSheetSavesOnce(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val state = AppState().apply {
            openProgram("id-Спина")
            openPicker()
            openCard("row")
            openCardNote("Old")
            card.changeNote("Черновик")
        }
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        val workoutActions = FakeWorkoutActions().apply {
            notesFlow.value = mapOf("row" to "Old")
        }
        val (scene, clock) = openLogScene(restored, workoutActions, actions)
        try {
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Заметка к упражнению" } }
            clock.settle(scene)
            assertEquals(AppScreen.Card, restored.screen)
            assertTrue(restored.card.noteOpen)
            assertEquals("Черновик", scene.textFieldText("Заметка к упражнению"))
            assertFalse(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            waitUntil(clock, scene) { workoutActions.noteCalls == 1 }
            clock.settle(scene)
            assertEquals(listOf("row" to "Черновик"), workoutActions.savedNotes)
            assertFalse(restored.card.noteOpen)
            assertTrue(hasCardNote(scene, "Черновик"))
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun cardNoteSharedWithLogScreenInBothDirections(): Unit = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", weightStepGrams = 2500)
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1", items = listOf(item))
            notesFlow.value = mapOf("row" to "Старое")
        }
        val state = AppState().apply {
            openWorkout("w1")
            openLog(item, SetKind.WEIGHT_REPS)
        }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            repeat(5) { clock.render(scene) }
            assertEquals("Старое", scene.noteFieldText())

            // A note typed less than half a second before opening the card is
            // saved first and shown on the card.
            scene.setNoteText("С экрана")
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByDescription("Как делать"))
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            waitUntil(clock, scene) { workoutActions.savedNotes.contains("row" to "С экрана") }
            waitUntil(clock, scene) { hasCardNote(scene, "С экрана") }
            assertEquals(1, workoutActions.noteCalls)

            // The note changed on the card is shown on the set screen, and the
            // old text from the set screen is not written over it.
            openCardNoteSheet(scene, clock)
            saveCardNote(scene, clock, "С карточки")
            waitUntil(clock, scene) { workoutActions.savedNotes.lastOrNull() == ("row" to "С карточки") }
            clock.settle(scene)
            assertTrue(hasCardNote(scene, "С карточки"))
            val calls = workoutActions.noteCalls
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Log, state.screen)
            assertEquals("С карточки", scene.noteFieldText())
            repeat(45) { clock.render(scene) }
            assertEquals(calls, workoutActions.noteCalls)
            assertEquals("С карточки", scene.noteFieldText())
            assertEquals("С карточки", workoutActions.notesFlow.value["row"])
        } finally {
            scene.closeFrames()
        }
    }
}
