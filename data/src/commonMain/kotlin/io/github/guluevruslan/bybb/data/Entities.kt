package io.github.guluevruslan.bybb.data

import androidx.room3.ColumnInfo
import androidx.room3.ColumnTypeConverter
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind

enum class RepeatKind {
    WEEKLY,
    EVERY_DAYS,
    MONTHLY,
}

enum class ReminderKind {
    BEFORE,
    AT,
}

object Converters {
    @ColumnTypeConverter
    fun catalogSectionToString(value: CatalogSection): String = value.name

    @ColumnTypeConverter
    fun stringToCatalogSection(value: String): CatalogSection = CatalogSection.valueOf(value)

    @ColumnTypeConverter
    fun muscleGroupToString(value: MuscleGroup): String = value.name

    @ColumnTypeConverter
    fun stringToMuscleGroup(value: String): MuscleGroup = MuscleGroup.valueOf(value)

    @ColumnTypeConverter
    fun setKindToString(value: SetKind): String = value.name

    @ColumnTypeConverter
    fun stringToSetKind(value: String): SetKind = SetKind.valueOf(value)

    @ColumnTypeConverter
    fun repeatKindToString(value: RepeatKind): String = value.name

    @ColumnTypeConverter
    fun stringToRepeatKind(value: String): RepeatKind = RepeatKind.valueOf(value)

    @ColumnTypeConverter
    fun reminderKindToString(value: ReminderKind): String = value.name

    @ColumnTypeConverter
    fun stringToReminderKind(value: String): ReminderKind = ReminderKind.valueOf(value)
}

@Entity(tableName = "exercise")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val section: CatalogSection,
    @ColumnInfo(name = "muscle_group") val muscleGroup: MuscleGroup? = null,
    val kind: SetKind? = null,
    val figure: String? = null,
    val color: Int? = null,
    val archived: Boolean = false,
)

@Entity(tableName = "exercise_note")
data class ExerciseNoteEntity(
    @PrimaryKey @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val note: String,
)

@Entity(tableName = "program")
data class ProgramEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: Int,
    val position: Int,
    @ColumnInfo(name = "repeat_kind") val repeatKind: RepeatKind? = null,
    @ColumnInfo(name = "every_days") val everyDays: Int? = null,
    @ColumnInfo(name = "start_minutes") val startMinutes: Int? = null,
    @ColumnInfo(name = "reminder_kind") val reminderKind: ReminderKind? = null,
    @ColumnInfo(name = "reminder_before_minutes") val reminderBeforeMinutes: Int? = null,
    @ColumnInfo(name = "reminder_at_minutes") val reminderAtMinutes: Int? = null,
    @ColumnInfo(name = "notify_during") val notifyDuring: Boolean? = null,
    val figure: String? = null,
)

@Entity(
    tableName = "program_weekday",
    primaryKeys = ["program_id", "weekday"],
    foreignKeys = [
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["program_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ProgramWeekdayEntity(
    @ColumnInfo(name = "program_id") val programId: String,
    val weekday: Int,
    @ColumnInfo(name = "start_minutes") val startMinutes: Int? = null,
)

@Entity(
    tableName = "program_month_day",
    primaryKeys = ["program_id", "month_day"],
    foreignKeys = [
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["program_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ProgramMonthDayEntity(
    @ColumnInfo(name = "program_id") val programId: String,
    @ColumnInfo(name = "month_day") val monthDay: Int,
)

@Entity(
    tableName = "program_skip",
    primaryKeys = ["program_id", "day"],
    foreignKeys = [
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["program_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ProgramSkipEntity(
    @ColumnInfo(name = "program_id") val programId: String,
    val day: Int,
)

@Entity(
    tableName = "program_item",
    foreignKeys = [
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["program_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["program_id"])],
)
data class ProgramItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "program_id") val programId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val position: Int,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int? = null,
    @ColumnInfo(name = "weight_step_grams") val weightStepGrams: Int? = null,
    @ColumnInfo(name = "prep_seconds") val prepSeconds: Int? = null,
    @ColumnInfo(name = "planned_minutes") val plannedMinutes: Int? = null,
)

@Entity(
    tableName = "workout",
    foreignKeys = [
        ForeignKey(
            entity = ProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["program_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["program_id"]),
        Index(value = ["started_at"]),
        Index(value = ["finished_at"]),
    ],
)
data class WorkoutEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "program_id") val programId: String? = null,
    val name: String,
    val color: Int,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "offset_seconds") val offsetSeconds: Int,
    @ColumnInfo(name = "finished_at") val finishedAt: Long? = null,
    @ColumnInfo(name = "rest_ends_at") val restEndsAt: Long? = null,
    val note: String = "",
    @ColumnInfo(name = "notify_during") val notifyDuring: Boolean? = null,
)

@Entity(
    tableName = "workout_item",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["workout_id"]), Index(value = ["exercise_id"])],
)
data class WorkoutItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workout_id") val workoutId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    val position: Int,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int? = null,
    @ColumnInfo(name = "weight_step_grams") val weightStepGrams: Int? = null,
    @ColumnInfo(name = "prep_seconds") val prepSeconds: Int? = null,
    @ColumnInfo(name = "planned_minutes") val plannedMinutes: Int? = null,
    @ColumnInfo(name = "activity_seconds") val activitySeconds: Int = 0,
    @ColumnInfo(name = "activity_running_since") val activityRunningSince: Long? = null,
    @ColumnInfo(name = "set_timer_started_at") val setTimerStartedAt: Long? = null,
    @ColumnInfo(name = "set_timer_goal_seconds") val setTimerGoalSeconds: Int? = null,
    @ColumnInfo(name = "set_timer_meters") val setTimerMeters: Int? = null,
    @ColumnInfo(name = "set_timer_warm_up") val setTimerWarmUp: Boolean = false,
    val done: Boolean = false,
)

@Entity(
    tableName = "workout_set",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_item_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["workout_item_id", "position"])],
)
data class WorkoutSetEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workout_item_id") val workoutItemId: String,
    val position: Int,
    @ColumnInfo(name = "warm_up") val warmUp: Boolean = false,
    @ColumnInfo(name = "weight_grams") val weightGrams: Int? = null,
    val reps: Int? = null,
    val seconds: Int? = null,
    val meters: Int? = null,
    @ColumnInfo(name = "logged_at") val loggedAt: Long,
)

@Entity(tableName = "setting")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "device_setting")
data class DeviceSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "body_record", primaryKeys = ["metric", "day"])
data class BodyRecordEntity(
    val metric: String,
    val day: Int,
    val value: Int,
)
