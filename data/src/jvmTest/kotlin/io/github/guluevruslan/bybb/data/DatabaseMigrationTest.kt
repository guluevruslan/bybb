package io.github.guluevruslan.bybb.data

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.data.backup.BackupFiles
import io.github.guluevruslan.bybb.data.backup.JcaBackupFiles
import io.github.guluevruslan.bybb.data.golden.fileUserVersion
import io.github.guluevruslan.bybb.data.golden.userVersion
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class DatabaseMigrationTest {
    private val goldenV1 = File(
        System.getProperty("bybb.goldenDir") ?: "src/jvmTest/resources/golden",
        "v1/database.db",
    )
    private val goldenV2 = File(
        System.getProperty("bybb.goldenDir") ?: "src/jvmTest/resources/golden",
        "v2/database.db",
    )

    private fun tempDir(): File = Files.createTempDirectory("bybb-migration-test").toFile()

    private fun copyGoldenV1(folder: File): File {
        val file = File(folder, "database.db")
        goldenV1.copyTo(file, overwrite = true)
        return file
    }

    private class FailingCopyFiles(
        private val delegate: BackupFiles,
    ) : BackupFiles by delegate {
        override fun copy(from: String, to: String) {
            throw IOException("No space left on device")
        }
    }

    private class CountingFiles(
        private val delegate: BackupFiles,
    ) : BackupFiles by delegate {
        var copies = 0

        override fun copy(from: String, to: String) {
            copies++
            delegate.copy(from, to)
        }
    }

    @Test
    fun openingVersion1MakesAVersion1CopyNextToIt() = runTest {
        val dir = tempDir()
        try {
            val file = copyGoldenV1(dir)
            val original = goldenV1.readBytes()
            val db = openDatabaseFile(file.absolutePath)
            try {
                assertEquals(2L, userVersion(db))
                val copy = File(dir, "bybb-before-v2.db")
                assertTrue(copy.isFile, "The copy before migration was not made")
                assertContentEquals(original, copy.readBytes())
                assertEquals(1L, fileUserVersion(copy))
                assertFalse(File(dir, "bybb-before-v2.db.tmp").exists())
            } finally {
                db.close()
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun copyIncludesTheWalFile() = runTest {
        val dir = tempDir()
        try {
            val file = copyGoldenV1(dir)
            val original = goldenV1.readBytes()
            val connection = BundledSQLiteDriver().open(file.absolutePath)
            try {
                connection.exec("PRAGMA journal_mode = WAL")
                connection.exec("PRAGMA wal_autocheckpoint = 0")
                connection.exec(
                    "INSERT INTO setting (\"key\", \"value\") VALUES ('migration_test', '1')",
                )
                val wal = File("${file.absolutePath}-wal")
                assertTrue(wal.isFile && wal.length() > 0, "No WAL file was created")
                copyDatabaseBeforeMigration(
                    file.absolutePath,
                    JcaBackupFiles(dir),
                )
                val copy = File(dir, "bybb-before-v2.db")
                val copyWal = File(dir, "bybb-before-v2.db-wal")
                assertContentEquals(original, copy.readBytes())
                assertTrue(copyWal.isFile, "The WAL file was not copied")
                assertContentEquals(wal.readBytes(), copyWal.readBytes())
            } finally {
                connection.close()
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun copyKeepsTheLeftoverWalUnchanged() = runTest {
        val dir = tempDir()
        val leftoverDir = tempDir()
        try {
            val source = copyGoldenV1(dir)
            val connection = BundledSQLiteDriver().open(source.absolutePath)
            try {
                connection.exec("PRAGMA journal_mode = WAL")
                connection.exec("PRAGMA wal_autocheckpoint = 0")
                connection.exec(
                    "INSERT INTO setting (\"key\", \"value\") VALUES ('leftover', '1')",
                )
                val leftover = File(leftoverDir, "database.db")
                source.copyTo(leftover, overwrite = true)
                val leftoverWal = File("${leftover.absolutePath}-wal")
                File("${source.absolutePath}-wal").copyTo(leftoverWal, overwrite = true)
                val databaseBefore = leftover.readBytes()
                val walBefore = leftoverWal.readBytes()
                assertTrue(walBefore.isNotEmpty(), "The leftover WAL is empty")

                copyDatabaseBeforeMigration(
                    leftover.absolutePath,
                    JcaBackupFiles(leftoverDir),
                )

                assertContentEquals(databaseBefore, leftover.readBytes())
                assertContentEquals(walBefore, leftoverWal.readBytes())
                val copy = File(leftoverDir, "bybb-before-v2.db")
                val copyWal = File(leftoverDir, "bybb-before-v2.db-wal")
                assertContentEquals(databaseBefore, copy.readBytes())
                assertTrue(copyWal.isFile, "The leftover WAL was not copied")
                assertContentEquals(walBefore, copyWal.readBytes())
                val leftovers = leftoverDir.listFiles()?.map { it.name }.orEmpty()
                assertTrue(
                    leftovers.none { name ->
                        name.endsWith(".probe") ||
                            name.endsWith(".probe-wal") ||
                            name.endsWith(".tmp") ||
                            name.endsWith(".tmp-wal")
                    },
                    "Temporary files were left: $leftovers",
                )

                val copyDb = BundledSQLiteDriver().open(copy.absolutePath)
                try {
                    val versionStatement = copyDb.prepare("PRAGMA user_version")
                    val copyVersion = try {
                        if (versionStatement.step()) versionStatement.getLong(0) else null
                    } finally {
                        versionStatement.close()
                    }
                    assertEquals(1L, copyVersion)
                    val statement = copyDb.prepare(
                        "SELECT \"value\" FROM setting WHERE \"key\" = 'leftover'",
                    )
                    try {
                        assertTrue(statement.step(), "The row from the leftover WAL is missing")
                        assertEquals("1", statement.getText(0))
                    } finally {
                        statement.close()
                    }
                } finally {
                    copyDb.close()
                }
            } finally {
                connection.close()
            }
        } finally {
            dir.deleteRecursively()
            leftoverDir.deleteRecursively()
        }
    }

    @Test
    fun upToDateDatabaseWithLeftoverWalMakesNoCopies() = runTest {
        val dir = tempDir()
        val copyDir = tempDir()
        try {
            val file = File(dir, "database.db")
            goldenV2.copyTo(file, overwrite = true)
            val connection = BundledSQLiteDriver().open(file.absolutePath)
            try {
                connection.exec("PRAGMA journal_mode = WAL")
                connection.exec("PRAGMA wal_autocheckpoint = 0")
                connection.exec(
                    "INSERT INTO setting (\"key\", \"value\") VALUES ('wal_only', '1')",
                )
                val wal = File("${file.absolutePath}-wal")
                assertTrue(wal.isFile && wal.length() > 0, "No WAL file was created")
                val copyFile = File(copyDir, "database.db")
                file.copyTo(copyFile, overwrite = true)
                wal.copyTo(File("${copyFile.absolutePath}-wal"), overwrite = true)
            } finally {
                connection.close()
            }

            val counting = CountingFiles(JcaBackupFiles(copyDir))
            copyDatabaseBeforeMigration(File(copyDir, "database.db").absolutePath, counting)
            assertEquals(0, counting.copies)
            assertFalse(File(copyDir, "bybb-before-v2.db").exists())
        } finally {
            dir.deleteRecursively()
            copyDir.deleteRecursively()
        }
    }

    @Test
    fun newAndCurrentDatabasesGetNoCopyAndSnapshotsGetNoCopy() = runTest {
        val dir = tempDir()
        try {
            val fresh = File(dir, "fresh.db")
            val db = openDatabaseFile(fresh.absolutePath)
            db.close()
            assertFalse(File(dir, "bybb-before-v2.db").exists())
            val reopened = openDatabaseFile(fresh.absolutePath)
            reopened.close()
            assertFalse(File(dir, "bybb-before-v2.db").exists())

            val snapshot = copyGoldenV1(dir)
            val snapshotDb = openSnapshotFile(snapshot.absolutePath)
            try {
                assertEquals(2L, userVersion(snapshotDb))
                assertFalse(File(dir, "bybb-before-v2.db").exists())
            } finally {
                snapshotDb.close()
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun failedCopyLeavesTheDatabaseAndTheOldCopyUntouched() = runTest {
        val dir = tempDir()
        try {
            val file = copyGoldenV1(dir)
            val original = goldenV1.readBytes()
            val oldCopy = File(dir, "bybb-before-v2.db").apply { writeBytes("old copy".toByteArray()) }
            val failing = FailingCopyFiles(JcaBackupFiles(dir))
            assertFailsWith<IllegalStateException> {
                openDatabaseFile(file.absolutePath, failing)
            }
            assertEquals(1L, fileUserVersion(file))
            assertContentEquals(original, file.readBytes())
            assertContentEquals("old copy".toByteArray(), oldCopy.readBytes())
            assertFalse(File(dir, "bybb-before-v2.db.tmp").exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun successfulCopyReplacesTheOldCopy() = runTest {
        val dir = tempDir()
        try {
            val file = copyGoldenV1(dir)
            val original = goldenV1.readBytes()
            val oldCopy = File(dir, "bybb-before-v2.db").apply { writeBytes("old copy".toByteArray()) }
            val db = openDatabaseFile(file.absolutePath)
            try {
                assertContentEquals(original, oldCopy.readBytes())
                assertEquals(1L, fileUserVersion(oldCopy))
            } finally {
                db.close()
            }
        } finally {
            dir.deleteRecursively()
        }
    }
}

private fun androidx.sqlite.SQLiteConnection.exec(sql: String) {
    val statement = prepare(sql)
    try {
        statement.step()
    } finally {
        statement.close()
    }
}
