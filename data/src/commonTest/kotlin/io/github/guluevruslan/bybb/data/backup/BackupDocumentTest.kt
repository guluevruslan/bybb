package io.github.guluevruslan.bybb.data.backup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupDocumentTest {
    @Test
    fun magicIsOnlyAcceptedOnTheFirstFourBytes() {
        assertTrue(BackupDocument.hasBackupMagic("BYBB".encodeToByteArray()))
        assertTrue(BackupDocument.hasBackupMagic("BYBB and more".encodeToByteArray()))
        assertFalse(BackupDocument.hasBackupMagic("SQLite format 3".encodeToByteArray()))
        assertFalse(BackupDocument.hasBackupMagic("BYB".encodeToByteArray()))
        assertFalse(BackupDocument.hasBackupMagic("BYBX".encodeToByteArray()))
        assertFalse(BackupDocument.hasBackupMagic(ByteArray(0)))
    }

    @Test
    fun magicIsCaseSensitive() {
        assertFalse(BackupDocument.hasBackupMagic("bybb".encodeToByteArray()))
        assertFalse(BackupDocument.hasBackupMagic("XYBB".encodeToByteArray()))
    }

    @Test
    fun limitIsFiftyMegabytes() {
        assertEquals(50L * 1024L * 1024L, BackupDocument.MAX_PICK_BYTES)
        assertFalse(BackupDocument.isTooBig(0))
        assertFalse(BackupDocument.isTooBig(BackupDocument.MAX_PICK_BYTES))
        assertTrue(BackupDocument.isTooBig(BackupDocument.MAX_PICK_BYTES + 1))
        assertTrue(BackupDocument.isTooBig(200L * 1024L * 1024L))
    }

    @Test
    fun onlyAnEmptyDocumentMayBeDeleted() {
        assertTrue(BackupDocument.mayDelete(0L))
        assertFalse(BackupDocument.mayDelete(1L))
        assertFalse(BackupDocument.mayDelete(1024L))
        assertFalse(BackupDocument.mayDelete(null))
    }
}
