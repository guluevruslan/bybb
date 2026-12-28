package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.food.Macros
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.Nutrients
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Every change of a record that can be shared leaves its time in `updated_at`. */
class UpdatedAtTest {
    private val today = LocalDate(2026, 12, 28)
    private val color = ProgramColor(0x1F3FD6)
    private var instant = Instant.fromEpochMilliseconds(1_798_000_000_000L)

    private fun programItem(exerciseId: String) = ProgramItem(
        id = "",
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
    )

    /** Moves the clock and returns its new value, the time the next change must get. */
    private fun tick(): Long {
        instant += 1.minutes
        return instant.toEpochMilliseconds()
    }

    private suspend fun withDatabase(block: suspend (BybbDatabase) -> Unit) {
        val db = Room.inMemoryDatabaseBuilder<BybbDatabase>().setDriver(BundledSQLiteDriver()).build()
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    @Test
    fun exerciseAndBodyRecord() = databaseTest {
        withDatabase { db ->
            val created = tick()
            val id = ExerciseRepository(db, now = { instant }).create(
                NewExercise("Row", CatalogSection.EXERCISE, MuscleGroup.BACK, SetKind.REPS, null, null),
            )
            assertEquals(created, db.exerciseDao().byId(id)?.updatedAt)

            val body = BodyRepository(db, today = { today }, now = { instant })
            body.save(today, mapOf(BodyMetric.WEIGHT to 80_000), today)
            assertEquals(listOf<Long?>(created), db.bodyDao().all().first().map { it.updatedAt })
            val changed = tick()
            body.save(today, mapOf(BodyMetric.WEIGHT to 81_000), today)
            assertEquals(listOf<Long?>(changed), db.bodyDao().all().first().map { it.updatedAt })
        }
    }

    @Test
    fun everyChangeOfAProgram() = databaseTest {
        withDatabase { db ->
            val programs = ProgramRepository(db, now = { instant })
            val item = programItem("bench")
            val created = tick()
            val id = programs.create(NewProgram("Push", color, null, listOf(item, item.copy(exerciseId = "dip"))))
            suspend fun time(program: String = id) = db.programDao().byId(program)?.updatedAt
            assertEquals(created, time())

            val changes = listOf<Pair<String, suspend () -> Unit>>(
                "rename" to { programs.rename(id, "Pull", color) },
                "edit" to { programs.edit(id, "Pull", color, listOf(item, item.copy(exerciseId = "dip"))) },
                "changeItems" to { programs.changeItems(id) { items -> items.map { it.copy(restSeconds = 60) } } },
                "change" to { programs.change(id, "Push", color) { it } },
                "save" to { programs.save(id, "Push", color, "run", null) { it } },
                "setFigure" to { programs.setFigure(id, null) },
                "setSchedule" to { programs.setSchedule(id, Schedule(Repeat.EveryDays(2))) },
                "reorderItems" to { programs.reorderItems(id, db.programDao().itemIds(id).reversed()) },
            )
            for ((name, change) in changes) {
                val at = tick()
                change()
                assertEquals(at, time(), name)
            }

            val last = time()
            val copied = tick()
            val copy = programs.copy(id, "Copy")
            assertEquals(copied, time(copy))
            assertEquals(last, time(), "The source of a copy is not changed")

            // Personal marks are not a new version of the program.
            tick()
            programs.skipDay(id, today, today)
            programs.setNotifyDuring(id, true)
            assertEquals(last, time())
        }
    }

    @Test
    fun everyChangeOfAFinishedWorkout() = databaseTest {
        withDatabase { db ->
            val programs = ProgramRepository(db, now = { instant })
            val workouts = WorkoutRepository(db, now = { instant })
            val dao = db.workoutDao()
            val program = programs.create(NewProgram("Push", color, null, listOf(programItem("bench"))))
            tick()
            val id = workouts.start(program)
            suspend fun time() = dao.byId(id)?.updatedAt
            val itemId = dao.itemIds(id).single()
            val values = SetValues(weightGrams = 60_000, reps = 8)
            val setId = workouts.logSet(itemId, SetKind.WEIGHT_REPS, values, warmUp = false)
            workouts.setNote(id, "Good")
            assertNull(time(), "A running workout has no time")

            val prepared = tick()
            workouts.setPrep(itemId, 15)
            assertEquals(prepared, db.programDao().byId(program)?.updatedAt, "The preparation is part of the program")

            val finished = tick()
            workouts.finish(id)
            assertEquals(finished, time())

            var addedSet = ""
            var addedItem = ""
            val changes = listOf<Pair<String, suspend () -> Unit>>(
                "setNote" to { workouts.setNote(id, "Better") },
                "setFinishedMinutes" to { workouts.setFinishedMinutes(id, 45) },
                "addFinishedSet" to {
                    addedSet = workouts.addFinishedSet(itemId, SetKind.WEIGHT_REPS, values, warmUp = false)
                },
                "correctFinishedSet" to {
                    workouts.correctFinishedSet(setId, SetKind.WEIGHT_REPS, values.copy(reps = 9), warmUp = false)
                },
                "deleteFinishedSet" to { workouts.deleteFinishedSet(addedSet) },
                "addFinishedItem" to { addedItem = workouts.addFinishedItem(id, "walk") },
                "setFinishedActivity" to { workouts.setFinishedActivity(addedItem, 600) },
            )
            for ((name, change) in changes) {
                val at = tick()
                change()
                assertEquals(at, time(), name)
            }
        }
    }

    @Test
    fun productsAndTheDishesTheyChange() = databaseTest {
        withDatabase { db ->
            val food = FoodRepository(db, now = { instant.toEpochMilliseconds() }, today = { today })
            val dao = db.foodDao()
            val nutrients = Nutrients(kcal = 1000, protein = 100, fat = 50, carbs = 100)
            val created = tick()
            val productId = food.saveProduct(OwnProduct(id = "", name = "Curd", nutrients = nutrients))
            val product = OwnProduct(id = productId, name = "Curd", nutrients = nutrients)
            val part = DishPart(foodRef = productId, name = "Curd", nutrients = nutrients, amount = 1000)
            val dishId = food.saveDish(Dish(id = "", name = "Bowl", parts = listOf(part)))
            suspend fun productTime() = assertNotNull(dao.productById(productId)).updatedAt
            suspend fun dishTime() = assertNotNull(dao.dishById(dishId)).updatedAt
            assertEquals(created, productTime())
            assertEquals(created, dishTime())

            val renamed = tick()
            food.updateProduct(product.copy(name = "Cottage cheese"), Recalculate.NOT, today)
            assertEquals(renamed, productTime())
            assertEquals(created, dishTime(), "The dish has the same nutrients")

            val changed = tick()
            food.updateProduct(product.copy(nutrients = nutrients.copy(fat = 90)), Recalculate.NOT, today)
            assertEquals(changed, productTime())
            assertEquals(changed, dishTime(), "The dish got other nutrients")

            val edited = tick()
            food.updateDish(Dish(id = dishId, name = "Big bowl", parts = listOf(part)), Recalculate.NOT, today)
            assertEquals(edited, dishTime())
            assertEquals(changed, productTime())

            val archived = tick()
            food.archiveProduct(productId)
            food.archiveDish(dishId)
            assertEquals(archived, productTime())
            assertEquals(archived, dishTime())
        }
    }

    @Test
    fun normsAndMealLists() = databaseTest {
        withDatabase { db ->
            val norms = NormRepository(db, today = { today }, now = { instant })
            val dao = db.normDao()
            val created = tick()
            val listId = norms.saveMealList(MealList("", "Usual", listOf("Breakfast", "Dinner")))
            val macros = Macros(140, 60, 200)
            val normId = norms.saveNorm(null, "Usual", 1, macros, listId, NormDays.EveryDay)
            norms.setPlainMeals(listOf("Lunch"))
            suspend fun times() = listOf(
                dao.normById(normId)?.updatedAt,
                dao.mealListById(listId)?.updatedAt,
                dao.mealListById(PLAIN_MEAL_LIST_ID)?.updatedAt,
            )
            assertEquals(listOf<Long?>(created, created, created), times())

            val norm = tick()
            norms.saveNorm(normId, "Usual", 2, macros, listId, NormDays.EveryDay, daysGiven = false)
            assertEquals(listOf<Long?>(norm, created, created), times())
            val list = tick()
            norms.saveMealList(MealList(listId, "Usual", listOf("Breakfast")))
            assertEquals(listOf<Long?>(norm, list, created), times())
            val plain = tick()
            norms.setPlainMeals(listOf("Lunch", "Dinner"))
            assertEquals(listOf<Long?>(norm, list, plain), times())
        }
    }
}
