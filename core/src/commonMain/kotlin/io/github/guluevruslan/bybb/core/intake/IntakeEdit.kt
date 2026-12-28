package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Replaces every plan that starts on [plan]'s [IntakePlan.from] day or later and adds
 * [plan], so that the past keeps its plan.
 */
fun IntakeItem.withPlan(plan: IntakePlan): IntakeItem =
    copy(plans = plans.filter { it.from < plan.from } + plan)

/**
 * Starts the item again with [plan] from [IntakePlan.from].
 *
 * A finished item gets a closed pause from [finishedOn] to the day before the new start,
 * so the days in between do not become unmarked intakes, and [finishedOn] is cleared.
 * An open pause is closed on the day before the new start as [resumeOn] does, without
 * adding a second pause for the days it already covers. Then plans from the new start on
 * are replaced with [plan].
 */
fun IntakeItem.restart(plan: IntakePlan): IntakeItem {
    val newFrom = plan.from
    var updated = pauses
    val openIndex = updated.indexOfLast { it.to == null }
    if (openIndex >= 0) {
        val open = updated[openIndex]
        updated = if (open.from >= newFrom) {
            updated.filterIndexed { index, _ -> index != openIndex }
        } else {
            updated.mapIndexed { index, pause ->
                if (index == openIndex) pause.copy(to = newFrom.minus(DatePeriod(days = 1))) else pause
            }
        }
    }
    val finish = finishedOn
    if (finish != null && finish < newFrom) {
        updated = addGapPauses(updated, finish, newFrom.minus(DatePeriod(days = 1)))
    }
    return copy(pauses = updated.sortedBy { it.from }, finishedOn = null).withPlan(plan)
}

private fun addGapPauses(
    pauses: List<IntakePause>,
    gapFrom: LocalDate,
    gapTo: LocalDate,
): List<IntakePause> {
    val result = pauses.toMutableList()
    var cursor = gapFrom
    for (pause in pauses.sortedBy { it.from }) {
        if (cursor > gapTo) break
        if (pause.from > gapTo) break
        val pauseTo = pause.to
        if (pauseTo != null && pauseTo < cursor) continue
        if (pause.from > cursor) {
            result.add(IntakePause(cursor, pause.from.minus(DatePeriod(days = 1))))
        }
        cursor = if (pauseTo == null) {
            gapTo.plus(DatePeriod(days = 1))
        } else {
            maxOf(cursor, pauseTo.plus(DatePeriod(days = 1)))
        }
    }
    if (cursor <= gapTo) result.add(IntakePause(cursor, gapTo))
    return result
}

/** Pauses the item from [day] on; does nothing when [day] is already paused. */
fun IntakeItem.pauseFrom(day: LocalDate): IntakeItem {
    if (isPausedOn(day)) return this
    return copy(pauses = pauses + IntakePause(from = day, to = null))
}

/**
 * Resumes the item on [day]: closes the open pause on the day before [day], or removes
 * it when it began on or after [day]. Does nothing when the item is not paused.
 */
fun IntakeItem.resumeOn(day: LocalDate): IntakeItem {
    val openIndex = pauses.indexOfLast { it.to == null }
    if (openIndex < 0) return this
    val pause = pauses[openIndex]
    val updated = if (pause.from >= day) {
        pauses.filterIndexed { index, _ -> index != openIndex }
    } else {
        pauses.mapIndexed { index, value ->
            if (index == openIndex) value.copy(to = day.minus(DatePeriod(days = 1))) else value
        }
    }
    return copy(pauses = updated)
}

/** Finishes the item: [day] is the first day without intakes. */
fun IntakeItem.finishOn(day: LocalDate): IntakeItem = copy(finishedOn = day)

/**
 * The first day without intakes when Finish is pressed on [today]: tomorrow when every
 * line of [today] is marked (taken or skipped), today when a line is still unmarked or
 * there is no line today, so nothing more is planned or rings today.
 */
fun IntakeItem.finishDay(today: LocalDate, records: List<IntakeRecord>): LocalDate {
    val lines = intakeDay(listOf(this), records, today, today)
    val allMarked = lines.isNotEmpty() &&
        lines.all { it.mark == IntakeMark.TAKEN || it.mark == IntakeMark.SKIPPED }
    return if (allMarked) today.plus(DatePeriod(days = 1)) else today
}

/**
 * The last day with an intake of a finished item: [phase]'s last day, or the day of a
 * later record before the finish when something was marked on the day of finishing.
 */
fun IntakeItem.finishedLastDay(phase: DayPhase.Finished, records: List<IntakeRecord>): LocalDate? {
    val lastRecord = records
        .filter { it.itemId == id && (finishedOn == null || it.day <= finishedOn) }
        .maxOfOrNull { it.day }
    val last = phase.last
    return when {
        last == null -> lastRecord
        lastRecord == null -> last
        else -> maxOf(last, lastRecord)
    }
}

/**
 * The day a new plan starts when an item is saved on [today].
 *
 * A restarted item starts today. An item that has not begun starts on [start], not
 * before [today]. When a record of the item on [today] has a time that is not among the
 * new [times], the plan starts tomorrow so today keeps its old plan; otherwise today.
 */
fun newPlanFrom(
    today: LocalDate,
    start: LocalDate,
    notBegun: Boolean,
    restart: Boolean,
    itemId: String,
    times: List<IntakeTime>,
    records: List<IntakeRecord> = emptyList(),
): LocalDate = when {
    restart -> today
    notBegun -> maxOf(today, start)
    records.any { record ->
        record.itemId == itemId &&
            record.day == today &&
            times.none { planned -> planned.time == record.time }
    } -> today.plus(DatePeriod(days = 1))
    else -> today
}

private fun IntakeItem.isPausedOn(day: LocalDate): Boolean =
    pauses.any { day >= it.from && (it.to == null || day <= it.to) }
