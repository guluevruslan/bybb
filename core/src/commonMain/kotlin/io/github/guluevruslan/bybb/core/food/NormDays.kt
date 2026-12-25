package io.github.guluevruslan.bybb.core.food

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** The rule that gives days to a norm. */
sealed interface NormDays {
    data object EveryDay : NormDays

    data class Weekdays(val days: Set<DayOfWeek>) : NormDays {
        init {
            require(days.isNotEmpty()) { "At least one weekday is needed" }
        }
    }

    data class ByTraining(val training: Boolean, val rest: Boolean) : NormDays {
        init {
            require(training || rest) { "A training rule needs training or rest days" }
        }
    }

    data class Dates(val dates: Set<LocalDate>) : NormDays {
        init {
            require(dates.isNotEmpty()) { "At least one date is needed" }
        }
    }

    data object None : NormDays
}

/**
 * A norm of the diary.
 *
 * [taken] grows with time: a norm that got its days later wins the day.
 */
data class Norm(
    val id: String,
    val name: String,
    val color: Int,
    val macros: Macros,
    val mealListId: String,
    val days: NormDays,
    val taken: Long,
)

/** True when [norm] keeps [day]; [isTraining] says whether the day is a training day. */
fun covers(norm: Norm, day: LocalDate, isTraining: Boolean): Boolean = when (val rule = norm.days) {
    NormDays.EveryDay -> true
    is NormDays.Weekdays -> day.dayOfWeek in rule.days
    is NormDays.ByTraining -> if (isTraining) rule.training else rule.rest
    is NormDays.Dates -> day in rule.dates
    NormDays.None -> false
}

/** The norm that owns [day]: of all covering norms the one with the largest taken value. */
fun ownerOf(norms: List<Norm>, day: LocalDate, isTraining: (LocalDate) -> Boolean): Norm? {
    val training = isTraining(day)
    return norms.filter { covers(it, day, training) }.maxByOrNull { it.taken }
}

/** The largest taken value plus one, for a norm that gets its days now. */
fun nextTaken(norms: List<Norm>): Long = (norms.maxOfOrNull { it.taken } ?: 0L) + 1L

/** The days of a clash: shared weekdays, or some days with the nearest date after today. */
sealed interface ClashDays {
    data class Weekdays(val days: Set<DayOfWeek>) : ClashDays
    data class SomeDays(val nearestDate: LocalDate?) : ClashDays
}

data class Clash(val norm: Norm, val days: ClashDays)

/** How far ahead clashes look for the nearest date. */
const val CLASH_DAYS_AHEAD = 62

/**
 * Norms whose days would really go over to [candidate].
 *
 * [candidate] must have a larger taken value than the other norm, the other norm must
 * own the day now (ownership is computed on [norms] as they are, including a stored
 * version of the candidate with the same id), and the candidate must cover the day.
 *
 * When both rules are weekly the shared weekdays not taken by a later rule are listed.
 * Otherwise the result has the flag of some days and the nearest shared date within
 * [CLASH_DAYS_AHEAD] days starting from [today]. When no such date is found, the rules
 * must overlap and no later rule covering all those days may exist.
 */
fun clashes(
    norms: List<Norm>,
    candidate: Norm,
    isTraining: (LocalDate) -> Boolean,
    today: LocalDate,
): List<Clash> {
    if (candidate.days == NormDays.None) return emptyList()
    val result = mutableListOf<Clash>()
    for (other in norms) {
        if (other.id == candidate.id) continue
        if (candidate.taken <= other.taken) continue
        if (other.days == NormDays.None) continue
        val candidateWeekdays = weekdaysOf(candidate.days)
        val otherWeekdays = weekdaysOf(other.days)
        if (candidateWeekdays != null && otherWeekdays != null) {
            val remaining = (candidateWeekdays intersect otherWeekdays).filter { weekday ->
                norms.none { norm ->
                    norm.taken > other.taken && coversWeekdayAlways(norm.days, weekday)
                }
            }.toSet()
            if (remaining.isNotEmpty()) result.add(Clash(other, ClashDays.Weekdays(remaining)))
            continue
        }
        val nearest = nearestClashDate(norms, candidate, other, isTraining, today)
        if (nearest != null) {
            result.add(Clash(other, ClashDays.SomeDays(nearest)))
            continue
        }
        if (!overlapsFromToday(norms, candidate, other, isTraining, today)) continue
        if (losesEverySharedDay(norms, other)) continue
        result.add(Clash(other, ClashDays.SomeDays(null)))
    }
    return result
}

