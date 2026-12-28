package io.github.guluevruslan.bybb.data

import android.content.Context
import androidx.room3.Room
import io.github.guluevruslan.bybb.data.backup.JcaBackupFiles

fun openDatabase(context: Context): BybbDatabase =
    openDatabaseFile(context, "bybb.db")

fun openDatabaseFile(context: Context, path: String): BybbDatabase {
    val file = context.getDatabasePath(path)
    val folder = file.parentFile ?: context.filesDir
    copyDatabaseBeforeMigration(file.absolutePath, JcaBackupFiles(folder))
    return openSnapshotFile(context, path)
}

/** Opens a backup snapshot; snapshots do not need a copy before a migration. */
fun openSnapshotFile(context: Context, path: String): BybbDatabase =
    Room.databaseBuilder<BybbDatabase>(context.applicationContext, path)
        .configured()
        .build()
