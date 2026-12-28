package io.github.guluevruslan.bybb.data

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.data.backup.BackupFiles

/** The current version of [BybbDatabase]. */
internal const val DATABASE_VERSION = 3

/** Adds the advance reminder lead time to an intake item. */
internal object Migration1To2 : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execute("ALTER TABLE intake_item ADD COLUMN remind_before_minutes INTEGER")
        connection.checkForeignKeys("1 -> 2")
    }
}

/**
 * Adds the time of the last change to the records a person can share. The time of
 * earlier changes is not known, so it stays null in the rows stored before.
 */
internal object Migration2To3 : Migration(2, 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execute("ALTER TABLE exercise ADD COLUMN updated_at INTEGER")
        connection.execute("ALTER TABLE program ADD COLUMN updated_at INTEGER")
        connection.execute("ALTER TABLE workout ADD COLUMN updated_at INTEGER")
        connection.execute("ALTER TABLE body_record ADD COLUMN updated_at INTEGER")
        connection.execute("ALTER TABLE food_product ADD COLUMN updated_at INTEGER")
        connection.execute("ALTER TABLE food_dish ADD COLUMN updated_at INTEGER")
        connection.execute("ALTER TABLE food_norm ADD COLUMN updated_at INTEGER")
        connection.execute("ALTER TABLE meal_list ADD COLUMN updated_at INTEGER")
        connection.checkForeignKeys("2 -> 3")
    }
}

private fun SQLiteConnection.checkForeignKeys(migration: String) {
    val check = prepare("PRAGMA foreign_key_check")
    try {
        if (check.step()) {
            val table = check.getText(0)
            throw IllegalStateException("Foreign key check failed after migration $migration in table $table")
        }
    } finally {
        check.close()
    }
}

private fun SQLiteConnection.execute(sql: String) {
    val statement = prepare(sql)
    try {
        statement.step()
    } finally {
        statement.close()
    }
}

/** Result of reading the version and integrity of a database snapshot file. */
internal sealed interface SnapshotInspection {
    data class Valid(val version: Long?) : SnapshotInspection
    data object Damaged : SnapshotInspection
    data object StorageFailure : SnapshotInspection
}

/**
 * Reads `PRAGMA user_version` and checks the integrity of the database file at
 * [path]. A broken file or a failed integrity check is [SnapshotInspection.Damaged];
 * a storage or input/output failure is [SnapshotInspection.StorageFailure].
 */
internal fun inspectDatabaseSnapshot(path: String): SnapshotInspection {
    val connection = try {
        BundledSQLiteDriver().open(path)
    } catch (error: Exception) {
        return if (isStorageFailure(error)) {
            SnapshotInspection.StorageFailure
        } else {
            SnapshotInspection.Damaged
        }
    }
    try {
        val check = connection.prepare("PRAGMA integrity_check")
        try {
            if (!check.step() || check.getText(0) != "ok") return SnapshotInspection.Damaged
            if (check.step()) return SnapshotInspection.Damaged
        } finally {
            check.close()
        }
        val statement = connection.prepare("PRAGMA user_version")
        try {
            val version = if (statement.step()) statement.getLong(0) else null
            return SnapshotInspection.Valid(version)
        } finally {
            statement.close()
        }
    } catch (error: Exception) {
        return if (isStorageFailure(error)) {
            SnapshotInspection.StorageFailure
        } else {
            SnapshotInspection.Damaged
        }
    } finally {
        try {
            connection.close()
        } catch (_: Exception) {
            // Nothing else to release.
        }
    }
}

/**
 * Reads `PRAGMA user_version` of the database file at [path], optionally checking its
 * integrity first. Returns null when the file cannot be read or is damaged.
 */
