package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.nextPackStart
import io.github.guluevruslan.bybb.core.intake.phaseOn
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/** The colour state of a pill cell of the pack. */
enum class PackPillTone { TAKEN, MISSED, COMING, PLAIN }

/** One pill cell of the current pack. */
data class PackPillView(
    val number: Int,
    val date: LocalDate,
    val empty: Boolean,
    val tone: PackPillTone,
    val isToday: Boolean,
    val future: Boolean,
    val enabled: Boolean,
    val description: String,
    val time: LocalTime,
    val amountMilli: Int,
    val takenAt: LocalTime?,
)

/** One row of an unmarked past pill of the current pack. */
data class PackUnmarkedView(
    val day: LocalDate,
    val pillNumber: Int,
    val title: String,
    val subtitle: String,
    val action: String,
    val time: LocalTime,
    val amountMilli: Int,
)

/** Everything the pack page shows. */
data class IntakePackView(
    val itemId: String,
    val name: String,
    val heading: String,
    val big: String,
    val canTake: Boolean,
    val markedText: String?,
    val showUnmark: Boolean,
    val packTitle: String,
    val pills: List<PackPillView>,
    val legendTaken: String,
    val legendUnmarked: String,
    val legendComing: String,
    val legendEmpty: String,
    val unmarked: List<PackUnmarkedView>,
    val nextTitle: String,
    val nextPackText: String?,
    val startEarlierText: String,
    val paused: Boolean,
    val finished: Boolean,
    val time: LocalTime,
    val amountMilli: Int,
)

/** The first day and the last day of the pack that contains [today]. */
fun packRangeOf(item: IntakeItem, today: LocalDate): Pair<LocalDate, LocalDate>? {
    val plan = item.planOn(today) ?: item.plans.first()
    val pack = plan.repeat as? IntakeRepeat.Pack ?: return null
    val length = pack.active + pack.empty + pack.off
    if (length <= 0) return null
    val first = if (today < plan.start) {
        plan.start
    } else {
        val offset = (today.toEpochDays() - plan.start.toEpochDays()).toInt()
        plan.start.plus(DatePeriod(days = (offset / length) * length))
    }
    return first to first.plus(DatePeriod(days = length - 1))
}

private fun packDaysBetween(from: LocalDate, to: LocalDate): Int =
    (to.toEpochDays() - from.toEpochDays()).toInt()

private fun formatAt(time: LocalTime): String = formatIntakeTime(time)

private fun takenText(takenAt: LocalTime?, language: String): String {
    val ru = language == "ru"
    return if (takenAt != null) {
        if (ru) "Принято в ${formatAt(takenAt)}" else "Taken at ${formatAt(takenAt)}"
    } else if (ru) {
        "Принято"
    } else {
        "Taken"
    }
}

