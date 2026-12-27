package io.github.guluevruslan.bybb.data.backup

/**
 * Decisions of the backup file picker and writer that depend only on sizes and
 * first bytes. Pure Kotlin, so it is covered by JVM unit tests.
 */
object BackupDocument {
    /** Largest backup document the picker reads into memory. */
    const val MAX_PICK_BYTES: Long = 50L * 1024L * 1024L

    /** Number of first bytes checked for the backup magic `BYBB`. */
    const val MAGIC_SIZE: Int = 4

    /** True when [prefix] starts with the backup magic `BYBB`. */
    fun hasBackupMagic(prefix: ByteArray): Boolean =
        prefix.size >= MAGIC_SIZE &&
            prefix[0] == 'B'.code.toByte() &&
            prefix[1] == 'Y'.code.toByte() &&
            prefix[2] == 'B'.code.toByte() &&
            prefix[3] == 'B'.code.toByte()

    /** True when a document of [size] bytes is over the picker limit. */
    fun isTooBig(size: Long): Boolean = size > MAX_PICK_BYTES

    /**
     * True when a document may be deleted after a failed write or a lost result:
     * only a document whose size before our write is known to be zero. Any other
     * size, including an unknown one, must be kept.
     */
    fun mayDelete(size: Long?): Boolean = size == 0L
}
