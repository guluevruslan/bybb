package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.rest_between_sets
import io.github.guluevruslan.bybb.ui.generated.resources.settings_add_rest
import io.github.guluevruslan.bybb.ui.generated.resources.settings_exercises
import io.github.guluevruslan.bybb.ui.generated.resources.settings_exercises_note
import io.github.guluevruslan.bybb.ui.generated.resources.settings_prep
import io.github.guluevruslan.bybb.ui.generated.resources.settings_weight_step
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsExercisesScreen(
    settings: AppSettings,
    backTitle: String,
    onBack: () -> Unit,
    onRest: () -> Unit,
    onExtend: () -> Unit,
    onStep: () -> Unit,
    onPrep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val separator = stringResource(Res.string.decimal_separator).first()
    SettingsScaffold(
        backTitle = backTitle,
        onBack = onBack,
        modifier = modifier,
    ) {
        SettingsTitle(stringResource(Res.string.settings_exercises))
        Text(
            text = stringResource(Res.string.settings_exercises_note),
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.secondaryText,
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsRow(
                title = stringResource(Res.string.rest_between_sets),
                value = restSettingsText(settings.restSeconds),
                onClick = onRest,
            )
            SettingsRow(
                title = stringResource(Res.string.settings_add_rest),
                value = secondsText(settings.extendSeconds),
                onClick = onExtend,
            )
            SettingsRow(
                title = stringResource(Res.string.settings_weight_step),
                value = stepSettingsText(
                    settings.weightStepGrams,
                    separator,
                    settings.weightUnit,
                ),
                onClick = onStep,
            )
            SettingsRow(
                title = stringResource(Res.string.settings_prep),
                value = prepSettingsText(settings.prepSeconds),
                onClick = onPrep,
            )
        }
    }
}
