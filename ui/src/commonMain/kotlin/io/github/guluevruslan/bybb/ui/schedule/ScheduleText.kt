package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.duration_hours_short
import io.github.guluevruslan.bybb.ui.generated.resources.duration_minutes_short
import io.github.guluevruslan.bybb.ui.generated.resources.remind_own_before
import io.github.guluevruslan.bybb.ui.generated.resources.time_hm
import org.jetbrains.compose.resources.stringResource

/** The value of the reminder row: a lead time or a time of day, empty when off. */
@Composable
fun reminderText(draft: ScheduleDraft): String = when (draft.reminder) {
    ReminderChoice.OFF -> ""
    ReminderChoice.LEAD -> leadReminderText(draft.ownLead)
    ReminderChoice.AT -> clockText(draft.ownTime)
}

@Composable
internal fun leadReminderText(minutes: Int): String {
    val total = minutes.coerceIn(1, ScheduleDraft.MINUTES_IN_DAY - 1)
    val hours = total / 60
    val mins = total % 60
    val parts = buildList {
        if (hours > 0) add("$hours ${stringResource(Res.string.duration_hours_short)}")
        if (mins > 0) add("$mins ${stringResource(Res.string.duration_minutes_short)}")
    }
    return stringResource(Res.string.remind_own_before, parts.joinToString(" "))
}

@Composable
internal fun clockText(minutes: Int): String {
    val total = minutes.coerceIn(0, ScheduleDraft.MINUTES_IN_DAY - 1)
    val hour = total / 60
    val minute = (total % 60).toString().padStart(2, '0')
    return stringResource(Res.string.time_hm, hour, minute)
}
