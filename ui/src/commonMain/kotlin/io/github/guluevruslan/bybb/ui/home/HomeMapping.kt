package io.github.guluevruslan.bybb.ui.home

import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.schedule.nextDay
import io.github.guluevruslan.bybb.core.schedule.timeOn
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.ui.figure.FigureMove
import kotlinx.datetime.LocalDate

fun figureMove(key: String?): FigureMove =
    FigureMove.entries.firstOrNull { it.key == key } ?: FigureMove.PRESS

fun homeState(
    programs: List<Program>,
    today: LocalDate,
    library: ExerciseLibrary,
): HomeState = HomeState(
    today = today,
    running = null,
    programs = programs.map { program ->
        val schedule = program.schedule
        val status = if (schedule != null) {
            val date = nextDay(schedule, today, program.lastWorkout)
            ProgramStatus.Planned(date, schedule.timeOn(date))
        } else {
            val last = program.lastWorkout
            if (last != null) ProgramStatus.Last(last) else ProgramStatus.Never
        }
        val firstExercise = program.items.firstOrNull()?.exerciseId?.let(library::byId)
        ProgramCard(
            id = program.id,
            name = program.name,
            color = program.color,
            move = figureMove(firstExercise?.move),
            status = status,
        )
    },
)
