package io.github.guluevruslan.bybb.app.backup

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.data.backup.BackupCounts
import io.github.guluevruslan.bybb.data.backup.BackupDocument
import io.github.guluevruslan.bybb.data.backup.BackupHandle
import io.github.guluevruslan.bybb.data.backup.BackupOpen
import io.github.guluevruslan.bybb.data.backup.BackupUnavailableException
import io.github.guluevruslan.bybb.data.backup.WorkoutRunningException
import io.github.guluevruslan.bybb.data.isStorageFailure
import io.github.guluevruslan.bybb.ui.backup.BackupActions
import io.github.guluevruslan.bybb.ui.backup.BackupOrphan
import io.github.guluevruslan.bybb.ui.backup.BackupPickResult
import io.github.guluevruslan.bybb.ui.backup.BackupRestoreFailedException
import io.github.guluevruslan.bybb.ui.backup.BackupRestoreFailure
import io.github.guluevruslan.bybb.ui.backup.BackupSaveResult
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Android implementation of the backup flow: the system document pickers
 * for saving and opening a file and the backup repository of the application.
 * Reading and writing the document runs on [Dispatchers.IO].
 */
class AndroidBackupActions(
    private val activity: ComponentActivity,
    private val app: BybbApplication,
) : BackupActions {
    private var pendingSave: CompletableDeferred<BackupSaveResult>? = null
    private var pendingPick: CompletableDeferred<BackupPickResult>? = null

    private val orphanChannel = Channel<BackupOrphan>(Channel.UNLIMITED)

    override val orphans: Flow<BackupOrphan> = merge(
        orphanChannel.receiveAsFlow(),
        app.restoreOrphans.receiveAsFlow(),
    )

    private val createDocument = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result -> onSaveResult(result) }

    private val openDocument = activity.registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result -> onPickResult(result) }

    override suspend fun save(bytes: ByteArray, name: String): BackupSaveResult {
        if (pendingSave != null) return BackupSaveResult.FAILED
        val deferred = CompletableDeferred<BackupSaveResult>()
        pendingSave = deferred
        app.pendingBackupSave = bytes
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE, name)
        }
        withContext(Dispatchers.Main) {
            app.lock.markOwnWindow()
            try {
                createDocument.launch(intent)
            } catch (_: Exception) {
                app.lock.clearOwnWindow()
                if (pendingSave === deferred) {
                    pendingSave = null
                    app.pendingBackupSave = null
                }
                deferred.complete(BackupSaveResult.FAILED)
            }
        }
        return deferred.await()
    }

    override suspend fun pick(): BackupPickResult {
        if (pendingPick != null) return BackupPickResult.FAILED
        val deferred = CompletableDeferred<BackupPickResult>()
        pendingPick = deferred
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        withContext(Dispatchers.Main) {
            app.lock.markOwnWindow()
            try {
                openDocument.launch(intent)
            } catch (_: Exception) {
                app.lock.clearOwnWindow()
                if (pendingPick === deferred) pendingPick = null
                deferred.complete(BackupPickResult.FAILED)
            }
        }
        return deferred.await()
    }

    override suspend fun create(password: String?): ByteArray = app.backups.create(password)

    override suspend fun open(bytes: ByteArray, password: String?): BackupOpen =
        app.backups.open(bytes, password)

    override suspend fun restore(handle: BackupHandle) {
        val handover = RestoreHandover()
        val outcome = CompletableDeferred<BackupRestoreFailure?>()
        app.scope.launch {
            val failure = try {
                app.backups.restore(handle)
                null
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                when {
                    error is WorkoutRunningException -> BackupRestoreFailure.WORKOUT_RUNNING
                    error is BackupUnavailableException -> BackupRestoreFailure.UNAVAILABLE
                    isStorageFailure(error) -> BackupRestoreFailure.UNAVAILABLE
                    else -> BackupRestoreFailure.FAILED
                }
            }
            if (failure == null) {
                try {
                    app.backups.discard(handle)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    // The snapshot folder is cleaned up on the next start.
                }
                try {
                    app.reminders.check()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    // A failing reminder check does not undo a finished restore.
                }
                try {
                    app.intakeReminders.check()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    // A failing reminder check does not undo a finished restore.
                }
            }
            val orphan = if (failure == null) {
                BackupOrphan.Restored
            } else {
                BackupOrphan.RestoreFailed(failure)
            }
            if (handover.finishForCaller()) {
                outcome.complete(failure)
            } else {
                app.restoreOrphans.send(orphan)
            }
        }
        val failure = try {
            outcome.await()
        } catch (error: CancellationException) {
            if (!handover.cancelCaller()) {
                val finished = withContext(NonCancellable) { outcome.await() }
                app.restoreOrphans.send(
                    if (finished == null) {
                        BackupOrphan.Restored
                    } else {
                        BackupOrphan.RestoreFailed(finished)
                    },
                )
            }
            throw error
        }
        if (failure != null) throw BackupRestoreFailedException(failure)
    }

    override suspend fun discard(handle: BackupHandle) {
        app.backups.discard(handle)
    }

    override suspend fun currentCounts(): BackupCounts = app.backups.currentCounts()

    private fun onSaveResult(result: ActivityResult) {
        val deferred = pendingSave
        val bytes = app.pendingBackupSave
        pendingSave = null
        app.pendingBackupSave = null
        if (result.resultCode != Activity.RESULT_OK) {
            deferred?.complete(BackupSaveResult.CANCELLED)
            return
        }
        val uri = result.data?.data
        if (deferred == null) {
            // No call waits here: either the activity was recreated while the
            // window was open (the bytes are in the process holder and this
            // activity finishes the write) or the process died (the holder is
            // empty and only a document that stayed empty is deleted).
            if (uri == null) {
                orphanChannel.trySend(BackupOrphan.SaveFailed)
            } else {
                app.scope.launch {
                    val orphan = withContext(Dispatchers.IO) {
                        if (bytes != null) {
                            if (writeDocument(uri, bytes)) {
                                BackupOrphan.Saved
                            } else {
                                BackupOrphan.SaveFailed
                            }
                        } else {
                            if (BackupDocument.mayDelete(declaredSize(uri))) {
                                deleteDocument(uri)
                            }
                            BackupOrphan.SaveFailed
                        }
                    }
                    orphanChannel.send(orphan)
                }
            }
            return
        }
        if (uri == null || bytes == null) {
            deferred.complete(BackupSaveResult.FAILED)
            return
        }
        app.scope.launch {
            val saved = withContext(Dispatchers.IO) { writeDocument(uri, bytes) }
            deferred.complete(
                if (saved) BackupSaveResult.SAVED else BackupSaveResult.FAILED,
            )
        }
    }

    private fun onPickResult(result: ActivityResult) {
        val deferred = pendingPick
        pendingPick = null
        if (result.resultCode != Activity.RESULT_OK) {
            deferred?.complete(BackupPickResult.CANCELLED)
            return
        }
        val uri = result.data?.data
        if (deferred == null) {
            if (uri == null) {
                orphanChannel.trySend(BackupOrphan.PickResult(BackupPickResult.FAILED))
            } else {
                app.scope.launch {
                    val picked = withContext(Dispatchers.IO) { readDocument(uri) }
                    orphanChannel.send(BackupOrphan.PickResult(picked))
                }
            }
            return
        }
        if (uri == null) {
            deferred.complete(BackupPickResult.FAILED)
            return
        }
        app.scope.launch {
            val picked = withContext(Dispatchers.IO) { readDocument(uri) }
            deferred.complete(picked)
        }
    }

    private fun writeDocument(uri: Uri, bytes: ByteArray): Boolean {
        var sizeBefore: Long? = null
        return try {
            val resolver = app.contentResolver
            // The size must be read before "rwt" truncates the document.
            sizeBefore = declaredSize(uri)
            val output = resolver.openOutputStream(uri, "rwt")
                ?: error("The document cannot be opened for writing")
            output.use { stream -> stream.write(bytes) }
            true
        } catch (_: Exception) {
            if (BackupDocument.mayDelete(sizeBefore)) deleteDocument(uri)
            false
        }
    }

    private fun deleteDocument(uri: Uri) {
        runCatching { DocumentsContract.deleteDocument(app.contentResolver, uri) }
        runCatching { app.contentResolver.delete(uri, null, null) }
    }

    private fun readDocument(uri: Uri): BackupPickResult = try {
        val declaredSize = declaredSize(uri)
        if (declaredSize != null && BackupDocument.isTooBig(declaredSize)) {
            return BackupPickResult.TOO_BIG
        }
        val input = app.contentResolver.openInputStream(uri)
            ?: return BackupPickResult.FAILED
        val bytes = input.use { stream ->
            val magic = ByteArray(BackupDocument.MAGIC_SIZE)
            var magicRead = 0
            while (magicRead < magic.size) {
                val read = stream.read(magic, magicRead, magic.size - magicRead)
                if (read < 0) break
                magicRead += read
            }
            if (magicRead < magic.size || !BackupDocument.hasBackupMagic(magic)) {
                return BackupPickResult.FAILED
            }
            val output = ByteArrayOutputStream()
            output.write(magic)
            val buffer = ByteArray(BUFFER_BYTES)
            var total = magicRead.toLong()
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (BackupDocument.isTooBig(total)) return BackupPickResult.TOO_BIG
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        }
        BackupPickResult.Picked(bytes)
    } catch (_: OutOfMemoryError) {
        BackupPickResult.TOO_BIG
    } catch (_: Exception) {
        BackupPickResult.FAILED
    }

    private fun declaredSize(uri: Uri): Long? = try {
        val projection = arrayOf(OpenableColumns.SIZE)
        app.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val index = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (index < 0 || cursor.isNull(index)) return@use null
            cursor.getLong(index).takeIf { it >= 0 }
        }
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val BUFFER_BYTES = 64 * 1024
    }
}
