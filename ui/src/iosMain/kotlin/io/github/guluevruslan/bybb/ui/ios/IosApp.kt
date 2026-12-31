package io.github.guluevruslan.bybb.ui.ios

import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.backup.BackupRepository
import io.github.guluevruslan.bybb.data.backup.IosBackupFiles
import io.github.guluevruslan.bybb.data.cleanUpDatabaseCopies
import io.github.guluevruslan.bybb.data.isNoSpaceFailure
import io.github.guluevruslan.bybb.data.openDatabaseFile
import io.github.guluevruslan.bybb.data.openSnapshotFile
import io.github.guluevruslan.bybb.data.withOpenedDatabase
import io.github.guluevruslan.bybb.ui.AppRepositories
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask
import kotlin.time.Clock

/** State of the database opening at the start of the app. */
internal sealed interface IosStart {
    data object Loading : IosStart

    data class Ready(
        val repositories: AppRepositories,
        val notifications: IosNotifications,
        val backup: IosBackupActions,
    ) : IosStart

    data class Failed(val noSpace: Boolean) : IosStart
}

/** The part of the app that lives as long as the process: the open database and its work. */
internal object IosApp {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val startFlow = MutableStateFlow<IosStart?>(null)

    val taps = IosNotificationTaps()

    /** Set by the Swift shell before the database opens. */
    var cipher: IosCipher? = null

    val start: StateFlow<IosStart?> = startFlow.asStateFlow()

    /** Opens the database once; after a failure the next call tries again. Main thread only. */
    fun open() {
        val state = startFlow.value
        if (state is IosStart.Loading || state is IosStart.Ready) return
        startFlow.value = IosStart.Loading
        scope.launch(Dispatchers.IO) {
            try {
                val ready = openParts()
                startFlow.value = ready
                ready.notifications.start(scope)
                scope.launch { ready.repositories.keepPastNorms() }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                startFlow.value = IosStart.Failed(noSpace = isNoSpaceFailure(error))
            }
        }
    }

    private suspend fun openParts(): IosStart.Ready {
        val folder = databaseFolder()
        val path = "$folder/bybb.db"
        return withOpenedDatabase(open = { openDatabaseFile(path) }) { database ->
            // Open the file, run the migration and check the schema here, not on the first screen.
            database.settingDao().value("")
            try {
                cleanUpDatabaseCopies(
                    database = database,
                    path = path,
                    files = IosBackupFiles(folder),
                    today = todayDate(),
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // Cleaning up old copies must not stop the app from opening.
            }
            val repositories = AppRepositories(database, ::todayDate)
            val notifications = IosNotifications(repositories)
            IosStart.Ready(
                repositories = repositories,
                notifications = notifications,
                backup = createBackup(database, onRestored = notifications::refresh),
            )
        }
    }
}

private fun createBackup(database: BybbDatabase, onRestored: suspend () -> Unit): IosBackupActions {
    val folder = temporaryFolder()
    val repository = BackupRepository(
        database = database,
        crypto = IosBackupCrypto(checkNotNull(IosApp.cipher) { "prepareApp was not called" }),
        files = IosBackupFiles(folder),
        now = { Clock.System.now().toEpochMilliseconds() },
        openSnapshot = ::openSnapshotFile,
        dispatcher = Dispatchers.IO,
    )
    return IosBackupActions(repository, folder, onRestored)
}

internal fun todayDate(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

/** An empty folder for unfinished backups; files left by a killed app are deleted. */
@OptIn(ExperimentalForeignApi::class)
private fun temporaryFolder(): String {
    val manager = NSFileManager.defaultManager
    val folder = "${NSTemporaryDirectory().trimEnd('/')}/backup"
    manager.removeItemAtPath(folder, error = null)
    manager.createDirectoryAtPath(
        path = folder,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    return folder
}

/** The folder of the database. It never goes to iCloud: the records stay on the phone. */
@OptIn(ExperimentalForeignApi::class)
private fun databaseFolder(): String {
    val manager = NSFileManager.defaultManager
    val support = manager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val folder = checkNotNull(support?.URLByAppendingPathComponent("bybb", isDirectory = true)) {
        "No folder for the database"
    }
    manager.createDirectoryAtURL(
        url = folder,
        withIntermediateDirectories = true,
        attributes = null,
        error = null,
    )
    folder.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)
    return checkNotNull(folder.path) { "No path of the database folder" }
}
