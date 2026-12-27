package io.github.guluevruslan.bybb.ui

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.SettingRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest

class RepositoryActionsTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    @Test
    fun themeIsSavedBeforeOnThemeRuns() = runTest {
        val db = open()
        try {
            val settings = SettingRepository(db)
            var calledWith: ThemeChoice? = null
            var storedWhenCalled: ThemeChoice? = null
            val actions = RepositorySettingActions(
                settings = settings,
                onTheme = { theme ->
                    calledWith = theme
                    storedWhenCalled = runBlocking { settings.settings.first().theme }
                },
                onLanguage = {},
            )

            actions.setTheme(ThemeChoice.DARK)

            assertEquals(ThemeChoice.DARK, calledWith)
            assertEquals(ThemeChoice.DARK, storedWhenCalled)
        } finally {
            db.close()
        }
    }

    @Test
    fun setLanguageCallsOnLanguageAndWritesNothing() = runTest {
        val db = open()
        try {
            val settings = SettingRepository(db)
            val before = settings.settings.first()
            var calledWith: LanguageChoice? = null
            val actions = RepositorySettingActions(
                settings = settings,
                onTheme = {},
                onLanguage = { choice -> calledWith = choice },
            )

            actions.setLanguage(LanguageChoice.RU)

            assertEquals(LanguageChoice.RU, calledWith)
            assertEquals(before, settings.settings.first())
        } finally {
            db.close()
        }
    }
}
