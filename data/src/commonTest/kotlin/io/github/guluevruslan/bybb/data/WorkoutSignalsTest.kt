package io.github.guluevruslan.bybb.data

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.core.workout.SetTimer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class WorkoutSignalsTest {
    private val t0 = Instant.parse("2026-12-24T18:00:00Z")

    private fun set(id: String, warmUp: Boolean = false, weight: Int = 60_000, reps: Int = 8) =
        WorkoutSet(
            id = id,
            values = SetValues(weightGrams = weight, reps = reps),
            warmUp = warmUp,
        )

    private fun item(
        id: String,
        sets: List<WorkoutSet> = emptyList(),
        last: LastResult? = null,
        done: Boolean = false,
        timer: SetTimer? = null,
        plannedMinutes: Int? = null,
        activity: ActivityTimer = ActivityTimer(),
    ) = WorkoutItem(
        id = id,
        exerciseId = "e-$id",
        restSeconds = 60,
        weightStepGrams = 2500,
        prepSeconds = 5,
        plannedMinutes = plannedMinutes,
        done = done,
        sets = sets,
        last = last,
        timer = timer,
        activity = activity,
    )

    private fun workout(
        items: List<WorkoutItem>,
        rest: RestTimer = RestTimer(),
        lastLoggedItemId: String? = null,
    ) = Workout(
        id = "w1",
        programId = "p1",
        name = "Push",
        color = ProgramColor.MAIN.first(),
        startedAt = t0,
        note = "",
        rest = rest,
        items = items,
        lastLoggedItemId = lastLoggedItemId,
    )

    @Test
    fun restSignalIsKeptAtNowAndDroppedAfterEnd() {
        val rest = RestTimer(t0 + 60.seconds)
        val w = workout(listOf(item("a")), rest = rest, lastLoggedItemId = "a")

        assertEquals(
            listOf(WorkoutSignal(SignalKind.REST_END, "a", t0 + 60.seconds)),
            w.signals(t0 + 60.seconds),
        )
        assertTrue(w.signals(t0 + 60.seconds + 1.seconds).isEmpty())
        assertEquals(
            listOf(WorkoutSignal(SignalKind.REST_END, "a", t0 + 60.seconds)),
            w.signals(t0),
        )
        assertTrue(workout(listOf(item("a"))).signals(t0).isEmpty())
        // A rest that is still running is signalled even when its item is done.
        val done = workout(listOf(item("a", done = true)), rest = rest, lastLoggedItemId = "a")
        assertEquals(
            listOf(WorkoutSignal(SignalKind.REST_END, "a", t0 + 60.seconds)),
            done.signals(t0),
        )
    }

    @Test
    fun timersSignalsIncludePreparationAndSkipDoneItems() {
        val preparing = SetTimer(goalSeconds = 60, meters = null, warmUp = true, countsFrom = t0 + 5.seconds)
        val running = SetTimer(goalSeconds = 30, meters = 400, warmUp = false, countsFrom = t0)
        val w = workout(
            listOf(
                item("prep", timer = preparing),
                item("run", timer = running),
                item("done", done = true, timer = SetTimer(60, null, false, t0)),
            ),
        )

        assertEquals(
            listOf(
                WorkoutSignal(SignalKind.TIMER_GOAL, "run", t0 + 30.seconds),
                WorkoutSignal(SignalKind.TIMER_GOAL, "prep", t0 + 65.seconds),
            ),
            w.signals(t0),
        )
        // A timer at exactly its goal is still included.
        assertEquals(
            listOf(
                WorkoutSignal(SignalKind.TIMER_GOAL, "run", t0 + 30.seconds),
                WorkoutSignal(SignalKind.TIMER_GOAL, "prep", t0 + 65.seconds),
            ),
            w.signals(t0 + 30.seconds),
        )
        assertTrue(w.signals(t0 + 30.seconds + 1.seconds).none { it.itemId == "run" })
        assertTrue(w.signals(t0 + 65.seconds).single().itemId == "prep")
        assertTrue(w.signals(t0 + 65.seconds + 1.seconds).isEmpty())
    }

    @Test
    fun activitySignalOnlyForRunningUnfinishedWithPlan() {
        val running = ActivityTimer(runningSince = t0)
        val w = workout(
            listOf(
                item("running", plannedMinutes = 30, activity = running),
                item("paused", plannedMinutes = 30, activity = ActivityTimer(600)),
                item("noPlan", activity = running),
                item("done", done = true, plannedMinutes = 30, activity = running),
                item("continued", plannedMinutes = 30, activity = ActivityTimer(600, t0)),
            ),
        )
        assertEquals(
            listOf(
                WorkoutSignal(SignalKind.ACTIVITY_PLAN, "continued", t0 + 1200.seconds),
                WorkoutSignal(SignalKind.ACTIVITY_PLAN, "running", t0 + 1800.seconds),
            ),
            w.signals(t0),
        )
        // At the plan instant it is still a signal.
        assertEquals(
            listOf(WorkoutSignal(SignalKind.ACTIVITY_PLAN, "running", t0 + 1800.seconds)),
            w.signals(t0 + 1800.seconds),
        )
        assertTrue(w.signals(t0 + 1800.seconds + 1.seconds).isEmpty())
        // Accumulated time moves the plan instant earlier.
        assertEquals(
            listOf(WorkoutSignal(SignalKind.ACTIVITY_PLAN, "continued", t0 + 1200.seconds)),
            w.signals(t0).filter { it.itemId == "continued" },
        )
    }

    @Test
    fun signalsAreOrderedByInstantThenKind() {
        val sameAt = t0 + 30.seconds
        val w = workout(
            items = listOf(
                item(
                    "activity",
                    plannedMinutes = 1,
                    activity = ActivityTimer(30, t0),
                    timer = SetTimer(30, null, false, t0),
                ),
                item("timer", timer = SetTimer(30, null, false, t0)),
            ),
            rest = RestTimer(sameAt),
            lastLoggedItemId = "activity",
        )
        assertEquals(
            listOf(
                WorkoutSignal(SignalKind.REST_END, "activity", sameAt),
                WorkoutSignal(SignalKind.TIMER_GOAL, "activity", sameAt),
                WorkoutSignal(SignalKind.TIMER_GOAL, "timer", sameAt),
                WorkoutSignal(SignalKind.ACTIVITY_PLAN, "activity", sameAt),
            ),
            w.signals(t0),
        )
    }

    @Test
    fun nextSetCountsOnlyWorkingSetsAndPreparesValues() {
        val last = LastResult(
            date = kotlinx.datetime.LocalDate(2026, 12, 21),
            sets = listOf(
                set("l1", weight = 70_000, reps = 9),
                set("l2", weight = 75_000, reps = 6),
            ),
        )
        val today = listOf(
            set("s1", warmUp = true, weight = 50_000, reps = 10),
            set("s2", weight = 65_000, reps = 8),
        )
        val w = workout(
            listOf(
                item("row", sets = today, last = last),
                item("empty"),
            ),
        )

        val next = assertNotNull(w.nextSet("row", SetKind.WEIGHT_REPS))
        assertEquals("row", next.item.id)
        assertEquals(2, next.number)
        // Weight prefers today's last working set; reps prefer set 2 of last time.
        assertEquals(SetValues(weightGrams = 65_000, reps = 6), next.values)
        assertEquals(SetValues(weightGrams = 65_000, reps = 6), next.item.preparedSetValues(SetKind.WEIGHT_REPS))

        val warmOnly = assertNotNull(
            workout(listOf(item("row", sets = listOf(set("w", warmUp = true, weight = 40_000, reps = 12)))))
                .nextSet("row", SetKind.WEIGHT_REPS),
        )
        assertEquals(1, warmOnly.number)
        assertEquals(SetValues(weightGrams = 40_000, reps = 12), warmOnly.values)

        val empty = assertNotNull(w.nextSet("empty", SetKind.TIME))
        assertEquals(1, empty.number)
        assertEquals(SetValues(seconds = 60), empty.values)
        assertNull(w.nextSet("missing", SetKind.WEIGHT_REPS))
    }

    private fun openDb(): BybbDatabase =
        Room.inMemoryDatabaseBuilder<BybbDatabase>()
            .setDriver(BundledSQLiteDriver())
            .build()

    private fun openFile(path: String): BybbDatabase =
        Room.databaseBuilder<BybbDatabase>(name = path)
            .setDriver(BundledSQLiteDriver())
            .build()

    @Test
    fun lastLoggedItemTracksGreatestLoggedAtAndTieByPosition() = runTest {
        val db = openDb()
        try {
            val dao = db.programDao()
            dao.insert(ProgramEntity(id = "p1", name = "Push", color = 1, position = 0))
            dao.insertItems(
                listOf(
                    ProgramItemEntity(id = "pi1", programId = "p1", exerciseId = "e1", position = 0),
                    ProgramItemEntity(id = "pi2", programId = "p1", exerciseId = "e2", position = 1),
                ),
            )
            var now = t0
            var counter = 0
            val repo = WorkoutRepository(
                database = db,
                now = { now },
                offset = { kotlinx.datetime.UtcOffset(0) },
                newId = { "id-${counter++}" },
            )
            repo.start("p1")
            val running = assertNotNull(repo.running.first())
            assertNull(running.lastLoggedItemId)
            val (a, b) = running.items

            val setA1 = repo.logSet(a.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            assertEquals(a.id, repo.running.first()?.lastLoggedItemId)

            now = t0 + 10.seconds
            val setB = repo.logSet(b.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            assertEquals(b.id, repo.running.first()?.lastLoggedItemId)

            now = t0 + 20.seconds
            val setA2 = repo.logSet(a.id, SetKind.REPS, SetValues(reps = 7), warmUp = false)
            assertEquals(a.id, repo.running.first()?.lastLoggedItemId)

            // Deleting the latest set falls back to the set of the other item.
            repo.deleteSet(setA2)
            assertEquals(b.id, repo.running.first()?.lastLoggedItemId)

            // A tie on logged_at goes to the later item position.
            db.workoutDao().updateSet(
                assertNotNull(db.workoutDao().set(setA1)).copy(loggedAt = (t0 + 10.seconds).toEpochMilliseconds()),
            )
            assertEquals(b.id, repo.running.first()?.lastLoggedItemId)

            repo.deleteSet(setB)
            assertEquals(a.id, repo.running.first()?.lastLoggedItemId)
            repo.deleteSet(setA1)
            assertNull(repo.running.first()?.lastLoggedItemId)
        } finally {
            db.close()
        }
    }

    @Test
    fun lastLoggedItemIgnoresActivitySets() = runTest {
        val db = openDb()
        try {
            val dao = db.programDao()
            dao.insert(ProgramEntity(id = "p1", name = "Push", color = 1, position = 0))
            dao.insertItems(
                listOf(
                    ProgramItemEntity(id = "pi1", programId = "p1", exerciseId = "e1", position = 0),
                    ProgramItemEntity(
                        id = "pi2",
                        programId = "p1",
                        exerciseId = "yoga",
                        position = 1,
                        plannedMinutes = 30,
                    ),
                ),
            )
            var now = t0
            var counter = 0
            val repo = WorkoutRepository(
                database = db,
                now = { now },
                offset = { kotlinx.datetime.UtcOffset(0) },
                newId = { "id-${counter++}" },
            )
            repo.start("p1")
            val (exercise, activity) = assertNotNull(repo.running.first()).items

            repo.logSet(exercise.id, SetKind.REPS, SetValues(reps = 5), warmUp = false)
            assertEquals(exercise.id, repo.running.first()?.lastLoggedItemId)

            now = t0 + 10.seconds
            repo.logSet(activity.id, SetKind.REPS, SetValues(reps = 6), warmUp = false)
            assertEquals(exercise.id, repo.running.first()?.lastLoggedItemId)
        } finally {
            db.close()
        }
    }

    @Test
    fun notificationsAskedSurvivesReopenedDatabase() = runTest {
        val path = "/tmp/bybb-t49-${Uuid.random()}.db"
        var first = openFile(path)
        try {
            val repo = SettingRepository(first)
            assertEquals(false, repo.notificationsAsked.first())
            repo.setNotificationsAsked()
            assertEquals(true, repo.notificationsAsked.first())
            assertEquals("1", first.deviceSettingDao().value("notifications_asked"))
        } finally {
            first.close()
        }
        val second = openFile(path)
        try {
            assertEquals(true, SettingRepository(second).notificationsAsked.first())
        } finally {
            second.close()
            java.io.File(path).delete()
        }
    }
}
