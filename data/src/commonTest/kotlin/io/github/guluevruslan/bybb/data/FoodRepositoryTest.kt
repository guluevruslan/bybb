package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.FoodTotals
import io.github.guluevruslan.bybb.core.food.FoodUnitKind
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealKind
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.mealKind
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.food.SavedDay
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.food.UsedFood
import io.github.guluevruslan.bybb.core.food.dishNutrients
import io.github.guluevruslan.bybb.core.food.DishPart as CoreDishPart
import io.github.guluevruslan.bybb.core.food.eaten
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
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

class FoodRepositoryTest {
    private val today = LocalDate(2026, 6, 15)
    private val tomorrow = today.plus(1, DateTimeUnit.DAY)
    private val yesterday = today.minus(1, DateTimeUnit.DAY)

    private fun daysAgo(days: Int): LocalDate = today.minus(days, DateTimeUnit.DAY)

    private val egg = Nutrients(1430, 126, 95, 7)
    private val eggItem = FoodToLog(
        foodRef = "egg",
        name = "Egg",
        state = "boiled",
        amount = 1000,
        nutrients = egg,
    )

    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private class Counter {
        var value = 0
        fun next(): String = "id${value++}"
    }

    private fun repository(db: BybbDatabase, counter: Counter = Counter()): FoodRepository =
        FoodRepository(
            database = db,
            newId = { counter.next() },
            now = { 1_000L },
            today = { today },
        )

    @Test
    fun addKeepsSnapshotAndOrderInsideMeal() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val first = repo.add(
                today,
                "Lunch",
                listOf(
                    eggItem,
                    FoodToLog(
                        foodRef = "rice",
                        name = "Rice",
                        amount = 500,
                        nutrients = Nutrients(1300, 27, 3, 280),
                    ),
                ),
            )
            val third = repo.add(today, "Lunch", eggItem.copy(name = "Egg boiled"))

