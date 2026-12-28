package io.github.guluevruslan.bybb.ui.summary

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.testing.Clock
import io.github.guluevruslan.bybb.ui.testing.FakeActions
import io.github.guluevruslan.bybb.ui.testing.FakeWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.clickNode
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.fakeFinished
import io.github.guluevruslan.bybb.ui.testing.fakeWeightSet
import io.github.guluevruslan.bybb.ui.testing.fakeWorkoutItem
import io.github.guluevruslan.bybb.ui.testing.isBackgroundOnly
import io.github.guluevruslan.bybb.ui.testing.noCreateExercise
import io.github.guluevruslan.bybb.ui.testing.noOwn
import io.github.guluevruslan.bybb.ui.testing.noWorkout
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.openLogScene
import io.github.guluevruslan.bybb.ui.testing.ru
import io.github.guluevruslan.bybb.ui.testing.setTextFieldText
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.textFieldText
import io.github.guluevruslan.bybb.ui.testing.today
import io.github.guluevruslan.bybb.ui.testing.waitForContent
import io.github.guluevruslan.bybb.ui.testing.waitUntil
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.testing.workoutNow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SummaryAppTest {
    private val noWorkoutActions = FakeWorkoutActions()

    @Test
    fun summaryBackAndDoneLeadHome() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 60_000, 8)))
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(items = listOf(item))
        }
        val state = AppState().apply { openSummary("w1") }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
            assertEquals(listOf("Home", "Home/Summary:w1"), state.screenPaths)

            // Back leaves the summary for Home.
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertNull(state.summaryWorkoutId)
            assertFalse(state.canGoBack)

            // Done does the same.
            state.openSummary("w1")
            waitUntil(clock, scene) { state.screen == AppScreen.Summary }
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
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
    fun summaryRestoresWithNoteSheet() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 60_000, 8)))
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(note = "Старое", items = listOf(item))
        }
        val state = AppState().apply {
            openSummary("w1")
            openSummaryNote("Старое")
            summaryNoteDraft = "Черновик"
        }
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(AppScreen.Summary, restored.screen)
        assertEquals("w1", restored.summaryWorkoutId)
        assertTrue(restored.summaryNoteOpen)
        assertEquals("Черновик", restored.summaryNoteDraft)
        assertEquals("Home/Summary:w1", restored.screenPaths.last())

        val (scene, clock) = openLogScene(restored, workoutActions)
        try {
            waitForContent(scene, clock)
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Summary, restored.screen)
            assertTrue(scene.nodes().any { it.text() == "Заметка к тренировке" })
            assertEquals("Черновик", scene.textFieldText("Заметка к тренировке"))

            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            waitUntil(clock, scene) { workoutActions.savedWorkoutNotes.isNotEmpty() }
            clock.settle(scene)
            assertEquals("w1" to "Черновик", workoutActions.savedWorkoutNotes.single())
            assertFalse(restored.summaryNoteOpen)
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "Заметка Черновик" && it.boundsInRoot.height > 0f }
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryShowsNothingWhileLoadingAndGoesHomeWhenMissing() = withLocale(ru) {
        val finishedFlow = MutableSharedFlow<FinishedWorkout?>(replay = 1)
        val bestFlow = MutableStateFlow<Map<String, Int>>(emptyMap())
        val programsFlow = MutableStateFlow(emptyList<Program>())
        val actions = FakeActions(programsFlow)
        val state = AppState().apply { openSummary("w1") }
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programsFlow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noWorkoutActions.notesFlow,
                workoutActions = noWorkoutActions,
                now = { workoutNow },
                finishedWorkout = { finishedFlow },
                bestBefore = { bestFlow },
            )
        }
        try {
            repeat(5) { clock.render(scene) }
            assertEquals(AppScreen.Summary, state.screen)
            assertTrue(
                isBackgroundOnly(clock.render(scene)),
                "Summary must show nothing while it loads",
            )

            val finished = fakeFinished(
                items = listOf(
                    fakeWorkoutItem(
                        "i-row",
                        "row",
                        sets = listOf(fakeWeightSet("s1", 60_000, 8)),
                    ),
                ),
            )
            finishedFlow.tryEmit(finished)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Готово" } }
            assertEquals(AppScreen.Summary, state.screen)
            assertTrue(scene.nodes().any { it.text() == "Тяга штанги в наклоне" })

            finishedFlow.tryEmit(null)
            waitUntil(clock, scene) { state.screen == AppScreen.Home }
            assertNull(state.summaryWorkoutId)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryNoteEditsSaveOnSaveAndBack() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 60_000, 8)))
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(note = "Старое", items = listOf(item))
        }
        val state = AppState().apply { openSummary("w1") }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Заметка Старое" } }
            clickNode(scene, clock, scene.nodeByText("Заметка Старое"))
            waitUntil(clock, scene) { state.summaryNoteOpen }
            clock.settle(scene)
            assertEquals("Старое", scene.textFieldText("Заметка к тренировке"))

            scene.setTextFieldText("Заметка к тренировке", "  Новая заметка  ")
            clock.render(scene)
            clickNode(scene, clock, scene.nodeByText("Сохранить"))
            waitUntil(clock, scene) { workoutActions.savedWorkoutNotes.size == 1 }
            assertEquals("w1" to "Новая заметка", workoutActions.savedWorkoutNotes[0])
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "Заметка Новая заметка" && it.boundsInRoot.height > 0f }
            }
            assertFalse(state.summaryNoteOpen)
            clock.settle(scene)

            // Back closes the sheet and saves the edit too.
            clickNode(scene, clock, scene.nodeByText("Заметка Новая заметка"))
            waitUntil(clock, scene) { state.summaryNoteOpen }
            clock.settle(scene)
            scene.setTextFieldText("Заметка к тренировке", "Через назад")
            clock.render(scene)
            state.back()
            waitUntil(clock, scene) { workoutActions.savedWorkoutNotes.size == 2 }
            assertEquals("w1" to "Через назад", workoutActions.savedWorkoutNotes[1])
            assertEquals(AppScreen.Summary, state.screen)
            assertFalse(state.summaryNoteOpen)
            waitUntil(clock, scene) {
                scene.nodes().any { it.text() == "Заметка Через назад" && it.boundsInRoot.height > 0f }
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryEmptyNoteShowsPlaceholder() = withLocale(ru) {
        val item = fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 60_000, 8)))
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(items = listOf(item))
        }
        val state = AppState().apply { openSummary("w1") }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Заметка Нет" } }
            clickNode(scene, clock, scene.nodeByText("Заметка Нет"))
            waitUntil(clock, scene) { state.summaryNoteOpen }
            clock.settle(scene)
            assertTrue(scene.nodes().any { it.text() == "Как прошла тренировка" })
            assertEquals("", scene.textFieldText("Заметка к тренировке"))
            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Summary, state.screen)
            assertTrue(workoutActions.savedWorkoutNotes.isEmpty())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun summaryShowsRecordsFromEarlierBest() = withLocale(ru) {
        val items = listOf(
            fakeWorkoutItem("i-row", "row", sets = listOf(fakeWeightSet("s1", 62_500, 5))),
            fakeWorkoutItem(
                "i-plank",
                "plank",
                sets = listOf(WorkoutSet("s2", SetValues(seconds = 80), warmUp = false)),
            ),
        )
        val workoutActions = FakeWorkoutActions().apply {
            finishedFlow.value = fakeFinished(items = items)
            bestFlow.value = mapOf("row" to 60_000, "plank" to 75)
        }
        val state = AppState().apply { openSummary("w1") }
        val (scene, clock) = openLogScene(state, workoutActions)
        try {
            waitForContent(scene, clock)
            waitUntil(clock, scene) { scene.nodes().any { it.text() == "Новые рекорды" } }
            val texts = scene.nodes().map { it.text() }
            val rowRecord = texts.indexOf("Тяга штанги в наклоне: 62,5\u00A0кг, было 60")
            val plankRecord = texts.indexOf("Планка: 1:20, было 1:15")
            assertTrue(rowRecord >= 0, "Row record is missing: $texts")
            assertTrue(plankRecord > rowRecord, "Records are missing or out of order: $texts")
        } finally {
            scene.closeFrames()
        }
    }
}
