package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.ui.components.NumberStepper
import io.github.guluevruslan.bybb.ui.components.PillChip
import io.github.guluevruslan.bybb.ui.components.RadioRow
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.duration_minutes_short
import io.github.guluevruslan.bybb.ui.generated.resources.notify_as_settings
import io.github.guluevruslan.bybb.ui.generated.resources.notify_chip_30
import io.github.guluevruslan.bybb.ui.generated.resources.notify_chip_hour
import io.github.guluevruslan.bybb.ui.generated.resources.notify_every
import io.github.guluevruslan.bybb.ui.generated.resources.notify_interval_30
import io.github.guluevruslan.bybb.ui.generated.resources.notify_interval_60
import io.github.guluevruslan.bybb.ui.generated.resources.notify_interval_hours
import io.github.guluevruslan.bybb.ui.generated.resources.notify_interval_hours_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.notify_interval_less
import io.github.guluevruslan.bybb.ui.generated.resources.notify_interval_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.notify_interval_more
import io.github.guluevruslan.bybb.ui.generated.resources.notify_interval_own
import io.github.guluevruslan.bybb.ui.generated.resources.notify_mode_once
import io.github.guluevruslan.bybb.ui.generated.resources.notify_mode_repeat
import io.github.guluevruslan.bybb.ui.generated.resources.notify_now_once
import io.github.guluevruslan.bybb.ui.generated.resources.notify_now_repeat
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

/** The interval of a repeat as short text: "45 мин", "1 ч 15 мин". */
@Composable
fun reminderIntervalText(minutes: Int): String = when {
    minutes == 30 -> stringResource(Res.string.notify_interval_30)
    minutes == 60 -> stringResource(Res.string.notify_interval_60)
    minutes < 60 -> stringResource(Res.string.notify_interval_minutes, minutes)
    minutes % 60 == 0 -> stringResource(Res.string.notify_interval_hours, minutes / 60)
    else -> stringResource(
        Res.string.notify_interval_hours_minutes,
        minutes / 60,
        minutes % 60,
    )
}

/**
 * The radio rows of a reminder mode: "As in the settings" (when [includeAsSettings]),
 * "Once" and "Repeat until I mark it" with the shared interval chips and stepper.
 */
@Composable
fun ReminderModeRows(
    mode: ReminderMode?,
    includeAsSettings: Boolean,
    settingsMode: ReminderMode,
    onMode: (ReminderMode?) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (includeAsSettings) {
            val subtitle = when (settingsMode) {
                ReminderMode.Once -> stringResource(Res.string.notify_now_once)
                is ReminderMode.Repeat -> stringResource(
                    Res.string.notify_now_repeat,
                    reminderIntervalText(settingsMode.minutes),
                )
            }
            RadioRow(
                title = stringResource(Res.string.notify_as_settings),
                subtitle = subtitle,
                selected = mode == null,
                onClick = { onMode(null) },
                enabled = enabled,
            )
        }
        RadioRow(
            title = stringResource(Res.string.notify_mode_once),
            subtitle = null,
            selected = mode == ReminderMode.Once,
            onClick = { onMode(ReminderMode.Once) },
            enabled = enabled,
        )
        RadioRow(
            title = stringResource(Res.string.notify_mode_repeat),
            subtitle = null,
            selected = mode is ReminderMode.Repeat,
            onClick = {
                if (mode !is ReminderMode.Repeat) {
                    val minutes = when {
                        mode is ReminderMode.Repeat -> mode.minutes
                        settingsMode is ReminderMode.Repeat -> settingsMode.minutes
                        else -> 30
                    }
                    onMode(ReminderMode.Repeat(minutes))
                }
            },
            enabled = enabled,
            divider = false,
        )
        val repeat = mode as? ReminderMode.Repeat
        if (repeat != null && enabled) {
            ReminderRepeatControls(
                minutes = repeat.minutes,
                onMinutes = { minutes -> onMode(ReminderMode.Repeat(minutes)) },
            )
        }
    }
}

/** The chips "30 minutes", "1 hour", "Own" and the stepper of an own interval. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderRepeatControls(
    minutes: Int,
    onMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(Res.string.notify_every)
    val chipColor = BybbTheme.colors.background
    var own by rememberSaveable { mutableStateOf(minutes != 30 && minutes != 60) }
    var ownText by remember { mutableStateOf(minutes.toString()) }
    LaunchedEffect(minutes) {
        if (ownText.toIntOrNull() != minutes) ownText = minutes.toString()
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PillChip(
                text = stringResource(Res.string.notify_chip_30),
                selected = !own && minutes == 30,
                onClick = {
                    own = false
                    onMinutes(30)
                },
                unselectedColor = chipColor,
            )
            PillChip(
                text = stringResource(Res.string.notify_chip_hour),
                selected = !own && minutes == 60,
                onClick = {
                    own = false
                    onMinutes(60)
                },
                unselectedColor = chipColor,
            )
            PillChip(
                text = stringResource(Res.string.notify_interval_own),
                selected = own,
                onClick = {
                    if (!own) {
                        own = true
                        if (minutes == 30 || minutes == 60) onMinutes(45)
                    }
                },
                unselectedColor = chipColor,
            )
        }
        if (own) {
            NumberStepper(
                value = ownText,
                onValueChange = { text ->
                    val cleaned = text.filter { it in '0'..'9' }.take(3)
                    ownText = cleaned
                    val value = cleaned.toIntOrNull() ?: return@NumberStepper
                    if (value in 15..720 && value % 15 == 0) onMinutes(value)
                },
                lessDescription = stringResource(Res.string.notify_interval_less, label),
                moreDescription = stringResource(Res.string.notify_interval_more, label),
                inputDescription = label,
                onLess = { onMinutes((minutes - 15).coerceAtLeast(15)) },
                onMore = { onMinutes((minutes + 15).coerceAtMost(720)) },
                label = label,
                suffix = stringResource(Res.string.duration_minutes_short),
                modifier = Modifier.fillMaxWidth(),
            )
            if (minutes >= 60) {
                val colors = BybbTheme.colors
                val typography = BybbTheme.typography
                Text(
                    text = reminderIntervalText(minutes),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.text,
                )
            }
        }
    }
}
