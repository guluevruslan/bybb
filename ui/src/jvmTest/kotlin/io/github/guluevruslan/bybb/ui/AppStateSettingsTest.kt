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
        assertEquals(AppScreen.Settings, state.screen)
        assertEquals(listOf("Home", "Home/Settings"), state.screenPaths)
        assertTrue(state.canGoBack)

        // A double tap keeps one screen.
        state.openSettings()
        assertEquals(listOf("Home", "Home/Settings"), state.screenPaths)

        state.openSettingsExercises()
        assertEquals(AppScreen.SettingsExercises, state.screen)
        assertEquals(
            listOf("Home", "Home/Settings", "Home/Settings/SettingsExercises"),
            state.screenPaths,
        )
        state.openSettingsData()
        assertEquals(AppScreen.SettingsExercises, state.screen)

        state.back()
        assertEquals(AppScreen.Settings, state.screen)
        state.openSettingsData()
        assertEquals(
            listOf("Home", "Home/Settings", "Home/Settings/SettingsData"),
            state.screenPaths,
        )
        state.back()
        assertEquals(AppScreen.Settings, state.screen)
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

        state.openSettings()
        state.openSettingsApp()
        assertEquals(AppScreen.SettingsApp, state.screen)
        assertEquals(
            listOf("Home", "Home/Settings", "Home/Settings/SettingsApp"),
            state.screenPaths,
        )
        state.openSettingsApp()
        assertEquals(
            listOf("Home", "Home/Settings", "Home/Settings/SettingsApp"),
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
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun saverKeepsAppSettingsScreenAndSheet() {
        val state = AppState()
        state.openSettings()
        state.openSettingsApp()
        state.openSettingsAppSheet(SettingsAppSheet.LANGUAGE)
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.SettingsApp, restored.screen)
        assertEquals(SettingsAppSheet.LANGUAGE, restored.settingsAppSheet)
        restored.back()
        assertEquals(SettingsAppSheet.NONE, restored.settingsAppSheet)
        assertEquals(AppScreen.SettingsApp, restored.screen)

        val older = assertNotNull(
            AppState.Saver.restore((assertNotNull(save(state)) as List<*>).take(148)),
        )
        assertEquals(AppScreen.SettingsApp, older.screen)
        assertEquals(SettingsAppSheet.NONE, older.settingsAppSheet)
    }

    @Test
    fun settingsSheetsOpenOnlyOnExercisesScreenAndBackClosesThemFirst() {
        val state = AppState()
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
        assertEquals(AppScreen.Home, state.screen)
        assertEquals(SettingsDraft(), state.settingsDraft)
    }

    @Test
    fun changeDraftIsIgnoredWithoutAnOpenSheet() {
        val state = AppState()
        state.openSettings()
        state.openSettingsExercises()
        state.changeSettingsDraft(SettingsDraft.forPrep(AppSettings(prepSeconds = 20)))
        assertEquals(SettingsSheet.NONE, state.settingsDraft.sheet)
        assertEquals(AppSettings.DEFAULT_PREP_SECONDS, state.settingsDraft.prepSeconds)
    }

    @Test
    fun saverKeepsSettingsScreensAndOpenSheetWithTypedText() {
        val state = AppState()
        state.openSettings()
        state.openSettingsExercises()
        state.openSettingsSheet(SettingsDraft.forExtend(settings))
        state.changeSettingsDraft(state.settingsDraft.withExtendOwn("7"))

        val saved = assertNotNull(save(state)) as List<*>
        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.SettingsExercises, restored.screen)
        assertEquals(
            listOf("Home", "Home/Settings", "Home/Settings/SettingsExercises"),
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
        assertEquals(AppScreen.Home, restored.screen)
    }

    @Test
    fun saverKeepsWheelAndDraftValuesOfRestSheet() {
        val state = AppState()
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
        state.openSettings()
        state.openSettingsExercises()
        state.openSettingsSheet(SettingsDraft.forRest(settings))
        val saved = assertNotNull(save(state)) as List<*>
        val older = assertNotNull(AppState.Saver.restore(saved.take(138)))
        assertEquals(AppScreen.SettingsExercises, older.screen)
        assertEquals(SettingsDraft(), older.settingsDraft)
        older.back()
        assertEquals(AppScreen.Settings, older.screen)
    }

    @Test
    fun settingsOpenFromThreeRootsAndBackKeepsTheirState() {
        val home = AppState()
        home.openSettings()
        assertEquals(AppScreen.Settings, home.screen)
        assertEquals(AppScreen.Home, home.settingsOrigin)
        assertEquals(listOf("Home", "Home/Settings"), home.screenPaths)
        home.openSettings()
        assertEquals(listOf("Home", "Home/Settings"), home.screenPaths)

        val history = AppState()
        history.openHistory()
        history.historyMonth = YearMonth(2026, 11)
        history.selectHistoryDay(LocalDate(2026, 11, 24))
        history.openSettings()
        assertEquals(AppScreen.Settings, history.screen)
        assertEquals(AppScreen.History, history.settingsOrigin)
        assertEquals(
            listOf("Home", "Home/History", "Home/History/Settings"),
            history.screenPaths,
        )
        history.openSettings()
        assertEquals(
            listOf("Home", "Home/History", "Home/History/Settings"),
            history.screenPaths,
        )
        history.back()
        assertEquals(AppScreen.History, history.screen)
        assertEquals(YearMonth(2026, 11), history.historyMonth)
        assertEquals(LocalDate(2026, 11, 24), history.historyDay)

        val today = LocalDate(2026, 12, 24)
        val food = AppState()
        food.openFood()
        food.food.goPrevious(today)
        food.food.toggleMealOpen("Завтрак")
        food.openSettings()
        assertEquals(AppScreen.Settings, food.screen)
        assertEquals(AppScreen.Food, food.settingsOrigin)
        assertEquals(listOf("Home", "Home/Food", "Home/Food/Settings"), food.screenPaths)
        food.openSettings()
        assertEquals(listOf("Home", "Home/Food", "Home/Food/Settings"), food.screenPaths)
        food.back()
        assertEquals(AppScreen.Food, food.screen)
        assertEquals(LocalDate(2026, 12, 23), food.food.currentDay(today))
        assertTrue(food.food.isMealOpen("Завтрак"))

        val calendar = AppState()
        calendar.openHistory()
        calendar.openFoodDay(LocalDate(2026, 12, 23), today)
        calendar.food.toggleMealOpen("Обед")
        calendar.openSettings()
        assertEquals(AppScreen.Settings, calendar.screen)
        assertEquals(AppScreen.Food, calendar.settingsOrigin)
        assertEquals(
            listOf(
                "Home",
                "Home/History",
                "Home/History/Food",
                "Home/History/Food/Settings",
            ),
            calendar.screenPaths,
        )
        // Opening Settings does not leave Food.
        assertEquals(LocalDate(2026, 12, 23), calendar.food.currentDay(today))
        assertTrue(calendar.food.diaryFromCalendar)
        calendar.back()
        assertEquals(AppScreen.Food, calendar.screen)
        assertEquals(LocalDate(2026, 12, 23), calendar.food.currentDay(today))
        assertTrue(calendar.food.isMealOpen("Обед"))
        assertTrue(calendar.food.diaryFromCalendar)
        calendar.back()
        assertEquals(AppScreen.History, calendar.screen)
    }

    @Test
    fun settingsDoNotOpenOverOtherFoodScreensSheetsOrEditors() {
        val today = LocalDate(2026, 12, 24)
        fun blocked(state: AppState) {
            state.openSettings()
            assertEquals(AppScreen.Food, state.screen)
            assertEquals(listOf("Home", "Home/Food"), state.screenPaths)
        }

        blocked(AppState().apply {
            openFood()
            food.openMeals(emptyList(), "ru", FoodScreen.FIRST)
        })
        blocked(AppState().apply {
            openFood()
            food.openSetup(fromSettings = false)
        })
        blocked(AppState().apply {
            openFood()
            food.showSettings()
        })
        blocked(AppState().apply {
            openFood()
            food.openStats(PeriodKind.WEEK, today, fromCalendar = false)
        })
        blocked(AppState().apply {
            openFood()
            food.openDaySheet(today, choice = null, meals = null, listId = null)
        })
        blocked(AppState().apply {
            openFood()
            food.openAdd(today, "Завтрак")
        })
        blocked(AppState().apply {
            openFood()
            food.openOwnProduct(null, plain = true, name = "Свой продукт")
        })
        blocked(AppState().apply {
            openFood()
            food.openPickNorm(fromSettings = false)
        })

        // The first entry and the plain diary are allowed.
        val first = AppState().apply { openFood() }
        first.openSettings()
        assertEquals(AppScreen.Settings, first.screen)
        assertEquals(AppScreen.Food, first.settingsOrigin)
        val diary = AppState().apply {
            openFood()
            food.goPrevious(today)
        }
        diary.openSettings()
        assertEquals(AppScreen.Settings, diary.screen)
        assertEquals(AppScreen.Food, diary.settingsOrigin)
    }

    @Test
    fun saverKeepsSettingsFromEveryOriginAndScreensAboveIt() {
        val today = LocalDate(2026, 12, 24)
        val home = AppState().apply {
            openSettings()
            openSettingsExercises()
        }
        val homeRestored = roundTrip(home)
        assertEquals(AppScreen.SettingsExercises, homeRestored.screen)
        assertEquals(AppScreen.Home, homeRestored.settingsOrigin)
        assertEquals(
            listOf(
                "Home",
                "Home/Settings",
                "Home/Settings/SettingsExercises",
            ),
            homeRestored.screenPaths,
        )
        homeRestored.back()
        assertEquals(AppScreen.Settings, homeRestored.screen)
        homeRestored.back()
        assertEquals(AppScreen.Home, homeRestored.screen)

        val history = AppState().apply {
            openHistory()
            historyMonth = YearMonth(2026, 11)
            openSettings()
            openSettingsData()
        }
        val historyRestored = roundTrip(history)
        assertEquals(AppScreen.SettingsData, historyRestored.screen)
        assertEquals(AppScreen.History, historyRestored.settingsOrigin)
        assertEquals(
            listOf(
                "Home",
                "Home/History",
                "Home/History/Settings",
                "Home/History/Settings/SettingsData",
            ),
            historyRestored.screenPaths,
        )
        historyRestored.back()
        assertEquals(AppScreen.Settings, historyRestored.screen)
        historyRestored.back()
        assertEquals(AppScreen.History, historyRestored.screen)
        assertEquals(YearMonth(2026, 11), historyRestored.historyMonth)

        val food = AppState().apply {
            openFood()
            food.goPrevious(today)
            food.toggleMealOpen("Завтрак")
            openSettings()
            openSettingsApp()
        }
        val foodRestored = roundTrip(food)
        assertEquals(AppScreen.SettingsApp, foodRestored.screen)
        assertEquals(AppScreen.Food, foodRestored.settingsOrigin)
        assertEquals(
            listOf(
                "Home",
                "Home/Food",
                "Home/Food/Settings",
                "Home/Food/Settings/SettingsApp",
            ),
            foodRestored.screenPaths,
        )
        foodRestored.back()
        assertEquals(AppScreen.Settings, foodRestored.screen)
        foodRestored.back()
        assertEquals(AppScreen.Food, foodRestored.screen)
        assertEquals(LocalDate(2026, 12, 23), foodRestored.food.currentDay(today))
        assertTrue(foodRestored.food.isMealOpen("Завтрак"))

        val above = listOf(
            AppScreen.SettingsExercises,
            AppScreen.SettingsData,
            AppScreen.SettingsApp,
            AppScreen.Body,
            AppScreen.BodyBasics,
            AppScreen.BodyComposition,
            AppScreen.BodyGirths,
            AppScreen.BodyEntry,
            AppScreen.BodyMetric,
        )
        for (screen in above) {
            val state = AppState().apply {
                openHistory()
                openFoodDay(LocalDate(2026, 12, 23), today)
                openSettings()
                when (screen) {
                    AppScreen.SettingsExercises -> openSettingsExercises()
                    AppScreen.SettingsData -> openSettingsData()
                    AppScreen.SettingsApp -> openSettingsApp()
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
                    else -> error("Not a screen above Settings: $screen")
                }
            }
            assertEquals(screen, state.screen)
            val restored = roundTrip(state)
            assertEquals(screen, restored.screen)
            assertEquals(AppScreen.Food, restored.settingsOrigin)
            assertEquals(
                listOf(
                    "Home",
                    "Home/History",
                    "Home/History/Food",
                    "Home/History/Food/Settings",
                ),
                restored.screenPaths.take(4),
            )
            while (restored.screen != AppScreen.Settings) restored.back()
            restored.back()
            assertEquals(AppScreen.Food, restored.screen)
            assertEquals(LocalDate(2026, 12, 23), restored.food.currentDay(today))
            assertTrue(restored.food.diaryFromCalendar)
            restored.back()
            assertEquals(AppScreen.History, restored.screen)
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
