package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.settings_backup
import io.github.guluevruslan.bybb.ui.generated.resources.settings_backup_not_ready
import io.github.guluevruslan.bybb.ui.generated.resources.settings_data
import io.github.guluevruslan.bybb.ui.generated.resources.settings_export
import io.github.guluevruslan.bybb.ui.generated.resources.settings_export_sub
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsDataScreen(
    backTitle: String,
    onBack: () -> Unit,
    onBackup: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsScaffold(
        backTitle = backTitle,
        onBack = onBack,
        modifier = modifier,
    ) {
        SettingsTitle(stringResource(Res.string.settings_data))
        Column(modifier = Modifier.fillMaxWidth()) {
            SettingsRow(
                title = stringResource(Res.string.settings_backup),
                value = stringResource(Res.string.settings_backup_not_ready),
                onClick = onBackup,
            )
            SettingsRow(
                title = stringResource(Res.string.settings_export),
                value = stringResource(Res.string.settings_export_sub),
                onClick = onExport,
            )
        }
    }
}
