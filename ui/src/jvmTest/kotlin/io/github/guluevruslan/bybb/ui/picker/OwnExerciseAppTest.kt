package io.github.guluevruslan.bybb.ui.picker

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.own.OwnDraft
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeExercises
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.appScene
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.hasMessageBar
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noNow
import io.github.guluevruslan.bybb.ui.testing.noWorkout
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.ownExercise
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.scrollUntilText
import io.github.guluevruslan.bybb.ui.testing.setTextFieldText
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.withLocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

class OwnExerciseAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun ownExerciseIsCreatedWithTheHeadingNameField(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)

            scene.setTextFieldText("Название", "Жим ногами")
            clock.render(scene)
            assertEquals("Жим ногами", state.own.name)
            val group = scene.nodeByText("Ноги")
            clock.click(scene, group.center().x, group.center().y)
            clock.render(scene)
            assertEquals(MuscleGroup.LEGS, state.own.group)

            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(1, exercises.createCalls)
            assertEquals("Жим ногами", exercises.created.single().name)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createExerciseFromNewProgramIsOfferedAndStoredInProgram() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            val createOwn = scene.scrollUntilText(clock, "Создать своё упражнение")
            clock.click(scene, createOwn.center().x, createOwn.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertEquals(OwnDraft(), state.own)

            val move = scene.nodeByDescription("Подтягивания")
            clock.click(scene, move.center().x, move.center().y)
            clock.render(scene)
            state.own = state.own.copy(name = "  Тяга гантели  ")
            clock.render(scene)
            val group = scene.nodeByText("Спина")
            clock.click(scene, group.center().x, group.center().y)
            clock.render(scene)
            val kind = scene.nodeByText("Только повторы")
            clock.click(scene, kind.center().x, kind.center().y)
            clock.render(scene)
            assertEquals("pullup", state.own.move)
            assertEquals(MuscleGroup.BACK, state.own.group)
            assertEquals(SetKind.REPS, state.own.kind)

            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, exercises.createCalls)
            val created = exercises.created.single()
            assertEquals("Тяга гантели", created.name)
            clock.settle(scene)
            assertEquals(CatalogSection.EXERCISE, created.section)
            assertEquals(MuscleGroup.BACK, created.group)
            assertEquals(SetKind.REPS, created.kind)
            assertEquals("pullup", created.move)
            assertEquals(ProgramColor.MAIN.first(), created.color)
            val id = assertNotNull(exercises.lastId)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals("", state.query)
            assertEquals(PickerGroup.ALL, state.group)
            assertEquals(CatalogSection.EXERCISE, state.section)
            assertEquals(id, state.itemSheet.draft?.exerciseId)
            assertEquals(ItemKind.REPS, state.itemSheet.draft?.kind)
            assertTrue(state.itemSheet.isNew)
            assertEquals(OwnDraft(), state.own)

            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(listOf(id), state.program.items.map { it.exerciseId })

            val done = scene.nodeByText("Готово, выбрано:", prefix = true)
            clock.click(scene, done.center().x, done.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(scene.nodes().any { "Тяга гантели" in it.text() })

            state.program.name = "Ноги"
            clock.render(scene)
            val createProgram = scene.nodeByText("Создать программу")
            clock.click(scene, createProgram.center().x, createProgram.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(1, actions.created.size)
            assertEquals(listOf(id), actions.created.single().items.map { it.exerciseId })
            assertEquals(AppScreen.Program, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createExerciseFromProgramPickerStoresItemInProgram() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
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

            val createOwn = scene.scrollUntilText(clock, "Создать своё упражнение")
            clock.click(scene, createOwn.center().x, createOwn.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            state.own = OwnDraft(name = "Тяга гантели", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            clock.settle(scene)

            val id = assertNotNull(exercises.lastId)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(id, state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(1, actions.changeCalls)
            assertEquals(listOf(id), flow.value.single().items.map { it.exerciseId })
            assertEquals(AppScreen.Picker, state.screen)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun createActivityFromPicker() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            val choose = scene.nodeByText("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            val activities = scene.nodeByText("Занятия")
            clock.click(scene, activities.center().x, activities.center().y)
            clock.settle(scene)

            val createOwn = scene.scrollUntilText(clock, "Создать своё занятие")
            clock.click(scene, createOwn.center().x, createOwn.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertTrue(state.own.activity)
            assertFalse(scene.nodes().any { it.text() == "Группа мышц" })
            assertTrue(scene.nodes().any { it.text() == "Создать занятие" })

            state.own = state.own.copy(name = "Растяжка")
            clock.render(scene)
            val move = scene.nodeByDescription("Эллипс")
            clock.click(scene, move.center().x, move.center().y)
            clock.render(scene)
            val create = scene.nodeByText("Создать занятие")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            clock.settle(scene)

            assertEquals(1, exercises.createCalls)
            val created = exercises.created.single()
            assertEquals("Растяжка", created.name)
            assertEquals(CatalogSection.ACTIVITY, created.section)
            assertNull(created.group)
            assertEquals(SetKind.TIME, created.kind)
            assertEquals("elliptical", created.move)
            val id = assertNotNull(exercises.lastId)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(CatalogSection.ACTIVITY, state.section)
            assertEquals(ItemKind.ACTIVITY, state.itemSheet.draft?.kind)
            assertTrue(state.itemSheet.isNew)
            val add = scene.nodeByText("Добавить в программу")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals(listOf(id), state.program.items.map { it.exerciseId })
            assertEquals(ItemKind.ACTIVITY, state.program.items.single().kind)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateLibraryShowsTheSheetAndCancelKeepsExerciseListedFirst() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises().apply { deferEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            state.own = OwnDraft(name = "Тяга", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }

            val id = assertNotNull(exercises.lastId)
            assertEquals(1, exercises.createCalls)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(id, state.itemSheet.draft?.exerciseId)
            assertFalse(
                scene.nodes().any { it.text() == "Добавить в программу" },
                "The sheet was shown before the library had the exercise",
            )

            exercises.deliver()
            var shown = false
            repeat(20) {
                clock.render(scene)
                if (scene.nodes().any { it.text() == "Добавить в программу" }) shown = true
            }
            assertTrue(shown, "The sheet did not appear when the library delivered the exercise")

            val scrim = scene.nodeByDescription("Закрыть")
            val sheetTop = scene.nodes().first {
                SemanticsProperties.VerticalScrollAxisRange in it.config &&
                    it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f
            }.boundsInRoot.top
            val scrimCenter = scrim.center()
            clock.click(scene, scrimCenter.x, sheetTop - 8f)
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.program.items.isEmpty())

            val ownRow = scene.nodeContaining("Тяга Спина, своё")
            val firstBuiltIn = scene.nodeContaining("Подтягивания")
            assertTrue(
                ownRow.center().y < firstBuiltIn.center().y,
                "The own exercise is not first in the list",
            )
            assertTrue(scene.nodes().any { it.description() == "Добавить: Тяга" })
            assertFalse(scene.nodes().any { it.description() == "Убрать: Тяга" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun backWorksWhileTheSheetWaitsForTheLibrary() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises().apply { deferEmit = true }
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            state.own = OwnDraft(name = "Тяга", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(5) { clock.render(scene) }
            assertNotNull(state.itemSheet.draft)
            assertEquals(AppScreen.Picker, state.screen)

            state.back()
            clock.settle(scene)
            assertNull(state.itemSheet.draft)
            assertEquals(AppScreen.Picker, state.screen)

            exercises.deliver()
            repeat(10) { clock.render(scene) }
            assertTrue(scene.nodes().any { it.text() == "Тяга Спина, своё" })
            assertTrue(scene.nodes().any { it.description() == "Добавить: Тяга" })
            assertTrue(state.program.items.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingCreateExerciseShowsMessageAndKeepsForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises().apply { createError = IllegalStateException("Save failed") }
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            state.own = OwnDraft(name = "Тяга", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(3) { clock.render(scene) }

            assertEquals(1, exercises.createCalls)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertEquals("Тяга", state.own.name)
            assertNull(state.itemSheet.draft)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
            assertTrue(scene.nodes().any { it.text() == "Не удалось сохранить упражнение" })

            // The activity variant has its own message.
            state.own = OwnDraft(activity = true, name = "Растяжка")
            clock.render(scene)
            val createActivity = scene.nodeByText("Создать занятие")
            clock.click(scene, createActivity.center().x, createActivity.center().y)
            repeat(3) { clock.render(scene) }
            assertEquals(2, exercises.createCalls)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Не удалось сохранить занятие" })

            // The form stays editable and the save can be repeated.
            exercises.createError = null
            clock.render(scene)
            val retry = scene.nodeByText("Создать занятие")
            clock.click(scene, retry.center().x, retry.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(3, exercises.createCalls)
            assertEquals(AppScreen.Picker, state.screen)
            assertNotNull(state.itemSheet.draft)
            Unit
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnCreateExerciseCreatesOne() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val gate = CompletableDeferred<Unit>()
        val exercises = FakeExercises().apply { createGate = gate }
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            state.own = OwnDraft(name = "Тяга", group = MuscleGroup.BACK)
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            clock.click(scene, create.center().x, create.center().y)
            assertEquals(1, exercises.createCalls, "Double tap created more than one exercise")
            assertEquals(AppScreen.OwnExercise, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Picker) break
            }
            assertEquals(1, exercises.createCalls)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(exercises.lastId, state.itemSheet.draft?.exerciseId)
            assertTrue(state.itemSheet.isNew)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ownFormIsEmptyAtTheSecondOpening() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            state.openOwn()
            clock.settle(scene)
            assertEquals(OwnDraft(), state.own)
            state.own = OwnDraft(
                name = "Черновик",
                move = "row",
                group = MuscleGroup.BACK,
                kind = SetKind.TIME,
                color = ProgramColor.MAIN[3],
            )
            clock.render(scene)
            assertFalse(scene.nodes().any { it.text() == "Название упражнения" })

            val back = scene.nodeByText("Упражнения")
            clock.click(scene, back.center().x, back.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(OwnDraft(), state.own)

            state.openOwn()
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertEquals(OwnDraft(), state.own)
            assertTrue(scene.nodes().any { it.text() == "Название упражнения" })
            assertFalse(scene.nodes().any { it.text() == "Черновик" })
            assertTrue(scene.nodes().any { it.text() == "Создать упражнение" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ownExerciseFromChosenMuscleGroupPresetsAndCreatesWithChangedGroup(): Unit = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises)
        try {
            waitForContent(scene, clock)
            state.openNewProgram()
            clock.settle(scene)
            state.openPicker()
            clock.settle(scene)
            val chest = scene.nodes().first { it.text() == "Грудь" }
            clock.click(scene, chest.center().x, chest.center().y)
            clock.settle(scene)
            assertEquals(PickerGroup.CHEST, state.group)
            val createOwn = scene.scrollUntilText(clock, "Создать своё упражнение")
            clock.click(scene, createOwn.center().x, createOwn.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.OwnExercise, state.screen)
            assertEquals(OwnDraft(group = MuscleGroup.CHEST), state.own)
            val selectedChest = scene.nodes().first {
                it.text() == "Грудь" &&
                    it.config.valueOrNull(SemanticsProperties.Selected) == true
            }
            assertTrue(selectedChest.boundsInRoot.width > 0f)
            val legs = scene.nodeByText("Ноги")
            clock.click(scene, legs.center().x, legs.center().y)
            clock.settle(scene)
            assertEquals(MuscleGroup.LEGS, state.own.group)
            scene.setTextFieldText("Название", "Жим ногами")
            clock.render(scene)
            val create = scene.nodeByText("Создать упражнение")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }
            assertEquals(1, exercises.createCalls)
            val created = exercises.created.single()
            assertEquals("Жим ногами", created.name)
            assertEquals(MuscleGroup.LEGS, created.group)
        } finally {
            scene.closeFrames()
        }
    }

    private fun ownPickerScene(
        own: List<CatalogExercise>,
        query: String = "",
        section: CatalogSection = CatalogSection.EXERCISE,
    ): Pair<ImageComposeScene, AppState> {
        val state = AppState().apply {
            openNewProgram()
            openPicker()
            this.query = query
            this.section = section
        }
        val flow = MutableStateFlow(emptyList<Program>())
        val ownFlow = MutableStateFlow(own)
        val actions = FakeActions(flow)
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = ownFlow,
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
        waitForContent(scene, clock)
        return scene to state
    }

    @Test
    fun ownExerciseListedSearchedAddedAndShownOnProgramAndCard() = withLocale(ru) {
        val own = ownExercise()
        val activity = ownExercise(id = "own:2", name = "Дыхание", section = CatalogSection.ACTIVITY, group = null)
        val allOwn = listOf(own, activity)

        val (ruScene, _) = ownPickerScene(allOwn)
        try {
            assertTrue(ruScene.nodes().any { it.text() == "Своя тяга Спина, своё" })
        } finally {
            ruScene.closeFrames()
        }
        val (ruSearch, _) = ownPickerScene(allOwn, query = "своя")
        try {
            assertTrue(ruSearch.nodes().any { it.text() == "Своя тяга Спина, своё" })
        } finally {
            ruSearch.closeFrames()
        }
        val (ruTypoLayout, _) = ownPickerScene(allOwn, query = "тяга")
        try {
            assertTrue(ruTypoLayout.nodes().any { it.text() == "Своя тяга Спина, своё" })
        } finally {
            ruTypoLayout.closeFrames()
        }
        val (ruActivity, _) = ownPickerScene(allOwn, section = CatalogSection.ACTIVITY)
        try {
            assertTrue(ruActivity.nodes().any { it.text() == "Дыхание Занятие, своё" })
        } finally {
            ruActivity.closeFrames()
        }

        val flow = MutableStateFlow(emptyList<Program>())
        val ownFlow = MutableStateFlow(allOwn)
        val actions = FakeActions(flow)
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = ownFlow,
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

            state.openCard(own.id)
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Своя тяга" })
            assertTrue(scene.nodes().any { it.text() == "Спина" })
            assertFalse(scene.nodes().any { it.text() == "1." })
            assertFalse(scene.nodes().any { it.text() == "Штанга" })
            state.back()
            clock.settle(scene)

            state.toggle(own)
            clock.settle(scene)
            assertFalse(scene.nodes().any { it.text() == "Как делать" })
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(listOf(own.id), state.program.items.map { it.exerciseId })
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(scene.nodes().any { "Своя тяга" in it.text() })

            state.program.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }
            assertEquals(listOf(own.id), actions.created.single().items.map { it.exerciseId })
            assertEquals(AppScreen.Program, state.screen)
            assertTrue(scene.nodes().any { "Своя тяга" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun unknownCardIdShowsNothingUntilTheLibraryDeliversIt() = withLocale(ru) {
        val own = ownExercise()
        val flow = MutableStateFlow(emptyList<Program>())
        val ownFlow = MutableStateFlow(emptyList<CatalogExercise>())
        val actions = FakeActions(flow)
        val state = AppState().apply {
            openNewProgram()
            openPicker()
            openCard(own.id)
        }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = ownFlow,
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
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Card, state.screen)
            assertFalse(scene.nodes().any { "Своя тяга" in it.text() })

            ownFlow.value = listOf(own)
            var shown = false
            repeat(20) {
                clock.render(scene)
                if (scene.nodes().any { it.text() == "Своя тяга" }) shown = true
            }
            assertTrue(shown, "The card did not appear when the own exercise arrived")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun ownExerciseFoundAndShownInEnglishInterface() = withLocale(Locale.ENGLISH) {
        val own = ownExercise(name = "My cable row")
        val activity = ownExercise(id = "own:2", name = "Breathing", section = CatalogSection.ACTIVITY, group = null)
        val allOwn = listOf(own, activity)

        val (list, _) = ownPickerScene(allOwn)
        try {
            assertTrue(list.nodes().any { it.text() == "My cable row Back, own" })
        } finally {
            list.closeFrames()
        }
        val (search, _) = ownPickerScene(allOwn, query = "cable")
        try {
            assertTrue(search.nodes().any { it.text() == "My cable row Back, own" })
        } finally {
            search.closeFrames()
        }
        val (activitySearch, _) = ownPickerScene(allOwn, query = "breathing")
        try {
            assertTrue(activitySearch.nodes().any { it.text() == "Breathing Activity, own" })
        } finally {
            activitySearch.closeFrames()
        }
        val (activities, _) = ownPickerScene(allOwn, section = CatalogSection.ACTIVITY)
        try {
            assertTrue(activities.nodes().any { it.text() == "Breathing Activity, own" })
        } finally {
            activities.closeFrames()
        }
    }
}
