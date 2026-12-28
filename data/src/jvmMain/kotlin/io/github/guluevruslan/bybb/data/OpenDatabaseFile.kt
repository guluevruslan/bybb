package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import io.github.guluevruslan.bybb.data.backup.BackupFiles
import io.github.guluevruslan.bybb.data.backup.JcaBackupFiles
import java.io.File

fun openDatabaseFile(path: String): BybbDatabase =
    openDatabaseFile(
        path,
        JcaBackupFiles(File(path).absoluteFile.parentFile ?: File(".")),
    )

internal fun openDatabaseFile(path: String, files: BackupFiles): BybbDatabase {
    copyDatabaseBeforeMigration(path, files)
    return openSnapshotFile(path)
}

/** Opens a backup snapshot; snapshots do not need a copy before a migration. */
fun openSnapshotFile(path: String): BybbDatabase =
    Room.databaseBuilder<BybbDatabase>(name = path)
        .configured()
        .build()
