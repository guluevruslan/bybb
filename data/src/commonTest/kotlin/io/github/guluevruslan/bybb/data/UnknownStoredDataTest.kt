package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.room3.useWriterConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Stored names that this version does not know never crash a read and are not overwritten by reading. */
class UnknownStoredDataTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private suspend fun BybbDatabase.exec(sql: String) {
        useWriterConnection { connection ->
            connection.usePrepared(sql) { statement -> statement.step() }
        }
    }

    private suspend fun BybbDatabase.texts(sql: String): List<String> {
        val result = mutableListOf<String>()
        useReaderConnection { connection ->
            connection.usePrepared(sql) { statement ->
                while (statement.step()) result += statement.getText(0)
            }
        }
        return result
    }

    @Test
    fun unknownExerciseNamesReadAsSafeFallbacksAndKeepStoredText() = runTest {
        val db = open()
        try {
            db.exec(
                "INSERT INTO exercise (id, name, section, muscle_group, kind, figure, color, archived) " +
                    "VALUES ('own:unknown', 'Unknown own', 'MYSTERY_SECTION', 'MYSTERY_GROUP', " +
                    "'MYSTERY_KIND', NULL, NULL, 0)",
            )

            val entry = ExerciseRepository(db).own.first().single()
            assertEquals("own:unknown", entry.id)
            assertEquals(CatalogSection.EXERCISE, entry.section)
            assertEquals(MuscleGroup.BACK, entry.group)
            assertEquals(SetKind.WEIGHT_REPS, entry.kind)

            assertEquals(
                listOf("MYSTERY_SECTION|MYSTERY_GROUP|MYSTERY_KIND"),
                db.texts(
                    "SELECT section || '|' || muscle_group || '|' || kind " +
                        "FROM exercise WHERE id = 'own:unknown'",
                ),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun unknownSectionWithNullGroupGetsFallbackGroup() = runTest {
        val db = open()
        try {
            db.exec(
                "INSERT INTO exercise (id, name, section, muscle_group, kind, figure, color, archived) " +
                    "VALUES ('own:future', 'Future kind', 'FUTURE_SECTION', NULL, NULL, NULL, NULL, 0)",
            )

            val entry = ExerciseRepository(db).own.first().single()
            assertEquals(CatalogSection.EXERCISE, entry.section)
            assertEquals(MuscleGroup.BACK, entry.group)
            assertEquals(SetKind.WEIGHT_REPS, entry.kind)
            assertTrue(
                db.texts("SELECT id FROM exercise WHERE muscle_group IS NULL") == listOf("own:future"),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun unknownScheduleNamesShowProgramWithoutScheduleAndKeepStoredText() = runTest {
        val db = open()
        try {
            db.exec(
                "INSERT INTO program (id, name, color, position, repeat_kind, every_days, " +
                    "start_minutes, reminder_kind, reminder_before_minutes, reminder_at_minutes) " +
                    "VALUES ('p1', 'Program', 0, 0, 'MYSTERY_REPEAT', 2, 480, " +
                    "'MYSTERY_REMINDER', 30, NULL)",
            )
            val repository = ProgramRepository(db)
            val program = repository.programs.first().single()
            assertEquals("p1", program.id)
            assertNull(program.schedule)

            repository.rename("p1", "Renamed", ProgramColor(0))
            repository.setNotifyDuring("p1", true)
            assertEquals(
                listOf("MYSTERY_REPEAT|MYSTERY_REMINDER"),
                db.texts("SELECT repeat_kind || '|' || reminder_kind FROM program WHERE id = 'p1'"),
            )
            assertNull(repository.program("p1").first()?.schedule)
        } finally {
            db.close()
        }
    }

    @Test
    fun unknownFoodNamesReadSafelyAndBrokenRowsSurviveSavingAnotherRow() = runTest {
        val today = LocalDate(2026, 12, 27)
        val dayEpoch = today.toEpochDays().toInt()
        val db = open()
        try {
            db.exec(
                "INSERT INTO food_entry (id, day, meal, position, name, created_at, kcal_tenths, " +
                    "amount_dg, total_kcal_tenths, unit_weighted) " +
                    "VALUES ('broken', $dayEpoch, 'Breakfast', 0, 'Broken', 1, 150, 100, 150, 1)",
            )
            db.exec(
                "INSERT INTO food_entry (id, day, meal, position, name, created_at, kcal_tenths, " +
                    "amount_dg, meal_kind, unit_weighted) " +
                    "VALUES ('known', $dayEpoch, 'Breakfast', 1, 'Known', 2, 150, 100, " +
                    "'MYSTERY_MEAL', 1)",
            )
            db.exec(
                "INSERT INTO food_day (day, choice, own_meals, saved) " +
                    "VALUES ($dayEpoch, 'MYSTERY_CHOICE', 0, 0)",
            )
            val food = FoodRepository(db, now = { 1000L }, today = { today })
            val day = food.day(today).first()
            assertEquals(listOf("known"), day.entries.map { it.id })
            assertNull(day.entries.single().mealKind)
            assertNull(day.choice)

            food.add(
                today,
                "Breakfast",
                FoodToLog(name = "New", amount = 100, nutrients = Nutrients(100)),
            )
            assertEquals(
                listOf("broken", "known"),
                db.texts("SELECT id FROM food_entry WHERE id IN ('broken', 'known') ORDER BY id"),
            )
            assertEquals(
                listOf("MYSTERY_MEAL"),
                db.texts("SELECT meal_kind FROM food_entry WHERE id = 'known'"),
            )
            assertEquals(
                listOf("MYSTERY_CHOICE"),
                db.texts("SELECT choice FROM food_day WHERE day = $dayEpoch"),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun unknownNormNamesReadSafelyAndBrokenRowsSurviveSavingAnotherRow() = runTest {
        val today = LocalDate(2026, 12, 27)
        val db = open()
        try {
            db.exec("INSERT INTO meal_list (id, name, position) VALUES ('ml', 'Meals', 0)")
            db.exec(
                "INSERT INTO meal_list_item (meal_list_id, position, name, kind) " +
                    "VALUES ('ml', 0, 'Breakfast', 'MYSTERY_MEAL')",
            )
            db.exec(
                "INSERT INTO food_norm (id, name, color, protein_g, fat_g, carbs_g, meal_list_id, " +
                    "rule, weekdays, training, rest, priority, position) " +
                    "VALUES ('broken', 'Broken', 0, 100, 100, 100, 'ml', 'MYSTERY_RULE', 0, 0, 0, 1, 0)",
            )
            val norms = NormRepository(db, today = { today })
            assertTrue(norms.norms.first().isEmpty())
            assertEquals(listOf("Breakfast"), norms.mealLists.first().single().meals)

            norms.saveNorm(
                name = "Good",
                color = 0,
                macros = Macros(10, 10, 10),
                mealListId = "ml",
                days = NormDays.EveryDay,
            )
            assertEquals(
                listOf("broken"),
                db.texts("SELECT id FROM food_norm WHERE id = 'broken'"),
            )
            assertEquals(
                listOf("MYSTERY_RULE"),
                db.texts("SELECT rule FROM food_norm WHERE id = 'broken'"),
            )
            assertEquals(
                listOf("MYSTERY_MEAL"),
                db.texts("SELECT kind FROM meal_list_item WHERE meal_list_id = 'ml' AND position = 0"),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun unknownIntakeNamesReadSafelyAndBrokenRowsSurviveSavingAnotherRow() = runTest {
        val day = LocalDate(2026, 12, 27)
        val dayEpoch = day.toEpochDays().toInt()
        val db = open()
        try {
            db.exec(
                "INSERT INTO intake_item (id, name, unit, position, remind, night_repeats, show_name) " +
                    "VALUES ('bad-unit', 'Bad unit', 'MYSTERY_UNIT', 0, 0, 0, 1)",
            )
            db.exec(
                "INSERT INTO intake_item (id, name, unit, position, remind, night_repeats, show_name) " +
                    "VALUES ('bad-repeat', 'Bad repeat', 'TABLET', 1, 0, 0, 1)",
            )
            db.exec(
                "INSERT INTO intake_plan (item_id, from_day, start_day, repeat_kind, weekdays, " +
                    "breaks_on, breaks_off, repeat_unit, end_kind) " +
                    "VALUES ('bad-repeat', $dayEpoch, $dayEpoch, 'BREAKS', 0, 1, 1, " +
                    "'MYSTERY_UNIT', 'NEVER')",
            )
            db.exec(
                "INSERT INTO intake_item (id, name, unit, position, remind, night_repeats, show_name) " +
                    "VALUES ('bad-end', 'Bad end', 'TABLET', 2, 0, 0, 1)",
            )
            db.exec(
                "INSERT INTO intake_plan (item_id, from_day, start_day, repeat_kind, weekdays, end_kind) " +
                    "VALUES ('bad-end', $dayEpoch, $dayEpoch, 'EVERY_DAY', 0, 'MYSTERY_END')",
            )
            val repository = IntakeRepository(db)
            assertTrue(repository.items.first().isEmpty())

            repository.saveItem(
                IntakeItem(
                    id = "good",
                    name = "Good",
                    unit = DoseUnit.TABLET,
                    plans = listOf(
                        IntakePlan(
                            from = day,
                            start = day,
                            repeat = IntakeRepeat.EveryDay,
                            end = CourseEnd.Never,
                            times = listOf(IntakeTime(LocalTime(8, 0), 1000)),
                        ),
                    ),
                ),
            )
            assertEquals(
                listOf("bad-end", "bad-repeat", "bad-unit"),
                db.texts(
                    "SELECT id FROM intake_item " +
                        "WHERE id IN ('bad-unit', 'bad-repeat', 'bad-end') ORDER BY id",
                ),
            )
            assertEquals(
                listOf("MYSTERY_UNIT"),
                db.texts("SELECT repeat_unit FROM intake_plan WHERE item_id = 'bad-repeat'"),
            )
            assertEquals(
                listOf("MYSTERY_END"),
                db.texts("SELECT end_kind FROM intake_plan WHERE item_id = 'bad-end'"),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun unknownDeviceSettingKeysAndBrokenValuesReadAsDefaults() = runTest {
        val db = open()
        try {
            db.exec(
                "INSERT INTO device_setting (`key`, `value`) VALUES ('unknown_key', 'garbage')",
            )
            db.exec(
                "INSERT INTO setting (`key`, `value`) VALUES " +
                    "('rest_seconds', 'garbage'), ('theme', 'MYSTERY_THEME'), " +
                    "('weight_unit', 'MYSTERY_UNIT'), ('intake_reminder_mode', 'MYSTERY_MODE')",
            )
            val repository = SettingRepository(db)
            assertEquals(AppSettings(), repository.settings.first())
            assertEquals(NotificationSettings(), repository.notifications.first())
            assertTrue(repository.intakeSnoozes().isEmpty())
            assertEquals(
                listOf("unknown_key=garbage"),
                db.texts("SELECT `key` || '=' || `value` FROM device_setting"),
            )
            assertEquals(
                listOf("MYSTERY_THEME"),
                db.texts("SELECT `value` FROM setting WHERE `key` = 'theme'"),
            )
        } finally {
            db.close()
        }
    }
}
