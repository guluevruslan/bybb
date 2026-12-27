package io.github.guluevruslan.bybb.ui.card

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.BestSet
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class CardBestSetTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 17)

    private fun weight(day: Int, month: Int, weightGrams: Int, reps: Int = 10) = BestSet(
        workoutId = "w-$month-$day",
        date = LocalDate(2026, month, day),
        values = SetValues(weightGrams = weightGrams, reps = reps),
    )

    private val programs = MutableStateFlow(emptyList<Program>())
    private val ownExercises = MutableStateFlow(emptyList<CatalogExercise>())
    private val workout = MutableStateFlow<Workout?>(null)
    private val notes = MutableStateFlow<Map<String, String>>(emptyMap())

    private object NoActions : ProgramActions {
        override suspend fun create(new: NewProgram): String = error("Not used")
        override suspend fun changeItems(id: String, change: (List<ProgramItem>) -> List<ProgramItem>) =
            error("Not used")
        override suspend fun change(
            id: String,
            name: String,
            color: ProgramColor,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) = error("Not used")
        override suspend fun setFigure(id: String, figure: String?) = Unit
        override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) = Unit
        override suspend fun setSchedule(id: String, schedule: Schedule?) = error("Not used")
        override suspend fun copy(id: String, name: String): String = error("Not used")
        override suspend fun delete(id: String) = error("Not used")
        override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) =
            error("Not used")
        override suspend fun restoreDay(programId: String, day: LocalDate) = error("Not used")
    }

    private object NoWorkoutActions : WorkoutActions {
        override suspend fun start(programId: String): String = error("Not used")
        override suspend fun finish(id: String) = error("Not used")
        override suspend fun cancel(id: String) = error("Not used")
        override suspend fun logSet(itemId: String, kind: SetKind, values: SetValues, warmUp: Boolean): String =
            error("Not used")
        override suspend fun correctSet(setId: String, kind: SetKind, values: SetValues, warmUp: Boolean) =
            error("Not used")
        override suspend fun deleteSet(setId: String) = error("Not used")
        override suspend fun setDone(itemId: String, done: Boolean) = error("Not used")
        override suspend fun extendRest(workoutId: String) = error("Not used")
        override suspend fun skipRest(workoutId: String) = error("Not used")
        override suspend fun startTimer(itemId: String, goalSeconds: Int, meters: Int?, warmUp: Boolean) =
            error("Not used")
        override suspend fun skipTimerPrep(itemId: String) = error("Not used")
        override suspend fun cancelTimer(itemId: String) = error("Not used")
        override suspend fun stopTimer(itemId: String): WorkoutSet? = error("Not used")
        override suspend fun setPrep(itemId: String, seconds: Int) = error("Not used")
        override suspend fun setExerciseNote(exerciseId: String, note: String) = error("Not used")
        override suspend fun startActivity(itemId: String) = error("Not used")
        override suspend fun pauseActivity(itemId: String) = error("Not used")
        override suspend fun addActivityMinutes(itemId: String, minutes: Int) = error("Not used")
        override suspend fun logActivity(itemId: String): WorkoutSet? = error("Not used")
        override suspend fun setStart(workoutId: String, at: Instant) = error("Not used")
        override suspend fun addItem(
            workoutId: String,
            exerciseId: String,
            restSeconds: Int?,
            weightStepGrams: Int?,
            prepSeconds: Int?,
            plannedMinutes: Int?,
        ): String = error("Not used")
        override suspend fun removeItem(itemId: String) = error("Not used")
        override suspend fun moveItem(itemId: String, toIndex: Int) = error("Not used")
        override suspend fun setNote(workoutId: String, note: String) = error("Not used")
        override suspend fun deleteFinished(id: String) = error("Not used")
        override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) = error("Not used")
        override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String =
            error("Not used")
        override suspend fun addFinishedSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String = error("Not used")
        override suspend fun correctFinishedSet(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ) = error("Not used")
        override suspend fun setFinishedActivity(itemId: String, seconds: Int) = error("Not used")
        override suspend fun deleteFinishedSet(setId: String): Boolean = error("Not used")
    }

    private class Clock {
        var time = 0L
            private set

        fun render(scene: ImageComposeScene) {
            time += 16_000_000L
            scene.frame(time)
        }

        fun renderFrames(scene: ImageComposeScene, count: Int = 6) {
            repeat(count) { render(scene) }
        }
    }

    private fun scene(
        state: AppState,
        bestSets: (String) -> Flow<List<BestSet>>,
    ): ImageComposeScene = testScene(width = 390, height = 844, density = Density(1f)) {
        BybbApp(
            state = state,
            programs = programs,
            ownExercises = ownExercises,
            workout = workout,
            exerciseNotes = notes,
            actions = NoActions,
            createExercise = { error("Not used") },
            workoutActions = NoWorkoutActions,
            today = today,
            dark = false,
            now = { Instant.parse("2026-12-17T18:00:00Z") },
            bestSets = bestSets,
        )
    }

    private fun Clock.waitFor(scene: ImageComposeScene, condition: () -> Boolean) {
        repeat(60) {
            if (condition()) return
            render(scene)
        }
        assertTrue(condition(), "Condition did not become true")
    }

    private fun Clock.openCard(scene: ImageComposeScene, state: AppState, exerciseId: String) {
        if (state.screen == AppScreen.Home) {
            state.openNewProgram()
            render(scene)
            state.openPicker()
            render(scene)
        }
        state.openCard(exerciseId)
        renderFrames(scene)
    }

    @Test
    fun collectsOnlyWhileTheCardIsOpenAndUpdatesWhileOpen() = withLocale(ru) {
        val state = AppState()
        val clock = Clock()
        val calls = mutableListOf<String>()
        var active = 0
        val sets = MutableStateFlow(listOf(weight(5, 12, 60_000, reps = 8)))
        val bestSets: (String) -> Flow<List<BestSet>> = { id ->
            calls += id
            sets
                .onStart { active += 1 }
                .onCompletion { active -= 1 }
        }
        val scene = scene(state, bestSets)
        try {
            clock.renderFrames(scene)
            assertTrue(calls.isEmpty(), "The card is closed, the flow must not be collected")
            assertEquals(0, active)

            clock.openCard(scene, state, "row")
            clock.waitFor(scene) { scene.nodes().any { it.text() == "60 кг × 8" } }
            assertEquals(listOf("row"), calls)
            assertEquals(1, active)
            assertTrue(scene.nodes().any { it.text() == "Лучший подход" })
            assertFalse(scene.nodes().any { it.description().startsWith("Лучший подход") })

            // A correction of a past workout reaches the open card at once.
            sets.value = listOf(
                weight(5, 12, 60_000, reps = 8),
                weight(17, 12, 65_000, reps = 5),
            )
            clock.waitFor(scene) { scene.nodes().any { it.text() == "65 кг × 5" } }
            val chart = scene.nodes().single { it.description().startsWith("Лучший подход") }
            assertEquals("Лучший подход: с 60 кг (5 декабря) до 65 кг (17 декабря)", chart.description())

            state.back()
            clock.renderFrames(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertEquals(0, active, "Leaving the card must stop collecting")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun changingExerciseNeverShowsAnotherExercisesValuesWhileLoading() = withLocale(ru) {
        val state = AppState()
        val clock = Clock()
        val rowSets = MutableStateFlow(listOf(weight(5, 12, 60_000, reps = 8)))
        val pullupSets = MutableSharedFlow<List<BestSet>>(replay = 1)
        val bestSets: (String) -> Flow<List<BestSet>> = { id ->
            if (id == "row") rowSets else pullupSets
        }
        val scene = scene(state, bestSets)
        try {
            clock.openCard(scene, state, "row")
            clock.waitFor(scene) { scene.nodes().any { it.text() == "60 кг × 8" } }

            state.back()
            clock.renderFrames(scene)
            assertEquals(AppScreen.Picker, state.screen)
            state.openCard("pullup")
            clock.waitFor(scene) { scene.nodes().any { it.text() == "Подтягивания" } }
            clock.renderFrames(scene)
            assertEquals(AppScreen.Card, state.screen)
            assertEquals("pullup", state.cardId)
            assertFalse(
                scene.nodes().any { it.text().contains("60 кг × 8") },
                "The values of the previous exercise must not stay while loading",
            )
            assertFalse(scene.nodes().any { it.text().contains("Лучший подход") })

            val pullup = BestSet("p1", LocalDate(2026, 12, 10), SetValues(reps = 12))
            pullupSets.tryEmit(listOf(pullup))
            clock.waitFor(scene) { scene.nodes().any { it.text() == "12 повторов" } }
            assertTrue(scene.nodes().any { it.text() == "Лучший подход" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun distanceAndActivityCardsHaveNoBlockAndDoNotCollect() = withLocale(ru) {
        val state = AppState()
        val clock = Clock()
        val calls = mutableListOf<String>()
        val sets = listOf(weight(5, 12, 60_000), weight(17, 12, 65_000))
        val scene = scene(state) { id ->
            calls += id
            MutableStateFlow(sets)
        }
        try {
            clock.openCard(scene, state, "yoga")
            clock.renderFrames(scene)
            assertFalse(scene.nodes().any { it.text().contains("Лучший подход") })
            assertFalse(scene.nodes().any { it.description().startsWith("Лучший подход") })

            state.back()
            clock.renderFrames(scene)
            state.openCard("run")
            clock.waitFor(scene) { state.cardId == "run" }
            clock.renderFrames(scene)
            assertFalse(scene.nodes().any { it.text().contains("Лучший подход") })
            assertFalse(scene.nodes().any { it.description().startsWith("Лучший подход") })
            assertFalse("yoga" in calls)
            assertFalse("run" in calls)
        } finally {
            scene.closeFrames()
        }
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun SemanticsNode.text(): String =
        if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text].joinToString(" ") { it.text }
        } else {
            ""
        }

    private fun SemanticsNode.description(): String =
        if (SemanticsProperties.ContentDescription in config) {
            config[SemanticsProperties.ContentDescription].joinToString(" ")
        } else {
            ""
        }
}
