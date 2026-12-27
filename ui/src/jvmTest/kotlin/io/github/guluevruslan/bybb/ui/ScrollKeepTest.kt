package io.github.guluevruslan.bybb.ui

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.picker.PickerGroup
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class ScrollKeepTest {
    private val today = LocalDate(2026, 12, 24)
    private val ru = Locale.forLanguageTag("ru")
    private val noOwn = MutableStateFlow(emptyList<CatalogExercise>())
    private val noWorkout = MutableStateFlow<Workout?>(null)
    private val noExerciseNotes = MutableStateFlow<Map<String, String>>(emptyMap())
    private val noNow: () -> Instant = { Instant.parse("2026-12-24T18:00:00Z") }
    private val noWorkoutActions = object : WorkoutActions {
        override suspend fun start(programId: String): String = error("Not used")
        override suspend fun finish(id: String) = error("Not used")
        override suspend fun cancel(id: String) = error("Not used")
        override suspend fun logSet(
            itemId: String,
            kind: io.github.guluevruslan.bybb.core.model.SetKind,
            values: io.github.guluevruslan.bybb.core.model.SetValues,
            warmUp: Boolean,
        ): String = error("Not used")
        override suspend fun correctSet(
            setId: String,
            kind: io.github.guluevruslan.bybb.core.model.SetKind,
            values: io.github.guluevruslan.bybb.core.model.SetValues,
            warmUp: Boolean,
        ) = error("Not used")
        override suspend fun deleteSet(setId: String) = error("Not used")
        override suspend fun setDone(itemId: String, done: Boolean) = error("Not used")
        override suspend fun extendRest(workoutId: String) = error("Not used")
        override suspend fun skipRest(workoutId: String) = error("Not used")
        override suspend fun startTimer(
            itemId: String,
            goalSeconds: Int,
            meters: Int?,
            warmUp: Boolean,
        ) = error("Not used")
        override suspend fun skipTimerPrep(itemId: String) = error("Not used")
        override suspend fun cancelTimer(itemId: String) = error("Not used")
        override suspend fun stopTimer(itemId: String): io.github.guluevruslan.bybb.data.WorkoutSet? =
            error("Not used")
        override suspend fun setPrep(itemId: String, seconds: Int) = error("Not used")
        override suspend fun setExerciseNote(exerciseId: String, note: String) = error("Not used")
        override suspend fun startActivity(itemId: String) = error("Not used")
        override suspend fun pauseActivity(itemId: String) = error("Not used")
        override suspend fun addActivityMinutes(itemId: String, minutes: Int) = error("Not used")
        override suspend fun logActivity(itemId: String): io.github.guluevruslan.bybb.data.WorkoutSet? =
            error("Not used")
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
        override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) =
            error("Not used")

        override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String =
            error("Not used")

        override suspend fun addFinishedSet(
            itemId: String,
            kind: io.github.guluevruslan.bybb.core.model.SetKind,
            values: io.github.guluevruslan.bybb.core.model.SetValues,
            warmUp: Boolean,
        ): String = error("Not used")

        override suspend fun correctFinishedSet(
            setId: String,
            kind: io.github.guluevruslan.bybb.core.model.SetKind,
            values: io.github.guluevruslan.bybb.core.model.SetValues,
            warmUp: Boolean,
        ) = error("Not used")

        override suspend fun setFinishedActivity(itemId: String, seconds: Int) =
            error("Not used")

        override suspend fun deleteFinishedSet(setId: String): Boolean = error("Not used")
    }
    private val noCreateExercise: suspend (NewExercise) -> String = { error("Not used") }

    private val exercises = listOf(
        "row",
        "squat",
        "bench",
        "pullup",
        "deadlift",
        "press",
        "curl",
        "pulldown",
        "cablerow",
        "plank",
    )

    private fun items() = exercises.mapIndexed { index, exerciseId ->
        ProgramItem(
            id = "item-$index",
            exerciseId = exerciseId,
            restSeconds = null,
            weightStepGrams = null,
            prepSeconds = null,
            plannedMinutes = null,
        )
    }

    private fun program(
        id: String,
        name: String,
        items: List<ProgramItem> = emptyList(),
    ) = Program(
        id = id,
        name = name,
        color = ProgramColor.MAIN.first(),
        schedule = null,
        items = items,
        lastWorkout = null,
    )

    private class FakeActions(
        val flow: MutableStateFlow<List<Program>>,
    ) : ProgramActions {
        private var nextId = 0

        override suspend fun create(new: NewProgram): String = error("Not used")

        override suspend fun changeItems(id: String, change: (List<ProgramItem>) -> List<ProgramItem>) {
            error("Not used")
        }

        override suspend fun change(
            id: String,
            name: String,
            color: ProgramColor,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) {
            error("Not used")
        }

        override suspend fun setFigure(id: String, figure: String?) = Unit
        override suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?) = Unit
        override suspend fun setSchedule(id: String, schedule: Schedule?) {
            error("Not used")
        }

        override suspend fun copy(id: String, name: String): String {
            val source = flow.value.first { it.id == id }
            val copyId = "copy-${nextId++}"
            val copy = source.copy(
                id = copyId,
                name = name,
                items = source.items.mapIndexed { index, item ->
                    item.copy(id = "$copyId-item-$index")
                },
            )
            flow.value = flow.value + copy
            return copyId
        }

        override suspend fun delete(id: String) {
            error("Not used")
        }

        override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
            error("Not used")
        }

        override suspend fun restoreDay(programId: String, day: LocalDate) {
            error("Not used")
        }
    }

    private class Clock {
        var time = 0L
            private set

        fun render(scene: ImageComposeScene, stepNanos: Long = FRAME_NANOS): Image {
            time += stepNanos
            return scene.frame(time)
        }

        // Renders frames for 300 ms so that a layer change settles.
        fun settle(scene: ImageComposeScene) {
            repeat(20) { render(scene) }
        }
    }

    private fun openScene(
        state: AppState,
        flow: MutableStateFlow<List<Program>>,
        actions: FakeActions,
        height: Int = 500,
    ): Pair<ImageComposeScene, Clock> {
        val clock = Clock()
        val scene = testScene(width = 390, height = height, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                ownExercises = noOwn,
                actions = actions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noExerciseNotes,
                workoutActions = noWorkoutActions,
                now = noNow,
            )
        }
        repeat(20) { clock.render(scene) }
        return scene to clock
    }

    private fun ImageComposeScene.scrollDown(clock: Clock, x: Float, y: Float, times: Int = 40) {
        repeat(times) {
            sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = Offset(x, y),
                scrollDelta = Offset(0f, 10f),
            )
            clock.render(this)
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

    private fun SemanticsNode.hasText(text: String): Boolean {
        val values = if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text]
        } else {
            null
        }
        return values?.any { it.text == text } == true
    }

    private fun SemanticsNode.description(): String {
        val values = if (SemanticsProperties.ContentDescription in config) {
            config[SemanticsProperties.ContentDescription]
        } else {
            null
        }
        return values?.joinToString(" ") ?: ""
    }

    private fun ImageComposeScene.topOfText(text: String): Float =
        nodes().firstOrNull { node ->
            node.hasText(text) && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }?.boundsInRoot?.top ?: error("Node with text '$text' was not found")

    private fun ImageComposeScene.topOfDescription(text: String): Float =
        nodes().firstOrNull { node ->
            node.description() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }?.boundsInRoot?.top ?: error("Node with description '$text' was not found")

    private fun assertSameTop(expected: Float, actual: Float, what: String) {
        assertTrue(
            abs(expected - actual) <= 1f,
            "$what: expected top $expected but was $actual",
        )
    }

    @Test
    fun pickerKeepsPositionAfterCardBack() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("p1", "Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val (scene, clock) = openScene(state, flow, actions)
        try {
            state.openProgram("p1")
            clock.settle(scene)
            state.openPicker()
            state.group = PickerGroup.ABS
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            val firstTop = scene.topOfText("Планка")
            scene.scrollDown(clock, x = 195f, y = 350f)
            clock.settle(scene)
            val secondTop = scene.topOfText("Мёртвый жук")
            assertTrue(
                abs(secondTop - firstTop) > 1f,
                "Picker did not scroll: first row top $firstTop, second top $secondTop",
            )

            state.openCard("dead_bug")
            clock.settle(scene)
            assertEquals(AppScreen.Card, state.screen)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertSameTop(secondTop, scene.topOfText("Мёртвый жук"), "Picker position after card back")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun changingGroupScrollsPickerToTop() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("p1", "Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val (scene, clock) = openScene(state, flow, actions)
        try {
            state.openProgram("p1")
            clock.settle(scene)
            state.openPicker()
            state.group = PickerGroup.ABS
            clock.settle(scene)

            val firstTop = scene.topOfText("Планка")
            scene.scrollDown(clock, x = 195f, y = 350f)
            clock.settle(scene)
            val secondTop = scene.topOfText("Мёртвый жук")
            assertTrue(
                abs(secondTop - firstTop) > 1f,
                "Picker did not scroll: first row top $firstTop, second top $secondTop",
            )

            state.group = PickerGroup.BACK
            clock.settle(scene)
            val freshTop = scene.topOfText("Подтягивания")
            assertSameTop(firstTop, freshTop, "Group change did not scroll to top")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun reopeningPickerStartsAtTop() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("p1", "Спина")))
        val actions = FakeActions(flow)
        val state = AppState()
        val (scene, clock) = openScene(state, flow, actions)
        try {
            state.openProgram("p1")
            clock.settle(scene)
            state.openPicker()
            state.group = PickerGroup.ABS
            clock.settle(scene)

            val firstTop = scene.topOfText("Планка")
            scene.scrollDown(clock, x = 195f, y = 350f)
            clock.settle(scene)
            val secondTop = scene.topOfText("Мёртвый жук")
            assertTrue(
                abs(secondTop - firstTop) > 1f,
                "Picker did not scroll: first row top $firstTop, second top $secondTop",
            )

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            state.openPicker()
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            assertSameTop(firstTop, scene.topOfText("Подтягивания"), "Reopened picker")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun longProgramKeepsPositionAfterPickerBack() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("p1", "Спина", items())))
        val actions = FakeActions(flow)
        val state = AppState()
        val (scene, clock) = openScene(state, flow, actions, height = 450)
        try {
            state.openProgram("p1")
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            val firstTop = scene.topOfText("Тяга штанги в наклоне")
            scene.scrollDown(clock, x = 195f, y = 250f)
            val plankTop = scene.topOfText("Планка")
            assertTrue(
                abs(plankTop - firstTop) > 1f,
                "Program did not scroll: first row top $firstTop, plank top $plankTop",
            )

            state.openPicker()
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)
            assertSameTop(plankTop, scene.topOfText("Планка"), "Program position after picker back")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun programCopyOpensAtTop() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("p1", "Спина", items())))
        val actions = FakeActions(flow)
        val state = AppState()
        val (scene, clock) = openScene(state, flow, actions, height = 450)
        try {
            state.openProgram("p1")
            clock.settle(scene)
            val firstTop = scene.topOfText("Тяга штанги в наклоне")
            scene.scrollDown(clock, x = 195f, y = 250f)
            val plankTop = scene.topOfText("Планка")
            assertTrue(
                abs(plankTop - firstTop) > 1f,
                "Program did not scroll: first row top $firstTop, plank top $plankTop",
            )

            val copyId = runBlocking { actions.copy("p1", "Копия") }
            clock.settle(scene)
            state.showCopy("p1", copyId)
            clock.settle(scene)

            assertEquals(AppScreen.Program, state.screen)
            assertEquals(copyId, state.programId)
            assertSameTop(firstTop, scene.topOfText("Тяга штанги в наклоне"), "Copied program")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun homeKeepsPositionAfterProgramBack() = withLocale(ru) {
        val programs = (1..8).map { index -> program("p$index", "Программа $index") }
        val flow = MutableStateFlow(programs)
        val actions = FakeActions(flow)
        val state = AppState()
        val (scene, clock) = openScene(state, flow, actions, height = 450)
        try {
            val firstTop = scene.topOfDescription("Программа 1")
            scene.scrollDown(clock, x = 195f, y = 250f)
            val lastTop = scene.topOfDescription("Программа 8")
            assertTrue(
                abs(lastTop - firstTop) > 1f,
                "Home did not scroll: first tile top $firstTop, last tile top $lastTop",
            )

            state.openProgram("p8")
            clock.settle(scene)
            assertEquals(AppScreen.Program, state.screen)

            state.back()
            clock.settle(scene)
            assertEquals(AppScreen.Home, state.screen)
            assertSameTop(lastTop, scene.topOfDescription("Программа 8"), "Home position after program back")
        } finally {
            scene.closeFrames()
        }
    }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
    }
}
