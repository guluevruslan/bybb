package io.github.guluevruslan.bybb.ui.home

import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.core.workout.RestTimer
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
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
    ) = Program(
        id = id,
        name = name,
        color = color,
        schedule = schedule,
        items = items,
        lastWorkout = lastWorkout,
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
            listOf(ProgramColor(0xFFC61A), ProgramColor.MAIN.first(), ProgramColor.MAIN.first(), ProgramColor.MAIN.first()),
            state.programs.map { it.color },
        )
        assertEquals(List(4) { FigureMove.PRESS }, state.programs.map { it.move })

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
    fun cardFigureFallsBackToPressForUnknownOrMissingItem() {
        val state = homeState(
            listOf(
                program("unknown", items = listOf(item("unknown-id"), item("squat"))),
                program("missing", items = emptyList()),
            ),
            today,
            library,
        )
        assertEquals(
            listOf(FigureMove.PRESS, FigureMove.PRESS),
            state.programs.map { it.move },
        )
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
