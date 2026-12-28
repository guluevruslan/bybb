package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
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
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class FinishedWorkoutEditTest {
    private fun open(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private suspend fun seedProgram(
        db: BybbDatabase,
        id: String,
        exercises: List<String>,
        name: String = "Push",
    ) {
        val dao = db.programDao()
        dao.insert(ProgramEntity(id = id, name = name, color = 0x0B7A53, position = 0))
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
                    plannedMinutes = if (exerciseId == "yoga") 30 else null,
                )
            },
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

    private suspend fun Harness.startAndLog(
        programId: String,
        duration: kotlin.time.Duration,
        sets: List<Triple<String, Pair<SetKind, SetValues>, Boolean>>,
    ): Pair<String, Map<String, String>> {
        val started = now
        repository.start(programId)
        val running = assertNotNull(repository.running.first())
        val itemIds = running.items.associate { it.exerciseId to it.id }
        for ((exerciseId, kindAndValues, warmUp) in sets) {
            repository.logSet(
                itemIds.getValue(exerciseId),
                kindAndValues.first,
                kindAndValues.second,
                warmUp,
            )
        }
        now = started + duration
        repository.finish(running.id)
        return running.id to itemIds
    }

    private fun weight(grams: Int, reps: Int) = SetValues(weightGrams = grams, reps = reps)

    @Test
    fun finishedFunctionsRejectRunningAndUnknownTargets() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row", "pullup", "yoga"))
            val h = Harness(db)
            h.now = Instant.parse("2026-12-24T18:00:00Z")
            h.repository.start("p1")
            val running = assertNotNull(h.repository.running.first())
            val row = running.items.first { it.exerciseId == "row" }
            val yoga = running.items.first { it.exerciseId == "yoga" }
            val setId = h.repository.logSet(
                row.id,
                SetKind.WEIGHT_REPS,
                weight(50_000, 5),
                false,
            )
            val before = db.workoutDao().byId(running.id)
            val itemsBefore = db.workoutDao().itemsNow(running.id)
            val setsBefore = db.workoutDao().setsNow(row.id)

            val calls: List<suspend () -> Unit> = listOf(
                { h.repository.deleteFinished(running.id) },
                { h.repository.deleteFinished("missing") },
                { h.repository.setFinishedMinutes(running.id, 20) },
                { h.repository.setFinishedMinutes("missing", 20) },
                {
                    h.repository.addFinishedSet(
                        row.id,
                        SetKind.WEIGHT_REPS,
                        weight(60_000, 5),
                        false,
                    )
                },
                {
                    h.repository.addFinishedSet(
                        "missing",
                        SetKind.WEIGHT_REPS,
                        weight(60_000, 5),
                        false,
                    )
                },
                { h.repository.correctFinishedSet(setId, SetKind.WEIGHT_REPS, weight(60_000, 5), false) },
                { h.repository.correctFinishedSet("missing", SetKind.WEIGHT_REPS, weight(60_000, 5), false) },
                { h.repository.setFinishedActivity(yoga.id, 60) },
                { h.repository.setFinishedActivity("missing", 60) },
                { h.repository.deleteFinishedSet(setId) },
                { h.repository.deleteFinishedSet("missing") },
                { h.repository.addFinishedItem(running.id, "pullup") },
                { h.repository.addFinishedItem("missing", "pullup") },
            )
            for (call in calls) {
                assertFailsWith<IllegalArgumentException> { call() }
            }

            assertEquals(before, db.workoutDao().byId(running.id))
            assertEquals(itemsBefore, db.workoutDao().itemsNow(running.id))
            assertEquals(setsBefore, db.workoutDao().setsNow(row.id))
            assertEquals(
                listOf(setId),
                assertNotNull(h.repository.running.first()).items
                    .first { it.exerciseId == "row" }.sets.map { it.id },
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun setFinishedMinutesChangesOnlyTheEndAndEqualMinutesWriteNothing() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row"))
            val h = Harness(db)
            h.now = Instant.parse("2026-12-24T18:00:00Z")
            val (workoutId, _) = h.startAndLog(
                "p1",
                10.minutes + 4.seconds,
                listOf(Triple("row", SetKind.WEIGHT_REPS to weight(50_000, 5), false)),
            )
            val exactEnd = Instant.parse("2026-12-24T18:10:04Z")
            val original = assertNotNull(h.repository.finishedWorkout(workoutId).first())
            assertEquals(10, original.minutes)
            assertEquals(exactEnd, original.finishedAt)

            // Equal rounded minutes keep the exact end.
            h.repository.setFinishedMinutes(workoutId, 10)
            val kept = assertNotNull(h.repository.finishedWorkout(workoutId).first())
            assertEquals(exactEnd, kept.finishedAt)
            assertEquals(Instant.parse("2026-12-24T18:00:00Z"), kept.startedAt)

            // Changed minutes move the end from the unchanged start.
            h.repository.setFinishedMinutes(workoutId, 25)
            val changed = assertNotNull(h.repository.finishedWorkout(workoutId).first())
            assertEquals(Instant.parse("2026-12-24T18:00:00Z"), changed.startedAt)
            assertEquals(Instant.parse("2026-12-24T18:25:00Z"), changed.finishedAt)
            assertEquals(25, changed.minutes)
            assertEquals(listOf(workoutId), h.repository.history.first().map { it.id })

            h.repository.setFinishedMinutes(workoutId, 1)
            assertEquals(
                Instant.parse("2026-12-24T18:01:00Z"),
                assertNotNull(db.workoutDao().byId(workoutId)).let {
                    Instant.fromEpochMilliseconds(assertNotNull(it.finishedAt))
                },
            )

            for (bad in listOf(0, -1, 1001)) {
                assertFailsWith<IllegalArgumentException> {
                    h.repository.setFinishedMinutes(workoutId, bad)
                }
            }
            val afterBad = assertNotNull(h.repository.finishedWorkout(workoutId).first())
            assertEquals(Instant.parse("2026-12-24T18:01:00Z"), afterBad.finishedAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun addFinishedSetAppendsAtWorkoutEndAndCorrectKeepsPositionAndLoggedAt() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row", "pullup"))
            val h = Harness(db)
            h.now = Instant.parse("2026-12-24T18:00:00Z")
            val (workoutId, itemIds) = h.startAndLog(
                "p1",
                12.minutes,
                listOf(
                    Triple("row", SetKind.WEIGHT_REPS to weight(50_000, 5), false),
                    Triple("row", SetKind.WEIGHT_REPS to weight(55_000, 5), true),
                ),
            )
            val finishedAt = Instant.parse("2026-12-24T18:12:00Z")
            h.now = Instant.parse("2026-12-25T12:00:00Z")
            val rowItemId = itemIds.getValue("row")
            val pullupItemId = itemIds.getValue("pullup")
            val rowSetsBefore = db.workoutDao().setsNow(rowItemId)

            // The pull-up item has no sets yet.
            assertEquals(emptyList(), db.workoutDao().setsNow(pullupItemId))
            val pullupSetId = h.repository.addFinishedSet(
                pullupItemId,
                SetKind.REPS,
                SetValues(reps = 12),
                false,
            )
            val pullupSet = assertNotNull(db.workoutDao().set(pullupSetId))
            assertEquals(0, pullupSet.position)
            assertEquals(finishedAt.toEpochMilliseconds(), pullupSet.loggedAt)
            assertEquals(12, pullupSet.reps)

            // A new set on the row item follows the last one and is logged at the workout end.
            val addedId = h.repository.addFinishedSet(
                rowItemId,
                SetKind.WEIGHT_REPS,
                weight(60_000, 5),
                false,
            )
            val rowAfter = db.workoutDao().setsNow(rowItemId)
            assertEquals(listOf(0, 1, 2), rowAfter.map { it.position })
            assertEquals(finishedAt.toEpochMilliseconds(), rowAfter.last().loggedAt)
            assertEquals(60_000, rowAfter.last().weightGrams)
            assertEquals(5, rowAfter.last().reps)

            val finished = assertNotNull(h.repository.finishedWorkout(workoutId).first())
            assertEquals(
                emptyList(),
                finished.items.first { it.exerciseId == "row" }
                    .sets.drop(rowSetsBefore.size)
                    .filterNot { it.id == addedId },
            )
            assertEquals(
                listOf(pullupSetId),
                finished.items.first { it.exerciseId == "pullup" }.sets.map { it.id },
            )
            assertTrue(finished.items.first { it.exerciseId == "row" }.sets.any { it.id == addedId })

            // Correcting keeps the position and logged_at of the set.
            h.now = Instant.parse("2026-12-26T08:00:00Z")
            val original = assertNotNull(db.workoutDao().set(addedId))
            h.repository.correctFinishedSet(
                addedId,
                SetKind.WEIGHT_REPS,
                weight(70_000, 8),
                true,
            )
            val corrected = assertNotNull(db.workoutDao().set(addedId))
            assertEquals(original.position, corrected.position)
            assertEquals(original.loggedAt, corrected.loggedAt)
            assertEquals(70_000, corrected.weightGrams)
            assertEquals(8, corrected.reps)
            assertTrue(corrected.warmUp)
            val afterCorrection = assertNotNull(h.repository.finishedWorkout(workoutId).first())
            val correctedSet = afterCorrection.items.first { it.exerciseId == "row" }
                .sets.first { it.id == addedId }
            assertEquals(SetValues(weightGrams = 70_000, reps = 8), correctedSet.values)
            assertTrue(correctedSet.warmUp)

            // Invalid values are rejected on both calls.
            assertFailsWith<IllegalArgumentException> {
                h.repository.addFinishedSet(
                    rowItemId,
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = 50_000, reps = 0),
                    false,
                )
            }
            assertFailsWith<IllegalArgumentException> {
                h.repository.correctFinishedSet(
                    addedId,
                    SetKind.WEIGHT_REPS,
                    SetValues(weightGrams = null, reps = 5),
                    false,
                )
            }

            // The running workout is never touched by any of this.
            h.now = Instant.parse("2026-12-27T10:00:00Z")
            h.repository.start("p1")
            val running = assertNotNull(h.repository.running.first())
            val runningItem = running.items.first { it.exerciseId == "pullup" }
            val runningBefore = running.items.map { it.copy(last = null) }
            h.repository.correctFinishedSet(addedId, SetKind.WEIGHT_REPS, weight(80_000, 5), false)
            h.repository.deleteFinishedSet(addedId)
            h.repository.addFinishedSet(pullupItemId, SetKind.REPS, SetValues(reps = 15), false)
            h.repository.setFinishedActivity(pullupItemId, 100)
            h.repository.setFinishedMinutes(workoutId, 30)
            val runningAfter = assertNotNull(h.repository.running.first())
            assertEquals(runningBefore, runningAfter.items.map { it.copy(last = null) })
            assertEquals(runningItem.id, runningAfter.items.first { it.exerciseId == "pullup" }.id)
            assertEquals(running.rest, runningAfter.rest)
            assertNull(db.workoutDao().byId(running.id)?.finishedAt)
        } finally {
            db.close()
        }
    }

    @Test
    fun setFinishedActivityCreatesOrReplacesTheSingleSet() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row", "yoga"))
            val h = Harness(db)
            h.now = Instant.parse("2026-12-24T18:00:00Z")
            // Only the row item gets a set, so the yoga item is finished without sets.
            val (workoutId, itemIds) = h.startAndLog(
                "p1",
                30.minutes,
                listOf(Triple("row", SetKind.WEIGHT_REPS to weight(50_000, 5), false)),
            )
            val finishedAt = Instant.parse("2026-12-24T18:30:00Z")
            val yogaItemId = itemIds.getValue("yoga")

            h.repository.setFinishedActivity(yogaItemId, 120)
            val created = db.workoutDao().setsNow(yogaItemId).single()
            assertEquals(0, created.position)
            assertEquals(120, created.seconds)
            assertEquals(finishedAt.toEpochMilliseconds(), created.loggedAt)
            assertNull(created.weightGrams)
            assertNull(created.reps)
            assertNull(created.meters)
            assertFalse(created.warmUp)

            h.now = Instant.parse("2026-12-25T09:00:00Z")
            h.repository.setFinishedActivity(yogaItemId, 600)
            val replaced = db.workoutDao().setsNow(yogaItemId).single()
            assertEquals(created.id, replaced.id)
            assertEquals(0, replaced.position)
            assertEquals(600, replaced.seconds)
            assertEquals(finishedAt.toEpochMilliseconds(), replaced.loggedAt)
            val finished = assertNotNull(h.repository.finishedWorkout(workoutId).first())
            assertEquals(
                600,
                finished.items.first { it.exerciseId == "yoga" }.sets.single().values.seconds,
            )

            for (bad in listOf(0, -5, SetValues.MAX_SECONDS + 1)) {
                assertFailsWith<IllegalArgumentException> {
                    h.repository.setFinishedActivity(yogaItemId, bad)
                }
            }
            assertEquals(600, db.workoutDao().setsNow(yogaItemId).single().seconds)
        } finally {
            db.close()
        }
    }

    @Test
    fun deleteFinishedSetKeepsTheLastSetAndRemovesEmptyItems() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row", "pullup", "plank"))
            val h = Harness(db)
            h.now = Instant.parse("2026-12-24T18:00:00Z")
            val (workoutId, itemIds) = h.startAndLog(
                "p1",
                20.minutes,
                listOf(
                    Triple("row", SetKind.WEIGHT_REPS to weight(50_000, 5), false),
                    Triple("row", SetKind.WEIGHT_REPS to weight(55_000, 5), false),
                    Triple("pullup", SetKind.REPS to SetValues(reps = 10), false),
                    Triple("plank", SetKind.TIME to SetValues(seconds = 80), false),
                ),
            )
            val rowItemId = itemIds.getValue("row")
            val pullupItemId = itemIds.getValue("pullup")
            val plankItemId = itemIds.getValue("plank")
            val rowSets = db.workoutDao().setsNow(rowItemId)
            val pullupSet = db.workoutDao().setsNow(pullupItemId).single()
            val plankSet = db.workoutDao().setsNow(plankItemId).single()

            // A middle set is deleted; the rest stay.
            assertTrue(h.repository.deleteFinishedSet(rowSets.first().id))
            assertEquals(listOf(rowSets.last().id), db.workoutDao().setsNow(rowItemId).map { it.id })
            assertNull(db.workoutDao().set(rowSets.first().id))

            // Deleting the only set of an item removes the item and renumbers the rest.
            assertTrue(h.repository.deleteFinishedSet(pullupSet.id))
            assertNull(db.workoutDao().item(pullupItemId))
            assertEquals(emptyList(), db.workoutDao().setsNow(pullupItemId))
            assertEquals(listOf(rowItemId, plankItemId), db.workoutDao().itemsNow(workoutId).map { it.id })
            assertEquals(listOf(0, 1), db.workoutDao().itemsNow(workoutId).map { it.position })
            val afterPullup = assertNotNull(h.repository.finishedWorkout(workoutId).first())
            assertEquals(listOf("row", "plank"), afterPullup.items.map { it.exerciseId })

            // The last set of the plank item is deleted while the row item still has a set.
            assertTrue(h.repository.deleteFinishedSet(plankSet.id))
            assertNull(db.workoutDao().item(plankItemId))
            assertEquals(
                listOf("row"),
                assertNotNull(h.repository.finishedWorkout(workoutId).first()).items.map { it.exerciseId },
            )

            // The last set of the whole workout is kept and false is returned.
            val lastSet = db.workoutDao().setsNow(rowItemId).single()
            assertFalse(h.repository.deleteFinishedSet(lastSet.id))
            assertEquals(listOf(lastSet.id), db.workoutDao().setsNow(rowItemId).map { it.id })
            assertEquals(1, db.workoutDao().workoutSetCount(workoutId))

            // A workout whose only set belongs to its last item keeps both the set and the item.
            val secondProgram = "p2"
            seedProgram(db, secondProgram, listOf("row", "pullup"))
            h.now = Instant.parse("2026-12-24T20:00:00Z")
            val (secondId, secondItems) = h.startAndLog(
                secondProgram,
                10.minutes,
                listOf(Triple("pullup", SetKind.REPS to SetValues(reps = 8), false)),
            )
            val onlySet = db.workoutDao().setsNow(secondItems.getValue("pullup")).single()
            assertFalse(h.repository.deleteFinishedSet(onlySet.id))
            assertEquals(listOf("row", "pullup"), db.workoutDao().itemsNow(secondId).map { it.exerciseId })
            assertEquals(
                onlySet.id,
                db.workoutDao().setsNow(secondItems.getValue("pullup")).single().id,
            )
        } finally {
            db.close()
        }
    }

    @Test
    fun deleteFinishedRemovesWorkoutItemsAndSetsOnly() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row"))
            val h = Harness(db)
            h.now = Instant.parse("2026-12-24T18:00:00Z")
            val (workoutId, itemIds) = h.startAndLog(
                "p1",
                15.minutes,
                listOf(Triple("row", SetKind.WEIGHT_REPS to weight(50_000, 5), false)),
            )
            h.repository.setExerciseNote("row", "Elbows close")
            val rowItemId = itemIds.getValue("row")
            val setIds = db.workoutDao().setsNow(rowItemId).map { it.id }

            h.repository.deleteFinished(workoutId)

            assertNull(h.repository.finishedWorkout(workoutId).first())
            assertTrue(h.repository.history.first().isEmpty())
            assertNull(db.workoutDao().byId(workoutId))
            assertNull(db.workoutDao().item(rowItemId))
            assertTrue(setIds.all { db.workoutDao().set(it) == null })
            assertEquals(0, db.workoutDao().workoutSetCount(workoutId))
            // The program and the exercise note stay.
            assertNotNull(db.programDao().byId("p1"))
            assertEquals(
                "Elbows close",
                db.exerciseDao().allNotes().first().single().note,
            )

            // The deleted workout is gone for bestBefore as well.
            h.now = Instant.parse("2026-12-25T10:00:00Z")
            h.repository.start("p1")
            val later = assertNotNull(h.repository.running.first())
            assertTrue(h.repository.bestBefore(later.id).first().isEmpty())
            assertNull(later.items.single().last)
        } finally {
            db.close()
        }
    }

    @Test
    fun addFinishedItemAppendsWithoutSettingsAndReusesExisting() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row", "plank"))
            val h = Harness(db)
            h.now = Instant.parse("2026-12-24T18:00:00Z")
            val (workoutId, itemIds) = h.startAndLog(
                "p1",
                10.minutes,
                listOf(Triple("row", SetKind.WEIGHT_REPS to weight(50_000, 5), false)),
            )
            val pullupId = h.repository.addFinishedItem(workoutId, "pullup")
            val added = assertNotNull(db.workoutDao().item(pullupId))
            assertEquals(workoutId, added.workoutId)
            assertEquals("pullup", added.exerciseId)
            assertEquals(2, added.position)
            assertNull(added.restSeconds)
            assertNull(added.weightStepGrams)
            assertNull(added.prepSeconds)
            assertNull(added.plannedMinutes)
            assertEquals(emptyList(), db.workoutDao().setsNow(pullupId))

            // Adding the same exercise again returns the same item.
            assertEquals(pullupId, h.repository.addFinishedItem(workoutId, "pullup"))
            // An exercise already present keeps its item.
            assertEquals(itemIds.getValue("row"), h.repository.addFinishedItem(workoutId, "row"))
            assertEquals(
                listOf("row", "plank", "pullup"),
                assertNotNull(h.repository.finishedWorkout(workoutId).first()).items.map { it.exerciseId },
            )
            assertEquals(3, db.workoutDao().itemsNow(workoutId).size)

            // Another new exercise goes to the very end.
            val runId = h.repository.addFinishedItem(workoutId, "run")
            assertEquals(3, assertNotNull(db.workoutDao().item(runId)).position)
        } finally {
            db.close()
        }
    }

    @Test
    fun recordsAndLastResultFollowCorrectionsAndDeletions() = runTest {
        val db = open()
        try {
            seedProgram(db, "p1", listOf("row"))
            val h = Harness(db)
            h.offset = UtcOffset(seconds = 0)
            val t0 = Instant.parse("2026-12-20T10:00:00Z")

            h.now = t0
            val (firstId, firstItems) = h.startAndLog(
                "p1",
                30.minutes,
                listOf(Triple("row", SetKind.WEIGHT_REPS to weight(100_000, 5), false)),
            )
            h.now = t0 + 2.hours
            val (secondId, secondItems) = h.startAndLog(
                "p1",
                30.minutes,
                listOf(
                    Triple("row", SetKind.WEIGHT_REPS to weight(80_000, 5), false),
                    Triple("row", SetKind.WEIGHT_REPS to weight(85_000, 5), false),
                ),
            )
            val secondSets = db.workoutDao().setsNow(secondItems.getValue("row"))
            assertEquals(2, secondSets.size)

            h.now = t0 + 4.hours
            h.repository.start("p1")
            val running = assertNotNull(h.repository.running.first())
            val runningId = running.id
            val runningRowId = running.items.single().id
            h.repository.logSet(runningRowId, SetKind.WEIGHT_REPS, weight(90_000, 5), false)

            suspend fun runningRow() = assertNotNull(h.repository.running.first()).items.single()

            // Initially the second workout is the last result and the second set is the record.
            assertEquals(listOf(80_000, 85_000), runningRow().last?.sets?.map { it.values.weightGrams })
            assertEquals(100_000, h.repository.bestBefore(runningId).first()["row"])
            assertEquals(100_000, h.repository.bestBefore(secondId).first()["row"])

            // Correcting a set of the second workout changes the record and the last result.
            h.repository.correctFinishedSet(
                secondSets.last().id,
                SetKind.WEIGHT_REPS,
                weight(120_000, 5),
                false,
            )
            assertEquals(
                listOf(80_000, 120_000),
                assertNotNull(h.repository.finishedWorkout(secondId).first())
                    .items.single().sets.map { it.values.weightGrams },
            )
            assertEquals(listOf(80_000, 120_000), runningRow().last?.sets?.map { it.values.weightGrams })
            assertEquals(120_000, h.repository.bestBefore(runningId).first()["row"])
            assertEquals(100_000, h.repository.bestBefore(secondId).first()["row"])

            // Deleting the corrected set drops the record back below the first workout.
            assertTrue(h.repository.deleteFinishedSet(secondSets.last().id))
            assertEquals(listOf(80_000), runningRow().last?.sets?.map { it.values.weightGrams })
            assertEquals(100_000, h.repository.bestBefore(runningId).first()["row"])

            // Deleting the second workout makes the first one the last result and the record.
            h.repository.deleteFinished(secondId)
            assertNull(h.repository.finishedWorkout(secondId).first())
            assertEquals(listOf(firstId), h.repository.history.first().map { it.id })
            assertEquals(100_000, runningRow().last?.sets?.single()?.values?.weightGrams)
            assertEquals(100_000, h.repository.bestBefore(runningId).first()["row"])

            // Adding a set to the first workout raises the record and the last result.
            h.repository.addFinishedSet(
                firstItems.getValue("row"),
                SetKind.WEIGHT_REPS,
                weight(130_000, 3),
                false,
            )
            assertEquals(130_000, h.repository.bestBefore(runningId).first()["row"])
            assertEquals(
                listOf(100_000, 130_000),
                runningRow().last?.sets?.map { it.values.weightGrams },
            )
            val firstSets = assertNotNull(h.repository.finishedWorkout(firstId).first())
                .items.single().sets
            assertEquals(
                listOf(weight(100_000, 5), weight(130_000, 3)),
                firstSets.map { it.values },
            )

            // The running workout itself is untouched.
            val storedRunning = assertNotNull(db.workoutDao().byId(runningId))
            assertNull(storedRunning.finishedAt)
            assertEquals(
                listOf(90_000),
                db.workoutDao().setsNow(runningRowId).map { it.weightGrams },
            )
        } finally {
            db.close()
        }
    }
}
