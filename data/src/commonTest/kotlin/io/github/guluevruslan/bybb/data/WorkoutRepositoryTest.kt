package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

class WorkoutRepositoryTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun openFile(path: String): BybbDatabase =
        Room.databaseBuilder<BybbDatabase>(name = path)
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun programItem(
        id: String,
        exerciseId: String = "e1",
        restSeconds: Int? = null,
        weightStepGrams: Int? = null,
        prepSeconds: Int? = null,
        plannedMinutes: Int? = null,
    ) = ProgramItemEntity(
        id = id,
        programId = "",
        exerciseId = exerciseId,
        position = 0,
        restSeconds = restSeconds,
        weightStepGrams = weightStepGrams,
        prepSeconds = prepSeconds,
        plannedMinutes = plannedMinutes,
    )

    private suspend fun seedProgram(
        db: BybbDatabase,
        id: String = "p1",
        name: String = "Push",
        color: Int = 0x1F3FD6,
        items: List<ProgramItemEntity> = listOf(programItem("pi1")),
        notifyDuring: Boolean? = null,
    ) {
        val dao = db.programDao()
        dao.insert(
            ProgramEntity(
                id = id,
                name = name,
                color = color,
                position = 0,
                notifyDuring = notifyDuring,
            ),
        )
        if (items.isNotEmpty()) {
            dao.insertItems(items.mapIndexed { index, item -> item.copy(programId = id, position = index) })
        }
    }

    private class Harness(
        val db: BybbDatabase,
        var now: Instant = Instant.parse("2026-03-10T10:00:00Z"),
        var offset: UtcOffset = UtcOffset(seconds = 10_800),
    ) {
        private var counter = 0
        val repository: WorkoutRepository = WorkoutRepository(
            database = db,
            now = { now },
            offset = { offset },
            newId = { "id-${counter++}" },
        )
    }

    private fun kotlinx.coroutines.test.TestScope.collect(
        repository: WorkoutRepository,
    ): CollectedFlow<Workout?> = collectInBackground(repository.running)

    private suspend fun <T> CollectedFlow<T>.await(predicate: (T) -> Boolean): T {
        while (true) {
            val value = channel.receive()
            if (predicate(value)) return value
        }
    }

    @Test
    fun startCopiesProgramWithAllSettings() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                name = "Push",
                color = 0xC4232A,
                items = listOf(
                    programItem(
                        "pi1",
                        exerciseId = "e1",
                        restSeconds = 91,
                        weightStepGrams = 2500,
                        prepSeconds = 30,
                        plannedMinutes = 45,
                    ),
                    programItem("pi2", exerciseId = "e2", restSeconds = 0),
                ),
            )
            val h = Harness(db)
            val startedH = h.now
            val id = h.repository.start("p1")
            val workout = assertNotNull(h.repository.running.first())
            assertEquals(id, workout.id)
            assertEquals("p1", workout.programId)
            assertEquals("Push", workout.name)
            assertEquals(ProgramColor(0xC4232A), workout.color)
            assertEquals(startedH, workout.startedAt)
            assertEquals("", workout.note)
            assertFalse(workout.rest.isActive)
            assertEquals(listOf("e1", "e2"), workout.items.map { it.exerciseId })
            assertTrue(workout.items.all { it.id != "pi1" && it.id != "pi2" })
            assertEquals(2, workout.items.map { it.id }.toSet().size)
            val first = workout.items[0]
            assertEquals(91, first.restSeconds)
            assertEquals(2500, first.weightStepGrams)
            assertEquals(30, first.prepSeconds)
            assertEquals(45, first.plannedMinutes)
            assertFalse(first.done)
            assertTrue(first.sets.isEmpty())
            assertNull(first.last)
            assertEquals(0, workout.items[1].restSeconds)
            assertEquals(10_800, db.workoutDao().byId(id)?.offsetSeconds)
        } finally {
            db.close()
        }
    }

    @Test
    fun startCopiesNotifyDuringAndKeepsItWhenProgramChanges() = runTest {
        val db = open()
        try {
            seedProgram(db, id = "p1", notifyDuring = true)
            val h = Harness(db)
            val id = h.repository.start("p1")
            assertEquals(true, assertNotNull(h.repository.running.first()).notifyDuring)

            db.programDao().setNotifyDuring("p1", false)
            assertEquals(false, assertNotNull(db.programDao().byId("p1")).notifyDuring)
            assertEquals(true, assertNotNull(h.repository.running.first()).notifyDuring)

            val itemId = assertNotNull(h.repository.running.first()).items.first().id
            h.repository.logSet(
                itemId,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 1000, reps = 5),
                warmUp = false,
            )
            h.repository.finish(id)
            assertEquals(true, assertNotNull(h.repository.finishedWorkout(id).first()).notifyDuring)
            assertEquals(true, h.repository.history.first().single().notifyDuring)

            seedProgram(db, id = "p2", name = "Pull", items = listOf(programItem("pi2", exerciseId = "e2")))
            val second = h.repository.start("p2")
            assertNull(assertNotNull(h.repository.running.first()).notifyDuring)
            val secondItem = assertNotNull(h.repository.running.first()).items.first().id
            h.repository.logSet(
                secondItem,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 1000, reps = 5),
                warmUp = false,
            )
            h.repository.finish(second)
            assertNull(assertNotNull(h.repository.finishedWorkout(second).first()).notifyDuring)
        } finally {
            db.close()
        }
    }

    @Test
    fun startRejectsUnknownProgramWithoutItemsAndActiveWorkout() = runTest {
        val db = open()
        try {
            seedProgram(db, id = "p1", items = listOf(programItem("pi1")))
            seedProgram(db, id = "empty", name = "Empty", items = emptyList())
            seedProgram(db, id = "p2", name = "Pull", items = listOf(programItem("pi2", exerciseId = "e2")))
            val h = Harness(db)

            assertFailsWith<IllegalArgumentException> { h.repository.start("missing") }
            assertFailsWith<IllegalArgumentException> { h.repository.start("empty") }
            assertTrue(h.repository.running.first() == null)
            assertEquals(0, db.workoutDao().activeCount())

            val id = h.repository.start("p1")
            assertFailsWith<IllegalStateException> { h.repository.start("p2") }
            assertEquals(1, db.workoutDao().activeCount())
            assertEquals(id, h.repository.running.first()?.id)
            assertEquals(1, db.workoutDao().items(id).first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun twoStartsAtTheSameTimeCreateOneWorkout() = runTest {
        val db = open()
        try {
            seedProgram(db, id = "p1", items = listOf(programItem("pi1")))
            seedProgram(db, id = "p2", name = "Pull", items = listOf(programItem("pi2", exerciseId = "e2")))
            val repository = WorkoutRepository(db)
            val results = coroutineScope {
                val first = async(Dispatchers.Default) { runCatching { repository.start("p1") } }
                val second = async(Dispatchers.Default) { runCatching { repository.start("p2") } }
                listOf(first.await(), second.await())
            }
            assertEquals(1, results.count { it.isSuccess })
            assertEquals(1, results.count { it.exceptionOrNull() is IllegalStateException })
            assertEquals(1, db.workoutDao().activeCount())
            assertNotNull(repository.running.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun logSetStoresOnlyKindFieldsPositionAndRest() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "e1", restSeconds = 90),
                    programItem("pi2", exerciseId = "e2", restSeconds = 0),
                    programItem("pi3", exerciseId = "e3", restSeconds = null),
                ),
            )
            val h = Harness(db)
            val workoutId = h.repository.start("p1")
            val workout = assertNotNull(h.repository.running.first())
            val item1 = workout.items[0]
            val item2 = workout.items[1]
            val item3 = workout.items[2]
            val t0 = h.now
            val withExtra = SetValues(weightGrams = 60_000, reps = 8, seconds = 99, meters = 99)
            val setId = h.repository.logSet(item1.id, SetKind.WEIGHT_REPS, withExtra, warmUp = false)
            var running = assertNotNull(h.repository.running.first())
            assertEquals(listOf(setId), running.items[0].sets.map { it.id })
            assertEquals(SetValues(weightGrams = 60_000, reps = 8), running.items[0].sets.single().values)
            assertEquals(t0 + 90.seconds, running.rest.endsAt)
            assertNull(db.workoutDao().set(setId)?.seconds)
            assertNull(db.workoutDao().set(setId)?.meters)

            // Rest is counted from the instant of logging.
            h.now = t0 + 300.seconds
            val second = h.repository.logSet(
                item1.id,
                SetKind.REPS,
                SetValues(reps = 12, weightGrams = 1),
                warmUp = false,
            )
            running = assertNotNull(h.repository.running.first())
            assertEquals(SetValues(reps = 12), db.workoutDao().set(second)?.toValues())
            assertEquals(1, db.workoutDao().set(second)?.position)
            assertEquals(t0 + 300.seconds + 90.seconds, running.rest.endsAt)

            h.repository.logSet(item1.id, SetKind.TIME, SetValues(seconds = 45, reps = 1), warmUp = false)
            h.repository.logSet(
                item1.id,
                SetKind.DISTANCE_TIME,
                SetValues(seconds = 300, meters = 1000),
                warmUp = false,
            )
            val timeSet = db.workoutDao().setsNow(item1.id)[2]
            assertEquals(SetValues(seconds = 45), timeSet.toValues())
            val distanceSet = db.workoutDao().setsNow(item1.id)[3]
            assertEquals(SetValues(seconds = 300, meters = 1000), distanceSet.toValues())

            // Null or zero rest seconds clear the rest.
            h.repository.logSet(item2.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            assertNull(h.repository.running.first()?.rest?.endsAt)
            h.now = t0 + 400.seconds
            h.repository.logSet(item1.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            assertNotNull(h.repository.running.first()?.rest?.endsAt)
            h.repository.logSet(item3.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            assertNull(h.repository.running.first()?.rest?.endsAt)

            assertFailsWith<IllegalArgumentException> {
                h.repository.logSet(item1.id, SetKind.REPS, SetValues(weightGrams = 1), warmUp = false)
            }
            assertFailsWith<IllegalArgumentException> {
                h.repository.logSet("missing", SetKind.REPS, SetValues(reps = 1), warmUp = false)
            }
            assertEquals(workoutId, h.repository.running.first()?.id)
        } finally {
            db.close()
        }
    }

    private fun WorkoutSetEntity.toValues(): SetValues = SetValues(
        weightGrams = weightGrams,
        reps = reps,
        seconds = seconds,
        meters = meters,
    )

    @Test
    fun logSetClearsDoneAndWarmUpIsStored() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", restSeconds = 60)))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val id = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = true)
            val set = assertNotNull(db.workoutDao().set(id))
            assertTrue(set.warmUp)
            assertFalse(assertNotNull(h.repository.running.first()).items.single().done)
            assertFailsWith<IllegalArgumentException> { h.repository.setDone(item.id, true) }
        } finally {
            db.close()
        }
    }

    @Test
    fun correctSetKeepsPositionLoggedAtRestAndCountsWarmUp() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", restSeconds = 60)))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val t0 = h.now
            val setId = h.repository.logSet(
                item.id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 60_000, reps = 8),
                warmUp = false,
            )
            val original = assertNotNull(db.workoutDao().set(setId))
            val restBefore = assertNotNull(h.repository.running.first()).rest

            h.now = t0 + 10.seconds
            h.repository.correctSet(setId, SetKind.REPS, SetValues(reps = 9, weightGrams = 1), warmUp = true)
            val updated = assertNotNull(db.workoutDao().set(setId))
            assertEquals(original.position, updated.position)
            assertEquals(original.loggedAt, updated.loggedAt)
            assertEquals(SetValues(reps = 9), updated.toValues())
            assertTrue(updated.warmUp)
            val running = assertNotNull(h.repository.running.first())
            assertEquals(restBefore, running.rest)
            assertEquals(listOf(WorkoutSet(setId, SetValues(reps = 9), warmUp = true)), running.items.single().sets)

            assertFailsWith<IllegalArgumentException> {
                h.repository.correctSet(setId, SetKind.REPS, SetValues(), warmUp = false)
            }
            assertFailsWith<IllegalArgumentException> {
                h.repository.correctSet("missing", SetKind.REPS, SetValues(reps = 1), warmUp = false)
            }
            assertEquals(updated, db.workoutDao().set(setId))
        } finally {
            db.close()
        }
    }

    @Test
    fun deleteSetKeepsRestForEarlierSetAndClearsItForLastSet() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", restSeconds = 60)))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val t0 = h.now
            val s1 = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.now = t0 + 10.seconds
            val s2 = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            h.repository.setDone(item.id, true)
            h.now = t0 + 25.seconds
            val restBefore = assertNotNull(h.repository.running.first()).rest
            assertEquals(RestTimer(t0 + 70.seconds), restBefore)

            // Deleting an earlier set leaves the rest running and the working set keeps the item done.
            h.repository.deleteSet(s1)
            var running = assertNotNull(h.repository.running.first())
            assertEquals(restBefore, running.rest)
            assertTrue(running.items.single().done)
            assertEquals(listOf(s2), running.items.single().sets.map { it.id })

            // Deleting the last logged set of the workout clears the rest and the done mark.
            h.repository.deleteSet(s2)
            running = assertNotNull(h.repository.running.first())
            assertNull(running.rest.endsAt)
            assertFalse(running.items.single().done)
            assertTrue(running.items.single().sets.isEmpty())

            assertFailsWith<IllegalArgumentException> { h.repository.deleteSet(s2) }
            assertFailsWith<IllegalArgumentException> { h.repository.deleteSet("missing") }
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingLastSetKeepsRestWhenAnotherExerciseLoggedLater() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "e1", restSeconds = 60),
                    programItem("pi2", exerciseId = "e2", restSeconds = 60),
                ),
            )
            val h = Harness(db)
            val workoutId = h.repository.start("p1")
            val (first, second) = assertNotNull(h.repository.running.first()).items
            val t0 = h.now
            val firstSet = h.repository.logSet(first.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.now = t0 + 10.seconds
            h.repository.logSet(second.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            h.now = t0 + 20.seconds
            val restBefore = assertNotNull(h.repository.running.first()).rest

            h.repository.deleteSet(firstSet)

            val running = assertNotNull(h.repository.running.first())
            assertEquals(restBefore, running.rest)
            assertEquals(workoutId, running.id)
            assertTrue(running.items.first().sets.isEmpty())
            assertEquals(1, running.items.last().sets.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingSetWithTiedLoggedAtClearsRest() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", restSeconds = 60)))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val s1 = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            val s2 = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            h.now = h.now + 20.seconds

            h.repository.deleteSet(s1)

            val running = assertNotNull(h.repository.running.first())
            assertNull(running.rest.endsAt)
            assertEquals(listOf(s2), running.items.single().sets.map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun correctingSetKeepsLoggedAtAndDeletingLastSetClearsRest() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", restSeconds = 60)))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val t0 = h.now
            val s1 = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            val loggedAt = assertNotNull(db.workoutDao().set(s1)).loggedAt
            h.now = t0 + 10.seconds
            val s2 = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            h.repository.correctSet(s1, SetKind.REPS, SetValues(reps = 7), warmUp = false)
            assertEquals(loggedAt, assertNotNull(db.workoutDao().set(s1)).loggedAt)
            h.now = t0 + 20.seconds

            h.repository.deleteSet(s2)

            val running = assertNotNull(h.repository.running.first())
            assertNull(running.rest.endsAt)
            assertEquals(listOf(s1), running.items.single().sets.map { it.id })
            assertEquals(SetValues(reps = 7), running.items.single().sets.single().values)
        } finally {
            db.close()
        }
    }

    @Test
    fun deletingLastWorkingSetClearsDoneEvenWhenWarmUpRemains() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1")))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val warm = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = true)
            val working = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 8), warmUp = false)
            h.repository.setDone(item.id, true)
            assertTrue(assertNotNull(h.repository.running.first()).items.single().done)

            h.repository.deleteSet(working)

            val running = assertNotNull(h.repository.running.first())
            assertFalse(running.items.single().done)
            assertEquals(listOf(warm), running.items.single().sets.map { it.id })
        } finally {
            db.close()
        }
    }

    @Test
    fun correctingLastWorkingSetToWarmUpClearsDone() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1")))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val first = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            val second = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 8), warmUp = false)
            h.repository.setDone(item.id, true)

            // Correcting one working set into a warm-up keeps the item done while another working set remains.
            h.repository.correctSet(first, SetKind.REPS, SetValues(reps = 5), warmUp = true)
            assertTrue(assertNotNull(h.repository.running.first()).items.single().done)

            // Correcting the last working set into a warm-up makes the item not done.
            h.repository.correctSet(second, SetKind.REPS, SetValues(reps = 8), warmUp = true)
            val running = assertNotNull(h.repository.running.first())
            assertFalse(running.items.single().done)
            assertTrue(running.items.single().sets.all { it.warmUp })

            // Correcting a warm-up back into a working set leaves the item not done.
            h.repository.correctSet(second, SetKind.REPS, SetValues(reps = 8), warmUp = false)
            assertFalse(assertNotNull(h.repository.running.first()).items.single().done)
        } finally {
            db.close()
        }
    }

    @Test
    fun setDoneRequiresWorkingSet() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1")))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()

            assertFailsWith<IllegalArgumentException> { h.repository.setDone(item.id, true) }
            h.repository.setDone(item.id, false)
            val warm = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = true)
            assertFailsWith<IllegalArgumentException> { h.repository.setDone(item.id, true) }
            h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 8), warmUp = false)
            h.repository.setDone(item.id, true)
            assertTrue(assertNotNull(h.repository.running.first()).items.single().done)
            h.repository.deleteSet(warm)
            assertTrue(assertNotNull(h.repository.running.first()).items.single().done)
            h.repository.setDone(item.id, false)
            assertFalse(assertNotNull(h.repository.running.first()).items.single().done)
            assertFailsWith<IllegalArgumentException> { h.repository.setDone("missing", false) }
        } finally {
            db.close()
        }
    }

    @Test
    fun extendAndSkipRest() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", restSeconds = 90)))
            val h = Harness(db)
            val workoutId = h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val t0 = h.now

            // No rest yet: extending changes nothing.
            h.repository.extendRest(workoutId)
            assertNull(h.repository.running.first()?.rest?.endsAt)

            h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            assertEquals(RestTimer(t0 + 90.seconds), h.repository.running.first()?.rest)

            h.now = t0 + 10.seconds
            h.repository.extendRest(workoutId)
            assertEquals(RestTimer(t0 + 100.seconds), h.repository.running.first()?.rest)

            // The time comes from the settings table: 15 seconds now.
            db.settingDao().put(SettingEntity("extend_seconds", "15"))
            h.now = t0 + 10.seconds
            h.repository.extendRest(workoutId)
            assertEquals(RestTimer(t0 + 115.seconds), h.repository.running.first()?.rest)

            // Broken value falls back to the default of 10 seconds.
            db.settingDao().put(SettingEntity("extend_seconds", "oops"))
            h.now = t0 + 15.seconds
            h.repository.extendRest(workoutId)
            assertEquals(RestTimer(t0 + 125.seconds), h.repository.running.first()?.rest)

            // Already over: extending changes nothing.
            h.now = t0 + 125.seconds
            h.repository.extendRest(workoutId)
            assertEquals(RestTimer(t0 + 125.seconds), h.repository.running.first()?.rest)

            h.repository.skipRest(workoutId)
            assertNull(h.repository.running.first()?.rest?.endsAt)
            h.repository.skipRest(workoutId)

            assertFailsWith<IllegalArgumentException> { h.repository.extendRest("missing") }
            assertFailsWith<IllegalArgumentException> { h.repository.skipRest("missing") }
        } finally {
            db.close()
        }
    }

    @Test
    fun changeItemsAddsRemovesReordersAndKeepsSetsDoneAndTimers() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "e1", restSeconds = 60),
                    programItem("pi2", exerciseId = "e2", restSeconds = 90),
                    programItem("pi3", exerciseId = "e3"),
                ),
            )
            val h = Harness(db)
            val workoutId = h.repository.start("p1")
            var running = assertNotNull(h.repository.running.first())
            val (a, b, c) = running.items
            val setA = h.repository.logSet(a.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            val setB = h.repository.logSet(b.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            h.repository.setDone(a.id, true)
            val storedA = assertNotNull(db.workoutDao().item(a.id))
                .copy(activitySeconds = 75, activityRunningSince = 1234)
            db.workoutDao().updateItem(storedA)
            val storedB = assertNotNull(db.workoutDao().item(b.id))
                .copy(activitySeconds = 30, activityRunningSince = 999)
            db.workoutDao().updateItem(storedB)

            var sawLastNull = false
            var counter = 100
            val repo = WorkoutRepository(
                database = db,
                now = { h.now },
                offset = { h.offset },
                newId = { "gen-${counter++}" },
            )
            repo.changeItems(workoutId) { items ->
                sawLastNull = items.all { it.last == null }
                listOf(
                    c.copy(
                        id = "new-placeholder",
                        exerciseId = "e4",
                        restSeconds = 45,
                        weightStepGrams = 1000,
                        prepSeconds = 15,
                        plannedMinutes = 20,
                    ),
                    items.first { it.id == a.id }.copy(
                        restSeconds = 30,
                        weightStepGrams = 500,
                        prepSeconds = 5,
                        plannedMinutes = 10,
                    ),
                )
            }
            assertTrue(sawLastNull)

            running = assertNotNull(repo.running.first())
            assertEquals(listOf("e4", "e1"), running.items.map { it.exerciseId })
            assertEquals(listOf("gen-100", a.id), running.items.map { it.id })
            assertNotEquals(c.id, running.items[0].id)
            assertEquals(listOf(0, 1), db.workoutDao().itemsNow(workoutId).map { it.position })
            val added = running.items[0]
            assertEquals(45, added.restSeconds)
            assertEquals(1000, added.weightStepGrams)
            assertEquals(15, added.prepSeconds)
            assertEquals(20, added.plannedMinutes)
            assertFalse(added.done)
            assertTrue(added.sets.isEmpty())

            val kept = assertNotNull(db.workoutDao().item(a.id))
            assertEquals(30, kept.restSeconds)
            assertEquals(500, kept.weightStepGrams)
            assertEquals(5, kept.prepSeconds)
            assertEquals(10, kept.plannedMinutes)
            assertTrue(kept.done)
            assertEquals(75, kept.activitySeconds)
            assertEquals(1234, kept.activityRunningSince)
            assertEquals(listOf(setA), db.workoutDao().setsNow(a.id).map { it.id })
            assertNull(db.workoutDao().item(b.id))
            assertNull(db.workoutDao().set(setB))
            assertNotNull(db.workoutDao().set(setA))

            val before = db.workoutDao().itemsNow(workoutId)
            assertFailsWith<IllegalArgumentException> {
                repo.changeItems(workoutId) { items -> List(2) { items.first() } }
            }
            assertEquals(before, db.workoutDao().itemsNow(workoutId))
            assertFailsWith<IllegalArgumentException> { repo.changeItems("missing") { it } }
        } finally {
            db.close()
        }
    }

    @Test
    fun setNoteFinishCancelAndLateWrites() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", restSeconds = 60)))
            val h = Harness(db)
            val workoutId = h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()

            h.repository.setNote(workoutId, "Elbows in")
            assertEquals("Elbows in", h.repository.running.first()?.note)
            assertFailsWith<IllegalArgumentException> { h.repository.setNote("missing", "x") }

            // Finish requires at least one set.
            assertFailsWith<IllegalArgumentException> { h.repository.finish(workoutId) }
            val setId = h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            val startedAt = assertNotNull(db.workoutDao().byId(workoutId)).startedAt

            // finished_at is never earlier than started_at.
            h.now = Instant.fromEpochMilliseconds(startedAt - 60_000)
            h.repository.finish(workoutId)
            val finished = assertNotNull(db.workoutDao().byId(workoutId))
            assertEquals(startedAt, finished.finishedAt)
            assertNull(finished.restEndsAt)
            assertNull(h.repository.running.first())

            // Every late write on the finished workout is rejected and changes nothing.
            val itemBefore = db.workoutDao().item(item.id)
            val setBefore = db.workoutDao().set(setId)
            assertFailsWith<IllegalArgumentException> {
                h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 7), warmUp = false)
            }
            assertFailsWith<IllegalArgumentException> {
                h.repository.correctSet(setId, SetKind.REPS, SetValues(reps = 7), warmUp = false)
            }
            assertFailsWith<IllegalArgumentException> { h.repository.deleteSet(setId) }
            assertFailsWith<IllegalArgumentException> { h.repository.setDone(item.id, true) }
            assertFailsWith<IllegalArgumentException> { h.repository.extendRest(workoutId) }
            assertFailsWith<IllegalArgumentException> { h.repository.skipRest(workoutId) }
            assertFailsWith<IllegalArgumentException> { h.repository.changeItems(workoutId) { it } }
            assertFailsWith<IllegalArgumentException> { h.repository.finish(workoutId) }
            assertFailsWith<IllegalArgumentException> { h.repository.cancel(workoutId) }
            assertEquals(finished, db.workoutDao().byId(workoutId))
            assertEquals(itemBefore, db.workoutDao().item(item.id))
            assertEquals(setBefore, db.workoutDao().set(setId))

            // A finished workout accepts a note; a missing one is still rejected.
            h.repository.setNote(workoutId, "  Late note  ")
            assertEquals("Late note", db.workoutDao().byId(workoutId)?.note)
            assertFailsWith<IllegalArgumentException> { h.repository.setNote("missing", "x") }

            // Cancel deletes a running workout with everything.
            val secondId = h.repository.start("p1")
            val secondItem = assertNotNull(h.repository.running.first()).items.single()
            val secondSet = h.repository.logSet(secondItem.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.repository.cancel(secondId)
            assertNull(db.workoutDao().byId(secondId))
            assertNull(db.workoutDao().item(secondItem.id))
            assertNull(db.workoutDao().set(secondSet))
            assertNull(h.repository.running.first())
            assertFailsWith<IllegalArgumentException> { h.repository.cancel(secondId) }
        } finally {
            db.close()
        }
    }

    @Test
    fun finishUsesNowWhenLaterThanStart() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1")))
            val h = Harness(db)
            val workoutId = h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            val finishAt = h.now + 3600.seconds
            h.now = finishAt
            h.repository.finish(workoutId)
            assertEquals(finishAt.toEpochMilliseconds(), db.workoutDao().byId(workoutId)?.finishedAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun programChangedOrDeletedDuringWorkoutDoesNotAffectIt() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                id = "p1",
                name = "Push",
                color = 0x1F3FD6,
                items = listOf(programItem("pi1", exerciseId = "e1", restSeconds = 60)),
            )
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.repository.setNote(h.repository.running.first()!!.id, "Keep")

            db.programDao().update(ProgramEntity(id = "p1", name = "Changed", color = 0x0B7A53, position = 0))
            db.programDao().insertItem(programItem("pi9", exerciseId = "e9").copy(programId = "p1", position = 1))
            var running = assertNotNull(h.repository.running.first())
            assertEquals("Push", running.name)
            assertEquals(ProgramColor(0x1F3FD6), running.color)
            assertEquals(listOf("e1"), running.items.map { it.exerciseId })
            assertEquals(60, running.items.single().restSeconds)
            assertEquals(1, running.items.single().sets.size)

            db.programDao().deleteById("p1")
            running = assertNotNull(h.repository.running.first())
            assertEquals("Push", running.name)
            assertEquals("Keep", running.note)
            assertEquals(listOf("e1"), running.items.map { it.exerciseId })
            assertEquals(1, running.items.single().sets.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun lastResultIgnoresRunningWarmUpOnlyAndOtherExercisesAndUsesStoredOffset() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                id = "p1",
                items = listOf(
                    programItem("pi1", exerciseId = "e1"),
                    programItem("pi2", exerciseId = "e2"),
                ),
            )
            val dao = db.workoutDao()
            // 2026-03-10T23:00Z with +10800 is 2026-03-11 locally.
            val lateEvening = Instant.parse("2026-03-10T23:00:00Z")
            dao.insert(
                WorkoutEntity(
                    id = "old1",
                    programId = null,
                    name = "Old",
                    color = 1,
                    startedAt = lateEvening.toEpochMilliseconds(),
                    offsetSeconds = 10_800,
                    finishedAt = (lateEvening + 600.seconds).toEpochMilliseconds(),
                ),
            )
            dao.insertItems(
                listOf(
                    WorkoutItemEntity(id = "oi1", workoutId = "old1", exerciseId = "e1", position = 0),
                    WorkoutItemEntity(id = "oi2", workoutId = "old1", exerciseId = "e9", position = 1),
                ),
            )
            dao.insertSets(
                listOf(
                    WorkoutSetEntity(
                        id = "os1",
                        workoutItemId = "oi1",
                        position = 0,
                        warmUp = true,
                        reps = 5,
                        loggedAt = 1_000,
                    ),
                    WorkoutSetEntity(
                        id = "os2",
                        workoutItemId = "oi1",
                        position = 1,
                        reps = 8,
                        weightGrams = 60_000,
                        loggedAt = 2_000,
                    ),
                    WorkoutSetEntity(id = "os9", workoutItemId = "oi2", position = 0, reps = 3, loggedAt = 3_000),
                ),
            )
            // Newer finished workout with only a warm-up set of e1: ignored.
            val later = lateEvening + 1200.seconds
            dao.insert(
                WorkoutEntity(
                    id = "old2",
                    programId = null,
                    name = "Old 2",
                    color = 1,
                    startedAt = later.toEpochMilliseconds(),
                    offsetSeconds = 0,
                    finishedAt = (later + 600.seconds).toEpochMilliseconds(),
                ),
            )
            dao.insertItem(WorkoutItemEntity(id = "oi3", workoutId = "old2", exerciseId = "e1", position = 0))
            dao.insertSet(
                WorkoutSetEntity(
                    id = "os3",
                    workoutItemId = "oi3",
                    position = 0,
                    warmUp = true,
                    reps = 4,
                    loggedAt = 4_000,
                ),
            )

            val h = Harness(db)
            h.now = Instant.parse("2026-03-12T08:00:00Z")
            h.repository.start("p1")
            var running = assertNotNull(h.repository.running.first())
            val e1 = running.items.first { it.exerciseId == "e1" }
            val e2 = running.items.first { it.exerciseId == "e2" }
            assertNull(e2.last)
            val last = assertNotNull(e1.last)
            assertEquals(LocalDate(2026, 3, 11), last.date)
            assertEquals(listOf("os1", "os2"), last.sets.map { it.id })
            assertEquals(SetValues(reps = 8, weightGrams = 60_000), last.sets[1].values)
            assertTrue(last.sets[0].warmUp)

            // The running workout's own sets never become the last result.
            val setId = h.repository.logSet(e1.id, SetKind.REPS, SetValues(reps = 10), warmUp = false)
            running = assertNotNull(h.repository.running.first())
            val e1After = running.items.first { it.exerciseId == "e1" }
            assertEquals(last, e1After.last)
            assertEquals(listOf(setId), e1After.sets.map { it.id })

            // Another exercise's finished workout does not become e1's last result.
            val newer = Instant.parse("2026-03-12T06:00:00Z")
            dao.insert(
                WorkoutEntity(
                    id = "old3",
                    programId = null,
                    name = "Newer",
                    color = 1,
                    startedAt = newer.toEpochMilliseconds(),
                    offsetSeconds = 0,
                    finishedAt = (newer + 60.seconds).toEpochMilliseconds(),
                ),
            )
            dao.insertItem(WorkoutItemEntity(id = "oi4", workoutId = "old3", exerciseId = "e2", position = 0))
            dao.insertSet(WorkoutSetEntity(id = "os4", workoutItemId = "oi4", position = 0, reps = 9, loggedAt = 5_000))
            running = assertNotNull(h.repository.running.first())
            assertEquals(LocalDate(2026, 3, 11), running.items.first { it.exerciseId == "e1" }.last?.date)
            assertEquals(
                listOf("os4"),
                running.items.first { it.exerciseId == "e2" }.last?.sets?.map { it.id },
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun firstEmissionAfterStartAndAfterAddingExerciseHoldsLastResults() = runTest {
        val db = open()
        val h = Harness(db)
        val emissions = collect(h.repository)
        try {
            val dao = db.workoutDao()
            val oldStart = h.now - 3_600.seconds
            dao.insert(
                WorkoutEntity(
                    id = "old1",
                    programId = null,
                    name = "Old",
                    color = 1,
                    startedAt = oldStart.toEpochMilliseconds(),
                    offsetSeconds = 10_800,
                    finishedAt = (oldStart + 600.seconds).toEpochMilliseconds(),
                ),
            )
            dao.insertItems(
                listOf(
                    WorkoutItemEntity(id = "oi1", workoutId = "old1", exerciseId = "e1", position = 0),
                    WorkoutItemEntity(id = "oi2", workoutId = "old1", exerciseId = "e2", position = 1),
                ),
            )
            dao.insertSets(
                listOf(
                    WorkoutSetEntity(
                        id = "os1",
                        workoutItemId = "oi1",
                        position = 0,
                        reps = 8,
                        weightGrams = 60_000,
                        loggedAt = 1_000,
                    ),
                    WorkoutSetEntity(
                        id = "os2",
                        workoutItemId = "oi2",
                        position = 0,
                        reps = 9,
                        weightGrams = 70_000,
                        loggedAt = 2_000,
                    ),
                ),
            )
            seedProgram(db, items = listOf(programItem("pi1", exerciseId = "e1", restSeconds = 60)))
            assertNull(emissions.await { it == null })

            val workoutId = h.repository.start("p1")
            val started = assertNotNull(emissions.await { it?.id == workoutId })
            val e1 = started.items.single()
            assertEquals(listOf("os1"), e1.last?.sets?.map { it.id })

            h.repository.changeItems(workoutId) { items ->
                items + items.single().copy(id = "new", exerciseId = "e2")
            }
            val changed = assertNotNull(emissions.await { it?.items?.size == 2 })
            assertEquals(
                listOf("os1"),
                changed.items.first { it.exerciseId == "e1" }.last?.sets?.map { it.id },
            )
            assertEquals(
                listOf("os2"),
                changed.items.first { it.exerciseId == "e2" }.last?.sets?.map { it.id },
            )
        } finally {
            emissions.stop()
            db.close()
        }
    }

    @Test
    fun flowEmitsAfterEveryWriteWithoutLosingSets() = runTest {
        val db = open()
        val h = Harness(db)
        val emissions = collect(h.repository)
        try {
            seedProgram(db, items = listOf(programItem("pi1", exerciseId = "e1", restSeconds = 60)))
            assertNull(emissions.await { it == null })

            val workoutId = h.repository.start("p1")
            val started = assertNotNull(emissions.await { it?.id == workoutId })
            val itemId = started.items.single().id

            val setId = h.repository.logSet(itemId, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            val logged = assertNotNull(emissions.await { it?.items?.singleOrNull()?.sets?.isNotEmpty() == true })
            assertEquals(listOf(setId), logged.items.single().sets.map { it.id })
            assertNotNull(logged.rest.endsAt)

            h.repository.correctSet(setId, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            val corrected = assertNotNull(
                emissions.await { w ->
                    w?.items?.singleOrNull()?.sets?.singleOrNull()?.values == SetValues(reps = 6)
                },
            )
            assertEquals(SetValues(reps = 6), corrected.items.single().sets.single().values)

            h.repository.setDone(itemId, true)
            assertNotNull(emissions.await { it?.items?.singleOrNull()?.done == true })

            h.repository.setNote(workoutId, "Note")
            assertNotNull(emissions.await { it?.note == "Note" })

            h.repository.extendRest(workoutId)
            val extended = assertNotNull(emissions.await { it?.rest?.endsAt == h.now + 70.seconds })
            assertEquals(h.now + 70.seconds, extended.rest.endsAt)

            h.repository.changeItems(workoutId) { items -> items + items.single().copy(id = "new", exerciseId = "e2") }
            val changed = assertNotNull(emissions.await { it?.items?.size == 2 })
            assertEquals(listOf("e1", "e2"), changed.items.map { it.exerciseId })

            h.repository.skipRest(workoutId)
            assertNotNull(emissions.await { it?.rest?.endsAt == null })

            h.repository.deleteSet(setId)
            val deleted = assertNotNull(emissions.await { it?.items?.firstOrNull()?.sets?.isEmpty() == true })
            assertFalse(deleted.items.first().done)

            h.repository.logSet(itemId, SetKind.REPS, SetValues(reps = 7), warmUp = false)
            assertNotNull(emissions.await { it?.items?.firstOrNull()?.sets?.isNotEmpty() == true })

            h.repository.finish(workoutId)
            emissions.await { it == null }

            val secondId = h.repository.start("p1")
            val second = assertNotNull(emissions.await { it?.id == secondId })
            h.repository.cancel(secondId)
            emissions.await { it == null }
            assertTrue(second.items.isNotEmpty())
        } finally {
            emissions.stop()
            db.close()
        }
    }

    @Test
    fun exerciseNotesFlowAndBlankDeletes() = runTest {
        val db = open()
        try {
            val h = Harness(db)
            assertTrue(h.repository.exerciseNotes.first().isEmpty())

            h.repository.setExerciseNote("e1", "Elbows in")
            h.repository.setExerciseNote("e2", "Slow")
            assertEquals(mapOf("e1" to "Elbows in", "e2" to "Slow"), h.repository.exerciseNotes.first())

            h.repository.setExerciseNote("e1", "Updated")
            assertEquals("Updated", h.repository.exerciseNotes.first()["e1"])

            // blank deletes the row
            h.repository.setExerciseNote("e1", "   ")
            assertEquals(mapOf("e2" to "Slow"), h.repository.exerciseNotes.first())
            assertNull(db.exerciseDao().note("e1"))
        } finally {
            db.close()
        }
    }

    @Test
    fun runningWorkoutSurvivesClosingFileDatabase() = runTest {
        val path = "/tmp/bybb-t37-${Uuid.random()}.db"
        var first = openFile(path)
        var workoutId: String
        var expected: Workout
        try {
            seedProgram(
                first,
                items = listOf(
                    programItem(
                        "pi1",
                        exerciseId = "e1",
                        restSeconds = 91,
                        weightStepGrams = 1500,
                        prepSeconds = 10,
                        plannedMinutes = 25,
                    ),
                    programItem("pi2", exerciseId = "e2"),
                ),
            )
            val h = Harness(first)
            workoutId = h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.first()
            h.repository.logSet(item.id, SetKind.WEIGHT_REPS, SetValues(weightGrams = 60_000, reps = 8), warmUp = false)
            h.repository.setNote(workoutId, "Saved")
            expected = assertNotNull(h.repository.running.first())
        } finally {
            first.close()
        }

        val second = openFile(path)
        try {
            val repository = WorkoutRepository(second)
            val running = assertNotNull(repository.running.first())
            assertEquals(expected, running)
            assertEquals(workoutId, running.id)
            assertEquals(91, running.items[0].restSeconds)
            assertEquals(1500, running.items[0].weightStepGrams)
            assertEquals(10, running.items[0].prepSeconds)
            assertEquals(25, running.items[0].plannedMinutes)
            assertEquals("Saved", running.note)
            assertEquals(1, running.items[0].sets.size)
            assertTrue(running.rest.isActive)
        } finally {
            second.close()
        }
    }

    @Test
    fun startTimerUsesPrepOrDefaultClearsRestAndKeepsFirstStartOnDoubleTap() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "e1", restSeconds = 60, prepSeconds = 10),
                    programItem("pi2", exerciseId = "e2", restSeconds = 60, prepSeconds = null),
                ),
            )
            val h = Harness(db)
            h.repository.start("p1")
            var running = assertNotNull(h.repository.running.first())
            val first = running.items[0]
            val second = running.items[1]
            h.repository.logSet(first.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            assertNotNull(h.repository.running.first()?.rest?.endsAt)

            val t0 = h.now
            h.repository.startTimer(first.id, goalSeconds = 60, meters = null, warmUp = false)
            running = assertNotNull(h.repository.running.first())
            assertEquals(
                SetTimer(goalSeconds = 60, meters = null, warmUp = false, countsFrom = t0 + 10.seconds),
                running.items[0].timer,
            )
            assertNull(running.rest.endsAt)
            assertNull(running.items[1].timer)

            // Default preparation is 5 seconds.
            h.now = t0 + 2.seconds
            h.repository.startTimer(second.id, goalSeconds = 45, meters = 400, warmUp = true)
            running = assertNotNull(h.repository.running.first())
            assertEquals(
                SetTimer(goalSeconds = 45, meters = 400, warmUp = true, countsFrom = t0 + 7.seconds),
                running.items[1].timer,
            )

            // A double tap changes nothing at all.
            h.now = t0 + 4.seconds
            h.repository.logSet(first.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            val restBefore = assertNotNull(h.repository.running.first()).rest
            h.repository.startTimer(first.id, goalSeconds = 999, meters = 100, warmUp = true)
            running = assertNotNull(h.repository.running.first())
            assertEquals(
                SetTimer(goalSeconds = 60, meters = null, warmUp = false, countsFrom = t0 + 10.seconds),
                running.items[0].timer,
            )
            assertEquals(restBefore, running.rest)
            assertFailsWith<IllegalArgumentException> {
                h.repository.startTimer("missing", goalSeconds = 60, meters = null, warmUp = false)
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun timerSurvivesRestartAndStopLogsRealTimeOnReopenedDatabase() = runTest {
        val path = "/tmp/bybb-t45-${Uuid.random()}.db"
        val t0 = Instant.parse("2026-03-10T10:00:00Z")
        val workoutId: String
        val itemId: String
        var first = openFile(path)
        try {
            seedProgram(first, items = listOf(programItem("pi1", exerciseId = "e1", restSeconds = 60, prepSeconds = 0)))
            val h = Harness(first)
            h.now = t0
            workoutId = h.repository.start("p1")
            itemId = assertNotNull(h.repository.running.first()).items.single().id
            h.repository.startTimer(itemId, goalSeconds = 60, meters = null, warmUp = true)
            val timer = assertNotNull(h.repository.running.first()).items.single().timer
            assertEquals(SetTimer(60, null, true, t0), timer)
        } finally {
            first.close()
        }

        val second = openFile(path)
        try {
            val h = Harness(second)
            h.now = t0 + 12.seconds
            val running = assertNotNull(h.repository.running.first())
            assertEquals(workoutId, running.id)
            assertEquals(SetTimer(60, null, true, t0), running.items.single().timer)

            val loggedSet = assertNotNull(h.repository.stopTimer(itemId))
            val logged = assertNotNull(h.repository.running.first())
            assertEquals(listOf(loggedSet.id), logged.items.single().sets.map { it.id })
            assertEquals(SetValues(seconds = 12), loggedSet.values)
            assertEquals(WorkoutSet(id = loggedSet.id, values = SetValues(seconds = 12), warmUp = true), loggedSet)
            assertEquals(logged.items.single().sets.single(), loggedSet)
            assertTrue(logged.items.single().sets.single().warmUp)
            assertFalse(logged.items.single().done)
            assertNull(logged.items.single().timer)
            assertEquals(t0 + 12.seconds + 60.seconds, logged.rest.endsAt)
            assertNull(second.workoutDao().set(loggedSet.id)?.meters)
            assertNull(second.workoutDao().item(itemId)?.setTimerGoalSeconds)
            assertNull(second.workoutDao().item(itemId)?.setTimerStartedAt)
        } finally {
            second.close()
        }
    }

    @Test
    fun skipPrepCancelAndSetPrep() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", prepSeconds = 10)))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val t0 = h.now

            // No timer: skip and cancel do nothing; ownership checks still apply.
            h.repository.skipTimerPrep(item.id)
            h.repository.cancelTimer(item.id)
            assertNull(h.repository.running.first()?.items?.single()?.timer)
            assertFailsWith<IllegalArgumentException> { h.repository.skipTimerPrep("missing") }
            assertFailsWith<IllegalArgumentException> { h.repository.cancelTimer("missing") }
            assertFailsWith<IllegalArgumentException> {
                h.repository.startTimer(item.id, goalSeconds = 0, meters = null, warmUp = false)
            }
            assertFailsWith<IllegalArgumentException> {
                h.repository.startTimer(item.id, goalSeconds = 60, meters = 0, warmUp = false)
            }
            assertFailsWith<IllegalArgumentException> {
                h.repository.startTimer(item.id, goalSeconds = SetValues.MAX_SECONDS + 1, meters = null, warmUp = false)
            }
            assertNull(h.repository.running.first()?.items?.single()?.timer)

            h.repository.startTimer(item.id, goalSeconds = 60, meters = null, warmUp = false)
            h.now = t0 + 3.seconds
            h.repository.skipTimerPrep(item.id)
            var timer = assertNotNull(h.repository.running.first()).items.single().timer
            assertEquals(t0 + 3.seconds, timer?.countsFrom)
            assertEquals(0, timer?.prepLeft(h.now))

            // Skipping after the preparation changes nothing.
            h.now = t0 + 5.seconds
            h.repository.skipTimerPrep(item.id)
            timer = assertNotNull(h.repository.running.first()).items.single().timer
            assertEquals(t0 + 3.seconds, timer?.countsFrom)

            // setPrep changes only prep_seconds and validates the range.
            h.repository.setPrep(item.id, 60)
            var running = assertNotNull(h.repository.running.first())
            assertEquals(60, running.items.single().prepSeconds)
            assertEquals(t0 + 3.seconds, running.items.single().timer?.countsFrom)
            h.repository.setPrep(item.id, 0)
            assertEquals(0, assertNotNull(h.repository.running.first()).items.single().prepSeconds)
            assertFailsWith<IllegalArgumentException> { h.repository.setPrep(item.id, 61) }
            assertFailsWith<IllegalArgumentException> { h.repository.setPrep(item.id, -1) }
            assertFailsWith<IllegalArgumentException> { h.repository.setPrep("missing", 5) }
            assertEquals(0, assertNotNull(h.repository.running.first()).items.single().prepSeconds)

            // Cancel removes the timer and logs no set.
            h.repository.cancelTimer(item.id)
            running = assertNotNull(h.repository.running.first())
            assertNull(running.items.single().timer)
            assertTrue(running.items.single().sets.isEmpty())
            h.repository.cancelTimer(item.id)
            assertNull(assertNotNull(h.repository.running.first()).items.single().timer)

            // Ownership check on a finished workout.
            val workoutId = running.id
            h.repository.logSet(item.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.repository.finish(workoutId)
            assertFailsWith<IllegalArgumentException> {
                h.repository.startTimer(item.id, goalSeconds = 60, meters = null, warmUp = false)
            }
            assertFailsWith<IllegalArgumentException> { h.repository.skipTimerPrep(item.id) }
            assertFailsWith<IllegalArgumentException> { h.repository.cancelTimer(item.id) }
            assertFailsWith<IllegalArgumentException> { h.repository.stopTimer(item.id) }
            assertFailsWith<IllegalArgumentException> { h.repository.setPrep(item.id, 10) }
        } finally {
            db.close()
        }
    }

    @Test
    fun stopTimerRequiresOneElapsedSecondAndLogsSetWithRest() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "e1", restSeconds = 60, prepSeconds = 0),
                    programItem("pi2", exerciseId = "e2", restSeconds = 0, prepSeconds = 5),
                    programItem("pi3", exerciseId = "e3", prepSeconds = 0),
                ),
            )
            val h = Harness(db)
            h.repository.start("p1")
            val items = assertNotNull(h.repository.running.first()).items
            val timed = items[0]
            val prepared = items[1]
            val distance = items[2]

            // Without a timer nothing happens.
            assertNull(h.repository.stopTimer(timed.id))
            assertTrue(assertNotNull(h.repository.running.first()).items[0].sets.isEmpty())

            val t0 = h.now
            h.repository.startTimer(timed.id, goalSeconds = 60, meters = null, warmUp = true)
            // Below one second: nothing changes, timer stays.
            h.now = t0 + 999.milliseconds
            assertNull(h.repository.stopTimer(timed.id))
            var running = assertNotNull(h.repository.running.first())
            assertNotNull(running.items[0].timer)
            assertTrue(running.items[0].sets.isEmpty())
            assertNull(running.rest.endsAt)

            h.now = t0 + 2.seconds
            val stoppedSet = assertNotNull(h.repository.stopTimer(timed.id))
            running = assertNotNull(h.repository.running.first())
            assertNull(running.items[0].timer)
            val set = assertNotNull(db.workoutDao().set(stoppedSet.id))
            assertEquals(WorkoutSet(set.id, SetValues(seconds = 2), warmUp = true), stoppedSet)
            assertEquals(0, set.position)
            assertTrue(set.warmUp)
            assertEquals(SetValues(seconds = 2), set.toValues())
            assertEquals(h.now.toEpochMilliseconds(), set.loggedAt)
            assertFalse(running.items[0].done)
            assertEquals(t0 + 2.seconds + 60.seconds, running.rest.endsAt)
            // Stopping again without a timer does nothing.
            assertNull(h.repository.stopTimer(timed.id))
            assertEquals(1, db.workoutDao().setsNow(timed.id).size)

            // During the preparation stop returns null and changes nothing.
            h.now = t0 + 4.seconds
            h.repository.startTimer(prepared.id, goalSeconds = 30, meters = null, warmUp = false)
            h.now = t0 + 7.seconds
            assertNull(h.repository.stopTimer(prepared.id))
            running = assertNotNull(h.repository.running.first())
            assertNotNull(running.items[1].timer)
            assertTrue(running.items[1].sets.isEmpty())
            h.repository.skipTimerPrep(prepared.id)
            h.now = t0 + 8.seconds
            val prepSet = assertNotNull(h.repository.stopTimer(prepared.id))
            assertEquals(SetValues(seconds = 1), prepSet.values)
            assertNull(assertNotNull(h.repository.running.first()).rest.endsAt)

            // Distance timer stores seconds and metres; position follows logged sets.
            h.now = t0 + 10.seconds
            h.repository.startTimer(timed.id, goalSeconds = 120, meters = null, warmUp = false)
            h.now = t0 + 11.seconds
            h.repository.stopTimer(timed.id)
            val positions = db.workoutDao().setsNow(timed.id).map { it.position to it.toValues() }
            assertEquals(
                listOf(0 to SetValues(seconds = 2), 1 to SetValues(seconds = 1)),
                positions,
            )

            h.now = t0 + 20.seconds
            h.repository.startTimer(distance.id, goalSeconds = 300, meters = 1000, warmUp = false)
            h.now = t0 + 25.seconds
            val distanceSet = assertNotNull(h.repository.stopTimer(distance.id))
            assertEquals(WorkoutSet(distanceSet.id, SetValues(seconds = 5, meters = 1000), warmUp = false), distanceSet)
            assertEquals(distanceSet, db.workoutDao().set(distanceSet.id)?.toWorkoutSet())
            assertNull(assertNotNull(h.repository.running.first()).items[2].timer)
        } finally {
            db.close()
        }
    }

    @Test
    fun logAndCorrectDoNotTouchTimerAndTimersOfItemsAreIndependent() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "e1", restSeconds = 60, prepSeconds = 0),
                    programItem("pi2", exerciseId = "e2", restSeconds = 30, prepSeconds = 0),
                ),
            )
            val h = Harness(db)
            h.repository.start("p1")
            val items = assertNotNull(h.repository.running.first()).items
            val first = items[0]
            val second = items[1]
            val t0 = h.now

            h.repository.startTimer(first.id, goalSeconds = 60, meters = null, warmUp = false)
            h.now = t0 + 4.seconds
            h.repository.startTimer(second.id, goalSeconds = 90, meters = null, warmUp = false)
            var running = assertNotNull(h.repository.running.first())
            assertEquals(
                SetTimer(60, null, false, t0),
                running.items[0].timer,
            )
            assertEquals(
                SetTimer(90, null, false, t0 + 4.seconds),
                running.items[1].timer,
            )

            // Logging and correcting a set leave both timers untouched.
            h.now = t0 + 5.seconds
            val setId = h.repository.logSet(first.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            h.repository.correctSet(setId, SetKind.REPS, SetValues(reps = 6), warmUp = true)
            running = assertNotNull(h.repository.running.first())
            assertEquals(SetTimer(60, null, false, t0), running.items[0].timer)
            assertEquals(SetTimer(90, null, false, t0 + 4.seconds), running.items[1].timer)

            // Stopping one item leaves the other running and logs at the timer's own clock.
            val stopped = assertNotNull(h.repository.stopTimer(second.id))
            assertEquals(SetValues(seconds = 1), stopped.values)
            assertEquals(SetValues(seconds = 1), db.workoutDao().set(stopped.id)?.toValues())
            running = assertNotNull(h.repository.running.first())
            assertEquals(SetTimer(60, null, false, t0), running.items[0].timer)
            assertNull(running.items[1].timer)
            assertEquals(1, running.items[0].sets.size)
            assertEquals(1, running.items[1].sets.size)
        } finally {
            db.close()
        }
    }

    @Test
    fun finishLogsRunningTimerAndKeepsTimersWhenItFails() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "e1", restSeconds = 60, prepSeconds = 0),
                    programItem("pi2", exerciseId = "e2", restSeconds = 60, prepSeconds = 10),
                ),
            )
            val h = Harness(db)
            val workoutId = h.repository.start("p1")
            val items = assertNotNull(h.repository.running.first()).items
            val timed = items[0]
            val preparing = items[1]
            val t0 = h.now

            // Only a timer in preparation: finish fails and rolls the timer back.
            h.repository.startTimer(preparing.id, goalSeconds = 60, meters = null, warmUp = false)
            h.now = t0 + 5.seconds
            assertFailsWith<IllegalArgumentException> { h.repository.finish(workoutId) }
            var running = assertNotNull(h.repository.running.first())
            assertEquals(workoutId, running.id)
            assertEquals(
                SetTimer(60, null, false, t0 + 10.seconds),
                running.items[1].timer,
            )
            assertNull(db.workoutDao().byId(workoutId)?.finishedAt)
            assertTrue(db.workoutDao().setsNow(preparing.id).isEmpty())

            // Running timer below one second does not count as a set, and the failed
            // finish rolls back the removal of both timers.
            h.repository.startTimer(timed.id, goalSeconds = 120, meters = 500, warmUp = true)
            h.now = t0 + 5.seconds + 999.milliseconds
            assertFailsWith<IllegalArgumentException> { h.repository.finish(workoutId) }
            running = assertNotNull(h.repository.running.first())
            assertEquals(SetTimer(120, 500, true, t0 + 5.seconds), running.items[0].timer)
            assertEquals(SetTimer(60, null, false, t0 + 10.seconds), running.items[1].timer)
            assertTrue(db.workoutDao().setsNow(timed.id).isEmpty())

            // Every running timer with at least one second is logged as a set on finish.
            h.now = t0 + 15.seconds
            h.repository.finish(workoutId)
            assertNull(h.repository.running.first())
            val sets = db.workoutDao().setsNow(timed.id)
            assertEquals(1, sets.size)
            assertEquals(SetValues(seconds = 10, meters = 500), sets.single().toValues())
            assertTrue(sets.single().warmUp)
            val prepSets = db.workoutDao().setsNow(preparing.id)
            assertEquals(1, prepSets.size)
            assertEquals(SetValues(seconds = 5), prepSets.single().toValues())
            assertFalse(prepSets.single().warmUp)
            assertFalse(db.workoutDao().item(timed.id)?.done ?: true)
            val storedTimed = assertNotNull(db.workoutDao().item(timed.id))
            assertNull(storedTimed.setTimerGoalSeconds)
            assertNull(storedTimed.setTimerMeters)
            assertNull(storedTimed.setTimerStartedAt)
            assertFalse(storedTimed.setTimerWarmUp)
            val storedPreparing = assertNotNull(db.workoutDao().item(preparing.id))
            assertNull(storedPreparing.setTimerGoalSeconds)
            assertNull(storedPreparing.setTimerStartedAt)
            val finished = assertNotNull(db.workoutDao().byId(workoutId))
            assertEquals(h.now.toEpochMilliseconds(), finished.finishedAt)
            assertNull(finished.restEndsAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun changeItemsKeepsTimerForKeptItemAndDropsItWhenExerciseChanges() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "e1", prepSeconds = 0),
                    programItem("pi2", exerciseId = "e2", prepSeconds = 0),
                    programItem("pi3", exerciseId = "e3", prepSeconds = 0),
                ),
            )
            val h = Harness(db)
            val workoutId = h.repository.start("p1")
            var running = assertNotNull(h.repository.running.first())
            val (a, b, c) = running.items
            val t0 = h.now
            h.repository.startTimer(a.id, goalSeconds = 60, meters = null, warmUp = false)
            h.now = t0 + 2.seconds
            h.repository.startTimer(b.id, goalSeconds = 30, meters = 200, warmUp = true)
            h.repository.startTimer(c.id, goalSeconds = 45, meters = null, warmUp = false)

            var seenTimers: Map<String, SetTimer?> = emptyMap()
            h.repository.changeItems(workoutId) { items ->
                seenTimers = items.associate { it.id to it.timer }
                listOf(
                    // Moved and kept: keeps its timer. Returned timer is ignored.
                    items.first { it.id == c.id }.copy(
                        restSeconds = 11,
                        timer = SetTimer(1, null, true, Instant.fromEpochSeconds(1)),
                    ),
                    // Same exercise: keeps its timer even at a new position.
                    items.first { it.id == a.id },
                    // Changed exercise: loses its timer.
                    items.first { it.id == b.id }.copy(exerciseId = "e9"),
                )
            }
            assertEquals(SetTimer(60, null, false, t0), seenTimers[a.id])
            assertEquals(SetTimer(30, 200, true, t0 + 2.seconds), seenTimers[b.id])
            assertEquals(SetTimer(45, null, false, t0 + 2.seconds), seenTimers[c.id])

            running = assertNotNull(h.repository.running.first())
            assertEquals(listOf(c.id, a.id, b.id), running.items.map { it.id })
            assertEquals(SetTimer(45, null, false, t0 + 2.seconds), running.items[0].timer)
            assertEquals(11, running.items[0].restSeconds)
            assertEquals(SetTimer(60, null, false, t0), running.items[1].timer)
            assertNull(running.items[2].timer)
            assertEquals("e9", running.items[2].exerciseId)

            // Removing an item removes its timer with the row.
            h.repository.changeItems(workoutId) { items -> items.filterNot { it.id == a.id } }
            running = assertNotNull(h.repository.running.first())
            assertNull(db.workoutDao().item(a.id))
            assertEquals(listOf(c.id, b.id), running.items.map { it.id })
            assertEquals(SetTimer(45, null, false, t0 + 2.seconds), running.items[0].timer)
            assertNull(running.items[1].timer)

            // Cancelling the workout removes the timer with the row.
            h.repository.cancel(workoutId)
            assertNull(db.workoutDao().item(c.id))
            assertNull(h.repository.running.first())
        } finally {
            db.close()
        }
    }

    @Test
    fun flowEmitsTimerStartSkipStopAndRemoval() = runTest {
        val db = open()
        val h = Harness(db)
        val emissions = collect(h.repository)
        try {
            seedProgram(db, items = listOf(programItem("pi1", prepSeconds = 5, restSeconds = 60)))
            assertNull(emissions.await { it == null })
            val workoutId = h.repository.start("p1")
            val started = assertNotNull(emissions.await { it?.id == workoutId })
            val itemId = started.items.single().id
            val t0 = h.now

            h.repository.startTimer(itemId, goalSeconds = 60, meters = null, warmUp = false)
            val withTimer = assertNotNull(emissions.await { it?.items?.singleOrNull()?.timer != null })
            assertEquals(
                SetTimer(60, null, false, t0 + 5.seconds),
                withTimer.items.single().timer,
            )

            h.now = t0 + 3.seconds
            h.repository.skipTimerPrep(itemId)
            val skipped = assertNotNull(
                emissions.await { it?.items?.singleOrNull()?.timer?.countsFrom == t0 + 3.seconds },
            )
            assertEquals(SetTimer(60, null, false, t0 + 3.seconds), skipped.items.single().timer)

            h.now = t0 + 5.seconds
            val stoppedSet = assertNotNull(h.repository.stopTimer(itemId))
            val stopped = assertNotNull(emissions.await { it?.items?.singleOrNull()?.timer == null })
            assertEquals(listOf(stoppedSet.id), stopped.items.single().sets.map { it.id })
            assertEquals(SetValues(seconds = 2), stopped.items.single().sets.single().values)
            assertEquals(t0 + 5.seconds + 60.seconds, stopped.rest.endsAt)

            h.repository.startTimer(itemId, goalSeconds = 30, meters = null, warmUp = false)
            val restarted = assertNotNull(emissions.await { it?.items?.singleOrNull()?.timer != null })
            assertNull(restarted.rest.endsAt)
            h.repository.cancelTimer(itemId)
            val cancelled = assertNotNull(emissions.await { it?.items?.singleOrNull()?.timer == null })
            assertEquals(1, cancelled.items.single().sets.size)
            assertNull(cancelled.rest.endsAt)
        } finally {
            emissions.stop()
            db.close()
        }
    }

    @Test
    fun setPrepUpdatesSameExerciseInProgramAndNextWorkoutButNotOtherPrograms() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                id = "p1",
                items = listOf(
                    programItem("pi1", exerciseId = "e1", prepSeconds = 10),
                    programItem("pi2", exerciseId = "e1", prepSeconds = 10),
                    programItem("pi3", exerciseId = "e2", prepSeconds = 20),
                ),
            )
            seedProgram(
                db,
                id = "p2",
                name = "Pull",
                items = listOf(programItem("pi4", exerciseId = "e1", prepSeconds = 30)),
            )
            val h = Harness(db)
            val workoutId = h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.first { it.exerciseId == "e1" }
            h.repository.setPrep(item.id, 42)

            assertEquals(42, assertNotNull(h.repository.running.first()).items.first { it.id == item.id }.prepSeconds)
            val p1 = db.programDao().itemsNow("p1").associate { it.id to it.prepSeconds }
            assertEquals(mapOf("pi1" to 42, "pi2" to 42, "pi3" to 20), p1)
            assertEquals(listOf(30), db.programDao().itemsNow("p2").map { it.prepSeconds })

            // The next workout of the same program starts with the changed value.
            h.repository.cancel(workoutId)
            h.repository.start("p1")
            val next = assertNotNull(h.repository.running.first())
            assertEquals(
                listOf(42, 42, 20),
                next.items.map { it.prepSeconds },
            )

            // A workout without a program changes only its own item.
            h.repository.cancel(next.id)
            db.workoutDao().start(
                WorkoutEntity(
                    id = "solo",
                    programId = null,
                    name = "Solo",
                    color = 0x1F3FD6,
                    startedAt = h.now.toEpochMilliseconds(),
                    offsetSeconds = 0,
                ),
                listOf(
                    WorkoutItemEntity(
                        id = "solo-item",
                        workoutId = "solo",
                        exerciseId = "e1",
                        position = 0,
                        prepSeconds = 5,
                    ),
                ),
            )
            h.repository.setPrep("solo-item", 7)
            assertEquals(7, db.workoutDao().item("solo-item")?.prepSeconds)
            assertEquals(listOf(42, 42, 20), db.programDao().itemsNow("p1").map { it.prepSeconds })
        } finally {
            db.close()
        }
    }

    @Test
    fun activityStartPauseAddAndSingleLog() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "yoga", restSeconds = 60, plannedMinutes = 30),
                    programItem("pi2", exerciseId = "plank", prepSeconds = 0, restSeconds = 60),
                ),
            )
            val h = Harness(db)
            val t0 = h.now
            h.repository.start("p1")
            var running = assertNotNull(h.repository.running.first())
            val activity = running.items[0]
            val other = running.items[1]
            assertEquals(ActivityTimer(), activity.activity)
            assertNull(activity.timer)

            h.repository.logSet(other.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            assertNotNull(h.repository.running.first()?.rest?.endsAt)
            h.repository.startActivity(activity.id)
            running = assertNotNull(h.repository.running.first())
            assertEquals(ActivityTimer(0, t0), running.items[0].activity)
            assertFalse(running.items[0].done)
            assertNull(running.rest.endsAt)

            // A second start while running changes nothing.
            h.now = t0 + 3.seconds
            h.repository.startActivity(activity.id)
            assertEquals(
                ActivityTimer(0, t0),
                assertNotNull(h.repository.running.first()).items[0].activity,
            )

            h.now = t0 + 10.seconds
            h.repository.pauseActivity(activity.id)
            running = assertNotNull(h.repository.running.first())
            assertEquals(ActivityTimer(10, null), running.items[0].activity)
            h.now = t0 + 20.seconds
            h.repository.pauseActivity(activity.id)
            assertEquals(
                ActivityTimer(10, null),
                assertNotNull(h.repository.running.first()).items[0].activity,
            )

            // Minutes can be added and removed without a running timer and never go below zero.
            h.repository.addActivityMinutes(activity.id, 5)
            running = assertNotNull(h.repository.running.first())
            assertEquals(ActivityTimer(310, null), running.items[0].activity)
            h.repository.addActivityMinutes(activity.id, -10)
            running = assertNotNull(h.repository.running.first())
            assertEquals(ActivityTimer(0, null), running.items[0].activity)
            h.repository.addActivityMinutes(activity.id, 100_000)
            running = assertNotNull(h.repository.running.first())
            assertEquals(SetValues.MAX_SECONDS, running.items[0].activity.accumulatedSeconds)

            // Reset the addition to zero for the log rules.
            h.repository.addActivityMinutes(activity.id, -100_000)
            assertEquals(
                0,
                assertNotNull(h.repository.running.first()).items[0].activity.accumulatedSeconds,
            )
            assertNull(h.repository.logActivity(activity.id))
            assertEquals(
                0,
                assertNotNull(h.repository.running.first()).items[0].activity.accumulatedSeconds,
            )
            assertTrue(db.workoutDao().setsNow(activity.id).isEmpty())

            // Logging needs at least one second and pauses the timer.
            val t1 = h.now
            h.repository.startActivity(activity.id)
            h.now = t1 + 15.seconds
            val first = assertNotNull(h.repository.logActivity(activity.id))
            running = assertNotNull(h.repository.running.first())
            assertEquals(WorkoutSet(first.id, SetValues(seconds = 15), warmUp = false), first)
            assertEquals(listOf(first.id), running.items[0].sets.map { it.id })
            assertEquals(SetValues(seconds = 15), running.items[0].sets.single().values)
            assertTrue(running.items[0].done)
            assertEquals(ActivityTimer(15, null), running.items[0].activity)
            assertEquals(1, db.workoutDao().setsNow(activity.id).size)

            // Logging again without a change updates the same set and keeps its id.
            h.now = t1 + 40.seconds
            val again = assertNotNull(h.repository.logActivity(activity.id))
            assertEquals(first.id, again.id)
            assertEquals(15, again.values.seconds)
            assertEquals(1, db.workoutDao().setsNow(activity.id).size)

            // Continuing keeps the accumulated time; logging again updates the same set.
            h.repository.startActivity(activity.id)
            running = assertNotNull(h.repository.running.first())
            assertFalse(running.items[0].done)
            assertEquals(15, running.items[0].activity.accumulatedSeconds)
            val t2 = h.now
            h.now = t2 + 20.seconds
            val continued = assertNotNull(h.repository.logActivity(activity.id))
            assertEquals(first.id, continued.id)
            assertEquals(35, continued.values.seconds)
            running = assertNotNull(h.repository.running.first())
            assertEquals(ActivityTimer(35, null), running.items[0].activity)
            assertTrue(running.items[0].done)
            assertEquals(1, db.workoutDao().setsNow(activity.id).size)

            // Logging an activity starts no rest and leaves a running rest of the workout alone.
            h.now = t2 + 30.seconds
            h.repository.startActivity(activity.id)
            h.repository.logSet(other.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            val restBefore = assertNotNull(h.repository.running.first()).rest
            assertNotNull(restBefore.endsAt)
            h.now = t2 + 40.seconds
            h.repository.logActivity(activity.id)
            assertEquals(restBefore, assertNotNull(h.repository.running.first()).rest)

            // Activity operations reject an item that has a set timer.
            h.repository.startTimer(other.id, goalSeconds = 60, meters = null, warmUp = false)
            assertFailsWith<IllegalArgumentException> { h.repository.startActivity(other.id) }
            assertFailsWith<IllegalArgumentException> { h.repository.pauseActivity(other.id) }
            assertFailsWith<IllegalArgumentException> {
                h.repository.addActivityMinutes(other.id, 5)
            }
            assertFailsWith<IllegalArgumentException> { h.repository.logActivity(other.id) }
            assertFailsWith<IllegalArgumentException> { h.repository.startActivity("missing") }
            assertFailsWith<IllegalArgumentException> { h.repository.pauseActivity("missing") }
            assertFailsWith<IllegalArgumentException> {
                h.repository.addActivityMinutes("missing", 5)
            }
            assertFailsWith<IllegalArgumentException> { h.repository.logActivity("missing") }
        } finally {
            db.close()
        }
    }

    @Test
    fun activityCanBeLoggedByAddingMinutesOnly() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", exerciseId = "yoga", plannedMinutes = 30)))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            h.repository.addActivityMinutes(item.id, 5)
            h.repository.addActivityMinutes(item.id, 5)
            var running = assertNotNull(h.repository.running.first())
            assertEquals(ActivityTimer(600, null), running.items.single().activity)
            assertNull(running.rest.endsAt)

            val logged = assertNotNull(h.repository.logActivity(item.id))
            assertEquals(SetValues(seconds = 600), logged.values)
            running = assertNotNull(h.repository.running.first())
            assertEquals(listOf(logged.id), running.items.single().sets.map { it.id })
            assertTrue(running.items.single().done)
            assertEquals(ActivityTimer(600, null), running.items.single().activity)
            assertNull(running.rest.endsAt)

            // Logging again is still one set with the same id.
            val again = assertNotNull(h.repository.logActivity(item.id))
            assertEquals(logged.id, again.id)
            assertEquals(1, db.workoutDao().setsNow(item.id).size)
        } finally {
            db.close()
        }
    }

    @Test
    fun activitySurvivesRestartAndLogsRealTime() = runTest {
        val path = "/tmp/bybb-t48-${Uuid.random()}.db"
        val t0 = Instant.parse("2026-03-10T10:00:00Z")
        val workoutId: String
        val itemId: String
        var first = openFile(path)
        try {
            seedProgram(first, items = listOf(programItem("pi1", exerciseId = "yoga", plannedMinutes = 30)))
            val h = Harness(first)
            h.now = t0
            workoutId = h.repository.start("p1")
            itemId = assertNotNull(h.repository.running.first()).items.single().id
            h.repository.startActivity(itemId)
            assertEquals(
                ActivityTimer(0, t0),
                assertNotNull(h.repository.running.first()).items.single().activity,
            )
        } finally {
            first.close()
        }

        val second = openFile(path)
        try {
            val h = Harness(second)
            h.now = t0 + 25.seconds
            val running = assertNotNull(h.repository.running.first())
            assertEquals(workoutId, running.id)
            assertEquals(ActivityTimer(0, t0), running.items.single().activity)
            val logged = assertNotNull(h.repository.logActivity(itemId))
            assertEquals(SetValues(seconds = 25), logged.values)
            val after = assertNotNull(h.repository.running.first())
            assertEquals(ActivityTimer(25, null), after.items.single().activity)
            assertEquals(listOf(logged.id), after.items.single().sets.map { it.id })
            assertTrue(after.items.single().done)
            assertNull(second.workoutDao().item(itemId)?.activityRunningSince)
        } finally {
            second.close()
        }
    }

    @Test
    fun finishLogsUnloggedContinuedAndChangedActivitiesBesideSetTimer() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("p1", exerciseId = "a", plannedMinutes = 30),
                    programItem("p2", exerciseId = "b", plannedMinutes = 30),
                    programItem("p3", exerciseId = "c", plannedMinutes = 30),
                    programItem("p4", exerciseId = "d", plannedMinutes = 30),
                    programItem("p5", exerciseId = "e", plannedMinutes = 30),
                    programItem("p6", exerciseId = "f", prepSeconds = 0, restSeconds = 60),
                    programItem("p7", exerciseId = "g", plannedMinutes = 30),
                ),
            )
            val h = Harness(db)
            val t0 = h.now
            val workoutId = h.repository.start("p1")
            val items = assertNotNull(h.repository.running.first()).items
            val a = items[0]
            val b = items[1]
            val c = items[2]
            val d = items[3]
            val e = items[4]
            val f = items[5]
            val g = items[6]

            h.now = t0
            listOf(a, b, c, d, e).forEach { h.repository.startActivity(it.id) }
            h.now = t0 + 5.seconds
            val loggedC = assertNotNull(h.repository.logActivity(c.id))
            val loggedD = assertNotNull(h.repository.logActivity(d.id))
            assertEquals(5, loggedC.values.seconds)
            assertEquals(5, loggedD.values.seconds)
            h.now = t0 + 6.seconds
            h.repository.startActivity(c.id)
            h.repository.startTimer(f.id, goalSeconds = 60, meters = null, warmUp = false)
            h.now = t0 + 12.seconds
            h.repository.pauseActivity(b.id)
            h.now = t0 + 15.seconds
            val loggedE = assertNotNull(h.repository.logActivity(e.id))
            assertEquals(15, loggedE.values.seconds)
            h.repository.addActivityMinutes(e.id, 5)
            h.now = t0 + 20.seconds
            h.repository.startActivity(g.id)

            h.repository.finish(workoutId)
            assertNull(h.repository.running.first())
            assertNotNull(db.workoutDao().byId(workoutId)?.finishedAt)

            suspend fun setsOf(item: WorkoutItem) = db.workoutDao().setsNow(item.id)
            suspend fun stored(item: WorkoutItem) =
                assertNotNull(db.workoutDao().item(item.id))

            // Running activity.
            val setA = setsOf(a).single()
            assertEquals(SetValues(seconds = 20), setA.toValues())
            assertTrue(stored(a).done)
            assertEquals(20, stored(a).activitySeconds)
            assertNull(stored(a).activityRunningSince)

            // Paused activity with unlogged time.
            assertEquals(SetValues(seconds = 12), setsOf(b).single().toValues())
            assertTrue(stored(b).done)
            assertEquals(12, stored(b).activitySeconds)
            assertNull(stored(b).activityRunningSince)

            // Continued activity: same set updated.
            val setC = setsOf(c).single()
            assertEquals(loggedC.id, setC.id)
            assertEquals(SetValues(seconds = 19), setC.toValues())
            assertTrue(stored(c).done)
            assertEquals(19, stored(c).activitySeconds)

            // Logged and unchanged: kept with its id.
            val setD = setsOf(d).single()
            assertEquals(loggedD.id, setD.id)
            assertEquals(SetValues(seconds = 5), setD.toValues())
            assertTrue(stored(d).done)
            assertEquals(5, stored(d).activitySeconds)

            // Changed after logging: same set updated.
            val setE = setsOf(e).single()
            assertEquals(loggedE.id, setE.id)
            assertEquals(SetValues(seconds = 315), setE.toValues())
            assertTrue(stored(e).done)
            assertEquals(315, stored(e).activitySeconds)

            // The set timer beside the activities still logs its real time.
            val setF = setsOf(f).single()
            assertEquals(SetValues(seconds = 14), setF.toValues())
            assertNull(stored(f).setTimerGoalSeconds)
            assertNull(stored(f).setTimerStartedAt)
            assertNull(stored(f).setTimerMeters)

            // Below one second: nothing logged, timer paused and done stays false.
            assertTrue(setsOf(g).isEmpty())
            assertFalse(stored(g).done)
            assertEquals(0, stored(g).activitySeconds)
            assertNull(stored(g).activityRunningSince)
        } finally {
            db.close()
        }
    }

    @Test
    fun finishWithShortActivityFailsAndFinishedWorkoutRejectsActivityWrites() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", exerciseId = "yoga")))
            val h = Harness(db)
            val t0 = h.now
            val workoutId = h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            h.repository.startActivity(item.id)
            h.now = t0 + 999.milliseconds
            assertFailsWith<IllegalArgumentException> { h.repository.finish(workoutId) }
            var running = assertNotNull(h.repository.running.first())
            assertEquals(ActivityTimer(0, t0), running.items.single().activity)
            assertTrue(db.workoutDao().setsNow(item.id).isEmpty())
            assertNull(db.workoutDao().byId(workoutId)?.finishedAt)

            h.now = t0 + 2.seconds
            h.repository.finish(workoutId)
            assertNull(h.repository.running.first())
            assertEquals(SetValues(seconds = 2), db.workoutDao().setsNow(item.id).single().toValues())
            assertFailsWith<IllegalArgumentException> { h.repository.startActivity(item.id) }
            assertFailsWith<IllegalArgumentException> { h.repository.pauseActivity(item.id) }
            assertFailsWith<IllegalArgumentException> {
                h.repository.addActivityMinutes(item.id, 5)
            }
            assertFailsWith<IllegalArgumentException> { h.repository.logActivity(item.id) }
        } finally {
            db.close()
        }
    }

    @Test
    fun changeItemsKeepsActivityTimeAndDropsItOnExerciseChange() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "e1", plannedMinutes = 30),
                    programItem("pi2", exerciseId = "e2", plannedMinutes = 30),
                    programItem("pi3", exerciseId = "e3", plannedMinutes = 30),
                ),
            )
            val h = Harness(db)
            val t0 = h.now
            val workoutId = h.repository.start("p1")
            var running = assertNotNull(h.repository.running.first())
            val (a, b, c) = running.items
            h.repository.addActivityMinutes(a.id, 3)
            h.now = t0 + 5.seconds
            h.repository.startActivity(b.id)
            h.repository.addActivityMinutes(b.id, 5)

            var seen: Map<String, ActivityTimer> = emptyMap()
            h.repository.changeItems(workoutId) { items ->
                seen = items.associate { it.id to it.activity }
                listOf(
                    items.first { it.id == a.id },
                    items.first { it.id == b.id }.copy(exerciseId = "e9"),
                    items.first { it.id == c.id }.copy(
                        id = "new-placeholder",
                        exerciseId = "e4",
                        activity = ActivityTimer(999),
                    ),
                )
            }
            assertEquals(ActivityTimer(180, null), seen[a.id])
            assertEquals(ActivityTimer(300, t0 + 5.seconds), seen[b.id])
            assertEquals(ActivityTimer(), seen[c.id])

            running = assertNotNull(h.repository.running.first())
            assertEquals(listOf("e1", "e9", "e4"), running.items.map { it.exerciseId })
            assertEquals(ActivityTimer(180, null), running.items[0].activity)
            assertEquals(ActivityTimer(), running.items[1].activity)
            assertEquals(ActivityTimer(), running.items[2].activity)
            assertNull(db.workoutDao().item(b.id)?.activityRunningSince)
            assertEquals(0, db.workoutDao().item(b.id)?.activitySeconds)
        } finally {
            db.close()
        }
    }

    @Test
    fun correctionAndDoneAreOneTransaction() = runTest {
        val db = open()
        try {
            seedProgram(db, items = listOf(programItem("pi1", exerciseId = "e1")))
            val h = Harness(db)
            h.repository.start("p1")
            val item = assertNotNull(h.repository.running.first()).items.single()
            val setId = h.repository.logSet(
                item.id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 60_000, reps = 8),
                warmUp = false,
            )

            assertFailsWith<IllegalArgumentException> {
                h.repository.correctSetAndDone(
                    setId,
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = 62_500, reps = 6),
                    warmUp = false,
                    itemId = "missing",
                )
            }
            var running = assertNotNull(h.repository.running.first())
            assertFalse(running.items.single().done)
            assertEquals(
                SetValues(weightGrams = 60_000, reps = 8),
                running.items.single().sets.single().values,
            )

            assertFailsWith<IllegalArgumentException> {
                h.repository.correctSetAndDone(
                    setId,
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = 62_500, reps = 6),
                    warmUp = true,
                    itemId = item.id,
                )
            }
            running = assertNotNull(h.repository.running.first())
            assertFalse(running.items.single().done)
            assertEquals(
                SetValues(weightGrams = 60_000, reps = 8),
                running.items.single().sets.single().values,
            )
            assertFalse(running.items.single().sets.single().warmUp)

            h.repository.correctSetAndDone(
                setId,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 62_500, reps = 6),
                warmUp = false,
                itemId = item.id,
            )
            running = assertNotNull(h.repository.running.first())
            assertTrue(running.items.single().done)
            assertEquals(
                SetValues(weightGrams = 62_500, reps = 6),
                running.items.single().sets.single().values,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun activitySetBackToZeroRemovesStoredSetAndLeavesExerciseNotDone() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "yoga", plannedMinutes = 30),
                    programItem("pi2", exerciseId = "e1"),
                ),
            )
            val h = Harness(db)
            h.repository.start("p1")
            var running = assertNotNull(h.repository.running.first())
            val activity = running.items.first { it.exerciseId == "yoga" }
            val other = running.items.first { it.exerciseId == "e1" }
            h.repository.addActivityMinutes(activity.id, 30)
            val logged = assertNotNull(h.repository.logActivity(activity.id))
            assertEquals(1800, logged.values.seconds)
            assertTrue(
                assertNotNull(h.repository.running.first())
                    .items.first { it.id == activity.id }.done,
            )

            h.repository.addActivityMinutes(activity.id, -30)
            running = assertNotNull(h.repository.running.first())
            val reset = running.items.first { it.id == activity.id }
            assertEquals(ActivityTimer(0, null), reset.activity)
            assertTrue(reset.sets.isEmpty())
            assertFalse(reset.done)
            assertTrue(db.workoutDao().setsNow(activity.id).isEmpty())

            h.repository.logSet(
                other.id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 60_000, reps = 8),
                warmUp = false,
            )
            h.repository.finish(running.id)
            assertTrue(db.workoutDao().setsNow(activity.id).isEmpty())
            assertFalse(assertNotNull(db.workoutDao().item(activity.id)).done)
        } finally {
            db.close()
        }
    }

    @Test
    fun finishWithZeroActivityTimerRemovesStoredActivitySet() = runTest {
        val db = open()
        try {
            seedProgram(
                db,
                items = listOf(
                    programItem("pi1", exerciseId = "yoga", plannedMinutes = 30),
                    programItem("pi2", exerciseId = "e1"),
                ),
            )
            val h = Harness(db)
            h.repository.start("p1")
            val running = assertNotNull(h.repository.running.first())
            val activity = running.items.first { it.exerciseId == "yoga" }
            val other = running.items.first { it.exerciseId == "e1" }
            h.repository.addActivityMinutes(activity.id, 30)
            assertNotNull(h.repository.logActivity(activity.id))
            h.repository.logSet(
                other.id,
                SetKind.WEIGHT_REPS,
                SetValues(weightGrams = 60_000, reps = 8),
                warmUp = false,
            )
            db.workoutDao().setItemActivityTimer(activity.id, seconds = 0, runningSince = null)

            h.repository.finish(running.id)

            assertTrue(db.workoutDao().setsNow(activity.id).isEmpty())
            val item = assertNotNull(db.workoutDao().item(activity.id))
            assertFalse(item.done)
            assertEquals(0, item.activitySeconds)
        } finally {
            db.close()
        }
    }
}
