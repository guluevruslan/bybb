package io.github.guluevruslan.bybb.data

import io.github.guluevruslan.bybb.core.color.ProgramColor
import kotlin.math.roundToLong
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime

/** The time of a finished workout with the offset it was done at. */
interface WorkoutTiming {
    val startedAt: Instant
    val finishedAt: Instant
    val offset: UtcOffset

    /** The local day of the start with the offset stored with the workout. */
    val date: LocalDate
        get() = startedAt.toLocalDateTime(offset.asTimeZone()).date

    /** Finished minus started, rounded to the nearest minute, at least one. */
    val minutes: Int
        get() = minutesBetween(startedAt.toEpochMilliseconds(), finishedAt.toEpochMilliseconds())
}

/** Whole minutes between two instants in milliseconds, rounded to the nearest, at least one. */
internal fun minutesBetween(startedAtMillis: Long, finishedAtMillis: Long): Int {
    val rounded = ((finishedAtMillis - startedAtMillis).toDouble() / 60_000.0).roundToLong()
    return rounded.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
}

/** A finished workout with its items and sets, as the summary and history see it. */
data class FinishedWorkout(
    val id: String,
    val programId: String?,
    val name: String,
    val color: ProgramColor,
    override val startedAt: Instant,
    override val finishedAt: Instant,
    override val offset: UtcOffset,
    val note: String,
    val items: List<WorkoutItem>,
    val notifyDuring: Boolean? = null,
) : WorkoutTiming
