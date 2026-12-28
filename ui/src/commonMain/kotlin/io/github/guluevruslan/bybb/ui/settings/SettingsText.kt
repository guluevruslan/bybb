package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.format.stepIn
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.item_no_rest
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_none
import io.github.guluevruslan.bybb.ui.generated.resources.seconds_count
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language_en
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language_ru
import io.github.guluevruslan.bybb.ui.generated.resources.settings_language_system
import io.github.guluevruslan.bybb.ui.generated.resources.settings_lock_after_5
import io.github.guluevruslan.bybb.ui.generated.resources.settings_lock_every
import io.github.guluevruslan.bybb.ui.generated.resources.settings_lock_off
import io.github.guluevruslan.bybb.ui.generated.resources.settings_step_value
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme_dark
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme_light
import io.github.guluevruslan.bybb.ui.generated.resources.settings_theme_system
import io.github.guluevruslan.bybb.ui.generated.resources.settings_weight_unit_kg
import io.github.guluevruslan.bybb.ui.generated.resources.settings_weight_unit_lb
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun secondsText(seconds: Int): String =
    pluralStringResource(Res.plurals.seconds_count, seconds, seconds)

@Composable
fun restSettingsText(seconds: Int): String = if (seconds > 0) {
    Format.duration(seconds)
} else {
    stringResource(Res.string.item_no_rest)
}

@Composable
fun stepSettingsText(
    grams: Int,
    decimalSeparator: Char,
    unit: WeightUnit = WeightUnit.KG,
): String = stringResource(
    Res.string.settings_step_value,
    Format.weight(stepIn(grams, unit), decimalSeparator, unit),
    weightUnitLabel(unit),
)

@Composable
fun prepSettingsText(seconds: Int): String = if (seconds > 0) {
    secondsText(seconds)
} else {
    stringResource(Res.string.log_prep_none)
}

@Composable
fun lockChoiceText(choice: AppLockChoice): String = when (choice) {
    AppLockChoice.OFF -> stringResource(Res.string.settings_lock_off)
    AppLockChoice.EVERY -> stringResource(Res.string.settings_lock_every)
    AppLockChoice.AFTER_5 -> stringResource(Res.string.settings_lock_after_5)
}

@Composable
fun languageChoiceText(choice: LanguageChoice): String = when (choice) {
    LanguageChoice.SYSTEM -> stringResource(Res.string.settings_language_system)
    LanguageChoice.RU -> stringResource(Res.string.settings_language_ru)
    LanguageChoice.EN -> stringResource(Res.string.settings_language_en)
}

@Composable
fun themeChoiceText(choice: ThemeChoice): String = when (choice) {
    ThemeChoice.SYSTEM -> stringResource(Res.string.settings_theme_system)
    ThemeChoice.LIGHT -> stringResource(Res.string.settings_theme_light)
    ThemeChoice.DARK -> stringResource(Res.string.settings_theme_dark)
}

@Composable
fun weightUnitChoiceText(unit: WeightUnit): String = when (unit) {
    WeightUnit.KG -> stringResource(Res.string.settings_weight_unit_kg)
    WeightUnit.LB -> stringResource(Res.string.settings_weight_unit_lb)
}
