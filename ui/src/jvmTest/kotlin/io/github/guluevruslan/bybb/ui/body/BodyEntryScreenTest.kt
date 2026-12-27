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
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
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

class BodyEntryScreenTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val today = LocalDate(2026, 12, 22)
    private val earlier = LocalDate(2026, 12, 19)
    private val now = Instant.parse("2026-12-22T10:00:00Z")
    private val noCreateExercise: suspend (io.github.guluevruslan.bybb.data.NewExercise) -> String = {
        error("Not used")
    }

    private fun sampleRecords(): List<BodyRecord> = listOf(
        BodyRecord(BodyMetric.FAT, earlier, 250),
        BodyRecord(BodyMetric.WATER, earlier, 520),
        BodyRecord(BodyMetric.MUSCLE, earlier, 27_400),
        BodyRecord(BodyMetric.CHEST, earlier, 920),
        BodyRecord(BodyMetric.WAIST, earlier, 720),
        BodyRecord(BodyMetric.BICEPS_RIGHT, earlier, 295),
        BodyRecord(BodyMetric.BICEPS_LEFT, earlier, 290),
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

        // Renders frames for 300 ms so that a layer change settles before the next tap.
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
            recordsFlow.value = recordsFlow.value.filterNot { it.metric == metric && it.day == day }
        }

        override suspend fun setSex(sex: Sex?) {
            calls += "sex:${sex?.name ?: "none"}"
            profileFlow.value = profileFlow.value.copy(sex = sex)
        }

        override suspend fun setBirthDate(date: LocalDate?) {
            calls += "birth:${date ?: "none"}"
            profileFlow.value = profileFlow.value.copy(birthDate = date)
        }

        override suspend fun setHeight(heightMillimetres: Int?) {
            calls += "height:${heightMillimetres ?: "none"}"
            profileFlow.value = profileFlow.value.copy(heightMillimetres = heightMillimetres)
        }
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
        private var lastEventTime = 0L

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

        fun selection(description: String): TextRange {
            val node = scene.nodeByDescription(description)
            return node.config.valueOrNull(SemanticsProperties.TextSelectionRange)
                ?: error("Node '$description' has no selection")
        }

        fun tapLater(description: String) {
            val center = scene.nodeByDescription(description).center()
            val later = maxOf(System.currentTimeMillis(), lastEventTime) + 2000
            scene.sendPointerEvent(PointerEventType.Press, center, timeMillis = later)
            clock.render(scene)
            scene.sendPointerEvent(PointerEventType.Release, center, timeMillis = later + 50)
            lastEventTime = later + 50
            clock.render(scene)
            settle()
        }

        fun texts(): List<String> = scene.nodes().map { it.text() }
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

    private fun openEntry(h: Harness, partText: String = "Обхваты") {
        openBody(h)
        h.clickDescription("Записать: $partText")
        h.settle()
        assertEquals(AppScreen.BodyEntry, h.state.screen)
    }

    private fun saveState(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }

    @Test
    fun entryShowsOnlyMetricsOfThePartInOrderWithPreviousValues(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h, "Состав тела")
            assertTrue(h.texts().any { it == "Состояние тела" })
            assertTrue(h.texts().any { it == "Состав тела" })
            assertTrue(h.texts().any { it == "Сегодня" })
            assertTrue(h.texts().any { it == "Заполните только то, что измерили." })
            assertTrue(h.texts().any { it == "Жир" })
            assertTrue(h.texts().any { it == "Вода" })
            assertTrue(h.texts().any { it == "Мышцы" })
            assertFalse(h.texts().any { it == "Шея" })
            assertTrue(h.texts().any { it == "было 25 %" })
            assertTrue(h.texts().any { it == "было 52 %" })
            assertTrue(h.texts().any { it == "было 27,4 кг" })
            assertTrue(h.texts().any { it == "Сохранить" })
            assertEquals("", h.scene.textFieldText("Жир"))
            assertEquals("", h.scene.textFieldText("Вода"))
            assertEquals("", h.scene.textFieldText("Мышцы"))

            h.state.back()
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)

            openEntry(h, "Обхваты")
            assertTrue(h.texts().any { it == "Обхваты" })
            assertFalse(h.texts().any { it == "Жир" })
            val titles = listOf(
                "Шея",
                "Плечи",
                "Грудь",
                "Талия",
                "Бёдра",
                "Бицепс, правый",
                "Бицепс, левый",
                "Бедро, правое",
                "Бедро, левое",
                "Икроножная, правая",
                "Икроножная, левая",
            )
            val texts = h.texts()
            val positions = titles.map { title ->
                val index = texts.indexOf(title)
                assertTrue(index >= 0, "Missing title $title")
                index
            }
            assertEquals(positions.sorted(), positions)
            assertTrue(h.texts().any { it == "было 92 см" })
            assertTrue(h.texts().any { it == "было 29,5 см" })
            assertEquals("", h.scene.textFieldText("Грудь"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun savesOnlyFilledFieldsAndClearingKeepsTheRecord(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h)
            h.setTextFieldText("Грудь", "91,5")
            h.setTextFieldText("Талия", "71")
            assertTrue(h.texts().any { it == "Сохранить" })
            assertEquals("91,5", h.state.body.entry?.values?.get(BodyMetric.CHEST))

            h.clickText("Сохранить")
            h.waitUntil { h.state.screen == AppScreen.Body && h.actions.saved.isNotEmpty() }
            h.settle()
            assertEquals(
                mapOf(BodyMetric.CHEST to 915, BodyMetric.WAIST to 710),
                h.actions.saved.single().second,
            )
            assertEquals(today, h.actions.saved.single().first)
            assertTrue(h.texts().any { it == "Замер сохранён" })
            val todayRecords = h.recordsFlow.value.filter { it.day == today }
            assertEquals(
                mapOf(BodyMetric.CHEST to 915, BodyMetric.WAIST to 710),
                todayRecords.associate { it.metric to it.value },
            )
            // Old records stay.
            assertTrue(
                h.recordsFlow.value.any {
                    it.day == earlier && it.metric == BodyMetric.BICEPS_RIGHT && it.value == 295
                },
            )

            // Reopening the same day fills the stored values for correction.
            h.clickDescription("Записать: Обхваты")
            h.settle()
            assertEquals("91,5", h.scene.textFieldText("Грудь"))
            assertEquals("71", h.scene.textFieldText("Талия"))
            assertTrue(h.texts().any { it == "Сохранить" })
            assertTrue(h.texts().any { it == "было 92 см" })

            // Clearing a field that had a record of this day does not delete it.
            h.setTextFieldText("Талия", "")
            assertTrue(h.texts().any { it == "Сохранить" })
            h.clickText("Сохранить")
            h.waitUntil { h.actions.saved.size == 2 && h.state.screen == AppScreen.Body }
            h.settle()
            assertEquals(mapOf(BodyMetric.CHEST to 915), h.actions.saved[1].second)
            assertTrue(
                h.recordsFlow.value.any {
                    it.day == today && it.metric == BodyMetric.WAIST && it.value == 710
                },
            )
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun emptyAndInvalidValuesDoNotSave(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h, "Состав тела")
            h.clickText("Сохранить")
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertTrue(h.texts().any { it == "Введите хотя бы одно число" })
            assertTrue(h.actions.saved.isEmpty())

            h.setTextFieldText("Жир", "99")
            assertTrue(h.texts().any { it == "проверьте число" })
            assertTrue(h.texts().any { it == "Сохранить" })
            h.clickText("Сохранить")
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertTrue(h.texts().any { it == "Проверьте отмеченные числа" })
            assertTrue(h.actions.saved.isEmpty())

            h.setTextFieldText("Жир", "25")
            assertFalse(h.texts().any { it == "проверьте число" })
            h.clickText("Сохранить")
            h.waitUntil { h.state.screen == AppScreen.Body }
            h.settle()
            assertEquals(mapOf(BodyMetric.FAT to 250), h.actions.saved.single().second)
            assertTrue(h.texts().any { it == "Замер сохранён" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun tapSelectsTheWholeNumberAndTypingReplacesIt(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h)
            h.setTextFieldText("Грудь", "100")
            assertEquals("100", h.scene.textFieldText("Грудь"))

            h.clickDescription("Грудь")
            h.settle()
            assertEquals(TextRange(0, 3), h.selection("Грудь"))

            h.insertTextAtCursor("Грудь", "5")
            assertEquals("5", h.scene.textFieldText("Грудь"))
            assertEquals("5", h.state.body.entry?.values?.get(BodyMetric.CHEST))

            // A second tap while focused puts the cursor and removes the selection.
            h.tapLater("Грудь")
            assertTrue(h.selection("Грудь").collapsed)

            // A letter is cleaned and does not appear.
            h.insertTextAtCursor("Грудь", "a")
            assertEquals("5", h.scene.textFieldText("Грудь"))
            assertEquals("5", h.state.body.entry?.values?.get(BodyMetric.CHEST))

            // An outside change shows the new text with the cursor at the end.
            h.clickDescription("Дата: Сегодня")
            h.settle()
            h.clickDescription("19 декабря, есть замер")
            h.settle()
            assertEquals("5", h.scene.textFieldText("Грудь"))
            assertEquals("72", h.scene.textFieldText("Талия"))
            val waist = h.selection("Талия")
            assertTrue(waist.collapsed)
            assertEquals(TextRange(2), waist)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun typingKeepsTheCursorAtTheEnd(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h)
            h.insertTextAtCursor("Грудь", "9")
            h.insertTextAtCursor("Грудь", "1")
            h.insertTextAtCursor("Грудь", ",")
            h.insertTextAtCursor("Грудь", "5")
            assertEquals("91,5", h.state.body.entry?.values?.get(BodyMetric.CHEST))
            assertEquals("91,5", h.scene.textFieldText("Грудь"))
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun dateSheetChangesMonthsMarksDaysAndRejectsFuture(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h)
            h.clickDescription("Дата: Сегодня")
            h.settle()
            assertTrue(h.state.body.entry?.calendarOpen == true)
            assertTrue(h.texts().any { it == "Декабрь 2026" })
            assertTrue(h.texts().any { it == "Пн" })
            assertTrue(h.texts().any { it == "Вс" })
            assertTrue(h.texts().any { it == "есть замер" })
            assertTrue(h.hasDescription("19 декабря, есть замер"))
            assertTrue(h.hasDescription("18 декабря"))
            assertTrue(h.hasDescription("23 декабря"))
            assertTrue(h.hasDescription("Сегодня"))

            // The next arrow is off in the current month.
            h.clickDescription("Следующий месяц")
            h.settle()
            assertTrue(h.texts().any { it == "Декабрь 2026" })
            assertFalse(h.texts().any { it == "Январь 2027" })

            // Future days cannot be chosen.
            h.clickDescription("23 декабря")
            h.settle()
            assertEquals(today, h.state.body.entry?.day)
            assertTrue(h.state.body.entry?.calendarOpen == true)

            // Months move back and forward up to the current month.
            h.clickDescription("Предыдущий месяц")
            h.settle()
            assertTrue(h.texts().any { it == "Ноябрь 2026" })
            h.clickDescription("Следующий месяц")
            h.settle()
            assertTrue(h.texts().any { it == "Декабрь 2026" })

            // A tap chooses the day and closes the sheet; records of the day are filled in.
            h.clickDescription("19 декабря, есть замер")
            h.settle()
            assertFalse(h.state.body.entry?.calendarOpen == true)
            assertEquals(earlier, h.state.body.entry?.day)
            assertTrue(h.hasDescription("Дата: 19 декабря"))
            assertEquals("92", h.scene.textFieldText("Грудь"))
            assertEquals("72", h.scene.textFieldText("Талия"))
            assertEquals("29,5", h.scene.textFieldText("Бицепс, правый"))
            assertEquals("29", h.scene.textFieldText("Бицепс, левый"))
            assertTrue(h.texts().any { it == "Сохранить" })
            assertFalse(h.texts().any { it == "было 92 см" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun dayChangeKeepsTypedFieldsAndTakesUntouchedRecords(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h)
            h.clickDescription("Дата: Сегодня")
            h.settle()
            h.clickDescription("19 декабря, есть замер")
            h.settle()
            assertEquals("92", h.scene.textFieldText("Грудь"))
            assertEquals("72", h.scene.textFieldText("Талия"))

            h.setTextFieldText("Грудь", "91")
            assertTrue(h.texts().any { it == "Сохранить" })

            // A day without records: typed chest stays, untouched fields become empty.
            h.clickDescription("Дата: 19 декабря")
            h.settle()
            h.clickDescription("20 декабря")
            h.settle()
            assertEquals(LocalDate(2026, 12, 20), h.state.body.entry?.day)
            assertEquals("91", h.scene.textFieldText("Грудь"))
            assertEquals("", h.scene.textFieldText("Талия"))
            assertEquals("", h.scene.textFieldText("Бицепс, правый"))
            assertTrue(h.texts().any { it == "Сохранить" })

            // Back to the marked day: untouched fields take its records again.
            h.clickDescription("Дата: 20 декабря")
            h.settle()
            h.clickDescription("19 декабря, есть замер")
            h.settle()
            assertEquals("91", h.scene.textFieldText("Грудь"))
            assertEquals("72", h.scene.textFieldText("Талия"))
            assertEquals("29,5", h.scene.textFieldText("Бицепс, правый"))
            assertTrue(h.texts().any { it == "Сохранить" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun backWithTypedValuesAsksAndCanDiscardOrSave(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h)
            // No typed values: back leaves at once.
            h.state.back()
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)
            assertNull(h.state.body.entry)

            openEntry(h)
            h.setTextFieldText("Грудь", "91")
            h.clickText("Состояние тела")
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertTrue(h.state.body.entry?.ask == true)
            assertTrue(h.texts().any { it == "Сохранить изменения?" })
            assertTrue(h.texts().any { it == "Сохранить" })
            assertTrue(h.texts().any { it == "Не сохранять" })

            // Back closes the question and returns to the screen.
            h.state.back()
            h.settle()
            assertFalse(h.state.body.entry?.ask == true)
            assertEquals(AppScreen.BodyEntry, h.state.screen)

            // The question is shown again; discard leaves without saving.
            h.state.back()
            h.settle()
            assertTrue(h.state.body.entry?.ask == true)
            h.clickText("Не сохранять")
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)
            assertNull(h.state.body.entry)
            assertTrue(h.actions.saved.isEmpty())

            // Save from the question stores the value and returns.
            openEntry(h)
            h.setTextFieldText("Грудь", "91")
            h.clickText("Состояние тела")
            h.settle()
            h.clickText("Сохранить")
            h.waitUntil { h.state.screen == AppScreen.Body && h.actions.saved.isNotEmpty() }
            h.settle()
            assertEquals(mapOf(BodyMetric.CHEST to 910), h.actions.saved.single().second)
            assertTrue(h.texts().any { it == "Замер сохранён" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun draftAndDateSheetSurviveRestore(): Unit = withLocale(ru) {
        val h = openHarness()
        var saved: Any? = null
        var calendarSaved: Any? = null
        try {
            openEntry(h)
            h.clickDescription("Дата: Сегодня")
            h.settle()
            h.clickDescription("Предыдущий месяц")
            h.settle()
            assertTrue(h.texts().any { it == "Ноябрь 2026" })
            calendarSaved = assertNotNull(saveState(h.state))
            h.clickDescription("15 ноября")
            h.settle()
            assertEquals(LocalDate(2026, 11, 15), h.state.body.entry?.day)
            h.setTextFieldText("Грудь", "91,5")
            h.clickText("Состояние тела")
            h.settle()
            saved = assertNotNull(saveState(h.state))
        } finally {
            h.scene.closeFrames()
        }

        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.BodyEntry, restored.screen)
        val draft = assertNotNull(restored.body.entry)
        assertEquals(BodyPart.GIRTH, draft.part)
        assertEquals(LocalDate(2026, 11, 15), draft.day)
        assertEquals("91,5", draft.values[BodyMetric.CHEST])
        assertEquals(setOf(BodyMetric.CHEST), draft.touched)
        assertTrue(draft.ask)
        assertEquals(YearMonth(2026, 11), draft.calendarMonth)
        assertTrue(draft.saved.isEmpty())
        assertEquals("Home/Menu/Body/BodyEntry", restored.screenPaths.last())

        // The restored question saves to the restored day.
        val h2 = openHarness(state = restored)
        try {
            h2.settle()
            assertTrue(h2.texts().any { it == "Сохранить изменения?" })
            h2.clickText("Сохранить")
            h2.waitUntil { h2.state.screen == AppScreen.Body && h2.actions.saved.isNotEmpty() }
            h2.settle()
            assertEquals(LocalDate(2026, 11, 15), h2.actions.saved.single().first)
            assertEquals(mapOf(BodyMetric.CHEST to 915), h2.actions.saved.single().second)
            assertTrue(h2.texts().any { it == "Замер сохранён" })
        } finally {
            h2.scene.closeFrames()
        }

        // An open calendar restores its month.
        val calendarRestored = assertNotNull(AppState.Saver.restore(calendarSaved))
        val calendarDraft = assertNotNull(calendarRestored.body.entry)
        assertTrue(calendarDraft.calendarOpen)
        assertEquals(YearMonth(2026, 11), calendarDraft.calendarMonth)
        val h3 = openHarness(state = calendarRestored)
        try {
            h3.settle()
            assertTrue(h3.texts().any { it == "Ноябрь 2026" })
        } finally {
            h3.scene.closeFrames()
        }

        // Older saved state without the entry fields restores without the draft.
        val older = assertNotNull(
            AppState.Saver.restore(
                (saved as Map<*, *>).filterKeys {
                    it != "bodyEntry" && it != "bodyMetricPage" && it != "bodyMeasure"
                },
            ),
        )
        assertNull(older.body.entry)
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
            h.clickDescription("Record: Girths")
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertTrue(h.texts().any { it == "My body" })
            assertTrue(h.texts().any { it == "Girths" })
            assertTrue(h.texts().any { it == "Today" })
            assertTrue(h.texts().any { it == "Fill in only what you measured." })
            assertTrue(h.texts().any { it == "was 92 cm" })
            assertTrue(h.texts().any { it == "Biceps, right" })
            assertTrue(h.texts().any { it == "Thigh, left" })
            assertTrue(h.texts().any { it == "Calf, right" })
            assertTrue(h.texts().any { it == "Save" })

            h.clickDescription("Date: Today")
            h.settle()
            assertTrue(h.texts().any { it == "December 2026" })
            assertTrue(h.texts().any { it == "has a measurement" })
            assertTrue(h.hasDescription("December 19, has a measurement"))
            h.clickDescription("Previous month")
            h.settle()
            assertTrue(h.texts().any { it == "November 2026" })
            h.clickDescription("Next month")
            h.settle()
            assertTrue(h.texts().any { it == "December 2026" })
            h.clickDescription("December 19, has a measurement")
            h.settle()
            assertTrue(h.hasDescription("Date: December 19"))
            assertEquals("92", h.scene.textFieldText("Chest"))

            h.setTextFieldText("Chest", "91.5")
            assertTrue(h.texts().any { it == "Save" })
            h.clickText("My body")
            h.settle()
            assertTrue(h.texts().any { it == "Save changes?" })
            assertTrue(h.texts().any { it == "Do not save" })
            h.clickText("Do not save")
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)

            h.clickDescription("Record: Body composition")
            h.settle()
            h.setTextFieldText("Fat", "99")
            assertTrue(h.texts().any { it == "check the number" })
            assertTrue(h.texts().any { it == "Save" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun entryFromThePartPageSavesAndReturnsToIt(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openBody(h)
            h.clickRow("Обхваты")
            h.settle()
            assertEquals(AppScreen.BodyGirths, h.state.screen)
            assertTrue(h.texts().any { it == "Состояние тела" })
            assertTrue(h.texts().any { it == "Обхваты" })
            h.clickDescription("Записать: Обхваты")
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertTrue(h.texts().any { it == "Обхваты" })
            assertFalse(h.texts().any { it == "Состояние тела" })

            h.setTextFieldText("Грудь", "91")
            h.clickText("Сохранить")
            h.waitUntil { h.state.screen == AppScreen.BodyGirths && h.actions.saved.isNotEmpty() }
            h.settle()
            assertNull(h.state.body.entry)
            assertEquals(mapOf(BodyMetric.CHEST to 910), h.actions.saved.single().second)
            assertTrue(h.texts().any { it == "Состояние тела" })
            assertTrue(h.texts().any { it.startsWith("Грудь") })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun secondTapOnSaveWhileWritingSavesOnce(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h)
            h.setTextFieldText("Грудь", "91")
            val gate = CompletableDeferred<Unit>()
            h.actions.gate = gate

            h.clickText("Сохранить")
            h.clock.render(h.scene)
            h.clickText("Сохранить")
            h.clock.render(h.scene)
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertEquals(1, h.actions.calls.size)
            assertTrue(h.actions.saved.isEmpty())

            gate.complete(Unit)
            h.waitUntil { h.state.screen == AppScreen.Body && h.actions.saved.size == 1 }
            h.settle()
            assertEquals(1, h.actions.calls.size)
            assertEquals(mapOf(BodyMetric.CHEST to 910), h.actions.saved.single().second)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun failedSaveShowsMessageKeepsDraftAndNextTapSaves(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openEntry(h)
            h.setTextFieldText("Грудь", "91")
            h.actions.failNext = 1

            h.clickText("Сохранить")
            h.waitUntil { h.actions.calls.size == 1 }
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertEquals("91", h.state.body.entry?.values?.get(BodyMetric.CHEST))
            assertEquals("91", h.scene.textFieldText("Грудь"))
            assertTrue(h.texts().any { it == "Не удалось сохранить изменения" })
            assertTrue(h.actions.saved.isEmpty())

            h.clickText("Сохранить")
            h.waitUntil { h.state.screen == AppScreen.Body && h.actions.saved.size == 1 }
            h.settle()
            assertEquals(2, h.actions.calls.size)
            assertEquals(mapOf(BodyMetric.CHEST to 910), h.actions.saved.single().second)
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
