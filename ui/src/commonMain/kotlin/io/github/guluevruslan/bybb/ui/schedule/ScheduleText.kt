package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.duration_hours_short
import io.github.guluevruslan.bybb.ui.generated.resources.duration_minutes_short
import io.github.guluevruslan.bybb.ui.generated.resources.remind_at_start
import io.github.guluevruslan.bybb.ui.generated.resources.remind_evening
import io.github.guluevruslan.bybb.ui.generated.resources.remind_half_hour_before
import io.github.guluevruslan.bybb.ui.generated.resources.remind_hour_before
import io.github.guluevruslan.bybb.ui.generated.resources.remind_morning
import io.github.guluevruslan.bybb.ui.generated.resources.remind_off
import io.github.guluevruslan.bybb.ui.generated.resources.remind_own_before
import io.github.guluevruslan.bybb.ui.generated.resources.remind_own_choice
import io.github.guluevruslan.bybb.ui.generated.resources.remind_own_day_before
import io.github.guluevruslan.bybb.ui.generated.resources.remind_own_on_day
import io.github.guluevruslan.bybb.ui.generated.resources.time_hm
import org.jetbrains.compose.resources.stringResource

@Composable
fun reminderText(draft: ScheduleDraft): String = when (draft.reminder) {
    ReminderChoice.OWN -> ownReminderText(draft)
    else -> reminderChoiceText(draft.reminder)
}

@Composable
internal fun reminderChoiceText(choice: ReminderChoice): String = when (choice) {
    ReminderChoice.HOUR_BEFORE -> stringResource(Res.string.remind_hour_before)
    ReminderChoice.HALF_HOUR_BEFORE -> stringResource(Res.string.remind_half_hour_before)
    ReminderChoice.AT_START -> stringResource(Res.string.remind_at_start)
    ReminderChoice.MORNING -> stringResource(Res.string.remind_morning)
    ReminderChoice.EVENING -> stringResource(Res.string.remind_evening)
    ReminderChoice.OFF -> stringResource(Res.string.remind_off)
    ReminderChoice.OWN -> stringResource(Res.string.remind_own_choice)
}

@Composable
internal fun clockText(minutes: Int): String {
    val total = minutes.coerceIn(0, ScheduleDraft.MINUTES_IN_DAY - 1)
    val hour = total / 60
    val minute = (total % 60).toString().padStart(2, '0')
    return stringResource(Res.string.time_hm, hour, minute)
}

@Composable
private fun ownReminderText(draft: ScheduleDraft): String {
    if (draft.timed) {
        val total = draft.ownLead.coerceIn(1, ScheduleDraft.MINUTES_IN_DAY - 1)
        val hours = total / 60
        val minutes = total % 60
        val parts = buildList {
            if (hours > 0) add("$hours ${stringResource(Res.string.duration_hours_short)}")
            if (minutes > 0) add("$minutes ${stringResource(Res.string.duration_minutes_short)}")
        }
        return stringResource(Res.string.remind_own_before, parts.joinToString(" "))
    }
    val clock = clockText(draft.ownTime)
    return if (draft.ownDayBefore) {
        stringResource(Res.string.remind_own_day_before, clock)
    } else {
        stringResource(Res.string.remind_own_on_day, clock)
    }
}
