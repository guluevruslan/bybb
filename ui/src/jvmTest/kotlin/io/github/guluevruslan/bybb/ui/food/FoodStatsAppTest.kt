package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodDaySum
import io.github.guluevruslan.bybb.data.FoodMode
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
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

class FoodStatsAppTest {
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

    private fun sum(day: LocalDate, kcal: Int, p: Int, f: Int, c: Int): FoodDaySum =
        FoodDaySum(
            day = day,
            eaten = eaten(kcal, p, f, c),
            saved = SavedDay.WithNorm(saved),
        )

    private val sums = listOf(
        sum(LocalDate(2026, 12, 21), 2000, 120, 60, 200),
        sum(LocalDate(2026, 12, 22), 2150, 150, 70, 230),
        sum(LocalDate(2026, 12, 23), 2600, 180, 90, 300),
        FoodDaySum(day = today, eaten = eaten(1000, 50, 30, 70), saved = null),
    )

    private inner class FakeStats(
        val mode: FoodMode? = FoodMode.NORM,
        val normsList: List<Norm> = emptyList(),
        val sums: List<FoodDaySum> = emptyList(),
        val failRange: Boolean = false,
    ) {
        val modeFlow = MutableStateFlow(mode)
        val normsFlow = MutableStateFlow(normsList)
        val mealListsFlow = MutableStateFlow(
            listOf(
                io.github.guluevruslan.bybb.core.food.MealList(
                    id = "ml1",
                    name = "Обычный",
                    meals = listOf("Завтрак", "Обед", "Ужин", "Перекус"),
                ),
            ),
        )
        val plainMealsFlow = MutableStateFlow(listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val trainingDaysFlow = MutableStateFlow<(LocalDate) -> Boolean>({ _: LocalDate -> false })
        var todayChoice: DayChoice? = null
        var rangeGate: CompletableDeferred<Unit>? = null
        val source = FoodSource(
            mode = modeFlow,
            norms = normsFlow,
            mealLists = mealListsFlow,
            plainMeals = plainMealsFlow,
            trainingDays = trainingDaysFlow,
            range = { from, to ->
                if (failRange) {
                    flow { throw IllegalStateException("Range failed") }
                } else {
                    flow {
                        rangeGate?.await()
                        emit(sums.filter { it.day >= from && it.day <= to })
                    }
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
        )
    }

    private inner class Harness(
        val food: FakeStats,
        val state: FoodState,
        width: Int = 390,
        height: Int = 1400,
    ) {
        val clock = Clock()
        val messages = mutableListOf<String>()
        val scene = testScene(width = width, height = height, density = Density(1f)) {
            BybbTheme(dark = false) {
                FoodHost(
                    state = state,
                    source = food.source,
                    actions = NoFoodActions,
                    language = "ru",
                    today = today,
                    onMessage = { messages += it },
                    onWorkouts = {},
                    onHistory = {},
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
    fun statsFromDiaryTapsBarOpensDayAndTogglesPeriods(): Unit = withLocale(ru) {
        val food = FakeStats(normsList = listOf(norm), sums = sums)
        val h = Harness(food, FoodState())
        try {
            h.waitForText("Приём пищи")
            h.waitForDesc("Итоги")
            h.clock.settle(h.scene)
            h.clickDesc("Итоги")
            h.waitForText("2\u00A0250")
            h.waitForText("По 3 дням с записями, без сегодняшнего")
            h.waitForText("По дням")
            assertEquals(FoodScreen.TOTALS, h.state.screen)
            assertEquals(PeriodKind.WEEK, h.state.stats?.kind)

            h.clickDesc("Пн, 21 дек: 2\u00A0000\u00A0ккал, меньше на 150")
            h.waitForText("Норма 2\u00A0150, меньше на 150")
            h.waitForText("Открыть день")
            h.clickText("Открыть день")
            h.waitForText("Приём пищи")
            assertEquals(FoodScreen.DIARY, h.state.screen)
            assertEquals(LocalDate(2026, 12, 21), h.state.currentDay(today))
            assertTrue(h.state.diaryBackToTotals)

            assertTrue(h.state.back())
            h.clock.settle(h.scene)
            assertEquals(FoodScreen.TOTALS, h.state.screen)
            h.waitForText("Открыть день")
            h.waitForText("Норма 2\u00A0150, меньше на 150")

            h.clickText("Месяц")
            h.waitForText("Декабрь 2026")
            h.waitForText("По неделям")
            h.waitForText("21–27 декабря")
            assertEquals(PeriodKind.MONTH, h.state.stats?.kind)

            h.clickDesc("Раньше")
            h.waitForText("Ноябрь 2026")
            h.waitForText("Пока нет записей за этот период")
            h.clickDesc("Позже")
            h.waitForText("Декабрь 2026")
            val anchor = assertNotNull(h.state.stats).anchor
            h.clickDesc("Позже")
            assertEquals(anchor, h.state.stats?.anchor)
        } finally {
            h.close()
        }
    }

    @Test
    fun emptyPeriodShowsShortText(): Unit = withLocale(ru) {
        val food = FakeStats(mode = FoodMode.PLAIN, normsList = emptyList(), sums = emptyList())
        val state = FoodState().apply { openStats(PeriodKind.WEEK, today, fromCalendar = false) }
        val h = Harness(food, state)
        try {
            h.waitForText("Пока нет записей за этот период")
            assertFalse(h.scene.hasText("В среднем за день"))
            assertFalse(h.scene.hasText("Открыть день"))
        } finally {
            h.close()
        }
    }

    @Test
    fun withoutNormsHidesNormLinesAndCounts(): Unit = withLocale(ru) {
        val plainSums = sums.map { it.copy(saved = null) }
        val food = FakeStats(mode = FoodMode.PLAIN, normsList = emptyList(), sums = plainSums)
        val state = FoodState().apply { openStats(PeriodKind.WEEK, today, fromCalendar = false) }
        val h = Harness(food, state)
        try {
            h.waitForText("2\u00A0250")
            h.waitForDesc("Пн, 21 дек: 2\u00A0000\u00A0ккал, без нормы")
            assertFalse(h.scene.hasText("больше нормы"))
            assertFalse(h.scene.hasText("меньше нормы"))
            assertFalse(h.scene.hasText("в норме"))
            assertFalse(h.scene.hasText("сверх нормы"))
            assertFalse(h.scene.hasText("Открыть день"))
        } finally {
            h.close()
        }
    }

    @Test
    fun periodSwitchKeepsTitleAndArrowsWhileRangeLoads(): Unit = withLocale(ru) {
        val food = FakeStats(normsList = listOf(norm), sums = sums)
        val state = FoodState().apply { openStats(PeriodKind.WEEK, today, fromCalendar = false) }
        val h = Harness(food, state)
        try {
            h.waitForText("2\u00A0250")
            val gate = CompletableDeferred<Unit>()
            food.rangeGate = gate
            h.clickDesc("Раньше")
            h.waitForText("14–20 декабря")
            assertFalse(h.scene.hasText("2\u00A0250"))
            assertFalse(h.scene.hasText("Открыть день"))
            h.waitForDesc("Позже")
            h.clickDesc("Позже")
            h.waitForText("21–27 декабря")
            assertFalse(h.scene.hasText("2\u00A0250"))
            gate.complete(Unit)
            h.waitForText("2\u00A0250")
            h.waitForText("21–27 декабря")
        } finally {
            h.close()
        }
    }

    @Test
    fun rangeFlowErrorShowsMessageAndDrawsNothing(): Unit = withLocale(ru) {
        val food = FakeStats(
            normsList = listOf(norm),
            sums = emptyList(),
            failRange = true,
        )
        val state = FoodState().apply { openStats(PeriodKind.WEEK, today, fromCalendar = false) }
        val h = Harness(food, state)
        try {
            h.waitUntil { h.messages.contains("Не удалось сохранить изменения") }
            assertFalse(h.scene.hasText("2\u00A0250"))
            assertFalse(h.scene.hasText("Пока нет записей за этот период"))
        } finally {
            h.close()
        }
    }
}
