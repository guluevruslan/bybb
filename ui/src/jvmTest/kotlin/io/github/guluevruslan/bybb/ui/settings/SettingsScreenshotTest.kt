package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.settings
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language_en
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language_ru
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language_system
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme_dark
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme_light
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme_system
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import org.jetbrains.compose.resources.stringResource

class SettingsScreenshotTest {
    private val sample = AppSettings()

    @Composable
    private fun SettingsContent(backTitle: String = stringResource(Res.string.title_workouts)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            SettingsScreen(
                backTitle = backTitle,
                onBack = {},
                onBody = {},
                onExercises = {},
                onData = {},
                onApp = {},
            )
        }
    }

    @Composable
    private fun ExercisesContent(settings: AppSettings = sample) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            SettingsExercisesScreen(
                settings = settings,
                backTitle = stringResource(Res.string.settings),
                onBack = {},
                onRest = {},
                onExtend = {},
                onStep = {},
                onPrep = {},
            )
        }
    }

    @Composable
    private fun DataContent() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            SettingsDataScreen(
                backTitle = stringResource(Res.string.settings),
                onBack = {},
                onBackup = {},
                onExport = {},
            )
        }
    }

    @Composable
    private fun AppContent() {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            SettingsAppScreen(
                backTitle = stringResource(Res.string.settings),
                language = LanguageChoice.SYSTEM,
                theme = ThemeChoice.SYSTEM,
                notificationsEnabled = false,
                onBack = {},
                onNotifications = {},
                onLanguage = {},
                onTheme = {},
            )
        }
    }

    @Composable
    private fun SheetContent(content: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            content()
        }
    }

    @Test
    fun settingsRu() = screenshots("settings-ru") {
        SettingsContent()
    }

    @Test
    fun settingsFromCalendarRu() = screenshots(
        name = "settings-from-calendar-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        SettingsContent(backTitle = stringResource(Res.string.history))
    }

    @Test
    fun settingsExercisesRu() = screenshots("settings-exercises-ru") {
        ExercisesContent()
    }

    @Test
    fun settingsEn() = screenshots(
        name = "settings-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        SettingsContent()
    }

    @Test
    fun settingsExercisesEn() = screenshots(
        name = "settings-exercises-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        ExercisesContent()
    }

    @Test
    fun settingsRestRu() = screenshots(
        name = "settings-rest-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            SettingsRestSheet(
                draft = SettingsDraft.forRest(sample),
                onDraft = {},
                onWheel = {},
                onSave = {},
                onClose = {},
            )
        }
    }

    @Test
    fun settingsExtendRu() = screenshots(
        name = "settings-extend-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            SettingsExtendSheet(
                draft = SettingsDraft.forExtend(sample),
                onDraft = {},
                onSave = {},
                onClose = {},
            )
        }
    }

    @Test
    fun settingsExtendOwnRu() = screenshots(
        name = "settings-extend-own-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            SettingsExtendSheet(
                draft = SettingsDraft.forExtend(sample).withExtendOwn("7"),
                onDraft = {},
                onSave = {},
                onClose = {},
            )
        }
    }

    @Test
    fun settingsStepRu() = screenshots(
        name = "settings-step-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            SettingsStepSheet(
                draft = SettingsDraft.forStep(sample, ','),
                onDraft = {},
                onSave = {},
                onClose = {},
            )
        }
    }

    @Test
    fun settingsPrepRu() = screenshots(
        name = "settings-prep-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            SettingsPrepSheet(
                draft = SettingsDraft.forPrep(sample),
                onDraft = {},
                onSave = {},
                onClose = {},
            )
        }
    }

    @Test
    fun settingsDataRu() = screenshots(
        name = "settings-data-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        DataContent()
    }

    @Test
    fun settingsAppRu() = screenshots("settings-app-ru") {
        AppContent()
    }

    @Test
    fun settingsAppEn() = screenshots(
        name = "settings-app-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        AppContent()
    }

    @Test
    fun settingsThemeRu() = screenshots(
        name = "settings-theme-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            SettingsChoiceSheet(
                title = stringResource(Res.string.settings_theme),
                options = listOf(
                    stringResource(Res.string.settings_theme_system),
                    stringResource(Res.string.settings_theme_light),
                    stringResource(Res.string.settings_theme_dark),
                ),
                selectedIndex = 0,
                onSelect = {},
                onClose = {},
            )
        }
    }

    @Test
    fun settingsLanguageRu() = screenshots(
        name = "settings-language-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            SettingsChoiceSheet(
                title = stringResource(Res.string.settings_language),
                options = listOf(
                    stringResource(Res.string.settings_language_system),
                    stringResource(Res.string.settings_language_ru),
                    stringResource(Res.string.settings_language_en),
                ),
                selectedIndex = 0,
                onSelect = {},
                onClose = {},
            )
        }
    }
}
