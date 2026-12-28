package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** The unit of a dose. */
enum class DoseUnit { CAPSULE, TABLET, MG, G, ML, DROP, IU }

/** How an intake relates to food. */
enum class MealRelation { ANY, BEFORE, WITH, AFTER }

/** The unit of a repeat cycle and of a course length. */
enum class PeriodUnit { DAY, WEEK, MONTH }

/** A time of day with the dose in thousandths of the item unit (500 is half a tablet) and its relation to food. */
data class IntakeTime(
    val time: LocalTime,
    val amountMilli: Int,
    val meal: MealRelation = MealRelation.ANY,
) {
    init {
        require(amountMilli in 1..100_000_000) {
            "amountMilli must be between 1 and 100000000, was $amountMilli"
        }
    }
}

/** How often an item is taken. */
sealed interface IntakeRepeat {
    data object EveryDay : IntakeRepeat

    data class Weekdays(val days: Set<DayOfWeek>) : IntakeRepeat {
        init {
            require(days.isNotEmpty()) { "At least one weekday is needed" }
        }
    }

    data class EveryDays(val n: Int) : IntakeRepeat {
        init {
            require(n in 2..90) { "n must be between 2 and 90, was $n" }
        }
    }

    /** Cycles of [on] units with an intake and [off] units without one. */
    data class Breaks(val on: Int, val off: Int, val unit: PeriodUnit) : IntakeRepeat {
        init {
            require(on in 1..365) { "on must be between 1 and 365, was $on" }
            require(off in 1..365) { "off must be between 1 and 365, was $off" }
        }
    }
}

/** When the course ends. */
sealed interface CourseEnd {
    data object Never : CourseEnd

    data class Length(val count: Int, val unit: PeriodUnit) : CourseEnd {
        init {
            require(count in 1..3650) { "count must be between 1 and 3650, was $count" }
        }
    }

    /** The last day with an intake, inclusive. */
    data class Until(val day: LocalDate) : CourseEnd
}

/**
 * A plan of an item.
 *
 * [from] is the first day on which this plan is used, [start] is day 1 of the cycle and
 * the course; [start] may be before or after [from].
 */
data class IntakePlan(
    val from: LocalDate,
    val start: LocalDate,
    val repeat: IntakeRepeat,
    val end: CourseEnd,
    val times: List<IntakeTime>,
) {
    init {
        require(times.size in 1..12) { "times must have between 1 and 12 entries, was ${times.size}" }
        require(times.zipWithNext().all { (a, b) -> a.time < b.time }) {
            "times must be different and sorted ascending"
        }
        if (end is CourseEnd.Until) {
            require(end.day >= start) { "The end day must not be before the start day" }
        }
    }
}

/** A pause of an item; [to] is the last paused day, null means still paused. */
data class IntakePause(val from: LocalDate, val to: LocalDate? = null) {
    init {
        if (to != null) require(to >= from) { "The pause must not end before it starts" }
    }
}

/**
 * A supplement or vitamin.
 *
 * [plans] are sorted by [IntakePlan.from] and have different [IntakePlan.from] values.
 * [finishedOn] is the first day without intakes.
 */
data class IntakeItem(
    val id: String,
    val name: String,
    val unit: DoseUnit,
    val plans: List<IntakePlan>,
    val pauses: List<IntakePause> = emptyList(),
    val finishedOn: LocalDate? = null,
    val reminder: IntakeReminder = IntakeReminder(),
) {
    init {
        require(plans.isNotEmpty()) { "An item needs at least one plan" }
        require(plans.zipWithNext().all { (a, b) -> a.from < b.from }) {
            "plans must be sorted by from and have different from days"
        }
    }

    /** The last plan with [IntakePlan.from] not after [day], or null before the first plan. */
    fun planOn(day: LocalDate): IntakePlan? = plans.lastOrNull { it.from <= day }

    /** The newest plan, what the person saved last; it may begin after today. */
    val newestPlan: IntakePlan get() = plans.last()
}
