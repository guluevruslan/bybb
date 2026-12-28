package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.food.PeriodKind
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.ui.body.newBodyEntryDraft
import io.github.guluevruslan.bybb.ui.food.FoodScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsAppSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsSheet
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppStateSettingsTest {
    private val settings = AppSettings()

    @Test
    fun settingsNavigationAndPaths() {
        val state = AppState()
        state.openSettingsExercises()
        assertEquals(AppScreen.Home, state.screen)

        state.openSettings()
        assertEquals(AppScreen.Home, state.screen)

        state.openMenu()
        state.openSettings()
        assertEquals(AppScreen.Settings, state.screen)
        assertEquals(listOf("Home", "Home/Menu", "Home/Menu/Settings"), state.screenPaths)
        assertTrue(state.canGoBack)

        // A double tap keeps one screen.
        state.openSettings()
        assertEquals(listOf("Home", "Home/Menu", "Home/Menu/Settings"), state.screenPaths)

        state.openSettingsExercises()
        assertEquals(AppScreen.SettingsExercises, state.screen)
        assertEquals(
            listOf(
                "Home",
                "Home/Menu",
                "Home/Menu/Settings",
                "Home/Menu/Settings/SettingsExercises",
            ),
            state.screenPaths,
        )
        state.openSettingsData()
        assertEquals(AppScreen.SettingsExercises, state.screen)

        state.back()
        assertEquals(AppScreen.Settings, state.screen)
        state.openSettingsData()
        assertEquals(
            listOf(
                "Home",
                "Home/Menu",
                "Home/Menu/Settings",
                "Home/Menu/Settings/SettingsData",
            ),
            state.screenPaths,
        )
        state.back()
        assertEquals(AppScreen.Settings, state.screen)
        state.back()
        assertEquals(AppScreen.Menu, state.screen)
        assertTrue(state.canGoBack)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertEquals(listOf("Home"), state.screenPaths)
    }

    @Test
    fun appSettingsNavigationAndSheets() {
        val state = AppState()
        state.openSettingsApp()
        assertEquals(AppScreen.Home, state.screen)

        state.openMenu()
        state.openSettings()
        state.openSettingsApp()
        assertEquals(AppScreen.SettingsApp, state.screen)
        assertEquals(
            listOf(
                "Home",
                "Home/Menu",
                "Home/Menu/Settings",
                "Home/Menu/Settings/SettingsApp",
            ),
            state.screenPaths,
        )
        state.openSettingsApp()
        assertEquals(
            listOf(
                "Home",
                "Home/Menu",
                "Home/Menu/Settings",
                "Home/Menu/Settings/SettingsApp",
            ),
            state.screenPaths,
        )

        state.openSettingsAppSheet(SettingsAppSheet.LANGUAGE)
        assertEquals(SettingsAppSheet.LANGUAGE, state.settingsAppSheet)
        state.openSettingsAppSheet(SettingsAppSheet.THEME)
        assertEquals(SettingsAppSheet.LANGUAGE, state.settingsAppSheet)

        state.back()
        assertEquals(AppScreen.SettingsApp, state.screen)
        assertEquals(SettingsAppSheet.NONE, state.settingsAppSheet)

        state.openSettingsAppSheet(SettingsAppSheet.THEME)
        state.closeSettingsAppSheet()
        assertEquals(SettingsAppSheet.NONE, state.settingsAppSheet)

        state.back()
        assertEquals(AppScreen.Settings, state.screen)
        state.back()
        assertEquals(AppScreen.Menu, state.screen)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun saverKeepsAppSettingsScreenAndSheet() {
        val state = AppState()
        state.openMenu()
        state.openSettings()
        state.openSettingsApp()
        state.openSettingsAppSheet(SettingsAppSheet.LANGUAGE)
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.SettingsApp, restored.screen)
        assertEquals(SettingsAppSheet.LANGUAGE, restored.settingsAppSheet)
        restored.back()
        assertEquals(SettingsAppSheet.NONE, restored.settingsAppSheet)
        assertEquals(AppScreen.SettingsApp, restored.screen)

        // An older state without the settings key gives the default settings sheet.
        val older = assertNotNull(
            AppState.Saver.restore(
                (assertNotNull(save(state)) as Map<String, Any>) - "settings",
            ),
        )
        assertEquals(AppScreen.SettingsApp, older.screen)
        assertEquals(SettingsAppSheet.NONE, older.settingsAppSheet)
    }

    @Test
    fun settingsSheetsOpenOnlyOnExercisesScreenAndBackClosesThemFirst() {
        val state = AppState()
        state.openMenu()
        state.openSettings()
        state.openSettingsSheet(SettingsDraft.forRest(settings))
        assertEquals(SettingsSheet.NONE, state.settingsDraft.sheet)

        state.openSettingsExercises()
        state.openSettingsSheet(SettingsDraft.forRest(settings))
        assertEquals(SettingsSheet.REST, state.settingsDraft.sheet)
        assertEquals(90, state.settingsDraft.restSeconds)

        // A second sheet does not replace the open one.
        state.openSettingsSheet(SettingsDraft.forPrep(settings))
        assertEquals(SettingsSheet.REST, state.settingsDraft.sheet)

        state.changeSettingsDraft(state.settingsDraft.withRest(120))
        assertEquals(120, state.settingsDraft.restSeconds)
        state.openSettingsWheel()
        assertTrue(state.settingsDraft.wheel)

        state.back()
        assertEquals(AppScreen.SettingsExercises, state.screen)
        assertFalse(state.settingsDraft.wheel)
        assertEquals(SettingsSheet.REST, state.settingsDraft.sheet)

        state.back()
        assertEquals(AppScreen.SettingsExercises, state.screen)
        assertEquals(SettingsSheet.NONE, state.settingsDraft.sheet)

        state.openSettingsSheet(SettingsDraft.forStep(settings, ','))
        state.changeSettingsDraft(state.settingsDraft.withOwnStep("1,5"))
        state.back()
        assertEquals(AppScreen.SettingsExercises, state.screen)
        assertEquals(SettingsSheet.NONE, state.settingsDraft.sheet)

        state.closeSettingsSheet()
        state.openSettingsWheel()
        assertFalse(state.settingsDraft.wheel)

        state.back()
        assertEquals(AppScreen.Settings, state.screen)
        state.back()
        assertEquals(AppScreen.Menu, state.screen)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertEquals(SettingsDraft(), state.settingsDraft)
    }

    @Test
    fun changeDraftIsIgnoredWithoutAnOpenSheet() {
        val state = AppState()
        state.openMenu()
        state.openSettings()
        state.openSettingsExercises()
        state.changeSettingsDraft(SettingsDraft.forPrep(AppSettings(prepSeconds = 20)))
        assertEquals(SettingsSheet.NONE, state.settingsDraft.sheet)
        assertEquals(AppSettings.DEFAULT_PREP_SECONDS, state.settingsDraft.prepSeconds)
    }

    @Test
    fun saverKeepsSettingsScreensAndOpenSheetWithTypedText() {
        val state = AppState()
        state.openMenu()
        state.openSettings()
        state.openSettingsExercises()
        state.openSettingsSheet(SettingsDraft.forExtend(settings))
        state.changeSettingsDraft(state.settingsDraft.withExtendOwn("7"))

        val saved = assertNotNull(save(state)) as Map<*, *>
        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.SettingsExercises, restored.screen)
        assertEquals(
            listOf(
                "Home",
                "Home/Menu",
                "Home/Menu/Settings",
                "Home/Menu/Settings/SettingsExercises",
            ),
            restored.screenPaths,
        )
        assertEquals(SettingsSheet.EXTEND, restored.settingsDraft.sheet)
        assertNull(restored.settingsDraft.extendPreset)
        assertEquals("7", restored.settingsDraft.extendOwn)
        assertFalse(restored.settingsDraft.wheel)

        restored.back()
        assertEquals(AppScreen.SettingsExercises, restored.screen)
        assertEquals(SettingsSheet.NONE, restored.settingsDraft.sheet)
        restored.back()
        assertEquals(AppScreen.Settings, restored.screen)
        restored.back()
        assertEquals(AppScreen.Menu, restored.screen)
        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
    }

    @Test
    fun saverKeepsWheelAndDraftValuesOfRestSheet() {
        val state = AppState()
        state.openMenu()
        state.openSettings()
        state.openSettingsExercises()
        state.openSettingsSheet(SettingsDraft.forRest(settings))
        state.changeSettingsDraft(
            state.settingsDraft.withRest(135).withRestTimer(false).withRestTimer(true),
        )
        state.changeSettingsDraft(state.settingsDraft.copy(restBeforeOff = 150))
        state.openSettingsWheel()

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(SettingsSheet.REST, restored.settingsDraft.sheet)
        assertTrue(restored.settingsDraft.wheel)
        assertEquals(135, restored.settingsDraft.restSeconds)
        assertEquals(150, restored.settingsDraft.restBeforeOff)

        restored.back()
        assertFalse(restored.settingsDraft.wheel)
        assertEquals(SettingsSheet.REST, restored.settingsDraft.sheet)
    }

    @Test
    fun saverKeepsStepOwnTextAndPrepValue() {
        val state = AppState()
        state.openMenu()
        state.openSettings()
        state.openSettingsExercises()
        state.openSettingsSheet(SettingsDraft.forStep(settings, ','))
        state.changeSettingsDraft(state.settingsDraft.withOwnStep("1,25"))
        val stepState = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(SettingsSheet.STEP, stepState.settingsDraft.sheet)
        assertEquals("1,25", stepState.settingsDraft.ownStep)
        assertEquals(1250, stepState.settingsDraft.stepValue)

        state.closeSettingsSheet()
        state.openSettingsSheet(SettingsDraft.forPrep(settings))
        state.changeSettingsDraft(state.settingsDraft.prepBy(7))
        val prepState = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(SettingsSheet.PREP, prepState.settingsDraft.sheet)
        assertEquals(12, prepState.settingsDraft.prepSeconds)
    }

    @Test
    fun olderSavedListRestoresWithoutSettingsFields() {
        val state = AppState()
        state.openMenu()
        state.openSettings()
        state.openSettingsExercises()
        state.openSettingsSheet(SettingsDraft.forRest(settings))
        val saved = assertNotNull(save(state)) as Map<String, Any>
        // An older state without the settings key gives the default settings draft.
        val older = assertNotNull(AppState.Saver.restore(saved - "settings"))
        assertEquals(AppScreen.SettingsExercises, older.screen)
        assertEquals(SettingsDraft(), older.settingsDraft)
        older.back()
        assertEquals(AppScreen.Settings, older.screen)
        older.back()
        assertEquals(AppScreen.Menu, older.screen)
    }

    @Test
    fun menuOpensFromHomeAndFoodAndBackReturnsHome() {
        val home = AppState()
        home.openMenu()
        assertEquals(AppScreen.Menu, home.screen)
        assertEquals(listOf("Home", "Home/Menu"), home.screenPaths)
        assertTrue(home.canGoBack)
        // A double tap keeps one menu.
        home.openMenu()
        assertEquals(listOf("Home", "Home/Menu"), home.screenPaths)
        home.back()
        assertEquals(AppScreen.Home, home.screen)
        assertFalse(home.canGoBack)

        val food = AppState().apply { openFood() }
        food.openMenu()
        assertEquals(AppScreen.Menu, food.screen)
        assertEquals(listOf("Home", "Home/Menu"), food.screenPaths)

        // The menu is not available from other screens.
        val history = AppState().apply { openHistory() }
        history.openMenu()
        assertEquals(AppScreen.History, history.screen)
        val settings = AppState().apply {
            openMenu()
            openSettings()
        }
        settings.openMenu()
        assertEquals(AppScreen.Settings, settings.screen)
    }

    @Test
    fun foodOpensFromMenuOverHomeOnly() {
        val state = AppState().apply { openMenu() }
        state.openFood()
        assertEquals(AppScreen.Food, state.screen)
        assertEquals(listOf("Home", "Home/Food"), state.screenPaths)
        state.back()
        assertEquals(AppScreen.Home, state.screen)

        val fromHistory = AppState().apply { openHistory() }
        fromHistory.openFood()
        assertEquals(AppScreen.History, fromHistory.screen)
    }

    @Test
    fun historyOpensFromHomeMenuAndFoodAndBackReturnsToOrigin() {
        val home = AppState()
        home.openHistory()
        assertEquals(AppScreen.History, home.screen)
        assertEquals(listOf("Home", "Home/History"), home.screenPaths)
        home.back()
        assertEquals(AppScreen.Home, home.screen)

        val menu = AppState().apply { openMenu() }
        menu.openHistory()
        assertEquals(AppScreen.History, menu.screen)
        assertEquals(listOf("Home", "Home/Menu", "Home/Menu/History"), menu.screenPaths)
        menu.back()
        assertEquals(AppScreen.Menu, menu.screen)

        val fromFood = AppState().apply { openFood() }
        fromFood.historyMonth = YearMonth(2026, 11)
        fromFood.openHistory()
        assertEquals(AppScreen.History, fromFood.screen)
        assertEquals(listOf("Home", "Home/Food", "Home/Food/History"), fromFood.screenPaths)
        assertNull(fromFood.historyMonth)
        fromFood.back()
        assertEquals(AppScreen.Food, fromFood.screen)

        // History does not open over a non-root Food board.
        val meals = AppState().apply {
            openFood()
            food.openMeals(emptyList(), "ru", FoodScreen.FIRST)
        }
        meals.openHistory()
        assertEquals(AppScreen.Food, meals.screen)
        assertEquals(listOf("Home", "Home/Food"), meals.screenPaths)
    }

    @Test
    fun pastWorkoutFromCalendarOverFoodReturnsToCalendarThenFood() {
        val state = AppState().apply {
            openFood()
            openHistory()
            openPastWorkout("w1")
        }
        assertEquals(AppScreen.Summary, state.screen)
        assertEquals("w1", state.summaryWorkoutId)
        assertEquals(
            listOf(
                "Home",
                "Home/Food",
                "Home/Food/History",
                "Home/Food/History/Summary:w1",
            ),
            state.screenPaths,
        )
        assertTrue(state.summaryFromHistory)

        state.back()
        assertEquals(AppScreen.History, state.screen)
        assertNull(state.summaryWorkoutId)
        assertEquals(listOf("Home", "Home/Food", "Home/Food/History"), state.screenPaths)
        state.back()
        assertEquals(AppScreen.Food, state.screen)
        assertEquals(listOf("Home", "Home/Food"), state.screenPaths)
    }

    @Test
    fun nutritionCalendarDayOverFoodBackTwice() {
        val today = LocalDate(2026, 12, 24)
        val state = AppState().apply {
            openFood()
            openHistory()
            openFoodDay(LocalDate(2026, 12, 23), today)
        }
        assertEquals(AppScreen.Food, state.screen)
        assertEquals(
            listOf("Home", "Home/Food", "Home/Food/History", "Home/Food/History/Food"),
            state.screenPaths,
        )
        assertEquals(LocalDate(2026, 12, 23), state.food.currentDay(today))
        assertTrue(state.food.diaryFromCalendar)

        state.back()
        assertEquals(AppScreen.History, state.screen)
        assertFalse(state.food.diaryFromCalendar)
        assertEquals(listOf("Home", "Home/Food", "Home/Food/History"), state.screenPaths)

        state.back()
        assertEquals(AppScreen.Food, state.screen)
        assertFalse(state.food.diaryFromCalendar)
        assertEquals(listOf("Home", "Home/Food"), state.screenPaths)
    }

    @Test
    fun settingsAndBodyOpenOnlyFromMenu() {
        val roots = listOf(
            AppState(),
            AppState().apply { openHistory() },
            AppState().apply { openFood() },
        )
        for (state in roots) {
            val screen = state.screen
            state.openSettings()
            assertEquals(screen, state.screen)
            state.openBody()
            assertEquals(screen, state.screen)
        }

        val settings = AppState().apply {
            openMenu()
            openSettings()
        }
        assertEquals(AppScreen.Settings, settings.screen)
        assertEquals(AppScreen.Menu, settings.originOf(AppScreen.Settings))
        // My body no longer opens over Settings.
        settings.openBody()
        assertEquals(AppScreen.Settings, settings.screen)
        settings.back()
        assertEquals(AppScreen.Menu, settings.screen)

        val body = AppState().apply {
            openMenu()
            openBody()
        }
        assertEquals(AppScreen.Body, body.screen)
        assertEquals(AppScreen.Menu, body.originOf(AppScreen.Body))
        assertEquals(listOf("Home", "Home/Menu", "Home/Menu/Body"), body.screenPaths)
        body.back()
        assertEquals(AppScreen.Menu, body.screen)
    }

    @Test
    fun originOfFindsScreenBelowLastOccurrence() {
        val state = AppState().apply {
            openFood()
            openHistory()
            openFoodDay(LocalDate(2026, 12, 23), LocalDate(2026, 12, 24))
            openHistory()
        }
        assertEquals(AppScreen.Food, state.originOf(AppScreen.History))
        assertEquals(AppScreen.Home, state.originOf(AppScreen.Settings))
        assertEquals(AppScreen.History, state.originOf(AppScreen.Food))
        state.back()
        assertEquals(AppScreen.Food, state.screen)
        assertEquals(AppScreen.History, state.originOf(AppScreen.Food))
    }

    @Test
    fun savedStackWithMenuRestores() {
        val state = AppState().apply {
            openMenu()
            openBody()
        }
        val restored = roundTrip(state)
        assertEquals(AppScreen.Body, restored.screen)
        assertEquals(listOf("Home", "Home/Menu", "Home/Menu/Body"), restored.screenPaths)
        assertEquals(AppScreen.Menu, restored.originOf(AppScreen.Body))
        restored.back()
        assertEquals(AppScreen.Menu, restored.screen)
        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
        assertFalse(restored.canGoBack)

        val history = AppState().apply {
            openMenu()
            openHistory()
        }
        val restoredHistory = roundTrip(history)
        assertEquals(AppScreen.History, restoredHistory.screen)
        assertEquals(AppScreen.Menu, restoredHistory.originOf(AppScreen.History))
        restoredHistory.back()
        assertEquals(AppScreen.Menu, restoredHistory.screen)
    }

    @Test
    fun oldSavedStacksRestoreAndGoBack() {
        val base = assertNotNull(save(AppState())) as Map<String, Any>
        fun withScreens(vararg screens: String): AppState =
            assertNotNull(
                AppState.Saver.restore(base + ("screens" to screens.joinToString(","))),
            )

        val history = withScreens("Home", "History")
        assertEquals(AppScreen.History, history.screen)
        history.back()
        assertEquals(AppScreen.Home, history.screen)
        assertFalse(history.canGoBack)

        val settings = withScreens("Home", "Settings")
        assertEquals(AppScreen.Settings, settings.screen)
        assertEquals(AppScreen.Home, settings.originOf(AppScreen.Settings))
        settings.back()
        assertEquals(AppScreen.Home, settings.screen)

        val body = withScreens("Home", "Settings", "Body")
        assertEquals(AppScreen.Body, body.screen)
        assertEquals(AppScreen.Settings, body.originOf(AppScreen.Body))
        assertEquals(AppScreen.Home, body.originOf(AppScreen.Settings))
        body.back()
        assertEquals(AppScreen.Settings, body.screen)
        body.back()
        assertEquals(AppScreen.Home, body.screen)
    }

    @Test
    fun menuOpensOnlyFromRootFoodBoard() {
        val today = LocalDate(2026, 12, 24)
        fun blocked(state: AppState) {
            state.openMenu()
            assertEquals(AppScreen.Food, state.screen)
            assertEquals(listOf("Home", "Home/Food"), state.screenPaths)
        }

        blocked(
            AppState().apply {
                openFood()
                food.openMeals(emptyList(), "ru", FoodScreen.FIRST)
            },
        )
        blocked(
            AppState().apply {
                openFood()
                food.openSetup(fromSettings = false)
            },
        )
        blocked(
            AppState().apply {
                openFood()
                food.showSettings()
            },
        )
        blocked(
            AppState().apply {
                openFood()
                food.openStats(PeriodKind.WEEK, today, fromCalendar = false)
            },
        )
        blocked(
            AppState().apply {
                openFood()
                food.openDaySheet(today, choice = null, meals = null, listId = null)
            },
        )
        blocked(
            AppState().apply {
                openFood()
                food.openAdd(today, "Завтрак")
            },
        )
        blocked(
            AppState().apply {
                openFood()
                food.openOwnProduct(null, name = "Свой продукт")
            },
        )

        // The first entry and the plain diary can leave to the menu.
        val first = AppState().apply { openFood() }
        first.openMenu()
        assertEquals(AppScreen.Menu, first.screen)

        val diary = AppState().apply {
            openFood()
            food.goPrevious(today)
            food.toggleMealOpen("Завтрак")
        }
        diary.openMenu()
        assertEquals(AppScreen.Menu, diary.screen)
        assertEquals(listOf("Home", "Home/Menu"), diary.screenPaths)
    }

    @Test
    fun saverKeepsSettingsFromMenuAndScreensAboveIt() {
        val today = LocalDate(2026, 12, 24)
        val menu = AppState().apply {
            openMenu()
            openSettings()
            openSettingsExercises()
        }
        val menuRestored = roundTrip(menu)
        assertEquals(AppScreen.SettingsExercises, menuRestored.screen)
        assertEquals(AppScreen.Menu, menuRestored.originOf(AppScreen.Settings))
        assertEquals(
            listOf(
                "Home",
                "Home/Menu",
                "Home/Menu/Settings",
                "Home/Menu/Settings/SettingsExercises",
            ),
            menuRestored.screenPaths,
        )
        menuRestored.back()
        assertEquals(AppScreen.Settings, menuRestored.screen)
        menuRestored.back()
        assertEquals(AppScreen.Menu, menuRestored.screen)
        menuRestored.back()
        assertEquals(AppScreen.Home, menuRestored.screen)

        val aboveSettings = listOf(
            AppScreen.SettingsExercises,
            AppScreen.SettingsData,
            AppScreen.SettingsApp,
        )
        for (screen in aboveSettings) {
            val state = AppState().apply {
                openMenu()
                when (screen) {
                    AppScreen.SettingsExercises -> {
                        openSettings()
                        openSettingsExercises()
                    }
                    AppScreen.SettingsData -> {
                        openSettings()
                        openSettingsData()
                    }
                    AppScreen.SettingsApp -> {
                        openSettings()
                        openSettingsApp()
                    }
                    else -> error("Not a screen above Settings: $screen")
                }
            }
            assertEquals(screen, state.screen)
            val restored = roundTrip(state)
            assertEquals(screen, restored.screen)
            assertEquals(AppScreen.Menu, restored.originOf(AppScreen.Settings))
            assertEquals(
                listOf("Home", "Home/Menu", "Home/Menu/Settings"),
                restored.screenPaths.take(3),
            )
            while (restored.screen != AppScreen.Settings) restored.back()
            restored.back()
            assertEquals(AppScreen.Menu, restored.screen)
            restored.back()
            assertEquals(AppScreen.Home, restored.screen)
        }

        val aboveBody = listOf(
            AppScreen.Body,
            AppScreen.BodyBasics,
            AppScreen.BodyComposition,
            AppScreen.BodyGirths,
            AppScreen.BodyEntry,
            AppScreen.BodyMetric,
        )
        for (screen in aboveBody) {
            val state = AppState().apply {
                openMenu()
                when (screen) {
                    AppScreen.Body -> openBody()
                    AppScreen.BodyBasics -> {
                        openBody()
                        openBodyPart(BodyPart.BASIC)
                    }
                    AppScreen.BodyComposition -> {
                        openBody()
                        openBodyPart(BodyPart.COMPOSITION)
                    }
                    AppScreen.BodyGirths -> {
                        openBody()
                        openBodyPart(BodyPart.GIRTH)
                    }
                    AppScreen.BodyEntry -> {
                        openBody()
                        openBodyPart(BodyPart.GIRTH)
                        openBodyEntry(
                            newBodyEntryDraft(BodyPart.GIRTH, today, emptyList(), ','),
                        )
                    }
                    AppScreen.BodyMetric -> {
                        openBody()
                        openBodyPart(BodyPart.BASIC)
                        openBodyMetric(BodyMetric.WEIGHT)
                    }
                    else -> error("Not a screen above Body: $screen")
                }
            }
            assertEquals(screen, state.screen)
            val restored = roundTrip(state)
            assertEquals(screen, restored.screen)
            assertEquals(AppScreen.Menu, restored.originOf(AppScreen.Body))
            assertEquals(
                listOf("Home", "Home/Menu", "Home/Menu/Body"),
                restored.screenPaths.take(3),
            )
            while (restored.screen != AppScreen.Body) restored.back()
            restored.back()
            assertEquals(AppScreen.Menu, restored.screen)
            restored.back()
            assertEquals(AppScreen.Home, restored.screen)
        }
    }

    private fun roundTrip(state: AppState): AppState =
        assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }
}
