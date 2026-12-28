package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import io.github.guluevruslan.bybb.data.backup.IosBackupFiles

fun openDatabaseFile(path: String): BybbDatabase {
    val directory = path.substringBeforeLast('/', ".")
    copyDatabaseBeforeMigration(path, IosBackupFiles(directory))
    return openSnapshotFile(path)
}

/** Opens a backup snapshot; snapshots do not need a copy before a migration. */
fun openSnapshotFile(path: String): BybbDatabase =
    Room.databaseBuilder<BybbDatabase>(name = path)
        .configured()
        .build()
