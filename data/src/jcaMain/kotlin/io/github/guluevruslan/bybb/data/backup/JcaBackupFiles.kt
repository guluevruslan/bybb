package io.github.guluevruslan.bybb.data.backup

import java.io.File
import java.util.UUID

/** [BackupFiles] in one private folder on the file system. */
class JcaBackupFiles(folder: File) : BackupFiles {
    private val folder = folder.absoluteFile

    init {
        ensureFolder()
    }

    override fun newPath(): String {
        ensureFolder()
        return File(folder, "backup-${UUID.randomUUID()}.db").absolutePath
    }

    override fun read(path: String): ByteArray? {
        val file = File(path)
        return if (file.isFile) file.readBytes() else null
    }

    override fun write(path: String, bytes: ByteArray) {
        val file = File(path)
        file.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
        }
        file.writeBytes(bytes)
    }

    override fun delete(path: String) {
        File(path).delete()
        File("$path-wal").delete()
        File("$path-shm").delete()
        File("$path-journal").delete()
        File("$path.lck").delete()
    }

    override fun list(): List<String> {
        val entries = folder.listFiles() ?: return emptyList()
        return entries.filter { it.isFile }.map { it.absolutePath }
    }

    private fun ensureFolder() {
        if (!folder.exists()) folder.mkdirs()
    }

    companion object {
        /** Empties [folder] at the start of the process; a missing folder is ignored. */
        fun clearFolder(folder: File) {
            folder.listFiles()?.forEach { entry -> entry.deleteRecursively() }
        }
    }
}
