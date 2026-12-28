package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnit
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.FoodToLog
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodAddAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)

    private val usualNorm = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )
    private val usualMealList = MealList("ml1", "Main", listOf("Завтрак", "Обед", "Ужин", "Перекус"))

    private fun grams(value: Int): Int = value * 10

    private fun entry(
        id: String,
        day: LocalDate,
        meal: String,
        name: String,
        state: String? = null,
        amount: Int = grams(100),
        kcalTenths: Int = 1000,
        proteinTenths: Int? = 100,
        fatTenths: Int? = 50,
        carbsTenths: Int? = 100,
        position: Int = 0,
        foodRef: String? = null,
        unit: FoodUnitKind? = null,
    ): FoodLogEntry = FoodLogEntry(
        id = id,
        day = day,
        meal = meal,
        position = position,
        foodRef = foodRef,
        name = name,
        state = state,
        amount = amount,
        nutrients = Nutrients(kcalTenths, proteinTenths, fatTenths, carbsTenths),
        totals = null,
        createdAt = 0L,
        unit = unit,
    )

    private fun dayWith(date: LocalDate, entries: List<FoodLogEntry>): FoodDay = FoodDay(
        day = date,
        entries = entries,
        choice = null,
        meals = null,
        skippedMeals = emptyList(),
        saved = null,
    )

    private class FakeAdd {
        val modeFlow = MutableStateFlow<FoodMode?>(FoodMode.NORM)
        val plainMealsFlow = MutableStateFlow(listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val normsFlow = MutableStateFlow(listOf<Norm>())
        val mealListsFlow = MutableStateFlow(listOf<MealList>())
        val productsFlow = MutableStateFlow(emptyList<OwnProduct>())
        val dishesFlow = MutableStateFlow(emptyList<Dish>())
        val historyFlow = MutableStateFlow(emptyList<UsedFood>())
        private val dayFlows = mutableMapOf<LocalDate, MutableStateFlow<FoodDay>>()
        val previous = mutableMapOf<LocalDate, LocalDate?>()
        val calls = mutableListOf<String>()
        var failNext = false
        private var nextId = 1

        private fun emptyDay(day: LocalDate) = FoodDay(day, emptyList(), null, null, emptyList(), null)

        fun flowFor(day: LocalDate): MutableStateFlow<FoodDay> =
            dayFlows.getOrPut(day) { MutableStateFlow(emptyDay(day)) }

        fun setDay(data: FoodDay) {
            flowFor(data.day).value = data
        }

        private fun maybeFail() {
            if (failNext) {
                failNext = false
                throw IllegalStateException("Write failed")
            }
        }

        val source = FoodSource(
            products = productsFlow,
            dishes = dishesFlow,
            history = { historyFlow },
            day = { day -> flowFor(day) },
            previousDay = { day -> previous[day] },
            addItem = { day, meal, item: FoodToLog ->
                calls += "add:$meal:${item.foodRef}:${item.amount}:${item.name}:${item.state}" +
                    (item.unit?.let { ":$it" } ?: "")
                maybeFail()
                val current = flowFor(day).value
                val created = FoodLogEntry(
                    id = "e${nextId++}",
                    day = day,
                    meal = meal,
                    position = (current.entries.maxOfOrNull { it.position } ?: -1) + 1,
                    foodRef = item.foodRef,
                    name = item.name,
                    state = item.state,
                    amount = item.amount,
                    nutrients = item.nutrients,
                    totals = null,
                    createdAt = 1L,
                    unit = item.unit,
                    unitAmount = item.unitAmount,
                    unitWeighted = item.unitWeighted,
                )
                flowFor(day).value = current.copy(entries = current.entries + created)
                created.id
            },
            addNumbers = { day, meal, totals, name ->
                calls += "numbers:$meal:${totals.kcal}:${totals.protein}:${totals.fat}:${totals.carbs}:$name"
                maybeFail()
                val current = flowFor(day).value
                val created = FoodLogEntry(
                    id = "n${nextId++}",
                    day = day,
                    meal = meal,
                    position = (current.entries.maxOfOrNull { it.position } ?: -1) + 1,
                    foodRef = null,
                    name = name,
                    state = null,
                    amount = null,
                    nutrients = null,
                    totals = totals,
                    createdAt = 1L,
                )
                flowFor(day).value = current.copy(entries = current.entries + created)
                created.id
            },
            updateAmount = { id, amount, unit ->
                calls += "update:$id:$amount:${unit ?: FoodUnitKind.GRAM}"
                maybeFail()
                var result: FoodLogEntry? = null
                for (flow in dayFlows.values.toList()) {
                    val current = flow.value
                    val hit = current.entries.firstOrNull { it.id == id }
                    if (hit != null) {
                        val savedUnit = unit?.takeIf { it != FoodUnitKind.GRAM }
                        val updated = hit.copy(amount = amount, unit = savedUnit)
                        flow.value = current.copy(entries = current.entries.map { if (it.id == id) updated else it })
                        result = updated
                        break
                    }
                }
                result ?: error("Entry $id was not found")
            },
            remove = { id ->
                calls += "remove:$id"
                maybeFail()
                var result: FoodLogEntry? = null
                for (flow in dayFlows.values.toList()) {
                    val current = flow.value
                    val hit = current.entries.firstOrNull { it.id == id }
                    if (hit != null) {
                        flow.value = current.copy(entries = current.entries.filterNot { it.id == id })
                        result = hit
                        break
                    }
                }
                result ?: error("Entry $id was not found")
            },
            copyMeal = { fromDay, fromMeal, toDay, toMeal ->
                calls += "copy:$fromDay:$fromMeal:$toDay:$toMeal"
                maybeFail()
                val matching = flowFor(fromDay).value.entries
                    .filter { it.meal.trim().equals(fromMeal.trim(), ignoreCase = true) }
                    .sortedBy { it.position }
                val current = flowFor(toDay).value
                val base = (current.entries.maxOfOrNull { it.position } ?: -1) + 1
                val created = matching.mapIndexed { index, item ->
                    item.copy(id = "c${nextId++}", day = toDay, meal = toMeal, position = base + index)
                }
                flowFor(toDay).value = current.copy(entries = current.entries + created)
                created.map { it.id }
            },
            updateDish = { dish, recalc, _ ->
                calls += "updateDish:${dish.id}:${recalc.name}:${dish.name}"
                maybeFail()
                dishesFlow.value = dishesFlow.value.map {
                    if (it.id == dish.id) dish.copy(archived = it.archived) else it
                }
            },
            mode = modeFlow,
            plainMeals = plainMealsFlow,
            norms = normsFlow,
            mealLists = mealListsFlow,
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

    private inner class Harness(
        val food: FakeAdd = FakeAdd(),
        val state: FoodState = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Завтрак") },
        width: Int = 390,
        height: Int = 1700,
    ) {
        val clock = Clock()
        private var lastEventTime = 0L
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
                    onCalendar = {},
                )
            }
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

        fun hasText(text: String): Boolean =
            scene.nodes().any { it.text() == text && visible(it) }

        fun hasTextContaining(text: String): Boolean =
            scene.nodes().any { it.text().contains(text) && visible(it) }

        fun waitForText(text: String) = waitUntil { hasText(text) }

        fun waitForTextContaining(text: String) = waitUntil { hasTextContaining(text) }

        fun waitForDesc(description: String) = waitUntil {
            scene.nodes().any { it.description() == description && visible(it) }
        }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String) {
            waitForText(text)
            clock.settle(scene)
            clickNode(scene.nodeByText(text))
            clock.settle(scene)
        }

        fun clickClickableContaining(text: String) {
            waitUntil {
                scene.nodes().any {
                    it.text().contains(text) &&
                        SemanticsActions.OnClick in it.config &&
                        visible(it)
                }
            }
            clock.settle(scene)
            val node = scene.nodes().first {
                it.text().contains(text) &&
                    SemanticsActions.OnClick in it.config &&
                    visible(it)
            }
            clickNode(node)
            clock.settle(scene)
        }

        fun clickDesc(description: String) {
            waitForDesc(description)
            clock.settle(scene)
            clickNode(scene.nodeByDescription(description))
            clock.settle(scene)
        }

        fun setField(description: String, text: String) {
            waitForDesc(description)
            val node = scene.nodeByDescription(description)
            val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
            assertTrue(result == true, "Could not set the field '$description'")
            clock.settle(scene)
        }

        fun fieldText(description: String): String =
            scene.nodeByDescription(description).config[SemanticsProperties.EditableText].text

        fun selection(description: String): TextRange {
            val node = scene.nodeByDescription(description)
            return node.config[SemanticsProperties.TextSelectionRange]
        }

        fun insertTextAtCursor(description: String, text: String) {
            val node = scene.nodeByDescription(description)
            val action = node.config[SemanticsActions.InsertTextAtCursor]
            assertTrue(action.action!!.invoke(AnnotatedString(text)) == true)
            clock.settle(scene)
        }

        fun tapLater(description: String) {
            val center = scene.nodeByDescription(description).boundsInRoot.center
            val later = maxOf(System.currentTimeMillis(), lastEventTime) + 2000
            scene.sendPointerEvent(PointerEventType.Press, center, timeMillis = later)
            clock.render(scene)
            scene.sendPointerEvent(PointerEventType.Release, center, timeMillis = later + 50)
            lastEventTime = later + 50
            clock.render(scene)
            clock.settle(scene)
        }
    }

    private fun visible(node: SemanticsNode): Boolean =
        node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f

    @Test
    fun plusAddsUsualAmountAndCheckRemovesIt(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val h = Harness(food)
        try {
            h.waitForTextContaining("Яйцо варёное")
            h.waitForTextContaining("50\u00A0г, 78\u00A0ккал, Б\u00A06 Ж\u00A05 У\u00A01")
            h.clickDesc("Яйцо варёное: добавить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(
                listOf("add:Завтрак:egg-boiled:500:Яйцо:варёное"),
                food.calls,
            )
            h.waitForDesc("Яйцо варёное: убрать")
            h.waitForText("Уже записано")
            h.waitForText("Готово, 78\u00A0ккал")

            h.clickDesc("Яйцо варёное: убрать")
            h.waitUntil { food.calls.size == 2 }
            assertEquals("remove:e1", food.calls.last())
            h.waitForDesc("Яйцо варёное: добавить")
            h.waitForText("Готово")
        } finally {
            h.close()
        }
    }

    @Test
    fun amountSheetTypesCommaAndChangesUnits(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val h = Harness(food)
        try {
            h.waitForTextContaining("Яйцо варёное")
            h.clickClickableContaining("Яйцо варёное")
            h.waitForDesc("Количество")
            // An egg opens in grams with the weight of one egg.
            assertEquals("50", h.fieldText("Количество"))
            h.waitForText("50\u00A0г")
            h.waitForText("шт, 50\u00A0г")

            h.clickText("шт, 50\u00A0г")
            h.waitUntil { h.fieldText("Количество") == "1" }
            h.waitForText("шт, это 50\u00A0г")
            h.clickText("г")
            h.waitUntil { h.fieldText("Количество") == "50" }

            h.clickText("шт, 50\u00A0г")
            h.waitUntil { h.fieldText("Количество") == "1" }
            h.setField("Количество", "2,5")
            h.waitForText("шт, это 125\u00A0г")
            h.clickText("Добавить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(
                listOf("add:Завтрак:egg-boiled:1250:Яйцо:варёное:PIECE"),
                food.calls,
            )
            h.waitUntil { !h.scene.nodes().any { it.description() == "Количество" && visible(it) } }
        } finally {
            h.close()
        }
    }

    @Test
    fun numberFieldTapSelectsWholeValueAndTypingReplacesIt(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val h = Harness(food)
        try {
            h.waitForTextContaining("Яйцо варёное")
            h.clickClickableContaining("Яйцо варёное")
            h.waitForDesc("Количество")
            h.setField("Количество", "100")
            assertEquals("100", h.fieldText("Количество"))

            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByDescription("Количество"))
            h.clock.settle(h.scene)
            assertEquals(TextRange(0, 3), h.selection("Количество"))

            // The first typed digit replaces the selected number.
            h.insertTextAtCursor("Количество", "5")
            assertEquals("5", h.fieldText("Количество"))
            assertEquals("5", h.state.amount?.countText)

            // A second tap while focused puts the cursor and removes the selection.
            h.tapLater("Количество")
            assertTrue(h.selection("Количество").collapsed)

            // The plus button after typing works on the typed value.
            h.clickDesc("Больше")
            h.waitUntil { h.fieldText("Количество") == "15" }
            assertEquals("15", h.state.amount?.countText)

            // A removed letter does not appear.
            h.insertTextAtCursor("Количество", "a")
            assertEquals("15", h.fieldText("Количество"))

            // A unit chip changes the text from outside; 15 g is not a half piece, so it gives 1.
            h.clickText("шт, 50\u00A0г")
            h.waitUntil { h.fieldText("Количество") == "1" }
            assertEquals("1", h.state.amount?.countText)
        } finally {
            h.close()
        }
    }

    @Test
    fun recordedFoodAmountIsChangedAndRemovedInSheet(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        food.setDay(
            dayWith(
                today,
                listOf(
                    entry(
                        "e1", today, "Завтрак", "Яйцо", "варёное",
                        amount = grams(100), kcalTenths = 1550, proteinTenths = 126,
                        fatTenths = 106, carbsTenths = 11, foodRef = "egg-boiled",
                    ),
                ),
            ),
        )
        val h = Harness(food)
        try {
            h.waitForText("Уже записано")
            h.waitForTextContaining("Яйцо варёное")
            h.waitForTextContaining("100\u00A0г, 155\u00A0ккал")
            h.clickClickableContaining("Яйцо варёное")
            h.waitForDesc("Количество")
            // A recorded entry opens in grams.
            assertEquals("100", h.fieldText("Количество"))
            h.waitForText("100\u00A0г")
            h.clickText("шт, 50\u00A0г")
            h.waitUntil { h.fieldText("Количество") == "2" }
            h.clickText("г")
            h.waitUntil { h.fieldText("Количество") == "100" }
            h.clickDesc("Больше")
            h.waitUntil { h.fieldText("Количество") == "110" }
            h.waitForText("110\u00A0г")
            h.waitForText("Сохранить")
            h.clickText("Сохранить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(listOf("update:e1:1100:GRAM"), food.calls)
            h.waitUntil { !h.scene.nodes().any { it.description() == "Количество" && visible(it) } }
            h.waitForTextContaining("110\u00A0г, 171\u00A0ккал")

            h.clickClickableContaining("Яйцо варёное")
            h.waitForDesc("Количество")
            h.clickText("Убрать")
            h.waitUntil { food.calls.size == 2 }
            assertEquals("remove:e1", food.calls.last())
            h.waitUntil { !h.scene.nodes().any { it.description() == "Количество" && visible(it) } }
            h.waitForTextContaining("50\u00A0г, 78\u00A0ккал, Б\u00A06 Ж\u00A05 У\u00A01")
        } finally {
            h.close()
        }
    }

    @Test
    fun diaryAmountSheetSwitchesSpoonsKeepingTheNumberAndGramsShowTheWeight(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        food.setDay(
            dayWith(
                today,
                listOf(
                    entry(
                        "e1", today, "Завтрак", "Томатная паста",
                        amount = 50, kcalTenths = 820, proteinTenths = 43,
                        fatTenths = 5, carbsTenths = 189, foodRef = "tomato-paste",
                        unit = FoodUnitKind.TEASPOON,
                    ),
                ),
            ),
        )
        val h = Harness(food)
        try {
            h.waitForText("Уже записано")
            h.waitForTextContaining("Томатная паста")
            h.clickClickableContaining("Томатная паста")
            h.waitForDesc("Количество")
            assertEquals("1", h.fieldText("Количество"))
            h.waitForText("ч. л., это 5\u00A0г")

            h.clickText("ст. л., 16\u00A0г")
            h.waitUntil { h.fieldText("Количество") == "1" }
            h.waitForText("ст. л., это 16\u00A0г")
            assertEquals(FoodUnitKind.TABLESPOON, h.state.amount?.unitKind)

            h.clickText("г")
            h.waitUntil { h.fieldText("Количество") == "16" }
            h.waitForText("16\u00A0г")
            assertEquals(FoodUnitKind.GRAM, h.state.amount?.unitKind)

            h.clickText("ч. л., 5\u00A0г")
            h.waitUntil { h.fieldText("Количество") == "1" }
            h.waitForText("ч. л., это 5\u00A0г")
            assertEquals(FoodUnitKind.TEASPOON, h.state.amount?.unitKind)
        } finally {
            h.close()
        }
    }

    @Test
    fun piecesEntryIsShownInDiaryAndKeepsItsUnitNextTime(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val h = Harness(food)
        try {
            h.waitForTextContaining("Часто на завтрак")
            h.setField("Поиск еды", "куриное")
            h.waitForText("Нашлось")
            h.clickClickableContaining("Яйцо куриное")
            h.waitForDesc("Количество")
            // An egg without history opens in grams with the weight of one egg.
            assertEquals("55", h.fieldText("Количество"))
            h.waitForText("шт, 55\u00A0г")
            h.clickText("шт, 55\u00A0г")
            h.waitUntil { h.fieldText("Количество") == "1" }
            h.waitForText("шт, это 55\u00A0г")
            h.setField("Количество", "2")
            h.waitForText("шт, это 110\u00A0г")
            h.clickText("Добавить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(
                listOf("add:Завтрак:egg:1100:Яйцо куриное:null:PIECE"),
                food.calls,
            )
            h.setField("Поиск еды", "")
            h.waitForText("Уже записано")
            h.waitForTextContaining("2\u00A0шт, 110\u00A0г")

            // The diary shows the count and the weight.
            h.state.closeAdd()
            if (!h.state.isMealOpen("Завтрак")) h.state.toggleMealOpen("Завтрак")
            h.clock.settle(h.scene)
            h.waitForTextContaining("2\u00A0шт, 110\u00A0г")

            // The next time the egg opens with pieces and 2.
            food.historyFlow.value = listOf(
                UsedFood("egg", "Завтрак", today, 1100, FoodUnitKind.PIECE),
            )
            h.state.openAdd(today, "Завтрак")
            h.clock.settle(h.scene)
            h.waitForTextContaining("Часто на завтрак")
            h.clickClickableContaining("Яйцо куриное")
            h.waitForDesc("Количество")
            assertEquals(FoodUnitKind.PIECE, h.state.amount?.unitKind)
            assertEquals("2", h.fieldText("Количество"))
            h.waitForText("шт, это 110\u00A0г")
            h.state.closeAmount()
            h.state.closeAdd()
            h.clock.settle(h.scene)

            // The recorded entry opens in pieces and 2 too.
            if (!h.state.isMealOpen("Завтрак")) h.state.toggleMealOpen("Завтрак")
            h.clock.settle(h.scene)
            h.waitForTextContaining("2\u00A0шт, 110\u00A0г")
            h.clickClickableContaining("Яйцо куриное")
            h.waitForDesc("Количество")
            assertEquals(FoodUnitKind.PIECE, h.state.amount?.unitKind)
            assertEquals("2", h.fieldText("Количество"))

            // Switching to grams and saving stores both the amount and the unit.
            h.clickText("г")
            h.waitUntil { h.fieldText("Количество") == "110" }
            h.clickText("Сохранить")
            h.waitUntil { food.calls.size == 2 }
            assertEquals("update:e1:1100:GRAM", food.calls.last())
            assertNull(food.flowFor(today).value.entries.single().unit)
            h.state.closeAdd()
            h.clock.settle(h.scene)

            // The next time the entry opens in grams.
            if (!h.state.isMealOpen("Завтрак")) h.state.toggleMealOpen("Завтрак")
            h.clock.settle(h.scene)
            h.waitForTextContaining("110\u00A0г")
            h.clickClickableContaining("Яйцо куриное")
            h.waitForDesc("Количество")
            assertEquals(FoodUnitKind.GRAM, h.state.amount?.unitKind)
            assertEquals("110", h.fieldText("Количество"))
            h.waitForText("110\u00A0г")
        } finally {
            h.close()
        }
    }

    @Test
    fun repeatCopiesPreviousMeal(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        food.previous[today] = yesterday
        food.setDay(
            dayWith(
                yesterday,
                listOf(
                    entry(
                        "p1", yesterday, "Завтрак", "Овсянка на молоке", "готовая",
                        amount = grams(200), kcalTenths = 1000, proteinTenths = 40,
                        fatTenths = 30, carbsTenths = 130,
                    ),
                    entry(
                        "p2", yesterday, "Завтрак", "Банан",
                        amount = grams(200), kcalTenths = 1150, proteinTenths = 10,
                        fatTenths = 3, carbsTenths = 250, position = 1,
                    ),
                ),
            ),
        )
        val h = Harness(food)
        try {
            h.waitForText("Как вчера, 430\u00A0ккал")
            h.waitForText("Повторить")
            h.clickText("Повторить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(
                listOf("copy:2026-12-23:Завтрак:2026-12-24:Завтрак"),
                food.calls,
            )
            h.waitUntil { !h.hasText("Как вчера, 430\u00A0ккал") }
            h.waitForText("Уже записано")
            h.waitForText("Готово, 430\u00A0ккал")
        } finally {
            h.close()
        }
    }

    @Test
    fun searchFindsAndShowsNothingFound(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Обед") }
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Часто на обед")
            h.setField("Поиск еды", "rice")
            h.waitForText("Нашлось")
            h.waitForTextContaining("Рис белый варёный")
            h.setField("Поиск еды", "щщщ")
            h.waitForText("Ничего не нашлось")
            h.waitForText("Добавить свой продукт «щщщ»")
            h.setField("Поиск еды", "")
            h.waitForText("Часто на обед")
        } finally {
            h.close()
        }
    }

    @Test
    fun diarySearchNothingFoundOffersOwnProductWithTheQuery(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Обед") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.setField("Поиск еды", "кимчи")
            h.waitForText("Ничего не нашлось")
            h.waitForText("Добавить свой продукт «кимчи»")
            h.clickText("Добавить свой продукт «кимчи»")
            h.waitForDesc("Название продукта")
            assertEquals("кимчи", h.fieldText("Название продукта"))
            // The back label is the meal the product is created for.
            h.waitForText("Обед")
            assertEquals(FoodAddTarget(today, "Обед"), state.own.editor?.target)
        } finally {
            h.close()
        }
    }

    @Test
    fun diarySearchWithResultsOffersOwnProductWithTheQuery(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Обед") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.setField("Поиск еды", "томатная паста")
            h.waitForText("Нашлось")
            h.waitForTextContaining("Томатная паста")
            h.waitForText("Добавить свой продукт «томатная паста»")
            h.clickText("Добавить свой продукт «томатная паста»")
            h.waitForDesc("Название продукта")
            assertEquals("томатная паста", h.fieldText("Название продукта"))
        } finally {
            h.close()
        }
    }

    @Test
    fun onlyNumbersAddsTotalsAndUsesDefaultName(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Обед") }
        val h = Harness(food, state)
        try {
            h.waitForText("Только БЖУ")
            h.clickText("Только БЖУ")
            h.waitForDesc("Название")
            h.setField("Название", "Омлет")
            h.setField("Белки", "20")
            h.setField("Жиры", "10")
            h.setField("Углеводы", "30")
            h.waitForText("290\u00A0ккал")
            h.clickText("Добавить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(
                listOf("numbers:Обед:2900:200:100:300:Омлет"),
                food.calls,
            )
            h.waitForText("Уже записано")
            h.waitForTextContaining("290\u00A0ккал, Б\u00A020 Ж\u00A010 У\u00A030")
            h.waitForText("Готово, 290\u00A0ккал")

            h.clickText("Только БЖУ")
            h.waitForDesc("Белки")
            h.setField("Белки", "10")
            h.waitForText("40\u00A0ккал")
            h.clickText("Добавить")
            h.waitUntil { food.calls.size == 2 }
            assertEquals("numbers:Обед:400:100:0:0:Без названия", food.calls.last())
        } finally {
            h.close()
        }
    }

    @Test
    fun dayWithoutNormHasNoNumbersTileAndShowsMacros(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.modeFlow.value = FoodMode.PLAIN
        val h = Harness(food)
        try {
            h.waitForTextContaining("Часто на завтрак")
            assertTrue(h.scene.nodes().none { it.text() == "Только БЖУ" && visible(it) })
            h.waitForTextContaining("50\u00A0г, 78\u00A0ккал, Б\u00A06 Ж\u00A05 У\u00A01")
            h.clickClickableContaining("Яйцо варёное")
            h.waitForDesc("Количество")
            h.waitForText("белки")
            h.waitForText("6,3")
            h.setField("Количество", "100")
            h.waitForText("12,6")
        } finally {
            h.close()
        }
    }

    @Test
    fun restoredOpenSheetWorksAfterRestart(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply {
            openAdd(today, "Завтрак")
            showAmount(
                newAmountSheet(
                    day = today,
                    meal = "Завтрак",
                    ref = "egg-boiled",
                    name = "Яйцо",
                    state = "варёное",
                    nutrients = Nutrients(1550, 126, 106, 11),
                    units = listOf(FoodUnit(FoodUnitKind.PIECE, 500), FoodUnit.GRAM),
                    amount = grams(100),
                    language = "ru",
                ),
            )
            changeAmountText("125")
        }
        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        val h = Harness(food, restored)
        try {
            h.waitForDesc("Количество")
            assertEquals("125", h.fieldText("Количество"))
            h.waitForText("125\u00A0г")
            h.clickText("Добавить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(
                listOf("add:Завтрак:egg-boiled:1250:Яйцо:варёное"),
                food.calls,
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun failedWriteShowsMessageAndKeepsTheSheet(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val h = Harness(food)
        try {
            h.waitForTextContaining("Яйцо варёное")
            h.clickClickableContaining("Яйцо варёное")
            h.waitForDesc("Количество")
            h.setField("Количество", "2,5")
            food.failNext = true
            h.clickText("Добавить")
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Не удалось сохранить изменения", h.messages.last())
            assertTrue(h.scene.nodes().any { it.description() == "Количество" && visible(it) })
            assertEquals("2,5", h.fieldText("Количество"))
            assertEquals(1, food.calls.size)
        } finally {
            h.close()
        }
    }

    @Test
    fun dishWithPartsLogsOnePartAndDiaryShowsIt(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val dish = Dish(
            id = "dish:1",
            name = "Суп",
            totalWeight = 30000,
            parts = listOf(
                DishPart("egg-boiled", "Яйцо варёное", 5000, Nutrients(1550, 126, 106, 11)),
            ),
            servings = 8,
        )
        food.dishesFlow.value = listOf(dish)
        val state = FoodState(screen = FoodScreen.DIARY).apply {
            openAdd(today, "Завтрак")
            changeAddQuery("Суп")
        }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.waitForTextContaining("1\u00A0часть, 375\u00A0г")
            h.clickClickableContaining("Суп")
            h.waitForDesc("Количество")
            assertEquals("1", h.fieldText("Количество"))
            h.waitForText("часть, 375\u00A0г")
            h.waitForText("1 из 8 частей, это 375\u00A0г")
            h.clickText("Добавить")
            h.waitUntil { food.flowFor(today).value.entries.size == 1 }
            val entry = food.flowFor(today).value.entries.single()
            assertEquals(3750, entry.amount)
            assertEquals(FoodUnitKind.PART, entry.unit)
            assertEquals(3750, entry.unitAmount)
            assertTrue(entry.unitWeighted)
            h.waitUntil { !h.scene.nodes().any { it.description() == "Количество" && visible(it) } }
            h.clickClickableContaining("Готово")
            h.waitUntil { h.state.addTarget == null }
            h.clickClickableContaining("Завтрак")
            h.waitForTextContaining("Суп")
            h.waitForTextContaining("1\u00A0часть, 375\u00A0г")
        } finally {
            h.close()
        }
    }

    @Test
    fun dishWithNothingOpensInGramsWithWarningAndQuarterSaves(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val dish = Dish(
            id = "dish:2",
            name = "Салат",
            totalWeight = null,
            parts = listOf(
                DishPart("egg-boiled", "Яйцо варёное", 3000, Nutrients(1550, 126, 106, 11)),
            ),
        )
        food.dishesFlow.value = listOf(dish)
        val state = FoodState(screen = FoodScreen.DIARY).apply {
            openAdd(today, "Завтрак")
            changeAddQuery("Салат")
        }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickClickableContaining("Салат")
            h.waitForDesc("Количество")
            assertEquals("100", h.fieldText("Количество"))
            h.waitForText(
                "Готовый вес не указан, поэтому считаем по весу сырых продуктов. " +
                    "Для супа или каши точнее выбрать долю.",
            )
            h.waitForText("Указать вес или части")
            h.clickText("Четверть")
            h.waitUntil { h.scene.nodes().none { it.description() == "Количество" && visible(it) } }
            h.waitForText("Четверть блюда")
            h.clickText("Добавить")
            h.waitUntil { food.flowFor(today).value.entries.size == 1 }
            val entry = food.flowFor(today).value.entries.single()
            assertEquals(750, entry.amount)
            assertEquals(FoodUnitKind.WHOLE, entry.unit)
            assertEquals(3000, entry.unitAmount)
            h.waitUntil { !h.scene.nodes().any { it.description() == "Количество" && visible(it) } }
            h.clickClickableContaining("Готово")
            h.waitUntil { h.state.addTarget == null }
            h.clickClickableContaining("Завтрак")
            h.waitForTextContaining("Салат")
            h.waitForTextContaining("четверть блюда")
        } finally {
            h.close()
        }
    }

    @Test
    fun dishWarningActionOpensEditorAndRestartsAfterSavingParts(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val dish = Dish(
            id = "dish:2",
            name = "Салат",
            totalWeight = null,
            parts = listOf(
                DishPart("egg-boiled", "Яйцо варёное", 3000, Nutrients(1550, 126, 106, 11)),
            ),
        )
        food.dishesFlow.value = listOf(dish)
        val state = FoodState(screen = FoodScreen.DIARY).apply {
            openAdd(today, "Завтрак")
            changeAddQuery("Салат")
        }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickClickableContaining("Салат")
            h.waitForDesc("Количество")
            h.waitForText("Указать вес или части")
            h.clickText("Указать вес или части")
            h.waitForDesc("Название блюда")
            assertNull(state.amount)
            h.setField("На сколько частей, число", "4")
            h.clickText("Сохранить блюдо")
            h.waitUntil { state.own.editor == null }
            assertEquals(listOf("updateDish:dish:2:NOT:Салат"), food.calls)
            h.waitForTextContaining("1\u00A0часть")
            h.clickClickableContaining("Салат")
            h.waitForDesc("Количество")
            assertEquals("1", h.fieldText("Количество"))
            h.waitForText("1 из 4 частей")
        } finally {
            h.close()
        }
    }

    @Test
    fun brandedRowKeepsItsFullNameOnTheSearchAndAmountSheet(): Unit = withLocale(ru) {
        val food = FakeAdd()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        food.productsFlow.value = listOf(
            OwnProduct(
                id = "own:1",
                name = "Кетчуп",
                nutrients = Nutrients(1010, 10, 1, 274),
                brand = "Heinz",
            ),
        )
        val h = Harness(food)
        try {
            h.waitForDesc("Поиск еды")
            h.setField("Поиск еды", "heinz")
            h.waitForTextContaining("Кетчуп Heinz")
            assertTrue(
                h.scene.nodes().any {
                    it.text().contains("Кетчуп Heinz") &&
                        it.description() == "свой продукт" &&
                        visible(it)
                },
            )
            h.clickClickableContaining("Кетчуп Heinz")
            h.waitForDesc("Количество")
            // The amount sheet title reads the same string and shows the brand thinner.
            h.waitForText("Кетчуп Heinz")
            h.waitUntil {
                h.scene.nodes().count { node ->
                    visible(node) &&
                        node.config.valueOrNull(SemanticsProperties.Text)?.any { annotated ->
                            annotated.text == "Кетчуп Heinz" &&
                                annotated.spanStyles.any { span ->
                                    annotated.text.substring(span.start, span.end) == "Heinz" &&
                                        span.item.color == LightBybbColors.secondaryText &&
                                        span.item.fontWeight == FontWeight.W400
                                }
                        } == true
                } >= 1
            }
        } finally {
            h.close()
        }
    }
}
