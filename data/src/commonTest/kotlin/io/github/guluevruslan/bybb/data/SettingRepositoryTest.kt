package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class SettingRepositoryTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    @Test
    fun remindersCheckedAtRoundTrip() = runTest {
        val db = open()
        try {
            val settings = SettingRepository(db)
            assertNull(settings.remindersCheckedAt())

            val at = Instant.parse("2026-12-25T10:15:30.250Z")
            settings.setRemindersCheckedAt(at)
            assertEquals(at, settings.remindersCheckedAt())
            assertEquals(
                at.toEpochMilliseconds().toString(),
                db.settingDao().value("reminders_checked_at"),
            )

            val later = Instant.parse("2026-12-26T00:00:00Z")
            settings.setRemindersCheckedAt(later)
            assertEquals(later, settings.remindersCheckedAt())
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenRemindersCheckedAtIsNull() = runTest {
        val db = open()
        try {
            val settings = SettingRepository(db)
            db.settingDao().put(SettingEntity("reminders_checked_at", "not a number"))
            assertNull(settings.remindersCheckedAt())

            db.settingDao().put(SettingEntity("reminders_checked_at", ""))
            assertNull(settings.remindersCheckedAt())
        } finally {
            db.close()
        }
    }
}
