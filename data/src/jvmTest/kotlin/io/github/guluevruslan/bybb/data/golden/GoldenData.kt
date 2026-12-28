package io.github.guluevruslan.bybb.data.golden

import androidx.room3.PooledConnection
import androidx.room3.useReaderConnection
import androidx.sqlite.SQLITE_DATA_BLOB
import androidx.sqlite.SQLITE_DATA_FLOAT
import androidx.sqlite.SQLITE_DATA_INTEGER
import androidx.sqlite.SQLITE_DATA_NULL
import androidx.sqlite.SQLITE_DATA_TEXT
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.FoodBase
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.dishUnits
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePause
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSnooze
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.data.BodyRepository
import io.github.guluevruslan.bybb.data.BybbDatabase
import io.github.guluevruslan.bybb.data.Dish
import io.github.guluevruslan.bybb.data.DishPart
import io.github.guluevruslan.bybb.data.ExerciseEntity
import io.github.guluevruslan.bybb.data.ExerciseRepository
import io.github.guluevruslan.bybb.data.FoodMode
import io.github.guluevruslan.bybb.data.FoodRepository
import io.github.guluevruslan.bybb.data.FoodToLog
import io.github.guluevruslan.bybb.data.IntakeRepository
import io.github.guluevruslan.bybb.data.NewExercise
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.NormRepository
import io.github.guluevruslan.bybb.data.OwnProduct
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.ProgramRepository
import io.github.guluevruslan.bybb.data.SettingRepository
import io.github.guluevruslan.bybb.data.WorkoutRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toInstant
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Fixed synthetic data of the golden version 1 files. No real names, addresses or dates of a person. */
internal object GoldenData {
    /** Test password of backup-password.bybb. */
    const val PASSWORD = "золотой й 1"

    const val CREATED_AT = 1_771_372_800_000L
    private val createdAt = { Instant.fromEpochMilliseconds(CREATED_AT) }

    val DAY_1: LocalDate = LocalDate(2026, 2, 16)
    val DAY_2: LocalDate = LocalDate(2026, 2, 17)
    val DAY_3: LocalDate = LocalDate(2026, 2, 18)
    val TODAY: LocalDate = LocalDate(2026, 2, 19)

    val ZONE: TimeZone = TimeZone.of("Europe/Moscow")
    const val OFFSET_SECONDS = 10_800

