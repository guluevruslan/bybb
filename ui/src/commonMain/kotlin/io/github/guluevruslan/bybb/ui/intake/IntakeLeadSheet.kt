package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.Chip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.SheetTitle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.how_long_before
import io.github.guluevruslan.bybb.ui.generated.resources.notify_lead_hours
import io.github.guluevruslan.bybb.ui.generated.resources.notify_lead_minutes
import io.github.guluevruslan.bybb.ui.generated.resources.notify_remind_own_time
import io.github.guluevruslan.bybb.ui.generated.resources.time_sheet_done
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
private fun leadChipLabel(minutes: Int): String =
    if (minutes % 60 == 0) {
        pluralStringResource(Res.plurals.notify_lead_hours, minutes / 60, minutes / 60)
    } else {
        pluralStringResource(Res.plurals.notify_lead_minutes, minutes, minutes)
    }

/** The sheet of the lead time of a supplement reminder: preset chips, own time and Done. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun IntakeLeadSheet(
    draft: LeadSheetDraft,
    onMinutes: (Int) -> Unit,
    onOpenOwn: () -> Unit,
    onClose: () -> Unit,
    onDone: () -> Unit,
) {
    BottomSheet(
        onClose = onClose,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 14.dp,
    ) {
        SheetTitle(stringResource(Res.string.how_long_before))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (minutes in LEAD_PRESET_MINUTES) {
                Chip(
                    text = leadChipLabel(minutes),
                    selected = !draft.own && draft.minutes == minutes,
                    onClick = { onMinutes(minutes) },
                )
            }
            Chip(
                text = stringResource(Res.string.notify_remind_own_time),
                selected = draft.own,
                onClick = onOpenOwn,
            )
        }
        PrimaryButton(
            text = stringResource(Res.string.time_sheet_done),
            onClick = onDone,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
