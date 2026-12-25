package io.github.guluevruslan.bybb.ui.workout

import io.github.guluevruslan.bybb.core.figure.FigureMove
import kotlin.time.Instant

data class WorkoutState(
    val backTitle: String,
    val name: String,
    val startedAt: Instant,
    val done: Int,
    val total: Int,
    val rows: List<WorkoutRow>,
    val canFinish: Boolean,
)

enum class WorkoutRowStatus {
    PENDING,
    CURRENT,
    DONE,
}

data class WorkoutRow(
    val id: String,
    val name: String,
    val details: String,
    val move: FigureMove,
    val status: WorkoutRowStatus,
)
