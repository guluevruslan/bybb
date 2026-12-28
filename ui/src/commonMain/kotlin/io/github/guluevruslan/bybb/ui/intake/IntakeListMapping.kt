package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.courseDay
import io.github.guluevruslan.bybb.core.intake.finishedLastDay
import io.github.guluevruslan.bybb.core.intake.intakeDay
import io.github.guluevruslan.bybb.core.intake.lastDay
import io.github.guluevruslan.bybb.core.intake.phaseOn
import io.github.guluevruslan.bybb.ui.common.russianPlural
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/** One row of the list of items. */
data class IntakeListRowView(
    val itemId: String,
    val name: String,
    val subtitle: String,
)

/** One section of the list, shown only when it has rows. */
data class IntakeListSectionView(
    val title: String,
    val rows: List<IntakeListRowView>,
)

/** Everything the list page shows. */
data class IntakeListView(
    val title: String,
    val sections: List<IntakeListSectionView>,
    val isEmpty: Boolean,
)

private val RU_MONTHS_NOMINATIVE = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
)

private val RU_WEEKDAYS = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")
private val EN_WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

private fun orderedWeekdays(days: Set<DayOfWeek>): List<DayOfWeek> =
    DayOfWeek.values().filter { it in days }

/** The repeat as the list and the item card show it, starting in lower case. */
fun intakeListRepeatText(repeat: IntakeRepeat, language: String): String {
    val ru = language == "ru"
    return when (repeat) {
        IntakeRepeat.EveryDay -> if (ru) "каждый день" else "every day"
        is IntakeRepeat.Weekdays -> {
            val days = orderedWeekdays(repeat.days)
            if (ru) {
                "по " + days.joinToString(", ") { RU_WEEKDAYS[it.ordinal] }
            } else {
                "on " + days.joinToString(", ") { EN_WEEKDAYS[it.ordinal] }
            }
        }
        is IntakeRepeat.EveryDays ->
            if (ru) "раз в ${ruPeriod(repeat.n, PeriodUnit.DAY)}"
            else "every ${enPeriod(repeat.n, PeriodUnit.DAY)}"
        is IntakeRepeat.Breaks -> if (ru) {
            "${ruPeriod(repeat.on, repeat.unit)} через ${repeat.off}"
        } else {
            "${enPeriod(repeat.on, repeat.unit)} on, ${repeat.off} off"
        }
    }
}

private fun doseAtTime(unit: DoseUnit, amountMilli: Int, time: LocalTime, language: String): String {
    val at = if (language == "ru") "в ${formatIntakeTime(time)}" else "at ${formatIntakeTime(time)}"
    return "${doseText(unit, amountMilli, language)} $at"
}

private fun timesCount(count: Int, language: String): String =
    if (language == "ru") {
        "$count\u00A0${russianPlural(count, "раз", "раза", "раз")} в день"
    } else {
        "$count\u00A0times a day"
    }

/** The second line of an item that has an intake, a day off or is before its start today. */
fun intakeListActiveSubtitle(
    item: IntakeItem,
    phase: DayPhase,
    today: LocalDate,
    language: String,
): String {
    if (phase is DayPhase.Before) {
        val date = formatLongDate(phase.starts, language)
        return if (language == "ru") "С $date" else "From $date"
    }
    val plan = item.newestPlan
    val repeat = plan.repeat
    val times = plan.times
    val baseTime = if (times.size == 1) {
        doseAtTime(item.unit, times[0].amountMilli, times[0].time, language)
    } else {
        timesCount(times.size, language)
    }
    val mealText = intakeTimesMealText(times, language)
    val timePart = if (mealText != null) "$baseTime, $mealText" else baseTime
    val progress = if (plan.end != CourseEnd.Never) item.courseDay(today) else null
    val suffix = if (progress != null) {
        if (language == "ru") {
            ". День ${progress.day} из ${progress.total}"
        } else {
            ". Day ${progress.day} of ${progress.total}"
        }
    } else {
        ", ${intakeListRepeatText(repeat, language)}"
    }
    return timePart + suffix
}

private fun courseRangeText(start: LocalDate, last: LocalDate, language: String): String {
    val ru = language == "ru"
    val sameMonth = start.year == last.year && start.month == last.month
    val sameYear = start.year == last.year
    return when {
        sameMonth -> {
            val month = if (ru) {
                RU_MONTHS_FULL[start.month.ordinal]
            } else {
                EN_MONTHS_FULL[start.month.ordinal]
            }
            if (ru) "${start.day}-${last.day} $month" else "$month ${start.day}-${last.day}"
        }
        sameYear -> {
            val fromMonth = if (ru) {
                RU_MONTHS_FULL[start.month.ordinal]
            } else {
                EN_MONTHS_FULL[start.month.ordinal]
            }
            val toMonth = if (ru) {
                RU_MONTHS_FULL[last.month.ordinal]
            } else {
                EN_MONTHS_FULL[last.month.ordinal]
            }
            if (ru) {
                "${start.day} $fromMonth - ${last.day} $toMonth"
            } else {
                "$fromMonth ${start.day} - $toMonth ${last.day}"
            }
        }
        else -> {
            val fromMonth = if (ru) {
                RU_MONTHS_FULL[start.month.ordinal]
            } else {
                EN_MONTHS_FULL[start.month.ordinal]
            }
            val toMonth = if (ru) {
                RU_MONTHS_FULL[last.month.ordinal]
            } else {
                EN_MONTHS_FULL[last.month.ordinal]
            }
            if (ru) {
                "${start.day} $fromMonth ${start.year} - ${last.day} $toMonth ${last.year}"
            } else {
                "$fromMonth ${start.day}, ${start.year} - $toMonth ${last.day}, ${last.year}"
            }
        }
    }
}

