package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.add
import io.github.guluevruslan.bybb.core.intake.lastDay
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** The range of the "every few days" stepper. */
val EVERY_DAYS_RANGE = 2..90

/** The range of the intake and break steppers of "with breaks". */
val BREAK_RANGE = 1..365

/** The choices of the "Repeat" sheet in their order. */
enum class RepeatKind { EVERY_DAY, WEEKDAYS, EVERY_DAYS, BREAKS }

/**
 * The working values of the "Repeat" sheet. Every kind keeps its own values while
 * another kind is selected, so switching back restores them.
 */
data class RepeatSheetDraft(
    val kind: RepeatKind,
    val weekdays: Set<DayOfWeek> = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
    val everyDays: String = "2",
    val breakOn: String = "10",
    val breakOff: String = "5",
    val breakUnit: PeriodUnit = PeriodUnit.DAY,
)

/** The sheet draft that starts from [repeat], other kinds keep their defaults. */
fun newRepeatSheetDraft(repeat: IntakeRepeat): RepeatSheetDraft {
    val base = RepeatSheetDraft(kind = RepeatKind.EVERY_DAY)
    return when (repeat) {
        IntakeRepeat.EveryDay -> base
        is IntakeRepeat.Weekdays -> base.copy(kind = RepeatKind.WEEKDAYS, weekdays = repeat.days)
        is IntakeRepeat.EveryDays -> base.copy(
            kind = RepeatKind.EVERY_DAYS,
            everyDays = repeat.n.toString(),
        )
        is IntakeRepeat.Breaks -> base.copy(
            kind = RepeatKind.BREAKS,
            breakOn = repeat.on.toString(),
            breakOff = repeat.off.toString(),
            breakUnit = repeat.unit,
        )
        is IntakeRepeat.Pack -> base
    }
}

/** Keeps digits only, at most three of them. */
fun cleanSheetNumber(text: String): String {
    val out = StringBuilder()
    for (c in text) {
        if (c in '0'..'9' && out.length < 3) out.append(c)
    }
    return out.toString()
}

/** The number in [text] when it is an integer inside [range], otherwise null. */
fun parseSheetNumber(text: String, range: IntRange): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    if (trimmed.length > 3) return null
    if (trimmed.any { it !in '0'..'9' }) return null
    val value = trimmed.toIntOrNull() ?: return null
    return if (value in range) value else null
}

/** Moves a typed sheet number by [direction] inside [range]; a blank minus stays blank. */
fun stepSheetNumber(text: String, direction: Int, range: IntRange): String {
    val raw = text.trim().takeIf { it.isNotEmpty() && it.all { c -> c in '0'..'9' } }
        ?.toIntOrNull()
    if (raw == null) {
        return if (direction > 0) range.first.toString() else text
    }
    return (raw + direction).coerceIn(range.first, range.last).toString()
}

/** The repeat of the sheet draft, or null when its numbers are wrong. */
fun repeatFromSheet(draft: RepeatSheetDraft): IntakeRepeat? = when (draft.kind) {
    RepeatKind.EVERY_DAY -> IntakeRepeat.EveryDay
    RepeatKind.WEEKDAYS ->
        if (draft.weekdays.isEmpty()) null else IntakeRepeat.Weekdays(draft.weekdays)
    RepeatKind.EVERY_DAYS -> parseSheetNumber(draft.everyDays, EVERY_DAYS_RANGE)
        ?.let { IntakeRepeat.EveryDays(it) }
    RepeatKind.BREAKS -> {
        val on = parseSheetNumber(draft.breakOn, BREAK_RANGE)
        val off = parseSheetNumber(draft.breakOff, BREAK_RANGE)
        if (on == null || off == null) null else IntakeRepeat.Breaks(on, off, draft.breakUnit)
    }
}

/** The three intake days of "every N days" from [start]. */
fun everyDaysDates(start: LocalDate, n: Int): List<LocalDate> =
    (0..2).map { index -> start.plus(DatePeriod(days = index * n)) }

private val RU_MONTHS_GENITIVE = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)

private val EN_MONTHS = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

private fun joinWithAnd(parts: List<String>, andWord: String): String = when (parts.size) {
    0 -> ""
    1 -> parts[0]
    else -> parts.dropLast(1).joinToString(", ") + " $andWord " + parts.last()
}

private fun dayNumbers(days: List<LocalDate>): String =
    joinWithAnd(days.map { it.day.toString() }, "и")

