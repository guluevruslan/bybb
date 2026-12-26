package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.lastDay
import io.github.guluevruslan.bybb.core.intake.phaseOn
import io.github.guluevruslan.bybb.core.intake.restart
import io.github.guluevruslan.bybb.core.intake.withPlan
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** The largest length of an item name. */
const val INTAKE_NAME_LIMIT = 40

/** The largest number of times a day. */
const val INTAKE_MAX_TIMES = 12

/** One planned time of the editor with the typed dose. */
data class DraftTime(
    val id: Int,
    val time: LocalTime,
    val amount: String,
)

/**
 * The draft of a new or stored item in the editor. [initial] is the copy taken when the
 * editor was opened and [editedTimes] are the times whose dose the person changed.
 */
data class IntakeDraft(
    val itemId: String?,
    val kind: IntakeKind,
    val name: String,
    val unit: DoseUnit,
    val times: List<DraftTime>,
    val meal: MealRelation,
    val repeat: IntakeRepeat,
    val start: LocalDate,
    val end: CourseEnd,
    val initial: IntakeDraft? = null,
    val editedTimes: Set<Int> = emptySet(),
    val restartOnSave: Boolean = false,
    val packScheme: PackScheme? = null,
    val packActive: String = "21",
    val packEmpty: String = "0",
    val packOff: String = "0",
    val packMode: PackMode = PackMode.STARTING,
    val packPill: String = "1",
    val reminder: IntakeReminder = IntakeReminder(),
) {
    /** True when something differs from the copy taken when the editor was opened. */
    val changed: Boolean
        get() {
            val base = initial ?: return false
            return copy(initial = null, editedTimes = emptySet()) !=
                base.copy(initial = null, editedTimes = emptySet())
        }

    /** True when the name is filled and every dose can be read. */
    val canSave: Boolean
        get() = name.isNotBlank() &&
            times.isNotEmpty() &&
            times.all { parseIntakeAmount(it.amount) != null }

    val nameBlank: Boolean get() = name.isBlank()

    val doseInvalid: Boolean get() = times.any { parseIntakeAmount(it.amount) == null }
}

/** The plain starting dose of [unit] as the text of the field (not advice). */
fun startingDose(unit: DoseUnit): String = when (unit) {
    DoseUnit.CAPSULE, DoseUnit.TABLET -> "1"
    DoseUnit.MG -> "100"
    DoseUnit.IU -> "1000"
    DoseUnit.DROP -> "10"
    DoseUnit.ML -> "5"
    DoseUnit.G -> "5"
}

/** The unit of a new item: from the common list, otherwise a capsule or a tablet. */
fun defaultUnit(kind: IntakeKind): DoseUnit =
    if (kind == IntakeKind.MEDICINE) DoseUnit.TABLET else DoseUnit.CAPSULE

/** A new draft with one time at 08:00 and the starting dose of [unit]. */
fun newIntakeDraft(
    kind: IntakeKind,
    name: String,
    today: LocalDate,
    unit: DoseUnit = defaultUnit(kind),
): IntakeDraft {
    val base = IntakeDraft(
        itemId = null,
        kind = kind,
        name = name.take(INTAKE_NAME_LIMIT),
        unit = unit,
        times = listOf(DraftTime(id = 1, time = LocalTime(8, 0), amount = startingDose(unit))),
        meal = MealRelation.ANY,
        repeat = IntakeRepeat.EveryDay,
        start = today,
        end = CourseEnd.Never,
    )
    return base.copy(initial = base)
}

/** The draft of a stored [item], taken from the plan of [today] or the first plan. */
fun intakeDraftFromItem(item: IntakeItem, today: LocalDate, language: String): IntakeDraft {
    val plan = item.planOn(today) ?: item.plans.first()
    val times = plan.times.mapIndexed { index, entry ->
        DraftTime(
            id = index + 1,
            time = entry.time,
            amount = formatIntakeAmount(entry.amountMilli, language),
        )
    }
    val base = IntakeDraft(
        itemId = item.id,
        kind = item.kind,
        name = item.name,
        unit = item.unit,
        times = times,
        meal = item.meal,
        repeat = plan.repeat,
        start = plan.start,
        end = plan.end,
        reminder = item.reminder,
    )
    return base.copy(initial = base)
}

/**
 * The draft of taking a finished [item] again: it starts on [today] and keeps the length
 * of the course or has no end. Saving it restarts the item.
 */
