package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.IntakeReminderSettings
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSnooze
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.schedule.WorkoutSnooze
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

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
                db.deviceSettingDao().value("reminders_checked_at"),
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
            db.deviceSettingDao().put(DeviceSettingEntity("reminders_checked_at", "not a number"))
            assertNull(settings.remindersCheckedAt())

            db.deviceSettingDao().put(DeviceSettingEntity("reminders_checked_at", ""))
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
                val expected = AppSettings(
                    restSeconds = 120,
                    extendSeconds = 15,
                    weightStepGrams = 3000,
                    prepSeconds = 12,
                    theme = ThemeChoice.DARK,
                )
                assertEquals(expected, repository.settings.first())
                assertEquals("15", db.settingDao().value("extend_seconds"))
                assertEquals("3000", db.settingDao().value("weight_step_grams"))
                assertEquals("12", db.settingDao().value("prep_seconds"))
                assertEquals("DARK", db.settingDao().value("theme"))
                assertNull(db.settingDao().value("language"))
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

    @Test
    fun weightUnitSettingRoundTripAndBrokenValue() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            assertEquals(WeightUnit.KG, repository.settings.first().weightUnit)

            repository.setWeightUnit(WeightUnit.LB)
            assertEquals(WeightUnit.LB, repository.settings.first().weightUnit)
            assertEquals("LB", db.settingDao().value("weight_unit"))

            db.settingDao().put(SettingEntity("weight_unit", "STONES"))
            assertEquals(WeightUnit.KG, repository.settings.first().weightUnit)
            db.settingDao().put(SettingEntity("weight_unit", ""))
            assertEquals(WeightUnit.KG, repository.settings.first().weightUnit)

            repository.setWeightUnit(WeightUnit.KG)
            assertEquals(WeightUnit.KG, repository.settings.first().weightUnit)
            assertEquals("KG", db.settingDao().value("weight_unit"))
        } finally {
            db.close()
        }
    }

    @Test
    fun intakeRemindersDefaultsAndRoundTrip() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            assertEquals(
                IntakeReminderSettings(on = false, mode = ReminderMode.Once, course = false),
                repository.intakeReminders.first(),
            )

            repository.setIntakeRemindersOn(false)
            repository.setIntakeReminderMode(ReminderMode.Repeat(30))
            repository.setCourseNoticesOn(false)
            assertEquals(
                IntakeReminderSettings(on = false, mode = ReminderMode.Repeat(30), course = false),
                repository.intakeReminders.first(),
            )
            assertEquals("0", db.settingDao().value("intake_reminders"))
            assertEquals("30", db.settingDao().value("intake_reminder_mode"))
            assertEquals("0", db.settingDao().value("intake_course"))

            repository.setIntakeReminderMode(ReminderMode.Once)
            assertEquals("once", db.settingDao().value("intake_reminder_mode"))
            assertEquals(
                IntakeReminderSettings(on = false, mode = ReminderMode.Once, course = false),
                repository.intakeReminders.first(),
            )

            repository.setNotifyIntakes(true)
            repository.setIntakeRemindersOn(true)
            repository.setCourseNoticesOn(true)
            assertEquals(IntakeReminderSettings(), repository.intakeReminders.first())
            assertEquals("1", db.settingDao().value("intake_reminders"))
            assertEquals("1", db.settingDao().value("intake_course"))
        } finally {
            db.close()
        }
    }

    @Test
    fun invalidIntakeReminderValuesReadAsDefaults() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            val dao = db.settingDao()
            val invalidModes = listOf("abc", "", "15.5", "0", "-15", "16", "721", "ONCE")
            for (mode in invalidModes) {
                dao.put(SettingEntity("intake_reminder_mode", mode))
                assertEquals(ReminderMode.Once, repository.intakeReminders.first().mode, "mode '$mode'")
            }
            dao.put(SettingEntity("intake_reminder_mode", "30"))
            assertEquals(ReminderMode.Repeat(30), repository.intakeReminders.first().mode)

            dao.put(SettingEntity("notify_intakes", "1"))
            dao.put(SettingEntity("intake_reminders", "yes"))
            dao.put(SettingEntity("intake_course", "2"))
            assertEquals(IntakeReminderSettings(mode = ReminderMode.Repeat(30)), repository.intakeReminders.first())

            dao.put(SettingEntity("intake_reminders", "0"))
            dao.put(SettingEntity("intake_course", "0"))
            assertEquals(
                IntakeReminderSettings(on = false, mode = ReminderMode.Repeat(30), course = false),
                repository.intakeReminders.first(),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun intakeSnoozesRoundTripAndBrokenLinesIgnored() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            assertEquals(emptyList(), repository.intakeSnoozes())

            val first = IntakeSnooze(
                slot = IntakeSlot(LocalDate(2026, 1, 2), LocalTime(8, 30)),
                until = Instant.parse("2026-01-02T06:45:00Z"),
            )
            val second = IntakeSnooze(
                slot = IntakeSlot(LocalDate(2026, 1, 3), LocalTime(23, 5)),
                until = Instant.parse("2026-01-03T21:15:30.250Z"),
            )
            repository.setIntakeSnoozes(listOf(first, second))
            assertEquals(
                "2026-01-02|08:30|${first.until.toEpochMilliseconds()}\n" +
                    "2026-01-03|23:05|${second.until.toEpochMilliseconds()}",
                db.deviceSettingDao().value("intake_snoozes"),
            )
            assertEquals(listOf(first, second), repository.intakeSnoozes())

            repository.setIntakeSnoozes(emptyList())
            assertEquals(emptyList(), repository.intakeSnoozes())
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenSnoozeLinesAreIgnored() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            val raw = listOf(
                "garbage",
                "2026-01-02|08:30",
                "2026-01-02|08:30|1000|extra",
                "not-a-date|08:00|1000",
                "2026-01-02|25:00|1000",
                "2026-01-02|08:00|abc",
                "2026-01-04|07:05|0",
                "",
            ).joinToString("\n")
            db.deviceSettingDao().put(DeviceSettingEntity("intake_snoozes", raw))
            val expected = IntakeSnooze(
                slot = IntakeSlot(LocalDate(2026, 1, 4), LocalTime(7, 5)),
                until = Instant.fromEpochMilliseconds(0),
            )
            assertEquals(listOf(expected), repository.intakeSnoozes())
        } finally {
            db.close()
        }
    }

    @Test
    fun workoutSnoozesRoundTripAndBrokenLinesIgnored() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            assertEquals(emptyList(), repository.workoutSnoozes())

            val first = WorkoutSnooze(
                programId = "p1",
                day = LocalDate(2026, 1, 2),
                until = Instant.parse("2026-01-02T06:45:00Z"),
            )
            val second = WorkoutSnooze(
                programId = "p|2",
                day = LocalDate(2026, 1, 3),
                until = Instant.parse("2026-01-03T21:15:30.250Z"),
            )
            repository.setWorkoutSnoozes(listOf(first, second))
            assertEquals(
                "2026-01-02|${first.until.toEpochMilliseconds()}|p1\n" +
                    "2026-01-03|${second.until.toEpochMilliseconds()}|p|2",
                db.deviceSettingDao().value("workout_snoozes"),
            )
            assertEquals(listOf(first, second), repository.workoutSnoozes())

            repository.setWorkoutSnoozes(emptyList())
            assertEquals("", db.deviceSettingDao().value("workout_snoozes"))
            assertEquals(emptyList(), repository.workoutSnoozes())

            val raw = listOf(
                "garbage",
                "2026-01-02|1000",
                "not-a-date|1000|p",
                "2026-01-02|abc|p",
                "2026-01-02|1000|",
                "",
                "2026-01-04|0|p|with|bars",
            ).joinToString("\n")
            db.deviceSettingDao().put(DeviceSettingEntity("workout_snoozes", raw))
            val expected = WorkoutSnooze(
                programId = "p|with|bars",
                day = LocalDate(2026, 1, 4),
                until = Instant.fromEpochMilliseconds(0),
            )
            assertEquals(listOf(expected), repository.workoutSnoozes())
        } finally {
            db.close()
        }
    }

    @Test
    fun intakeCheckedAtRoundTripAndBroken() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            assertNull(repository.intakeCheckedAt())

            val at = Instant.parse("2026-12-25T10:15:30.250Z")
            repository.setIntakeCheckedAt(at)
            assertEquals(at, repository.intakeCheckedAt())
            assertEquals(
                at.toEpochMilliseconds().toString(),
                db.deviceSettingDao().value("intake_checked_at"),
            )

            db.deviceSettingDao().put(DeviceSettingEntity("intake_checked_at", "not a number"))
            assertNull(repository.intakeCheckedAt())
            db.deviceSettingDao().put(DeviceSettingEntity("intake_checked_at", ""))
            assertNull(repository.intakeCheckedAt())
        } finally {
            db.close()
        }
    }

    @Test
    fun notificationSettingsDefaultsAndRoundTrip() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            val defaults = repository.notifications.first()
            assertEquals(NotificationSettings(), defaults)
            assertEquals(false, defaults.workouts)
            assertEquals(false, defaults.intakes)
            assertEquals(true, defaults.workoutReminders)
            assertEquals(true, defaults.duringWorkout)
            assertEquals(true, defaults.takeOn)
            assertEquals(true, defaults.course)
            assertEquals(
                IntakeReminderSettings(on = false, mode = ReminderMode.Once, course = false),
                repository.intakeReminders.first(),
            )

            repository.setNotifyWorkouts(false)
            repository.setNotifyWorkoutReminders(false)
            repository.setNotifyDuringWorkout(false)
            repository.setNotifyIntakes(false)
            repository.setIntakeRemindersOn(false)
            repository.setIntakeReminderMode(ReminderMode.Repeat(45))
            repository.setCourseNoticesOn(false)
            assertEquals(
                NotificationSettings(
                    workouts = false,
                    workoutReminders = false,
                    duringWorkout = false,
                    intakes = false,
                    takeOn = false,
                    mode = ReminderMode.Repeat(45),
                    course = false,
                ),
                repository.notifications.first(),
            )
            assertEquals("0", db.settingDao().value("notify_workouts"))
            assertEquals("0", db.settingDao().value("notify_workout_reminders"))
            assertEquals("0", db.settingDao().value("notify_during_workout"))
            assertEquals("0", db.settingDao().value("notify_intakes"))
            assertEquals("0", db.settingDao().value("intake_reminders"))
            assertEquals("45", db.settingDao().value("intake_reminder_mode"))
            assertEquals("0", db.settingDao().value("intake_course"))
            assertEquals(
                IntakeReminderSettings(
                    on = false,
                    mode = ReminderMode.Repeat(45),
                    course = false,
                ),
                repository.intakeReminders.first(),
            )

            repository.setNotifyWorkouts(true)
            repository.setNotifyWorkoutReminders(true)
            repository.setNotifyDuringWorkout(true)
            repository.setNotifyIntakes(true)
            repository.setIntakeRemindersOn(true)
            repository.setIntakeReminderMode(ReminderMode.Once)
            repository.setCourseNoticesOn(true)
            assertEquals(
                NotificationSettings(workouts = true, intakes = true),
                repository.notifications.first(),
            )
            assertEquals(IntakeReminderSettings(), repository.intakeReminders.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun intakeExactTimeRoundTripAndBrokenValue() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            assertEquals(false, repository.notifications.first().exactTime)

            repository.setIntakeExactTime(true)
            assertEquals(true, repository.notifications.first().exactTime)
            assertEquals("1", db.settingDao().value("intake_exact_time"))

            repository.setIntakeExactTime(false)
            assertEquals(false, repository.notifications.first().exactTime)
            assertEquals("0", db.settingDao().value("intake_exact_time"))

            repository.setIntakeExactTime(true)
            val dao = db.settingDao()
            dao.put(SettingEntity("intake_exact_time", "broken"))
            assertEquals(false, repository.notifications.first().exactTime)
            dao.put(SettingEntity("intake_exact_time", ""))
            assertEquals(false, repository.notifications.first().exactTime)
        } finally {
            db.close()
        }
    }

    @Test
    fun deviceSettingsLiveInDeviceTable() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            repository.setNotificationsAsked()
            repository.setCalendarKind("INTAKES")
            repository.setNotificationPermissionRequested()
            assertEquals("1", db.deviceSettingDao().value("notifications_asked"))
            assertEquals("INTAKES", db.deviceSettingDao().value("calendar_kind"))
            assertEquals("1", db.deviceSettingDao().value("notification_permission_requested"))
            assertNull(db.settingDao().value("notifications_asked"))
            assertNull(db.settingDao().value("calendar_kind"))
            assertNull(db.settingDao().value("notification_permission_requested"))
            assertEquals("INTAKES", repository.calendarKind.first())
            assertEquals(true, repository.notificationPermissionRequested())
        } finally {
            db.close()
        }
    }

    @Test
    fun notificationSettingsEffectiveValuesAndBrokenFlags() = runTest {
        val db = open()
        try {
            val repository = SettingRepository(db)
            val dao = db.settingDao()
            repository.setNotifyIntakes(false)
            repository.setIntakeRemindersOn(true)
            repository.setCourseNoticesOn(true)
            assertEquals(
                IntakeReminderSettings(on = false, mode = ReminderMode.Once, course = false),
                repository.intakeReminders.first(),
            )

            for (key in listOf(
                "notify_workouts",
                "notify_workout_reminders",
                "notify_during_workout",
                "notify_intakes",
                "intake_reminders",
                "intake_course",
            )) {
                dao.put(SettingEntity(key, "broken"))
                dao.put(SettingEntity(key, ""))
            }
            dao.put(SettingEntity("intake_reminder_mode", "broken"))
            assertEquals(NotificationSettings(), repository.notifications.first())
            assertEquals(
                IntakeReminderSettings(on = false, mode = ReminderMode.Once, course = false),
                repository.intakeReminders.first(),
            )

            dao.put(SettingEntity("notify_intakes", "0"))
            dao.put(SettingEntity("intake_reminder_mode", "60"))
            assertEquals(
                NotificationSettings(
                    intakes = false,
                    takeOn = true,
                    mode = ReminderMode.Repeat(60),
                    course = true,
                ),
                repository.notifications.first(),
            )
            assertEquals(
                IntakeReminderSettings(on = false, mode = ReminderMode.Repeat(60), course = false),
                repository.intakeReminders.first(),
            )
        } finally {
            db.close()
        }
    }
}
