package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramMenu
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.hasMessageBar
import io.github.guluevruslan.bybb.ui.testing.isBackgroundOnly
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noNow
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.noWorkout
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.runAction
import io.github.guluevruslan.bybb.ui.testing.saveStableScreenshot
import io.github.guluevruslan.bybb.ui.testing.screenshotItems
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.setTextFieldText
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.waitUntil
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.jetbrains.skia.Bitmap
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProgramFormAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun doubleTapCreatesProgramOnlyOnce() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { createGate = gate }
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
            state.program.name = "Ноги"
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertEquals(1, actions.createCalls, "Double tap called create more than once")
            assertEquals(AppScreen.NewProgram, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Program) break
            }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(1, actions.createCalls)
            assertEquals(listOf("Ноги"), flow.value.map { it.name })
            assertEquals(flow.value.single().id, state.programId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createFinishesNavigationWhenScreenIsRecreatedWhileWriting(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { createGate = gate }
        val state = AppState()
        val clock = Clock()
        val first = testScene(width = 390, height = 844, density = Density(1f)) {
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
        var saved: Any? = null
        try {
            waitForContent(first, clock)
            clock.click(first, 195f, 492f)
            clock.settle(first)
            state.program.name = "Ноги"
            clock.render(first)
            clock.click(first, 195f, 795f)
            assertEquals(1, actions.createCalls)
            assertEquals(AppScreen.NewProgram, state.screen)
            // The bundle the activity saves while the create write is in flight.
            saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
        } finally {
            first.closeFrames()
        }

        gate.complete(Unit)
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(listOf("Ноги"), actions.created.map { it.name })
        val createdId = flow.value.single().id
        assertEquals(createdId, state.programId)

        // The recreated activity restores the old bundle: the form is still there,
        // and a repeated tap on create opens the same program without a duplicate.
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.NewProgram, restored.screen)
        assertEquals("Ноги", restored.program.name)
        val secondClock = Clock()
        val second = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = restored,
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
            waitForContent(second, secondClock)
            repeat(5) { secondClock.render(second) }
            clickNode(second, secondClock, second.nodeByText("Создать программу"))
            waitUntil(secondClock, second) { restored.screen == AppScreen.Program }
            secondClock.settle(second)
            assertEquals(2, actions.createCalls)
            assertEquals(1, flow.value.toList().size)
            assertEquals(listOf("Ноги"), flow.value.map { it.name })
            assertEquals(createdId, restored.programId)
            assertEquals(1, actions.created.size)
            assertFalse(second.nodes().any { it.text() == "Создать программу" })
        } finally {
            second.closeFrames()
        }
    }

    @Test
    fun colorSheetOpenedDuringSaveDoesNotKeepTheForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { createGate = gate }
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
            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            assertEquals(1, actions.createCalls)
            assertEquals(AppScreen.NewProgram, state.screen)

            state.colorSheet = true
            clock.render(scene)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Program) break
            }
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(state.colorSheet)
            assertTrue(state.canGoBack)
            assertEquals(1, actions.createCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun leavingAndOpeningNewFormDuringSaveKeepsTheNewForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { createGate = gate }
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
            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            assertEquals(1, actions.createCalls)

            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Home, state.screen)
            state.openNewProgram()
            state.program.name = "Спина"
            clock.render(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            gate.complete(Unit)
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals("Спина", state.program.name)
            assertTrue(state.canGoBack)
            assertNull(state.programId)
            assertEquals(1, actions.createCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingCreateStaysOnFormWithDraftAndRestartableMessage() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow).apply { createError = IllegalStateException("Save failed") }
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
            state.program.name = "  Ноги  "
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            repeat(2) { clock.render(scene) }
            assertEquals(1, actions.createCalls)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals("  Ноги  ", state.program.name)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")

            // A new message restarts the three second timer.
            clock.click(scene, 195f, 795f)
            assertEquals(2, actions.createCalls)
            clock.render(scene, 1_000_000_000L)
            assertTrue(
                clock.render(scene, 1_500_000_000L).hasMessageBar(),
                "Message disappeared before three seconds after restart",
            )
            assertFalse(
                clock.render(scene, 2_000_000_000L).hasMessageBar(),
                "Message did not disappear after three seconds",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun messageScreenshot() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Ноги")))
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
            state.openMenu()
            clock.settle(scene)
            val feedback = scene.nodeByText("Обратная связь")
            clock.click(scene, feedback.center().x, feedback.center().y)
            clock.settle(scene)
            val write = scene.nodeByText("Написать письмо", prefix = true)
            clock.click(scene, write.center().x, write.center().y)
            clock.settle(scene)
            assertTrue(clock.renderSameTime(scene).hasMessageBar(), "Message is not shown")
            saveStableScreenshot("app-message-ru.png") { clock.renderSameTime(scene) }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createProgramWithChosenExercise() = withLocale(ru) {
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

            // Home -> create.
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            // Choose in the empty form.
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            // Plus at the row opens the sheet.
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            clock.render(scene)

            // Add to the program.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            // Done returns to the form.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals("Ноги", actions.created.single().name)
            assertEquals(
                listOf(ProgramItem("", "row", 90, 2500, null, null)),
                actions.created.single().items,
            )
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(flow.value.single().id, state.programId)
            assertTrue(state.program.items.isEmpty())

            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun itemOpenedInFormCanBeRemoved() = withLocale(ru) {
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

            // Home -> create -> Choose -> plus -> Add -> Done.
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            // Open the item in the form.
            clock.render(scene)
            val item = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, item.center().x, item.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            clock.render(scene)

            // Remove it.
            clock.click(scene, 195f, 800f)
            assertNull(state.itemSheet.draft)
            assertTrue(state.program.items.isEmpty())
            assertEquals(AppScreen.NewProgram, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramOrderDragsSavesAndKeepsAfterPickerAndRestore(): Unit = withLocale(ru) {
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
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            state.toggle(requireNotNull(Catalog.byId("squat")))
            state.saveSheet()
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("row", "squat"), state.program.items.map { it.exerciseId })

            state.program.name = "Ноги"
            clock.render(scene)
            val hint = "Потяните за значок, чтобы сменить порядок. " +
                "Нажмите на упражнение, чтобы настроить его."
            assertTrue(scene.nodes().any { it.text() == hint }, "The reorder hint is missing")
            assertTrue(scene.nodes().none { it.text() == "1" }, "Numbers are shown in the form")
            val beforeFigure = figurePixels(scene, clock)

            val handle = scene.nodes()
                .first { "Приседание со штангой: место 2 из 2" in it.description() }
            val start = handle.center()
            scene.sendPointerEvent(PointerEventType.Press, start)
            clock.render(scene)
            val end = Offset(start.x, start.y - 80f)
            scene.sendPointerEvent(PointerEventType.Move, end)
            clock.render(scene)
            scene.sendPointerEvent(PointerEventType.Release, end)
            clock.render(scene)
            clock.settle(scene)

            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })
            assertNull(state.itemSheet.draft, "Drag opened the item sheet")
            val afterFigure = figurePixels(scene, clock)
            assertTrue(
                beforeFigure != afterFigure,
                "The figure of the name card did not follow the new order",
            )

            state.openPicker()
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })

            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(listOf("squat", "row"), restored.program.items.map { it.exerciseId })

            val create = scene.nodeByText("Создать программу")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(1, actions.created.size)
            assertEquals(
                listOf("squat", "row"),
                actions.created.single().items.map { it.exerciseId },
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramScreenReaderActionsMoveExercises(): Unit = withLocale(ru) {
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
            state.openNewProgram()
            state.openPicker()
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            state.toggle(requireNotNull(Catalog.byId("squat")))
            state.saveSheet()
            state.back()
            clock.settle(scene)
            assertEquals(listOf("row", "squat"), state.program.items.map { it.exerciseId })

            val first = scene.nodes()
                .first { "Тяга штанги в наклоне: место 1 из 2" in it.description() }
            first.runAction("Переместить ниже")
            clock.render(scene)
            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })

            val movedDown = scene.nodes()
                .first { "Приседание со штангой: место 1 из 2" in it.description() }
            movedDown.runAction("Переместить ниже")
            clock.render(scene)
            assertEquals(listOf("row", "squat"), state.program.items.map { it.exerciseId })

            val movedUp = scene.nodes()
                .first { "Приседание со штангой: место 2 из 2" in it.description() }
            movedUp.runAction("Переместить выше")
            clock.render(scene)
            assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramTapOpensSheetAndHandleDoesNot(): Unit = withLocale(ru) {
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
            state.openNewProgram()
            state.openPicker()
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            state.toggle(requireNotNull(Catalog.byId("squat")))
            state.saveSheet()
            state.back()
            clock.settle(scene)

            val handle = scene.nodes()
                .first { "Тяга штанги в наклоне: место 1 из 2" in it.description() }
            clock.click(scene, handle.center().x, handle.center().y)
            clock.render(scene)
            assertNull(state.itemSheet.draft, "Tap on the handle opened the item")

            val row = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newProgramOneExerciseHasNoHandleAndNoHint(): Unit = withLocale(ru) {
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
            state.openNewProgram()
            state.openPicker()
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            state.back()
            clock.settle(scene)

            val hint = "Потяните за значок, чтобы сменить порядок. " +
                "Нажмите на упражнение, чтобы настроить его."
            assertTrue(scene.nodes().none { "место" in it.description() }, "A handle is shown")
            assertTrue(scene.nodes().none { it.text() == hint }, "The reorder hint is shown")

            val row = scene.nodeContaining("Тяга штанги в наклоне")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun pickerDoneDoubleTapDoesNotCreateProgram() = withLocale(ru) {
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
            state.program.name = "Ноги"
            state.toggle(requireNotNull(Catalog.byId("row")))
            state.saveSheet()
            clock.render(scene)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(actions.created.isEmpty(), "Double tap on Done created a program")

            clock.settle(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }
            assertEquals(1, actions.created.size)
            assertEquals("Ноги", actions.created.single().name)
            assertEquals(AppScreen.Program, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun addDoubleTapKeepsPickerOpen() = withLocale(ru) {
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
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertEquals(AppScreen.Picker, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingCreateKeepsItems() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow).apply { createError = IllegalStateException("Save failed") }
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
            state.openPicker()
            clock.render(scene)
            state.toggle(requireNotNull(Catalog.byId("row")))
            clock.render(scene)
            state.saveSheet()
            clock.render(scene)
            state.back()
            clock.render(scene)
            clock.settle(scene)
            state.program.name = "Ноги"
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            repeat(2) { clock.render(scene) }

            assertEquals(1, actions.createCalls)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun openProgramFromHomeAndChangeRest() = withLocale(ru) {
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
            assertEquals("id-Спина", state.programId)

            // Open the first item sheet.
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)

            // Rest 15 seconds more, then Save.
            clock.click(scene, 346f, 570f)
            clock.render(scene)
            assertEquals(100, state.itemSheet.draft?.restSeconds)
            clock.click(scene, 195f, 739f)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.changeCalls)
            assertNull(state.itemSheet.draft)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(100, flow.value.single().items.single().restSeconds)
            assertTrue(state.program.items.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun addItemFromProgramPicker() = withLocale(ru) {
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

            // Add action on the empty program opens the program picker.
            val addAction = scene.nodeByText("Упражнение или занятие")
            clock.click(scene, addAction.center().x, addAction.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.pickerForProgram)

            // Plus at the row opens a new sheet.
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            assertTrue(flow.value.single().items.isEmpty())

            // Add to the program from the picker sheet.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(1, actions.changeCalls)
            assertEquals(listOf("row"), flow.value.single().items.map { it.exerciseId })
            assertEquals(AppScreen.Picker, state.screen)

            // Done returns to the program.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            // Back in the picker also returns to the program.
            val addAgain = scene.nodeByText("Упражнение или занятие")
            clock.click(scene, addAgain.center().x, addAgain.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun removeItemFromPickerAndSheet() = withLocale(ru) {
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

            // Open the program picker from the add action under one item.
            val addAction = scene.nodeByText("Упражнение или занятие")
            clock.click(scene, addAction.center().x, addAction.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            // Tapping the chosen row's button removes it at once.
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val removeRow = scene.nodeByDescription("Убрать: Тяга штанги в наклоне")
            clock.click(scene, removeRow.center().x, removeRow.center().y)
            clock.settle(scene)
            assertEquals(1, actions.changeCalls)
            assertTrue(flow.value.single().items.isEmpty())
            assertNull(state.itemSheet.draft)
            assertEquals(AppScreen.Picker, state.screen)

            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            // Put the item back and remove it from its sheet.
            actions.replaceStored(listOf(program("Спина", items = listOf(item))))
            clock.render(scene)
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertFalse(state.itemSheet.isNew)
            clock.click(scene, 195f, 800f)
            repeat(10) { clock.render(scene) }

            assertEquals(2, actions.changeCalls)
            assertNull(state.itemSheet.draft)
            assertTrue(flow.value.single().items.isEmpty())
            assertEquals(AppScreen.Program, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun twoQuickChangesAreBothKept() = withLocale(ru) {
        val items = listOf(ProgramItem("i-squat", "squat", 90, 2500, null, null))
        val flow = MutableStateFlow(listOf(program("Спина", items = items)))
        val gate = CompletableDeferred<Unit>()
        // The delivered list stays stale while the writes run: a second change
        // must still see the result of the first one.
        val actions = FakeActions(flow).apply {
            changeGate = gate
            deferDelivery = true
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

            // First change: add row from the program picker while the writer is slow.
            val addAction = scene.nodeByText("Упражнение или занятие")
            clock.click(scene, addAction.center().x, addAction.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val addRow = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, addRow.center().x, addRow.center().y)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            clock.click(scene, 195f, 795f)
            repeat(3) { clock.render(scene) }
            assertEquals(1, actions.changeCalls)
            assertNull(state.itemSheet.draft)

            // Back to the program; the flow still shows the old items.
            clock.settle(scene)
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(listOf("squat"), flow.value.single().items.map { it.exerciseId })

            // Second change: remove squat while the first write is still running.
            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("squat", state.itemSheet.draft?.exerciseId)
            clock.click(scene, 195f, 800f)
            repeat(3) { clock.render(scene) }
            assertEquals(1, actions.changeCalls)
            assertNull(state.itemSheet.draft)

            // Let both writes finish.
            gate.complete(Unit)
            repeat(20) { clock.render(scene) }
            actions.deliverStored()
            repeat(10) { clock.render(scene) }

            assertEquals(2, actions.changeCalls)
            val saved = flow.value.single().items
            assertEquals(listOf("row"), saved.map { it.exerciseId })
            assertEquals(listOf("row"), actions.stored.single().items.map { it.exerciseId })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun copyOpensTheCopy() = withLocale(ru) {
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
            clock.click(scene, 377f, 34f)
            clock.settle(scene)
            assertEquals(ProgramMenu.MAIN, state.menu)

            clock.click(scene, 300f, 738f)
            repeat(20) { clock.render(scene) }

            assertEquals(1, actions.copyCalls)
            assertEquals("Спина, копия", actions.lastCopyName)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(ProgramMenu.NONE, state.menu)
            val copy = flow.value.first { it.name == "Спина, копия" }
            assertEquals(copy.id, state.programId)
            assertFalse(isBackgroundOnly(clock.render(scene)))
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun deleteProgramReturnsHome() = withLocale(ru) {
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

            clock.click(scene, 377f, 34f)
            clock.settle(scene)
            clock.click(scene, 300f, 793f)
            clock.settle(scene)
            assertEquals(ProgramMenu.ASK_DELETE, state.menu)

            clock.click(scene, 60f, 728f)
            repeat(20) { clock.render(scene) }

            assertEquals(1, actions.deleteCalls)
            assertTrue(flow.value.isEmpty())
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
            assertFalse(state.canGoBack)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingSaveShowsMessageAndStays() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 90, 2500, null, null)
        val flow = MutableStateFlow(listOf(program("Спина", items = listOf(item))))
        val actions = FakeActions(flow).apply { changeError = IllegalStateException("Save failed") }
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
            clock.click(scene, 346f, 570f)
            clock.render(scene)
            clock.click(scene, 195f, 739f)
            repeat(3) { clock.render(scene) }

            assertEquals(1, actions.changeCalls)
            assertEquals(AppScreen.Program, state.screen)
            assertNull(state.itemSheet.draft)
            assertEquals(90, flow.value.single().items.single().restSeconds)
            assertTrue(
                clock.render(scene).hasMessageBar(),
                "Could not save the changes message is not shown",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun copyWaitsForDelayedFlowAndLeavesWhenSeenGone() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply { deferCopyEmit = true }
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
            clock.click(scene, 377f, 34f)
            clock.settle(scene)
            clock.click(scene, 300f, 738f)
            repeat(30) { clock.render(scene) }

            val copyId = state.programId
            assertNotNull(copyId)
            assertTrue(copyId.startsWith("copy-"))
            assertEquals(AppScreen.Program, state.screen)
            assertTrue(
                isBackgroundOnly(clock.render(scene)),
                "The program is not in the flow yet, only the background is expected",
            )

            // Later the flow catches up with the copy.
            assertNotNull(actions.pendingCopyProgram)
            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(copyId, state.programId)
            assertFalse(isBackgroundOnly(clock.render(scene)))

            // Once seen, another list value without it throws the user out.
            actions.replaceStored(actions.stored.filterNot { it.id == copyId })
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun copyStaysThroughListsWithoutItBeforeItAppears() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply { deferCopyEmit = true }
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
            clock.click(scene, 377f, 34f)
            clock.settle(scene)
            clock.click(scene, 300f, 738f)
            repeat(10) { clock.render(scene) }
            val copyId = assertNotNull(state.programId)
            assertTrue(copyId.startsWith("copy-"))
            assertEquals(AppScreen.Program, state.screen)

            // Two list values without the copy arrive before the flow catches up.
            val original = flow.value
            flow.value = original + program("Другая")
            flow.value = original
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(copyId, state.programId)
            assertTrue(isBackgroundOnly(clock.render(scene)))

            // The copy appears in the flow.
            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(isBackgroundOnly(clock.render(scene)))

            // After it was seen, a list without it leads to Home.
            actions.replaceStored(actions.stored.filterNot { it.id == copyId })
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createStaysThroughListsWithoutItBeforeItAppears() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow).apply { deferCreateEmit = true }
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
            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(10) { clock.render(scene) }
            val created = assertNotNull(actions.pendingCreateProgram)
            assertEquals(created.id, state.programId)
            assertEquals(AppScreen.Program, state.screen)

            // Two list values without the new program arrive before the flow catches up.
            flow.value = listOf(program("Другая"))
            flow.value = emptyList()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(created.id, state.programId)
            assertTrue(isBackgroundOnly(clock.render(scene)))

            // The new program appears in the flow.
            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(isBackgroundOnly(clock.render(scene)))

            // After it was seen, a list without it leads to Home.
            actions.replaceStored(emptyList())
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createWaitsForDelayedFlow() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow).apply { deferCreateEmit = true }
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
            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(30) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals(AppScreen.Program, state.screen)
            val created = assertNotNull(actions.pendingCreateProgram)
            assertEquals(created.id, state.programId)
            assertTrue(
                isBackgroundOnly(clock.render(scene)),
                "The new program is not in the flow yet, only the background is expected",
            )

            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertFalse(isBackgroundOnly(clock.render(scene)))
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun appPickerSheetRu() = screenshots("app-picker-sheet-ru") {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                openPicker()
                toggle(requireNotNull(Catalog.byId("row")))
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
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
    fun appPickerSheetEn() = screenshots(
        name = "app-picker-sheet-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                openPicker()
                toggle(requireNotNull(Catalog.byId("row")))
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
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
    fun appFormItemsRu() = screenshots("app-form-items-ru") {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                program.name = "Ноги дома"
                for (id in listOf("row", "plank", "yoga")) {
                    toggle(requireNotNull(Catalog.byId(id)))
                    saveSheet()
                }
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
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
    fun appFormItemsEn() = screenshots(
        name = "app-form-items-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                program.name = "Legs at home"
                for (id in listOf("row", "plank", "yoga")) {
                    toggle(requireNotNull(Catalog.byId(id)))
                    saveSheet()
                }
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        val actions = remember { FakeActions(flow) }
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
    fun appProgramRu() = screenshots("app-program-ru") {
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
    fun appProgramMenuRu() = screenshots("app-program-menu-ru") {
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
                openProgramMenu()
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
    fun appProgramEn() = screenshots(
        name = "app-program-en",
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

    private fun figurePixels(scene: ImageComposeScene, clock: Clock): List<Int> {
        val bounds = scene.nodeByDescription("Название программы").boundsInRoot
        val image = clock.render(scene)
        val x0 = (bounds.right + 10f).toInt().coerceIn(0, image.width - 1)
        val x1 = (bounds.right + 120f).toInt().coerceIn(0, image.width - 1)
        val y0 = (bounds.center.y - 40f).toInt().coerceIn(0, image.height - 1)
        val y1 = (bounds.center.y + 40f).toInt().coerceIn(0, image.height - 1)
        return Bitmap.makeFromImage(image).use { bitmap ->
            buildList {
                for (y in y0..y1) {
                    for (x in x0..x1) {
                        add(bitmap.getColor(x, y))
                    }
                }
            }
        }
    }
}