fun takeAgainDraft(item: IntakeItem, today: LocalDate, language: String): IntakeDraft {
    val base = intakeDraftFromItem(item, today, language)
    val plan = item.planOn(today) ?: item.plans.last()
    val end = when (val current = plan.end) {
        is CourseEnd.Length -> current
        else -> CourseEnd.Never
    }
    val raw = base.copy(start = today, end = end, initial = null, restartOnSave = true)
    return raw.copy(initial = raw)
}

/**
 * Switches the unit of a new item. The unit of a stored item cannot change; the times
 * whose dose the person changed keep their text, the others get the starting dose.
 */
fun changeIntakeUnit(draft: IntakeDraft, unit: DoseUnit): IntakeDraft {
    if (draft.itemId != null || draft.unit == unit) return draft
    val dose = startingDose(unit)
    return draft.copy(
        unit = unit,
        times = draft.times.map { time ->
            if (time.id in draft.editedTimes) time else time.copy(amount = dose)
        },
    )
}

/** Changes the dose of one time, cleaning the typed text. */
fun changeDraftAmount(draft: IntakeDraft, id: Int, text: String): IntakeDraft =
    draft.copy(
        times = draft.times.map { time ->
            if (time.id == id) time.copy(amount = cleanIntakeAmountInput(text)) else time
        },
        editedTimes = draft.editedTimes + id,
    )

/** True when another time already sits at [time]. */
fun draftHasTime(draft: IntakeDraft, id: Int, time: LocalTime): Boolean =
    draft.times.any { it.id != id && it.time == time }

/** Moves one time and keeps the list sorted. */
fun changeDraftTime(draft: IntakeDraft, id: Int, time: LocalTime): IntakeDraft =
    draft.copy(
        times = draft.times
            .map { entry -> if (entry.id == id) entry.copy(time = time) else entry }
            .sortedWith(compareBy<DraftTime> { it.time }.thenBy { it.id }),
    )

/** Removes one time; null when it is the only time left. */
fun removeDraftTime(draft: IntakeDraft, id: Int): IntakeDraft? {
    if (draft.times.size <= 1) return null
    if (draft.times.none { it.id == id }) return null
    return draft.copy(
        times = draft.times.filterNot { it.id == id },
        editedTimes = draft.editedTimes - id,
    )
}

/**
 * The time of a new row: the last time plus 6 hours, or when that is past 23:59 or
 * taken, the next free full hour from 08:00. The dose is the dose of the last time.
 * Null when the day already has [INTAKE_MAX_TIMES] times.
 */
fun addDraftTime(draft: IntakeDraft): IntakeDraft? {
    if (draft.times.size >= INTAKE_MAX_TIMES) return null
    val last = draft.times.maxWithOrNull(compareBy<DraftTime> { it.time }.thenBy { it.id })
        ?: return null
    val takenMinutes = draft.times.map { it.time.hour * 60 + it.time.minute }.toSet()
    val lastMinutes = last.time.hour * 60 + last.time.minute
    val candidate = lastMinutes + 6 * 60
    val minutes = if (candidate <= 23 * 60 + 59 && candidate !in takenMinutes) {
        candidate
    } else {
        val freeHour = (8..23).firstOrNull { hour -> hour * 60 !in takenMinutes }
            ?: (0..23).firstOrNull { hour -> hour * 60 !in takenMinutes }
            ?: return null
        freeHour * 60
    }
    val nextId = (draft.times.maxOfOrNull { it.id } ?: 0) + 1
    val added = DraftTime(
        id = nextId,
        time = LocalTime(minutes / 60, minutes % 60),
        amount = last.amount,
    )
    return draft.copy(
        times = (draft.times + added).sortedWith(compareBy<DraftTime> { it.time }.thenBy { it.id }),
    )
}

private fun draftTimes(draft: IntakeDraft): List<IntakeTime> =
    draft.times
        .sortedBy { it.time }
        .map { entry ->
            IntakeTime(
                time = entry.time,
                amountMilli = requireNotNull(parseIntakeAmount(entry.amount)) {
                    "Invalid dose '${entry.amount}' at ${entry.time}"
                },
            )
        }

/**
 * Builds the item to save. A new item has one plan from [IntakeDraft.start]. A stored
 * item keeps its past plans: its name and meal change in place, and a new plan from
 * today (or the day of a plan that has not begun yet) is written only when times,
 * repeat, start or end changed. A finished or paused item restarts from today.
 */
