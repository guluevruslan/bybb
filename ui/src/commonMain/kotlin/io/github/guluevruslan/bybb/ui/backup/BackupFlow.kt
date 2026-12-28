package io.github.guluevruslan.bybb.ui.backup

import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.data.backup.BackupFormat
import io.github.guluevruslan.bybb.data.backup.BackupOpen
import io.github.guluevruslan.bybb.data.backup.BackupUnavailableException
import io.github.guluevruslan.bybb.data.backup.WorkoutRunningException
import io.github.guluevruslan.bybb.data.isStorageFailure
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.NotificationAsk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate

/** Texts shown as messages of the backup flow. */
data class BackupMessages(
    val saved: String,
    val saveFailed: String,
    val damaged: String,
    val unavailable: String,
    val runningWorkout: String,
    val tooNew: String,
    val restored: String,
)

/**
 * Runs the suspend steps of saving and restoring: creating the file, the
 * system document pickers, opening the snapshot and replacing the data. The
 * UI observes [AppState.backup] and triggers these methods from its scope.
 */
class BackupFlow(
    private val state: AppState,
    private val actions: BackupActions,
    private val messages: BackupMessages,
    private val showMessage: (String) -> Unit,
    private val today: () -> LocalDate,
    private val workoutRunning: () -> Boolean,
    private val notifications: Flow<NotificationSettings> = flowOf(NotificationSettings()),
    private val notificationsAllowed: () -> Boolean = { false },
) {
    private val backup get() = state.backup

    fun setProtect(on: Boolean) {
        if (backup.busy == BackupBusy.NONE) backup.protect = on
    }

    /** The "Save to a file" button of the page. */
    suspend fun saveFromPage() {
        if (backup.busy != BackupBusy.NONE) return
        if (backup.sheet != BackupSheet.NONE) return
        if (backup.protect) {
            backup.clearPassword()
            backup.returnToPreview = false
            backup.sheet = BackupSheet.SAVE_PASSWORD
        } else {
            performSave(
                password = null,
                busyKind = BackupBusy.SAVING,
                backToPreview = false,
            )
        }
    }

    /** The confirm button of the save password sheet. */
    suspend fun confirmSavePassword() {
        if (backup.busy != BackupBusy.NONE) return
        if (backup.sheet != BackupSheet.SAVE_PASSWORD) return
        val password = backup.password
        if (password.length < BackupFormat.MIN_PASSWORD_LENGTH) return
        val backToPreview = backup.returnToPreview
        performSave(
            password = password,
            busyKind = if (backToPreview) BackupBusy.SAVING_CURRENT else BackupBusy.SAVING,
            backToPreview = backToPreview,
        )
    }

    private suspend fun performSave(
        password: String?,
        busyKind: BackupBusy,
        backToPreview: Boolean,
    ) {
        backup.busy = busyKind
        try {
            val bytes = actions.create(password)
            when (actions.save(bytes, backupFileName(today()))) {
                BackupSaveResult.SAVED -> showMessage(messages.saved)
                BackupSaveResult.CANCELLED -> Unit
                BackupSaveResult.FAILED -> showMessage(messages.saveFailed)
            }
        } catch (error: CancellationException) {
            backup.busy = BackupBusy.NONE
            throw error
        } catch (_: Exception) {
            showMessage(messages.saveFailed)
        }
        backup.busy = BackupBusy.NONE
        backup.clearPassword()
        backup.returnToPreview = false
        backup.sheet = if (backToPreview) BackupSheet.PREVIEW else BackupSheet.NONE
    }

    /**
     * Finishes a save whose system window returned after the activity was
     * recreated, so no call is waiting for its result.
     */
    fun resumeSave(saved: Boolean) {
        val backToPreview = backup.returnToPreview
        backup.busy = BackupBusy.NONE
        backup.clearPassword()
        backup.returnToPreview = false
        backup.sheet = if (backToPreview) BackupSheet.PREVIEW else BackupSheet.NONE
        showMessage(if (saved) messages.saved else messages.saveFailed)
    }

    /** The "Restore from a file" button of the page or of the first launch. */
    suspend fun startRestore() {
        if (backup.busy != BackupBusy.NONE) return
        if (backup.sheet != BackupSheet.NONE) return
        if (workoutRunning()) return
        backup.clearPassword()
        backup.busy = BackupBusy.OPENING
        try {
            handlePickResult(actions.pick())
        } catch (error: CancellationException) {
            backup.busy = BackupBusy.NONE
            throw error
        } catch (_: Exception) {
            backup.busy = BackupBusy.NONE
            backup.sheet = BackupSheet.NONE
            backup.pendingBytes = null
            backup.clearPassword()
            showMessage(messages.unavailable)
        }
    }

    /**
     * Continues opening a file picked in a system window whose result came back
     * after the activity was recreated, so no starting call is waiting for it.
     * Ignored while a workout is running or a sheet is open.
     */
    suspend fun resumePick(result: BackupPickResult) {
        if (backup.busy != BackupBusy.NONE) return
        if (backup.sheet != BackupSheet.NONE) return
        if (workoutRunning()) return
        backup.clearPassword()
        if (result is BackupPickResult.Picked) backup.busy = BackupBusy.OPENING
        try {
            handlePickResult(result)
        } catch (error: CancellationException) {
            backup.busy = BackupBusy.NONE
            throw error
        } catch (_: Exception) {
            backup.busy = BackupBusy.NONE
            backup.sheet = BackupSheet.NONE
            backup.pendingBytes = null
            backup.clearPassword()
            showMessage(messages.unavailable)
        }
    }

    private suspend fun handlePickResult(picked: BackupPickResult) {
        when (picked) {
            BackupPickResult.CANCELLED -> backup.busy = BackupBusy.NONE
            BackupPickResult.FAILED, BackupPickResult.TOO_BIG -> {
                backup.busy = BackupBusy.NONE
                showMessage(messages.damaged)
            }
            is BackupPickResult.Picked -> {
                backup.pendingBytes = picked.bytes
                openBytes(password = null)
            }
        }
    }

    /** The confirm button of the open password sheet. */
    suspend fun confirmOpenPassword() {
        if (backup.busy != BackupBusy.NONE) return
        if (backup.sheet != BackupSheet.OPEN_PASSWORD) return
        if (backup.password.isEmpty()) return
        openBytes(backup.password)
    }

    private suspend fun openBytes(password: String?) {
        val bytes = backup.pendingBytes
        if (bytes == null) {
            backup.busy = BackupBusy.NONE
            return
        }
        backup.busy = BackupBusy.OPENING
        val result = try {
            actions.open(bytes, password)
        } catch (error: CancellationException) {
            backup.busy = BackupBusy.NONE
            throw error
        } catch (error: Exception) {
            backup.busy = BackupBusy.NONE
            backup.sheet = BackupSheet.NONE
            backup.pendingBytes = null
            backup.clearPassword()
            showMessage(if (isStorageFailure(error)) messages.unavailable else messages.damaged)
            return
        }
        when (result) {
            BackupOpen.NeedsPassword -> {
                backup.busy = BackupBusy.NONE
                backup.clearPassword()
                backup.sheet = BackupSheet.OPEN_PASSWORD
            }
            BackupOpen.WrongPassword -> {
                backup.busy = BackupBusy.NONE
                if (password == null) {
                    backup.sheet = BackupSheet.NONE
                    backup.pendingBytes = null
                    showMessage(messages.damaged)
                } else {
                    backup.markWrongPassword()
                }
            }
            BackupOpen.Damaged -> {
                backup.busy = BackupBusy.NONE
                backup.sheet = BackupSheet.NONE
                backup.pendingBytes = null
                backup.clearPassword()
                showMessage(messages.damaged)
            }
            BackupOpen.Unavailable -> {
                backup.busy = BackupBusy.NONE
                backup.sheet = BackupSheet.NONE
                backup.pendingBytes = null
                backup.clearPassword()
                showMessage(messages.unavailable)
            }
            BackupOpen.TooNew -> {
                backup.busy = BackupBusy.NONE
                backup.sheet = BackupSheet.NONE
                backup.pendingBytes = null
                backup.clearPassword()
                showMessage(messages.tooNew)
            }
            is BackupOpen.Ready -> {
                backup.pendingBytes = null
                backup.clearPassword()
                backup.handle = result.handle
                backup.preview = result.preview
                backup.currentCounts = try {
                    actions.currentCounts()
                } catch (error: CancellationException) {
                    backup.busy = BackupBusy.NONE
                    backup.releaseHandle()
                    backup.preview = null
                    throw error
                } catch (_: Exception) {
                    null
                }
                backup.busy = BackupBusy.NONE
                backup.sheet = BackupSheet.PREVIEW
            }
        }
    }

    /** "Save current data first" of the preview sheet. */
    suspend fun saveCurrentFirst() {
        if (backup.busy != BackupBusy.NONE) return
        if (backup.sheet != BackupSheet.PREVIEW) return
        if (backup.handle == null) return
        if (backup.protect) {
            backup.clearPassword()
            backup.returnToPreview = true
            backup.sheet = BackupSheet.SAVE_PASSWORD
        } else {
            performSave(
                password = null,
                busyKind = BackupBusy.SAVING_CURRENT,
                backToPreview = true,
            )
        }
    }

    /** The red "Replace" button of the preview sheet. */
    suspend fun replace() {
        if (backup.busy != BackupBusy.NONE) return
        if (backup.sheet != BackupSheet.PREVIEW) return
        val handle = backup.handle ?: return
        backup.busy = BackupBusy.RESTORING
        val restored = try {
            actions.restore(handle)
            true
        } catch (error: CancellationException) {
            backup.busy = BackupBusy.NONE
            throw error
        } catch (error: Exception) {
            backup.busy = BackupBusy.NONE
            showMessage(restoreFailureMessage(error))
            false
        }
        if (!restored) return
        backup.handle = null
        try {
            actions.discard(handle)
        } catch (error: CancellationException) {
            backup.busy = BackupBusy.NONE
            throw error
        } catch (_: Exception) {
            // The private snapshot folder is cleaned up on the next backup run.
        }
        finishRestore()
    }

    /**
     * Finishes a restore that ended while no screen was waiting for its result,
     * for example after the activity was recreated.
     */
    suspend fun resumeRestore(
        restored: Boolean,
        failure: BackupRestoreFailure = BackupRestoreFailure.FAILED,
    ) {
        if (restored) {
            finishRestore()
            return
        }
        backup.busy = BackupBusy.NONE
        backup.releaseHandle()
        backup.preview = null
        backup.currentCounts = null
        backup.pendingBytes = null
        backup.returnToPreview = false
        backup.sheet = BackupSheet.NONE
        backup.clearPassword()
        showMessage(restoreFailureMessage(failure))
    }

    private fun restoreFailureMessage(error: Throwable): String = when (error) {
        is WorkoutRunningException -> messages.runningWorkout
        is BackupUnavailableException -> messages.unavailable
        is BackupRestoreFailedException -> restoreFailureMessage(error.failure)
        else -> if (isStorageFailure(error)) messages.unavailable else messages.damaged
    }

    private fun restoreFailureMessage(failure: BackupRestoreFailure): String = when (failure) {
        BackupRestoreFailure.WORKOUT_RUNNING -> messages.runningWorkout
        BackupRestoreFailure.UNAVAILABLE -> messages.unavailable
        BackupRestoreFailure.FAILED -> messages.damaged
    }

    private suspend fun finishRestore() {
        backup.preview = null
        backup.currentCounts = null
        backup.pendingBytes = null
        backup.returnToPreview = false
        backup.sheet = BackupSheet.NONE
        backup.clearPassword()
        backup.busy = BackupBusy.NONE
        state.resetAfterRestore()
        val restored = try {
            notifications.first()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            null
        }
        val remindersOn = restored != null &&
            (restored.takeOnEffective || restored.workoutRemindersOn)
        val asked = remindersOn &&
            !notificationsAllowed() &&
            state.showNotifications(NotificationAsk.RESTORE)
        if (!asked) showMessage(messages.restored)
    }
}

internal fun backupFileName(date: LocalDate): String {
    val month = (date.month.ordinal + 1).toString().padStart(2, '0')
    val day = date.day.toString().padStart(2, '0')
    return "bybb-${date.year}-$month-$day.bybb"
}
