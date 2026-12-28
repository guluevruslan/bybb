package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.SetTimer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.UtcOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class WorkoutEditTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private suspend fun seed(
        db: BybbDatabase,
        exercises: List<String> = listOf("e1", "e2", "e3"),
    ): String {
        val programs = db.programDao()
        programs.insert(ProgramEntity(id = "p1", name = "Push", color = 0x1F3FD6, position = 0))
        programs.insertItems(
            exercises.mapIndexed { index, exercise ->
                ProgramItemEntity(
                    id = "pi$index",
                    programId = "p1",
                    exerciseId = exercise,
                    position = index,
                    restSeconds = 60,
                )
            },
        )
        return "p1"
    }

    private class Harness(val db: BybbDatabase) {
        var now: Instant = Instant.parse("2026-12-24T18:00:00Z")
        var offset: UtcOffset = UtcOffset(seconds = 10_800)
        private var next = 0
        val repository = WorkoutRepository(
            database = db,
            now = { now },
            offset = { offset },
            newId = { "id-${next++}" },
        )
    }

    @Test
    fun setStartWritesStartAndOffsetAndKeepsEverythingElse() = runTest {
        val db = open()
        try {
            val programId = seed(db)
            val h = Harness(db)
            val workoutId = h.repository.start(programId)
            val running = assertNotNull(h.repository.running.first())
            val first = running.items[0]
            h.repository.logSet(first.id, SetKind.REPS, SetValues(reps = 8), warmUp = false)
            val restEnd = h.now + 60.seconds
            db.workoutDao().setRestEndsAt(workoutId, restEnd.toEpochMilliseconds())
            val setsBefore = db.workoutDao().setsNow(first.id)
            val itemsBefore = db.workoutDao().itemsNow(workoutId)

            h.now = Instant.parse("2026-12-25T01:00:00Z")
            h.offset = UtcOffset(seconds = 3600)
            val at = Instant.parse("2026-12-24T23:30:00Z")
            h.repository.setStart(workoutId, at)

            val stored = assertNotNull(db.workoutDao().byId(workoutId))
            assertEquals(at.toEpochMilliseconds(), stored.startedAt)
            assertEquals(3600, stored.offsetSeconds)
            assertEquals(restEnd.toEpochMilliseconds(), stored.restEndsAt)
            assertEquals(itemsBefore, db.workoutDao().itemsNow(workoutId))
            assertEquals(setsBefore, db.workoutDao().setsNow(first.id))
            assertEquals(at, h.repository.running.first()?.startedAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun setStartRejectsFutureMissingAndFinishedWorkout() = runTest {
        val db = open()
        try {
            val programId = seed(db)
            val h = Harness(db)
            val workoutId = h.repository.start(programId)
            val item = assertNotNull(h.repository.running.first()).items.first()

            assertFailsWith<IllegalArgumentException> {
                h.repository.setStart(workoutId, h.now + 1.seconds)
            }
            assertEquals(
                h.now,
                assertNotNull(db.workoutDao().byId(workoutId)).let {
                    Instant.fromEpochMilliseconds(it.startedAt)
                },
            )
            assertFailsWith<IllegalArgumentException> { h.repository.setStart("missing", h.now) }
            // The present moment is allowed.
            h.repository.setStart(workoutId, h.now)

            h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.repository.finish(workoutId)
            assertFailsWith<IllegalArgumentException> { h.repository.setStart(workoutId, h.now) }
        } finally {
            db.close()
        }
    }

    @Test
    fun removeItemDeletesEmptyItemReindexesAndStopsNothingElse() = runTest {
        val db = open()
        try {
            val programId = seed(db, listOf("e1", "e2", "e3"))
            val h = Harness(db)
            val workoutId = h.repository.start(programId)
            val running = assertNotNull(h.repository.running.first())
            val (a, b, c) = running.items
            val setA = h.repository.logSet(a.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.repository.setDone(a.id, true)
            // A running timer on the removed item goes with the item.
            h.repository.startTimer(b.id, 60, null, warmUp = false)
            val restEnd = h.now + 90.seconds
            db.workoutDao().setRestEndsAt(workoutId, restEnd.toEpochMilliseconds())

            h.repository.removeItem(b.id)

            val after = assertNotNull(h.repository.running.first())
            assertEquals(listOf(a.id, c.id), after.items.map { it.id })
            assertEquals(listOf(0, 1), db.workoutDao().itemsNow(workoutId).map { it.position })
            assertNull(db.workoutDao().item(b.id))
            assertEquals(restEnd.toEpochMilliseconds(), db.workoutDao().byId(workoutId)?.restEndsAt)
            assertEquals(listOf(setA), db.workoutDao().setsNow(a.id).map { it.id })
            assertTrue(assertNotNull(db.workoutDao().item(a.id)).done)
            assertFailsWith<IllegalStateException> { h.repository.removeItem(a.id) }
            h.repository.removeItem(c.id)
            assertEquals(listOf(a.id), assertNotNull(h.repository.running.first()).items.map { it.id })

            // The last item can be removed too when it has no sets.
            h.repository.cancel(workoutId)
            val secondId = h.repository.start(programId)
            val secondItems = assertNotNull(h.repository.running.first()).items
            secondItems.forEach { h.repository.removeItem(it.id) }
            assertEquals(emptyList(), assertNotNull(h.repository.running.first()).items)
            assertNotNull(db.workoutDao().byId(secondId))
        } finally {
            db.close()
        }
    }

    @Test
    fun removeItemWithSetsThrowsInsideTransactionAndKeepsData() = runTest {
        val db = open()
        try {
            val programId = seed(db, listOf("e1", "e2"))
            val h = Harness(db)
            val workoutId = h.repository.start(programId)
            val running = assertNotNull(h.repository.running.first())
            val (a, b) = running.items
            val setA = h.repository.logSet(a.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            val before = db.workoutDao().itemsNow(workoutId)

            assertFailsWith<IllegalStateException> { h.repository.removeItem(a.id) }
            assertEquals(before, db.workoutDao().itemsNow(workoutId))
            assertEquals(setA, db.workoutDao().set(setA)?.id)

            assertFailsWith<IllegalArgumentException> { h.repository.removeItem("missing") }
            h.repository.cancel(workoutId)
            assertFailsWith<IllegalArgumentException> { h.repository.removeItem(b.id) }
        } finally {
            db.close()
        }
    }

    @Test
    fun moveItemCoercesIndexAndKeepsSetsDoneAndTimers() = runTest {
        val db = open()
        try {
            val programId = seed(db, listOf("e1", "e2", "e3", "e4"))
            val h = Harness(db)
            val workoutId = h.repository.start(programId)
            val running = assertNotNull(h.repository.running.first())
            val (a, b, c, d) = running.items
            val setA = h.repository.logSet(a.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.repository.setDone(a.id, true)
            h.repository.startTimer(b.id, 60, null, warmUp = false)

            h.repository.moveItem(a.id, 2)
            assertEquals(
                listOf(b.id, c.id, a.id, d.id),
                assertNotNull(h.repository.running.first()).items.map { it.id },
            )

            h.repository.moveItem(d.id, -10)
            assertEquals(
                listOf(d.id, b.id, c.id, a.id),
                assertNotNull(h.repository.running.first()).items.map { it.id },
            )

            h.repository.moveItem(d.id, 100)
            val after = assertNotNull(h.repository.running.first())
            assertEquals(listOf(b.id, c.id, a.id, d.id), after.items.map { it.id })
            assertEquals(listOf(0, 1, 2, 3), db.workoutDao().itemsNow(workoutId).map { it.position })

            val movedA = after.items.first { it.id == a.id }
            assertEquals(listOf(setA), movedA.sets.map { it.id })
            assertTrue(movedA.done)
            val movedB = after.items.first { it.id == b.id }
            assertNotNull(movedB.timer)
            assertEquals(60, movedB.timer?.goalSeconds)

            assertFailsWith<IllegalArgumentException> { h.repository.moveItem("missing", 0) }
            h.repository.cancel(workoutId)
            assertFailsWith<IllegalArgumentException> { h.repository.moveItem(b.id, 0) }
        } finally {
            db.close()
        }
    }

    @Test
    fun addItemAppendsOnceKeepsTimersRestAndProgramAndRejectsFinishedWorkout() = runTest {
        val db = open()
        try {
            val programId = seed(db, listOf("e1", "e2"))
            val h = Harness(db)
            val workoutId = h.repository.start(programId)
            val running = assertNotNull(h.repository.running.first())
            val (a, b) = running.items
            h.repository.startTimer(a.id, 60, null, warmUp = false)
            h.repository.startActivity(b.id)
            val restEnd = h.now + 90.seconds
            db.workoutDao().setRestEndsAt(workoutId, restEnd.toEpochMilliseconds())
            val programBefore = db.workoutDao().programItemsNow(programId)
            val aBefore = assertNotNull(db.workoutDao().item(a.id))
            val bBefore = assertNotNull(db.workoutDao().item(b.id))

            val newId = h.repository.addItem(
                workoutId = workoutId,
                exerciseId = "e3",
                restSeconds = 75,
                weightStepGrams = 5000,
                prepSeconds = 8,
                plannedMinutes = null,
            )

            val after = assertNotNull(h.repository.running.first())
            assertEquals(listOf(a.id, b.id, newId), after.items.map { it.id })
            val added = after.items.last()
            assertEquals("e3", added.exerciseId)
            assertEquals(75, added.restSeconds)
            assertEquals(5000, added.weightStepGrams)
            assertEquals(8, added.prepSeconds)
            assertNull(added.plannedMinutes)
            assertFalse(added.done)
            assertTrue(added.sets.isEmpty())
            assertEquals(listOf(0, 1, 2), db.workoutDao().itemsNow(workoutId).map { it.position })
            assertEquals(aBefore, db.workoutDao().item(a.id))
            assertEquals(bBefore, db.workoutDao().item(b.id))
            assertEquals(restEnd.toEpochMilliseconds(), db.workoutDao().byId(workoutId)?.restEndsAt)
            assertEquals(programBefore, db.workoutDao().programItemsNow(programId))

            // A double tap returns the present id and changes nothing.
            val secondId = h.repository.addItem(
                workoutId = workoutId,
                exerciseId = "e3",
                restSeconds = 10,
                weightStepGrams = 1000,
                prepSeconds = 1,
                plannedMinutes = 20,
            )
            assertEquals(newId, secondId)
            val duplicate = assertNotNull(h.repository.running.first())
            assertEquals(3, duplicate.items.size)
            assertEquals(75, duplicate.items.last().restSeconds)

            assertFailsWith<IllegalArgumentException> {
                h.repository.addItem("missing", "e4", null, null, null, null)
            }
            h.repository.logSet(a.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.repository.finish(workoutId)
            assertFailsWith<IllegalArgumentException> {
                h.repository.addItem(workoutId, "e4", null, null, null, null)
            }
            assertEquals(3, db.workoutDao().itemsNow(workoutId).size)
        } finally {
            db.close()
        }
    }

    @Test
    fun addItemLoadsTheLastResultOfTheNewExercise() = runTest {
        val db = open()
        try {
            val programId = seed(db, listOf("e1", "e2"))
            val h = Harness(db)
            val firstWorkoutId = h.repository.start(programId)
            val firstItems = assertNotNull(h.repository.running.first()).items
            val e2 = firstItems.first { it.exerciseId == "e2" }
            h.repository.logSet(
                e2.id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 60_000, reps = 8),
                warmUp = false,
            )
            h.repository.logSet(
                firstItems.first { it.exerciseId == "e1" }.id,
                SetKind.REPS,
                SetValues(reps = 5),
                warmUp = false,
            )
            h.repository.finish(firstWorkoutId)

            val programs = db.programDao()
            programs.insert(ProgramEntity(id = "p2", name = "Second", color = 0x1F3FD6, position = 1))
            programs.insertItems(
                listOf(
                    ProgramItemEntity(
                        id = "p2-item",
                        programId = "p2",
                        exerciseId = "e1",
                        position = 0,
                        restSeconds = 60,
                    ),
                ),
            )
            h.now = Instant.parse("2026-12-25T18:00:00Z")
            h.offset = UtcOffset(seconds = 10_800)
            val secondWorkoutId = h.repository.start("p2")
            val addedId = h.repository.addItem(
                workoutId = secondWorkoutId,
                exerciseId = "e2",
                restSeconds = 90,
                weightStepGrams = 2500,
                prepSeconds = null,
                plannedMinutes = null,
            )

            val added = assertNotNull(h.repository.running.first())
                .items
                .first { it.id == addedId }
            val last = assertNotNull(added.last)
            assertEquals(kotlinx.datetime.LocalDate(2026, 12, 24), last.date)
            assertEquals(
                listOf(SetValues(weightGrams = 60_000, reps = 8)),
                last.sets.map { it.values },
            )
            assertFalse(last.sets.single().warmUp)
        } finally {
            db.close()
        }
    }

    @Test
    fun removeActivityStopsItsTimerAndSetNoteIsTrimmed() = runTest {
        val db = open()
        try {
            val programId = seed(db, listOf("yoga"))
            val h = Harness(db)
            val workoutId = h.repository.start(programId)
            val item = assertNotNull(h.repository.running.first()).items.single()
            h.repository.startActivity(item.id)
            assertTrue(assertNotNull(h.repository.running.first()).items.single().activity.isRunning)

            h.repository.setNote(workoutId, "  Elbows in  ")
            assertEquals("Elbows in", h.repository.running.first()?.note)

            h.repository.removeItem(item.id)
            assertTrue(assertNotNull(h.repository.running.first()).items.isEmpty())
            assertFalse(db.workoutDao().setsNow(item.id).isNotEmpty())
            assertNull(db.workoutDao().item(item.id))
        } finally {
            db.close()
        }
    }
}
