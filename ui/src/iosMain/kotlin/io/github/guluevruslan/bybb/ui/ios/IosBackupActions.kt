package io.github.guluevruslan.bybb.ui.ios

import io.github.guluevruslan.bybb.data.backup.BackupCounts
import io.github.guluevruslan.bybb.data.backup.BackupDocument
import io.github.guluevruslan.bybb.data.backup.BackupHandle
import io.github.guluevruslan.bybb.data.backup.BackupOpen
import io.github.guluevruslan.bybb.data.backup.BackupRepository
import io.github.guluevruslan.bybb.data.backup.BackupUnavailableException
import io.github.guluevruslan.bybb.data.backup.IosBackupFiles
import io.github.guluevruslan.bybb.data.backup.WorkoutRunningException
import io.github.guluevruslan.bybb.data.isStorageFailure
import io.github.guluevruslan.bybb.ui.backup.BackupActions
import io.github.guluevruslan.bybb.ui.backup.BackupOrphan
import io.github.guluevruslan.bybb.ui.backup.BackupPickResult
import io.github.guluevruslan.bybb.ui.backup.BackupRestoreFailedException
import io.github.guluevruslan.bybb.ui.backup.BackupRestoreFailure
import io.github.guluevruslan.bybb.ui.backup.BackupSaveResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.darwin.NSObject
import kotlin.coroutines.resume

/**
 * The backup page on iOS: the file windows of the system and the backup repository.
 * [folder] is the private folder for temporary files.
 */
internal class IosBackupActions(
    private val backups: BackupRepository,
    private val folder: String,
    private val onRestored: suspend () -> Unit,
) : BackupActions {
    private val files = IosBackupFiles(folder)
    private val window = DocumentWindow()

    /** The screens of iOS are not created again, so every window has a call waiting for it. */
    override val orphans: Flow<BackupOrphan> = emptyFlow()

    override suspend fun save(bytes: ByteArray, name: String): BackupSaveResult {
        // The system copies this file to the chosen place under the same name.
        val path = "$folder/$name"
        try {
            withContext(Dispatchers.IO) { files.write(path, bytes) }
            val url = NSURL.fileURLWithPath(path)
            val saved = withContext(Dispatchers.Main) {
                window.show {
                    UIDocumentPickerViewController(forExportingURLs = listOf(url), asCopy = true)
                }
            }
            return if (saved == null) BackupSaveResult.CANCELLED else BackupSaveResult.SAVED
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            return BackupSaveResult.FAILED
        } finally {
            withContext(NonCancellable + Dispatchers.IO) { files.delete(path) }
        }
    }

    override suspend fun pick(): BackupPickResult = try {
        // The system puts a copy into the folder of the app, so no access rights are needed.
        val url = withContext(Dispatchers.Main) {
            window.show {
                UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeItem), asCopy = true)
            }
        }
        val path = url?.path
        when {
            url == null -> BackupPickResult.CANCELLED
            path == null -> BackupPickResult.FAILED
            else -> withContext(Dispatchers.IO) { read(path) }
        }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        BackupPickResult.FAILED
    }

    private fun read(path: String): BackupPickResult = try {
        val head = files.readHead(path, BackupDocument.MAGIC_SIZE)
        val size = files.size(path)
        when {
            head == null || size == null -> BackupPickResult.FAILED
            BackupDocument.isTooBig(size) -> BackupPickResult.TOO_BIG
            !BackupDocument.hasBackupMagic(head) -> BackupPickResult.FAILED
            else -> files.read(path)?.let { BackupPickResult.Picked(it) } ?: BackupPickResult.FAILED
        }
    } finally {
        files.delete(path)
    }

    override suspend fun create(password: String?): ByteArray = backups.create(password)

    override suspend fun open(bytes: ByteArray, password: String?): BackupOpen =
        backups.open(bytes, password)

    /** Once started a restore runs to its end, also when the page is closed meanwhile. */
    override suspend fun restore(handle: BackupHandle) = withContext(NonCancellable) {
        try {
            backups.restore(handle)
        } catch (error: Exception) {
            throw BackupRestoreFailedException(failureOf(error), error)
        }
        try {
            backups.discard(handle)
            onRestored()
        } catch (_: Exception) {
            // The data is restored; the leftovers are cleaned up with the next backup.
        }
    }

    private fun failureOf(error: Exception): BackupRestoreFailure = when {
        error is WorkoutRunningException -> BackupRestoreFailure.WORKOUT_RUNNING
        error is BackupUnavailableException -> BackupRestoreFailure.UNAVAILABLE
        isStorageFailure(error) -> BackupRestoreFailure.UNAVAILABLE
        else -> BackupRestoreFailure.FAILED
    }

    override suspend fun discard(handle: BackupHandle) = backups.discard(handle)

    override suspend fun currentCounts(): BackupCounts = backups.currentCounts()
}

/** Shows one file window of the system at a time and waits for its answer. Main thread only. */
private class DocumentWindow {
    // The window keeps only a weak link to its delegate.
    private var delegate: Answer? = null

    /** Returns the chosen place, or null when the window was closed. */
    suspend fun show(create: () -> UIDocumentPickerViewController): NSURL? {
        check(delegate == null) { "A file window is already open" }
        val parent = checkNotNull(topController()) { "No screen to show the file window on" }
        try {
            return suspendCancellableCoroutine { next ->
                val answer = Answer { url -> if (next.isActive) next.resume(url) }
                delegate = answer
                val picker = create()
                picker.delegate = answer
                parent.presentViewController(picker, animated = true, completion = null)
            }
        } finally {
            delegate = null
        }
    }

    private class Answer(private val onAnswer: (NSURL?) -> Unit) :
        NSObject(),
        UIDocumentPickerDelegateProtocol {
        override fun documentPicker(
            controller: UIDocumentPickerViewController,
            didPickDocumentsAtURLs: List<*>,
        ) {
            onAnswer(didPickDocumentsAtURLs.firstOrNull() as? NSURL)
        }

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
            onAnswer(null)
        }
    }
}
