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
import io.github.guluevruslan.bybb.data.backup.BackupHandle
import io.github.guluevruslan.bybb.data.backup.BackupOpen
import io.github.guluevruslan.bybb.ui.backup.BackupActions
import io.github.guluevruslan.bybb.ui.backup.BackupOrphan
import io.github.guluevruslan.bybb.ui.backup.BackupPickResult
import io.github.guluevruslan.bybb.ui.backup.BackupSaveResult
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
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
    private var pendingSaveBytes: ByteArray? = null
    private var pendingPick: CompletableDeferred<BackupPickResult>? = null

    private val orphanChannel = Channel<BackupOrphan>(Channel.UNLIMITED)

    override val orphans: Flow<BackupOrphan> = orphanChannel.receiveAsFlow()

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
        pendingSaveBytes = bytes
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
                    pendingSaveBytes = null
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
        app.scope.async {
            app.backups.restore(handle)
            app.reminders.check()
            app.intakeReminders.check()
        }.await()
    }

    override suspend fun discard(handle: BackupHandle) {
        app.backups.discard(handle)
    }

    override suspend fun currentCounts(): BackupCounts = app.backups.currentCounts()

    private fun onSaveResult(result: ActivityResult) {
        val deferred = pendingSave
        val bytes = pendingSaveBytes
        pendingSave = null
        pendingSaveBytes = null
        if (result.resultCode != Activity.RESULT_OK) {
            deferred?.complete(BackupSaveResult.CANCELLED)
            return
        }
        val uri = result.data?.data
        if (deferred == null) {
            if (uri == null) {
                orphanChannel.trySend(BackupOrphan.SaveFailed)
            } else {
                app.scope.launch {
                    withContext(Dispatchers.IO) { deleteDocument(uri) }
                    orphanChannel.send(BackupOrphan.SaveFailed)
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

    private fun writeDocument(uri: Uri, bytes: ByteArray): Boolean = try {
        val resolver = app.contentResolver
        val output = resolver.openOutputStream(uri, "rwt")
            ?: error("The document cannot be opened for writing")
        output.use { stream -> stream.write(bytes) }
        true
    } catch (_: Exception) {
        deleteDocument(uri)
        false
    }

    private fun deleteDocument(uri: Uri) {
        runCatching { DocumentsContract.deleteDocument(app.contentResolver, uri) }
        runCatching { app.contentResolver.delete(uri, null, null) }
    }

    private fun readDocument(uri: Uri): BackupPickResult = try {
        val declaredSize = declaredSize(uri)
        if (declaredSize != null && declaredSize > MAX_FILE_BYTES) {
            return BackupPickResult.TOO_BIG
        }
        val input = app.contentResolver.openInputStream(uri)
            ?: return BackupPickResult.FAILED
        val bytes = input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(BUFFER_BYTES)
            var total = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                total += read
                if (total > MAX_FILE_BYTES) return BackupPickResult.TOO_BIG
                output.write(buffer, 0, read)
            }
            output.toByteArray()
        }
        BackupPickResult.Picked(bytes)
    } catch (_: Exception) {
        BackupPickResult.FAILED
    }

    private fun declaredSize(uri: Uri): Long? {
        val projection = arrayOf(OpenableColumns.SIZE)
        return app.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            val index = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (index < 0 || cursor.isNull(index)) return@use null
            cursor.getLong(index).takeIf { it >= 0 }
        }
    }

    private companion object {
        const val MAX_FILE_BYTES = 200L * 1024L * 1024L
        const val BUFFER_BYTES = 64 * 1024
    }
}
