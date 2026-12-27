package io.github.guluevruslan.bybb.ui.body

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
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

class BodyScreenTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val today = LocalDate(2026, 12, 22)
    private val now = Instant.parse("2026-12-22T10:00:00Z")
    private val noCreateExercise: suspend (io.github.guluevruslan.bybb.data.NewExercise) -> String = {
        error("Not used")
    }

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
        var failNext = 0
        var gate: CompletableDeferred<Unit>? = null

        private fun fail() {
            if (failNext > 0) {
                failNext -= 1
                throw IllegalStateException("Write failed")
            }
        }

        override suspend fun save(day: LocalDate, values: Map<BodyMetric, Int>, today: LocalDate) {
            calls += "save:$day"
            fail()
            val kept = recordsFlow.value.filterNot { it.day == day && it.metric in values.keys }
            recordsFlow.value = kept + values.map { (metric, value) ->
                BodyRecord(metric = metric, day = day, value = value)
            }
        }

        override suspend fun delete(metric: BodyMetric, day: LocalDate) {
            calls += "delete:${metric.name}:$day"
            fail()
            recordsFlow.value = recordsFlow.value.filterNot { it.metric == metric && it.day == day }
        }

        override suspend fun setSex(sex: Sex?) {
            calls += "sex:${sex?.name ?: "none"}"
            gate?.await()
            fail()
            profileFlow.value = profileFlow.value.copy(sex = sex)
        }

        override suspend fun setBirthDate(date: LocalDate?) {
            calls += "birth:${date ?: "none"}"
            fail()
            profileFlow.value = profileFlow.value.copy(birthDate = date)
        }

        override suspend fun setHeight(heightMillimetres: Int?) {
            calls += "height:${heightMillimetres ?: "none"}"
            fail()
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
        fun settle() = clock.settle(scene)

        fun clickNode(node: SemanticsNode) {
            val center = node.center()
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String) = clickNode(scene.nodeByText(text))

        fun clickRow(prefix: String) = clickNode(scene.nodeByClickableTextPrefix(prefix))

        fun clickDescription(description: String) =
            clickNode(scene.nodeByDescription(description))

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

        fun selectText(description: String, start: Int, end: Int) {
            val action = scene.nodeByDescription(description)
                .config[SemanticsActions.SetSelection]
            assertTrue(action.action!!.invoke(start, end, false))
            clock.render(scene)
        }

        fun insertTextAtCursor(description: String, text: String) {
            val action = scene.nodeByDescription(description)
                .config[SemanticsActions.InsertTextAtCursor]
            assertTrue(action.action!!.invoke(AnnotatedString(text)) == true)
            clock.render(scene)
        }

        fun texts(): List<String> = scene.nodes().map { it.text() }
    }

    private fun openHarness(
        state: AppState = AppState(),
        profileFlow: MutableStateFlow<BodyProfile> = MutableStateFlow(BodyProfile()),
        recordsFlow: MutableStateFlow<List<BodyRecord>> = MutableStateFlow(emptyList()),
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
        h.state.openMenu()
        h.state.openBody()
        h.settle()
        assertEquals(AppScreen.Body, h.state.screen)
    }

    private fun openPart(h: Harness, title: String, screen: AppScreen) {
        if (h.state.screen != AppScreen.Body) {
            h.state.back()
            h.settle()
        }
        assertEquals(AppScreen.Body, h.state.screen)
        h.clickRow(title)
        h.settle()
        assertEquals(screen, h.state.screen)
    }

    private fun openBasics(h: Harness) {
        openBody(h)
        openPart(h, "Основное", AppScreen.BodyBasics)
    }

    private fun saveState(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }

    @Test
    fun menuBodyTileOpensBodyAndBackReturnsToMenu(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            h.settle()
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
            assertTrue(
                h.texts().any { it.startsWith("Состояние тела Рост, вес, состав тела, обхваты") },
            )
            h.clickRow("Состояние тела")
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)
            assertTrue(h.texts().any { it == "Состояние тела" })
            assertTrue(h.texts().any { it == "Основное Пол, возраст, рост, вес" })
            assertTrue(h.texts().any { it == "Состав тела Жир, вода, мышцы" })
            assertTrue(h.texts().any { it == "Обхваты Шея, плечи, грудь и другие" })
            // Two pencils beside composition and girths, none for basics.
            assertEquals(
                listOf("Записать: Состав тела", "Записать: Обхваты"),
                h.scene.nodes()
                    .filter { it.description().startsWith("Записать: ") }
                    .map { it.description() },
            )
            assertTrue(h.texts().none { it == "Записать" })

            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
            h.state.back()
            assertEquals(AppScreen.Home, h.state.screen)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun emptyAndFilledValuesComeFromTheFlows(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openBasics(h)
            assertTrue(h.texts().any { it == "Пол По желанию Указать" })
            assertTrue(
                h.texts().any {
                    it == "Дата рождения Возраст нужен для расчёта нормы Указать"
                },
            )
            assertTrue(h.texts().any { it == "Рост Указать" })
            assertTrue(h.texts().any { it == "Вес Добавить" })
            openPart(h, "Состав тела", AppScreen.BodyComposition)
            assertTrue(
                h.texts().any { it == "По желанию: процент жира и воды, мышцы в килограммах." },
            )
            assertFalse(h.texts().any { it.startsWith("Жир") })
            openPart(h, "Обхваты", AppScreen.BodyGirths)
            assertTrue(
                h.texts().any { it == "По желанию: шея, плечи, грудь, талия, бёдра, руки и ноги." },
            )

            h.profileFlow.value = BodyProfile(
                sex = Sex.FEMALE,
                birthDate = LocalDate(1996, 3, 14),
                heightMillimetres = 1680,
            )
            h.recordsFlow.value = listOf(
                BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 18), 68_400),
                BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 19), 68_000),
                BodyRecord(BodyMetric.FAT, LocalDate(2026, 12, 18), 260),
                BodyRecord(BodyMetric.FAT, LocalDate(2026, 12, 19), 250),
                BodyRecord(BodyMetric.BICEPS_RIGHT, LocalDate(2026, 12, 19), 295),
                BodyRecord(BodyMetric.BICEPS_LEFT, LocalDate(2026, 12, 19), 290),
            )
            h.settle()
            assertTrue(h.texts().any { it == "Бицепс 19 декабря, справа и слева 29,5 / 29 см" })
            assertTrue(
                h.texts().none { it == "По желанию: шея, плечи, грудь, талия, бёдра, руки и ноги." },
            )
            openPart(h, "Состав тела", AppScreen.BodyComposition)
            assertTrue(h.texts().any { it == "Жир 19 декабря, −1 25 %" })
            assertFalse(h.texts().any { it == "Вода" })
            assertTrue(
                h.texts().none { it == "По желанию: процент жира и воды, мышцы в килограммах." },
            )
            openPart(h, "Основное", AppScreen.BodyBasics)
            assertTrue(h.texts().any { it == "Пол По желанию Женский" })
            assertTrue(h.texts().any { it == "Дата рождения 14 марта 1996 30 лет" })
            assertTrue(h.texts().any { it == "Рост 168 см" })
            assertTrue(h.texts().any { it == "Вес 19 декабря, −0,4 68 кг" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun recordButtonsOpenEntryAndRecordRowsOpenTheMetricPage(): Unit = withLocale(ru) {
        val records = MutableStateFlow(
            listOf(
                BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 19), 68_000),
                BodyRecord(BodyMetric.FAT, LocalDate(2026, 12, 19), 250),
            ),
        )
        val h = openHarness(recordsFlow = records)
        try {
            openBody(h)

            h.clickDescription("Записать: Состав тела")
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertTrue(h.texts().any { it == "Состав тела" })
            assertTrue(h.texts().any { it == "Жир" })
            assertFalse(h.texts().any { it == "Шея" })
            h.state.back()
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)

            h.clickDescription("Записать: Обхваты")
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertTrue(h.texts().any { it == "Обхваты" })
            assertTrue(h.texts().any { it == "Шея" })
            assertFalse(h.texts().any { it == "Жир" })
            h.state.back()
            h.settle()

            openPart(h, "Состав тела", AppScreen.BodyComposition)
            h.clickRow("Жир")
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            assertTrue(h.texts().any { it == "Жир" })
            assertTrue(h.texts().any { it == "25" })
            assertTrue(h.texts().any { it == "Все замеры" })
            h.state.back()
            h.settle()
            assertEquals(AppScreen.BodyComposition, h.state.screen)

            openPart(h, "Основное", AppScreen.BodyBasics)
            h.clickRow("Вес")
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            assertTrue(h.texts().any { it == "Вес" })
            assertTrue(h.texts().any { it == "68" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun sexSheetSavesOnTapInRussian(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openBasics(h)
            h.clickRow("Пол")
            h.settle()
            assertEquals(BodySheet.SEX, h.state.body.sheet.sheet)
            assertTrue(h.texts().any { it == "Женский" })
            assertTrue(h.texts().any { it == "Мужской" })
            assertTrue(h.texts().any { it == "Не указывать" })
            assertTrue(
                h.texts().any {
                    it == "Нужен только формуле калорий. Если не указать, калькулятор спросит сам."
                },
            )
            assertFalse(h.texts().any { it == "Готово" })

            // A tap writes the value once and closes the sheet.
            h.clickText("Мужской")
            h.waitUntil {
                h.state.body.sheet.sheet == BodySheet.NONE &&
                    h.profileFlow.value.sex == Sex.MALE
            }
            h.settle()
            assertEquals(listOf("sex:MALE"), h.actions.calls)
            assertTrue(h.texts().any { it == "Пол По желанию Мужской" })

            // A tap on the stored value closes without a write.
            h.clickRow("Пол")
            h.settle()
            assertEquals(BodySheet.SEX, h.state.body.sheet.sheet)
            assertEquals(
                true,
                h.scene.nodeByText("Мужской").config[SemanticsProperties.Selected],
            )
            h.clickText("Мужской")
            h.waitUntil { h.state.body.sheet.sheet == BodySheet.NONE }
            h.settle()
            assertEquals(listOf("sex:MALE"), h.actions.calls)

            // Changing to "not specified" clears the saved value.
            h.clickRow("Пол")
            h.settle()
            h.clickText("Не указывать")
            h.waitUntil {
                h.state.body.sheet.sheet == BodySheet.NONE &&
                    h.profileFlow.value.sex == null
            }
            h.settle()
            assertEquals(listOf("sex:MALE", "sex:none"), h.actions.calls)
            assertTrue(h.texts().any { it == "Пол По желанию Указать" })

            // Closing without a tap writes nothing.
            h.clickRow("Пол")
            h.settle()
            h.state.back()
            h.settle()
            assertEquals(BodySheet.NONE, h.state.body.sheet.sheet)
            assertEquals(2, h.actions.calls.size)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun sexSheetSecondTapWhileWritingDoesNothing(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openBasics(h)
            h.clickRow("Пол")
            h.settle()
            val gate = CompletableDeferred<Unit>()
            h.actions.gate = gate

            h.clickText("Мужской")
            h.clock.render(h.scene)
            h.clickText("Женский")
            h.clock.render(h.scene)
            assertEquals(BodySheet.SEX, h.state.body.sheet.sheet)
            assertEquals(listOf("sex:MALE"), h.actions.calls)

            gate.complete(Unit)
            h.waitUntil {
                h.state.body.sheet.sheet == BodySheet.NONE &&
                    h.profileFlow.value.sex == Sex.MALE
            }
            h.settle()
            assertEquals(listOf("sex:MALE"), h.actions.calls)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun sexSheetFailedWriteKeepsSheet(): Unit = withLocale(ru) {
        val profileFlow = MutableStateFlow(BodyProfile(sex = Sex.FEMALE))
        val h = openHarness(profileFlow = profileFlow)
        try {
            openBasics(h)
            h.clickRow("Пол")
            h.settle()
            h.actions.failNext = 1

            h.clickText("Мужской")
            h.waitUntil { h.actions.calls.size == 1 }
            h.settle()
            assertEquals(BodySheet.SEX, h.state.body.sheet.sheet)
            assertTrue(h.texts().any { it == "Не удалось сохранить изменения" })
            assertEquals(Sex.FEMALE, h.profileFlow.value.sex)
            assertEquals(
                true,
                h.scene.nodeByText("Женский").config[SemanticsProperties.Selected],
            )
            assertEquals(
                false,
                h.scene.nodeByText("Мужской").config[SemanticsProperties.Selected],
            )

            h.clickText("Мужской")
            h.waitUntil {
                h.state.body.sheet.sheet == BodySheet.NONE &&
                    h.profileFlow.value.sex == Sex.MALE
            }
            h.settle()
            assertEquals(listOf("sex:MALE", "sex:MALE"), h.actions.calls)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun heightSheetValidatesSavesAndClears(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openBasics(h)
            h.clickRow("Рост")
            h.settle()
            assertEquals(BodySheet.HEIGHT, h.state.body.sheet.sheet)
            assertTrue(h.texts().any { it == "см" })

            h.setTextFieldText("Рост", "168")
            h.clickText("Сохранить")
            h.waitUntil { h.state.body.sheet.sheet == BodySheet.NONE }
            h.settle()
            assertEquals(listOf("height:1680"), h.actions.calls)
            assertTrue(h.texts().any { it == "Рост 168 см" })

            // A wrong value keeps the sheet open with the error text.
            h.clickRow("Рост")
            h.settle()
            assertEquals("168", h.scene.textFieldText("Рост"))
            h.setTextFieldText("Рост", "300")
            h.clickText("Сохранить")
            h.settle()
            assertEquals(BodySheet.HEIGHT, h.state.body.sheet.sheet)
            assertTrue(h.state.body.sheet.error)
            assertTrue(h.texts().any { it == "Проверьте рост" })
            assertEquals(1, h.actions.calls.size)

            h.setTextFieldText("Рост", "168,5")
            h.settle()
            assertFalse(h.state.body.sheet.error)
            assertTrue(h.texts().none { it == "Проверьте рост" })
            h.clickText("Сохранить")
            h.waitUntil { h.state.body.sheet.sheet == BodySheet.NONE }
            h.settle()
            assertEquals(listOf("height:1680", "height:1685"), h.actions.calls)
            assertTrue(h.texts().any { it == "Рост 168,5 см" })

            // An empty field clears the value.
            h.clickRow("Рост")
            h.settle()
            h.setTextFieldText("Рост", "")
            h.clickText("Сохранить")
            h.waitUntil { h.state.body.sheet.sheet == BodySheet.NONE }
            h.settle()
            assertEquals(
                listOf("height:1680", "height:1685", "height:none"),
                h.actions.calls,
            )
            assertNull(h.profileFlow.value.heightMillimetres)
            assertTrue(h.texts().any { it == "Рост Указать" })
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun heightSaveErrorKeepsSheetAndSecondTryWrites(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openBasics(h)
            h.actions.failNext = 1
            h.clickRow("Рост")
            h.settle()
            h.setTextFieldText("Рост", "170")
            h.clickText("Сохранить")
            h.waitUntil { h.actions.calls.size == 1 }
            h.settle()
            assertEquals(BodySheet.HEIGHT, h.state.body.sheet.sheet)
            assertTrue(h.texts().any { it == "Не удалось сохранить изменения" })
            assertNull(h.profileFlow.value.heightMillimetres)

            h.clickText("Сохранить")
            h.waitUntil {
                h.state.body.sheet.sheet == BodySheet.NONE &&
                    h.profileFlow.value.heightMillimetres == 1700
            }
            h.settle()
            assertEquals(listOf("height:1700", "height:1700"), h.actions.calls)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun birthSheetAddsDotsValidatesSavesAndClears(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openBasics(h)
            h.clickRow("Дата рождения")
            h.settle()
            assertEquals(BodySheet.BIRTH, h.state.body.sheet.sheet)
            assertTrue(h.texts().any { it == "День, месяц и год, например 14.03.1996." })

            h.setTextFieldText("Дата рождения", "14031996")
            assertEquals("14.03.1996", h.scene.textFieldText("Дата рождения"))
            assertEquals("14.03.1996", h.state.body.sheet.input)
            h.clickText("Сохранить")
            h.waitUntil { h.state.body.sheet.sheet == BodySheet.NONE }
            h.settle()
            assertEquals(listOf("birth:1996-03-14"), h.actions.calls)
            assertEquals(LocalDate(1996, 3, 14), h.profileFlow.value.birthDate)
            assertTrue(h.texts().any { it == "Дата рождения 14 марта 1996 30 лет" })

            // A broken date keeps the sheet open and shows the error in it.
            h.clickRow("Дата рождения")
            h.settle()
            assertEquals("14.03.1996", h.scene.textFieldText("Дата рождения"))
            h.setTextFieldText("Дата рождения", "31021996")
            assertEquals("31.02.1996", h.scene.textFieldText("Дата рождения"))
            h.clickText("Сохранить")
            h.settle()
            assertEquals(BodySheet.BIRTH, h.state.body.sheet.sheet)
            assertTrue(h.state.body.sheet.error)
            assertTrue(h.texts().any { it == "Проверьте дату" })
            assertEquals(1, h.actions.calls.size)

            // A future date is wrong too.
            h.setTextFieldText("Дата рождения", "01012030")
            h.clickText("Сохранить")
            h.settle()
            assertEquals(BodySheet.BIRTH, h.state.body.sheet.sheet)
            assertTrue(h.state.body.sheet.error)
            assertTrue(h.texts().any { it == "Проверьте дату" })
            assertEquals(1, h.actions.calls.size)

            // A valid date clears the error and saves.
            h.setTextFieldText("Дата рождения", "05032000")
            assertFalse(h.state.body.sheet.error)
            h.clickText("Сохранить")
            h.waitUntil { h.state.body.sheet.sheet == BodySheet.NONE }
            h.settle()
            assertEquals(listOf("birth:1996-03-14", "birth:2000-03-05"), h.actions.calls)
            assertTrue(h.texts().any { it == "Дата рождения 5 марта 2000 26 лет" })

            // An empty field clears the value.
            h.clickRow("Дата рождения")
            h.settle()
            h.setTextFieldText("Дата рождения", "")
            h.clickText("Сохранить")
            h.waitUntil { h.state.body.sheet.sheet == BodySheet.NONE }
            h.settle()
            assertNull(h.profileFlow.value.birthDate)
            assertTrue(
                h.texts().any {
                    it == "Дата рождения Возраст нужен для расчёта нормы Указать"
                },
            )
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun birthDateTypedDigitByDigitAndDeletedKeepsTheCursor(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openBasics(h)
            h.clickRow("Дата рождения")
            h.settle()
            assertEquals(BodySheet.BIRTH, h.state.body.sheet.sheet)

            // Typing at the cursor inserts dots without moving the cursor away from the end.
            "14031996".forEach { digit ->
                h.insertTextAtCursor("Дата рождения", digit.toString())
            }
            assertEquals("14.03.1996", h.state.body.sheet.input)
            assertEquals("14.03.1996", h.scene.textFieldText("Дата рождения"))

            // Deleting the last digits keeps the cursor at the end.
            h.selectText("Дата рождения", 8, 10)
            h.insertTextAtCursor("Дата рождения", "")
            assertEquals("14.03.19", h.state.body.sheet.input)
            assertEquals("14.03.19", h.scene.textFieldText("Дата рождения"))

            // The next digits land after the remaining text.
            h.insertTextAtCursor("Дата рождения", "9")
            h.insertTextAtCursor("Дата рождения", "6")
            assertEquals("14.03.1996", h.state.body.sheet.input)
            assertEquals("14.03.1996", h.scene.textFieldText("Дата рождения"))

            h.clickText("Сохранить")
            h.waitUntil { h.state.body.sheet.sheet == BodySheet.NONE }
            h.settle()
            assertEquals(listOf("birth:1996-03-14"), h.actions.calls)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun backClosesSheetFirstThenLeavesScreen(): Unit = withLocale(ru) {
        val h = openHarness()
        try {
            openBasics(h)
            h.clickRow("Пол")
            h.settle()
            assertEquals(BodySheet.SEX, h.state.body.sheet.sheet)
            assertTrue(h.state.canGoBack)

            h.state.back()
            h.settle()
            assertEquals(BodySheet.NONE, h.state.body.sheet.sheet)
            assertEquals(AppScreen.BodyBasics, h.state.screen)

            h.state.back()
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)

            h.state.back()
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun sheetsSurviveRestore(): Unit = withLocale(ru) {
        val h = openHarness()
        var saved: Any? = null
        try {
            openBasics(h)
            h.clickRow("Дата рождения")
            h.settle()
            h.setTextFieldText("Дата рождения", "31021996")
            h.clickText("Сохранить")
            h.settle()
            assertTrue(h.state.body.sheet.error)
            saved = assertNotNull(saveState(h.state))
        } finally {
            h.scene.closeFrames()
        }

        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.BodyBasics, restored.screen)
        assertEquals(BodySheet.BIRTH, restored.body.sheet.sheet)
        assertEquals("31.02.1996", restored.body.sheet.input)
        assertTrue(restored.body.sheet.error)
        assertEquals(
            listOf("Home", "Home/Menu", "Home/Menu/Body", "Home/Menu/Body/BodyBasics"),
            restored.screenPaths,
        )

        // Older saved state without the body fields restores with no sheet.
        val older = assertNotNull(
            AppState.Saver.restore(
                (saved as Map<*, *>).filterKeys {
                    it != "bodySheet" && it != "bodyEntry" && it != "bodyMetricPage" && it != "bodyMeasure"
                },
            ),
        )
        assertEquals(AppScreen.BodyBasics, older.screen)
        assertEquals(BodySheet.NONE, older.body.sheet.sheet)

        val h2 = openHarness(state = restored)
        try {
            h2.settle()
            assertEquals("31.02.1996", h2.scene.textFieldText("Дата рождения"))
            assertTrue(h2.texts().any { it == "Проверьте дату" })
            // The restored sheet saves and closes.
            h2.setTextFieldText("Дата рождения", "14031996")
            h2.clickText("Сохранить")
            h2.waitUntil { restored.body.sheet.sheet == BodySheet.NONE }
            h2.settle()
            assertEquals(listOf("birth:1996-03-14"), h2.actions.calls)
        } finally {
            h2.scene.closeFrames()
        }
    }

    @Test
    fun englishLabels(): Unit = withLocale(en) {
        val h = openHarness()
        try {
            h.settle()
            h.clickText("Menu")
            h.settle()
            assertTrue(
                h.texts().any {
                    it.startsWith("My body Height, weight, body composition, girths")
                },
            )
            h.clickRow("My body")
            h.settle()
            assertTrue(h.texts().any { it == "My body" })
            assertTrue(h.texts().any { it == "Basics Sex, age, height, weight" })
            assertTrue(h.texts().any { it == "Body composition Fat, water, muscle" })
            assertTrue(h.texts().any { it == "Girths Neck, shoulders, chest and more" })
            assertTrue(h.texts().none { it == "Record" })
            assertEquals(
                listOf("Record: Body composition", "Record: Girths"),
                h.scene.nodes()
                    .filter { it.description().startsWith("Record: ") }
                    .map { it.description() },
            )
            openPart(h, "Body composition", AppScreen.BodyComposition)
            assertTrue(h.texts().any { it == "My body" })
            assertTrue(h.texts().any { it == "Body composition" })
            openPart(h, "Basics", AppScreen.BodyBasics)
            assertTrue(h.texts().any { it == "My body" })
            assertTrue(h.texts().any { it == "Sex Optional Set" })
            assertTrue(h.texts().any { it == "Height Set" })
            assertTrue(h.texts().any { it == "Weight Add" })

            h.clickRow("Height")
            h.settle()
            h.setTextFieldText("Height", "300")
            h.clickText("Save")
            h.settle()
            assertTrue(h.texts().any { it == "Check height" })
            h.state.back()
            h.settle()

            h.clickRow("Sex")
            h.settle()
            assertTrue(h.texts().any { it == "Female" })
            assertTrue(h.texts().any { it == "Male" })
            assertTrue(h.texts().any { it == "Not specified" })
            assertFalse(h.texts().any { it == "Done" })

            // A tap writes once and closes; a tap on the stored value writes nothing.
            h.clickText("Female")
            h.waitUntil {
                h.state.body.sheet.sheet == BodySheet.NONE &&
                    h.profileFlow.value.sex == Sex.FEMALE
            }
            h.settle()
            assertEquals(listOf("sex:FEMALE"), h.actions.calls)
            assertTrue(h.texts().any { it == "Sex Optional Female" })

            h.clickRow("Sex")
            h.settle()
            h.clickText("Female")
            h.waitUntil { h.state.body.sheet.sheet == BodySheet.NONE }
            h.settle()
            assertEquals(listOf("sex:FEMALE"), h.actions.calls)
        } finally {
            h.scene.closeFrames()
        }
    }

    @Test
    fun backLabelsNameTheScreenBelow(): Unit = withLocale(ru) {
        val records = MutableStateFlow(
            listOf(
                BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 12, 19), 68_000),
                BodyRecord(BodyMetric.FAT, LocalDate(2026, 12, 19), 250),
                BodyRecord(BodyMetric.BICEPS_RIGHT, LocalDate(2026, 12, 19), 295),
            ),
        )
        val h = openHarness(recordsFlow = records)
        try {
            openBody(h)
            openPart(h, "Основное", AppScreen.BodyBasics)
            assertTrue(h.texts().any { it == "Состояние тела" })
            assertTrue(h.texts().any { it == "Основное" })
            h.clickRow("Вес")
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            assertTrue(h.texts().any { it == "Основное" })
            h.state.back()
            h.settle()

            openPart(h, "Состав тела", AppScreen.BodyComposition)
            assertTrue(h.texts().any { it == "Состояние тела" })
            assertTrue(h.texts().any { it == "Состав тела" })
            // Record on the page opens the entry with the part as the back label.
            h.clickDescription("Записать: Состав тела")
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertTrue(h.texts().any { it == "Состав тела" })
            assertFalse(h.texts().any { it == "Состояние тела" })
            h.state.back()
            h.settle()
            assertEquals(AppScreen.BodyComposition, h.state.screen)
            h.clickRow("Жир")
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            assertTrue(h.texts().any { it == "Состав тела" })
            h.state.back()
            h.settle()

            openPart(h, "Обхваты", AppScreen.BodyGirths)
            assertTrue(h.texts().any { it == "Состояние тела" })
            assertTrue(h.texts().any { it == "Обхваты" })
            h.clickRow("Бицепс")
            h.settle()
            assertEquals(AppScreen.BodyMetric, h.state.screen)
            assertTrue(h.texts().any { it == "Обхваты" })
            h.state.back()
            h.settle()
            assertEquals(AppScreen.BodyGirths, h.state.screen)

            // The pencil opens the entry from My body with My body as the back label.
            h.state.back()
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)
            h.clickDescription("Записать: Обхваты")
            h.settle()
            assertEquals(AppScreen.BodyEntry, h.state.screen)
            assertTrue(h.texts().any { it == "Состояние тела" })
            assertTrue(h.texts().any { it == "Обхваты" })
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
