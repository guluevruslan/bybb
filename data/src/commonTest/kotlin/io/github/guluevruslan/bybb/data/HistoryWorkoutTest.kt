package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset

class HistoryWorkoutTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private suspend fun seedProgram(db: BybbDatabase, id: String = "p1") {
        val dao = db.programDao()
        dao.insert(ProgramEntity(id = id, name = "Back", color = 0x0B7A53, position = 0))
        dao.insertItem(
            ProgramItemEntity(
                id = "$id-item",
                programId = id,
                exerciseId = "row",
                position = 0,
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

    private suspend fun <T> CollectedFlow<T>.await(predicate: (T) -> Boolean): T {
        while (true) {
            val value = channel.receive()
            if (predicate(value)) return value
        }
    }

    @Test
    fun historyListsOnlyFinishedNewestFirstWithStoredOffset() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            val first = Instant.parse("2026-12-20T10:00:00Z")
            val second = Instant.parse("2026-12-22T10:00:00Z")
            dao.insert(
                WorkoutEntity(
                    id = "old",
                    programId = null,
                    name = "Old",
                    color = 0x1F3FD6,
                    startedAt = first.toEpochMilliseconds(),
                    offsetSeconds = 10_800,
                    finishedAt = (first + 600.seconds).toEpochMilliseconds(),
                ),
            )
            dao.insert(
                WorkoutEntity(
                    id = "running",
                    programId = null,
                    name = "Running",
                    color = 0xC4232A,
                    startedAt = Instant.parse("2026-12-21T10:00:00Z").toEpochMilliseconds(),
                    offsetSeconds = 0,
                ),
            )
            dao.insert(
                WorkoutEntity(
                    id = "new",
                    programId = null,
                    name = "New",
                    color = 0x0B7A53,
                    startedAt = second.toEpochMilliseconds(),
                    offsetSeconds = -18_000,
                    finishedAt = (second + 120.seconds).toEpochMilliseconds(),
                ),
            )

            val history = Harness(db).repository.history.first()

            assertEquals(listOf("new", "old"), history.map { it.id })
            val newest = history[0]
            assertEquals("New", newest.name)
            assertEquals(ProgramColor(0x0B7A53), newest.color)
            assertEquals(second, newest.startedAt)
            assertEquals(second + 120.seconds, newest.finishedAt)
            assertEquals(UtcOffset(seconds = -18_000), newest.offset)
            assertEquals(LocalDate(2026, 12, 22), newest.date)
            assertEquals(2, newest.minutes)
            val oldest = history[1]
            assertEquals("Old", oldest.name)
            assertEquals(ProgramColor(0x1F3FD6), oldest.color)
            assertEquals(LocalDate(2026, 12, 20), oldest.date)
            assertEquals(10, oldest.minutes)
            assertTrue(history.none { it.id == "running" })
        } finally {
            db.close()
        }
    }

    @Test
    fun historyDayUsesStoredOffsetAcrossMidnight() = runTest {
        val db = open()
        try {
            val dao = db.workoutDao()
            // 22:30 UTC with +03:00 is 01:30 on the next day.
            val late = Instant.parse("2026-12-24T22:30:00Z")
            dao.insert(
                WorkoutEntity(
                    id = "plus",
                    programId = null,
                    name = "Plus",
                    color = 1,
                    startedAt = late.toEpochMilliseconds(),
                    offsetSeconds = 10_800,
                    finishedAt = (late + 90.seconds).toEpochMilliseconds(),
                ),
            )
            // 02:00 UTC with -05:00 is 21:00 on the previous day.
            val early = Instant.parse("2026-12-25T02:00:00Z")
            dao.insert(
                WorkoutEntity(
                    id = "minus",
                    programId = null,
                    name = "Minus",
                    color = 2,
                    startedAt = early.toEpochMilliseconds(),
                    offsetSeconds = -18_000,
                    finishedAt = (early + 60.seconds).toEpochMilliseconds(),
                ),
            )

            val byId = Harness(db).repository.history.first().associateBy { it.id }

            assertEquals(LocalDate(2026, 12, 25), byId.getValue("plus").date)
            assertEquals(LocalDate(2026, 12, 24), byId.getValue("minus").date)
            assertEquals(UtcOffset(seconds = 10_800), byId.getValue("plus").offset)
            assertEquals(UtcOffset(seconds = -18_000), byId.getValue("minus").offset)
        } finally {
            db.close()
        }
    }