fun toItem(draft: IntakeDraft, stored: IntakeItem?, today: LocalDate): IntakeItem {
    val name = draft.name.trim()
    val times = draftTimes(draft)
    if (stored == null) {
        val plan = IntakePlan(
            from = draft.start,
            start = draft.start,
            repeat = draft.repeat,
            end = draft.end,
            times = times,
        )
        return IntakeItem(
            id = draft.itemId.orEmpty(),
            name = name,
            kind = draft.kind,
            unit = draft.unit,
            meal = draft.meal,
            plans = listOf(plan),
            reminder = draft.reminder,
        )
    }
    val base = stored.planOn(today) ?: stored.plans.first()
    val baseTimes = base.times.map { it.time to it.amountMilli }
    val draftPlanned = times.map { it.time to it.amountMilli }
    val scheduleChanged = draftPlanned != baseTimes ||
        draft.repeat != base.repeat ||
        draft.start != base.start ||
        draft.end != base.end
    if (!scheduleChanged && !draft.restartOnSave) {
        return stored.copy(name = name, meal = draft.meal, reminder = draft.reminder)
    }
    val from = if (base.from > today) base.from else today
    val plan = IntakePlan(
        from = from,
        start = draft.start,
        repeat = draft.repeat,
        end = draft.end,
        times = times,
    )
    val phase = stored.phaseOn(today)
    val needsRestart = draft.restartOnSave ||
        phase is DayPhase.Finished || phase is DayPhase.Paused
    val updated = if (needsRestart) stored.restart(plan) else stored.withPlan(plan)
    return updated.copy(name = name, meal = draft.meal, reminder = draft.reminder)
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

private val RU_WEEKDAYS = listOf("пн", "вт", "ср", "чт", "пт", "сб", "вс")
private val EN_WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

private fun orderedWeekdays(days: Set<DayOfWeek>): List<DayOfWeek> =
    DayOfWeek.values().filter { it in days }

/** The repeat of the editor as text: "Каждый день", "Пн, ср, пт", "Раз в 3 дня". */
fun repeatText(repeat: IntakeRepeat, language: String): String {
    val ru = language == "ru"
    return when (repeat) {
        IntakeRepeat.EveryDay -> if (ru) "Каждый день" else "Every day"
        is IntakeRepeat.Weekdays -> {
            val ordered = orderedWeekdays(repeat.days)
            if (ru) {
                ordered.joinToString(", ") { RU_WEEKDAYS[it.ordinal] }
                    .replaceFirstChar { it.uppercase() }
            } else {
                ordered.joinToString(", ") { EN_WEEKDAYS[it.ordinal] }
            }
        }
        is IntakeRepeat.EveryDays ->
            if (ru) "Раз в ${ruPeriod(repeat.n, PeriodUnit.DAY)}"
            else "Every ${enPeriod(repeat.n, PeriodUnit.DAY)}"
        is IntakeRepeat.Breaks -> if (ru) {
            "${ruPeriod(repeat.on, repeat.unit)} через ${repeat.off}"
        } else {
            "${enPeriod(repeat.on, repeat.unit)} on, ${repeat.off} off"
        }
        is IntakeRepeat.Pack -> {
            val active = ruPeriod(repeat.active, PeriodUnit.DAY)
            val enActive = enPeriod(repeat.active, PeriodUnit.DAY)
            when {
                repeat.off > 0 -> if (ru) "$active через ${repeat.off}" else "$enActive on, ${repeat.off} off"
                repeat.empty > 0 -> if (ru) "$active + ${repeat.empty} пустых" else "$enActive + ${repeat.empty} empty"
                else -> if (ru) active else enActive
            }
        }
    }
}

/** The course of the editor as text: "Без конца", "30 дней", "До 24 января". */
fun courseText(end: CourseEnd, today: LocalDate, language: String): String {
    val ru = language == "ru"
    return when (end) {
        CourseEnd.Never -> if (ru) "Без конца" else "No end"
        is CourseEnd.Length -> if (ru) ruPeriod(end.count, end.unit) else enPeriod(end.count, end.unit)
        is CourseEnd.Until -> {
            val date = formatLongDate(end.day, language)
            if (end.day.year == today.year) {
                if (ru) "До $date" else "Until $date"
            } else {
                if (ru) "До $date ${end.day.year}" else "Until $date, ${end.day.year}"
            }
        }
    }
}

/**
 * The line under "How long to take": "С 26 декабря по 24 января" with an end, or
 * "С 28 декабря" when the start is not today; null otherwise.
 */
fun courseDatesText(start: LocalDate, end: CourseEnd, today: LocalDate, language: String): String? {
    val ru = language == "ru"
    val last = end.lastDay(start)
    if (last != null) {
        val from = formatLongDate(start, language)
        val to = formatLongDate(last, language)
        return if (ru) "С $from по $to" else "From $from to $to"
    }
    if (start == today) return null
    val from = formatLongDate(start, language)
    return if (ru) "С $from" else "From $from"
}

/** Encodes a repeat as one string for save and restore. */
fun encodeRepeat(repeat: IntakeRepeat): String = when (repeat) {
    IntakeRepeat.EveryDay -> "EVERY_DAY"
    is IntakeRepeat.Weekdays ->
        "WEEKDAYS:" + orderedWeekdays(repeat.days).joinToString(",") { it.ordinal.toString() }
    is IntakeRepeat.EveryDays -> "EVERY_DAYS:${repeat.n}"
    is IntakeRepeat.Breaks -> "BREAKS:${repeat.on}:${repeat.off}:${repeat.unit.name}"
    is IntakeRepeat.Pack -> "PACK:${repeat.active}:${repeat.empty}:${repeat.off}"
}

/** Reads a repeat written by [encodeRepeat]; an unknown value gives every day. */
fun decodeRepeat(text: String): IntakeRepeat {
    val parts = text.split(":")
    return runCatching {
        when (parts[0]) {
            "WEEKDAYS" -> {
                val days = parts.getOrNull(1).orEmpty()
                    .split(",")
                    .filter { it.isNotEmpty() }
                    .mapNotNull { index ->
                        val ordinal = index.toIntOrNull() ?: return@mapNotNull null
                        DayOfWeek.values().firstOrNull { it.ordinal == ordinal }
                    }
                    .toSet()
                if (days.isEmpty()) IntakeRepeat.EveryDay else IntakeRepeat.Weekdays(days)
            }
            "EVERY_DAYS" -> IntakeRepeat.EveryDays(parts[1].toInt())
            "BREAKS" -> IntakeRepeat.Breaks(
                on = parts[1].toInt(),
                off = parts[2].toInt(),
                unit = PeriodUnit.valueOf(parts[3]),
            )
            "PACK" -> IntakeRepeat.Pack(
                active = parts[1].toInt(),
                empty = parts[2].toInt(),
                off = parts[3].toInt(),
            )
            else -> IntakeRepeat.EveryDay
        }
    }.getOrDefault(IntakeRepeat.EveryDay)
}

/** Encodes the end of a course as one string for save and restore. */
fun encodeCourseEnd(end: CourseEnd): String = when (end) {
    CourseEnd.Never -> "NEVER"
    is CourseEnd.Length -> "LENGTH:${end.count}:${end.unit.name}"
    is CourseEnd.Until -> "UNTIL:${end.day}"
}

/** Reads a course end written by [encodeCourseEnd]; null when it cannot be read. */
fun decodeCourseEnd(text: String): CourseEnd? {
    val parts = text.split(":")
    return runCatching {
        when (parts[0]) {
            "NEVER" -> CourseEnd.Never
            "LENGTH" -> CourseEnd.Length(parts[1].toInt(), PeriodUnit.valueOf(parts[2]))
            "UNTIL" -> CourseEnd.Until(LocalDate.parse(parts[1]))
            else -> null
        }
    }.getOrNull()
}

/** Names the person already used of [items] that match [query]. */
fun usedIntakeItems(items: List<IntakeItem>, query: String): List<IntakeItem> {
    val queryWords = intakeWords(query)
    if (queryWords.isEmpty()) return emptyList()
    return items.filter { item ->
        (item.kind == IntakeKind.SUPPLEMENT || item.kind == IntakeKind.MEDICINE) &&
            intakeNameMatches(item.name, queryWords)
    }
}

internal fun intakeNameMatches(name: String, queryWords: List<String>): Boolean {
    val nameWords = intakeWords(name)
    return queryWords.all { word -> nameWords.any { it.startsWith(word) } }
}

internal fun intakeWords(text: String): List<String> {
    val words = mutableListOf<String>()
    val current = StringBuilder()
    for (raw in text.lowercase()) {
        val c = if (raw == 'ё') 'е' else raw
        if (c.isLetterOrDigit()) {
            current.append(c)
        } else if (current.isNotEmpty()) {
            words.add(current.toString())
            current.clear()
        }
    }
    if (current.isNotEmpty()) words.add(current.toString())
    return words
}
