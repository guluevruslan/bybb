package io.github.guluevruslan.bybb.ui.components

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.duration_hours_short
import io.github.guluevruslan.bybb.ui.generated.resources.duration_minutes_short
import io.github.guluevruslan.bybb.ui.generated.resources.remind_own_before
import org.jetbrains.compose.resources.stringResource

/** "1 ч 15 мин", "15 мин" without a preposition; a stored 1440 is "24 ч". */
@Composable
internal fun leadDurationText(minutes: Int): String {
    val total = minutes.coerceIn(1, 1440)
    val hours = total / 60
    val mins = total % 60
    val parts = buildList {
        if (hours > 0) add("$hours ${stringResource(Res.string.duration_hours_short)}")
        if (mins > 0) add("$mins ${stringResource(Res.string.duration_minutes_short)}")
    }
    return parts.joinToString(" ")
}

/** "За 15 мин" or "15 min before". */
@Composable
internal fun leadReminderText(minutes: Int): String =
    stringResource(Res.string.remind_own_before, leadDurationText(minutes))

/** The duration wheels of a lead time shared by the workout schedule and supplement reminders. */
@Composable
internal fun LeadDurationSheet(
    title: String,
    minutes: Int,
    onDone: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val stored = minutes.coerceIn(1, 1440)
    val shown = stored.coerceAtMost(1439)
    TimeSheet(
        title = title,
        first = shown / 60,
        second = shown % 60,
        kind = TimeSheetKind.DURATION,
        onCancel = onClose,
        onDone = { hours, mins ->
            val raw = hours * 60 + mins
            val chosen = when {
                raw == 0 -> 1
                stored > 1439 && raw == shown -> stored
                else -> raw
            }
            onDone(chosen)
        },
    )
}
