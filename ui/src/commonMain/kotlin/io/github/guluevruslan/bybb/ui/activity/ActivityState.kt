package io.github.guluevruslan.bybb.ui.activity

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.workout.ActivityTimer
import kotlin.time.Instant

data class ActivityHeader(
    val workoutName: String,
    val startedAt: Instant,
    val color: ProgramColor = ProgramColor.MAIN.first(),
)

data class ActivityState(
    val name: String,
    val move: FigureMove,
    val last: String?,
    val header: ActivityHeader,
    val timer: ActivityTimer,
    val plannedMinutes: Int?,
)
