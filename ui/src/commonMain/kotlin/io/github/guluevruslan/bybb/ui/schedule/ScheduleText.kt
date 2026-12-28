package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.components.leadReminderText
import io.github.guluevruslan.bybb.ui.generated.resources.Res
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
internal fun clockText(minutes: Int): String {
    val total = minutes.coerceIn(0, ScheduleDraft.MINUTES_IN_DAY - 1)
    val hour = total / 60
    val minute = (total % 60).toString().padStart(2, '0')
    return stringResource(Res.string.time_hm, hour, minute)
}
