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
import kotlinx.datetime.LocalDate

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

    /** Writes half of the file and then fails, like a disk that becomes full mid-copy. */
    private class MidCopyFailingFiles(
        private val delegate: BackupFiles,
        private val failWrites: Int,
    ) : BackupFiles by delegate {
        var writes = 0

        override fun copy(from: String, to: String) {
            writes++
            if (writes > failWrites) {
                val source = delegate.read(from)
                if (source != null) {
                    val half = source.copyOfRange(0, source.size / 2)
                    delegate.write(to, half)
                }
                throw IOException("No space left on device")
            }
            delegate.copy(from, to)
        }
    }

    /** Makes the probe copies unreadable, so the probe version cannot be read. */
    private inner class ProbeUnreadableFiles(
        private val delegate: BackupFiles,
    ) : BackupFiles by delegate {
        override fun copy(from: String, to: String) {
            if (to.endsWith(".probe")) {
                delegate.write(to, "not a sqlite file".encodeToByteArray())
            } else {
                delegate.copy(from, to)
            }
        }
    }

    @Test
    fun openingVersion1MakesAVersion1CopyNextToIt() = databaseTest {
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
    fun copyIncludesTheWalFile() = databaseTest {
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
    fun copyKeepsTheLeftoverWalUnchanged() = databaseTest {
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
    fun upToDateDatabaseWithLeftoverWalMakesNoCopies() = databaseTest {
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
    fun newAndCurrentDatabasesGetNoCopyAndSnapshotsGetNoCopy() = databaseTest {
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
    fun failedCopyLeavesTheDatabaseAndTheOldCopyUntouched() = databaseTest {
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
    fun successfulCopyReplacesTheOldCopy() = databaseTest {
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

    @Test
    fun noSpaceInTheMiddleOfACopyLeavesTheOldCopyAndCanBeRepeated() = databaseTest {
        val dir = tempDir()
        try {
            val file = copyGoldenV1(dir)
            val original = goldenV1.readBytes()
            val oldCopy = File(dir, "bybb-before-v2.db").apply { writeBytes("old copy".toByteArray()) }
            val failing = MidCopyFailingFiles(JcaBackupFiles(dir), failWrites = 0)
            assertFailsWith<IllegalStateException> {
                openDatabaseFile(file.absolutePath, failing)
            }
            assertEquals(1L, fileUserVersion(file))
            assertContentEquals(original, file.readBytes())
            assertContentEquals("old copy".toByteArray(), oldCopy.readBytes())
            assertFalse(File(dir, "bybb-before-v2.db.tmp").exists())
            assertFalse(File(dir, "bybb-before-v2.db.tmp-wal").exists())

            // The repeated opening copies again and migrates.
            val db = openDatabaseFile(file.absolutePath)
            try {
                assertEquals(2L, userVersion(db))
                assertContentEquals(original, oldCopy.readBytes())
            } finally {
                db.close()
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun migrationThatFailsHalfWayIsRepeatedWithItsCopy() = databaseTest {
        val dir = tempDir()
        try {
            val file = copyGoldenV1(dir)
            // Break the table the migration changes, so the migration fails.
            val connection = BundledSQLiteDriver().open(file.absolutePath)
            try {
                connection.exec("PRAGMA foreign_keys = OFF")
                connection.exec("DROP TABLE intake_item")
            } finally {
                connection.close()
            }
            val broken = file.readBytes()
            assertFailsWith<Exception> {
                val db = openDatabaseFile(file.absolutePath)
                try {
                    userVersion(db)
                } finally {
                    db.close()
                }
            }
            assertTrue(File(dir, "bybb-before-v2.db").isFile, "The copy before migration was not made")
            assertContentEquals(broken, File(dir, "bybb-before-v2.db").readBytes())
            assertEquals(1L, fileUserVersion(file))

            // The original database is repaired (new copy from golden), and opening repeats the migration.
            goldenV1.copyTo(file, overwrite = true)
            val db = openDatabaseFile(file.absolutePath)
            try {
                assertEquals(2L, userVersion(db))
            } finally {
                db.close()
            }
            assertContentEquals(goldenV1.readBytes(), File(dir, "bybb-before-v2.db").readBytes())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun probeVersionUnreadableFallsBackToHeaderVersionAndCopies() {
        val dir = tempDir()
        try {
            val file = copyGoldenV1(dir)
            val original = goldenV1.readBytes()
            File("${file.absolutePath}-wal").writeBytes("garbage wal".encodeToByteArray())
            val files = ProbeUnreadableFiles(JcaBackupFiles(dir))
            copyDatabaseBeforeMigration(file.absolutePath, files)
            val copy = File(dir, "bybb-before-v2.db")
            assertTrue(copy.isFile, "The header version was lower and the copy must still be made")
            assertContentEquals(original, copy.readBytes())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun unknownHeaderAndUnreadableProbeThrowsWithoutCopy() {
        val dir = tempDir()
        try {
            val file = File(dir, "database.db").apply {
                writeBytes(ByteArray(128) { 0x11 })
            }
            File("${file.absolutePath}-wal").writeBytes("garbage wal".encodeToByteArray())
            val files = ProbeUnreadableFiles(JcaBackupFiles(dir))
            assertFailsWith<IllegalStateException> {
                copyDatabaseBeforeMigration(file.absolutePath, files)
            }
            assertFalse(File(dir, "bybb-before-v2.db").exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    /** Fails to delete an old copy once, like a busy file, then works again. */
    private class FailingOldCopyDeleteOnce(
        private val delegate: BackupFiles,
        private val failingVersion: Int,
    ) : BackupFiles by delegate {
        private var fail = true

        override fun delete(path: String) {
            if (fail && migrationCopyVersion(path) == failingVersion) {
                fail = false
                throw IOException("Cannot delete $path")
            }
            delegate.delete(path)
        }
    }

    @Test
    fun failureToDeleteAnOldCopyDoesNotStopTheOpeningAndCleanupTriesAgain() = databaseTest {
        val dir = tempDir()
        try {
            val file = copyGoldenV1(dir)
            val oldCopy = File(dir, "bybb-before-v1.db")
            oldCopy.writeBytes("old copy".encodeToByteArray())
            val files = FailingOldCopyDeleteOnce(JcaBackupFiles(dir), failingVersion = 1)

            copyDatabaseBeforeMigration(file.absolutePath, files, targetVersion = 2)

            assertTrue(File(dir, "bybb-before-v2.db").isFile)
            assertTrue(oldCopy.isFile, "The failed delete left the old copy")
            val db = openDatabaseFile(file.absolutePath)
            try {
                cleanUpDatabaseCopies(
                    database = db,
                    path = file.absolutePath,
                    files = JcaBackupFiles(dir),
                    today = LocalDate(2026, 1, 1),
                )
            } finally {
                db.close()
            }
            assertFalse(oldCopy.exists(), "The old copy was not deleted after the opening")
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun olderCopiesAreDeletedAsSoonAsANewerCopyExists() {
        val dir = tempDir()
        try {
            val file = copyGoldenV1(dir)
            File(dir, "bybb-before-v1.db").writeBytes("old v1".encodeToByteArray())
            File(dir, "bybb-before-v1.db-wal").writeBytes("old v1 wal".encodeToByteArray())
            File(dir, "bybb-before-v2.db").writeBytes("old v2".encodeToByteArray())
            copyDatabaseBeforeMigration(file.absolutePath, JcaBackupFiles(dir), targetVersion = 3)
            assertTrue(File(dir, "bybb-before-v3.db").isFile)
            assertFalse(File(dir, "bybb-before-v1.db").exists())
            assertFalse(File(dir, "bybb-before-v1.db-wal").exists())
            assertFalse(File(dir, "bybb-before-v2.db").exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun copyIsDeletedAfterSevenDifferentDays() = databaseTest {
        val dir = tempDir()
        try {
            val files = JcaBackupFiles(dir)
            val databaseFile = File(dir, "bybb.db")
            val db = openDatabaseFile(databaseFile.absolutePath)
            try {
                File(dir, "bybb-before-v2.db").writeBytes("copy".encodeToByteArray())
                File(dir, "bybb-before-v2.db-wal").writeBytes("wal".encodeToByteArray())
                File(dir, "bybb-before-v1.db").writeBytes("older".encodeToByteArray())
                val day = LocalDate(2026, 1, 1)
                for (offset in 0 until 6) {
                    val date = LocalDate.fromEpochDays(day.toEpochDays() + offset)
                    cleanUpDatabaseCopies(
                        database = db,
                        path = databaseFile.absolutePath,
                        files = files,
                        today = date,
                    )
                    // Same day again does not count twice.
                    cleanUpDatabaseCopies(
                        database = db,
                        path = databaseFile.absolutePath,
                        files = files,
                        today = date,
                    )
                    assertTrue(File(dir, "bybb-before-v2.db").isFile, "Deleted too early on day $offset")
                    assertFalse(File(dir, "bybb-before-v1.db").exists(), "Older copy stayed")
                }
                cleanUpDatabaseCopies(
                    database = db,
                    path = databaseFile.absolutePath,
                    files = files,
                    today = LocalDate.fromEpochDays(day.toEpochDays() + 6),
                )
                assertFalse(File(dir, "bybb-before-v2.db").exists())
                assertFalse(File(dir, "bybb-before-v2.db-wal").exists())
                assertTrue(db.deviceSettingDao().value(SettingKeys.MIGRATION_COPY_DAYS) == null)
            } finally {
                db.close()
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun configuredSetsWalJournalMode() = databaseTest {
        val dir = tempDir()
        try {
            val file = File(dir, "database.db")
            val db = openDatabaseFile(file.absolutePath)
            try {
                db.settingDao().put(SettingEntity("wal_test", "1"))
                val connection = BundledSQLiteDriver().open(file.absolutePath)
                try {
                    val statement = connection.prepare("PRAGMA journal_mode")
                    try {
                        assertTrue(statement.step())
                        assertEquals("wal", statement.getText(0).lowercase())
                    } finally {
                        statement.close()
                    }
                } finally {
                    connection.close()
                }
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
