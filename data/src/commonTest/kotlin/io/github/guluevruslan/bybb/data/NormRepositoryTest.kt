package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

class NormRepositoryTest {
    private val today = LocalDate(2026, 6, 15)
    private val yesterday = today.minus(1, DateTimeUnit.DAY)
    private val twoDaysAgo = today.minus(2, DateTimeUnit.DAY)
    private val tomorrow = today.plus(1, DateTimeUnit.DAY)

    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private suspend fun NormRepository.mainMeals(): String =
        saveMealList(MealList(id = "", name = "Main", meals = listOf("Breakfast", "Lunch", "Dinner")))

    private val entry = FoodToLog(
        foodRef = "egg",
        name = "Egg",
        amount = 1000,
        nutrients = Nutrients(1430, 126, 95, 7),
    )

    @Test
    fun mealListsSaveUpdateAndAreOrdered() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val first = repo.saveMealList(MealList(id = "", name = " Main ", meals = listOf("Breakfast", "Lunch")))
            val second = repo.saveMealList(MealList(id = "", name = "Light", meals = listOf("Snack")))
            assertEquals(listOf("Main", "Light"), repo.mealLists.first().map { it.name })
            assertTrue(first.isNotBlank())
            assertTrue(second.isNotBlank() && second != first)

            repo.saveMealList(MealList(id = first, name = "Main 2", meals = listOf("Breakfast", "Dinner")))
            val lists = repo.mealLists.first()
            assertEquals(listOf("Main 2", "Light"), lists.map { it.name })
            assertEquals(listOf("Breakfast", "Dinner"), lists.first().meals)
            val items = db.normDao().allMealItems().first().filter { it.mealListId == first }
            assertEquals(listOf("BREAKFAST", "DINNER"), items.map { it.kind })
            val typed = repo.saveMealList(MealList(id = "", name = "Typed", meals = listOf("Brunch")))
            val typedItems = db.normDao().allMealItems().first().filter { it.mealListId == typed }
            assertEquals(listOf<String?>(null), typedItems.map { it.kind })
            assertFailsWith<IllegalArgumentException> {
                repo.saveMealList(MealList(id = "", name = "Bad", meals = listOf("A", "a")))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun mealListEmissionsAreCompleteSnapshots() = runTest {
        val db = open()
        val repo = NormRepository(db, today = { today })
        val seen = mutableListOf<List<MealList>>()
        val tick = Channel<Unit>(Channel.UNLIMITED)
        val collector = backgroundScope.launch {
            repo.mealLists.collect { lists ->
                seen += lists
                tick.send(Unit)
            }
        }
        try {
            val valid = mutableSetOf<Pair<String, List<String>>>()
            tick.receive()
            var id = ""
            for (round in 1..20) {
                val name = "L$round"
                val meals = listOf("M$round-a", "M$round-b", "M$round-c")
                id = repo.saveMealList(MealList(id = id, name = name, meals = meals))
                valid += name to meals
                while (true) {
                    val single = seen.lastOrNull()?.singleOrNull()
                    if (single?.name == name && single.meals == meals) break
                    tick.receive()
                }
            }
            assertTrue(seen.size > 1)
            val firstNonEmpty = seen.indexOfFirst { it.isNotEmpty() }
            assertTrue(firstNonEmpty >= 0)
            seen.drop(firstNonEmpty).forEach { lists ->
                assertEquals(1, lists.size, "the new list must not be missing")
                val list = lists.single()
                assertTrue(list.meals.isNotEmpty())
                assertTrue(
                    (list.name to list.meals) in valid,
                    "mixed meal list ${list.name} ${list.meals}",
                )
            }
        } finally {
            collector.cancelAndJoin()
            db.close()
        }
    }

    @Test
    fun modeAndPlainMealsAreStoredInSettings() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            assertNull(repo.mode.first())
            assertTrue(repo.plainMeals.first().isEmpty())

            repo.setMode(FoodMode.NORM)
            assertEquals(FoodMode.NORM, repo.mode.first())
            repo.setMode(FoodMode.PLAIN)
            assertEquals(FoodMode.PLAIN, repo.mode.first())
            repo.setMode(null)
            assertNull(repo.mode.first())

            repo.setPlainMeals(listOf(" Breakfast ", "Lunch", "", "Lunch"))
            assertEquals(listOf("Breakfast", "Lunch"), repo.plainMeals.first())
            // The plain meal list is hidden from the meal lists and cannot be deleted.
            assertTrue(repo.mealLists.first().isEmpty())
            assertFailsWith<IllegalArgumentException> { repo.deleteMealList("plain") }
            assertEquals(listOf("Breakfast", "Lunch"), repo.plainMeals.first())
            repo.setPlainMeals(emptyList())
            assertTrue(repo.plainMeals.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun saveNormStoresAllFieldsAndDays() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val listId = repo.mainMeals()
            val dates = setOf(today, tomorrow)
            val id = repo.saveNorm(
                name = " Cut ",
                color = 0xC4232A,
                macros = Macros(150, 60, 200),
                mealListId = listId,
                days = NormDays.Dates(dates),
            )
            val norm = repo.norms.first().single()
            assertEquals(id, norm.id)
            assertEquals("Cut", norm.name)
            assertEquals(0xC4232A, norm.color)
            assertEquals(Macros(150, 60, 200), norm.macros)
            assertEquals(listId, norm.mealListId)
            assertEquals(NormDays.Dates(dates), norm.days)
            assertEquals(1L, norm.taken)

            val weekdays = NormDays.Weekdays(setOf(today.dayOfWeek))
            repo.saveNorm(
                id = id,
                name = "Cut",
                color = 0xC4232A,
                macros = Macros(150, 60, 200),
                mealListId = listId,
                days = weekdays,
                daysGiven = true,
            )
            val updated = repo.norms.first().single()
            assertEquals(weekdays, updated.days)
            assertEquals(2L, updated.taken)

            // Days are not given anew: the taken value stays.
            repo.saveNorm(
                id = id,
                name = "Cut 2",
                color = 0x0B7A53,
                macros = Macros(160, 70, 180),
                mealListId = listId,
                days = NormDays.ByTraining(training = true, rest = false),
                daysGiven = false,
            )
            val kept = repo.norms.first().single()
            assertEquals("Cut 2", kept.name)
            assertEquals(NormDays.ByTraining(training = true, rest = false), kept.days)
            assertEquals(2L, kept.taken)

            repo.saveNorm(
                id = id,
                name = "Cut 2",
                color = 0x0B7A53,
                macros = Macros(160, 70, 180),
                mealListId = listId,
                days = NormDays.None,
                daysGiven = true,
            )
            assertEquals(NormDays.None, repo.norms.first().single().days)
            assertEquals(3L, repo.norms.first().single().taken)
        } finally {
            db.close()
        }
    }

