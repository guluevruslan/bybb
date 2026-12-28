package io.github.guluevruslan.bybb.ui.food

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodDaySum
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.history.HistoryScreen
import io.github.guluevruslan.bybb.ui.history.historyState
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

class FoodCalendarAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val normMacros = Macros(150, 70, 230)
    private val norm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = normMacros,
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )
    private val saved = SavedNorm("Обычная", 0x1F3FD6, normMacros)

    private fun eaten(
        kcal: Int,
        protein: Int = 0,
        fat: Int = 0,
        carbs: Int = 0,
    ): Eaten = Eaten(
        kcal = kcal * 10_000L,
        protein = protein * 10_000L,
        fat = fat * 10_000L,
        carbs = carbs * 10_000L,
        incomplete = 0,
    )

    private fun sum(day: LocalDate, kcal: Int, p: Int = 120, f: Int = 60, c: Int = 200):
        FoodDaySum = FoodDaySum(
        day = day,
        eaten = eaten(kcal, p, f, c),
        saved = SavedDay.WithNorm(saved),
    )

    private val sums = listOf(
        sum(LocalDate(2026, 12, 21), 2000),
        sum(LocalDate(2026, 12, 22), 2150, 150, 70, 230),
        sum(LocalDate(2026, 12, 23), 2600, 180, 90, 300),
        FoodDaySum(day = today, eaten = eaten(1000, 50, 30, 70), saved = null),
    )

    private inner class FakeCalendar(
        val sums: List<FoodDaySum> = emptyList(),
        initialKind: CalendarKind = CalendarKind.WORKOUTS,
        val normsList: List<Norm> = emptyList(),
        val todayChoice: DayChoice? = null,
    ) {
        val modeFlow = MutableStateFlow<FoodMode?>(FoodMode.NORM)
        val normsFlow = MutableStateFlow(normsList)
        val trainingDaysFlow = MutableStateFlow<(LocalDate) -> Boolean>({ _: LocalDate -> false })
        val calendarKindFlow = MutableStateFlow(initialKind)
        val kindCalls = mutableListOf<CalendarKind>()
        var kindGate: CompletableDeferred<Unit>? = null
        var failKindNext = false
        var rangeGate: CompletableDeferred<Unit>? = null
        val source = FoodSource(
            mode = modeFlow,
            norms = normsFlow,
            trainingDays = trainingDaysFlow,
            range = { from, to ->
                flow {
                    rangeGate?.await()
                    emit(sums.filter { it.day >= from && it.day <= to })
                }
            },
            day = { date ->
                flowOf(
                    FoodDay(
                        day = date,
                        entries = emptyList(),
                        choice = if (date == today) todayChoice else null,
                        meals = null,
                        skippedMeals = emptyList(),
                        saved = if (date < today) SavedDay.NoNorm else null,
                    ),
                )
            },
            calendarKind = calendarKindFlow,
            setCalendarKind = { kind ->
                kindCalls += kind
                kindGate?.await()
                if (failKindNext) {
                    failKindNext = false
                    throw IllegalStateException("Write failed")
                }
                calendarKindFlow.value = kind
            },
        )
    }

    private inner class Harness(
        val food: FakeCalendar,
        val state: FoodState = FoodState(),
        width: Int = 390,
        height: Int = 1400,
        fontScale: Float = 1f,
    ) {
        val clock = Clock()
        val messages = mutableListOf<String>()
        val openedDays = mutableListOf<LocalDate>()
        val openedMonths = mutableListOf<YearMonth>()
        val scene = testScene(width = width, height = height, density = Density(1f, fontScale)) {
            BybbTheme(dark = false) {
                val controller = rememberCalendarKind(food.source) { messages += it }
                HistoryScreen(
                    state = historyState(
                        history = emptyList(),
                        month = YearMonth.of(today),
                        today = today,
                    ),
                    backTitle = "Тренировки",
                    onBack = {},
                    onPrevious = {},
                    onNext = {},
                    onWorkout = {},
                    calendarKind = controller.kind,
                    onCalendarKind = controller.select,
                    nutrition = {
                        FoodCalendarHost(
                            state = state,
                            source = food.source,
                            language = "ru",
                            today = today,
                            onMessage = { messages += it },
                            onOpenDay = { openedDays += it },
                            onOpenTotals = { openedMonths += it },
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
            scene.nodes().any { node ->
                val value = node.text()
                (if (prefix) value.startsWith(text) else value == text) && visible(node)
            }
        }

        fun waitForTextContaining(text: String) = waitUntil {
            scene.nodes().any { node -> node.text().contains(text) && visible(node) }
        }

        fun waitForDesc(description: String) = waitUntil {
            scene.nodes().any { node -> node.description() == description && visible(node) }
        }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String, prefix: Boolean = false) {
            waitForText(text, prefix)
            clock.settle(scene)
            clickNode(scene.nodeByText(text, prefix))
            clock.settle(scene)
        }

        fun clickSwitch(text: String) {
            fun matches(node: SemanticsNode): Boolean {
                val role = if (SemanticsProperties.Role in node.config) {
                    node.config[SemanticsProperties.Role]
                } else {
                    null
                }
                return node.text() == text &&
                    SemanticsProperties.Selected in node.config &&
                    role == Role.Tab &&
                    visible(node)
            }
            waitUntil { scene.nodes().any(::matches) }
            clock.settle(scene)
            clickNode(scene.nodes().first(::matches))
            clock.settle(scene)
        }

        fun clickDesc(description: String) {
            waitForDesc(description)
            clock.settle(scene)
            clickNode(scene.nodeByDescription(description))
            clock.settle(scene)
        }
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

    private fun visible(node: SemanticsNode): Boolean =
        node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f

    private fun ImageComposeScene.hasText(text: String): Boolean =
        nodes().any { node -> node.text().contains(text) && visible(node) }

    @Test
    fun switchWritesOnceAndIsRemembered(): Unit = withLocale(ru) {
        val food = FakeCalendar()
        val gate = CompletableDeferred<Unit>()
        food.kindGate = gate
        val h = Harness(food)
        try {
            h.waitForText("Тренировки")
            h.clickSwitch("Питание")
            h.clickSwitch("Питание")
            assertEquals(listOf(CalendarKind.NUTRITION), food.kindCalls)
            gate.complete(Unit)
            h.clock.settle(h.scene)
            h.waitForText("Итоги за месяц")
            assertEquals(CalendarKind.NUTRITION, food.calendarKindFlow.value)
        } finally {
            h.close()
        }

        val second = Harness(food)
        try {
            second.waitForText("Итоги за месяц")
            second.waitForText("↑ больше")
            second.clickSwitch("Тренировки")
            second.waitUntil { food.kindCalls.size == 2 }
            assertEquals(CalendarKind.WORKOUTS, food.calendarKindFlow.value)
            second.waitForTextContaining("Здесь появятся завершённые тренировки")
        } finally {
            second.close()
        }
    }

    @Test
    fun failedSwitchShowsMessageAndStaysOnWorkouts(): Unit = withLocale(ru) {
        val food = FakeCalendar(normsList = listOf(norm))
        food.failKindNext = true
        val h = Harness(food)
        try {
            h.waitForText("Тренировки")
            h.clickSwitch("Питание")
            h.waitUntil { h.messages.contains("Не удалось сохранить изменения") }
            assertEquals(CalendarKind.WORKOUTS, food.calendarKindFlow.value)
            assertFalse(h.scene.hasText("Итоги за месяц"))
            h.waitForTextContaining("Здесь появятся завершённые тренировки")
        } finally {
            h.close()
        }
    }

    @Test
    fun nutritionMonthShowsCellsCardArrowsAndCallbacks(): Unit = withLocale(ru) {
        val food = FakeCalendar(sums = sums, normsList = listOf(norm), initialKind = CalendarKind.NUTRITION)
        val state = FoodState()
        val h = Harness(food, state)
        try {
            h.waitForText("Декабрь 2026")
            h.waitForText("↑ больше")
            h.waitForText("↓ меньше")
            h.waitForDesc("Пн, 21 декабря: 2\u00A0000\u00A0ккал, меньше на 150\u00A0ккал, норма «Обычная»")
            h.waitForDesc("Вт, 22 декабря: 2\u00A0150\u00A0ккал, в норме, норма «Обычная»")
            h.waitForDesc("Ср, 23 декабря: 2\u00A0600\u00A0ккал, больше на 450\u00A0ккал, норма «Обычная»")
            h.waitForDesc("Сегодня: 1\u00A0000\u00A0ккал, день идёт, норма «Обычная»")
            assertEquals(
                true,
                h.scene.nodeByDescription("Сегодня: 1\u00A0000\u00A0ккал, день идёт, норма «Обычная»")
                    .config[SemanticsProperties.Selected],
            )
            h.waitForText("Сегодня")
            h.waitForText("1\u00A0000\u00A0ккал")
            h.waitForText("Норма 2\u00A0150, день идёт")

            h.clickDesc("Пн, 21 декабря: 2\u00A0000\u00A0ккал, меньше на 150\u00A0ккал, норма «Обычная»")
            assertEquals(
                true,
                h.scene.nodeByDescription("Пн, 21 декабря: 2\u00A0000\u00A0ккал, меньше на 150\u00A0ккал, норма «Обычная»")
                    .config[SemanticsProperties.Selected],
            )
            h.waitForText("Пн, 21 декабря")
            h.waitForText("2\u00A0000\u00A0ккал")
            h.waitForText("Норма 2\u00A0150, меньше на 150\u00A0ккал")
            h.clickText("Открыть день")
            assertEquals(listOf(LocalDate(2026, 12, 21)), h.openedDays)

            h.clickText("Итоги за месяц")
            assertEquals(listOf(YearMonth(2026, 12)), h.openedMonths)

            h.clickDesc("Следующий месяц")
            h.waitForText("Январь 2027")
            h.waitForDesc("Пт, 1 января: 2\u00A0150\u00A0ккал, норма «Обычная»")
            h.clickDesc("Пт, 1 января: 2\u00A0150\u00A0ккал, норма «Обычная»")
            h.waitForText("Пт, 1 января")
            h.waitForText("2\u00A0150\u00A0ккал")
            assertFalse(h.scene.hasText("Открыть день"))

            h.clickDesc("Предыдущий месяц")
            h.waitForText("Декабрь 2026")
            assertTrue(h.state.foodCalendar.selectedDay == null)
        } finally {
            h.close()
        }
    }

    @Test
    fun monthWithoutRecordsShowsEmptyCellsAndCard(): Unit = withLocale(ru) {
        val food = FakeCalendar(
            sums = emptyList(),
            normsList = listOf(norm),
            initialKind = CalendarKind.NUTRITION,
        )
        val h = Harness(food)
        try {
            h.waitForText("Декабрь 2026")
            h.waitForText("Сегодня")
            h.waitForText("нет записей")
            h.waitForText("Норма 2\u00A0150")
            h.clickDesc("Предыдущий месяц")
            h.waitForText("Ноябрь 2026")
            assertFalse(h.scene.hasText("Открыть день"))
            h.waitForDesc("Пн, 9 ноября: нет записей")
            h.clickDesc("Пн, 9 ноября: нет записей")
            h.waitForText("Пн, 9 ноября")
            h.waitForText("нет записей")
            h.waitForText("Без нормы")
            h.clickText("Открыть день")
            assertEquals(listOf(LocalDate(2026, 11, 9)), h.openedDays)
        } finally {
            h.close()
        }
    }

    @Test
    fun bigFontPutsOpenDayLinkOnItsOwnLine(): Unit = withLocale(ru) {
        val food = FakeCalendar(
            sums = sums,
            normsList = listOf(norm),
            initialKind = CalendarKind.NUTRITION,
        )
        val h = Harness(food, fontScale = 1.5f)
        try {
            h.waitForText("Открыть день")
            val title = h.scene.nodes().first {
                it.text() == "Сегодня" && it.boundsInRoot.height > 0f
            }
            val link = h.scene.nodes().first {
                it.text() == "Открыть день" && it.boundsInRoot.height > 0f
            }
            assertTrue(
                link.boundsInRoot.top >= title.boundsInRoot.bottom - 1f,
                "The link is not on its own line: title ${title.boundsInRoot}, link ${link.boundsInRoot}",
            )
            assertTrue(
                link.boundsInRoot.left >= title.boundsInRoot.left - 1f &&
                    link.boundsInRoot.left <= title.boundsInRoot.left + 1f,
                "The link on its own line must align with the title: title ${title.boundsInRoot}, link ${link.boundsInRoot}",
            )
            val clickable = h.scene.nodes().first {
                it.text() == "Открыть день" && SemanticsActions.OnClick in it.config
            }
            assertTrue(
                clickable.boundsInRoot.height >= 48f - 1f,
                "The link is smaller than 48 dp: ${clickable.boundsInRoot}",
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun longDateAndLinkFitOneLineAt360dp(): Unit = withLocale(ru) {
        val day = LocalDate(2026, 9, 30)
        val food = FakeCalendar(
            sums = listOf(sum(day, 2640)),
            normsList = listOf(norm),
            initialKind = CalendarKind.NUTRITION,
        )
        val state = FoodState(
            foodCalendar = FoodCalendarUi(
                month = YearMonth(2026, 9),
                selectedDay = day,
            ),
        )
        val h = Harness(food, state, width = 360, height = 1400, fontScale = 1f)
        try {
            h.waitForText("Ср, 30 сентября")
            h.waitForText("2\u00A0640\u00A0ккал")
            h.waitForText("Открыть день")
            val title = h.scene.nodes().first {
                it.text() == "Ср, 30 сентября" && it.boundsInRoot.height > 0f
            }
            val link = h.scene.nodes().first {
                it.text() == "Открыть день" && it.boundsInRoot.height > 0f
            }
            assertTrue(
                title.boundsInRoot.top < link.boundsInRoot.bottom &&
                    link.boundsInRoot.top < title.boundsInRoot.bottom,
                "The link and the title are not on one line: title ${title.boundsInRoot}, link ${link.boundsInRoot}",
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun monthSwitchKeepsTitleAndArrowsWhileRangeLoads(): Unit = withLocale(ru) {
        val food = FakeCalendar(
            sums = sums,
            normsList = listOf(norm),
            initialKind = CalendarKind.NUTRITION,
        )
        val state = FoodState()
        val h = Harness(food, state)
        try {
            h.waitForText("Декабрь 2026")
            h.waitForDesc("Пн, 21 декабря: 2\u00A0000\u00A0ккал, меньше на 150\u00A0ккал, норма «Обычная»")
            val gate = CompletableDeferred<Unit>()
            food.rangeGate = gate
            h.clickDesc("Предыдущий месяц")
            h.waitForText("Ноябрь 2026")
            h.waitForDesc("Следующий месяц")
            assertFalse(h.scene.hasText("Открыть день"))
            assertFalse(h.scene.nodes().any { it.description().contains("21 декабря") })
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByText("9", prefix = false))
            h.clock.settle(h.scene)
            assertNull(state.foodCalendar.selectedDay)
            gate.complete(Unit)
            h.waitForDesc("Пн, 9 ноября: нет записей")
        } finally {
            h.close()
        }
    }

    @Test
    fun appStateOpensDaysAndTotalsFromCalendarAndBack(): Unit = withLocale(ru) {
        val state = AppState()
        state.openHistory()
        assertEquals(AppScreen.History, state.screen)
        state.openFoodDay(LocalDate(2026, 12, 23), today)
        assertEquals(AppScreen.Food, state.screen)
        assertEquals(FoodScreen.DIARY, state.food.screen)
        assertEquals(LocalDate(2026, 12, 23), state.food.currentDay(today))
        state.back()
        assertEquals(AppScreen.History, state.screen)
        assertEquals(FoodScreen.DIARY, state.food.screen)
        assertNull(state.food.selectedDay)
        assertEquals(today, state.food.currentDay(today))

        state.openFoodDay(LocalDate(2026, 12, 25), today)
        assertEquals(AppScreen.History, state.screen)
        assertEquals(today, state.food.currentDay(today))
        state.back()
        assertEquals(AppScreen.Home, state.screen)

        state.openHistory()
        state.openFoodTotals(PeriodKind.MONTH, LocalDate(2026, 12, 1))
        assertEquals(AppScreen.Food, state.screen)
        assertEquals(FoodScreen.TOTALS, state.food.screen)
        assertEquals(YearMonth(2026, 12), state.food.calendarMonth(today))
        assertEquals(PeriodKind.MONTH, state.food.stats?.kind)
        state.food.selectStatsDay(LocalDate(2026, 12, 21))
        state.food.openDiaryFromStats(LocalDate(2026, 12, 21), today)
        assertEquals(FoodScreen.DIARY, state.food.screen)
        assertTrue(state.food.diaryBackToTotals)
        state.back()
        assertEquals(AppScreen.Food, state.screen)
        assertEquals(FoodScreen.TOTALS, state.food.screen)
        state.back()
        assertEquals(AppScreen.History, state.screen)
        assertNull(state.food.stats)
        assertEquals(FoodScreen.DIARY, state.food.screen)
    }

    @Test
    fun totalsFromDiaryBackReturnsToDiary(): Unit = withLocale(ru) {
        val state = AppState()
        state.openFood()
        state.food.openStats(PeriodKind.WEEK, today, fromCalendar = false)
        assertEquals(FoodScreen.TOTALS, state.food.screen)
        state.back()
        assertEquals(AppScreen.Food, state.screen)
        assertEquals(FoodScreen.DIARY, state.food.screen)
        assertNull(state.food.stats)
    }

    @Test
    fun twoNormsShowDotsAndLegendInBothMonths(): Unit = withLocale(ru) {
        val usual = Norm(
            id = "n1",
            name = "Обычная",
            color = 0x1F3FD6,
            macros = Macros(150, 70, 230),
            mealListId = "ml1",
            days = NormDays.Dates(
                setOf(
                    LocalDate(2026, 12, 22),
                    LocalDate(2026, 12, 28),
                    LocalDate(2027, 1, 5),
                ),
            ),
            taken = 1L,
        )
        val bulk = Norm(
            id = "n2",
            name = "Для набора",
            color = 0xFFC61A,
            macros = Macros(180, 80, 280),
            mealListId = "ml1",
            days = NormDays.Dates(
                setOf(
                    LocalDate(2026, 12, 21),
                    LocalDate(2026, 12, 29),
                    LocalDate(2027, 1, 6),
                ),
            ),
            taken = 2L,
        )
        val usualSaved = SavedNorm("Обычная", 0x1F3FD6, usual.macros)
        val bulkSaved = SavedNorm("Для набора", 0xFFC61A, bulk.macros)
        val food = FakeCalendar(
            sums = listOf(
                FoodDaySum(
                    day = LocalDate(2026, 12, 21),
                    eaten = eaten(2400),
                    saved = SavedDay.WithNorm(bulkSaved),
                ),
                FoodDaySum(
                    day = LocalDate(2026, 12, 22),
                    eaten = eaten(2150),
                    saved = SavedDay.WithNorm(usualSaved),
                ),
                FoodDaySum(day = today, eaten = eaten(1000), saved = null),
            ),
            normsList = listOf(usual, bulk),
            initialKind = CalendarKind.NUTRITION,
            todayChoice = DayChoice.Norm("n1"),
        )
        val h = Harness(food, height = 1800)
        try {
            h.waitForText("Декабрь 2026")
            h.waitForDesc(
                "Пн, 21 декабря: 2\u00A0400\u00A0ккал, меньше на 160\u00A0ккал, норма «Для набора»",
            )
            h.waitForDesc(
                "Вт, 22 декабря: 2\u00A0150\u00A0ккал, в норме, норма «Обычная»",
            )
            h.waitForDesc(
                "Сегодня: 1\u00A0000\u00A0ккал, день идёт, норма «Обычная»",
            )
            h.waitForDesc("Пн, 28 декабря: 2\u00A0150\u00A0ккал, норма «Обычная»")
            h.waitForDesc("Вт, 29 декабря: 2\u00A0560\u00A0ккал, норма «Для набора»")
            h.waitForText("Обычная")
            h.waitForText("Для набора")
            fun legendLeft(text: String): Float =
                h.scene.nodes().first { it.text() == text && visible(it) }.boundsInRoot.left
            assertTrue(legendLeft("Для набора") < legendLeft("Обычная"))

            h.clickDesc("Следующий месяц")
            h.waitForText("Январь 2027")
            h.waitForDesc("Пн, 4 января: нет записей")
            h.waitForDesc("Вт, 5 января: 2\u00A0150\u00A0ккал, норма «Обычная»")
            h.waitForDesc("Ср, 6 января: 2\u00A0560\u00A0ккал, норма «Для набора»")
            h.waitForText("Обычная")
            h.waitForText("Для набора")
            assertTrue(legendLeft("Обычная") < legendLeft("Для набора"))
        } finally {
            h.close()
        }
    }
}
