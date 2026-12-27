package io.github.guluevruslan.bybb.ui.menu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Schedule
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
import io.github.guluevruslan.bybb.ui.components.AppSection
import io.github.guluevruslan.bybb.ui.components.BottomBar
import io.github.guluevruslan.bybb.ui.components.BottomNavigation
import io.github.guluevruslan.bybb.ui.components.LocalBottomNavigation
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class MenuAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)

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

    private inner class Harness(state: AppState = AppState()) {
        val state: AppState = state
        val clock = Clock()
        val scene: ImageComposeScene = testScene(
            width = 390,
            height = 844,
            density = Density(1f),
        ) {
            BybbApp(
                state = state,
                programs = MutableStateFlow(emptyList<Program>()),
                ownExercises = MutableStateFlow(emptyList<CatalogExercise>()),
                workout = MutableStateFlow<Workout?>(null),
                exerciseNotes = flowOf(emptyMap()),
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = NoWorkoutActions,
                today = today,
                dark = false,
                now = { Instant.parse("2026-12-24T18:24:00Z") },
            )
        }

        fun settle() = clock.settle(scene)

        fun waitUntil(condition: () -> Boolean) {
            repeat(120) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String) = clickNode(scene.nodeByText(text))

        fun clickRow(title: String) = clickNode(scene.nodeByClickableTextPrefix(title))

        fun clickDescription(description: String) =
            clickNode(scene.nodeByDescription(description))

        fun close() = scene.closeFrames()
    }

    @Test
    fun everyMenuRowOpensItsScreenAndReturnsToMenu(): Unit = withLocale(ru) {
        val h = Harness(AppState().apply { openMenu() })
        try {
            h.waitUntil { h.scene.hasClickableTextPrefix("Календарь") }
            h.settle()

            h.clickRow("Календарь Тренировки, питание, приёмы")
            h.settle()
            assertEquals(AppScreen.History, h.state.screen)
            assertTrue(h.scene.hasClickableText("Меню"))
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)

            h.clickRow("Состояние тела Рост")
            h.settle()
            assertEquals(AppScreen.Body, h.state.screen)
            assertTrue(h.scene.hasClickableText("Меню"))
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)

            h.clickRow("Тренировки Программы")
            h.settle()
            assertEquals(AppScreen.Home, h.state.screen)

            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
            h.clickRow("Питание Дневник")
            h.waitUntil { h.state.screen == AppScreen.Food }
            h.settle()
            assertEquals(AppScreen.Food, h.state.screen)

            h.state.goHome()
            h.settle()
            h.clickText("Меню")
            h.settle()
            h.clickRow("БАДы и препараты Список")
            h.waitUntil { h.state.screen == AppScreen.Intakes }
            h.settle()
            assertEquals(AppScreen.Intakes, h.state.screen)
            assertEquals(
                listOf("Home", "Home/Menu", "Home/Menu/Intakes"),
                h.state.screenPaths,
            )
            assertTrue(h.scene.hasClickableText("Меню"))
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)

            h.clickRow("Настройки")
            h.settle()
            assertEquals(AppScreen.Settings, h.state.screen)
            assertTrue(h.scene.hasClickableText("Меню"))
            h.clickText("Меню")
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
        } finally {
            h.close()
        }
    }

    @Test
    fun unfinishedRowsShowMessageAndStayOnTheMenu(): Unit = withLocale(ru) {
        val h = Harness(AppState().apply { openMenu() })
        try {
            h.waitUntil { h.scene.hasClickableTextPrefix("Обратная связь") }
            h.settle()
            h.clickRow("Обратная связь")
            h.waitUntil { h.scene.hasText("Этот экран ещё не готов") }
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
            assertEquals(listOf("Home", "Home/Menu"), h.state.screenPaths)
        } finally {
            h.close()
        }
    }

    @Test
    fun menuRowsAreSingleButtons(): Unit = withLocale(ru) {
        val h = Harness(AppState().apply { openMenu() })
        try {
            h.waitUntil { h.scene.hasClickableTextPrefix("Обратная связь") }
            h.settle()
            val titles = listOf(
                "Календарь",
                "Состояние тела",
                "Тренировки",
                "Питание",
                "БАДы и препараты",
                "Настройки",
                "Обратная связь",
            )
            for (title in titles) {
                val row = h.scene.nodes().firstOrNull { node ->
                    node.config.valueOrNull(SemanticsProperties.Role) == Role.Button &&
                        node.text().startsWith(title) &&
                        node.boundsInRoot.width > 0f &&
                        node.boundsInRoot.height > 0f
                } ?: error("Menu row '$title' was not found")
                assertTrue(SemanticsActions.OnClick in row.config, title)
            }
        } finally {
            h.close()
        }
    }

    @Test
    fun calendarIconOnHomeOpensWorkoutsCalendar(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.waitUntil { h.scene.nodes().any { it.description() == "Календарь" } }
            h.settle()
            h.clickDescription("Календарь")
            h.settle()
            assertEquals(AppScreen.History, h.state.screen)
            assertTrue(h.scene.chip("Тренировки").config[SemanticsProperties.Selected])
            assertTrue(!h.scene.chip("Питание").config[SemanticsProperties.Selected])
        } finally {
            h.close()
        }
    }

    @Test
    fun calendarIconOnFoodOpensNutritionCalendarAndMenuKeepsLastKind(): Unit = withLocale(ru) {
        val h = Harness(AppState().apply { openMenu() })
        try {
            h.waitUntil { h.scene.hasClickableTextPrefix("Питание Дневник") }
            h.settle()
            h.clickRow("Питание Дневник")
            h.waitUntil { h.scene.hasText("Как вести дневник?") || h.scene.nodes().any { it.description() == "Норма и план" } }
            h.settle()
            h.clickDescription("Календарь")
            h.settle()
            assertEquals(AppScreen.History, h.state.screen)
            assertEquals(listOf("Home", "Home/Food", "Home/Food/History"), h.state.screenPaths)
            assertTrue(h.scene.chip("Питание").config[SemanticsProperties.Selected])
            assertTrue(!h.scene.chip("Тренировки").config[SemanticsProperties.Selected])

            h.clickNode(h.scene.backRow("Питание"))
            h.settle()
            assertEquals(AppScreen.Food, h.state.screen)
            h.state.openMenu()
            h.settle()
            assertEquals(AppScreen.Menu, h.state.screen)
            h.clickRow("Календарь Тренировки, питание, приёмы")
            h.settle()
            assertEquals(AppScreen.History, h.state.screen)
            assertTrue(h.scene.chip("Питание").config[SemanticsProperties.Selected])
        } finally {
            h.close()
        }
    }

    @Test
    fun barShowsMenuThenQuickSectionsInOrder(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.waitUntil { h.scene.hasText("Тренировки") }
            h.settle()
            assertEquals(
                listOf("Меню", "Тренировки", "Питание"),
                h.scene.tabs().map { it.text() },
            )
            assertEquals(
                listOf(false, true, false),
                h.scene.tabs().map { it.config.valueOrNull(SemanticsProperties.Selected) },
            )

            h.clickText("Меню")
            h.settle()
            assertEquals(
                listOf(true, false, false),
                h.scene.tabs().map { it.config.valueOrNull(SemanticsProperties.Selected) },
            )

            h.clickRow("Питание Дневник")
            h.waitUntil { h.state.screen == AppScreen.Food }
            h.settle()
            assertEquals(
                listOf(false, false, true),
                h.scene.tabs().map { it.config.valueOrNull(SemanticsProperties.Selected) },
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun barIsBuiltFromTheQuickSectionList(): Unit = withLocale(ru) {
        val clicked = mutableListOf<String>()
        var menuClicks = 0
        val navigation = BottomNavigation(
            quick = listOf(
                AppSection.CALENDAR,
                AppSection.BODY,
                AppSection.WORKOUTS,
                AppSection.FOOD,
                AppSection.INTAKES,
            ),
            onMenu = { menuClicks += 1 },
            onSection = { clicked += it.name },
        )
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            CompositionLocalProvider(LocalBottomNavigation provides navigation) {
                BybbTheme(dark = false) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        BottomBar(selected = AppSection.BODY)
                    }
                }
            }
        }
        try {
            var time = 0L
            repeat(3) {
                time += 16_000_000L
                scene.frame(time)
            }
            val tabs = scene.tabs()
            assertEquals(
                listOf(
                    "Меню",
                    "Календарь",
                    "Состояние тела",
                    "Тренировки",
                    "Питание",
                    "БАДы и препараты",
                ),
                tabs.map { it.text() },
            )
            assertEquals(
                listOf(false, false, true, false, false, false),
                tabs.map { it.config.valueOrNull(SemanticsProperties.Selected) },
            )
            val labels = tabs.map { it.text() }
            for (label in labels) {
                val tab = tabs.first { it.text() == label }
                tab.config[SemanticsActions.OnClick].action?.invoke()
            }
            assertEquals(1, menuClicks)
            assertEquals(
                listOf("CALENDAR", "WORKOUTS", "FOOD", "INTAKES"),
                clicked,
            )
        } finally {
            scene.closeFrames()
        }
    }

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

    private fun ImageComposeScene.tabs(): List<SemanticsNode> =
        nodes().filter { node ->
            node.config.valueOrNull(SemanticsProperties.Role) == Role.Tab &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }.sortedBy { it.boundsInRoot.left }

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun ImageComposeScene.chip(label: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == label &&
                SemanticsProperties.Selected in node.config &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Chip '$label' was not found")

    private fun ImageComposeScene.backRow(label: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == label &&
                SemanticsProperties.Selected !in node.config &&
                SemanticsActions.OnClick in node.config &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Back row '$label' was not found")

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByClickableTextPrefix(title: String): SemanticsNode =
        nodes().firstOrNull { node ->
            SemanticsActions.OnClick in node.config &&
                node.text().startsWith(title) &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Clickable node '$title' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.hasText(text: String): Boolean =
        nodes().any { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.hasClickableText(text: String): Boolean =
        nodes().any { node ->
            node.text() == text &&
                SemanticsActions.OnClick in node.config &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.hasClickableTextPrefix(prefix: String): Boolean =
        nodes().any { node ->
            node.text().startsWith(prefix) &&
                SemanticsActions.OnClick in node.config &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }
}
