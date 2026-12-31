package io.github.guluevruslan.bybb.ui.home

import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class HomeMappingTest {
    private val library = ExerciseLibrary()

    // 2026-12-24 is a Thursday.
    private val today = LocalDate(2026, 12, 24)

    private fun program(
        id: String,
        name: String = id,
        color: ProgramColor = ProgramColor.MAIN.first(),
        schedule: Schedule? = null,
        lastWorkout: LocalDate? = null,
        items: List<ProgramItem> = emptyList(),
        skippedDays: Set<LocalDate> = emptySet(),
    ) = Program(
        id = id,
        name = name,
        color = color,
        schedule = schedule,
        items = items,
        lastWorkout = lastWorkout,
        skippedDays = skippedDays,
    )

    private fun ownExercise(id: String, move: String) = CatalogExercise(
        id = id,
        section = CatalogSection.EXERCISE,
        group = MuscleGroup.BACK,
        kind = SetKind.WEIGHT_REPS,
        equipment = Equipment.NONE,
        move = move,
        nameEn = "Своё упражнение",
        nameRu = "Своё упражнение",
        synonyms = emptyList(),
        own = true,
    )

    private fun item(exerciseId: String) = ProgramItem(
        id = "item-$exerciseId",
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
    )

    @Test
    fun keepsOrderAndMapsAllStatuses() {
        val weekly = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.MONDAY to LocalTime(8, 30),
                    DayOfWeek.THURSDAY to LocalTime(19, 0),
                ),
            ),
        )
        val dayOnly = Schedule(Repeat.EveryDays(3))
        val programs = listOf(
            program("planned", name = "Ноги", color = ProgramColor(0xFFC61A), schedule = weekly),
            program("last", name = "Грудь", lastWorkout = LocalDate(2026, 12, 20)),
            program("never", name = "Руки"),
            program("done-today", name = "Спина", schedule = dayOnly, lastWorkout = today),
        )

        val state = homeState(programs, today, library)

        assertEquals(today, state.today)
        assertNull(state.running)
        assertEquals(listOf("planned", "last", "never", "done-today"), state.programs.map { it.id })
        assertEquals(listOf("Ноги", "Грудь", "Руки", "Спина"), state.programs.map { it.name })
        assertEquals(
            listOf(
                ProgramColor(0xFFC61A),
                ProgramColor.MAIN.first(),
                ProgramColor.MAIN.first(),
                ProgramColor.MAIN.first(),
            ),
            state.programs.map { it.color },
        )
        assertEquals(List(4) { FigureMove.NONE }, state.programs.map { it.move })

        // Thursday today: the next weekly day is today at 19:00.
        assertEquals(
            ProgramStatus.Planned(today, LocalTime(19, 0)),
            state.programs[0].status,
        )
        assertEquals(
            ProgramStatus.Last(LocalDate(2026, 12, 20)),
            state.programs[1].status,
        )
        assertEquals(ProgramStatus.Never, state.programs[2].status)
        // EveryDays(3) done today: due in three days, no time.
        assertEquals(
            ProgramStatus.Planned(LocalDate(2026, 12, 27), null),
            state.programs[3].status,
        )
    }

    @Test
    fun weeklyDoneTodayMovesToTheNextPlannedDayWithItsOwnTime() {
        val schedule = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.THURSDAY to LocalTime(19, 0),
                    DayOfWeek.SATURDAY to LocalTime(10, 15),
                ),
            ),
        )
        val state = homeState(
            listOf(program("legs", schedule = schedule, lastWorkout = today)),
            today,
            library,
        )
        assertEquals(
            ProgramStatus.Planned(LocalDate(2026, 12, 26), LocalTime(10, 15)),
            state.programs.single().status,
        )
    }

    @Test
    fun homeUsesSkippedDaysForTheNextDay() {
        val weekly = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.THURSDAY to LocalTime(19, 0),
                    DayOfWeek.SATURDAY to LocalTime(10, 15),
                ),
            ),
        )
        val everyThree = Schedule(Repeat.EveryDays(3))
        val skipped = homeState(
            listOf(
                program(
                    "weekly",
                    schedule = weekly,
                    items = listOf(item("row")),
                    skippedDays = setOf(today),
                ),
                program("every", schedule = everyThree, skippedDays = setOf(today)),
            ),
            today,
            library,
        )
        assertTrue(skipped.programs[0].canStart, "A removed day can still be started by hand")
        // Today is Thursday and removed: the weekly program moves to Saturday,
        // and the every-N-days program restarts the count from the removed day.
        assertEquals(
            ProgramStatus.Planned(LocalDate(2026, 12, 26), LocalTime(10, 15)),
            skipped.programs[0].status,
        )
        assertEquals(
            ProgramStatus.Planned(LocalDate(2026, 12, 27), null),
            skipped.programs[1].status,
        )

        // Restoring the day brings the program back to today at once.
        val restored = homeState(
            listOf(
                program("weekly", schedule = weekly),
                program("every", schedule = everyThree),
            ),
            today,
            library,
        )
        assertEquals(
            ProgramStatus.Planned(today, LocalTime(19, 0)),
            restored.programs[0].status,
        )
        assertEquals(ProgramStatus.Planned(today, null), restored.programs[1].status)
    }

    @Test
    fun skippedTodayEveryNDaysWithLastWorkoutMovesTheNextDay() {
        val schedule = Schedule(Repeat.EveryDays(3, LocalTime(9, 0)))
        val skipped = homeState(
            listOf(
                program(
                    "p1",
                    schedule = schedule,
                    lastWorkout = LocalDate(2026, 12, 17),
                    skippedDays = setOf(today),
                ),
            ),
            today,
            library,
        )
        assertEquals(
            ProgramStatus.Planned(LocalDate(2026, 12, 27), LocalTime(9, 0)),
            skipped.programs.single().status,
        )
    }

    @Test
    fun emptyListGivesEmptyHomeState() {
        val state = homeState(emptyList(), today, library)
        assertEquals(HomeState(today = today, running = null, programs = emptyList()), state)
    }

    @Test
    fun cardFigureIsTheMoveOfTheFirstItem() {
        val state = homeState(
            listOf(
                program("legs", items = listOf(item("squat"), item("row"))),
                program("arms", items = listOf(item("curl"))),
                program("activity", items = listOf(item("yoga"))),
            ),
            today,
            library,
        )
        assertEquals(
            listOf(FigureMove.SQUAT, FigureMove.CURL, FigureMove.YOGA),
            state.programs.map { it.move },
        )
    }

    @Test
    fun cardFigureUsesTheFirstItemWithAPicture() {
        val own = ownExercise(id = "own:no-picture", move = "none")
        val customLibrary = ExerciseLibrary(listOf(own))
        val state = homeState(
            listOf(
                program("unknown", items = listOf(item("unknown-id"), item("squat"))),
                program("missing", items = emptyList()),
                program("ownThenCurl", items = listOf(item("own:no-picture"), item("curl"))),
                program("onlyOwn", items = listOf(item("own:no-picture"))),
            ),
            today,
            customLibrary,
        )
        assertEquals(
            listOf(FigureMove.SQUAT, FigureMove.NONE, FigureMove.CURL, FigureMove.NONE),
            state.programs.map { it.move },
        )
    }

    @Test
    fun runningCardHasTheColorOfTheWorkout() {
        val yellow = ProgramColor(0xFFC61A)
        val workout = runningWorkout(runningItem("row")).copy(color = yellow)
        assertEquals(yellow, homeState(emptyList(), today, library, workout).running?.color)
    }

    private fun runningWorkout(vararg items: WorkoutItem) = Workout(
        id = "w1",
        programId = "p1",
        name = "Тренировка",
        color = ProgramColor.MAIN.first(),
        startedAt = Instant.parse("2026-12-24T18:00:00Z"),
        note = "",
        rest = RestTimer(),
        items = items.toList(),
    )

    private fun runningItem(
        exerciseId: String,
        done: Boolean = false,
        sets: Int = 0,
    ) = WorkoutItem(
        id = "item-$exerciseId",
        exerciseId = exerciseId,
        restSeconds = null,
        weightStepGrams = null,
        prepSeconds = null,
        plannedMinutes = null,
        done = done,
        sets = List(sets) { index ->
            WorkoutSet("set-$exerciseId-$index", SetValues(reps = 8), warmUp = false)
        },
        last = null,
    )

    private fun runningMove(library: ExerciseLibrary, vararg items: WorkoutItem): FigureMove? =
        homeState(
            listOf(program("p1", items = items.map { item(it.exerciseId) })),
            today,
            library,
            running = runningWorkout(*items),
        ).running?.move

    @Test
    fun runningWorkoutFigureUsesTheCurrentExerciseNotTheFirst() {
        val move = runningMove(
            library,
            runningItem("bench", done = true, sets = 2),
            runningItem("row"),
            runningItem("curl", sets = 1),
        )
        assertEquals(FigureMove.CURL, move)
    }

    @Test
    fun runningWorkoutFigureFallsBackWhenTheCurrentHasNoPicture() {
        val own = ownExercise(id = "own:no-picture", move = "none")
        val customLibrary = ExerciseLibrary(listOf(own))
        val move = runningMove(
            customLibrary,
            runningItem("row"),
            runningItem("own:no-picture", sets = 1),
        )
        assertEquals(FigureMove.ROW, move)
    }

    @Test
    fun runningWorkoutFigureUsesAllItemsInOrderWhenAllDone() {
        val own = ownExercise(id = "own:no-picture", move = "none")
        val customLibrary = ExerciseLibrary(listOf(own))
        val move = runningMove(
            customLibrary,
            runningItem("own:no-picture", done = true, sets = 1),
            runningItem("squat", done = true, sets = 1),
        )
        assertEquals(FigureMove.SQUAT, move)
    }

    @Test
    fun runningWorkoutFigureIsNoneWhenNoItemHasAPicture() {
        val own = ownExercise(id = "own:no-picture", move = "none")
        val customLibrary = ExerciseLibrary(listOf(own))
        val move = runningMove(
            customLibrary,
            runningItem("own:no-picture", sets = 1),
            runningItem("own:no-picture"),
        )
        assertEquals(FigureMove.NONE, move)
        assertEquals(FigureMove.NONE, runningMove(customLibrary, runningItem("own:no-picture", done = true)))
        assertEquals(FigureMove.NONE, runningMove(library))
    }

    @Test
    fun figureMoveMapsKeysAndFallsBackToNone() {
        assertEquals(FigureMove.ROW, figureMove("row"))
        assertEquals(FigureMove.YOGA, figureMove("yoga"))
        assertEquals(FigureMove.NONE, figureMove("none"))
        assertEquals(FigureMove.NONE, figureMove(null))
        assertEquals(FigureMove.NONE, figureMove("unknown"))
    }

    @Test
    fun firstFigureMoveSkipsNoneAndMissingMoves() {
        assertEquals(
            FigureMove.CURL,
            firstFigureMove(listOf(null, FigureMove.NONE, FigureMove.CURL, FigureMove.ROW)),
        )
        assertEquals(FigureMove.NONE, firstFigureMove(listOf(null, FigureMove.NONE)))
        assertEquals(FigureMove.NONE, firstFigureMove(emptyList()))
    }

    @Test
    fun canStartNeedsNoRunningWorkoutAndAKnownItem() {
        val programs = listOf(
            program("ready", items = listOf(item("squat"))),
            program("empty", items = emptyList()),
            program("unknown", items = listOf(item("unknown-id"))),
            program("mixed", items = listOf(item("unknown-id"), item("row"))),
        )
        val idle = homeState(programs, today, library)
        assertEquals(listOf(true, false, false, true), idle.programs.map { it.canStart })

        val running = Workout(
            id = "w1",
            programId = "ready",
            name = "ready",
            color = ProgramColor.MAIN.first(),
            startedAt = Instant.parse("2026-12-24T18:00:00Z"),
            note = "",
            rest = RestTimer(),
            items = emptyList(),
        )
        val busy = homeState(programs, today, library, running = running)
        assertEquals(listOf(false, false, false, false), busy.programs.map { it.canStart })
    }

    @Test
    fun cardFigureUsesOwnExerciseMove() {
        val own = CatalogExercise(
            id = "own:1",
            section = CatalogSection.EXERCISE,
            group = MuscleGroup.BACK,
            kind = SetKind.WEIGHT_REPS,
            equipment = Equipment.NONE,
            move = "curl",
            nameEn = "Своя тяга",
            nameRu = "Своя тяга",
            synonyms = emptyList(),
            own = true,
        )
        val state = homeState(
            listOf(program("own", items = listOf(item("own:1")))),
            today,
            ExerciseLibrary(listOf(own)),
        )
        assertEquals(listOf(FigureMove.CURL), state.programs.map { it.move })
    }
}
