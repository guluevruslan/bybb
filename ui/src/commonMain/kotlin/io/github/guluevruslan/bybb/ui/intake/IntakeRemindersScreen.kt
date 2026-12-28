package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.LeadDurationSheet
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.RadioRow
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SwitchRow
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.components.leadReminderText
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.how_long_before
import io.github.guluevruslan.bybb.ui.generated.resources.log_done
import io.github.guluevruslan.bybb.ui.generated.resources.notify_intakes_off_note
import io.github.guluevruslan.bybb.ui.generated.resources.notify_open_settings
import io.github.guluevruslan.bybb.ui.generated.resources.notify_quiet_night
import io.github.guluevruslan.bybb.ui.generated.resources.notify_quiet_night_sub
import io.github.guluevruslan.bybb.ui.generated.resources.notify_remind_at_intake
import io.github.guluevruslan.bybb.ui.generated.resources.notify_remind_in_advance
import io.github.guluevruslan.bybb.ui.generated.resources.notify_reminders
import io.github.guluevruslan.bybb.ui.generated.resources.notify_repeats_stop
import io.github.guluevruslan.bybb.ui.generated.resources.notify_show_name
import io.github.guluevruslan.bybb.ui.generated.resources.notify_show_name_on_sub
import io.github.guluevruslan.bybb.ui.generated.resources.notify_show_name_sub
import io.github.guluevruslan.bybb.ui.generated.resources.notify_take
import io.github.guluevruslan.bybb.ui.generated.resources.notify_times_and
import io.github.guluevruslan.bybb.ui.generated.resources.notify_times_and_at
import io.github.guluevruslan.bybb.ui.generated.resources.notify_times_and_prev
import io.github.guluevruslan.bybb.ui.generated.resources.notify_times_comma
import io.github.guluevruslan.bybb.ui.generated.resources.notify_times_comma_at
import io.github.guluevruslan.bybb.ui.generated.resources.notify_times_comma_prev
import io.github.guluevruslan.bybb.ui.generated.resources.notify_times_one
import io.github.guluevruslan.bybb.ui.generated.resources.notify_times_prev
import io.github.guluevruslan.bybb.ui.generated.resources.when_to_remind
import io.github.guluevruslan.bybb.ui.settings.ReminderModeRows
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun IntakeRemindersScreen(
    draft: IntakeDraft,
    backTitle: String,
    notifications: NotificationSettings,
    onBack: () -> Unit,
    onDone: () -> Unit,
    onReminder: (IntakeReminder) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier,
    notificationsEnabled: Boolean = true,
    leadSheet: LeadSheetDraft? = null,
    onOpenLead: () -> Unit = {},
    onCloseLead: () -> Unit = {},
    onLeadMinutes: (Int) -> Unit = {},
    onOpenLeadOwn: () -> Unit = {},
    onCloseLeadOwn: () -> Unit = {},
    onLeadOwnMinutes: (Int) -> Unit = {},
    onDoneLead: () -> Unit = {},
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    val reminder = draft.reminder
    val effectiveMode = reminder.mode ?: notifications.mode
    val times = reminderTimesText(draft)
    val label = draft.name.trim().ifEmpty { backTitle }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .hiddenWhen(leadSheet != null),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth(),
                ) {
                    ScreenHeader(title = label, onBack = onBack)
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .verticalScroll(scroll)
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.notify_reminders),
                        modifier = Modifier.fillMaxWidth(),
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 34.sp,
                            lineHeight = 34.sp,
                        ),
                        color = colors.text,
                    )
                    if (!notifications.takeOnEffective || !notificationsEnabled) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.notify_intakes_off_note),
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W400,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                ),
                                color = colors.secondaryText,
                            )
                            TextAction(
                                text = stringResource(Res.string.notify_open_settings),
                                icon = BybbIconKind.GEAR,
                                onClick = onOpenNotificationSettings,
                            )
                        }
                    }
                    ReminderCard {
                        SwitchRow(
                            title = stringResource(Res.string.notify_take),
                            subtitle = times,
                            checked = reminder.on,
                            onCheckedChange = { on -> onReminder(reminder.copy(on = on)) },
                            minHeight = 56.dp,
                        )
                        if (reminder.on) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.line),
                            )
                            ReminderModeRows(
                                mode = reminder.mode,
                                includeAsSettings = true,
                                settingsMode = notifications.mode,
                                onMode = { mode -> onReminder(reminder.copy(mode = mode)) },
                            )
                        }
                    }
                    if (reminder.on) {
                        ReminderCard {
                            Text(
                                text = stringResource(Res.string.when_to_remind),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W700,
                                    fontSize = 20.sp,
                                    lineHeight = 27.sp,
                                ),
                                color = colors.text,
                            )
                            RadioRow(
                                title = stringResource(Res.string.notify_remind_at_intake),
                                subtitle = null,
                                selected = reminder.beforeMinutes == null,
                                onClick = { onReminder(reminder.copy(beforeMinutes = null)) },
                            )
                            RadioRow(
                                title = stringResource(Res.string.notify_remind_in_advance),
                                subtitle = reminder.beforeMinutes?.let { leadReminderText(it) },
                                selected = reminder.beforeMinutes != null,
                                onClick = onOpenLead,
                                divider = false,
                                chevron = true,
                            )
                        }
                    }
                    if (reminder.on && effectiveMode is ReminderMode.Repeat) {
                        Text(
                            text = stringResource(Res.string.notify_repeats_stop),
                            modifier = Modifier.fillMaxWidth(),
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            ),
                            color = colors.secondaryText,
                        )
                        ReminderCard {
                            SwitchRow(
                                title = stringResource(Res.string.notify_quiet_night),
                                subtitle = stringResource(Res.string.notify_quiet_night_sub),
                                checked = !reminder.nightRepeats,
                                onCheckedChange = { on ->
                                    onReminder(reminder.copy(nightRepeats = !on))
                                },
                                minHeight = 56.dp,
                            )
                        }
                    }
                    ReminderCard {
                        SwitchRow(
                            title = stringResource(Res.string.notify_show_name),
                            subtitle = stringResource(
                                if (reminder.showName) {
                                    Res.string.notify_show_name_on_sub
                                } else {
                                    Res.string.notify_show_name_sub
                                },
                            ),
                            checked = reminder.showName,
                            onCheckedChange = { on ->
                                onReminder(reminder.copy(showName = on))
                            },
                            minHeight = 56.dp,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PrimaryButton(
                        text = stringResource(Res.string.log_done),
                        onClick = onDone,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (leadSheet != null) {
            if (leadSheet.ownOpen) {
                LeadDurationSheet(
                    title = stringResource(Res.string.how_long_before),
                    minutes = leadSheet.minutes,
                    onDone = onLeadOwnMinutes,
                    onClose = onCloseLeadOwn,
                )
            } else {
                IntakeLeadSheet(
                    draft = leadSheet,
                    onMinutes = onLeadMinutes,
                    onOpenOwn = onOpenLeadOwn,
                    onClose = onCloseLead,
                    onDone = onDoneLead,
                )
            }
        }
    }
}

@Composable
private fun ReminderCard(content: @Composable () -> Unit) {
    val colors = BybbTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

private data class ReminderMoment(
    val order: Int,
    val previousDay: Boolean,
    val time: String,
)

@Composable
private fun reminderTimesText(draft: IntakeDraft): String {
    if (draft.times.isEmpty()) return ""
    val before = draft.reminder.beforeMinutes
    val moments = draft.times.map { entry ->
        val minutes = entry.time.hour * 60 + entry.time.minute
        if (before == null) {
            ReminderMoment(
                order = minutes,
                previousDay = false,
                time = formatIntakeTime(entry.time),
            )
        } else {
            val offset = minutes - before
            val shown = ((offset % 1440) + 1440) % 1440
            ReminderMoment(
                order = offset,
                previousDay = offset < 0,
                time = "${(shown / 60).toString().padStart(2, '0')}:" +
                    "${(shown % 60).toString().padStart(2, '0')}",
            )
        }
    }.sortedBy { it.order }
    val anyPrevious = moments.any { it.previousDay }
    val first = moments.first()
    var text = if (first.previousDay) {
        stringResource(Res.string.notify_times_prev, first.time)
    } else {
        stringResource(Res.string.notify_times_one, first.time)
    }
    for (index in 1 until moments.size) {
        val moment = moments[index]
        val last = index == moments.size - 1
        text = when {
            moment.previousDay -> stringResource(
                if (last) Res.string.notify_times_and_prev else Res.string.notify_times_comma_prev,
                text,
                moment.time,
            )
            anyPrevious -> stringResource(
                if (last) Res.string.notify_times_and_at else Res.string.notify_times_comma_at,
                text,
                moment.time,
            )
            last -> stringResource(Res.string.notify_times_and, text, moment.time)
            else -> stringResource(Res.string.notify_times_comma, text, moment.time)
        }
    }
    return text
}
