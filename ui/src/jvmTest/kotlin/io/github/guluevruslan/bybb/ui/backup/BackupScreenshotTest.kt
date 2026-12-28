package io.github.guluevruslan.bybb.ui.backup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.guluevruslan.bybb.data.backup.BackupCounts
import io.github.guluevruslan.bybb.data.backup.BackupPreview
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.backup_open_confirm
import io.github.guluevruslan.bybb.ui.generated.resources.backup_open_title
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_title
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_warning
import io.github.guluevruslan.bybb.ui.generated.resources.backup_password_wrong
import io.github.guluevruslan.bybb.ui.generated.resources.backup_save_file
import io.github.guluevruslan.bybb.ui.generated.resources.settings_data
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.test.Test
import kotlin.time.Instant

class BackupScreenshotTest {
    private val preview = BackupPreview(
        createdAt = Instant.parse("2026-12-20T12:00:00Z").toEpochMilliseconds(),
        counts = BackupCounts(
            programs = 3,
            finishedWorkouts = 8,
            foodDays = 5,
            bodyRecords = 2,
            intakeItems = 4,
        ),
    )
    private val current = BackupCounts(
        programs = 2,
        finishedWorkouts = 4,
        foodDays = 0,
        bodyRecords = 0,
        intakeItems = 0,
    )

    @Composable
    private fun PageContent(
        protect: Boolean = false,
        running: Boolean = false,
        busy: BackupBusy = BackupBusy.NONE,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            BackupScreen(
                backTitle = stringResource(Res.string.settings_data),
                protect = protect,
                busy = busy,
                workoutRunning = running,
                onBack = {},
                onProtect = {},
                onSave = {},
                onRestore = {},
            )
        }
    }

    @Composable
    private fun SheetContent(content: @Composable () -> Unit) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            content()
        }
    }

    @Test
    fun backupPageRu() = screenshots("backup-page-ru") {
        PageContent()
    }

    @Test
    fun backupPageEn() = screenshots(
        name = "backup-page-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        PageContent()
    }

    @Test
    fun backupPageProtectedAndRunningRu() = screenshot(
        fileName = "backup-page-protected-running-ru.png",
        width = TestScreen.NORMAL.width,
        height = TestScreen.NORMAL.height,
    ) {
        PageContent(protect = true, running = true)
    }

    @Test
    fun backupSavePasswordSheetRu() = screenshots("backup-password-save-ru") {
        SheetContent {
            BackupPasswordSheet(
                title = stringResource(Res.string.backup_password_title),
                note = stringResource(Res.string.backup_password_warning),
                password = "secret",
                error = null,
                confirmText = stringResource(Res.string.backup_save_file),
                confirmEnabled = true,
                loading = false,
                onPassword = {},
                onConfirm = {},
                onClose = {},
            )
        }
    }

    @Test
    fun backupSavePasswordSheetEn() = screenshots(
        name = "backup-password-save-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            BackupPasswordSheet(
                title = stringResource(Res.string.backup_password_title),
                note = stringResource(Res.string.backup_password_warning),
                password = "secret",
                error = null,
                confirmText = stringResource(Res.string.backup_save_file),
                confirmEnabled = true,
                loading = false,
                onPassword = {},
                onConfirm = {},
                onClose = {},
            )
        }
    }

    @Test
    fun backupOpenPasswordSheetRu() = screenshots("backup-password-open-ru") {
        SheetContent {
            BackupPasswordSheet(
                title = stringResource(Res.string.backup_open_title),
                note = null,
                password = "wrong1",
                error = stringResource(Res.string.backup_password_wrong),
                confirmText = stringResource(Res.string.backup_open_confirm),
                confirmEnabled = true,
                loading = false,
                onPassword = {},
                onConfirm = {},
                onClose = {},
            )
        }
    }

    @Test
    fun backupOpenPasswordSheetEn() = screenshots(
        name = "backup-password-open-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            BackupPasswordSheet(
                title = stringResource(Res.string.backup_open_title),
                note = null,
                password = "wrong1",
                error = stringResource(Res.string.backup_password_wrong),
                confirmText = stringResource(Res.string.backup_open_confirm),
                confirmEnabled = true,
                loading = false,
                onPassword = {},
                onConfirm = {},
                onClose = {},
            )
        }
    }

    @Test
    fun backupPreviewSheetRu() = screenshots("backup-preview-ru") {
        SheetContent {
            BackupPreviewSheet(
                preview = preview,
                current = current,
                busy = false,
                loadingReplace = false,
                loadingSaveFirst = false,
                onReplace = {},
                onSaveFirst = {},
                onClose = {},
                today = LocalDate(2026, 12, 24),
                zone = TimeZone.UTC,
            )
        }
    }

    @Test
    fun backupPreviewSheetEn() = screenshots(
        name = "backup-preview-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        SheetContent {
            BackupPreviewSheet(
                preview = preview,
                current = current,
                busy = false,
                loadingReplace = false,
                loadingSaveFirst = false,
                onReplace = {},
                onSaveFirst = {},
                onClose = {},
                today = LocalDate(2026, 12, 24),
                zone = TimeZone.UTC,
            )
        }
    }
}
