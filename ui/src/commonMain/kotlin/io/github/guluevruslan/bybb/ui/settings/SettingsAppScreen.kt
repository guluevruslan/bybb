package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.settings_app
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language
import io.github.guluevruslan.bybb.ui.generated.resources.settings_lock
import io.github.guluevruslan.bybb.ui.generated.resources.settings_notifications
import io.github.guluevruslan.bybb.ui.generated.resources.settings_notifications_off
import io.github.guluevruslan.bybb.ui.generated.resources.settings_notifications_on
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme
import io.github.guluevruslan.bybb.ui.generated.resources.settings_weight_unit
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsAppScreen(
    backTitle: String,
    language: LanguageChoice,
    theme: ThemeChoice,
    notificationsEnabled: Boolean,
    onBack: () -> Unit,
    onNotifications: () -> Unit,
    onLanguage: () -> Unit,
    onTheme: () -> Unit,
    modifier: Modifier = Modifier,
    weightUnit: WeightUnit = WeightUnit.KG,
    onWeightUnit: () -> Unit = {},
    lockChoice: AppLockChoice = AppLockChoice.OFF,
    onLock: () -> Unit = {},
    notifications: NotificationSettings = NotificationSettings(),
) {
    val notificationsOn = notificationsEnabled && (notifications.workouts || notifications.intakes)
    SettingsScaffold(
        backTitle = backTitle,
        onBack = onBack,
        modifier = modifier,
    ) {
        SettingsTitle(stringResource(Res.string.settings_app))
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsRow(
                title = stringResource(Res.string.settings_lock),
                value = lockChoiceText(lockChoice),
                onClick = onLock,
            )
            SettingsRow(
                title = stringResource(Res.string.settings_notifications),
                value = stringResource(
                    if (notificationsOn) {
                        Res.string.settings_notifications_on
                    } else {
                        Res.string.settings_notifications_off
                    },
                ),
                onClick = onNotifications,
            )
            SettingsRow(
                title = stringResource(Res.string.settings_language),
                value = languageChoiceText(language),
                onClick = onLanguage,
            )
            SettingsRow(
                title = stringResource(Res.string.settings_weight_unit),
                value = weightUnitChoiceText(weightUnit),
                onClick = onWeightUnit,
            )
            SettingsRow(
                title = stringResource(Res.string.settings_theme),
                value = themeChoiceText(theme),
                onClick = onTheme,
            )
        }
    }
}
