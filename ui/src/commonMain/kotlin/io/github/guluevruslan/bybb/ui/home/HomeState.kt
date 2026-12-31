package io.github.guluevruslan.bybb.ui.home

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

data class HomeState(
    val today: LocalDate,
    val running: RunningWorkout?,
    val programs: List<ProgramCard>,
)

data class RunningWorkout(
    val name: String,
    val minutes: Int,
    val done: Int,
    val total: Int,
    val move: FigureMove,
    val color: ProgramColor = ProgramColor.MAIN.first(),
)

data class ProgramCard(
    val id: String,
    val name: String,
    val color: ProgramColor,
    val move: FigureMove,
    val status: ProgramStatus,
    val canStart: Boolean = false,
)

sealed interface ProgramStatus {
    data object Running : ProgramStatus

    data class Planned(val date: LocalDate, val time: LocalTime?) : ProgramStatus

    data class Last(val date: LocalDate) : ProgramStatus

    data object Never : ProgramStatus
}
