package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.FoodMode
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
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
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
import kotlinx.datetime.LocalDate

class FoodAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val now = Instant.parse("2026-12-24T12:00:00Z")

    private class FakeFood(
        initialMode: FoodMode? = null,
        initialMeals: List<String> = emptyList(),
        initialNorms: List<Norm> = emptyList(),
    ) {
        val modeFlow = MutableStateFlow(initialMode)
        val mealsFlow = MutableStateFlow(initialMeals)
        val normsFlow = MutableStateFlow(initialNorms)
        val calls = mutableListOf<String>()
        var freezeCalls = 0
        var gate: CompletableDeferred<Unit>? = null
        var failNext = false

        private suspend fun gateAndMaybeFail() {
            gate?.await()
            if (failNext) {
                failNext = false
                throw IllegalStateException("Write failed")
            }
        }

        val source = FoodSource(
            mode = modeFlow,
            plainMeals = mealsFlow,
            norms = normsFlow,
            setMode = { mode ->
                calls += "mode:${mode?.name}"
                gateAndMaybeFail()
                modeFlow.value = mode
            },
            setPlainMeals = { meals ->
                calls += "meals:" + meals.joinToString("|")
                gateAndMaybeFail()
                mealsFlow.value = meals
            },
            freezePastDays = { freezeCalls += 1 },
        )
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
        val state: AppState = AppState(),
        val food: FakeFood = FakeFood(),
        width: Int = 390,
        height: Int = 844,
    ) {
        val clock = Clock()
        val todayState = mutableStateOf(today)
        val programs = MutableStateFlow(emptyList<Program>())
        val ownExercises = MutableStateFlow(emptyList<io.github.guluevruslan.bybb.core.catalog.CatalogExercise>())
        val workout = MutableStateFlow<Workout?>(null)
        val notes = MutableStateFlow<Map<String, String>>(emptyMap())
        val scene = testScene(width = width, height = height, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = ownExercises,
                workout = workout,
                exerciseNotes = notes,
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = NoWorkoutActions,
                today = todayState.value,
                dark = false,
                now = { now },
                foodSource = food.source,
            )
        }

        init {
            repeat(3) { clock.render(scene) }
        }

        fun waitUntil(condition: () -> Boolean) {
            repeat(120) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun waitForContent() = waitUntil {
            scene.nodes().any { node -> node.text().isNotEmpty() || node.description().isNotEmpty() }
        }

        fun close() = scene.closeFrames()
    }

    private fun Harness.clickNode(node: SemanticsNode) {
        val center = node.boundsInRoot.center
        clock.click(scene, center.x, center.y)
    }

    private fun Harness.clickText(text: String, prefix: Boolean = false) {
        clickNode(scene.nodeByText(text, prefix))
        clock.settle(scene)
    }

    private fun Harness.clickTab(label: String) {
        clickNode(scene.tab(label))
        clock.settle(scene)
    }

    private fun Harness.openFood() {
        waitForContent()
        clock.settle(scene)
        clickTab("Питание")
        waitUntil {
            scene.nodes().any {
                it.text().contains("Как вести дневник?") || it.description() == "Норма и план"
            }
        }
        clock.settle(scene)
    }

    private fun Harness.openChecklist() {
        openFood()
        clickText("Без нормы", prefix = true)
        waitUntil { scene.nodes().any { it.text() == "Приёмы пищи" } }
        clock.settle(scene)
    }

    private fun Harness.toggleMeal(name: String) {
        val node = scene.nodes().firstOrNull {
            it.role() == Role.Checkbox && it.text() == name
        } ?: error("Meal checkbox '$name' was not found")
        clickNode(node)
        clock.settle(scene)
    }

    private fun Harness.mealChecked(name: String): Boolean {
        val node = scene.nodes().firstOrNull {
            it.role() == Role.Checkbox && it.text() == name
        } ?: error("Meal checkbox '$name' was not found")
        return node.config[SemanticsProperties.ToggleableState] == ToggleableState.On
    }

    private fun Harness.setMealDraft(text: String) {
        val node = scene.nodeByDescription("Свой приём")
        val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
        assertTrue(result == true, "Could not set the meal text")
        clock.render(scene)
    }

    private fun Harness.mealDraft(): String {
        val node = scene.nodeByDescription("Свой приём")
        return node.config[SemanticsProperties.EditableText].text
    }

    @Test
    fun firstEntryAndBothBranches(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFood()
            assertEquals(AppScreen.Food, h.state.screen)
            assertEquals(listOf("Home", "Home/Food"), h.state.screenPaths)
            assertEquals(true, h.scene.tab("Питание").config[SemanticsProperties.Selected])
            assertTrue(h.scene.nodes().any { it.text() == "Как вести дневник?" })
            assertTrue(h.scene.nodes().any { it.text().startsWith("С нормой") })
            assertTrue(h.scene.nodes().any { it.text().startsWith("Без нормы") })

            // The norm branch opens the first setup step until T96.
            h.clickText("С нормой", prefix = true)
            h.waitUntil { h.scene.nodes().any { it.text() == "Ваша норма" } }
            assertNull(h.food.modeFlow.value)
            assertEquals(FoodScreen.SETUP, h.state.food.screen)
            h.state.back()
            h.clock.settle(h.scene)
            h.waitUntil { h.scene.nodes().any { it.text() == "Как вести дневник?" } }

            h.clock.settle(h.scene)
            h.clickText("Без нормы", prefix = true)
            h.waitUntil { h.scene.nodes().any { it.text() == "Приёмы пищи" } }
            h.clock.settle(h.scene)
            assertEquals(FoodScreen.MEALS, h.state.food.screen)
            assertEquals(
                listOf("Завтрак", "Второй завтрак", "Обед", "Полдник", "Ужин", "Перекус"),
                h.state.food.meals.map { it.name },
            )
            assertTrue(h.mealChecked("Завтрак"))
            assertFalse(h.mealChecked("Второй завтрак"))
            assertTrue(h.mealChecked("Обед"))
            assertFalse(h.mealChecked("Полдник"))
            assertTrue(h.mealChecked("Ужин"))
            assertTrue(h.mealChecked("Перекус"))

            // No marked meal disables Done and does not write.
            for (name in listOf("Завтрак", "Обед", "Ужин", "Перекус")) h.toggleMeal(name)
            assertFalse(h.state.food.canDone())
            val done = h.scene.nodeByText("Готово")
            assertTrue(
                SemanticsProperties.Disabled in done.config,
                "Done is not disabled with no marked meals",
            )
            h.clickNode(done)
            h.clock.settle(h.scene)
            assertTrue(h.food.calls.isEmpty())
            assertEquals(FoodScreen.MEALS, h.state.food.screen)

            h.toggleMeal("Второй завтрак")
            h.clickText("Готово")
            h.waitUntil {
                h.state.food.screen == FoodScreen.DIARY && h.food.modeFlow.value == FoodMode.PLAIN
            }
            h.clock.settle(h.scene)
            assertEquals(listOf("meals:Второй завтрак", "mode:PLAIN"), h.food.calls)
            assertEquals("Второй завтрак", h.food.mealsFlow.value.single())
            assertNotNull(h.scene.nodes().firstOrNull { it.description() == "Норма и план" })
        } finally {
            h.close()
        }
    }

    @Test
    fun orderByDragAndAccessibleMoveActions(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openChecklist()
            val handle = h.scene.nodeByDescription("Ужин: место 5 из 6")
            val action = handle.config[SemanticsActions.CustomActions]
                .first { it.label == "Переместить выше" }
            assertTrue(action.action())
            h.clock.settle(h.scene)
            assertEquals(
                listOf("Завтрак", "Второй завтрак", "Обед", "Ужин", "Полдник", "Перекус"),
                h.state.food.meals.map { it.name },
            )

            // Drag the first row down by two rows with the handle on the left.
            val firstHandle = h.scene.nodeByDescription("Завтрак: место 1 из 6")
            val row = h.scene.nodes().first { it.text() == "Завтрак" && it.role() == Role.Checkbox }
            assertTrue(
                firstHandle.boundsInRoot.center.x < row.boundsInRoot.center.x,
                "The handle is not on the left of the meal",
            )
            val start = firstHandle.boundsInRoot.center
            val end = Offset(start.x, start.y + 120f)
            h.scene.sendPointerEvent(PointerEventType.Press, start)
            h.clock.render(h.scene)
            h.scene.sendPointerEvent(PointerEventType.Move, end)
            h.clock.render(h.scene)
            h.scene.sendPointerEvent(PointerEventType.Release, end)
            h.clock.render(h.scene)
            h.clock.settle(h.scene)
            assertEquals(
                listOf("Второй завтрак", "Обед", "Завтрак"),
                h.state.food.meals.take(3).map { it.name },
            )

            val moved = h.scene.nodeByDescription("Завтрак: место 3 из 6")
            val down = moved.config[SemanticsActions.CustomActions]
                .first { it.label == "Переместить ниже" }
            assertTrue(down.action())
            h.clock.settle(h.scene)
            assertEquals("Завтрак", h.state.food.meals[3].name)
        } finally {
            h.close()
        }
    }

    @Test
    fun ownMealSheetValidatesDuplicatesAndBackClosesItFirst(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openChecklist()
            h.clickText("Свой приём")
            h.waitUntil { h.state.food.mealSheetOpen }
            h.clock.settle(h.scene)
            assertEquals("", h.mealDraft())

            h.clickText("Сохранить")
            h.waitUntil { h.scene.nodes().any { it.text() == "Введите название приёма пищи" } }
            assertTrue(h.state.food.mealSheetOpen)
            assertEquals(6, h.state.food.meals.size)

            h.setMealDraft("Обед")
            h.clickText("Сохранить")
            h.waitUntil { h.scene.nodes().any { it.text() == "Такой приём пищи уже есть" } }
            assertTrue(h.state.food.mealSheetOpen)
            assertEquals(6, h.state.food.meals.size)

            h.setMealDraft("  Поздний ужин  ")
            h.clickText("Сохранить")
            h.waitUntil { !h.state.food.mealSheetOpen }
            h.clock.settle(h.scene)
            assertEquals(MealChoice("Поздний ужин", true), h.state.food.meals.last())
            assertTrue(h.mealChecked("Поздний ужин"))

            // Back closes the sheet first, then the checklist, then leaves the tab.
            h.clickText("Свой приём")
            h.waitUntil { h.state.food.mealSheetOpen }
            h.setMealDraft("Черновик")
            h.state.back()
            h.clock.settle(h.scene)
            assertFalse(h.state.food.mealSheetOpen)
            assertEquals(FoodScreen.MEALS, h.state.food.screen)
            assertEquals("", h.state.food.mealDraft)

            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(FoodScreen.FIRST, h.state.food.screen)
            assertEquals(AppScreen.Food, h.state.screen)
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Home, h.state.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreInTheMiddleKeepsChecklistAndSheet(): Unit = withLocale(ru) {
        val state = AppState()
        state.openFood()
        state.food.openMeals(listOf("Завтрак"), "ru", FoodScreen.FIRST)
        state.food.toggleMeal("Обед")
        state.food.moveMeal(0, 1)
        state.food.openMealSheet()
        state.food.changeMealDraft("Мой обед")
        val expected = state.food.meals

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        val h = Harness(state = restored)
        try {
            h.waitForContent()
            h.clock.settle(h.scene)
            h.waitUntil { h.scene.nodes().any { it.description() == "Свой приём" } }
            h.clock.settle(h.scene)
            assertEquals(FoodScreen.MEALS, restored.food.screen)
            assertEquals(expected, restored.food.meals)
            assertEquals(
                listOf("Второй завтрак", "Завтрак", "Обед", "Полдник", "Ужин", "Перекус"),
                restored.food.meals.map { it.name },
            )
            assertTrue(restored.food.mealSheetOpen)
            assertEquals("Мой обед", h.mealDraft())
            assertTrue(h.state.food.meals[1].marked)
            assertTrue(h.state.food.meals[2].marked)

            h.state.back()
            h.clock.settle(h.scene)
            assertFalse(h.state.food.mealSheetOpen)
            assertEquals(FoodScreen.MEALS, h.state.food.screen)
            assertFalse(h.mealChecked("Второй завтрак"))
            assertTrue(h.mealChecked("Завтрак"))
            assertTrue(h.mealChecked("Обед"))
        } finally {
            h.close()
        }
    }

    @Test
    fun savedListOpensAgainFromSettings(): Unit = withLocale(ru) {
        val h = Harness(
            food = FakeFood(
                initialMode = FoodMode.PLAIN,
                initialMeals = listOf("Обед", "Завтрак", "Поздний ужин"),
            ),
        )
        try {
            h.openFood()
            h.clickNode(h.scene.nodeByDescription("Норма и план"))
            h.clock.settle(h.scene)
            h.waitUntil { h.scene.nodes().any { it.text() == "Настройка питания" } }
            h.clock.settle(h.scene)
            assertTrue(
                h.scene.nodes().any { it.text() == "Норм нет, дневник показывает только съеденное." },
                "The no-norms line is missing",
            )
            assertTrue(
                h.scene.nodes().any { it.text() == "Каждый день Обед, Завтрак, Поздний ужин" },
                "The saved meals row is missing",
            )
            assertTrue(
                h.scene.nodes().none { it.text().contains("Считать по норме") },
                "The counting switch is still shown",
            )

            h.clickText("Каждый день", prefix = true)
            h.waitUntil { h.scene.nodes().any { it.text() == "Приёмы пищи" } }
            h.clock.settle(h.scene)
            assertEquals(
                listOf(
                    "Обед",
                    "Завтрак",
                    "Поздний ужин",
                    "Второй завтрак",
                    "Полдник",
                    "Ужин",
                    "Перекус",
                ),
                h.state.food.meals.map { it.name },
            )
            assertTrue(h.mealChecked("Обед"))
            assertTrue(h.mealChecked("Завтрак"))
            assertTrue(h.mealChecked("Поздний ужин"))
            assertFalse(h.mealChecked("Второй завтрак"))

            h.toggleMeal("Полдник")
            h.clickText("Готово")
            h.waitUntil { h.state.food.screen == FoodScreen.SETTINGS }
            h.waitUntil { h.food.calls.size == 1 }
            assertEquals(listOf("meals:Обед|Завтрак|Поздний ужин|Полдник"), h.food.calls)
            h.clock.settle(h.scene)
            h.waitUntil {
                h.scene.nodes().any {
                    it.text() == "Каждый день Обед, Завтрак, Поздний ужин, Полдник"
                }
            }

            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(FoodScreen.DIARY, h.state.food.screen)
            h.waitUntil { h.scene.nodes().any { it.description() == "Норма и план" } }
            h.state.back()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Home, h.state.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun settingsWithoutTheSwitchShowsNoNormsOrTheSavedNorms(): Unit = withLocale(ru) {
        val plain = Harness(
            food = FakeFood(initialMode = FoodMode.PLAIN, initialMeals = listOf("Завтрак")),
        )
        try {
            plain.openFood()
            plain.clickNode(plain.scene.nodeByDescription("Норма и план"))
            plain.clock.settle(plain.scene)
            plain.waitUntil { plain.scene.nodes().any { it.text() == "Настройка питания" } }
            plain.clock.settle(plain.scene)
            assertTrue(
                plain.scene.nodes().any {
                    it.text() == "Норм нет, дневник показывает только съеденное."
                },
            )
            assertTrue(plain.scene.nodes().any { it.text() == "Каждый день Завтрак" })
            assertTrue(plain.scene.nodes().none { it.text().contains("Считать по норме") })
            plain.clickText("Новая норма")
            plain.waitUntil { plain.scene.nodeByDescription("Название нормы") != null }
            assertTrue(plain.food.calls.isEmpty())
            assertEquals(FoodScreen.NORM, plain.state.food.screen)
            assertEquals(NormDays.EveryDay, plain.state.food.normUi.editor?.days)
        } finally {
            plain.close()
        }

        val norm = Norm(
            id = "n1",
            name = "Обычная",
            color = 0x1F3FD6,
            macros = Macros(140, 70, 230),
            mealListId = "ml1",
            days = NormDays.EveryDay,
            taken = 1L,
        )
        val saved = Harness(
            food = FakeFood(
                initialMode = FoodMode.PLAIN,
                initialMeals = listOf("Завтрак"),
                initialNorms = listOf(norm),
            ),
        )
        try {
            saved.openFood()
            saved.clickNode(saved.scene.nodeByDescription("Норма и план"))
            saved.clock.settle(saved.scene)
            saved.waitUntil { saved.scene.nodes().any { it.text() == "Настройка питания" } }
            saved.clock.settle(saved.scene)
            assertTrue(saved.scene.nodes().any { it.text().startsWith("Обычная ") })
            assertTrue(saved.scene.nodes().any { it.text() == "В дни без нормы Завтрак" })
            assertTrue(saved.scene.nodes().any { it.text() == "Новый список" })
            assertTrue(saved.scene.nodes().none { it.text().contains("Считать по норме") })
            assertEquals(FoodScreen.SETTINGS, saved.state.food.screen)
        } finally {
            saved.close()
        }
    }

    @Test
    fun tabSwitchingKeepsThePlace(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openChecklist()
            h.toggleMeal("Второй завтрак")
            assertTrue(h.mealChecked("Второй завтрак"))

            // Leave the tab and come back: the checklist and its draft stay.
            h.state.goHome()
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Home, h.state.screen)
            h.clickTab("Питание")
            h.waitUntil { h.scene.nodes().any { it.text() == "Приёмы пищи" } }
            h.clock.settle(h.scene)
            assertEquals(FoodScreen.MEALS, h.state.food.screen)
            assertTrue(h.mealChecked("Второй завтрак"))

            // Root boards open the calendar by its icon and come back by the header.
            h.clickText("Готово")
            h.waitUntil {
                h.state.food.screen == FoodScreen.DIARY && h.food.modeFlow.value == FoodMode.PLAIN
            }
            h.clock.settle(h.scene)
            h.clickNode(h.scene.nodeByDescription("Календарь"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(listOf("Home", "Home/Food", "Home/Food/History"), h.state.screenPaths)
            h.clickNode(h.scene.backRow("Питание"))
            h.clock.settle(h.scene)
            h.waitUntil { h.scene.nodes().any { it.description() == "Норма и план" } }
            assertEquals(AppScreen.Food, h.state.screen)
            assertEquals(FoodScreen.DIARY, h.state.food.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun doubleTapWritesOnceAndAFailedWriteKeepsInput(): Unit = withLocale(ru) {
        val gateFood = FakeFood()
        gateFood.gate = CompletableDeferred()
        val h = Harness(food = gateFood)
        try {
            h.openChecklist()
            val done = h.scene.nodeByText("Готово")
            val center = done.boundsInRoot.center
            h.clock.click(h.scene, center.x, center.y)
            h.clock.render(h.scene)
            h.clock.click(h.scene, center.x, center.y)
            h.clock.render(h.scene)
            h.waitUntil { gateFood.calls.size == 1 }
            assertEquals(listOf("meals:Завтрак|Обед|Ужин|Перекус"), gateFood.calls)
            assertEquals(FoodScreen.MEALS, h.state.food.screen)

            gateFood.gate?.complete(Unit)
            h.waitUntil {
                h.state.food.screen == FoodScreen.DIARY && gateFood.modeFlow.value == FoodMode.PLAIN
            }
            assertEquals(
                listOf("meals:Завтрак|Обед|Ужин|Перекус", "mode:PLAIN"),
                gateFood.calls,
            )
        } finally {
            h.close()
        }

        val failFood = FakeFood()
        failFood.failNext = true
        val failed = Harness(food = failFood)
        try {
            failed.openChecklist()
            failed.toggleMeal("Второй завтрак")
            failed.clickText("Готово")
            failed.waitUntil {
                failed.scene.nodes().any { it.text() == "Не удалось сохранить изменения" }
            }
            assertEquals(FoodScreen.MEALS, failed.state.food.screen)
            assertNull(failFood.modeFlow.value)
            assertEquals(listOf("meals:Завтрак|Второй завтрак|Обед|Ужин|Перекус"), failFood.calls)
            assertTrue(failed.state.food.meals.first { it.name == "Второй завтрак" }.marked)
            assertTrue(failed.mealChecked("Второй завтрак"))

            failed.clock.settle(failed.scene)
            failed.clickText("Готово")
            failed.waitUntil {
                failed.state.food.screen == FoodScreen.DIARY &&
                    failFood.modeFlow.value == FoodMode.PLAIN
            }
            assertEquals(
                listOf(
                    "meals:Завтрак|Второй завтрак|Обед|Ужин|Перекус",
                    "meals:Завтрак|Второй завтрак|Обед|Ужин|Перекус",
                    "mode:PLAIN",
                ),
                failFood.calls,
            )
        } finally {
            failed.close()
        }
    }

    @Test
    fun freezePastDaysRunsAtStartAndOnDateChange(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.waitForContent()
            h.waitUntil { h.food.freezeCalls == 1 }
            h.todayState.value = today.plusDays(1)
            h.clock.render(h.scene)
            h.waitUntil { h.food.freezeCalls == 2 }
        } finally {
            h.close()
        }
    }

    @Test
    fun barAndCalendarNavigateBetweenRoots(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFood()
            assertEquals(true, h.scene.tab("Питание").config[SemanticsProperties.Selected])
            assertEquals(false, h.scene.tab("Меню").config[SemanticsProperties.Selected])
            h.clickNode(h.scene.nodeByDescription("Календарь"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.History, h.state.screen)
            assertTrue(
                h.scene.nodes().none { it.role() == Role.Tab && it.text() == "Меню" },
            )
            h.clickNode(h.scene.backRow("Питание"))
            h.clock.settle(h.scene)
            assertEquals(AppScreen.Food, h.state.screen)
            h.waitUntil { h.scene.nodes().any { it.text() == "Как вести дневник?" } }
            h.clickTab("Тренировки")
            assertEquals(AppScreen.Home, h.state.screen)
            h.clickTab("Меню")
            assertEquals(AppScreen.Menu, h.state.screen)
            assertEquals(true, h.scene.tab("Меню").config[SemanticsProperties.Selected])
            h.clickTab("Тренировки")
            assertEquals(AppScreen.Home, h.state.screen)
        } finally {
            h.close()
        }
    }
}

private fun LocalDate.plusDays(days: Int): LocalDate =
    kotlinx.datetime.LocalDate.fromEpochDays(toEpochDays() + days)

private fun ImageComposeScene.nodes(): List<SemanticsNode> {
    val result = mutableListOf<SemanticsNode>()
    fun visit(node: SemanticsNode) {
        result += node
        node.children.forEach(::visit)
    }
    semanticsOwners.forEach { visit(it.rootSemanticsNode) }
    return result
}

private fun SemanticsNode.text(): String =
    if (SemanticsProperties.Text in config) {
        config[SemanticsProperties.Text].joinToString(" ") { it.text }
    } else {
        ""
    }

private fun SemanticsNode.description(): String =
    if (SemanticsProperties.ContentDescription in config) {
        config[SemanticsProperties.ContentDescription].joinToString(" ")
    } else {
        ""
    }

private fun SemanticsNode.role(): Role? =
    if (SemanticsProperties.Role in config) config[SemanticsProperties.Role] else null

private fun ImageComposeScene.tab(label: String): SemanticsNode =
    nodes().firstOrNull { node ->
        node.text() == label &&
            SemanticsProperties.Selected in node.config &&
            SemanticsProperties.Role in node.config &&
            node.config[SemanticsProperties.Role] == Role.Tab &&
            node.boundsInRoot.width > 0f &&
            node.boundsInRoot.height > 0f
    } ?: error("Tab '$label' was not found")

private fun ImageComposeScene.backRow(label: String): SemanticsNode =
    nodes().firstOrNull { node ->
        node.text() == label &&
            SemanticsProperties.Selected !in node.config &&
            SemanticsActions.OnClick in node.config &&
            node.boundsInRoot.width > 0f &&
            node.boundsInRoot.height > 0f
    } ?: error("Back row '$label' was not found")

private fun ImageComposeScene.nodeByText(text: String, prefix: Boolean = false): SemanticsNode =
    nodes().firstOrNull { node ->
        val value = node.text()
        (if (prefix) value.startsWith(text) else value == text) &&
            node.boundsInRoot.width > 0f &&
            node.boundsInRoot.height > 0f
    } ?: error("Node '$text' was not found")

private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
    nodes().firstOrNull { node ->
        node.description() == description &&
            node.boundsInRoot.width > 0f &&
            node.boundsInRoot.height > 0f
    } ?: error("Node with description '$description' was not found")
