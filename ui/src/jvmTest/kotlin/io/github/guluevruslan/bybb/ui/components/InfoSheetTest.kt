package io.github.guluevruslan.bybb.ui.components

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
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
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.ProgramActions
import io.github.guluevruslan.bybb.ui.WorkoutActions
import io.github.guluevruslan.bybb.ui.food.CalcOrigin
import io.github.guluevruslan.bybb.ui.food.CalcSeed
import io.github.guluevruslan.bybb.ui.food.FoodScreen
import io.github.guluevruslan.bybb.ui.food.FoodSource
import io.github.guluevruslan.bybb.ui.food.FoodState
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
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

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
            scene.dnodes().any { it.dtext() == text && visible(it) }

        fun waitForText(text: String) = waitUntil { hasText(text) }

        fun waitForDesc(description: String) = waitUntil {
            scene.dnodes().any { it.ddesc() == description && visible(it) }
        }

        fun hasDesc(description: String): Boolean =
            scene.dnodes().any { it.ddesc() == description && visible(it) }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickDesc(description: String) {
            waitForDesc(description)
            clock.settle(scene)
            val node = scene.dnodes().first {
                it.ddesc() == description && visible(it) &&
                    SemanticsActions.OnClick in it.config
            }
            clickNode(node)
            clock.settle(scene)
        }

        fun clickOutside() {
            clock.settle(scene)
            clock.click(scene, 5f, 5f)
            clock.settle(scene)
        }

        fun setField(description: String, text: String) {
            waitForDesc(description)
            clock.settle(scene)
            val node = scene.dnodes().first { it.ddesc() == description && visible(it) }
            val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
            assertTrue(result == true, "Could not set the field '$description'")
            clock.settle(scene)
        }

        fun fieldText(description: String): String =
            scene.dnodes()
                .filter {
                    it.ddesc() == description && visible(it) &&
                        SemanticsProperties.EditableText in it.config
                }
                .map { it.config[SemanticsProperties.EditableText].text }
                .first()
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
        h.waitForText(calcTitle)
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
        h.waitForText(calcTitle)
        assertEquals("62", h.fieldText(goal))

        // Formula: closed by a tap outside.
        h.clickDesc(texts.descriptionPrefix + texts.formulaSubject)
        h.waitUntil { stateValue.info == InfoTopic.FORMULA }
        h.waitForText(texts.formulaTitle)
        assertSheetTexts(h, texts.formulaTitle, texts.formulaIntro, texts.formulaOptions, texts.formulaClosing)
        assertFalse(h.hasText(calcTitle), "The calculator is visible under the formula sheet")
        h.clickOutside()
        h.waitUntil { stateValue.info == null }
        h.waitForText(calcTitle)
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
