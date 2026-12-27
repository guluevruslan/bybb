package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.settings.NotificationGroup
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.CardAction
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.menu_supplements
import io.github.guluevruslan.bybb.ui.generated.resources.notify_collapsed
import io.github.guluevruslan.bybb.ui.generated.resources.notify_course
import io.github.guluevruslan.bybb.ui.generated.resources.notify_course_sub
import io.github.guluevruslan.bybb.ui.generated.resources.notify_during_workout
import io.github.guluevruslan.bybb.ui.generated.resources.notify_during_workout_sub
import io.github.guluevruslan.bybb.ui.generated.resources.notify_exact_time
import io.github.guluevruslan.bybb.ui.generated.resources.notify_exact_time_permission
import io.github.guluevruslan.bybb.ui.generated.resources.notify_exact_time_sub
import io.github.guluevruslan.bybb.ui.generated.resources.notify_expanded
import io.github.guluevruslan.bybb.ui.generated.resources.notify_group_all
import io.github.guluevruslan.bybb.ui.generated.resources.notify_group_count
import io.github.guluevruslan.bybb.ui.generated.resources.notify_group_off
import io.github.guluevruslan.bybb.ui.generated.resources.notify_off_in_phone
import io.github.guluevruslan.bybb.ui.generated.resources.notify_open_settings
import io.github.guluevruslan.bybb.ui.generated.resources.notify_repeats_stop
import io.github.guluevruslan.bybb.ui.generated.resources.notify_sound
import io.github.guluevruslan.bybb.ui.generated.resources.notify_sound_sub
import io.github.guluevruslan.bybb.ui.generated.resources.notify_take
import io.github.guluevruslan.bybb.ui.generated.resources.notify_take_sub
import io.github.guluevruslan.bybb.ui.generated.resources.notify_turn_on
import io.github.guluevruslan.bybb.ui.generated.resources.notify_workout_reminders
import io.github.guluevruslan.bybb.ui.generated.resources.notify_workout_reminders_sub
import io.github.guluevruslan.bybb.ui.generated.resources.settings_notifications
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsNotificationsScreen(
    backTitle: String,
    notifications: NotificationSettings,
    notificationsEnabled: Boolean,
    expanded: Set<NotificationGroup>,
    onToggleExpanded: (NotificationGroup) -> Unit,
    onBack: () -> Unit,
    onTurnOn: () -> Unit,
    onSoundVibration: () -> Unit,
    onNotifyWorkouts: (Boolean) -> Unit,
    onWorkoutReminders: (Boolean) -> Unit,
    onDuringWorkout: (Boolean) -> Unit,
    onNotifyIntakes: (Boolean) -> Unit,
    onTakeOn: (Boolean) -> Unit,
    onCourse: (Boolean) -> Unit,
    onMode: (ReminderMode) -> Unit,
    exactAlarmsAllowed: Boolean,
    onExactTime: (Boolean) -> Unit,
    onExactAlarmSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsScaffold(
        backTitle = backTitle,
        onBack = onBack,
        modifier = modifier,
    ) {
        SettingsTitle(stringResource(Res.string.settings_notifications))
        if (!notificationsEnabled) {
            NotificationCard {
                Text(
                    text = stringResource(Res.string.notify_off_in_phone),
                    modifier = Modifier.fillMaxWidth(),
                    style = bodyStyle(16, FontWeight.W600, 21.6f),
                    color = BybbTheme.colors.text,
                )
                CardAction(
                    text = stringResource(Res.string.notify_turn_on),
                    onClick = onTurnOn,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        NotificationGroupCard(
            title = stringResource(Res.string.title_workouts),
            secondLine = groupSecondLine(notifications, NotificationGroup.WORKOUTS),
            expanded = NotificationGroup.WORKOUTS in expanded,
            onToggleExpanded = { onToggleExpanded(NotificationGroup.WORKOUTS) },
            mainOn = notifications.workouts,
            onMainChange = onNotifyWorkouts,
            titleSize = 18,
        ) {
            NotificationSwitchRow(
                title = stringResource(Res.string.notify_workout_reminders),
                subtitle = stringResource(Res.string.notify_workout_reminders_sub),
                checked = notifications.workoutReminders,
                enabled = notifications.workouts,
                onCheckedChange = onWorkoutReminders,
            )
            NotificationSwitchRow(
                title = stringResource(Res.string.notify_during_workout),
                subtitle = stringResource(Res.string.notify_during_workout_sub),
                checked = notifications.duringWorkout,
                enabled = notifications.workouts,
                onCheckedChange = onDuringWorkout,
            )
        }
        NotificationGroupCard(
            title = stringResource(Res.string.menu_supplements),
            secondLine = groupSecondLine(notifications, NotificationGroup.INTAKES),
            expanded = NotificationGroup.INTAKES in expanded,
            onToggleExpanded = { onToggleExpanded(NotificationGroup.INTAKES) },
            mainOn = notifications.intakes,
            onMainChange = onNotifyIntakes,
            titleSize = 18,
        ) {
            NotificationSwitchRow(
                title = stringResource(Res.string.notify_take),
                subtitle = stringResource(Res.string.notify_take_sub),
                checked = notifications.takeOn,
                enabled = notifications.intakes,
                onCheckedChange = onTakeOn,
            )
            if (notifications.takeOn) {
                Box(modifier = Modifier.padding(start = 8.dp, end = 8.dp)) {
                    ReminderModeRows(
                        mode = notifications.mode,
                        includeAsSettings = false,
                        settingsMode = notifications.mode,
                        onMode = { mode -> mode?.let(onMode) },
                        enabled = notifications.intakes,
                    )
                }
                if (notifications.mode is ReminderMode.Repeat) {
                    Text(
                        text = stringResource(Res.string.notify_repeats_stop),
                        modifier = Modifier.padding(horizontal = 8.dp),
                        style = bodyStyle(14, FontWeight.W400, 19f),
                        color = BybbTheme.colors.secondaryText,
                    )
                }
            }
            if (notifications.takeOnEffective) {
                NotificationSwitchRow(
                    title = stringResource(Res.string.notify_exact_time),
                    subtitle = stringResource(Res.string.notify_exact_time_sub),
                    checked = notifications.exactTime,
                    enabled = true,
                    onCheckedChange = onExactTime,
                )
                if (notifications.exactTime && !exactAlarmsAllowed) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.notify_exact_time_permission),
                            style = bodyStyle(14, FontWeight.W400, 19f),
                            color = BybbTheme.colors.secondaryText,
                        )
                        TextAction(
                            text = stringResource(Res.string.notify_open_settings),
                            icon = BybbIconKind.GEAR,
                            onClick = onExactAlarmSettings,
                        )
                    }
                }
            }
            NotificationSwitchRow(
                title = stringResource(Res.string.notify_course),
                subtitle = stringResource(Res.string.notify_course_sub),
                checked = notifications.course,
                enabled = notifications.intakes,
                onCheckedChange = onCourse,
            )
        }
        SettingsRow(
            title = stringResource(Res.string.notify_sound),
            value = stringResource(Res.string.notify_sound_sub),
            onClick = onSoundVibration,
        )
    }
}

