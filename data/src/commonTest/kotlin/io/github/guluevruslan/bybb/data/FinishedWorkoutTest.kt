package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset

class FinishedWorkoutTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private suspend fun seedProgram(
        db: BybbDatabase,
        id: String,
        name: String = "Push",
        color: Int = 0x0B7A53,
        exercises: List<String> = listOf("row"),
    ) {
        val dao = db.programDao()
        dao.insert(ProgramEntity(id = id, name = name, color = color, position = 0))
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

    @Test
    fun finishedWorkoutHoldsDataAndFollowsChanges() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", name = "Back", color = 0x0B7A53, exercises = listOf("row", "yoga"))
            val h = Harness(db)
            h.repository.start("p1")
            val workout = assertNotNull(h.repository.running.first())
            val rowItem = workout.items.first { it.exerciseId == "row" }
            val yogaItem = workout.items.first { it.exerciseId == "yoga" }
            val setId = h.repository.logSet(
                rowItem.id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 62_500, reps = 5),
                warmUp = false,
            )
            h.repository.logSet(
                rowItem.id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 40_000, reps = 10),
                warmUp = true,
            )
            h.repository.startActivity(yogaItem.id)
            h.now += 600.seconds
            h.repository.pauseActivity(yogaItem.id)
            h.repository.logActivity(yogaItem.id)
            h.now += 4.seconds
            h.repository.finish(workout.id)

            val finished = assertNotNull(h.repository.finishedWorkout(workout.id).first())
            assertEquals(workout.id, finished.id)
            assertEquals("p1", finished.programId)
            assertEquals("Back", finished.name)
            assertEquals(ProgramColor(0x0B7A53), finished.color)
            assertEquals(Instant.parse("2026-12-24T18:00:00Z"), finished.startedAt)
            assertEquals(Instant.parse("2026-12-24T18:10:04Z"), finished.finishedAt)
            assertEquals(UtcOffset(seconds = 10_800), finished.offset)
            assertEquals("", finished.note)
            assertEquals(LocalDate(2026, 12, 24), finished.date)
            assertEquals(10, finished.minutes)

            assertEquals(listOf("row", "yoga"), finished.items.map { it.exerciseId })
            val storedRow = finished.items.first { it.exerciseId == "row" }
            assertNull(storedRow.last)
            assertEquals(2, storedRow.sets.size)
            assertEquals(setId, storedRow.sets[0].id)
            assertEquals(SetValues(weightGrams = 62_500, reps = 5), storedRow.sets[0].values)
            assertEquals(false, storedRow.sets[0].warmUp)
            assertEquals(true, storedRow.sets[1].warmUp)
            val storedYoga = finished.items.first { it.exerciseId == "yoga" }
            assertNull(storedYoga.last)
            assertEquals(600, storedYoga.sets.single().values.seconds)

            // Follows changes: a later note write is delivered.
            h.repository.setNote(workout.id, "  Good  ")
            val noted = assertNotNull(h.repository.finishedWorkout(workout.id).first())
            assertEquals("Good", noted.note)
        } finally {
            db.close()
        }
    }

    @Test
    fun finishedWorkoutIsNullWhenMissingOrRunningAndAfterDelete() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1")
            val h = Harness(db)
            assertNull(h.repository.finishedWorkout("missing").first())

            h.repository.start("p1")
            val workout = assertNotNull(h.repository.running.first())
            assertNull(h.repository.finishedWorkout(workout.id).first())

            val item = workout.items.single()
            h.repository.logSet(item.id, SetKind.WEIGHT_REPS, SetValues(weightGrams = 50_000, reps = 5), false)
            h.repository.finish(workout.id)
            assertNotNull(h.repository.finishedWorkout(workout.id).first())

            db.workoutDao().delete(assertNotNull(db.workoutDao().byId(workout.id)))
            assertNull(h.repository.finishedWorkout(workout.id).first())
        } finally {
            db.close()
        }
    }

    @Test
    fun minutesRoundToNearestAndAtLeastOne() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1")
            val h = Harness(db)
            val durations = listOf(1.seconds, 20.seconds, 30.seconds, 89.seconds, 90.seconds, 91.seconds)
            val expected = listOf(1, 1, 1, 1, 2, 2)
            for ((index, duration) in durations.withIndex()) {
                val started = Instant.parse("2027-01-01T10:00:00Z") + (index * 3600).seconds
                h.now = started
                h.repository.start("p1")
                val workout = assertNotNull(h.repository.running.first())
                h.repository.logSet(
                    workout.items.single().id,
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = 50_000, reps = 5),
                    false,
                )
                h.now = started + duration
                h.repository.finish(workout.id)
                val finished = assertNotNull(h.repository.finishedWorkout(workout.id).first())
                assertEquals(expected[index], finished.minutes, "duration $duration")
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun midnightUsesStoredOffset() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1")
            val h = Harness(
                db,
                now = Instant.parse("2026-12-24T22:30:00Z"),
                offset = UtcOffset(seconds = 10_800),
            )
            h.repository.start("p1")
            val workout = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                workout.items.single().id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 50_000, reps = 5),
                false,
            )
            h.now += 90.seconds
            h.repository.finish(workout.id)
            val plus = assertNotNull(h.repository.finishedWorkout(workout.id).first())
            assertEquals(LocalDate(2026, 12, 25), plus.date)
            assertEquals(UtcOffset(seconds = 10_800), plus.offset)

            // The same instant with a western offset stays on the previous day.
            h.now = Instant.parse("2026-12-25T02:00:00Z")
            h.offset = UtcOffset(seconds = -18_000)
            h.repository.start("p1")
            val second = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                second.items.single().id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 50_000, reps = 5),
                false,
            )
            h.now += 60.seconds
            h.repository.finish(second.id)
            val minus = assertNotNull(h.repository.finishedWorkout(second.id).first())
            assertEquals(LocalDate(2026, 12, 24), minus.date)
        } finally {
            db.close()
        }
    }

    @Test
    fun bestBeforeUsesEarlierFinishedWorkingSetsOnly() = runTest {
        val db = open()
        try {
            seedProgram(db, "weights", exercises = listOf("row"))
            seedProgram(db, "mix", exercises = listOf("row", "pullup"))
            seedProgram(db, "body", exercises = listOf("pullup", "plank", "run", "yoga", "own-swim"))
            seedProgram(db, "all", exercises = listOf("row", "pullup", "plank", "run", "yoga", "own-swim"))
            seedExercise(db, "own-swim", SetKind.TIME, CatalogSection.ACTIVITY)
            val h = Harness(db)
            h.offset = UtcOffset(seconds = 0)

            suspend fun runWorkout(
                programId: String,
                at: Instant,
                sets: List<Triple<String, SetKind, Pair<SetValues, Boolean>>>,
            ): String {
                h.now = at
                h.repository.start(programId)
                val workout = assertNotNull(h.repository.running.first())
                for ((exerciseId, kind, values) in sets) {
                    val item = workout.items.first { it.exerciseId == exerciseId }
                    h.repository.logSet(item.id, kind, values.first, values.second)
                }
                h.repository.finish(workout.id)
                return workout.id
            }

            val t0 = Instant.parse("2026-12-20T10:00:00Z")
            val first = runWorkout(
                "mix",
                t0,
                listOf(
                    Triple(
                        "row",
                        SetKind.WEIGHT_REPS,
                        SetValues(weightGrams = 60_000, reps = 8) to false,
                    ),
                    Triple(
                        "row",
                        SetKind.WEIGHT_REPS,
                        SetValues(weightGrams = 80_000, reps = 5) to true,
                    ),
                    Triple("pullup", SetKind.REPS, SetValues(reps = 10) to false),
                ),
            )

            // A second finished workout raises the row and sets the other exercises.
            val second = runWorkout(
                "body",
                t0 + 7200.seconds,
                listOf(
                    Triple("pullup", SetKind.REPS, SetValues(reps = 10) to false),
                    Triple("plank", SetKind.TIME, SetValues(seconds = 75) to false),
                    Triple("run", SetKind.DISTANCE_TIME, SetValues(seconds = 900, meters = 3000) to false),
                    Triple("yoga", SetKind.TIME, SetValues(seconds = 1800) to false),
                    Triple("own-swim", SetKind.TIME, SetValues(seconds = 600) to false),
                ),
            )

            // A running workout started earlier than the target is not finished and does not count.
            h.now = t0 + 9000.seconds
            h.repository.start("weights")
            val running = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                running.items.single().id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 100_000, reps = 5),
                false,
            )

            // The running workout sees the earlier finished ones.
            val runningBest = h.repository.bestBefore(running.id).first()
            assertEquals(mapOf("row" to 60_000), runningBest)

            // This workout starts after both finished ones and has the values to compare.
            h.repository.cancel(running.id)
            h.now = t0 + 10_000.seconds
            h.repository.start("all")
            val target = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                target.items.first { it.exerciseId == "pullup" }.id,
                SetKind.REPS,
                SetValues(reps = 12),
                false,
            )
            h.repository.logSet(
                target.items.first { it.exerciseId == "plank" }.id,
                SetKind.TIME,
                SetValues(seconds = 80),
                false,
            )
            h.repository.finish(target.id)

            val best = h.repository.bestBefore(target.id).first()
            assertEquals(60_000, best["row"])
            assertEquals(10, best["pullup"])
            assertEquals(75, best["plank"])
            // Distance, activities and exercises not in this workout have no entry.
            assertTrue("run" !in best)
            assertTrue("yoga" !in best)
            assertTrue("own-swim" !in best)

            // The first workout has no earlier finished workout at all.
            assertTrue(h.repository.bestBefore(first).first().isEmpty())

            // For the second workout only the first one is earlier; equal values stay in best.
            val secondBest = h.repository.bestBefore(second).first()
            assertEquals(mapOf("pullup" to 10), secondBest)
        } finally {
            db.close()
        }
    }

    @Test
    fun bestBeforeFollowsACorrectionMadeBeforeFinishing() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", exercises = listOf("row"))
            val h = Harness(db)
            h.offset = UtcOffset(seconds = 0)
            val t0 = Instant.parse("2026-12-20T10:00:00Z")
            h.now = t0
            h.repository.start("p1")
            val first = assertNotNull(h.repository.running.first())
            val item = first.items.single()
            val setId = h.repository.logSet(
                item.id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 100_000, reps = 5),
                false,
            )
            h.repository.correctSet(
                setId,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 70_000, reps = 5),
                false,
            )
            h.repository.finish(first.id)

            val finished = assertNotNull(h.repository.finishedWorkout(first.id).first())
            assertEquals(70_000, finished.items.single().sets.single().values.weightGrams)

            h.now = t0 + 3600.seconds
            h.repository.start("p1")
            val second = assertNotNull(h.repository.running.first())
            assertEquals(mapOf("row" to 70_000), h.repository.bestBefore(second.id).first())
        } finally {
            db.close()
        }
    }

    @Test
    fun bestBeforeReadsOwnExerciseKindFromTheDatabase() = runTest {
        val db = open()
        try {
            seedExercise(db, "own:body", SetKind.REPS)
            seedProgram(db, "p1", exercises = listOf("own:body"))
            val h = Harness(db)
            h.offset = UtcOffset(seconds = 0)
            val t0 = Instant.parse("2026-12-20T10:00:00Z")
            h.now = t0
            h.repository.start("p1")
            val first = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                first.items.single().id,
                SetKind.REPS,
                SetValues(reps = 8),
                false,
            )
            h.repository.finish(first.id)

            h.now = t0 + 3600.seconds
            h.repository.start("p1")
            val second = assertNotNull(h.repository.running.first())
            assertEquals(mapOf("own:body" to 8), h.repository.bestBefore(second.id).first())
        } finally {
            db.close()
        }
    }

    @Test
    fun noteOnFinishedWorkoutAndMissingOne() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1")
            val h = Harness(db)
            h.repository.start("p1")
            val workout = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                workout.items.single().id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 50_000, reps = 5),
                false,
            )
            h.repository.finish(workout.id)

            h.repository.setNote(workout.id, "  Felt easy  ")
            assertEquals("Felt easy", assertNotNull(h.repository.finishedWorkout(workout.id).first()).note)
            assertFailsWith<IllegalArgumentException> { h.repository.setNote("missing", "x") }
        } finally {
            db.close()
        }
    }
}
