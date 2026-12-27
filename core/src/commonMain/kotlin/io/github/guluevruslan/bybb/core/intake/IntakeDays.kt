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

/** A pill of a pack: [number] from 1 to [total], [empty] when it has no active substance. */
data class PillOfPack(val number: Int, val total: Int, val empty: Boolean) {
    init {
        require(total >= 1) { "total must be positive, was $total" }
        require(number in 1..total) { "number must be between 1 and $total, was $number" }
    }
}

/** What an item has on a day. */
sealed interface DayPhase {
    /** Before the item starts; [starts] is the first day of an intake. */
    data class Before(val starts: LocalDate) : DayPhase

    /** A day with an intake; [pill] is set for a pack. */
    data class Active(val pill: PillOfPack? = null) : DayPhase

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
 * of the course, then the repeat. A pack pill's [PillOfPack.number] is its position in the
 * pack, including empty pills.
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
 * pauses are taken into account; the search is limited to 800 days.
 */
fun IntakeItem.nextIntakeDay(from: LocalDate): LocalDate? {
    var day = from
    repeat(MAX_SEARCH_DAYS) {
        if (phaseOn(day) is DayPhase.Active) return day
        day = day.plus(DatePeriod(days = 1))
    }
    return null
}

/** The number of the calendar day of the course and its total length; null outside a non-pack course. */
fun IntakeItem.courseDay(day: LocalDate): CourseProgress? {
    val plan = planOn(day) ?: return null
    if (plan.repeat is IntakeRepeat.Pack) return null
    if (day < plan.start) return null
    val finish = finishedOn
    if (finish != null && day >= finish) return null
    val last = plan.end.lastDay(plan.start)
    if (last != null && day > last) return null
    val number = daysBetween(plan.start, day) + 1
    val total = last?.let { daysBetween(plan.start, it) + 1 }
    return CourseProgress(day = number, total = total)
}

/**
 * The first day of the next pack after [day]; null for other repeats or when the course
 * ends before it. A pack of a later plan that is already planned starts earlier when its
 * start is before the computed day.
 */
fun IntakeItem.nextPackStart(day: LocalDate): LocalDate? {
    val plan = planOn(day) ?: return null
    val pack = plan.repeat as? IntakeRepeat.Pack ?: return null
    val length = pack.active + pack.empty + pack.off
    val next = if (day < plan.start) {
        plan.start
    } else {
        plan.start.plus(DatePeriod(days = (daysBetween(plan.start, day) / length + 1) * length))
    }
    val last = effectiveLastDay(plan)
    val computed = if (last == null || next <= last) next else null
    val later = plans
        .filter { it.from > day && it.repeat is IntakeRepeat.Pack }
        .minOfOrNull { it.start }
    return when {
        computed == null -> later
        later == null -> computed
        else -> minOf(computed, later)
    }
}

/** The calendar day number of the course and its total calendar days (null for an endless course). */
data class CourseProgress(val day: Int, val total: Int?)

private const val MAX_SEARCH_DAYS = 800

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

/** The first active day of [plan] from the day the plan is used, or null when the course ends first. */
private fun IntakeItem.firstActiveDay(plan: IntakePlan): LocalDate? {
    var day = maxOf(plan.from, plan.start)
    val last = effectiveLastDay(plan)
    repeat(MAX_SEARCH_DAYS) {
        if (last != null && day > last) return null
        if (repeatPhase(plan, day) is DayPhase.Active) return day
        day = day.plus(DatePeriod(days = 1))
    }
    return null
}

private fun IntakeItem.repeatPhase(plan: IntakePlan, day: LocalDate): DayPhase = when (val repeat = plan.repeat) {
    IntakeRepeat.EveryDay -> DayPhase.Active()

    is IntakeRepeat.Weekdays ->
        if (day.dayOfWeek in repeat.days) DayPhase.Active() else DayPhase.Off

    is IntakeRepeat.EveryDays ->
        if (daysBetween(plan.start, day) % repeat.n == 0) DayPhase.Active() else DayPhase.Off

    is IntakeRepeat.Breaks -> {
        val cycle = repeat.on + repeat.off
        val index = cycleIndex(plan.start, day, cycle, repeat.unit)
        val onEnd = repeat.unit.add(plan.start, index * cycle + repeat.on)
        if (day < onEnd) {
            DayPhase.Active()
        } else {
            breakPhase(plan, repeat.unit.add(plan.start, (index + 1) * cycle))
        }
    }

    is IntakeRepeat.Pack -> {
        val length = repeat.active + repeat.empty + repeat.off
        val offset = daysBetween(plan.start, day)
        val position = offset % length
        val total = repeat.active + repeat.empty
        when {
            position < repeat.active ->
                DayPhase.Active(PillOfPack(position + 1, total, empty = false))
            position < total ->
                DayPhase.Active(PillOfPack(position + 1, total, empty = true))
            else -> {
                val next = plan.start.plus(DatePeriod(days = (offset / length + 1) * length))
                breakPhase(plan, next)
            }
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
