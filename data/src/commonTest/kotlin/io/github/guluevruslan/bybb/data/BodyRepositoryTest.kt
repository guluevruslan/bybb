package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class BodyRepositoryTest {
    private val today = LocalDate(2026, 6, 15)
    private val day1 = LocalDate(2026, 6, 10)
    private val day2 = LocalDate(2026, 6, 12)

    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun openFile(path: String): BybbDatabase =
        Room.databaseBuilder<BybbDatabase>(name = path)
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun repository(db: BybbDatabase): BodyRepository =
        BodyRepository(db, today = { today })

    @Test
    fun saveStoresValuesAndReadsRecords() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            repo.save(day1, mapOf(BodyMetric.WEIGHT to 75_500, BodyMetric.FAT to 220), today)

            assertEquals(
                listOf(
                    BodyRecord(BodyMetric.WEIGHT, day1, 75_500),
                    BodyRecord(BodyMetric.FAT, day1, 220),
                ),
                repo.records.first(),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun saveReplacesSameMetricOnSameDayAndKeepsOtherMetrics() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            repo.save(day1, mapOf(BodyMetric.WEIGHT to 75_500, BodyMetric.FAT to 220), today)
            repo.save(day1, mapOf(BodyMetric.WEIGHT to 75_000), today)

            assertEquals(
                listOf(
                    BodyRecord(BodyMetric.WEIGHT, day1, 75_000),
                    BodyRecord(BodyMetric.FAT, day1, 220),
                ),
                repo.records.first(),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun deleteRemovesOnlyThatMetricOnThatDay() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            repo.save(day1, mapOf(BodyMetric.WEIGHT to 75_500, BodyMetric.FAT to 220), today)
            repo.save(day2, mapOf(BodyMetric.WEIGHT to 74_800), today)

            repo.delete(BodyMetric.WEIGHT, day1)
            assertEquals(
                listOf(
                    BodyRecord(BodyMetric.WEIGHT, day2, 74_800),
                    BodyRecord(BodyMetric.FAT, day1, 220),
                ),
                repo.records.first(),
            )

            repo.delete(BodyMetric.WEIGHT, day2)
            assertEquals(listOf(BodyRecord(BodyMetric.FAT, day1, 220)), repo.records.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun recordsAreNewestDayFirstThenEnumOrder() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            repo.save(
                day1,
                mapOf(
                    BodyMetric.CHEST to 1_000,
                    BodyMetric.WEIGHT to 75_500,
                    BodyMetric.FAT to 220,
                    BodyMetric.WAIST to 850,
                ),
                today,
            )
            repo.save(day2, mapOf(BodyMetric.FAT to 210, BodyMetric.WEIGHT to 75_000), today)

            assertEquals(
                listOf(
                    BodyRecord(BodyMetric.WEIGHT, day2, 75_000),
                    BodyRecord(BodyMetric.FAT, day2, 210),
                    BodyRecord(BodyMetric.WEIGHT, day1, 75_500),
                    BodyRecord(BodyMetric.FAT, day1, 220),
                    BodyRecord(BodyMetric.CHEST, day1, 1_000),
                    BodyRecord(BodyMetric.WAIST, day1, 850),
                ),
                repo.records.first(),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun saveRejectsEmptyOutOfRangeAndFutureValues() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            assertFailsWith<IllegalArgumentException> { repo.save(day1, emptyMap(), today) }
            assertFailsWith<IllegalArgumentException> {
                repo.save(day1, mapOf(BodyMetric.WEIGHT to 19_999), today)
            }
            assertFailsWith<IllegalArgumentException> {
                repo.save(day1, mapOf(BodyMetric.WEIGHT to 400_001), today)
            }
            assertFailsWith<IllegalArgumentException> {
                repo.save(day1, mapOf(BodyMetric.FAT to 19), today)
            }
            assertFailsWith<IllegalArgumentException> {
                repo.save(LocalDate(2026, 6, 16), mapOf(BodyMetric.WEIGHT to 75_000), today)
            }
            assertEquals(emptyList(), repo.records.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun unknownMetricRowIsSkippedWithoutBreakingTheFlow() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            db.bodyDao().insert(
                listOf(
                    BodyRecordEntity(metric = "UNKNOWN", day = day1.toEpochDays().toInt(), value = 123),
                    BodyRecordEntity(metric = BodyMetric.WEIGHT.name, day = day1.toEpochDays().toInt(), value = 75_000),
                ),
            )

            assertEquals(
                listOf(BodyRecord(BodyMetric.WEIGHT, day1, 75_000)),
                repo.records.first(),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun profileRoundTripStoresRawKeys() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            assertEquals(BodyProfile(), repo.profile.first())

            repo.setSex(Sex.MALE)
            repo.setBirthDate(LocalDate(1996, 3, 14))
            repo.setHeight(1780)

            assertEquals(
                BodyProfile(
                    sex = Sex.MALE,
                    birthDate = LocalDate(1996, 3, 14),
                    heightMillimetres = 1780,
                ),
                repo.profile.first(),
            )
            assertEquals("MALE", db.settingDao().value("sex"))
            assertEquals("1996-03-14", db.settingDao().value("birth_date"))
            assertEquals("1780", db.settingDao().value("height_mm"))
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenAndInvalidStoredProfileValuesReadAsNull() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val dao = db.settingDao()
            dao.put(SettingEntity("sex", "ALIEN"))
            dao.put(SettingEntity("birth_date", "not a date"))
            dao.put(SettingEntity("height_mm", "tall"))
            assertEquals(BodyProfile(), repo.profile.first())

            dao.put(SettingEntity("birth_date", "2026-02-30"))
            dao.put(SettingEntity("height_mm", "9999"))
            assertEquals(BodyProfile(), repo.profile.first())

            dao.put(SettingEntity("birth_date", "2026-06-16"))
            assertEquals(BodyProfile(), repo.profile.first())

            dao.put(SettingEntity("sex", "FEMALE"))
            dao.put(SettingEntity("birth_date", "2000-02-29"))
            dao.put(SettingEntity("height_mm", "1650"))
            assertEquals(
                BodyProfile(
                    sex = Sex.FEMALE,
                    birthDate = LocalDate(2000, 2, 29),
                    heightMillimetres = 1650,
                ),
                repo.profile.first(),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun nullProfileSettersDeleteStoredRows() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            repo.setSex(Sex.FEMALE)
            repo.setBirthDate(LocalDate(1996, 3, 14))
            repo.setHeight(1650)

            repo.setSex(null)
            repo.setBirthDate(null)
            repo.setHeight(null)

            assertEquals(BodyProfile(), repo.profile.first())
            assertNull(db.settingDao().value("sex"))
            assertNull(db.settingDao().value("birth_date"))
            assertNull(db.settingDao().value("height_mm"))
        } finally {
            db.close()
        }
    }

    @Test
    fun recordsAndProfileSurviveReopen() = runTest {
        val path = "/tmp/bybb-t76-${Uuid.random()}.db"
        val first = openFile(path)
        try {
            val repo = repository(first)
            repo.save(day1, mapOf(BodyMetric.WEIGHT to 75_500, BodyMetric.FAT to 220), today)
            repo.setSex(Sex.MALE)
            repo.setBirthDate(LocalDate(1996, 3, 14))
            repo.setHeight(1780)

            assertEquals(2, repo.records.first().size)
            assertEquals(BodyProfile(Sex.MALE, LocalDate(1996, 3, 14), 1780), repo.profile.first())
        } finally {
            first.close()
        }

        val second = openFile(path)
        try {
            val repo = repository(second)
            assertEquals(
                listOf(
                    BodyRecord(BodyMetric.WEIGHT, day1, 75_500),
                    BodyRecord(BodyMetric.FAT, day1, 220),
                ),
                repo.records.first(),
            )
            assertEquals(
                BodyProfile(Sex.MALE, LocalDate(1996, 3, 14), 1780),
                repo.profile.first(),
            )
        } finally {
            second.close()
        }
    }
}
