package io.github.guluevruslan.bybb.ui.backup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.SecondaryButton
import io.github.guluevruslan.bybb.ui.components.SwitchRow
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.backup_finish_first
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_note
import io.github.guluevruslan.bybb.ui.generated.resources.backup_plain_note
import io.github.guluevruslan.bybb.ui.generated.resources.backup_protect
import io.github.guluevruslan.bybb.ui.generated.resources.backup_running_note
import io.github.guluevruslan.bybb.ui.generated.resources.backup_save
import io.github.guluevruslan.bybb.ui.generated.resources.backup_title
import io.github.guluevruslan.bybb.ui.generated.resources.backup_to_file
import io.github.guluevruslan.bybb.ui.generated.resources.restore_file
import io.github.guluevruslan.bybb.ui.settings.SettingsScaffold
import io.github.guluevruslan.bybb.ui.settings.SettingsTitle
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun BackupScreen(
    backTitle: String,
    protect: Boolean,
    busy: BackupBusy,
    workoutRunning: Boolean,
    onBack: () -> Unit,
    onProtect: (Boolean) -> Unit,
    onSave: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    SettingsScaffold(
        backTitle = backTitle,
        onBack = onBack,
        modifier = modifier,
    ) {
        SettingsTitle(stringResource(Res.string.backup_title))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.field)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.backup_to_file),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                ),
                color = colors.text,
            )
            Text(
                text = stringResource(
                    if (protect) Res.string.backup_password_note else Res.string.backup_plain_note,
                ),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                ),
                color = colors.secondaryText,
            )
            if (workoutRunning) {
                Text(
                    text = stringResource(Res.string.backup_running_note),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
            SwitchRow(
                title = stringResource(Res.string.backup_protect),
                checked = protect,
                onCheckedChange = { next ->
                    if (busy == BackupBusy.NONE) onProtect(next)
                },
            )
            PrimaryButton(
                text = stringResource(Res.string.backup_save),
                onClick = onSave,
                enabled = busy == BackupBusy.NONE,
                loading = busy == BackupBusy.SAVING || busy == BackupBusy.SAVING_CURRENT,
            )
            SecondaryButton(
                text = stringResource(Res.string.restore_file),
                onClick = onRestore,
                enabled = busy == BackupBusy.NONE && !workoutRunning,
                loading = busy == BackupBusy.OPENING,
                hint = if (workoutRunning) stringResource(Res.string.backup_finish_first) else null,
                background = colors.buttonOnCard,
                textColor = colors.primaryText,
                disabledBackground = colors.buttonOnCard,
            )
        }
    }
}
