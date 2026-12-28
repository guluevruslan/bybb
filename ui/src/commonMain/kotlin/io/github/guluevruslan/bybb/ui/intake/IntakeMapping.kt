package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeLine
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.intakeDay
import io.github.guluevruslan.bybb.core.intake.nextIntakeDay
import io.github.guluevruslan.bybb.core.intake.phaseOn
import io.github.guluevruslan.bybb.ui.food.FIRST_FOOD_DAY
import io.github.guluevruslan.bybb.ui.common.russianPlural
import io.github.guluevruslan.bybb.ui.food.dayTitle
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/** The largest dose in thousandths of the item unit: 100000 units. */
const val MAX_INTAKE_AMOUNT_MILLI = 100_000_000

/** How far the day and month arrows go into the future. */
const val INTAKE_MONTHS_AHEAD = 12

/** The last day the intake screens allow: 12 months after [today]. */
fun intakeFutureDayLimit(today: LocalDate): LocalDate = today.plus(DatePeriod(months = INTAKE_MONTHS_AHEAD))

/** The last month the intake calendars allow: 12 months after the month of [today]. */
fun intakeFutureMonthLimit(today: LocalDate): YearMonth =
    YearMonth.of(intakeFutureDayLimit(today))

internal fun ruPeriod(count: Int, unit: PeriodUnit): String = when (unit) {
    PeriodUnit.DAY -> "$count ${russianPlural(count, "день", "дня", "дней")}"
    PeriodUnit.WEEK -> "$count ${russianPlural(count, "неделя", "недели", "недель")}"
    PeriodUnit.MONTH -> "$count ${russianPlural(count, "месяц", "месяца", "месяцев")}"
}

internal fun enPeriod(count: Int, unit: PeriodUnit): String = when (unit) {
    PeriodUnit.DAY -> if (count == 1) "1 day" else "$count days"
    PeriodUnit.WEEK -> if (count == 1) "1 week" else "$count weeks"
    PeriodUnit.MONTH -> if (count == 1) "1 month" else "$count months"
}

/** The count of planned intakes of a future day: "По плану: 2 приёма" / "Planned: 2 intakes". */
fun intakePlannedText(count: Int, language: String): String = if (language == "ru") {
    "По плану: $count ${russianPlural(count, "приём", "приёма", "приёмов")}"
} else {
    "Planned: $count ${if (count == 1) "intake" else "intakes"}"
}

/** The spoken part of a future cell: "по плану 2 приёма" / "2 intakes planned". */
fun intakePlannedPhrase(count: Int, language: String): String = if (language == "ru") {
    "по плану $count ${russianPlural(count, "приём", "приёма", "приёмов")}"
} else {
    "$count ${if (count == 1) "intake" else "intakes"} planned"
}

internal val RU_MONTHS_FULL = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)

internal val EN_MONTHS_FULL = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

/** A planned time as "08:05". */
fun formatIntakeTime(time: LocalTime): String =
    "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"

/** The dose in thousandths of the unit as text without a unit: 1500 -> "1,5" in Russian. */
fun formatIntakeAmount(amountMilli: Int, language: String): String {
    val whole = amountMilli / 1000
    val fraction = amountMilli % 1000
    if (fraction == 0) return whole.toString()
    val fracText = fraction.toString().padStart(3, '0').trimEnd('0')
    val separator = if (language == "ru") "," else "."
    return "$whole$separator$fracText"
}

/**
 * Parses a typed dose with at most 3 fractional digits into thousandths of the unit.
 * Null when the text is empty, not a number, zero or above 100000 units.
 */
