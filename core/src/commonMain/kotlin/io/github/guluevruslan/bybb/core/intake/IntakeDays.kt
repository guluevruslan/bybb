package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Adds [count] units of this period to [start].
 *
 * Months follow the calendar and are always counted from [start], not from a previous
 * boundary, so there is no drift: 31 January plus one month is the last day of February.
 */
fun PeriodUnit.add(start: LocalDate, count: Int): LocalDate = when (this) {
    PeriodUnit.DAY -> start.plus(DatePeriod(days = count))
    PeriodUnit.WEEK -> start.plus(DatePeriod(days = count * 7))
    PeriodUnit.MONTH -> start.plus(DatePeriod(months = count))
}

/** The last day of the course, or null for [CourseEnd.Never]. */
fun CourseEnd.lastDay(start: LocalDate): LocalDate? = when (this) {
    CourseEnd.Never -> null
    is CourseEnd.Length -> unit.add(start, count).minus(DatePeriod(days = 1))
    is CourseEnd.Until -> day
}

/** What an item has on a day. */
sealed interface DayPhase {
    /** Before the item starts; [starts] is the first day of an intake. */
    data class Before(val starts: LocalDate) : DayPhase

    /** A day with an intake. */
    data object Active : DayPhase

    /** A day of the plan without an intake by weekdays or every N days. */
    data object Off : DayPhase

    /** A break without an intake; [resumes] is the next intake day or null. */
    data class Break(val resumes: LocalDate?) : DayPhase

    /** A paused day; [until] is the last paused day, null when the pause is open. */
    data class Paused(val until: LocalDate?) : DayPhase

    /** After the end; [last] is the last day with an intake. */
    data class Finished(val last: LocalDate?) : DayPhase
}

/**
 * What [this] item has on [day].
 *
 * Checks run in this order: finished, pause, before the plan or its start, after the end
 * of the course, then the repeat.
 */
fun IntakeItem.phaseOn(day: LocalDate): DayPhase {
    val finish = finishedOn
    if (finish != null && day >= finish) {
        return DayPhase.Finished(finish.minus(DatePeriod(days = 1)))
    }
    val pause = pauses.lastOrNull { day >= it.from && (it.to == null || day <= it.to) }
    if (pause != null) return DayPhase.Paused(pause.to)

    val plan = planOn(day)
    if (plan == null) {
        val first = plans.first()
        val starts = firstActiveDay(first) ?: maxOf(first.from, first.start)
        return DayPhase.Before(starts)
    }
    if (day < plan.start) {
        val starts = firstActiveDay(plan) ?: plan.start
        return DayPhase.Before(starts)
    }
    val last = plan.end.lastDay(plan.start)
    if (last != null && day > last) return DayPhase.Finished(last)
    return repeatPhase(plan, day)
}

/** The planned times of the active plan on [day], or an empty list when the day is not active. */
fun IntakeItem.timesOn(day: LocalDate): List<IntakeTime> =
    if (phaseOn(day) is DayPhase.Active) planOn(day)?.times ?: emptyList() else emptyList()

/**
 * The first active day on or after [from], or null when there is none. Later plans and
 * pauses are taken into account; the search jumps to the start of the next cycle instead
 * of stepping day by day, so a break of any allowed length is handled.
 */
fun IntakeItem.nextIntakeDay(from: LocalDate): LocalDate? {
    var day = from
    while (true) {
        val phase = phaseOn(day)
        day = when (phase) {
            DayPhase.Active -> return day
            is DayPhase.Paused -> {
                val until = phase.until ?: return null
                until.plus(DatePeriod(days = 1))
            }
            is DayPhase.Before -> {
                val nextPlan = nextPlanStart(day)
                val target = if (nextPlan != null && nextPlan < phase.starts) nextPlan else phase.starts
                if (target > day) target else day.plus(DatePeriod(days = 1))
            }
            DayPhase.Off -> {
                val plan = planOn(day) ?: return null
                nextActiveAfterDay(plan, day) ?: return null
            }
            is DayPhase.Break -> {
                val resume = phase.resumes
                val nextPlan = nextPlanStart(day)
                when {
                    resume == null -> nextPlan ?: return null
                    nextPlan != null && nextPlan < resume -> nextPlan
                    else -> resume
                }
            }
            is DayPhase.Finished -> {
                if (finishedOn != null && day >= finishedOn) return null
                nextPlanStart(day) ?: return null
            }
        }
    }
}

/** The number of the calendar day of the course and its total length; null outside a course. */
fun IntakeItem.courseDay(day: LocalDate): CourseProgress? {
    val plan = planOn(day) ?: return null
    if (day < plan.start) return null
    val finish = finishedOn
    if (finish != null && day >= finish) return null
    val last = plan.end.lastDay(plan.start)
    if (last != null && day > last) return null
    val number = daysBetween(plan.start, day) + 1
    val total = last?.let { daysBetween(plan.start, it) + 1 }
    return CourseProgress(day = number, total = total)
}