    /**
     * Fills an empty database with golden data through the repositories and their public
     * functions, with fixed ids, days and clock. No raw SQL is needed: every value is one
     * the app itself writes.
     */
    suspend fun insertGolden(db: BybbDatabase) {
        val exerciseIds = Ids("g")
        val exercises = ExerciseRepository(db, now = createdAt, newId = { exerciseIds.next() })
        val ownPress = exercises.create(
            NewExercise(
                name = "Своё жимовое",
                section = CatalogSection.EXERCISE,
                group = MuscleGroup.CHEST,
                kind = SetKind.WEIGHT_REPS,
                move = "pushup",
                color = ProgramColor(0x1F3FD6),
            ),
        )
        val ownStretch = exercises.create(
            NewExercise(
                name = "Own stretch",
                section = CatalogSection.ACTIVITY,
                group = null,
                kind = SetKind.TIME,
                move = "stretch",
                color = null,
            ),
        )

        val programIds = Ids("p")
        val programs = ProgramRepository(db, now = createdAt, newId = { programIds.next() })
        val p1 = programs.create(
            NewProgram(
                name = "Утренняя программа",
                color = ProgramColor(0x1F3FD6),
                schedule = Schedule(
                    Repeat.EveryDays(2, LocalTime(8, 0)),
                    Reminder.Before(15),
                ),
                items = listOf(
                    ProgramItem("", ownPress, 90, 2500, 30, 45),
                    ProgramItem("", "bench", null, null, null, null),
                ),
                notifyDuring = true,
                figure = "curl",
            ),
        )
        val p2 = programs.create(
            NewProgram(
                name = "Evening program",
                color = ProgramColor(0x2E2E2E),
                schedule = Schedule(
                    Repeat.Weekly(
                        mapOf(
                            DayOfWeek.MONDAY to LocalTime(8, 0),
                            DayOfWeek.SUNDAY to LocalTime(19, 0),
                        ),
                    ),
                    Reminder.At(LocalTime(7, 30)),
                ),
                items = listOf(
                    ProgramItem("", ownStretch, 60, null, 10, null),
                    ProgramItem("", "plank", null, null, 10, null),
                ),
                notifyDuring = null,
                figure = null,
            ),
        )
        val p3 = programs.create(
            NewProgram(
                name = "Monthly plan",
                color = ProgramColor(0x0B7A53),
                schedule = Schedule(
                    Repeat.Monthly(setOf(1, 31), LocalTime(10, 0)),
                    Reminder.None,
                ),
                items = listOf(ProgramItem("", "crunch", 45, null, null, null)),
                notifyDuring = false,
                figure = "row",
            ),
        )
        val p4 = programs.create(
            NewProgram(
                name = "Без расписания",
                color = ProgramColor(0),
                schedule = null,
                items = listOf(ProgramItem("", "squat", 120, 2500, 20, 30)),
                notifyDuring = null,
                figure = null,
            ),
        )
        programs.skipDay(p1, DAY_3, DAY_1)
        programs.skipDay(p2, DAY_2, DAY_1)

        // A program that is deleted later, so its finished workout keeps a null program_id.
        val p5 = programs.create(
            NewProgram(
                name = "Walk",
                color = ProgramColor(0x2E2E2E),
                schedule = null,
                items = listOf(ProgramItem("", "walk", null, null, null, null)),
            ),
        )

        val workoutIds = Ids("w")
        val clock = Clock()
        val workouts = WorkoutRepository(
            database = db,
            now = { clock.instant },
            offset = { UtcOffset(seconds = OFFSET_SECONDS) },
            newId = { workoutIds.next() },
        )
        workouts.setExerciseNote(ownPress, "Локти под углом 45 градусов")
        workouts.setExerciseNote(ownStretch, "Feel the stretch")

        // Finished weight workout from the every-days program.
        clock.instant = instantOf(DAY_1, LocalTime(8, 0))
        val w1 = workouts.start(p1)
        val w1Items = checkNotNull(workouts.running.first()).items
        val pressItem = w1Items.first { it.exerciseId == ownPress }
        val benchItem = w1Items.first { it.exerciseId == "bench" }
        clock.instant = clock.instant + 5.minutes
        workouts.logSet(
            pressItem.id,
            SetKind.WEIGHT_REPS,
            SetValues(weightGrams = 40_000, reps = 10),
            warmUp = true,
        )
        clock.instant = clock.instant + 3.minutes
        workouts.logSet(
            pressItem.id,
            SetKind.WEIGHT_REPS,
            SetValues(weightGrams = 60_000, reps = 8),
            warmUp = false,
        )
        workouts.setDone(pressItem.id, true)
        clock.instant = clock.instant + 7.minutes
        workouts.logSet(
            benchItem.id,
            SetKind.WEIGHT_REPS,
            SetValues(weightGrams = 60_000, reps = 8),
            warmUp = false,
        )
        workouts.setDone(benchItem.id, true)
        workouts.setNote(w1, "Felt strong")
        clock.instant = clock.instant + 15.minutes
        workouts.finish(w1)

        // Finished workout from the weekly program: an activity timer and a set timer.
        clock.instant = instantOf(DAY_2, LocalTime(18, 0))
        val w2 = workouts.start(p2)
        val w2Items = checkNotNull(workouts.running.first()).items
        val stretchItem = w2Items.first { it.exerciseId == ownStretch }
        val plankItem = w2Items.first { it.exerciseId == "plank" }
        workouts.startActivity(stretchItem.id)
        clock.instant = clock.instant + 60.minutes
        workouts.logActivity(stretchItem.id)
        clock.instant = clock.instant + 4.minutes
        workouts.startTimer(plankItem.id, goalSeconds = 60, meters = null, warmUp = false)
        clock.instant = clock.instant + 1.minutes + 10_000.milliseconds
        checkNotNull(workouts.stopTimer(plankItem.id))
        clock.instant = clock.instant + 9.minutes
        workouts.finish(w2)

        // Finished activity workout from the temporary program, deleted afterwards.
        clock.instant = instantOf(DAY_3, LocalTime(10, 0))
        val w3 = workouts.start(p5)
        val w3Items = checkNotNull(workouts.running.first()).items
        val walkItem = w3Items.single()
        workouts.startActivity(walkItem.id)
        clock.instant = clock.instant + 10.minutes
        workouts.logActivity(walkItem.id)
        clock.instant = clock.instant + 10.minutes
        workouts.finish(w3)
        programs.delete(p5)

        val foodIds = Ids("f")
        val food = FoodRepository(
            database = db,
            newId = { foodIds.next() },
            now = { CREATED_AT },
            today = { TODAY },
        )
        val norms = NormRepository(db, today = { TODAY }, now = createdAt)

        norms.setPlainMeals(listOf("Завтрак", "Обед", "Ужин", "Перекус"))
        norms.saveMealList(
            MealList("ml:g1", "Мои приёмы пищи", listOf("Завтрак", "Обед", "Ужин", "Перекус")),
        )
        norms.saveMealList(
            MealList("ml:g2", "English meals", listOf("Breakfast", "Second breakfast", "Lunch", "Tea")),
        )

        val curd = Nutrients(1210, 170, 50, 20)
        food.saveProduct(OwnProduct(id = "own:g1", name = "Творог домашний", nutrients = curd, brand = "Моя марка"))
        food.saveProduct(OwnProduct(id = "own:g2", name = "Own mix", nutrients = Nutrients(3500)))
        food.archiveProduct("own:g2")
        val oats = Nutrients(920, 40, 20, 150)
        food.saveProduct(OwnProduct(id = "own:g3", name = "Овсянка с ягодами", nutrients = oats, brand = "Brand"))

        val egg = checkNotNull(FoodBase.find("egg"))
        val olivier = Dish(
            id = "dish:g1",
            name = "Оливье",
            totalWeight = 10_000,
            parts = listOf(
                DishPart(
                    foodRef = "own:g1",
                    name = "Творог домашний",
                    amount = 5000,
                    nutrients = curd,
                    unit = FoodUnitKind.PIECE,
                ),
                DishPart(
                    foodRef = egg.key,
                    name = egg.nameRu,
                    amount = 3000,
                    nutrients = egg.nutrients,
                ),
            ),
            servings = 4,
        )
        food.saveDish(olivier)
        val bowl = Dish(
            id = "dish:g2",
            name = "Own bowl",
            totalWeight = null,
            parts = listOf(
                DishPart(
                    foodRef = "own:g2",
                    name = "Own mix",
                    amount = 2500,
                    nutrients = Nutrients(3500),
                ),
            ),
            servings = 5,
        )
        food.saveDish(bowl)
        food.archiveDish("dish:g2")
        val bowlPartAmount = dishUnits(null, 2500, 5)
            .first { it.kind == FoodUnitKind.PART }
            .amount

        norms.saveNorm(
            id = "norm:g1",
            name = "Норма на тренировку",
            color = 0x1F3FD6,
            macros = Macros(120, 60, 250),
            mealListId = "ml:g1",
            days = NormDays.Dates(setOf(DAY_1, DAY_3)),
        )
        norms.saveNorm(
            id = "norm:g2",
            name = "Норма по будням",
            color = 0x2E2E2E,
            macros = Macros(100, 50, 200),
            mealListId = "plain",
            days = NormDays.Weekdays(
                setOf(
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY,
                ),
            ),
        )
        norms.saveNorm(
            id = "norm:g3",
            name = "Training norm",
            color = 0,
            macros = Macros(150, 70, 300),
            mealListId = "ml:g2",
            days = NormDays.ByTraining(training = true, rest = false),
        )
        norms.saveNorm(
            id = "norm:g4",
            name = "Every day norm",
            color = 0x00B3C0,
            macros = Macros(110, 55, 220),
            mealListId = "ml:g1",
            days = NormDays.EveryDay,
        )
        norms.saveNorm(
            id = "norm:g5",
            name = "No days norm",
            color = 0,
            macros = Macros(0, 0, 0),
            mealListId = "plain",
            days = NormDays.None,
        )

        // Day 1: own meals, a skipped meal, product and numbers entries, a saved norm.
        food.setDayMeals(DAY_1, listOf("Завтрак", "Поздний завтрак"))
        food.setSkipped(DAY_1, listOf("Перекус"))
        food.add(
            DAY_1,
            "Завтрак",
            FoodToLog(foodRef = "own:g1", name = "Творог домашний", amount = 1500, nutrients = curd),
        )
        food.addNumbers(DAY_1, "Обед", FoodTotals(5200, 200, 150, 600), name = "Обед в гостях")
        food.add(
            DAY_1,
            "Поздний завтрак",
            FoodToLog(
                foodRef = egg.key,
                name = egg.nameRu,
                amount = 1100,
                nutrients = egg.nutrients,
                unit = FoodUnitKind.PIECE,
            ),
        )
        food.setChoice(DAY_1, DayChoice.Norm("norm:g1"))

        // Day 2: a dish entry with a unit and a dish entry whose unit grams are not real.
        food.add(
            DAY_2,
            "Ужин",
            FoodToLog(
                foodRef = "dish:g1",
                name = "Оливье",
                state = "с майонезом",
                amount = 2000,
                nutrients = olivier.nutrients,
                unit = FoodUnitKind.PART,
                unitAmount = 2500,
            ),
        )
        food.add(
            DAY_2,
            "Перекус",
            FoodToLog(
                foodRef = "dish:g2",
                name = "Own bowl",
                amount = 1000,
                nutrients = bowl.nutrients,
                unit = FoodUnitKind.PART,
                unitAmount = bowlPartAmount,
                unitWeighted = false,
            ),
        )
        food.setChoice(DAY_2, DayChoice.WithoutNorm)

        // Day 3: no choice; the saved snapshot is the norm that owns the day.
        food.add(
            DAY_3,
            "Завтрак",
            FoodToLog(foodRef = "own:g3", name = "Овсянка с ягодами", amount = 2500, nutrients = oats),
        )
        food.setChoice(DAY_3, null)

        // Today: a choice without a saved snapshot.
        food.setChoice(TODAY, DayChoice.Norm("norm:g2"))
        norms.setMode(FoodMode.NORM)

        val settings = SettingRepository(db)
        settings.setRestSeconds(90)
        settings.setExtendSeconds(15)
        settings.setWeightStepGrams(2500)
        settings.setPrepSeconds(30)
        settings.setTheme(ThemeChoice.DARK)
        settings.setWeightUnit(WeightUnit.LB)
        settings.setNotifyWorkouts(true)
        settings.setNotifyWorkoutReminders(false)
        settings.setNotifyDuringWorkout(true)
        settings.setNotifyIntakes(false)
        settings.setIntakeRemindersOn(true)
        settings.setIntakeReminderMode(ReminderMode.Repeat(45))
        settings.setCourseNoticesOn(false)
        settings.setNotificationsAsked()
        settings.setRemindersCheckedAt(Instant.fromEpochMilliseconds(CREATED_AT))
        settings.setIntakeCheckedAt(Instant.fromEpochMilliseconds(CREATED_AT + 10_000L))
        settings.setIntakeSnoozes(
            listOf(
                IntakeSnooze(
                    IntakeSlot(DAY_1, LocalTime(8, 30)),
                    Instant.fromEpochMilliseconds(1_771_400_000_000L),
                ),
            ),
        )
        settings.setCalendarKind("INTAKES")
        settings.setNotificationPermissionRequested()

        val body = BodyRepository(db, today = { TODAY }, now = createdAt)
        body.setSex(Sex.MALE)
        body.setBirthDate(LocalDate(2000, 1, 1))
        body.setHeight(1800)
        body.save(
            DAY_1,
            mapOf(
                BodyMetric.WEIGHT to 75500,
                BodyMetric.FAT to 185,
                BodyMetric.WATER to 550,
                BodyMetric.MUSCLE to 50000,
                BodyMetric.NECK to 380,
            ),
            TODAY,
        )
        body.save(
            DAY_2,
            mapOf(
                BodyMetric.CHEST to 1050,
                BodyMetric.SHOULDERS to 1200,
                BodyMetric.CALF_RIGHT to 150,
                BodyMetric.CALF_LEFT to 900,
            ),
            TODAY,
        )

        val intakeIds = Ids("in")
        val intake = IntakeRepository(db, newId = { intakeIds.next() }, zone = { ZONE })
        intake.saveItem(
            IntakeItem(
                id = "in:g1",
                name = "Витамин D",
                unit = DoseUnit.IU,
                plans = listOf(
                    IntakePlan(
                        from = DAY_1,
                        start = DAY_1,
                        repeat = IntakeRepeat.EveryDay,
                        end = CourseEnd.Never,
                        times = listOf(
                            IntakeTime(LocalTime(0, 0), 500, MealRelation.ANY),
                            IntakeTime(LocalTime(8, 0), 1000, MealRelation.AFTER),
                            IntakeTime(LocalTime(23, 59), 250, MealRelation.BEFORE),
                        ),
                    ),
                ),
                pauses = listOf(
                    IntakePause(LocalDate(2026, 2, 21), LocalDate(2026, 2, 23)),
                ),
                reminder = IntakeReminder(
                    on = true,
                    mode = ReminderMode.Repeat(480),
                    nightRepeats = true,
                    showName = true,
                ),
            ),
        )
        intake.saveItem(
            IntakeItem(
                id = "in:g2",
                name = "Magnesium",
                unit = DoseUnit.TABLET,
                plans = listOf(
                    IntakePlan(
                        from = DAY_1,
                        start = DAY_1,
                        repeat = IntakeRepeat.Weekdays(
                            setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                        ),
                        end = CourseEnd.Length(30, PeriodUnit.DAY),
                        times = listOf(IntakeTime(LocalTime(9, 0), 1000, MealRelation.WITH)),
                    ),
                    IntakePlan(
                        from = LocalDate(2026, 2, 26),
                        start = LocalDate(2026, 2, 26),
                        repeat = IntakeRepeat.Breaks(2, 1, PeriodUnit.WEEK),
                        end = CourseEnd.Until(LocalDate(2026, 5, 27)),
                        times = listOf(IntakeTime(LocalTime(10, 0), 1000, MealRelation.AFTER)),
                    ),
                ),
                pauses = listOf(IntakePause(LocalDate(2026, 3, 8), null)),
                finishedOn = LocalDate(2026, 2, 26),
                reminder = IntakeReminder(
                    on = false,
                    mode = ReminderMode.Once,
                    nightRepeats = false,
                    showName = false,
                ),
            ),
        )
        intake.saveItem(
            IntakeItem(
                id = "in:g3",
                name = "Омега-3",
                unit = DoseUnit.CAPSULE,
                plans = listOf(
                    IntakePlan(
                        from = DAY_1,
                        start = DAY_1,
                        repeat = IntakeRepeat.EveryDays(2),
                        end = CourseEnd.Never,
                        times = listOf(IntakeTime(LocalTime(12, 0), 2, MealRelation.ANY)),
                    ),
                ),
                reminder = IntakeReminder(
                    on = true,
                    mode = null,
                    nightRepeats = false,
                    showName = true,
                ),
            ),
        )
        intake.mark(
            IntakeRecord(
                itemId = "in:g1",
                day = DAY_1,
                time = LocalTime(8, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalDateTime(DAY_1, LocalTime(8, 5)),
            ),
        )
        // Planned late in the evening, taken after midnight of the next day.
        intake.mark(
            IntakeRecord(
                itemId = "in:g1",
                day = DAY_1,
                time = LocalTime(23, 59),
                status = IntakeStatus.TAKEN,
                amountMilli = 500,
                takenAt = LocalDateTime(DAY_2, LocalTime(0, 10)),
            ),
        )
        intake.mark(
            IntakeRecord(
                itemId = "in:g1",
                day = DAY_2,
                time = LocalTime(0, 0),
                status = IntakeStatus.SKIPPED,
                amountMilli = 500,
                takenAt = null,
            ),
        )
        intake.mark(
            IntakeRecord(
                itemId = "in:g2",
                day = DAY_1,
                time = LocalTime(9, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 1000,
                takenAt = LocalDateTime(DAY_1, LocalTime(9, 0)),
            ),
        )
        intake.mark(
            IntakeRecord(
                itemId = "in:g2",
                day = LocalDate(2026, 2, 23),
                time = LocalTime(9, 0),
                status = IntakeStatus.SKIPPED,
                amountMilli = 1000,
                takenAt = null,
            ),
        )
        intake.mark(
            IntakeRecord(
                itemId = "in:g3",
                day = DAY_1,
                time = LocalTime(12, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 2,
                takenAt = LocalDateTime(DAY_1, LocalTime(12, 15)),
            ),
        )
    }

    /**
     * The data of version 1 plus items with the advance reminder lead time null, 15
     * and 1440 minutes.
     */
    suspend fun insertGoldenV2(db: BybbDatabase) {
        insertGolden(db)
        val intake = IntakeRepository(db, zone = { ZONE })
        val items = listOf(
            Triple("in:g4", "Evening zinc", null),
            Triple("in:g5", "Morning iron", 15),
            Triple("in:g6", "Night calcium", 1440),
        )
        for ((id, name, beforeMinutes) in items) {
            intake.saveItem(
                IntakeItem(
                    id = id,
                    name = name,
                    unit = DoseUnit.TABLET,
                    plans = listOf(
                        IntakePlan(
                            from = DAY_1,
                            start = DAY_1,
                            repeat = IntakeRepeat.EveryDay,
                            end = CourseEnd.Never,
                            times = listOf(IntakeTime(LocalTime(9, 0), 1000, MealRelation.ANY)),
                        ),
                    ),
                    reminder = IntakeReminder(
                        on = true,
                        mode = ReminderMode.Once,
                        nightRepeats = false,
                        showName = false,
                        beforeMinutes = beforeMinutes,
                    ),
                ),
            )
        }
    }

    /**
     * The data of version 2, where every shared record has the time of its change, plus
     * an exercise without that time, like a row stored before version 3.
     */
    suspend fun insertGoldenV3(db: BybbDatabase) {
        insertGoldenV2(db)
        db.exerciseDao().insert(
            ExerciseEntity(
                id = "own:g9",
                name = "Before version 3",
                sectionText = CatalogSection.EXERCISE.name,
                muscleGroupText = MuscleGroup.BACK.name,
                kindText = SetKind.REPS.name,
            ),
        )
    }

    /** Different rows of a live database before a golden backup is restored into it. */
    suspend fun insertLiveFiller(db: BybbDatabase) {
        val ids = Ids("live")
        val exercises = ExerciseRepository(db, newId = { ids.next() })
        exercises.create(
            NewExercise(
                name = "Live exercise",
                section = CatalogSection.EXERCISE,
                group = MuscleGroup.BACK,
                kind = SetKind.REPS,
                move = null,
                color = null,
            ),
        )
        val settings = SettingRepository(db)
        settings.setRestSeconds(120)
        settings.setCalendarKind("WORKOUTS")
        val body = BodyRepository(db, today = { TODAY })
        body.save(DAY_1, mapOf(BodyMetric.WEIGHT to 80000), TODAY)
        val food = FoodRepository(
            database = db,
            newId = { ids.next() },
            now = { CREATED_AT },
            today = { TODAY },
        )
        food.saveProduct(OwnProduct(id = "own:live", name = "Live product", nutrients = Nutrients(100)))
        val norms = NormRepository(db, today = { TODAY })
        norms.saveMealList(
            MealList("live-ml", "Live list", listOf("Breakfast", "Lunch", "Dinner", "Snack")),
        )
        val intake = IntakeRepository(db, newId = { ids.next() }, zone = { ZONE })
        intake.saveItem(
            IntakeItem(
                id = "live-in",
                name = "Live item",
                unit = DoseUnit.MG,
                plans = listOf(
                    IntakePlan(
                        from = DAY_1,
                        start = DAY_1,
                        repeat = IntakeRepeat.EveryDay,
                        end = CourseEnd.Never,
                        times = listOf(IntakeTime(LocalTime(9, 0), 1000)),
                    ),
                ),
            ),
        )
    }

    private fun instantOf(date: LocalDate, time: LocalTime): Instant =
        LocalDateTime(date, time).toInstant(ZONE)

    private class Ids(private val prefix: String) {
        private var next = 0

        fun next(): String = prefix + (++next)
    }

    private class Clock {
        var instant: Instant = Instant.fromEpochMilliseconds(CREATED_AT)
    }
}

/** All user tables of the schema in sorted order. */
internal suspend fun PooledConnection.userTableNames(): List<String> {
    val names = mutableListOf<String>()
    usePrepared("SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name") { statement ->
        while (statement.step()) {
            val name = statement.getText(0)
            if (name != "room_master_table" &&
                !name.startsWith("sqlite_") &&
                !name.startsWith("android_")
            ) {
                names.add(name)
            }
        }
    }
    return names.sorted()
}

internal suspend fun PooledConnection.columnNames(table: String): List<String> {
    val quoted = "\"" + table.replace("\"", "\"\"") + "\""
    val columns = mutableListOf<String>()
    usePrepared("PRAGMA table_info($quoted)") { statement ->
        while (statement.step()) columns.add(statement.getText(1))
    }
    return columns
}

/** Rows of every table: table name -> list of rows (column name -> JSON value). Rows are sorted canonically. */
internal suspend fun dumpDatabase(db: BybbDatabase): Map<String, List<Map<String, Any?>>> =
    db.useReaderConnection { conn -> conn.dumpTables() }

internal suspend fun PooledConnection.dumpTables(): Map<String, List<Map<String, Any?>>> {
    val result = sortedMapOf<String, List<Map<String, Any?>>>()
    for (table in userTableNames()) {
        val columns = columnNames(table)
        val quoted = "\"" + table.replace("\"", "\"\"") + "\""
        val rows = mutableListOf<List<Any?>>()
        usePrepared("SELECT * FROM $quoted") { statement ->
            while (statement.step()) {
                val row = List(columns.size) { index ->
                    when (statement.getColumnType(index)) {
                        SQLITE_DATA_NULL -> null
                        SQLITE_DATA_INTEGER -> statement.getLong(index)
                        SQLITE_DATA_FLOAT -> statement.getDouble(index)
                        SQLITE_DATA_TEXT -> statement.getText(index)
                        else -> statement.getBlob(index).joinToString(prefix = "blob:", separator = ",")
                    }
                }
                rows.add(row)
            }
        }
        val rowMaps = rows.map { row ->
            val map = LinkedHashMap<String, Any?>()
            for ((index, column) in columns.withIndex()) map[column] = row[index]
            map
        }
        result[table] = rowMaps.sortedBy { Json.compact(it) }
    }
    return result
}

internal suspend fun foreignKeyViolations(db: BybbDatabase): List<String> =
    db.useReaderConnection { conn ->
        val violations = mutableListOf<String>()
        conn.usePrepared("PRAGMA foreign_key_check") { statement ->
            while (statement.step()) {
                val columns = (0 until statement.getColumnCount()).map { index -> statement.getText(index) }
                violations.add(columns.joinToString("|"))
            }
        }
        violations
    }

internal suspend fun userVersion(db: BybbDatabase): Long =
    db.useReaderConnection { conn ->
        conn.usePrepared("PRAGMA user_version") { statement ->
            if (statement.step()) statement.getLong(0) else -1L
        }
    }

/** Reads user_version of a database file without opening it with Room (so without migrating it). */
internal fun fileUserVersion(path: File): Long {
    val connection = BundledSQLiteDriver().open(path.path)
    try {
        val statement = connection.prepare("PRAGMA user_version")
        try {
            return if (statement.step()) statement.getLong(0) else -1L
        } finally {
            statement.close()
        }
    } finally {
        connection.close()
    }
}
