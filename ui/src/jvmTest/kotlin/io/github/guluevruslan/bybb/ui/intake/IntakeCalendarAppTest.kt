package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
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
import io.github.guluevruslan.bybb.ui.food.CalendarKind
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.food.rememberCalendarKind
import io.github.guluevruslan.bybb.ui.history.HistoryScreen
import io.github.guluevruslan.bybb.ui.history.historyState
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class IntakeCalendarAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val now = Instant.parse("2026-12-24T10:15:00Z")

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        times: List<LocalTime> = listOf(LocalTime(8, 0), LocalTime(20, 0)),
    ) = IntakePlan(
        from = from,
        start = from,
        repeat = IntakeRepeat.EveryDay,
        end = CourseEnd.Never,
        times = times.map { IntakeTime(it, 1000) },
    )

    private fun item(
        id: String = "i1",
        name: String = "Железо",
        from: LocalDate = LocalDate(2026, 12, 1),
        times: List<LocalTime> = listOf(LocalTime(8, 0), LocalTime(20, 0)),
    ) = IntakeItem(
        id = id,
        name = name,
        unit = DoseUnit.TABLET,
        plans = listOf(plan(from = from, times = times)),
    )

    private fun record(
        day: LocalDate,
        time: LocalTime = LocalTime(8, 0),
        status: IntakeStatus = IntakeStatus.TAKEN,
        itemId: String = "i1",
    ) = IntakeRecord(
        itemId = itemId,
        day = day,
        time = time,
        status = status,
        amountMilli = 1000,
        takenAt = if (status == IntakeStatus.TAKEN) LocalDateTime(day, time) else null,
    )

    private class FakeCalendar(
        initialItems: List<IntakeItem> = emptyList(),
        val records: List<IntakeRecord> = emptyList(),
        initialKind: CalendarKind = CalendarKind.WORKOUTS,
    ) {
        val itemsFlow = MutableStateFlow(initialItems)
        val kindFlow = MutableStateFlow(initialKind)
        val rangeCalls = mutableListOf<Pair<LocalDate, LocalDate>>()
        val kindCalls = mutableListOf<CalendarKind>()
        var failRecords = false
        var gate: ((LocalDate, LocalDate) -> CompletableDeferred<Unit>?)? = null
        val source = IntakeSource(
            items = itemsFlow,
            records = { from, to ->
                rangeCalls += from to to
                flow {
                    gate?.invoke(from, to)?.await()
                    if (failRecords) throw IllegalStateException("Read failed")
                    emit(records.filter { it.day >= from && it.day <= to })
                }
            },
        )
        val kindSource = FoodSource(
            calendarKind = kindFlow,
            setCalendarKind = { kind ->
                kindCalls += kind
                kindFlow.value = kind
            },
        )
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

    private inner class HostHarness(
        val fake: FakeCalendar,
        val state: IntakeState = IntakeState(),
        width: Int = 390,
        height: Int = 1400,
        fontScale: Float = 1f,
        language: String = "ru",
        val todayState: MutableState<LocalDate>? = null,
    ) {
        val clock = Clock()
        val messages = mutableListOf<String>()
        val openedDays = mutableListOf<LocalDate>()
        val openedItems = mutableListOf<String>()
        val scene = testScene(width = width, height = height, density = Density(1f, fontScale)) {
            BybbTheme(dark = false) {
                val currentToday = todayState?.value ?: today
                val controller = rememberCalendarKind(fake.kindSource) { messages += it }
                HistoryScreen(
                    state = historyState(
                        history = emptyList(),
                        month = YearMonth.of(currentToday),
                        today = currentToday,
                    ),
                    backTitle = "Тренировки",
                    onBack = {},
                    onPrevious = {},
                    onNext = {},
                    onWorkout = {},
                    calendarKind = controller.kind,
                    onCalendarKind = controller.select,
                    intakes = {
                        IntakeCalendarHost(
                            state = state,
                            source = fake.source,
                            language = language,
                            today = currentToday,
                            onMessage = { messages += it },
                            onOpenDay = { openedDays += it },
                            onOpenItem = { openedItems += it },
                        )
                    },
                )
            }
        }

        init {
            repeat(3) { clock.render(scene) }
        }

        fun close() = scene.closeFrames()

        fun waitUntil(condition: () -> Boolean) {
            repeat(120) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun waitForText(text: String, prefix: Boolean = false) = waitUntil {
            scene.dnodes().any { node ->
                val value = node.dtext()
                (if (prefix) value.startsWith(text) else value == text) && visible(node)
            }
        }

        fun waitForTextContaining(text: String) = waitUntil {
            scene.dnodes().any { node -> node.dtext().contains(text) && visible(node) }
        }

        fun waitForDesc(description: String) = waitUntil {
            scene.dnodes().any { node -> node.ddesc() == description && visible(node) }
        }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String, prefix: Boolean = false) {
            waitForText(text, prefix)
            clock.settle(scene)
            clickNode(scene.dnodeByText(text, prefix))
            clock.settle(scene)
        }

        fun clickDesc(description: String) {
            waitForDesc(description)
            clock.settle(scene)
            clickNode(scene.dnodeByDesc(description))
            clock.settle(scene)
        }

        fun clickSwitch(text: String) {
            fun matches(node: SemanticsNode): Boolean {
                val role = if (SemanticsProperties.Role in node.config) {
                    node.config[SemanticsProperties.Role]
                } else {
                    null
                }
                return node.dtext() == text &&
                    SemanticsProperties.Selected in node.config &&
                    role == Role.Tab &&
                    visible(node)
            }
            waitUntil { scene.dnodes().any(::matches) }
            clock.settle(scene)
            clickNode(scene.dnodes().first(::matches))
            clock.settle(scene)
        }
    }

    private fun visible(node: SemanticsNode): Boolean =
        node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f

    private fun ImageComposeScene.dnodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun SemanticsNode.dtext(): String =
        if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text].joinToString(" ") { it.text }
        } else {
            ""
        }

    private fun SemanticsNode.ddesc(): String =
        if (SemanticsProperties.ContentDescription in config) {
            config[SemanticsProperties.ContentDescription].joinToString(" ")
        } else {
            ""
        }

    private fun ImageComposeScene.dnodeByText(text: String, prefix: Boolean): SemanticsNode =
        dnodes().first { node ->
            val value = node.dtext()
            (if (prefix) value.startsWith(text) else value == text) && visible(node)
        }

    private fun ImageComposeScene.dnodeByDesc(description: String): SemanticsNode =
        dnodes().first { node -> node.ddesc() == description && visible(node) }

    private fun ImageComposeScene.hasText(text: String): Boolean =
        dnodes().any { node -> node.dtext().contains(text) && visible(node) }

    @Test
    fun switchToIntakesAndBack(): Unit = withLocale(ru) {
        val fake = FakeCalendar()
        val h = HostHarness(fake)
        try {
            h.waitForText("Тренировки")
            h.waitForText("Приёмы")
            h.clickSwitch("Приёмы")
            assertEquals(listOf(CalendarKind.INTAKES), fake.kindCalls)
            h.waitForText("Декабрь 2026")
            h.waitForText("Здесь появятся дни приёмов.")
            h.clickSwitch("Тренировки")
            assertEquals(
                listOf(CalendarKind.INTAKES, CalendarKind.WORKOUTS),
                fake.kindCalls,
            )
            h.waitForTextContaining("Здесь появятся завершённые тренировки")
        } finally {
            h.close()
        }
    }

    @Test
    fun threeChipsFitNarrowScreenAndBigFont(): Unit = withLocale(ru) {
        val h = HostHarness(
            FakeCalendar(),
            width = 320,
            height = 900,
            fontScale = 1.5f,
        )
        try {
            h.waitForText("Тренировки")
            h.waitForText("Питание")
            h.waitForText("Приёмы")
            val nodes = listOf("Тренировки", "Питание", "Приёмы").map { label ->
                h.scene.dnodes().first { it.dtext() == label && visible(it) }
            }
            nodes.forEach { node ->
                assertTrue(node.boundsInRoot.width > 0f)
                assertTrue(node.boundsInRoot.height > 0f)
            }
        } finally {
            h.close()
        }
    }

    @Test
    fun monthShowsCellsAndTodayListAndSelectsDays(): Unit = withLocale(ru) {
        val items = listOf(item(from = LocalDate(2026, 12, 10)))
        val records = listOf(
            record(LocalDate(2026, 12, 21)),
            record(LocalDate(2026, 12, 21), LocalTime(20, 0)),
            record(LocalDate(2026, 12, 22)),
            record(LocalDate(2026, 12, 22), LocalTime(20, 0), IntakeStatus.SKIPPED),
            record(LocalDate(2026, 12, 24)),
        )
        val fake = FakeCalendar(items, records, initialKind = CalendarKind.INTAKES)
        val state = IntakeState()
        val h = HostHarness(fake, state)
        try {
            h.waitForText("Декабрь 2026")
            h.waitForText("принято")
            h.waitForText("не всё")
            h.waitForDesc("21 декабря, принято 2 из 2")
            h.waitForDesc("22 декабря, принято 1 из 2")
            h.waitForDesc("23 декабря, принято 0 из 2")
            h.waitForDesc("24 декабря, принято 1 из 2")
            h.waitForDesc("25 декабря, по плану 2 приёма")
            h.waitForText("по плану")

            // Today is listed without a tap; its first intake is taken, the second still ahead.
            h.waitForText("Сегодня, 24 декабря")
            h.waitForText("Принято 1 из 2")
            h.waitForText("08:00 Железо", prefix = true)
            h.waitForText("20:00 Железо", prefix = true)
            h.waitForTextContaining("1\u00A0таблетка")
            assertTrue(h.scene.hasText("Открыть день"))

            // A future day with planned intakes is selectable and has no open button.
            h.clickDesc("25 декабря, по плану 2 приёма")
            assertEquals(LocalDate(2026, 12, 25), state.calendarDay)
            h.clock.settle(h.scene)
            h.waitForText("25 декабря")
            h.waitForText("По плану: 2 приёма")
            h.waitForText("08:00 Железо", prefix = true)
            assertFalse(h.scene.hasText("Открыть день"))
            h.clickDesc("25 декабря, по плану 2 приёма")
            assertNull(state.calendarDay)
            h.clock.settle(h.scene)
            h.waitForText("Сегодня, 24 декабря")
            assertTrue(h.scene.hasText("Открыть день"))

            // A past day without intakes is clickable and shows the empty text.
            h.clickDesc("9 декабря")
            assertEquals(LocalDate(2026, 12, 9), state.calendarDay)
            h.waitForText("В этот день приёмов нет")
            h.clickDesc("9 декабря")
            assertNull(state.calendarDay)

            h.clickDesc("22 декабря, принято 1 из 2")
            assertEquals(LocalDate(2026, 12, 22), state.calendarDay)
            h.waitForText("22 декабря")
            h.waitForText("Принято 1 из 2, пропущено 1")
            h.waitForTextContaining("Пропущено")
            h.waitForDesc("Принято в 08:00")
            h.clickText("Открыть день")
            assertEquals(listOf(LocalDate(2026, 12, 22)), h.openedDays)

            // A second tap clears the selection and today is shown again.
            h.clickDesc("22 декабря, принято 1 из 2")
            assertNull(state.calendarDay)
            h.clock.settle(h.scene)
            h.waitForText("Сегодня, 24 декабря")
            assertTrue(h.scene.hasText("Открыть день"))

            // Today gets its prefix in the list.
            h.clickDesc("24 декабря, принято 1 из 2")
            h.waitForText("Сегодня, 24 декабря")
            assertEquals(LocalDate(2026, 12, 24), state.calendarDay)

            // The next arrow goes up to 12 months ahead and another month has no list.
            h.clickDesc("Следующий месяц")
            h.waitForText("Январь 2027")
            assertEquals(YearMonth(2027, 1), state.calendarMonth)
            assertNull(state.calendarDay)
            assertFalse(h.scene.hasText("Открыть день"))
            assertFalse(h.scene.hasText("Сегодня"))
        } finally {
            h.close()
        }
    }

    @Test
    fun switchingMonthsNeverShowsOldRecords(): Unit = withLocale(ru) {
        val items = listOf(item(from = LocalDate(2026, 11, 10)))
        val records = listOf(
            record(LocalDate(2026, 12, 21)),
            record(LocalDate(2026, 11, 18)),
        )
        val fake = FakeCalendar(items, records, initialKind = CalendarKind.INTAKES)
        val state = IntakeState(calendarDay = LocalDate(2026, 12, 21))
        val h = HostHarness(fake, state)
        try {
            h.waitForText("Декабрь 2026")
            h.waitForDesc("21 декабря, принято 1 из 2")
            h.waitForText("21 декабря")
            h.waitForText("Открыть день")

            val gate = CompletableDeferred<Unit>()
            fake.gate = { from, _ ->
                if (from == LocalDate(2026, 11, 1)) gate else null
            }
            h.clickDesc("Предыдущий месяц")
            h.waitForText("Ноябрь 2026")
            assertNull(state.calendarDay)
            assertFalse(h.scene.hasText("21 декабря"))
            assertFalse(h.scene.hasText("Открыть день"))
            assertFalse(
                h.scene.dnodes().any { it.ddesc().contains("21 декабря") && visible(it) },
            )

            // While loading, the cells are not clickable.
            h.clock.settle(h.scene)
            val day18 = h.scene.dnodes().first {
                it.dtext() == "18" && visible(it)
            }
            h.clickNode(day18)
            h.clock.settle(h.scene)
            assertNull(state.calendarDay)

            gate.complete(Unit)
            h.waitForDesc("18 ноября, принято 1 из 2")
            assertFalse(h.scene.hasText("21 декабря"))
            h.clickDesc("18 ноября, принято 1 из 2")
            assertEquals(LocalDate(2026, 11, 18), state.calendarDay)
            h.waitForText("18 ноября")
            h.waitForText("Принято 1 из 2")
        } finally {
            h.close()
        }
    }

    @Test
    fun failedRecordsShowMessage(): Unit = withLocale(ru) {
        val fake = FakeCalendar(emptyList(), emptyList(), initialKind = CalendarKind.INTAKES)
        fake.failRecords = true
        val h = HostHarness(fake)
        try {
            h.waitForText("Декабрь 2026")
            h.waitUntil { h.messages.contains("Не удалось сохранить изменения") }
        } finally {
            h.close()
        }
    }

    @Test
    fun calendarStateSelectsMonthAndDay(): Unit = withLocale(ru) {
        val state = AppState().apply { openHistory() }
        state.intake.selectCalendarDay(LocalDate(2026, 12, 21))
        assertEquals(LocalDate(2026, 12, 21), state.intake.calendarDay)
        state.intake.selectCalendarDay(LocalDate(2026, 12, 21))
        assertNull(state.intake.calendarDay)

        state.intake.selectCalendarDay(LocalDate(2026, 12, 22))
        state.intake.changeCalendarMonth(YearMonth(2028, 1), today)
        assertNull(state.intake.calendarMonth)
        assertEquals(LocalDate(2026, 12, 22), state.intake.calendarDay)
        state.intake.changeCalendarMonth(YearMonth(2027, 12), today)
        assertEquals(YearMonth(2027, 12), state.intake.calendarMonth)
        state.intake.changeCalendarMonth(YearMonth(2026, 12), today)
        assertNull(state.intake.calendarMonth)
        state.intake.changeCalendarMonth(YearMonth(2026, 11), today)
        assertEquals(YearMonth(2026, 11), state.intake.calendarMonth)
        assertNull(state.intake.calendarDay)
        state.intake.changeCalendarMonth(YearMonth(2026, 12), today)
        assertNull(state.intake.calendarMonth)
    }

    @Test
    fun appStateNavigationFromCalendarKeepsMonthDayAndReturnDay(): Unit = withLocale(ru) {
        val state = AppState()
        state.openIntakesDay(LocalDate(2026, 12, 23), today)
        assertEquals(AppScreen.Home, state.screen)

        state.openIntakes()
        state.intake.previous(today)
        val previousDay = state.intake.day(today)
        assertEquals(LocalDate(2026, 12, 23), previousDay)
        state.openHistory()
        assertEquals(AppScreen.History, state.screen)
        state.intake.changeCalendarMonth(YearMonth(2026, 11), today)
        state.intake.selectCalendarDay(LocalDate(2026, 11, 18))

        state.openIntakesDay(LocalDate(2026, 12, 25), today)
        assertEquals(AppScreen.History, state.screen)
        state.openIntakesDay(LocalDate(2026, 11, 18), today)
        assertEquals(AppScreen.Intakes, state.screen)
        assertEquals(LocalDate(2026, 11, 18), state.intake.day(today))
        assertEquals(YearMonth(2026, 11), state.intake.calendarMonth)
        assertEquals(LocalDate(2026, 11, 18), state.intake.calendarDay)

        state.back()
        assertEquals(AppScreen.History, state.screen)
        assertEquals(YearMonth(2026, 11), state.intake.calendarMonth)
        assertEquals(LocalDate(2026, 11, 18), state.intake.calendarDay)

        state.back()
        assertEquals(AppScreen.Intakes, state.screen)
        assertNull(state.intake.calendarMonth)
        assertNull(state.intake.calendarDay)
        assertEquals(previousDay, state.intake.day(today))
    }

    private fun roundTrip(state: AppState): AppState {
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        return assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
    }

    @Test
    fun calendarNavigationAndSelectionSurviveRestore(): Unit = withLocale(ru) {
        val state = AppState()
        state.openIntakes()
        state.intake.previous(today)
        state.openHistory()
        state.intake.changeCalendarMonth(YearMonth(2026, 11), today)
        state.intake.selectCalendarDay(LocalDate(2026, 11, 18))
        state.openIntakesDay(LocalDate(2026, 11, 18), today)

        val values = state.intake.saveValues()
        assertEquals("2026-11", values[16])
        assertEquals("2026-11-18", values[17])

        val restored = roundTrip(state)
        assertEquals(AppScreen.Intakes, restored.screen)
        assertEquals(LocalDate(2026, 11, 18), restored.intake.day(today))
        assertEquals(YearMonth(2026, 11), restored.intake.calendarMonth)
        assertEquals(LocalDate(2026, 11, 18), restored.intake.calendarDay)

        restored.back()
        assertEquals(AppScreen.History, restored.screen)
        assertEquals(YearMonth(2026, 11), restored.intake.calendarMonth)
        assertEquals(LocalDate(2026, 11, 18), restored.intake.calendarDay)

        restored.back()
        assertEquals(AppScreen.Intakes, restored.screen)
        assertEquals(LocalDate(2026, 12, 23), restored.intake.day(today))
        assertNull(restored.intake.calendarMonth)
        assertNull(restored.intake.calendarDay)

        val old = IntakeState.restore(IntakeState().saveValues().take(16))
        assertNull(old.calendarMonth)
        assertNull(old.calendarDay)
    }

    @Test
    fun leavingThroughHomeOrMenuDoesNotRestoreTheDayUnderCalendar(): Unit = withLocale(ru) {
        val home = AppState()
        home.openIntakes()
        home.intake.openDay(LocalDate(2026, 12, 20))
        home.openHistory()
        home.intake.selectCalendarDay(LocalDate(2026, 12, 10))
        home.openIntakesDay(LocalDate(2026, 12, 10), today)
        assertEquals(AppScreen.Intakes, home.screen)
        assertEquals(LocalDate(2026, 12, 10), home.intake.day(today))

        home.goHome()
        home.openIntakes()
        assertEquals(today, home.intake.day(today))
        assertEquals(listOf(IntakePage.DAY), home.intake.pages)
        assertFalse(home.intake.canGoBack())
        home.back()
        assertEquals(AppScreen.Home, home.screen)
        assertEquals(today, home.intake.day(today))

        val menu = AppState()
        menu.openIntakes()
        menu.intake.openDay(LocalDate(2026, 12, 20))
        menu.openHistory()
        menu.intake.selectCalendarDay(LocalDate(2026, 12, 10))
        menu.openIntakesDay(LocalDate(2026, 12, 10), today)
        menu.openMenu()
        assertEquals(AppScreen.Menu, menu.screen)
        menu.openIntakes()
        assertEquals(today, menu.intake.day(today))
        assertEquals(listOf(IntakePage.DAY), menu.intake.pages)
        assertFalse(menu.intake.canGoBack())
        menu.back()
        assertEquals(AppScreen.Menu, menu.screen)
        assertEquals(today, menu.intake.day(today))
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

    private inner class AppHarness(
        val state: AppState,
        private val intakeSource: IntakeSource,
        private val foodSource: FoodSource,
        height: Int = 1400,
    ) {
        val clock = Clock()
        val scene = testScene(width = 390, height = height, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = MutableStateFlow(emptyList<Program>()),
                ownExercises = MutableStateFlow(emptyList<CatalogExercise>()),
                workout = MutableStateFlow<Workout?>(null),
                exerciseNotes = flowOf(emptyMap()),
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = NoWorkoutActions,
                today = today,
                dark = false,
                now = { now },
                zone = TimeZone.UTC,
                intakeSource = intakeSource,
                foodSource = foodSource,
            )
        }

        init {
            repeat(3) { clock.render(scene) }
        }

        fun close() = scene.closeFrames()

        fun waitUntil(condition: () -> Boolean) {
            repeat(160) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickRowPrefix(prefix: String) {
            waitUntil { scene.nodeByClickableTextPrefix(prefix) != null }
            clock.settle(scene)
            clickNode(scene.nodeByClickableTextPrefix(prefix)!!)
            clock.settle(scene)
        }

        fun clickDesc(description: String) {
            waitUntil { scene.nodeByDescription(description) != null }
            clock.settle(scene)
            clickNode(scene.nodeByDescription(description)!!)
            clock.settle(scene)
        }

        fun clickText(text: String) {
            waitUntil { scene.nodeByText(text) != null }
            clock.settle(scene)
            clickNode(scene.nodeByText(text)!!)
            clock.settle(scene)
        }

        fun clickTextContaining(text: String) {
            waitUntil { scene.nodeByTextContaining(text) != null }
            clock.settle(scene)
            clickNode(scene.nodeByTextContaining(text)!!)
            clock.settle(scene)
        }

        fun scrollDown(times: Int = 30) {
            repeat(times) {
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(195f, 250f),
                    scrollDelta = Offset(0f, 10f),
                )
                clock.render(scene)
            }
            clock.settle(scene)
        }

        fun topOfText(text: String): Float =
            scene.nodeByTextContaining(text)?.boundsInRoot?.top
                ?: error("Node with text containing '$text' was not found")


        fun clickTab(label: String) {
            waitUntil {
                scene.dnodes().any {
                    it.dtext() == label &&
                        SemanticsProperties.Selected in it.config &&
                        it.config[SemanticsProperties.Role] == Role.Tab &&
                        visible(it)
                }
            }
            clock.settle(scene)
            val tab = scene.dnodes().first {
                it.dtext() == label &&
                    SemanticsProperties.Selected in it.config &&
                    it.config[SemanticsProperties.Role] == Role.Tab &&
                    visible(it)
            }
            clickNode(tab)
            clock.settle(scene)
        }

        fun chip(label: String): SemanticsNode? = scene.dnodes().firstOrNull {
            it.dtext() == label &&
                SemanticsProperties.Selected in it.config &&
                it.config[SemanticsProperties.Role] == Role.Tab &&
                visible(it)
        }
    }

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode? =
        dnodes().firstOrNull {
            it.dtext() == text && it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.nodeByTextContaining(text: String): SemanticsNode? =
        dnodes().firstOrNull {
            it.dtext().contains(text) && it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode? =
        dnodes().firstOrNull {
            it.ddesc() == description &&
                it.boundsInRoot.width > 0f &&
                it.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.nodeByClickableTextPrefix(prefix: String): SemanticsNode? =
        dnodes().firstOrNull {
            SemanticsActions.OnClick in it.config &&
                it.dtext().startsWith(prefix) &&
                it.boundsInRoot.width > 0f &&
                it.boundsInRoot.height > 0f
        }

    @Test
    fun calendarIconOnIntakesOpensIntakesCalendarAndBackReturnsToDay(): Unit = withLocale(ru) {
        val items = listOf(item())
        val records = listOf(
            record(LocalDate(2026, 12, 22)),
            record(LocalDate(2026, 12, 22), LocalTime(20, 0), IntakeStatus.SKIPPED),
        )
        val intakeSource = IntakeSource(
            items = MutableStateFlow(items),
            records = { from, to ->
                MutableStateFlow(records).map { list ->
                    list.filter { it.day >= from && it.day <= to }
                }
            },
        )
        val kindFlow = MutableStateFlow(CalendarKind.WORKOUTS)
        val foodSource = FoodSource(
            calendarKind = kindFlow,
            setCalendarKind = { kind -> kindFlow.value = kind },
        )
        val state = AppState().apply { openMenu() }
        val h = AppHarness(state, intakeSource, foodSource)
        try {
            h.clickRowPrefix("БАДы и витамины")
            h.waitUntil { state.screen == AppScreen.Intakes }
            h.waitUntil {
                h.scene.dnodes().any {
                    it.ddesc() == "Предыдущий день" ||
                        it.ddesc() == "Next day"
                }
            }
            h.clock.settle(h.scene)
            h.clickDesc("Предыдущий день")
            h.waitUntil { state.intake.day(today) == LocalDate(2026, 12, 23) }
            h.waitUntil {
                h.scene.dnodes().any { it.dtext() == "Вчера" && visible(it) }
            }

            h.clickDesc("Календарь")
            h.waitUntil { state.screen == AppScreen.History }
            h.waitUntil { h.chip("Приёмы") != null }
            assertTrue(h.chip("Приёмы")!!.config[SemanticsProperties.Selected])
            assertEquals(CalendarKind.INTAKES, kindFlow.value)
            h.waitUntil { h.scene.nodeByText("Декабрь 2026") != null }
            h.waitUntil {
                h.scene.nodeByDescription("22 декабря, принято 1 из 2") != null
            }
            h.clickDesc("22 декабря, принято 1 из 2")
            h.waitUntil { h.scene.nodeByText("Открыть день") != null }
            h.clock.settle(h.scene)
            h.clickText("Открыть день")
            h.waitUntil { state.screen == AppScreen.Intakes }
            assertEquals(LocalDate(2026, 12, 22), state.intake.day(today))
            assertEquals(
                listOf(
                    "Home",
                    "Home/Menu",
                    "Home/Menu/Intakes",
                    "Home/Menu/Intakes/History",
                    "Home/Menu/Intakes/History/Intakes",
                ),
                state.screenPaths,
            )

            state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, state.screen)
            assertEquals(YearMonth(2026, 12), state.intake.calendarMonth ?: YearMonth(2026, 12))
            assertEquals(LocalDate(2026, 12, 22), state.intake.calendarDay)

            state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Intakes, state.screen)
            assertEquals(LocalDate(2026, 12, 23), state.intake.day(today))
            assertNull(state.intake.calendarMonth)
            assertNull(state.intake.calendarDay)

            // The menu row keeps the last calendar kind.
            h.clickTab("Меню")
            h.waitUntil { state.screen == AppScreen.Menu }
            h.clock.settle(h.scene)
            h.clickRowPrefix("Календарь Тренировки, питание, приёмы")
            h.waitUntil { state.screen == AppScreen.History }
            h.waitUntil { h.chip("Приёмы") != null }
            assertTrue(h.chip("Приёмы")!!.config[SemanticsProperties.Selected])
        } finally {
            h.close()
        }
    }

    @Test
    fun midnightWithNoSelectionShowsTheNewTodayList(): Unit = withLocale(ru) {
        val items = listOf(item(times = listOf(LocalTime(8, 0), LocalTime(20, 0))))
        val records = listOf(
            record(LocalDate(2026, 12, 24), LocalTime(8, 0)),
        )
        val fake = FakeCalendar(items, records, initialKind = CalendarKind.INTAKES)
        val state = IntakeState()
        val todayState = mutableStateOf(today)
        val h = HostHarness(fake, state, todayState = todayState)
        try {
            h.waitForText("Сегодня, 24 декабря")
            h.waitForText("Принято 1 из 2")

            todayState.value = LocalDate(2026, 12, 25)
            h.clock.settle(h.scene)
            h.waitForText("Сегодня, 25 декабря")
            h.waitForText("Принято 0 из 2")
            assertFalse(h.scene.hasText("Сегодня, 24 декабря"))
            assertFalse(h.scene.hasText("Не отмечено"))
            assertNull(state.calendarDay)
        } finally {
            h.close()
        }
    }

    @Test
    fun rowOpensItemPageAndBackKeepsPlaceAndScroll(): Unit = withLocale(ru) {
        val items = (1..10).map { index ->
            item(
                id = "i$index",
                name = "Витамин $index",
                times = listOf(LocalTime(8, 0)),
            )
        }
        val records = items.map { item ->
            record(today, LocalTime(8, 0), itemId = item.id)
        }
        val intakeSource = IntakeSource(
            items = MutableStateFlow(items),
            records = { from, to ->
                MutableStateFlow(records).map { list ->
                    list.filter { it.day >= from && it.day <= to }
                }
            },
        )
        val kindFlow = MutableStateFlow(CalendarKind.INTAKES)
        val foodSource = FoodSource(
            calendarKind = kindFlow,
            setCalendarKind = { kind -> kindFlow.value = kind },
        )
        val state = AppState().apply { openHistory() }
        val h = AppHarness(state, intakeSource, foodSource, height = 500)
        try {
            h.waitUntil { h.scene.nodeByText("Декабрь 2026") != null }
            h.clock.settle(h.scene)
            h.scrollDown(times = 80)
            h.waitUntil { h.scene.nodeByTextContaining("Витамин 10 ") != null }
            val beforeTop = h.topOfText("Витамин 10 ")
            assertTrue(beforeTop in 1f..500f, "The row is not in view: $beforeTop")

            h.clickTextContaining("Витамин 10 ")
            h.waitUntil { state.screen == AppScreen.Intakes }
            assertEquals(IntakePage.ITEM("i10"), state.intake.page)

            state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, state.screen)
            assertNull(state.intake.calendarMonth)
            assertNull(state.intake.calendarDay)
            h.waitUntil { h.scene.nodeByTextContaining("Витамин 10 ") != null }
            val afterTop = h.topOfText("Витамин 10 ")
            assertTrue(
                kotlin.math.abs(beforeTop - afterTop) <= 1f,
                "Calendar scroll moved: $beforeTop -> $afterTop",
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun restoredStateKeepsCalendarSelectionAndItemOpenedFromIt(): Unit = withLocale(ru) {
        val state = AppState()
        state.openHistory()
        state.intake.changeCalendarMonth(YearMonth(2026, 11), today)
        state.intake.selectCalendarDay(LocalDate(2026, 11, 18))
        assertEquals(AppScreen.History, state.screen)

        state.openIntakesItem("i1")
        assertEquals(AppScreen.Intakes, state.screen)
        assertEquals(IntakePage.ITEM("i1"), state.intake.page)
        assertTrue(state.intake.itemFromCalendar)

        val restored = roundTrip(state)
        assertEquals(AppScreen.Intakes, restored.screen)
        assertEquals(IntakePage.ITEM("i1"), restored.intake.page)
        assertTrue(restored.intake.itemFromCalendar)
        assertEquals(YearMonth(2026, 11), restored.intake.calendarMonth)
        assertEquals(LocalDate(2026, 11, 18), restored.intake.calendarDay)

        restored.back()
        assertEquals(AppScreen.History, restored.screen)
        assertEquals(YearMonth(2026, 11), restored.intake.calendarMonth)
        assertEquals(LocalDate(2026, 11, 18), restored.intake.calendarDay)
        assertEquals(listOf(IntakePage.DAY), restored.intake.pages)
        assertFalse(restored.intake.itemFromCalendar)
    }

    @Test
    fun itemFromCalendarBackStackAndSavedFlag() {
        val state = IntakeState()
        state.openItemFromCalendar("i1")
        assertTrue(state.itemFromCalendar)
        assertEquals(listOf(IntakePage.DAY, IntakePage.ITEM("i1")), state.pages)
        assertFalse(state.back())
        assertFalse(state.itemFromCalendar)

        state.openDayFromCalendar(today, today)
        assertFalse(state.itemFromCalendar)
        state.openItem("i1")
        assertEquals(listOf(IntakePage.DAY, IntakePage.ITEM("i1")), state.pages)
        assertFalse(state.itemFromCalendar)
        assertTrue(state.back())
        assertEquals(listOf(IntakePage.DAY), state.pages)
        assertFalse(state.itemFromCalendar)

        state.openItemFromCalendar("i1")
        state.finishItemDeleted("i1")
        assertFalse(state.itemFromCalendar)
        assertEquals(listOf(IntakePage.DAY), state.pages)

        state.openItemFromCalendar("i1")
        val values = state.saveValues()
        assertEquals(true, values[23])
        val restored = IntakeState.restore(values)
        assertTrue(restored.itemFromCalendar)
        assertFalse(restored.back())

        val old = IntakeState.restore(values.dropLast(1))
        assertFalse(old.itemFromCalendar)
        assertTrue(old.back())
        assertEquals(listOf(IntakePage.DAY), old.pages)

        val dayOnly = IntakeState.restore(IntakeState(itemFromCalendar = true).saveValues())
        assertFalse(dayOnly.itemFromCalendar)

        val noItem = IntakeState.restore(
            IntakeState(
                pages = listOf(IntakePage.DAY, IntakePage.LIST),
                itemFromCalendar = true,
            ).saveValues(),
        )
        assertFalse(noItem.itemFromCalendar)
    }

    @Test
    fun daySheetItemBackReturnsToDayThenCalendar() = withLocale(ru) {
        val items = listOf(item())
        val intakeSource = IntakeSource(
            items = MutableStateFlow(items),
            records = { from, to ->
                flowOf(emptyList<IntakeRecord>()).map { list ->
                    list.filter { it.day >= from && it.day <= to }
                }
            },
        )
        val kindFlow = MutableStateFlow(CalendarKind.INTAKES)
        val foodSource = FoodSource(
            calendarKind = kindFlow,
            setCalendarKind = { kind -> kindFlow.value = kind },
        )
        val state = AppState().apply { openHistory() }
        val h = AppHarness(state, intakeSource, foodSource)
        try {
            h.waitUntil { h.scene.nodeByText("Открыть день") != null }
            h.clickText("Открыть день")
            h.waitUntil { state.screen == AppScreen.Intakes }
            assertEquals(IntakePage.DAY, state.intake.page)
            h.clock.settle(h.scene)

            h.clickRowPrefix("Железо")
            h.waitUntil { state.intake.sheet != null }
            h.clickDesc("Открыть Железо")
            h.waitUntil { state.intake.page == IntakePage.ITEM("i1") }
            assertEquals(listOf(IntakePage.DAY, IntakePage.ITEM("i1")), state.intake.pages)
            assertFalse(state.intake.itemFromCalendar)
            h.clock.settle(h.scene)
            h.waitUntil { h.scene.nodeByText("БАДы и витамины") != null }

            state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Intakes, state.screen)
            assertEquals(IntakePage.DAY, state.intake.page)
            assertEquals(listOf(IntakePage.DAY), state.intake.pages)

            state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, state.screen)
            assertNull(state.intake.calendarMonth)
            assertNull(state.intake.calendarDay)
            assertEquals(listOf(IntakePage.DAY), state.intake.pages)
        } finally {
            h.close()
        }
    }

    @Test
    fun itemOpenedFromCalendarHasCalendarHeaderAndBackReturnsToCalendar() = withLocale(ru) {
        val items = listOf(item())
        val intakeSource = IntakeSource(
            items = MutableStateFlow(items),
            records = { _, _ -> flowOf(emptyList<IntakeRecord>()) },
        )
        val kindFlow = MutableStateFlow(CalendarKind.INTAKES)
        val foodSource = FoodSource(
            calendarKind = kindFlow,
            setCalendarKind = { kind -> kindFlow.value = kind },
        )
        val state = AppState().apply { openHistory() }
        val h = AppHarness(state, intakeSource, foodSource)
        try {
            h.waitUntil { h.scene.nodeByText("Открыть день") != null }
            h.clickRowPrefix("08:00 Железо")
            h.waitUntil { state.screen == AppScreen.Intakes }
            assertEquals(IntakePage.ITEM("i1"), state.intake.page)
            assertTrue(state.intake.itemFromCalendar)
            assertEquals(listOf(IntakePage.DAY, IntakePage.ITEM("i1")), state.intake.pages)
            h.clock.settle(h.scene)
            h.waitUntil { h.scene.nodeByText("Календарь") != null }
            assertNull(h.scene.nodeByText("БАДы и витамины"))

            state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, state.screen)
            assertFalse(state.intake.itemFromCalendar)
            assertEquals(listOf(IntakePage.DAY), state.intake.pages)
        } finally {
            h.close()
        }
    }

    @Test
    fun deletingItemOpenedFromCalendarReturnsToCalendar() = withLocale(ru) {
        val itemsFlow = MutableStateFlow(listOf(item()))
        val intakeSource = IntakeSource(
            items = itemsFlow,
            records = { _, _ -> flowOf(emptyList<IntakeRecord>()) },
            deleteItem = { id ->
                itemsFlow.value = itemsFlow.value.filterNot { it.id == id }
            },
        )
        val kindFlow = MutableStateFlow(CalendarKind.INTAKES)
        val foodSource = FoodSource(
            calendarKind = kindFlow,
            setCalendarKind = { kind -> kindFlow.value = kind },
        )
        val state = AppState().apply { openHistory() }
        val h = AppHarness(state, intakeSource, foodSource)
        try {
            h.waitUntil { h.scene.nodeByText("Открыть день") != null }
            h.clickRowPrefix("08:00 Железо")
            h.waitUntil { state.intake.page == IntakePage.ITEM("i1") }
            h.clock.settle(h.scene)
            h.waitUntil { h.scene.nodeByText("Удалить") != null }
            h.clickText("Удалить")
            h.waitUntil { state.intake.itemAsk != null }
            h.clock.settle(h.scene)
            h.clickText("Удалить")
            h.waitUntil { itemsFlow.value.isEmpty() }
            h.waitUntil { state.screen == AppScreen.History }
            h.clock.settle(h.scene)
            assertEquals(IntakePage.DAY, state.intake.page)
            assertFalse(state.intake.itemFromCalendar)
            assertEquals(listOf(IntakePage.DAY), state.intake.pages)
            h.waitUntil { h.scene.nodeByText("Здесь появятся дни приёмов.") != null }
        } finally {
            h.close()
        }
    }
}
