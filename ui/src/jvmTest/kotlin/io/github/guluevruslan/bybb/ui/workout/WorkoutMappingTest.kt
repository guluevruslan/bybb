package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class WorkoutMappingTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val library = ExerciseLibrary()
    private val startedAt = Instant.parse("2026-12-24T18:00:00Z")

    private fun set(
        id: String,
        kind: SetKind,
        values: SetValues,
        warmUp: Boolean = false,
    ) = WorkoutSet(id = id, values = values, warmUp = warmUp)

    private fun weightSet(id: String, grams: Int, reps: Int, warmUp: Boolean = false) =
        set(id, SetKind.WEIGHT_REPS, SetValues(weightGrams = grams, reps = reps), warmUp)

    private fun item(
        id: String,
        exerciseId: String,
        sets: List<WorkoutSet> = emptyList(),
        done: Boolean = false,
        last: LastResult? = null,
        plannedMinutes: Int? = null,
    ) = WorkoutItem(
        id = id,
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = plannedMinutes,
        done = done,
        sets = sets,
        last = last,
    )

    private fun workout(items: List<WorkoutItem>) = Workout(
        id = "w1",
        programId = "p1",
        name = "Спина и ноги",
        color = ProgramColor.MAIN.first(),
        startedAt = startedAt,
        note = "",
        rest = RestTimer(),
        items = items,
    )

    private fun map(
        workout: Workout,
        locale: Locale,
        backTitle: String = "Тренировки",
        language: String = if (locale == ru) "ru" else "en",
        pendingSets: Map<String, List<WorkoutSet>> = emptyMap(),
        writing: Boolean = false,
    ): WorkoutState {
        var result: WorkoutState? = null
        withLocale(locale) {
            val scene = testScene(width = 1, height = 1) {
                result = workoutState(
                    workout = workout,
                    backTitle = backTitle,
                    library = library,
                    language = language,
                    pendingSets = pendingSets,
                    writing = writing,
                )
            }
            try {
                scene.frame()
            } finally {
                scene.closeFrames()
            }
        }
        return requireNotNull(result) { "Composable did not run" }
    }

    @Test
    fun mapsStatusesDetailsAndProgress() {
        val last = LastResult(
            date = LocalDate(2026, 12, 20),
            sets = listOf(weightSet("old-warm", 40_000, 10, warmUp = true), weightSet("old", 60_000, 8)),
        )
        val state = map(
            workout(
                listOf(
                    item(
                        "done",
                        "row",
                        sets = listOf(weightSet("s1", 60_000, 8), weightSet("s2", 60_000, 10)),
                        done = true,
                    ),
                    item("current", "squat", sets = listOf(weightSet("s3", 80_000, 5), weightSet("s4", 80_000, 5))),
                    item("started", "bench", sets = listOf(weightSet("s5", 70_000, 6))),
                    item("pending-last", "bench", last = last),
                    item("pending-new", "curl"),
                    item("activity", "yoga", plannedMinutes = 30),
                    item("unknown", "missing-exercise", sets = listOf(weightSet("s6", 10_000, 1))),
                ),
            ),
            ru,
        )
        assertEquals("Тренировки", state.backTitle)
        assertEquals("Спина и ноги", state.name)
        assertEquals(startedAt, state.startedAt)
        assertEquals(1, state.done)
        assertEquals(7, state.total)
        assertTrue(state.canFinish)
        assertEquals(
            listOf("done", "current", "started", "pending-last", "pending-new", "activity", "unknown"),
            state.rows.map { it.id },
        )
        assertEquals(
            listOf(
                WorkoutRowStatus.DONE,
                WorkoutRowStatus.CURRENT,
                WorkoutRowStatus.PENDING,
                WorkoutRowStatus.PENDING,
                WorkoutRowStatus.PENDING,
                WorkoutRowStatus.PENDING,
                WorkoutRowStatus.PENDING,
            ),
            state.rows.map { it.status },
        )
        assertEquals(
            listOf(
                "60×8, 60×10",
                "80×5, 80×5, идёт подход 3",
                "70×6, идёт подход 2",
                "Прошлый раз 60×8",
                "Ещё не было",
                "План: 30 минут",
                "10×1, идёт подход 2",
            ),
            state.rows.map { it.details },
        )
        assertEquals(
            listOf(
                "Тяга штанги в наклоне",
                "Приседание со штангой",
                "Жим лёжа",
                "Жим лёжа",
                "Сгибание рук с гантелями",
                "Йога",
                "Неизвестное упражнение",
            ),
            state.rows.map { it.name },
        )
    }

    @Test
    fun mapsEnglishDetails() {
        val last = LastResult(
            date = LocalDate(2026, 12, 20),
            sets = listOf(weightSet("old", 60_000, 8)),
        )
        val state = map(
            workout(
                listOf(
                    item("done", "row", sets = listOf(weightSet("s1", 60_000, 8)), done = true),
                    item("current", "squat", sets = listOf(weightSet("s2", 80_000, 5))),
                    item("pending-last", "bench", last = last),
                    item("pending-new", "curl"),
                    item("activity", "yoga", plannedMinutes = 30),
                ),
            ),
            en,
            backTitle = "Program",
        )
        assertEquals(
            listOf(
                "60×8",
                "80×5, set 2 in progress",
                "Last time 60×8",
                "Not done yet",
                "Plan: 30 minutes",
            ),
            state.rows.map { it.details },
        )
        assertEquals(
            listOf("Bent-over barbell row", "Barbell squat", "Barbell bench press", "Dumbbell biceps curl", "Yoga"),
            state.rows.map { it.name },
        )
        assertEquals("Program", state.backTitle)
    }

    @Test
    fun warmUpOnlyCurrentShowsWarmUpDetails() {
        val state = map(
            workout(
                listOf(
                    item("warm", "squat", sets = listOf(weightSet("s1", 60_000, 8, warmUp = true))),
                ),
            ),
            ru,
        )
        assertEquals(WorkoutRowStatus.CURRENT, state.rows.single().status)
        assertEquals("Разминка, идёт подход 1", state.rows.single().details)
        assertTrue(state.canFinish)
        assertFalse(state.rows.single().status == WorkoutRowStatus.DONE)
    }

    @Test
    fun activityDoneShowsLoggedTime() {
        val state = map(
            workout(
                listOf(
                    item(
                        "activity",
                        "yoga",
                        sets = listOf(set("s1", SetKind.TIME, SetValues(seconds = 2100))),
                        done = true,
                        plannedMinutes = 30,
                    ),
                ),
            ),
            en,
        )
        assertEquals(WorkoutRowStatus.DONE, state.rows.single().status)
        assertEquals("35 minutes", state.rows.single().details)
    }

    @Test
    fun activityRowsShowRunningPausedAndLoggedStates() {
        val running = map(
            workout(
                listOf(
                    item("running", "yoga", plannedMinutes = 30).copy(
                        activity = ActivityTimer(runningSince = startedAt),
                    ),
                ),
            ),
            ru,
        )
        assertEquals(WorkoutRowStatus.CURRENT, running.rows.single().status)
        assertEquals("Идёт таймер", running.rows.single().details)

        val paused = map(
            workout(
                listOf(
                    item("paused", "yoga", plannedMinutes = 30).copy(
                        activity = ActivityTimer(accumulatedSeconds = 754),
                    ),
                ),
            ),
            ru,
        )
        assertEquals(WorkoutRowStatus.CURRENT, paused.rows.single().status)
        assertEquals("На паузе, 12:34", paused.rows.single().details)
        assertTrue(paused.canFinish)

        val pausedEnglish = map(
            workout(
                listOf(
                    item("paused", "yoga", plannedMinutes = 30).copy(
                        activity = ActivityTimer(accumulatedSeconds = 754),
                    ),
                ),
            ),
            en,
        )
        assertEquals("Paused, 12:34", pausedEnglish.rows.single().details)

        val logged = map(
            workout(
                listOf(
                    item(
                        "logged",
                        "yoga",
                        sets = listOf(set("s1", SetKind.TIME, SetValues(seconds = 1800))),
                        done = true,
                        plannedMinutes = 30,
                    ).copy(activity = ActivityTimer(accumulatedSeconds = 1800)),
                ),
            ),
            ru,
        )
        assertEquals(WorkoutRowStatus.DONE, logged.rows.single().status)
        assertEquals("30 минут", logged.rows.single().details)

        val loggedWithoutTimer = map(
            workout(
                listOf(
                    item(
                        "logged",
                        "yoga",
                        sets = listOf(set("s1", SetKind.TIME, SetValues(seconds = 1800))),
                        done = true,
                        plannedMinutes = 30,
                    ),
                ),
            ),
            ru,
        )
        assertEquals(WorkoutRowStatus.DONE, loggedWithoutTimer.rows.single().status)
        assertEquals("30 минут", loggedWithoutTimer.rows.single().details)
    }

    @Test
    fun unknownExerciseIsShownWithItsSetsAndCanFinish() {
        val state = map(
            workout(
                listOf(
                    item("unknown", "missing-exercise", sets = listOf(weightSet("s1", 60_000, 8))),
                ),
            ),
            ru,
        )
        assertEquals(1, state.total)
        assertEquals(0, state.done)
        assertEquals(listOf("unknown"), state.rows.map { it.id })
        assertEquals(listOf("Неизвестное упражнение"), state.rows.map { it.name })
        assertEquals(listOf("60×8, идёт подход 2"), state.rows.map { it.details })
        assertTrue(state.canFinish)
    }

    @Test
    fun pendingAndWritingSetsCountAsSets() {
        val pending = map(
            workout(listOf(item("row", "row"))),
            ru,
            pendingSets = mapOf("row" to listOf(weightSet("p1", 60_000, 8))),
        )
        assertTrue(pending.canFinish)
        assertEquals(WorkoutRowStatus.CURRENT, pending.rows.single().status)
        assertEquals("60×8, идёт подход 2", pending.rows.single().details)

        val writing = map(
            workout(listOf(item("row", "row"))),
            ru,
            writing = true,
        )
        assertTrue(writing.canFinish)
    }

    @Test
    fun figureOfRowFollowsExerciseMove() {
        val state = map(
            workout(listOf(item("row", "row"))),
            ru,
        )
        assertEquals(io.github.guluevruslan.bybb.ui.home.figureMove("row"), state.rows.single().move)
    }
}