/** The calendar day number of the course and its total calendar days (null for an endless course). */
data class CourseProgress(val day: Int, val total: Int?)

internal fun daysBetween(from: LocalDate, to: LocalDate): Int =
    (to.toEpochDays() - from.toEpochDays()).toInt()

private fun IntakeItem.effectiveLastDay(plan: IntakePlan): LocalDate? {
    val courseLast = plan.end.lastDay(plan.start)
    val finishLast = finishedOn?.minus(DatePeriod(days = 1))
    return when {
        courseLast == null -> finishLast
        finishLast == null -> courseLast
        else -> minOf(courseLast, finishLast)
    }
}

/** The first day of the plan after [day], or null when there is no later plan. */
private fun IntakeItem.nextPlanStart(day: LocalDate): LocalDate? =
    plans.firstOrNull { it.from > day }?.from

/**
 * The next day of [plan]'s repeat after [day], bounded by the end of [plan], a later
 * plan and a finished item. Null when the plan has no more active days.
 */
private fun IntakeItem.nextActiveAfterDay(plan: IntakePlan, day: LocalDate): LocalDate? {
    val candidate = nextActiveInPlan(plan, day)
    val last = effectiveLastDay(plan)
    val bounded = if (last != null && candidate > last) null else candidate
    val nextPlan = nextPlanStart(day)
    return when {
        bounded == null -> nextPlan
        nextPlan != null && nextPlan < bounded -> nextPlan
        else -> bounded
    }
}

/** The first active day of [plan] from the day the plan is used, or null when the course ends first. */
private fun IntakeItem.firstActiveDay(plan: IntakePlan): LocalDate? {
    val from = maxOf(plan.from, plan.start)
    val last = effectiveLastDay(plan)
    if (last != null && from > last) return null
    val candidate = nextActiveInPlan(plan, from)
    return if (last == null || candidate <= last) candidate else null
}

/** The next day with an intake by the rule of [plan], on or after [day]. */
private fun nextActiveInPlan(plan: IntakePlan, day: LocalDate): LocalDate = when (val repeat = plan.repeat) {
    IntakeRepeat.EveryDay -> day

    is IntakeRepeat.Weekdays -> {
        var candidate = day
        while (candidate.dayOfWeek !in repeat.days) {
            candidate = candidate.plus(DatePeriod(days = 1))
        }
        candidate
    }

    is IntakeRepeat.EveryDays -> {
        val offset = daysBetween(plan.start, day)
        val rest = offset % repeat.n
        if (rest == 0) day else day.plus(DatePeriod(days = repeat.n - rest))
    }

    is IntakeRepeat.Breaks -> {
        val cycle = repeat.on + repeat.off
        val index = cycleIndex(plan.start, day, cycle, repeat.unit)
        val onEnd = repeat.unit.add(plan.start, index * cycle + repeat.on)
        if (day < onEnd) day else repeat.unit.add(plan.start, (index + 1) * cycle)
    }
}

private fun IntakeItem.repeatPhase(plan: IntakePlan, day: LocalDate): DayPhase = when (val repeat = plan.repeat) {
    IntakeRepeat.EveryDay -> DayPhase.Active

    is IntakeRepeat.Weekdays ->
        if (day.dayOfWeek in repeat.days) DayPhase.Active else DayPhase.Off

    is IntakeRepeat.EveryDays ->
        if (daysBetween(plan.start, day) % repeat.n == 0) DayPhase.Active else DayPhase.Off

    is IntakeRepeat.Breaks -> {
        val cycle = repeat.on + repeat.off
        val index = cycleIndex(plan.start, day, cycle, repeat.unit)
        val onEnd = repeat.unit.add(plan.start, index * cycle + repeat.on)
        if (day < onEnd) {
            DayPhase.Active
        } else {
            breakPhase(plan, repeat.unit.add(plan.start, (index + 1) * cycle))
        }
    }
}

private fun cycleIndex(start: LocalDate, day: LocalDate, cycle: Int, unit: PeriodUnit): Int {
    if (unit == PeriodUnit.DAY) return daysBetween(start, day) / cycle
    if (unit == PeriodUnit.WEEK) return daysBetween(start, day) / (cycle * 7)
    var index = 0
    while (unit.add(start, (index + 1) * cycle) <= day) index++
    return index
}

private fun IntakeItem.breakPhase(plan: IntakePlan, resumes: LocalDate): DayPhase.Break {
    val last = effectiveLastDay(plan)
    return DayPhase.Break(if (last == null || resumes <= last) resumes else null)
}
