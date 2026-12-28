package io.github.guluevruslan.bybb.data

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

@Database(
    entities = [
        ExerciseEntity::class,
        ExerciseNoteEntity::class,
        ProgramEntity::class,
        ProgramWeekdayEntity::class,
        ProgramMonthDayEntity::class,
        ProgramSkipEntity::class,
        ProgramItemEntity::class,
        WorkoutEntity::class,
        WorkoutItemEntity::class,
        WorkoutSetEntity::class,
        SettingEntity::class,
        DeviceSettingEntity::class,
        BodyRecordEntity::class,
        FoodProductEntity::class,
        FoodDishEntity::class,
        FoodDishPartEntity::class,
        FoodEntryEntity::class,
        FoodDayEntity::class,
        FoodDayMealEntity::class,
        FoodDaySkippedMealEntity::class,
        FoodNormEntity::class,
        FoodNormDateEntity::class,
        MealListEntity::class,
        MealListItemEntity::class,
        IntakeItemEntity::class,
        IntakePlanEntity::class,
        IntakeTimeEntity::class,
        IntakePauseEntity::class,
        IntakeRecordEntity::class,
    ],
    version = DATABASE_VERSION,
    exportSchema = true,
)
@ConstructedBy(BybbDatabaseConstructor::class)
abstract class BybbDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao

    abstract fun programDao(): ProgramDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun settingDao(): SettingDao

    abstract fun deviceSettingDao(): DeviceSettingDao

    abstract fun bodyDao(): BodyDao

    abstract fun foodDao(): FoodDao

    abstract fun normDao(): NormDao

    abstract fun intakeDao(): IntakeDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object BybbDatabaseConstructor : RoomDatabaseConstructor<BybbDatabase> {
    override fun initialize(): BybbDatabase
}

/** Applies the settings shared by every live and backup database builder. */
fun RoomDatabase.Builder<BybbDatabase>.configured(): RoomDatabase.Builder<BybbDatabase> =
    setDriver(BundledSQLiteDriver())
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .addMigrations(Migration1To2, Migration2To3)