internal fun readDatabaseVersion(path: String, checkIntegrity: Boolean = false): Long? {
    val connection = try {
        BundledSQLiteDriver().open(path)
    } catch (_: Exception) {
        return null
    }
    try {
        if (checkIntegrity) {
            val check = connection.prepare("PRAGMA integrity_check")
            try {
                if (!check.step() || check.getText(0) != "ok") return null
                if (check.step()) return null
            } finally {
                check.close()
            }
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

/** Size of the SQLite header prefix that holds the file format and `user_version`. */
private const val SQLITE_HEADER_VERSION_END = 64
private const val SQLITE_USER_VERSION_OFFSET = 60
private val SQLITE_HEADER_MAGIC = "SQLite format 3\u0000".encodeToByteArray()

/** Reads `PRAGMA user_version` of [header] from the SQLite file header, or null. */
private fun userVersionFromHeader(header: ByteArray): Long? {
    if (header.size < SQLITE_HEADER_VERSION_END) return null
    if (SQLITE_HEADER_MAGIC.indices.any { index -> header[index] != SQLITE_HEADER_MAGIC[index] }) {
        return null
    }
    var value = 0L
    for (offset in SQLITE_USER_VERSION_OFFSET until SQLITE_USER_VERSION_OFFSET + 4) {
        value = (value shl 8) or (header[offset].toLong() and 0xFF)
    }
    return value
}

private val MIGRATION_COPY_NAME = Regex("^bybb-before-v(\\d+)\\.db$")

/**
 * Copies the database file and its `-wal` next to it as `bybb-before-v<new version>.db`
 * before Room migrates it. The version is read from the SQLite file header first, so an
 * up-to-date database is not copied and SQLite is not opened. When the version is lower
 * and a `-wal` exists, the version is read from a probe copy, so opening SQLite never
 * checkpoints the live `-wal`. When the header version is known and lower but the probe
 * cannot be read, the header version is used and the copy is still made; when no version
 * can be learned at all, the open stops with an error instead of letting Room migrate
 * without a copy. The copy is written under a temporary name and renamed only after
 * both files are copied. A failure leaves the old copy untouched and throws, so the
 * database is not opened or migrated. After the new copy is in place, copies of older
 * versions are deleted.
 */
internal fun copyDatabaseBeforeMigration(
    path: String,
    files: BackupFiles,
    targetVersion: Int = DATABASE_VERSION,
) {
    if (!files.exists(path)) return
    val headerVersion = files.readHead(path, SQLITE_HEADER_VERSION_END)
        ?.let { header -> userVersionFromHeader(header) }
    if (headerVersion != null && headerVersion >= targetVersion.toLong()) return
    val directory = path.substringBeforeLast('/', "")
    val fileName = "bybb-before-v$targetVersion.db"
    val target = if (directory.isEmpty()) fileName else "$directory/$fileName"
    val temp = "$target.tmp"
    val walPath = "$path-wal"
    val hasWal = files.exists(walPath)
    val version = if (hasWal) {
        // Read the version from a copy, so opening SQLite never checkpoints the live -wal.
        val probe = "$target.probe"
        try {
            files.delete(probe)
            files.copy(path, probe)
            files.copy(walPath, "$probe-wal")
            readDatabaseVersion(probe)
        } catch (error: Exception) {
            runCatching { files.delete(probe) }
            throw IllegalStateException(
                "Could not copy the database before migration to $target: ${error.message}",
                error,
            )
        } finally {
            runCatching { files.delete(probe) }
        }
    } else {
        headerVersion ?: readDatabaseVersion(path)
    }
    val effectiveVersion = version ?: headerVersion ?: throw IllegalStateException(
        "Could not read the database version before migration to $target",
    )
    if (effectiveVersion >= targetVersion.toLong()) return
    try {
        files.delete(temp)
        files.copy(path, temp)
        if (hasWal) files.copy(walPath, "$temp-wal")
    } catch (error: Exception) {
        runCatching { files.delete(temp) }
        throw IllegalStateException(
            "Could not copy the database before migration to $target: ${error.message}",
            error,
        )
    }
    try {
        if (hasWal) {
            files.move("$temp-wal", "$target-wal")
        } else {
            files.delete("$target-wal")
        }
        files.delete("$target-shm")
        files.move(temp, target)
        runCatching { files.delete(temp) }
    } catch (error: Exception) {
        runCatching { files.delete(temp) }
        runCatching { files.delete("$temp-wal") }
        throw IllegalStateException(
            "Could not copy the database before migration to $target: ${error.message}",
            error,
        )
    }
    try {
        deleteOlderCopies(files, targetVersion)
    } catch (_: Exception) {
        // Deleting old copies must not stop the opening; cleanUpDatabaseCopies
        // tries again after the database is open.
    }
}

/** Deletes `bybb-before-v<old>.db` copies and sidecars of versions older than [newestVersion]. */
internal fun deleteOlderCopies(files: BackupFiles, newestVersion: Int) {
    val older = files.list().filter { path ->
        val version = migrationCopyVersion(path) ?: return@filter false
        version < newestVersion
    }
    for (path in older) files.delete(path)
}

/** The version of a `bybb-before-v<N>.db` file path, or null for any other file. */
internal fun migrationCopyVersion(path: String): Int? {
    val name = path.substringAfterLast('/')
    return MIGRATION_COPY_NAME.find(name)?.groupValues?.get(1)?.toIntOrNull()
}

/** True when [path] is a `bybb-before-v<N>.db` copy file. */
internal fun isMigrationCopy(path: String): Boolean = migrationCopyVersion(path) != null
