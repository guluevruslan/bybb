package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.hasMessageBar
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noNow
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.noWorkout
import io.github.guluevruslan.bybb.ui.testing.nodeContaining
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScheduleAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun scheduleFromProgramScreenIsSavedAndShown() = withLocale(ru) {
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

            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            assertTrue(state.scheduleForProgram)
            assertTrue(scene.nodes().any { it.text() == "Для программы «Спина»" })

            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            assertEquals(ScheduleMode.EVERY, state.scheduleEdit.draft.mode)

            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }

            val expected = ScheduleDraft(mode = ScheduleMode.EVERY).toSchedule()
            assertEquals(1, actions.scheduleCalls)
            assertEquals("id-Спина", actions.schedules.single().first)
            assertEquals(expected, actions.schedules.single().second)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(expected, flow.value.single().schedule)
            assertTrue(scene.nodes().any { "Каждые 3 дня" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun lateProgramListStillShowsSavedSchedule() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply { deferScheduleDelivery = true }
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
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }

            val expected = ScheduleDraft(mode = ScheduleMode.EVERY).toSchedule()
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(1, actions.scheduleCalls)
            assertEquals(expected, actions.stored.single().schedule)
            assertNull(flow.value.single().schedule)

            actions.deliverStored()
            repeat(10) { clock.render(scene) }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(expected, flow.value.single().schedule)
            assertTrue(scene.nodes().any { "Каждые 3 дня" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun scheduleBackWithoutSavingChangesNothing() = withLocale(ru) {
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
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            assertEquals(ScheduleMode.EVERY, state.scheduleEdit.draft.mode)

            clock.click(scene, 15f, 34f)
            clock.settle(scene)

            assertEquals(AppScreen.Program, state.screen)
            assertEquals(0, actions.scheduleCalls)
            assertNull(flow.value.single().schedule)
            assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
            assertTrue(scene.nodes().any { "Не задано" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun noScheduleSavesNull() = withLocale(ru) {
        val current = ScheduleDraft(mode = ScheduleMode.EVERY).toSchedule()
        val flow = MutableStateFlow(listOf(program("Спина").copy(schedule = current)))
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
            val row = scene.nodeContaining("Каждые 3 дня")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Каждые 3 дня" })

            val none = scene.nodeContaining("Без расписания")
            clock.click(scene, none.center().x, none.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.scheduleCalls)
            assertNull(actions.schedules.single().second)
            assertEquals(AppScreen.Program, state.screen)
            assertNull(flow.value.single().schedule)
            assertTrue(scene.nodes().any { "Не задано" in it.text() })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun formKeepsScheduleAfterPickerAndPassesItToCreate() = withLocale(ru) {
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
            state.program.name = "Ноги дома"
            clock.render(scene)

            val placeholder = scene.nodeContaining("По желанию: дни, время, напоминания")
            clock.click(scene, placeholder.center().x, placeholder.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Для программы «Ноги дома»" })
            assertTrue(scene.nodes().any { it.text() == "Новая программа" })

            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            val expected = assertNotNull(ScheduleDraft(mode = ScheduleMode.EVERY).toSchedule())
            assertEquals(ScheduleDraft(mode = ScheduleMode.EVERY), state.program.schedule)
            scene.nodeContaining("Каждые 3 дня")

            val choose = scene.nodeContaining("Выбрать")
            clock.click(scene, choose.center().x, choose.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            clock.click(scene, 15f, 34f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(ScheduleDraft(mode = ScheduleMode.EVERY), state.program.schedule)
            scene.nodeContaining("Каждые 3 дня")

            state.program.name = "Ноги"
            clock.render(scene)
            val create = scene.nodeContaining("Создать программу")
            clock.click(scene, create.center().x, create.center().y)
            repeat(10) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals("Ноги", actions.created.single().name)
            assertEquals(expected, actions.created.single().schedule)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(expected, flow.value.single().schedule)
            clock.settle(scene)

            val row = scene.nodeContaining("Каждые 3 дня")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            assertEquals(expected.toDraft(), state.scheduleEdit.draft)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingScheduleSaveShowsMessageAndStays() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val actions = FakeActions(flow).apply {
            scheduleError = IllegalStateException("Save failed")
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
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            repeat(3) { clock.render(scene) }

            assertEquals(1, actions.scheduleCalls)
            assertEquals(AppScreen.Schedule, state.screen)
            assertEquals(ScheduleMode.EVERY, state.scheduleEdit.draft.mode)
            assertNull(flow.value.single().schedule)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun doubleTapOnScheduleSaveWritesOnce() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { scheduleGate = gate }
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
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            clock.click(scene, save.center().x, save.center().y)
            assertEquals(1, actions.scheduleCalls)
            assertEquals(AppScreen.Schedule, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Program) break
            }
            assertEquals(AppScreen.Program, state.screen)
            assertEquals(1, actions.scheduleCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun staleScheduleSaveDoesNotCloseAnotherSchedule() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Спина")))
        val gate = CompletableDeferred<Unit>()
        val actions = FakeActions(flow).apply { scheduleGate = gate }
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
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            val every = scene.nodeContaining("Раз в несколько дней")
            clock.click(scene, every.center().x, every.center().y)
            clock.render(scene)
            val save = scene.nodeContaining("Сохранить")
            clock.click(scene, save.center().x, save.center().y)
            assertEquals(1, actions.scheduleCalls)
            assertEquals(AppScreen.Schedule, state.screen)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            val reopened = scene.nodeContaining("Не задано")
            clock.click(scene, reopened.center().x, reopened.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)
            val secondEdit = state.scheduleEdit.draft
            val secondToken = state.scheduleEdit.id

            gate.complete(Unit)
            repeat(20) { clock.render(scene) }

            assertEquals(AppScreen.Schedule, state.screen)
            assertEquals(secondToken, state.scheduleEdit.id)
            assertEquals(secondEdit, state.scheduleEdit.draft)
            assertEquals(1, actions.scheduleCalls)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programDeletedWhileScheduleOpenLeadsHome() = withLocale(ru) {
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
            val row = scene.nodeContaining("Не задано")
            clock.click(scene, row.center().x, row.center().y)
            clock.settle(scene)
            assertEquals(AppScreen.Schedule, state.screen)

            actions.replaceStored(emptyList())
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
            assertFalse(state.canGoBack)
            assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
        } finally {
            scene.closeFrames()
        }
    }
}
