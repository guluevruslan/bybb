package io.github.guluevruslan.bybb.ui.item

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.own.OwnDraft
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeExercises
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.appScene
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.fakeWorkout
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noNow
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.noWorkout
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.openLogScene
import io.github.guluevruslan.bybb.ui.testing.ownExercise
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.scrollUntilText
import io.github.guluevruslan.bybb.ui.testing.setTextFieldText
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ItemDefaultsAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun itemTextsFollowLocale() {
        val row = requireNotNull(Catalog.byId("row"))
        val yoga = requireNotNull(Catalog.byId("yoga"))
        withLocale(Locale.ENGLISH) {
            assertEquals(
                "Rest 1:30, step 2.5 kg",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT)) },
            )
            assertEquals(
                "No rest timer, step 2.5 kg",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT, restSeconds = 0)) },
            )
            assertEquals(
                "No rest timer",
                collectText { itemDetails(ItemDraft("pullup", ItemKind.REPS, restSeconds = 0)) },
            )
            assertEquals(
                "30 minutes",
                collectText { itemDetails(ItemDraft("yoga", ItemKind.ACTIVITY)) },
            )
            assertEquals("Back, barbell", collectText { catalogDetails(row, "", "en") })
            assertEquals("Activity, by time", collectText { catalogDetails(yoga, "", "en") })
            val own = ownExercise()
            val ownActivity = ownExercise(
                id = "own:2",
                name = "Breathing",
                section = CatalogSection.ACTIVITY,
                group = null,
            )
            assertEquals("Back, own", collectText { catalogDetails(own, "", "en") })
            assertEquals("Activity, own", collectText { catalogDetails(ownActivity, "", "en") })
        }
        withLocale(ru) {
            assertEquals(
                "Отдых 1:30, шаг 2,5 кг",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT)) },
            )
            assertEquals(
                "Без таймера отдыха, шаг 2,5 кг",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT, restSeconds = 0)) },
            )
            assertEquals(
                "Без таймера отдыха",
                collectText { itemDetails(ItemDraft("pullup", ItemKind.REPS, restSeconds = 0)) },
            )
            assertEquals(
                "30 минут",
                collectText { itemDetails(ItemDraft("yoga", ItemKind.ACTIVITY)) },
            )
            assertEquals("Спина, штанга", collectText { catalogDetails(row, "", "ru") })
            assertEquals("Занятие, по времени", collectText { catalogDetails(yoga, "", "ru") })
            val own = ownExercise()
            val ownActivity = ownExercise(
                id = "own:2",
                name = "Дыхание",
                section = CatalogSection.ACTIVITY,
                group = null,
            )
            assertEquals("Спина, своё", collectText { catalogDetails(own, "", "ru") })
            assertEquals("Занятие, своё", collectText { catalogDetails(ownActivity, "", "ru") })
            assertEquals(
                "Bent-over barbell row",
                collectText { catalogDetails(row, "row", "ru") },
            )
        }
    }

    @Test
    fun sheetRestTimerSwitchHidesShowsRestRowAndSavesZero() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 91, 2500, null, null)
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
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })
            val toggle = scene.nodeContaining("Таймер отдыха")
            assertTrue(toggle.text().contains("Запускается после каждого подхода"))
            clock.click(scene, toggle.center().x, toggle.center().y)
            clock.settle(scene)
            assertEquals(0, state.itemSheet.draft?.restSeconds)
            assertEquals(91, state.itemSheet.draft?.restBeforeOff)
            assertFalse(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })
            assertTrue(
                scene.nodeContaining("Таймер отдыха").text()
                    .contains("Можно отдыхать сколько угодно"),
            )

            val toggleOn = scene.nodeContaining("Таймер отдыха")
            clock.click(scene, toggleOn.center().x, toggleOn.center().y)
            clock.settle(scene)
            assertEquals(91, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:31, изменить" })

            val toggleOff = scene.nodeContaining("Таймер отдыха")
            clock.click(scene, toggleOff.center().x, toggleOff.center().y)
            clock.settle(scene)
            assertEquals(0, state.itemSheet.draft?.restSeconds)
            val save = scene.nodeByText("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.settle(scene)
            assertEquals(0, flow.value.single().items.single().restSeconds)
            assertNull(state.itemSheet.draft)
            assertTrue(scene.nodes().any { "Без таймера отдыха, шаг 2,5 кг" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun storedZeroRestOpensSheetWithTimerOffAndRestoresNinety() = withLocale(ru) {
        val item = ProgramItem("i-row", "row", 0, 2500, null, null)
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
            assertTrue(scene.nodes().any { "Без таймера отдыха, шаг 2,5 кг" in it.text() })

            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertEquals(0, state.itemSheet.draft?.restSeconds)
            assertNull(state.itemSheet.draft?.restBeforeOff)
            assertFalse(scene.nodes().any { it.text() == "Отдых между подходами" })
            val toggle = scene.nodeContaining("Таймер отдыха")
            assertTrue(toggle.text().contains("Можно отдыхать сколько угодно"))
            clock.click(scene, toggle.center().x, toggle.center().y)
            clock.settle(scene)
            assertEquals(90, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 1:30, изменить" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newExerciseFromNewProgramPickerAndCardUsesSettingsDefaults(): Unit = withLocale(ru) {
        val settings = AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8)
        val settingsFlow = MutableStateFlow(settings)
        val flow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(flow)
        val state = AppState().apply {
            openNewProgram()
            openPicker()
        }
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
                settings = settingsFlow,
            )
        }
        val expected = ItemDraft(
            exerciseId = "row",
            kind = ItemKind.WEIGHT,
            restSeconds = 120,
            stepGrams = 2500,
            ownStep = "3",
            prepSeconds = 8,
        )
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val add = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)

            state.back()
            clock.render(scene)
            state.openCard("row")
            clock.settle(scene)
            val cardAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, cardAdd.center().x, cardAdd.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newExerciseFromProgramPickerAndCardUsesSettingsDefaults(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(
            AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8),
        )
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
                settings = settingsFlow,
            )
        }
        val expected = ItemDraft(
            exerciseId = "row",
            kind = ItemKind.WEIGHT,
            restSeconds = 120,
            stepGrams = 2500,
            ownStep = "3",
            prepSeconds = 8,
        )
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
            val add = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)

            state.back()
            clock.render(scene)
            state.openCard("row")
            clock.settle(scene)
            val cardAdd = scene.nodeByText("Добавить в программу")
            clock.click(scene, cardAdd.center().x, cardAdd.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newExerciseFromWorkoutPickerAndCardUsesSettingsDefaults(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(
            AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8),
        )
        val workoutActions = FakeWorkoutActions().apply {
            workoutFlow.value = fakeWorkout("w1")
        }
        val state = AppState().apply {
            openWorkout("w1")
            openPicker()
        }
        val (scene, clock) = openLogScene(state, workoutActions, settings = settingsFlow)
        val expected = ItemDraft(
            exerciseId = "row",
            kind = ItemKind.WEIGHT,
            restSeconds = 120,
            stepGrams = 2500,
            ownStep = "3",
            prepSeconds = 8,
        )
        try {
            waitForContent(scene, clock)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertTrue(state.pickerForWorkout)

            scene.setTextFieldText("Найти упражнение", "Тяга штанги в наклоне")
            clock.settle(scene)
            val add = scene.nodeByDescription("Добавить: Тяга штанги в наклоне")
            clock.click(scene, add.center().x, add.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)

            state.back()
            clock.render(scene)
            state.openCard("row")
            clock.settle(scene)
            val cardAdd = scene.nodeByText("Добавить в тренировку")
            clock.click(scene, cardAdd.center().x, cardAdd.center().y)
            clock.settle(scene)
            assertEquals(expected, state.itemSheet.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun newOwnExerciseUsesSettingsDefaults(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(
            AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8),
        )
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow)
        val exercises = FakeExercises()
        val state = AppState()
        val clock = Clock()
        val scene = appScene(state, flow, actions, exercises, settingsFlow)
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            val addAction = scene.nodeByText("Упражнение или занятие")
            clock.click(scene, addAction.center().x, addAction.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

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
            assertEquals(
                ItemDraft(
                    exerciseId = id,
                    kind = ItemKind.WEIGHT,
                    restSeconds = 120,
                    stepGrams = 2500,
                    ownStep = "3",
                    prepSeconds = 8,
                ),
                state.itemSheet.draft,
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun existingExerciseKeepsStoredValuesAndSwitchUsesSettingsRest(): Unit = withLocale(ru) {
        val settingsFlow = MutableStateFlow(
            AppSettings(restSeconds = 120, weightStepGrams = 3000, prepSeconds = 8),
        )
        val item = ProgramItem("i-row", "row", 0, 2500, null, null)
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
                settings = settingsFlow,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertTrue(
                scene.nodes().any { "Без таймера отдыха, шаг 2,5 кг" in it.text() },
                "Existing exercise changed with the settings",
            )

            clock.click(scene, 82f, 285f)
            clock.settle(scene)
            assertEquals("row", state.itemSheet.draft?.exerciseId)
            assertEquals(0, state.itemSheet.draft?.restSeconds)
            assertEquals(2500, state.itemSheet.draft?.stepGrams)
            assertNull(state.itemSheet.draft?.ownStep)
            assertEquals(5, state.itemSheet.draft?.prepSeconds)

            val toggle = scene.nodeContaining("Таймер отдыха")
            clock.click(scene, toggle.center().x, toggle.center().y)
            clock.settle(scene)
            assertEquals(120, state.itemSheet.draft?.restSeconds)
            assertTrue(scene.nodes().any { it.description() == "Отдых 2:00, изменить" })
        } finally {
            scene.closeFrames()
        }
    }

    private fun collectText(content: @Composable () -> String): String {
        var result: String? = null
        val scene = testScene(width = 1, height = 1) {
            result = content()
        }
        try {
            scene.frame()
        } finally {
            scene.closeFrames()
        }
        return requireNotNull(result) { "Text was not composed" }
    }
}