            val day = repo.day(today).first()
            assertEquals(listOf("Lunch"), day.entries.map { it.meal }.distinct())
            assertEquals(listOf(0, 1, 2), day.entries.map { it.position })
            assertEquals(first + third, day.entries.map { it.id })
            assertEquals(listOf("Egg", "Rice", "Egg boiled"), day.entries.map { it.name })
            assertEquals("boiled", day.entries.first().state)
            assertEquals(egg, day.entries.first().nutrients)
            assertEquals(1000, day.entries.first().amount)
            assertNull(day.entries.first().totals)
        } finally {
            db.close()
        }
    }

    @Test
    fun updateAmountChangesOnlyTheAmount() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val id = repo.add(today, "Breakfast", eggItem)
            repo.updateAmount(id, 1500)

            val entry = repo.day(today).first().entries.single()
            assertEquals(1500, entry.amount)
            assertEquals(egg, entry.nutrients)
            assertEquals("Egg", entry.name)
            val expected = eaten(egg, 1500)
            assertEquals(expected, entry.eaten)
        } finally {
            db.close()
        }
    }

    @Test
    fun futureDaysAreRefused() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            assertFailsWith<IllegalArgumentException> { repo.add(tomorrow, "Breakfast", eggItem) }
            assertFailsWith<IllegalArgumentException> {
                repo.addNumbers(tomorrow, "Snack", FoodTotals(1000))
            }
            assertFailsWith<IllegalArgumentException> {
                repo.copyMeal(today, "Breakfast", tomorrow, "Lunch")
            }
            assertFailsWith<IllegalArgumentException> { repo.setChoice(tomorrow, DayChoice.WithoutNorm) }
            assertFailsWith<IllegalArgumentException> { repo.setDayMeals(tomorrow, listOf("Brunch")) }
            assertFailsWith<IllegalArgumentException> { repo.setSkipped(tomorrow, listOf("Lunch")) }
            assertFailsWith<IllegalArgumentException> {
                repo.restore(
                    FoodLogEntry(
                        id = "x",
                        day = tomorrow,
                        meal = "Breakfast",
                        position = 0,
                        foodRef = "egg",
                        name = "Egg",
                        state = null,
                        amount = 1000,
                        nutrients = egg,
                        totals = null,
                        createdAt = 1_000L,
                    ),
                )
            }
            assertFailsWith<IllegalArgumentException> {
                repo.add(today, "Breakfast", emptyList())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun entryKeepsUnitWhenSavedChangedAndCopied() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val id = repo.add(today, "Breakfast", eggItem.copy(unit = FoodUnitKind.PIECE))
            val saved = repo.day(today).first().entries.single()
            assertEquals(FoodUnitKind.PIECE, saved.unit)
            assertEquals(1000, saved.amount)
            assertEquals(eaten(egg, 1000), saved.eaten)
            assertEquals(
                listOf(UsedFood("egg", "Breakfast", today, 1000, FoodUnitKind.PIECE)),
                repo.history(today).first(),
            )

            // Changing the amount and the unit saves both.
            repo.updateAmount(id, 1100, FoodUnitKind.PIECE)
            val changedPieces = repo.day(today).first().entries.single()
            assertEquals(FoodUnitKind.PIECE, changedPieces.unit)
            assertEquals(1100, changedPieces.amount)
            assertEquals(eaten(egg, 1100), changedPieces.eaten)

            repo.updateAmount(id, 1100, FoodUnitKind.GRAM)
            val changedGrams = repo.day(today).first().entries.single()
            assertNull(changedGrams.unit)
            assertEquals(1100, changedGrams.amount)
            assertEquals(eaten(egg, 1100), changedGrams.eaten)

            repo.updateAmount(id, 1100, FoodUnitKind.SLICE)
            assertEquals(FoodUnitKind.SLICE, repo.day(today).first().entries.single().unit)
            repo.updateAmount(id, 1100, FoodUnitKind.PIECE)

            // Copying a meal copies the unit too.
            repo.add(yesterday, "Breakfast", eggItem.copy(unit = FoodUnitKind.PIECE))
            repo.copyMeal(yesterday, "Breakfast", today, "Lunch")
            val copy = repo.day(today).first().entries.first { it.meal == "Lunch" }
            assertEquals(FoodUnitKind.PIECE, copy.unit)
            assertEquals(1000, copy.amount)
        } finally {
            db.close()
        }
    }

    @Test
    fun unknownUnitNameReadsAsGrams() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val dao = db.foodDao()
            dao.insertEntries(
                listOf(
                    FoodEntryEntity(
                        id = "unknown-unit",
                        day = today.toEpochDays().toInt(),
                        meal = "Breakfast",
                        position = 0,
                        foodRef = "egg",
                        name = "Egg",
                        amountDg = 1000,
                        kcalTenths = egg.kcal,
                        proteinDg = egg.protein,
                        fatDg = egg.fat,
                        carbsDg = egg.carbs,
                        createdAt = 1_000L,
                        unit = "PORTION",
                    ),
                    FoodEntryEntity(
                        id = "gram-unit",
                        day = today.toEpochDays().toInt(),
                        meal = "Breakfast",
                        position = 1,
                        foodRef = "egg",
                        name = "Egg 2",
                        amountDg = 1000,
                        kcalTenths = egg.kcal,
                        proteinDg = egg.protein,
                        fatDg = egg.fat,
                        carbsDg = egg.carbs,
                        createdAt = 1_000L,
                        unit = "GRAM",
                    ),
                ),
            )
            val entries = repo.day(today).first().entries
            assertEquals(listOf("unknown-unit", "gram-unit"), entries.map { it.id })
            assertTrue(entries.all { it.unit == null })
            assertTrue(repo.history(today).first().all { it.unit == null })
        } finally {
            db.close()
        }
    }

    @Test
    fun dishPartKeepsUnitAndUnknownNameReadsAsGrams() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val dish = Dish(
                name = "Omelette",
                parts = listOf(
                    DishPart("egg", "Egg", 500, egg, FoodUnitKind.PIECE),
                    DishPart("oil", "Oil", 50, egg),
                ),
            )
            repo.saveDish(dish)
            val saved = repo.dishes.first().single()
            assertEquals(FoodUnitKind.PIECE, saved.parts[0].unit)
            assertNull(saved.parts[1].unit)
            assertEquals(dish.nutrients, saved.nutrients)
            assertEquals(listOf(500, 50), saved.parts.map { it.amount })

            val dao = db.foodDao()
            dao.insertDish(FoodDishEntity(id = "dish:raw", name = "Raw"))
            dao.insertParts(
                listOf(
                    FoodDishPartEntity(
                        dishId = "dish:raw",
                        position = 0,
                        foodRef = "egg",
                        name = "Unknown",
                        amountDg = 500,
                        kcalTenths = egg.kcal,
                        proteinDg = egg.protein,
                        fatDg = egg.fat,
                        carbsDg = egg.carbs,
                        unit = "PORTION",
                    ),
                    FoodDishPartEntity(
                        dishId = "dish:raw",
                        position = 1,
                        foodRef = "egg",
                        name = "Grams name",
                        amountDg = 500,
                        kcalTenths = egg.kcal,
                        proteinDg = egg.protein,
                        fatDg = egg.fat,
                        carbsDg = egg.carbs,
                        unit = "GRAM",
                    ),
                    FoodDishPartEntity(
                        dishId = "dish:raw",
                        position = 2,
                        foodRef = "egg",
                        name = "Piece name",
                        amountDg = 500,
                        kcalTenths = egg.kcal,
                        proteinDg = egg.protein,
                        fatDg = egg.fat,
                        carbsDg = egg.carbs,
                        unit = "PIECE",
                    ),
                ),
            )
            val raw = repo.dishes.first().first { it.id == "dish:raw" }
            assertNull(raw.parts[0].unit)
            assertNull(raw.parts[1].unit)
            assertEquals(FoodUnitKind.PIECE, raw.parts[2].unit)
        } finally {
            db.close()
        }
    }

    @Test
    fun addNumbersStoresTotalsEntry() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val totals = FoodTotals(3500, 126, 95, 7)
            val id = repo.addNumbers(today, "Snack", totals, name = "Numbers")

            val entry = repo.day(today).first().entries.single()
            assertEquals(id, entry.id)
            assertEquals("Numbers", entry.name)
            assertNull(entry.foodRef)
            assertNull(entry.amount)
            assertNotNull(entry.totals)
            assertNull(entry.nutrients)
            assertEquals(totals, entry.totals)
            assertEquals(totals.toEaten(), entry.eaten)
            assertEquals(350, entry.eaten.kcalRounded())
            assertFailsWith<IllegalArgumentException> { repo.updateAmount(id, 500) }

            val onlyKcal = FoodTotals(500)
            val kcalId = repo.addNumbers(today, "Snack", onlyKcal, name = "Kcal")
            val removed = repo.remove(kcalId)
            assertEquals(onlyKcal, removed.totals)
            assertEquals(1, removed.eaten.incomplete)
            repo.restore(removed)
            val restored = repo.day(today).first().entries.first { it.id == kcalId }
            assertEquals(onlyKcal, restored.totals)
            assertEquals(50, restored.eaten.kcalRounded())
        } finally {
            db.close()
        }
    }

    @Test
    fun largeNumbersEntrySurvivesAddReadCopyRemoveAndRestore() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val lunch = FoodTotals(kcal = 12_000, protein = 400, fat = 500, carbs = 1_500)
            val id = repo.addNumbers(yesterday, "Lunch", lunch, name = "Lunch numbers")

            val read = repo.day(yesterday).first().entries.single()
            assertEquals(id, read.id)
            assertEquals(lunch, read.totals)
            assertNull(read.nutrients)
            assertNull(read.amount)
            assertEquals(1200, read.eaten.kcalRounded())
            assertEquals(150, read.eaten.carbsGrams())

            val copied = repo.copyMeal(yesterday, "Lunch", today, "Lunch")
            assertEquals(1, copied.size)
            val copy = repo.day(today).first().entries.single()
            assertEquals(lunch, copy.totals)
            assertEquals("Lunch numbers", copy.name)
            assertEquals(1200, copy.eaten.kcalRounded())

            val removed = repo.remove(copied.single())
            assertEquals(lunch, removed.totals)
            assertTrue(repo.day(today).first().entries.isEmpty())

            repo.restore(removed)
            val restored = repo.day(today).first().entries.single()
            assertEquals(removed, restored)
            assertEquals(lunch, restored.totals)
            assertEquals(1200, restored.eaten.kcalRounded())
            assertEquals(150, restored.eaten.carbsGrams())
        } finally {
            db.close()
        }
    }

    @Test
    fun entryCopiesMealKindFromTheMealList() = runTest {
        val db = open()
        try {
            val norms = NormRepository(db, today = { today })
            val food = repository(db)
            norms.saveMealList(MealList(id = "", name = "Main", meals = listOf("Breakfast", "Brunch")))
            food.add(today, "Breakfast", eggItem)
            food.add(today, "brunch", eggItem)

            val entries = food.day(today).first().entries
            assertEquals(MealKind.BREAKFAST, entries.first { it.meal == "Breakfast" }.mealKind)
            assertNull(entries.first { it.meal == "brunch" }.mealKind)

            val history = food.history(today).first()
            val breakfast = history.first { it.mealKind == "Breakfast" }
            val brunch = history.first { it.mealKind == "brunch" }
            assertEquals(MealKind.BREAKFAST, breakfast.kind)
            assertNull(brunch.kind)
            assertEquals(MealKind.BREAKFAST, mealKind(breakfast.mealKind, breakfast.kind))
            assertEquals(MealKind.SNACK, mealKind(brunch.mealKind, brunch.kind))
            assertEquals(MealKind.DINNER, mealKind("Breakfast", MealKind.DINNER))
        } finally {
            db.close()
        }
    }

    @Test
    fun removeAndRestoreUndoAtSamePosition() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val ids = repo.add(
                today,
                "Dinner",
                listOf(
                    eggItem.copy(name = "A"),
                    eggItem.copy(name = "B"),
                    eggItem.copy(name = "C"),
                ),
            )
            val before = repo.day(today).first().entries

            val removed = repo.remove(ids[1])
            assertEquals("B", removed.name)
            assertEquals(1, removed.position)
            assertEquals(listOf("A", "C"), repo.day(today).first().entries.map { it.name })
            assertEquals(listOf(0, 2), repo.day(today).first().entries.map { it.position })

            repo.restore(removed)
            val after = repo.day(today).first().entries
            assertEquals(before, after)
            assertEquals(listOf("A", "B", "C"), after.map { it.name })
            assertEquals(listOf(0, 1, 2), after.map { it.position })
        } finally {
            db.close()
        }
    }

    @Test
    fun copyMealAppendsCopiesWithNewIds() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val sourceIds = repo.add(
                yesterday,
                "Breakfast",
                listOf(eggItem.copy(name = "A"), eggItem.copy(name = "B")),
            )
            repo.add(today, "Breakfast", eggItem.copy(name = "Existing"))

            val copiedIds = repo.copyMeal(yesterday, "Breakfast", today, "Breakfast")

            assertEquals(2, copiedIds.size)
            assertTrue(copiedIds.none { it in sourceIds })
            val entries = repo.day(today).first().entries
            assertEquals(listOf("Existing", "A", "B"), entries.map { it.name })
            assertEquals(listOf(0, 1, 2), entries.map { it.position })
            assertEquals(copiedIds, entries.drop(1).map { it.id })
            assertEquals(listOf(1000, 1000), entries.drop(1).map { it.amount })
            assertEquals(egg, entries.drop(1).first().nutrients)
        } finally {
            db.close()
        }
    }

    @Test
    fun dayMealsAndSkippedMealsAreStored() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            assertNull(repo.day(today).first().meals)
            assertTrue(repo.day(today).first().skippedMeals.isEmpty())

            repo.setDayMeals(today, listOf("Brunch", "Dinner"))
            repo.setSkipped(today, listOf("Lunch", "Snack"))
            val day = repo.day(today).first()
            assertEquals(listOf("Brunch", "Dinner"), day.meals)
            assertEquals(listOf("Lunch", "Snack"), day.skippedMeals)

            repo.setDayMeals(today, null)
            repo.setSkipped(today, emptyList())
            val cleared = repo.day(today).first()
            assertNull(cleared.meals)
            assertTrue(cleared.skippedMeals.isEmpty())

            assertFailsWith<IllegalArgumentException> {
                repo.setDayMeals(today, listOf("Brunch", "brunch"))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun dayEmissionsAreCompleteSnapshots() = runTest {
        val db = open()
        val repo = repository(db)
        val seen = mutableListOf<FoodDay>()
        val tick = Channel<Unit>(Channel.UNLIMITED)
        val collector = backgroundScope.launch {
            repo.day(today).collect { day ->
                seen += day
                tick.send(Unit)
            }
        }
        try {
            val validMeals = mutableSetOf<List<String>>()
            val validSkipped = mutableSetOf<List<String>>()
            tick.receive()
            for (round in 1..20) {
                val meals = listOf("M$round-a", "M$round-b")
                val skipped = listOf("S$round-a", "S$round-b")
                validMeals += meals
                validSkipped += skipped
                repo.setDayMeals(today, meals)
                repo.setSkipped(today, skipped)
                while (true) {
                    val last = seen.lastOrNull()
                    if (last?.meals == meals && last.skippedMeals == skipped) break
                    tick.receive()
                }
            }
            assertTrue(seen.size > 1)
            seen.forEach { day ->
                val meals = day.meals
                if (meals != null) {
                    assertTrue(meals.isNotEmpty(), "own meals must not be empty")
                    assertTrue(meals in validMeals, "unexpected own meals $meals")
                }
                assertTrue(
                    day.skippedMeals.isEmpty() || day.skippedMeals in validSkipped,
                    "unexpected skipped meals ${day.skippedMeals}",
                )
            }
        } finally {
            collector.cancelAndJoin()
            db.close()
        }
    }

    @Test
    fun choiceOfPastDayRewritesSnapshot() = runTest {
        val db = open()
        try {
            val norms = NormRepository(db, today = { today })
            val food = repository(db)
            val listId = norms.saveMealList(MealList("", "Main", listOf("Breakfast", "Lunch")))
            val firstMacros = Macros(100, 50, 100)
            val secondMacros = Macros(200, 60, 80)
            val first = norms.saveNorm(
                name = "First",
                color = 0x1F3FD6,
                macros = firstMacros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", eggItem)
            norms.freezePastDays()
            assertEquals(
                SavedDay.WithNorm(SavedNorm("First", 0x1F3FD6, firstMacros)),
                food.day(yesterday).first().saved,
            )

            val second = norms.saveNorm(
                name = "Second",
                color = 0xC4232A,
                macros = secondMacros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            // Changing the norms does not touch the saved past by itself.
            assertEquals(
                SavedDay.WithNorm(SavedNorm("First", 0x1F3FD6, firstMacros)),
                food.day(yesterday).first().saved,
            )

            // A new choice for yesterday rewrites the snapshot.
            food.setChoice(yesterday, DayChoice.Norm(second))
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Second", 0xC4232A, secondMacros)),
                food.day(yesterday).first().saved,
            )

            // Editing the chosen norm today does not change yesterday.
            val thirdMacros = Macros(300, 70, 90)
            norms.saveNorm(
                id = second,
                name = "Second",
                color = 0xC4232A,
                macros = thirdMacros,
                mealListId = listId,
                days = NormDays.EveryDay,
                daysGiven = false,
            )
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Second", 0xC4232A, secondMacros)),
                food.day(yesterday).first().saved,
            )

            // No choice: the snapshot is the owner of the day as it is now.
            food.setChoice(yesterday, null)
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Second", 0xC4232A, thirdMacros)),
                food.day(yesterday).first().saved,
            )
            assertNull(food.day(yesterday).first().choice)

            // Without a norm.
            food.setChoice(yesterday, DayChoice.WithoutNorm)
            assertEquals(SavedDay.NoNorm, food.day(yesterday).first().saved)
            assertEquals(DayChoice.WithoutNorm, food.day(yesterday).first().choice)

            // Today stores the choice without a snapshot.
            food.setChoice(today, DayChoice.Norm(first))
            assertEquals(DayChoice.Norm(first), food.day(today).first().choice)
            assertNull(food.day(today).first().saved)
        } finally {
            db.close()
        }
    }

    @Test
    fun rangeSumsExactEatenWithSavedSnapshots() = runTest {
        val db = open()
        try {
            val norms = NormRepository(db, today = { today })
            val food = repository(db)
            val listId = norms.saveMealList(MealList("", "Main", listOf("Breakfast", "Lunch")))
            val macros = Macros(100, 50, 100)
            norms.saveNorm(
                name = "Main",
                color = 0x0B7A53,
                macros = macros,
                mealListId = listId,
                days = NormDays.EveryDay,
            )
            food.add(yesterday, "Breakfast", eggItem)
            food.add(
                today,
                "Breakfast",
                listOf(eggItem.copy(amount = 550), eggItem.copy(amount = 175)),
            )
            food.addNumbers(today, "Snack", FoodTotals(500))
            norms.freezePastDays()
            food.setChoice(daysAgo(3), DayChoice.WithoutNorm)

            val sums = food.range(daysAgo(5), today).first()
            assertEquals(listOf(daysAgo(3), yesterday, today), sums.map { it.day })

            assertEquals(Eaten.ZERO, sums[0].eaten)
            assertEquals(SavedDay.NoNorm, sums[0].saved)
            assertEquals(eaten(egg, 1000), sums[1].eaten)
            assertEquals(
                SavedDay.WithNorm(SavedNorm("Main", 0x0B7A53, macros)),
                sums[1].saved,
            )
            val expectedToday = eaten(egg, 725) + FoodTotals(500).toEaten()
            assertEquals(expectedToday, sums[2].eaten)
            assertNull(sums[2].saved)
        } finally {
            db.close()
        }
    }

    @Test
    fun previousDayAndHistory() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            repo.add(daysAgo(5), "Breakfast", eggItem)
            repo.add(daysAgo(2), "Breakfast", eggItem)
            repo.addNumbers(daysAgo(1), "Snack", FoodTotals(500))

            assertEquals(daysAgo(5), repo.previousDay(daysAgo(2)))
            assertEquals(daysAgo(2), repo.previousDay(daysAgo(1)))
            assertEquals(daysAgo(1), repo.previousDay(today))
            assertNull(repo.previousDay(daysAgo(5)))

            val all = repo.history(daysAgo(30)).first()
            assertEquals(
                setOf(
                    UsedFood("egg", "Breakfast", daysAgo(5), 1000),
                    UsedFood("egg", "Breakfast", daysAgo(2), 1000),
                ),
                all.toSet(),
            )

            // Entries before the requested day are not read.
            val recent = repo.history(daysAgo(3)).first()
            assertEquals(listOf(UsedFood("egg", "Breakfast", daysAgo(2), 1000)), recent)
        } finally {
            db.close()
        }
    }

    @Test
    fun productsAndDishesExcludeArchivedAndKeepOldEntries() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val productId = repo.saveProduct(
                OwnProduct(
                    name = "Cottage",
                    nutrients = Nutrients(1200, 160, 50, 30),
                ),
            )
            assertTrue(productId.startsWith("own:"))
            assertEquals(listOf("Cottage"), repo.products.first().map { it.name })

            val dish = Dish(
                name = "Omelette",
                totalWeight = 2500,
                parts = listOf(
                    DishPart("egg", "Egg", 2000, egg),
                    DishPart(productId, "Cottage", 1000, Nutrients(1200, 160, 50, 30)),
                ),
            )
            val expectedDish = dishNutrients(
                listOf(
                    CoreDishPart(egg, 2000),
                    CoreDishPart(Nutrients(1200, 160, 50, 30), 1000),
                ),
                2500,
            )
            assertEquals(expectedDish, dish.nutrients)
            val dishId = repo.saveDish(dish)
            assertTrue(dishId.startsWith("dish:"))
            assertEquals(listOf(expectedDish), repo.dishes.first().map { it.nutrients })

            repo.add(today, "Breakfast", FoodToLog(dishId, "Omelette", amount = 1000, nutrients = expectedDish))

            repo.archiveProduct(productId)
            repo.archiveDish(dishId)
            assertTrue(repo.products.first().isEmpty())
            assertTrue(repo.dishes.first().isEmpty())
            val entry = repo.day(today).first().entries.single()
            assertEquals("Omelette", entry.name)
            assertEquals(expectedDish, entry.nutrients)

            // Saving with a known id updates the dish.
            val saved = repo.saveDish(dish.copy(id = dishId, name = "Omelette 2"))
            assertEquals(dishId, saved)
            assertEquals("Omelette 2", repo.dishes.first().single().name)
        } finally {
            db.close()
        }
    }

    @Test
    fun countEntriesAndRecalculationBorders() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val old = Nutrients(1000, 100, 100, 100)
            val productId = repo.saveProduct(OwnProduct(name = "P", nutrients = old))
            val refs = listOf(today, daysAgo(6), daysAgo(7), daysAgo(29), daysAgo(30), daysAgo(31))
            for (day in refs) {
                repo.add(day, "Breakfast", FoodToLog(productId, "P", amount = 1000, nutrients = old))
            }

            val counts = repo.countEntries(productId, today)
            assertEquals(EntryCounts(sevenDays = 2, thirtyDays = 4, allTime = 6), counts)

            val seven = Nutrients(2000, 200, 50, 50)
            repo.updateProduct(
                OwnProduct(id = productId, name = "P", nutrients = seven),
                Recalculate.DAYS7,
                today,
            )
            assertEquals(seven, nutrientsOn(repo, today))
            assertEquals(seven, nutrientsOn(repo, daysAgo(6)))
            assertEquals(old, nutrientsOn(repo, daysAgo(7)))
            assertEquals(old, nutrientsOn(repo, daysAgo(29)))
            assertEquals(old, nutrientsOn(repo, daysAgo(30)))
            assertEquals(old, nutrientsOn(repo, daysAgo(31)))
            assertEquals("P", repo.day(today).first().entries.single().name)

            val thirty = Nutrients(3000, 300, 60, 60)
            repo.updateProduct(
                OwnProduct(id = productId, name = "P", nutrients = thirty),
                Recalculate.DAYS30,
                today,
            )
            assertEquals(thirty, nutrientsOn(repo, today))
            assertEquals(thirty, nutrientsOn(repo, daysAgo(6)))
            assertEquals(thirty, nutrientsOn(repo, daysAgo(7)))
            assertEquals(thirty, nutrientsOn(repo, daysAgo(29)))
            assertEquals(old, nutrientsOn(repo, daysAgo(30)))
            assertEquals(old, nutrientsOn(repo, daysAgo(31)))

            val all = Nutrients(4000, 400, 70, 70)
            repo.updateProduct(
                OwnProduct(id = productId, name = "P", nutrients = all),
                Recalculate.ALL,
                today,
            )
            assertEquals(all, nutrientsOn(repo, daysAgo(31)))

            val not = Nutrients(5000, 500, 80, 80)
            repo.updateProduct(
                OwnProduct(id = productId, name = "P", nutrients = not),
                Recalculate.NOT,
                today,
            )
            assertEquals(all, nutrientsOn(repo, today))
            assertEquals(all, nutrientsOn(repo, daysAgo(31)))
            assertEquals(not, repo.products.first().single().nutrients)
        } finally {
            db.close()
        }
    }

    @Test
    fun correctedProductUpdatesContainingDishesAndTheirEntries() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val old = Nutrients(1000, 100, 100, 100)
            val productId = repo.saveProduct(OwnProduct(name = "P", nutrients = old))
            val dish = Dish(
                name = "Dish",
                totalWeight = 2000,
                parts = listOf(
                    DishPart(productId, "P", 2000, old),
                    DishPart("egg", "Egg", 1000, egg),
                ),
            )
            val dishId = repo.saveDish(dish)
            val oldDish = dish.nutrients
            repo.add(today, "Lunch", FoodToLog(productId, "P", amount = 1000, nutrients = old))
            repo.add(today, "Lunch", FoodToLog(dishId, "Dish logged", amount = 1000, nutrients = oldDish))
            repo.add(daysAgo(8), "Lunch", FoodToLog(dishId, "Dish logged", amount = 1000, nutrients = oldDish))

            val newProduct = Nutrients(2000, 200, 100, 100)
            repo.updateProduct(
                OwnProduct(id = productId, name = "P", nutrients = newProduct),
                Recalculate.DAYS7,
                today,
            )
            val newDish = dishNutrients(
                listOf(
                    CoreDishPart(newProduct, 2000),
                    CoreDishPart(egg, 1000),
                ),
                2000,
            )
            assertNotEquals(oldDish, newDish)
            assertEquals(
                newProduct,
                repo.day(today).first().entries.first { it.foodRef == productId }.nutrients,
            )
            val entriesToday = repo.day(today).first().entries
            val dishToday = entriesToday.first { it.foodRef == dishId }
            assertEquals(newDish, dishToday.nutrients)
            assertEquals("Dish logged", dishToday.name)
            val oldDishEntry = repo.day(daysAgo(8)).first().entries.single()
            assertEquals(oldDish, oldDishEntry.nutrients)

            // The dish definition gets the new product snapshot even without recalculation.
            val newer = Nutrients(3000, 300, 100, 100)
            repo.updateProduct(
                OwnProduct(id = productId, name = "P", nutrients = newer),
                Recalculate.NOT,
                today,
            )
            val storedDish = repo.dishes.first().single()
            assertEquals(newer, storedDish.parts.first { it.foodRef == productId }.nutrients)
            val newerDish = dishNutrients(
                listOf(
                    CoreDishPart(newer, 2000),
                    CoreDishPart(egg, 1000),
                ),
                2000,
            )
            assertEquals(newerDish, storedDish.nutrients)
            // Entries keep what they were logged with.
            assertEquals(newDish, repo.day(today).first().entries.first { it.foodRef == dishId }.nutrients)
            assertEquals(oldDish, repo.day(daysAgo(8)).first().entries.single().nutrients)
        } finally {
            db.close()
        }
    }

    @Test
    fun updateDishRecalculatesItsEntriesForThePeriod() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val dish = Dish(
                name = "Omelette",
                totalWeight = 1000,
                parts = listOf(DishPart("egg", "Egg", 1000, egg)),
            )
            val dishId = repo.saveDish(dish)
            val oldDish = dish.nutrients
            repo.add(today, "Breakfast", FoodToLog(dishId, "Omelette", amount = 1000, nutrients = oldDish))
            repo.add(daysAgo(8), "Breakfast", FoodToLog(dishId, "Omelette", amount = 1000, nutrients = oldDish))

            val richer = Nutrients(2000, 200, 150, 10)
            val changed = dish.copy(
                id = dishId,
                parts = listOf(
                    DishPart("egg", "Egg", 1000, egg),
                    DishPart("butter", "Butter", 1000, richer),
                ),
                totalWeight = 2000,
            )
            repo.updateDish(changed, Recalculate.DAYS7, today)

            val newDish = changed.nutrients
            val todayEntry = repo.day(today).first().entries.single()
            assertEquals(newDish, todayEntry.nutrients)
            assertEquals("Omelette", todayEntry.name)
            assertEquals(oldDish, repo.day(daysAgo(8)).first().entries.single().nutrients)

            assertFailsWith<IllegalArgumentException> {
                repo.updateDish(changed.copy(id = "dish:missing"), Recalculate.NOT, today)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun brokenRowsAreReadWithoutCrash() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val validProduct = repo.saveProduct(
                OwnProduct(name = "Good", nutrients = Nutrients(1000, 100, 50, 20)),
            )
            val dao = db.foodDao()
            dao.insertProduct(
                FoodProductEntity(id = "own:bad", name = "Bad", kcalTenths = 99_999),
            )
            val goodId = repo.add(today, "Breakfast", eggItem)
            dao.insertEntries(
                listOf(
                    FoodEntryEntity(
                        id = "broken1",
                        day = today.toEpochDays().toInt(),
                        meal = "Breakfast",
                        position = 1,
                        name = "Broken",
                        kcalTenths = -5,
                        amountDg = 1000,
                        createdAt = 1_000L,
                    ),
                    FoodEntryEntity(
                        id = "partial",
                        day = today.toEpochDays().toInt(),
                        meal = "Breakfast",
                        position = 2,
                        name = "Partial",
                        kcalTenths = 500,
                        proteinDg = 10,
                        amountDg = 1000,
                        createdAt = 1_000L,
                    ),
                    FoodEntryEntity(
                        id = "broken-number",
                        day = today.toEpochDays().toInt(),
                        meal = "Breakfast",
                        position = 3,
                        name = "Broken numbers",
                        totalKcalTenths = 100_000,
                        createdAt = 1_100L,
                    ),
                    FoodEntryEntity(
                        id = "partial-number",
                        day = today.toEpochDays().toInt(),
                        meal = "Breakfast",
                        position = 4,
                        name = "Partial numbers",
                        totalKcalTenths = 500,
                        totalProteinDg = 10,
                        createdAt = 1_200L,
                    ),
                    FoodEntryEntity(
                        id = "both-groups",
                        day = today.toEpochDays().toInt(),
                        meal = "Breakfast",
                        position = 5,
                        name = "Both",
                        amountDg = 1000,
                        kcalTenths = 500,
                        totalKcalTenths = 500,
                        createdAt = 1_300L,
                    ),
                    FoodEntryEntity(
                        id = "no-group",
                        day = today.toEpochDays().toInt(),
                        meal = "Breakfast",
                        position = 6,
                        name = "None",
                        createdAt = 1_400L,
                    ),
                ),
            )
            dao.putDayRow(
                FoodDayEntity(
                    day = today.toEpochDays().toInt(),
                    saved = true,
                    savedName = "Partial snapshot",
                    choice = "NORM",
                    normId = "missing-norm",
                ),
            )

            assertEquals(listOf(validProduct), repo.products.first().map { it.id })
            val day = repo.day(today).first()
            assertEquals(listOf(goodId, "partial", "partial-number"), day.entries.map { it.id })
            val partial = day.entries.first { it.id == "partial" }
            assertEquals(500, partial.nutrients?.kcal)
            assertNull(partial.nutrients?.protein)
            assertNull(partial.totals)
            val partialNumber = day.entries.first { it.id == "partial-number" }
            assertEquals(FoodTotals(500), partialNumber.totals)
            assertEquals(50, partialNumber.eaten.kcalRounded())
            assertNull(partialNumber.nutrients)
            assertEquals(SavedDay.NoNorm, day.saved)
            assertEquals(DayChoice.Norm("missing-norm"), day.choice)

            val sums = repo.range(today, today).first()
            assertEquals(1, sums.size)
            assertEquals(
                eaten(egg, 1000) + eaten(Nutrients(500), 1000) + FoodTotals(500).toEaten(),
                sums.single().eaten,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun dishOfDishAndTooSmallCookedWeightAreRefused() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val productId = repo.saveProduct(
                OwnProduct(name = "P", nutrients = Nutrients(1000, 100, 100, 100)),
            )
            val dishId = repo.saveDish(
                Dish(
                    name = "Base",
                    parts = listOf(DishPart(productId, "P", 1000, Nutrients(1000, 100, 100, 100))),
                ),
            )
            assertFailsWith<IllegalArgumentException> {
                repo.saveDish(
                    Dish(
                        name = "Nested",
                        parts = listOf(DishPart(dishId, "Base", 1000, Nutrients(1000, 100, 100, 100))),
                    ),
                )
            }
            assertFailsWith<IllegalArgumentException> {
                repo.updateDish(
                    Dish(
                        id = dishId,
                        name = "Base",
                        parts = listOf(DishPart(dishId, "Base", 1000, Nutrients(1000, 100, 100, 100))),
                    ),
                    Recalculate.NOT,
                    today,
                )
            }
            // 100 g of 900 kcal/100 g cooked down to 50 g would be 1800 kcal/100 g.
            val tooSmall = Dish(
                name = "Tiny",
                totalWeight = 500,
                parts = listOf(DishPart("egg", "Egg", 1000, Nutrients(9000, 1000, 1000, 1000))),
            )
            assertFailsWith<IllegalArgumentException> { repo.saveDish(tooSmall) }
            assertTrue(repo.dishes.first().map { it.id } == listOf(dishId))
        } finally {
            db.close()
        }
    }

    @Test
    fun correctingAProductInADishAboveTheLimitsDoesNotThrow() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val old = Nutrients(1000, 100, 100, 100)
            val productId = repo.saveProduct(OwnProduct(name = "P", nutrients = old))
            val dishId = repo.saveDish(
                Dish(
                    name = "Dish",
                    totalWeight = 500,
                    parts = listOf(DishPart(productId, "P", 1000, old)),
                ),
            )
            val before = repo.dishes.first().single()
            assertEquals(2000, before.nutrients.kcal)
            repo.add(today, "Lunch", FoodToLog(dishId, "Dish", amount = 500, nutrients = before.nutrients))

            val high = Nutrients(9000, 1000, 1000, 1000)
            repo.updateProduct(OwnProduct(id = productId, name = "P", nutrients = high), Recalculate.ALL, today)

            val after = repo.dishes.first().single()
            assertEquals(Nutrients.MAX_KCAL, after.nutrients.kcal)
            assertEquals(Nutrients.MAX_MACRO, after.nutrients.protein)
            val entry = repo.day(today).first().entries.single()
            assertEquals(Nutrients.MAX_KCAL, entry.nutrients?.kcal)
            assertEquals(Nutrients.MAX_MACRO, entry.nutrients?.protein)
        } finally {
            db.close()
        }
    }

    @Test
    fun dishServingsAreSavedAndWrongValuesReadAsNull() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val id = repo.saveDish(
                Dish(
                    name = "Soup",
                    totalWeight = 30000,
                    parts = listOf(DishPart("egg", "Egg", 2000, egg)),
                    servings = 8,
                ),
            )
            assertEquals(8, repo.dishes.first().single().servings)
            val noServings = repo.saveDish(
                Dish(
                    name = "Salt",
                    totalWeight = 30000,
                    parts = listOf(DishPart("egg", "Egg", 2000, egg)),
                ),
            )
            assertNull(repo.dishes.first().first { it.id == noServings }.servings)

            // Out-of-range values written directly read as null instead of breaking the dish.
            val dao = db.foodDao()
            for ((suffix, value) in listOf("zero" to 0, "big" to 100)) {
                val rawId = "dish:$suffix"
                dao.insertDish(FoodDishEntity(id = rawId, name = "Raw $suffix", servings = value))
                dao.insertParts(
                    listOf(
                        FoodDishPartEntity(
                            dishId = rawId,
                            position = 0,
                            foodRef = "egg",
                            name = "Egg",
                            amountDg = 1000,
                            kcalTenths = egg.kcal,
                            proteinDg = egg.protein,
                            fatDg = egg.fat,
                            carbsDg = egg.carbs,
                        ),
                    ),
                )
            }
            val dishes = repo.dishes.first()
            assertNull(dishes.first { it.id == "dish:zero" }.servings)
            assertNull(dishes.first { it.id == "dish:big" }.servings)

            // A wrong value saved through the repository is stored as not given.
            repo.saveDish(
                Dish(
                    id = id,
                    name = "Soup",
                    totalWeight = 30000,
                    parts = listOf(DishPart("egg", "Egg", 2000, egg)),
                    servings = 100,
                ),
            )
            assertNull(repo.dishes.first().first { it.id == id }.servings)
        } finally {
            db.close()
        }
    }

    @Test
    fun entryKeepsUnitAmountOfADishAndCopiesIt() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val dishId = repo.saveDish(
                Dish(
                    name = "Soup",
                    totalWeight = 30000,
                    parts = listOf(DishPart("egg", "Egg", 2000, egg)),
                    servings = 8,
                ),
            )
            val nutrients = repo.dishes.first().single().nutrients
            val id = repo.add(
                today,
                "Breakfast",
                FoodToLog(
                    foodRef = dishId,
                    name = "Soup",
                    amount = 3750,
                    nutrients = nutrients,
                    unit = FoodUnitKind.PART,
                    unitAmount = 3750,
                ),
            )
            val saved = repo.day(today).first().entries.single()
            assertEquals(FoodUnitKind.PART, saved.unit)
            assertEquals(3750, saved.unitAmount)
            assertTrue(saved.unitWeighted)
            assertEquals(eaten(nutrients, 3750), saved.eaten)
            assertEquals(
                listOf(UsedFood(dishId, "Breakfast", today, 3750, FoodUnitKind.PART, 3750)),
                repo.history(today).first(),
            )

            // Editing the amount in the same unit keeps the unit weight of the entry.
            repo.updateAmount(id, 7500, FoodUnitKind.PART)
            val changed = repo.day(today).first().entries.single()
            assertEquals(7500, changed.amount)
            assertEquals(3750, changed.unitAmount)
            // Switching to grams forgets the unit weight.
            repo.updateAmount(id, 7500, FoodUnitKind.GRAM)
            val grams = repo.day(today).first().entries.single()
            assertNull(grams.unit)
            assertNull(grams.unitAmount)
            // Switching from grams to a dish part takes the unit weight of the dish today.
            repo.updateAmount(id, 3750, FoodUnitKind.PART)
            val partAgain = repo.day(today).first().entries.single()
            assertEquals(FoodUnitKind.PART, partAgain.unit)
            assertEquals(3750, partAgain.unitAmount)
            assertTrue(partAgain.unitWeighted)

            // Copying a meal copies the unit, the unit weight and whether grams are real.
            repo.add(
                yesterday,
                "Breakfast",
                FoodToLog(
                    foodRef = dishId,
                    name = "Soup",
                    amount = 3750,
                    nutrients = nutrients,
                    unit = FoodUnitKind.PART,
                    unitAmount = 3750,
                    unitWeighted = false,
                ),
            )
            val old = repo.day(yesterday).first().entries.single()
            assertFalse(old.unitWeighted)
            assertEquals(3750, old.unitAmount)
            repo.copyMeal(yesterday, "Breakfast", today, "Lunch")
            val copy = repo.day(today).first().entries.first { it.meal == "Lunch" }
            assertEquals(FoodUnitKind.PART, copy.unit)
            assertEquals(3750, copy.unitAmount)
            assertFalse(copy.unitWeighted)
        } finally {
            db.close()
        }
    }

    @Test
    fun wrongUnitAmountValuesReadAsNull() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            // Out-of-range and non-dish values are dropped on add.
            repo.add(
                today,
                "Breakfast",
                listOf(
                    FoodToLog(
                        foodRef = "dish:x",
                        name = "Zero",
                        amount = 1000,
                        nutrients = egg,
                        unit = FoodUnitKind.PART,
                        unitAmount = 0,
                    ),
                    FoodToLog(
                        foodRef = "egg",
                        name = "Piece",
                        amount = 1000,
                        nutrients = egg,
                        unit = FoodUnitKind.PIECE,
                        unitAmount = 750,
                    ),
                ),
            )
            val added = repo.day(today).first().entries
            assertTrue(added.all { it.unitAmount == null })

            // Broken rows written directly read with null unit amounts, not dropped.
            val dao = db.foodDao()
            dao.insertEntries(
                listOf(
                    FoodEntryEntity(
                        id = "bad-range",
                        day = today.toEpochDays().toInt(),
                        meal = "Lunch",
                        position = 0,
                        foodRef = "dish:x",
                        name = "Range",
                        amountDg = 1000,
                        kcalTenths = egg.kcal,
                        proteinDg = egg.protein,
                        fatDg = egg.fat,
                        carbsDg = egg.carbs,
                        createdAt = 1L,
                        unit = "PART",
                        unitAmountDg = 100_000,
                    ),
                    FoodEntryEntity(
                        id = "bad-kind",
                        day = today.toEpochDays().toInt(),
                        meal = "Lunch",
                        position = 1,
                        foodRef = "egg",
                        name = "Kind",
                        amountDg = 1000,
                        kcalTenths = egg.kcal,
                        proteinDg = egg.protein,
                        fatDg = egg.fat,
                        carbsDg = egg.carbs,
                        createdAt = 1L,
                        unit = "PIECE",
                        unitAmountDg = 750,
                    ),
                ),
            )
            val broken = repo.day(today).first().entries.filter { it.meal == "Lunch" }
            assertEquals(listOf("bad-range", "bad-kind"), broken.map { it.id })
            assertTrue(broken.all { it.unitAmount == null })
        } finally {
            db.close()
        }
    }

    @Test
    fun productBrandIsSavedChangedAndBlankReadsAsNull() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val nutrients = Nutrients(1010, 10, 1, 274)
            val id = repo.saveProduct(
                OwnProduct(name = "Кетчуп", brand = "  Heinz  ", nutrients = nutrients),
            )
            assertEquals("Heinz", repo.products.first().single().brand)

            repo.updateProduct(
                OwnProduct(id = id, name = "Кетчуп", brand = "Махеевъ", nutrients = nutrients),
                Recalculate.NOT,
                today,
            )
            assertEquals("Махеевъ", repo.products.first().single().brand)

            // Changing only the brand does not touch past entries.
            val entryId = repo.add(
                today,
                "Lunch",
                FoodToLog(
                    foodRef = id,
                    name = "Кетчуп",
                    state = "Heinz",
                    amount = 1000,
                    nutrients = nutrients,
                ),
            )
            repo.updateProduct(
                OwnProduct(id = id, name = "Кетчуп", brand = "Махеевъ", nutrients = nutrients),
                Recalculate.ALL,
                today,
            )
            val entry = repo.day(today).first().entries.single()
            assertEquals(entryId, entry.id)
            assertEquals("Кетчуп", entry.name)
            assertEquals("Heinz", entry.state)

            // A blank brand is stored and read as null.
            repo.updateProduct(
                OwnProduct(id = id, name = "Кетчуп", brand = "   ", nutrients = nutrients),
                Recalculate.NOT,
                today,
            )
            assertNull(repo.products.first().single().brand)

            db.foodDao().insertProduct(
                FoodProductEntity(
                    id = "own:blank",
                    name = "Соус",
                    kcalTenths = nutrients.kcal,
                    proteinDg = nutrients.protein,
                    fatDg = nutrients.fat,
                    carbsDg = nutrients.carbs,
                    brand = "  ",
                ),
            )
            assertNull(repo.products.first().first { it.id == "own:blank" }.brand)
        } finally {
            db.close()
        }
    }

    @Test
    fun dishesFlowNeverShowsADishWithOldPartsWhileSavedRepeatedly() = runTest {
        val db = open()
        try {
            val repo = repository(db)
            val nutrients = Nutrients(1000, 100, 50, 200)
            val id = repo.saveDish(
                Dish(
                    name = "Dish v0",
                    parts = listOf(DishPart("egg", "Part v0", 1000, nutrients)),
                ),
            )
            val collected = collectInBackground(repo.dishes)
            try {
                for (version in 1..8) {
                    repo.updateDish(
                        Dish(
                            id = id,
                            name = "Dish v$version",
                            parts = listOf(
                                DishPart("egg", "Part v$version", 1000 + version, nutrients),
                            ),
                        ),
                        Recalculate.NOT,
                        today,
                    )
                }
                val seen = mutableListOf<List<Dish>>()
                seen.add(collected.channel.receive())
                while (true) {
                    val next = collected.channel.tryReceive().getOrNull() ?: break
                    seen.add(next)
                }
                assertTrue(seen.isNotEmpty())
                for (emission in seen) {
                    if (emission.isEmpty()) continue
                    val dish = emission.single()
                    val part = dish.parts.single()
                    assertEquals(dish.name.removePrefix("Dish v"), part.name.removePrefix("Part v"))
                    val version = dish.name.removePrefix("Dish v").toInt()
                    assertEquals(1000 + version, part.amount)
                }
            } finally {
                collected.stop()
            }
        } finally {
            db.close()
        }
    }

    private suspend fun nutrientsOn(repo: FoodRepository, day: LocalDate): Nutrients =
        assertNotNull(repo.day(day).first().entries.single().nutrients)
}
