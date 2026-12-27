package io.github.guluevruslan.bybb.data.backup

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JcaBackupFilesTest {
    @Test
    fun clearFolderRemovesEverythingInsideAndKeepsTheFolder() {
        val root = Files.createTempDirectory("bybb-backup-clear").toFile()
        try {
            val folder = File(root, "backup")
            folder.mkdirs()
            File(folder, "backup-1.db").writeBytes(byteArrayOf(1, 2, 3))
            val nested = File(folder, "nested")
            nested.mkdirs()
            File(nested, "backup-2.db").writeBytes(byteArrayOf(4))
            val outside = File(root, "keep.txt").apply { writeText("keep") }

            JcaBackupFiles.clearFolder(folder)

            assertTrue(folder.isDirectory)
            assertEquals(0, folder.listFiles()?.size)
            assertTrue(outside.isFile)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun clearFolderIgnoresMissingFolder() {
        val root = Files.createTempDirectory("bybb-backup-missing").toFile()
        try {
            val folder = File(root, "absent")
            JcaBackupFiles.clearFolder(folder)
            assertFalse(folder.exists())
        } finally {
            root.deleteRecursively()
        }
    }
}
