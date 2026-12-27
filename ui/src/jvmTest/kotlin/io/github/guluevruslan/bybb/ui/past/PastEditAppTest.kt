package io.github.guluevruslan.bybb.ui.past

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.FinishedWorkout
import io.github.guluevruslan.bybb.data.HistoryWorkout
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
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogField
import io.github.guluevruslan.bybb.ui.picker.PickerGroup
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class PastEditAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")
    private val offset = UtcOffset(seconds = 0)

    private fun set(
        id: String,
        weight: Int? = null,
        reps: Int? = null,
        seconds: Int? = null,
        meters: Int? = null,
        warmUp: Boolean = false,
    ) = WorkoutSet(id, SetValues(weight, reps, seconds, meters), warmUp)

    private fun item(
        id: String,
        exerciseId: String,
        sets: List<WorkoutSet> = emptyList(),
        plannedMinutes: Int? = null,
    ) = WorkoutItem(
        id = id,
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = plannedMinutes,
        done = true,
        sets = sets,
        last = null,
    )

    private fun mainItems() = listOf(
        item(
            "i-row",
            "row",
            listOf(
                set("s-warm", weight = 40_000, reps = 10, warmUp = true),
                set("s1", weight = 60_000, reps = 8),
                set("s2", weight = 62_500, reps = 5),
            ),
        ),
        item("i-pullup", "pullup", listOf(set("s3", reps = 12), set("s4", reps = 10))),
        item("i-plank", "plank", listOf(set("s5", seconds = 80))),
        item("i-dist", "own:dist", listOf(set("s6", seconds = 120, meters = 500))),
        item("i-yoga", "yoga", listOf(set("s7", seconds = 1800))),
        item("i-walk", "walk", listOf(set("s8", seconds = 25))),
        item("i-squat", "squat"),
        item("i-stretch", "stretch", plannedMinutes = 45),
        item("i-missing", "missing", listOf(set("s9", weight = 10_000, reps = 5))),
    )

    private fun finished(
        items: List<WorkoutItem> = mainItems(),
        minutes: Int = 61,
    ) = FinishedWorkout(
        id = "w1",
        programId = null,
        name = "Спина",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        finishedAt = startedAt + minutes.minutes,
        offset = offset,
        note = "",
        items = items,
    )

    private fun historyWorkout() = HistoryWorkout(
        id = "w1",
        name = "Спина",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        finishedAt = startedAt + 61.minutes,
        offset = offset,
    )

    private data class MinutesCall(val workoutId: String, val minutes: Int)
    private data class AddCall(
        val itemId: String,
        val kind: SetKind,
        val values: SetValues,
        val warmUp: Boolean,
    )
    private data class CorrectCall(
        val setId: String,
        val kind: SetKind,
        val values: SetValues,
        val warmUp: Boolean,
    )
    private data class ActivityCall(val itemId: String, val seconds: Int)

    private class RecordingActions(
        private val finishedFlow: MutableStateFlow<FinishedWorkout?>,
    ) : WorkoutActions {
        val minutesCalls = mutableListOf<MinutesCall>()
        val itemCalls = mutableListOf<Pair<String, String>>()
        val addCalls = mutableListOf<AddCall>()
        val correctCalls = mutableListOf<CorrectCall>()
        val activityCalls = mutableListOf<ActivityCall>()
        val deleteCalls = mutableListOf<String>()
        val order = mutableListOf<String>()
        val calls: Int
            get() = minutesCalls.size + itemCalls.size + addCalls.size + correctCalls.size +
                activityCalls.size + deleteCalls.size
        var gate: CompletableDeferred<Unit>? = null
        var error: Exception? = null
        var setErrorOnce: Exception? = null
        var deleteResult: Boolean = true
        private var nextId = 0

        private suspend fun pause() {
            gate?.await()
            error?.let { throw it }
        }

        private fun update(change: (FinishedWorkout) -> FinishedWorkout) {
            finishedFlow.value = finishedFlow.value?.let(change)
        }

        override suspend fun setFinishedMinutes(workoutId: String, minutes: Int) {
            minutesCalls += MinutesCall(workoutId, minutes)
            pause()
            update { workout ->
                if (workout.id == workoutId) {
                    workout.copy(finishedAt = workout.startedAt + minutes.minutes)
                } else {
                    workout
                }
            }
        }

        override suspend fun addFinishedItem(workoutId: String, exerciseId: String): String {
            itemCalls += workoutId to exerciseId
            order += "item:$exerciseId"
            pause()
            val current = finishedFlow.value
            if (current == null || current.id != workoutId) {
                throw IllegalArgumentException("Finished workout $workoutId does not exist")
            }
            val existing = current.items.firstOrNull { it.exerciseId == exerciseId }?.id
            if (existing != null) return existing
            val id = "new-item-${nextId++}"
            update { workout ->
                workout.copy(
                    items = workout.items + WorkoutItem(
                        id = id,
                        exerciseId = exerciseId,
                        restSeconds = null,
                        weightStepGrams = null,
                        prepSeconds = null,
                        plannedMinutes = null,
                        done = true,
                        sets = emptyList(),
                        last = null,
                    ),
                )
            }
            return id
        }

        override suspend fun addFinishedSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String {
            addCalls += AddCall(itemId, kind, values, warmUp)
            order += "set:$itemId"
            pause()
            setErrorOnce?.let {
                setErrorOnce = null
                throw it
            }
            val id = "added-${nextId++}"
            update { workout ->
                workout.copy(
                    items = workout.items.map { item ->
                        if (item.id == itemId) {
                            item.copy(sets = item.sets + WorkoutSet(id, values, warmUp))
                        } else {
                            item
                        }
                    },
                )
            }
            return id
        }

        override suspend fun correctFinishedSet(
            setId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ) {
            correctCalls += CorrectCall(setId, kind, values, warmUp)
            pause()
            update { workout ->
                workout.copy(
                    items = workout.items.map { item ->
                        item.copy(
                            sets = item.sets.map { set ->
                                if (set.id == setId) WorkoutSet(setId, values, warmUp) else set
                            },
                        )
                    },
                )
            }
        }

        override suspend fun setFinishedActivity(itemId: String, seconds: Int) {
            activityCalls += ActivityCall(itemId, seconds)
            order += "activity:$itemId"
            pause()
            update { workout ->
                workout.copy(
                    items = workout.items.map { item ->
                        if (item.id != itemId) {
                            item
                        } else {
                            val id = item.sets.lastOrNull()?.id ?: "activity-${nextId++}"
                            item.copy(
                                sets = listOf(WorkoutSet(id, SetValues(seconds = seconds), false)),
                            )
                        }
                    },
                )
            }
        }

        override suspend fun deleteFinishedSet(setId: String): Boolean {
            deleteCalls += setId
            pause()
            if (!deleteResult) return false
            update { workout ->
                workout.copy(
                    items = workout.items.mapNotNull { item ->
                        if (item.sets.none { it.id == setId }) {
                            item
                        } else {
                            val left = item.sets.filterNot { it.id == setId }
                            if (left.isEmpty()) null else item.copy(sets = left)
                        }
                    },
                )
            }
            return true
        }

        override suspend fun start(programId: String): String = error("Not used")
        override suspend fun finish(id: String) = error("Not used")
        override suspend fun cancel(id: String) = error("Not used")
        override suspend fun logSet(
            itemId: String,
            kind: SetKind,
            values: SetValues,
            warmUp: Boolean,
        ): String = error("Not used")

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
    }

    private object NoProgramActions : ProgramActions {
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

    private class Clock {
        var time = 0L
        fun render(scene: ImageComposeScene, frames: Int = 1) {
            repeat(frames) {
                time += 16_000_000L
                scene.frame(time)
            }
        }

        fun settle(scene: ImageComposeScene) = render(scene, 20)

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.sendPointerEvent(PointerEventType.Press, androidx.compose.ui.geometry.Offset(x, y))
            render(scene)
            scene.sendPointerEvent(PointerEventType.Release, androidx.compose.ui.geometry.Offset(x, y))
            render(scene)
        }
    }

    private class Harness(
        items: List<WorkoutItem>,
        minutes: Int = 61,
        private val width: Int = 390,
        private val height: Int = 844,
        val state: AppState = AppState().apply {
            openHistory()
            openPastWorkout("w1")
        },
    ) {
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(
            FinishedWorkout(
                id = "w1",
                programId = null,
                name = "Спина",
                color = ProgramColor.MAIN.first(),
                startedAt = Instant.parse("2026-12-24T18:00:00Z"),
                finishedAt = Instant.parse("2026-12-24T18:00:00Z") + minutes.minutes,
                offset = UtcOffset(seconds = 0),
                note = "",
                items = items,
            ),
        )
        val actions = RecordingActions(finishedFlow)
        private val historyFlow = MutableStateFlow(
            listOf(
                HistoryWorkout(
                    id = "w1",
                    name = "Спина",
                    color = ProgramColor.MAIN.first(),
                    startedAt = Instant.parse("2026-12-24T18:00:00Z"),
                    finishedAt = Instant.parse("2026-12-24T18:00:00Z") + minutes.minutes,
                    offset = UtcOffset(seconds = 0),
                ),
            ),
        )
        private val ownExercises = MutableStateFlow(
            listOf(
                CatalogExercise(
                    id = "own:dist",
                    section = CatalogSection.EXERCISE,
                    group = MuscleGroup.CARDIO,
                    kind = SetKind.DISTANCE_TIME,
                    equipment = Equipment.NONE,
                    move = "walk",
                    nameEn = "Sprint",
                    nameRu = "Спринт",
                    synonyms = emptyList(),
                    own = true,
                ),
            ),
        )
        private var nextOwn = 0
        private val createExercise: suspend (NewExercise) -> String = { new ->
            val id = "own:new${nextOwn++}"
            val activity = new.section == CatalogSection.ACTIVITY
            val entry = CatalogExercise(
                id = id,
                section = new.section,
                group = if (activity) null else new.group,
                kind = if (activity) SetKind.TIME else new.kind,
                equipment = Equipment.NONE,
                move = new.move ?: "none",
                nameEn = new.name,
                nameRu = new.name,
                synonyms = emptyList(),
                own = true,
                color = new.color,
            )
            ownExercises.value = ownExercises.value + entry
            id
        }
        private val programs = MutableStateFlow(emptyList<Program>())
        private val workout = MutableStateFlow<Workout?>(null)
        private val notes = MutableStateFlow<Map<String, String>>(emptyMap())
        private val finishedLookup: (String) -> Flow<FinishedWorkout?> = { id ->
            finishedFlow.map { value -> value?.takeIf { it.id == id } }
        }
        private val bestLookup: (String) -> Flow<Map<String, Int>> = { flowOf(emptyMap()) }
        private val fixedNow: () -> Instant = { Instant.parse("2026-12-24T18:24:00Z") }
        val clock = Clock()
        val scene = testScene(width = width, height = height, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = ownExercises,
                workout = workout,
                exerciseNotes = notes,
                actions = NoProgramActions,
                createExercise = createExercise,
                workoutActions = actions,
                today = LocalDate(2026, 12, 24),
                dark = false,
                now = fixedNow,
                finishedWorkout = finishedLookup,
                bestBefore = bestLookup,
                history = historyFlow,
            )
        }

        fun render(frames: Int = 1) = clock.render(scene, frames)
        fun settle() = clock.settle(scene)
        fun close() = scene.closeFrames()

        fun waitUntil(condition: () -> Boolean) {
            repeat(120) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun waitForContent() = waitUntil {
            scene.nodes().any { node -> node.text().isNotEmpty() || node.description().isNotEmpty() }
        }

        fun nodeByText(text: String): SemanticsNode = findNode(
            "Node '$text' was not found; texts: ${scene.nodes().map { it.text() }.filter { it.isNotEmpty() }}",
        ) { node -> node.text() == text }

        fun nodeContaining(text: String): SemanticsNode = findNode(
            "Node containing '$text' was not found",
        ) { node -> node.text().contains(text) }

        fun nodeByDescription(description: String): SemanticsNode = findNode(
            "Node with description '$description' was not found",
        ) { node -> node.description() == description }

        fun nodeByTextStarting(prefix: String): SemanticsNode = findNode(
            "Node starting with '$prefix' was not found; texts: " +
                "${scene.nodes().map { it.text() }.filter { it.isNotEmpty() }}",
        ) { node -> node.text().startsWith(prefix) }

        private fun findNode(errorMessage: String, predicate: (SemanticsNode) -> Boolean): SemanticsNode {
            fun candidate(): SemanticsNode? =
                scene.nodes().firstOrNull { node -> predicate(node) && visible(node) }
                    ?: scene.nodes().firstOrNull(predicate)
            var node = candidate() ?: error(errorMessage)
            var attempts = 0
            while (!fullyVisible(node) && attempts < 80) {
                val top = node.positionInRoot.y
                val bottom = top + node.size.height
                val delta = when {
                    top < 0f -> -10f
                    bottom > height -> 10f
                    else -> 0f
                }
                if (delta == 0f) break
                val before = node.positionInRoot
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(width / 2f, height / 2f),
                    scrollDelta = Offset(0f, delta),
                )
                clock.settle(scene)
                node = candidate() ?: error(errorMessage)
                attempts++
                if (node.positionInRoot == before) break
            }
            assertTrue(visible(node), "$errorMessage (still not visible after scrolling)")
            return node
        }

        fun visible(node: SemanticsNode): Boolean =
            node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f

        fun fullyVisible(node: SemanticsNode): Boolean {
            val bounds = node.boundsInRoot
            return bounds.width > 0f && bounds.height > 0f &&
                kotlin.math.abs(bounds.width - node.size.width) < 0.5f &&
                kotlin.math.abs(bounds.height - node.size.height) < 0.5f
        }

        fun click(node: SemanticsNode, settle: Boolean = true) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
            if (settle) clock.settle(scene) else clock.render(scene, 2)
        }

        fun clickText(text: String, settle: Boolean = true) =
            click(nodeByText(text), settle = settle)

        fun clickDescription(description: String, settle: Boolean = true) =
            click(nodeByDescription(description), settle = settle)

        fun warmUpNode(): SemanticsNode = scene.nodes().firstOrNull { node ->
            node.text() == "Разминка" &&
                SemanticsProperties.Selected in node.config &&
                visible(node)
        } ?: error("Warm-up button was not found")

        fun warmUpSelected(): Boolean = warmUpNode().config[SemanticsProperties.Selected]

        fun clickWarmUp(settle: Boolean = true) = click(warmUpNode(), settle = settle)

        fun openEdit() {
            waitForContent()
            waitUntil { scene.nodes().any { it.text() == "Что сделано" } }
            waitUntil { scene.nodes().any { it.text() == "Изменить" } }
            settle()
            clickText("Изменить")
            waitUntil { state.screen == AppScreen.EditPast }
            waitUntil { scene.nodes().any { it.text() == "Изменить тренировку" } }
            settle()
        }

        fun openSet(description: String, button: String = "Сохранить") {
            clickDescription(description)
            waitUntil { state.pastEdit != null }
            waitUntil { scene.nodes().any { it.text() == button } }
            settle()
        }

        fun openDuration() {
            click(nodeContaining("Длительность"))
            waitUntil { state.pastEdit?.target == PastTarget.Duration }
            waitUntil { scene.nodes().any { it.text() == "Длительность тренировки" } }
            settle()
        }

        fun save(label: String = "Сохранить") {
            clickText(label)
            waitUntil { state.pastEdit == null }
            settle()
        }

        fun scrollUntilText(text: String): SemanticsNode {
            repeat(120) {
                scene.nodes().firstOrNull { it.text() == text && visible(it) }?.let { return it }
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(width / 2f, height / 2f),
                    scrollDelta = Offset(0f, 200f),
                )
                clock.settle(scene)
            }
            return nodeByText(text)
        }

        fun scrollUntilDescription(description: String): SemanticsNode {
            repeat(80) {
                scene.nodes().firstOrNull {
                    it.description() == description && visible(it)
                }?.let { return it }
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(width / 2f, height / 2f),
                    scrollDelta = Offset(0f, 10f),
                )
                clock.settle(scene)
            }
            return nodeByDescription(description)
        }

        fun scrollUntilTextStarting(prefix: String): SemanticsNode {
            repeat(80) {
                scene.nodes().firstOrNull {
                    it.text().startsWith(prefix) && visible(it)
                }?.let { return it }
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(width / 2f, height / 2f),
                    scrollDelta = Offset(0f, 10f),
                )
                clock.settle(scene)
            }
            return nodeByTextStarting(prefix)
        }

        fun openAddPicker() {
            clickText("Добавить упражнение")
            waitUntil { state.screen == AppScreen.Picker && state.pickerForPast }
            waitUntil { scene.nodes().any { it.text() == "Упражнения" } }
            waitUntil { scene.nodes().any { it.text().contains("Для тренировки") } }
            settle()
        }

        fun openAddFromPicker(name: String, activity: Boolean = false) {
            openAddPicker()
            if (activity) {
                clickText("Занятия")
                waitUntil { state.section == CatalogSection.ACTIVITY }
                settle()
            }
            state.query = name
            settle()
            click(scrollUntilDescription("Добавить: $name"))
            waitUntil { state.pastEdit != null && state.screen == AppScreen.EditPast }
            waitUntil {
                scene.nodes().any {
                    it.text() == "Новый подход" || it.text() == "Время занятия"
                }
            }
            settle()
        }
    }

    private fun withHarness(
        items: List<WorkoutItem> = mainItems(),
        width: Int = 390,
        height: Int = 844,
        block: (Harness) -> Unit,
    ) {
        withLocale(ru) {
            val h = Harness(items, width = width, height = height)
            try {
                block(h)
            } finally {
                h.close()
            }
        }
    }

    @Test
    fun editPastOnlyOpensFromPastSummaryAndBackStopsAtEachLayer() {
        val state = AppState()
        state.openEditPast()
        assertEquals(AppScreen.Home, state.screen)

        state.openSummary("w1")
        state.openEditPast()
        assertEquals(AppScreen.Summary, state.screen)
        state.goHome()

        state.openHistory()
        state.openPastWorkout("w1")
        state.openProgramMenu()
        state.openEditPast()
        assertEquals(AppScreen.Summary, state.screen)
        state.closeMenu()
        state.openSummaryNote("Note")
        state.openEditPast()
        assertEquals(AppScreen.Summary, state.screen)
        state.closeSummaryNote()

        state.openEditPast()
        assertEquals(AppScreen.EditPast, state.screen)
        assertEquals(
            listOf(
                "Home",
                "Home/History",
                "Home/History/Summary:w1",
                "Home/History/Summary:w1/EditPast:w1",
            ),
            state.screenPaths,
        )
        val draft = LogDraft(
            itemId = "i-row",
            kind = SetKind.WEIGHT_REPS,
            weightStepGrams = null,
            values = SetValues(weightGrams = 60_000, reps = 8),
        )
        // On the summary the sheet does not open.
        state.back()
        state.openPastEdit(PastTarget.Set("i-row", "s1"), draft)
        assertNull(state.pastEdit)
        state.openEditPast()
        state.openPastEdit(PastTarget.Set("i-row", "s1"), draft)
        val firstId = state.pastId
        assertNotNull(state.pastEdit)
        state.changePastDraft(draft.open(LogField.FIRST).digit('7'))
        state.back()
        assertNotNull(state.pastEdit)
        assertNull(state.pastEdit?.draft?.field)
        assertEquals(7000, state.pastEdit?.draft?.values?.weightGrams)
        state.back()
        assertNull(state.pastEdit)
        assertEquals(AppScreen.EditPast, state.screen)
        state.back()
        assertEquals(AppScreen.Summary, state.screen)
        assertEquals(listOf("Home", "Home/History", "Home/History/Summary:w1"), state.screenPaths)

        // A second opening gets a new token.
        state.openEditPast()
        state.openPastEdit(PastTarget.Duration, draft)
        assertTrue(state.pastId != firstId)
    }

    @Test
    fun editScreenShowsDurationSetsAndSemantics() = withHarness { h ->
        h.openEdit()
        val texts = h.scene.nodes().map { it.text() }
        assertTrue(texts.any { it == "Итог тренировки" })
        assertTrue(texts.any { it.contains("Длительность") && it.contains("61 минута") })
        assertTrue("Приседание со штангой" in texts)
        assertTrue(texts.none { "missing" in it })
        val durationRow = h.nodeContaining("Длительность")
        assertTrue(durationRow.boundsInRoot.height >= 56f)

        h.nodeByDescription("Тяга штанги в наклоне, разминка: исправить")
        h.nodeByDescription("Тяга штанги в наклоне, подход 1: исправить")
        h.nodeByDescription("Тяга штанги в наклоне, подход 2: исправить")
        h.nodeByDescription("Подтягивания, подход 2: исправить")
        h.nodeByDescription("Спринт, подход 1: исправить")
        h.nodeByDescription("Йога, подход 1: исправить")
        assertTrue(h.scene.nodes().none { it.description() == "Йога: добавить время" })
    }

    @Test
    fun editScreenButtonsHaveSizesAndAddButtonsForAllItems() = withHarness { h ->
        h.openEdit()
        val warmUpButton = h.nodeByDescription("Тяга штанги в наклоне, разминка: исправить")
        assertTrue(warmUpButton.boundsInRoot.height >= 46f)
        assertTrue(warmUpButton.boundsInRoot.width >= 44f)
        h.nodeByDescription("Тяга штанги в наклоне: добавить подход")
        h.nodeByDescription("Подтягивания: добавить подход")
        h.nodeByDescription("Приседание со штангой: добавить подход")
        h.nodeByDescription("Растяжка: добавить время")
        assertTrue(h.scene.nodes().none { it.description() == "Йога: добавить время" })
        assertTrue(h.scene.nodes().any { it.text() == "Время" })
        assertTrue(h.scene.nodes().any { it.text() == "Подход" })

        h.click(h.nodeByText("Итог тренировки"))
        h.waitUntil { h.state.screen == AppScreen.Summary }
        assertEquals(
            listOf("Home", "Home/History", "Home/History/Summary:w1"),
            h.state.screenPaths,
        )
    }

    @Test
    fun landscapeSheetShowsBlocksStepsAndFooterButtons() = withHarness(width = 844, height = 390) { h ->
        h.openEdit()
        h.openSet("Тяга штанги в наклоне, подход 1: исправить")

        val save = h.scene.nodes().first { it.text() == "Сохранить" }
        val delete = h.scene.nodes().first { it.text() == "Удалить подход" }
        assertTrue(h.fullyVisible(save), "Save is clipped")
        assertTrue(h.fullyVisible(delete), "Delete is clipped")
        assertTrue(save.boundsInRoot.height >= 48f)
        assertTrue(delete.boundsInRoot.height >= 48f)
        assertTrue(save.boundsInRoot.top >= 0f && save.boundsInRoot.bottom <= 390f)
        assertTrue(delete.boundsInRoot.top >= 0f && delete.boundsInRoot.bottom <= 390f)
        val footerTop = minOf(save.boundsInRoot.top, delete.boundsInRoot.top)

        val descriptions = listOf(
            "Вес, кг: Меньше",
            "Вес, кг: Больше",
            "Повторы: Меньше",
            "Повторы: Больше",
        )
        descriptions.forEach { description ->
            val node = h.scene.nodes().first { it.description() == description }
            assertTrue(h.fullyVisible(node), "$description is clipped")
            assertTrue(node.boundsInRoot.bottom <= footerTop, "$description is below the footer")
        }
        listOf("60", "8").forEach { text ->
            val node = h.scene.nodes().first { it.text() == text && h.fullyVisible(it) }
            assertTrue(node.boundsInRoot.bottom <= footerTop, "$text is below the footer")
        }
        val title = h.scene.nodes().first { it.text() == "Тяга штанги в наклоне" }
        assertTrue(h.fullyVisible(title), "The title is clipped")
    }

    @Test
    fun editPillIsAbsentOnFreshSummary() = withLocale(ru) {
        val finishedFlow = MutableStateFlow<FinishedWorkout?>(finished())
        val state = AppState().apply { openSummary("w1") }
        val programs = MutableStateFlow(emptyList<Program>())
        val own = MutableStateFlow(emptyList<CatalogExercise>())
        val workout = MutableStateFlow<Workout?>(null)
        val notes = MutableStateFlow<Map<String, String>>(emptyMap())
        val actions = RecordingActions(finishedFlow)
        val finishedLookup: (String) -> Flow<FinishedWorkout?> = { id ->
            finishedFlow.map { value -> value?.takeIf { it.id == id } }
        }
        val bestLookup: (String) -> Flow<Map<String, Int>> = { flowOf(emptyMap()) }
        val fixedNow: () -> Instant = { Instant.parse("2026-12-24T18:24:00Z") }
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = own,
                workout = workout,
                exerciseNotes = notes,
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = actions,
                today = LocalDate(2026, 12, 24),
                dark = false,
                now = fixedNow,
                finishedWorkout = finishedLookup,
                bestBefore = bestLookup,
            )
        }
        try {
            val clock = Clock()
            var found = false
            for (frame in 0 until 120) {
                clock.render(scene)
                if (scene.nodes().any { it.text() == "Что сделано" }) {
                    found = true
                    break
                }
            }
            assertTrue(found)
            clock.settle(scene)
            assertTrue(scene.nodes().none { it.text() == "Изменить" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun correctsWeightWithStepsAndKeypadTyping() = withHarness { h ->
        h.openEdit()
        h.openSet("Тяга штанги в наклоне, подход 1: исправить")
        assertTrue(h.scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
        assertTrue(h.scene.nodes().any { it.text() == "Подход 1" })
        assertTrue(h.scene.nodes().any { it.text() == "Вес, кг" })
        assertTrue(h.scene.nodes().any { it.text() == "Повторы" })
        assertTrue(h.scene.nodes().any { it.text() == "Удалить подход" })
        assertEquals(false, h.warmUpSelected())

        h.clickDescription("Вес, кг: Больше")
        h.clickDescription("Вес, кг: Меньше")
        h.clickText("60")
        h.waitUntil { h.scene.nodes().any { it.text() == "Далее" } }
        h.clickText("7")
        h.clickText("5", settle = false)
        h.clickText("Далее")
        h.clickText("Готово")
        h.clickText("Сохранить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()

        assertEquals(
            listOf(
                CorrectCall(
                    setId = "s1",
                    kind = SetKind.WEIGHT_REPS,
                    values = SetValues(weightGrams = 75_000, reps = 8),
                    warmUp = false,
                ),
            ),
            h.actions.correctCalls,
        )
        h.waitUntil { h.scene.nodes().any { it.text() == "75×8" } }
    }

    @Test
    fun correctsRepsTimeAndDistance() = withHarness { h ->
        h.openEdit()

        h.openSet("Подтягивания, подход 1: исправить")
        assertTrue(h.scene.nodes().any { it.text() == "Повторы" })
        h.clickText("12")
        h.clickText("5")
        h.clickText("0")
        h.clickText("Готово")
        h.save()
        assertEquals(
            CorrectCall("s3", SetKind.REPS, SetValues(reps = 50), false),
            h.actions.correctCalls.last(),
        )
        h.waitUntil { h.scene.nodes().any { it.text() == "50" } }

        h.openSet("Планка, подход 1: исправить")
        assertTrue(h.scene.nodes().any { it.text() == "Время" })
        assertTrue(h.scene.nodes().none { it.text() == "Цель" })
        h.clickText("1:20")
        h.clickText("3")
        h.clickText("0")
        h.clickText("Готово")
        h.save()
        assertEquals(
            CorrectCall("s5", SetKind.TIME, SetValues(seconds = 30), false),
            h.actions.correctCalls.last(),
        )
        h.waitUntil { h.scene.nodes().any { it.text() == "0:30" } }

        h.openSet("Спринт, подход 1: исправить")
        assertTrue(h.scene.nodes().any { it.text() == "Дистанция, м" })
        assertTrue(h.scene.nodes().any { it.text() == "Время" })
        assertTrue(h.scene.nodes().none { it.text() == "Цель" })
        h.clickText("500")
        h.clickText("6")
        h.clickText("0")
        h.clickText("0")
        h.clickText("Далее")
        h.clickText("Готово")
        h.save()
        assertEquals(
            CorrectCall(
                "s6",
                SetKind.DISTANCE_TIME,
                SetValues(seconds = 120, meters = 600),
                false,
            ),
            h.actions.correctCalls.last(),
        )
        h.waitUntil { h.scene.nodes().any { it.text() == "600 м за 2:00" } }
        assertEquals(3, h.actions.calls)
    }

    @Test
    fun correctsActivityAndDurationInMinutes() = withHarness { h ->
        h.openEdit()

        h.openSet("Йога, подход 1: исправить")
        assertTrue(h.scene.nodes().any { it.text() == "Йога" })
        assertTrue(h.scene.nodes().any { it.text() == "Время занятия" })
        assertTrue(h.scene.nodes().any { it.text() == "Минуты" })
        assertTrue(h.scene.nodes().none { it.text() == "Разминка" })
        assertTrue(h.scene.nodes().any { it.text() == "Удалить занятие" })
        assertTrue(h.scene.nodes().any { it.text() == "30" })
        h.clickDescription("Минуты: Больше")
        h.clickText("35")
        h.clickText("Готово")
        h.save()
        assertEquals(listOf(ActivityCall("i-yoga", 2100)), h.actions.activityCalls)
        h.waitUntil { h.scene.nodes().any { it.text() == "35 минут" } }

        // Seconds are kept when the rounded minutes did not change.
        h.openSet("Ходьба, подход 1: исправить")
        assertTrue(h.scene.nodes().any { it.text() == "1" })
        assertTrue(h.scene.nodes().any { it.text() == "Время занятия" })
        h.save()
        assertEquals(1, h.actions.activityCalls.size)
        h.waitUntil { h.scene.nodes().any { it.text() == "25 с" } }

        h.openDuration()
        assertTrue(h.scene.nodes().any { it.text() == "Длительность тренировки" })
        assertTrue(h.scene.nodes().any { it.text() == "Минуты" })
        assertTrue(h.scene.nodes().none { it.text() == "Разминка" })
        assertTrue(h.scene.nodes().none { it.text().startsWith("Удалить") })
        h.clickText("61")
        h.clickText("6")
        h.clickDescription("Минуты: Меньше")
        h.waitUntil { h.state.pastEdit?.draft?.minutes?.value == 5 }
        h.clickText("Готово")
        h.save()
        assertEquals(listOf(MinutesCall("w1", 5)), h.actions.minutesCalls)
        h.waitUntil {
            h.scene.nodes().any {
                it.text().contains("Длительность") && it.text().contains("5 минут")
            }
        }
        assertEquals(1, h.actions.activityCalls.size)
    }

    @Test
    fun addsSetsAndActivityTime() = withHarness { h ->
        h.openEdit()

        h.openSet("Приседание со штангой: добавить подход", button = "Добавить")
        assertTrue(h.scene.nodes().any { it.text() == "Приседание со штангой" })
        assertTrue(h.scene.nodes().any { it.text() == "Новый подход" })
        assertTrue(h.scene.nodes().none { it.text() == "Удалить подход" })
        assertTrue(h.scene.nodes().any { it.text() == "20" })
        assertTrue(h.scene.nodes().any { it.text() == "10" })
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(
            AddCall(
                "i-squat",
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 20_000, reps = 10),
                false,
            ),
            h.actions.addCalls.last(),
        )
        h.waitUntil {
            h.scene.nodes().any {
                it.description() == "Приседание со штангой, подход 1: исправить"
            }
        }

        h.openSet("Подтягивания: добавить подход", button = "Добавить")
        assertTrue(h.scene.nodes().any { it.text() == "10" })
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(
            AddCall("i-pullup", SetKind.REPS, SetValues(reps = 10), false),
            h.actions.addCalls.last(),
        )

        h.openSet("Планка: добавить подход", button = "Добавить")
        assertTrue(h.scene.nodes().any { it.text() == "1:20" })
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(
            AddCall("i-plank", SetKind.TIME, SetValues(seconds = 80), false),
            h.actions.addCalls.last(),
        )

        h.openSet("Спринт: добавить подход", button = "Добавить")
        assertTrue(h.scene.nodes().any { it.text() == "500" })
        assertTrue(h.scene.nodes().any { it.text() == "2:00" })
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(
            AddCall(
                "i-dist",
                SetKind.DISTANCE_TIME,
                SetValues(seconds = 120, meters = 500),
                false,
            ),
            h.actions.addCalls.last(),
        )

        h.openSet("Растяжка: добавить время")
        assertTrue(h.scene.nodes().any { it.text() == "Время занятия" })
        assertTrue(h.scene.nodes().any { it.text() == "45" })
        assertTrue(h.scene.nodes().none { it.text() == "Удалить занятие" })
        h.save()
        assertEquals(listOf(ActivityCall("i-stretch", 2700)), h.actions.activityCalls)
        h.waitUntil { h.scene.nodes().any { it.text() == "45 минут" } }
        h.nodeByDescription("Растяжка, подход 1: исправить")
        assertTrue(h.scene.nodes().none { it.description() == "Растяжка: добавить время" })
    }

    @Test
    fun warmUpToggleChangesSubtitleSelectionAndSavedMark() {
        withHarness { h ->
            h.openEdit()
            h.openSet("Тяга штанги в наклоне, подход 1: исправить")
            assertTrue(h.scene.nodes().any { it.text() == "Подход 1" })
            assertEquals(false, h.warmUpSelected())
            h.clickWarmUp()
            assertEquals(true, h.warmUpSelected())
            assertEquals(2, h.scene.nodes().count { it.text() == "Разминка" })
            assertTrue(h.scene.nodes().none { it.text() == "Подход 1" })
            h.save()
            assertEquals(
                CorrectCall(
                    "s1",
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = 60_000, reps = 8),
                    warmUp = true,
                ),
                h.actions.correctCalls.single(),
            )
        }

        withHarness { h ->
            h.openEdit()
            h.openSet("Тяга штанги в наклоне, разминка: исправить")
            assertEquals(true, h.warmUpSelected())
            assertEquals(2, h.scene.nodes().count { it.text() == "Разминка" })
            h.clickWarmUp()
            assertEquals(false, h.warmUpSelected())
            assertTrue(h.scene.nodes().any { it.text() == "Подход 1" })
            h.save()
            assertEquals(
                CorrectCall(
                    "s-warm",
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = 40_000, reps = 10),
                    warmUp = false,
                ),
                h.actions.correctCalls.single(),
            )
        }
    }

    @Test
    fun nothingChangedWritesNothing() = withHarness { h ->
        h.openEdit()

        h.openDuration()
        h.save()
        assertEquals(0, h.actions.calls)

        h.openSet("Тяга штанги в наклоне, подход 2: исправить")
        h.save()
        assertEquals(0, h.actions.calls)

        h.openSet("Йога, подход 1: исправить")
        h.save()
        assertEquals(0, h.actions.calls)
        h.waitUntil { h.scene.nodes().any { it.text() == "30 минут" } }

        h.openSet("Ходьба, подход 1: исправить")
        h.save()
        assertEquals(0, h.actions.calls)
        h.waitUntil { h.scene.nodes().any { it.text() == "25 с" } }
    }

    @Test
    fun invalidValuesDisableSave() = withHarness { h ->
        h.openEdit()
        h.openSet("Тяга штанги в наклоне, подход 1: исправить")
        h.clickText("60")
        h.clickDescription("Стереть")
        h.clickDescription("Стереть")
        h.waitUntil {
            SemanticsProperties.Disabled in h.nodeByText("Сохранить").config
        }
        h.clickText("Сохранить")
        assertNotNull(h.state.pastEdit)
        assertEquals(0, h.actions.calls)

        h.clickText("6")
        h.clickText("1")
        h.clickText("Далее")
        h.clickText("Готово")
        h.waitUntil {
            SemanticsProperties.Disabled !in h.nodeByText("Сохранить").config
        }
        h.save()
        assertEquals(
            CorrectCall(
                "s1",
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 61_000, reps = 8),
                false,
            ),
            h.actions.correctCalls.single(),
        )

        h.openDuration()
        h.clickText("61")
        h.clickDescription("Стереть")
        h.clickDescription("Стереть")
        h.waitUntil {
            SemanticsProperties.Disabled in h.nodeByText("Сохранить").config
        }
        h.clickText("Сохранить")
        assertNotNull(h.state.pastEdit)
        assertEquals(1, h.actions.calls)
        h.clickText("7")
        h.clickText("Готово")
        h.waitUntil {
            SemanticsProperties.Disabled !in h.nodeByText("Сохранить").config
        }
        h.save()
        assertEquals(listOf(MinutesCall("w1", 7)), h.actions.minutesCalls)
    }

    @Test
    fun doubleTapWhileWritingWritesOnce() = withHarness { h ->
        h.actions.gate = CompletableDeferred()
        h.openEdit()
        h.openSet("Тяга штанги в наклоне, подход 2: исправить")
        h.clickWarmUp()
        h.clickText("Сохранить")
        assertEquals(1, h.actions.correctCalls.size)
        assertNotNull(h.state.pastEdit)

        h.clickText("Сохранить")
        assertEquals(1, h.actions.correctCalls.size)
        assertNotNull(h.state.pastEdit)

        h.actions.gate?.complete(Unit)
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(1, h.actions.correctCalls.size)
    }

    @Test
    fun errorKeepsTheSheetWithValues() = withHarness { h ->
        h.actions.error = IllegalStateException("No write")
        h.openEdit()
        h.openSet("Тяга штанги в наклоне, подход 2: исправить")
        h.clickWarmUp()
        h.clickText("Сохранить")
        h.waitUntil {
            h.scene.nodes().any { it.text() == "Не удалось сохранить изменения" }
        }
        assertEquals(1, h.actions.correctCalls.size)
        assertNotNull(h.state.pastEdit)
        assertTrue(h.scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
        assertEquals(true, h.warmUpSelected())

        h.actions.error = null
        h.save()
        assertEquals(2, h.actions.correctCalls.size)
        assertNull(h.state.pastEdit)
    }

    @Test
    fun anotherSheetOpenedDuringWriteIsNotTouched() = withHarness { h ->
        h.actions.gate = CompletableDeferred()
        h.openEdit()
        h.openSet("Тяга штанги в наклоне, подход 2: исправить")
        h.clickWarmUp()
        h.clickText("Сохранить")
        assertEquals(1, h.actions.correctCalls.size)

        h.state.back()
        h.settle()
        assertNull(h.state.pastEdit)
        h.openDuration()
        assertEquals(PastTarget.Duration, h.state.pastEdit?.target)

        h.actions.gate?.complete(Unit)
        h.waitUntil {
            h.finishedFlow.value?.items?.firstOrNull { it.id == "i-row" }
                ?.sets?.firstOrNull { it.id == "s2" }?.warmUp == true
        }
        h.settle()
        assertEquals(PastTarget.Duration, h.state.pastEdit?.target)
        assertTrue(h.scene.nodes().any { it.text() == "Длительность тренировки" })

        // The new sheet can be saved after the write in flight finishes.
        h.save()
        assertNull(h.state.pastEdit)
        assertEquals(1, h.actions.correctCalls.size)
        assertEquals(0, h.actions.minutesCalls.size)
    }

    @Test
    fun backClosesKeypadThenSheetThenScreenAndOutsideTapClosesWithoutSaving() = withHarness { h ->
        h.openEdit()
        h.openSet("Тяга штанги в наклоне, подход 2: исправить")

        // Tapping the dim area closes without saving.
        h.clock.click(h.scene, 195f, 16f)
        h.settle()
        assertNull(h.state.pastEdit)
        assertEquals(0, h.actions.calls)

        h.openSet("Тяга штанги в наклоне, подход 2: исправить")
        h.clickText("62,5")
        h.waitUntil { h.scene.nodes().any { it.text() == "Далее" } }
        h.clickText("7")
        h.state.back()
        h.settle()
        assertNotNull(h.state.pastEdit)
        assertNull(h.state.pastEdit?.draft?.field)
        assertTrue(h.scene.nodes().none { it.text() == "Далее" })
        assertEquals(7000, h.state.pastEdit?.draft?.values?.weightGrams)

        h.state.back()
        h.settle()
        assertNull(h.state.pastEdit)
        assertEquals(AppScreen.EditPast, h.state.screen)

        h.state.back()
        h.settle()
        assertEquals(AppScreen.Summary, h.state.screen)
        assertEquals(
            listOf("Home", "Home/History", "Home/History/Summary:w1"),
            h.state.screenPaths,
        )
        assertEquals(0, h.actions.calls)
    }

    @Test
    fun deletesSetsAndActivities() = withHarness { h ->
        h.openEdit()

        h.openSet("Тяга штанги в наклоне, подход 2: исправить")
        assertTrue(h.scene.nodes().none { it.text() == "Удалить тренировку?" })
        h.clickText("Удалить подход")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(listOf("s2"), h.actions.deleteCalls)
        h.waitUntil {
            h.scene.nodes().none {
                it.description() == "Тяга штанги в наклоне, подход 2: исправить"
            }
        }

        h.openSet("Подтягивания, подход 2: исправить")
        h.clickText("Удалить подход")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals("s4", h.actions.deleteCalls.last())

        h.openSet("Планка, подход 1: исправить")
        h.clickText("Удалить подход")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals("s5", h.actions.deleteCalls.last())

        h.openSet("Спринт, подход 1: исправить")
        h.clickText("Удалить подход")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals("s6", h.actions.deleteCalls.last())

        h.openSet("Йога, подход 1: исправить")
        h.clickText("Удалить занятие")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals("s7", h.actions.deleteCalls.last())
        h.waitUntil {
            h.scene.nodes().none { it.text() == "Йога" }
        }
        assertEquals(listOf("s2", "s4", "s5", "s6", "s7"), h.actions.deleteCalls)
    }

    @Test
    fun lastEntryMessageWhenDeleteReturnsFalse() = withHarness { h ->
        h.actions.deleteResult = false
        h.openEdit()
        h.openSet("Планка, подход 1: исправить")
        h.clickText("Удалить подход")
        h.waitUntil { h.state.pastEdit == null }
        h.waitUntil {
            h.scene.nodes().any {
                it.text() == "Это последняя запись. Удалить можно всю тренировку, на её странице."
            }
        }
        assertEquals(listOf("s5"), h.actions.deleteCalls)
        assertEquals(AppScreen.EditPast, h.state.screen)
        h.nodeByDescription("Планка, подход 1: исправить")
    }

    @Test
    fun restoreKeepsOpenSheetAndTypedValues() {
        val state = AppState()
        state.openHistory()
        state.openPastWorkout("w1")
        state.openEditPast()
        val setDraft = LogDraft(
            itemId = "i-row",
            kind = SetKind.WEIGHT_REPS,
            weightStepGrams = null,
            values = SetValues(weightGrams = 60_000, reps = 8),
        )
        state.openPastEdit(PastTarget.Set("i-row", "s1"), setDraft)
        state.changePastDraft(
            assertNotNull(state.pastEdit).draft.open(LogField.FIRST).digit('7').digit('5'),
        )
        val pastId = state.pastId

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.EditPast, restored.screen)
        assertEquals(
            listOf(
                "Home",
                "Home/History",
                "Home/History/Summary:w1",
                "Home/History/Summary:w1/EditPast:w1",
            ),
            restored.screenPaths,
        )
        assertEquals(PastTarget.Set("i-row", "s1"), restored.pastEdit?.target)
        assertEquals(pastId, restored.pastId)
        val draft = assertNotNull(restored.pastEdit).draft
        assertEquals(LogField.FIRST, draft.field)
        assertEquals(75_000, draft.values.weightGrams)
        assertEquals(8, draft.values.reps)
        assertNull(draft.problem)
        assertEquals("75", draft.text(LogField.FIRST, ','))

        val minutesState = AppState()
        minutesState.openHistory()
        minutesState.openPastWorkout("w1")
        minutesState.openEditPast()
        val minutesDraft = LogDraft(
            itemId = "w1",
            kind = SetKind.REPS,
            weightStepGrams = null,
            values = SetValues(),
            minutes = MinutesDraft.of(61),
        )
        minutesState.openPastEdit(PastTarget.Duration, minutesDraft)
        minutesState.changePastDraft(
            assertNotNull(minutesState.pastEdit)
                .draft.open(LogField.SECOND).digit('8'),
        )
        val restoredMinutes = assertNotNull(
            AppState.Saver.restore(assertNotNull(save(minutesState))),
        )
        assertEquals(PastTarget.Duration, restoredMinutes.pastEdit?.target)
        val restoredDraft = assertNotNull(restoredMinutes.pastEdit).draft
        assertEquals(LogField.SECOND, restoredDraft.field)
        assertEquals(8, restoredDraft.minutes?.value)
        assertEquals("8", restoredDraft.text(LogField.SECOND))
        assertNull(restoredDraft.problem)

        // Back from the restored sheet closes the keypad first.
        restoredMinutes.back()
        assertNotNull(restoredMinutes.pastEdit)
        assertNull(restoredMinutes.pastEdit?.draft?.field)
        restoredMinutes.back()
        assertNull(restoredMinutes.pastEdit)
        assertEquals(AppScreen.EditPast, restoredMinutes.screen)
    }

    @Test
    fun workoutDeletedWhileSheetIsOpenGoesToHistoryOnce() = withHarness { h ->
        h.openEdit()
        h.openSet("Тяга штанги в наклоне, подход 2: исправить")
        assertNotNull(h.state.pastEdit)

        h.finishedFlow.value = null
        h.waitUntil { h.state.screen == AppScreen.History }
        h.settle()
        assertEquals(listOf("Home", "Home/History"), h.state.screenPaths)
        assertNull(h.state.summaryWorkoutId)
        assertNull(h.state.pastEdit)
        assertTrue(h.state.canGoBack)
        repeat(20) { h.render() }
        assertEquals(AppScreen.History, h.state.screen)
        assertTrue(h.scene.nodes().any { it.text() == "Календарь" })
    }

    @Test
    fun unknownExerciseIdDoesNotCrashTheEditScreen() = withHarness(
        items = listOf(
            item("i-missing", "missing", listOf(set("s1", weight = 10_000, reps = 5))),
            item("i-row", "row", listOf(set("s2", weight = 60_000, reps = 8))),
        ),
    ) { h ->
        h.openEdit()
        assertTrue(h.scene.nodes().any { it.text() == "Тяга штанги в наклоне" })
        h.nodeByDescription("Тяга штанги в наклоне, подход 1: исправить")
        assertTrue(h.scene.nodes().any { it.text() == "Неизвестное упражнение" })
        assertTrue(
            h.scene.nodes().none {
                it.description() == "Неизвестное упражнение, подход 1: исправить"
            },
        )
        assertTrue(
            h.scene.nodes().none {
                it.description() == "Неизвестное упражнение: добавить подход"
            },
        )
        h.clickText("10×5")
        assertNull(h.state.pastEdit)
        assertEquals(AppScreen.EditPast, h.state.screen)
        assertTrue(h.scene.nodes().none { it.text() == "missing" })
        assertEquals("61 минута", h.nodeContaining("Длительность").text().substringAfter("Длительность "))
    }

    @Test
    fun addExerciseButtonOpensPastPickerWithInWorkoutMarksAndNoChosen() = withHarness { h ->
        h.openEdit()
        val add = h.nodeByText("Добавить упражнение")
        assertTrue(add.boundsInRoot.height >= 48f)

        h.openAddPicker()
        assertTrue(h.scene.nodes().any { it.text() == "Для тренировки «Спина»" })
        assertTrue(h.scene.nodes().none { it.text().contains("Готово") })
        assertTrue(h.scene.nodes().none { it.description().startsWith("Убрать:") })
        assertTrue(
            h.scene.nodes().any {
                it.text().startsWith("Подтягивания") &&
                    it.text().contains("Есть в тренировке")
            },
        )
        h.scrollUntilDescription("Добавить: Подтягивания")

        h.state.query = "жим"
        h.settle()
        h.waitUntil { h.scene.nodes().any { it.text().startsWith("Жим лёжа") } }
        h.settle()
        assertTrue(
            h.scene.nodes().any {
                it.text().startsWith("Жим лёжа") &&
                    !it.text().contains("Есть в тренировке")
            },
        )
        assertTrue(h.scene.nodes().none { it.text().contains("Есть в тренировке") })

        h.state.query = "тяга"
        h.settle()
        h.waitUntil { h.scene.nodes().any { it.text().startsWith("Тяга штанги в наклоне") } }
        h.settle()
        assertTrue(
            h.scene.nodes().any {
                it.text().startsWith("Тяга штанги в наклоне") &&
                    it.text().contains("Есть в тренировке")
            },
        )
    }

    @Test
    fun addNewExerciseShowsSheetWritesOnlyOnAddAndScrollsToNewRow() = withHarness { h ->
        h.openEdit()
        h.openAddFromPicker("Жим лёжа")
        assertEquals(PastTarget.New("bench"), h.state.pastEdit?.target)
        assertTrue(h.scene.nodes().any { it.text() == "Жим лёжа" })
        assertTrue(h.scene.nodes().any { it.text() == "Новый подход" })
        assertTrue(h.scene.nodes().any { it.text() == "Добавить" })
        assertTrue(h.scene.nodes().none { it.text() == "Удалить подход" })
        h.warmUpNode()
        assertTrue(h.scene.nodes().none { it.text() == "Добавить упражнение" })
        assertEquals(0, h.actions.calls)

        // Closing without adding writes nothing and adds no row.
        h.clock.click(h.scene, 195f, 16f)
        h.settle()
        assertNull(h.state.pastEdit)
        assertEquals(AppScreen.EditPast, h.state.screen)
        assertEquals(0, h.actions.calls)
        assertTrue(h.scene.nodes().none { it.text() == "Жим лёжа" })

        // Back also closes the sheet without writing.
        h.openAddFromPicker("Жим лёжа")
        h.state.back()
        h.settle()
        assertNull(h.state.pastEdit)
        assertEquals(0, h.actions.calls)
        assertTrue(h.scene.nodes().none { it.text() == "Жим лёжа" })

        h.openAddFromPicker("Жим лёжа")
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(listOf("w1" to "bench"), h.actions.itemCalls)
        val call = h.actions.addCalls.single()
        assertEquals(SetKind.WEIGHT_REPS, call.kind)
        assertEquals(SetValues(weightGrams = 20_000, reps = 10), call.values)
        assertEquals(false, call.warmUp)
        assertEquals(listOf("item:bench", "set:${call.itemId}"), h.actions.order)
        h.waitUntil {
            h.scene.nodes().any { it.text() == "Жим лёжа" && it.boundsInRoot.height > 0f }
        }
        h.waitUntil {
            h.scene.nodes().any { it.text() == "20×10" && it.boundsInRoot.height > 0f }
        }
    }

    @Test
    fun addFromCardOpensTheSameNewExerciseSheet() = withHarness { h ->
        h.openEdit()
        h.openAddPicker()
        h.state.query = "жим"
        h.settle()
        h.click(h.scrollUntilTextStarting("Жим лёжа"))
        h.waitUntil { h.state.screen == AppScreen.Card }
        h.waitUntil { h.scene.nodes().any { it.text() == "Добавить в тренировку" } }
        h.settle()
        h.clickText("Добавить в тренировку")
        h.waitUntil {
            h.state.screen == AppScreen.EditPast &&
                h.state.pastEdit?.target == PastTarget.New("bench")
        }
        h.waitUntil { h.scene.nodes().any { it.text() == "Новый подход" } }
        h.settle()
        assertEquals(0, h.actions.calls)
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(listOf("w1" to "bench"), h.actions.itemCalls)
        assertEquals(1, h.actions.addCalls.size)
        h.waitUntil {
            h.scene.nodes().any { it.text() == "Жим лёжа" && it.boundsInRoot.height > 0f }
        }
    }

    @Test
    fun addOwnExerciseAndOwnActivityFromPastPicker() = withHarness { h ->
        h.openEdit()
        h.openAddPicker()
        h.click(h.scrollUntilText("Создать своё упражнение"))
        h.waitUntil { h.state.screen == AppScreen.OwnExercise }
        h.settle()
        h.state.own = h.state.own.copy(name = "Мой тренажёр")
        h.render()
        h.clickText("Спина")
        h.waitUntil { h.state.own.group == MuscleGroup.BACK }
        h.settle()
        h.clickText("Создать упражнение")
        h.waitUntil { h.state.pastEdit?.target == PastTarget.New("own:new0") }
        h.waitUntil { h.state.screen == AppScreen.EditPast }
        h.waitUntil { h.scene.nodes().any { it.text() == "Новый подход" } }
        h.settle()
        assertTrue(h.scene.nodes().any { it.text() == "Мой тренажёр" })
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(listOf("w1" to "own:new0"), h.actions.itemCalls)
        assertEquals(1, h.actions.addCalls.size)
        h.waitUntil {
            h.scene.nodes().any { it.text() == "Мой тренажёр" && it.boundsInRoot.height > 0f }
        }

        h.openAddPicker()
        h.clickText("Занятия")
        h.waitUntil { h.state.section == CatalogSection.ACTIVITY }
        h.settle()
        h.click(h.scrollUntilText("Создать своё занятие"))
        h.waitUntil { h.state.screen == AppScreen.OwnExercise }
        h.settle()
        h.state.own = h.state.own.copy(name = "Своё занятие")
        h.render()
        h.settle()
        h.clickText("Создать занятие")
        h.waitUntil { h.state.pastEdit?.target == PastTarget.New("own:new1") }
        h.waitUntil { h.state.screen == AppScreen.EditPast }
        h.waitUntil { h.scene.nodes().any { it.text() == "Время занятия" } }
        h.settle()
        assertTrue(h.scene.nodes().any { it.text() == "Своё занятие" })
        assertTrue(h.scene.nodes().none { it.text() == "Разминка" })
        assertTrue(h.scene.nodes().any { it.text() == "30" })
        assertEquals(1, h.actions.itemCalls.size)
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(
            listOf("w1" to "own:new0", "w1" to "own:new1"),
            h.actions.itemCalls,
        )
        val call = h.actions.activityCalls.single()
        assertEquals(1800, call.seconds)
        assertEquals(
            listOf("item:own:new1", "activity:${call.itemId}"),
            h.actions.order.filter { !it.startsWith("set:") }.takeLast(2),
        )
        h.waitUntil {
            h.scene.nodes().any { it.text() == "Своё занятие" && it.boundsInRoot.height > 0f }
        }
    }

    @Test
    fun addNewActivityDefaultsToThirtyMinutesAndWritesSeconds() = withHarness { h ->
        h.openEdit()
        h.openAddFromPicker("Бег", activity = true)
        assertEquals(PastTarget.New("run"), h.state.pastEdit?.target)
        assertTrue(h.scene.nodes().any { it.text() == "Бег" })
        assertTrue(h.scene.nodes().any { it.text() == "Время занятия" })
        assertTrue(h.scene.nodes().any { it.text() == "30" })
        assertTrue(h.scene.nodes().none { it.text() == "Разминка" })
        assertTrue(h.scene.nodes().none { it.text() == "Удалить занятие" })
        h.clickDescription("Минуты: Больше")
        h.waitUntil { h.scene.nodes().any { it.text() == "35" } }
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(listOf("w1" to "run"), h.actions.itemCalls)
        val call = h.actions.activityCalls.single()
        assertEquals(2100, call.seconds)
        assertEquals(listOf("item:run", "activity:${call.itemId}"), h.actions.order)
        h.waitUntil {
            h.scene.nodes().any { it.text() == "Бег" && it.boundsInRoot.height > 0f }
        }
        h.waitUntil { h.scene.nodes().any { it.text() == "35 минут" } }
    }

    @Test
    fun addExerciseAlreadyInWorkoutOpensNewSetOrActivityCorrection() = withHarness { h ->
        h.openEdit()
        h.openAddFromPicker("Подтягивания")
        assertEquals(PastTarget.Set("i-pullup", null), h.state.pastEdit?.target)
        assertTrue(h.scene.nodes().any { it.text() == "Подтягивания" })
        assertTrue(h.scene.nodes().any { it.text() == "Новый подход" })
        assertTrue(h.scene.nodes().none { it.text() == "Удалить подход" })
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(0, h.actions.itemCalls.size)
        assertEquals(
            AddCall("i-pullup", SetKind.REPS, SetValues(reps = 10), false),
            h.actions.addCalls.single(),
        )

        h.openAddFromPicker("Приседание со штангой")
        assertEquals(PastTarget.Set("i-squat", null), h.state.pastEdit?.target)
        assertTrue(h.scene.nodes().any { it.text() == "Новый подход" })
        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(
            AddCall(
                "i-squat",
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 20_000, reps = 10),
                false,
            ),
            h.actions.addCalls.last(),
        )

        // An activity that already has a time opens its correction.
        h.openAddFromPicker("Йога", activity = true)
        assertEquals(PastTarget.Activity("i-yoga"), h.state.pastEdit?.target)
        assertTrue(h.scene.nodes().any { it.text() == "Время занятия" })
        assertTrue(h.scene.nodes().any { it.text() == "30" })
        assertTrue(h.scene.nodes().any { it.text() == "Удалить занятие" })
        h.clickDescription("Минуты: Больше")
        h.waitUntil { h.scene.nodes().any { it.text() == "35" } }
        h.save(label = "Сохранить")
        assertEquals(ActivityCall("i-yoga", 2100), h.actions.activityCalls.single())
        h.waitUntil {
            h.scene.nodes().any { it.description() == "Йога, подход 1: исправить" }
        }
    }

    @Test
    fun doubleTapOnAddWritesOnce() = withHarness { h ->
        h.actions.gate = CompletableDeferred()
        h.openEdit()
        h.openAddFromPicker("Жим лёжа")
        h.clickText("Добавить")
        assertEquals(1, h.actions.itemCalls.size)
        assertNotNull(h.state.pastEdit)
        h.clickText("Добавить")
        assertEquals(1, h.actions.itemCalls.size)
        assertNotNull(h.state.pastEdit)
        h.actions.gate?.complete(Unit)
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(1, h.actions.itemCalls.size)
        assertEquals(1, h.actions.addCalls.size)
        assertEquals(
            listOf("item:bench", "set:${h.actions.addCalls.single().itemId}"),
            h.actions.order,
        )
    }

    @Test
    fun errorKeepsNewSheetAndSecondTryReusesTheItem() = withHarness { h ->
        h.actions.setErrorOnce = IllegalStateException("No write")
        h.openEdit()
        h.openAddFromPicker("Жим лёжа")
        h.clickText("Добавить")
        h.waitUntil {
            h.scene.nodes().any { it.text() == "Не удалось сохранить изменения" }
        }
        assertEquals(1, h.actions.itemCalls.size)
        assertEquals(1, h.actions.addCalls.size)
        assertNotNull(h.state.pastEdit)
        assertTrue(h.scene.nodes().any { it.text() == "Жим лёжа" })
        assertEquals(1, h.finishedFlow.value!!.items.count { it.exerciseId == "bench" })

        h.clickText("Добавить")
        h.waitUntil { h.state.pastEdit == null }
        h.settle()
        assertEquals(2, h.actions.itemCalls.size)
        assertEquals(2, h.actions.addCalls.size)
        assertEquals(h.actions.addCalls[0].itemId, h.actions.addCalls[1].itemId)
        assertEquals(1, h.finishedFlow.value!!.items.count { it.exerciseId == "bench" })
        val bench = h.finishedFlow.value!!.items.first { it.exerciseId == "bench" }
        assertEquals(1, bench.sets.size)
    }

    @Test
    fun backFromCardOwnAndPickerReturnsToEditPastThenSummary() = withHarness { h ->
        h.openEdit()
        h.openAddPicker()
        h.state.query = "жим"
        h.settle()
        h.click(h.scrollUntilTextStarting("Жим лёжа"))
        h.waitUntil { h.state.screen == AppScreen.Card }
        h.settle()
        assertEquals(
            listOf(
                "Home",
                "Home/History",
                "Home/History/Summary:w1",
                "Home/History/Summary:w1/EditPast:w1",
                "Home/History/Summary:w1/EditPast:w1/Picker",
                "Home/History/Summary:w1/EditPast:w1/Picker/Card:bench",
            ),
            h.state.screenPaths,
        )
        assertEquals(h.state.screenPaths.size, h.state.screenPaths.toSet().size)
        h.state.back()
        h.settle()
        assertEquals(AppScreen.Picker, h.state.screen)
        h.state.back()
        h.settle()
        assertEquals(AppScreen.EditPast, h.state.screen)
        assertEquals(0, h.actions.calls)

        h.openAddPicker()
        h.click(h.scrollUntilText("Создать своё упражнение"))
        h.waitUntil { h.state.screen == AppScreen.OwnExercise }
        h.settle()
        assertTrue(
            h.state.screenPaths.last().startsWith(
                "Home/History/Summary:w1/EditPast:w1/Picker/Own:",
            ),
        )
        assertEquals(h.state.screenPaths.size, h.state.screenPaths.toSet().size)
        h.state.back()
        h.settle()
        assertEquals(AppScreen.Picker, h.state.screen)
        h.state.back()
        h.settle()
        assertEquals(AppScreen.EditPast, h.state.screen)
        h.state.back()
        h.settle()
        assertEquals(AppScreen.Summary, h.state.screen)
        assertEquals(
            listOf("Home", "Home/History", "Home/History/Summary:w1"),
            h.state.screenPaths,
        )
        assertEquals(0, h.actions.calls)
    }

    @Test
    fun restoreKeepsPickerAboveEditPastAndNewSheetValues() {
        val state = AppState()
        state.openHistory()
        state.openPastWorkout("w1")
        state.openEditPast()
        state.openPicker()
        assertEquals(AppScreen.Picker, state.screen)
        assertTrue(state.pickerForPast)
        state.query = "жим"
        state.section = CatalogSection.ACTIVITY
        state.group = PickerGroup.LEGS
        assertEquals(state.screenPaths.size, state.screenPaths.toSet().size)
        val restoredPicker = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.Picker, restoredPicker.screen)
        assertTrue(restoredPicker.pickerForPast)
        assertEquals("жим", restoredPicker.query)
        assertEquals(CatalogSection.ACTIVITY, restoredPicker.section)
        assertEquals(PickerGroup.LEGS, restoredPicker.group)
        assertEquals(state.screenPaths, restoredPicker.screenPaths)
        restoredPicker.back()
        assertEquals(AppScreen.EditPast, restoredPicker.screen)

        val sheetState = AppState()
        sheetState.openHistory()
        sheetState.openPastWorkout("w1")
        sheetState.openEditPast()
        sheetState.openPastEdit(
            PastTarget.New("bench"),
            newPastDraft("bench", SetKind.WEIGHT_REPS, false),
        )
        sheetState.changePastDraft(
            assertNotNull(sheetState.pastEdit).draft.open(LogField.FIRST).digit('7'),
        )
        val restoredSheet = assertNotNull(AppState.Saver.restore(assertNotNull(save(sheetState))))
        assertEquals(PastTarget.New("bench"), restoredSheet.pastEdit?.target)
        val draft = assertNotNull(restoredSheet.pastEdit).draft
        assertEquals(LogField.FIRST, draft.field)
        assertEquals(7000, draft.values.weightGrams)
        assertEquals(10, draft.values.reps)
        assertNull(draft.problem)

        val activityState = AppState()
        activityState.openHistory()
        activityState.openPastWorkout("w1")
        activityState.openEditPast()
        activityState.openPastEdit(
            PastTarget.New("run"),
            newPastDraft("run", SetKind.TIME, true),
        )
        activityState.changePastDraft(
            assertNotNull(activityState.pastEdit).draft.open(LogField.SECOND).digit('4'),
        )
        val restoredActivity = assertNotNull(
            AppState.Saver.restore(assertNotNull(save(activityState))),
        )
        assertEquals(PastTarget.New("run"), restoredActivity.pastEdit?.target)
        val activityDraft = assertNotNull(restoredActivity.pastEdit).draft
        assertEquals(LogField.SECOND, activityDraft.field)
        assertEquals(4, activityDraft.minutes?.value)
        assertEquals("4", activityDraft.text(LogField.SECOND))
    }

    @Test
    fun workoutDeletedWhileScreensAboveEditPastGoToHistoryOnce() {
        withHarness { h ->
            h.openEdit()
            h.openAddPicker()
            h.finishedFlow.value = null
            h.waitUntil { h.state.screen == AppScreen.History }
            h.settle()
            assertEquals(listOf("Home", "Home/History"), h.state.screenPaths)
            assertNull(h.state.summaryWorkoutId)
            assertNull(h.state.pastEdit)
            assertTrue(h.state.canGoBack)
            repeat(20) { h.render() }
            assertEquals(AppScreen.History, h.state.screen)
        }
        withHarness { h ->
            h.openEdit()
            h.openAddPicker()
            h.state.query = "жим"
            h.settle()
            h.click(h.scrollUntilTextStarting("Жим лёжа"))
            h.waitUntil { h.state.screen == AppScreen.Card }
            h.settle()
            h.finishedFlow.value = null
            h.waitUntil { h.state.screen == AppScreen.History }
            h.settle()
            assertEquals(listOf("Home", "Home/History"), h.state.screenPaths)
            repeat(20) { h.render() }
            assertEquals(AppScreen.History, h.state.screen)
        }
        withHarness { h ->
            h.openEdit()
            h.openAddPicker()
            h.click(h.scrollUntilText("Создать своё упражнение"))
            h.waitUntil { h.state.screen == AppScreen.OwnExercise }
            h.settle()
            val token = h.state.ownId
            h.finishedFlow.value = null
            h.waitUntil { h.state.screen == AppScreen.History }
            h.settle()
            assertEquals(listOf("Home", "Home/History"), h.state.screenPaths)
            h.state.finishOwn(token, "own:late")
            assertEquals(AppScreen.History, h.state.screen)
            assertNull(h.state.pastEdit)
            assertNull(h.state.summaryWorkoutId)
            repeat(20) { h.render() }
            assertEquals(AppScreen.History, h.state.screen)
        }
    }

    @Test
    fun pickersOfProgramAndRunningWorkoutKeepTheirFlags() {
        val newProgram = AppState()
        newProgram.openNewProgram()
        newProgram.openPicker()
        assertFalse(newProgram.pickerForProgram)
        assertFalse(newProgram.pickerForPast)
        assertFalse(newProgram.pickerForWorkout)

        val program = AppState()
        program.openProgram("p1")
        program.openPicker()
        assertTrue(program.pickerForProgram)
        assertFalse(program.pickerForPast)

        val workout = AppState()
        workout.openWorkout("w1")
        workout.openPicker()
        assertTrue(workout.pickerForWorkout)
        assertFalse(workout.pickerForPast)
        workout.back()
        workout.openEditWorkout()
        workout.openPicker()
        assertTrue(workout.pickerForWorkout)
        assertTrue(workout.pickerForEditWorkout)
        assertFalse(workout.pickerForPast)

        val past = AppState()
        past.openHistory()
        past.openPastWorkout("w1")
        past.openEditPast()
        past.openPastEdit(
            PastTarget.Duration,
            LogDraft(
                itemId = "w1",
                kind = SetKind.REPS,
                weightStepGrams = null,
                values = SetValues(),
                minutes = MinutesDraft.of(61),
            ),
        )
        past.openPicker()
        assertEquals(AppScreen.EditPast, past.screen)
        past.closePastEdit()
        past.openPicker()
        assertEquals(AppScreen.Picker, past.screen)
        assertTrue(past.pickerForPast)
        assertFalse(past.pickerForProgram)
        assertFalse(past.pickerForWorkout)
    }

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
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