/**
 * Days of [norm] taken for ever by later norms.
 *
 * [weekdays] are the weekdays lost to weekly rules of later norms, [lostToTraining] and
 * [lostToRest] say that every training or every rest day is lost, and [lostDates] is the
 * number of dates from [today] on lost to date rules of later norms, which [norm] covers
 * and which are not already covered by the weekdays, training or rest above.
 */
data class LostDays(
    val weekdays: Set<DayOfWeek>,
    val lostToTraining: Boolean,
    val lostToRest: Boolean,
    val lostDates: Int,
)

/** What [norm] has lost to norms with a larger taken value. */
fun lostDays(
    norm: Norm,
    norms: List<Norm>,
    today: LocalDate,
    isTraining: (LocalDate) -> Boolean,
): LostDays {
    val later = norms.filter { it.id != norm.id && it.taken > norm.taken }
    val allWeekdays = allWeekdays()
    val ownWeekdays = when (val rule = norm.days) {
        NormDays.EveryDay -> allWeekdays
        is NormDays.Weekdays -> rule.days
        is NormDays.ByTraining -> allWeekdays
        is NormDays.Dates -> emptySet()
        NormDays.None -> emptySet()
    }
    val takenWeekdays = mutableSetOf<DayOfWeek>()
    for (other in later) {
        val weekdays = weekdaysOf(other.days)
        if (weekdays != null) takenWeekdays.addAll(weekdays)
    }
    val ownsTraining = when (val rule = norm.days) {
        NormDays.EveryDay -> true
        is NormDays.Weekdays -> true
        is NormDays.ByTraining -> rule.training
        is NormDays.Dates -> false
        NormDays.None -> false
    }
    val ownsRest = when (val rule = norm.days) {
        NormDays.EveryDay -> true
        is NormDays.Weekdays -> true
        is NormDays.ByTraining -> rule.rest
        is NormDays.Dates -> false
        NormDays.None -> false
    }
    val lostToTraining = ownsTraining && later.any { coversAllTraining(it.days) }
    val lostToRest = ownsRest && later.any { coversAllRest(it.days) }
    val lostWeekdays = ownWeekdays intersect takenWeekdays
    val laterDates = mutableSetOf<LocalDate>()
    for (other in later) {
        val dates = other.days as? NormDays.Dates ?: continue
        laterDates.addAll(dates.dates)
    }
    val lostDates = laterDates.count { date ->
        val training = isTraining(date)
        date >= today &&
            covers(norm, date, training) &&
            date.dayOfWeek !in lostWeekdays &&
            !(lostToTraining && training) &&
            !(lostToRest && !training)
    }
    return LostDays(
        weekdays = lostWeekdays,
        lostToTraining = lostToTraining,
        lostToRest = lostToRest,
        lostDates = lostDates,
    )
}

/**
 * Weekdays never covered by weekly rules, and [nothingCovers] is true when no other rule
 * stretches over the free days.
 */
data class FreeWeekdays(val weekdays: Set<DayOfWeek>, val nothingCovers: Boolean)

fun freeWeekdays(norms: List<Norm>): FreeWeekdays {
    val all = allWeekdays()
    val covered = mutableSetOf<DayOfWeek>()
    for (norm in norms) {
        when (val rule = norm.days) {
            NormDays.EveryDay -> covered.addAll(all)
            is NormDays.Weekdays -> covered.addAll(rule.days)
            else -> {}
        }
    }
    val free = all - covered
    val hasOtherRule = norms.any {
        it.days is NormDays.ByTraining || it.days is NormDays.Dates || it.days is NormDays.EveryDay
    }
    return FreeWeekdays(free, free.isNotEmpty() && !hasOtherRule)
}

private fun allWeekdays(): Set<DayOfWeek> = DayOfWeek.values().toSet()

/** All weekdays when [rule] repeats every week, otherwise null. */
private fun weekdaysOf(rule: NormDays): Set<DayOfWeek>? = when (rule) {
    NormDays.EveryDay -> allWeekdays()
    is NormDays.Weekdays -> rule.days
    else -> null
}

/** True when [rule] covers [weekday] on every date. */
private fun coversWeekdayAlways(rule: NormDays, weekday: DayOfWeek): Boolean = when (rule) {
    NormDays.EveryDay -> true
    is NormDays.Weekdays -> weekday in rule.days
    is NormDays.ByTraining -> rule.training && rule.rest
    else -> false
}

