package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.EntryCounts
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodLogEntry
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.FoodToLog
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Recalculate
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoodOwnAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)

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

    private val curd = OwnProduct(
        id = "own:1",
        name = "Творог домашний",
        nutrients = Nutrients(1490, 140, 90, 30),
    )

    private val eggDish = Dish(
        id = "dish:1",
        name = "Яйца",
        totalWeight = null,
        parts = listOf(
            DishPart("egg-boiled", "Яйцо варёное", 500, Nutrients(1550, 126, 106, 11)),
        ),
    )

    private inner class FakeOwn {
        val modeFlow = MutableStateFlow<FoodMode?>(FoodMode.NORM)
        val plainMealsFlow = MutableStateFlow(listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val normsFlow = MutableStateFlow(listOf(usualNorm))
        val mealListsFlow = MutableStateFlow(listOf<MealList>())
        val productsFlow = MutableStateFlow(emptyList<OwnProduct>())
        val dishesFlow = MutableStateFlow(emptyList<Dish>())
        val historyFlow = MutableStateFlow(emptyList<UsedFood>())
        private val dayFlows = mutableMapOf<LocalDate, MutableStateFlow<FoodDay>>()
        val calls = mutableListOf<String>()
        var counts = EntryCounts(0, 0, 0)
        var failNext = false
        var failAddNext = false
        var gate: CompletableDeferred<Unit>? = null
        private var nextId = 1

        private fun emptyDay(day: LocalDate) = FoodDay(day, emptyList(), null, null, emptyList(), null)

        fun flowFor(day: LocalDate): MutableStateFlow<FoodDay> =
            dayFlows.getOrPut(day) { MutableStateFlow(emptyDay(day)) }

        private suspend fun gateAndMaybeFail() {
            gate?.await()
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
            previousDay = { _ -> null },
            addItem = { day, meal, item: FoodToLog ->
                calls += "add:$meal:${item.foodRef}:${item.amount}:${item.name}" +
                    (item.unit?.let { ":$it" } ?: "")
                if (failAddNext) {
                    failAddNext = false
                    throw IllegalStateException("Write failed")
                }
                gateAndMaybeFail()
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
            saveProduct = { product ->
                calls += "saveProduct:${product.name}:${product.nutrients.kcal}:" +
                    "${product.nutrients.protein}:${product.nutrients.fat}:${product.nutrients.carbs}"
                gateAndMaybeFail()
                val id = "own:${nextId++}"
                productsFlow.value = productsFlow.value + product.copy(id = id)
                id
            },
            updateProduct = { product, recalc, _ ->
                calls += "updateProduct:${product.id}:${recalc.name}:${product.name}:" +
                    "${product.nutrients.kcal}"
                gateAndMaybeFail()
                productsFlow.value = productsFlow.value.map {
                    if (it.id == product.id) product.copy(archived = it.archived) else it
                }
            },
            archiveProduct = { id ->
                calls += "archiveProduct:$id"
                gateAndMaybeFail()
                productsFlow.value = productsFlow.value.filterNot { it.id == id }
            },
            saveDish = { dish ->
                val parts = dish.parts.joinToString("+") { "${it.foodRef}:${it.amount}" }
                calls += "saveDish:${dish.name}:${dish.totalWeight}:$parts"
                gateAndMaybeFail()
                val id = "dish:${nextId++}"
                dishesFlow.value = dishesFlow.value + dish.copy(id = id)
                id
            },
            updateDish = { dish, recalc, _ ->
                calls += "updateDish:${dish.id}:${recalc.name}:${dish.name}:" +
                    "${dish.totalWeight}"
                gateAndMaybeFail()
                dishesFlow.value = dishesFlow.value.map {
                    if (it.id == dish.id) dish.copy(archived = it.archived) else it
                }
            },
            archiveDish = { id ->
                calls += "archiveDish:$id"
                gateAndMaybeFail()
                dishesFlow.value = dishesFlow.value.filterNot { it.id == id }
            },
            countEntries = { ref, _ ->
                calls += "count:$ref"
                gateAndMaybeFail()
                counts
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
        val food: FakeOwn = FakeOwn(),
        val state: FoodState,
        language: String = "ru",
        config: FakeOwn.() -> Unit = {},
    ) {
        val clock = Clock()
        val messages = mutableListOf<String>()
        val shown = mutableStateOf(true)
        val scene: ImageComposeScene

        init {
            food.config()
            scene = testScene(width = 390, height = 1700, density = Density(1f)) {
                if (shown.value) {
                    BybbTheme(dark = false) {
                        FoodHost(
                            state = state,
                            source = food.source,
                            actions = NoFoodActions,
                            language = language,
                            today = today,
                            onMessage = { messages += it },
                            onCalendar = {},
                        )
                    }
                }
            }
            repeat(3) { clock.render(scene) }
        }

        fun close() = scene.closeFrames()

        fun waitUntil(condition: () -> Boolean) {
            repeat(200) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun hasText(text: String): Boolean =
            scene.nodes().any { it.text() == text && visible(it) }

        fun hasTextContaining(text: String): Boolean =
            scene.nodes().any { it.text().contains(text) && visible(it) }

        fun hasDesc(description: String): Boolean =
            scene.nodes().any { it.description() == description && visible(it) }

        fun waitForText(text: String) = waitUntil { hasText(text) }

        fun waitForTextContaining(text: String) = waitUntil { hasTextContaining(text) }

        fun waitForDesc(description: String) = waitUntil { hasDesc(description) }

        fun waitForNoText(text: String) = waitUntil { !hasText(text) }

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

        /** Opens the collapsible block whose heading starts with [title]. */
        fun openBlock(title: String) = clickClickableContaining(title)

        /** Taps the side chip whose merged node carries exactly this label. */
        fun clickChip(text: String) {
            waitUntil {
                scene.nodes().any {
                    it.text() == text &&
                        SemanticsActions.OnClick in it.config &&
                        visible(it)
                }
            }
            clock.settle(scene)
            val node = scene.nodes().first {
                it.text() == text && SemanticsActions.OnClick in it.config && visible(it)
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

        fun countDesc(description: String): Int =
            scene.nodes().count { it.description() == description && visible(it) }

        fun isFocused(description: String): Boolean =
            scene.nodes().any { node ->
                node.description() == description &&
                    visible(node) &&
                    SemanticsProperties.Focused in node.config &&
                    node.config[SemanticsProperties.Focused]
            }

        fun isDisabled(text: String): Boolean {
            val node = scene.nodes().firstOrNull { it.text() == text && visible(it) }
                ?: error("Node '$text' was not found")
            return SemanticsProperties.Disabled in node.config
        }
    }

    private fun visible(node: SemanticsNode): Boolean =
        node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f

    private fun startMine(food: FakeOwn): FoodState =
        FoodState(screen = FoodScreen.SETTINGS).apply { openMine() }

    @Test
    fun productCreatedFromMealIsSavedAndAddedToThatMeal(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply {
            openAdd(today, "Завтрак")
            changeAddQuery("Творог домашний")
        }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.waitForText("Ничего не нашлось")
            // The query becomes the name of the new product.
            h.clickText("Добавить свой продукт «Творог домашний»")
            h.waitForDesc("Название продукта")
            assertEquals("Творог домашний", h.fieldText("Название продукта"))
            h.waitForText("На 100 г")
            h.setField("Белки, число", "14")
            h.setField("Жиры, число", "9")
            h.setField("Углеводы, число", "3")
            h.waitForText("149\u00A0ккал")
            h.clickText("Сохранить")
            h.waitUntil { food.calls.size == 2 }
            assertEquals(
                listOf(
                    "saveProduct:Творог домашний:1490:140:90:30",
                    "add:Завтрак:own:1:1000:Творог домашний",
                ),
                food.calls,
            )
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Добавлено в Завтрак: Творог домашний, 100\u00A0г", h.messages.last())
            h.waitUntil { state.own.editor == null }
            h.waitForText("Уже записано")
        } finally {
            h.close()
        }
    }

    @Test
    fun productOnDayWithoutNormSwitchesToCaloriesAndSavesKcalOnly(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.modeFlow.value = FoodMode.PLAIN
        food.normsFlow.value = emptyList()
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Завтрак") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Свой продукт")
            h.waitForDesc("Название продукта")
            h.waitForDesc("Белки, число")
            assertFalse(h.hasDesc("Калории, число"))
            h.clickChip("Калории")
            h.waitForDesc("Калории, число")
            assertFalse(h.hasDesc("Белки, число"))
            h.setField("Название продукта", "Кефир")
            h.setField("Калории, число", "51")
            h.waitForText("БЖУ")
            h.clickText("Сохранить")
            h.waitUntil { food.calls.size == 2 }
            assertEquals(
                listOf(
                    "saveProduct:Кефир:510:null:null:null",
                    "add:Завтрак:own:1:1000:Кефир",
                ),
                food.calls,
            )
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Добавлено в Завтрак: Кефир, 100\u00A0г", h.messages.last())
        } finally {
            h.close()
        }
    }

    @Test
    fun chipOpensTheFullFormAndCalculatesCalories(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.modeFlow.value = FoodMode.PLAIN
        food.normsFlow.value = emptyList()
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Завтрак") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Свой продукт")
            h.waitForDesc("Название продукта")
            h.setField("Название продукта", "Кефир")
            h.clickChip("Калории")
            h.waitForDesc("Калории, число")
            h.setField("Калории, число", "51")
            h.clickChip("БЖУ")
            h.waitForDesc("Белки, число")
            assertFalse(h.hasDesc("Калории, число"))
            h.setField("Белки, число", "3")
            h.setField("Жиры, число", "3")
            h.setField("Углеводы, число", "4")
            h.waitForText("На 100 г")
            h.waitForText("55\u00A0ккал")
            h.clickText("Сохранить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(
                listOf("saveProduct:Кефир:550:30:30:40", "add:Завтрак:own:1:1000:Кефир"),
                food.calls,
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun newProductSwitchesBothWaysAndSavesCaloriesOnly(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.modeFlow.value = FoodMode.PLAIN
        food.normsFlow.value = emptyList()
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Завтрак") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Свой продукт")
            h.waitForDesc("Название продукта")
            h.setField("Название продукта", "Кефир")
            h.clickChip("Калории")
            h.waitForDesc("Калории, число")

            h.clickChip("БЖУ")
            h.waitForDesc("Белки, число")
            assertFalse(h.hasDesc("Калории, число"))
            h.setField("Белки, число", "3")
            h.setField("Жиры, число", "3")
            h.setField("Углеводы, число", "4")

            // Back to the calories: the field offers the number calculated from the macros.
            h.clickChip("Калории")
            h.waitForDesc("Калории, число")
            h.waitUntil { h.fieldText("Калории, число") == "55" }
            h.setField("Калории, число", "60")

            h.clickText("Сохранить")
            h.waitUntil { food.calls.size == 2 }
            assertEquals(
                listOf(
                    "saveProduct:Кефир:600:null:null:null",
                    "add:Завтрак:own:1:1000:Кефир",
                ),
                food.calls,
            )
            assertEquals(Nutrients(600), food.productsFlow.value.single().nutrients)
            h.waitUntil { state.own.editor == null }
        } finally {
            h.close()
        }
    }

    @Test
    fun existingProductSwitchesToCaloriesAndSavesThemAlone(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        food.counts = EntryCounts(0, 0, 0)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Продукты")
            h.waitForTextContaining("Творог домашний")
            h.clickClickableContaining("Творог домашний")
            h.waitForDesc("Белки, число")

            h.clickChip("Калории")
            h.waitForDesc("Калории, число")
            // The calories are offered from the macros, rounded as shown.
            h.waitUntil { h.fieldText("Калории, число") == "149" }
            h.setField("Калории, число", "150")

            h.clickText("Сохранить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(
                listOf("count:own:1", "updateProduct:own:1:NOT:Творог домашний:1500"),
                food.calls,
            )
            assertEquals(Nutrients(1500), food.productsFlow.value.single().nutrients)
            h.waitUntil { state.own.editor == null }
        } finally {
            h.close()
        }
    }

    @Test
    fun englishNewProductSwitchesBothWaysAndSavesCaloriesOnly(): Unit = withLocale(Locale.ENGLISH) {
        val food = FakeOwn()
        food.modeFlow.value = FoodMode.PLAIN
        food.normsFlow.value = emptyList()
        food.plainMealsFlow.value = listOf("Breakfast", "Lunch", "Dinner", "Snack")
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Breakfast") }
        val h = Harness(food, state, language = "en")
        try {
            h.waitForDesc("Food search")
            h.clickText("Own product")
            h.waitForDesc("Product name")
            h.setField("Product name", "Milk")
            h.clickChip("Calories")
            h.waitForDesc("Calories, number")

            h.clickChip("P/F/C")
            h.waitForDesc("Protein, number")
            assertFalse(h.hasDesc("Calories, number"))
            h.setField("Protein, number", "3")
            h.setField("Fat, number", "3")
            h.setField("Carbs, number", "4")

            h.clickChip("Calories")
            h.waitForDesc("Calories, number")
            h.waitUntil { h.fieldText("Calories, number") == "55" }
            h.setField("Calories, number", "60")

            h.clickText("Save")
            h.waitUntil { food.calls.size == 2 }
            assertEquals(
                listOf(
                    "saveProduct:Milk:600:null:null:null",
                    "add:Breakfast:own:1:1000:Milk",
                ),
                food.calls,
            )
            assertEquals(Nutrients(600), food.productsFlow.value.single().nutrients)
            h.waitUntil { state.own.editor == null }
        } finally {
            h.close()
        }
    }

    @Test
    fun englishExistingProductSwitchesToCaloriesAndSavesThemAlone(): Unit = withLocale(Locale.ENGLISH) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd.copy(name = "Homemade curd"))
        food.counts = EntryCounts(0, 0, 0)
        val state = startMine(food)
        val h = Harness(food, state, language = "en")
        try {
            h.openBlock("Products")
            h.waitForTextContaining("Homemade curd")
            h.clickClickableContaining("Homemade curd")
            h.waitForDesc("Protein, number")

            h.clickChip("Calories")
            h.waitForDesc("Calories, number")
            h.waitUntil { h.fieldText("Calories, number") == "149" }
            h.setField("Calories, number", "150")

            h.clickText("Save")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(
                listOf("count:own:1", "updateProduct:own:1:NOT:Homemade curd:1500"),
                food.calls,
            )
            assertEquals(Nutrients(1500), food.productsFlow.value.single().nutrients)
            h.waitUntil { state.own.editor == null }
        } finally {
            h.close()
        }
    }

    @Test
    fun newProductOpensOnMacrosFromMealListAndDishSearchAndPlainExistingKeepsCalories(): Unit =
        withLocale(ru) {
            // From a meal of a day without norms.
            val mealFood = FakeOwn()
            mealFood.modeFlow.value = FoodMode.PLAIN
            mealFood.normsFlow.value = emptyList()
            val mealState = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Завтрак") }
            val meal = Harness(mealFood, mealState)
            try {
                meal.waitForDesc("Поиск еды")
                meal.clickText("Свой продукт")
                meal.waitForDesc("Название продукта")
                meal.waitForDesc("Белки, число")
                assertFalse(meal.hasDesc("Калории, число"))
            } finally {
                meal.close()
            }

            // From the list of own products without norms.
            val listFood = FakeOwn()
            listFood.modeFlow.value = FoodMode.PLAIN
            listFood.normsFlow.value = emptyList()
            val list = Harness(listFood, startMine(listFood))
            try {
                list.waitForTextContaining("Здесь будут ваши продукты и блюда.")
                list.clickDesc("Добавить продукт")
                list.waitForDesc("Название продукта")
                list.waitForDesc("Белки, число")
                assertFalse(list.hasDesc("Калории, число"))
            } finally {
                list.close()
            }

            // From the product search of a dish without norms.
            val dishFood = FakeOwn()
            dishFood.modeFlow.value = FoodMode.PLAIN
            dishFood.normsFlow.value = emptyList()
            val dish = Harness(dishFood, startMine(dishFood))
            try {
                dish.waitForTextContaining("Здесь будут ваши продукты и блюда.")
                dish.clickDesc("Добавить блюдо")
                dish.waitForDesc("Название блюда")
                dish.clickText("Продукт")
                dish.waitForDesc("Поиск продукта")
                dish.setField("Поиск продукта", "кимчи")
                dish.waitForText("Добавить свой продукт «кимчи»")
                dish.clickText("Добавить свой продукт «кимчи»")
                dish.waitForDesc("Название продукта")
                dish.waitForDesc("Белки, число")
                assertFalse(dish.hasDesc("Калории, число"))
            } finally {
                dish.close()
            }

            // An existing product saved with calories only keeps the calories side.
            val existingFood = FakeOwn()
            existingFood.modeFlow.value = FoodMode.PLAIN
            existingFood.normsFlow.value = emptyList()
            existingFood.productsFlow.value = listOf(
                OwnProduct(id = "own:2", name = "Кефир", nutrients = Nutrients(510)),
            )
            val existing = Harness(existingFood, startMine(existingFood))
            try {
                existing.openBlock("Продукты")
                existing.waitForTextContaining("Кефир")
                existing.clickClickableContaining("Кефир")
                existing.waitForDesc("Калории, число")
                assertFalse(existing.hasDesc("Белки, число"))
            } finally {
                existing.close()
            }
        }

    @Test
    fun productCreatedFromSettingsIsOnlySaved(): Unit = withLocale(ru) {
        val food = FakeOwn()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.waitForText("Свои продукты и блюда")
            h.clickDesc("Добавить продукт")
            h.waitForDesc("Название продукта")
            h.setField("Название продукта", "Творог")
            h.setField("Белки, число", "14")
            h.setField("Жиры, число", "9")
            h.setField("Углеводы, число", "3")
            h.clickText("Сохранить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(listOf("saveProduct:Творог:1490:140:90:30"), food.calls)
            assertTrue(h.messages.isEmpty())
            h.waitUntil { state.own.editor == null }
            assertTrue(state.mineProductsOpen)
            assertFalse(state.mineDishesOpen)
            // The created product opens the products block and shows its row there.
            h.waitForTextContaining("на 100 г: 149\u00A0ккал, Б\u00A014 Ж\u00A09 У\u00A03")
        } finally {
            h.close()
        }
    }

    @Test
    fun settingsOpensMineAndShowsItsSummaryBack(): Unit = withLocale(ru) {
        val food = FakeOwn()
        val state = FoodState(screen = FoodScreen.SETTINGS)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Свои продукты и блюда")
            h.waitForTextContaining("Всего: 0")
            h.clickClickableContaining("Всего: 0")
            h.waitForText("Настройка питания")
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickText("Настройка питания")
            h.waitForTextContaining("Настройка питания")
            h.waitForTextContaining("Обычная")
            h.waitForTextContaining("В дни без нормы")
            assertFalse(h.hasText("Считать по норме"))
            h.waitForTextContaining("Всего: 0")
        } finally {
            h.close()
        }
    }

    @Test
    fun macroSumOverHundredGramsShowsTheLimitAndBlocksSave(): Unit = withLocale(ru) {
        val food = FakeOwn()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickDesc("Добавить продукт")
            h.waitForDesc("Название продукта")
            h.setField("Название продукта", "Хлеб")
            h.setField("Белки, число", "80")
            h.setField("Жиры, число", "20")
            h.setField("Углеводы, число", "10")
            h.waitForText("Белки, жиры и углеводы вместе не больше 100 г")
            assertTrue(h.isDisabled("Сохранить"))

            // 70 + 20 + 10 = 100 g is allowed again.
            h.setField("Белки, число", "70")
            h.waitForNoText("Белки, жиры и углеводы вместе не больше 100 г")
            assertFalse(h.isDisabled("Сохранить"))
            h.clickText("Сохранить")
            h.waitUntil { food.calls.isNotEmpty() }
            assertEquals(listOf("saveProduct:Хлеб:5000:700:200:100"), food.calls)
        } finally {
            h.close()
        }
    }

    @Test
    fun correctingProductOffersEveryPeriodAndAppliesTheChosenOne(): Unit = withLocale(ru) {
        val counts = EntryCounts(sevenDays = 3, thirtyDays = 11, allTime = 26)
        for ((title, expected) in listOf(
            "Не менять" to Recalculate.NOT,
            "За 7 дней" to Recalculate.DAYS7,
            "За 30 дней" to Recalculate.DAYS30,
            "За всё время" to Recalculate.ALL,
        )) {
            val food = FakeOwn()
            food.productsFlow.value = listOf(curd)
            food.counts = counts
            val state = startMine(food)
            val h = Harness(food, state)
            try {
                h.openBlock("Продукты")
                h.waitForTextContaining("Творог домашний")
                h.clickClickableContaining("Творог домашний")
                h.waitForDesc("Белки, число")
                h.setField("Белки, число", "17")
                h.waitForText("было 14 г")
                h.clickText("Сохранить")
                h.waitForText("Пересчитать прошлые записи?")
                h.waitForTextContaining("Не менять")
                h.waitForTextContaining("Исправление только для новых записей")
                h.waitForTextContaining("За 7 дней")
                h.waitForTextContaining("3 записи")
                h.waitForTextContaining("За 30 дней")
                h.waitForTextContaining("11 записей")
                h.waitForTextContaining("За всё время")
                h.waitForTextContaining("26 записей")
                h.clickClickableContaining(title)
                val confirm = if (expected == Recalculate.NOT) "Сохранить" else "Пересчитать"
                h.waitForText(confirm)
                h.clickText(confirm)
                h.waitUntil { state.own.editor == null }
                assertEquals(
                    listOf(
                        "count:own:1",
                        "updateProduct:own:1:${expected.name}:Творог домашний:1610",
                    ),
                    food.calls,
                )
            } finally {
                h.close()
            }
        }
    }

    @Test
    fun recalcLeavesOutPeriodsWithoutEntries(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        food.counts = EntryCounts(sevenDays = 0, thirtyDays = 2, allTime = 5)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Продукты")
            h.waitForTextContaining("Творог домашний")
            h.clickClickableContaining("Творог домашний")
            h.setField("Белки, число", "17")
            h.clickText("Сохранить")
            h.waitForText("Пересчитать прошлые записи?")
            assertFalse(h.hasTextContaining("За 7 дней"))
            h.waitForTextContaining("За 30 дней")
            h.waitForTextContaining("2 записи")
            h.waitForTextContaining("За всё время")
            h.waitForTextContaining("5 записей")
            // The first period with entries is chosen by default.
            h.waitForText("Пересчитать")
            h.clickText("Пересчитать")
            h.waitUntil { state.own.editor == null }
            assertEquals(
                listOf("count:own:1", "updateProduct:own:1:DAYS30:Творог домашний:1610"),
                food.calls,
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun noRecalcSheetForNameOnlyOrWithNoEntries(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        food.counts = EntryCounts(sevenDays = 3, thirtyDays = 11, allTime = 26)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Продукты")
            h.waitForTextContaining("Творог домашний")
            h.clickClickableContaining("Творог домашний")
            h.waitForDesc("Название продукта")
            h.setField("Название продукта", "Творог зернистый")
            h.clickText("Сохранить")
            h.waitUntil { state.own.editor == null }
            assertEquals(
                listOf("updateProduct:own:1:NOT:Творог зернистый:1490"),
                food.calls,
            )
            assertFalse(h.hasText("Пересчитать прошлые записи?"))
        } finally {
            h.close()
        }

        val emptyFood = FakeOwn()
        emptyFood.productsFlow.value = listOf(curd)
        emptyFood.counts = EntryCounts(0, 0, 0)
        val emptyState = startMine(emptyFood)
        val h2 = Harness(emptyFood, emptyState)
        try {
            h2.openBlock("Продукты")
            h2.waitForTextContaining("Творог домашний")
            h2.clickClickableContaining("Творог домашний")
            h2.setField("Белки, число", "17")
            h2.clickText("Сохранить")
            h2.waitUntil { emptyState.own.editor == null }
            assertEquals(
                listOf("count:own:1", "updateProduct:own:1:NOT:Творог домашний:1610"),
                emptyFood.calls,
            )
            assertFalse(h2.hasText("Пересчитать прошлые записи?"))
        } finally {
            h2.close()
        }
    }

    @Test
    fun deleteAsksFirstAndKeepsOldEntries(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Продукты")
            h.waitForTextContaining("Творог домашний")
            h.clickClickableContaining("Творог домашний")
            h.waitForText("Удалить продукт")
            h.clickText("Удалить продукт")
            h.waitForText("Удалить продукт?")
            h.waitForText("Прошлые записи останутся в дневнике.")
            assertTrue(food.calls.isEmpty())
            h.clickText("Оставить")
            h.waitForNoText("Удалить продукт?")
            h.waitForDesc("Белки, число")
            assertNotNull(state.own.editor)

            h.clickText("Удалить продукт")
            h.waitForText("Удалить продукт?")
            h.clickText("Удалить")
            h.waitUntil { state.own.editor == null }
            assertEquals(listOf("archiveProduct:own:1"), food.calls)
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
        } finally {
            h.close()
        }
    }

    @Test
    fun pageDeleteRowOfDishAsksAndDeletes(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.dishesFlow.value = listOf(eggDish)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Блюда")
            h.waitForTextContaining("Яйца")
            h.clickClickableContaining("Яйца")
            h.waitForText("Удалить блюдо")
            h.clickText("Удалить блюдо")
            h.waitForText("Удалить блюдо?")
            assertTrue(food.calls.isEmpty())
            h.clickText("Удалить")
            h.waitUntil { state.own.editor == null }
            assertEquals(listOf("archiveDish:dish:1"), food.calls)
        } finally {
            h.close()
        }
    }

    @Test
    fun unsavedChangesAskWithHeaderArrowAndBack(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Продукты")
            h.waitForTextContaining("Творог домашний")
            h.clickClickableContaining("Творог домашний")
            h.waitForDesc("Белки, число")
            h.setField("Белки, число", "17")

            // Header arrow.
            h.clickText("Свои продукты и блюда")
            h.waitForText("Сохранить изменения?")
            h.waitForText("Продукт: Творог домашний")
            h.waitForText("Не сохранять")
            assertTrue(assertNotNull(state.own.editor).unsavedAsk)

            // Back stays on the screen with the input kept.
            assertTrue(state.back())
            h.clock.settle(h.scene)
            assertNotNull(state.own.editor)
            assertFalse(assertNotNull(state.own.editor).unsavedAsk)
            assertEquals("17", h.fieldText("Белки, число"))
            assertTrue(food.calls.isEmpty())

            // Back again asks, and discarding closes the editor without a write.
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.clickText("Не сохранять")
            h.waitUntil { state.own.editor == null }
            h.waitForTextContaining("Творог домашний")
            assertTrue(food.calls.isEmpty())

            // Saving from the sheet writes and closes.
            h.clickClickableContaining("Творог домашний")
            h.waitForDesc("Белки, число")
            h.setField("Белки, число", "17")
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.clickText("Сохранить")
            h.waitUntil { state.own.editor == null }
            assertEquals(
                listOf("count:own:1", "updateProduct:own:1:NOT:Творог домашний:1610"),
                food.calls,
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun unsavedChangesWithBackOnNewDishOrProduct(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Завтрак") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Своё блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Салат")
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.waitForText("Блюдо: Салат")
            h.clickText("Не сохранять")
            h.waitUntil { state.own.editor == null }
            assertNotNull(state.addTarget)
            h.waitForDesc("Поиск еды")
            assertTrue(food.calls.isEmpty())
        } finally {
            h.close()
        }
    }

    @Test
    fun dishTakesProductsWithRawAmountsRepeatAllowedAndWeight(): Unit = withLocale(ru) {
        val food = FakeOwn()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickDesc("Добавить блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Плов")

            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "куриная грудка сырая")
            h.clickClickableContaining("Куриная грудка сырая")
            h.waitForDesc("Куриная грудка сырая, число")
            assertEquals("", h.fieldText("Куриная грудка сырая, число"))
            assertFalse(h.hasTextContaining("ккал"))
            assertEquals("", h.fieldText("Готовый вес, число"))
            h.setField("Куриная грудка сырая, число", "100")
            h.waitForText("120\u00A0ккал")
            h.waitForText("100")

            // The same product can be a second part.
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "куриная грудка сырая")
            h.clickClickableContaining("Куриная грудка сырая")
            h.waitUntil { h.countDesc("Куриная грудка сырая, число") == 2 }
            val fields = h.scene.nodes().filter { it.description() == "Куриная грудка сырая, число" }
            assertEquals("", fields.last().config[SemanticsProperties.EditableText].text)
            assertEquals("", h.fieldText("Готовый вес, число"))
            val result = fields.last().config[SemanticsActions.SetText].action?.invoke(AnnotatedString("100"))
            assertTrue(result == true, "Could not set the second part field")
            h.clock.settle(h.scene)
            h.waitForText("200")

            h.clickDesc("Убрать: Куриная грудка сырая")
            h.waitUntil { h.countDesc("Куриная грудка сырая, число") == 1 }
            assertEquals("", h.fieldText("Готовый вес, число"))
            h.waitForText("100")

            h.setField("Готовый вес, число", "200")
            h.waitForText("На 100 г готового блюда")
            h.waitForText("60")
            h.waitForText("11,3")
            h.clickText("Сохранить блюдо")
            h.waitUntil { state.own.editor == null }
            assertEquals(
                listOf("saveDish:Плов:2000:chicken-breast-raw:1000"),
                food.calls,
            )
            h.waitForTextContaining("на 100 г: 60\u00A0ккал, Б\u00A011 Ж\u00A01 У\u00A00")
        } finally {
            h.close()
        }
    }

    @Test
    fun dishCreatedFromMealIsAddedWith100Grams(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Обед") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Своё блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Салат")
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "яйцо варёное")
            h.clickClickableContaining("Яйцо варёное")
            h.waitForDesc("Яйцо варёное, число")
            assertEquals("1", h.fieldText("Яйцо варёное, число"))
            h.waitForText("шт, 50\u00A0г")
            h.clickChip("г")
            assertEquals("50", h.fieldText("Яйцо варёное, число"))
            h.clickText("Сохранить блюдо")
            h.waitUntil { food.calls.size == 2 }
            assertEquals(
                listOf(
                    "saveDish:Салат:null:egg-boiled:500",
                    "add:Обед:dish:1:1000:Салат",
                ),
                food.calls,
            )
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Добавлено в Обед: Салат, 100\u00A0г", h.messages.last())
            h.waitUntil { state.own.editor == null }
            h.waitForText("Уже записано")
        } finally {
            h.close()
        }
    }

    @Test
    fun dishWithPartsCreatedFromMealIsAddedWithOnePartAndRetries(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Обед") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Своё блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Суп")
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "яйцо варёное")
            h.clickClickableContaining("Яйцо варёное")
            h.waitForDesc("Яйцо варёное, число")
            h.clickChip("г")
            assertEquals("50", h.fieldText("Яйцо варёное, число"))
            h.setField("Готовый вес, число", "300")
            h.setField("На сколько частей, число", "8")
            food.failAddNext = true
            h.clickText("Сохранить блюдо")
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Не удалось сохранить изменения", h.messages.last())
            h.waitUntil { food.calls.size == 2 }
            assertEquals("dish:1", state.own.editor?.editId)
            h.clickText("Сохранить блюдо")
            h.waitUntil { state.own.editor == null }
            assertEquals(
                listOf(
                    "saveDish:Суп:3000:egg-boiled:500",
                    "add:Обед:dish:1:375:Суп:PART",
                    "add:Обед:dish:1:375:Суп:PART",
                ),
                food.calls,
            )
            assertEquals("Добавлено в Обед: Суп, 1\u00A0часть, 37,5\u00A0г", h.messages.last())
            val entry = food.flowFor(today).value.entries.single()
            assertEquals(375, entry.amount)
            assertEquals(FoodUnitKind.PART, entry.unit)
            assertEquals(375, entry.unitAmount)
            assertTrue(entry.unitWeighted)
        } finally {
            h.close()
        }
    }

    @Test
    fun dishWithPartsAndNoCookedWeightIsAddedAsOnePartWithoutGrams(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Обед") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Своё блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Суп")
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "яйцо варёное")
            h.clickClickableContaining("Яйцо варёное")
            h.waitForDesc("Яйцо варёное, число")
            h.clickChip("г")
            h.setField("Яйцо варёное, число", "400")
            h.setField("На сколько частей, число", "8")
            h.clickText("Сохранить блюдо")
            h.waitUntil { state.own.editor == null }
            assertEquals(
                listOf(
                    "saveDish:Суп:null:egg-boiled:4000",
                    "add:Обед:dish:1:500:Суп:PART",
                ),
                food.calls,
            )
            assertEquals("Добавлено в Обед: Суп, 1\u00A0часть", h.messages.last())
            val entry = food.flowFor(today).value.entries.single()
            assertEquals(500, entry.amount)
            assertEquals(FoodUnitKind.PART, entry.unit)
            assertEquals(500, entry.unitAmount)
            assertFalse(entry.unitWeighted)
        } finally {
            h.close()
        }
    }

    @Test
    fun dishPartsFocusEmptyGramsStartNaturalUnitsAndReopenInTheirUnits(): Unit = withLocale(ru) {
        val food = FakeOwn()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickDesc("Добавить блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Салат")

            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "говядина постная сырая")
            h.clickClickableContaining("Говядина постная сырая")
            h.waitForDesc("Говядина постная сырая, число")
            assertEquals("", h.fieldText("Говядина постная сырая, число"))
            h.waitUntil { h.isFocused("Говядина постная сырая, число") }
            h.setField("Говядина постная сырая, число", "500")
            h.waitForText("650\u00A0ккал")
            assertEquals("500", h.fieldText("Говядина постная сырая, число"))
            h.waitUntil { state.own.editor?.focusPart == null }

            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "яйцо куриное")
            h.clickClickableContaining("Яйцо куриное")
            h.waitForDesc("Яйцо куриное, число")
            assertEquals("1", h.fieldText("Яйцо куриное, число"))
            h.waitForText("шт, 55\u00A0г")
            h.clickChip("г")
            assertEquals("55", h.fieldText("Яйцо куриное, число"))
            h.clickChip("шт, 55\u00A0г")
            assertEquals("1", h.fieldText("Яйцо куриное, число"))
            assertFalse(h.isFocused("Яйцо куриное, число"))

            h.clickText("Сохранить блюдо")
            h.waitUntil { state.own.editor == null }
            assertEquals(
                listOf("saveDish:Салат:null:beef-lean-raw:5000+egg:550"),
                food.calls,
            )
            h.waitForTextContaining("Салат")
            h.clickClickableContaining("Салат")
            h.waitForDesc("Название блюда")
            h.waitForDesc("Говядина постная сырая, число")
            assertEquals("500", h.fieldText("Говядина постная сырая, число"))
            assertEquals("1", h.fieldText("Яйцо куриное, число"))
            h.waitForText("шт, 55\u00A0г")
            assertFalse(h.isFocused("Говядина постная сырая, число"))
            assertFalse(h.isFocused("Яйцо куриное, число"))
        } finally {
            h.close()
        }
    }

    @Test
    fun dishPartSwitchesBetweenSpoonsKeepingTheNumberAndGramsShowTheWeight(): Unit = withLocale(ru) {
        val food = FakeOwn()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            val paste = assertNotNull(FoodBase.find("tomato-paste"))
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickDesc("Добавить блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Соус")
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "томатная паста")
            h.clickClickableContaining(paste.nameRu)
            h.waitForDesc("Томатная паста, число")
            // The part starts with one teaspoon, 5 g.
            assertEquals("1", h.fieldText("Томатная паста, число"))
            h.waitForText("ч. л., 5\u00A0г")
            h.waitForText("5\u00A0г, 4\u00A0ккал")

            // Switching to a tablespoon keeps the number and shows its weight in the line.
            h.clickChip("ст. л., 16\u00A0г")
            assertEquals("1", h.fieldText("Томатная паста, число"))
            h.waitForText("16\u00A0г, 13\u00A0ккал")
            assertEquals(FoodUnitKind.TABLESPOON, state.own.editor?.parts?.single()?.unit)

            // Grams show the weight, and back to a teaspoon gives one again.
            h.clickChip("г")
            assertEquals("16", h.fieldText("Томатная паста, число"))
            h.waitForText("13\u00A0ккал")
            h.clickChip("ч. л., 5\u00A0г")
            assertEquals("1", h.fieldText("Томатная паста, число"))
            h.waitForText("5\u00A0г, 4\u00A0ккал")
            assertEquals(FoodUnitKind.TEASPOON, state.own.editor?.parts?.single()?.unit)
        } finally {
            h.close()
        }
    }

    @Test
    fun correctingDishAsksToRecalculateWhenNutrientsChange(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.dishesFlow.value = listOf(eggDish)
        food.counts = EntryCounts(sevenDays = 1, thirtyDays = 1, allTime = 1)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Блюда")
            h.waitForTextContaining("Яйца")
            h.clickClickableContaining("Яйца")
            h.waitForDesc("Готовый вес, число")
            h.setField("Готовый вес, число", "100")
            h.clickText("Сохранить блюдо")
            h.waitForText("Пересчитать прошлые записи?")
            h.waitForTextContaining("За 7 дней")
            h.waitForTextContaining("1 запись")
            h.clickText("Пересчитать")
            h.waitUntil { state.own.editor == null }
            assertEquals(
                listOf("count:dish:1", "updateDish:dish:1:DAYS7:Яйца:1000"),
                food.calls,
            )
        } finally {
            h.close()
        }

        val nameFood = FakeOwn()
        nameFood.dishesFlow.value = listOf(eggDish)
        nameFood.counts = EntryCounts(1, 1, 1)
        val nameState = startMine(nameFood)
        val h2 = Harness(nameFood, nameState)
        try {
            h2.openBlock("Блюда")
            h2.waitForTextContaining("Яйца")
            h2.clickClickableContaining("Яйца")
            h2.waitForDesc("Название блюда")
            h2.setField("Название блюда", "Яйца варёные")
            h2.clickText("Сохранить блюдо")
            h2.waitUntil { nameState.own.editor == null }
            assertEquals(
                listOf("updateDish:dish:1:NOT:Яйца варёные:null"),
                nameFood.calls,
            )
            assertFalse(h2.hasText("Пересчитать прошлые записи?"))
        } finally {
            h2.close()
        }
    }

    @Test
    fun failedWriteShowsTheMessageAndKeepsTheInput(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        food.counts = EntryCounts(0, 0, 0)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Продукты")
            h.waitForTextContaining("Творог домашний")
            h.clickClickableContaining("Творог домашний")
            h.waitForDesc("Белки, число")
            h.setField("Белки, число", "17")
            food.failNext = true
            h.clickText("Сохранить")
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Не удалось сохранить изменения", h.messages.last())
            assertNotNull(state.own.editor)
            assertEquals("17", h.fieldText("Белки, число"))
        } finally {
            h.close()
        }
    }

    @Test
    fun doubleTapWritesOnce(): Unit = withLocale(ru) {
        val food = FakeOwn()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickDesc("Добавить продукт")
            h.waitForDesc("Название продукта")
            h.setField("Название продукта", "Кекс")
            h.setField("Белки, число", "10")
            food.gate = CompletableDeferred()
            h.clickText("Сохранить")
            h.waitUntil { food.calls.isNotEmpty() }
            h.clickText("Сохранить")
            assertEquals(1, food.calls.size)
            food.gate?.complete(Unit)
            h.waitUntil { state.own.editor == null }
            assertEquals(1, food.calls.size)
            assertEquals("saveProduct:Кекс:400:100:0:0", food.calls[0])
        } finally {
            h.close()
        }
    }

    @Test
    fun failedAddRetriesTheSameProductWithoutCreatingAnother(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Завтрак") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Свой продукт")
            h.waitForDesc("Название продукта")
            h.setField("Название продукта", "Кекс")
            h.setField("Белки, число", "10")
            food.failAddNext = true
            h.clickText("Сохранить")
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Не удалось сохранить изменения", h.messages.last())
            h.waitUntil { food.calls.size == 2 }
            assertEquals("own:1", state.own.editor?.editId)
            assertEquals(1, food.productsFlow.value.size)

            h.clickText("Сохранить")
            h.waitUntil { state.own.editor == null }
            assertEquals(
                listOf(
                    "saveProduct:Кекс:400:100:0:0",
                    "add:Завтрак:own:1:1000:Кекс",
                    "add:Завтрак:own:1:1000:Кекс",
                ),
                food.calls,
            )
            assertEquals(1, food.productsFlow.value.size)
            assertEquals("Добавлено в Завтрак: Кекс, 100\u00A0г", h.messages.last())
            h.waitForText("Уже записано")
        } finally {
            h.close()
        }
    }

    @Test
    fun dishWeightShowsSumAsPlaceholderAndTypesNewNumber(): Unit = withLocale(ru) {
        val food = FakeOwn()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickDesc("Добавить блюдо")
            h.waitForDesc("Название блюда")
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "куриная грудка сырая")
            h.clickClickableContaining("Куриная грудка сырая")
            h.waitForDesc("Куриная грудка сырая, число")
            h.setField("Куриная грудка сырая, число", "100")
            assertEquals("", h.fieldText("Готовый вес, число"))
            h.waitForText("100")

            h.setField("Готовый вес, число", "200")
            assertEquals("200", h.fieldText("Готовый вес, число"))
            h.setField("Готовый вес, число", "")
            h.waitUntil { h.fieldText("Готовый вес, число").isEmpty() }
            h.waitForText("100")
            for (typed in listOf("2", "25", "250")) {
                h.setField("Готовый вес, число", typed)
                assertEquals(typed, h.fieldText("Готовый вес, число"))
            }
            h.waitForText("На 100 г готового блюда")
        } finally {
            h.close()
        }
    }

    @Test
    fun unsavedSheetWithoutValidValuesShowsDiscardAndStayOnly(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Продукты")
            h.waitForTextContaining("Творог домашний")
            h.clickClickableContaining("Творог домашний")
            h.waitForDesc("Белки, число")
            h.setField("Белки, число", "80")
            h.setField("Жиры, число", "20")
            h.setField("Углеводы, число", "10")
            h.waitForText("Белки, жиры и углеводы вместе не больше 100 г")
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.waitForText("Продукт: Творог домашний")
            h.waitForText("Белки, жиры и углеводы вместе не больше 100 г")
            h.waitForText("Не сохранять")
            h.waitForText("Вернуться")
            assertFalse(h.hasText("Сохранить"))
            h.clickText("Вернуться")
            h.waitForNoText("Сохранить изменения?")
            assertNotNull(state.own.editor)
            assertEquals("80", h.fieldText("Белки, число"))

            // A missing name blocks saving too.
            h.setField("Название продукта", "")
            assertTrue(state.back())
            h.waitForText("Укажите название")
            assertFalse(h.hasText("Сохранить"))
            h.clickText("Не сохранять")
            h.waitUntil { state.own.editor == null }
            assertTrue(food.calls.isEmpty())
        } finally {
            h.close()
        }
    }

    @Test
    fun dishSearchCreatesMissingProductAndAddsItAsTheLastPart(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.modeFlow.value = FoodMode.PLAIN
        food.normsFlow.value = emptyList()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickDesc("Добавить блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Борщ")

            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "говядина постная сырая")
            h.clickClickableContaining("Говядина постная сырая")
            h.waitForDesc("Говядина постная сырая, число")
            h.setField("Говядина постная сырая, число", "200")

            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "кимчи")
            h.waitForText("Ничего не нашлось")
            h.waitForText("Добавить свой продукт «кимчи»")
            h.clickText("Добавить свой продукт «кимчи»")

            h.waitForDesc("Название продукта")
            assertEquals("кимчи", h.fieldText("Название продукта"))
            // The back label is the name of the dish.
            h.waitForText("Борщ")
            h.clickChip("Калории")
            h.waitForDesc("Калории, число")
            h.setField("Калории, число", "82")
            h.clickText("Сохранить")

            h.waitUntil { food.calls.size == 1 }
            assertEquals(listOf("saveProduct:кимчи:820:null:null:null"), food.calls)
            assertTrue(h.messages.isEmpty(), "Nothing is added to the meal")

            h.waitForDesc("Название блюда")
            assertFalse(h.hasDesc("Поиск продукта"))
            assertEquals("200", h.fieldText("Говядина постная сырая, число"))
            h.waitForDesc("кимчи, число")
            assertEquals("", h.fieldText("кимчи, число"))
            h.waitUntil { h.isFocused("кимчи, число") }

            // The new product is found in the dish search at once.
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "кимчи")
            assertFalse(h.hasText("Ничего не нашлось"))
            h.waitForTextContaining("кимчи")
            h.waitForTextContaining("82\u00A0ккал")
            assertTrue(state.back())
            h.clock.settle(h.scene)
            h.waitForDesc("Название блюда")

            h.setField("кимчи, число", "50")
            h.clickText("Сохранить блюдо")
            h.waitUntil { food.calls.size == 2 }
            assertEquals(
                listOf(
                    "saveProduct:кимчи:820:null:null:null",
                    "saveDish:Борщ:null:beef-lean-raw:2000+own:1:500",
                ),
                food.calls,
            )
            h.waitUntil { state.own.editor == null }

            // The new product is found in the diary search at once.
            assertTrue(state.back())
            h.clock.settle(h.scene)
            assertTrue(state.back())
            h.clock.settle(h.scene)
            state.openAdd(today, "Обед")
            h.waitForDesc("Поиск еды")
            h.setField("Поиск еды", "кимчи")
            h.waitForTextContaining("кимчи")
            h.waitForTextContaining("82\u00A0ккал")
        } finally {
            h.close()
        }
    }

    @Test
    fun dishProductFailedSaveKeepsInputAndRetryCreatesOneProduct(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.modeFlow.value = FoodMode.PLAIN
        food.normsFlow.value = emptyList()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickDesc("Добавить блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Борщ")
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "кимчи")
            h.clickText("Добавить свой продукт «кимчи»")
            h.waitForDesc("Название продукта")
            h.clickChip("Калории")
            h.waitForDesc("Калории, число")
            h.setField("Калории, число", "82")

            food.failNext = true
            h.clickText("Сохранить")
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Не удалось сохранить изменения", h.messages.last())
            assertEquals(OwnKind.PRODUCT, state.own.editor?.kind)
            assertNotNull(state.own.waitingDish)
            assertEquals("кимчи", h.fieldText("Название продукта"))
            assertEquals("82", h.fieldText("Калории, число"))
            assertTrue(food.productsFlow.value.isEmpty())

            h.clickText("Сохранить")
            h.waitUntil { state.own.editor?.kind == OwnKind.DISH }
            assertEquals(2, food.calls.count { it.startsWith("saveProduct:") })
            assertEquals(1, food.productsFlow.value.size)
            assertEquals("own:1", state.own.editor?.parts?.last()?.ref)
            h.waitForDesc("кимчи, число")
            h.waitForDesc("Название блюда")
            assertEquals(listOf("Не удалось сохранить изменения"), h.messages)
        } finally {
            h.close()
        }
    }

    @Test
    fun dishProductBackAsksUnsavedAndDiscardReturnsToTheSearchSheet(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.modeFlow.value = FoodMode.PLAIN
        food.normsFlow.value = emptyList()
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Здесь будут ваши продукты и блюда.")
            h.clickDesc("Добавить блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Борщ")
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "кимчи")
            h.clickText("Добавить свой продукт «кимчи»")
            h.waitForDesc("Название продукта")

            // The prefilled name alone is not a change: Back returns to the search sheet.
            h.clickText("Борщ")
            h.waitForDesc("Поиск продукта")
            assertEquals("кимчи", h.fieldText("Поиск продукта"))
            h.waitForText("Ничего не нашлось")
            assertNull(state.own.waitingDish)

            h.clickText("Добавить свой продукт «кимчи»")
            h.waitForDesc("Название продукта")
            h.clickChip("Калории")
            h.waitForDesc("Калории, число")
            h.setField("Калории, число", "82")
            h.clickText("Борщ")
            h.waitForText("Сохранить изменения?")
            h.waitForText("Продукт: кимчи")
            h.clickText("Не сохранять")
            h.waitForDesc("Поиск продукта")
            assertEquals("кимчи", h.fieldText("Поиск продукта"))
            assertNull(state.own.waitingDish)
            assertEquals(OwnKind.DISH, state.own.editor?.kind)
            assertTrue(food.calls.isEmpty())
        } finally {
            h.close()
        }
    }

    @Test
    fun ownProductWithBrandIsLoggedShownFoundAndAddedToADish(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Завтрак") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Свой продукт")
            h.waitForDesc("Название продукта")
            h.setField("Название продукта", "Кетчуп")
            h.waitForText("Необязательно, например Heinz")
            h.waitForDesc("Бренд")
            h.setField("Бренд", "Heinz")
            h.setField("Белки, число", "1")
            h.setField("Жиры, число", "0")
            h.setField("Углеводы, число", "27")
            h.waitForText("112\u00A0ккал")
            h.clickText("Сохранить")
            h.waitUntil { food.calls.size == 2 }
            assertEquals(
                listOf(
                    "saveProduct:Кетчуп:1120:10:0:270",
                    "add:Завтрак:own:1:1000:Кетчуп",
                ),
                food.calls,
            )
            assertEquals("Heinz", food.productsFlow.value.single().brand)
            assertEquals("Heinz", food.flowFor(today).value.entries.single().state)
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Добавлено в Завтрак: Кетчуп Heinz, 100\u00A0г", h.messages.last())
            h.waitUntil { state.own.editor == null }

            // "Already recorded" shows the brand and the own mark.
            h.waitForText("Уже записано")
            h.waitForTextContaining("Кетчуп Heinz")
            h.waitUntil {
                h.scene.nodes().any {
                    it.text().contains("Кетчуп Heinz") &&
                        it.description() == "свой продукт" &&
                        visible(it)
                }
            }

            // The diary line shows the brand without the mark.
            h.clickClickableContaining("Готово")
            h.waitUntil { state.addTarget == null }
            h.waitForTextContaining("Завтрак")
            h.clickClickableContaining("Завтрак")
            h.waitForTextContaining("Кетчуп Heinz")
            h.waitForTextContaining("Кетчуп Heinz, 100\u00A0г")
            assertTrue(
                h.scene.nodes().none { it.description() == "свой продукт" && visible(it) },
                "The diary line itself has no own mark",
            )

            // The search by the brand finds it and marks the row.
            state.openAdd(today, "Обед")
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

            // A built-in product found by a word has no own mark.
            h.setField("Поиск еды", "яйцо")
            h.waitForTextContaining("Яйцо варёное")
            assertTrue(
                h.scene.nodes().none { it.description() == "свой продукт" && visible(it) },
                "Built-in rows have no own mark",
            )

            // The product with the brand can be added to a dish.
            h.setField("Поиск еды", "")
            h.waitForText("Своё блюдо")
            h.clickText("Своё блюдо")
            h.waitForDesc("Название блюда")
            h.setField("Название блюда", "Соус")
            h.clickText("Продукт")
            h.waitForDesc("Поиск продукта")
            h.setField("Поиск продукта", "heinz")
            h.waitForTextContaining("Кетчуп Heinz")
            h.clickClickableContaining("Кетчуп Heinz")
            h.waitForDesc("Кетчуп Heinz, число")
            h.waitUntil {
                h.scene.nodes().any { it.description() == "свой продукт" && visible(it) }
            }
            assertEquals("Кетчуп Heinz", state.own.editor?.parts?.single()?.title)
        } finally {
            h.close()
        }
    }

    @Test
    fun pastedNameLineBreakBecomesSpace(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.modeFlow.value = FoodMode.PLAIN
        food.normsFlow.value = emptyList()
        val state = FoodState(screen = FoodScreen.DIARY).apply { openAdd(today, "Завтрак") }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.clickText("Свой продукт")
            h.waitForDesc("Название продукта")
            h.setField("Название продукта", "Кетчуп\r\nHeinz\nкрасный")
            assertEquals("Кетчуп Heinz красный", h.fieldText("Название продукта"))
        } finally {
            h.close()
        }
    }

    @Test
    fun mineListStartsWithBothBlocksClosed() = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        food.dishesFlow.value = listOf(eggDish)
        val h = Harness(food, startMine(food))
        try {
            h.waitForText("Продукты 1")
            h.waitForText("Блюда 1")
            h.waitForDesc("Поиск среди своих")
            assertFalse(h.hasTextContaining("Творог домашний"))
            assertFalse(h.hasTextContaining("Яйца"))
        } finally {
            h.close()
        }
    }

    @Test
    fun mineBlockStaysOpenAfterEditingARow() = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.openBlock("Продукты")
            h.waitForTextContaining("Творог домашний")
            h.clickClickableContaining("Творог домашний")
            h.waitForDesc("Белки, число")
            assertTrue(state.mineProductsOpen)
            assertFalse(state.mineDishesOpen)
            assertTrue(state.back())
            h.clock.settle(h.scene)
            h.waitUntil { state.own.editor == null }
            assertTrue(state.mineProductsOpen)
            h.waitForTextContaining("Творог домашний")
        } finally {
            h.close()
        }
    }

    @Test
    fun minePlusOpensTheEditorOfItsKindWithoutToggling() = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForDesc("Добавить продукт")
            h.clickDesc("Добавить продукт")
            h.waitForDesc("Название продукта")
            assertEquals(OwnKind.PRODUCT, state.own.editor?.kind)
            assertEquals("", state.own.editor?.name)
            assertFalse(state.mineProductsOpen)
            assertFalse(state.mineDishesOpen)
            // Closing the untouched editor leaves the block closed.
            assertTrue(state.back())
            h.clock.settle(h.scene)
            h.waitUntil { state.own.editor == null }
            assertFalse(state.mineProductsOpen)
            assertFalse(h.hasTextContaining("Творог домашний"))

            h.clickDesc("Добавить блюдо")
            h.waitForDesc("Название блюда")
            assertEquals(OwnKind.DISH, state.own.editor?.kind)
            assertFalse(state.mineDishesOpen)
            assertTrue(state.back())
            h.clock.settle(h.scene)
            h.waitUntil { state.own.editor == null }
            h.waitForText("Продукты 1")
            h.waitForText("Блюда 0")
        } finally {
            h.close()
        }
    }

    @Test
    fun mineSearchShowsMatchesOfBothKinds() = withLocale(ru) {
        val food = FakeOwn()
        val branded = OwnProduct(
            id = "own:1",
            name = "Кетчуп",
            nutrients = Nutrients(1010, 10, 1, 274),
            brand = "Heinz",
        )
        val sauce = Dish(
            id = "dish:1",
            name = "Соус с кетчупом",
            parts = listOf(DishPart("own:1", "Кетчуп Heinz", 1000, Nutrients(1010, 10, 1, 274))),
        )
        food.productsFlow.value = listOf(branded)
        food.dishesFlow.value = listOf(sauce)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск среди своих")
            h.setField("Поиск среди своих", "кетчуп")
            h.waitForText("Продукты 1")
            h.waitForText("Блюда 1")
            h.waitForTextContaining("Кетчуп Heinz")
            h.waitForTextContaining("Соус с кетчупом")
            assertTrue(
                h.scene.nodes().none {
                    it.text() == "Продукты 1" && SemanticsActions.OnClick in it.config && visible(it)
                },
                "A searching heading is not clickable",
            )

            // By brand only the product matches.
            h.setField("Поиск среди своих", "heinz")
            h.waitForText("Продукты 1")
            h.waitUntil { !h.hasText("Блюда 1") }
            h.waitForTextContaining("Кетчуп Heinz")
            h.waitUntil { !h.hasTextContaining("Соус с кетчупом") }
        } finally {
            h.close()
        }
    }

    @Test
    fun mineSearchNothingFoundOffersBothActionsWithTheTypedName() = withLocale(ru) {
        val food = FakeOwn()
        food.productsFlow.value = listOf(curd)
        val state = startMine(food)
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск среди своих")
            h.setField("Поиск среди своих", "кекс")
            h.waitForText("Среди своих ничего нет")
            h.waitForText("Добавить свой продукт «кекс»")
            h.waitForText("Добавить своё блюдо «кекс»")
            assertFalse(h.hasText("Продукты 1"))
            assertFalse(h.hasText("Блюда 1"))

            h.clickText("Добавить своё блюдо «кекс»")
            h.waitForDesc("Название блюда")
            assertEquals("кекс", h.fieldText("Название блюда"))
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.clickText("Не сохранять")
            h.waitUntil { state.own.editor == null }

            h.clickText("Добавить свой продукт «кекс»")
            h.waitForDesc("Название продукта")
            assertEquals("кекс", h.fieldText("Название продукта"))
        } finally {
            h.close()
        }
    }

    @Test
    fun productCreatedFromMealFinishesAndClosesAfterLeaving(): Unit = withLocale(ru) {
        val food = FakeOwn()
        food.normsFlow.value = listOf(usualNorm)
        food.mealListsFlow.value = listOf(usualMealList)
        val state = FoodState(screen = FoodScreen.DIARY).apply {
            openAdd(today, "Завтрак")
            changeAddQuery("Творог домашний")
        }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Поиск еды")
            h.waitForText("Ничего не нашлось")
            h.clickText("Добавить свой продукт «Творог домашний»")
            h.waitForDesc("Название продукта")
            h.setField("Белки, число", "14")
            h.setField("Жиры, число", "9")
            h.setField("Углеводы, число", "3")
            food.gate = CompletableDeferred()
            h.clickText("Сохранить")
            h.waitUntil { food.calls.isNotEmpty() }
            // The editor covers the tab bar, so the screen leaves the composition.
            h.shown.value = false
            h.clock.settle(h.scene)
            food.gate?.complete(Unit)
            h.waitUntil { food.calls.size == 2 }
            assertEquals(
                listOf(
                    "saveProduct:Творог домашний:1490:140:90:30",
                    "add:Завтрак:own:1:1000:Творог домашний",
                ),
                food.calls,
            )
            h.waitUntil { state.own.editor == null }
            h.shown.value = true
            h.clock.render(h.scene)
            h.waitForText("Уже записано")
        } finally {
            h.close()
        }
    }
}
