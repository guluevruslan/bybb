package io.github.guluevruslan.bybb.ui.backup

import io.github.guluevruslan.bybb.data.backup.BackupCounts
import io.github.guluevruslan.bybb.data.backup.BackupHandle
import io.github.guluevruslan.bybb.data.backup.BackupOpen

/** Result of saving the backup document through the system file picker. */
sealed interface BackupSaveResult {
    data object SAVED : BackupSaveResult
    data object CANCELLED : BackupSaveResult
    data object FAILED : BackupSaveResult
}

/** Result of picking a backup document through the system file picker. */
sealed interface BackupPickResult {
    data class Picked(val bytes: ByteArray) : BackupPickResult
    data object CANCELLED : BackupPickResult
    data object FAILED : BackupPickResult
    data object TOO_BIG : BackupPickResult
}

/**
 * Everything the backup page needs from the platform: the system document
 * pickers and the suspend operations of the backup repository. The password
 * only travels through these calls and is never stored.
 */
interface BackupActions {
    suspend fun save(bytes: ByteArray, name: String): BackupSaveResult

    suspend fun pick(): BackupPickResult

    suspend fun create(password: String?): ByteArray

    suspend fun open(bytes: ByteArray, password: String?): BackupOpen

    suspend fun restore(handle: BackupHandle)

    suspend fun discard(handle: BackupHandle)

    suspend fun currentCounts(): BackupCounts
}

/** The defaults for previews and tests that do not use the backup page. */
object NoBackupActions : BackupActions {
    override suspend fun save(bytes: ByteArray, name: String): BackupSaveResult =
        BackupSaveResult.CANCELLED

    override suspend fun pick(): BackupPickResult = BackupPickResult.CANCELLED

    override suspend fun create(password: String?): ByteArray =
        error("Backup is not available")

    override suspend fun open(bytes: ByteArray, password: String?): BackupOpen = BackupOpen.Damaged

    override suspend fun restore(handle: BackupHandle): Unit = error("Backup is not available")

    override suspend fun discard(handle: BackupHandle) = Unit

    override suspend fun currentCounts(): BackupCounts = BackupCounts(0, 0, 0, 0, 0)
}
