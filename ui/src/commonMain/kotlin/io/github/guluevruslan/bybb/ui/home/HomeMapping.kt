package io.github.guluevruslan.bybb.ui.home

import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.figure.programFigure
import io.github.guluevruslan.bybb.core.schedule.nextDay
import io.github.guluevruslan.bybb.core.schedule.timeOn
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.ui.item.ExerciseDisplay
import io.github.guluevruslan.bybb.ui.item.display
import kotlinx.datetime.LocalDate
import io.github.guluevruslan.bybb.core.figure.firstFigureMove as coreFirstFigureMove

fun figureMove(key: String?): FigureMove = FigureMove.byKey(key)

fun firstFigureMove(moves: List<FigureMove?>): FigureMove = coreFirstFigureMove(moves)

private fun orderedRunningEntries(
    known: List<Pair<ExerciseDisplay, WorkoutItem>>,
): List<Pair<ExerciseDisplay, WorkoutItem>> =
    listOfNotNull(known.firstOrNull { (_, item) -> !item.done && item.sets.isNotEmpty() }) +
        known.filter { (_, item) -> !item.done } +
        known

fun homeState(
    programs: List<Program>,
    today: LocalDate,
    library: ExerciseLibrary,
    running: Workout? = null,
    runningMinutes: Int = 0,
): HomeState = HomeState(
    today = today,
    running = running?.let { workout ->
        val known = workout.items.map { item ->
            library.display(item.exerciseId, "", "") to item
        }
        RunningWorkout(
            name = workout.name,
            minutes = runningMinutes.coerceAtLeast(0),
            done = known.count { it.second.done },
            total = known.size,
            move = firstFigureMove(
                orderedRunningEntries(known).map { (entry, _) -> figureMove(entry.move) },
            ),
            color = workout.color,
        )
    },
    programs = programs.map { program ->
        val schedule = program.schedule
        val status = when {
            running != null && program.id == running.programId -> ProgramStatus.Running
            schedule != null -> {
                val date = nextDay(schedule, today, program.lastWorkout, program.skippedDays)
                ProgramStatus.Planned(date, schedule.timeOn(date))
            }
            else -> {
                val last = program.lastWorkout
                if (last != null) ProgramStatus.Last(last) else ProgramStatus.Never
            }
        }
        val hasKnownItem = program.items.any { library.byId(it.exerciseId) != null }
        ProgramCard(
            id = program.id,
            name = program.name,
            color = program.color,
            move = programFigure(
                program.figure,
                program.items.map { item ->
                    figureMove(library.display(item.exerciseId, "", "").move)
                },
            ),
            status = status,
            canStart = running == null && hasKnownItem,
        )
    },
)
