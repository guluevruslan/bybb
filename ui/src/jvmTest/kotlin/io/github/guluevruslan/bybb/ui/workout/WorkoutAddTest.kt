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
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class WorkoutAddTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val start = Instant.parse("2026-12-24T18:00:00Z")

    private fun item(
        id: String,
        exerciseId: String,
        sets: List<WorkoutSet> = emptyList(),
        last: LastResult? = null,
    ) = WorkoutItem(
        id = id,
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
        done = false,
        sets = sets,
        last = last,
        timer = null,
    )

    private fun workout(
        id: String = "w1",
        name: String = "Спина",
        items: List<WorkoutItem> = listOf(
            item("i-row", "row"),
            item("i-yoga", "yoga"),
        ),
    ) = Workout(
        id = id,
        programId = "p1",
        name = name,
        color = ProgramColor.MAIN.first(),
        startedAt = start,
        note = "",
        rest = RestTimer(),
        items = items,
    )

    private data class AddCall(
        val workoutId: String,
        val exerciseId: String,
        val restSeconds: Int?,
        val weightStepGrams: Int?,
        val prepSeconds: Int?,
        val plannedMinutes: Int?,
    )

    private class FakeWorkoutActions(initial: Workout) : WorkoutActions {
        val flow = MutableStateFlow<Workout?>(initial)
        var now: Instant = Instant.parse("2026-12-24T18:24:00Z")
        val added = mutableListOf<AddCall>()
        val removed = mutableListOf<String>()
        val lastResults = mutableMapOf<String, LastResult>()
        var addGate: CompletableDeferred<Unit>? = null
        var addError: Exception? = null
        var removeGate: CompletableDeferred<Unit>? = null
        var removeError: Exception? = null
        var deferEmit = false
        val order = mutableListOf<String>()
        private var pending: Workout? = null
        private var nextItem = 0
        private var nextSet = 0

        fun current(): Workout? = pending ?: flow.value

        private fun publish(workout: Workout?) {
            if (deferEmit) {
                pending = workout
            } else {
                pending = null
                flow.value = workout
            }
        }

        fun deliver() {
            val value = pending ?: return
            pending = null
            flow.value = value
        }

        override suspend fun addItem(
            workoutId: String,
            exerciseId: String,
            restSeconds: Int?,
            weightStepGrams: Int?,
            prepSeconds: Int?,
            plannedMinutes: Int?,
        ): String {
            added += AddCall(workoutId, exerciseId, restSeconds, weightStepGrams, prepSeconds, plannedMinutes)
            addGate?.await()
            addError?.let { throw it }
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val present = workout.items.firstOrNull { it.exerciseId == exerciseId }
            if (present != null) return present.id
            val id = "added-${nextItem++}"
            val item = WorkoutItem(
                id = id,
                exerciseId = exerciseId,
                restSeconds = restSeconds,
                weightStepGrams = weightStepGrams,
                prepSeconds = prepSeconds,
                plannedMinutes = plannedMinutes,
                done = false,
                sets = emptyList(),
                last = lastResults[exerciseId],
                timer = null,
            )
            publish(workout.copy(items = workout.items + item))
            return id
        }

        override suspend fun moveItem(itemId: String, toIndex: Int) {
            val workout = current() ?: return
            val items = workout.items.toMutableList()
            val from = items.indexOfFirst { it.id == itemId }
            if (from < 0) return
            val moved = items.removeAt(from)
            items.add(toIndex.coerceIn(0, items.size), moved)
            publish(workout.copy(items = items))
        }

        override suspend fun removeItem(itemId: String) {
            removed += itemId
            order += "remove:$itemId"
            removeGate?.await()
            removeError?.let { throw it }
            val workout = current() ?: return
            publish(workout.copy(items = workout.items.filterNot { it.id == itemId }))
        }

        override suspend fun logSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String {
            val workout = current() ?: throw IllegalArgumentException("No running workout")
            val item = workout.items.firstOrNull { it.id == itemId }
                ?: throw IllegalArgumentException("No item $itemId")
            val setId = "set-${nextSet++}"
            val set = WorkoutSet(setId, values, warmUp)
            publish(
                workout.copy(
                    items = workout.items.map {
                        if (it.id == itemId) it.copy(sets = it.sets + set, done = false) else it
                    },
                    rest = RestTimer().start(now, item.restSeconds ?: 0),
                ),
            )
            return setId
        }

        override suspend fun start(programId: String): String = error("Not used")
        override suspend fun finish(id: String) = error("Not used")
        override suspend fun cancel(id: String) = error("Not used")
        override suspend fun correctSet(
            setId: String,
            kind: SetKind,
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
        override suspend fun setStart(workoutId: String, at: Instant) = error("Not used")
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

    private val noPrograms = MutableStateFlow(emptyList<Program>())
    private val noNotes = MutableStateFlow(emptyMap<String, String>())

    private fun ownEntry(
        id: String,
        name: String,
        own: Boolean = true,
        move: String = "row",
    ) = CatalogExercise(
        id = id,
        section = CatalogSection.EXERCISE,
        group = MuscleGroup.BACK,
        kind = SetKind.WEIGHT_REPS,
        equipment = Equipment.NONE,
        move = move,
        nameEn = name,
        nameRu = name,
        synonyms = emptyList(),
        own = own,
        color = null,
    )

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
    ) {
        val actions = FakeWorkoutActions(workout)
        val ownFlow = MutableStateFlow(emptyList<CatalogExercise>())
        var createdOwn = 0
        val createExercise: suspend (NewExercise) -> String = { new ->
            val id = "own:${createdOwn++}"
            ownFlow.value = listOf(ownEntry(id, new.name, move = new.move ?: "none")) + ownFlow.value
            id
        }
        val state = AppState().apply { openWorkout(workout.id) }
        val clock = Clock()
        var scene: ImageComposeScene? = null

        fun open(restored: AppState = state, actionsForScene: FakeWorkoutActions = actions): ImageComposeScene {
            val created = testScene(width = 390, height = 844, density = Density(1f)) {
                BybbApp(
                    state = restored,
                    programs = noPrograms,
                    ownExercises = ownFlow,
                    actions = noProgramActions,
                    createExercise = createExercise,
                    workoutActions = actionsForScene,
                    today = today,
                    dark = false,
                    workout = actionsForScene.flow,
                    exerciseNotes = noNotes,
                    now = { actionsForScene.now },
                    zone = TimeZone.UTC,
                )
            }
            scene = created
            return created
        }

        fun close() {
            scene?.let { closeScene(it) }
        }
    }

    private fun closeScene(scene: ImageComposeScene) {
        io.github.guluevruslan.bybb.ui.testing.onUiThread {
            runCatching { scene.closeFrames() }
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

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun ImageComposeScene.visible(): List<SemanticsNode> =
        nodes().filter { it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f }

    private fun ImageComposeScene.hasText(text: String): Boolean =
        visible().any { node -> node.text() == text || node.text().contains(text) }

    private fun ImageComposeScene.hasDescription(description: String): Boolean =
        visible().any { it.description() == description }

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        visible().firstOrNull { it.text() == text }
            ?: visible().firstOrNull { it.text().contains(text) }
            ?: error("Node '$text' was not found; visible: ${visible().map { it.text() }}")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        visible().firstOrNull { it.description() == description }
            ?: error("Node with description '$description' was not found")

    private fun waitUntil(
        scene: ImageComposeScene,
        clock: Clock,
        what: String,
        condition: () -> Boolean,
    ) {
        repeat(80) {
            if (condition()) return
            clock.render(scene)
        }
        assertTrue(
            condition(),
            "Condition did not become true: $what; visible: ${scene.visible().map { it.text() + "|" + it.description() }}",
        )
    }

    private fun openWorkout(controller: Controller) {
        val scene = controller.open()
        waitUntil(scene, controller.clock, "workout screen") {
            scene.hasText("Упражнение или занятие") && scene.hasText("Изменить")
        }
        controller.clock.settle(scene)
    }

    private fun clickText(controller: Controller, text: String) {
        val scene = controller.scene!!
        controller.clock.click(scene, scene.nodeByText(text).boundsInRoot.center)
    }

    private fun clickDescription(controller: Controller, description: String) {
        val scene = controller.scene!!
        controller.clock.click(scene, scene.nodeByDescription(description).boundsInRoot.center)
    }

    private fun openPicker(controller: Controller) {
        clickText(controller, "Упражнение или занятие")
        val scene = controller.scene!!
        waitUntil(scene, controller.clock, "picker") { controller.state.screen == AppScreen.Picker }
        controller.clock.settle(scene)
    }

    private fun search(controller: Controller, query: String) {
        controller.state.query = query
        controller.clock.settle(controller.scene!!)
    }

    private fun openEdit(controller: Controller) {
        openWorkout(controller)
        clickText(controller, "Изменить")
        val scene = controller.scene!!
        waitUntil(scene, controller.clock, "edit workout") {
            controller.state.screen == AppScreen.EditWorkout && scene.hasText("Изменить тренировку")
        }
        controller.clock.settle(scene)
    }

    private fun ImageComposeScene.scrollUntilDescription(
        clock: Clock,
        description: String,
    ): SemanticsNode {
        repeat(60) {
            visible().firstOrNull { it.description() == description }?.let { return it }
            sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = Offset(195f, 500f),
                scrollDelta = Offset(0f, 10f),
            )
            clock.render(this)
        }
        return nodeByDescription(description)
    }

    private fun ImageComposeScene.scrollUntilText(clock: Clock, text: String): SemanticsNode {
        repeat(60) {
            visible().firstOrNull { it.text() == text }?.let { return it }
            sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = Offset(195f, 500f),
                scrollDelta = Offset(0f, 10f),
            )
            clock.render(this)
        }
        return nodeByText(text)
    }

    private fun addFromPicker(
        controller: Controller,
        name: String,
        confirm: String = "Добавить в тренировку",
        settleAfter: Boolean = true,
    ) {
        val scene = controller.scene!!
        search(controller, name)
        val node = scene.scrollUntilDescription(controller.clock, "Добавить: $name")
        controller.clock.click(scene, node.boundsInRoot.center)
        waitUntil(scene, controller.clock, "item sheet") {
            scene.hasText(confirm) && scene.hasText("Отдых между подходами") ||
                scene.hasText(confirm) && scene.hasText("Сколько минут")
        }
        controller.clock.settle(scene)
        clickText(controller, confirm)
        if (settleAfter) controller.clock.settle(scene)
    }

    private fun openOwnFromPicker(controller: Controller) {
        val scene = controller.scene!!
        search(controller, "абв")
        val node = scene.scrollUntilText(controller.clock, "Создать своё упражнение")
        controller.clock.click(scene, node.boundsInRoot.center)
        waitUntil(scene, controller.clock, "own form") {
            controller.state.screen == AppScreen.OwnExercise
        }
        controller.clock.settle(scene)
        controller.state.query = ""
        controller.clock.settle(scene)
    }

    private fun saveState(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }

    private fun restoreState(state: AppState): AppState {
        val saved = assertNotNull(saveState(state))
        return assertNotNull(AppState.Saver.restore(saved))
    }

    @Test
    fun pickerFromBothScreensHasHeaderPurposeAndChosenItems() = withLocale(ru) {        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            assertTrue(scene.hasText("Спина"))
            assertTrue(scene.hasText("Для тренировки «Спина»"))
            assertTrue(scene.hasText("Готово, выбрано: 2"))
            search(controller, "Тяга штанги в наклоне")
            assertTrue(scene.hasDescription("Убрать: Тяга штанги в наклоне"))
            search(controller, "Приседание со штангой")
            assertTrue(scene.hasDescription("Добавить: Приседание со штангой"))
            search(controller, "")
            clickText(controller, "Занятия")
            controller.clock.settle(scene)
            search(controller, "Йога")
            assertTrue(scene.hasDescription("Убрать: Йога"))
            search(controller, "")
            clickText(controller, "Спина")
            controller.clock.settle(scene)
            assertEquals(AppScreen.Workout, controller.state.screen)
        } finally {
            controller.close()
        }

        val editController = Controller()
        try {
            openEdit(editController)
            val scene = editController.scene!!
            openPicker(editController)
            assertTrue(scene.hasText("Изменить тренировку"))
            assertTrue(scene.hasText("Для тренировки «Спина»"))
            search(editController, "Тяга штанги в наклоне")
            assertTrue(scene.hasDescription("Убрать: Тяга штанги в наклоне"))
            search(editController, "")
            clickText(editController, "Изменить тренировку")
            editController.clock.settle(scene)
            assertEquals(AppScreen.EditWorkout, editController.state.screen)
        } finally {
            editController.close()
        }
    }

    @Test
    fun addsAllKindsAndActivityWithDefaultsAndMarksAtOnce() = withLocale(ru) {
        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            val gate = CompletableDeferred<Unit>()
            controller.actions.addGate = gate

            // The mark appears at once, before the flow delivers the new item.
            addFromPicker(controller, "Приседание со штангой")
            assertTrue(scene.hasDescription("Убрать: Приседание со штангой"))
            assertTrue(scene.hasText("Готово, выбрано: 3"))
            assertEquals(
                listOf(
                    AddCall(
                        workoutId = "w1",
                        exerciseId = "squat",
                        restSeconds = 90,
                        weightStepGrams = 2500,
                        prepSeconds = null,
                        plannedMinutes = null,
                    ),
                ),
                controller.actions.added,
            )
            gate.complete(Unit)
            waitUntil(scene, controller.clock, "delivered addition") {
                controller.actions.flow.value?.items?.any { it.exerciseId == "squat" } == true
            }
            controller.clock.settle(scene)

            controller.actions.addGate = null
            // Reps only.
            addFromPicker(controller, "Подтягивания")
            // Timed with preparation.
            addFromPicker(controller, "Планка")
            // Activity with planned minutes.
            search(controller, "")
            clickText(controller, "Занятия")
            controller.clock.settle(scene)
            addFromPicker(controller, "Растяжка")
            assertEquals(
                listOf(
                    AddCall("w1", "squat", 90, 2500, null, null),
                    AddCall("w1", "pullup", 90, null, null, null),
                    AddCall("w1", "plank", 90, null, 5, null),
                    AddCall("w1", "stretch", null, null, null, 30),
                ),
                controller.actions.added,
            )
            val names = controller.actions.flow.value!!.items.map { it.exerciseId }
            assertEquals(listOf("row", "yoga", "squat", "pullup", "plank", "stretch"), names)
        } finally {
            controller.close()
        }
    }

    @Test
    fun addsFromEditWorkoutPicker() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            openPicker(controller)
            addFromPicker(controller, "Приседание со штангой")
            waitUntil(scene, controller.clock, "added to workout") {
                controller.actions.flow.value?.items?.any { it.exerciseId == "squat" } == true
            }
            controller.clock.settle(scene)
            assertTrue(scene.hasDescription("Убрать: Приседание со штангой"))
            clickText(controller, "Изменить тренировку")
            controller.clock.settle(scene)
            assertEquals(AppScreen.EditWorkout, controller.state.screen)
            assertTrue(scene.hasText("Приседание со штангой"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun removesEmptyChosenAndKeepsItemWithSets() = withLocale(ru) {
        val set = WorkoutSet("s1", SetValues(weightGrams = 60_000, reps = 8), false)
        val controller = Controller(
            workout(
                items = listOf(
                    item("i-row", "row"),
                    item("i-squat", "squat", sets = listOf(set)),
                ),
            ),
        )
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            val gate = CompletableDeferred<Unit>()
            controller.actions.removeGate = gate

            search(controller, "Тяга штанги в наклоне")
            clickDescription(controller, "Убрать: Тяга штанги в наклоне")
            controller.clock.render(scene)
            assertTrue(scene.hasDescription("Добавить: Тяга штанги в наклоне"))
            assertEquals(listOf("i-row"), controller.actions.removed)
            gate.complete(Unit)
            waitUntil(scene, controller.clock, "removed from flow") {
                controller.actions.flow.value?.items?.none { it.id == "i-row" } == true
            }
            controller.clock.settle(scene)

            search(controller, "Приседание со штангой")
            clickDescription(controller, "Убрать: Приседание со штангой")
            assertTrue(scene.hasText("В упражнении уже есть подходы"))
            assertEquals(listOf("i-row"), controller.actions.removed)
            assertTrue(scene.hasDescription("Убрать: Приседание со штангой"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun pendingSetCountsAsSetOnRemove() = withLocale(ru) {
        val controller = Controller(
            workout(
                items = listOf(
                    item("i-row", "row"),
                    item("i-squat", "squat"),
                ),
            ),
        )
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            // Log a set that the flow has not delivered yet.
            controller.actions.deferEmit = true
            clickText(controller, "Тяга штанги в наклоне")
            waitUntil(scene, controller.clock, "log screen") {
                controller.state.screen == AppScreen.Log
            }
            controller.clock.settle(scene)
            controller.state.log = controller.state.log!!.copy(
                values = SetValues(weightGrams = 60_000, reps = 8),
            )
            controller.clock.render(scene)
            clickText(controller, "Записать подход 1")
            waitUntil(scene, controller.clock, "pending set") {
                controller.actions.current()?.items?.first { it.id == "i-row" }?.sets?.size == 1
            }
            controller.state.back()
            controller.clock.settle(scene)
            waitUntil(scene, controller.clock, "workout screen") {
                controller.state.screen == AppScreen.Workout
            }
            controller.clock.settle(scene)

            openPicker(controller)
            search(controller, "Тяга штанги в наклоне")
            clickDescription(controller, "Убрать: Тяга штанги в наклоне")
            assertTrue(scene.hasText("В упражнении уже есть подходы"))
            assertTrue(controller.actions.removed.isEmpty())
            assertTrue(scene.hasDescription("Убрать: Тяга штанги в наклоне"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun failingAddAndRemoveWritesRevertMarks() = withLocale(ru) {
        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            controller.actions.addError = IllegalStateException("add failed")
            addFromPicker(controller, "Приседание со штангой", settleAfter = false)
            waitUntil(scene, controller.clock, "add error message") {
                scene.hasText("Не удалось сохранить изменения")
            }
            assertTrue(scene.hasDescription("Добавить: Приседание со штангой"))
            controller.clock.settle(scene)

            controller.actions.addError = null
            addFromPicker(controller, "Приседание со штангой")
            waitUntil(scene, controller.clock, "added") {
                controller.actions.flow.value?.items?.any { it.exerciseId == "squat" } == true
            }
            controller.clock.settle(scene)

            controller.actions.removeError = IllegalStateException("remove failed")
            clickDescription(controller, "Убрать: Приседание со штангой")
            waitUntil(scene, controller.clock, "remove error message") {
                scene.hasText("Не удалось сохранить изменения") &&
                    scene.hasDescription("Убрать: Приседание со штангой")
            }
        } finally {
            controller.close()
        }
    }

    @Test
    fun removeAndAddAgainQuicklyEndsPresent() = withLocale(ru) {
        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            controller.actions.deferEmit = true
            val gate = CompletableDeferred<Unit>()
            controller.actions.addGate = gate

            addFromPicker(controller, "Приседание со штангой")
            assertTrue(scene.hasDescription("Убрать: Приседание со штангой"))

            // Remove the item while its addition has not returned an id yet.
            clickDescription(controller, "Убрать: Приседание со штангой")
            controller.clock.settle(scene)
            assertTrue(scene.hasDescription("Добавить: Приседание со штангой"))
            assertTrue(controller.actions.removed.isEmpty(), "Removal must wait for the addition")

            // Add it again before the first addition and the removal finish.
            addFromPicker(controller, "Приседание со штангой")
            assertTrue(scene.hasDescription("Убрать: Приседание со штангой"))

            gate.complete(Unit)
            waitUntil(scene, controller.clock, "all writes finished") {
                controller.actions.added.size == 2 && controller.actions.removed.size == 1
            }
            controller.actions.deliver()
            waitUntil(scene, controller.clock, "final flow state") {
                controller.actions.flow.value?.items?.any { it.exerciseId == "squat" } == true
            }
            controller.clock.settle(scene)
            assertEquals(listOf("added-0"), controller.actions.removed)
            assertTrue(scene.hasDescription("Убрать: Приседание со штангой"))
            val finalItems = controller.actions.flow.value!!.items
            assertEquals(1, finalItems.count { it.exerciseId == "squat" })
            assertEquals("added-1", finalItems.last().id)
        } finally {
            controller.close()
        }
    }

    @Test
    fun ownExerciseReturnsToWorkoutPickerAndAdds() = withLocale(ru) {
        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            openOwnFromPicker(controller)
            controller.state.own = controller.state.own.copy(
                name = "Своя тяга",
                group = MuscleGroup.BACK,
                kind = SetKind.WEIGHT_REPS,
            )
            controller.clock.render(scene)
            clickText(controller, "Создать упражнение")
            waitUntil(scene, controller.clock, "picker with own sheet") {
                controller.state.screen == AppScreen.Picker && controller.state.itemSheet.draft != null
            }
            controller.clock.settle(scene)
            assertTrue(scene.hasText("Своя тяга"))
            assertTrue(scene.hasText("Добавить в тренировку"))
            clickText(controller, "Добавить в тренировку")
            waitUntil(scene, controller.clock, "own added") {
                controller.actions.added.any { it.exerciseId == "own:0" }
            }
            controller.clock.settle(scene)
            assertTrue(scene.hasDescription("Убрать: Своя тяга"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun cardFromWorkoutPickerAddsWithSameRules() = withLocale(ru) {
        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            search(controller, "Приседание со штангой")
            clickText(controller, "Приседание со штангой")
            waitUntil(scene, controller.clock, "card") {
                controller.state.screen == AppScreen.Card && scene.hasText("Добавить в тренировку")
            }
            controller.clock.settle(scene)
            clickText(controller, "Добавить в тренировку")
            waitUntil(scene, controller.clock, "sheet over card") {
                controller.state.itemSheet.draft != null
            }
            controller.clock.settle(scene)
            clickText(controller, "Добавить в тренировку")
            waitUntil(scene, controller.clock, "added from card") {
                controller.actions.flow.value?.items?.any { it.exerciseId == "squat" } == true
            }
            controller.clock.settle(scene)
            assertTrue(scene.hasText("Добавлено"))
            assertEquals(
                listOf(AddCall("w1", "squat", 90, 2500, null, null)),
                controller.actions.added,
            )
            controller.state.back()
            controller.clock.settle(scene)
            assertEquals(AppScreen.Picker, controller.state.screen)
            assertTrue(scene.hasDescription("Убрать: Приседание со штангой"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun rotationKeepsModeSheetAndCard() = withLocale(ru) {
        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            search(controller, "Приседание со штангой")
            clickDescription(controller, "Добавить: Приседание со штангой")
            waitUntil(scene, controller.clock, "sheet open") {
                controller.state.itemSheet.draft != null
            }
            controller.clock.settle(scene)
            val saved = saveState(controller.state)
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
            assertEquals(AppScreen.Picker, restored.screen)
            assertTrue(restored.pickerForWorkout)
            assertFalse(restored.pickerForProgram)
            val sheetExercise = assertNotNull(restored.itemSheet.draft).exerciseId
            assertEquals("squat", sheetExercise)

            val secondActions = FakeWorkoutActions(controller.workout)
            val second = testScene(width = 390, height = 844, density = Density(1f)) {
                BybbApp(
                    state = restored,
                    programs = noPrograms,
                    ownExercises = controller.ownFlow,
                    actions = noProgramActions,
                    createExercise = controller.createExercise,
                    workoutActions = secondActions,
                    today = today,
                    dark = false,
                    workout = secondActions.flow,
                    exerciseNotes = noNotes,
                    now = { secondActions.now },
                    zone = TimeZone.UTC,
                )
            }
            val clock = Clock()
            try {
                waitUntil(second, clock, "restored sheet") {
                    second.hasText("Приседание со штангой") && second.hasText("Добавить в тренировку")
                }
                clock.settle(second)
                clock.click(second, second.nodeByText("Добавить в тренировку").boundsInRoot.center)
                waitUntil(second, clock, "restored add") {
                    secondActions.added.any { it.exerciseId == "squat" }
                }
                clock.settle(second)
            } finally {
                closeScene(second)
            }
        } finally {
            controller.close()
        }
    }

    @Test
    fun rotationWithCardAndEditPickerKeepsMode() = withLocale(ru) {
        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            search(controller, "Приседание со штангой")
            clickText(controller, "Приседание со штангой")
            waitUntil(scene, controller.clock, "card") { controller.state.screen == AppScreen.Card }
            controller.clock.settle(scene)
            val restoredCard = restoreState(controller.state)
            assertEquals(AppScreen.Card, restoredCard.screen)
            assertTrue(restoredCard.pickerForWorkout)
            restoredCard.back()
            assertEquals(AppScreen.Picker, restoredCard.screen)
            assertTrue(restoredCard.pickerForWorkout)
        } finally {
            controller.close()
        }

        val editController = Controller()
        try {
            openEdit(editController)
            val scene = editController.scene!!
            openPicker(editController)
            search(editController, "Приседание со штангой")
            clickDescription(editController, "Добавить: Приседание со штангой")
            waitUntil(scene, editController.clock, "edit sheet") {
                editController.state.itemSheet.draft != null
            }
            editController.clock.settle(scene)
            val restored = restoreState(editController.state)
            assertEquals(AppScreen.Picker, restored.screen)
            assertTrue(restored.pickerForEditWorkout)
            assertTrue(restored.pickerForWorkout)
            assertEquals("squat", restored.itemSheet.draft?.exerciseId)
            restored.back()
            assertEquals(AppScreen.Picker, restored.screen)
            restored.back()
            assertEquals(AppScreen.EditWorkout, restored.screen)
        } finally {
            editController.close()
        }
    }

    @Test
    fun backFromEachPlaceReturnsToWhereItWasOpened() = withLocale(ru) {
        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            search(controller, "Приседание со штангой")
            clickText(controller, "Приседание со штангой")
            waitUntil(scene, controller.clock, "card") { controller.state.screen == AppScreen.Card }
            controller.clock.settle(scene)
            clickText(controller, "Упражнения")
            controller.clock.settle(scene)
            assertEquals(AppScreen.Picker, controller.state.screen)

            clickDescription(controller, "Добавить: Приседание со штангой")
            waitUntil(scene, controller.clock, "sheet") { controller.state.itemSheet.draft != null }
            controller.clock.settle(scene)
            controller.state.back()
            controller.clock.settle(scene)
            assertNull(controller.state.itemSheet.draft)
            assertEquals(AppScreen.Picker, controller.state.screen)

            openOwnFromPicker(controller)
            controller.state.back()
            controller.clock.settle(scene)
            assertEquals(AppScreen.Picker, controller.state.screen)
            assertEquals("", controller.state.query)
        } finally {
            controller.close()
        }
    }

    private fun assertClosesToHome(open: (Controller, ImageComposeScene) -> Unit) {
        val controller = Controller()
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            open(controller, scene)
            controller.actions.flow.value = null
            waitUntil(scene, controller.clock, "closed to home") {
                controller.state.screen == AppScreen.Home && controller.state.workoutId == null
            }
            controller.clock.settle(scene)
            assertNull(controller.state.itemSheet.draft)
            assertNull(controller.state.card.id)
            assertEquals(AppScreen.Home, controller.state.screen)
        } finally {
            controller.close()
        }
    }

    @Test
    fun workoutEndedElsewhereClosesEverythingOverIt() = withLocale(ru) {
        assertClosesToHome { controller, _ -> openPicker(controller) }
        assertClosesToHome { controller, scene ->
            openPicker(controller)
            search(controller, "Приседание со штангой")
            clickText(controller, "Приседание со штангой")
            waitUntil(scene, controller.clock, "card") { controller.state.screen == AppScreen.Card }
            controller.clock.settle(scene)
        }
        assertClosesToHome { controller, scene ->
            openPicker(controller)
            search(controller, "Приседание со штангой")
            clickDescription(controller, "Добавить: Приседание со штангой")
            waitUntil(scene, controller.clock, "sheet") { controller.state.itemSheet.draft != null }
            controller.clock.settle(scene)
        }
        assertClosesToHome { controller, scene ->
            openPicker(controller)
            openOwnFromPicker(controller)
        }
    }

    @Test
    fun editOrderChangedThenNewItemIsAppended() = withLocale(ru) {
        val controller = Controller()
        try {
            openEdit(controller)
            val scene = controller.scene!!
            val handle = scene.nodeByDescription("Тяга штанги в наклоне: место 1 из 2")
            val action = handle.config[SemanticsActions.CustomActions].first { it.label == "Переместить ниже" }
            assertTrue(action.action())
            controller.clock.settle(scene)
            assertTrue(scene.hasDescription("Тяга штанги в наклоне: место 2 из 2"))

            // The flow appends an item that the local order does not know yet.
            controller.actions.flow.value = controller.workout.copy(
                items = controller.workout.items + item("i-squat", "squat"),
            )
            waitUntil(scene, controller.clock, "new item shown") {
                scene.hasText("Приседание со штангой")
            }
            controller.clock.settle(scene)
            assertTrue(scene.hasDescription("Приседание со штангой: место 3 из 3"))
        } finally {
            controller.close()
        }
    }

    @Test
    fun newItemStartsWithValuesFromLastResult() = withLocale(ru) {
        val last = LastResult(
            date = LocalDate(2026, 12, 21),
            sets = listOf(WorkoutSet("l1", SetValues(weightGrams = 65_000, reps = 6), false)),
        )
        val controller = Controller(
            workout(items = listOf(item("i-row", "row"))),
        )
        controller.actions.lastResults["squat"] = last
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            addFromPicker(controller, "Приседание со штангой")
            waitUntil(scene, controller.clock, "added item") {
                controller.actions.flow.value?.items?.any { it.exerciseId == "squat" } == true
            }
            controller.clock.settle(scene)
            controller.state.back()
            controller.clock.settle(scene)
            waitUntil(scene, controller.clock, "workout with new row") {
                controller.state.screen == AppScreen.Workout && scene.hasText("Прошлый раз")
            }
            controller.clock.settle(scene)
            val newRow = controller.actions.flow.value!!.items.first { it.exerciseId == "squat" }
            assertEquals(last, newRow.last)
            clickText(controller, "Приседание со штангой")
            waitUntil(scene, controller.clock, "log screen") {
                controller.state.screen == AppScreen.Log
            }
            controller.clock.settle(scene)
            val draft = assertNotNull(controller.state.log)
            assertEquals(newRow.id, draft.itemId)
            assertEquals(SetValues(weightGrams = 65_000, reps = 6), draft.values)
            assertFalse(draft.warmUp)
        } finally {
            controller.close()
        }
    }

    @Test
    fun newActivityStartsAtOnceFromTheWorkoutScreen() = withLocale(ru) {
        val last = LastResult(
            date = LocalDate(2026, 12, 21),
            sets = listOf(WorkoutSet("l1", SetValues(seconds = 1500), false)),
        )
        val controller = Controller(
            workout(items = listOf(item("i-row", "row"))),
        )
        controller.actions.lastResults["yoga"] = last
        try {
            openWorkout(controller)
            val scene = controller.scene!!
            openPicker(controller)
            clickText(controller, "Занятия")
            controller.clock.settle(scene)
            addFromPicker(controller, "Йога")
            waitUntil(scene, controller.clock, "added activity") {
                controller.actions.flow.value?.items?.any { it.exerciseId == "yoga" } == true
            }
            controller.clock.settle(scene)
            controller.state.back()
            controller.clock.settle(scene)
            waitUntil(scene, controller.clock, "workout with activity") {
                controller.state.screen == AppScreen.Workout && scene.hasText("Йога")
            }
            controller.clock.settle(scene)
            clickText(controller, "Йога")
            waitUntil(scene, controller.clock, "activity screen") {
                controller.state.screen == AppScreen.Activity
            }
            controller.clock.settle(scene)
            assertTrue(scene.hasText("Прошлый раз"))
            assertEquals(last, controller.actions.flow.value!!.items.last().last)
        } finally {
            controller.close()
        }
    }

    @Test
    fun restoredScreensStayWhileOwnExercisesArriveLate() = withLocale(ru) {
        val ownExercise = ownEntry("own-x", "Своя тяга")
        val ownYoga = CatalogExercise(
            id = "own-yoga",
            section = CatalogSection.ACTIVITY,
            group = null,
            kind = SetKind.TIME,
            equipment = Equipment.NONE,
            move = "row",
            nameEn = "Своя йога",
            nameRu = "Своя йога",
            synonyms = emptyList(),
            own = true,
            color = null,
        )
        val running = workout(
            items = listOf(item("i-x", "own-x"), item("i-yoga", "own-yoga")),
        )
        val finished = FinishedWorkout(
            id = "w1",
            programId = "p1",
            name = "Своя",
            color = ProgramColor.MAIN.first(),
            startedAt = start,
            finishedAt = Instant.parse("2026-12-24T18:30:00Z"),
            offset = UtcOffset(seconds = 0),
            note = "",
            items = listOf(
                item(
                    "i-x",
                    "own-x",
                    sets = listOf(
                        WorkoutSet(
                            "s1",
                            SetValues(weightGrams = 60_000, reps = 8),
                            warmUp = false,
                        ),
                    ),
                ),
                item("i-yoga", "own-yoga"),
            ),
        )

        fun check(
            screen: AppScreen,
            prepare: AppState.() -> Unit,
            text: String,
        ) {
            val restored = restoreState(
                AppState().apply {
                    openWorkout("w1")
                    prepare()
                },
            )
            assertEquals(screen, restored.screen)
            val ownFlow = MutableSharedFlow<List<CatalogExercise>>(replay = 1)
            val actions = FakeWorkoutActions(running)
            val clock = Clock()
            val scene = testScene(width = 390, height = 844, density = Density(1f)) {
                BybbApp(
                    state = restored,
                    programs = noPrograms,
                    ownExercises = ownFlow,
                    actions = noProgramActions,
                    createExercise = { error("Not used") },
                    workoutActions = actions,
                    today = today,
                    dark = false,
                    workout = actions.flow,
                    exerciseNotes = noNotes,
                    now = { actions.now },
                    zone = TimeZone.UTC,
                    finishedWorkout = { id -> flowOf(finished.takeIf { it.id == id }) },
                    bestBefore = { flowOf(emptyMap()) },
                )
            }
            try {
                repeat(10) { clock.render(scene) }
                assertEquals(
                    screen,
                    restored.screen,
                    "screen closed before the own exercises arrived",
                )
                ownFlow.tryEmit(listOf(ownExercise, ownYoga))
                waitUntil(scene, clock, "content of $screen") {
                    scene.hasText(text)
                }
                assertEquals(screen, restored.screen)
            } finally {
                closeScene(scene)
            }
        }

        check(AppScreen.Activity, { openActivity("i-yoga") }, "Своя йога")
        check(AppScreen.Log, { openLog(running.items.first(), SetKind.WEIGHT_REPS) }, "Своя тяга")
        check(AppScreen.Picker, { openPicker() }, "Своя тяга")
        check(
            AppScreen.Card,
            {
                openPicker()
                openCard("own-x")
            },
            "Своя тяга",
        )
        check(AppScreen.EditWorkout, { openEditWorkout() }, "Своя тяга")
        check(AppScreen.Summary, { openSummary("w1") }, "Своя тяга")
    }
}
