package io.github.guluevruslan.bybb.data.contract

import androidx.room3.Room
import androidx.room3.useWriterConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.MealKind
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeSnooze
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.data.CHOICE_NONE
import io.github.guluevruslan.bybb.data.CHOICE_NORM
import io.github.guluevruslan.bybb.data.END_LENGTH
import io.github.guluevruslan.bybb.data.END_NEVER
import io.github.guluevruslan.bybb.data.END_UNTIL
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.NormRule
import io.github.guluevruslan.bybb.data.REMIND_MODE_ONCE
import io.github.guluevruslan.bybb.data.REMIND_MODE_REPEAT
import io.github.guluevruslan.bybb.data.REPEAT_BREAKS
import io.github.guluevruslan.bybb.data.REPEAT_EVERY_DAYS
import io.github.guluevruslan.bybb.data.REPEAT_EVERY_DAY
import io.github.guluevruslan.bybb.data.REPEAT_WEEKDAYS
import io.github.guluevruslan.bybb.data.ReminderKind
import io.github.guluevruslan.bybb.data.RepeatKind
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.databaseTest
import java.io.File
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Contract lists of stored names. An entry may not be removed or renamed without a new
 * database version and a new golden folder; a new entry needs a new line in the list.
 */
class ContractListsTest {
    private val contractDir = File(
        System.getProperty("bybb.contractDir") ?: "src/jvmTest/resources/contract",
    )

    private fun readLines(name: String): List<String> {
        val file = File(contractDir, name)
        assertTrue(file.isFile, "Missing contract list ${file.path}")
        return file.readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
    }

    private fun assertContract(name: String, actual: List<String>) {
        val listed = readLines(name)
        assertEquals(
            listed.sorted(),
            actual.sorted(),
            "The contract list $name differs: removed or renamed entries, or new entries without a line",
        )
    }

    private fun actualExercises(): List<String> =
        Catalog.all.map { "${it.id}|${it.section.name}|${it.kind.name}" }

    private fun actualFoods(): List<String> = FoodBase.all.map { it.key }

    private fun actualMetrics(): List<String> = BodyMetric.entries.map { it.name }

    private fun actualEnums(): List<String> = buildList {
        fun addEnum(name: String, values: List<String>) {
            values.forEach { add("$name|$it") }
        }
        addEnum("CatalogSection", CatalogSection.entries.map { it.name })
        addEnum("MuscleGroup", MuscleGroup.entries.map { it.name })
        addEnum("SetKind", SetKind.entries.map { it.name })
        addEnum("RepeatKind", RepeatKind.entries.map { it.name })
        addEnum("ReminderKind", ReminderKind.entries.map { it.name })
        addEnum("NormRule", NormRule.entries.map { it.name })
        addEnum("FoodMode", FoodMode.entries.map { it.name })
        addEnum("MealKind", MealKind.entries.map { it.name })
        addEnum("FoodUnitKind", FoodUnitKind.entries.map { it.name })
        addEnum("DoseUnit", DoseUnit.entries.map { it.name })
        addEnum("MealRelation", MealRelation.entries.map { it.name })
        addEnum("PeriodUnit", PeriodUnit.entries.map { it.name })
        addEnum("IntakeStatus", IntakeStatus.entries.map { it.name })
        addEnum(
            "IntakeRepeat",
            listOf(REPEAT_EVERY_DAY, REPEAT_WEEKDAYS, REPEAT_EVERY_DAYS, REPEAT_BREAKS),
        )
        addEnum("CourseEnd", listOf(END_NEVER, END_LENGTH, END_UNTIL))
        addEnum("ReminderMode", listOf(REMIND_MODE_ONCE, REMIND_MODE_REPEAT))
        addEnum("DayChoice", listOf(CHOICE_NONE, CHOICE_NORM))
        addEnum("BodyMetric", BodyMetric.entries.map { it.name })
        addEnum("FigureMove", FigureMove.entries.map { it.key })
        addEnum("Sex", Sex.entries.map { it.name })
        addEnum("ThemeChoice", ThemeChoice.entries.map { it.name })
        addEnum("WeightUnit", WeightUnit.entries.map { it.name })
    }

