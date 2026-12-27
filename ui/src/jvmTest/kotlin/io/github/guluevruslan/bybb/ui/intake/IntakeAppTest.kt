package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePause
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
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
import io.github.guluevruslan.bybb.ui.components.AppSection
import io.github.guluevruslan.bybb.ui.components.BottomBar
import io.github.guluevruslan.bybb.ui.components.BottomNavigation
import io.github.guluevruslan.bybb.ui.components.LocalBottomNavigation
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class IntakeAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val now = Instant.parse("2026-12-24T10:15:00Z")

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        time: LocalTime = LocalTime(8, 0),
        amountMilli: Int = 1000,
    ) = IntakePlan(
        from = from,
        start = start,
        repeat = repeat,
        end = end,
        times = listOf(IntakeTime(time, amountMilli)),
    )

    private fun item(
        id: String = "i1",
        name: String = "Железо",
        unit: DoseUnit = DoseUnit.TABLET,
        plans: List<IntakePlan> = listOf(plan()),
    ) = IntakeItem(
        id = id,
        name = name,
        unit = unit,
        plans = plans,
    )

    private class FakeIntake(
        initialItems: List<IntakeItem> = emptyList(),
        initialRecords: List<IntakeRecord> = emptyList(),
    ) {
        val itemsFlow = MutableStateFlow(initialItems)
        val recordsFlow = MutableStateFlow(initialRecords)
        val calls = mutableListOf<String>()
        var gate: CompletableDeferred<Unit>? = null
        var failNext = false

        private suspend fun gateAndMaybeFail() {
            gate?.await()
            if (failNext) {
                failNext = false
                throw IllegalStateException("Write failed")
            }
        }

        private fun apply(record: IntakeRecord) {
            recordsFlow.value = recordsFlow.value.filterNot {
                it.itemId == record.itemId && it.day == record.day && it.time == record.time
            } + record
        }

        private fun recordText(record: IntakeRecord): String =
            "${record.itemId}:${record.status.name}:${record.amountMilli}:" +
                (record.takenAt?.let { formatIntakeTime(it.time) } ?: "null")

        val source = IntakeSource(
            items = itemsFlow,
            records = { from, to ->
                recordsFlow.map { list -> list.filter { it.day >= from && it.day <= to } }
            },
            mark = { record ->
                calls += "mark:${recordText(record)}"
                gateAndMaybeFail()
                apply(record)
            },
            markAll = { records ->
                calls += "markAll:" + records.joinToString("|") { recordText(it) }
                gateAndMaybeFail()
                records.forEach(::apply)
            },
            clearMark = { itemId, day, time ->
                calls += "clear:$itemId:$day:${formatIntakeTime(time)}"
                gateAndMaybeFail()
                recordsFlow.value = recordsFlow.value.filterNot {
                    it.itemId == itemId && it.day == day && it.time == time
                }
            },
            saveItem = { item ->
                calls += "save:${item.id}"
                gateAndMaybeFail()
                val current = itemsFlow.value
                val index = current.indexOfFirst { it.id == item.id }
                itemsFlow.value = if (index >= 0) {
                    current.toMutableList().also { list -> list[index] = item }
                } else {
                    current + item
                }
                item.id
            },
            deleteItem = { itemId ->
                calls += "delete:$itemId"
                gateAndMaybeFail()
                itemsFlow.value = itemsFlow.value.filterNot { it.id == itemId }
                recordsFlow.value = recordsFlow.value.filterNot { it.itemId == itemId }
            },
        )
    }

    private object NoProgramActions : ProgramActions {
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

    private object NoWorkoutActions : WorkoutActions {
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
        private var time = 0L

        fun render(scene: ImageComposeScene) {
            time += 16_000_000L
            scene.frame(time)
        }

        fun settle(scene: ImageComposeScene) = repeat(20) { render(scene) }

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.click(x, y) { render(it) }
        }
    }

    private inner class Harness(
        val state: AppState = AppState(),
        val intake: FakeIntake = FakeIntake(),
        val source: IntakeSource = intake.source,
    ) {
        val clock = Clock()
        private var pointerTime = 1_000L
        val programs = MutableStateFlow(emptyList<Program>())
        val ownExercises = MutableStateFlow(emptyList<CatalogExercise>())
        val workout = MutableStateFlow<Workout?>(null)
        val notes = MutableStateFlow<Map<String, String>>(emptyMap())
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = ownExercises,
                workout = workout,
                exerciseNotes = notes,
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = NoWorkoutActions,
                today = today,
                dark = false,
                now = { now },
                zone = TimeZone.UTC,
                intakeSource = source,
            )
        }

        init {
            repeat(3) { clock.render(scene) }
        }

        fun waitUntil(condition: () -> Boolean) {
            repeat(160) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun waitForContent() = waitUntil {
            scene.nodes().any { node -> node.text().isNotEmpty() || node.description().isNotEmpty() }
        }

        fun settle() = clock.settle(scene)

        fun close() = scene.closeFrames()

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String, prefix: Boolean = false) {
            clickNode(scene.nodeByText(text, prefix))
            clock.settle(scene)
        }

        fun clickRowPrefix(prefix: String) {
            clickNode(scene.nodeByClickableTextPrefix(prefix))
            clock.settle(scene)
        }

        fun clickTab(label: String) {
            clickNode(scene.tab(label))
            clock.settle(scene)
        }

        fun clickDescription(description: String) {
            clickNode(scene.nodeByDescription(description))
            clock.settle(scene)
        }

        fun setText(description: String, text: String) {
            val node = scene.nodeByDescription(description)
            val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
            assertTrue(result == true, "Could not set the text of $description")
            clock.render(scene)
        }

        fun openFromMenu() {
            waitForContent()
            clock.settle(scene)
            clickTab("Меню")
            waitUntil { scene.hasClickableTextPrefix("БАДы и витамины") }
            clock.settle(scene)
            clickRowPrefix("БАДы и витамины")
            waitUntil { state.screen == AppScreen.Intakes }
            waitUntil { scene.nodes().any { it.role() == Role.Tab && it.text() == "Меню" } }
            clock.settle(scene)
        }

        private fun press(position: androidx.compose.ui.geometry.Offset, waitMs: Long = 50) {
            pointerTime += waitMs
            scene.sendPointerEvent(PointerEventType.Press, position, timeMillis = pointerTime)
            clock.render(scene)
        }

        private fun move(position: androidx.compose.ui.geometry.Offset, waitMs: Long = 100) {
            pointerTime += waitMs
            scene.sendPointerEvent(PointerEventType.Move, position, timeMillis = pointerTime)
            clock.render(scene)
        }

        private fun release(position: androidx.compose.ui.geometry.Offset, waitMs: Long = 100) {
            pointerTime += waitMs
            scene.sendPointerEvent(PointerEventType.Release, position, timeMillis = pointerTime)
            clock.render(scene)
        }

        fun dragWheel(label: String, rows: Float) {
            val bounds = scene.nodeByDescription(label).boundsInRoot
            val start = bounds.center
            val end = androidx.compose.ui.geometry.Offset(start.x, start.y - rows * 48f)
            press(start)
            val steps = maxOf(2, round(abs(rows) * 2f).toInt())
            for (step in 1..steps) {
                val fraction = step.toFloat() / steps
                move(
                    androidx.compose.ui.geometry.Offset(
                        start.x,
                        start.y + (end.y - start.y) * fraction,
                    ),
                    waitMs = 100,
                )
            }
            move(end, waitMs = 300)
            release(end, waitMs = 200)
            clock.settle(scene)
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

    private fun SemanticsNode.role(): Role? =
        if (SemanticsProperties.Role in config) config[SemanticsProperties.Role] else null

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun ImageComposeScene.tab(label: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == label &&
                SemanticsProperties.Selected in node.config &&
                node.config.valueOrNull(SemanticsProperties.Role) == Role.Tab &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Tab '$label' was not found")

    private fun ImageComposeScene.backRow(label: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == label &&
                SemanticsProperties.Selected !in node.config &&
                SemanticsActions.OnClick in node.config &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Back row '$label' was not found")

    private fun ImageComposeScene.tabs(): List<SemanticsNode> =
        nodes().filter { node ->
            node.config.valueOrNull(SemanticsProperties.Role) == Role.Tab &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }.sortedBy { it.boundsInRoot.left }

    private fun ImageComposeScene.nodeByText(text: String, prefix: Boolean = false): SemanticsNode =
        nodes().firstOrNull { node ->
            val value = node.text()
            (if (prefix) value.startsWith(text) else value == text) &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByClickableTextPrefix(prefix: String): SemanticsNode =
        nodes().firstOrNull { node ->
            SemanticsActions.OnClick in node.config &&
                node.text().startsWith(prefix) &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Clickable node '$prefix' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.hasText(text: String): Boolean =
        nodes().any { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.hasClickableTextPrefix(prefix: String): Boolean =
        nodes().any { node ->
            node.text().startsWith(prefix) &&
                SemanticsActions.OnClick in node.config &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }

    @Test
    fun menuOpensIntakesAndBackReturnsToMenu(): Unit = withLocale(ru) {
        val h = Harness(state = AppState().apply { openMenu() })
        try {
            h.openFromMenu()
            assertEquals(AppScreen.Intakes, h.state.screen)
            assertEquals(
                listOf("Home", "Home/Menu", "Home/Menu/Intakes"),
                h.state.screenPaths,
            )
            assertTrue(h.scene.tab("Меню").config[SemanticsProperties.Selected])

            h.state.back()
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
            assertEquals(listOf("Home", "Home/Menu"), h.state.screenPaths)
        } finally {
            h.close()
        }
    }

    @Test
    fun menuTabFromIntakesOpensMenu(): Unit = withLocale(ru) {
        val h = Harness(state = AppState().apply { openMenu() })
        try {
            h.openFromMenu()
            assertTrue(h.scene.tab("Меню").config[SemanticsProperties.Selected])
            assertEquals(listOf("Меню", "Тренировки", "Питание"), h.scene.tabs().map { it.text() }.take(3))
            h.clickTab("Меню")
            h.waitUntil { h.state.screen == AppScreen.Menu }
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
            assertTrue(h.scene.tab("Меню").config[SemanticsProperties.Selected])
        } finally {
            h.close()
        }
    }

    @Test
    fun calendarOpensFromIntakesAndBackReturns(): Unit = withLocale(ru) {
        val h = Harness(state = AppState().apply { openMenu() })
        try {
            h.openFromMenu()
            h.clickDescription("Календарь")
            h.waitUntil { h.state.screen == AppScreen.History }
            h.settle()
            assertEquals(
                listOf("Home", "Home/Menu", "Home/Menu/Intakes", "Home/Menu/Intakes/History"),
                h.state.screenPaths,
            )
            h.clickNode(h.scene.backRow("БАДы и витамины"))
            h.settle()
            h.waitUntil { h.state.screen == AppScreen.Intakes }
            assertEquals(AppScreen.Intakes, h.state.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun markAndRemoveMarkWritesOneRecord(): Unit = withLocale(ru) {
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item())),
        )
        try {
            h.openFromMenu()
            h.clickDescription("Отметить: Железо")
            h.waitUntil { h.intake.calls.isNotEmpty() }
            h.waitUntil { h.intake.recordsFlow.value.isNotEmpty() }
            h.settle()
            val record = h.intake.recordsFlow.value.single()
            assertEquals(IntakeStatus.TAKEN, record.status)
            assertEquals(1000, record.amountMilli)
            assertEquals(LocalDateTime(today, LocalTime(10, 15)), record.takenAt)
            assertEquals(listOf("mark:i1:TAKEN:1000:10:15"), h.intake.calls)
            h.waitUntil { h.scene.nodes().any { it.description() == "Снять отметку: Железо" } }

            h.clickDescription("Снять отметку: Железо")
            h.waitUntil { h.intake.calls.size == 2 }
            h.waitUntil { h.intake.recordsFlow.value.isEmpty() }
            h.settle()
            assertEquals("clear:i1:2026-12-24:08:00", h.intake.calls.last())
            h.waitUntil { h.scene.nodes().any { it.description() == "Отметить: Железо" } }
        } finally {
            h.close()
        }
    }

    @Test
    fun takeAllLeavesASkippedIntakeAlone(): Unit = withLocale(ru) {
        val items = listOf(
            item(id = "a", name = "Железо"),
            item(id = "b", name = "Магний"),
            item(id = "c", name = "Цинк"),
        )
        val skipped = IntakeRecord(
            itemId = "c",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.SKIPPED,
            amountMilli = 1000,
        )
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = items, initialRecords = listOf(skipped)),
        )
        try {
            h.openFromMenu()
            h.clickRowPrefix("Принять всё")
            h.waitUntil { h.intake.calls.isNotEmpty() }
            h.waitUntil { h.intake.recordsFlow.value.count { it.status == IntakeStatus.TAKEN } == 2 }
            h.settle()
            assertEquals(
                listOf("markAll:a:TAKEN:1000:10:15|b:TAKEN:1000:10:15"),
                h.intake.calls,
            )
            val remaining = h.intake.recordsFlow.value.first { it.itemId == "c" }
            assertEquals(IntakeStatus.SKIPPED, remaining.status)
        } finally {
            h.close()
        }
    }

    @Test
    fun previousDayWritesNoTimeAndNextReturnsToToday(): Unit = withLocale(ru) {
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item())),
        )
        try {
            h.openFromMenu()
            h.clickDescription("Предыдущий день")
            h.settle()
            h.waitUntil { h.scene.hasText("Вчера") }
            h.clickDescription("Отметить: Железо")
            h.waitUntil { h.intake.calls.isNotEmpty() }
            h.waitUntil { h.intake.recordsFlow.value.isNotEmpty() }
            h.settle()
            val record = h.intake.recordsFlow.value.single()
            assertEquals(LocalDate(2026, 12, 23), record.day)
            assertNull(record.takenAt)
            assertEquals(listOf("mark:i1:TAKEN:1000:null"), h.intake.calls)

            h.clickDescription("Следующий день")
            h.settle()
            h.waitUntil { h.scene.hasText("Сегодня") }
            assertNull(h.state.intake.selectedDay)
        } finally {
            h.close()
        }
    }

    @Test
    fun sheetChangesDoseAndTimeAndWritesTaken(): Unit = withLocale(ru) {
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item())),
        )
        try {
            h.openFromMenu()
            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.sheet != null }
            h.settle()
            assertTrue(h.scene.hasText("Сегодня, 08:00"))
            assertTrue(h.scene.hasText("Железо"))
            assertEquals("1", h.scene.nodeByDescription("Доза").config[SemanticsProperties.EditableText].text)
            assertTrue(h.scene.hasClickableTextPrefix("Время приёма 10:15"))

            h.setText("Доза", "2")
            assertEquals("2", h.state.intake.sheet?.amount)

            h.clickRowPrefix("Время приёма")
            h.waitUntil { h.state.intake.sheet?.timeOpen == true }
            h.settle()
            h.dragWheel("Часы", rows = 1f)
            h.dragWheel("Минуты", rows = 1f)
            h.clickText("Готово")
            h.waitUntil { h.state.intake.sheet?.timeOpen == false }
            h.settle()
            assertEquals(LocalTime(11, 16), h.state.intake.sheet?.takenAt)
            assertTrue(h.scene.hasClickableTextPrefix("Время приёма 11:16"))

            h.clickText("Принято")
            h.waitUntil { h.intake.calls.isNotEmpty() }
            h.waitUntil { h.state.intake.sheet == null }
            h.settle()
            assertEquals(listOf("mark:i1:TAKEN:2000:11:16"), h.intake.calls)
        } finally {
            h.close()
        }
    }

    @Test
    fun sheetSkipUsesLineAmountAndSheetUnmarkClears(): Unit = withLocale(ru) {
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(
                initialItems = listOf(item(plans = listOf(plan(amountMilli = 2000)))),
            ),
        )
        try {
            h.openFromMenu()
            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.sheet != null }
            h.settle()
            h.setText("Доза", "5")
            h.clickText("Пропустить")
            h.waitUntil { h.intake.calls.isNotEmpty() }
            h.waitUntil { h.state.intake.sheet == null }
            h.settle()
            val record = h.intake.recordsFlow.value.single()
            assertEquals(IntakeStatus.SKIPPED, record.status)
            assertEquals(2000, record.amountMilli)
            assertNull(record.takenAt)
            assertEquals(listOf("mark:i1:SKIPPED:2000:null"), h.intake.calls)
        } finally {
            h.close()
        }

        val taken = IntakeRecord(
            itemId = "i1",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(today, LocalTime(8, 5)),
        )
        val cleared = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item()), initialRecords = listOf(taken)),
        )
        try {
            cleared.openFromMenu()
            cleared.clickRowPrefix("Железо")
            cleared.waitUntil { cleared.state.intake.sheet != null }
            cleared.settle()
            assertTrue(cleared.scene.hasText("Снять отметку"))
            cleared.clickText("Снять отметку")
            cleared.waitUntil { cleared.intake.calls.isNotEmpty() }
            cleared.waitUntil { cleared.state.intake.sheet == null }
            cleared.settle()
            assertEquals(
                listOf("clear:i1:2026-12-24:08:00"),
                cleared.intake.calls,
            )
            assertTrue(cleared.intake.recordsFlow.value.isEmpty())
        } finally {
            cleared.close()
        }
    }

    @Test
    fun twoQuickTapsWriteOnceAndFailedWriteShowsMessage(): Unit = withLocale(ru) {
        val gate = FakeIntake(initialItems = listOf(item()))
        gate.gate = CompletableDeferred()
        val h = Harness(state = AppState().apply { openMenu() }, intake = gate)
        try {
            h.openFromMenu()
            val node = h.scene.nodeByDescription("Отметить: Железо")
            val center = node.boundsInRoot.center
            h.clock.click(h.scene, center.x, center.y)
            h.clock.render(h.scene)
            h.clock.click(h.scene, center.x, center.y)
            h.clock.render(h.scene)
            h.waitUntil { gate.calls.size == 1 }
            assertEquals(listOf("mark:i1:TAKEN:1000:10:15"), gate.calls)
            gate.gate?.complete(Unit)
            h.waitUntil { gate.recordsFlow.value.isNotEmpty() }
            assertEquals(1, gate.calls.size)
        } finally {
            h.close()
        }

        val failing = FakeIntake(initialItems = listOf(item()))
        failing.failNext = true
        val failed = Harness(state = AppState().apply { openMenu() }, intake = failing)
        try {
            failed.openFromMenu()
            failed.clickDescription("Отметить: Железо")
            failed.waitUntil {
                failed.scene.hasText("Не удалось сохранить изменения")
            }
            assertTrue(failing.recordsFlow.value.isEmpty())
            assertEquals(false, failed.state.intake.saving)
            assertTrue(failed.scene.nodes().any { it.description() == "Отметить: Железо" })

            failed.settle()
            failed.clickDescription("Отметить: Железо")
            failed.waitUntil { failing.recordsFlow.value.isNotEmpty() }
            assertEquals(2, failing.calls.size)
        } finally {
            failed.close()
        }
    }

    @Test
    fun emptyStateAndNotReadyButtons(): Unit = withLocale(ru) {
        val h = Harness(state = AppState().apply { openMenu() })
        try {
            h.openFromMenu()
            h.waitUntil { h.scene.hasText("Здесь будет ваш список приёмов") }
            assertTrue(
                h.scene.nodes().any {
                    it.text().startsWith("Добавьте витамины и БАДы.")
                },
            )
            assertTrue(
                h.scene.nodes().any {
                    it.text().startsWith("Приложение не советует добавки и дозы.")
                },
            )
            assertFalse(h.scene.nodes().any { it.description() == "Предыдущий день" })

            h.clickDescription("Мой список")
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            assertTrue(h.scene.hasText("Мой список"))
            assertTrue(h.scene.hasText("Здесь будет ваш список приёмов"))
            h.clickNode(h.scene.backRow("БАДы и витамины"))
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
            h.settle()
            assertTrue(h.scene.hasText("Здесь будет ваш список приёмов"))

            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            assertTrue(h.scene.hasText("Что добавить"))
        } finally {
            h.close()
        }
    }

    @Test
    fun dayWithoutIntakesShowsNextDayAndPreviousWorks(): Unit = withLocale(ru) {
        val tomorrow = LocalDate(2026, 12, 25)
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(
                initialItems = listOf(
                    item(plans = listOf(plan(from = tomorrow, start = tomorrow))),
                ),
            ),
        )
        try {
            h.openFromMenu()
            h.waitUntil { h.scene.hasText("Сегодня приёмов нет") }
            assertTrue(h.scene.hasText("Следующий приём 25 декабря"))
            val previous = h.scene.nodeByDescription("Предыдущий день")
            assertFalse(SemanticsProperties.Disabled in previous.config)
            h.clickNode(previous)
            h.settle()
            assertEquals(LocalDate(2026, 12, 23), h.state.intake.day(today))
            h.waitUntil { h.scene.hasText("В этот день приёмов нет") }
            assertTrue(h.scene.hasText("К сегодня"))

            h.clickText("К сегодня")
            h.settle()
            assertNull(h.state.intake.selectedDay)
            h.waitUntil { h.scene.hasText("Сегодня приёмов нет") }

            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            assertTrue(h.scene.hasText("Что добавить"))
        } finally {
            h.close()
        }
    }

    @Test
    fun barSwitchesFromIntakesToFoodAndWorkouts(): Unit = withLocale(ru) {
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item())),
        )
        try {
            h.openFromMenu()
            h.clickTab("Питание")
            h.waitUntil { h.state.screen == AppScreen.Food }
            h.settle()
            assertEquals(listOf("Home", "Home/Food"), h.state.screenPaths)

            h.state.goHome()
            h.settle()
            h.state.openMenu()
            h.settle()
            h.waitUntil { h.scene.hasClickableTextPrefix("БАДы и витамины") }
            h.settle()
            h.clickRowPrefix("БАДы и витамины")
            h.waitUntil { h.state.screen == AppScreen.Intakes }
            h.waitUntil { h.scene.nodes().any { it.role() == Role.Tab } }
            h.settle()
            h.clickTab("Тренировки")
            h.waitUntil { h.state.screen == AppScreen.Home }
            h.settle()
            assertEquals(listOf("Home"), h.state.screenPaths)
        } finally {
            h.close()
        }
    }

    @Test
    fun changingTheDayHidesRowsUntilTheNewRecordsEmit(): Unit = withLocale(ru) {
        val yesterday = LocalDate(2026, 12, 23)
        val taken = IntakeRecord(
            itemId = "i1",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(today, LocalTime(8, 12)),
        )
        val yesterdayRecords = MutableStateFlow<List<IntakeRecord>?>(null)
        val source = IntakeSource(
            items = MutableStateFlow(listOf(item())),
            records = { from, _ ->
                if (from == today) {
                    flowOf(listOf(taken))
                } else {
                    yesterdayRecords.mapNotNull { it }
                }
            },
        )
        val h = Harness(state = AppState().apply { openMenu() }, source = source)
        try {
            h.openFromMenu()
            h.waitUntil { h.scene.nodes().any { it.description() == "Снять отметку: Железо" } }
            h.clickDescription("Предыдущий день")
            h.waitUntil { h.state.intake.day(today) == yesterday }
            h.waitUntil { h.scene.hasText("Вчера") }
            // The records of the new day have not emitted yet: header and bar stay, rows do not.
            assertFalse(h.scene.nodes().any { it.description() == "Отметить: Железо" })
            assertFalse(h.scene.hasText("Принято"))
            assertTrue(h.scene.hasText("Вчера"))
            assertTrue(h.scene.nodes().any { it.role() == Role.Tab && it.text() == "Меню" })

            yesterdayRecords.value = emptyList()
            h.waitUntil { h.scene.nodes().any { it.description() == "Отметить: Железо" } }
        } finally {
            h.close()
        }
    }

    @Test
    fun bottomBarDrawsMenuSelectedForNonQuickSection(): Unit = withLocale(ru) {
        var menuClicks = 0
        var sectionClicks = 0
        val navigation = BottomNavigation(
            quick = listOf(AppSection.WORKOUTS, AppSection.FOOD),
            onMenu = { menuClicks += 1 },
            onSection = { sectionClicks += 1 },
        )
        val scene = testScene(width = 390, height = 100, density = Density(1f)) {
            CompositionLocalProvider(LocalBottomNavigation provides navigation) {
                BybbTheme(dark = false) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        BottomBar(selected = AppSection.INTAKES)
                    }
                }
            }
        }
        try {
            repeat(3) { scene.frame(16_000_000L * (it + 1)) }
            val tabs = scene.nodes().filter { node ->
                node.config.valueOrNull(SemanticsProperties.Role) == Role.Tab &&
                    node.boundsInRoot.width > 0f &&
                    node.boundsInRoot.height > 0f
            }.sortedBy { it.boundsInRoot.left }
            assertEquals(listOf("Меню", "Тренировки", "Питание"), tabs.map { it.text() })
            val menuTab = tabs.first { it.text() == "Меню" }
            assertTrue(menuTab.config[SemanticsProperties.Selected])
            assertFalse(tabs.first { it.text() == "Тренировки" }.config[SemanticsProperties.Selected])
            menuTab.config[SemanticsActions.OnClick].action?.invoke()
            assertEquals(1, menuClicks)
            assertEquals(0, sectionClicks)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun listOpensItemOpensEditorAndBackReturnsInOrder(): Unit = withLocale(ru) {
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item())),
        )
        try {
            h.openFromMenu()
            h.waitUntil { h.scene.nodes().any { it.description() == "Отметить: Железо" } }
            h.clickDescription("Мой список")
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            assertTrue(h.scene.hasText("Мой список"))
            assertTrue(h.scene.hasText("Сейчас"))

            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.settle()
            h.waitUntil { h.scene.hasText("Принимаете") }
            assertEquals("с 1 декабря", h.scene.nodeByText("с 1 декабря").text())
            assertEquals(
                "1\u00A0таблетка в 08:00, каждый день",
                h.scene.nodeByText("1\u00A0таблетка в 08:00, каждый день").text(),
            )

            h.clickDescription("Изменить")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            assertEquals(
                listOf(
                    IntakePage.DAY,
                    IntakePage.LIST,
                    IntakePage.ITEM("i1"),
                    IntakePage.EDITOR,
                ),
                h.state.intake.pages,
            )
            h.clickNode(h.scene.backRow("Железо"))
            h.settle()
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.waitUntil { h.scene.hasText("Принимаете") }

            h.clickNode(h.scene.backRow("Мой список"))
            h.settle()
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.clickNode(h.scene.backRow("БАДы и витамины"))
            h.settle()
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
        } finally {
            h.close()
        }
    }

    @Test
    fun pauseAndResumeKeepThePastPlans(): Unit = withLocale(ru) {
        val stored = item()
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(stored)),
        )
        try {
            h.openFromMenu()
            h.clickDescription("Мой список")
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.settle()
            h.waitUntil { h.scene.hasText("Поставить на паузу") }

            h.clickText("Поставить на паузу")
            h.waitUntil { h.intake.calls.contains("save:i1") }
            h.waitUntil {
                h.intake.itemsFlow.value.single().pauses.any { it.from == today && it.to == null }
            }
            h.settle()
            val pausedItem = h.intake.itemsFlow.value.single()
            assertEquals(stored.plans, pausedItem.plans)
            h.waitUntil { h.scene.hasText("Продолжить") }
            h.waitUntil { h.scene.hasText("На паузе") }
            assertTrue(h.intake.recordsFlow.value.isEmpty())

            h.clickText("Продолжить")
            h.waitUntil { h.intake.calls.size == 2 }
            h.waitUntil { h.intake.itemsFlow.value.single().pauses.isEmpty() }
            h.settle()
            val resumed = h.intake.itemsFlow.value.single()
            assertEquals(stored.plans, resumed.plans)
            h.waitUntil { h.scene.hasText("Поставить на паузу") }
        } finally {
            h.close()
        }
    }

    @Test
    fun finishWithoutMarkTodayEndsTodayAndShowsTakeAgain(): Unit = withLocale(ru) {
        val stored = item()
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(stored)),
        )
        try {
            h.openFromMenu()
            h.clickDescription("Мой список")
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.settle()
            h.waitUntil { h.scene.hasText("Закончить приём") }

            h.clickText("Закончить приём")
            h.waitUntil { h.state.intake.itemAsk == IntakeItemAsk.FINISH }
            h.settle()
            assertTrue(h.scene.hasText("Закончить приём?"))
            assertTrue(h.scene.hasText("Отметки останутся в календаре."))

            h.clickText("Закончить")
            h.waitUntil { h.intake.calls.contains("save:i1") }
            h.waitUntil { h.intake.itemsFlow.value.single().finishedOn == today }
            h.waitUntil { h.state.intake.itemAsk == null }
            h.settle()
            val saved = h.intake.itemsFlow.value.single()
            assertEquals(stored.plans, saved.plans)
            h.waitUntil { h.scene.hasText("Принимать снова") }
        } finally {
            h.close()
        }
    }

    @Test
    fun finishWithMarkTodayEndsTomorrowAndKeepsRecords(): Unit = withLocale(ru) {
        val record = IntakeRecord(
            itemId = "i1",
            day = today,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(today, LocalTime(8, 5)),
        )
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item()), initialRecords = listOf(record)),
        )
        try {
            h.openFromMenu()
            h.clickDescription("Мой список")
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.settle()
            h.waitUntil { h.scene.hasText("Закончить приём") }

            h.clickText("Закончить приём")
            h.waitUntil { h.state.intake.itemAsk == IntakeItemAsk.FINISH }
            h.settle()
            h.clickText("Закончить")
            h.waitUntil { h.intake.calls.contains("save:i1") }
            val tomorrow = LocalDate(2026, 12, 25)
            h.waitUntil { h.intake.itemsFlow.value.single().finishedOn == tomorrow }
            h.settle()
            assertEquals(1, h.intake.recordsFlow.value.size)
            assertEquals(record, h.intake.recordsFlow.value.single())
            assertFalse(h.state.intake.itemAsk != null)
        } finally {
            h.close()
        }
    }

    @Test
    fun takeAgainOpensEditorAndRestartsWithSameLength(): Unit = withLocale(ru) {
        val original = item(
            plans = listOf(
                plan(
                    from = LocalDate(2026, 12, 1),
                    start = LocalDate(2026, 12, 1),
                    end = CourseEnd.Length(14, PeriodUnit.DAY),
                ),
            ),
        )
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(original)),
        )
        try {
            h.openFromMenu()
            h.clickDescription("Мой список")
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.settle()
            h.waitUntil { h.scene.hasText("Принимать снова") }

            h.clickText("Принимать снова")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            val draft = assertNotNull(h.state.intake.editor)
            assertEquals(today, draft.start)
            assertEquals(CourseEnd.Length(14, PeriodUnit.DAY), draft.end)
            assertTrue(draft.restartOnSave)

            h.clickText("Сохранить")
            h.waitUntil { h.intake.calls.contains("save:i1") }
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.waitUntil { h.intake.itemsFlow.value.single().plans.size == 2 }
            h.settle()
            val saved = h.intake.itemsFlow.value.single()
            assertNull(saved.finishedOn)
            assertEquals(original.plans.first(), saved.plans.first())
            val restarted = saved.plans.last()
            assertEquals(today, restarted.from)
            assertEquals(today, restarted.start)
            assertEquals(CourseEnd.Length(14, PeriodUnit.DAY), restarted.end)
            assertFalse(h.state.intake.saving)
        } finally {
            h.close()
        }
    }

    @Test
    fun deleteAsksAndReturnsToTheList(): Unit = withLocale(ru) {
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item())),
        )
        try {
            h.openFromMenu()
            h.clickDescription("Мой список")
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.settle()
            h.waitUntil { h.scene.hasText("Удалить") }

            h.clickText("Удалить")
            h.waitUntil { h.state.intake.itemAsk == IntakeItemAsk.DELETE }
            h.settle()
            assertTrue(h.scene.hasText("Удалить вместе со всеми отметками?"))

            h.clickText("Удалить")
            h.waitUntil { h.intake.calls.contains("delete:i1") }
            h.waitUntil { h.intake.itemsFlow.value.isEmpty() }
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            h.waitUntil { h.scene.hasText("Здесь будет ваш список приёмов") }
            assertNull(h.state.intake.itemAsk)
        } finally {
            h.close()
        }
    }

    @Test
    fun monthCellOpensTheDayAndBackReturnsToTheItem(): Unit = withLocale(ru) {
        val day = LocalDate(2026, 12, 19)
        val record = IntakeRecord(
            itemId = "i1",
            day = day,
            time = LocalTime(8, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalDateTime(day, LocalTime(8, 5)),
        )
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item()), initialRecords = listOf(record)),
        )
        try {
            h.openFromMenu()
            h.clickDescription("Мой список")
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.settle()
            h.waitUntil { h.scene.nodes().any { it.description() == "19 декабря, принято 1 из 1" } }

            h.clickDescription("19 декабря, принято 1 из 1")
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
            h.waitUntil { h.state.intake.day(today) == day }
            h.settle()

            h.state.back()
            h.settle()
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            assertTrue(h.scene.hasText("Принимаете"))
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreKeepsListStackMonthAskAndEditorDraft(): Unit = withLocale(ru) {
        val stored = item(
            plans = listOf(
                plan(
                    from = LocalDate(2026, 11, 15),
                    start = LocalDate(2026, 11, 15),
                ),
            ),
        )
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(stored)),
        )
        try {
            h.openFromMenu()
            h.clickDescription("Мой список")
            h.waitUntil { h.state.intake.page == IntakePage.LIST }
            h.settle()
            h.clickRowPrefix("Железо")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.settle()
            h.waitUntil { h.scene.hasText("Принимаете") }

            h.clickDescription("Предыдущий месяц")
            h.waitUntil { h.state.intake.itemMonth == YearMonth(2026, 11) }
            h.settle()
            h.waitUntil { h.scene.hasText("Закончить приём") }
            h.clickText("Закончить приём")
            h.waitUntil { h.state.intake.itemAsk == IntakeItemAsk.FINISH }
            h.settle()

            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(h.state) }
            }
            val restored = assertNotNull(
                AppState.Saver.restore(assertNotNull(saved) as List<*>),
            )
            assertEquals(IntakePage.ITEM("i1"), restored.intake.page)
            assertEquals(
                listOf(IntakePage.DAY, IntakePage.LIST, IntakePage.ITEM("i1")),
                restored.intake.pages,
            )
            assertEquals(YearMonth(2026, 11), restored.intake.itemMonth)
            assertEquals(IntakeItemAsk.FINISH, restored.intake.itemAsk)

            h.state.intake.back()
            h.settle()
            h.waitUntil { h.scene.nodes().any { it.description() == "Изменить" } }
            h.clickDescription("Изменить")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            h.setText("Название", "Железо новое")
            h.waitUntil { h.state.intake.editor?.name == "Железо новое" }
            h.settle()

            val savedEditor = with(AppState.Saver) {
                with(SaverScope { true }) { save(h.state) }
            }
            val restoredEditor = assertNotNull(
                AppState.Saver.restore(assertNotNull(savedEditor) as List<*>),
            )
            assertEquals(IntakePage.EDITOR, restoredEditor.intake.page)
            assertEquals(
                listOf(
                    IntakePage.DAY,
                    IntakePage.LIST,
                    IntakePage.ITEM("i1"),
                    IntakePage.EDITOR,
                ),
                restoredEditor.intake.pages,
            )
            assertEquals(YearMonth(2026, 11), restoredEditor.intake.itemMonth)
            assertEquals("Железо новое", restoredEditor.intake.editor?.name)
        } finally {
            h.close()
        }
    }

    @Test
    fun intakeSheetActionOpensTheItem(): Unit = withLocale(ru) {
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item(name = "Омега-3"))),
        )
        try {
            h.openFromMenu()
            h.waitUntil { h.scene.nodes().any { it.description() == "Отметить: Омега-3" } }
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.sheet != null }
            h.settle()
            assertTrue(h.scene.nodes().any { it.description() == "Открыть Омега-3" })

            h.clickDescription("Открыть Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.waitUntil { h.state.intake.sheet == null }
            h.settle()
            h.waitUntil { h.scene.hasText("Принимаете") }

            h.state.back()
            h.settle()
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
        } finally {
            h.close()
        }
    }

    @Test
    fun notificationOpensIntakesOnTheDayOfTheSlot(): Unit = withLocale(ru) {
        val yesterday = LocalDate(2026, 12, 23)
        val h = Harness(
            state = AppState().apply { openMenu() },
            intake = FakeIntake(initialItems = listOf(item())),
        )
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.state.openIntakes(yesterday)
            h.waitUntil { h.state.screen == AppScreen.Intakes }
            h.waitUntil { h.state.intake.day(today) == yesterday }
            h.waitUntil { h.scene.hasText("Вчера") }
            assertEquals(listOf("Home", "Home/Intakes"), h.state.screenPaths)
        } finally {
            h.close()
        }
    }
}
