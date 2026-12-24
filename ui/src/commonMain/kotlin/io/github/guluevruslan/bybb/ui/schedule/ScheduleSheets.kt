package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheet
import io.github.guluevruslan.bybb.ui.components.TimeSheetKind
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.how_long_before
import io.github.guluevruslan.bybb.ui.generated.resources.remind_own_choice
import io.github.guluevruslan.bybb.ui.generated.resources.remind_row
import io.github.guluevruslan.bybb.ui.generated.resources.reminder_note
import io.github.guluevruslan.bybb.ui.generated.resources.remove_time
import io.github.guluevruslan.bybb.ui.generated.resources.time_day
import io.github.guluevruslan.bybb.ui.generated.resources.when_to_remind
import io.github.guluevruslan.bybb.ui.generated.resources.weekdays_time
import io.github.guluevruslan.bybb.ui.generated.resources.workout_time
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DayOfWeek
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ReminderSheet(
    draft: ScheduleDraft,
    onChoice: (ReminderChoice) -> Unit,
    onOwn: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val choices = buildList {
        if (draft.timed) {
            add(ReminderChoice.HOUR_BEFORE)
            add(ReminderChoice.HALF_HOUR_BEFORE)
            add(ReminderChoice.AT_START)
        } else {
            add(ReminderChoice.MORNING)
            add(ReminderChoice.EVENING)
        }
        add(ReminderChoice.OFF)
        add(ReminderChoice.OWN)
    }
    BottomSheet(
        onClose = onClose,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 0.dp,
    ) {
        Text(
            text = stringResource(Res.string.remind_row),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 20.sp,
                lineHeight = 27.sp,
            ),
            color = colors.text,
        )
        choices.forEach { choice ->
            val own = choice == ReminderChoice.OWN
            ReminderChoiceRow(
                label = if (own) {
                    stringResource(Res.string.remind_own_choice)
                } else {
                    reminderChoiceText(choice)
                },
                value = if (own && draft.reminder == ReminderChoice.OWN) reminderText(draft) else "",
                selected = draft.reminder == choice,
                onClick = { if (own) onOwn() else onChoice(choice) },
            )
        }
        Text(
            text = stringResource(Res.string.reminder_note),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun ReminderChoiceRow(
    label: String,
    value: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(
                        width = if (selected) 7.dp else 2.dp,
                        color = if (selected) colors.primaryFill else colors.line,
                        shape = CircleShape,
                    ),
            )
            AdaptiveLabelValue(
                label = label,
                value = value,
                labelStyle = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                valueStyle = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                labelColor = colors.text,
                valueColor = colors.secondaryText,
                gap = 12.dp,
                modifier = Modifier.weight(1f),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@Composable
internal fun ScheduleWorkoutTimeSheet(
    draft: ScheduleDraft,
    day: DayOfWeek?,
    onDraft: (ScheduleDraft) -> Unit,
    onClose: () -> Unit,
) {
    val minutes = if (day == null) {
        draft.minutes.coerceIn(0, ScheduleDraft.MINUTES_IN_DAY - 1)
    } else {
        draft.minutesOn(day).coerceIn(0, ScheduleDraft.MINUTES_IN_DAY - 1)
    }
    val title = if (day == null) {
        stringResource(Res.string.workout_time)
    } else {
        val names = stringArrayResource(Res.array.weekdays_time)
        stringResource(Res.string.time_day, names[dayIndex(day)])
    }
    val clearable = day == null && draft.timed
    TimeSheet(
        title = title,
        hours = minutes / 60,
        minutes = minutes % 60,
        kind = TimeSheetKind.CLOCK,
        onCancel = onClose,
        onDone = { hours, mins, _ ->
            val chosen = hours * 60 + mins
            onDraft(if (day == null) draft.withTime(chosen) else draft.withDayTime(day, chosen))
            onClose()
        },
        onClear = if (clearable) {
            {
                onDraft(draft.withoutTime())
                onClose()
            }
        } else {
            null
        },
        clearText = if (clearable) stringResource(Res.string.remove_time) else "",
    )
}

@Composable
internal fun OwnReminderSheet(
    draft: ScheduleDraft,
    onDone: (ScheduleDraft) -> Unit,
    onCancel: () -> Unit,
) {
    if (draft.timed) {
        val lead = draft.ownLead.coerceIn(1, ScheduleDraft.MINUTES_IN_DAY - 1)
        TimeSheet(
            title = stringResource(Res.string.how_long_before),
            hours = lead / 60,
            minutes = lead % 60,
            kind = TimeSheetKind.DURATION,
            onCancel = onCancel,
            onDone = { hours, mins, _ ->
                onDone(draft.withOwnLead(hours * 60 + mins))
            },
        )
    } else {
        val time = draft.ownTime.coerceIn(0, ScheduleDraft.MINUTES_IN_DAY - 1)
        TimeSheet(
            title = stringResource(Res.string.when_to_remind),
            hours = time / 60,
            minutes = time % 60,
            kind = TimeSheetKind.CLOCK,
            dayBefore = draft.ownDayBefore,
            onCancel = onCancel,
            onDone = { hours, mins, dayBefore ->
                onDone(draft.withOwnTime(hours * 60 + mins, dayBefore))
            },
        )
    }
}

@Composable
internal fun AdaptiveLabelValue(
    label: String,
    value: String,
    labelStyle: TextStyle,
    valueStyle: TextStyle,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
    gap: Dp = 10.dp,
) {
    if (value.isEmpty()) {
        Text(
            text = label,
            modifier = modifier,
            style = labelStyle,
            color = labelColor,
        )
        return
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val available = with(density) { maxWidth.toPx() }
        val gapPx = with(density) { gap.toPx() }
        val labelWidth = measurer.measure(label, labelStyle, maxLines = 1).size.width
        val valueWidth = measurer.measure(value, valueStyle, maxLines = 1).size.width
        if (labelWidth + valueWidth + gapPx <= available) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    style = labelStyle,
                    color = labelColor,
                    maxLines = 1,
                )
                Text(
                    text = value,
                    style = valueStyle,
                    color = valueColor,
                    maxLines = 1,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = label,
                    style = labelStyle,
                    color = labelColor,
                )
                Text(
                    text = value,
                    style = valueStyle,
                    color = valueColor,
                )
            }
        }
    }
}