fun parseIntakeAmount(text: String): Int? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    val normalized = trimmed.replace(',', '.')
    if (normalized.count { it == '.' } > 1) return null
    val parts = normalized.split('.')
    if (parts.size > 2) return null
    val wholeText = parts[0]
    val fracText = if (parts.size == 2) parts[1] else ""
    if (wholeText.any { it !in '0'..'9' }) return null
    if (fracText.any { it !in '0'..'9' }) return null
    if (wholeText.isEmpty() && fracText.isEmpty()) return null
    if (fracText.length > 3) return null
    val whole = if (wholeText.isEmpty()) 0L else wholeText.toLongOrNull() ?: return null
    if (whole > 100_000L) return null
    val padded = fracText.padEnd(3, '0')
    val fraction = if (padded.isEmpty()) 0 else padded.toInt()
    val total = whole * 1000L + fraction
    if (total !in 1L..MAX_INTAKE_AMOUNT_MILLI.toLong()) return null
    return total.toInt()
}

/** Keeps digits and one decimal separator, at most 3 fractional and 6 integer digits. */
fun cleanIntakeAmountInput(
    text: String,
    language: String = "ru",
    digitsOnly: Boolean = false,
): String {
    val separator = if (language == "ru") ',' else '.'
    val out = StringBuilder()
    var seenSeparator = false
    var decimals = 0
    var intDigits = 0
    for (c in text) {
        if (c in '0'..'9') {
            if (seenSeparator) {
                if (decimals < 3) {
                    out.append(c)
                    decimals += 1
                }
            } else if (intDigits < 6) {
                out.append(c)
                intDigits += 1
            }
        } else if (c == ',' || c == '.') {
            if (digitsOnly) break
            if (!seenSeparator) {
                seenSeparator = true
                out.append(separator)
            }
        }
    }
    return out.toString()
}

/** The step of a dose stepper in thousandths of the unit. */
fun intakeDoseStep(unit: DoseUnit): Int = when (unit) {
    DoseUnit.CAPSULE -> 1_000
    DoseUnit.TABLET, DoseUnit.ML, DoseUnit.G -> 500
    DoseUnit.DROP -> 1_000
    DoseUnit.MG -> 50_000
    DoseUnit.IU -> 100_000
}

/**
 * Moves the dose text by one step. Minus never goes below one step; a value below one
 * step stays unchanged. A capsule is whole: a stored fraction steps to the next whole
 * number in either direction.
 */
fun stepIntakeAmount(text: String, unit: DoseUnit, direction: Int, language: String): String {
    val parsed = parseIntakeAmount(text)
    val current = parsed ?: 0
    val step = intakeDoseStep(unit)
    if (unit == DoseUnit.CAPSULE) {
        if (parsed == null && direction < 0) return text
        val next = if (direction < 0) {
            val lower = if (current % step == 0) current - step else (current / step) * step
            lower.coerceAtLeast(step)
        } else {
            val upper = if (current % step == 0) current + step else ((current / step) + 1) * step
            upper.coerceAtMost(MAX_INTAKE_AMOUNT_MILLI)
        }
        return formatIntakeAmount(next, language)
    }
    val next = if (direction < 0) {
        if (current < step) return text
        (current - step).coerceAtLeast(step)
    } else {
        (current + step).coerceAtMost(MAX_INTAKE_AMOUNT_MILLI)
    }
    return formatIntakeAmount(next, language)
}

/** Rounds a dose up to whole units, at least one; unreadable text stays as it is. */
fun roundDoseUpToWhole(text: String): String {
    val milli = parseIntakeAmount(text) ?: return text
    val whole = ((milli + 999) / 1000).coerceAtLeast(1)
    return whole.toString()
}

private data class DoseForms(
    val one: String,
    val few: String,
    val many: String,
    val fraction: String,
)

private fun russianDoseForm(amountMilli: Int, forms: DoseForms): String {
    if (amountMilli % 1000 != 0) return forms.fraction
    val count = amountMilli / 1000
    return russianPlural(count, forms.one, forms.few, forms.many)
}

