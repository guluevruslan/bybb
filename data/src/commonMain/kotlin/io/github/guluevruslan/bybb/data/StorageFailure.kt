package io.github.guluevruslan.bybb.data

import androidx.sqlite.SQLiteException

/** Primary SQLite result codes that mean the storage or the file system failed. */
private const val SQLITE_READONLY = 8
private const val SQLITE_IOERR = 10
private const val SQLITE_FULL = 13
private const val SQLITE_CANTOPEN = 14

private val SQLITE_ERROR_CODE = Regex("Error code:\\s*(\\d+)")

private fun sqliteErrorCode(error: Throwable): Int? =
    SQLITE_ERROR_CODE.find(error.message.orEmpty())?.groupValues?.get(1)?.toIntOrNull()

private fun isSqliteError(error: Throwable): Boolean =
    error is SQLiteException || error::class.simpleName.orEmpty().endsWith("SQLiteException")

/**
 * True when [error] itself is an input/output error of the platform file API:
 * `java.io.IOException` on JVM and Android, the exception of the file API on iOS.
 */
internal expect fun isPlatformInputOutputError(error: Throwable): Boolean

/** True when the message of [error] says that the disk is full. */
private fun hasNoSpaceMessage(error: Throwable): Boolean {
    val message = error.message.orEmpty()
    return message.contains("ENOSPC", ignoreCase = true) ||
        message.contains("No space", ignoreCase = true) ||
        message.contains("disk is full", ignoreCase = true) ||
        message.contains("disk full", ignoreCase = true)
}

/**
 * True when [error] or one of its causes is a storage failure: the disk is full,
 * a file could not be read or written, or SQLite reported an input/output error.
 * Such a failure says nothing about the contents of a database or backup file.
 */
fun isStorageFailure(error: Throwable): Boolean {
    var current: Throwable? = error
    while (current != null) {
        if (isSqliteError(current)) {
            val code = sqliteErrorCode(current)
            if (code == SQLITE_FULL ||
                code == SQLITE_IOERR ||
                code == SQLITE_READONLY ||
                code == SQLITE_CANTOPEN
            ) {
                return true
            }
        }
        if (isPlatformInputOutputError(current)) return true
        if (hasNoSpaceMessage(current)) return true
        current = current.cause
    }
    return false
}

/**
 * True when [error] or one of its causes means there is no space left on the
 * device: SQLite error 13 or a message with ENOSPC, "No space left" or "disk is full".
 */
fun isNoSpaceFailure(error: Throwable): Boolean {
    var current: Throwable? = error
    while (current != null) {
        if (isSqliteError(current) && sqliteErrorCode(current) == SQLITE_FULL) {
            return true
        }
        if (hasNoSpaceMessage(current)) return true
        current = current.cause
    }
    return false
}
