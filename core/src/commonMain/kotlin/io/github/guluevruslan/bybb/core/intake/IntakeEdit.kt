package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Replaces every plan that starts on [plan]'s [IntakePlan.from] day or later and adds
 * [plan], so that the past keeps its plan.
 */
fun IntakeItem.withPlan(plan: IntakePlan): IntakeItem =
    copy(plans = plans.filter { it.from < plan.from } + plan)

/**
 * Starts a new pack on [day] for a pack plan: a plan with [IntakePlan.from] and
 * [IntakePlan.start] equal to [day] and the same repeat, end and times. Returns the item
 * unchanged when the current plan is not a pack.
 */
fun IntakeItem.startNewPack(day: LocalDate): IntakeItem {
    val current = planOn(day) ?: return this
    if (current.repeat !is IntakeRepeat.Pack) return this
    val pack = IntakePlan(
        from = day,
        start = day,
        repeat = current.repeat,
        end = current.end,
        times = current.times,
    )
    return withPlan(pack)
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

/** Day 1 of the pack when [pillNumber] is today's pill. */
fun packStart(today: LocalDate, pillNumber: Int): LocalDate {
    require(pillNumber >= 1) { "pillNumber must be positive, was $pillNumber" }
    return today.minus(DatePeriod(days = pillNumber - 1))
}

private fun IntakeItem.isPausedOn(day: LocalDate): Boolean =
    pauses.any { day >= it.from && (it.to == null || day <= it.to) }
