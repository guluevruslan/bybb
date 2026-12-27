package io.github.guluevruslan.bybb.ui.menu

import io.github.guluevruslan.bybb.core.food.MealEntry
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.SavedNorm
import io.github.guluevruslan.bybb.core.food.daySummary
import io.github.guluevruslan.bybb.core.food.resolveDay
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.intakeDay
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.ui.food.isRussian
import io.github.guluevruslan.bybb.ui.food.kcalText
import io.github.guluevruslan.bybb.ui.home.HomeState
import io.github.guluevruslan.bybb.ui.home.ProgramCard
import io.github.guluevruslan.bybb.ui.home.ProgramStatus
import io.github.guluevruslan.bybb.ui.intake.formatIntakeTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** What the subtitle of a menu row shows. */
sealed interface MenuSubtitle {
    /** The data of the row has not arrived yet: an empty line keeps the height. */
    data object Loading : MenuSubtitle

    /** Nothing to say today: the fixed subtitle of the row. */
    data object Fixed : MenuSubtitle

    /** The live text of today. */
    data class Live(val text: String) : MenuSubtitle
}

private data class PlannedEntry(
    val dayOffset: Int,
    val card: ProgramCard,
    val time: LocalTime?,
    val order: Int,
)

/**
 * The subtitle of Workouts: the running workout first, then the earliest program planned
 * for today or tomorrow, otherwise null for the fixed subtitle. The schedule comes from
 * [home], the state of homeState.
 */
fun workoutsMenuSubtitle(home: HomeState, today: LocalDate, language: String): String? {
    val ru = isRussian(language)
    val running = home.running
    if (running != null) {
        return if (ru) "Сейчас идёт: ${running.name}" else "In progress: ${running.name}"
    }
    val tomorrow = LocalDate.fromEpochDays(today.toEpochDays() + 1)
    val planned = home.programs.mapIndexedNotNull { index, card ->
        val status = card.status as? ProgramStatus.Planned ?: return@mapIndexedNotNull null
        val date = if (status.date < today) today else status.date
        when (date) {
            today -> PlannedEntry(dayOffset = 0, card = card, time = status.time, order = index)
            tomorrow -> PlannedEntry(dayOffset = 1, card = card, time = status.time, order = index)
            else -> null
        }
    }
    val dayOffset = when {
        planned.any { it.dayOffset == 0 } -> 0
        planned.any { it.dayOffset == 1 } -> 1
        else -> return null
    }
    val chosen = planned
        .filter { it.dayOffset == dayOffset }
        .minWithOrNull(
            compareBy<PlannedEntry> { it.time == null }
                .thenBy { it.time }
                .thenBy { it.order },
        ) ?: return null
    val dayText = if (dayOffset == 0) {
        if (ru) "Сегодня" else "Today"
    } else {
        if (ru) "Завтра" else "Tomorrow"
    }
    val time = chosen.time
    return when {
        time == null -> "$dayText: ${chosen.card.name}"
        ru -> "$dayText: ${chosen.card.name} в ${formatIntakeTime(time)}"
        else -> "$dayText: ${chosen.card.name} at ${formatIntakeTime(time)}"
    }
}

/**
 * The subtitle of Nutrition for [day] with the norm of [today]: the calories left or over
 * the norm, otherwise the eaten calories without a norm, otherwise null for the fixed
 * subtitle.
 */
fun nutritionMenuSubtitle(
    day: FoodDay,
    norms: List<Norm>,
    isTraining: (LocalDate) -> Boolean,
    today: LocalDate,
    language: String,
): String? {
    val ru = isRussian(language)
    val target = resolveDay(
        day = today,
        today = today,
        choice = day.choice,
        saved = day.saved,
        norms = norms,
        isTraining = isTraining,
    )
    val summary = daySummary(
        entries = day.entries.map { MealEntry(it.meal, it.eaten) },
        plannedMeals = emptyList(),
        skippedMeals = emptyList(),
        norm = target?.let { SavedNorm(it.name, it.color, it.macros) },
    )
    if (target != null) {
        val remaining = summary.remainingKcal
        return if (remaining < 0) {
            val over = kcalText(-remaining, language)
            if (ru) "Сверх нормы $over" else "$over over the norm"
        } else {
            val left = kcalText(remaining, language)
            if (ru) "Осталось $left" else "$left left"
        }
    }
    if (!summary.hasEntries) return null
    val eaten = kcalText(summary.eaten.kcalRounded(), language)
    return if (ru) "Съедено $eaten" else "$eaten eaten"
}

/**
 * The subtitle of Supplements: the taken lines of today out of all lines, otherwise null
 * for the fixed subtitle.
 */
fun supplementsMenuSubtitle(
    items: List<IntakeItem>,
    records: List<IntakeRecord>,
    today: LocalDate,
    language: String,
): String? {
    val lines = intakeDay(items, records, today, today)
    if (lines.isEmpty()) return null
    val taken = lines.count { it.mark == IntakeMark.TAKEN }
    val total = lines.size
    return if (isRussian(language)) {
        "Сегодня принято $taken из $total"
    } else {
        "$taken of $total taken today"
    }
}