private fun dayNumbersEn(days: List<LocalDate>): String =
    joinWithAnd(days.map { it.day.toString() }, "and")

private fun ruDatesText(dates: List<LocalDate>): String =
    dates.groupBy { it.year to it.month }.values
        .joinToString(", ") { group ->
            "${dayNumbers(group)} ${RU_MONTHS_GENITIVE[group.first().month.ordinal]}"
        }

private fun enDatesText(dates: List<LocalDate>): String =
    dates.groupBy { it.year to it.month }.values
        .joinToString(", ") { group ->
            "${EN_MONTHS[group.first().month.ordinal]} ${dayNumbersEn(group)}"
        }

/** "Приём 26, 28 и 30 декабря" or "Intakes on December 26, 28 and 30". */
fun everyDaysText(start: LocalDate, n: Int, language: String): String {
    val dates = everyDaysDates(start, n)
    return if (language == "ru") {
        "Приём ${ruDatesText(dates)}"
    } else {
        "Intakes on ${enDatesText(dates)}"
    }
}

private fun ruPlural(n: Int, one: String, few: String, many: String): String {
    val lastTwo = n % 100
    val last = n % 10
    return when {
        lastTwo in 11..14 -> many
        last == 1 -> one
        last in 2..4 -> few
        else -> many
    }
}

private fun ruPeriod(count: Int, unit: PeriodUnit): String = when (unit) {
    PeriodUnit.DAY -> "$count ${ruPlural(count, "день", "дня", "дней")}"
    PeriodUnit.WEEK -> "$count ${ruPlural(count, "неделя", "недели", "недель")}"
    PeriodUnit.MONTH -> "$count ${ruPlural(count, "месяц", "месяца", "месяцев")}"
}

private fun enPeriod(count: Int, unit: PeriodUnit): String = when (unit) {
    PeriodUnit.DAY -> if (count == 1) "1 day" else "$count days"
    PeriodUnit.WEEK -> if (count == 1) "1 week" else "$count weeks"
    PeriodUnit.MONTH -> if (count == 1) "1 month" else "$count months"
}

/** The first break day of a cycle of [on] units from [start]. */
fun breakStartDate(start: LocalDate, on: Int, unit: PeriodUnit): LocalDate = unit.add(start, on)

/**
 * "10 дней приёма, 5 дней перерыва, потом снова. Перерыв с 5 января." or
 * "10 days of intake, 5 days of break, then again. The break starts on January 5."
 */
fun breaksText(
    start: LocalDate,
    on: Int,
    off: Int,
    unit: PeriodUnit,
    language: String,
): String {
    val breakStart = formatLongDate(breakStartDate(start, on, unit), language)
    return if (language == "ru") {
        "${ruPeriod(on, unit)} приёма, ${ruPeriod(off, unit)} перерыва, потом снова. " +
            "Перерыв с $breakStart."
    } else {
        "${enPeriod(on, unit)} of intake, ${enPeriod(off, unit)} of break, then again. " +
            "The break starts on $breakStart."
    }
}

/** The 42 bars of the days strip: true for an intake day and false for a break day. */
fun breakStripDays(on: Int, off: Int): List<Boolean> {
    val cycle = on + off
    if (cycle <= 0) return List(42) { false }
    return List(42) { index -> index % cycle < on }
}

/** The line under the stepper of "every few days" or "with breaks", or null when wrong. */
fun repeatSheetPreviewText(draft: RepeatSheetDraft, start: LocalDate, language: String): String? =
    when (draft.kind) {
        RepeatKind.EVERY_DAYS -> parseSheetNumber(draft.everyDays, EVERY_DAYS_RANGE)
            ?.let { n -> everyDaysText(start, n, language) }
        RepeatKind.BREAKS -> {
            val on = parseSheetNumber(draft.breakOn, BREAK_RANGE)
            val off = parseSheetNumber(draft.breakOff, BREAK_RANGE)
            if (on == null || off == null) {
                null
            } else {
                breaksText(start, on, off, draft.breakUnit, language)
            }
        }
        else -> null
    }

/** The choices of the "How long to take" sheet in their order. */
enum class CourseKind { NO_END, LENGTH, UNTIL }

/** Which date the calendar of the sheet changes. */
enum class CourseCalendar { START, UNTIL }

/**
 * The working values of the "How long to take" sheet. Every kind keeps its own values
 * while another kind is selected.
 */