    private fun objectStringFields(className: String): Map<String, String> {
        val clazz = Class.forName(className)
        val instance = clazz.getDeclaredField("INSTANCE").also { it.isAccessible = true }.get(null)
        val values = linkedMapOf<String, String>()
        for (field in clazz.declaredFields) {
            if (field.type != String::class.java) continue
            field.isAccessible = true
            val value = if (Modifier.isStatic(field.modifiers)) field.get(null) else field.get(instance)
            if (value is String) values[field.name] = value
        }
        return values
    }

    private fun actualSettingKeys(): List<String> = buildList {
        val deviceFields = setOf(
            "NOTIFICATIONS_ASKED",
            "REMINDERS_CHECKED_AT",
            "INTAKE_SNOOZES",
            "WORKOUT_SNOOZES",
            "INTAKE_CHECKED_AT",
            "CALENDAR_KIND",
            "NOTIFICATION_PERMISSION_REQUESTED",
            "FOOD_TRAINING_DAY",
            "MIGRATION_COPY_DAYS",
        )
        for ((field, value) in objectStringFields("io.github.guluevruslan.bybb.data.SettingKeys")) {
            val table = if (field in deviceFields) "device_setting" else "setting"
            add("$table|$value")
        }
        for ((_, value) in objectStringFields("io.github.guluevruslan.bybb.data.FoodSettingKeys")) {
            add("setting|$value")
        }
        for ((_, value) in objectStringFields("io.github.guluevruslan.bybb.data.BodySettingKeys")) {
            add("setting|$value")
        }
    }

    @Test
    fun builtInExercisesMatchTheContract() = assertContract("exercises.txt", actualExercises())

    @Test
    fun foodKeysMatchTheContract() = assertContract("foods.txt", actualFoods())

    @Test
    fun storedEnumsMatchTheContract() = assertContract("enums.txt", actualEnums())

    @Test
    fun settingKeysMatchTheContract() = assertContract("setting-keys.txt", actualSettingKeys())

    @Test
    fun metricsMatchTheContract() = assertContract("metrics.txt", actualMetrics())

    @Test
    fun intakeReminderModeFormatStaysReadable() = databaseTest {
        suspend fun modeFromStored(raw: String): ReminderMode {
            val db = Room.inMemoryDatabaseBuilder<BybbDatabase>()
                .setDriver(BundledSQLiteDriver())
                .build()
            try {
                db.useWriterConnection { conn ->
                    conn.usePrepared(
                        "INSERT INTO setting (\"key\", \"value\") " +
                            "VALUES ('intake_reminder_mode', '$raw')",
                    ) { it.step() }
                }
                return SettingRepository(db).notifications.first().mode
            } finally {
                db.close()
            }
        }
        assertEquals(ReminderMode.Repeat(45), modeFromStored("45"))
        assertEquals(ReminderMode.Once, modeFromStored("once"))
    }

    @Test
    fun intakeSnoozesFormatStaysReadable() = databaseTest {
        val db = Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()
        try {
            db.useWriterConnection { conn ->
                conn.usePrepared(
                    "INSERT INTO device_setting (\"key\", \"value\") " +
                        "VALUES ('intake_snoozes', '2026-02-16|08:30|1771400000000')",
                ) { it.step() }
            }
            assertEquals(
                listOf(
                    IntakeSnooze(
                        IntakeSlot(LocalDate(2026, 2, 16), LocalTime(8, 30)),
                        Instant.fromEpochMilliseconds(1_771_400_000_000L),
                    ),
                ),
                SettingRepository(db).intakeSnoozes(),
            )
        } finally {
            db.close()
        }
    }
}
