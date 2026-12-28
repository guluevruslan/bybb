package io.github.guluevruslan.bybb.ui.components

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.food.CalcOrigin
import io.github.guluevruslan.bybb.ui.food.CalcSeed
import io.github.guluevruslan.bybb.ui.food.FoodScreen
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.food.FoodState
import io.github.guluevruslan.bybb.ui.testing.NoProgramActions
import io.github.guluevruslan.bybb.ui.testing.NoWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class InfoSheetTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val today = LocalDate(2026, 12, 24)
    private val now = Instant.parse("2026-12-24T12:00:00Z")

    private val profile = BodyProfile(
        sex = Sex.FEMALE,
        birthDate = LocalDate(1996, 1, 19),
        heightMillimetres = 1680,
    )

    private val records = listOf(
        BodyRecord(BodyMetric.WEIGHT, LocalDate(2026, 1, 19), 68000),
        BodyRecord(BodyMetric.FAT, LocalDate(2026, 1, 19), 250),
    )

    private data class Texts(
        val calcTitle: String,
        val goalDescription: String,
        val activitySubject: String,
        val paceSubject: String,
        val formulaSubject: String,
        val activityTitle: String,
        val activityIntro: String,
        val activityOptions: List<Pair<String, String>>,
        val activityClosing: String,
        val paceTitle: String,
        val paceIntro: String,
        val paceOptions: List<Pair<String, String>>,
        val paceClosing: String,
        val formulaTitle: String,
        val formulaIntro: String,
        val formulaOptions: List<Pair<String, String>>,
        val formulaClosing: String,
        val descriptionPrefix: String,
    )

    private val ruTexts = Texts(
        calcTitle = "Калькулятор",
        goalDescription = "Желаемый вес, число",
        activitySubject = "Активность",
        paceSubject = "Темп",
        formulaSubject = "Формула",
        activityTitle = "Активность",
        activityIntro = "Во сколько раз за обычный день вы тратите больше, чем в полном покое. " +
            "Считайте вместе работу, ходьбу и тренировки.",
        activityOptions = listOf(
            "Низкая, ×1,2" to "Сидячая работа, тренировок почти нет.",
            "Лёгкая, ×1,375" to "Лёгкие тренировки 1–3 раза в неделю или много ходьбы.",
            "Средняя, ×1,55" to "Тренировки 3–5 раз в неделю.",
            "Высокая, ×1,725" to "Тренировки 6–7 раз в неделю или физическая работа.",
        ),
        activityClosing = "Если сомневаетесь между двумя, берите меньшую: " +
            "свою активность часто переоценивают.",
        paceTitle = "Темп",
        paceIntro = "На сколько меняется вес за неделю. Чем быстрее темп, " +
            "тем сильнее норма отличается от поддержания.",
        paceOptions = listOf(
            "Спокойный" to "0,25\u00A0кг в неделю, около 275\u00A0ккал в день.",
            "Обычный" to "0,5\u00A0кг в неделю, около 550\u00A0ккал в день.",
            "Быстрый" to "0,75\u00A0кг в неделю, около 825\u00A0ккал в день. " +
                "Такой темп труднее выдержать.",
        ),
        paceClosing = "Если желаемый вес равен текущему, темп ни на что не влияет. " +
            "Ниже расхода в покое норма не опускается, тогда вес будет меняться медленнее.",
        formulaTitle = "Формула",
        formulaIntro = "Формула считает, сколько калорий тело тратит в полном покое: " +
            "на дыхание, работу сердца, тепло. Затем это число умножается на активность.",
        formulaOptions = listOf(
            "Миффлин – Сан-Жеор" to "Учитывает пол, возраст, рост и вес. У большинства людей " +
                "ближе всего к измеренному расходу. Если не знаете, что выбрать, берите её.",
            "Харрис – Бенедикт" to "Те же данные. Формула 1919 года, здесь её уточнённый " +
                "вариант 1984 года. Обычно даёт немного больше калорий.",
            "Кетч – МакАрдл" to "Считает по массе тела без жира, поэтому нужен процент жира. " +
                "Подходит тем, у кого мышц заметно больше среднего. Если процент жира " +
                "измерен неточно, ошибётся и расчёт.",
        ),
        formulaClosing = "Любая формула – это оценка. Если за две-три недели вес меняется не так, " +
            "как хотелось, поправьте норму.",
        descriptionPrefix = "Подробнее: ",
    )

    private val enTexts = Texts(
        calcTitle = "Calculator",
        goalDescription = "Goal weight, number",
        activitySubject = "Activity",
        paceSubject = "Pace",
        formulaSubject = "Formula",
        activityTitle = "Activity",
        activityIntro = "How many times more you burn on a usual day than at complete rest. " +
            "Count work, walking and workouts together.",
        activityOptions = listOf(
            "Low, ×1.2" to "Desk work, almost no workouts.",
            "Light, ×1.375" to "Light workouts 1–3 times a week or a lot of walking.",
            "Medium, ×1.55" to "Workouts 3–5 times a week.",
            "High, ×1.725" to "Workouts 6–7 times a week or physical work.",
        ),
        activityClosing = "If you are unsure between two, pick the lower one: " +
            "people often overestimate their activity.",
        paceTitle = "Pace",
        paceIntro = "How much your weight changes per week. The faster the pace, " +
            "the more the norm differs from maintenance.",
        paceOptions = listOf(
            "Slow" to "0.25\u00A0kg per week, about 275\u00A0kcal per day.",
            "Normal" to "0.5\u00A0kg per week, about 550\u00A0kcal per day.",
            "Fast" to "0.75\u00A0kg per week, about 825\u00A0kcal per day. " +
                "This pace is harder to keep.",
        ),
        paceClosing = "If your goal weight equals your current weight, the pace changes nothing. " +
            "The norm never goes below resting burn; then the weight will change more slowly.",
        formulaTitle = "Formula",
        formulaIntro = "The formula estimates how many calories your body burns at complete " +
            "rest: for breathing, the heart, and warmth. Then that number is multiplied by " +
            "your activity.",
        formulaOptions = listOf(
            "Mifflin – St Jeor" to "Uses sex, age, height and weight. For most people it is " +
                "closest to the measured burn. If you do not know what to choose, take this one.",
            "Harris – Benedict" to "Same inputs. A 1919 formula; this is its 1984 revision. " +
                "It usually gives a bit more calories.",
            "Katch – McArdle" to "Calculates from lean body mass, so you need your body fat " +
                "percentage. Suits people with noticeably more muscle than average. If the " +
                "body fat percentage is measured inaccurately, the result will be off too.",
        ),
        formulaClosing = "Any formula is an estimate. If your weight changes unlike what you " +
            "wanted over two or three weeks, adjust the norm.",
        descriptionPrefix = "About: ",
    )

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
        val state: AppState,
        language: String,
    ) {
        val clock = Clock()
        val source = FoodSource(
            mode = MutableStateFlow(FoodMode.NORM),
            plainMeals = MutableStateFlow(
                if (language == "ru") {
                    listOf("Завтрак", "Обед", "Ужин", "Перекус")
                } else {
                    listOf("Breakfast", "Lunch", "Dinner", "Snack")
                },
            ),
            norms = MutableStateFlow(emptyList<Norm>()),
            mealLists = MutableStateFlow(emptyList<MealList>()),
            products = MutableStateFlow(emptyList<OwnProduct>()),
            dishes = MutableStateFlow(emptyList<Dish>()),
            day = { day -> MutableStateFlow(FoodDay(day, emptyList(), null, null, emptyList(), null)) },
            previousDay = { null },
            bodyProfile = MutableStateFlow(profile),
            bodyRecords = MutableStateFlow(records),
        )
        val scene: ImageComposeScene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbTheme(dark = false) {
                BybbApp(
                    state = state,
                    programs = MutableStateFlow(emptyList<Program>()),
                    ownExercises = MutableStateFlow(emptyList<CatalogExercise>()),
                    workout = MutableStateFlow<Workout?>(null),
                    exerciseNotes = MutableStateFlow(emptyMap<String, String>()),
                    actions = NoProgramActions,
                    createExercise = { error("Not used") },
                    workoutActions = NoWorkoutActions,
                    today = today,
                    dark = false,
                    now = { now },
                    foodSource = source,
                )
            }
        }

        init {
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

        fun waitForText(text: String) = waitUntil { hasText(text) }

        fun waitForDesc(description: String) = waitUntil {
            scene.nodes().any { it.description() == description && visible(it) }
        }

        fun hasDesc(description: String): Boolean =
            scene.nodes().any { it.description() == description && visible(it) }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickDesc(description: String) {
            val node = scrollToDesc(description)
            clock.settle(scene)
            clickNode(node)
            clock.settle(scene)
        }

        fun scrollToText(text: String) {
            repeat(120) {
                val viewport = scrollContainer()
                val node = scene.nodes().firstOrNull { it.text() == text && laidOut(it) }
                if (viewport == null) {
                    if (node != null) {
                        clock.settle(scene)
                        return
                    }
                    clock.render(scene)
                    return@repeat
                }
                val area = unclippedBounds(viewport)
                if (node != null && isInside(node, area)) {
                    clock.settle(scene)
                    return
                }
                val direction = if (node != null && node.positionInRoot.y < area.top) -10f else 10f
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = area.center,
                    scrollDelta = Offset(0f, direction),
                )
                settleScroll { scene.nodes().firstOrNull { it.text() == text && laidOut(it) } }
            }
            error("Text was not scrolled into view: $text")
        }

        fun clickOutside() {
            clock.settle(scene)
            val scrim = scene.nodes()
                .filter { SemanticsActions.OnClick in it.config && visible(it) }
                .maxByOrNull { it.boundsInRoot.width * it.boundsInRoot.height }
                ?: error("The scrim was not found")
            val sheetTop = scrollBounds()?.top ?: error("The sheet was not found")
            val center = scrim.boundsInRoot.center
            clock.click(scene, center.x, sheetTop - 8f)
            clock.settle(scene)
        }

        private fun scrollToDesc(description: String): SemanticsNode {
            repeat(120) {
                val viewport = scrollContainer()
                val node = scene.nodes().firstOrNull {
                    it.description() == description && laidOut(it) &&
                        SemanticsActions.OnClick in it.config
                }
                if (node != null &&
                    (viewport == null || isInside(node, unclippedBounds(viewport)))
                ) {
                    clock.settle(scene)
                    return node
                }
                if (viewport == null) {
                    clock.render(scene)
                    return@repeat
                }
                val area = unclippedBounds(viewport)
                val direction = if (node != null && node.positionInRoot.y < area.top) -10f else 10f
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = area.center,
                    scrollDelta = Offset(0f, direction),
                )
                settleScroll {
                    scene.nodes().firstOrNull {
                        it.description() == description && laidOut(it) &&
                            SemanticsActions.OnClick in it.config
                    }
                }
            }
            error("Node with description '$description' was not scrolled into view")
        }

        private fun laidOut(node: SemanticsNode): Boolean =
            node.size.width > 0 && node.size.height > 0

        private fun unclippedBounds(node: SemanticsNode): Rect {
            val position = node.positionInRoot
            return Rect(
                position.x,
                position.y,
                position.x + node.size.width,
                position.y + node.size.height,
            )
        }

        private fun isInside(node: SemanticsNode, area: Rect): Boolean {
            val bounds = unclippedBounds(node)
            return bounds.width > 0f && bounds.height > 0f &&
                bounds.top >= area.top && bounds.bottom <= area.bottom &&
                bounds.left >= area.left && bounds.right <= area.right
        }

        private fun scrollContainer(): SemanticsNode? =
            scene.nodes().firstOrNull {
                SemanticsProperties.VerticalScrollAxisRange in it.config && laidOut(it)
            }

        private fun scrollValue(): Float? =
            scrollContainer()?.config?.valueOrNull(SemanticsProperties.VerticalScrollAxisRange)?.value?.invoke()

        private fun settleScroll(nodeOf: () -> SemanticsNode?) {
            var previous: Any? = null
            repeat(120) {
                clock.render(scene)
                val node = nodeOf()
                val current: Any = if (node != null) {
                    unclippedBounds(node)
                } else {
                    scrollValue() ?: return
                }
                if (current == previous) return
                previous = current
            }
        }

        private fun scrollBounds(): Rect? =
            scene.nodes().firstOrNull {
                SemanticsProperties.VerticalScrollAxisRange in it.config && visible(it)
            }?.boundsInRoot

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
                    it.description() == description && visible(it) &&
                        SemanticsProperties.EditableText in it.config
                }
                .map { it.config[SemanticsProperties.EditableText].text }
                .first()
    }

    private fun visible(node: SemanticsNode): Boolean =
        node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f

    private fun openCalculatorState(): AppState {
        val state = AppState()
        state.food = FoodState(screen = FoodScreen.SETUP).apply {
            openCalc(CalcOrigin.SETUP, CalcSeed(Sex.FEMALE, "30", "168", "68"))
        }
        state.openFood()
        return state
    }

    private fun checkSheet(h: Harness, state: AppState, texts: Texts) {
        assertTrue(state === h.state)
        val calcTitle = texts.calcTitle
        val goal = texts.goalDescription
        val stateValue = h.state

        h.waitForText(calcTitle)
        h.setField(goal, "62")
        for (subject in listOf(texts.activitySubject, texts.paceSubject, texts.formulaSubject)) {
            assertTrue(h.hasDesc(texts.descriptionPrefix + subject), "Missing info for $subject")
        }

        // Activity: opened by its button, checked, closed by a tap outside.
        h.clickDesc(texts.descriptionPrefix + texts.activitySubject)
        h.waitUntil { stateValue.info == InfoTopic.ACTIVITY }
        h.waitForText(texts.activityTitle)
        assertSheetTexts(h, texts.activityTitle, texts.activityIntro, texts.activityOptions, texts.activityClosing)
        assertFalse(h.hasText(calcTitle), "The calculator is visible under the sheet")
        assertFalse(h.hasDesc(goal), "The calculator field is visible under the sheet")
        assertFalse(
            h.hasDesc(texts.descriptionPrefix + texts.activitySubject),
            "The info button is visible under the sheet",
        )
        h.clickOutside()
        h.waitUntil { stateValue.info == null }
        h.scrollToText(calcTitle)
        assertEquals("62", h.fieldText(goal))

        // Pace: closed by back.
        h.clickDesc(texts.descriptionPrefix + texts.paceSubject)
        h.waitUntil { stateValue.info == InfoTopic.PACE }
        h.waitForText(texts.paceTitle)
        assertSheetTexts(h, texts.paceTitle, texts.paceIntro, texts.paceOptions, texts.paceClosing)
        assertFalse(h.hasText(calcTitle), "The calculator is visible under the pace sheet")
        stateValue.back()
        h.clock.settle(h.scene)
        h.waitUntil { stateValue.info == null }
        h.scrollToText(calcTitle)
        assertEquals("62", h.fieldText(goal))

        // Formula: closed by a tap outside.
        h.clickDesc(texts.descriptionPrefix + texts.formulaSubject)
        h.waitUntil { stateValue.info == InfoTopic.FORMULA }
        h.waitForText(texts.formulaTitle)
        assertSheetTexts(h, texts.formulaTitle, texts.formulaIntro, texts.formulaOptions, texts.formulaClosing)
        assertFalse(h.hasText(calcTitle), "The calculator is visible under the formula sheet")
        h.clickOutside()
        h.waitUntil { stateValue.info == null }
        h.scrollToText(calcTitle)
        assertEquals("62", h.fieldText(goal))
    }

    private fun assertSheetTexts(
        h: Harness,
        title: String,
        intro: String,
        options: List<Pair<String, String>>,
        closing: String,
    ) {
        assertTrue(h.hasText(title), "Missing sheet title $title")
        assertTrue(h.hasText(intro), "Missing intro $intro")
        for ((optionTitle, optionText) in options) {
            assertTrue(h.hasText(optionTitle), "Missing option $optionTitle")
            assertTrue(h.hasText(optionText), "Missing option text $optionText")
        }
        assertTrue(h.hasText(closing), "Missing closing $closing")
    }

    @Test
    fun leavingTheScreenClosesTheOpenSheet(): Unit = withLocale(ru) {
        val state = openCalculatorState()
        val h = Harness(state, language = "ru")
        try {
            state.openInfo(InfoTopic.PACE)
            h.waitForText(ruTexts.paceTitle)
            h.clock.settle(h.scene)
            state.goHome()
            h.clock.settle(h.scene)
            h.waitUntil { state.info == null }
            h.clock.settle(h.scene)
            assertFalse(h.hasText(ruTexts.paceTitle), "The sheet stays visible after leaving the screen")
        } finally {
            h.close()
        }
    }

    @Test
    fun restoredOpenSheetStaysOpen(): Unit = withLocale(ru) {
        val state = openCalculatorState()
        state.openInfo(InfoTopic.FORMULA)
        val saved = assertNotNull(
            with(AppState.Saver) {
                with(SaverScope { true }) { save(state) }
            },
        )
        val restored = assertNotNull(AppState.Saver.restore(saved))
        val h = Harness(restored, language = "ru")
        try {
            h.clock.settle(h.scene)
            assertEquals(InfoTopic.FORMULA, restored.info)
            h.waitForText(ruTexts.formulaTitle)
        } finally {
            h.close()
        }
    }

    @Test
    fun calculatorInfoSheetsInRussian(): Unit = withLocale(ru) {
        val state = openCalculatorState()
        val h = Harness(state, language = "ru")
        try {
            checkSheet(h, state, ruTexts)
        } finally {
            h.close()
        }
    }

    @Test
    fun calculatorInfoSheetsInEnglish(): Unit = withLocale(en) {
        val state = openCalculatorState()
        val h = Harness(state, language = "en")
        try {
            checkSheet(h, state, enTexts)
        } finally {
            h.close()
        }
    }
}
