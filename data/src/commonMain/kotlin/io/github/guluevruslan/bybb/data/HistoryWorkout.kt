package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.color.ProgramColor
import kotlin.time.Instant
import kotlinx.datetime.UtcOffset

/** A finished workout as the history calendar and list need it. */
data class HistoryWorkout(
    val id: String,
    val programId: String? = null,
    val name: String,
    val color: ProgramColor,
    override val startedAt: Instant,
    override val finishedAt: Instant,
    override val offset: UtcOffset,
    val notifyDuring: Boolean? = null,
) : WorkoutTiming
