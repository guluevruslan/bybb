package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset

class BestSetsTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private suspend fun seedProgram(
        db: BybbDatabase,
        id: String,
        exercises: List<String>,
    ) {
        val dao = db.programDao()
        dao.insert(ProgramEntity(id = id, name = id, color = 0x0B7A53, position = 0))
        dao.insertItems(
            exercises.mapIndexed { index, exerciseId ->
                ProgramItemEntity(
                    id = "$id-item-$index",
                    programId = id,
                    exerciseId = exerciseId,
                    position = index,
                    restSeconds = 60,
                    weightStepGrams = 2500,
                    prepSeconds = 5,
                )
            },
        )
    }

    private suspend fun seedExercise(
        db: BybbDatabase,
        id: String,
        kind: SetKind,
        section: CatalogSection = CatalogSection.EXERCISE,
    ) {
        db.exerciseDao().insert(
            ExerciseEntity(
                id = id,
                name = id,
                sectionText = section.name,
                muscleGroupText = if (section == CatalogSection.ACTIVITY) null else MuscleGroup.LEGS.name,
                kindText = kind.name,
            ),
        )
    }

    private class Harness(
        val db: BybbDatabase,
        var now: Instant = Instant.parse("2026-12-24T18:00:00Z"),
        var offset: UtcOffset = UtcOffset(seconds = 10_800),
    ) {
        private var counter = 0
        val repository = WorkoutRepository(
            database = db,
            now = { now },
            offset = { offset },
            newId = { "id-${counter++}" },
        )
    }

    private suspend fun Harness.finishWorkout(
        programId: String,
        sets: List<Triple<String, Pair<SetKind, SetValues>, Boolean>>,
    ): String {
        repository.start(programId)
        val running = assertNotNull(repository.running.first())
        val used = mutableMapOf<String, Int>()
        for ((exerciseId, kindAndValues, warmUp) in sets) {
            val index = used.getOrDefault(exerciseId, 0)
            val items = running.items.filter { it.exerciseId == exerciseId }
            val item = items[index.coerceAtMost(items.lastIndex)]
            used[exerciseId] = index + 1
            repository.logSet(item.id, kindAndValues.first, kindAndValues.second, warmUp)
        }
        repository.finish(running.id)
        return running.id
    }

    private fun weight(grams: Int, reps: Int) = SetValues(weightGrams = grams, reps = reps)

    @Test
    fun bestSetsUseFinishedWorkingSetsOldestFirst() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row"))
            val h = Harness(db)
            h.offset = UtcOffset(seconds = 10_800)

            // Local date is taken from started_at and the stored offset.
            h.now = Instant.parse("2026-12-01T22:00:00Z")
            val first = h.finishWorkout(
                "p1",
                listOf(
                    Triple("row", SetKind.WEIGHT_REPS to weight(80_000, 5), true),
                    Triple("row", SetKind.WEIGHT_REPS to weight(60_000, 8), false),
                    Triple("row", SetKind.WEIGHT_REPS to weight(62_500, 5), false),
                    Triple("row", SetKind.WEIGHT_REPS to weight(62_500, 7), false),
                ),
            )

            // A running workout never counts.
            h.now = Instant.parse("2026-12-02T10:00:00Z")
            h.repository.start("p1")
            val running = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                running.items.single().id,
                SetKind.WEIGHT_REPS,
                weight(100_000, 5),
                false,
            )
            h.repository.cancel(running.id)

            // Two workouts on one local day give two points in start order.
            h.now = Instant.parse("2026-12-02T12:00:00Z")
            val second = h.finishWorkout(
                "p1",
                listOf(Triple("row", SetKind.WEIGHT_REPS to weight(65_000, 5), false)),
            )
            h.offset = UtcOffset(seconds = 0)
            h.now = Instant.parse("2026-12-03T20:00:00Z")
            val third = h.finishWorkout(
                "p1",
                listOf(Triple("row", SetKind.WEIGHT_REPS to weight(67_500, 6), false)),
            )

            val best = h.repository.bestSets("row").first()
            assertEquals(listOf(first, second, third), best.map { it.workoutId })
            assertEquals(
                listOf(LocalDate(2026, 12, 2), LocalDate(2026, 12, 2), LocalDate(2026, 12, 3)),
                best.map { it.date },
            )
            assertEquals(
                listOf(weight(62_500, 7), weight(65_000, 5), weight(67_500, 6)),
                best.map { it.values },
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun severalItemsOfOneExerciseGiveOnePointWithTheBestSet() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row", "row"))
            val h = Harness(db)
            h.now = Instant.parse("2026-12-24T10:00:00Z")
            val workoutId = h.finishWorkout(
                "p1",
                listOf(
                    Triple("row", SetKind.WEIGHT_REPS to weight(50_000, 5), false),
                    Triple("row", SetKind.WEIGHT_REPS to weight(60_000, 6), false),
                    Triple("row", SetKind.WEIGHT_REPS to weight(60_000, 4), false),
                ),
            )
            val best = h.repository.bestSets("row").first()
            assertEquals(1, best.size)
            assertEquals(workoutId, best.single().workoutId)
            assertEquals(weight(60_000, 6), best.single().values)
        } finally {
            db.close()
        }
    }

    @Test
    fun kindsComeFromTheCatalogueOrTheOwnExercise() = runTest {
        val db = open()
        try {
            seedExercise(db, "own:reps", SetKind.REPS)
            seedExercise(db, "own:yoga", SetKind.TIME, CatalogSection.ACTIVITY)
            seedProgram(
                db,
                "p1",
                listOf("pullup", "plank", "run", "yoga", "own:reps", "own:yoga"),
            )
            val h = Harness(db)
            h.now = Instant.parse("2026-12-24T10:00:00Z")
            h.finishWorkout(
                "p1",
                listOf(
                    Triple("pullup", SetKind.REPS to SetValues(reps = 8), false),
                    Triple("pullup", SetKind.REPS to SetValues(reps = 12), false),
                    Triple("pullup", SetKind.REPS to SetValues(reps = 20), true),
                    Triple("plank", SetKind.TIME to SetValues(seconds = 70), false),
                    Triple("plank", SetKind.TIME to SetValues(seconds = 95), false),
                    Triple("run", SetKind.DISTANCE_TIME to SetValues(seconds = 600, meters = 3000), false),
                    Triple("yoga", SetKind.TIME to SetValues(seconds = 1800), false),
                    Triple("own:reps", SetKind.REPS to SetValues(reps = 9), false),
                    Triple("own:yoga", SetKind.TIME to SetValues(seconds = 1200), false),
                ),
            )

            assertEquals(SetValues(reps = 12), h.repository.bestSets("pullup").first().single().values)
            assertEquals(SetValues(seconds = 95), h.repository.bestSets("plank").first().single().values)
            assertEquals(SetValues(reps = 9), h.repository.bestSets("own:reps").first().single().values)
            assertTrue(h.repository.bestSets("run").first().isEmpty())
            assertTrue(h.repository.bestSets("yoga").first().isEmpty())
            assertTrue(h.repository.bestSets("own:yoga").first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun correctionAndDeletionOfPastSetsChangeTheResult() = runTest {
        val db = open()
        val h = Harness(db)
        val emissions = collectInBackground(h.repository.bestSets("row"))
        try {
            seedProgram(db, "p1", listOf("row"))
            h.now = Instant.parse("2026-12-24T10:00:00Z")
            val workoutId = h.finishWorkout(
                "p1",
                listOf(
                    Triple("row", SetKind.WEIGHT_REPS to weight(60_000, 8), false),
                    Triple("row", SetKind.WEIGHT_REPS to weight(62_500, 5), false),
                ),
            )
            val initial = emissions.await { it.isNotEmpty() }
            assertEquals(listOf(weight(62_500, 5)), initial.map { it.values })

            val itemId = db.workoutDao().itemsNow(workoutId).single().id
            val sets = db.workoutDao().setsNow(itemId)
            val heavier = sets.first { it.weightGrams == 62_500 }

            // Correcting the heavier set lowers the best set.
            h.repository.correctFinishedSet(
                heavier.id,
                SetKind.WEIGHT_REPS,
                weight(55_000, 5),
                false,
            )
            val corrected = emissions.await { it.singleOrNull()?.values == weight(60_000, 8) }
            assertEquals(weight(60_000, 8), corrected.single().values)

            // Deleting the best set leaves the other one.
            val lighter = sets.first { it.weightGrams == 60_000 }
            h.repository.correctFinishedSet(
                lighter.id,
                SetKind.WEIGHT_REPS,
                weight(70_000, 2),
                false,
            )
            emissions.await { it.singleOrNull()?.values == weight(70_000, 2) }
            h.repository.deleteFinishedSet(lighter.id)
            val afterDelete = emissions.await { it.singleOrNull()?.values == weight(55_000, 5) }
            assertEquals(weight(55_000, 5), afterDelete.single().values)

            // Deleting the whole workout removes the point.
            h.repository.deleteFinished(workoutId)
            val afterWorkoutDelete = emissions.await { it.isEmpty() }
            assertTrue(afterWorkoutDelete.isEmpty())
        } finally {
            emissions.stop()
            db.close()
        }
    }

    private suspend fun <T> CollectedFlow<T>.await(predicate: (T) -> Boolean): T {
        while (true) {
            val value = channel.receive()
            if (predicate(value)) return value
        }
    }
}
