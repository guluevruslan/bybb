package io.github.guluevruslan.bybb.data.backup

import androidx.room3.PooledConnection
import androidx.room3.Transactor
import androidx.room3.useReaderConnection
import androidx.room3.useWriterConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.data.BybbDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class BackupCounts(
    val programs: Int,
    val finishedWorkouts: Int,
    val foodDays: Int,
    val bodyRecords: Int,
    val intakeItems: Int,
)

data class BackupPreview(
    val createdAt: Long,
    val counts: BackupCounts,
)

sealed interface BackupOpen {
    data object NeedsPassword : BackupOpen
    data object WrongPassword : BackupOpen
    data object Damaged : BackupOpen
    data object TooNew : BackupOpen
    data class Ready(val preview: BackupPreview, val handle: BackupHandle) : BackupOpen
}

/** Temporary migrated snapshot of a backup file, ready to be restored or discarded. */
class BackupHandle internal constructor(internal val path: String)

/**
 * Creates backup files, opens them for preview and restores them into the live
 * database. Heavy work runs on [dispatcher].
 *
 * [iterations] is the PBKDF2 iteration count written into new encrypted files;
 * tests pass the lowest accepted value to keep them fast. [openSnapshot] opens a
 * snapshot file at the given path with Room; it is platform specific because
 * only JVM and Android know how to build a database from a file path.
 */