    @Test
    fun saveNormRequiresCleanNameAndExistingMealList() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val listId = repo.mainMeals()
            assertFailsWith<IllegalArgumentException> {
                repo.saveNorm(
                    name = " ",
                    color = 0,
                    macros = Macros(1, 1, 1),
                    mealListId = listId,
                    days = NormDays.EveryDay,
                )
            }
            val missing = assertFailsWith<IllegalArgumentException> {
                repo.saveNorm(
                    name = "Norm",
                    color = 0,
                    macros = Macros(1, 1, 1),
                    mealListId = "missing",
                    days = NormDays.EveryDay,
                )
            }
            assertEquals("Meal list missing does not exist", missing.message)
        } finally {
            db.close()
        }
    }

    @Test
    fun replacingMealListInUseKeepsNormsWorking() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val listId = repo.mainMeals()
            val normId = repo.saveNorm(
                name = "Main",
                color = 0,
                macros = Macros(100, 50, 100),
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            repo.saveMealList(
                MealList(id = listId, name = "Main 2", meals = listOf("Breakfast", "Supper")),
            )
            val norm = repo.norms.first().single()
            assertEquals(normId, norm.id)
            assertEquals(listId, norm.mealListId)
            val list = repo.mealLists.first().single()
            assertEquals("Main 2", list.name)
            assertEquals(listOf("Breakfast", "Supper"), list.meals)
            assertEquals(listOf("Main"), repo.deleteMealList(listId))
        } finally {
            db.close()
        }
    }

    @Test
    fun deleteMealListIsRefusedWhileNormsUseIt() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val listId = repo.mainMeals()
            val other = repo.saveMealList(MealList(id = "", name = "Other", meals = listOf("Snack")))
            repo.saveNorm(
                name = "First",
                color = 0,
                macros = Macros(100, 50, 100),
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            repo.saveNorm(
                name = "Second",
                color = 0,
                macros = Macros(100, 50, 100),
                mealListId = listId,
                days = NormDays.None,
            )

            assertEquals(listOf("First", "Second"), repo.deleteMealList(listId))
            assertEquals(2, repo.mealLists.first().size)

            assertTrue(repo.deleteMealList(other).isEmpty())
            assertEquals(listOf("Main"), repo.mealLists.first().map { it.name })
            assertTrue(db.normDao().allMealItems().first().none { it.mealListId == other })
        } finally {
            db.close()
        }
    }

    @Test
    fun deleteNormClearsChoiceFromTodayOnOnly() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val id = repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = Macros(100, 50, 100),
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.setChoice(yesterday, DayChoice.Norm(id))
            food.setChoice(today, DayChoice.Norm(id))
            db.foodDao().putDayRow(
                FoodDayEntity(
                    day = tomorrow.toEpochDays().toInt(),
                    choice = "NORM",
                    normId = id,
                ),
            )

            repo.deleteNorm(id)

            assertTrue(repo.norms.first().isEmpty())
            assertEquals(DayChoice.Norm(id), food.day(yesterday).first().choice)
            assertNull(food.day(today).first().choice)
            assertNull(food.day(tomorrow).first().choice)
        } finally {
            db.close()
        }
    }

    @Test
    fun freezePastDaysSavesOwnerForDaysWithEntriesOnly() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val macros = Macros(100, 50, 100)
            repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = macros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", entry)
            food.add(today, "Breakfast", entry)

            repo.freezePastDays()

            val savedYesterday = food.day(yesterday).first().saved
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, macros)),
                savedYesterday,
            )
            // Today is not a past day and is not frozen.
            assertNull(food.day(today).first().saved)
            // A past day without entries is not saved.
            assertNull(food.day(twoDaysAgo).first().saved)
        } finally {
            db.close()
        }
    }

    @Test
    fun freezePastDaysSavesNoNormForDaysWithoutNorm() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            food.add(yesterday, "Breakfast", entry)

            repo.freezePastDays()

            assertEquals(SavedDay.NoNorm, food.day(yesterday).first().saved)
        } finally {
            db.close()
        }
    }

    @Test
    fun freezePastDaysTwiceChangesNothing() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = Macros(100, 50, 100),
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", entry)
            food.setDayMeals(yesterday, listOf("Brunch"))
            food.setSkipped(yesterday, listOf("Dinner"))

            repo.freezePastDays()
            val first = food.day(yesterday).first()
            repo.freezePastDays()
            val second = food.day(yesterday).first()

            assertEquals(first, second)
            assertEquals(listOf("Brunch"), second.meals)
            assertEquals(listOf("Dinner"), second.skippedMeals)
        } finally {
            db.close()
        }
    }

    @Test
    fun changedNormDoesNotChangeSavedPastDay() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val oldMacros = Macros(100, 50, 100)
            val newMacros = Macros(200, 90, 150)
            val id = repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = oldMacros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", entry)
            repo.freezePastDays()

            repo.saveNorm(
                id = id,
                name = "Renamed",
                color = 0xC4232A,
                macros = newMacros,
                mealListId = listId,
                days = NormDays.EveryDay,
                daysGiven = true,
            )
            repo.freezePastDays()

            val saved = food.day(yesterday).first().saved
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, oldMacros)),
                saved,
            )
            // The norm itself has the new numbers.
            val norm = repo.norms.first().single()
            assertEquals("Renamed", norm.name)
            assertEquals(newMacros, norm.macros)
        } finally {
            db.close()
        }
    }

    @Test
    fun freezeUsesChoiceAndTrainingRule() = runTest {
        val db = open()
        try {
            val repo = NormRepository(
                db,
                today = { today },
                trainingDays = { { it == yesterday } },
            )
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val trainingMacros = Macros(220, 120, 180)
            val restMacros = Macros(160, 90, 120)
            repo.saveNorm(
                name = "Training",
                color = 0x1F3FD6,
                macros = trainingMacros,
                mealListId = listId,
                days = NormDays.ByTraining(training = true, rest = false),
            )
            repo.saveNorm(
                name = "Rest",
                color = 0x0B7A53,
                macros = restMacros,
                mealListId = listId,
                days = NormDays.ByTraining(training = false, rest = true),
            )
            // Entries on days after the first two norms are the past of a third norm.
            food.add(yesterday, "Breakfast", entry)
            food.add(twoDaysAgo, "Breakfast", entry)
            repo.freezePastDays()

            assertEquals(
                SavedDay.WithNorm(SavedNorm("Training", 0x1F3FD6, trainingMacros)),
                food.day(yesterday).first().saved,
            )
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Rest", 0x0B7A53, restMacros)),
                food.day(twoDaysAgo).first().saved,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun freezeStoresExplicitChoice() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val macros = Macros(100, 50, 100)
            repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = macros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            val other = repo.saveNorm(
                name = "Other",
                color = 0xC4232A,
                macros = Macros(300, 100, 200),
                mealListId = listId,
                days = NormDays.None,
            )
            food.add(yesterday, "Breakfast", entry)
            db.foodDao().putDayRow(
                FoodDayEntity(
                    day = yesterday.toEpochDays().toInt(),
                    choice = "NORM",
                    normId = other,
                ),
            )

            repo.freezePastDays()

            assertEquals(
                SavedDay.WithNorm(SavedNorm("Other", 0xC4232A, Macros(300, 100, 200))),
                food.day(yesterday).first().saved,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun changingANormOrItsDaysFreezesYesterdayWithoutCallingFreezePastDays() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val oldMacros = Macros(100, 50, 100)
            val newMacros = Macros(200, 90, 150)
            val id = repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = oldMacros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", entry)

            // Changing the numbers and the days freezes yesterday with the old norm first.
            repo.saveNorm(
                id = id,
                name = "Renamed",
                color = 0xC4232A,
                macros = newMacros,
                mealListId = listId,
                days = NormDays.Weekdays(setOf(yesterday.dayOfWeek)),
                daysGiven = true,
            )

            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, oldMacros)),
                food.day(yesterday).first().saved,
            )
            assertEquals("Renamed", repo.norms.first().single().name)
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingANormFreezesYesterdayFirst() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val macros = Macros(100, 50, 100)
            val id = repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = macros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", entry)

            repo.deleteNorm(id)

            assertTrue(repo.norms.first().isEmpty())
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, macros)),
                food.day(yesterday).first().saved,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun modeIsOnlyTheFirstSetupMarkAndDoesNotChangeCounting() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val macros = Macros(100, 50, 100)
            repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = macros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", entry)
            food.add(twoDaysAgo, "Breakfast", entry)

            // The stored mode is only the mark that the first setup is done.
            repo.setMode(FoodMode.PLAIN)

            assertEquals(FoodMode.PLAIN, repo.mode.first())
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, macros)),
                food.day(yesterday).first().saved,
            )
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, macros)),
                food.day(twoDaysAgo).first().saved,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun storedPlainWithNormsCountsByTheirSchedule() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val macros = Macros(100, 50, 100)
            repo.setMode(FoodMode.PLAIN)
            repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = macros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", entry)

            repo.setMode(FoodMode.NORM)

            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, macros)),
                food.day(yesterday).first().saved,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun choiceNullOnPastDaySavesTheOwnerEvenInStoredPlainMode() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val macros = Macros(100, 50, 100)
            repo.setMode(FoodMode.PLAIN)
            repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = macros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )

            food.setChoice(yesterday, null)

            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, macros)),
                food.day(yesterday).first().saved,
            )
            assertNull(food.day(yesterday).first().choice)
        } finally {
            db.close()
        }
    }

    @Test
    fun firstNormWorksAtOnceEvenAfterThePlainSetup() = runTest {
        val db = open()
        try {
            var now = today
            val repo = NormRepository(db, today = { now })
            val food = FoodRepository(db, today = { now })
            val listId = repo.mainMeals()
            val macros = Macros(100, 50, 100)
            repo.setMode(FoodMode.PLAIN)
            repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = macros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(today, "Breakfast", entry)

            // The stored PLAIN mode does not stop the first norm from counting today.
            now = tomorrow
            repo.freezePastDays()

            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, macros)),
                food.day(today).first().saved,
            )
            assertEquals(FoodMode.PLAIN, repo.mode.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingTheLastNormLeavesThePastAndClearsToday() = runTest {
        val db = open()
        try {
            val repo = NormRepository(db, today = { today })
            val food = FoodRepository(db, today = { today })
            val listId = repo.mainMeals()
            val macros = Macros(100, 50, 100)
            val id = repo.saveNorm(
                name = "Main",
                color = 0x1F3FD6,
                macros = macros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", entry)
            food.add(today, "Breakfast", entry)
            repo.freezePastDays()
            food.setChoice(today, DayChoice.Norm(id))

            repo.deleteNorm(id)

            assertTrue(repo.norms.first().isEmpty())
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x1F3FD6, macros)),
                food.day(yesterday).first().saved,
            )
            assertNull(food.day(today).first().choice)
            assertNull(food.day(today).first().saved)
        } finally {
            db.close()
        }
    }
}
