package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.item_no_rest
import io.github.guluevruslan.bybb.ui.generated.resources.log_prep_none
import io.github.guluevruslan.bybb.ui.generated.resources.settings_step_value
import io.github.guluevruslan.bybb.ui.generated.resources.seconds_count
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
fun stepSettingsText(grams: Int, decimalSeparator: Char): String =
    stringResource(Res.string.settings_step_value, Format.weight(grams, decimalSeparator))

@Composable
fun prepSettingsText(seconds: Int): String = if (seconds > 0) {
    secondsText(seconds)
} else {
    stringResource(Res.string.log_prep_none)
}