class BackupRepository(
    private val database: BybbDatabase,
    private val crypto: BackupCrypto,
    private val files: BackupFiles,
    private val now: () -> Long,
    private val openSnapshot: (path: String) -> BybbDatabase,
    private val iterations: Int = BackupFormat.DEFAULT_ITERATIONS,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val handlesLock = Mutex()
    private val activeHandles = mutableSetOf<String>()

    /**
     * Makes a SQLite snapshot with `VACUUM INTO`, wraps it into a backup file and
     * returns its bytes. A non-null password must be at least 6 characters.
     */
    suspend fun create(password: String?): ByteArray {
        if (password != null) {
            require(password.length >= BackupFormat.MIN_PASSWORD_LENGTH) {
                "The password must be at least ${BackupFormat.MIN_PASSWORD_LENGTH} characters"
            }
        }
        return withContext(dispatcher) {
            cleanupLeftovers()
            val snapshotPath = files.newPath()
            try {
                database.useWriterConnection { transactor ->
                    transactor.executePrepared("VACUUM INTO ${quoteString(snapshotPath)}")
                }
                clearDeviceSettings(snapshotPath)
                val snapshot = files.read(snapshotPath)
                    ?: error("The SQLite snapshot was not created")
                BackupFormat.encode(
                    createdAt = now(),
                    payload = snapshot,
                    password = password,
                    crypto = crypto,
                    iterations = iterations,
                )
            } finally {
                files.delete(snapshotPath)
            }
        }
    }

    /**
     * Verifies a backup file, writes its snapshot to a temporary file and opens
     * it with Room so that Room migrates and validates the schema. The live
     * database is not changed.
     */
    suspend fun open(bytes: ByteArray, password: String?): BackupOpen = withContext(dispatcher) {
        cleanupLeftovers()
        when (val decoded = BackupFormat.decode(bytes, password, crypto)) {
            BackupFormat.DecodeResult.Damaged -> BackupOpen.Damaged
            BackupFormat.DecodeResult.TooNew -> BackupOpen.TooNew
            BackupFormat.DecodeResult.NeedsPassword -> BackupOpen.NeedsPassword
            BackupFormat.DecodeResult.WrongPassword -> BackupOpen.WrongPassword
            is BackupFormat.DecodeResult.Decoded -> openSnapshot(decoded)
        }
    }

    private suspend fun openSnapshot(
        decoded: BackupFormat.DecodeResult.Decoded,
    ): BackupOpen {
        val path = files.newPath()
        var keep = false
        try {
            files.write(path, decoded.payload)
            val snapshotVersion = readSnapshotVersion(path) ?: return BackupOpen.Damaged
            if (snapshotVersion < 1L) return BackupOpen.Damaged
            if (snapshotVersion > currentDatabaseVersion()) return BackupOpen.TooNew
            val snapshotDb = try {
                openSnapshot(path)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return BackupOpen.Damaged
            }
            try {
                val counts = snapshotDb.useWriterConnection { transactor ->
                    transactor.readCounts()
                }
                handlesLock.withLock { activeHandles.add(path) }
                keep = true
                return BackupOpen.Ready(
                    preview = BackupPreview(createdAt = decoded.createdAt, counts = counts),
                    handle = BackupHandle(path),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return BackupOpen.Damaged
            } finally {
                try {
                    snapshotDb.close()
                } catch (_: Exception) {
                    // The snapshot is already rejected or no longer needed.
                }
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            if (!keep) files.delete(path)
        }
    }

    /**
     * Replaces all data of the live database with the snapshot of [handle] in one
     * immediate transaction. Unfinished workouts of the file are not taken from the
     * file and the device settings table is never touched. Throws [IllegalStateException]
     * while a workout is running; any other failure propagates and leaves the data as
     * it was.
     */
    suspend fun restore(handle: BackupHandle) {
        withContext(dispatcher) {
            val snapshotPath = handle.path
            val tables = database.useWriterConnection { transactor ->
                val runningWorkouts = transactor.queryLong(
                    "SELECT COUNT(*) FROM ${quoteIdentifier("workout")} " +
                        "WHERE ${quoteIdentifier("finished_at")} IS NULL",
                )
                check(runningWorkouts == 0L) {
                    "Cannot restore a backup while a workout is running"
                }
                val tables = transactor.userTables().filter { it != DEVICE_SETTINGS_TABLE }
                val columnsByTable = tables.associateWith { table ->
                    transactor.tableColumns(table)
                }
                transactor.executePrepared(
                    "ATTACH DATABASE ${quoteString(snapshotPath)} AS backup",
                )
                try {
                    transactor.withTransaction<Unit>(Transactor.SQLiteTransactionType.IMMEDIATE) {
                        executePrepared("PRAGMA defer_foreign_keys = ON")
                        // Delete every table first: ON DELETE CASCADE acts at
                        // once even with deferred foreign keys, so interleaving
                        // deletes and inserts could wipe rows just restored.
                        for (table in tables) {
                            deleteTable(table)
                        }
                        for (table in tables) {
                            insertTable(table, columnsByTable.getValue(table))
                        }
                        verifyUnfilteredCounts(tables)
                        val violation = queryFirstValue("PRAGMA foreign_key_check")
                        if (violation != null) {
                            throw IllegalStateException(
                                "The backup breaks foreign keys: $violation",
                            )
                        }
                    }
                } catch (e: Throwable) {
                    try {
                        transactor.executePrepared("DETACH DATABASE backup")
                    } catch (_: Throwable) {
                        // The original failure is more important.
                    }
                    throw e
                }
                transactor.executePrepared("DETACH DATABASE backup")
                tables
            }
            database.invalidationTracker.refresh(*tables.toTypedArray())
        }
    }

    /** Deletes the temporary snapshot of [handle]. */
    suspend fun discard(handle: BackupHandle) {
        withContext(dispatcher) {
            handlesLock.withLock { activeHandles.remove(handle.path) }
            files.delete(handle.path)
        }
    }

    /** Counts of the live database, in the same shape as a backup preview. */
    suspend fun currentCounts(): BackupCounts = withContext(dispatcher) {
        database.useReaderConnection { transactor -> transactor.readCounts() }
    }

    private fun clearDeviceSettings(path: String) {
        val connection = BundledSQLiteDriver().open(path)
        try {
            // Wipe the deleted bytes from the snapshot file so that no device setting
            // value stays readable in a backup.
            val pragma = connection.prepare("PRAGMA secure_delete = ON")
            try {
                pragma.step()
            } finally {
                pragma.close()
            }
            val statement = connection.prepare("DELETE FROM ${quoteIdentifier(DEVICE_SETTINGS_TABLE)}")
            try {
                statement.step()
            } finally {
                statement.close()
            }
        } finally {
            try {
                connection.close()
            } catch (_: Exception) {
                // Nothing else to release.
            }
        }
    }

    private suspend fun cleanupLeftovers() {
        handlesLock.withLock {
            val keep = activeHandles.toSet()
            for (path in files.list()) {
                if (path !in keep) files.delete(path)
            }
        }
    }

    private fun readSnapshotVersion(path: String): Long? {
        val connection = try {
            BundledSQLiteDriver().open(path)
        } catch (_: Exception) {
            return null
        }
        try {
            val check = connection.prepare("PRAGMA integrity_check")
            try {
                if (!check.step() || check.getText(0) != "ok") return null
                if (check.step()) return null
            } finally {
                check.close()
            }
            val statement = connection.prepare("PRAGMA user_version")
            try {
                return if (statement.step()) statement.getLong(0) else null
            } finally {
                statement.close()
            }
        } catch (_: Exception) {
            return null
        } finally {
            try {
                connection.close()
            } catch (_: Exception) {
                // Nothing else to release.
            }
        }
    }

    private suspend fun currentDatabaseVersion(): Long =
        database.useReaderConnection { transactor -> transactor.queryLong("PRAGMA user_version") }
}

private suspend fun PooledConnection.executePrepared(sql: String) {
    usePrepared(sql) { statement ->
        statement.step()
    }
}

private suspend fun PooledConnection.queryLong(sql: String): Long =
    usePrepared(sql) { statement ->
        if (statement.step()) statement.getLong(0) else 0L
    }

private suspend fun PooledConnection.queryFirstValue(sql: String): String? =
    usePrepared(sql) { statement ->
        if (statement.step()) statement.getText(0) else null
    }

private suspend fun PooledConnection.forEachRow(
    sql: String,
    onRow: (androidx.sqlite.SQLiteStatement) -> Unit,
) {
    usePrepared(sql) { statement ->
        while (statement.step()) onRow(statement)
    }
}

private suspend fun PooledConnection.userTables(): List<String> {
    val tables = mutableListOf<String>()
    forEachRow("SELECT name FROM sqlite_master WHERE type = 'table'") { statement ->
        val name = statement.getText(0)
        if (name != "room_master_table" &&
            !name.startsWith("sqlite_") &&
            !name.startsWith("android_")
        ) {
            tables.add(name)
        }
    }
    return tables
}

private suspend fun PooledConnection.tableColumns(table: String): List<String> {
    val columns = mutableListOf<String>()
    forEachRow("PRAGMA table_info(${quoteIdentifier(table)})") { statement ->
        columns.add(statement.getText(1))
    }
    return columns
}

private suspend fun PooledConnection.readCounts(): BackupCounts = BackupCounts(
    programs = queryLong("SELECT COUNT(*) FROM ${quoteIdentifier("program")}").toInt(),
    finishedWorkouts = queryLong(
        "SELECT COUNT(*) FROM ${quoteIdentifier("workout")} " +
            "WHERE ${quoteIdentifier("finished_at")} IS NOT NULL",
    ).toInt(),
    foodDays = queryLong(
        "SELECT COUNT(DISTINCT ${quoteIdentifier("day")}) FROM ${quoteIdentifier("food_entry")}",
    ).toInt(),
    bodyRecords = queryLong("SELECT COUNT(*) FROM ${quoteIdentifier("body_record")}").toInt(),
    intakeItems = queryLong("SELECT COUNT(*) FROM ${quoteIdentifier("intake_item")}").toInt(),
)

private const val DEVICE_SETTINGS_TABLE = "device_setting"

private val FILTERED_TABLES = setOf("workout", "workout_item", "workout_set")

private suspend fun PooledConnection.deleteTable(table: String) {
    executePrepared("DELETE FROM ${quoteIdentifier(table)}")
}

private suspend fun PooledConnection.insertTable(table: String, columns: List<String>) {
    val tableSql = quoteIdentifier(table)
    val columnList = columns.joinToString(", ") { quoteIdentifier(it) }
    if (table == "workout") {
        executePrepared(
            "INSERT INTO $tableSql ($columnList) " +
                "SELECT $columnList FROM backup.$tableSql " +
                "WHERE ${quoteIdentifier("finished_at")} IS NOT NULL",
        )
    } else if (table == "workout_item") {
        executePrepared(
            "INSERT INTO $tableSql ($columnList) " +
                "SELECT $columnList FROM backup.$tableSql " +
                "WHERE ${quoteIdentifier("workout_id")} NOT IN (" +
                "SELECT ${quoteIdentifier("id")} FROM backup.${quoteIdentifier("workout")} " +
                "WHERE ${quoteIdentifier("finished_at")} IS NULL)",
        )
    } else if (table == "workout_set") {
        executePrepared(
            "INSERT INTO $tableSql ($columnList) " +
                "SELECT $columnList FROM backup.$tableSql " +
                "WHERE ${quoteIdentifier("workout_item_id")} NOT IN (" +
                "SELECT ${quoteIdentifier("id")} FROM backup.${quoteIdentifier("workout_item")} " +
                "WHERE ${quoteIdentifier("workout_id")} IN (" +
                "SELECT ${quoteIdentifier("id")} FROM backup.${quoteIdentifier("workout")} " +
                "WHERE ${quoteIdentifier("finished_at")} IS NULL))",
        )
    } else {
        executePrepared(
            "INSERT INTO $tableSql ($columnList) " +
                "SELECT $columnList FROM backup.$tableSql",
        )
    }
}

/** Checks that every table copied without a filter has as many rows as its backup. */
private suspend fun PooledConnection.verifyUnfilteredCounts(tables: List<String>) {
    for (table in tables) {
        if (table in FILTERED_TABLES) continue
        val tableSql = quoteIdentifier(table)
        val live = queryLong("SELECT COUNT(*) FROM $tableSql")
        val fromBackup = queryLong("SELECT COUNT(*) FROM backup.$tableSql")
        check(live == fromBackup) {
            "Table $table has $live rows after restore, the backup has $fromBackup"
        }
    }
}

private fun quoteIdentifier(name: String): String =
    "\"" + name.replace("\"", "\"\"") + "\""

private fun quoteString(value: String): String =
    "'" + value.replace("'", "''") + "'"
