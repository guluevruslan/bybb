package io.github.guluevruslan.bybb.ui.backup

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.data.backup.BackupFormat
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.backup_open_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.backup_open_title
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_title
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_warning
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_wrong
import io.github.guluevruslan.bybb.ui.generated.resources.backup_save_file
import io.github.guluevruslan.bybb.ui.originTitle
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BackupPage(
    state: AppState,
    backupFlow: BackupFlow,
    workoutRunning: Boolean,
    onSave: () -> Unit,
    onRestore: () -> Unit,
) {
    BackupScreen(
        backTitle = originTitle(state.originOf(AppScreen.SettingsBackup)),
        protect = state.backup.protect,
        busy = state.backup.busy,
        workoutRunning = workoutRunning,
        onBack = state::back,
        onProtect = backupFlow::setProtect,
        onSave = onSave,
        onRestore = onRestore,
        modifier = Modifier.hiddenWhen(state.backup.sheet != BackupSheet.NONE),
    )
}

@Composable
internal fun BackupSheets(
    state: AppState,
    onConfirmSavePassword: () -> Unit,
    onConfirmOpenPassword: () -> Unit,
    onReplace: () -> Unit,
    onSaveFirst: () -> Unit,
    today: LocalDate,
    zone: TimeZone,
) {
    when (state.backup.sheet) {
        BackupSheet.SAVE_PASSWORD -> BackupPasswordSheet(
            title = stringResource(Res.string.backup_password_title),
            note = stringResource(Res.string.backup_password_warning),
            password = state.backup.password,
            error = null,
            confirmText = stringResource(Res.string.backup_save_file),
            confirmEnabled = state.backup.password.length >=
                BackupFormat.MIN_PASSWORD_LENGTH,
            loading = state.backup.busy == BackupBusy.SAVING ||
                state.backup.busy == BackupBusy.SAVING_CURRENT,
            onPassword = { text ->
                if (state.backup.busy == BackupBusy.NONE) {
                    state.backup.updatePassword(text)
                }
            },
            onConfirm = onConfirmSavePassword,
            onClose = {
                if (state.backup.busy == BackupBusy.NONE) state.back()
            },
        )

        BackupSheet.OPEN_PASSWORD -> BackupPasswordSheet(
            title = stringResource(Res.string.backup_open_title),
            note = null,
            password = state.backup.password,
            error = if (state.backup.error) {
                stringResource(Res.string.backup_password_wrong)
            } else {
                null
            },
            confirmText = stringResource(Res.string.backup_open_confirm),
            confirmEnabled = state.backup.password.isNotEmpty(),
            loading = state.backup.busy == BackupBusy.OPENING,
            onPassword = { text ->
                if (state.backup.busy == BackupBusy.NONE) {
                    state.backup.updatePassword(text)
                }
            },
            onConfirm = onConfirmOpenPassword,
            onClose = {
                if (state.backup.busy == BackupBusy.NONE) state.back()
            },
        )

        BackupSheet.PREVIEW -> {
            val preview = state.backup.preview
            if (preview != null) {
                BackupPreviewSheet(
                    preview = preview,
                    current = state.backup.currentCounts,
                    busy = state.backup.busy != BackupBusy.NONE,
                    loadingReplace = state.backup.busy == BackupBusy.RESTORING,
                    loadingSaveFirst = state.backup.busy == BackupBusy.SAVING_CURRENT,
                    onReplace = onReplace,
                    onSaveFirst = onSaveFirst,
                    onClose = {
                        if (state.backup.busy == BackupBusy.NONE) state.back()
                    },
                    today = today,
                    zone = zone,
                )
            }
        }

        BackupSheet.NONE -> Unit
    }
}