data class CourseSheetDraft(
    val kind: CourseKind,
    val start: LocalDate,
    val length: String = "30",
    val unit: PeriodUnit = PeriodUnit.DAY,
    val until: LocalDate,
    val calendar: CourseCalendar? = null,
)

/** The sheet draft that starts from the course [start] and [end]. */
fun newCourseSheetDraft(start: LocalDate, end: CourseEnd): CourseSheetDraft {
    val base = CourseSheetDraft(
        kind = CourseKind.NO_END,
        start = start,
        length = "30",
        unit = PeriodUnit.DAY,
        until = start.plus(DatePeriod(days = 30)),
    )
    return when (end) {
        CourseEnd.Never -> base
        is CourseEnd.Length -> base.copy(
            kind = CourseKind.LENGTH,
            length = end.count.toString(),
            unit = end.unit,
        )
        is CourseEnd.Until -> base.copy(
            kind = CourseKind.UNTIL,
            until = if (end.day < start) start else end.day,
        )
    }
}

/** The allowed limits of a course length in [unit]. */
fun courseLengthRange(unit: PeriodUnit): IntRange = when (unit) {
    PeriodUnit.DAY -> 1..365
    PeriodUnit.WEEK -> 1..104
    PeriodUnit.MONTH -> 1..36
}

/** The end of the course of the sheet draft, or null when its number is wrong. */
fun courseEndFromSheet(draft: CourseSheetDraft): CourseEnd? = when (draft.kind) {
    CourseKind.NO_END -> CourseEnd.Never
    CourseKind.LENGTH -> parseSheetNumber(draft.length, courseLengthRange(draft.unit))
        ?.let { CourseEnd.Length(it, draft.unit) }
    CourseKind.UNTIL -> if (draft.until < draft.start) null else CourseEnd.Until(draft.until)
}

/** Changes the unit of the course length, cutting a value above the new limit. */
fun courseSheetWithUnit(draft: CourseSheetDraft, unit: PeriodUnit): CourseSheetDraft {
    if (draft.unit == unit) return draft
    val limit = courseLengthRange(unit).last
    val value = draft.length.trim().takeIf { it.isNotEmpty() && it.all { c -> c in '0'..'9' } }
        ?.toIntOrNull()
    val length = if (value != null && value > limit) limit.toString() else draft.length
    return draft.copy(unit = unit, length = length)
}

/** Moves the start of the sheet; an end date before it moves to the start. */
fun courseSheetWithStart(draft: CourseSheetDraft, day: LocalDate): CourseSheetDraft {
    val until = if (draft.until < day) day else draft.until
    return draft.copy(start = day, until = until)
}

/** Moves the end date of the sheet; a day before the start is ignored. */
fun courseSheetWithUntil(draft: CourseSheetDraft, day: LocalDate): CourseSheetDraft =
    if (day < draft.start) draft else draft.copy(until = day)

/** The days the start calendar allows: a year back and a year ahead of [today]. */
fun courseStartRange(today: LocalDate): ClosedRange<LocalDate> =
    today.minus(DatePeriod(years = 1))..today.plus(DatePeriod(years = 1))

/** The days the end date calendar allows: not before the start, up to a year ahead. */
fun courseUntilRange(start: LocalDate, today: LocalDate): ClosedRange<LocalDate> {
    val last = today.plus(DatePeriod(years = 1))
    return start..if (last < start) start else last
}

/** A date with the year when it is not the year of [today]. */
fun courseDateText(day: LocalDate, today: LocalDate, language: String): String {
    val date = formatLongDate(day, language)
    return if (day.year == today.year) {
        date
    } else if (language == "ru") {
        "$date ${day.year}"
    } else {
        "$date, ${day.year}"
    }
}

/** The start row value: "Сегодня" / "Today" or the date. */
fun startDateText(start: LocalDate, today: LocalDate, language: String): String =
    if (start == today) {
        if (language == "ru") "Сегодня" else "Today"
    } else {
        courseDateText(start, today, language)
    }

/** "Последний приём 24 января." or "The last intake is on January 24.". */
fun courseLengthText(
    start: LocalDate,
    count: Int,
    unit: PeriodUnit,
    language: String,
): String {
    val last = CourseEnd.Length(count, unit).lastDay(start) ?: start
    val date = formatLongDate(last, language)
    return if (language == "ru") {
        "Последний приём $date."
    } else {
        "The last intake is on $date."
    }
}
