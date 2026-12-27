package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.ui.backup.BackupSheet
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppStateBackupTest {
    private val today = LocalDate(2026, 12, 24)

    @Test
    fun backupScreenSitsAboveDataAndBackReturns() {
        val state = AppState().apply {
            openMenu()
            openSettings()
            openSettingsData()
            openSettingsBackup()
        }
        assertEquals(AppScreen.SettingsBackup, state.screen)
        assertEquals(AppScreen.SettingsData, state.originOf(AppScreen.SettingsBackup))
        assertEquals(
            listOf(
                "Home",
                "Home/Menu",
                "Home/Menu/Settings",
                "Home/Menu/Settings/SettingsData",
                "Home/Menu/Settings/SettingsData/SettingsBackup",
            ),
            state.screenPaths,
        )
        state.back()
        assertEquals(AppScreen.SettingsData, state.screen)
        state.back()
        assertEquals(AppScreen.Settings, state.screen)
    }

    @Test
    fun savedStateNeverContainsThePasswordAndRestoresClosed() {
        val state = AppState().apply {
            openMenu()
            openSettings()
            openSettingsData()
            openSettingsBackup()
            backup.protect = true
            backup.sheet = BackupSheet.SAVE_PASSWORD
            backup.updatePassword("secret1")
        }
        assertEquals("secret1", state.backup.password)
        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val values = flatten(saved)
        assertFalse(
            values.any { value -> value is String && "secret1" in value },
            "The password leaked into the saved state",
        )
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))
        assertEquals(BackupSheet.NONE, restored.backup.sheet)
        assertEquals("", restored.backup.password)
        assertFalse(restored.backup.protect)
        assertEquals("", restored.backup.password)
        assertEquals(BackupSheet.NONE, restored.backup.sheet)
    }

    @Test
    fun resetAfterRestoreDropsOldIdsAndReturnsHome() {
        val programState = AppState().apply {
            openProgram("old-program")
            openPicker()
            openCard("old-card")
        }
        assertEquals(AppScreen.Card, programState.screen)
        programState.resetAfterRestore()
        assertEquals(AppScreen.Home, programState.screen)
        assertEquals(listOf("Home"), programState.screenPaths)
        assertNull(programState.programId)
        assertNull(programState.card.id)
        assertFalse(programState.canGoBack)

        val foodState = AppState().apply {
            openFood()
            food.openAdd(today, "Завтрак")
        }
        val oldFood = foodState.food
        foodState.resetAfterRestore()
        assertEquals(AppScreen.Home, foodState.screen)
        assertTrue(foodState.food !== oldFood)

        val intakeState = AppState().apply {
            openIntakes()
            intake.openAdd()
        }
        val oldIntake = intakeState.intake
        intakeState.resetAfterRestore()
        assertEquals(AppScreen.Home, intakeState.screen)
        assertTrue(intakeState.intake !== oldIntake)
    }

    private fun flatten(value: Any?): List<Any?> = when (value) {
        is List<*> -> value.flatMap { flatten(it) }
        is Array<*> -> value.flatMap { flatten(it) }
        else -> listOf(value)
    }
}
