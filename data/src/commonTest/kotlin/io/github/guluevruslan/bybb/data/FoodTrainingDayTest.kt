package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.workout.RestTimer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset

class FoodTrainingDayTest {
    private val thursday = LocalDate(2026, 12, 24)
    private val friday = LocalDate(2026, 12, 25)
    private val saturday = LocalDate(2026, 12, 26)

    private val trainingMacros = Macros(220, 120, 180)
    private val restMacros = Macros(160, 90, 120)

    private val entry = FoodToLog(
        foodRef = "egg",
        name = "Egg",
        amount = 1000,
        nutrients = Nutrients(1430, 126, 95, 7),
    )

    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun thursdayProgram(skipped: Set<LocalDate> = emptySet()) = Program(
        id = "p1",
        name = "Legs",
        color = ProgramColor.MAIN.first(),
        schedule = Schedule(Repeat.Weekly(mapOf(DayOfWeek.THURSDAY to null))),
        items = emptyList(),
        lastWorkout = null,
        skippedDays = skipped,
    )

    private fun finished(day: LocalDate) = HistoryWorkout(
        id = "w-$day",
        programId = "p1",
        name = "Legs",
        color = ProgramColor.MAIN.first(),
        startedAt = Instant.parse("2026-12-24T12:00:00Z"),
        finishedAt = Instant.parse("2026-12-24T12:30:00Z"),
        offset = UtcOffset(seconds = 0),
    ).let { it.copy(startedAt = startOf(day), finishedAt = startOf(day) + 30.minutes) }

    private fun startOf(day: LocalDate): Instant {
        val month = (day.month.ordinal + 1).toString().padStart(2, '0')
        val date = day.day.toString().padStart(2, '0')
        return Instant.parse("${day.year}-$month-${date}T12:00:00Z")
    }

    private fun running(startedAt: Instant, offsetSeconds: Int) = Workout(
        id = "w-run",
        programId = null,
        name = "Legs",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        note = "",
        rest = RestTimer(),
        items = emptyList(),
        offset = UtcOffset(seconds = offsetSeconds),
    )

    private suspend fun NormRepository.saveTrainingAndRest() {
        val listId = saveMealList(MealList("", "Main", listOf("Breakfast", "Lunch", "Dinner")))
        saveNorm(
            name = "Training",
            color = 0x1F3FD6,
            macros = trainingMacros,
            mealListId = listId,
            days = NormDays.ByTraining(training = true, rest = false),
        )
        saveNorm(
            name = "Rest",
            color = 0x0B7A53,
            macros = restMacros,
            mealListId = listId,
            days = NormDays.ByTraining(training = false, rest = true),
        )
    }

    private fun savedTraining() =
        SavedDay.WithNorm(SavedNorm("Training", 0x1F3FD6, trainingMacros))

    private fun savedRest() =
        SavedDay.WithNorm(SavedNorm("Rest", 0x0B7A53, restMacros))

    @Test
    fun runningWorkoutCountsItsStartDayWithItsOwnOffset() {
        // 20:30 UTC at +03:00 is 23:30 of the same day.
        val sameDay = running(Instant.parse("2026-12-24T20:30:00Z"), 3 * 3600)
        val ruleSame = trainingDaysRule(thursday, emptyList(), emptyList(), sameDay)
        assertTrue(ruleSame(thursday))
        assertFalse(ruleSame(friday))

        // 22:30 UTC at +03:00 is 01:30 of the next day.
        val nextDay = running(Instant.parse("2026-12-24T22:30:00Z"), 3 * 3600)
        val ruleNext = trainingDaysRule(friday, emptyList(), emptyList(), nextDay)
        assertTrue(ruleNext(friday))
        assertFalse(ruleNext(thursday))

        // 22:30 UTC at -03:00 is 19:30 of the same day.
        val behind = running(Instant.parse("2026-12-24T22:30:00Z"), -3 * 3600)
        val ruleBehind = trainingDaysRule(friday, emptyList(), emptyList(), behind)
        assertTrue(ruleBehind(thursday))
        assertFalse(ruleBehind(friday))
    }

