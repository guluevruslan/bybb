package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.history.monthGrid
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.DayResult
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.courseDay
import io.github.guluevruslan.bybb.core.intake.dayResult
import io.github.guluevruslan.bybb.core.intake.intakeDay
import io.github.guluevruslan.bybb.core.intake.lastDay
import io.github.guluevruslan.bybb.core.intake.phaseOn
import kotlinx.datetime.LocalDate

/** The tone of one day of the item month. */
enum class IntakeMonthTone { TAKEN, MISSED, NONE, PLANNED }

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

private fun doseTimeLines(
    item: IntakeItem,
    plan: io.github.guluevruslan.bybb.core.intake.IntakePlan,
    language: String,
): List<String> {
    val relations = plan.times.map { it.meal }.distinct()
    val sameRelation = relations.size == 1
    return plan.times.map { entry ->
        val at = if (language == "ru") {
            "в ${formatIntakeTime(entry.time)}"
        } else {
            "at ${formatIntakeTime(entry.time)}"
        }
        val base = "${doseText(item.unit, entry.amountMilli, language)} $at"
        val relation = if (sameRelation) null else mealRelationText(entry.meal, language)
        if (relation != null) "$base $relation" else base
    }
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
    val oneRelation = plan.times.map { it.meal }.distinct().singleOrNull()
    val mealText = oneRelation?.let { mealRelationText(it, language) }
    if (plan.end != CourseEnd.Never) {
        val progress = item.courseDay(today)
        val total = progress?.total
        val last = plan.end.lastDay(plan.start)
        if (progress != null && total != null && last != null) {
            val endText = if (ru) {
                "до ${formatLongDate(last, language)}"
            } else {
                "until ${formatLongDate(last, language)}"
            }
            val suffix = listOfNotNull(mealText, endText).joinToString(", ")
            return IntakeItemCardView(
                heading = if (ru) "День приёма" else "Day of intake",
                big = if (ru) "${progress.day} из $total" else "${progress.day} of $total",
                progress = progress.day.toFloat() / total,
                lines = withSuffix(doseTimeLines(item, plan, language), ", $suffix"),
            )
        }
    }
    val start = formatLongDate(plan.start, language)
    val big = if (ru) "с $start" else "since $start"
    val heading = if (ru) "Принимаете" else "Taking"
    val repeatText = intakeListRepeatText(repeat, language)
    val suffix = listOfNotNull(mealText, repeatText).joinToString(", ")
    return IntakeItemCardView(
        heading = heading,
        big = big,
        progress = null,
        lines = withSuffix(doseTimeLines(item, plan, language), ", $suffix"),
    )
}

internal fun cellDescription(
    date: LocalDate,
    taken: Int,
    total: Int,
    language: String,
    future: Boolean = false,
): String {
    val dateText = formatLongDate(date, language)
    if (total == 0) return dateText
    if (future) return "$dateText, ${intakePlannedPhrase(total, language)}"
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
    val itemRecords = records.filter { it.itemId == item.id }
    val cells = (1..grid.days).map { dayNumber ->
        val date = LocalDate(month.year, month.month, dayNumber)
        val lines = intakeDay(listOf(item), itemRecords, date, today)
        val result = dayResult(lines, date, today)
        val taken = lines.count { it.mark == IntakeMark.TAKEN }
        val total = lines.size
        val tone = if (date > today && total > 0) {
            IntakeMonthTone.PLANNED
        } else {
            when (result) {
                DayResult.ALL_TAKEN -> IntakeMonthTone.TAKEN
                DayResult.NOT_ALL -> IntakeMonthTone.MISSED
                DayResult.NOTHING, DayResult.OPEN -> IntakeMonthTone.NONE
            }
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
            description = cellDescription(date, taken, total, language, future = date > today),
            future = date > today,
            isToday = date == today,
            enabled = total > 0,
        )
    }
    return IntakeMonthView(
        month = month,
        title = intakeMonthTitle(month.year, month.month, language),
        leadingEmpty = grid.leadingEmpty,
        cells = cells,
        canPrevious = month > firstMonth,
        canNext = month < intakeFutureMonthLimit(today),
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
