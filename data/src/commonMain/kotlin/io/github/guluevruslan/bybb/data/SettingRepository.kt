package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.IntakeReminderSettings
import io.github.guluevruslan.bybb.core.intake.IntakeSnooze
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.schedule.WorkoutSnooze
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal object SettingKeys {
    const val NOTIFICATIONS_ASKED = "notifications_asked"
    const val REMINDERS_CHECKED_AT = "reminders_checked_at"
    const val INTAKE_REMINDERS = "intake_reminders"
    const val INTAKE_REMINDER_MODE = "intake_reminder_mode"
    const val INTAKE_COURSE = "intake_course"
    const val INTAKE_EXACT_TIME = "intake_exact_time"
    const val INTAKE_SNOOZES = "intake_snoozes"
    const val WORKOUT_SNOOZES = "workout_snoozes"
    const val INTAKE_CHECKED_AT = "intake_checked_at"
    const val NOTIFY_WORKOUTS = "notify_workouts"
    const val NOTIFY_WORKOUT_REMINDERS = "notify_workout_reminders"
    const val NOTIFY_DURING_WORKOUT = "notify_during_workout"
    const val NOTIFY_INTAKES = "notify_intakes"
    const val REST_SECONDS = "rest_seconds"
    const val EXTEND_SECONDS = "extend_seconds"
    const val WEIGHT_STEP_GRAMS = "weight_step_grams"
    const val PREP_SECONDS = "prep_seconds"
    const val THEME = "theme"
    const val WEIGHT_UNIT = "weight_unit"
    const val CALENDAR_KIND = "calendar_kind"
    const val NOTIFICATION_PERMISSION_REQUESTED = "notification_permission_requested"
    const val FOOD_TRAINING_DAY = "food_training_day"
    const val MIGRATION_COPY_DAYS = "migration_copy_days"
}