/** True when [rule] covers every date or every date that [other] covers. */
private fun coversAllDaysOf(rule: NormDays, other: NormDays): Boolean = when (other) {
    NormDays.EveryDay -> coversEveryDay(rule)
    is NormDays.Weekdays -> when (rule) {
        NormDays.EveryDay -> true
        is NormDays.Weekdays -> rule.days.containsAll(other.days)
        is NormDays.ByTraining -> coversEveryDay(rule)
        else -> false
    }
    is NormDays.ByTraining -> when (rule) {
        NormDays.EveryDay -> true
        is NormDays.Weekdays -> coversEveryDay(rule)
        is NormDays.ByTraining -> (!other.training || rule.training) && (!other.rest || rule.rest)
        else -> false
    }
    else -> false
}

private fun coversEveryDay(rule: NormDays): Boolean = when (rule) {
    NormDays.EveryDay -> true
    is NormDays.Weekdays -> rule.days.size == allWeekdays().size
    is NormDays.ByTraining -> rule.training && rule.rest
    else -> false
}

/** True when a later norm covers every day [other] covers, so [other] owns nothing. */
private fun losesEverySharedDay(norms: List<Norm>, other: Norm): Boolean =
    norms.any { norm -> norm.taken > other.taken && coversAllDaysOf(norm.days, other.days) }

private fun rulesOverlap(
    candidate: NormDays,
    other: NormDays,
    isTraining: (LocalDate) -> Boolean,
    today: LocalDate,
): Boolean {
    if (candidate is NormDays.None || other is NormDays.None) return false
    val candidateWeekdays = weekdaysOf(candidate)
    val otherWeekdays = weekdaysOf(other)
    if (candidateWeekdays != null && otherWeekdays != null) {
        return (candidateWeekdays intersect otherWeekdays).isNotEmpty()
    }
    if (candidate is NormDays.Dates || other is NormDays.Dates) {
        val dates = when {
            candidate is NormDays.Dates && other is NormDays.Dates -> candidate.dates intersect other.dates
            candidate is NormDays.Dates -> candidate.dates
            else -> (other as NormDays.Dates).dates
        }
        return dates.any { date ->
            date >= today && coversRule(candidate, date, isTraining(date)) &&
                coversRule(other, date, isTraining(date))
        }
    }
    if (candidate is NormDays.EveryDay || other is NormDays.EveryDay) return true
    if (candidate is NormDays.Weekdays || other is NormDays.Weekdays) return true
    if (candidate is NormDays.ByTraining && other is NormDays.ByTraining) {
        return (candidate.training && other.training) || (candidate.rest && other.rest)
    }
    return false
}

/**
 * True when the rules share a day from [today] on which [other] still owns the day.
 * Date rules are checked on all their dates from today on, other rules on overlap.
 */
private fun overlapsFromToday(
    norms: List<Norm>,
    candidate: Norm,
    other: Norm,
    isTraining: (LocalDate) -> Boolean,
    today: LocalDate,
): Boolean {
    if (candidate.days !is NormDays.Dates && other.days !is NormDays.Dates) {
        return rulesOverlap(candidate.days, other.days, isTraining, today)
    }
    val dates = when {
        candidate.days is NormDays.Dates && other.days is NormDays.Dates ->
            candidate.days.dates intersect other.days.dates
        candidate.days is NormDays.Dates -> candidate.days.dates
        else -> (other.days as NormDays.Dates).dates
    }
    return dates.any { date ->
        date >= today &&
            covers(candidate, date, isTraining(date)) &&
            covers(other, date, isTraining(date)) &&
            ownerOf(norms, date, isTraining)?.id == other.id
    }
}

private fun nearestClashDate(
    norms: List<Norm>,
    candidate: Norm,
    other: Norm,
    isTraining: (LocalDate) -> Boolean,
    today: LocalDate,
): LocalDate? {
    for (offset in 0..CLASH_DAYS_AHEAD) {
        val day = today.plus(offset, DateTimeUnit.DAY)
        val training = isTraining(day)
        if (!covers(candidate, day, training)) continue
        if (ownerOf(norms, day, isTraining)?.id == other.id) return day
    }
    return null
}

private fun coversRule(rule: NormDays, day: LocalDate, isTraining: Boolean): Boolean = when (rule) {
    NormDays.EveryDay -> true
    is NormDays.Weekdays -> day.dayOfWeek in rule.days
    is NormDays.ByTraining -> if (isTraining) rule.training else rule.rest
    is NormDays.Dates -> day in rule.dates
    NormDays.None -> false
}

private fun coversAllTraining(rule: NormDays): Boolean = when (rule) {
    NormDays.EveryDay -> true
    is NormDays.ByTraining -> rule.training
    is NormDays.Weekdays -> rule.days.size == 7
    else -> false
}

private fun coversAllRest(rule: NormDays): Boolean = when (rule) {
    NormDays.EveryDay -> true
    is NormDays.ByTraining -> rule.rest
    is NormDays.Weekdays -> rule.days.size == 7
    else -> false
}
