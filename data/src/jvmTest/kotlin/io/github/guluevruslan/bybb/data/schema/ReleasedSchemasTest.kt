package io.github.guluevruslan.bybb.data.schema

import io.github.guluevruslan.bybb.data.DATABASE_VERSION
import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Released schema files are frozen: their SHA-256 must match the committed list. */
class ReleasedSchemasTest {
    private val schemaDir = File(System.getProperty("bybb.schemaDir") ?: "schemas")

    @Test
    fun releasedSchemasMatchTheCommittedHashes() {
        val listFile = File(schemaDir, "released-sha256.txt")
        assertTrue(listFile.isFile, "Missing ${listFile.path}")
        val entries = listFile.readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        assertTrue(entries.isNotEmpty(), "The released schema list is empty")
        for (entry in entries) {
            val parts = entry.split(Regex("\\s+"), limit = 2)
            assertEquals(2, parts.size, "Bad line in released-sha256.txt: $entry")
            val expectedHash = parts[0]
            val relativePath = parts[1]
            val file = File(schemaDir, relativePath)
            assertTrue(file.isFile, "Missing released schema $relativePath")
            val actualHash = sha256(file.readBytes())
            assertEquals(
                expectedHash,
                actualHash,
                "Released schema $relativePath changed: a released schema is never edited, raise the version instead",
            )
        }
    }

    @Test
    fun everySchemaVersionBelowCurrentIsReleased() {
        val listFile = File(schemaDir, "released-sha256.txt")
        assertTrue(listFile.isFile, "Missing ${listFile.path}")
        val released = listFile.readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { line ->
                val relativePath = line.split(Regex("\\s+"), limit = 2).getOrNull(1) ?: return@mapNotNull null
                Regex("BybbDatabase/(\\d+)\\.json$").find(relativePath)
                    ?.groupValues
                    ?.get(1)
                    ?.toInt()
            }
            .toSet()
        for (version in 1 until DATABASE_VERSION) {
            assertTrue(
                version in released,
                "Schema version $version is below $DATABASE_VERSION but is not listed in released-sha256.txt",
            )
        }
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { byte -> ((byte.toInt() and 0xFF).toString(16)).padStart(2, '0') }
}
