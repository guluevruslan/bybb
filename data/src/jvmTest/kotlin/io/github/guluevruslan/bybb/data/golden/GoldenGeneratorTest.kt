package io.github.guluevruslan.bybb.data.golden

import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.backup.BackupFormat
import io.github.guluevruslan.bybb.data.backup.BackupRepository
import io.github.guluevruslan.bybb.data.backup.JcaBackupCrypto
import io.github.guluevruslan.bybb.data.backup.JcaBackupFiles
import io.github.guluevruslan.bybb.data.databaseTest
import io.github.guluevruslan.bybb.data.openDatabaseFile
import io.github.guluevruslan.bybb.data.openSnapshotFile
import kotlinx.coroutines.Dispatchers
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Writes the golden files of versions 1 to 3. Runs only with the Gradle property
 * `-PwriteGolden=true`; in a normal build it does nothing. An existing file is never overwritten.
 */
class GoldenGeneratorTest {
    private val goldenRoot = File(
        System.getProperty("bybb.goldenDir") ?: "src/jvmTest/resources/golden",
    )
    private val writeGolden = System.getProperty("bybb.writeGolden") == "true"

    @Test
    fun generatesGoldenV1OnlyWithProperty() = databaseTest {
        if (!writeGolden) return@databaseTest
        generate("v1", GoldenData::insertGolden)
    }

    @Test
    fun generatesGoldenV2OnlyWithProperty() = databaseTest {
        if (!writeGolden) return@databaseTest
        generate("v2", GoldenData::insertGoldenV2)
    }

    @Test
    fun generatesGoldenV3OnlyWithProperty() = databaseTest {
        if (!writeGolden) return@databaseTest
        generate("v3", GoldenData::insertGoldenV3)
    }

    private suspend fun generate(
        version: String,
        populate: suspend (BybbDatabase) -> Unit,
    ) {
        val dispatcher = Dispatchers.IO
        val dir = File(goldenRoot, version)
        assertTrue(dir.exists() || dir.mkdirs(), "Cannot create ${dir.path}")
        val temp = Files.createTempDirectory("bybb-golden-gen").toFile()
        try {
            val databaseFile = File(dir, "database.db")
            val sourcePath = File(temp, "database.db")
            if (databaseFile.isFile) {
                databaseFile.copyTo(sourcePath, overwrite = true)
            } else {
                createGoldenDatabase(sourcePath, populate)
                writeIfAbsent(databaseFile, readDatabaseBytes(sourcePath))
            }
            val db = openDatabaseFile(sourcePath.absolutePath)
            try {
                val violations = foreignKeyViolations(db)
                assertTrue(violations.isEmpty(), "Golden data breaks foreign keys: $violations")
                val rows = dumpDatabase(db)
                val emptyTables = rows.filterValues { it.isEmpty() }.keys
                assertTrue(emptyTables.isEmpty(), "Golden data has no rows for tables: $emptyTables")
                val expectedFile = File(dir, "expected.json")
                if (!expectedFile.exists()) {
                    writeTextIfAbsent(expectedFile, Json.pretty(rows))
                }

                val repository = BackupRepository(
                    database = db,
                    crypto = JcaBackupCrypto(),
                    files = JcaBackupFiles(File(temp, "backup-files")),
                    now = { GoldenData.CREATED_AT },
                    openSnapshot = ::openSnapshotFile,
                    iterations = BackupFormat.DEFAULT_ITERATIONS,
                    dispatcher = dispatcher,
                )
                val plainFile = File(dir, "backup-plain.bybb")
                if (!plainFile.exists()) {
                    writeIfAbsent(plainFile, repository.create(null))
                }
                val passwordFile = File(dir, "backup-password.bybb")
                if (!passwordFile.exists()) {
                    writeIfAbsent(passwordFile, repository.create(GoldenData.PASSWORD))
                }
            } finally {
                db.close()
            }
        } finally {
            temp.deleteRecursively()
        }
    }

    private suspend fun createGoldenDatabase(
        path: File,
        populate: suspend (BybbDatabase) -> Unit,
    ) {
        assertFalse(path.exists(), "The golden database must start empty")
        val db = openDatabaseFile(path.absolutePath)
        try {
            populate(db)
        } finally {
            db.close()
        }
    }

    private fun readDatabaseBytes(path: File): ByteArray {
        for (suffix in listOf("-journal", "-wal")) {
            val side = File(path.path + suffix)
            assertFalse(side.isFile && side.length() > 0, "Open sidecar file ${side.path}")
        }
        return path.readBytes()
    }

    private fun writeIfAbsent(file: File, bytes: ByteArray) {
        if (file.exists()) return
        file.parentFile?.let { parent -> if (!parent.exists()) parent.mkdirs() }
        file.writeBytes(bytes)
    }

    private fun writeTextIfAbsent(file: File, text: String) {
        if (file.exists()) return
        file.parentFile?.let { parent -> if (!parent.exists()) parent.mkdirs() }
        file.writeText(text, Charsets.UTF_8)
        assertEquals(text, file.readText(Charsets.UTF_8))
    }
}
