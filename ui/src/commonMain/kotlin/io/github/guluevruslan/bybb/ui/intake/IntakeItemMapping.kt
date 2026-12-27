package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.DayResult
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.courseDay
import io.github.guluevruslan.bybb.core.intake.dayResult
import io.github.guluevruslan.bybb.core.intake.intakeDay
import io.github.guluevruslan.bybb.core.intake.lastDay
import io.github.guluevruslan.bybb.core.intake.phaseOn
import kotlinx.datetime.LocalDate

/** The tone of one day of the item month. */
enum class IntakeMonthTone { TAKEN, MISSED, NONE }

/** One day cell of the item month. */
data class IntakeMonthCellView(
    val date: LocalDate,
    val dayNumber: Int,
    val tone: IntakeMonthTone,
    val label: String,
    val description: String,
    val future: Boolean,
    val isToday: Boolean,
    val enabled: Boolean,
    val selected: Boolean = false,
)

/** The month grid of an item page. */
data class IntakeMonthView(
    val month: YearMonth,
    val title: String,
    val leadingEmpty: Int,
    val cells: List<IntakeMonthCellView>,
    val canPrevious: Boolean,
    val canNext: Boolean,
)

/** The course card of an item page. */
data class IntakeItemCardView(
    val heading: String,
    val big: String,
    val progress: Float?,
    val lines: List<String>,
)

/** Everything the item page shows. */
data class IntakeItemView(
    val itemId: String,
    val name: String,
    val card: IntakeItemCardView,
    val month: IntakeMonthView,
    val paused: Boolean,
    val finished: Boolean,
)

private fun doseTimeLines(item: IntakeItem, plan: io.github.guluevruslan.bybb.core.intake.IntakePlan, language: String): List<String> =
    plan.times.map { entry ->
        val at = if (language == "ru") {
            "в ${formatIntakeTime(entry.time)}"
        } else {
            "at ${formatIntakeTime(entry.time)}"
        }
        "${doseText(item.unit, entry.amountMilli, language)} $at"
    }

private fun withSuffix(lines: List<String>, suffix: String): List<String> {
    if (lines.isEmpty()) return listOf(suffix.trimStart(',', ' '))
    return lines.mapIndexed { index, line ->
        if (index == lines.lastIndex) line + suffix else line
    }
}

/** The course card of [item] on [today]. */
fun intakeItemCardView(
    item: IntakeItem,
    finishedRecords: List<IntakeRecord>,
    today: LocalDate,
    language: String,
): IntakeItemCardView {
    val ru = language == "ru"
    val phase = item.phaseOn(today)
    when (phase) {
        is DayPhase.Break, is DayPhase.Paused, is DayPhase.Before, is DayPhase.Finished -> {
            return IntakeItemCardView(
                heading = "",
                big = "",
                progress = null,
                lines = listOf(intakeStateLine(item, phase, finishedRecords, today, language)),
            )
        }
        is DayPhase.Active, is DayPhase.Off -> Unit
    }
    val plan = item.planOn(today) ?: item.plans.first()
    val repeat = plan.repeat
    if (plan.end != CourseEnd.Never && repeat !is IntakeRepeat.Pack) {
        val progress = item.courseDay(today)
        val total = progress?.total
        val last = plan.end.lastDay(plan.start)
        if (progress != null && total != null && last != null) {
            val endText = if (ru) {
                "до ${formatLongDate(last, language)}"
            } else {
                "until ${formatLongDate(last, language)}"
            }
            return IntakeItemCardView(
                heading = if (ru) "День курса" else "Day of the course",
                big = if (ru) "${progress.day} из $total" else "${progress.day} of $total",
                progress = progress.day.toFloat() / total,
                lines = withSuffix(doseTimeLines(item, plan, language), ", $endText"),
            )
        }
    }
    val start = formatLongDate(plan.start, language)
    val big = if (ru) "с $start" else "since $start"
    val heading = if (ru) "Принимаете" else "Taking"
    if (repeat is IntakeRepeat.Pack) {
        val packText = intakePackSummary(repeat, language)
        val pill = (phase as? DayPhase.Active)?.pill
        val line = if (pill != null) "$packText. ${pillText(pill, language)}" else packText
        return IntakeItemCardView(
            heading = heading,
            big = big,
            progress = null,
            lines = listOf(line),
        )
    }
    val repeatText = intakeListRepeatText(repeat, language)
    return IntakeItemCardView(
        heading = heading,
        big = big,
        progress = null,
        lines = withSuffix(doseTimeLines(item, plan, language), ", $repeatText"),
    )
}

internal fun cellDescription(date: LocalDate, taken: Int, total: Int, language: String): String {
    val dateText = formatLongDate(date, language)
    if (total == 0) return dateText
    return if (language == "ru") {
        "$dateText, принято $taken из $total"
    } else {
        "$dateText, taken $taken of $total"
    }
}

/** The month grid of [item] with the days of [month]; records hold the marks of that month. */
fun intakeMonthView(
    item: IntakeItem,
    records: List<IntakeRecord>,
    month: YearMonth,
    today: LocalDate,
    language: String,
): IntakeMonthView {
    val grid = monthGrid(month)
    val firstMonth = YearMonth.of(item.plans.first().from)
    val currentMonth = YearMonth.of(today)
    val itemRecords = records.filter { it.itemId == item.id }
    val cells = (1..grid.days).map { dayNumber ->
        val date = LocalDate(month.year, month.month, dayNumber)
        val lines = intakeDay(listOf(item), itemRecords, date, today)
        val result = dayResult(lines, date, today)
        val taken = lines.count { it.mark == IntakeMark.TAKEN }
        val total = lines.size
        val tone = when (result) {
            DayResult.ALL_TAKEN -> IntakeMonthTone.TAKEN
            DayResult.NOT_ALL -> IntakeMonthTone.MISSED
            DayResult.NOTHING, DayResult.OPEN -> IntakeMonthTone.NONE
        }
        val label = if (tone == IntakeMonthTone.MISSED) {
            if (taken == 0) "×" else "$taken/$total"
        } else {
            ""
        }
        IntakeMonthCellView(
            date = date,
            dayNumber = dayNumber,
            tone = tone,
            label = label,
            description = cellDescription(date, taken, total, language),
            future = date > today,
            isToday = date == today,
            enabled = date <= today && total > 0,
        )
    }
    return IntakeMonthView(
        month = month,
        title = intakeMonthTitle(month.year, month.month, language),
        leadingEmpty = grid.leadingEmpty,
        cells = cells,
        canPrevious = month > firstMonth,
        canNext = month < currentMonth,
    )
}

/** Builds the item page from the item, the records of its month and the finished counts. */
fun intakeItemView(
    item: IntakeItem,
    monthRecords: List<IntakeRecord>,
    finishedRecords: List<IntakeRecord>,
    month: YearMonth,
    today: LocalDate,
    language: String,
): IntakeItemView {
    val phase = item.phaseOn(today)
    return IntakeItemView(
        itemId = item.id,
        name = item.name,
        card = intakeItemCardView(item, finishedRecords, today, language),
        month = intakeMonthView(item, monthRecords, month, today, language),
        paused = phase is DayPhase.Paused,
        finished = phase is DayPhase.Finished,
    )
}