/** The word of a dose unit for a value in thousandths: "1 капсула", "2 капсулы", "0,5 таблетки". */
fun doseWord(unit: DoseUnit, amountMilli: Int, language: String): String {
    if (language == "ru") {
        return when (unit) {
            DoseUnit.CAPSULE ->
                russianDoseForm(amountMilli, DoseForms("капсула", "капсулы", "капсул", "капсулы"))
            DoseUnit.TABLET ->
                russianDoseForm(amountMilli, DoseForms("таблетка", "таблетки", "таблеток", "таблетки"))
            DoseUnit.MG -> "мг"
            DoseUnit.G -> "г"
            DoseUnit.ML -> "мл"
            DoseUnit.DROP ->
                russianDoseForm(amountMilli, DoseForms("капля", "капли", "капель", "капли"))
            DoseUnit.IU -> "МЕ"
        }
    }
    return when (unit) {
        DoseUnit.CAPSULE -> if (amountMilli <= 1000) "capsule" else "capsules"
        DoseUnit.TABLET -> if (amountMilli <= 1000) "tablet" else "tablets"
        DoseUnit.MG -> "mg"
        DoseUnit.G -> "g"
        DoseUnit.ML -> "ml"
        DoseUnit.DROP -> if (amountMilli <= 1000) "drop" else "drops"
        DoseUnit.IU -> "IU"
    }
}

/** The dose with its unit and a non-breaking space: "200 мг", "0,5 таблетки". */
fun doseText(unit: DoseUnit, amountMilli: Int, language: String): String =
    "${formatIntakeAmount(amountMilli, language)}\u00A0${doseWord(unit, amountMilli, language)}"

/** The relation to food as a spoken phrase: "до еды" / "before food"; ANY is "не важно" / "any time". */
fun mealRelationSpoken(relation: MealRelation, language: String): String {
    val ru = language == "ru"
    return when (relation) {
        MealRelation.ANY -> if (ru) "не важно" else "any time"
        MealRelation.BEFORE -> if (ru) "до еды" else "before food"
        MealRelation.WITH -> if (ru) "во время еды" else "with food"
        MealRelation.AFTER -> if (ru) "после еды" else "after food"
    }
}

/** The relation to food, or null when it is not shown. */
fun mealRelationText(relation: MealRelation, language: String): String? =
    if (relation == MealRelation.ANY) null else mealRelationSpoken(relation, language)

/**
 * The relation to food of planned [times] as one phrase. One relation for all times is
 * shown once; different relations are shown next to their times:
 * "08:00 до еды, 14:00 после еды". Null when no time has a relation.
 */
fun intakeTimesMealText(times: List<IntakeTime>, language: String): String? {
    val relations = times.map { it.meal }.distinct()
    if (relations.all { it == MealRelation.ANY }) return null
    if (relations.size == 1) return mealRelationSpoken(relations.single(), language)
    return times.mapNotNull { time ->
        mealRelationText(time.meal, language)?.let { relation ->
            "${formatIntakeTime(time.time)} $relation"
        }
    }.joinToString(", ").ifEmpty { null }
}

/** The mark of an intake as text: "Принято в 08:12", "Пропущено", "Не отмечено" or null while waiting. */
fun intakeMarkText(
    mark: IntakeMark,
    takenAt: LocalDateTime?,
    day: LocalDate,
    language: String,
): String? {
    val ru = language == "ru"
    return when (mark) {
        IntakeMark.TAKEN -> {
            if (takenAt != null) {
                val time = formatIntakeTime(takenAt.time)
                val date = if (takenAt.date != day) {
                    ", ${formatLongDate(takenAt.date, language)}"
                } else {
                    ""
                }
                if (ru) {
                    "Принято в $time$date"
                } else {
                    "Taken at $time$date"
                }
            } else if (ru) {
                "Принято"
            } else {
                "Taken"
            }
        }
        IntakeMark.SKIPPED -> if (ru) "Пропущено" else "Skipped"
        IntakeMark.UNMARKED -> if (ru) "Не отмечено" else "Not marked"
        IntakeMark.WAITING -> null
    }
}

/** The dose and the relation to food of an intake: "1 таблетка, до еды". */
fun intakeLineDetails(line: IntakeLine, language: String): String {
    val parts = mutableListOf<String>()
    parts += doseText(line.item.unit, line.amountMilli, language)
    mealRelationText(line.meal, language)?.let { parts += it }
    return parts.joinToString(", ")
}

