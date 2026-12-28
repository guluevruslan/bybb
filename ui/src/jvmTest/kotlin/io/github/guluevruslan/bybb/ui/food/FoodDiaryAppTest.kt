package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.HistoryWorkout
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.trainingDaysRule
import io.github.guluevruslan.bybb.ui.ProgramActions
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodDiaryAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)
    private val dayBefore = LocalDate(2026, 12, 22)

    private fun grams(value: Int): Int = value * 10

    private fun entry(
        id: String,
        day: LocalDate,
        meal: String,
        name: String,
        amount: Int = grams(100),
        kcalTenths: Int = 1000,
        proteinTenths: Int? = 100,
        fatTenths: Int? = 50,
        carbsTenths: Int? = 100,
        position: Int = 0,
    ): FoodLogEntry = FoodLogEntry(
        id = id,
        day = day,
        meal = meal,
        position = position,
        foodRef = null,
        name = name,
        state = null,
        amount = amount,
        nutrients = Nutrients(kcalTenths, proteinTenths, fatTenths, carbsTenths),
        totals = null,
        createdAt = 0L,
    )

    private fun dayWith(date: LocalDate, entries: List<FoodLogEntry>): FoodDay = FoodDay(
        day = date,
        entries = entries,
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private fun dayWithMeal(date: LocalDate, meal: String): FoodDay = FoodDay(
        day = date,
        entries = emptyList(),
        choice = null,
        meals = listOf(meal),
        skippedMeals = emptyList(),
        saved = null,
    )

    private class FakeDiary {
        val modeFlow = MutableStateFlow<FoodMode?>(FoodMode.PLAIN)
        val plainMealsFlow = MutableStateFlow(listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val normsFlow = MutableStateFlow(emptyList<Norm>())
        val mealListsFlow = MutableStateFlow(emptyList<MealList>())
        val productsFlow = MutableStateFlow(emptyList<OwnProduct>())
        val dishesFlow = MutableStateFlow(emptyList<Dish>())
        val trainingDaysFlow = MutableStateFlow<(LocalDate) -> Boolean>({ _: LocalDate -> false })
        var trainingDaysFactory: (() -> Flow<(LocalDate) -> Boolean>)? = null
        val programsFlow = MutableStateFlow(emptyList<Program>())
        val workoutHistoryFlow = MutableStateFlow(emptyList<HistoryWorkout>())
        private val dayFlows = mutableMapOf<LocalDate, MutableStateFlow<FoodDay>>()
        val previous = mutableMapOf<LocalDate, LocalDate?>()
        val calls = mutableListOf<String>()
        val copied = mutableListOf<String>()
        var failNext = false
        var failDayMealsNext = false
        private var nextId = 1
        val lateDays = mutableSetOf<LocalDate>()
        val failingDays = mutableSetOf<LocalDate>()
        private val dayGates = mutableMapOf<LocalDate, CompletableDeferred<Unit>>()

        private fun emptyDay(day: LocalDate) = FoodDay(day, emptyList(), null, null, emptyList(), null)

        fun flowFor(day: LocalDate): MutableStateFlow<FoodDay> =
            dayFlows.getOrPut(day) { MutableStateFlow(emptyDay(day)) }

        fun setDay(data: FoodDay) {
            flowFor(data.day).value = data
        }

        fun releaseDay(day: LocalDate) {
            dayGates.getOrPut(day) { CompletableDeferred() }.complete(Unit)
        }

        private fun maybeFail() {
            if (failNext) {
                failNext = false
                throw IllegalStateException("Write failed")
            }
        }

        private val dayFlow: (LocalDate) -> Flow<FoodDay> = { day ->
            when {
                day in failingDays -> flow { throw IllegalStateException("Day failed") }
                day in lateDays -> flow {
                    dayGates.getOrPut(day) { CompletableDeferred() }.await()
                    emitAll(flowFor(day))
                }
                else -> flowFor(day)
            }
        }

        val source = FoodSource(
            products = productsFlow,
            dishes = dishesFlow,
            day = dayFlow,
            previousDay = { day -> previous[day] },
            copyMeal = { fromDay, fromMeal, toDay, toMeal ->
                calls += "copy:$fromMeal"
                maybeFail()
                val sourceDay = flowFor(fromDay).value
                val matching = sourceDay.entries
                    .filter { it.meal.trim().equals(fromMeal.trim(), ignoreCase = true) }
                    .sortedBy { it.position }
                nextId += 1
                val created = matching.map { item ->
                    item.copy(
                        id = "copy${nextId++}",
                        day = toDay,
                        meal = toMeal,
                        position = 1000 + nextId,
                        createdAt = 1L,
                    )
                }
                if (created.isNotEmpty()) {
                    val target = flowFor(toDay).value
                    flowFor(toDay).value = target.copy(entries = target.entries + created)
                }
                copied += created.map { it.id }
                created.map { it.id }
            },
            setSkipped = { day, meals ->
                calls += "skipped:${meals.joinToString("|")}"
                maybeFail()
                val current = flowFor(day).value
                flowFor(day).value = current.copy(skippedMeals = meals.toList())
            },
            setDayMeals = { day, meals ->
                calls += "meals:${meals?.joinToString("|")}"
                if (failDayMealsNext) {
                    failDayMealsNext = false
                    throw IllegalStateException("Write failed")
                }
                maybeFail()
                val current = flowFor(day).value
                flowFor(day).value = current.copy(meals = meals)
            },
            setChoice = { day, choice ->
                calls += "choice:$day:${choiceCode(choice)}"
                maybeFail()
                val current = flowFor(day).value
                flowFor(day).value = current.copy(choice = choice)
            },
            remove = { id ->
                calls += "remove:$id"
                maybeFail()
                var found: FoodLogEntry? = null
                for (flow in dayFlows.values.toList()) {
                    val current = flow.value
                    val hit = current.entries.firstOrNull { it.id == id }
                    if (hit != null) {
                        found = hit
                        flow.value = current.copy(entries = current.entries.filterNot { it.id == id })
                        break
                    }
                }
                found ?: error("Entry $id was not found")
            },
            mode = modeFlow,
            plainMeals = plainMealsFlow,
            norms = normsFlow,
            mealLists = mealListsFlow,
            trainingDays = flow {
                val custom = trainingDaysFactory?.invoke()
                if (custom != null) emitAll(custom) else emitAll(trainingDaysFlow)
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

    /** Applies skipping and restoring to the flows of [food], as the repositories do in the app. */
    private class FakeDiaryProgramActions(
        private val food: FakeDiary,
        private val today: LocalDate,
    ) : ProgramActions {
        val calls = mutableListOf<String>()

        private fun updateTraining() {
            food.trainingDaysFlow.value = trainingDaysRule(
                today = today,
                programs = food.programsFlow.value,
                history = food.workoutHistoryFlow.value,
            )
        }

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

        override suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate) {
            calls += "skip:$programId:$day"
            food.programsFlow.value = food.programsFlow.value.map { program ->
                if (program.id == programId) {
                    program.copy(skippedDays = program.skippedDays + day)
                } else {
                    program
                }
            }
            updateTraining()
        }

        override suspend fun restoreDay(programId: String, day: LocalDate) {
            calls += "restore:$programId:$day"
            food.programsFlow.value = food.programsFlow.value.map { program ->
                if (program.id == programId) {
                    program.copy(skippedDays = program.skippedDays - day)
                } else {
                    program
                }
            }
            updateTraining()
        }
    }

    private inner class Harness(
        val food: FakeDiary = FakeDiary(),
        val state: FoodState = FoodState(),
        initialToday: LocalDate = today,
        width: Int = 390,
        height: Int = 1400,
        val programActions: ProgramActions = NoDiaryProgramActions,
    ) {
        val clock = Clock()
        val todayState = mutableStateOf(initialToday)
        val messages = mutableListOf<String>()
        val scene = testScene(width = width, height = height, density = Density(1f)) {
            BybbTheme(dark = false) {
                FoodHost(
                    state = state,
                    source = food.source,
                    actions = NoFoodActions,
                    language = "ru",
                    today = todayState.value,
                    onMessage = { messages += it },
                    onCalendar = {},
                    programs = food.programsFlow,
                    workoutHistoryFlow = food.workoutHistoryFlow,
                    programActions = programActions,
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

        fun waitForDesc(description: String) = waitUntil {
            scene.nodes().any { node -> node.description() == description && visible(node) }
        }

        fun waitForTextContaining(text: String) = waitUntil {
            scene.nodes().any { node -> node.text().contains(text) && visible(node) }
        }

        fun clickClickableContaining(text: String) {
            waitUntil {
                scene.nodes().any { node ->
                    node.text().contains(text) &&
                        SemanticsActions.OnClick in node.config &&
                        visible(node)
                }
            }
            clock.settle(scene)
            val node = scene.nodes().first { node ->
                node.text().contains(text) &&
                    SemanticsActions.OnClick in node.config &&
                    visible(node)
            }
            clickNode(node)
            clock.settle(scene)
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

        fun clickDesc(description: String) {
            waitForDesc(description)
            clock.settle(scene)
            clickNode(scene.nodeByDescription(description))
            clock.settle(scene)
        }

        fun setField(description: String, text: String) {
            val node = scene.nodeByDescription(description)
            val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
            assertTrue(result == true, "Could not set the field '$description'")
            clock.render(scene)
        }

        fun fieldText(description: String): String =
            scene.nodeByDescription(description).config[SemanticsProperties.EditableText].text
    }

    private fun visible(node: SemanticsNode): Boolean =
        node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f

    @Test
    fun arrowsLimitsAndMidnight(): Unit = withLocale(ru) {
        val food = FakeDiary()
        val nextDay = LocalDate(2026, 12, 25)
        food.setDay(dayWithMeal(today, "Сегодняшняя еда"))
        food.setDay(dayWithMeal(nextDay, "Новогодняя еда"))
        val h = Harness(food)
        try {
            h.waitForText("Сегодня")
            h.waitForText("Сегодняшняя еда")
            h.clickDesc("Следующий день")
            assertTrue(h.scene.nodes().any { it.text() == "Сегодня" })
            assertEquals(today, h.state.currentDay(today))

            h.clickDesc("Предыдущий день")
            h.waitForText("Вчера")
            assertEquals(yesterday, h.state.currentDay(today))
            assertTrue(h.scene.nodes().any { it.description() == "Следующий день" })

            h.clickDesc("Следующий день")
            h.waitForText("Сегодняшняя еда")
            assertTrue(h.state.followToday)

            h.todayState.value = nextDay
            h.waitForText("Новогодняя еда")
            assertEquals(nextDay, h.state.currentDay(nextDay))

            // A past day stays open when midnight comes.
            h.clickDesc("Предыдущий день")
            h.waitForText("Вчера")
            assertEquals(today, h.state.currentDay(nextDay))
            val later = LocalDate(2026, 12, 26)
            h.todayState.value = later
            h.clock.settle(h.scene)
            assertEquals(today, h.state.currentDay(later))
            h.waitForText(dayTitle(today, later, "ru"))
        } finally {
            h.close()
        }

        val first = LocalDate(2000, 1, 1)
        val start = Harness(FakeDiary(), initialToday = first)
        try {
            start.waitForText("Сегодня")
            start.clickDesc("Предыдущий день")
            assertTrue(start.scene.nodes().any { it.text() == "Сегодня" })
            assertEquals(first, start.state.currentDay(first))
            assertFalse(start.state.canPrevious(first))
        } finally {
            start.close()
        }
    }

    @Test
    fun addedFoodAfterMidnightGoesToTheNewDay(): Unit = withLocale(ru) {
        val nextDay = LocalDate(2026, 12, 25)
        val h = Harness()
        try {
            h.waitForText("Сегодня")
            h.todayState.value = nextDay
            h.clock.settle(h.scene)
            assertEquals(nextDay, h.state.currentDay(nextDay))
            h.clickDesc("Завтрак: добавить еду")
            h.waitUntil { h.state.addTarget == FoodAddTarget(nextDay, "Завтрак") }
        } finally {
            h.close()
        }
    }

    @Test
    fun copyShowsUndoAndUndoReturnsTheEmptyMeal(): Unit = withLocale(ru) {
        val food = FakeDiary()
        food.previous[today] = yesterday
        food.setDay(
            dayWith(
                yesterday,
                listOf(
                    entry("p1", yesterday, "Обед", "Суп", grams(300), position = 0),
                    entry("p2", yesterday, "Обед", "Хлеб", grams(60), position = 1),
                ),
            ),
        )
        val h = Harness(food)
        try {
            h.waitForText("Как вчера: суп, хлеб", prefix = true)
            h.clickText("Как вчера: суп, хлеб", prefix = true)
            h.waitForText("Отменить")
            h.waitUntil { food.flowFor(today).value.entries.size == 2 }
            assertEquals(2, food.copied.size)
            h.waitUntil { h.scene.nodes().any { it.text().startsWith("Обед") } }

            h.clock.settle(h.scene)
            h.clickText("Отменить")
            h.waitUntil { food.flowFor(today).value.entries.isEmpty() }
            h.waitUntil { h.scene.nodes().none { it.text() == "Отменить" } }
            h.waitForText("Как вчера: суп, хлеб", prefix = true)
            assertEquals(
                listOf("copy:Обед", "remove:${food.copied.first()}", "remove:${food.copied.last()}"),
                food.calls,
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun skipAndReturnAnEmptyMeal(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.waitForDesc("Обед: пропустить")
            h.clickDesc("Обед: пропустить")
            h.waitForText("Пропущен")
            assertEquals(listOf("Обед"), h.food.flowFor(today).value.skippedMeals)
            h.clock.settle(h.scene)
            h.clickDesc("Обед: вернуть")
            h.waitUntil { h.food.flowFor(today).value.skippedMeals.isEmpty() }
            h.waitUntil { h.scene.nodes().none { it.text() == "Пропущен" } }
            h.waitForDesc("Обед: добавить еду")
            assertEquals(listOf("skipped:Обед", "skipped:"), h.food.calls)
        } finally {
            h.close()
        }
    }

    @Test
    fun filledMealOpensAndCollapsesAndPencilStartsAdd(): Unit = withLocale(ru) {
        val food = FakeDiary()
        food.setDay(dayWith(today, listOf(entry("a", today, "Завтрак", "Каша", grams(200)))))
        val h = Harness(food)
        try {
            h.waitForText("Завтрак", prefix = true)
            assertTrue(h.scene.nodes().none { node -> node.text().startsWith("Каша") })
            assertTrue(h.scene.nodes().none { node -> node.description() == "Завтрак: раскрыть" })
            val row = h.scene.nodeByText("Завтрак", prefix = true)
            assertTrue(row.text().contains("200\u00A0ккал"))
            h.clock.settle(h.scene)
            h.clickText("Завтрак", prefix = true)
            h.waitForText("Каша", prefix = true)
            assertTrue(h.state.isMealOpen("Завтрак"))
            h.clock.settle(h.scene)
            h.clickText("Завтрак", prefix = true)
            h.waitUntil { h.scene.nodes().none { node -> node.text().startsWith("Каша") } }
            assertFalse(h.state.isMealOpen("Завтрак"))

            h.clock.settle(h.scene)
            h.clickDesc("Завтрак: изменить")
            h.waitUntil { h.state.addTarget == FoodAddTarget(today, "Завтрак") }
            h.waitForText("Уже записано")
            h.waitForText("Питание")
            h.waitForText("Завтрак")
            h.waitForDesc("Поиск еды")
            assertTrue(h.messages.none { it == "Этот экран ещё не готов" })
            h.clock.settle(h.scene)
            h.clickText("Питание")
            h.waitUntil { h.state.addTarget == null }
            h.waitForText("Съедено")
            assertTrue(h.state.screen == null || h.state.screen == FoodScreen.DIARY)
        } finally {
            h.close()
        }
    }

    @Test
    fun tapOnRecordedFoodOpensItsAmountSheet(): Unit = withLocale(ru) {
        val food = FakeDiary()
        food.setDay(dayWith(today, listOf(entry("a", today, "Завтрак", "Каша", grams(200)))))
        val state = FoodState().apply { toggleMealOpen("Завтрак") }
        val h = Harness(food, state)
        try {
            h.waitForText("Каша", prefix = true)
            h.clock.settle(h.scene)
            h.clickText("Каша", prefix = true)
            h.waitForDesc("Количество")
            h.waitForText("200\u00A0г")
            h.waitForText("Сохранить")
            assertEquals(FoodAddTarget(today, "Завтрак"), h.state.addTarget)
            assertNotNull(h.state.amount)
            h.clock.settle(h.scene)
            h.clickText("Убрать")
            h.waitUntil { h.state.amount == null }
            assertEquals("remove:a", food.calls.last())
            assertTrue(h.state.addTarget != null)
        } finally {
            h.close()
        }
    }

    @Test
    fun normShowsItsOwnMealNames(): Unit = withLocale(ru) {
        val food = FakeDiary()
        food.modeFlow.value = FoodMode.NORM
        val norm = Norm(
            "n1",
            "Обычная",
            0x1F3FD6,
            Macros(140, 70, 230),
            "ml1",
            NormDays.EveryDay,
            1L,
        )
        food.normsFlow.value = listOf(norm)
        food.mealListsFlow.value = listOf(
            MealList("ml1", "Main", listOf("Завтрак", "Второй завтрак", "Ужин")),
        )
        val h = Harness(food)
        try {
            h.waitForText("Обычная")
            h.waitForText("Второй завтрак")
            h.waitForText("Завтрак")
            h.waitForText("Ужин")
            assertTrue(h.scene.nodes().none { it.text() == "Обед" && visible(it) })
        } finally {
            h.close()
        }
    }

    @Test
    fun addMealSheetSuggestsOwnNameAndKeepsInputOnFailure(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.waitForText("Приём пищи")
            h.clickText("Приём пищи")
            h.waitForText("Добавить приём пищи")
            for (name in listOf("Второй завтрак", "Полдник", "Второй перекус", "Поздний ужин")) {
                h.waitForText(name)
            }
            h.clock.settle(h.scene)
            h.clickText("Полдник")
            h.waitUntil { h.state.addMealDraft == "Полдник" }
            h.clock.settle(h.scene)
            h.clickText("Добавить")
            h.waitUntil { !h.state.addMealSheetOpen }
            h.waitUntil {
                h.food.flowFor(today).value.meals == listOf("Завтрак", "Обед", "Ужин", "Перекус", "Полдник")
            }
            assertEquals(listOf("Завтрак", "Обед", "Ужин", "Перекус"), h.food.plainMealsFlow.value)
            h.waitForText("Полдник")
            h.waitUntil { h.scene.nodes().any { it.description() == "Полдник: добавить еду" } }

            h.clock.settle(h.scene)
            h.clickText("Приём пищи")
            h.waitForText("Добавить приём пищи")
            h.clock.settle(h.scene)
            h.setField("Своё название", "обед")
            h.clock.settle(h.scene)
            h.clickText("Добавить")
            h.waitForText("Такой приём пищи уже есть")
            assertTrue(h.state.addMealSheetOpen)

            h.clock.settle(h.scene)
            h.setField("Своё название", "Второй ужин")
            h.food.failNext = true
            h.clock.settle(h.scene)
            h.clickText("Добавить")
            h.waitUntil { h.messages.any { it == "Не удалось сохранить изменения" } }
            assertTrue(h.state.addMealSheetOpen)
            assertEquals("Второй ужин", h.state.addMealDraft)
            assertEquals("Второй ужин", h.fieldText("Своё название"))

            h.clock.settle(h.scene)
            h.clickText("Добавить")
            h.waitUntil { !h.state.addMealSheetOpen }
            h.waitUntil {
                h.food.flowFor(today).value.meals ==
                    listOf("Завтрак", "Обед", "Ужин", "Перекус", "Полдник", "Второй ужин")
            }
            h.waitUntil { h.scene.nodes().any { it.description() == "Второй ужин: добавить еду" } }
        } finally {
            h.close()
        }
    }

    @Test
    fun trainingDayNormShowsItsOwnPill(): Unit = withLocale(ru) {
        val food = FakeDiary()
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val training = Norm(
            "n2",
            "Тренировочная",
            0xFFC61A,
            Macros(160, 60, 300),
            "ml1",
            NormDays.ByTraining(training = true, rest = false),
            2L,
        )
        food.normsFlow.value = listOf(usual, training)
        food.modeFlow.value = FoodMode.NORM
        food.trainingDaysFlow.value = { day -> day == today }
        val h = Harness(food)
        try {
            h.waitForText("Сегодня")
            h.waitForText("Тренировочная")
            assertTrue(h.scene.nodes().none { it.text() == "Обычная" })

            h.clickDesc("Предыдущий день")
            h.waitForText("Вчера")
            h.waitForText("Обычная")
            assertTrue(h.scene.nodes().none { it.text() == "Тренировочная" })

            h.clock.settle(h.scene)
            food.trainingDaysFlow.value = { day -> day == yesterday }
            h.waitForText("Тренировочная")
            assertTrue(h.scene.nodes().none { it.text() == "Обычная" })

            h.clock.settle(h.scene)
            h.clickDesc("Следующий день")
            h.waitForText("Сегодня")
            h.waitForText("Обычная")
        } finally {
            h.close()
        }
    }

    @Test
    fun lateDayFlowShowsSlotsOnlyAfterDataArrives(): Unit = withLocale(ru) {
        val food = FakeDiary()
        food.lateDays += today
        food.setDay(dayWith(today, listOf(entry("a", today, "Завтрак", "Каша", grams(200)))))
        val h = Harness(food)
        try {
            h.waitForText("Сегодня")
            h.clock.settle(h.scene)
            assertTrue(h.scene.nodes().any { it.description() == "Предыдущий день" })
            assertTrue(h.scene.nodes().none { it.text() == "Съедено" })
            assertTrue(h.scene.nodes().none { it.text() == "Ещё не записан" })
            assertTrue(h.scene.nodes().none { it.text() == "Приём пищи" })

            food.releaseDay(today)
            h.waitForText("Съедено")
            h.waitForText("Завтрак", prefix = true)
        } finally {
            h.close()
        }

        val food2 = FakeDiary()
        food2.setDay(dayWith(today, listOf(entry("a", today, "Завтрак", "Каша", grams(200)))))
        food2.setDay(dayWith(yesterday, listOf(entry("b", yesterday, "Обед", "Борщ", grams(300)))))
        food2.lateDays += yesterday
        val h2 = Harness(food2)
        try {
            h2.waitForText("Съедено")
            h2.waitForText("Завтрак", prefix = true)
            h2.clickDesc("Предыдущий день")
            h2.waitForText("Вчера")
            h2.clock.settle(h2.scene)
            assertTrue(h2.scene.nodes().none { it.text() == "Съедено" })
            assertTrue(h2.scene.nodes().none { it.text().startsWith("Завтрак") })
            assertTrue(h2.scene.nodes().none { it.text().startsWith("Обед") })

            food2.releaseDay(yesterday)
            h2.waitForText("Съедено")
            h2.waitForText("Обед", prefix = true)
        } finally {
            h2.close()
        }
    }

    @Test
    fun dayErrorShowsTheMessageOnceAndKeepsTheDayHidden(): Unit = withLocale(ru) {
        val food = FakeDiary()
        food.failingDays += today
        val h = Harness(food)
        try {
            h.waitForText("Сегодня")
            h.waitUntil { h.messages.isNotEmpty() }
            h.clock.settle(h.scene)
            assertEquals(listOf("Не удалось сохранить изменения"), h.messages)
            assertTrue(h.scene.nodes().none { it.text() == "Съедено" })
            assertTrue(h.scene.nodes().none { it.text() == "Ещё не записан" })
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreKeepsPastDayOpenMealAndSheetInput(): Unit = withLocale(ru) {
        val food = FakeDiary()
        food.previous[yesterday] = dayBefore
        food.setDay(dayWith(yesterday, listOf(entry("a", yesterday, "Завтрак", "Каша", grams(100)))))
        food.setDay(dayWith(dayBefore, listOf(entry("b", dayBefore, "Обед", "Борщ", grams(300)))))
        val state = FoodState(screen = FoodScreen.DIARY)
        val h = Harness(food, state)
        try {
            h.waitForText("Сегодня")
            h.clickDesc("Предыдущий день")
            h.waitForText("Вчера")
            h.waitForText("Завтрак", prefix = true)
            h.clock.settle(h.scene)
            h.clickText("Завтрак", prefix = true)
            h.waitForText("Каша", prefix = true)
            h.waitForText("Как накануне: борщ", prefix = true)

            h.clock.settle(h.scene)
            h.clickText("Приём пищи")
            h.waitForText("Добавить приём пищи")
            h.clock.settle(h.scene)
            h.setField("Своё название", "Поздний ужин")
            h.clock.settle(h.scene)

            val saved = with(FoodState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
            assertFalse(restored.followToday)
            assertEquals(yesterday, restored.selectedDay)
            assertTrue(restored.isMealOpen("Завтрак"))
            assertTrue(restored.addMealSheetOpen)
            assertEquals("Поздний ужин", restored.addMealDraft)
        } finally {
            h.close()
        }

        val state2 = FoodState(screen = FoodScreen.DIARY)
        state2.goPrevious(LocalDate(2026, 12, 24))
        state2.toggleMealOpen("Завтрак")
        state2.openAddMealSheet()
        state2.changeAddMealDraft("Поздний ужин")
        val restored2 = assertNotNull(
            FoodState.Saver.restore(
                assertNotNull(
                    with(FoodState.Saver) {
                        with(SaverScope { true }) { save(state2) }
                    },
                ),
            ),
        )
        val h2 = Harness(food, restored2)
        try {
            h2.waitForText("Добавить приём пищи")
            assertEquals("Поздний ужин", h2.fieldText("Своё название"))
            h2.state.closeAddMealSheet()
            h2.clock.settle(h2.scene)
            h2.waitForText("Вчера")
            h2.waitForText("Каша", prefix = true)
        } finally {
            h2.close()
        }
    }

    @Test
    fun daySheetChoosesAndRemovesNormForOneDay(): Unit = withLocale(ru) {
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val carbs = Norm("n2", "Высокие углеводы", 0xFFC61A, Macros(140, 55, 320), "ml2", NormDays.None, 2L)
        val usualList = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val twoLunches = MealList(
            "ml2",
            "Два обеда",
            listOf("Завтрак", "Обед", "Второй обед", "Ужин", "Перекус"),
        )

        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual, carbs)
            mealListsFlow.value = listOf(usualList, twoLunches)
            setDay(dayWith(today, listOf(entry("a", today, "Завтрак", "Каша", grams(200), 1000, 100, 50, 100))))
        }
        val h = Harness(food)
        try {
            h.waitForText("Обычная")
            h.waitForText("Приём пищи")
            h.clickDesc("Тип дня: Обычная, изменить")
            h.waitForText("Сегодня")
            h.waitForTextContaining("Без нормы")
            h.waitForTextContaining("Только сколько съедено")
            h.waitForTextContaining("2\u00A0110\u00A0ккал, останется 1\u00A0910, по расписанию")
            h.waitForTextContaining("2\u00A0335\u00A0ккал, останется 2\u00A0135")
            h.waitForText("Новая норма")
            h.waitForText("Обычный")
            h.waitForText("Два обеда")
            h.waitForText("Изменится только этот день. На каждый день – в настройке питания.")

            h.clickClickableContaining("Высокие углеводы")
            h.clock.settle(h.scene)
            h.clickText("Готово")
            h.waitUntil { food.flowFor(today).value.choice == DayChoice.Norm("n2") }
            h.waitForDesc("Тип дня: Высокие углеводы, изменить")
            assertEquals(
                listOf("choice:$today:n2"),
                food.calls.filter { it.startsWith("choice:") || it.startsWith("meals:") },
            )

            // Choosing the schedule norm again removes the own choice.
            h.clickDesc("Тип дня: Высокие углеводы, изменить")
            h.waitForTextContaining("по расписанию")
            h.clickClickableContaining("Обычная")
            h.clock.settle(h.scene)
            h.clickText("Готово")
            h.waitUntil { food.flowFor(today).value.choice == null }
            h.waitForDesc("Тип дня: Обычная, изменить")
            assertTrue(food.calls.contains("choice:$today:none"))
        } finally {
            h.close()
        }

        // A norm with no schedule takes no days: a chosen norm applies for this day,
        // and "Without norm" removes it.
        val plainFood = FakeDiary().apply {
            modeFlow.value = FoodMode.PLAIN
            normsFlow.value = listOf(usual.copy(days = NormDays.None))
            mealListsFlow.value = listOf(usualList)
        }
        val h2 = Harness(plainFood)
        try {
            h2.waitForText("Приём пищи")
            h2.waitForDesc("Тип дня: Без нормы, изменить")
            h2.clickDesc("Тип дня: Без нормы, изменить")
            h2.waitForTextContaining("Только сколько съедено")
            h2.clock.settle(h2.scene)
            assertTrue(
                h2.scene.nodes().none { node ->
                    node.text().contains("по расписанию") && visible(node)
                },
            )
            h2.clickClickableContaining("Обычная")
            h2.clock.settle(h2.scene)
            h2.clickText("Готово")
            h2.waitUntil { plainFood.flowFor(today).value.choice == DayChoice.Norm("n1") }
            h2.waitForDesc("Тип дня: Обычная, изменить")

            h2.clickDesc("Тип дня: Обычная, изменить")
            h2.waitForTextContaining("Без нормы")
            h2.clickClickableContaining("Без нормы")
            h2.clock.settle(h2.scene)
            h2.clickText("Готово")
            h2.waitUntil { plainFood.flowFor(today).value.choice == DayChoice.WithoutNorm }
            h2.waitForDesc("Тип дня: Без нормы, изменить")
            assertEquals(
                listOf("choice:$today:n1", "choice:$today:without"),
                plainFood.calls.filter { it.startsWith("choice:") },
            )
        } finally {
            h2.close()
        }

        // Without norms the sheet offers only "Without norm" and creating a norm.
        val emptyFood = FakeDiary().apply { modeFlow.value = FoodMode.PLAIN }
        val h3 = Harness(emptyFood)
        try {
            h3.waitForText("Приём пищи")
            h3.waitForDesc("Тип дня: Без нормы, изменить")
            h3.clickDesc("Тип дня: Без нормы, изменить")
            h3.waitForTextContaining("Без нормы")
            h3.waitForText("Создать норму")
            h3.clock.settle(h3.scene)
            assertTrue(h3.scene.nodes().none { it.text() == "Новая норма" && visible(it) })
        } finally {
            h3.close()
        }
    }

    @Test
    fun daySheetChangesOnlyThePastDayAndShowsItsRemainingCalories(): Unit = withLocale(ru) {
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val carbs = Norm("n2", "Высокие углеводы", 0xFFC61A, Macros(140, 55, 320), "ml2", NormDays.None, 2L)
        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual, carbs)
            mealListsFlow.value = listOf(
                MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус")),
                MealList("ml2", "Два обеда", listOf("Завтрак", "Второй обед", "Ужин", "Перекус")),
            )
            setDay(
                dayWith(
                    yesterday,
                    listOf(entry("y1", yesterday, "Завтрак", "Каша", grams(200), 1000, 100, 50, 100)),
                ),
            )
        }
        val h = Harness(food)
        try {
            h.waitForText("Приём пищи")
            h.waitForDesc("Тип дня: Обычная, изменить")
            h.clickDesc("Предыдущий день")
            h.waitForText("Вчера")
            h.waitForTextContaining("200\u00A0ккал")
            h.waitForDesc("Тип дня: Обычная, изменить")
            h.clickDesc("Тип дня: Обычная, изменить")
            h.waitForText("Вчера")
            h.waitForTextContaining("2\u00A0110\u00A0ккал, останется 1\u00A0910, по расписанию")
            h.clickClickableContaining("Высокие углеводы")
            h.clock.settle(h.scene)
            h.clickText("Готово")
            h.waitUntil { food.flowFor(yesterday).value.choice == DayChoice.Norm("n2") }
            assertEquals(listOf("choice:$yesterday:n2"), food.calls)
            assertNull(food.flowFor(today).value.choice)
            h.waitForDesc("Тип дня: Высокие углеводы, изменить")
        } finally {
            h.close()
        }
    }

    @Test
    fun daySheetChangesMealListAndKeepsRecordedMeals(): Unit = withLocale(ru) {
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val usualList = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val twoLunches = MealList("ml2", "Два обеда", listOf("Завтрак", "Второй обед", "Ужин"))
        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual)
            mealListsFlow.value = listOf(usualList, twoLunches)
            setDay(
                dayWith(
                    today,
                    listOf(entry("s1", today, "Перекус", "Яблоко", grams(200), 500, 5, 2, 120)),
                ),
            )
        }
        val h = Harness(food)
        try {
            h.waitForText("Перекус", prefix = true)
            h.clickDesc("Тип дня: Обычная, изменить")
            h.waitForText("Обычный")
            h.waitForText("Два обеда")
            h.clickText("Два обеда")
            h.clock.settle(h.scene)
            h.clickText("Готово")
            h.waitUntil { food.flowFor(today).value.meals == twoLunches.meals }
            h.waitForText("Второй обед", prefix = true)
            h.waitForText("Перекус", prefix = true)
            assertEquals(
                listOf("meals:" + twoLunches.meals.joinToString("|")),
                food.calls.filter { it.startsWith("choice:") || it.startsWith("meals:") },
            )

            // Opening and closing the sheet changes nothing.
            h.clickDesc("Тип дня: Обычная, изменить")
            h.waitForText("Два обеда")
            h.clock.settle(h.scene)
            h.clickText("Готово")
            h.waitUntil { h.state.daySheet == null }
            assertEquals(
                listOf("meals:" + twoLunches.meals.joinToString("|")),
                food.calls.filter { it.startsWith("choice:") || it.startsWith("meals:") },
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun trainingRuleFollowsTheDayAfterMidnight(): Unit = withLocale(ru) {
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val training = Norm(
            "n2",
            "Тренировочная",
            0xFFC61A,
            Macros(160, 60, 300),
            "ml1",
            NormDays.ByTraining(training = true, rest = false),
            2L,
        )
        val program = Program(
            id = "p1",
            name = "Ноги",
            color = ProgramColor.MAIN.first(),
            schedule = Schedule(Repeat.EveryDays(2)),
            items = emptyList(),
            lastWorkout = null,
            skippedDays = emptySet(),
        )
        val day1 = LocalDate(2026, 12, 24)
        val day2 = LocalDate(2026, 12, 25)
        var currentToday = day1
        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual, training)
            mealListsFlow.value = listOf(
                MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус")),
            )
            programsFlow.value = listOf(program)
            trainingDaysFactory = {
                flow {
                    emit(trainingDaysRule(currentToday, programsFlow.value, emptyList()))
                }
            }
        }
        val h = Harness(food, initialToday = day1)
        try {
            h.waitForDesc("Тип дня: Тренировочная, изменить")
            currentToday = day2
            h.todayState.value = day2
            h.clock.settle(h.scene)
            // After midnight the rule is collected again for the new day.
            h.waitForDesc("Тип дня: Тренировочная, изменить")
        } finally {
            h.close()
        }
    }

    @Test
    fun trainingProgramIsRemovedAndReturnedAndNormFollows(): Unit = withLocale(ru) {
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val training = Norm(
            "n2",
            "Тренировочная",
            0xFFC61A,
            Macros(160, 60, 300),
            "ml1",
            NormDays.ByTraining(training = true, rest = false),
            2L,
        )
        val program = Program(
            id = "p1",
            name = "Ноги",
            color = ProgramColor.MAIN.first(),
            schedule = Schedule(Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to null))),
            items = emptyList(),
            lastWorkout = null,
            skippedDays = emptySet(),
        )
        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual, training)
            mealListsFlow.value = listOf(
                MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус")),
            )
            programsFlow.value = listOf(program)
            trainingDaysFlow.value = trainingDaysRule(today, listOf(program), emptyList())
        }
        val actions = FakeDiaryProgramActions(food, today)
        val h = Harness(food, programActions = actions)
        try {
            h.waitForText("Приём пищи")
            h.waitForDesc("Тип дня: Тренировочная, изменить")
            h.clickDesc("Тип дня: Тренировочная, изменить")
            h.waitForText("Тренировка по плану")
            h.waitForText("Ноги, поэтому такая норма")
            h.waitForTextContaining("по расписанию")
            h.waitForText("Убрать")
            val trainingRow = h.scene.nodes().first {
                SemanticsProperties.Selected in it.config &&
                    it.text().contains("Тренировочная") && visible(it)
            }
            assertEquals(true, trainingRow.config[SemanticsProperties.Selected])

            h.clickText("Убрать")
            h.waitUntil { actions.calls == listOf("skip:p1:$today") }
            h.waitForText("Тренировка убрана из плана")
            h.waitForText("Ноги")
            h.waitForText("Вернуть")
            h.waitForTextContaining("Обычная")
            h.clock.settle(h.scene)
            val usualRow = h.scene.nodes().first {
                SemanticsProperties.Selected in it.config &&
                    it.text().contains("Обычная") && visible(it)
            }
            assertEquals(true, usualRow.config[SemanticsProperties.Selected])

            h.clickText("Вернуть")
            h.waitUntil { actions.calls.size == 2 }
            h.waitForText("Тренировка по плану")
            h.waitForText("Убрать")
            h.clock.settle(h.scene)
            val backToTraining = h.scene.nodes().first {
                SemanticsProperties.Selected in it.config &&
                    it.text().contains("Тренировочная") && visible(it)
            }
            assertEquals(true, backToTraining.config[SemanticsProperties.Selected])
            assertEquals(listOf("skip:p1:$today", "restore:p1:$today"), actions.calls)

            h.clickText("Готово")
            h.waitUntil { h.state.daySheet == null }
            h.waitForDesc("Тип дня: Тренировочная, изменить")
        } finally {
            h.close()
        }
    }

    @Test
    fun daySheetRetryDoesNotRepeatTheFirstWrite(): Unit = withLocale(ru) {
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val carbs = Norm("n2", "Высокие углеводы", 0xFFC61A, Macros(140, 55, 320), "ml2", NormDays.None, 2L)
        val usualList = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val twoLunches = MealList("ml2", "Два обеда", listOf("Завтрак", "Второй обед", "Ужин"))
        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual, carbs)
            mealListsFlow.value = listOf(usualList, twoLunches)
        }
        val h = Harness(food)
        try {
            h.waitForText("Приём пищи")
            h.waitForDesc("Тип дня: Обычная, изменить")
            h.clickDesc("Тип дня: Обычная, изменить")
            h.clickClickableContaining("Высокие углеводы")
            h.clickText("Обычный")
            food.failDayMealsNext = true
            h.clickText("Готово")
            h.waitUntil { h.messages.any { it == "Не удалось сохранить изменения" } }
            h.waitUntil { !h.state.saving }
            assertEquals(DayChoice.Norm("n2"), food.flowFor(today).value.choice)
            assertEquals(DayChoice.Norm("n2"), h.state.daySheet?.choice)
            assertEquals(usualList.meals, h.state.daySheet?.meals)
            assertEquals(1, food.calls.count { it == "choice:$today:n2" })
            assertEquals(1, food.calls.count { it.startsWith("meals:") })

            h.clock.settle(h.scene)
            h.clickText("Готово")
            h.waitUntil { h.state.daySheet == null }
            h.waitUntil { food.flowFor(today).value.meals == usualList.meals }
            assertEquals(1, food.calls.count { it == "choice:$today:n2" })
            assertEquals(2, food.calls.count { it.startsWith("meals:") })
            h.waitForDesc("Тип дня: Высокие углеводы, изменить")
        } finally {
            h.close()
        }
    }

    @Test
    fun daySheetDraftSurvivesRestoreAndWritesOnDone(): Unit = withLocale(ru) {
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val carbs = Norm("n2", "Высокие углеводы", 0xFFC61A, Macros(140, 55, 320), "ml2", NormDays.None, 2L)
        val usualList = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val twoLunches = MealList("ml2", "Два обеда", listOf("Завтрак", "Второй обед", "Ужин"))
        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual, carbs)
            mealListsFlow.value = listOf(usualList, twoLunches)
        }
        val state = FoodState().apply {
            openDaySheet(today, choice = null, meals = null, listId = "ml1")
            selectDaySheetChoice(DayChoice.Norm("n2"))
            selectDaySheetMeals("ml1", usualList.meals)
        }
        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        assertEquals(DayChoice.Norm("n2"), restored.daySheet?.choice)
        assertEquals(usualList.meals, restored.daySheet?.meals)

        val h = Harness(food, restored)
        try {
            h.waitForText("Сегодня")
            h.waitForTextContaining("Высокие углеводы")
            h.clock.settle(h.scene)
            val carbsRow = h.scene.nodes().first {
                SemanticsProperties.Selected in it.config &&
                    it.text().contains("Высокие углеводы") && visible(it)
            }
            assertEquals(true, carbsRow.config[SemanticsProperties.Selected])
            h.clickText("Готово")
            h.waitUntil { restored.daySheet == null }
            h.waitUntil { food.flowFor(today).value.choice == DayChoice.Norm("n2") }
            assertEquals(usualList.meals, food.flowFor(today).value.meals)
            assertEquals(
                listOf("choice:$today:n2", "meals:" + usualList.meals.joinToString("|")),
                food.calls.filter { it.startsWith("choice:") || it.startsWith("meals:") },
            )
        } finally {
            h.close()
        }

        // Close discards the draft without a write.
        val discarding = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual, carbs)
            mealListsFlow.value = listOf(usualList, twoLunches)
        }
        val h2 = Harness(discarding)
        try {
            h2.waitForText("Приём пищи")
            h2.waitForDesc("Тип дня: Обычная, изменить")
            h2.clickDesc("Тип дня: Обычная, изменить")
            h2.clickClickableContaining("Высокие углеводы")
            h2.clock.settle(h2.scene)
            h2.clock.click(h2.scene, 10f, 10f)
            h2.clock.settle(h2.scene)
            h2.waitUntil { h2.state.daySheet == null }
            assertTrue(discarding.calls.isEmpty())
            h2.waitForDesc("Тип дня: Обычная, изменить")
        } finally {
            h2.close()
        }
    }

    @Test
    fun daySheetPastDayWithSavedNormTapsAndWrites(): Unit = withLocale(ru) {
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val usualList = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual)
            mealListsFlow.value = listOf(usualList)
            setDay(FoodDay(yesterday, emptyList(), null, null, emptyList(), SavedDay.NoNorm))
        }
        val h = Harness(food)
        try {
            h.waitForText("Приём пищи")
            h.clickDesc("Предыдущий день")
            h.waitForText("Вчера")
            h.waitForDesc("Тип дня: Без нормы, изменить")
            h.clickDesc("Тип дня: Без нормы, изменить")
            h.waitForTextContaining("Без нормы")
            h.waitForTextContaining("Только сколько съедено")
            h.waitForTextContaining("2\u00A0110\u00A0ккал, останется 2\u00A0110")
            h.clock.settle(h.scene)
            assertTrue(
                h.scene.nodes().none { node ->
                    node.text().contains("по расписанию") && visible(node)
                },
            )
            val noneRow = h.scene.nodes().first {
                SemanticsProperties.Selected in it.config &&
                    it.text().contains("Без нормы") && visible(it)
            }
            assertEquals(true, noneRow.config[SemanticsProperties.Selected])

            h.clickClickableContaining("Обычная")
            h.clock.settle(h.scene)
            h.clickText("Готово")
            h.waitUntil { food.flowFor(yesterday).value.choice == DayChoice.Norm("n1") }
            h.waitUntil { h.state.daySheet == null }
            assertEquals(listOf("choice:$yesterday:n1"), food.calls)
        } finally {
            h.close()
        }

        // An unmatched saved norm is an extra selected row, and closing without a tap writes nothing.
        val saved = SavedNorm("Своя", 0x123456, Macros(100, 50, 100))
        val food2 = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual)
            mealListsFlow.value = listOf(usualList)
            setDay(FoodDay(yesterday, emptyList(), null, null, emptyList(), SavedDay.WithNorm(saved)))
        }
        val h2 = Harness(food2)
        try {
            h2.waitForText("Приём пищи")
            h2.clickDesc("Предыдущий день")
            h2.waitForText("Вчера")
            h2.waitForDesc("Тип дня: Своя, изменить")
            h2.clickDesc("Тип дня: Своя, изменить")
            h2.waitForTextContaining("Своя")
            h2.waitForTextContaining("1\u00A0250\u00A0ккал, останется 1\u00A0250")
            h2.clock.settle(h2.scene)
            assertTrue(
                h2.scene.nodes().none { node ->
                    node.text().contains("по расписанию") && visible(node)
                },
            )
            val savedRow = h2.scene.nodes().first {
                SemanticsProperties.Selected in it.config &&
                    it.text().contains("Своя") && visible(it)
            }
            assertEquals(true, savedRow.config[SemanticsProperties.Selected])
            h2.clickText("Готово")
            h2.waitUntil { h2.state.daySheet == null }
            assertTrue(food2.calls.isEmpty())
        } finally {
            h2.close()
        }
    }

    @Test
    fun daySheetPastSavedRowTapsWorkForSameNormAndSavedRowResets(): Unit = withLocale(ru) {
        val usualList = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val oldSaved = SavedNorm("Обычная", 0x1F3FD6, Macros(140, 70, 230))
        val changed = Norm("n1", "Обычная", 0x1F3FD6, Macros(150, 70, 230), "ml1", NormDays.EveryDay, 1L)
        fun pastDay() = FoodDay(
            day = yesterday,
            entries = emptyList(),
            choice = DayChoice.Norm("n1"),
            meals = null,
            skippedMeals = emptyList(),
            saved = SavedDay.WithNorm(oldSaved),
        )

        // A tap on the current norm row, even equal to the original choice, writes.
        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(changed)
            mealListsFlow.value = listOf(usualList)
            setDay(pastDay())
        }
        val h = Harness(food)
        try {
            h.waitForText("Приём пищи")
            h.clickDesc("Предыдущий день")
            h.waitForText("Вчера")
            h.waitForDesc("Тип дня: Обычная, изменить")
            h.clickDesc("Тип дня: Обычная, изменить")
            h.waitForTextContaining("2\u00A0110")
            h.waitForTextContaining("2\u00A0150")
            h.clock.settle(h.scene)
            val savedRow = h.scene.nodes().first {
                SemanticsProperties.Selected in it.config &&
                    it.text().contains("2\u00A0110") && visible(it)
            }
            assertEquals(true, savedRow.config[SemanticsProperties.Selected])
            h.clickClickableContaining("2\u00A0150")
            h.clock.settle(h.scene)
            assertEquals(DayChoice.Norm("n1"), h.state.daySheet?.choice)
            assertEquals(true, h.state.daySheet?.choiceTouched)
            h.clickText("Готово")
            h.waitUntil { h.state.daySheet == null }
            assertEquals(listOf("choice:$yesterday:n1"), food.calls)
        } finally {
            h.close()
        }

        // Tapping another row and then the saved row returns to the untouched state.
        val food2 = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(changed)
            mealListsFlow.value = listOf(usualList)
            setDay(pastDay())
        }
        val h2 = Harness(food2)
        try {
            h2.waitForText("Приём пищи")
            h2.clickDesc("Предыдущий день")
            h2.waitForText("Вчера")
            h2.waitForDesc("Тип дня: Обычная, изменить")
            h2.clickDesc("Тип дня: Обычная, изменить")
            h2.waitForTextContaining("2\u00A0110")
            h2.clock.settle(h2.scene)
            h2.clickClickableContaining("Без нормы")
            h2.clock.settle(h2.scene)
            assertEquals(DayChoice.WithoutNorm, h2.state.daySheet?.choice)
            assertEquals(true, h2.state.daySheet?.choiceTouched)
            h2.clickClickableContaining("2\u00A0110")
            h2.clock.settle(h2.scene)
            assertEquals(DayChoice.Norm("n1"), h2.state.daySheet?.choice)
            assertEquals(false, h2.state.daySheet?.choiceTouched)
            h2.clickText("Готово")
            h2.waitUntil { h2.state.daySheet == null }
            assertTrue(food2.calls.isEmpty())
            h2.waitForDesc("Тип дня: Обычная, изменить")
        } finally {
            h2.close()
        }
    }

    @Test
    fun daySheetMealChipFollowsChosenNormAndDoneWritesOnlyChoice(): Unit = withLocale(ru) {
        val usual = Norm("n1", "Обычная", 0x1F3FD6, Macros(140, 70, 230), "ml1", NormDays.EveryDay, 1L)
        val carbs = Norm("n2", "Высокие углеводы", 0xFFC61A, Macros(140, 55, 320), "ml2", NormDays.None, 2L)
        val usualList = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val twoLunches = MealList("ml2", "Два обеда", listOf("Завтрак", "Обед", "Второй обед", "Ужин"))
        val food = FakeDiary().apply {
            modeFlow.value = FoodMode.NORM
            normsFlow.value = listOf(usual, carbs)
            mealListsFlow.value = listOf(usualList, twoLunches)
        }
        val h = Harness(food)
        try {
            h.waitForText("Приём пищи")
            h.clickDesc("Тип дня: Обычная, изменить")
            h.waitForText("Обычный")
            h.waitForText("Два обеда")
            h.clock.settle(h.scene)
            assertEquals(
                true,
                h.scene.nodes().first { it.text() == "Обычный" && visible(it) }
                    .config[SemanticsProperties.Selected],
            )
            assertEquals(
                false,
                h.scene.nodes().first { it.text() == "Два обеда" && visible(it) }
                    .config[SemanticsProperties.Selected],
            )

            h.clickClickableContaining("Высокие углеводы")
            h.clock.settle(h.scene)
            assertEquals(
                false,
                h.scene.nodes().first { it.text() == "Обычный" && visible(it) }
                    .config[SemanticsProperties.Selected],
            )
            assertEquals(
                true,
                h.scene.nodes().first { it.text() == "Два обеда" && visible(it) }
                    .config[SemanticsProperties.Selected],
            )

            // Another chip stores its meals; the norm's own list follows the norm again.
            h.clickText("Обычный")
            h.clock.settle(h.scene)
            assertEquals(usualList.meals, h.state.daySheet?.meals)
            assertEquals(
                true,
                h.scene.nodes().first { it.text() == "Обычный" && visible(it) }
                    .config[SemanticsProperties.Selected],
            )
            h.clickText("Два обеда")
            h.clock.settle(h.scene)
            assertNull(h.state.daySheet?.meals)
            assertEquals(
                true,
                h.scene.nodes().first { it.text() == "Два обеда" && visible(it) }
                    .config[SemanticsProperties.Selected],
            )

            h.clickText("Готово")
            h.waitUntil { food.flowFor(today).value.choice == DayChoice.Norm("n2") }
            h.waitUntil { h.state.daySheet == null }
            assertEquals(listOf("choice:$today:n2"), food.calls)
        } finally {
            h.close()
        }
    }
}

private fun choiceCode(choice: DayChoice?): String = when (choice) {
    null -> "none"
    DayChoice.WithoutNorm -> "without"
    is DayChoice.Norm -> choice.id
}

private object NoDiaryProgramActions : ProgramActions {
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
