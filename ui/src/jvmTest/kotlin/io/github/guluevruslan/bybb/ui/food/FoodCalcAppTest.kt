package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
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

class FoodCalcAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)

    private val profile = BodyProfile(
        sex = Sex.FEMALE,
        birthDate = LocalDate(1996, 1, 19),
        heightMillimetres = 1680,
    )

    private val records = listOf(
        BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 1, 19), 68000),
        BodyRecord(BodyMetric.FAT, LocalDate(2026, 1, 19), 250),
    )

    private val usual = Norm(
        id = "n1",
        name = "Обычная",
        color = 0x1F3FD6,
        macros = Macros(140, 70, 230),
        mealListId = "ml1",
        days = NormDays.EveryDay,
        taken = 1L,
    )

    private val usualMeals = MealList("ml1", "Обычный", listOf("Завтрак", "Обед", "Ужин", "Перекус"))

    private class FakeCalc(
        initialProfile: BodyProfile = BodyProfile(),
        initialRecords: List<BodyRecord> = emptyList(),
        initialNorms: List<Norm> = emptyList(),
        initialLists: List<MealList> = emptyList(),
    ) {
        val profileFlow = MutableStateFlow(initialProfile)
        val recordsFlow = MutableStateFlow(initialRecords)
        val normsFlow = MutableStateFlow(initialNorms)
        val mealListsFlow = MutableStateFlow(initialLists)
        val modeFlow = MutableStateFlow<FoodMode?>(null)
        val plainMealsFlow = MutableStateFlow(listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        val productsFlow = MutableStateFlow(emptyList<OwnProduct>())
        val dishesFlow = MutableStateFlow(emptyList<Dish>())
        val historyFlow = MutableStateFlow(emptyList<UsedFood>())
        val calls = mutableListOf<String>()
        val writes = mutableListOf<BodyWrite>()
        var gate: CompletableDeferred<Unit>? = null
        var failBodyNext = false
        private var normSeq = 1
        private var listSeq = 1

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
            bodyProfile = profileFlow,
            bodyRecords = recordsFlow,
            saveBody = { write ->
                calls += "saveBody"
                gate?.await()
                if (failBodyNext) {
                    failBodyNext = false
                    throw IllegalStateException("Write failed")
                }
                writes += write
                val current = profileFlow.value
                profileFlow.value = BodyProfile(
                    sex = write.sex ?: current.sex,
                    birthDate = write.birthDate ?: current.birthDate,
                    heightMillimetres = write.heightMillimetres ?: current.heightMillimetres,
                )
                write.bodyDay?.let { day ->
                    val added = buildList {
                        write.weightGrams?.let {
                            add(BodyRecord(metric = BodyMetric.WEIGHT, day = day, value = it))
                        }
                        write.bodyFatTenthsPercent?.let {
                            add(BodyRecord(metric = BodyMetric.FAT, day = day, value = it))
                        }
                    }
                    recordsFlow.value = recordsFlow.value + added
                }
            },
            saveNorm = { id, name, color, macros, mealListId, days, _ ->
                calls += "saveNorm:$name:${macros.protein}/${macros.fat}/${macros.carbs}:${
                    daysName(days)
                }"
                val normId = id ?: "n-new${normSeq++}"
                val lastTaken = normsFlow.value.maxOfOrNull { it.taken } ?: 0L
                val saved = Norm(
                    id = normId,
                    name = name.trim(),
                    color = color,
                    macros = macros,
                    mealListId = mealListId,
                    days = days,
                    taken = lastTaken + 1,
                )
                normsFlow.value = normsFlow.value.filterNot { it.id == normId } + saved
                normId
            },
            saveMealList = { list ->
                val listId = list.id.ifBlank { "ml-new${listSeq++}" }
                val saved = list.copy(id = listId, name = list.name.trim())
                mealListsFlow.value = mealListsFlow.value.filterNot { it.id == listId } + saved
                listId
            },
            setMode = { mode ->
                calls += "mode:${mode?.name}"
                modeFlow.value = mode
            },
            setPlainMeals = { meals ->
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
        val food: FakeCalc,
        val state: FoodState = FoodState(screen = FoodScreen.SETUP),
    ) {
        val clock = Clock()
        val messages = mutableListOf<String>()
        val scene: ImageComposeScene

        init {
            scene = testScene(width = 390, height = 1600, density = Density(1f)) {
                BybbTheme(dark = false) {
                    FoodHost(
                        state = state,
                        source = food.source,
                        actions = foodActionsFor(food.source),
                        language = "ru",
                        today = today,
                        onMessage = { messages += it },
                        onCalendar = {},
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
            scene.nodes().any { it.text() == text && visible(it) }

        fun hasTextContaining(text: String): Boolean =
            scene.nodes().any { it.text().contains(text) && visible(it) }

        fun waitForText(text: String) = waitUntil { hasText(text) }

        fun waitForTextContaining(text: String) = waitUntil { hasTextContaining(text) }

        fun waitForNoText(text: String) = waitUntil { !hasText(text) }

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

        fun nodeContaining(text: String): SemanticsNode {
            waitUntil {
                scene.nodes().any { it.text().contains(text) && visible(it) }
            }
            return scene.nodes().first { it.text().contains(text) && visible(it) }
        }

        fun clickSwitch(text: String) {
            waitUntil {
                scene.nodes().any {
                    it.text() == text &&
                        SemanticsProperties.Role in it.config &&
                        it.config[SemanticsProperties.Role] == Role.Switch &&
                        visible(it)
                }
            }
            clock.settle(scene)
            val node = scene.nodes().first {
                it.text() == text &&
                    SemanticsProperties.Role in it.config &&
                    it.config[SemanticsProperties.Role] == Role.Switch &&
                    visible(it)
            }
            clickNode(node)
            clock.settle(scene)
        }

        fun setField(description: String, text: String) {
            waitForDesc(description)
            clock.settle(scene)
            val node = scene.nodes().first { it.description() == description && visible(it) }
            val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
            assertTrue(result == true, "Could not set the field '$description'")
            clock.settle(scene)
        }

        fun fieldText(description: String): String =
            scene.nodes()
                .filter {
                    it.description() == description && visible(it) && SemanticsProperties.EditableText in it.config
                }
                .map { it.config[SemanticsProperties.EditableText].text }
                .first()

        fun isDisabled(text: String): Boolean {
            val node = scene.nodes().firstOrNull { it.text() == text && visible(it) }
                ?: error("Node '$text' was not found")
            return SemanticsProperties.Disabled in node.config
        }
    }

    private fun visible(node: SemanticsNode): Boolean =
        node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f

    @Test
    fun fromSetupCalculatesFromParametersAndTakesTheNorm(): Unit = withLocale(ru) {
        val food = FakeCalc(profile, records)
        val state = FoodState(screen = FoodScreen.SETUP)
        val h = Harness(food, state)
        try {
            h.waitForText("Ваша норма")
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            assertEquals(FoodScreen.CALC, state.screen)
            h.waitForText("Женщина, 30 лет, 168 см, 68 кг")
            h.waitForText("Вес и процент жира (25%) от 19 января")
            h.setField("Желаемый вес, число", "62")
            h.waitForText("1\u00A0419\u00A0ккал")
            h.waitForText("Б\u00A0111  Ж\u00A055  У\u00A0120")
            h.waitForText("Цель 62 кг примерно через 13 недель")
            h.waitForText("Покой 1\u00A0419\u00A0ккал · Поддержание 1\u00A0951\u00A0ккал")
            assertTrue(h.hasText("Взять эту норму"))
            assertFalse(h.isDisabled("Взять эту норму"))

            h.clickText("Взять эту норму")
            h.waitUntil { state.screen == FoodScreen.NORM }
            assertNull(state.calc.ui)
            assertTrue(food.calls.isEmpty())
            h.waitForDesc("Название нормы")
            assertEquals("111", h.fieldText("Белки, число"))
            assertEquals("55", h.fieldText("Жиры, число"))
            assertEquals("120", h.fieldText("Углеводы, число"))
            val editor = assertNotNull(state.norm.editor)
            assertEquals(NormOrigin.SETUP, editor.origin)
            assertEquals(NormDays.EveryDay, editor.days)
            assertNull(editor.mealListId)

            // The setup continues to the diary with the calculated norm.
            h.setField("Название нормы", "Расчётная")
            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETUP_CHECK }
            val saved = food.normsFlow.value.single()
            assertEquals("Расчётная", saved.name)
            assertEquals(Macros(111, 55, 120), saved.macros)
            assertEquals(NormDays.EveryDay, saved.days)
            assertEquals("ml-new1", saved.mealListId)
            h.waitForText("Всё верно?")
            h.waitForTextContaining("1\u00A0419\u00A0ккал, «Обычный», каждый день")
            h.clickText("Подтвердить")
            h.waitUntil { state.screen == FoodScreen.DIARY && food.modeFlow.value == FoodMode.NORM }
            assertEquals("mode:NORM", food.calls.last())
        } finally {
            h.close()
        }
    }

    @Test
    fun fromNormScreenFillsTheOpenNorm(): Unit = withLocale(ru) {
        val food = FakeCalc(profile, records, initialNorms = listOf(usual), initialLists = listOf(usualMeals))
        val state = FoodState(screen = FoodScreen.SETTINGS)
        state.openNormEdit(usual, NormOrigin.SETTINGS)
        val h = Harness(food, state)
        try {
            h.waitForDesc("Белки, число")
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            h.setField("Желаемый вес, число", "62")
            h.waitForText("1\u00A0419\u00A0ккал")
            h.clickText("Взять эту норму")
            h.waitUntil { state.screen == FoodScreen.NORM }
            assertNull(state.calc.ui)
            assertTrue(food.calls.isEmpty())
            assertEquals("111", h.fieldText("Белки, число"))
            assertEquals("55", h.fieldText("Жиры, число"))
            assertEquals("120", h.fieldText("Углеводы, число"))
            assertEquals("n1", assertNotNull(state.norm.editor).editId)

            h.clickText("Сохранить")
            h.waitUntil { state.screen == FoodScreen.SETTINGS }
            assertEquals("saveNorm:Обычная:111/55/120:EVERY_DAY", food.calls.single())
        } finally {
            h.close()
        }
    }

    @Test
    fun handCalculationWritesParametersOnlyOnApplyAndOnce(): Unit = withLocale(ru) {
        val food = FakeCalc(profile, records)
        val state = FoodState(screen = FoodScreen.SETUP)
        val h = Harness(food, state)
        try {
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            h.clickText("Ввести вручную")
            h.waitForDesc("Возраст, число")
            assertEquals("30", h.fieldText("Возраст, число"))
            assertEquals("168", h.fieldText("Рост, число"))
            assertEquals("68", h.fieldText("Вес, число"))
            h.setField("Желаемый вес, число", "62")
            h.waitForText("1\u00A0419\u00A0ккал")
            assertTrue(food.calls.isEmpty())
            // Only the changed weight is written; age, height and sex stay as they are.
            h.setField("Вес, число", "69")
            h.waitForText("1\u00A0429\u00A0ккал")

            // A double tap writes once.
            h.clock.settle(h.scene)
            food.gate = CompletableDeferred()
            h.clickText("Взять эту норму")
            h.waitUntil { food.calls.isNotEmpty() }
            h.clock.settle(h.scene)
            val takeNode = h.nodeContaining("Взять эту норму")
            h.clickNode(takeNode)
            assertEquals(1, food.calls.count { it == "saveBody" })
            food.gate?.complete(Unit)
            food.gate = null
            h.waitUntil { state.screen == FoodScreen.NORM }
            assertEquals(1, food.calls.count { it == "saveBody" })
            assertEquals(
                BodyWrite(
                    weightGrams = 69000,
                    bodyDay = today,
                ),
                food.writes.single(),
            )
            h.waitForDesc("Название нормы")
            assertEquals("111", h.fieldText("Белки, число"))
            assertEquals("55", h.fieldText("Жиры, число"))
            assertEquals("123", h.fieldText("Углеводы, число"))
        } finally {
            h.close()
        }
    }

    @Test
    fun updateParametersSwitchOffWritesNothing(): Unit = withLocale(ru) {
        val food = FakeCalc(profile, records)
        val state = FoodState(screen = FoodScreen.SETUP)
        val h = Harness(food, state)
        try {
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            h.clickText("Ввести вручную")
            h.waitForDesc("Возраст, число")
            h.clickSwitch("Обновить и в «Состоянии тела»")
            assertEquals(false, assertNotNull(state.calc.ui).updateParams)
            h.setField("Желаемый вес, число", "62")
            h.setField("Вес, число", "69")
            h.waitForText("1\u00A0429\u00A0ккал")
            h.clickText("Взять эту норму")
            h.waitUntil { state.screen == FoodScreen.NORM }
            assertTrue(food.calls.isEmpty())
            assertTrue(food.writes.isEmpty())
        } finally {
            h.close()
        }
    }

    @Test
    fun updateParametersRowIsASwitchToggledByItsTextAndKeptAfterRotation(): Unit = withLocale(ru) {
        val food = FakeCalc(profile, records)
        val state = FoodState(screen = FoodScreen.SETUP)
        val h = Harness(food, state)
        try {
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            h.clickText("Ввести вручную")
            h.waitForDesc("Возраст, число")
            val label = "Обновить и в «Состоянии тела»"
            fun switchNode(harness: Harness): SemanticsNode {
                harness.waitUntil {
                    harness.scene.nodes().any {
                        it.text() == label &&
                            it.config.valueOrNull(SemanticsProperties.Role) == Role.Switch &&
                            visible(it)
                    }
                }
                harness.clock.settle(harness.scene)
                return harness.scene.nodes().first {
                    it.text() == label &&
                        it.config.valueOrNull(SemanticsProperties.Role) == Role.Switch &&
                        visible(it)
                }
            }
            val row = switchNode(h)
            assertEquals(
                ToggleableState.On,
                row.config[SemanticsProperties.ToggleableState],
            )
            h.clock.click(h.scene, row.boundsInRoot.left + 24f, row.boundsInRoot.center.y)
            h.waitUntil { state.calc.ui?.updateParams == false }
            h.clock.settle(h.scene)
            val off = switchNode(h)
            assertEquals(
                ToggleableState.Off,
                off.config[SemanticsProperties.ToggleableState],
            )

            val saved = with(FoodState.Saver) {
                with(SaverScope { true }) { save(state) }
            }
            h.close()
            val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
            val rotated = Harness(food, restored)
            try {
                rotated.waitForDesc("Возраст, число")
                val after = switchNode(rotated)
                assertEquals(false, assertNotNull(restored.calc.ui).updateParams)
                assertEquals(
                    ToggleableState.Off,
                    after.config[SemanticsProperties.ToggleableState],
                )
            } finally {
                rotated.close()
            }
        } finally {
            h.close()
        }
    }

    @Test
    fun failedBodyWriteShowsMessageAndKeepsInputForRetry(): Unit = withLocale(ru) {
        val food = FakeCalc(profile, records)
        val state = FoodState(screen = FoodScreen.SETUP)
        val h = Harness(food, state)
        try {
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            h.clickText("Ввести вручную")
            h.waitForDesc("Возраст, число")
            h.setField("Желаемый вес, число", "62")
            h.setField("Вес, число", "69")
            h.waitForText("1\u00A0429\u00A0ккал")
            food.failBodyNext = true
            h.clickText("Взять эту норму")
            h.waitUntil { h.messages.isNotEmpty() }
            assertEquals("Не удалось сохранить изменения", h.messages.last())
            assertEquals(FoodScreen.CALC, state.screen)
            assertNotNull(state.calc.ui)
            assertEquals("62", h.fieldText("Желаемый вес, число"))
            assertEquals("30", h.fieldText("Возраст, число"))

            h.clock.settle(h.scene)
            h.clickText("Взять эту норму")
            h.waitUntil { state.screen == FoodScreen.NORM }
            assertEquals(2, food.calls.count { it == "saveBody" })
            assertEquals(1, food.writes.size)
        } finally {
            h.close()
        }
    }

    @Test
    fun katchIsDimmedWithoutFatAndSelectableWithIt(): Unit = withLocale(ru) {
        val noFat = records.filterNot { it.metric == BodyMetric.FAT }
        val dimFood = FakeCalc(profile, noFat)
        val dimState = FoodState(screen = FoodScreen.SETUP)
        val h1 = Harness(dimFood, dimState)
        try {
            h1.clickText("Рассчитать")
            h1.waitForText("Калькулятор")
            h1.clock.settle(h1.scene)
            val katch = h1.nodeContaining("Кетч – МакАрдл")
            assertTrue(SemanticsProperties.Disabled in katch.config)
            h1.clickNode(katch)
            h1.clock.settle(h1.scene)
            assertEquals(Formula.MIFFLIN, assertNotNull(dimState.calc.ui).formula)
            h1.setField("Желаемый вес, число", "62")
            h1.waitForText("1\u00A0419\u00A0ккал")

            h1.clickText("Ввести вручную")
            val handKatch = h1.nodeContaining("Кетч – МакАрдл")
            assertTrue(SemanticsProperties.Disabled in handKatch.config)
        } finally {
            h1.close()
        }

        val food = FakeCalc(profile, records)
        val state = FoodState(screen = FoodScreen.SETUP)
        val h2 = Harness(food, state)
        try {
            h2.clickText("Рассчитать")
            h2.waitForText("Калькулятор")
            h2.clickClickableContaining("Кетч – МакАрдл")
            assertEquals(Formula.KATCH, assertNotNull(state.calc.ui).formula)
            h2.setField("Желаемый вес, число", "62")
            h2.waitForText("1\u00A0473\u00A0ккал")
            h2.waitForText("Б\u00A0111  Ж\u00A055  У\u00A0134")
        } finally {
            h2.close()
        }
    }

    @Test
    fun missingDataAsksForItAndHandStillWorks(): Unit = withLocale(ru) {
        val food = FakeCalc()
        val state = FoodState(screen = FoodScreen.SETUP)
        val h = Harness(food, state)
        try {
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            h.waitForText("Нет данных")
            h.waitForText("В «Состоянии тела» не хватает: пол, дата рождения, рост, вес")
            assertTrue(h.isDisabled("Взять эту норму"))
            assertFalse(h.hasTextContaining("ккал"))

            h.clickText("Ввести вручную")
            h.waitForDesc("Возраст, число")
            h.waitForText("Заполните: пол, возраст, рост, вес")
            h.clickText("Женщина")
            h.waitForText("Заполните: возраст, рост, вес")
            h.setField("Возраст, число", "30")
            h.setField("Рост, число", "168")
            h.setField("Вес, число", "68")
            h.setField("Желаемый вес, число", "62")
            h.waitForText("1\u00A0419\u00A0ккал")
            h.waitForNoText("Заполните: возраст, рост, вес")
            assertFalse(h.isDisabled("Взять эту норму"))
        } finally {
            h.close()
        }
    }

    @Test
    fun minorAgeShowsTheAdultNote(): Unit = withLocale(ru) {
        val minorProfile = profile.copy(birthDate = LocalDate(2009, 1, 1))
        val food = FakeCalc(minorProfile, records)
        val state = FoodState(screen = FoodScreen.SETUP)
        val h = Harness(food, state)
        try {
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            h.waitForText("Женщина, 17 лет, 168 см, 68 кг")
            h.setField("Желаемый вес, число", "62")
            h.waitForText("Расчёт для взрослых. Если вам меньше 18 лет, норму лучше подобрать с врачом.")
            assertFalse(h.isDisabled("Взять эту норму"))
        } finally {
            h.close()
        }
    }

    @Test
    fun unsavedInputSurvivesSourceSwitchAndRestore(): Unit = withLocale(ru) {
        val food = FakeCalc(profile, records)
        val state = FoodState(screen = FoodScreen.SETUP)
        val h = Harness(food, state)
        try {
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            h.clickText("Ввести вручную")
            h.waitForDesc("Возраст, число")
            h.setField("Возраст, число", "31")
            h.setField("Желаемый вес, число", "61")
            h.clickText("Состояние тела")
            h.waitForText("Женщина, 30 лет, 168 см, 68 кг")
            h.clickText("Ввести вручную")
            h.waitForDesc("Возраст, число")
            assertEquals("31", h.fieldText("Возраст, число"))
            assertEquals("61", h.fieldText("Желаемый вес, число"))
        } finally {
            h.close()
        }

        val saved = with(FoodState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(FoodState.Saver.restore(assertNotNull(saved)))
        val h2 = Harness(FakeCalc(profile, records), restored)
        try {
            h2.waitForText("Калькулятор")
            h2.waitForDesc("Возраст, число")
            assertEquals("31", h2.fieldText("Возраст, число"))
            assertEquals("61", h2.fieldText("Желаемый вес, число"))
            assertEquals(CalcSource.HAND, assertNotNull(restored.calc.ui).source)
            assertTrue(restored.back())
            h2.clock.settle(h2.scene)
            assertEquals(FoodScreen.SETUP, restored.screen)
        } finally {
            h2.close()
        }
    }

    @Test
    fun unchangedParametersAreNotWritten(): Unit = withLocale(ru) {
        val food = FakeCalc(profile, records)
        val state = FoodState(screen = FoodScreen.SETUP)
        val h = Harness(food, state)
        try {
            h.clickText("Рассчитать")
            h.waitForText("Калькулятор")
            h.clickText("Ввести вручную")
            h.waitForDesc("Возраст, число")
            h.setField("Желаемый вес, число", "62")
            h.waitForText("1\u00A0419\u00A0ккал")
            h.clickText("Взять эту норму")
            h.waitUntil { state.screen == FoodScreen.NORM }
            assertTrue(food.calls.isEmpty())
            assertTrue(food.writes.isEmpty())
        } finally {
            h.close()
        }
    }
}

private fun daysName(days: NormDays): String = when (days) {
    NormDays.EveryDay -> "EVERY_DAY"
    NormDays.None -> "NONE"
    is NormDays.Weekdays -> "WEEKDAYS"
    is NormDays.ByTraining -> "BY_TRAINING"
    is NormDays.Dates -> "DATES"
}