/** The second line of an intake row: dose, relation to food and the mark. */
fun intakeLineSubtitle(line: IntakeLine, day: LocalDate, language: String): String {
    val parts = mutableListOf<String>()
    parts += doseText(line.item.unit, line.amountMilli, language)
    val marked = line.mark == IntakeMark.TAKEN || line.mark == IntakeMark.SKIPPED
    if (!marked) {
        mealRelationText(line.meal, language)?.let { parts += it }
    }
    val markText = intakeMarkText(line.mark, line.takenAt, day, language)
    val head = parts.joinToString(", ")
    return if (markText != null) "$head. $markText" else head
}

/** The text of a day without intakes: today or any other day. */
fun intakeEmptyDayText(day: LocalDate, today: LocalDate, language: String): String {
    val ru = language == "ru"
    return if (day == today) {
        if (ru) "Сегодня приёмов нет" else "No intakes today"
    } else {
        if (ru) "В этот день приёмов нет" else "There are no intakes on this day"
    }
}

/** One intake row of the day. */
data class IntakeRowView(
    val itemId: String,
    val name: String,
    val time: LocalTime,
    val amountMilli: Int,
    val mark: IntakeMark,
    val takenAt: LocalDateTime?,
    val subtitle: String,
    val markDescription: String,
    val amountText: String,
)

/** The intakes of one planned time. */
data class IntakeGroupView(
    val time: LocalTime,
    val heading: String,
    val canTakeAll: Boolean,
    val rows: List<IntakeRowView>,
)

/** The summary card of the day. */
data class IntakeSummaryView(
    val label: String,
    val countText: String,
    val bars: List<Float>,
)

/** The card of a day without intakes. */
data class IntakeEmptyDayView(
    val text: String,
    val nextText: String?,
)

/** Everything the day screen shows. */
data class IntakeDayView(
    val day: LocalDate,
    val today: LocalDate,
    val title: String,
    val canPrevious: Boolean,
    val canNext: Boolean,
    val isEmptyList: Boolean,
    val summary: IntakeSummaryView?,
    val emptyDay: IntakeEmptyDayView?,
    val groups: List<IntakeGroupView>,
    val future: Boolean = false,
    val plannedText: String? = null,
    val showBackToToday: Boolean = false,
)

/** Everything the sheet of one intake shows. */
data class IntakeSheetView(
    val itemId: String,
    val name: String,
    val whenText: String,
    val unit: DoseUnit,
    val amountValid: Boolean,
    val timeText: String,
    val showTime: Boolean,
    val hasMark: Boolean,
    val skipAmountMilli: Int,
    val canEdit: Boolean = true,
)

internal fun formatLongDate(day: LocalDate, language: String): String =
    if (language == "ru") {
        "${day.day} ${RU_MONTHS_FULL[day.month.ordinal]}"
    } else {
        "${EN_MONTHS_FULL[day.month.ordinal]} ${day.day}"
    }

private fun rowView(line: IntakeLine, day: LocalDate, language: String): IntakeRowView {
    val ru = language == "ru"
    val name = line.item.name
    val markDescription = if (line.mark == IntakeMark.TAKEN) {
        if (ru) "Снять отметку: $name" else "Remove mark: $name"
    } else {
        if (ru) "Отметить: $name" else "Mark: $name"
    }
    return IntakeRowView(
        itemId = line.item.id,
        name = name,
        time = line.time,
        amountMilli = line.amountMilli,
        mark = line.mark,
        takenAt = line.takenAt,
        subtitle = intakeLineSubtitle(line, day, language),
        markDescription = markDescription,
        amountText = formatIntakeAmount(line.amountMilli, language),
    )
}

