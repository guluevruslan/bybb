package io.github.guluevruslan.bybb.ui.backup

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.data.backup.BackupCounts
import io.github.guluevruslan.bybb.data.backup.BackupHandle
import io.github.guluevruslan.bybb.data.backup.BackupPreview

/** The open sheet of the backup flow. */
enum class BackupSheet {
    NONE,
    SAVE_PASSWORD,
    OPEN_PASSWORD,
    PREVIEW,
}

/** The long operation of the backup flow that keeps the buttons busy. */
enum class BackupBusy {
    NONE,
    SAVING,
    OPENING,
    RESTORING,
    SAVING_CURRENT,
}

/**
 * The transient state of the backup page and its sheets. It is never part of
 * the saved state of [io.github.guluevruslan.bybb.ui.AppState]: after the
 * process dies the sheet is closed and the password is gone.
 */
@Stable
class BackupState {
    var protect by mutableStateOf(false)

    var sheet by mutableStateOf(BackupSheet.NONE)
        internal set

    var password by mutableStateOf("")
        private set

    var error by mutableStateOf(false)
        private set

    var busy by mutableStateOf(BackupBusy.NONE)
        internal set

    var preview by mutableStateOf<BackupPreview?>(null)
        internal set

    var currentCounts by mutableStateOf<BackupCounts?>(null)
        internal set

    internal var handle: BackupHandle? = null

    internal var pendingBytes: ByteArray? = null

    internal var returnToPreview: Boolean = false

    internal val discardQueue = mutableStateListOf<BackupHandle>()

    var discardToken by mutableStateOf(0)
        private set

    fun updatePassword(value: String) {
        password = value
        error = false
    }

    fun markWrongPassword() {
        error = true
    }

    fun clearPassword() {
        password = ""
        error = false
    }

    fun releaseHandle() {
        val current = handle ?: return
        handle = null
        discardQueue.add(current)
        discardToken += 1
    }

    /**
     * Closes the open sheet. A save password sheet opened over the preview
     * returns to the preview and keeps its handle; closing the preview discards
     * the temporary snapshot later on [discardToken].
     */
    fun closeSheet() {
        when (sheet) {
            BackupSheet.PREVIEW -> {
                releaseHandle()
                preview = null
                currentCounts = null
                pendingBytes = null
                returnToPreview = false
                sheet = BackupSheet.NONE
                clearPassword()
            }
            BackupSheet.SAVE_PASSWORD -> {
                clearPassword()
                returnToPreview = false
                sheet = if (handle != null && preview != null) {
                    BackupSheet.PREVIEW
                } else {
                    BackupSheet.NONE
                }
            }
            BackupSheet.OPEN_PASSWORD -> {
                clearPassword()
                pendingBytes = null
                sheet = BackupSheet.NONE
            }
            BackupSheet.NONE -> Unit
        }
    }

    /** Drops every trace of the backup flow, including the temporary snapshot. */
    fun reset() {
        releaseHandle()
        pendingBytes = null
        preview = null
        currentCounts = null
        returnToPreview = false
        sheet = BackupSheet.NONE
        clearPassword()
        busy = BackupBusy.NONE
        protect = false
    }
}
