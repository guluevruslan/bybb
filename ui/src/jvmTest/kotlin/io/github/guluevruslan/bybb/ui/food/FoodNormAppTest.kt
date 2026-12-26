package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.core.food.defaultMeals
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

class FoodNormAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)

    private val usual = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val carbs = Norm(
        id = "n2",
        name = "Высокие углеводы",
        color = 0xFFC61A,
        macros = Macros(140, 55, 320),
        mealListId = "ml2",
        days = NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)),
        taken = 2L,
    )

    private val fat = Norm(
        id = "n3",
        name = "Высокие жиры",
        color = 0x0B7A4B,
        macros = Macros(140, 85, 175),
        mealListId = "ml1",
        days = NormDays.Weekdays(setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)),
        taken = 3L,
    )

    private val usualMeals = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))
    private val twoLunches = MealList(
        "ml2",
        "Два обеда",
        listOf("Завтрак", "Обед", "Второй обед", "Ужин", "Перекус"),
    )

    private class FakeNorm(
        initialMode: FoodMode? = null,
        initialNorms: List<Norm> = emptyList(),
        initialLists: List<MealList> = emptyList(),
        initialProducts: List<OwnProduct> = emptyList(),
    ) {
        val modeFlow = MutableStateFlow(initialMode)
        val plainMealsFlow = MutableStateFlow(listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val normsFlow = MutableStateFlow(initialNorms)
        val mealListsFlow = MutableStateFlow(initialLists)
        val productsFlow = MutableStateFlow(initialProducts)
        val dishesFlow = MutableStateFlow(emptyList<Dish>())
        val historyFlow = MutableStateFlow(emptyList<UsedFood>())
        val trainingDaysFlow = MutableStateFlow<(LocalDate) -> Boolean>({ _: LocalDate -> false })
        val calls = mutableListOf<String>()
        var gate: CompletableDeferred<Unit>? = null
        var failNext = false
        var failModeNext = false
        var failSaveNormNext = false
        private var normSeq = 1
        private var listSeq = 1

        private suspend fun gateWrite() {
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
            day = { day ->
                MutableStateFlow(FoodDay(day, emptyList(), null, null, emptyList(), null))
            },
            previousDay = { null },
            mode = modeFlow,
            plainMeals = plainMealsFlow,
            norms = normsFlow,
            mealLists = mealListsFlow,
            trainingDays = trainingDaysFlow,
            saveNorm = { id, name, color, macros, mealListId, days, daysGiven ->
                calls += "saveNorm:${id ?: ""}:$name:$color:" +
                    "${macros.protein}/${macros.fat}/${macros.carbs}:$mealListId:" +
                    "${daysCode(days)}:$daysGiven"
                if (failSaveNormNext) {
                    failSaveNormNext = false
                    throw IllegalStateException("Write failed")
                }
                gateWrite()
                val normId = id ?: "n-new${normSeq++}"
                val existing = normsFlow.value.firstOrNull { it.id == normId }
                val lastTaken = normsFlow.value.maxOfOrNull { it.taken } ?: 0L
                val taken = when {
                    existing == null -> lastTaken + 1
                    daysGiven -> lastTaken + 1
                    else -> existing.taken
                }
                val saved = Norm(
                    id = normId,
                    name = name.trim(),
                    color = color,
                    macros = macros,
                    mealListId = mealListId,
                    days = days,
                    taken = taken,
                )
                normsFlow.value = if (existing == null) {
                    normsFlow.value + saved
                } else {
                    normsFlow.value.map { if (it.id == normId) saved else it }
                }
                normId
            },
            deleteNorm = { id ->
                calls += "deleteNorm:$id"
                gateWrite()
                normsFlow.value = normsFlow.value.filterNot { it.id == id }
            },
            saveMealList = { list ->
                calls += "saveMealList:${list.id}:${list.name}:${list.meals.joinToString("|")}"
                gateWrite()
                val listId = list.id.ifBlank { "ml-new${listSeq++}" }
                val saved = list.copy(id = listId, name = list.name.trim())
                mealListsFlow.value = if (mealListsFlow.value.any { it.id == listId }) {
                    mealListsFlow.value.map { if (it.id == listId) saved else it }
                } else {
                    mealListsFlow.value + saved
                }
                listId
            },
            deleteMealList = { id ->
                calls += "deleteMealList:$id"
                gateWrite()
                val names = normsFlow.value.filter { it.mealListId == id }.map { it.name }
                if (names.isEmpty()) {
                    mealListsFlow.value = mealListsFlow.value.filterNot { it.id == id }
                }
                names
            },
            setMode = { mode ->
                calls += "mode:${mode?.name}"
                if (failModeNext) {
                    failModeNext = false
                    throw IllegalStateException("Write failed")
                }
                gateWrite()
                modeFlow.value = mode
            },
            setPlainMeals = { meals ->
                calls += "meals:" + meals.joinToString("|")
                gateWrite()
                plainMealsFlow.value = meals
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

    private inner class Harness(
        val food: FakeNorm = FakeNorm(),
        val state: FoodState = FoodState(),
        height: Int = 2200,
    ) {
        val clock = Clock()
        val messages = mutableListOf<String>()
        val scene: ImageComposeScene

        init {
            scene = testScene(width = 390, height = height, density = Density(1f)) {
                BybbTheme(dark = false) {
                    FoodHost(
                        state = state,
                        source = food.source,
                        actions = foodActionsFor(food.source),
                        language = "ru",
                        today = today,
                        onMessage = { messages += it },
                        onWorkouts = {},
                        onHistory = {},
                    )
                }
            }
            repeat(3) { clock.render(scene) }
        }

        fun close() = scene.closeFrames()

        fun waitUntil(condition: () -> Boolean) {
            repeat(240) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun hasText(text: String): Boolean =
            scene.dnodes().any { it.dtext() == text && visible(it) }

        fun hasTextContaining(text: String): Boolean =
            scene.dnodes().any { it.dtext().contains(text) && visible(it) }

        fun hasDesc(description: String): Boolean =
            scene.dnodes().any { it.ddesc() == description && visible(it) }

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
            clickNode(scene.dnodeByText(text))
            clock.settle(scene)
        }

        fun clickClickableContaining(text: String) {
            waitUntil {
                scene.dnodes().any {
                    it.dtext().contains(text) &&
                        SemanticsActions.OnClick in it.config &&
                        visible(it)
                }
            }
            clock.settle(scene)
            val node = scene.dnodes().first {
                it.dtext().contains(text) &&
                    SemanticsActions.OnClick in it.config &&
                    visible(it)
            }
            clickNode(node)
            clock.settle(scene)
        }

        fun clickDesc(description: String) {
            waitForDesc(description)
            clock.settle(scene)
            clickNode(scene.dnodeByDesc(description))
            clock.settle(scene)
        }

        fun setField(description: String, text: String) = setFieldAt(description, 0, text)

        fun setFieldAt(description: String, index: Int, text: String) {
            waitForDesc(description)
            clock.settle(scene)
            val node = scene.dnodes().filter { it.ddesc() == description && visible(it) }[index]
            val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
            assertTrue(result == true, "Could not set the field '$description'")
            clock.settle(scene)
        }

        fun fieldText(description: String): String = fieldTexts(description).first()

        fun fieldTexts(description: String): List<String> =
            scene.dnodes()
                .filter { it.ddesc() == description && visible(it) && SemanticsProperties.EditableText in it.config }
                .map { it.config[SemanticsProperties.EditableText].text }

        fun countDesc(description: String): Int =
            scene.dnodes().count { it.ddesc() == description && visible(it) }

        fun isDisabled(text: String): Boolean {
            val node = scene.dnodes().firstOrNull { it.dtext() == text && visible(it) }
                ?: error("Node '$text' was not found")
            return SemanticsProperties.Disabled in node.config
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

    private fun ImageComposeScene.dnodeByText(text: String): SemanticsNode =
        dnodes().firstOrNull { node ->
            node.dtext() == text && visible(node)
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.dnodeByDesc(description: String): SemanticsNode =
        dnodes().firstOrNull { node -> node.ddesc() == description && visible(node) }
            ?: error("Node with description '$description' was not found")

    private fun fillNorm(
        h: Harness,
        name: String = "Обычная",
        protein: String = "140",
        fat: String = "70",
        carbs: String = "230",
    ) {
        h.waitForDesc("Название нормы")
        h.setField("Название нормы", name)
        h.setField("Белки, число", protein)
        h.setField("Жиры, число", fat)
        h.setField("Углеводы, число", carbs)
    }

    @Test
    fun setupFromStartToDiary(): Unit = withLocale(ru) {
        val food = FakeNorm()
        val state = FoodState()
        val h = Harness(food, state)
        try {
            h.waitForText("Как вести дневник?")
            h.clickClickableContaining("С нормой")
            h.waitForText("Ваша норма")
            assertEquals(FoodScreen.SETUP, state.screen)

            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            assertEquals(FoodScreen.CALC, state.screen)
            assertTrue(state.back())
            h.clock.settle(h.scene)
            assertEquals(FoodScreen.SETUP, state.screen)
            h.waitForText("Ввести свою")

            h.clickText("Ввести свою")
            fillNorm(h)
            assertEquals(FoodScreen.NORM, state.screen)
            assertEquals(NormDays.EveryDay, state.normUi.editor?.days)
            h.waitForText("2\u00A0110")
            h.waitForText("27% калорий")
            h.waitForText("30% калорий")
            h.waitForText("44% калорий")
            h.waitForTextContaining("Завтрак, Обед, Ужин, Перекус")

            h.clickDesc("Белки: больше")
            assertEquals("141", h.fieldText("Белки, число"))
            h.clickDesc("Белки: меньше")
            assertEquals("140", h.fieldText("Белки, число"))
            h.clickDesc("Жёлтый")
            assertEquals(0xFFC61A, state.normUi.editor?.color)

            h.clickText("Новый")
            h.waitForDesc("Название списка")
            assertEquals(FoodScreen.MEAL_LIST, state.screen)
            assertEquals(4, h.countDesc("Название приёма пищи"))
            h.setField("Название списка", "Обычный")
            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.NORM }
            h.waitForText("Обычный")
            assertNotNull(state.normUi.editor?.mealListId)

            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETUP_CHECK }
            assertEquals(2, food.calls.size)
            assertTrue(food.calls[0].startsWith("saveMealList::Обычный:Завтрак|Обед|Ужин|Перекус"))
            val saved = food.normsFlow.value.single()
            assertEquals("Обычная", saved.name)
            assertEquals(0xFFC61A, saved.color)
            assertEquals(Macros(140, 70, 230), saved.macros)
            assertEquals(NormDays.EveryDay, saved.days)
            assertEquals(food.mealListsFlow.value.single().id, saved.mealListId)
            assertTrue(food.calls[1].contains(":Обычная:${0xFFC61A}:140/70/230:"))

            h.waitForText("Всё верно?")
            h.waitForTextContaining("2\u00A0110\u00A0ккал, «Обычный», каждый день")
            h.clickText("Подтвердить")
            h.waitUntil { state.screen == FoodScreen.DIARY && food.modeFlow.value == FoodMode.NORM }
            h.clock.settle(h.scene)
            assertEquals("mode:NORM", food.calls.last())
            h.waitForText("Обычная")
        } finally {
            h.close()
        }
    }

    @Test
    fun savingFirstNormCreatesTheDefaultMealListOnceAndRetries(): Unit = withLocale(ru) {
        val food = FakeNorm()
        val state = FoodState()
        val h = Harness(food, state)
        try {
            h.waitForText("Как вести дневник?")
            h.clickClickableContaining("С нормой")
            h.clickText("Ввести свою")
            fillNorm(h)

            // The norm save fails after the default meal list was created.
            food.failSaveNormNext = true
            h.clickText("Сохранить")
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Не удалось сохранить изменения", h.messages.last())
            assertEquals(FoodScreen.NORM, state.screen)
            assertEquals(1, food.mealListsFlow.value.size)
            assertEquals("Обычный", food.mealListsFlow.value.single().name)
            assertEquals(defaultMeals("ru"), food.mealListsFlow.value.single().meals)
            assertNotNull(state.normUi.editor?.mealListId)

            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETUP_CHECK }
            // One default list only, even after the retry.
            assertEquals(1, food.mealListsFlow.value.size)
            assertEquals(1, food.calls.count { it.startsWith("saveMealList") })
            assertEquals(2, food.calls.count { it.startsWith("saveNorm") })
            assertEquals(food.mealListsFlow.value.single().id, food.normsFlow.value.single().mealListId)
        } finally {
            h.close()
        }
    }

    @Test
    fun secondNormInSetupCheckUsesNoScheduleAndConfirmOpensDiary(): Unit = withLocale(ru) {
        val food = FakeNorm(
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val state = FoodState(screen = FoodScreen.SETUP_CHECK)
        val h = Harness(food, state)
        try {
            h.waitForText("Всё верно?")
            h.waitForTextContaining("2\u00A0110\u00A0ккал, «Обычный», каждый день")
            h.clickText("Ещё одна норма")
            h.waitForDesc("Название нормы")
            assertTrue(h.hasText("Без расписания"))
            assertEquals(NormDays.None, state.normUi.editor?.days)
            fillNorm(h, name = "Высокая", protein = "140", fat = "55", carbs = "320")
            h.waitForText("2\u00A0335")
            h.waitForText("24% калорий")
            h.waitForText("21% калорий")
            h.waitForText("55% калорий")
            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETUP_CHECK }
            h.waitForTextContaining("2\u00A0335\u00A0ккал, «Обычный», без расписания")
            assertEquals(2, food.normsFlow.value.size)
            val second = food.normsFlow.value.last()
            assertEquals(NormDays.None, second.days)
            assertTrue(food.calls.single().endsWith(":NONE:true"))

            // Tapping a norm row opens it for correction.
            h.clickClickableContaining("Обычная")
            h.waitForDesc("Белки, число")
            h.setField("Белки, число", "150")
            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETUP_CHECK }
            assertEquals(150, food.normsFlow.value.first { it.id == "n1" }.macros.protein)
            // Days did not change, so the stored taken value stays.
            assertEquals(1L, food.normsFlow.value.first { it.id == "n1" }.taken)
            assertTrue(food.calls.last().endsWith(":EVERY_DAY:false"))

            h.clickText("Подтвердить")
            h.waitUntil { state.screen == FoodScreen.DIARY && food.modeFlow.value == FoodMode.NORM }
            assertEquals("mode:NORM", food.calls.last())
        } finally {
            h.close()
        }
    }

    @Test
    fun pickerSheetOffersDaysOneForEveryDayOrNewNorm(): Unit = withLocale(ru) {
        // All by their days: only the mode is written.
        val allFood = FakeNorm(initialNorms = listOf(usual, carbs), initialLists = listOf(usualMeals, twoLunches))
        val allState = FoodState()
        val h1 = Harness(allFood, allState)
        try {
            h1.waitForText("Как вести дневник?")
            h1.clickClickableContaining("С нормой")
            h1.waitForText("У вас уже есть нормы")
            assertTrue(allState.normUi.pickOpen)
            h1.waitForTextContaining("Все, по своим дням")
            h1.waitForTextContaining("2\u00A0110\u00A0ккал, на каждый день")
            h1.clickText("Продолжить")
            h1.waitUntil { allState.screen == FoodScreen.DIARY && allFood.modeFlow.value == FoodMode.NORM }
            assertEquals(listOf("mode:NORM"), allFood.calls)
            assertFalse(allState.normUi.pickOpen)
        } finally {
            h1.close()
        }

        // One norm for every day, with a retry that does not write the norm twice.
        val oneFood = FakeNorm(initialNorms = listOf(usual, carbs), initialLists = listOf(usualMeals, twoLunches))
        val oneState = FoodState()
        val h2 = Harness(oneFood, oneState)
        try {
            h2.waitForText("Как вести дневник?")
            h2.clickClickableContaining("С нормой")
            h2.waitForText("У вас уже есть нормы")
            h2.clickClickableContaining("Высокие углеводы")
            oneFood.failModeNext = true
            h2.clickText("Продолжить")
            h2.waitUntil { h2.messages.isNotEmpty() }
            assertEquals("Не удалось сохранить изменения", h2.messages.last())
            assertTrue(oneState.normUi.pickOpen)
            assertTrue(oneState.normUi.pickNormSaved)
            assertEquals(
                "saveNorm:n2:Высокие углеводы:${0xFFC61A}:140/55/320:ml2:EVERY_DAY:true",
                oneFood.calls.first(),
            )
            assertEquals(listOf("saveNorm:n2:Высокие углеводы:${0xFFC61A}:140/55/320:ml2:EVERY_DAY:true", "mode:NORM"), oneFood.calls)

            h2.clock.settle(h2.scene)
            h2.clickText("Продолжить")
            h2.waitUntil { oneState.screen == FoodScreen.DIARY && oneFood.modeFlow.value == FoodMode.NORM }
            assertEquals(3, oneFood.calls.size)
            assertEquals(1, oneFood.calls.count { it.startsWith("saveNorm") })
            assertEquals(NormDays.EveryDay, oneFood.normsFlow.value.first { it.id == "n2" }.days)
        } finally {
            h2.close()
        }

        // A new norm from the sheet is selected and made the norm of every day.
        val newFood = FakeNorm(initialNorms = listOf(usual), initialLists = listOf(usualMeals))
        val newState = FoodState()
        val h3 = Harness(newFood, newState)
        try {
            h3.waitForText("Как вести дневник?")
            h3.clickClickableContaining("С нормой")
            h3.waitForText("У вас уже есть нормы")
            h3.clickText("Новая норма")
            h3.waitForDesc("Название нормы")
            assertEquals(NormOrigin.PICK, newState.normUi.editor?.origin)
            assertEquals(NormDays.None, newState.normUi.editor?.days)
            fillNorm(h3, name = "Моя норма")
            h3.clickText("Сохранить")
            h3.waitUntil { newState.screen == FoodScreen.FIRST && newState.normUi.pickOpen }
            val newId = newState.normUi.pickChoice
            assertNotNull(newId)
            h3.clock.settle(h3.scene)
            h3.waitForTextContaining("Моя норма")
            h3.clickText("Продолжить")
            h3.waitUntil { newState.screen == FoodScreen.DIARY && newFood.modeFlow.value == FoodMode.NORM }
            assertEquals(NormDays.EveryDay, newFood.normsFlow.value.first { it.id == newId }.days)
        } finally {
            h3.close()
        }
    }

    @Test
    fun settingsShowsNormsMealListsOwnFoodAndTheSwitch(): Unit = withLocale(ru) {
        val curd = OwnProduct("own:1", "Творог домашний", Nutrients(1490, 140, 90, 30), 2000)
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual, carbs, fat),
            initialLists = listOf(usualMeals, twoLunches),
            initialProducts = listOf(curd),
        )
        val state = FoodState(screen = FoodScreen.SETTINGS)
        val h = Harness(food, state)
        try {
            h.waitForText("Настройка питания")
            h.waitForTextContaining("2\u00A0110\u00A0ккал, «Обычный», каждый день, кроме Пн, Ср, Сб, Вс")
            h.waitForTextContaining("2\u00A0335\u00A0ккал, «Два обеда», Пн, Ср")
            h.waitForTextContaining("2\u00A0025\u00A0ккал, «Обычный», Сб, Вс")
            h.waitForTextContaining("Завтрак, Обед, Второй обед, Ужин, Перекус")
            h.waitForText("Новая норма")
            h.waitForText("Новый список")
            h.waitForTextContaining("Всего: 1")
            h.waitForTextContaining("Творог домашний")
            h.waitForText("Считать по норме")

            // Turning counting off writes the plain mode.
            h.clock.settle(h.scene)
            val switchNode = sceneSwitch(h.scene, "Считать по норме")
            h.clickNode(switchNode)
            h.waitUntil { food.modeFlow.value == FoodMode.PLAIN }
            h.clock.settle(h.scene)
            h.waitForTextContaining("Приёмы пищи")

            // Turning it on again with norms offers the picker over the settings.
            h.clock.settle(h.scene)
            h.clickNode(sceneSwitch(h.scene, "Считать по норме"))
            h.waitForText("У вас уже есть нормы")
            assertEquals(FoodScreen.SETTINGS, state.screen)
            h.clickText("Продолжить")
            h.waitUntil {
                food.modeFlow.value == FoodMode.NORM && !state.normUi.pickOpen
            }
            h.clock.settle(h.scene)
            assertEquals(FoodScreen.SETTINGS, state.screen)
            assertEquals(listOf("mode:PLAIN", "mode:NORM"), food.calls)
        } finally {
            h.close()
        }
    }

    private fun sceneSwitch(scene: ImageComposeScene, title: String): SemanticsNode =
        scene.dnodes().firstOrNull {
            it.dtext().contains(title) &&
                SemanticsProperties.Role in it.config &&
                it.config[SemanticsProperties.Role] == Role.Switch &&
                visible(it)
        } ?: error("Switch '$title' was not found")

    @Test
    fun confirmIsDisabledWithoutAnyNorm(): Unit = withLocale(ru) {
        val food = FakeNorm(
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val state = FoodState(screen = FoodScreen.SETUP_CHECK)
        val h = Harness(food, state)
        try {
            h.waitForText("Всё верно?")
            h.clickClickableContaining("Обычная")
            h.waitForDesc("Название нормы")
            h.clickText("Удалить норму")
            h.waitForText("Удалить норму «Обычная»?")
            h.clickText("Удалить")
            h.waitUntil { food.normsFlow.value.isEmpty() }
            h.waitUntil { state.screen == FoodScreen.SETUP_CHECK }
            h.clock.settle(h.scene)
            assertTrue(h.isDisabled("Подтвердить"))
            h.clickText("Подтвердить")
            h.clock.settle(h.scene)
            assertEquals(FoodScreen.SETUP_CHECK, state.screen)
            assertEquals(listOf("deleteNorm:n1"), food.calls)
        } finally {
            h.close()
        }
    }

    @Test
    fun newNormFromSettingsGetsNoScheduleAfterTheFirst(): Unit = withLocale(ru) {
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val state = FoodState(screen = FoodScreen.SETTINGS)
        val h = Harness(food, state)
        try {
            h.waitForText("Настройка питания")
            h.clickText("Новая норма")
            h.waitForDesc("Название нормы")
            assertTrue(h.hasText("Без расписания"))
            assertEquals(NormOrigin.SETTINGS, state.normUi.editor?.origin)
            h.clickClickableContaining("Настройка питания")
            h.waitForText("Настройка питания")
            assertEquals(FoodScreen.SETTINGS, state.screen)
            assertTrue(food.calls.isEmpty())
        } finally {
            h.close()
        }
    }

    @Test
    fun mealListRulesRenamePresetReorderAddRemoveSaveAndDelete(): Unit = withLocale(ru) {
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val state = FoodState(screen = FoodScreen.SETTINGS)
        val h = Harness(food, state)
        try {
            h.waitForTextContaining("Завтрак, Обед, Ужин, Перекус")
            h.clickClickableContaining("Завтрак, Обед, Ужин, Перекус")
            h.waitForDesc("Название списка")
            assertEquals("Обычный", h.fieldText("Название списка"))
            assertEquals(
                listOf("Завтрак", "Обед", "Ужин", "Перекус"),
                h.fieldTexts("Название приёма пищи"),
            )

            // Rename in place.
            h.setFieldAt("Название приёма пищи", 0, "Завтрак дома")
            assertEquals("Завтрак дома", h.fieldTexts("Название приёма пищи").first())

            // Presets 3, 4, 6.
            h.clickText("3 раза")
            h.waitUntil { h.fieldTexts("Название приёма пищи") == listOf("Завтрак", "Обед", "Ужин") }
            h.clickText("6 раз")
            h.waitUntil { h.fieldTexts("Название приёма пищи").size == 6 }
            h.clickText("4 раза")
            h.waitUntil { h.fieldTexts("Название приёма пищи").size == 4 }

            // Add a meal and validate names.
            h.clickText("Приём пищи")
            h.waitUntil { h.fieldTexts("Название приёма пищи").size == 5 }
            h.waitForText("Введите названия приёмов пищи")
            assertTrue(h.isDisabled("Сохранить"))
            h.setFieldAt("Название приёма пищи", 4, "Полдник")
            h.waitForNoText("Введите названия приёмов пищи")
            h.setFieldAt("Название приёма пищи", 1, "завтрак")
            h.waitForText("Названия не должны повторяться")
            h.setFieldAt("Название приёма пищи", 1, "Обед")
            h.waitForNoText("Названия не должны повторяться")

            // Move by the handle action and remove a row.
            h.clock.settle(h.scene)
            val handle = h.scene.dnodeByDesc("Ужин: место 3 из 5")
            val up = handle.config[SemanticsActions.CustomActions].first { it.label == "Переместить выше" }
            assertTrue(up.action())
            h.clock.settle(h.scene)
            assertEquals(
                listOf("Завтрак", "Ужин", "Обед", "Перекус", "Полдник"),
                h.fieldTexts("Название приёма пищи"),
            )
            h.clickDesc("Ужин: убрать")
            h.waitUntil { h.fieldTexts("Название приёма пищи").size == 4 }

            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            assertEquals(
                "saveMealList:ml1:Обычный:Завтрак|Обед|Перекус|Полдник",
                food.calls.single(),
            )

            // A list used by norms cannot be deleted: the message names the norms.
            h.clock.settle(h.scene)
            h.clickClickableContaining("Завтрак, Обед, Перекус, Полдник")
            h.waitForDesc("Название списка")
            h.clickText("Удалить список")
            h.waitForText("Удалить список «Обычный»?")
            h.clickText("Удалить")
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Список используют нормы: Обычная", h.messages.last())
            assertEquals(1, food.mealListsFlow.value.size)
            assertEquals(FoodScreen.MEAL_LIST, state.screen)
            h.waitForDesc("Название списка")

            // An unused list is deleted after the question.
            h.clock.settle(h.scene)
            h.clickClickableContaining("Настройка питания")
            h.waitForText("Настройка питания")
            assertEquals(FoodScreen.SETTINGS, state.screen)
            h.clickText("Новый список")
            h.waitForDesc("Название списка")
            h.setField("Название списка", "Лёгкий")
            h.clickText("3 раза")
            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            h.waitForTextContaining("Лёгкий")
            h.clickClickableContaining("Лёгкий")
            h.waitForDesc("Название списка")
            h.clickText("Удалить список")
            h.waitForText("Удалить список «Лёгкий»?")
            h.clickText("Удалить")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            h.waitUntil { food.mealListsFlow.value.size == 1 }
            assertTrue(food.calls.any { it == "deleteMealList:ml2" || it.startsWith("deleteMealList:") })
        } finally {
            h.close()
        }
    }

    @Test
    fun deletingANormAsksFirstAndReturnsToOrigin(): Unit = withLocale(ru) {
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual, carbs),
            initialLists = listOf(usualMeals, twoLunches),
        )
        val state = FoodState(screen = FoodScreen.SETTINGS)
        val h = Harness(food, state)
        try {
            h.waitForText("Настройка питания")
            h.clickClickableContaining("Обычная")
            h.waitForDesc("Название нормы")
            h.clickText("Удалить норму")
            h.waitForText("Удалить норму «Обычная»?")
            h.waitForText("Её дни вернутся другим нормам.")
            assertTrue(food.calls.isEmpty())
            h.clickText("Оставить")
            h.waitForNoText("Удалить норму «Обычная»?")
            h.waitForDesc("Название нормы")
            assertNotNull(state.normUi.editor)

            h.clickText("Удалить норму")
            h.waitForText("Удалить норму «Обычная»?")
            h.clickText("Удалить")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            h.waitUntil { food.normsFlow.value.none { it.id == "n1" } }
            assertEquals(listOf("deleteNorm:n1"), food.calls)
        } finally {
            h.close()
        }
    }

    @Test
    fun unsavedChangesAskInNormAndMealList(): Unit = withLocale(ru) {
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val state = FoodState(screen = FoodScreen.SETTINGS)
        val h = Harness(food, state)
        try {
            h.waitForText("Настройка питания")
            h.clickClickableContaining("Обычная")
            h.waitForDesc("Белки, число")
            h.setField("Белки, число", "150")

            // Header arrow asks; staying keeps the input.
            h.clickClickableContaining("Настройка питания")
            h.waitForText("Сохранить изменения?")
            h.waitForText("Норма: Обычная")
            // The sheet has no "Вернуться" when the values are valid: back closes only the sheet.
            assertTrue(state.back())
            h.clock.settle(h.scene)
            h.waitForNoText("Сохранить изменения?")
            assertEquals(FoodScreen.NORM, state.screen)
            assertEquals("150", h.fieldText("Белки, число"))

            // Back asks again; discarding closes without a write.
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.clickText("Не сохранять")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            assertEquals(FoodScreen.SETTINGS, state.screen)
            assertTrue(food.calls.isEmpty())

            // Saving from the sheet writes and closes.
            h.clock.settle(h.scene)
            h.clickClickableContaining("Обычная")
            h.waitForDesc("Белки, число")
            h.setField("Белки, число", "150")
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            assertEquals(1, food.calls.size)
            assertTrue(food.calls.single().endsWith(":EVERY_DAY:false"))
            assertEquals(150, food.normsFlow.value.single().macros.protein)

            // A missing name blocks saving in the sheet.
            h.clock.settle(h.scene)
            h.clickClickableContaining("Обычная")
            h.waitForDesc("Название нормы")
            h.setField("Название нормы", "")
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.waitForText("Укажите название")
            h.waitForText("Не сохранять")
            h.waitForText("Вернуться")
            assertFalse(h.hasText("Сохранить"))
            h.clickText("Не сохранять")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }

            // Meal list changes ask too.
            h.clock.settle(h.scene)
            h.clickClickableContaining("Завтрак, Обед, Ужин, Перекус")
            h.waitForDesc("Название списка")
            h.setField("Название списка", "Новый")
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.waitForText("Список приёмов: Новый")
            assertTrue(state.back())
            h.clock.settle(h.scene)
            h.waitForNoText("Сохранить изменения?")
            assertEquals("Новый", h.fieldText("Название списка"))
            assertTrue(state.back())
            h.waitForText("Сохранить изменения?")
            h.clickText("Не сохранять")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            assertEquals(1, food.calls.size)
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreKeepsEveryStepAndItsInput(): Unit = withLocale(ru) {
        // Norm editor with typed values and the schedule sheet open.
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals, twoLunches),
        )
        val state = FoodState(screen = FoodScreen.NORM).apply {
            openNormEdit(usual, NormOrigin.SETTINGS)
            changeNormName("Высокие углеводы")
            changeNormFat("55")
            selectNormColor(0xFFC61A)
            selectNormMealList("ml2")
            openNormScheduleSheet()
            selectScheduleKind(ScheduleOptionKind.WEEKDAYS)
            toggleScheduleWeekday(DayOfWeek.FRIDAY)
        }
        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        val h = Harness(food, restored)
        try {
            // The screen under an open sheet is hidden: check the sheet and the state only.
            assertTrue(restored.normUi.editor?.scheduleSheet == true)
            assertEquals(
                ScheduleDraft(ScheduleOptionKind.WEEKDAYS, weekdays = setOf(DayOfWeek.FRIDAY)),
                restored.normUi.editor?.scheduleDraft,
            )
            h.waitForText("Расписание")
            assertTrue(restored.back())
            h.clock.settle(h.scene)
            assertFalse(assertNotNull(restored.normUi.editor).scheduleSheet)
            h.waitForDesc("Название нормы")
            assertEquals("Высокие углеводы", h.fieldText("Название нормы"))
            assertEquals("55", h.fieldText("Жиры, число"))
        } finally {
            h.close()
        }

        // Meal list editor with reordered rows and a pasted name.
        val mealState = FoodState(screen = FoodScreen.SETTINGS).apply {
            openMealListEdit(usualMeals, MealListOrigin.SETTINGS)
            changeMealListName("Два обеда")
            changeMealListRow("m1", "Второй завтрак")
            moveMealListRowById("m0", 2)
        }
        val savedMeal = with(FoodState.Saver) {
            with(SaverScope { true }) { save(mealState) }
        }
        val restoredMeal = assertNotNull(FoodState.Saver.restore(assertNotNull(savedMeal)))
        val h2 = Harness(food, restoredMeal)
        try {
            h2.waitForDesc("Название списка")
            assertEquals("Два обеда", h2.fieldText("Название списка"))
            assertEquals(
                listOf("Второй завтрак", "Ужин", "Завтрак", "Перекус"),
                h2.fieldTexts("Название приёма пищи"),
            )
        } finally {
            h2.close()
        }

        // The picker sheet open with a chosen norm.
        val pickState = FoodState().apply {
            openPickNorm(fromSettings = false)
            selectPickNorm("n1")
        }
        val savedPick = with(FoodState.Saver) {
            with(SaverScope { true }) { save(pickState) }
        }
        val restoredPick = assertNotNull(FoodState.Saver.restore(assertNotNull(savedPick)))
        val h3 = Harness(food, restoredPick)
        try {
            h3.waitForText("У вас уже есть нормы")
            assertTrue(restoredPick.normUi.pickOpen)
            assertEquals("n1", restoredPick.normUi.pickChoice)
            assertFalse(restoredPick.normUi.pickNormSaved)
            h3.clickText("Продолжить")
            h3.waitUntil {
                restoredPick.screen == FoodScreen.DIARY && food.modeFlow.value == FoodMode.NORM
            }
            assertEquals(1, food.calls.count { it.startsWith("saveNorm") })
        } finally {
            h3.close()
        }

        // The check step restores and confirms.
        val setupFood = FakeNorm(
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val setupState = FoodState(screen = FoodScreen.SETUP_CHECK)
        val savedSetup = with(FoodState.Saver) {
            with(SaverScope { true }) { save(setupState) }
        }
        val restoredSetup = assertNotNull(FoodState.Saver.restore(assertNotNull(savedSetup)))
        val h4 = Harness(setupFood, restoredSetup)
        try {
            h4.waitForText("Всё верно?")
            h4.clickText("Подтвердить")
            h4.waitUntil {
                restoredSetup.screen == FoodScreen.DIARY && setupFood.modeFlow.value == FoodMode.NORM
            }
        } finally {
            h4.close()
        }
    }

    @Test
    fun savedAppStateKeepsNormEditorAsTheLastFoodElement(): Unit = withLocale(ru) {
        val state = AppState()
        state.openFood()
        state.food.openNormEdit(usual, NormOrigin.SETTINGS)
        state.food.changeNormProtein("150")
        state.food.openNormUnsaved()

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = assertNotNull(saved) as List<*>
        val foodValues = values[values.lastIndex - 1] as List<*>
        assertTrue(foodValues.last() is List<*>)
        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.Food, restored.screen)
        assertEquals(state.food.normUi, restored.food.normUi)
        assertTrue(assertNotNull(restored.food.normUi.editor).unsavedAsk)
    }

    @Test
    fun doubleTapWritesOnceAndAFailedWriteKeepsInput(): Unit = withLocale(ru) {
        // Norm save writes once and keeps the input on failure.
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val state = FoodState(screen = FoodScreen.NORM).apply {
            openNewNorm(NormOrigin.SETTINGS, "ml1", false, emptyList())
            changeNormName("Новая")
            changeNormProtein("100")
        }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Название нормы")
            food.gate = CompletableDeferred()
            h.clock.settle(h.scene)
            h.clickText("Сохранить")
            h.waitUntil { food.calls.isNotEmpty() }
            h.clickText("Сохранить")
            assertEquals(1, food.calls.size)
            food.gate?.complete(Unit)
            food.gate = null
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            assertEquals(1, food.calls.size)
            assertEquals("Новая", food.normsFlow.value.last().name)
        } finally {
            h.close()
        }

        val failFood = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val failState = FoodState(screen = FoodScreen.NORM).apply {
            openNewNorm(NormOrigin.SETTINGS, "ml1", false, emptyList())
            changeNormName("Новая")
            changeNormProtein("100")
        }
        val h2 = Harness(failFood, failState)
        try {
            h2.waitForDesc("Название нормы")
            failFood.failNext = true
            h2.clickText("Сохранить")
            h2.waitUntil { h2.messages.isNotEmpty() }
            assertEquals("Не удалось сохранить изменения", h2.messages.last())
            assertEquals(FoodScreen.NORM, failState.screen)
            assertEquals("100", h2.fieldText("Белки, число"))
            assertNotNull(failState.normUi.editor)
        } finally {
            h2.close()
        }

        // The picker continuation writes once too.
        val pickFood = FakeNorm(
            initialNorms = listOf(usual, carbs),
            initialLists = listOf(usualMeals, twoLunches),
        )
        val pickState = FoodState().apply {
            openPickNorm(fromSettings = false)
            selectPickNorm("n2")
        }
        val h3 = Harness(pickFood, pickState)
        try {
            h3.waitForText("У вас уже есть нормы")
            pickFood.gate = CompletableDeferred()
            h3.clock.settle(h3.scene)
            h3.clickText("Продолжить")
            h3.waitUntil { pickFood.calls.isNotEmpty() }
            h3.clickText("Продолжить")
            assertEquals(1, pickFood.calls.count { it.startsWith("saveNorm") })
            pickFood.gate?.complete(Unit)
            pickFood.gate = null
            h3.waitUntil { pickState.screen == FoodScreen.DIARY && pickFood.modeFlow.value == FoodMode.NORM }
            assertEquals(1, pickFood.calls.count { it.startsWith("saveNorm") })
            assertEquals(1, pickFood.calls.count { it == "mode:NORM" })
        } finally {
            h3.close()
        }
    }

    @Test
    fun scheduleSheetEditsWeekdaysWithoutWritingUntilSave(): Unit = withLocale(ru) {
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual, carbs, fat),
            initialLists = listOf(usualMeals, twoLunches),
        )
        val state = FoodState().apply { openNormEdit(carbs, NormOrigin.SETTINGS) }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Название нормы")
            h.waitForTextContaining("Пн, Ср")
            h.clickClickableContaining("Дни недели")
            h.waitForText("Расписание")
            h.waitForText("Каждый день")
            h.waitForText("По тренировкам")
            h.waitForText("Свои даты")
            h.waitForText("Без расписания")
            h.waitForText("Уже заняты:")
            h.waitForDesc("Вторник, занят: Обычная")
            h.waitForDesc("Суббота, занят: Высокие жиры")
            // Monday and Wednesday are the norm's own days: no other norm is named.
            h.waitForDesc("Понедельник")
            h.waitForDesc("Среда")

            h.clickDesc("Пятница, занят: Обычная")
            h.clickDesc("Понедельник")
            assertEquals(
                setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
                state.normUi.editor?.scheduleDraft?.weekdays,
            )
            // Nothing changes in the norm draft before Готово.
            assertEquals(carbs.days, state.normUi.editor?.days)
            h.clickText("Готово")
            h.waitForNoText("Готово")
            assertEquals(
                NormDays.Weekdays(setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
                state.normUi.editor?.days,
            )
            h.waitForTextContaining("Ср, Пт")
            assertTrue(food.calls.isEmpty())

            // Closing the sheet without Готово discards the choice.
            h.clickClickableContaining("Дни недели")
            h.waitForText("Готово")
            h.clickText("По тренировкам")
            h.clickDesc("День тренировки")
            assertTrue(assertNotNull(state.normUi.editor?.scheduleDraft).training)
            assertTrue(state.back())
            h.clock.settle(h.scene)
            h.waitForNoText("Готово")
            assertEquals(
                NormDays.Weekdays(setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
                state.normUi.editor?.days,
            )
            assertTrue(food.calls.isEmpty())
        } finally {
            h.close()
        }
    }

    @Test
    fun scheduleSheetTrainingAndDatesRules(): Unit = withLocale(ru) {
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual, carbs),
            initialLists = listOf(usualMeals, twoLunches),
        )
        food.trainingDaysFlow.value = { day -> day == LocalDate(2026, 12, 25) }
        val state = FoodState().apply { openNormEdit(carbs, NormOrigin.SETTINGS) }
        val h = Harness(food, state)
        try {
            h.waitForDesc("Название нормы")
            h.clickClickableContaining("Дни недели")
            h.waitForText("Расписание")
            h.clickText("По тренировкам")
            h.waitForDesc("День тренировки, занят: Обычная")
            h.waitForDesc("День отдыха, занят: Обычная")
            h.clickDesc("День тренировки, занят: Обычная")
            h.waitForText("День тренировки")
            h.clickText("Готово")
            h.waitForNoText("Готово")
            assertEquals(
                NormDays.ByTraining(training = true, rest = false),
                state.normUi.editor?.days,
            )
            h.waitForTextContaining("По тренировкам")
            h.waitForTextContaining("тренировки")
        } finally {
            h.close()
        }

        // Own dates: the calendar starts at today's month, past days are disabled.
        val dateFood = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(carbs),
            initialLists = listOf(twoLunches),
        )
        val dateState = FoodState().apply { openNormEdit(carbs, NormOrigin.SETTINGS) }
        val h2 = Harness(dateFood, dateState)
        try {
            h2.waitForDesc("Название нормы")
            h2.clickClickableContaining("Дни недели")
            h2.waitForText("Расписание")
            h2.clickText("Свои даты")
            h2.waitForText("Декабрь 2026")
            val previous = h2.scene.dnodeByDesc("Предыдущий месяц")
            assertTrue(SemanticsProperties.Disabled in previous.config)
            h2.clickDesc("23 декабря")
            assertTrue(assertNotNull(dateState.normUi.editor?.scheduleDraft).dates.isEmpty())
            h2.clickDesc("24 декабря")
            assertEquals(
                setOf(LocalDate(2026, 12, 24)),
                dateState.normUi.editor?.scheduleDraft?.dates,
            )
            h2.clickDesc("Следующий месяц")
            h2.waitForText("Январь 2027")
            h2.clickDesc("7 января")
            assertEquals(
                setOf(LocalDate(2026, 12, 24), LocalDate(2027, 1, 7)),
                dateState.normUi.editor?.scheduleDraft?.dates,
            )
            h2.clickText("Готово")
            h2.waitForNoText("Готово")
            assertEquals(
                NormDays.Dates(setOf(LocalDate(2026, 12, 24), LocalDate(2027, 1, 7))),
                dateState.normUi.editor?.days,
            )
            h2.waitForTextContaining("Свои даты")
            h2.waitForTextContaining("выбранные даты")

            // The only other norm is this norm itself, so it saves at once.
            h2.clickText("Сохранить")
            h2.waitUntil { dateState.screen == FoodScreen.SETTINGS }
            assertEquals(1, dateFood.calls.size)
            assertTrue(dateFood.calls.single().endsWith(":DATES:2026-12-24,2027-01-07:true"))
        } finally {
            h2.close()
        }
    }

    @Test
    fun clashAsksAfterSaveAndBothAnswersWork(): Unit = withLocale(ru) {
        // "Choose other days" returns to the schedule sheet and saves later without a question.
        val food = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val state = FoodState(screen = FoodScreen.SETTINGS)
        val h = Harness(food, state)
        try {
            h.waitForText("Настройка питания")
            h.clickText("Новая норма")
            h.waitForDesc("Название нормы")
            fillNorm(h, name = "Тренировка", protein = "140", fat = "55", carbs = "320")
            h.clickClickableContaining("Без расписания")
            h.waitForText("Расписание")
            h.clickText("Дни недели")
            h.clickDesc("Понедельник, занят: Обычная")
            h.clickDesc("Среда, занят: Обычная")
            h.clickText("Готово")
            h.waitForNoText("Готово")
            h.waitForTextContaining("Пн, Ср")

            h.clickText("Сохранить")
            h.waitForText("Дни пересекаются")
            h.waitForText("На один день нужна одна норма. Сейчас заняты:")
            h.waitForText("Обычная")
            h.waitForText("Пн, Ср")
            h.waitForText("Отдать норме «Тренировка»")
            h.waitForText("Выбрать другие дни")
            assertTrue(food.calls.isEmpty())
            assertTrue(assertNotNull(state.normUi.editor).clashAsk)

            h.clickText("Выбрать другие дни")
            h.waitForText("Расписание")
            h.waitForText("Готово")
            assertFalse(assertNotNull(state.normUi.editor).clashAsk)
            assertTrue(assertNotNull(state.normUi.editor).scheduleSheet)
            h.clickText("Без расписания")
            h.clickText("Готово")
            h.waitForNoText("Готово")
            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            assertEquals(1, food.calls.size)
            assertTrue(food.calls.single().endsWith(":NONE:true"))
            assertEquals(NormDays.None, food.normsFlow.value.last().days)
        } finally {
            h.close()
        }

        // "Give to this norm" writes the norm once.
        val giveFood = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual),
            initialLists = listOf(usualMeals),
        )
        val giveState = FoodState().apply {
            openNewNorm(NormOrigin.SETTINGS, "ml1", firstNorm = false, usedColors = listOf(usual.color))
            changeNormName("Тренировка")
            changeNormProtein("140")
            changeNormFat("55")
            changeNormCarbs("320")
            openNormScheduleSheet()
            selectScheduleKind(ScheduleOptionKind.WEEKDAYS)
            toggleScheduleWeekday(DayOfWeek.MONDAY)
            finishNormSchedule()
        }
        val h2 = Harness(giveFood, giveState)
        try {
            h2.waitForTextContaining("Пн")
            h2.clickText("Сохранить")
            h2.waitForText("Отдать норме «Тренировка»")
            h2.clickText("Отдать норме «Тренировка»")
            h2.waitUntil { giveState.screen == FoodScreen.SETTINGS }
            assertEquals(1, giveFood.calls.size)
            assertTrue(giveFood.calls.single().startsWith("saveNorm::Тренировка:"))
            assertTrue(giveFood.calls.single().endsWith(":WEEKDAYS:MONDAY:true"))
            val saved = giveFood.normsFlow.value.last()
            assertEquals(NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), saved.days)
            assertEquals(2L, saved.taken)
        } finally {
            h2.close()
        }
    }

    @Test
    fun noClashQuestionWithoutARealClash(): Unit = withLocale(ru) {
        // Days did not change: saving edits asks nothing and keeps the taken value.
        val unchangedFood = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(usual, carbs),
            initialLists = listOf(usualMeals, twoLunches),
        )
        val unchangedState = FoodState().apply { openNormEdit(carbs, NormOrigin.SETTINGS) }
        val h = Harness(unchangedFood, unchangedState)
        try {
            h.waitForDesc("Белки, число")
            h.setField("Белки, число", "150")
            h.clickText("Сохранить")
            h.waitUntil { unchangedState.screen == FoodScreen.SETTINGS }
            assertEquals(1, unchangedFood.calls.size)
            assertTrue(unchangedFood.calls.single().endsWith(":WEEKDAYS:MONDAY,WEDNESDAY:false"))
            assertEquals(2L, unchangedFood.normsFlow.value.first { it.id == "n2" }.taken)
        } finally {
            h.close()
        }

        // Changed days that no other norm owns save without a question.
        val freeFood = FakeNorm(
            initialMode = FoodMode.NORM,
            initialNorms = listOf(carbs),
            initialLists = listOf(twoLunches),
        )
        val freeState = FoodState().apply {
            openNewNorm(NormOrigin.SETTINGS, "ml2", firstNorm = false, usedColors = listOf(carbs.color))
            changeNormName("Пятница")
            changeNormProtein("100")
            openNormScheduleSheet()
            selectScheduleKind(ScheduleOptionKind.WEEKDAYS)
            toggleScheduleWeekday(DayOfWeek.FRIDAY)
            finishNormSchedule()
        }
        val h2 = Harness(freeFood, freeState)
        try {
            h2.waitForDesc("Название нормы")
            h2.clickText("Сохранить")
            h2.waitUntil { freeState.screen == FoodScreen.SETTINGS }
            assertEquals(1, freeFood.calls.size)
            assertTrue(freeFood.calls.single().endsWith(":WEEKDAYS:FRIDAY:true"))
        } finally {
            h2.close()
        }
    }
}

private fun daysCode(days: NormDays): String = when (days) {
    NormDays.EveryDay -> "EVERY_DAY"
    NormDays.None -> "NONE"
    is NormDays.Weekdays -> "WEEKDAYS:" + days.days.sortedBy { it.isoDayNumber }
        .joinToString(",") { it.name }
    is NormDays.ByTraining -> "BY_TRAINING:${days.training}:${days.rest}"
    is NormDays.Dates -> "DATES:" + days.dates.sorted().joinToString(",")
}
