package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.SettingActions
import io.github.guluevruslan.bybb.ui.components.TimeSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheetKind
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.rest_between_sets
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme
import io.github.guluevruslan.bybb.ui.generated.resources.settings_weight_unit
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsSheetsHost(
    state: AppState,
    settingActions: SettingActions,
    appSettings: AppSettings,
    language: LanguageChoice,
    lockChoice: AppLockChoice,
    writeSetting: (suspend () -> Unit, () -> Unit) -> Unit,
    onLock: (AppLockChoice) -> Unit,
) {
    val settingsSheetDraft = state.settingsDraft
    if (
        state.screen == AppScreen.SettingsExercises &&
        settingsSheetDraft.sheet != SettingsSheet.NONE
    ) {
        when (settingsSheetDraft.sheet) {
            SettingsSheet.REST -> {
                if (settingsSheetDraft.wheel) {
                    TimeSheet(
                        title = stringResource(Res.string.rest_between_sets),
                        first = settingsSheetDraft.restSeconds / 60,
                        second = settingsSheetDraft.restSeconds % 60,
                        kind = TimeSheetKind.MINUTES,
                        onCancel = state::closeSettingsWheel,
                        onDone = { first, second ->
                            state.changeSettingsDraft(
                                state.settingsDraft
                                    .withRest(first * 60 + second)
                                    .copy(wheel = false),
                            )
                        },
                    )
                } else {
                    SettingsRestSheet(
                        draft = settingsSheetDraft,
                        onDraft = state::changeSettingsDraft,
                        onWheel = state::openSettingsWheel,
                        onSave = {
                            val value = settingsSheetDraft.restSeconds
                            writeSetting(
                                { settingActions.setRestSeconds(value) },
                                state::closeSettingsSheet,
                            )
                        },
                        onClose = state::back,
                    )
                }
            }

            SettingsSheet.EXTEND -> {
                SettingsExtendSheet(
                    draft = settingsSheetDraft,
                    onDraft = state::changeSettingsDraft,
                    onSave = {
                        val value = settingsSheetDraft.extendValue
                        if (value != null) {
                            writeSetting(
                                { settingActions.setExtendSeconds(value) },
                                state::closeSettingsSheet,
                            )
                        }
                    },
                    onClose = state::back,
                )
            }

            SettingsSheet.STEP -> {
                SettingsStepSheet(
                    draft = settingsSheetDraft,
                    onDraft = state::changeSettingsDraft,
                    onSave = {
                        val value = settingsSheetDraft.stepValue
                        if (value != null) {
                            writeSetting(
                                { settingActions.setWeightStepGrams(value) },
                                state::closeSettingsSheet,
                            )
                        }
                    },
                    onClose = state::back,
                )
            }

            SettingsSheet.PREP -> {
                SettingsPrepSheet(
                    draft = settingsSheetDraft,
                    onDraft = state::changeSettingsDraft,
                    onSave = {
                        val value = settingsSheetDraft.prepSeconds
                        writeSetting(
                            { settingActions.setPrepSeconds(value) },
                            state::closeSettingsSheet,
                        )
                    },
                    onClose = state::back,
                )
            }

            SettingsSheet.NONE -> Unit
        }
    }

    if (state.screen == AppScreen.SettingsApp) {
        when (state.settingsAppSheet) {
            SettingsAppSheet.LOCK -> {
                SettingsLockSheet(
                    choice = lockChoice,
                    onSelect = onLock,
                    onClose = state::back,
                )
            }

            SettingsAppSheet.LANGUAGE -> {
                val choices = LanguageChoice.entries
                SettingsChoiceSheet(
                    title = stringResource(Res.string.settings_language),
                    options = choices.map { languageChoiceText(it) },
                    selectedIndex = choices.indexOf(language),
                    onSelect = { index ->
                        val choice = choices[index]
                        writeSetting(
                            { settingActions.setLanguage(choice) },
                            state::closeSettingsAppSheet,
                        )
                    },
                    onClose = state::back,
                )
            }

            SettingsAppSheet.WEIGHT_UNIT -> {
                val choices = WeightUnit.entries
                SettingsChoiceSheet(
                    title = stringResource(Res.string.settings_weight_unit),
                    options = choices.map { weightUnitChoiceText(it) },
                    selectedIndex = choices.indexOf(appSettings.weightUnit),
                    onSelect = { index ->
                        val choice = choices[index]
                        writeSetting(
                            { settingActions.setWeightUnit(choice) },
                            state::closeSettingsAppSheet,
                        )
                    },
                    onClose = state::back,
                )
            }

            SettingsAppSheet.THEME -> {
                val choices = ThemeChoice.entries
                SettingsChoiceSheet(
                    title = stringResource(Res.string.settings_theme),
                    options = choices.map { themeChoiceText(it) },
                    selectedIndex = choices.indexOf(appSettings.theme),
                    onSelect = { index ->
                        val choice = choices[index]
                        writeSetting(
                            { settingActions.setTheme(choice) },
                            state::closeSettingsAppSheet,
                        )
                    },
                    onClose = state::back,
                )
            }

            SettingsAppSheet.NONE -> Unit
        }
    }
}