class SettingRepository(
    database: BybbDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val settingDao = database.settingDao()
    private val deviceSettingDao = database.deviceSettingDao()

    val notificationsAsked: Flow<Boolean> = deviceSettingDao.all()
        .map { rows -> rows.any { it.key == SettingKeys.NOTIFICATIONS_ASKED && it.value == "1" } }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /** The chosen calendar name, or null before a choice. */
    val calendarKind: Flow<String?> = deviceSettingDao.all()
        .map { rows -> rows.firstOrNull { it.key == SettingKeys.CALENDAR_KIND }?.value }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /**
     * All application settings as one flow. A missing, broken or out-of-range
     * stored value reads as the default and never throws.
     */
    val settings: Flow<AppSettings> = settingDao.all()
        .map { rows ->
            val values = rows.associate { it.key to it.value }
            AppSettings(
                restSeconds = AppSettings.restSecondsOr(values[SettingKeys.REST_SECONDS]),
                extendSeconds = AppSettings.extendSecondsOr(values[SettingKeys.EXTEND_SECONDS]),
                weightStepGrams = AppSettings.weightStepGramsOr(values[SettingKeys.WEIGHT_STEP_GRAMS]),
                prepSeconds = AppSettings.prepSecondsOr(values[SettingKeys.PREP_SECONDS]),
                theme = AppSettings.themeOr(values[SettingKeys.THEME]),
                weightUnit = AppSettings.weightUnitOr(values[SettingKeys.WEIGHT_UNIT]),
            )
        }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /**
     * Notification settings; the group switches are off by default, the kinds are on,
     * missing or broken kind flags read as on and a broken mode as once.
     */
    val notifications: Flow<NotificationSettings> = settingDao.all()
        .map { rows -> notificationSettingsOf(rows.associate { it.key to it.value }) }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    /**
     * Effective intake reminder settings: the group switch and each kind are combined.
     */
    val intakeReminders: Flow<IntakeReminderSettings> = notifications
        .map { it.intakeReminders }
        .distinctUntilChanged()
        .flowOn(dispatcher)

    suspend fun setRestSeconds(seconds: Int) {
        require(seconds in AppSettings.MIN_REST_SECONDS..AppSettings.MAX_REST_SECONDS) {
            "restSeconds must be in ${AppSettings.MIN_REST_SECONDS}.." +
                "${AppSettings.MAX_REST_SECONDS}, was $seconds"
        }
        settingDao.put(SettingEntity(SettingKeys.REST_SECONDS, seconds.toString()))
    }

    suspend fun setExtendSeconds(seconds: Int) {
        require(seconds in AppSettings.MIN_EXTEND_SECONDS..AppSettings.MAX_EXTEND_SECONDS) {
            "extendSeconds must be in ${AppSettings.MIN_EXTEND_SECONDS}.." +
                "${AppSettings.MAX_EXTEND_SECONDS}, was $seconds"
        }
        settingDao.put(SettingEntity(SettingKeys.EXTEND_SECONDS, seconds.toString()))
    }

    suspend fun setWeightStepGrams(grams: Int) {
        require(grams in AppSettings.MIN_WEIGHT_STEP_GRAMS..AppSettings.MAX_WEIGHT_STEP_GRAMS) {
            "weightStepGrams must be in ${AppSettings.MIN_WEIGHT_STEP_GRAMS}.." +
                "${AppSettings.MAX_WEIGHT_STEP_GRAMS}, was $grams"
        }
        settingDao.put(SettingEntity(SettingKeys.WEIGHT_STEP_GRAMS, grams.toString()))
    }

    suspend fun setPrepSeconds(seconds: Int) {
        require(seconds in AppSettings.MIN_PREP_SECONDS..AppSettings.MAX_PREP_SECONDS) {
            "prepSeconds must be in ${AppSettings.MIN_PREP_SECONDS}.." +
                "${AppSettings.MAX_PREP_SECONDS}, was $seconds"
        }
        settingDao.put(SettingEntity(SettingKeys.PREP_SECONDS, seconds.toString()))
    }

    suspend fun setTheme(theme: ThemeChoice) {
        settingDao.put(SettingEntity(SettingKeys.THEME, theme.name))
    }

    suspend fun setWeightUnit(unit: WeightUnit) {
        settingDao.put(SettingEntity(SettingKeys.WEIGHT_UNIT, unit.name))
    }

    suspend fun setNotificationsAsked() {
        deviceSettingDao.put(DeviceSettingEntity(key = SettingKeys.NOTIFICATIONS_ASKED, value = "1"))
    }

    suspend fun setCalendarKind(kind: String) {
        deviceSettingDao.put(DeviceSettingEntity(key = SettingKeys.CALENDAR_KIND, value = kind))
    }

    suspend fun notificationPermissionRequested(): Boolean =
        deviceSettingDao.value(SettingKeys.NOTIFICATION_PERMISSION_REQUESTED) == "1"

    suspend fun setNotificationPermissionRequested() {
        deviceSettingDao.put(
            DeviceSettingEntity(key = SettingKeys.NOTIFICATION_PERMISSION_REQUESTED, value = "1"),
        )
    }

    suspend fun remindersCheckedAt(): Instant? {
        val millis = deviceSettingDao.value(SettingKeys.REMINDERS_CHECKED_AT)?.toLongOrNull() ?: return null
        return try {
            Instant.fromEpochMilliseconds(millis)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    suspend fun setRemindersCheckedAt(at: Instant) {
        deviceSettingDao.put(
            DeviceSettingEntity(
                key = SettingKeys.REMINDERS_CHECKED_AT,
                value = at.toEpochMilliseconds().toString(),
            ),
        )
    }

    suspend fun setNotifyWorkouts(on: Boolean) {
        settingDao.put(SettingEntity(SettingKeys.NOTIFY_WORKOUTS, flagText(on)))
    }

    suspend fun setNotifyWorkoutReminders(on: Boolean) {
        settingDao.put(SettingEntity(SettingKeys.NOTIFY_WORKOUT_REMINDERS, flagText(on)))
    }

    suspend fun setNotifyDuringWorkout(on: Boolean) {
        settingDao.put(SettingEntity(SettingKeys.NOTIFY_DURING_WORKOUT, flagText(on)))
    }

    suspend fun setNotifyIntakes(on: Boolean) {
        settingDao.put(SettingEntity(SettingKeys.NOTIFY_INTAKES, flagText(on)))
    }

    suspend fun setIntakeRemindersOn(on: Boolean) {
        settingDao.put(SettingEntity(SettingKeys.INTAKE_REMINDERS, flagText(on)))
    }

    suspend fun setIntakeReminderMode(mode: ReminderMode) {
        val value = when (mode) {
            ReminderMode.Once -> "once"
            is ReminderMode.Repeat -> mode.minutes.toString()
        }
        settingDao.put(SettingEntity(SettingKeys.INTAKE_REMINDER_MODE, value))
    }

    suspend fun setCourseNoticesOn(on: Boolean) {
        settingDao.put(SettingEntity(SettingKeys.INTAKE_COURSE, flagText(on)))
    }

    suspend fun setIntakeExactTime(on: Boolean) {
        settingDao.put(SettingEntity(SettingKeys.INTAKE_EXACT_TIME, flagText(on)))
    }

    suspend fun intakeSnoozes(): List<IntakeSnooze> {
        val raw = deviceSettingDao.value(SettingKeys.INTAKE_SNOOZES) ?: return emptyList()
        return raw.split('\n').mapNotNull { line -> parseSnooze(line) }
    }

    suspend fun setIntakeSnoozes(snoozes: List<IntakeSnooze>) {
        deviceSettingDao.put(
            DeviceSettingEntity(
                key = SettingKeys.INTAKE_SNOOZES,
                value = snoozes.joinToString("\n") { formatSnooze(it) },
            ),
        )
    }

    suspend fun workoutSnoozes(): List<WorkoutSnooze> {
        val raw = deviceSettingDao.value(SettingKeys.WORKOUT_SNOOZES) ?: return emptyList()
        return raw.split('\n').mapNotNull { line -> parseWorkoutSnooze(line) }
    }

    suspend fun setWorkoutSnoozes(snoozes: List<WorkoutSnooze>) {
        deviceSettingDao.put(
            DeviceSettingEntity(
                key = SettingKeys.WORKOUT_SNOOZES,
                value = snoozes.joinToString("\n") { formatWorkoutSnooze(it) },
            ),
        )
    }

    suspend fun intakeCheckedAt(): Instant? {
        val millis = deviceSettingDao.value(SettingKeys.INTAKE_CHECKED_AT)?.toLongOrNull() ?: return null
        return try {
            Instant.fromEpochMilliseconds(millis)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    suspend fun setIntakeCheckedAt(at: Instant) {
        deviceSettingDao.put(
            DeviceSettingEntity(
                key = SettingKeys.INTAKE_CHECKED_AT,
                value = at.toEpochMilliseconds().toString(),
            ),
        )
    }

    private fun flagText(on: Boolean): String = if (on) "1" else "0"

    private fun notificationSettingsOf(values: Map<String, String>): NotificationSettings =
        NotificationSettings(
            workouts = flagOr(values[SettingKeys.NOTIFY_WORKOUTS], default = false),
            workoutReminders = flagOr(
                values[SettingKeys.NOTIFY_WORKOUT_REMINDERS],
                default = true,
            ),
            duringWorkout = flagOr(
                values[SettingKeys.NOTIFY_DURING_WORKOUT],
                default = true,
            ),
            intakes = flagOr(values[SettingKeys.NOTIFY_INTAKES], default = false),
            takeOn = flagOr(values[SettingKeys.INTAKE_REMINDERS], default = true),
            mode = reminderModeOr(values[SettingKeys.INTAKE_REMINDER_MODE]),
            course = flagOr(values[SettingKeys.INTAKE_COURSE], default = true),
            exactTime = flagOr(values[SettingKeys.INTAKE_EXACT_TIME], default = false),
        )

    private fun flagOr(value: String?, default: Boolean): Boolean = when (value) {
        "1" -> true
        "0" -> false
        else -> default
    }

    private fun reminderModeOr(value: String?): ReminderMode {
        if (value == null || value == "once") return ReminderMode.Once
        val minutes = value.toIntOrNull() ?: return ReminderMode.Once
        return try {
            ReminderMode.Repeat(minutes)
        } catch (_: IllegalArgumentException) {
            ReminderMode.Once
        }
    }

    private fun parseSnooze(line: String): IntakeSnooze? {
        val parts = line.split('|')
        if (parts.size != 3) return null
        val day = try {
            LocalDate.parse(parts[0])
        } catch (_: Exception) {
            return null
        }
        val time = try {
            LocalTime.parse(parts[1])
        } catch (_: Exception) {
            return null
        }
        val millis = parts[2].toLongOrNull() ?: return null
        val until = try {
            Instant.fromEpochMilliseconds(millis)
        } catch (_: Exception) {
            return null
        }
        return IntakeSnooze(IntakeSlot(day, time), until)
    }

    private fun formatSnooze(snooze: IntakeSnooze): String {
        val time = snooze.slot.time
        val hour = time.hour.toString().padStart(2, '0')
        val minute = time.minute.toString().padStart(2, '0')
        return "${snooze.slot.day}|$hour:$minute|${snooze.until.toEpochMilliseconds()}"
    }

    private fun parseWorkoutSnooze(line: String): WorkoutSnooze? {
        val parts = line.split('|', limit = 3)
        if (parts.size != 3) return null
        val day = try {
            LocalDate.parse(parts[0])
        } catch (_: Exception) {
            return null
        }
        val millis = parts[1].toLongOrNull() ?: return null
        val until = try {
            Instant.fromEpochMilliseconds(millis)
        } catch (_: Exception) {
            return null
        }
        val programId = parts[2]
        if (programId.isEmpty()) return null
        return WorkoutSnooze(programId = programId, day = day, until = until)
    }

    private fun formatWorkoutSnooze(snooze: WorkoutSnooze): String =
        "${snooze.day}|${snooze.until.toEpochMilliseconds()}|${snooze.programId}"
}
