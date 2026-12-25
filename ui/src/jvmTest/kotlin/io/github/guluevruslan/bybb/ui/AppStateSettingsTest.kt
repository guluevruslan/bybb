package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.ui.settings.SettingsAppSheet
import io.github.guluevruslan.bybb.ui.settings.SettingsDraft
import io.github.guluevruslan.bybb.ui.settings.SettingsSheet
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

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }
}
