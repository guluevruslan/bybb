package io.github.guluevruslan.bybb.ui.components

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.notify_lead_hours
import io.github.guluevruslan.bybb.ui.generated.resources.notify_lead_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.remind_own_before
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** "15 minutes", "1 hour 30 minutes" without a preposition. */
@Composable
internal fun leadTimeText(minutes: Int): String {
    val total = minutes.coerceIn(1, 1440)
    val hours = total / 60
    val mins = total % 60
    val parts = buildList {
        if (hours > 0) add(pluralStringResource(Res.plurals.notify_lead_hours, hours, hours))
        if (mins > 0) add(pluralStringResource(Res.plurals.notify_lead_minutes, mins, mins))
    }
    return parts.joinToString(" ")
}

/** "15 minutes before" or "за 15 минут". */
@Composable
internal fun leadBeforeText(minutes: Int): String =
    stringResource(Res.string.remind_own_before, leadTimeText(minutes))

/** The duration wheels of a lead time shared by the workout schedule and supplement reminders. */
@Composable
internal fun LeadDurationSheet(
    title: String,
    minutes: Int,
    onDone: (Int) -> Unit,
    onClose: () -> Unit,
    maxMinutes: Int = 1439,
) {
    val lead = minutes.coerceIn(1, maxMinutes)
    val wholeDay = maxMinutes >= 1440 && lead == 1440
    val shown = if (wholeDay) 0 else lead
    TimeSheet(
        title = title,
        first = shown / 60,
        second = shown % 60,
        kind = TimeSheetKind.DURATION,
        onCancel = onClose,
        onDone = { hours, mins ->
            val raw = hours * 60 + mins
            val chosen = if (wholeDay && raw == 0) 1440 else raw
            onDone(chosen.coerceIn(1, maxMinutes))
        },
    )
}