/** Builds the day screen view from the items, the records of the day, the day and today. */
fun intakeDayView(
    items: List<IntakeItem>,
    records: List<IntakeRecord>,
    day: LocalDate,
    today: LocalDate,
    language: String,
): IntakeDayView {
    val ru = language == "ru"
    val title = dayTitle(day, today, language)
    val future = day > today
    val canPrevious = day > FIRST_FOOD_DAY
    val canNext = day < intakeFutureDayLimit(today)
    val showBackToToday = day != today
    if (items.isEmpty()) {
        return IntakeDayView(
            day = day,
            today = today,
            title = title,
            canPrevious = canPrevious,
            canNext = canNext,
            isEmptyList = true,
            summary = null,
            emptyDay = null,
            groups = emptyList(),
            future = future,
            plannedText = null,
            showBackToToday = showBackToToday,
        )
    }
    val lines = intakeDay(items, records, day, today)
    val groups = lines.groupBy { it.time }.map { (time, groupLines) ->
        val rows = groupLines.map { line -> rowView(line, day, language) }
        val open = rows.count { it.mark == IntakeMark.UNMARKED || it.mark == IntakeMark.WAITING }
        IntakeGroupView(
            time = time,
            heading = formatIntakeTime(time),
            canTakeAll = !future && open >= 2,
            rows = rows,
        )
    }
    val summary = if (future || lines.isEmpty()) {
        null
    } else {
        val taken = lines.count { it.mark == IntakeMark.TAKEN }
        val total = lines.size
        val bars = if (total > 12) {
            listOf(taken.toFloat() / total)
        } else {
            lines.map { if (it.mark == IntakeMark.TAKEN) 1f else 0f }
        }
        IntakeSummaryView(
            label = if (ru) "Принято" else "Taken",
            countText = if (ru) "$taken из $total" else "$taken of $total",
            bars = bars,
        )
    }
    val plannedText = if (future && lines.isNotEmpty()) {
        intakePlannedText(lines.size, language)
    } else {
        null
    }
    val emptyDay = if (lines.isEmpty()) {
        val text = intakeEmptyDayText(day, today, language)
        val nextText = if (day == today) {
            val tomorrow = LocalDate.fromEpochDays(today.toEpochDays() + 1)
            val next = items.mapNotNull { it.nextIntakeDay(tomorrow) }.minOrNull()
            next?.let { date ->
                val formatted = formatLongDate(date, language)
                if (ru) "Следующий приём $formatted" else "Next intake: $formatted"
            }
        } else {
            null
        }
        IntakeEmptyDayView(text = text, nextText = nextText)
    } else {
        null
    }
    return IntakeDayView(
        day = day,
        today = today,
        title = title,
        canPrevious = canPrevious,
        canNext = canNext,
        isEmptyList = false,
        summary = summary,
        emptyDay = emptyDay,
        groups = groups,
        future = future,
        plannedText = plannedText,
        showBackToToday = showBackToToday,
    )
}

/** Builds the sheet view of one intake from the draft, the items and the records. */
fun intakeSheetView(
    draft: IntakeSheetDraft,
    items: List<IntakeItem>,
    records: List<IntakeRecord>,
    today: LocalDate,
    language: String,
): IntakeSheetView? {
    val item = items.firstOrNull { it.id == draft.itemId } ?: return null
    val lines = intakeDay(items, records, draft.day, today)
    val line = lines.firstOrNull { it.item.id == draft.itemId && it.time == draft.time }
    val parsed = parseIntakeAmount(draft.amount)
    val hasMark = line?.mark == IntakeMark.TAKEN || line?.mark == IntakeMark.SKIPPED
    val skipAmount = line?.amountMilli ?: parsed ?: 1
    val timeText = formatIntakeTime(draft.takenAt ?: draft.time)
    val baseWhen = "${dayTitle(draft.day, today, language)}, ${formatIntakeTime(draft.time)}"
    val relation = line?.let { mealRelationText(it.meal, language) }
    val whenText = if (relation != null) "$baseWhen, $relation" else baseWhen
    return IntakeSheetView(
        itemId = item.id,
        name = item.name,
        whenText = whenText,
        unit = item.unit,
        amountValid = parsed != null,
        timeText = timeText,
        showTime = draft.day <= today,
        hasMark = hasMark,
        skipAmountMilli = skipAmount,
        canEdit = item.phaseOn(today) !is DayPhase.Finished,
    )
}
