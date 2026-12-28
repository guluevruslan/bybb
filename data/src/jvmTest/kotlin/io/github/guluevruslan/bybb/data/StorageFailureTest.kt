package io.github.guluevruslan.bybb.data

import java.io.FileNotFoundException
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StorageFailureTest {
    private val fullDisk = FileNotFoundException(
        "/data/backup.db: open failed: ENOSPC (No space left on device)",
    )

    @Test
    fun fullDiskFileNotFoundIsStorageAndNoSpace() {
        assertTrue(isStorageFailure(fullDisk))
        assertTrue(isNoSpaceFailure(fullDisk))
    }

    @Test
    fun wrappedFullDiskIsStorageAndNoSpace() {
        val wrapped = IllegalStateException("Could not write the backup", fullDisk)
        assertTrue(isStorageFailure(wrapped))
        assertTrue(isNoSpaceFailure(wrapped))
    }

    @Test
    fun noSpaceMessageOfAnyThrowableInTheChainCounts() {
        val errno = RuntimeException("open failed: ENOSPC (No space left on device)")
        val wrapped = IllegalStateException("Could not copy the database", errno)
        assertTrue(isNoSpaceFailure(wrapped))
        assertTrue(isStorageFailure(wrapped))
    }

    @Test
    fun diskFullMessageOfAnyThrowableInTheChainCounts() {
        val wrapped = RuntimeException("outer", IllegalStateException("The disk is full"))
        assertTrue(isNoSpaceFailure(wrapped))
    }

    @Test
    fun plainIoExceptionIsStorageButNotNoSpace() {
        val error = IOException("Broken pipe")
        assertTrue(isStorageFailure(error))
        assertFalse(isNoSpaceFailure(error))
    }

    @Test
    fun otherFailuresAreNeitherStorageNorNoSpace() {
        val error = IllegalStateException("Migration did not find the table")
        assertFalse(isStorageFailure(error))
        assertFalse(isNoSpaceFailure(error))
    }
}
