package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.NotificationGroup
import io.github.guluevruslan.bybb.core.settings.NotificationKind
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.settings
import io.github.guluevruslan.bybb.ui.originTitle
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsPages(
    state: AppState,
    appSettings: AppSettings,
    separator: Char,
    language: LanguageChoice,
    lockChoice: AppLockChoice,
    notificationsEnabled: Boolean,
    shownNotifications: NotificationSettings,
    onNotificationSettings: () -> Unit,
    onSystemNotificationSettings: () -> Unit,
    exactTimeChoice: Boolean,
    exactAlarmsAllowed: Boolean,
    onExactAlarmSettings: () -> Unit,
    onChange: (NotificationSettings) -> Unit,
    onMode: (ReminderMode) -> Unit,
) {
    when (state.screen) {
        AppScreen.Settings -> {
            SettingsScreen(
                backTitle = originTitle(state.originOf(AppScreen.Settings)),
                onBack = state::back,
                onExercises = state::openSettingsExercises,
                onData = state::openSettingsData,
                onApp = state::openSettingsApp,
            )
        }

        AppScreen.SettingsExercises -> {
            SettingsExercisesScreen(
                settings = appSettings,
                backTitle = stringResource(Res.string.settings),
                onBack = state::back,
                onRest = {
                    state.openSettingsSheet(SettingsDraft.forRest(appSettings))
                },
                onExtend = {
                    state.openSettingsSheet(SettingsDraft.forExtend(appSettings))
                },
                onStep = {
                    state.openSettingsSheet(
                        SettingsDraft.forStep(appSettings, separator),
                    )
                },
                onPrep = {
                    state.openSettingsSheet(SettingsDraft.forPrep(appSettings))
                },
                modifier = Modifier.hiddenWhen(state.settingsDraft.sheet != SettingsSheet.NONE),
            )
        }

        AppScreen.SettingsData -> {
            SettingsDataScreen(
                backTitle = stringResource(Res.string.settings),
                onBack = state::back,
                onBackup = state::openSettingsBackup,
            )
        }

        AppScreen.SettingsApp -> {
            SettingsAppScreen(
                backTitle = stringResource(Res.string.settings),
                language = language,
                theme = appSettings.theme,
                notificationsEnabled = notificationsEnabled,
                notifications = shownNotifications,
                onBack = state::back,
                onNotifications = state::openSettingsNotifications,
                onLanguage = {
                    state.openSettingsAppSheet(SettingsAppSheet.LANGUAGE)
                },
                onWeightUnit = {
                    state.openSettingsAppSheet(SettingsAppSheet.WEIGHT_UNIT)
                },
                onTheme = {
                    state.openSettingsAppSheet(SettingsAppSheet.THEME)
                },
                weightUnit = appSettings.weightUnit,
                lockChoice = lockChoice,
                onLock = {
                    state.openSettingsAppSheet(SettingsAppSheet.LOCK)
                },
                modifier = Modifier.hiddenWhen(state.settingsAppSheet != SettingsAppSheet.NONE),
            )
        }

        AppScreen.SettingsNotifications -> {
            SettingsNotificationsScreen(
                backTitle = originTitle(
                    state.originOf(AppScreen.SettingsNotifications),
                ),
                notifications = shownNotifications,
                notificationsEnabled = notificationsEnabled,
                expanded = state.notificationExpanded,
                onToggleExpanded = state::toggleNotificationGroup,
                onBack = state::back,
                onTurnOn = onNotificationSettings,
                onSoundVibration = onSystemNotificationSettings,
                onNotifyWorkouts = { on ->
                    onChange(
                        shownNotifications.withGroup(
                            NotificationGroup.WORKOUTS,
                            on,
                        ),
                    )
                },
                onWorkoutReminders = { on ->
                    onChange(
                        shownNotifications.withKind(
                            NotificationKind.WORKOUT_REMINDERS,
                            on,
                        ),
                    )
                },
                onDuringWorkout = { on ->
                    onChange(
                        shownNotifications.withKind(
                            NotificationKind.DURING_WORKOUT,
                            on,
                        ),
                    )
                },
                onNotifyIntakes = { on ->
                    onChange(
                        shownNotifications.withGroup(
                            NotificationGroup.INTAKES,
                            on,
                        ),
                    )
                },
                onTakeOn = { on ->
                    onChange(
                        shownNotifications.withKind(
                            NotificationKind.TIME_TO_TAKE,
                            on,
                        ),
                    )
                },
                onCourse = { on ->
                    onChange(
                        shownNotifications.withKind(
                            NotificationKind.COURSE,
                            on,
                        ),
                    )
                },
                onMode = onMode,
                exactTimeChoice = exactTimeChoice,
                exactAlarmsAllowed = exactAlarmsAllowed,
                onExactTime = { on ->
                    onChange(shownNotifications.copy(exactTime = on))
                },
                onExactAlarmSettings = onExactAlarmSettings,
            )
        }

        else -> Unit
    }
}
