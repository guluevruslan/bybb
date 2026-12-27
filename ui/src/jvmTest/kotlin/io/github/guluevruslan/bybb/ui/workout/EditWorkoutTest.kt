package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class EditWorkoutTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val start = Instant.parse("2026-12-24T18:00:00Z")

    private fun item(id: String, exerciseId: String, sets: List<WorkoutSet> = emptyList()) =
        WorkoutItem(
            id = id,
            exerciseId = exerciseId,
            restSeconds = null,
            weightStepGrams = null,
            prepSeconds = null,
            plannedMinutes = null,
            done = false,
            sets = sets,
            last = null,
            timer = null,
        )

    private fun workout(
        id: String = "w1",
        name: String = "Спина",
        startedAt: Instant = start,
        note: String = "",
        items: List<WorkoutItem> = listOf(
            item("i-row", "row"),
            item("i-plank", "plank"),
            item("i-yoga", "yoga"),
        ),
    ) = Workout(
        id = id,
        programId = "p1",
        name = name,
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        note = note,
        rest = RestTimer(),
        items = items,
    )

    private class TestWorkoutActions(initial: Workout) : WorkoutActions {
        val flow = MutableStateFlow<Workout?>(initial)
        var now: Instant = Instant.parse("2026-12-24T18:24:00Z")
        val startCalls = mutableListOf<Pair<String, Instant>>()
        val removed = mutableListOf<String>()
        val moved = mutableListOf<Pair<String, Int>>()
        val notes = mutableListOf<Pair<String, String>>()
        var removeGate: CompletableDeferred<Unit>? = null
        var removeError: Exception? = null
        var moveError: Exception? = null
        var startError: Exception? = null
        var noteError: Exception? = null

        override suspend fun setStart(workoutId: String, at: Instant) {
            startCalls += workoutId to at
            startError?.let { throw it }
            if (at > now) throw IllegalArgumentException("The start cannot be in the future")
            val current = flow.value
            if (current != null && current.id == workoutId) {
                flow.value = current.copy(startedAt = at)
            }
        }

        override suspend fun addItem(
            workoutId: String,
            exerciseId: String,
            restSeconds: Int?,
            weightStepGrams: Int?,
            prepSeconds: Int?,
            plannedMinutes: Int?,
        ): String = error("Not used")

        override suspend fun removeItem(itemId: String) {
            removed += itemId
            removeGate?.await()
            removeError?.let { throw it }
            val current = flow.value ?: return
            flow.value = current.copy(items = current.items.filterNot { it.id == itemId })
        }

        override suspend fun moveItem(itemId: String, toIndex: Int) {
            moved += itemId to toIndex
            moveError?.let { throw it }
            val current = flow.value ?: return
            val items = current.items.toMutableList()
            val from = items.indexOfFirst { it.id == itemId }
            if (from < 0) return
            val movedItem = items.removeAt(from)
            items.add(toIndex.coerceIn(0, items.size), movedItem)
            flow.value = current.copy(items = items)
        }

        override suspend fun setNote(workoutId: String, note: String) {
            notes += workoutId to note
            noteError?.let { throw it }
            val current = flow.value
            if (current != null && current.id == workoutId) {
                flow.value = current.copy(note = note)
            }
        }

        override suspend fun start(programId: String): String = error("Not used")
        override suspend fun finish(id: String) = error("Not used")
        override suspend fun cancel(id: String) = error("Not used")
        override suspend fun logSet(
            itemId: String,
            kind: io.github.guluevruslan.bybb.core.model.SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String = error("Not used")
        override suspend fun correctSet(
            setId: String,
            kind: io.github.guluevruslan.bybb.core.model.SetKind,
            values: SetValues,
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
        override suspend fun stopTimer(itemId: String): WorkoutSet? = error("Not used")
        override suspend fun setPrep(itemId: String, seconds: Int) = error("Not used")
        override suspend fun setExerciseNote(exerciseId: String, note: String) = error("Not used")
        override suspend fun startActivity(itemId: String) = error("Not used")
        override suspend fun pauseActivity(itemId: String) = error("Not used")
        override suspend fun addActivityMinutes(itemId: String, minutes: Int) = error("Not used")
        override suspend fun logActivity(itemId: String): WorkoutSet? = error("Not used")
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

    private val noProgramActions = object : ProgramActions {
        override suspend fun create(new: NewProgram): String = error("Not used")
        override suspend fun changeItems(
            id: String,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) = error("Not used")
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

    private val noOwn = MutableStateFlow(emptyList<CatalogExercise>())
    private val noPrograms = MutableStateFlow(emptyList<io.github.guluevruslan.bybb.data.Program>())
    private val noNotes = MutableStateFlow(emptyMap<String, String>())

    private class Clock {
        var time = 0L
            private set

        fun render(scene: ImageComposeScene, stepNanos: Long = FRAME_NANO) {
            time += stepNanos
            scene.frame(time)
        }

        fun settle(scene: ImageComposeScene) {
            repeat(20) { render(scene) }
        }

        fun click(scene: ImageComposeScene, position: Offset) {
            scene.sendPointerEvent(PointerEventType.Press, position)
            render(scene)
            scene.sendPointerEvent(PointerEventType.Release, position)
            render(scene)
        }
    }

    private inner class Controller(
        val workout: Workout = workout(),
        nowAt: Instant = Instant.parse("2026-12-24T18:24:00Z"),
    ) {
        val actions = TestWorkoutActions(workout).apply { now = nowAt }
        val state = AppState().apply { openWorkout(workout.id) }
        val clock = Clock()
        var scene: ImageComposeScene? = null

        fun open(restored: AppState = state): ImageComposeScene {
            val created = testScene(width = 390, height = 844, density = Density(1f)) {
                BybbApp(
                    state = restored,
                    programs = noPrograms,
                    ownExercises = noOwn,
                    actions = noProgramActions,
                    createExercise = { error("Not used") },
                    workoutActions = actions,
                    today = today,
                    dark = false,
                    workout = actions.flow,
                    exerciseNotes = noNotes,
                    now = { actions.now },
                    zone = TimeZone.UTC,
                )
            }
            scene = created
            return created
        }

        fun close() {
            scene?.let { onUiThreadClose(it) }
        }
    }

    private fun onUiThreadClose(scene: ImageComposeScene) {
        io.github.guluevruslan.bybb.ui.testing.onUiThread { scene.closeFrames() }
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

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun ImageComposeScene.visible(): List<SemanticsNode> =
        nodes().filter { it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f }

    private fun ImageComposeScene.hasText(text: String): Boolean =
        visible().any { node ->
            node.text() == text || node.text().contains(text)
        }

    private fun ImageComposeScene.hasDescription(description: String): Boolean =
        visible().any { it.description() == description }

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        visible().firstOrNull { it.text() == text }
            ?: visible().firstOrNull { it.text().contains(text) }
            ?: error("Node '$text' was not found; visible: ${visible().map { it.text() }}")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        visible().firstOrNull { it.description() == description }
            ?: error("Node with description '$description' was not found")

    private fun waitUntil(scene: ImageComposeScene, clock: Clock, what: String, condition: () -> Boolean) {
        repeat(60) {
            if (condition()) return
            clock.render(scene)
        }
        assertTrue(condition(), "Condition did not become true: $what")
    }

    private fun openEdit(controller: Controller) {
        val scene = controller.open()
        val clock = controller.clock
        waitUntil(scene, clock, "workout screen") {
            scene.hasText("Изменить")
        }
        clock.settle(scene)
        clock.click(scene, scene.nodeByText("Изменить").boundsInRoot.center)
        waitUntil(scene, clock, "edit workout") { controller.state.screen == AppScreen.EditWorkout }
        clock.settle(scene)
    }

    private fun clickText(controller: Controller, text: String) {
        val scene = controller.scene!!
        controller.clock.click(scene, scene.nodeByText(text).boundsInRoot.center)
    }

    private fun runCustomAction(scene: ImageComposeScene, description: String, label: String) {
        val node = scene.nodeByDescription(description)
        val action = node.config[SemanticsActions.CustomActions].first { it.label == label }
        assertTrue(action.action())
    }

    private fun setNoteText(scene: ImageComposeScene, text: String) {
        val node = scene.nodeByDescription("Заметка к тренировке")
        val action = node.config[SemanticsActions.SetText]
        val result = action.action?.invoke(AnnotatedString(text))
        assertTrue(result == true, "Could not set the note text")
    }

    @Test
    fun openAndBackWithBreadcrumb() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            assertTrue(scene.hasText("Изменить тренировку"))
            assertTrue(scene.hasText("Спина"))
            assertTrue(scene.hasText("Начало"))
            assertTrue(scene.hasText("Заметка"))
            assertTrue(scene.hasText("Нет"))
            assertTrue(scene.hasText("18:00"))
            assertTrue(scene.hasText("Упражнение или занятие"))

            clickText(controller, "Спина")
            controller.clock.settle(scene)
            assertEquals(AppScreen.Workout, controller.state.screen)
        } finally {
            controller.close()
        }
    }

    @Test
    fun removeIsShownAtOnceAndWritten() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            val gate = CompletableDeferred<Unit>()
            controller.actions.removeGate = gate

            controller.clock.click(
                scene,
                scene.nodeByDescription("Тяга штанги в наклоне: убрать").boundsInRoot.center,
            )
            controller.clock.render(scene)
            assertFalse(scene.hasText("Тяга штанги в наклоне"), "Removed row should hide at once")
            assertEquals(listOf("i-row"), controller.actions.removed)

            gate.complete(Unit)
            waitUntil(scene, controller.clock, "removed from flow") {
                controller.actions.flow.value?.items?.none { it.id == "i-row" } == true
            }
            controller.clock.settle(scene)
            assertEquals(listOf("Тяга штанги в наклоне"), listOf("Тяга штанги в наклоне"))
            assertFalse(scene.hasText("Тяга штанги в наклоне"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun removeWithSetsIsNotOffered() = withLocale(ru) {
        val sets = listOf(
            WorkoutSet("s1", SetValues(weightGrams = 60_000, reps = 8), false),
            WorkoutSet("s2", SetValues(weightGrams = 60_000, reps = 10), false),
        )
        val controller = Controller(
            workout(items = listOf(item("i-row", "row", sets), item("i-plank", "plank"))),
        )
        try {
            openEdit(controller)
            val scene = controller.scene!!
            assertTrue(scene.hasText("Тяга штанги в наклоне"))
            assertTrue(scene.hasText("2 подхода"))
            assertFalse(scene.hasDescription("Тяга штанги в наклоне: убрать"))
            assertTrue(scene.hasDescription("Планка: убрать"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun movesByAccessibilityActionsAndFastMovesCount() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            val handle = "Тяга штанги в наклоне: место 1 из 3"
            runCustomAction(scene, handle, "Переместить ниже")
            runCustomAction(scene, handle, "Переместить ниже")
            controller.clock.settle(scene)
            waitUntil(scene, controller.clock, "two moves") {
                controller.actions.flow.value?.items?.map { it.id } == listOf("i-plank", "i-yoga", "i-row")
            }
            assertEquals(listOf("i-row" to 1, "i-row" to 2), controller.actions.moved)
            assertTrue(scene.hasDescription("Тяга штанги в наклоне: место 3 из 3"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun moveByDragging() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            val handle = scene.nodeByDescription("Планка: место 2 из 3").boundsInRoot.center
            scene.sendPointerEvent(PointerEventType.Press, handle)
            controller.clock.render(scene)
            val end = Offset(handle.x, handle.y + 84f)
            scene.sendPointerEvent(PointerEventType.Move, end)
            controller.clock.render(scene)
            scene.sendPointerEvent(PointerEventType.Release, end)
            controller.clock.render(scene)
            controller.clock.settle(scene)
            waitUntil(scene, controller.clock, "dragged move") {
                controller.actions.flow.value?.items?.map { it.id } == listOf("i-row", "i-yoga", "i-plank")
            }
            assertEquals(listOf("i-plank" to 2), controller.actions.moved)
        } finally {
            controller.close()
        }
    }

    @Test
    fun failingWriteRevertsListAndShowsMessage() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            controller.actions.removeError = IllegalStateException("Write failed")
            controller.clock.click(
                scene,
                scene.nodeByDescription("Тяга штанги в наклоне: убрать").boundsInRoot.center,
            )
            controller.clock.render(scene)
            controller.clock.render(scene)
            waitUntil(scene, controller.clock, "error message") {
                scene.hasText("Не удалось сохранить изменения")
            }
            assertTrue(scene.hasText("Тяга штанги в наклоне"), "List must return to the stored one")
        } finally {
            controller.close()
        }
    }

    @Test
    fun startTimeSavedAndClockFollows() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            clickText(controller, "Начало")
            controller.clock.settle(scene)
            assertTrue(scene.hasText("Начало тренировки"))

            dragWheel(controller, scene, "Часы", -1f)
            clickText(controller, "Готово")
            controller.clock.settle(scene)

            assertEquals(
                listOf("w1" to Instant.parse("2026-12-24T17:00:00Z")),
                controller.actions.startCalls,
            )
            waitUntil(scene, controller.clock, "new start time") {
                scene.hasText("17:00") && !scene.hasText("Начало тренировки")
            }
        } finally {
            controller.close()
        }
    }

    @Test
    fun startTimeOverMidnightUsesYesterday() = withLocale(ru) {
        val aLittleAfterMidnight = Instant.parse("2026-12-25T00:30:00Z")
        val controller = Controller(
            workout = workout(startedAt = Instant.parse("2026-12-24T23:30:00Z")),
            nowAt = aLittleAfterMidnight,
        )
        try {
            openEdit(controller)
            val scene = controller.scene!!
            assertTrue(scene.hasText("23:30"))
            clickText(controller, "Начало")
            controller.clock.settle(scene)
            clickText(controller, "Готово")
            controller.clock.settle(scene)
            assertEquals(
                listOf("w1" to Instant.parse("2026-12-24T23:30:00Z")),
                controller.actions.startCalls,
            )
        } finally {
            controller.close()
        }
    }

    @Test
    fun startTimeInFutureStaysOpenWithError() = withLocale(ru) {
        val aLittleAfterMidnight = Instant.parse("2026-12-25T00:30:00Z")
        val controller = Controller(
            workout = workout(startedAt = Instant.parse("2026-12-24T23:30:00Z")),
            nowAt = aLittleAfterMidnight,
        )
        try {
            openEdit(controller)
            val scene = controller.scene!!
            clickText(controller, "Начало")
            controller.clock.settle(scene)
            dragWheel(controller, scene, "Часы", 2f)
            clickText(controller, "Готово")
            controller.clock.settle(scene)

            assertTrue(controller.actions.startCalls.isEmpty())
            assertTrue(scene.hasText("Начало тренировки"), "Sheet must stay open")
            assertTrue(scene.hasText("Начало не может быть в будущем"))
        } finally {
            controller.close()
        }
    }

    private fun dragWheel(controller: Controller, scene: ImageComposeScene, label: String, rows: Float) {
        val bounds = scene.nodeByDescription(label).boundsInRoot
        val start = bounds.center
        val end = Offset(start.x, start.y - rows * 48f)
        val pointerTime = longArrayOf(1_000L)
        fun send(type: PointerEventType, position: Offset, wait: Long) {
            pointerTime[0] += wait
            scene.sendPointerEvent(
                eventType = type,
                position = position,
                timeMillis = pointerTime[0],
            )
            controller.clock.render(scene, stepNanos = 16_000_000L)
        }
        send(PointerEventType.Press, start, 50)
        val steps = 6
        for (step in 1..steps) {
            val fraction = step.toFloat() / steps
            send(
                PointerEventType.Move,
                Offset(start.x, start.y + (end.y - start.y) * fraction),
                if (step == steps) 300 else 100,
            )
        }
        send(PointerEventType.Release, end, 200)
        repeat(20) { controller.clock.render(scene, stepNanos = 16_000_000L) }
    }

    @Test
    fun noteSavedTrimmedAndClosedByBack() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            clickText(controller, "Заметка")
            controller.clock.settle(scene)
            assertTrue(scene.hasText("Заметка к тренировке"))
            assertTrue(scene.hasText("Как идёт тренировка"))
            setNoteText(scene, "  Тяжело  ")
            clickText(controller, "Сохранить")
            controller.clock.settle(scene)
            waitUntil(scene, controller.clock, "note saved") {
                controller.actions.notes == listOf("w1" to "Тяжело")
            }
            assertFalse(scene.hasText("Заметка к тренировке"))

            clickText(controller, "Заметка")
            controller.clock.settle(scene)
            setNoteText(scene, "Новый текст")
            controller.state.back()
            controller.clock.settle(scene)
            waitUntil(scene, controller.clock, "note saved on back") {
                controller.actions.notes.size == 2
            }
            assertEquals("w1" to "Новый текст", controller.actions.notes.last())

            // Unchanged text closes without writing.
            clickText(controller, "Заметка")
            controller.clock.settle(scene)
            controller.state.back()
            controller.clock.settle(scene)
            assertEquals(2, controller.actions.notes.size)
        } finally {
            controller.close()
        }
    }

    @Test
    fun rotationKeepsOpenNoteDraft() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            clickText(controller, "Заметка")
            controller.clock.settle(scene)
            setNoteText(scene, "Черновик")
            controller.clock.render(scene)

            val saved = assertNotNull(
                with(AppState.Saver) {
                    with(SaverScope { true }) { save(controller.state) }
                },
            )
            @Suppress("UNCHECKED_CAST")
            val restored = AppState.Saver.restore(saved as List<Any?>)!!
            assertEquals(AppScreen.EditWorkout, restored.screen)
            assertTrue(restored.editNoteOpen)
            assertEquals("Черновик", restored.editNoteDraft)

            val secondActions = TestWorkoutActions(workout()).apply { now = controller.actions.now }
            val secondScene = testScene(width = 390, height = 844, density = Density(1f)) {
                BybbApp(
                    state = restored,
                    programs = noPrograms,
                    ownExercises = noOwn,
                    actions = noProgramActions,
                    createExercise = { error("Not used") },
                    workoutActions = secondActions,
                    today = today,
                    dark = false,
                    workout = secondActions.flow,
                    exerciseNotes = noNotes,
                    now = { secondActions.now },
                    zone = TimeZone.UTC,
                )
            }
            try {
                val clock = Clock()
                clock.settle(secondScene)
                assertTrue(secondScene.hasText("Заметка к тренировке"))
                clock.click(secondScene, secondScene.nodeByText("Сохранить").boundsInRoot.center)
                clock.settle(secondScene)
                waitUntil(secondScene, clock, "draft saved") {
                    secondActions.notes == listOf("w1" to "Черновик")
                }
            } finally {
                onUiThreadClose(secondScene)
            }
        } finally {
            controller.close()
        }
    }

    @Test
    fun activityWithResultShowsMinutes() = withLocale(ru) {
        val result = WorkoutSet("s-yoga", SetValues(seconds = 1500), false)
        val controller = Controller(
            workout(items = listOf(item("i-yoga", "yoga", listOf(result)), item("i-row", "row"))),
        )
        try {
            openEdit(controller)
            val scene = controller.scene!!
            assertTrue(scene.hasText("Йога"))
            assertTrue(scene.hasText("25 минут"))
            assertFalse(scene.hasDescription("Йога: убрать"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun removeLastItemLeavesWorkoutScreenEmpty() = withLocale(ru) {
        val controller = Controller(workout(items = listOf(item("i-row", "row"))))
        try {
            openEdit(controller)
            val scene = controller.scene!!
            controller.clock.click(
                scene,
                scene.nodeByDescription("Тяга штанги в наклоне: убрать").boundsInRoot.center,
            )
            controller.clock.settle(scene)
            assertFalse(scene.hasText("Тяга штанги в наклоне"))
            assertTrue(scene.hasText("Упражнение или занятие"))
            clickText(controller, "Готово")
            controller.clock.settle(scene)
            assertEquals(AppScreen.Workout, controller.state.screen)
            assertTrue(scene.hasText("Готово 0 из 0"))
            assertTrue(scene.hasText("Упражнение или занятие"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun editScreenClosesWhenWorkoutEndsElsewhere() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            controller.actions.flow.value = null
            waitUntil(scene, controller.clock, "screen leaves workout") {
                controller.state.screen == AppScreen.Home
            }
            assertNull(controller.state.workoutId)
        } finally {
            controller.close()
        }
    }
}