    @Test
    fun plannedAndMissedYesterdayKeepsItsTrainingNorm() = runTest {
        val db = open()
        try {
            var now = thursday
            val programs = listOf(thursdayProgram())
            val repo = NormRepository(
                db,
                today = { now },
                trainingDays = { trainingDaysRule(now, programs, emptyList(), null) },
            )
            val food = FoodRepository(db, today = { now })
            repo.saveTrainingAndRest()
            food.add(thursday, "Breakfast", entry)

            // Thursday is today: the plan makes it a training day and the state is remembered.
            assertTrue(trainingDaysRule(now, programs, emptyList(), null)(thursday))
            repo.freezePastDays()
            assertEquals(
                encodeRememberedTrainingDay(thursday.toEpochDays().toInt(), true),
                db.deviceSettingDao().value(SettingKeys.FOOD_TRAINING_DAY),
            )

            // The planned workout was missed; Friday the rule no longer counts Thursday.
            now = friday
            assertFalse(trainingDaysRule(now, programs, emptyList(), null)(thursday))
            repo.freezePastDays()

            assertEquals(savedTraining(), food.day(thursday).first().saved)
            assertEquals(
                encodeRememberedTrainingDay(friday.toEpochDays().toInt(), false),
                db.deviceSettingDao().value(SettingKeys.FOOD_TRAINING_DAY),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun appOpenedAgainTwoDaysLaterUsesRememberedDayAndRuleForOthers() = runTest {
        val db = open()
        try {
            var now = thursday
            val programs = listOf(thursdayProgram())
            val repo = NormRepository(
                db,
                today = { now },
                trainingDays = { trainingDaysRule(now, programs, emptyList(), null) },
            )
            val food = FoodRepository(db, today = { now })
            repo.saveTrainingAndRest()
            food.add(thursday, "Breakfast", entry)
            repo.freezePastDays()
            now = friday
            food.add(friday, "Breakfast", entry)
            now = saturday
            repo.freezePastDays()

            assertEquals(savedTraining(), food.day(thursday).first().saved)
            assertEquals(savedRest(), food.day(friday).first().saved)
            assertEquals(
                encodeRememberedTrainingDay(saturday.toEpochDays().toInt(), false),
                db.deviceSettingDao().value(SettingKeys.FOOD_TRAINING_DAY),
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun workoutOverMidnightKeepsItsStartDayAsTraining() = runTest {
        val db = open()
        try {
            var now = thursday
            val programs = emptyList<Program>()
            val start = Instant.parse("2026-12-24T20:30:00Z") // 23:30 Thursday at +03:00
            val runningWorkout = running(start, 3 * 3600)
            val repo = NormRepository(
                db,
                today = { now },
                trainingDays = { trainingDaysRule(now, programs, emptyList(), runningWorkout) },
            )
            val food = FoodRepository(db, today = { now })
            repo.saveTrainingAndRest()
            food.add(thursday, "Breakfast", entry)

            repo.freezePastDays()
            now = friday
            repo.freezePastDays()

            assertEquals(savedTraining(), food.day(thursday).first().saved)
        } finally {
            db.close()
        }
    }

    @Test
    fun dayRemovedByHandIsNotTraining() = runTest {
        val db = open()
        try {
            var now = thursday
            val programs = listOf(thursdayProgram(skipped = setOf(thursday)))
            val repo = NormRepository(
                db,
                today = { now },
                trainingDays = { trainingDaysRule(now, programs, emptyList(), null) },
            )
            val food = FoodRepository(db, today = { now })
            repo.saveTrainingAndRest()
            food.add(thursday, "Breakfast", entry)

            repo.freezePastDays()
            now = friday
            repo.freezePastDays()

            assertEquals(savedRest(), food.day(thursday).first().saved)
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenRememberedValueFallsBackToTheRule() = runTest {
        val db = open()
        try {
            var now = friday
            val programs = emptyList<Program>()
            val history = listOf(finished(thursday))
            val repo = NormRepository(
                db,
                today = { now },
                trainingDays = { trainingDaysRule(now, programs, history, null) },
            )
            val food = FoodRepository(db, today = { now })
            repo.saveTrainingAndRest()
            food.add(thursday, "Breakfast", entry)
            for (broken in listOf("garbage", "20377", "20377:2", ":1", "x:1", "20377:1:0", "2147483647:1")) {
                db.deviceSettingDao().put(DeviceSettingEntity(SettingKeys.FOOD_TRAINING_DAY, broken))
                // A broken value counts as none, so the finished Thursday still counts.
                repo.freezePastDays()
                assertEquals(savedTraining(), food.day(thursday).first().saved, "broken value '$broken'")
                assertNull(
                    parseRememberedTrainingDay(broken),
                    "broken value '$broken' must not be read",
                )
                db.normDao().updateDayRow(db.normDao().dayRow(thursday.toEpochDays().toInt())!!.copy(saved = false))
            }
            assertEquals(
                encodeRememberedTrainingDay(friday.toEpochDays().toInt(), false),
                db.deviceSettingDao().value(SettingKeys.FOOD_TRAINING_DAY),
            )
            // Friday has no plan and no workout, so it is a rest day.
            food.add(friday, "Breakfast", entry)
            now = saturday
            repo.freezePastDays()
            assertEquals(savedRest(), food.day(friday).first().saved)
        } finally {
            db.close()
        }
    }

    @Test
    fun daySavedBeforeStaysUntouched() = runTest {
        val db = open()
        try {
            var now = thursday
            val programs = listOf(thursdayProgram())
            val repo = NormRepository(
                db,
                today = { now },
                trainingDays = { trainingDaysRule(now, programs, emptyList(), null) },
            )
            val food = FoodRepository(db, today = { now })
            repo.saveTrainingAndRest()
            food.add(thursday, "Breakfast", entry)
            repo.freezePastDays()
            now = friday
            repo.freezePastDays()
            assertEquals(savedTraining(), food.day(thursday).first().saved)

            // Even a changed remembered state does not rewrite the saved day.
            db.deviceSettingDao().put(
                DeviceSettingEntity(
                    SettingKeys.FOOD_TRAINING_DAY,
                    encodeRememberedTrainingDay(thursday.toEpochDays().toInt(), false),
                ),
            )
            repo.freezePastDays()
            assertEquals(savedTraining(), food.day(thursday).first().saved)

            // A new norm that wins all days does not rewrite the saved day either.
            val listId = repo.saveMealList(
                MealList("", "Other", listOf("Breakfast", "Lunch", "Dinner")),
            )
            repo.saveNorm(
                name = "New",
                color = 0xC4232A,
                macros = Macros(300, 150, 200),
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            repo.freezePastDays()
            assertEquals(savedTraining(), food.day(thursday).first().saved)
        } finally {
            db.close()
        }
    }

    @Test
    fun manualChoiceOnTheRememberedDayWins() = runTest {
        val db = open()
        try {
            var now = thursday
            val programs = listOf(thursdayProgram())
            val repo = NormRepository(
                db,
                today = { now },
                trainingDays = { trainingDaysRule(now, programs, emptyList(), null) },
            )
            val food = FoodRepository(db, today = { now })
            repo.saveTrainingAndRest()
            val other = repo.saveNorm(
                name = "Other",
                color = 0xC4232A,
                macros = Macros(300, 100, 200),
                mealListId = repo.mealLists.first().first().id,
                days = NormDays.None,
            )
            food.add(thursday, "Breakfast", entry)
            food.setChoice(thursday, DayChoice.Norm(other))
            repo.freezePastDays()
            now = friday
            repo.freezePastDays()

            assertEquals(
                SavedDay.WithNorm(SavedNorm("Other", 0xC4232A, Macros(300, 100, 200))),
                food.day(thursday).first().saved,
            )
        } finally {
            db.close()
        }
    }
}