@Composable
private fun bodyStyle(size: Int, weight: FontWeight, lineHeight: Float): TextStyle {
    val typography = BybbTheme.typography
    return TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
    )
}

@Composable
private fun groupSecondLine(
    notifications: NotificationSettings,
    group: NotificationGroup,
): String {
    val on = notifications.isGroupOn(group)
    val count = notifications.onCount(group)
    return when {
        !on || count == 0 -> stringResource(Res.string.notify_group_off)
        count == 2 -> stringResource(Res.string.notify_group_all)
        else -> stringResource(Res.string.notify_group_count, count)
    }
}

@Composable
private fun NotificationCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = BybbTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}

@Composable
private fun NotificationGroupCard(
    title: String,
    secondLine: String,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    mainOn: Boolean,
    onMainChange: (Boolean) -> Unit,
    titleSize: Int,
    content: @Composable () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val expandedText = stringResource(Res.string.notify_expanded)
    val collapsedText = stringResource(Res.string.notify_collapsed)
    NotificationCard {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onToggleExpanded)
                    .semantics(mergeDescendants = true) {
                        stateDescription = if (expanded) expandedText else collapsedText
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BybbIcon(
                    icon = if (expanded) BybbIconKind.CHEVRON_UP else BybbIconKind.CHEVRON_DOWN,
                    contentDescription = null,
                    size = 22.dp,
                    color = colors.text,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W700,
                            fontSize = titleSize.sp,
                            lineHeight = (titleSize * 1.3f).sp,
                        ),
                        color = colors.text,
                    )
                    Text(
                        text = secondLine,
                        style = bodyStyle(14, FontWeight.W400, 19f),
                        color = colors.secondaryText,
                    )
                }
            }
            NotificationSwitch(
                checked = mainOn,
                onCheckedChange = onMainChange,
                description = title,
            )
        }
        if (expanded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.line),
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun NotificationSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 58.dp,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .alpha(if (enabled) 1f else 0.5f)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            Text(
                text = subtitle,
                style = bodyStyle(14, FontWeight.W400, 19f),
                color = colors.secondaryText,
            )
        }
        SwitchGraphic(checked = checked)
    }
}

@Composable
private fun NotificationSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String?,
) {
    Box(
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics {
                if (description != null) {
                    this.contentDescription = description
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        SwitchGraphic(checked = checked)
    }
}

@Composable
internal fun SwitchGraphic(checked: Boolean) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .width(52.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (checked) colors.primaryFill else colors.line)
            .padding(4.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White),
        )
    }
}
