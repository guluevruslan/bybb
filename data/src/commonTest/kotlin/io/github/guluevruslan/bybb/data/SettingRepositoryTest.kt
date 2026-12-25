package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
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

    @Test
    fun emptyTableReadsDefaults() = runTest {
        val db = open()
        try {
            val settings = SettingRepository(db)
            assertEquals(AppSettings(), settings.settings.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun savingValuesPersistsEachKeyAndUpdatesTheFlow() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            val collected = collectInBackground(repository.settings)
            try {
                assertEquals(AppSettings(), collected.channel.receive())

                repository.setRestSeconds(120)
                assertEquals(
                    AppSettings(restSeconds = 120),
                    collected.channel.receive(),
                )
                assertEquals("120", db.settingDao().value("rest_seconds"))

                repository.setExtendSeconds(15)
                repository.setWeightStepGrams(3000)
                repository.setPrepSeconds(12)
                repository.setTheme(ThemeChoice.DARK)
                repository.setLanguage(LanguageChoice.RU)
                val expected = AppSettings(
                    restSeconds = 120,
                    extendSeconds = 15,
                    weightStepGrams = 3000,
                    prepSeconds = 12,
                    theme = ThemeChoice.DARK,
                    language = LanguageChoice.RU,
                )
                assertEquals(expected, repository.settings.first())
                assertEquals("15", db.settingDao().value("extend_seconds"))
                assertEquals("3000", db.settingDao().value("weight_step_grams"))
                assertEquals("12", db.settingDao().value("prep_seconds"))
                assertEquals("DARK", db.settingDao().value("theme"))
                assertEquals("RU", db.settingDao().value("language"))
            } finally {
                collected.stop()
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenAndOutOfRangeValuesReadAsDefaults() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            val dao = db.settingDao()
            dao.put(SettingEntity("rest_seconds", "five"))
            dao.put(SettingEntity("extend_seconds", "0"))
            dao.put(SettingEntity("weight_step_grams", "999999"))
            dao.put(SettingEntity("prep_seconds", "-1"))
            dao.put(SettingEntity("theme", "NEON"))
            dao.put(SettingEntity("language", "de"))
            assertEquals(AppSettings(), repository.settings.first())

            dao.put(SettingEntity("rest_seconds", ""))
            dao.put(SettingEntity("extend_seconds", "301"))
            dao.put(SettingEntity("weight_step_grams", "99"))
            dao.put(SettingEntity("prep_seconds", "61"))
            assertEquals(AppSettings(), repository.settings.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun restZeroAndExactSecondsRoundTrip() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            repository.setRestSeconds(0)
            assertEquals(0, repository.settings.first().restSeconds)
            assertEquals("0", db.settingDao().value("rest_seconds"))

            repository.setRestSeconds(1)
            assertEquals(1, repository.settings.first().restSeconds)

            repository.setRestSeconds(5)
            assertEquals(5, repository.settings.first().restSeconds)

            repository.setRestSeconds(600)
            assertEquals(600, repository.settings.first().restSeconds)

            db.settingDao().put(SettingEntity("rest_seconds", "601"))
            assertEquals(AppSettings.DEFAULT_REST_SECONDS, repository.settings.first().restSeconds)

            db.settingDao().put(SettingEntity("rest_seconds", "-1"))
            assertEquals(AppSettings.DEFAULT_REST_SECONDS, repository.settings.first().restSeconds)
        } finally {
            db.close()
        }
    }

    @Test
    fun settersRejectOutOfRangeNumbers() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            assertFailsWith<IllegalArgumentException> { repository.setRestSeconds(-1) }
            assertFailsWith<IllegalArgumentException> { repository.setRestSeconds(601) }
            assertFailsWith<IllegalArgumentException> { repository.setExtendSeconds(0) }
            assertFailsWith<IllegalArgumentException> { repository.setExtendSeconds(301) }
            assertFailsWith<IllegalArgumentException> { repository.setWeightStepGrams(99) }
            assertFailsWith<IllegalArgumentException> { repository.setWeightStepGrams(50_001) }
            assertFailsWith<IllegalArgumentException> { repository.setPrepSeconds(-1) }
            assertFailsWith<IllegalArgumentException> { repository.setPrepSeconds(61) }
            assertEquals(AppSettings(), repository.settings.first())
        } finally {
            db.close()
        }
    }
}
