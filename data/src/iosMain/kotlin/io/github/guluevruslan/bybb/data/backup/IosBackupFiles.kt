package io.github.guluevruslan.bybb.data.backup

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.pointed
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import platform.posix.SEEK_END
import platform.posix.access
import platform.posix.closedir
import platform.posix.fclose
import platform.posix.ferror
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell
import platform.posix.fwrite
import platform.posix.opendir
import platform.posix.readdir
import platform.posix.rename
import platform.posix.unlink
import kotlin.random.Random

/** A file operation of [IosBackupFiles] failed. */
class IosFileException(message: String) : Exception(message)

/** [BackupFiles] on iOS using the POSIX file API. */
@OptIn(ExperimentalForeignApi::class)
class IosBackupFiles(private val folder: String) : BackupFiles {
    override fun newPath(): String =
        "$folder/backup-${Random.nextLong().toULong().toString(16)}.db"

    override fun exists(path: String): Boolean = access(path, 0) == 0

    /** The size of the file in bytes, or null when it cannot be read. */
    fun size(path: String): Long? {
        val file = fopen(path, "rb") ?: return null
        try {
            if (fseek(file, 0, SEEK_END) != 0) return null
            return ftell(file).takeIf { it >= 0 }
        } finally {
            fclose(file)
        }
    }

    override fun read(path: String): ByteArray? {
        val size = size(path) ?: return null
        if (size > Int.MAX_VALUE) throw IosFileException("Too big: $path")
        val bytes = readHead(path, size.toInt()) ?: return null
        // A shorter result would look like a damaged database or backup.
        if (bytes.size.toLong() != size) throw IosFileException("Cannot read $path")
        return bytes
    }

    override fun readHead(path: String, count: Int): ByteArray? {
        val file = fopen(path, "rb") ?: return null
        var failed: Throwable? = null
        try {
            val buffer = ByteArray(count)
            if (count == 0) return buffer
            val read = buffer.usePinned { pinned ->
                fread(pinned.addressOf(0), 1UL, count.toULong(), file)
            }.toInt()
            if (read < 0 || ferror(file) != 0) throw IosFileException("Cannot read $path")
            return buffer.copyOf(read)
        } catch (error: Throwable) {
            failed = error
            throw error
        } finally {
            val closed = fclose(file)
            if (failed == null && closed != 0) throw IosFileException("Cannot read $path")
        }
    }

    override fun write(path: String, bytes: ByteArray) {
        val file = fopen(path, "wb") ?: throw IosFileException("Cannot write $path")
        var failed: Throwable? = null
        try {
            var offset = 0
            while (offset < bytes.size) {
                val written = bytes.usePinned { pinned ->
                    fwrite(
                        pinned.addressOf(offset),
                        1UL,
                        (bytes.size - offset).toULong(),
                        file,
                    )
                }.toInt()
                if (written <= 0) throw IosFileException("Cannot write $path")
                offset += written
            }
        } catch (error: Throwable) {
            failed = error
            throw error
        } finally {
            val closed = fclose(file)
            if (failed == null && closed != 0) throw IosFileException("Cannot write $path")
        }
    }

    override fun copy(from: String, to: String) {
        val input = fopen(from, "rb") ?: throw IosFileException("Cannot read $from")
        var inputFailed: Throwable? = null
        try {
            val output = fopen(to, "wb") ?: throw IosFileException("Cannot write $to")
            var outputFailed: Throwable? = null
            try {
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val count = buffer.usePinned { pinned ->
                        fread(pinned.addressOf(0), 1UL, buffer.size.toULong(), input)
                    }.toInt()
                    if (count <= 0) break
                    var offset = 0
                    while (offset < count) {
                        val written = buffer.usePinned { pinned ->
                            fwrite(
                                pinned.addressOf(offset),
                                1UL,
                                (count - offset).toULong(),
                                output,
                            )
                        }.toInt()
                        if (written <= 0) throw IosFileException("Cannot write $to")
                        offset += written
                    }
                }
                if (ferror(input) != 0) throw IosFileException("Cannot read $from")
            } catch (error: Throwable) {
                outputFailed = error
                throw error
            } finally {
                val closed = fclose(output)
                if (outputFailed == null && closed != 0) {
                    throw IosFileException("Cannot write $to")
                }
            }
        } catch (error: Throwable) {
            inputFailed = error
            throw error
        } finally {
            val closed = fclose(input)
            if (inputFailed == null && closed != 0) throw IosFileException("Cannot read $from")
        }
    }

    override fun move(from: String, to: String) {
        if (rename(from, to) != 0) throw IosFileException("Cannot move $from to $to")
    }

    override fun delete(path: String) {
        unlink(path)
        unlink("$path-wal")
        unlink("$path-shm")
        unlink("$path-journal")
        unlink("$path.lck")
    }

    override fun list(): List<String> {
        val directory = opendir(folder) ?: return emptyList()
        try {
            val result = mutableListOf<String>()
            while (true) {
                val entry = readdir(directory) ?: break
                val name = entry.pointed.d_name.toKString()
                if (name != "." && name != "..") result.add("$folder/$name")
            }
            return result
        } finally {
            closedir(directory)
        }
    }

    private companion object {
        const val BUFFER_SIZE = 8192
    }
}
