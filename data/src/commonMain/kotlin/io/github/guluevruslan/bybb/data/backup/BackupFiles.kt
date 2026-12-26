package io.github.guluevruslan.bybb.data.backup

/**
 * Temporary files of the backup flow in one private folder. Paths are strings so
 * that the common code stays free of platform file APIs.
 */
interface BackupFiles {
    /** Returns the path of a new file that does not exist yet in the folder. */
    fun newPath(): String

    /** Reads the whole file, or returns null when it does not exist. */
    fun read(path: String): ByteArray?

    /** Writes the whole file, replacing an existing one. */
    fun write(path: String, bytes: ByteArray)

    /** Deletes the file and its SQLite sidecar files; a missing file is ignored. */
    fun delete(path: String)

    /** Returns the paths of all files currently in the folder. */
    fun list(): List<String>
}
