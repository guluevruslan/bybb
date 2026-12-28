package io.github.guluevruslan.bybb.data.golden

import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.body.isValidBirthDate
import io.github.guluevruslan.bybb.core.body.isValidHeight
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSnooze
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.data.BodyRepository
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.DATABASE_VERSION
import io.github.guluevruslan.bybb.data.ExerciseRepository
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.FoodRepository
import io.github.guluevruslan.bybb.data.IntakeRepository
import io.github.guluevruslan.bybb.data.NormRepository
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import io.github.guluevruslan.bybb.data.backup.BackupFormat
import io.github.guluevruslan.bybb.data.backup.BackupOpen
import io.github.guluevruslan.bybb.data.backup.BackupRepository
import io.github.guluevruslan.bybb.data.backup.JcaBackupCrypto
import io.github.guluevruslan.bybb.data.backup.JcaBackupFiles
import io.github.guluevruslan.bybb.data.databaseTest
import io.github.guluevruslan.bybb.data.openDatabaseFile
import io.github.guluevruslan.bybb.data.openSnapshotFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.toLocalDateTime
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Opens every golden database and backup with the current code and compares all values with expected.json. */
class GoldenDatabaseTest {
    private val goldenRoot = File(
        System.getProperty("bybb.goldenDir") ?: "src/jvmTest/resources/golden",
    )

    private val readToday = LocalDate(2099, 1, 1)

    private fun versionFolders(): List<File> =
        goldenRoot.listFiles().orEmpty()
            .filter { it.isDirectory && it.name.matches(Regex("v\\d+")) && File(it, "database.db").isFile }
            .sortedBy { it.name }

    @Suppress("UNCHECKED_CAST")
    private fun readExpected(dir: File): Map<String, List<Map<String, Any?>>> {
        val file = File(dir, "expected.json")
        assertTrue(file.isFile, "Missing ${file.path}")
        val root = Json.parse(file.readText(Charsets.UTF_8)) as Map<String, Any?>
        return root.mapValues { (_, value) ->
            (value as List<*>).map { row -> row as Map<String, Any?> }
        }
    }

    /**
     * Compares the tables and columns that expected.json knows: every expected row must be
     * present in the actual rows. Additional tables, columns and rows are allowed, so a
     * newer version with more tables or columns still matches the older expected file.
     */
    private fun assertExpectedContained(
        expected: Map<String, List<Map<String, Any?>>>,
        actual: Map<String, List<Map<String, Any?>>>,
        label: String,
    ) {
        for ((table, rows) in expected) {
            assertTrue(rows.isNotEmpty(), "$label: expected.json has no rows for $table")
            assertTrue(actual.containsKey(table), "$label: table $table is missing")
            val remaining = actual.getValue(table).toMutableList()
            for (row in rows) {
                val index = remaining.indexOfFirst { actualRow ->
                    row.all { (column, value) ->
                        actualRow.containsKey(column) && actualRow[column] == value
                    }
                }
                assertTrue(
                    index >= 0,
                    "$label: $table has no row matching ${Json.compact(row)}",
                )
                remaining.removeAt(index)
            }
        }
    }

    private suspend fun currentDatabaseVersion(): Long {
        val temp = Files.createTempDirectory("bybb-current-db").toFile()
        try {
            val db = openDatabaseFile(File(temp, "current.db").absolutePath)
            try {
                return userVersion(db)
            } finally {
                db.close()
            }
        } finally {
            temp.deleteRecursively()
        }
    }

    private fun raw(row: Map<String, Any?>, column: String): Any? {
        assertTrue(row.containsKey(column), "Expected row has no column '$column': ${Json.compact(row)}")
        return row[column]
    }

    private fun text(row: Map<String, Any?>, column: String): String? {
        val value = raw(row, column) ?: return null
        assertTrue(value is String, "Expected column '$column' is text: ${Json.compact(row)}")
        return value as String
    }

    private fun int(row: Map<String, Any?>, column: String): Int? {
        val value = raw(row, column) ?: return null
        assertTrue(value is Number, "Expected column '$column' is a number: ${Json.compact(row)}")
        return (value as Number).toInt()
    }

    private fun long(row: Map<String, Any?>, column: String): Long? {
        val value = raw(row, column) ?: return null
        assertTrue(value is Number, "Expected column '$column' is a number: ${Json.compact(row)}")
        return (value as Number).toLong()
    }

    private fun bool(row: Map<String, Any?>, column: String): Boolean =
        int(row, column)?.let { it != 0 } ?: error("Expected column '$column' is not null: ${Json.compact(row)}")

    private fun flag(row: Map<String, Any?>, column: String): Boolean? =
        int(row, column)?.let { it != 0 }

