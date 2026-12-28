package io.github.guluevruslan.bybb.data

/**
 * Opens a database with [open] and runs [block] on it. When [block] fails, the
 * database is closed before the error is rethrown, so a retry does not keep the
 * failed connections and their locks on the file.
 */
suspend fun <T> withOpenedDatabase(
    open: () -> BybbDatabase,
    block: suspend (BybbDatabase) -> T,
): T {
    val database = open()
    try {
        return block(database)
    } catch (error: Throwable) {
        try {
            database.close()
        } catch (_: Throwable) {
            // The original failure is more important.
        }
        throw error
    }
}
