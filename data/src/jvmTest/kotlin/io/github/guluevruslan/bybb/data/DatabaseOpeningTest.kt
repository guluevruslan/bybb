package io.github.guluevruslan.bybb.data

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DatabaseOpeningTest {
    @Test
    fun failedOpeningClosesTheDatabaseAndReopeningWorks() = databaseTest {
        val dir = Files.createTempDirectory("bybb-opening-test").toFile()
        try {
            val path = File(dir, "bybb.db").absolutePath
            var failed: BybbDatabase? = null
            assertFailsWith<IllegalStateException> {
                withOpenedDatabase(
                    open = { openDatabaseFile(path).also { failed = it } },
                ) { database ->
                    database.settingDao().put(SettingEntity("k", "written before failure"))
                    error("half-way")
                }
            }
            val failedDatabase = failed ?: error("The database was not opened")
            assertFailsWith<Exception> {
                failedDatabase.settingDao().value("k")
            }

            val reopened = withOpenedDatabase(open = { openDatabaseFile(path) }) { database ->
                try {
                    database.settingDao().value("k")
                } finally {
                    database.close()
                }
            }
            assertEquals("written before failure", reopened)
        } finally {
            dir.deleteRecursively()
        }
    }
}