/**
 * The first and last day, inclusive, of the records a finished item needs.
 *
 * The last day includes the finish day when it is not after [today], because a mark
 * made before finishing on that day is kept, and never goes before the first day of
 * the course or beyond [today].
 */
fun finishedItemRange(
    item: IntakeItem,
    phase: DayPhase.Finished,
    today: LocalDate,
): Pair<LocalDate, LocalDate> {
    val start = item.plans.first().start
    val finishDay = item.finishedOn?.takeIf { it <= today }
    val candidate = listOfNotNull(phase.last, finishDay).maxOrNull() ?: today
    val last = minOf(maxOf(candidate, start), today)
    return start to last
}

/** The dates and the counts of a finished item: "1-14 декабря, принято 26 из 28". */
fun intakeFinishedLine(
    item: IntakeItem,
    phase: DayPhase.Finished,
    records: List<IntakeRecord>,
    today: LocalDate,
    language: String,
): String {
    val start = item.plans.first().start
    val rawLast = item.finishedLastDay(phase, records) ?: start
    val last = if (rawLast < start) start else rawLast
    val itemRecords = records.filter { it.itemId == item.id }
    var taken = 0
    var total = 0
    var day = start
    while (day <= last) {
        val lines = intakeDay(listOf(item), itemRecords, day, today)
        taken += lines.count { it.mark == IntakeMark.TAKEN }
        total += lines.size
        day = day.plus(DatePeriod(days = 1))
    }
    val range = courseRangeText(start, last, language)
    return if (language == "ru") {
        "$range, принято $taken из $total"
    } else {
        "$range, taken $taken of $total"
    }
}

/** The line of a state without a current intake: break, pause, before the start or finished. */
fun intakeStateLine(
    item: IntakeItem,
    phase: DayPhase,
    records: List<IntakeRecord>,
    today: LocalDate,
    language: String,
): String = when (phase) {
    is DayPhase.Before -> {
        val date = formatLongDate(phase.starts, language)
        if (language == "ru") "С $date" else "From $date"
    }
    is DayPhase.Break -> {
        val resumes = phase.resumes
        if (resumes == null) {
            if (language == "ru") "До конца приёма" else "Until the last day"
        } else {
            val date = formatLongDate(resumes, language)
            if (language == "ru") "Снова с $date" else "Again from $date"
        }
    }
    is DayPhase.Paused -> if (language == "ru") "На паузе" else "Paused"
    is DayPhase.Finished -> intakeFinishedLine(item, phase, records, today, language)
    else -> ""
}

private fun listRowSubtitle(
    item: IntakeItem,
    phase: DayPhase,
    records: List<IntakeRecord>,
    today: LocalDate,
    language: String,
): String = when (phase) {
    is DayPhase.Active, is DayPhase.Off ->
        intakeListActiveSubtitle(item, phase, today, language)
    else -> intakeStateLine(item, phase, records, today, language)
}

/** Builds the list page from the items and the records of the finished items. */
fun intakeListView(
    items: List<IntakeItem>,
    finishedRecords: List<IntakeRecord>,
    today: LocalDate,
    language: String,
): IntakeListView {
    val ru = language == "ru"
    val phases = items.map { item -> item to item.phaseOn(today) }
    fun rowsFor(predicate: (DayPhase) -> Boolean): List<IntakeListRowView> =
        phases.filter { (_, phase) -> predicate(phase) }.map { (item, phase) ->
            IntakeListRowView(
                itemId = item.id,
                name = item.name,
                subtitle = listRowSubtitle(item, phase, finishedRecords, today, language),
            )
        }
    val now = rowsFor { it is DayPhase.Active || it is DayPhase.Off || it is DayPhase.Before }
    val onBreak = rowsFor { it is DayPhase.Break || it is DayPhase.Paused }
    val finished = rowsFor { it is DayPhase.Finished }
    val sections = buildList {
        if (now.isNotEmpty()) {
            add(IntakeListSectionView(if (ru) "Сейчас" else "Now", now))
        }
        if (onBreak.isNotEmpty()) {
            add(IntakeListSectionView(if (ru) "Перерыв" else "On a break", onBreak))
        }
        if (finished.isNotEmpty()) {
            add(IntakeListSectionView(if (ru) "Закончились" else "Finished", finished))
        }
    }
    return IntakeListView(
        title = if (ru) "Мой список" else "My list",
        sections = sections,
        isEmpty = items.isEmpty(),
    )
}

/** The year and month of [day] as the month heading: "Декабрь 2026". */
fun intakeMonthTitle(year: Int, month: Int, language: String): String {
    val name = if (language == "ru") {
        RU_MONTHS_NOMINATIVE[month - 1]
    } else {
        EN_MONTHS_FULL[month - 1]
    }
    return "$name $year"
}
