package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.math.abs

/** Whether a planned intake was taken or skipped. */
enum class IntakeStatus { TAKEN, SKIPPED }

/**
 * A marked intake. [time] is the planned time and with [itemId] and [day] it is the key;
 * [takenAt] is set only for [IntakeStatus.TAKEN].
 */
data class IntakeRecord(
    val itemId: String,
    val day: LocalDate,
    val time: LocalTime,
    val status: IntakeStatus,
    val amountMilli: Int,
    val takenAt: LocalDateTime? = null,
) {
    init {
        require(amountMilli in 1..100_000_000) {
            "amountMilli must be between 1 and 100000000, was $amountMilli"
        }
        require(status == IntakeStatus.TAKEN || takenAt == null) {
            "takenAt is allowed only for a taken intake"
        }
    }
}

/** How a line of the day is marked. */
enum class IntakeMark { TAKEN, SKIPPED, WAITING, UNMARKED }

/**
 * One intake of a day: planned or only recorded. [meal] is the relation to food of the
 * line's own planned time; a line of an extra record without a planned time has ANY.
 */
data class IntakeLine(
    val item: IntakeItem,
    val time: LocalTime,
    val amountMilli: Int,
    val mark: IntakeMark,
    val takenAt: LocalDateTime?,
    val meal: MealRelation,
)

/**
 * The moment of a typed intake time nearest to the [planned] time among the previous
 * day, the [day] and the next day. The distance is in minutes from the planned time;
 * exactly twelve hours away goes to the same [day].
 */
fun takenMoment(day: LocalDate, planned: LocalTime, typed: LocalTime): LocalDateTime {
    val plannedMinutes = planned.hour * 60 + planned.minute
    val typedMinutes = typed.hour * 60 + typed.minute
    var bestOffset = 0
    var bestDistance = abs(typedMinutes - plannedMinutes)
    for (offset in listOf(-1, 1)) {
        val distance = abs(offset * MINUTES_OF_DAY + typedMinutes - plannedMinutes)
        if (distance < bestDistance) {
            bestDistance = distance
            bestOffset = offset
        }
    }
    return LocalDateTime(LocalDate.fromEpochDays(day.toEpochDays() + bestOffset), typed)
}

private const val MINUTES_OF_DAY = 24 * 60

private class Positioned(val index: Int, val line: IntakeLine)

/**
 * All intakes of all [items] on [day], sorted by time and then in the order of [items].
 *
 * Every planned time of every active item gets a line; a record at that time gives the
 * mark and the amount. Records on [day] at times that are not planned (the plan changed
 * later or the item was paused after the intake) are added as lines too. Records of
 * unknown items and of other days are ignored. Without a record a day before [today] is
 * [IntakeMark.UNMARKED] and [today] or later is [IntakeMark.WAITING].
 */
fun intakeDay(
    items: List<IntakeItem>,
    records: List<IntakeRecord>,
    day: LocalDate,
    today: LocalDate,
): List<IntakeLine> {
    val byItem = records.filter { it.day == day }.groupBy { it.itemId }
    val lines = mutableListOf<Positioned>()
    for ((index, item) in items.withIndex()) {
        val itemRecords = byItem[item.id].orEmpty()
        val phase = item.phaseOn(day)
        val planned = if (phase is DayPhase.Active) item.planOn(day)?.times.orEmpty() else emptyList()
        val plannedTimes = mutableSetOf<LocalTime>()
        for (plannedTime in planned) {
            plannedTimes.add(plannedTime.time)
            val record = itemRecords.firstOrNull { it.time == plannedTime.time }
            val line = if (record != null) {
                IntakeLine(
                    item = item,
                    time = plannedTime.time,
                    amountMilli = record.amountMilli,
                    mark = markOf(record.status),
                    takenAt = record.takenAt,
                    meal = plannedTime.meal,
                )
            } else {
                IntakeLine(
                    item = item,
                    time = plannedTime.time,
                    amountMilli = plannedTime.amountMilli,
                    mark = if (day < today) IntakeMark.UNMARKED else IntakeMark.WAITING,
                    takenAt = null,
                    meal = plannedTime.meal,
                )
            }
            lines.add(Positioned(index, line))
        }
        for (record in itemRecords) {
            if (record.time in plannedTimes) continue
            lines.add(
                Positioned(
                    index,
                    IntakeLine(
                        item = item,
                        time = record.time,
                        amountMilli = record.amountMilli,
                        mark = markOf(record.status),
                        takenAt = record.takenAt,
                        meal = MealRelation.ANY,
                    ),
                ),
            )
        }
    }
    return lines
        .sortedWith(compareBy<Positioned> { it.line.time }.thenBy { it.index })
        .map { it.line }
}

/** The counts of the lines of a day: taken, all lines, and taken or skipped. */
data class IntakeSummary(val taken: Int, val total: Int, val marked: Int)

/** Counts taken, total and marked lines. */
fun summary(lines: List<IntakeLine>): IntakeSummary {
    val taken = lines.count { it.mark == IntakeMark.TAKEN }
    val marked = lines.count { it.mark == IntakeMark.TAKEN || it.mark == IntakeMark.SKIPPED }
    return IntakeSummary(taken = taken, total = lines.size, marked = marked)
}

/** The state of a day by its lines. */
enum class DayResult { NOTHING, ALL_TAKEN, NOT_ALL, OPEN }

/**
 * The result of [day] from its [lines].
 *
 * A day without lines is [DayResult.NOTHING]; a day with everything taken is
 * [DayResult.ALL_TAKEN]. A future day is [DayResult.OPEN]. [today] is [DayResult.OPEN]
 * while something is waiting and nothing is skipped, otherwise [DayResult.NOT_ALL]; a past
 * day is [DayResult.NOT_ALL].
 */
fun dayResult(lines: List<IntakeLine>, day: LocalDate, today: LocalDate): DayResult {
    if (lines.isEmpty()) return DayResult.NOTHING
    if (lines.all { it.mark == IntakeMark.TAKEN }) return DayResult.ALL_TAKEN
    if (day > today) return DayResult.OPEN
    if (day == today) {
        val hasWaiting = lines.any { it.mark == IntakeMark.WAITING }
        val hasSkipped = lines.any { it.mark == IntakeMark.SKIPPED }
        return if (hasWaiting && !hasSkipped) DayResult.OPEN else DayResult.NOT_ALL
    }
    return DayResult.NOT_ALL
}

private fun markOf(status: IntakeStatus): IntakeMark = when (status) {
    IntakeStatus.TAKEN -> IntakeMark.TAKEN
    IntakeStatus.SKIPPED -> IntakeMark.SKIPPED
}