/** Builds the pack page view from the item, the records of its current pack and [today]. */
fun intakePackView(
    item: IntakeItem,
    packRecords: List<IntakeRecord>,
    finishedRecords: List<IntakeRecord>,
    today: LocalDate,
    language: String,
): IntakePackView {
    val ru = language == "ru"
    val plan = item.planOn(today) ?: item.plans.first()
    val pack = plan.repeat as? IntakeRepeat.Pack ?: IntakeRepeat.Pack.P28
    val length = pack.active + pack.empty + pack.off
    val totalPills = pack.pillCount()
    val range = packRangeOf(item, today)
    val packFirst = range?.first ?: plan.start
    val firstUse = item.plans.first().let { first -> maxOf(first.from, first.start) }
    val entry = plan.times.firstOrNull()
    val time = entry?.time ?: LocalTime(21, 0)
    val amountMilli = entry?.amountMilli ?: 1000
    val itemRecords = packRecords.filter { it.itemId == item.id }
    val recordOn: (LocalDate) -> IntakeRecord? = { day ->
        itemRecords.firstOrNull { it.day == day && it.time == time }
            ?: itemRecords.firstOrNull { it.day == day }
    }
    val pills = (1..totalPills).map { number ->
        val date = packFirst.plus(DatePeriod(days = number - 1))
        val empty = number > pack.active
        val record = recordOn(date)
        val taken = record?.status == IntakeStatus.TAKEN
        val skipped = record?.status == IntakeStatus.SKIPPED
        val future = date > today
        val tone = when {
            date < firstUse -> PackPillTone.PLAIN
            taken -> PackPillTone.TAKEN
            date < today && !skipped -> PackPillTone.MISSED
            date < today && skipped -> PackPillTone.MISSED
            else -> PackPillTone.COMING
        }
        val dateText = formatLongDate(date, language)
        val stateText = when {
            tone == PackPillTone.PLAIN -> null
            taken -> if (ru) "принята" else "taken"
            skipped -> if (ru) "пропущена" else "skipped"
            tone == PackPillTone.MISSED -> if (ru) "не отмечена" else "not marked"
            date == today && empty -> if (ru) "пустая" else "empty"
            date == today -> if (ru) "сегодня" else "today"
            empty -> if (ru) "пустая" else "empty"
            else -> if (ru) "впереди" else "coming"
        }
        val base = if (ru) {
            "Таблетка $number, $dateText"
        } else {
            "Pill $number, $dateText"
        }
        PackPillView(
            number = number,
            date = date,
            empty = empty,
            tone = tone,
            isToday = date == today,
            future = future,
            enabled = date <= today && tone != PackPillTone.PLAIN,
            description = if (stateText == null) base else "$base, $stateText",
            time = time,
            amountMilli = amountMilli,
            takenAt = record?.takenAt,
        )
    }
    val unmarked = pills
        .filter { pill ->
            pill.tone == PackPillTone.MISSED &&
                !pill.empty &&
                recordOn(pill.date) == null
        }
        .sortedByDescending { it.date }
        .take(3)
        .map { pill ->
            PackUnmarkedView(
                day = pill.date,
                pillNumber = pill.number,
                title = if (ru) {
                    "Таблетка ${pill.number} не отмечена"
                } else {
                    "Pill ${pill.number} is not marked"
                },
                subtitle = formatLongDate(pill.date, language),
                action = if (ru) "Уточнить" else "Check",
                time = time,
                amountMilli = amountMilli,
            )
        }
    val phase = item.phaseOn(today)
    val todayRecord = recordOn(today)
    val marked = todayRecord?.status == IntakeStatus.TAKEN
    val big = when (phase) {
        is DayPhase.Active -> phase.pill?.let { pillText(it, language) } ?: ""
        is DayPhase.Break -> {
            val offset = if (today < plan.start) 0 else packDaysBetween(plan.start, today)
            val inCycle = if (length > 0) offset % length else 0
            val breakDay = (inCycle - (pack.active + pack.empty) + 1).coerceAtLeast(1)
            if (ru) {
                "Перерыв, день $breakDay из ${pack.off}"
            } else {
                "Break, day $breakDay of ${pack.off}"
            }
        }
        is DayPhase.Before -> {
            val date = formatLongDate(phase.starts, language)
            if (ru) "С $date" else "From $date"
        }
        is DayPhase.Paused -> if (ru) "На паузе" else "Paused"
        is DayPhase.Finished -> intakeStateLine(item, phase, finishedRecords, today, language)
        is DayPhase.Off -> intakeStateLine(item, phase, finishedRecords, today, language)
    }
    val next = item.nextPackStart(today)
    val nextText = next?.let { day -> courseDateText(day, today, language) }
    val heading = if (ru) {
        "Сегодня в ${formatAt(time)}"
    } else {
        "Today at ${formatAt(time)}"
    }
    return IntakePackView(
        itemId = item.id,
        name = item.name,
        heading = heading,
        big = big,
        canTake = phase is DayPhase.Active && !marked,
        markedText = if (marked) takenText(todayRecord?.takenAt, language) else null,
        showUnmark = marked,
        packTitle = if (ru) "Эта пачка" else "This pack",
        pills = pills,
        legendTaken = if (ru) "принято" else "taken",
        legendUnmarked = if (ru) "не отмечено" else "not marked",
        legendComing = if (ru) "впереди" else "coming",
        legendEmpty = if (ru) "пустая" else "empty",
        unmarked = unmarked,
        nextTitle = if (ru) "Следующая пачка" else "Next pack",
        nextPackText = nextText,
        startEarlierText = if (ru) "Начать новую пачку раньше" else "Start a new pack earlier",
        paused = phase is DayPhase.Paused,
        finished = phase is DayPhase.Finished,
        time = time,
        amountMilli = amountMilli,
    )
}

/** The text of the missed pill sheet title: "Таблетка 8, 22 декабря". */
fun missedPillTitle(pillNumber: Int, day: LocalDate, language: String): String {
    val date = formatLongDate(day, language)
    return if (language == "ru") {
        "Таблетка $pillNumber, $date"
    } else {
        "Pill $pillNumber, $date"
    }
}
