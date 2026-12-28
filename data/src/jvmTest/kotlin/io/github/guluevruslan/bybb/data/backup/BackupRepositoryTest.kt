package io.github.guluevruslan.bybb.data.backup

import androidx.room3.PooledConnection
import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.room3.useWriterConnection
import androidx.sqlite.SQLITE_DATA_BLOB
import androidx.sqlite.SQLITE_DATA_FLOAT
import androidx.sqlite.SQLITE_DATA_INTEGER
import androidx.sqlite.SQLITE_DATA_NULL
import androidx.sqlite.SQLITE_DATA_TEXT
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.data.BodyRepository
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.CollectedFlow
import io.github.guluevruslan.bybb.data.DATABASE_VERSION
import io.github.guluevruslan.bybb.data.DeviceSettingEntity
import io.github.guluevruslan.bybb.data.ExerciseRepository
import io.github.guluevruslan.bybb.data.FoodRepository
import io.github.guluevruslan.bybb.data.IntakeRepository
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.NormRepository
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.data.databaseTest
import io.github.guluevruslan.bybb.data.openSnapshotFile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class BackupRepositoryTest {
    private lateinit var folder: File
    private lateinit var files: JcaBackupFiles
    private val crypto = JcaBackupCrypto()
    private val now = 1_700_000_000_000L
    private val day = LocalDate(2026, 1, 1)

    @BeforeTest
    fun setUp() {
        folder = Files.createTempDirectory("bybb-backup-test").toFile()
        files = JcaBackupFiles(folder)
    }

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    private fun openDatabase(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun repository(
        db: BybbDatabase,
        dispatcher: CoroutineDispatcher,
    ): BackupRepository = BackupRepository(
        database = db,
        crypto = crypto,
        files = files,
        now = { now },
        openSnapshot = ::openSnapshotFile,
        iterations = BackupFormat.MIN_ITERATIONS,
        dispatcher = dispatcher,
    )

    private suspend fun seedAllTables(db: BybbDatabase) {
        db.useWriterConnection { conn ->
            conn.exec(
                "INSERT INTO exercise (id, name, section, muscle_group, kind, figure, color, archived) " +
                    "VALUES ('own:e1', 'Backup Push-up', 'EXERCISE', 'CHEST', 'WEIGHT_REPS', 'pushup', 2047958, 0)",
            )
            conn.exec(
                "INSERT INTO exercise_note (exercise_id, note) VALUES ('own:e1', 'Elbows in')",
            )
            conn.exec(
                "INSERT INTO program (id, name, color, position, repeat_kind, every_days, start_minutes, " +
                    "reminder_kind, reminder_before_minutes, reminder_at_minutes, notify_during) " +
                    "VALUES ('p1', 'Backup Program', 2047958, 0, 'EVERY_DAYS', 2, 480, 'BEFORE', 30, NULL, 0)",
            )
            conn.exec(
                "INSERT INTO program_weekday (program_id, weekday, start_minutes) VALUES ('p1', 1, 480)",
            )
            conn.exec("INSERT INTO program_month_day (program_id, month_day) VALUES ('p1', 5)")
            conn.exec("INSERT INTO program_skip (program_id, day) VALUES ('p1', 2)")
            conn.exec(
                "INSERT INTO program_item (id, program_id, exercise_id, position, rest_seconds, " +
                    "weight_step_grams, prep_seconds, planned_minutes) " +
                    "VALUES ('pi1', 'p1', 'own:e1', 0, 90, 2500, 30, 40)",
            )
            conn.exec(
                "INSERT INTO workout (id, program_id, name, color, started_at, offset_seconds, " +
                    "finished_at, rest_ends_at, note, notify_during) " +
                    "VALUES ('w1', 'p1', 'Backup Workout', 2047958, 1700000000000, 3600, " +
                    "1700000300000, 1700000250000, 'Solid', 1)",
            )
            conn.exec(
                "INSERT INTO workout_item (id, workout_id, exercise_id, position, rest_seconds, " +
                    "weight_step_grams, prep_seconds, planned_minutes, activity_seconds, " +
                    "activity_running_since, set_timer_started_at, set_timer_goal_seconds, " +
                    "set_timer_meters, set_timer_warm_up, done) " +
                    "VALUES ('wi1', 'w1', 'own:e1', 0, 90, 2500, 30, 40, 60, NULL, NULL, 120, NULL, 1, 1)",
            )
            conn.exec(
                "INSERT INTO workout_set (id, workout_item_id, position, warm_up, weight_grams, " +
                    "reps, seconds, meters, logged_at) " +
                    "VALUES ('ws1', 'wi1', 0, 0, 60000, 8, NULL, NULL, 1700000200000)",
            )
            conn.exec(
                "INSERT INTO workout_set (id, workout_item_id, position, warm_up, weight_grams, " +
                    "reps, seconds, meters, logged_at) " +
                    "VALUES ('ws2', 'wi1', 1, 1, 40000, 10, NULL, NULL, 1700000100000)",
            )
            conn.exec(
                "INSERT INTO setting (\"key\", \"value\") VALUES ('rest_seconds', '90')",
            )
            conn.exec(
                "INSERT INTO device_setting (\"key\", \"value\") VALUES ('notifications_asked', '0')",
            )
            conn.exec(
                "INSERT INTO device_setting (\"key\", \"value\") VALUES ('reminders_checked_at', '1000')",
            )
            conn.exec(
                "INSERT INTO device_setting (\"key\", \"value\") VALUES ('intake_snoozes', '2026-01-02|08:30|1000')",
            )
            conn.exec(
                "INSERT INTO device_setting (\"key\", \"value\") VALUES ('intake_checked_at', '2000')",
            )
            conn.exec(
                "INSERT INTO body_record (metric, day, value) VALUES ('WEIGHT', 20500, 75500)",
            )
            conn.exec(
                "INSERT INTO food_product (id, name, kcal_tenths, protein_dg, fat_dg, carbs_dg, " +
                    "archived, brand) " +
                    "VALUES ('own:prod1', 'Backup Product', 150, 100, 50, 200, 0, 'Brand')",
            )
            conn.exec(
                "INSERT INTO food_dish (id, name, total_weight_dg, servings, archived) " +
                    "VALUES ('dish1', 'Backup Dish', NULL, 1, 0)",
            )
            conn.exec(
                "INSERT INTO food_dish_part (dish_id, position, food_ref, name, amount_dg, " +
                    "kcal_tenths, protein_dg, fat_dg, carbs_dg, unit) " +
                    "VALUES ('dish1', 0, 'own:prod1', 'Backup Product', 100, 150, 100, 50, 200, NULL)",
            )
            conn.exec(
                "INSERT INTO food_entry (id, day, meal, position, food_ref, name, state, amount_dg, " +
                    "kcal_tenths, protein_dg, fat_dg, carbs_dg, total_kcal_tenths, " +
                    "total_protein_dg, total_fat_dg, total_carbs_dg, meal_kind, created_at, unit, " +
                    "unit_amount_dg, unit_weighted) " +
                    "VALUES ('fe1', 20500, 'Breakfast', 0, 'own:prod1', 'Backup Product', NULL, 100, " +
                    "150, 100, 50, 200, NULL, NULL, NULL, NULL, 'BREAKFAST', 1700000000000, " +
                    "NULL, NULL, 1)",
            )
            conn.exec(
                "INSERT INTO food_day (day, choice, norm_id, own_meals, saved_name, saved_color, " +
                    "saved_protein_g, saved_fat_g, saved_carbs_g, saved) " +
                    "VALUES (20500, NULL, NULL, 1, NULL, NULL, NULL, NULL, NULL, 0)",
            )
            conn.exec(
                "INSERT INTO food_day_meal (day, position, name, kind) " +
                    "VALUES (20500, 0, 'Breakfast', 'BREAKFAST')",
            )
            conn.exec(
                "INSERT INTO food_day_meal (day, position, name, kind) " +
                    "VALUES (20500, 1, 'Brunch', NULL)",
            )
            conn.exec(
                "INSERT INTO food_day_skipped_meal (day, name) VALUES (20500, 'Snack')",
            )
            conn.exec(
                "INSERT INTO meal_list (id, name, position) " +
                    "VALUES ('ml1', 'Backup Meals', 0)",
            )
            conn.exec(
                "INSERT INTO meal_list_item (meal_list_id, position, name, kind) " +
                    "VALUES ('ml1', 0, 'Breakfast', 'BREAKFAST')",
            )
            conn.exec(
                "INSERT INTO meal_list_item (meal_list_id, position, name, kind) " +
                    "VALUES ('ml1', 1, 'Brunch', NULL)",
            )
            conn.exec(
                "INSERT INTO food_norm (id, name, color, protein_g, fat_g, carbs_g, meal_list_id, " +
                    "rule, weekdays, training, rest, priority, position) " +
                    "VALUES ('norm1', 'Backup Norm', 2047958, 100, 50, 200, 'ml1', 'EVERY_DAY', " +
                    "0, 0, 0, 1700000000000, 0)",
            )
            conn.exec(
                "INSERT INTO food_norm_date (norm_id, day) VALUES ('norm1', 20500)",
            )
            conn.exec(
                "INSERT INTO intake_item (id, name, unit, finished_from_day, position, remind, " +
                    "remind_every_minutes, remind_mode, night_repeats, show_name, remind_before_minutes) " +
                    "VALUES ('in1', 'Backup Supplement', 'TABLET', NULL, 0, 1, " +
                    "480, 'REPEAT', 0, 1, 30)",
            )
            conn.exec(
                "INSERT INTO intake_plan (item_id, from_day, start_day, repeat_kind, weekdays, " +
                    "every_days, breaks_on, breaks_off, repeat_unit, end_kind, end_count, end_unit, end_day) " +
                    "VALUES ('in1', 20500, 20500, 'EVERY_DAY', 0, NULL, NULL, NULL, NULL, 'NEVER', NULL, NULL, NULL)",
            )
            conn.exec(
                "INSERT INTO intake_time (item_id, from_day, time_minutes, amount_milli, meal) " +
                    "VALUES ('in1', 20500, 480, 1000, 'AFTER')",
            )
            conn.exec(
                "INSERT INTO intake_pause (item_id, from_day, to_day) VALUES ('in1', 20501, NULL)",
            )
            conn.exec(
                "INSERT INTO intake_record (item_id, day, time_minutes, status, amount_milli, " +
                    "taken_at, taken_offset_seconds) " +
                    "VALUES ('in1', 20500, 480, 'TAKEN', 1000, 1700000000000, 3600)",
            )
        }
    }

    @Test
    fun roundTripRestoresEveryTable() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val tables = db.useReaderConnection { it.userTablesForTest() }
            val missing = tables.filter { it !in SEEDED_TABLES }
            assertTrue(
                missing.isEmpty(),
                "Add seed data in seedAllTables for tables: $missing",
            )
            val expected = dumpAllTables(db)
            val repo = repository(db, dispatcher)
            val bytes = repo.create(null)

            mutateLive(db)
            assertEquals(BackupCounts(2, 1, 1, 1, 1), repo.currentCounts())

            val opened = assertIs<BackupOpen.Ready>(repo.open(bytes, null))
            assertEquals(
                BackupPreview(now, BackupCounts(1, 1, 1, 1, 1)),
                opened.preview,
            )
            repo.restore(opened.handle)
            assertEquals(expected, dumpAllTables(db))
            assertEquals(false, db.programDao().byId("p1")?.notifyDuring)
            assertEquals(true, db.workoutDao().byId("w1")?.notifyDuring)
            repo.discard(opened.handle)
            assertTrue(files.list().isEmpty(), "Leftover files: ${files.list()}")
        } finally {
            db.close()
        }
    }

    @Test
    fun backupKeepsProgramFigure() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            val programs = ProgramRepository(db)
            val color = ProgramColor(0x1F3FD6)
            val id = programs.create(
                NewProgram("Figure", color, null, emptyList(), figure = "curl"),
            )
            val repo = repository(db, dispatcher)
            val bytes = repo.create(null)
            programs.setFigure(id, "row")
            assertEquals("row", programs.program(id).first()?.figure)

            val ready = assertIs<BackupOpen.Ready>(repo.open(bytes, null))
            repo.restore(ready.handle)
            repo.discard(ready.handle)

            assertEquals("curl", programs.program(id).first()?.figure)
        } finally {
            db.close()
        }
    }

    @Test
    fun restoreReplacesNewerData() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val expected = dumpAllTables(db)
            val repo = repository(db, dispatcher)
            val bytes = repo.create(null)
            mutateLive(db)

            val ready = assertIs<BackupOpen.Ready>(repo.open(bytes, null))
            repo.restore(ready.handle)
            repo.discard(ready.handle)

            assertEquals(expected, dumpAllTables(db))
            assertEquals("90", db.settingDao().value("rest_seconds"))
            assertEquals(1, db.programDao().all().first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun flowsOfAllRepositoriesEmitRestoredData() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        val stops = mutableListOf<suspend () -> Unit>()
        try {
            seedAllTables(db)
            val repo = repository(db, dispatcher)
            val bytes = repo.create(null)
            mutateLive(db)

            val programRepository = ProgramRepository(db)
            val exerciseRepository = ExerciseRepository(db)
            val settingRepository = SettingRepository(db)
            val bodyRepository = BodyRepository(db, today = { day })
            val workoutRepository = WorkoutRepository(db, now = { Instant.fromEpochMilliseconds(now) })
            val foodRepository = FoodRepository(db, now = { now }, today = { day })
            val normRepository = NormRepository(db, today = { day })
            val intakeRepository = IntakeRepository(db)

            fun <T> start(flow: Flow<T>): CollectedFlow<T> {
                val channel = Channel<T>(Channel.UNLIMITED)
                val job = launch(Dispatchers.IO) { flow.collect { channel.send(it) } }
                val collected = CollectedFlow(channel, job)
                stops.add { collected.stop() }
                return collected
            }

            val programs = start(programRepository.programs)
            val exercises = start(exerciseRepository.own)
            val settings = start(settingRepository.settings)
            val bodyRecords = start(bodyRepository.records)
            val workoutHistory = start(workoutRepository.history)
            val exerciseNotes = start(workoutRepository.exerciseNotes)
            val products = start(foodRepository.products)
            val norms = start(normRepository.norms)
            val intakeItems = start(intakeRepository.items)

            programs.await { list -> list.singleOrNull { it.id == "p1" }?.name == "Newer Program" }
            exercises.await { list -> list.any { it.id == "own:e1" && it.nameEn == "Changed Exercise" } }
            settings.await { value -> value.restSeconds == 120 }
            bodyRecords.await { list -> list.singleOrNull()?.value == 80000 }
            workoutHistory.await { list -> list.any { it.id == "w1" && it.name == "Changed Workout" } }
            exerciseNotes.await { map -> map["own:e1"] == "Changed Note" }
            products.await { list -> list.any { it.id == "own:prod1" && it.name == "Changed Product" } }
            norms.await { list -> list.any { it.id == "norm1" && it.name == "Changed Norm" } }
            intakeItems.await { list -> list.any { it.id == "in1" && it.name == "Changed Supplement" } }

            val ready = assertIs<BackupOpen.Ready>(repo.open(bytes, null))
            repo.restore(ready.handle)
            repo.discard(ready.handle)

            assertEquals(
                "Backup Program",
                programs.await { list -> list.singleOrNull { it.id == "p1" }?.name == "Backup Program" }
                    .single { it.id == "p1" }.name,
            )
            assertTrue(
                exercises.await { list -> list.any { it.id == "own:e1" && it.nameEn == "Backup Push-up" } }
                    .any { it.id == "own:e1" && it.nameEn == "Backup Push-up" },
            )
            assertEquals(AppSettings(restSeconds = 90), settings.await { it.restSeconds == 90 })
            assertEquals(75500, bodyRecords.await { list -> list.singleOrNull()?.value == 75500 }.single().value)
            assertTrue(
                workoutHistory.await { list -> list.any { it.id == "w1" && it.name == "Backup Workout" } }
                    .any { it.id == "w1" && it.name == "Backup Workout" },
            )
            assertEquals("Elbows in", exerciseNotes.await { map -> map["own:e1"] == "Elbows in" }["own:e1"])
            assertTrue(
                products.await { list -> list.any { it.id == "own:prod1" && it.name == "Backup Product" } }
                    .any { it.id == "own:prod1" && it.name == "Backup Product" },
            )
            assertTrue(
                norms.await { list -> list.any { it.id == "norm1" && it.name == "Backup Norm" } }
                    .any { it.id == "norm1" && it.name == "Backup Norm" },
            )
            val restoredIntake = intakeItems.await { list ->
                list.any { it.id == "in1" && it.name == "Backup Supplement" }
            }.single { it.id == "in1" }
            assertEquals("Backup Supplement", restoredIntake.name)
            assertEquals(
                MealRelation.AFTER,
                restoredIntake.plans.single().times.single().meal,
            )
        } finally {
            stops.forEach { it() }
            db.close()
        }
    }

    @Test
    fun deviceSettingSurvivesRestoreAndIsNotInBackup() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val repo = repository(db, dispatcher)
            val bytes = repo.create(null)

            val decoded = assertIs<BackupFormat.DecodeResult.Decoded>(
                BackupFormat.decode(bytes, null, crypto),
            )
            val scratch = File(folder, "snapshot-check.db")
            scratch.writeBytes(decoded.payload)
            val connection = BundledSQLiteDriver().open(scratch.absolutePath)
            try {
                val statement = connection.prepare("SELECT COUNT(*) FROM device_setting")
                try {
                    assertTrue(statement.step())
                    assertEquals(0L, statement.getLong(0))
                } finally {
                    statement.close()
                }
            } finally {
                connection.close()
                scratch.delete()
            }

            db.useWriterConnection { conn ->
                conn.exec("UPDATE device_setting SET \"value\" = 'changed' WHERE \"key\" = 'notifications_asked'")
                conn.exec("INSERT INTO device_setting (\"key\", \"value\") VALUES ('calendar_kind', 'NUTRITION')")
                conn.exec("DELETE FROM device_setting WHERE \"key\" = 'intake_snoozes'")
            }

            val ready = assertIs<BackupOpen.Ready>(repo.open(bytes, null))
            repo.restore(ready.handle)
            repo.discard(ready.handle)

            assertEquals("changed", db.deviceSettingDao().value("notifications_asked"))
            assertEquals("NUTRITION", db.deviceSettingDao().value("calendar_kind"))
            assertNull(db.deviceSettingDao().value("intake_snoozes"))
            assertEquals("90", db.settingDao().value("rest_seconds"))
        } finally {
            db.close()
        }
    }

    @Test
    fun clearedDeviceSettingsLeaveNoBytesInTheSnapshot() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val marker = "device-only-marker-9f3a7c2e"
            db.deviceSettingDao().put(DeviceSettingEntity("marker", marker))
            val repo = repository(db, dispatcher)
            val bytes = repo.create(null)

            val decoded = assertIs<BackupFormat.DecodeResult.Decoded>(
                BackupFormat.decode(bytes, null, crypto),
            )
            val text = decoded.payload.toString(Charsets.ISO_8859_1)
            assertFalse(text.contains(marker))
            assertEquals(marker, db.deviceSettingDao().value("marker"))
        } finally {
            db.close()
        }
    }

    @Test
    fun unfinishedWorkoutInFileIsLeftOutAndSettingsStay() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            db.useWriterConnection { conn ->
                conn.exec(
                    "INSERT INTO workout (id, program_id, name, color, started_at, offset_seconds, " +
                        "finished_at, rest_ends_at, note) " +
                        "VALUES ('w-run', 'p1', 'Running', 2047958, 1700001000000, 0, NULL, NULL, '')",
                )
                conn.exec(
                    "INSERT INTO workout_item (id, workout_id, exercise_id, position, rest_seconds, " +
                        "weight_step_grams, prep_seconds, planned_minutes, activity_seconds, " +
                        "activity_running_since, set_timer_started_at, set_timer_goal_seconds, " +
                        "set_timer_meters, set_timer_warm_up, done) " +
                        "VALUES ('wi-run', 'w-run', 'own:e1', 0, NULL, NULL, NULL, NULL, 0, NULL, " +
                        "NULL, NULL, NULL, 0, 0)",
                )
                conn.exec(
                    "INSERT INTO workout_set (id, workout_item_id, position, warm_up, weight_grams, " +
                        "reps, seconds, meters, logged_at) " +
                        "VALUES ('ws-run', 'wi-run', 0, 0, 50000, 5, NULL, NULL, 1700001100000)",
                )
            }
            val repo = repository(db, dispatcher)
            val bytes = repo.create(null)

            // The phone finishes its workout and changes its own settings after the backup.
            db.useWriterConnection { conn ->
                conn.exec("DELETE FROM workout_set WHERE id = 'ws-run'")
                conn.exec("DELETE FROM workout_item WHERE id = 'wi-run'")
                conn.exec("DELETE FROM workout WHERE id = 'w-run'")
                conn.exec("DELETE FROM device_setting WHERE \"key\" = 'notifications_asked'")
                conn.exec("UPDATE device_setting SET \"value\" = '9999' WHERE \"key\" = 'reminders_checked_at'")
                conn.exec(
                    "UPDATE device_setting SET \"value\" = '2026-03-04|09:00|5000' " +
                        "WHERE \"key\" = 'intake_snoozes'",
                )
                conn.exec("UPDATE device_setting SET \"value\" = '8888' WHERE \"key\" = 'intake_checked_at'")
                conn.exec("UPDATE setting SET \"value\" = '120' WHERE \"key\" = 'rest_seconds'")
            }

            val ready = assertIs<BackupOpen.Ready>(repo.open(bytes, null))
            repo.restore(ready.handle)
            repo.discard(ready.handle)

            assertNull(db.workoutDao().byId("w-run"))
            assertNull(db.workoutDao().item("wi-run"))
            assertNull(db.workoutDao().set("ws-run"))
            assertNotNull(db.workoutDao().byId("w1"))
            assertNotNull(db.workoutDao().item("wi1"))
            assertNotNull(db.workoutDao().set("ws1"))
            assertNull(db.deviceSettingDao().value("notifications_asked"))
            assertEquals("9999", db.deviceSettingDao().value("reminders_checked_at"))
            assertEquals("2026-03-04|09:00|5000", db.deviceSettingDao().value("intake_snoozes"))
            assertEquals("8888", db.deviceSettingDao().value("intake_checked_at"))
            assertEquals("90", db.settingDao().value("rest_seconds"))
        } finally {
            db.close()
        }
    }

    @Test
    fun restoreIsRefusedWhileWorkoutIsRunning() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val repo = repository(db, dispatcher)
            val bytes = repo.create(null)
            val ready = assertIs<BackupOpen.Ready>(repo.open(bytes, null))

            db.useWriterConnection { conn ->
                conn.exec(
                    "INSERT INTO workout (id, program_id, name, color, started_at, offset_seconds, " +
                        "finished_at, rest_ends_at, note) " +
                        "VALUES ('w-run', 'p1', 'Running', 2047958, 1700001000000, 0, NULL, NULL, '')",
                )
            }
            val before = dumpAllTables(db)

            assertFailsWith<IllegalStateException> { repo.restore(ready.handle) }
            assertEquals(before, dumpAllTables(db))
            repo.discard(ready.handle)
        } finally {
            db.close()
        }
    }

    @Test
    fun encryptedBackupNeedsRightPasswordAndHidesPlainNames() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val expected = dumpAllTables(db)
            val repo = repository(db, dispatcher)
            val bytes = repo.create("secret1")

            val text = bytes.toString(Charsets.ISO_8859_1)
            assertFalse(text.contains("Backup Program"))
            assertFalse(text.contains("Backup Push-up"))
            assertFalse(text.contains("Backup Supplement"))

            assertEquals(BackupOpen.NeedsPassword, repo.open(bytes, null))
            assertEquals(BackupOpen.WrongPassword, repo.open(bytes, "secret2"))
            assertEquals(BackupOpen.WrongPassword, repo.open(bytes, ""))
            assertEquals(BackupOpen.WrongPassword, repo.open(bytes, "12345"))
            assertEquals(expected, dumpAllTables(db))
            assertTrue(files.list().isEmpty())

            val ready = assertIs<BackupOpen.Ready>(repo.open(bytes, "secret1"))
            mutateLive(db)
            repo.restore(ready.handle)
            assertEquals(expected, dumpAllTables(db))
            repo.discard(ready.handle)
            assertTrue(files.list().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun shortPasswordIsRejected() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            val repo = repository(db, dispatcher)
            assertFailsWith<IllegalArgumentException> { repo.create("12345") }
            assertTrue(files.list().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun damagedCutRandomAndForeignFilesChangeNothing() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val before = dumpAllTables(db)
            val repo = repository(db, dispatcher)
            val plain = repo.create(null)
            val encrypted = repo.create("secret1")

            val cases = listOf<Pair<ByteArray, String?>>(
                ByteArray(0) to null,
                ByteArray(64) { (it * 3).toByte() } to null,
                (byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()) + ByteArray(120)) to null,
                plain.copyOf(plain.size - 10) to null,
                flip(plain, 0) to null,
                flip(plain, 10) to null,
                flip(plain, 25) to null,
                flip(plain, plain.size - 1) to null,
                encrypted.copyOf(encrypted.size - 6) to "secret1",
                flip(encrypted, 0) to "secret1",
                flip(encrypted, 20) to "secret1",
                flip(encrypted, 31) to "secret1",
                flip(encrypted, 60) to "secret1",
                flip(encrypted, encrypted.size - 1) to "secret1",
            )
            for ((bytes, password) in cases) {
                val result = repo.open(bytes, password)
                assertFalse(result is BackupOpen.Ready, "Unexpected Ready for a damaged file")
                assertTrue(result is BackupOpen.Damaged || result is BackupOpen.WrongPassword)
                assertEquals(before, dumpAllTables(db))
                assertTrue(files.list().isEmpty())
            }

            // Build a structurally valid encrypted container and then break its iteration count.
            val brokenIterations = BackupFormat.encode(now, ByteArray(32) { it.toByte() }, "secret1", crypto)
            brokenIterations.writeInt(22, BackupFormat.MIN_ITERATIONS - 1)
            assertEquals(BackupOpen.Damaged, repo.open(brokenIterations, "secret1"))
            brokenIterations.writeInt(22, BackupFormat.MAX_ITERATIONS + 1)
            assertEquals(BackupOpen.Damaged, repo.open(brokenIterations, "secret1"))
            assertEquals(before, dumpAllTables(db))
            assertTrue(files.list().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun snapshotUserVersionBelowOneIsDamaged() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val before = dumpAllTables(db)
            val repo = repository(db, dispatcher)
            val plain = repo.create(null)
            val decoded = assertIs<BackupFormat.DecodeResult.Decoded>(
                BackupFormat.decode(plain, null, crypto),
            )
            val zeroVersion = decoded.payload.copyOf()
            zeroVersion.writeInt(60, 0)
            val zeroSnapshot = BackupFormat.encode(now, zeroVersion, null, crypto)
            assertEquals(BackupOpen.Damaged, repo.open(zeroSnapshot, null))
            assertEquals(before, dumpAllTables(db))
            assertTrue(files.list().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun higherFormatVersionAndHigherUserVersionAreTooNew() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val before = dumpAllTables(db)
            val repo = repository(db, dispatcher)
            val plain = repo.create(null)
            val encrypted = repo.create("secret1")

            val futurePlain = plain.copyOf().also { it[4] = 2 }
            val futureEncrypted = encrypted.copyOf().also { it[4] = 2 }
            assertEquals(BackupOpen.TooNew, repo.open(futurePlain, null))
            assertEquals(BackupOpen.TooNew, repo.open(futureEncrypted, "secret1"))
            val futureFlag = plain.copyOf().also { it[5] = 2 }
            assertEquals(BackupOpen.TooNew, repo.open(futureFlag, null))
            assertEquals(before, dumpAllTables(db))
            assertTrue(files.list().isEmpty())

            val decoded = assertIs<BackupFormat.DecodeResult.Decoded>(
                BackupFormat.decode(plain, null, crypto),
            )
            val newerPayload = decoded.payload.copyOf()
            newerPayload.writeInt(60, DATABASE_VERSION + 1)
            val newerSnapshot = BackupFormat.encode(now, newerPayload, null, crypto)
            assertEquals(BackupOpen.TooNew, repo.open(newerSnapshot, null))
            assertEquals(before, dumpAllTables(db))
            assertTrue(files.list().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenForeignKeyInFileRollsBackAndKeepsOldData() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val before = dumpAllTables(db)
            val repo = repository(db, dispatcher)
            val plain = repo.create(null)
            val decoded = assertIs<BackupFormat.DecodeResult.Decoded>(
                BackupFormat.decode(plain, null, crypto),
            )
            val scratch = File(folder, "scratch-edit.db")
            scratch.writeBytes(decoded.payload)
            val connection = BundledSQLiteDriver().open(scratch.absolutePath)
            try {
                connection.execSQL("PRAGMA foreign_keys = OFF")
                connection.execSQL(
                    "INSERT INTO workout_item (id, workout_id, exercise_id, position, rest_seconds, " +
                        "weight_step_grams, prep_seconds, planned_minutes, activity_seconds, " +
                        "activity_running_since, set_timer_started_at, set_timer_goal_seconds, " +
                        "set_timer_meters, set_timer_warm_up, done) " +
                        "VALUES ('broken', 'missing-workout', 'own:e1', 0, NULL, NULL, NULL, NULL, " +
                        "0, NULL, NULL, NULL, NULL, 0, 0)",
                )
            } finally {
                connection.close()
            }
            val brokenPayload = scratch.readBytes()
            scratch.delete()
            val broken = BackupFormat.encode(now, brokenPayload, null, crypto)

            val ready = assertIs<BackupOpen.Ready>(repo.open(broken, null))
            assertFailsWith<IllegalStateException> { repo.restore(ready.handle) }
            assertEquals(before, dumpAllTables(db))
            repo.discard(ready.handle)

            // The connection still works after the failed restore.
            val validReady = assertIs<BackupOpen.Ready>(repo.open(plain, null))
            mutateLive(db)
            repo.restore(validReady.handle)
            assertEquals(before, dumpAllTables(db))
            repo.discard(validReady.handle)
            assertTrue(files.list().isEmpty())
        } finally {
            db.close()
        }
    }

    private class WriteFailingFiles(
        private val delegate: BackupFiles,
    ) : BackupFiles by delegate {
        override fun write(path: String, bytes: ByteArray) {
            throw IOException("No space left on device")
        }
    }

    @Test
    fun fullDiskWhileWritingSnapshotIsUnavailableNotDamaged() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val before = dumpAllTables(db)
            val plainRepo = repository(db, dispatcher)
            val bytes = plainRepo.create(null)
            val fullRepo = BackupRepository(
                database = db,
                crypto = crypto,
                files = WriteFailingFiles(files),
                now = { now },
                openSnapshot = ::openSnapshotFile,
                iterations = BackupFormat.MIN_ITERATIONS,
                dispatcher = dispatcher,
            )

            assertEquals(BackupOpen.Unavailable, fullRepo.open(bytes, null))
            assertEquals(before, dumpAllTables(db))
            assertTrue(files.list().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun sqliteFullErrorWhileOpeningSnapshotIsUnavailable() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val before = dumpAllTables(db)
            val plainRepo = repository(db, dispatcher)
            val bytes = plainRepo.create(null)
            val fullRepo = BackupRepository(
                database = db,
                crypto = crypto,
                files = files,
                now = { now },
                openSnapshot = {
                    throw SQLiteException("Error code: 13, message: database or disk is full")
                },
                iterations = BackupFormat.MIN_ITERATIONS,
                dispatcher = dispatcher,
            )

            assertEquals(BackupOpen.Unavailable, fullRepo.open(bytes, null))
            assertEquals(before, dumpAllTables(db))
            assertTrue(files.list().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun restoreWhileWorkoutRunningThrowsWorkoutRunningException() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val repo = repository(db, dispatcher)
            val bytes = repo.create(null)
            val ready = assertIs<BackupOpen.Ready>(repo.open(bytes, null))
            db.useWriterConnection { conn ->
                conn.exec(
                    "INSERT INTO workout (id, program_id, name, color, started_at, offset_seconds, " +
                        "finished_at, rest_ends_at, note) " +
                        "VALUES ('w-run', 'p1', 'Running', 2047958, 1700001000000, 0, NULL, NULL, '')",
                )
            }
            assertFailsWith<WorkoutRunningException> { repo.restore(ready.handle) }
            repo.discard(ready.handle)
        } finally {
            db.close()
        }
    }

    @Test
    fun leftoversAreDeletedAtNextCreateOrOpen() = databaseTest {
        val dispatcher = Dispatchers.IO
        val db = openDatabase()
        try {
            seedAllTables(db)
            val repo = repository(db, dispatcher)
            val strayOne = File(folder, "stray-one.db").also { it.writeBytes(byteArrayOf(1, 2, 3)) }
            repo.create(null)
            assertFalse(strayOne.exists())

            val bytes = repo.create(null)
            val strayTwo = File(folder, "stray-two.db").also { it.writeBytes(byteArrayOf(4, 5, 6)) }
            val ready = assertIs<BackupOpen.Ready>(repo.open(bytes, null))
            assertFalse(strayTwo.exists())
            assertFalse(folder.listFiles().orEmpty().any { it.name == strayTwo.name })
            repo.discard(ready.handle)
            assertTrue(files.list().isEmpty())
        } finally {
            db.close()
        }
    }

    private suspend fun mutateLive(db: BybbDatabase) {
        db.useWriterConnection { conn ->
            conn.exec("UPDATE program SET name = 'Newer Program' WHERE id = 'p1'")
            conn.exec(
                "INSERT INTO program (id, name, color, position, repeat_kind, every_days, " +
                    "start_minutes, reminder_kind, reminder_before_minutes, reminder_at_minutes) " +
                    "VALUES ('p2', 'Newer Program 2', 0, 1, NULL, NULL, NULL, NULL, NULL, NULL)",
            )
            conn.exec("UPDATE setting SET \"value\" = '120' WHERE \"key\" = 'rest_seconds'")
            conn.exec("UPDATE body_record SET value = 80000 WHERE metric = 'WEIGHT'")
            conn.exec("UPDATE exercise_note SET note = 'Changed Note' WHERE exercise_id = 'own:e1'")
            conn.exec("UPDATE exercise SET name = 'Changed Exercise' WHERE id = 'own:e1'")
            conn.exec("UPDATE workout SET name = 'Changed Workout' WHERE id = 'w1'")
            conn.exec("UPDATE food_product SET name = 'Changed Product' WHERE id = 'own:prod1'")
            conn.exec("UPDATE food_norm SET name = 'Changed Norm' WHERE id = 'norm1'")
            conn.exec("UPDATE intake_item SET name = 'Changed Supplement' WHERE id = 'in1'")
        }
    }

    private suspend fun dumpAllTables(db: BybbDatabase): Map<String, List<String>> =
        db.useReaderConnection { conn ->
            conn.userTablesForTest().associateWith { table -> conn.dumpRows(table) }
        }

    private suspend fun <T> CollectedFlow<T>.await(predicate: (T) -> Boolean): T {
        while (true) {
            val value = channel.receive()
            if (predicate(value)) return value
        }
    }

    private fun flip(bytes: ByteArray, at: Int): ByteArray =
        bytes.copyOf().also { it[at] = (it[at].toInt() xor 0x40).toByte() }

    private fun ByteArray.writeInt(at: Int, value: Int) {
        this[at] = (value ushr 24).toByte()
        this[at + 1] = (value ushr 16).toByte()
        this[at + 2] = (value ushr 8).toByte()
        this[at + 3] = value.toByte()
    }

    private fun ByteArray.writeLong(at: Int, value: Long) {
        writeInt(at, (value ushr 32).toInt())
        writeInt(at + 4, value.toInt())
    }

    private companion object {
        val SEEDED_TABLES = setOf(
            "exercise",
            "exercise_note",
            "program",
            "program_weekday",
            "program_month_day",
            "program_skip",
            "program_item",
            "workout",
            "workout_item",
            "workout_set",
            "setting",
            "device_setting",
            "body_record",
            "food_product",
            "food_dish",
            "food_dish_part",
            "food_entry",
            "food_day",
            "food_day_meal",
            "food_day_skipped_meal",
            "food_norm",
            "food_norm_date",
            "meal_list",
            "meal_list_item",
            "intake_item",
            "intake_plan",
            "intake_time",
            "intake_pause",
            "intake_record",
        )
    }
}

private suspend fun PooledConnection.exec(sql: String) {
    usePrepared(sql) { statement -> statement.step() }
}

private suspend fun PooledConnection.userTablesForTest(): List<String> {
    val tables = mutableListOf<String>()
    usePrepared("SELECT name FROM sqlite_master WHERE type = 'table'") { statement ->
        while (statement.step()) {
            val name = statement.getText(0)
            if (name != "room_master_table" &&
                !name.startsWith("sqlite_") &&
                !name.startsWith("android_")
            ) {
                tables.add(name)
            }
        }
    }
    return tables
}

private suspend fun PooledConnection.dumpRows(table: String): List<String> {
    val rows = mutableListOf<String>()
    val quoted = "\"" + table.replace("\"", "\"\"") + "\""
    usePrepared("SELECT * FROM $quoted") { statement ->
        while (statement.step()) {
            val columns = (0 until statement.getColumnCount()).map { index ->
                when (statement.getColumnType(index)) {
                    SQLITE_DATA_NULL -> "NULL"
                    SQLITE_DATA_INTEGER -> "I:${statement.getLong(index)}"
                    SQLITE_DATA_FLOAT -> "F:${statement.getDouble(index)}"
                    SQLITE_DATA_TEXT -> "T:${statement.getText(index)}"
                    SQLITE_DATA_BLOB -> "B:${statement.getBlob(index).joinToString(",")}"
                    else -> "?:${statement.getText(index)}"
                }
            }
            rows.add(columns.joinToString("|"))
        }
    }
    rows.sort()
    return rows
}