    private fun localTime(minutes: Int): LocalTime = LocalTime(minutes / 60, minutes % 60)

    private fun daysFromMask(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { mask and (1 shl (it.isoDayNumber - 1)) != 0 }.toSet()

    private fun expectedMode(raw: String?): ReminderMode {
        if (raw == null || raw == "once") return ReminderMode.Once
        val minutes = raw.toIntOrNull() ?: return ReminderMode.Once
        return runCatching { ReminderMode.Repeat(minutes) }.getOrDefault(ReminderMode.Once)
    }

    @Test
    fun goldenFolderOfCurrentVersionExists() {
        val dir = File(goldenRoot, "v$DATABASE_VERSION")
        for (name in listOf("database.db", "expected.json", "backup-plain.bybb", "backup-password.bybb")) {
            assertTrue(
                File(dir, name).isFile,
                "Missing golden file v$DATABASE_VERSION/$name",
            )
        }
    }

    @Test
    fun goldenFoldersExist() {
        val folders = versionFolders()
        assertTrue(folders.isNotEmpty(), "No golden folders in ${goldenRoot.path}")
        for (dir in folders) {
            assertTrue(File(dir, "expected.json").isFile, "${dir.name}: expected.json is missing")
            assertTrue(File(dir, "backup-plain.bybb").isFile, "${dir.name}: backup-plain.bybb is missing")
            assertTrue(File(dir, "backup-password.bybb").isFile, "${dir.name}: backup-password.bybb is missing")
        }
    }

    @Test
    fun goldenDatabasesOpenAndMatchExpected() = databaseTest {
        val currentVersion = currentDatabaseVersion()
        for (dir in versionFolders()) {
            val version = dir.name.removePrefix("v").toInt()
            val expected = readExpected(dir)
            val temp = Files.createTempDirectory("bybb-golden-db").toFile()
            try {
                val copy = File(temp, "database.db")
                File(dir, "database.db").copyTo(copy, overwrite = true)
                assertEquals(
                    version.toLong(),
                    fileUserVersion(copy),
                    "${dir.name}: version of the file before opening",
                )
                val db = openDatabaseFile(copy.absolutePath)
                try {
                    assertEquals(
                        currentVersion,
                        userVersion(db),
                        "${dir.name}: database version after opening",
                    )
                    val violations = foreignKeyViolations(db)
                    assertTrue(violations.isEmpty(), "${dir.name}: foreign keys: $violations")
                    assertExpectedContained(expected, dumpDatabase(db), "${dir.name} database.db")
                } finally {
                    db.close()
                }
            } finally {
                temp.deleteRecursively()
            }
        }
    }

    @Test
    fun goldenBackupsOpenRestoreAndMatchExpected() = databaseTest {
        val dispatcher = Dispatchers.IO
        val currentVersion = currentDatabaseVersion()
        for (dir in versionFolders()) {
            val expected = readExpected(dir)
            val backups = dir.listFiles().orEmpty()
                .filter { it.isFile && it.extension == "bybb" }
                .sortedBy { it.name }
            assertTrue(backups.isNotEmpty(), "${dir.name}: no backups")
            for (backup in backups) {
                val password = when (backup.name) {
                    "backup-plain.bybb" -> null
                    "backup-password.bybb" -> GoldenData.PASSWORD
                    else -> error("Unknown golden backup ${backup.name}")
                }
                val temp = Files.createTempDirectory("bybb-golden-backup").toFile()
                try {
                    val files = JcaBackupFiles(File(temp, "backup-files"))
                    val livePath = File(temp, "live.db")
                    val live = openDatabaseFile(livePath.absolutePath)
                    try {
                        GoldenData.insertLiveFiller(live)
                        val liveDevice = dumpDatabase(live)["device_setting"].orEmpty()
                        assertTrue(liveDevice.isNotEmpty(), "Live database is not filled")
                        val repository = BackupRepository(
                            database = live,
                            crypto = JcaBackupCrypto(),
                            files = files,
                            now = { GoldenData.CREATED_AT },
                            openSnapshot = ::openSnapshotFile,
                            iterations = BackupFormat.MIN_ITERATIONS,
                            dispatcher = dispatcher,
                        )
                        val opened = assertIs<BackupOpen.Ready>(
                            repository.open(backup.readBytes(), password),
                            "${dir.name}/${backup.name}",
                        )
                        try {
                            val snapshotDb = openSnapshotFile(opened.handle.path)
                            try {
                                assertEquals(
                                    currentVersion,
                                    userVersion(snapshotDb),
                                    "${backup.name}: snapshot version after opening",
                                )
                                val violations = foreignKeyViolations(snapshotDb)
                                assertTrue(violations.isEmpty(), "${backup.name}: foreign keys: $violations")
                                val snapshotTables = dumpDatabase(snapshotDb)
                                assertEquals(
                                    emptyList(),
                                    snapshotTables["device_setting"].orEmpty(),
                                    "${backup.name}: device_setting must not be in a backup",
                                )
                                assertExpectedContained(
                                    expected - "device_setting",
                                    snapshotTables - "device_setting",
                                    "${dir.name}/${backup.name} snapshot",
                                )
                            } finally {
                                snapshotDb.close()
                            }

                            repository.restore(opened.handle)
                            assertEquals(
                                currentVersion,
                                userVersion(live),
                                "${backup.name}: live version",
                            )
                            val violations = foreignKeyViolations(live)
                            assertTrue(violations.isEmpty(), "${backup.name}: live foreign keys: $violations")
                            val restored = dumpDatabase(live)
                            assertEquals(
                                liveDevice,
                                restored["device_setting"].orEmpty(),
                                "${backup.name}: device settings must survive restore",
                            )
                            assertExpectedContained(
                                expected - "device_setting",
                                restored - "device_setting",
                                "${dir.name}/${backup.name} restored",
                            )
                        } finally {
                            repository.discard(opened.handle)
                        }
                        assertTrue(files.list().isEmpty(), "Leftover backup files: ${files.list()}")
                    } finally {
                        live.close()
                    }
                } finally {
                    temp.deleteRecursively()
                }
            }
        }
    }

    @Test
    fun repositoriesReadGoldenDatabasesAndRestoredBackups() = databaseTest {
        val dispatcher = Dispatchers.IO
        for (dir in versionFolders()) {
            val expected = readExpected(dir)
            val temp = Files.createTempDirectory("bybb-golden-repo-db").toFile()
            try {
                val copy = File(temp, "database.db")
                File(dir, "database.db").copyTo(copy, overwrite = true)
                val db = openDatabaseFile(copy.absolutePath)
                try {
                    assertRepositoriesMatch(db, expected, "${dir.name} database.db")
                } finally {
                    db.close()
                }
            } finally {
                temp.deleteRecursively()
            }
            val backups = dir.listFiles().orEmpty()
                .filter { it.isFile && it.extension == "bybb" }
                .sortedBy { it.name }
            for (backup in backups) {
                val password = when (backup.name) {
                    "backup-plain.bybb" -> null
                    "backup-password.bybb" -> GoldenData.PASSWORD
                    else -> error("Unknown golden backup ${backup.name}")
                }
                val temp = Files.createTempDirectory("bybb-golden-repo-backup").toFile()
                try {
                    val files = JcaBackupFiles(File(temp, "backup-files"))
                    val live = openDatabaseFile(File(temp, "live.db").absolutePath)
                    try {
                        GoldenData.insertLiveFiller(live)
                        val repository = BackupRepository(
                            database = live,
                            crypto = JcaBackupCrypto(),
                            files = files,
                            now = { GoldenData.CREATED_AT },
                            openSnapshot = ::openSnapshotFile,
                            iterations = BackupFormat.MIN_ITERATIONS,
                            dispatcher = dispatcher,
                        )
                        val opened = assertIs<BackupOpen.Ready>(
                            repository.open(backup.readBytes(), password),
                            "${dir.name}/${backup.name}",
                        )
                        try {
                            repository.restore(opened.handle)
                            assertRepositoriesMatch(
                                live,
                                expected - "device_setting",
                                "${dir.name}/${backup.name} restored",
                            )
                        } finally {
                            repository.discard(opened.handle)
                        }
                    } finally {
                        live.close()
                    }
                } finally {
                    temp.deleteRecursively()
                }
            }
        }
    }

    private suspend fun assertRepositoriesMatch(
        db: BybbDatabase,
        expected: Map<String, List<Map<String, Any?>>>,
        label: String,
    ) {
        fun rows(table: String): List<Map<String, Any?>> = expected[table].orEmpty()

        val exercises = ExerciseRepository(db)
        val programs = ProgramRepository(db)
        val workouts = WorkoutRepository(db)
        val settings = SettingRepository(db)
        val body = BodyRepository(db, today = { readToday })
        val food = FoodRepository(db, today = { readToday })
        val norms = NormRepository(db, today = { readToday })
        val intake = IntakeRepository(db, zone = { GoldenData.ZONE })

        // Nothing is dropped: every visible row is read by its repository.
        val ownExercises = exercises.own.first()
        assertEquals(rows("exercise").size, ownExercises.size, "$label: own exercises")

        val expectedNotes = rows("exercise_note")
            .associate { text(it, "exercise_id")!! to text(it, "note")!! }
        assertEquals(expectedNotes, workouts.exerciseNotes.first(), "$label: exercise notes")

        val programList = programs.programs.first()
        assertEquals(rows("program").size, programList.size, "$label: programs")

        val finishedWorkoutRows = rows("workout").filter { raw(it, "finished_at") != null }
        val history = workouts.history.first()
        assertEquals(finishedWorkoutRows.size, history.size, "$label: finished workouts")
        assertEquals(
            finishedWorkoutRows.map { text(it, "id")!! }.toSet(),
            history.map { it.id }.toSet(),
            "$label: finished workout ids",
        )
        assertNull(workouts.running.first(), "$label: no workout is running")

        val entryRows = rows("food_entry")
        val entryDays = entryRows.map { int(it, "day")!! }.toSet()
        var readEntries = 0
        for (epochDay in entryDays) {
            val day = LocalDate.fromEpochDays(epochDay)
            val foodDay = food.day(day).first()
            val expectedCount = entryRows.count { int(it, "day") == epochDay }
            assertEquals(expectedCount, foodDay.entries.size, "$label: entries of $day")
            readEntries += foodDay.entries.size
        }
        assertEquals(entryRows.size, readEntries, "$label: entries total")

        val productList = food.products.first()
        assertEquals(
            rows("food_product").count { flag(it, "archived") == false },
            productList.size,
            "$label: products",
        )
        val dishList = food.dishes.first()
        assertEquals(
            rows("food_dish").count { flag(it, "archived") == false },
            dishList.size,
            "$label: dishes",
        )

        val normList = norms.norms.first()
        assertEquals(rows("food_norm").size, normList.size, "$label: norms")
        val mealLists = norms.mealLists.first()
        val visibleMealLists = rows("meal_list").count { list ->
            text(list, "id") != "plain" &&
                rows("meal_list_item").any { item -> text(item, "meal_list_id") == text(list, "id") }
        }
        assertEquals(visibleMealLists, mealLists.size, "$label: meal lists")
        val plainMeals = norms.plainMeals.first()
        val expectedPlain = rows("meal_list_item")
            .filter { text(it, "meal_list_id") == "plain" }
            .sortedBy { int(it, "position") }
            .map { text(it, "name") }
        assertEquals(expectedPlain, plainMeals, "$label: plain meals")

        val intakeItems = intake.items.first()
        assertEquals(rows("intake_item").size, intakeItems.size, "$label: supplements")

        val recordRows = rows("intake_record")
        val records = if (recordRows.isEmpty()) {
            emptyList()
        } else {
            val days = recordRows.map { int(it, "day")!! }
            intake.records(
                LocalDate.fromEpochDays(days.min()),
                LocalDate.fromEpochDays(days.max()),
            ).first()
        }
        assertEquals(recordRows.size, records.size, "$label: intake records")

        val bodyRecords = body.records.first()
        assertEquals(rows("body_record").size, bodyRecords.size, "$label: body records")

        // Programs: schedule and reminder of each program, items and skipped days.
        for (row in rows("program")) {
            val id = text(row, "id")!!
            val program = programList.firstOrNull { it.id == id }
                ?: error("$label: program $id is missing")
            assertEquals(text(row, "name"), program.name, "$label: name of program $id")
            assertEquals(int(row, "color"), program.color.rgb, "$label: color of program $id")
            assertEquals(
                flag(row, "notify_during"),
                program.notifyDuring,
                "$label: notify_during of program $id",
            )
            assertEquals(text(row, "figure"), program.figure, "$label: figure of program $id")
            val repeatKind = text(row, "repeat_kind")
            if (repeatKind == null) {
                assertNull(program.schedule, "$label: schedule of program $id")
            } else {
                val schedule = assertNotNull(program.schedule, "$label: schedule of program $id")
                val expectedRepeat = when (repeatKind) {
                    "WEEKLY" -> Repeat.Weekly(
                        rows("program_weekday")
                            .filter { text(it, "program_id") == id }
                            .associate { weekdayRow ->
                                val weekday = DayOfWeek.entries.first {
                                    it.isoDayNumber == int(weekdayRow, "weekday")
                                }
                                weekday to int(weekdayRow, "start_minutes")?.let(::localTime)
                            },
                    )
                    "EVERY_DAYS" -> Repeat.EveryDays(
                        int(row, "every_days")!!,
                        int(row, "start_minutes")?.let(::localTime),
                    )
                    "MONTHLY" -> Repeat.Monthly(
                        rows("program_month_day")
                            .filter { text(it, "program_id") == id }
                            .map { int(it, "month_day")!! }
                            .toSet(),
                        int(row, "start_minutes")?.let(::localTime),
                    )
                    else -> error("$label: unknown repeat kind $repeatKind")
                }
                assertEquals(expectedRepeat, schedule.repeat, "$label: repeat of program $id")
                val expectedReminder = when (val kind = text(row, "reminder_kind")) {
                    null -> Reminder.None
                    "BEFORE" -> Reminder.Before(int(row, "reminder_before_minutes")!!)
                    "AT" -> Reminder.At(localTime(int(row, "reminder_at_minutes")!!))
                    else -> error("$label: unknown reminder kind $kind")
                }
                assertEquals(expectedReminder, schedule.reminder, "$label: reminder of program $id")
            }
            val itemRows = rows("program_item")
                .filter { text(it, "program_id") == id }
                .sortedBy { int(it, "position") }
            assertEquals(itemRows.size, program.items.size, "$label: items of program $id")
            itemRows.forEachIndexed { index, itemRow ->
                val item = program.items[index]
                assertEquals(text(itemRow, "exercise_id"), item.exerciseId, "$label: item of program $id")
                assertEquals(int(itemRow, "rest_seconds"), item.restSeconds, "$label: item rest of program $id")
                assertEquals(
                    int(itemRow, "weight_step_grams"),
                    item.weightStepGrams,
                    "$label: item step of program $id",
                )
                assertEquals(int(itemRow, "prep_seconds"), item.prepSeconds, "$label: item prep of program $id")
                assertEquals(
                    int(itemRow, "planned_minutes"),
                    item.plannedMinutes,
                    "$label: item minutes of program $id",
                )
            }
            val skips = rows("program_skip")
                .filter { text(it, "program_id") == id }
                .map { LocalDate.fromEpochDays(int(it, "day")!!) }
                .toSet()
            assertEquals(skips, program.skippedDays, "$label: skipped days of program $id")
        }

        // Finished workouts: values and sets.
        for (row in finishedWorkoutRows) {
            val id = text(row, "id")!!
            val workout = assertNotNull(
                workouts.finishedWorkout(id).first(),
                "$label: finished workout $id",
            )
            assertEquals(text(row, "program_id"), workout.programId, "$label: program of workout $id")
            assertEquals(text(row, "name"), workout.name, "$label: name of workout $id")
            assertEquals(int(row, "color"), workout.color.rgb, "$label: color of workout $id")
            assertEquals(
                long(row, "started_at"),
                workout.startedAt.toEpochMilliseconds(),
                "$label: start of workout $id",
            )
            assertEquals(
                long(row, "finished_at"),
                workout.finishedAt.toEpochMilliseconds(),
                "$label: finish of workout $id",
            )
            assertEquals(int(row, "offset_seconds"), workout.offset.totalSeconds, "$label: offset of workout $id")
            assertEquals(text(row, "note"), workout.note, "$label: note of workout $id")
            assertEquals(flag(row, "notify_during"), workout.notifyDuring, "$label: notify of workout $id")
            val itemRows = rows("workout_item")
                .filter { text(it, "workout_id") == id }
                .sortedBy { int(it, "position") }
            assertEquals(itemRows.size, workout.items.size, "$label: items of workout $id")
            itemRows.forEachIndexed { index, itemRow ->
                val item = workout.items[index]
                assertEquals(text(itemRow, "id"), item.id, "$label: item id of workout $id")
                assertEquals(text(itemRow, "exercise_id"), item.exerciseId, "$label: exercise of workout $id")
                assertEquals(int(itemRow, "rest_seconds"), item.restSeconds, "$label: rest of workout $id")
                assertEquals(
                    int(itemRow, "weight_step_grams"),
                    item.weightStepGrams,
                    "$label: step of workout $id",
                )
                assertEquals(int(itemRow, "prep_seconds"), item.prepSeconds, "$label: prep of workout $id")
                assertEquals(
                    int(itemRow, "planned_minutes"),
                    item.plannedMinutes,
                    "$label: minutes of workout $id",
                )
                val setRows = rows("workout_set")
                    .filter { text(it, "workout_item_id") == item.id }
                    .sortedBy { int(it, "position") }
                assertEquals(setRows.size, item.sets.size, "$label: sets of item ${item.id}")
                setRows.forEachIndexed { setIndex, setRow ->
                    val set = item.sets[setIndex]
                    assertEquals(text(setRow, "id"), set.id, "$label: set id of item ${item.id}")
                    assertEquals(bool(setRow, "warm_up"), set.warmUp, "$label: set warm up of item ${item.id}")
                    assertEquals(
                        int(setRow, "weight_grams"),
                        set.values.weightGrams,
                        "$label: set weight of item ${item.id}",
                    )
                    assertEquals(int(setRow, "reps"), set.values.reps, "$label: set reps of item ${item.id}")
                    assertEquals(
                        int(setRow, "seconds"),
                        set.values.seconds,
                        "$label: set seconds of item ${item.id}",
                    )
                    assertEquals(int(setRow, "meters"), set.values.meters, "$label: set meters of item ${item.id}")
                }
            }
        }

        // Norms with their days.
        for (row in rows("food_norm")) {
            val id = text(row, "id")!!
            val norm = normList.firstOrNull { it.id == id } ?: error("$label: norm $id is missing")
            assertEquals(text(row, "name"), norm.name, "$label: name of norm $id")
            assertEquals(int(row, "color"), norm.color, "$label: color of norm $id")
            assertEquals(
                Macros(int(row, "protein_g")!!, int(row, "fat_g")!!, int(row, "carbs_g")!!),
                norm.macros,
                "$label: macros of norm $id",
            )
            assertEquals(text(row, "meal_list_id"), norm.mealListId, "$label: meal list of norm $id")
            assertEquals(long(row, "priority"), norm.taken, "$label: priority of norm $id")
            val expectedDays = when (val rule = text(row, "rule")) {
                "EVERY_DAY" -> NormDays.EveryDay
                "NONE" -> NormDays.None
                "WEEKDAYS" -> NormDays.Weekdays(daysFromMask(int(row, "weekdays")!!))
                "BY_TRAINING" -> NormDays.ByTraining(
                    training = bool(row, "training"),
                    rest = bool(row, "rest"),
                )
                "DATES" -> NormDays.Dates(
                    rows("food_norm_date")
                        .filter { text(it, "norm_id") == id }
                        .map { LocalDate.fromEpochDays(int(it, "day")!!) }
                        .toSet(),
                )
                else -> error("$label: unknown norm rule $rule")
            }
            assertEquals(expectedDays, norm.days, "$label: days of norm $id")
        }

        // Days of the diary: choice, own meals, skipped meals and the saved snapshot.
        for (row in rows("food_day")) {
            val epochDay = int(row, "day")!!
            val date = LocalDate.fromEpochDays(epochDay)
            val foodDay = food.day(date).first()
            val expectedChoice = when (val choice = text(row, "choice")) {
                null -> null
                "NONE" -> DayChoice.WithoutNorm
                "NORM" -> DayChoice.Norm(text(row, "norm_id")!!)
                else -> error("$label: unknown choice $choice")
            }
            assertEquals(expectedChoice, foodDay.choice, "$label: choice of $date")
            if (bool(row, "own_meals")) {
                val expectedMeals = rows("food_day_meal")
                    .filter { int(it, "day") == epochDay }
                    .sortedBy { int(it, "position") }
                    .map { text(it, "name")!! }
                assertEquals(expectedMeals, foodDay.meals, "$label: own meals of $date")
            } else {
                assertNull(foodDay.meals, "$label: own meals of $date")
            }
            val expectedSkipped = rows("food_day_skipped_meal")
                .filter { int(it, "day") == epochDay }
                .map { text(it, "name")!! }
                .toSet()
            assertEquals(expectedSkipped, foodDay.skippedMeals.toSet(), "$label: skipped meals of $date")
            if (bool(row, "saved")) {
                val savedName = text(row, "saved_name")
                val expectedSaved = if (savedName == null) {
                    SavedDay.NoNorm
                } else {
                    SavedDay.WithNorm(
                        SavedNorm(
                            name = savedName,
                            color = int(row, "saved_color")!!,
                            macros = Macros(
                                int(row, "saved_protein_g")!!,
                                int(row, "saved_fat_g")!!,
                                int(row, "saved_carbs_g")!!,
                            ),
                        ),
                    )
                }
                assertEquals(expectedSaved, foodDay.saved, "$label: saved norm of $date")
            } else {
                assertNull(foodDay.saved, "$label: saved norm of $date")
            }
        }

        // Intakes: item, plan, pause and the stored moment of a record.
        for (row in rows("intake_item")) {
            val id = text(row, "id")!!
            val item = intakeItems.firstOrNull { it.id == id }
                ?: error("$label: intake item $id is missing")
            assertEquals(text(row, "name"), item.name, "$label: name of intake $id")
            assertEquals(
                DoseUnit.entries.first { it.name == text(row, "unit") },
                item.unit,
                "$label: unit of intake $id",
            )
            assertEquals(
                int(row, "finished_from_day")?.let { LocalDate.fromEpochDays(it) },
                item.finishedOn,
                "$label: finished day of intake $id",
            )
            assertEquals(bool(row, "remind"), item.reminder.on, "$label: remind of intake $id")
            val expectedReminderMode = when (val mode = text(row, "remind_mode")) {
                null -> null
                "ONCE" -> ReminderMode.Once
                "REPEAT" -> ReminderMode.Repeat(int(row, "remind_every_minutes")!!)
                else -> error("$label: unknown remind mode $mode")
            }
            assertEquals(expectedReminderMode, item.reminder.mode, "$label: reminder mode of intake $id")
            assertEquals(
                bool(row, "night_repeats"),
                item.reminder.nightRepeats,
                "$label: night repeats of intake $id",
            )
            assertEquals(bool(row, "show_name"), item.reminder.showName, "$label: show name of intake $id")
            assertEquals(
                (row["remind_before_minutes"] as? Number)?.toInt(),
                item.reminder.beforeMinutes,
                "$label: remind before of intake $id",
            )
            val planRows = rows("intake_plan")
                .filter { text(it, "item_id") == id }
                .sortedBy { int(it, "from_day") }
            assertEquals(planRows.size, item.plans.size, "$label: plans of intake $id")
            planRows.forEachIndexed { index, planRow ->
                val plan = item.plans[index]
                val fromDay = int(planRow, "from_day")!!
                assertEquals(LocalDate.fromEpochDays(fromDay), plan.from, "$label: plan from of intake $id")
                assertEquals(
                    LocalDate.fromEpochDays(int(planRow, "start_day")!!),
                    plan.start,
                    "$label: plan start of intake $id",
                )
                val expectedRepeat = when (val kind = text(planRow, "repeat_kind")) {
                    "EVERY_DAY" -> IntakeRepeat.EveryDay
                    "WEEKDAYS" -> IntakeRepeat.Weekdays(daysFromMask(int(planRow, "weekdays")!!))
                    "EVERY_DAYS" -> IntakeRepeat.EveryDays(int(planRow, "every_days")!!)
                    "BREAKS" -> IntakeRepeat.Breaks(
                        on = int(planRow, "breaks_on")!!,
                        off = int(planRow, "breaks_off")!!,
                        unit = PeriodUnit.valueOf(text(planRow, "repeat_unit")!!),
                    )
                    else -> error("$label: unknown repeat kind $kind")
                }
                assertEquals(expectedRepeat, plan.repeat, "$label: plan repeat of intake $id")
                val expectedEnd = when (val kind = text(planRow, "end_kind")) {
                    "NEVER" -> CourseEnd.Never
                    "LENGTH" -> CourseEnd.Length(
                        int(planRow, "end_count")!!,
                        PeriodUnit.valueOf(text(planRow, "end_unit")!!),
                    )
                    "UNTIL" -> CourseEnd.Until(LocalDate.fromEpochDays(int(planRow, "end_day")!!))
                    else -> error("$label: unknown end kind $kind")
                }
                assertEquals(expectedEnd, plan.end, "$label: plan end of intake $id")
                val timeRows = rows("intake_time")
                    .filter {
                        text(it, "item_id") == id && int(it, "from_day") == fromDay
                    }
                    .sortedBy { int(it, "time_minutes") }
                assertEquals(timeRows.size, plan.times.size, "$label: times of plan $fromDay of intake $id")
                timeRows.forEachIndexed { timeIndex, timeRow ->
                    val time = plan.times[timeIndex]
                    assertEquals(
                        localTime(int(timeRow, "time_minutes")!!),
                        time.time,
                        "$label: time of plan $fromDay of intake $id",
                    )
                    assertEquals(
                        int(timeRow, "amount_milli"),
                        time.amountMilli,
                        "$label: amount of plan $fromDay of intake $id",
                    )
                    assertEquals(
                        MealRelation.valueOf(text(timeRow, "meal")!!),
                        time.meal,
                        "$label: meal relation of plan $fromDay of intake $id",
                    )
                }
            }
            val pauseRows = rows("intake_pause")
                .filter { text(it, "item_id") == id }
                .sortedBy { int(it, "from_day") }
            assertEquals(pauseRows.size, item.pauses.size, "$label: pauses of intake $id")
            pauseRows.forEachIndexed { index, pauseRow ->
                val pause = item.pauses[index]
                assertEquals(
                    LocalDate.fromEpochDays(int(pauseRow, "from_day")!!),
                    pause.from,
                    "$label: pause from of intake $id",
                )
                assertEquals(
                    int(pauseRow, "to_day")?.let { LocalDate.fromEpochDays(it) },
                    pause.to,
                    "$label: pause to of intake $id",
                )
            }
        }
        for (row in recordRows) {
            val itemId = text(row, "item_id")!!
            val day = LocalDate.fromEpochDays(int(row, "day")!!)
            val time = localTime(int(row, "time_minutes")!!)
            val record = records.firstOrNull { it.itemId == itemId && it.day == day && it.time == time }
                ?: error("$label: intake record $itemId $day $time is missing")
            assertEquals(
                IntakeStatus.entries.first { it.name == text(row, "status") },
                record.status,
                "$label: status of record $itemId $day $time",
            )
            assertEquals(
                int(row, "amount_milli"),
                record.amountMilli,
                "$label: amount of record $itemId $day $time",
            )
            val takenAt = long(row, "taken_at")
            val takenOffset = int(row, "taken_offset_seconds")
            val expectedTaken = if (takenAt != null && takenOffset != null) {
                Instant.fromEpochMilliseconds(takenAt)
                    .toLocalDateTime(UtcOffset(seconds = takenOffset).asTimeZone())
            } else {
                null
            }
            assertEquals(
                expectedTaken,
                record.takenAt,
                "$label: moment of record $itemId $day $time",
            )
        }

        // All settings.
        val settingMap = rows("setting").associate { text(it, "key")!! to text(it, "value")!! }
        val expectedSettings = AppSettings(
            restSeconds = AppSettings.restSecondsOr(settingMap["rest_seconds"]),
            extendSeconds = AppSettings.extendSecondsOr(settingMap["extend_seconds"]),
            weightStepGrams = AppSettings.weightStepGramsOr(settingMap["weight_step_grams"]),
            prepSeconds = AppSettings.prepSecondsOr(settingMap["prep_seconds"]),
            theme = AppSettings.themeOr(settingMap["theme"]),
            weightUnit = AppSettings.weightUnitOr(settingMap["weight_unit"]),
        )
        assertEquals(expectedSettings, settings.settings.first(), "$label: app settings")
        fun flagText(raw: String?, default: Boolean): Boolean = when (raw) {
            "1" -> true
            "0" -> false
            else -> default
        }
        val expectedNotifications = NotificationSettings(
            workouts = flagText(settingMap["notify_workouts"], default = false),
            workoutReminders = flagText(settingMap["notify_workout_reminders"], default = true),
            duringWorkout = flagText(settingMap["notify_during_workout"], default = true),
            intakes = flagText(settingMap["notify_intakes"], default = false),
            takeOn = flagText(settingMap["intake_reminders"], default = true),
            mode = expectedMode(settingMap["intake_reminder_mode"]),
            course = flagText(settingMap["intake_course"], default = true),
        )
        assertEquals(expectedNotifications, settings.notifications.first(), "$label: notification settings")
        assertEquals(
            FoodMode.entries.firstOrNull { it.name == settingMap["food_mode"] },
            norms.mode.first(),
            "$label: food mode",
        )
        val expectedProfile = BodyProfile(
            sex = settingMap["sex"]?.let { raw -> Sex.entries.firstOrNull { it.name == raw } },
            birthDate = settingMap["birth_date"]?.let { raw ->
                runCatching { LocalDate.parse(raw) }
                    .getOrNull()
                    ?.takeIf { isValidBirthDate(it, readToday) }
            },
            heightMillimetres = settingMap["height_mm"]?.toIntOrNull()?.takeIf(::isValidHeight),
        )
        assertEquals(expectedProfile, body.profile.first(), "$label: body profile")
        if (expected.containsKey("device_setting")) {
            val device = rows("device_setting").associate { text(it, "key")!! to text(it, "value") }
            assertEquals(
                device["notifications_asked"] == "1",
                settings.notificationsAsked.first(),
                "$label: notifications asked",
            )
            assertEquals(device["calendar_kind"], settings.calendarKind.first(), "$label: calendar kind")
            assertEquals(
                device["reminders_checked_at"]?.toLong(),
                settings.remindersCheckedAt()?.toEpochMilliseconds(),
                "$label: reminders checked at",
            )
            assertEquals(
                device["intake_checked_at"]?.toLong(),
                settings.intakeCheckedAt()?.toEpochMilliseconds(),
                "$label: intake checked at",
            )
            assertEquals(
                device["notification_permission_requested"] == "1",
                settings.notificationPermissionRequested(),
                "$label: notification permission requested",
            )
            val expectedSnoozes = device["intake_snoozes"].orEmpty()
                .split('\n')
                .filter { it.isNotEmpty() }
                .map { line ->
                    val parts = line.split('|')
                    IntakeSnooze(
                        IntakeSlot(LocalDate.parse(parts[0]), LocalTime.parse(parts[1])),
                        Instant.fromEpochMilliseconds(parts[2].toLong()),
                    )
                }
            assertEquals(expectedSnoozes, settings.intakeSnoozes(), "$label: intake snoozes")
        }
    }
}
