package io.github.guluevruslan.bybb.ui.backup

import io.github.guluevruslan.bybb.data.backup.BackupCounts
import io.github.guluevruslan.bybb.data.backup.BackupHandle
import io.github.guluevruslan.bybb.data.backup.BackupOpen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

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

    // A constant-like result name, kept in the same style as the others.
    @Suppress("ktlint:standard:class-naming")
    data object TOO_BIG : BackupPickResult
}

/** Why a restore of a backup failed. */
enum class BackupRestoreFailure {
    /** A workout is running, so the data could not be replaced. */
    WORKOUT_RUNNING,

    /** The phone could not write the data; the backup file is not at fault. */
    UNAVAILABLE,

    /** The backup could not be restored for another reason. */
    FAILED,
}

/** Thrown by [BackupActions.restore] with the reason of the failure. */
class BackupRestoreFailedException(
    val failure: BackupRestoreFailure,
    cause: Throwable? = null,
) : Exception("The backup could not be restored: $failure", cause)

/**
 * A result of a system file window that arrived after the activity was recreated,
 * so there is no call waiting for it anymore.
 */
sealed interface BackupOrphan {
    data object Saved : BackupOrphan
    data object SaveFailed : BackupOrphan
    data class PickResult(val result: BackupPickResult) : BackupOrphan
    data object Restored : BackupOrphan
    data class RestoreFailed(val failure: BackupRestoreFailure) : BackupOrphan
}

/**
 * Everything the backup page needs from the platform: the system document
 * pickers and the suspend operations of the backup repository. The password
 * only travels through these calls and is never stored.
 */
interface BackupActions {
    /** Results that came back from a system window without a pending call. */
    val orphans: Flow<BackupOrphan>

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
    override val orphans: Flow<BackupOrphan> = emptyFlow()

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
