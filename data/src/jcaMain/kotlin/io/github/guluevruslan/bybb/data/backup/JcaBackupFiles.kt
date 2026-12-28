package io.github.guluevruslan.bybb.data.backup

import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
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

    override fun exists(path: String): Boolean = File(path).isFile

    override fun read(path: String): ByteArray? {
        val file = File(path)
        return if (file.isFile) file.readBytes() else null
    }

    override fun readHead(path: String, count: Int): ByteArray? {
        val file = File(path)
        if (!file.isFile) return null
        return file.inputStream().use { input ->
            val buffer = ByteArray(count)
            var total = 0
            while (total < count) {
                val read = input.read(buffer, total, count - total)
                if (read <= 0) break
                total += read
            }
            buffer.copyOf(total)
        }
    }

    override fun write(path: String, bytes: ByteArray) {
        val file = File(path)
        file.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
        }
        file.writeBytes(bytes)
    }

    override fun copy(from: String, to: String) {
        val source = File(from)
        if (!source.isFile) throw IOException("Source file does not exist: $from")
        val target = File(to)
        target.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
        }
        source.inputStream().use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }

    override fun move(from: String, to: String) {
        val source = File(from)
        if (!source.isFile) throw IOException("Source file does not exist: $from")
        val target = File(to)
        target.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
        }
        try {
            Files.move(
                source.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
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
