package io.github.guluevruslan.bybb.ui.body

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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPeriod
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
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
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

class BodyMetricScreenTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val today = LocalDate(2026, 12, 22)
    private val day18 = LocalDate(2026, 12, 18)
    private val day19 = LocalDate(2026, 12, 19)
    private val border3m = LocalDate(2026, 9, 22)
    private val yearDay = LocalDate(2026, 1, 10)
    private val oldDay = LocalDate(2025, 6, 1)
    private val now = Instant.parse("2026-12-22T10:00:00Z")
    private val noCreateExercise: suspend (io.github.guluevruslan.bybb.data.NewExercise) -> String = {
        error("Not used")
    }

    private fun sampleRecords(): List<BodyRecord> = listOf(
        BodyRecord(BodyMetric.WEIGHT, oldDay, 75_000),
        BodyRecord(BodyMetric.WEIGHT, yearDay, 72_000),
        BodyRecord(BodyMetric.WEIGHT, border3m, 71_400),
        BodyRecord(BodyMetric.WEIGHT, day18, 68_400),
        BodyRecord(BodyMetric.WEIGHT, day19, 68_000),
        BodyRecord(BodyMetric.BICEPS_RIGHT, day18, 290),
        BodyRecord(BodyMetric.BICEPS_RIGHT, day19, 295),
        BodyRecord(BodyMetric.BICEPS_LEFT, day19, 290),
        BodyRecord(BodyMetric.FAT, day19, 250),
    )

    private class Clock {
        var time = 0L
            private set

        fun render(scene: ImageComposeScene, stepNanos: Long = FRAME_NANOS) {
            time += stepNanos
            scene.frame(time)
        }

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.click(x, y) { render(it) }
        }

        fun settle(scene: ImageComposeScene) {
            repeat(20) { render(scene) }
        }
    }

    private class FakeBodyActions(
        val profileFlow: MutableStateFlow<BodyProfile>,
        val recordsFlow: MutableStateFlow<List<BodyRecord>>,
    ) : BodyActions {
        val calls = mutableListOf<String>()
        val saved = mutableListOf<Pair<LocalDate, Map<BodyMetric, Int>>>()
        val deleted = mutableListOf<Pair<BodyMetric, LocalDate>>()
        var gate: CompletableDeferred<Unit>? = null
        var failNext = 0

        override suspend fun save(day: LocalDate, values: Map<BodyMetric, Int>, today: LocalDate) {
            calls += "save:$day"
            gate?.await()
            if (failNext > 0) {
                failNext -= 1
                throw IllegalStateException("Write failed")
            }
            saved += day to values
            val kept = recordsFlow.value.filterNot { it.day == day && it.metric in values.keys }
            recordsFlow.value = kept + values.map { (metric, value) ->
                BodyRecord(metric = metric, day = day, value = value)
            }
        }

        override suspend fun delete(metric: BodyMetric, day: LocalDate) {
            calls += "delete:${metric.name}:$day"
            deleted += metric to day
            recordsFlow.value = recordsFlow.value.filterNot {
                it.metric == metric && it.day == day
            }
        }

        override suspend fun setSex(sex: Sex?) = Unit

        override suspend fun setBirthDate(date: LocalDate?) = Unit

        override suspend fun setHeight(heightMillimetres: Int?) = Unit
    }

    private object FakeProgramActions : ProgramActions {
        override suspend fun create(new: NewProgram): String = error("Not used")

        override suspend fun changeItems(
            id: String,
            change: (List<ProgramItem>) -> List<ProgramItem>,
        ) {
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

        override suspend fun copy(id: String, name: String): String = error("Not used")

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

    private object FakeWorkoutActions : WorkoutActions {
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

    private inner class Harness(
        val state: AppState,
        val profileFlow: MutableStateFlow<BodyProfile>,
        val recordsFlow: MutableStateFlow<List<BodyRecord>>,
        val actions: FakeBodyActions,
        val clock: Clock,
        val scene: ImageComposeScene,
    ) {
        fun settle() = clock.settle(scene)

        fun clickNode(node: SemanticsNode) {
            val center = node.center()
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String) = clickNode(scene.nodeByText(text))

        fun clickRow(prefix: String) = clickNode(scene.nodeByClickableTextPrefix(prefix))

        fun clickDescription(description: String) =
            clickNode(scene.nodeByDescription(description))

        fun hasDescription(description: String): Boolean =
            scene.nodes().any {
                it.description() == description &&
                    it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f
            }

        fun waitUntil(condition: () -> Boolean) {
            repeat(40) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun setTextFieldText(description: String, text: String) {
            scene.setTextFieldText(description, text)
            clock.render(scene)
        }

        fun insertTextAtCursor(description: String, text: String) {
            val action = scene.nodeByDescription(description)
                .config[SemanticsActions.InsertTextAtCursor]
            assertTrue(action.action!!.invoke(AnnotatedString(text)) == true)
            clock.render(scene)
        }

        fun texts(): List<String> = scene.nodes().map { it.text() }

        fun selection(description: String): TextRange {
            val node = scene.nodeByDescription(description)
            return node.config.valueOrNull(SemanticsProperties.TextSelectionRange)
                ?: error("Node '$description' has no selection")
        }

        fun chartNode(): SemanticsNode = scene.nodes().first { node ->
            node.description().startsWith("Как менялся показатель") &&
                node.boundsInRoot.width > 0f
        }

        fun clickChart(fraction: Float) {
            val bounds = chartNode().boundsInRoot
            val plotLeft = bounds.left + 40f
            val plotWidth = bounds.width - 40f - 14f
            val x = plotLeft + plotWidth * fraction
            val y = bounds.top + bounds.height / 2f
            clock.click(scene, x, y)
            settle()
        }
    }

    private fun openHarness(
        state: AppState = AppState(),
        profileFlow: MutableStateFlow<BodyProfile> = MutableStateFlow(BodyProfile()),
        recordsFlow: MutableStateFlow<List<BodyRecord>> = MutableStateFlow(sampleRecords()),
    ): Harness {
        val actions = FakeBodyActions(profileFlow, recordsFlow)
        val programs = MutableStateFlow(emptyList<Program>())
        val own = MutableStateFlow(emptyList<CatalogExercise>())
        val noWorkout = MutableStateFlow<Workout?>(null)
        val noNotes = MutableStateFlow<Map<String, String>>(emptyMap())
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = own,
                actions = FakeProgramActions,
                createExercise = noCreateExercise,
                today = today,
                dark = false,
                workout = noWorkout,
                exerciseNotes = noNotes,
                workoutActions = FakeWorkoutActions,
                now = { now },
                bodyProfile = profileFlow,
                bodyRecords = recordsFlow,
                bodyActions = actions,
            )
        }
        return Harness(state, profileFlow, recordsFlow, actions, clock, scene)
    }

    private fun openBody(h: Harness) {
        if (h.state.screen == AppScreen.Home) {
            h.state.openMenu()
            h.state.openBody()
        }
        h.settle()
        assertEquals(AppScreen.Body, h.state.screen)
    }

    private fun openBasics(h: Harness) {
        openBody(h)
        h.clickRow("Основное")
        h.settle()
        assertEquals(AppScreen.BodyBasics, h.state.screen)
    }

    private fun openGirths(h: Harness) {
        openBody(h)
        h.clickRow("Обхваты")
        h.settle()
        assertEquals(AppScreen.BodyGirths, h.state.screen)
    }

    private fun openWeightPage(h: Harness) {
        openBasics(h)
        h.clickRow("Вес")
        h.settle()
        assertEquals(AppScreen.BodyMetric, h.state.screen)
        assertEquals(BodyMetric.WEIGHT, h.state.body.metric)
    }

    private fun saveState(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }

    @Test
    fun pageShowsValueChangeChartHintAndList(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            val texts = h.texts()
            assertTrue(texts.any { it == "Вес" })
            assertTrue(texts.any { it == "68" })
            assertTrue(texts.any { it == "кг" })
            assertTrue(texts.any { it == "19 декабря, \u22123,4 кг за 3 месяца" })
            assertTrue(texts.any { it == "3 месяца" })
            assertTrue(texts.any { it == "Год" })
            assertTrue(texts.any { it == "Всё" })
            assertTrue(texts.any { it == "Лучше утром, до еды, в одно и то же время." })
            assertTrue(texts.any { it == "Все замеры" })
            assertTrue(texts.any { it == "Записать замер" })
            assertTrue(texts.any { it == "19 декабря: 68 кг" })
            assertTrue(texts.any { it.startsWith("19 декабря") })
            val chart = h.chartNode()
            assertTrue(chart.description().contains("71,4 кг"))
            assertTrue(chart.description().contains("68 кг"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun periodChipsChangeTheChangeAndChart(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            h.clickText("Год")
            h.settle()
            assertEquals(BodyPeriod.YEAR, h.state.body.period)
            assertTrue(h.texts().any { it == "19 декабря, \u22124 кг за год" })
            assertTrue(h.chartNode().description().contains("72 кг"))

            h.clickText("Всё")
            h.settle()
            assertEquals(BodyPeriod.ALL, h.state.body.period)
            assertTrue(h.texts().any { it == "19 декабря, \u22127 кг за всё время" })
            assertTrue(h.chartNode().description().contains("75 кг"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun chartStartsAtTheLastDayAndATapSelectsTheNearest(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            assertTrue(h.texts().any { it == "19 декабря: 68 кг" })

            h.clickChart(0f)
            assertEquals(border3m, h.state.body.day)
            assertTrue(h.texts().any { it == "22 сентября: 71,4 кг" })

            val fraction = chartDayFraction(day18, border3m, day19)
            h.clickChart(fraction)
            assertEquals(day18, h.state.body.day)
            assertTrue(h.texts().any { it == "18 декабря: 68,4 кг" })

            h.clickChart(1f)
            assertEquals(day19, h.state.body.day)
            assertTrue(h.texts().any { it == "19 декабря: 68 кг" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun recordSheetPrefillsSelectsStepsAndSaves(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            h.clickText("Записать замер")
            h.settle()
            assertNotNull(h.state.body.measure)
            assertTrue(h.texts().any { it == "Вес" })
            assertTrue(h.hasDescription("Дата: Сегодня"))
            assertEquals("68", h.scene.textFieldText("Вес"))
            assertTrue(h.texts().any { it == "19 декабря: 68" })

            // Typing replaces the selected value.
            h.clickNode(h.scene.nodeByDescription("Вес"))
            h.settle()
            h.insertTextAtCursor("Вес", "70")
            assertEquals("70", h.state.body.measure?.values?.get(BodyMetric.WEIGHT))

            // Minus and plus use the step of the metric.
            h.clickDescription("Вес: больше")
            h.settle()
            assertEquals("70,1", h.state.body.measure?.values?.get(BodyMetric.WEIGHT))
            h.clickDescription("Вес: меньше")
            h.settle()
            h.clickDescription("Вес: меньше")
            h.settle()
            assertEquals("69,9", h.state.body.measure?.values?.get(BodyMetric.WEIGHT))

            // The range borders hold.
            h.setTextFieldText("Вес", "400")
            h.clickDescription("Вес: больше")
            h.settle()
            assertEquals("400", h.state.body.measure?.values?.get(BodyMetric.WEIGHT))
            h.setTextFieldText("Вес", "20")
            h.clickDescription("Вес: меньше")
            h.settle()
            assertEquals("20", h.state.body.measure?.values?.get(BodyMetric.WEIGHT))

            h.setTextFieldText("Вес", "69,2")
            h.clickText("Сохранить")
            h.waitUntil { h.actions.saved.isNotEmpty() && h.state.body.measure == null }
            h.settle()
            assertEquals(today, h.actions.saved.single().first)
            assertEquals(mapOf(BodyMetric.WEIGHT to 69_200), h.actions.saved.single().second)
            assertTrue(h.texts().any { it == "69,2" })
            assertTrue(h.texts().any { it == "Сегодня, \u22122,2 кг за 3 месяца" })
            assertTrue(h.texts().any { it == "Замер сохранён" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun emptyAndInvalidValuesDoNotSave(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            h.clickText("Записать замер")
            h.settle()
            h.setTextFieldText("Вес", "")
            h.clickText("Сохранить")
            h.settle()
            assertNotNull(h.state.body.measure)
            assertTrue(h.texts().any { it == "Введите число" })
            assertTrue(h.actions.saved.isEmpty())

            h.setTextFieldText("Вес", "500")
            assertTrue(h.texts().any { it == "проверьте число" })
            h.clickText("Сохранить")
            h.settle()
            assertNotNull(h.state.body.measure)
            assertTrue(h.texts().any { it == "Проверьте число" })
            assertTrue(h.actions.saved.isEmpty())
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun tapOnTheFieldSelectsTheWholeText(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            h.clickText("Записать замер")
            h.settle()
            assertEquals("68", h.scene.textFieldText("Вес"))
            val before = h.selection("Вес")
            assertTrue(before.collapsed)
            assertEquals(TextRange(2), before)

            h.clickNode(h.scene.nodeByDescription("Вес"))
            h.settle()
            assertEquals(TextRange(0, 2), h.selection("Вес"))

            // The second tap after the double-click window collapses the selection.
            val center = h.scene.nodeByDescription("Вес").center()
            val later = System.currentTimeMillis() + 2000
            h.scene.sendPointerEvent(PointerEventType.Press, center, timeMillis = later)
            h.clock.render(h.scene)
            h.scene.sendPointerEvent(PointerEventType.Release, center, timeMillis = later + 50)
            h.clock.render(h.scene)
            h.settle()
            assertTrue(h.selection("Вес").collapsed)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun tapOnTheFieldThenTypingReplacesTheText(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            h.clickText("Записать замер")
            h.settle()
            assertEquals("68", h.scene.textFieldText("Вес"))

            h.clickNode(h.scene.nodeByDescription("Вес"))
            h.settle()
            assertEquals(TextRange(0, 2), h.selection("Вес"))

            h.insertTextAtCursor("Вес", "70")
            assertEquals("70", h.state.body.measure?.values?.get(BodyMetric.WEIGHT))
            assertEquals("70", h.scene.textFieldText("Вес"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun dateSheetChangesTheDayAndBackClosesSheetsFirst(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            h.clickText("Записать замер")
            h.settle()
            h.clickDescription("Дата: Сегодня")
            h.settle()
            assertTrue(h.state.body.measure?.calendarOpen == true)
            assertTrue(h.texts().any { it == "Декабрь 2026" })
            assertTrue(h.hasDescription("19 декабря, есть замер"))

            h.clickDescription("19 декабря, есть замер")
            h.settle()
            assertEquals(false, h.state.body.measure?.calendarOpen)
            assertEquals(day19, h.state.body.measure?.day)
            assertTrue(h.hasDescription("Дата: 19 декабря"))
            assertEquals("68", h.scene.textFieldText("Вес"))
            assertTrue(h.texts().any { it == "18 декабря: 68,4" })

            // Back closes the date sheet first, then the sheet, then the page.
            h.clickDescription("Дата: 19 декабря")
            h.settle()
            assertTrue(h.state.body.measure?.calendarOpen == true)
            h.state.back()
            h.settle()
            assertEquals(false, h.state.body.measure?.calendarOpen)
            assertNotNull(h.state.body.measure)
            assertEquals(AppScreen.BodyMetric, h.state.screen)

            h.state.back()
            h.settle()
            assertNull(h.state.body.measure)
            assertEquals(AppScreen.BodyMetric, h.state.screen)

            h.state.back()
            h.settle()
            assertEquals(AppScreen.BodyBasics, h.state.screen)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun emptyWeightRowOpensTheSheetDirectlyFromTheBasicsPage(): Unit = withLocale(ru) {
        val records = MutableStateFlow(listOf(BodyRecord(BodyMetric.FAT, day19, 250)))
        val h = openHarness(recordsFlow = records)
        try {
            openBasics(h)
            h.clickRow("Вес")
            h.settle()
            assertEquals(AppScreen.BodyBasics, h.state.screen)
            assertNotNull(h.state.body.measure)
            assertFalse(h.texts().any { it == "Записать замер" })
            assertEquals("", h.scene.textFieldText("Вес"))

            h.clickText("Сохранить")
            h.settle()
            assertTrue(h.texts().any { it == "Введите число" })

            h.setTextFieldText("Вес", "70")
            h.clickText("Сохранить")
            h.waitUntil { h.actions.saved.isNotEmpty() && h.state.body.measure == null }
            h.settle()
            assertEquals(today, h.actions.saved.single().first)
            assertEquals(mapOf(BodyMetric.WEIGHT to 70_000), h.actions.saved.single().second)
            assertTrue(h.texts().any { it.startsWith("Вес 22 декабря") })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun correctionSavesAndDeletingTheLastRecordClosesThePage(): Unit = withLocale(ru) {
        val records = MutableStateFlow(
            listOf(
                BodyRecord(BodyMetric.WEIGHT, day18, 68_400),
                BodyRecord(BodyMetric.WEIGHT, day19, 68_000),
            ),
        )
        val h = openHarness(recordsFlow = records)
        try {
            openWeightPage(h)
            h.clickRow("19 декабря")
            h.settle()
            assertTrue(h.texts().any { it == "Вес, 19 декабря" })
            assertEquals("68", h.scene.textFieldText("Вес"))
            assertTrue(h.texts().any { it == "Удалить замер" })

            h.setTextFieldText("Вес", "67,5")
            h.clickText("Сохранить")
            h.waitUntil { h.actions.saved.isNotEmpty() && h.state.body.measure == null }
            h.settle()
            assertEquals(mapOf(BodyMetric.WEIGHT to 67_500), h.actions.saved.single().second)
            assertTrue(h.texts().any { it == "67,5" })
            assertTrue(h.texts().any { it == "Замер сохранён" })

            // Delete one of two records: the page stays with the remaining one.
            h.clickRow("19 декабря")
            h.settle()
            h.clickText("Удалить замер")
            h.waitUntil { h.actions.deleted.size == 1 && h.state.body.measure == null }
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            assertTrue(h.texts().any { it == "68,4" })
            assertTrue(h.texts().any { it == "Замер удалён" })

            // Deleting the last record returns to the Basics part page.
            h.clickRow("18 декабря")
            h.settle()
            h.clickText("Удалить замер")
            h.waitUntil { h.state.screen == AppScreen.BodyBasics && h.actions.deleted.size == 2 }
            h.settle()
            assertTrue(h.texts().any { it == "Основное" })
            assertTrue(h.texts().any { it == "Состояние тела" })
            assertTrue(h.texts().any { it == "Замер удалён" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun pairPageSheetAndPairDelete(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openGirths(h)
            h.clickRow("Бицепс")
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            assertEquals(BodyMetric.BICEPS_RIGHT, h.state.body.metric)
            assertTrue(h.texts().any { it == "Обхваты" })
            assertTrue(h.texts().any { it == "Бицепс" })
            assertTrue(h.texts().any { it == "29,5 / 29" })
            assertTrue(h.texts().any { it == "19 декабря, справа и слева" })
            assertTrue(h.texts().any { it == "правый" })
            assertTrue(h.texts().any { it == "левый" })
            assertTrue(h.texts().any { it == "19 декабря: 29,5 / 29 см" })

            h.clickText("Записать замер")
            h.settle()
            assertTrue(h.texts().any { it == "Правый" })
            assertTrue(h.texts().any { it == "Левый" })
            assertEquals("29,5", h.scene.textFieldText("Бицепс, правый"))
            assertEquals("29", h.scene.textFieldText("Бицепс, левый"))

            h.clickDescription("Бицепс, правый: больше")
            h.settle()
            assertEquals("30", h.scene.textFieldText("Бицепс, правый"))
            h.setTextFieldText("Бицепс, левый", "28,5")
            h.clickText("Сохранить")
            h.waitUntil { h.actions.saved.isNotEmpty() && h.state.body.measure == null }
            h.settle()
            assertEquals(
                mapOf(BodyMetric.BICEPS_RIGHT to 300, BodyMetric.BICEPS_LEFT to 285),
                h.actions.saved.single().second,
            )
            assertTrue(h.texts().any { it == "30 / 28,5" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun pairDeleteStaysUntilTheLastSideIsDeleted(): Unit = withLocale(ru) {
        val records = MutableStateFlow(
            listOf(
                BodyRecord(BodyMetric.BICEPS_RIGHT, day19, 295),
                BodyRecord(BodyMetric.BICEPS_LEFT, day19, 290),
            ),
        )
        val h = openHarness(recordsFlow = records)
        try {
            openGirths(h)
            h.clickRow("Бицепс")
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)

            // Delete the right side: the left one stays and the page stays open.
            h.clickRow("19 декабря")
            h.settle()
            assertTrue(h.texts().any { it == "Бицепс, 19 декабря" })
            h.clickText("Удалить замер")
            h.waitUntil { h.actions.deleted.size == 1 && h.state.body.measure == null }
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            assertEquals(BodyMetric.BICEPS_RIGHT, h.actions.deleted.single().first)
            assertTrue(h.texts().any { it == "– / 29" })

            // Delete the left side: the last record closes the page.
            h.clickRow("19 декабря")
            h.settle()
            assertEquals("29", h.scene.textFieldText("Бицепс, левый"))
            h.clickText("Удалить замер")
            h.waitUntil { h.state.screen == AppScreen.BodyGirths && h.actions.deleted.size == 2 }
            h.settle()
            assertEquals(BodyMetric.BICEPS_LEFT, h.actions.deleted[1].first)
            assertTrue(h.texts().any { it == "Обхваты" })
            assertTrue(h.texts().any { it == "Состояние тела" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun draftPagePeriodAndSheetSurviveRestore(): Unit = withLocale(ru) {
        val h = openHarness()
        var saved: Any? = null
        try {
            openWeightPage(h)
            h.clickText("Год")
            h.settle()
            val yearChart = h.chartNode()
            assertTrue(yearChart.description().contains("72 кг"))
            h.clickChart(chartDayFraction(day18, yearDay, day19))
            assertEquals(day18, h.state.body.day)

            h.clickText("Записать замер")
            h.settle()
            h.clickDescription("Дата: Сегодня")
            h.settle()
            h.clickDescription("Предыдущий месяц")
            h.settle()
            assertTrue(h.texts().any { it == "Ноябрь 2026" })
            h.clickDescription("15 ноября")
            h.settle()
            assertEquals(LocalDate(2026, 11, 15), h.state.body.measure?.day)
            assertEquals("71,4", h.scene.textFieldText("Вес"))
            h.setTextFieldText("Вес", "70")
            saved = assertNotNull(saveState(h.state))
        } finally {
            h.scene.closeFrames()
        }

        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.BodyMetric, restored.screen)
        assertEquals(BodyMetric.WEIGHT, restored.body.metric)
        assertEquals(BodyPeriod.YEAR, restored.body.period)
        assertEquals(day18, restored.body.day)
        val draft = assertNotNull(restored.body.measure)
        assertEquals(LocalDate(2026, 11, 15), draft.day)
        assertEquals("70", draft.values[BodyMetric.WEIGHT])
        assertEquals("Home/Menu/Body/BodyBasics/BodyMetric:WEIGHT", restored.screenPaths.last())

        val h2 = openHarness(state = restored)
        try {
            h2.settle()
            assertEquals("70", h2.scene.textFieldText("Вес"))
            assertTrue(h2.hasDescription("Дата: 15 ноября"))
            h2.state.back()
            h2.settle()
            assertNull(h2.state.body.measure)
            assertTrue(h2.texts().any { it == "18 декабря: 68,4 кг" })
        } finally {
            h2.scene.closeFrames()
        }

        // Older saved state without the metric page restores to the Basics part page.
        val older = assertNotNull(
            AppState.Saver.restore(
                (saved as Map<*, *>).filterKeys { it != "bodyMetricPage" && it != "bodyMeasure" },
            ),
        )
        assertEquals(AppScreen.BodyBasics, older.screen)
        assertNull(older.body.metric)
        assertNull(older.body.measure)
        assertNull(older.body.day)
        assertEquals(BodyPeriod.THREE_MONTHS, older.body.period)
    }

    @Test
    fun russianLabels(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            assertTrue(h.texts().any { it == "3 месяца" })
            assertTrue(h.texts().any { it == "Год" })
            assertTrue(h.texts().any { it == "Всё" })
            assertTrue(h.texts().any { it == "Все замеры" })
            assertTrue(h.texts().any { it == "Записать замер" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun englishLabels(): Unit = withLocale(en) {
        val h = openHarness()
        try {
            h.settle()
            h.clickText("Menu")
            h.settle()
            h.clickRow("My body")
            h.settle()
            h.clickRow("Basics")
            h.settle()
            h.clickRow("Weight")
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            val texts = h.texts()
            assertTrue(texts.any { it == "Basics" })
            assertTrue(texts.any { it == "Weight" })
            assertTrue(texts.any { it == "68" })
            assertTrue(texts.any { it == "December 19, \u22123.4 kg in 3 months" })
            assertTrue(texts.any { it == "3 months" })
            assertTrue(texts.any { it == "Year" })
            assertTrue(texts.any { it == "All" })
            assertTrue(
                texts.any { it == "Best in the morning, before eating, at the same time." },
            )
            assertTrue(texts.any { it == "All measurements" })
            assertTrue(texts.any { it == "Record a measurement" })
            assertTrue(texts.any { it == "December 19: 68 kg" })

            h.state.back()
            h.settle()
            assertEquals(AppScreen.BodyBasics, h.state.screen)
            h.state.back()
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)
            h.clickRow("Girths")
            h.settle()
            assertEquals(AppScreen.BodyGirths, h.state.screen)
            h.clickRow("Biceps")
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            assertTrue(h.texts().any { it == "Girths" })
            assertTrue(h.texts().any { it == "right" })
            assertTrue(h.texts().any { it == "left" })
            h.clickText("Record a measurement")
            h.settle()
            assertTrue(h.texts().any { it == "Biceps" })
            assertTrue(h.texts().any { it == "Right" })
            assertTrue(h.texts().any { it == "Left" })
            assertEquals("29.5", h.scene.textFieldText("Biceps, right"))
            assertEquals("29", h.scene.textFieldText("Biceps, left"))
            h.state.back()
            h.settle()
            h.state.back()
            h.settle()
            assertEquals(AppScreen.BodyGirths, h.state.screen)
            h.state.back()
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)
            h.clickRow("Basics")
            h.settle()
            h.clickRow("Weight")
            h.settle()
            h.clickRow("December 19")
            h.settle()
            assertTrue(h.texts().any { it == "Weight, December 19" })
            assertTrue(h.texts().any { it == "Delete the measurement" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun secondTapOnSaveWhileWritingSavesOnce(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            h.clickText("Записать замер")
            h.settle()
            val gate = CompletableDeferred<Unit>()
            h.actions.gate = gate

            h.clickText("Сохранить")
            h.clock.render(h.scene)
            h.clickText("Сохранить")
            h.clock.render(h.scene)
            assertNotNull(h.state.body.measure)
            assertEquals(1, h.actions.calls.size)
            assertTrue(h.actions.saved.isEmpty())

            gate.complete(Unit)
            h.waitUntil { h.actions.saved.size == 1 && h.state.body.measure == null }
            h.settle()
            assertEquals(1, h.actions.calls.size)
            assertEquals(mapOf(BodyMetric.WEIGHT to 68_000), h.actions.saved.single().second)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun failedSaveShowsMessageKeepsDraftAndNextTapSaves(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openWeightPage(h)
            h.clickText("Записать замер")
            h.settle()
            h.setTextFieldText("Вес", "69,2")
            h.actions.failNext = 1

            h.clickText("Сохранить")
            h.waitUntil { h.actions.calls.size == 1 }
            h.settle()
            assertNotNull(h.state.body.measure)
            assertEquals("69,2", h.state.body.measure?.values?.get(BodyMetric.WEIGHT))
            assertEquals("69,2", h.scene.textFieldText("Вес"))
            assertTrue(h.texts().any { it == "Не удалось сохранить изменения" })
            assertTrue(h.actions.saved.isEmpty())

            h.clickText("Сохранить")
            h.waitUntil { h.actions.saved.size == 1 && h.state.body.measure == null }
            h.settle()
            assertEquals(2, h.actions.calls.size)
            assertEquals(mapOf(BodyMetric.WEIGHT to 69_200), h.actions.saved.single().second)
            assertTrue(h.texts().any { it == "Замер сохранён" })
        } finally {
            h.scene.closeFrames()
        }
    }

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.center(): Offset {
        val rect = boundsInRoot
        return Offset(rect.center.x, rect.center.y)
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

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByClickableTextPrefix(title: String): SemanticsNode =
        nodes().firstOrNull { node ->
            SemanticsActions.OnClick in node.config &&
                node.text().startsWith(title) &&
                node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Clickable node '$title' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.textFieldText(description: String): String {
        val node = nodeByDescription(description)
        return node.config.valueOrNull(SemanticsProperties.EditableText)?.text ?: ""
    }

    private fun ImageComposeScene.setTextFieldText(description: String, text: String) {
        val node = nodeByDescription(description)
        val action = node.config[SemanticsActions.SetText]
        val result = action.action?.invoke(AnnotatedString(text))
        assertTrue(result == true, "Could not set the text field $description")
    }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
    }
}