    @Test
    fun historyFollowsFinishChangeOfStartAndDeletion() = runTest {
        val db = open()
        val h = Harness(db)
        val emissions = collectInBackground(h.repository.history)
        try {
            assertTrue(emissions.await { it.isEmpty() }.isEmpty())
            seedProgram(db)

            h.now = Instant.parse("2026-12-24T18:00:00Z")
            val thirdId = h.repository.start("p1")
            val third = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                third.items.single().id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 50_000, reps = 5),
                false,
            )
            h.now += 60.seconds
            h.repository.finish(thirdId)
            val afterFirst = emissions.await { it.map { workout -> workout.id } == listOf(thirdId) }
            assertEquals(LocalDate(2026, 12, 24), afterFirst.single().date)
            assertEquals(1, afterFirst.single().minutes)

            h.now = Instant.parse("2026-12-25T09:00:00Z")
            h.offset = UtcOffset(seconds = 0)
            val nextId = h.repository.start("p1")
            val next = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                next.items.single().id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 50_000, reps = 5),
                false,
            )
            h.now += 120.seconds
            h.repository.finish(nextId)
            val afterSecond = emissions.await { it.map { workout -> workout.id } == listOf(nextId, thirdId) }
            assertEquals(LocalDate(2026, 12, 25), afterSecond.first().date)
            assertEquals(2, afterSecond.first().minutes)

            // Changing the start of an older workout reorders the list and updates its day.
            val stored = assertNotNull(db.workoutDao().byId(thirdId))
            val movedStart = Instant.parse("2026-12-26T08:00:00Z")
            db.workoutDao().update(
                stored.copy(
                    startedAt = movedStart.toEpochMilliseconds(),
                    finishedAt = (movedStart + 300.seconds).toEpochMilliseconds(),
                    offsetSeconds = 10_800,
                ),
            )
            val afterChange = emissions.await {
                it.firstOrNull()?.id == thirdId && it.first().startedAt == movedStart
            }
            assertEquals(listOf(thirdId, nextId), afterChange.map { workout -> workout.id })
            assertEquals(LocalDate(2026, 12, 26), afterChange.first().date)
            assertEquals(5, afterChange.first().minutes)

            // Deleting a finished workout removes it from the flow.
            db.workoutDao().delete(assertNotNull(db.workoutDao().byId(thirdId)))
            val afterDelete = emissions.await { it.map { workout -> workout.id } == listOf(nextId) }
            assertEquals(listOf(nextId), afterDelete.map { workout -> workout.id })
        } finally {
            emissions.stop()
            db.close()
        }
    }

    @Test
    fun historyKeepsProgramIdAndNullsItWhenTheProgramIsDeleted() = runTest {
        val db = open()
        val h = Harness(db)
        try {
            seedProgram(db, "p1")

            val workoutId = h.repository.start("p1")
            val running = assertNotNull(h.repository.running.first())
            h.repository.logSet(
                running.items.single().id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 50_000, reps = 5),
                false,
            )
            h.now += 60.seconds
            h.repository.finish(workoutId)

            val finished = h.repository.history.first()
            assertEquals(workoutId, finished.single().id)
            assertEquals("p1", finished.single().programId)

            db.programDao().deleteById("p1")
            val afterDeleteProgram = h.repository.history.first()
            assertEquals(workoutId, afterDeleteProgram.single().id)
            assertNull(afterDeleteProgram.single().programId)
        } finally {
            db.close()
        }
    }
}
