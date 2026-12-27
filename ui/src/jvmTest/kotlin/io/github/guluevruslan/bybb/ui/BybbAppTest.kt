package io.github.guluevruslan.bybb.ui

import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.TileBlue
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.hasColor
import io.github.guluevruslan.bybb.ui.testing.isBackgroundOnly
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noNow
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.noWorkout
import io.github.guluevruslan.bybb.ui.testing.program
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.saveStableScreenshot
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BybbAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun ownExercisesArrivingLateKeepContentHidden() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Ноги")))
        val ownFlow = MutableSharedFlow<List<CatalogExercise>>(replay = 1)
        val actions = FakeActions(flow)
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = AppState(),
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
            var image = clock.render(scene)
            repeat(3) { image = clock.render(scene) }
            assertTrue(
                isBackgroundOnly(image),
                "Expected only the background before the first own exercise list value",
            )

            ownFlow.tryEmit(emptyList())
            var sawContent = false
            repeat(20) {
                if (!isBackgroundOnly(clock.render(scene))) sawContent = true
            }
            assertTrue(sawContent, "Home did not appear after the own exercise list arrived")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun beforeFirstValueOnlyBackgroundIsShown() = withLocale(ru) {
        val flow = MutableSharedFlow<List<Program>>(replay = 1)
        val actions = FakeActions(MutableStateFlow(emptyList()))
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = AppState(),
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
            var image = clock.render(scene)
            repeat(3) { image = clock.render(scene) }
            assertTrue(
                isBackgroundOnly(image),
                "Expected only the background before the first program list value",
            )

            flow.tryEmit(emptyList())
            var sawContent = false
            repeat(20) {
                val next = clock.render(scene)
                if (!isBackgroundOnly(next)) sawContent = true
            }
            assertTrue(sawContent, "First launch card did not appear after the first value")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun firstLaunchCreateProgramOpensProgramAndBackReturnsHome() = withLocale(ru) {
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
            assertTrue(state.canGoBack)

            state.program.name = "  Ноги  "
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }

            assertEquals(1, actions.created.size)
            assertEquals("Ноги", actions.created.single().name)
            assertEquals(ProgramColor.MAIN.first(), actions.created.single().color)
            assertNull(actions.created.single().schedule)
            assertTrue(actions.created.single().items.isEmpty())
            assertEquals(AppScreen.Program, state.screen)
            assertTrue(state.canGoBack)
            assertEquals(listOf("Ноги"), flow.value.map { it.name })
            assertEquals(flow.value.single().id, state.programId)

            // Back from the program leads to Home.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.programId)
            assertFalse(state.canGoBack)

            val homeImage = clock.render(scene)
            assertTrue(
                homeImage.hasColor(TileBlue, 16..190, 80..420),
                "Created program tile is not visible on the home screen",
            )
            saveStableScreenshot("app-home-after-create-ru.png") { clock.renderSameTime(scene) }

            // The program card opens the program screen.
            clock.click(scene, 100f, 250f)
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertEquals("Ноги", flow.value.single().name)
        } finally {
            scene.closeFrames()
        }
    }
}
