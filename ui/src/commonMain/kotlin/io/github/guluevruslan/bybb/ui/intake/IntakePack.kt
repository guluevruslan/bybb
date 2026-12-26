package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.nextPackStart
import io.github.guluevruslan.bybb.core.intake.packStart
import io.github.guluevruslan.bybb.core.intake.phaseOn
import io.github.guluevruslan.bybb.core.intake.restart
import io.github.guluevruslan.bybb.core.intake.withPlan
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus

/** The choices of the scheme on the scheme page. */
enum class PackScheme { P21_7_OFF, P21_7_EMPTY, P24_4_EMPTY, P28, OWN }

/** How the person describes today on the scheme page. */
enum class PackMode { STARTING, ALREADY }

/** The range of the active pills of an own scheme. */
val PACK_ACTIVE_RANGE = 1..120

/** The range of the empty pills of an own scheme. */
val PACK_EMPTY_RANGE = 0..28

/** The range of the days off of an own scheme. */
val PACK_OFF_RANGE = 0..28

/** The number of days the start of a pack may be moved ahead. */
const val PACK_START_DAYS = 31

/** The default name of a new birth control item. */
fun defaultContraceptiveName(language: String): String =
    if (language == "ru") "Противозачаточные" else "Birth control"

/** The pack of a preset scheme, or null for [PackScheme.OWN] with wrong numbers. */
fun packSchemeRepeat(
    scheme: PackScheme,
    active: String,
    empty: String,
    off: String,
): IntakeRepeat.Pack? = when (scheme) {
    PackScheme.P21_7_OFF -> IntakeRepeat.Pack.P21_7_OFF
    PackScheme.P21_7_EMPTY -> IntakeRepeat.Pack.P21_7_EMPTY
    PackScheme.P24_4_EMPTY -> IntakeRepeat.Pack.P24_4_EMPTY
    PackScheme.P28 -> IntakeRepeat.Pack.P28
    PackScheme.OWN -> {
        val a = parseSheetNumber(active, PACK_ACTIVE_RANGE)
        val e = parseSheetNumber(empty, PACK_EMPTY_RANGE)
        val o = parseSheetNumber(off, PACK_OFF_RANGE)
        if (a == null || e == null || o == null) null else IntakeRepeat.Pack(a, e, o)
    }
}

/** The scheme of [pack] that the scheme page shows selected. */
fun packSchemeOf(pack: IntakeRepeat.Pack): PackScheme = when (pack) {
    IntakeRepeat.Pack.P21_7_OFF -> PackScheme.P21_7_OFF
    IntakeRepeat.Pack.P21_7_EMPTY -> PackScheme.P21_7_EMPTY
    IntakeRepeat.Pack.P24_4_EMPTY -> PackScheme.P24_4_EMPTY
    IntakeRepeat.Pack.P28 -> PackScheme.P28
    else -> PackScheme.OWN
}

/** The pack of the draft, or null while no valid scheme is chosen. */
fun packRepeatOf(draft: IntakeDraft): IntakeRepeat.Pack? {
    val scheme = draft.packScheme ?: return null
    return packSchemeRepeat(scheme, draft.packActive, draft.packEmpty, draft.packOff)
}

/** The pills of a pack, active and empty together. */
fun IntakeRepeat.Pack.pillCount(): Int = active + empty

/** The pill number limits of the draft; 1..28 while no scheme is chosen. */
fun packPillRange(draft: IntakeDraft): IntRange {
    val pack = packRepeatOf(draft) ?: return 1..28
    return 1..pack.pillCount()
}

/** True when the scheme page can be saved. */
val IntakeDraft.packCanSave: Boolean
    get() {
        if (name.isBlank()) return false
        val pack = packRepeatOf(this) ?: return false
        if (times.isEmpty() || times.any { parseIntakeAmount(it.amount) == null }) return false
        if (packMode == PackMode.ALREADY) {
            val number = parseSheetNumber(packPill, 1..pack.pillCount()) ?: return false
            if (number !in 1..pack.pillCount()) return false
        }
        return true
    }

/** A new draft of birth control without a chosen scheme. */
fun newContraceptiveDraft(name: String, today: LocalDate): IntakeDraft {
    val base = IntakeDraft(
        itemId = null,
        kind = IntakeKind.CONTRACEPTIVE,
        name = name.take(INTAKE_NAME_LIMIT),
        unit = DoseUnit.TABLET,
        times = listOf(DraftTime(id = 1, time = LocalTime(21, 0), amount = "1")),
        meal = MealRelation.ANY,
        repeat = IntakeRepeat.EveryDay,
        start = today,
        end = CourseEnd.Never,
        packScheme = null,
        packActive = "21",
        packEmpty = "0",
        packOff = "0",
        packMode = PackMode.STARTING,
        packPill = "1",
    )
    return base.copy(initial = base)
}

/** The scheme page draft of a stored contraceptive [item]. */
fun contraceptiveDraftFromItem(item: IntakeItem, today: LocalDate, language: String): IntakeDraft {
    val plan = item.planOn(today) ?: item.plans.last()
    val pack = plan.repeat as? IntakeRepeat.Pack ?: IntakeRepeat.Pack.P28
    val scheme = packSchemeOf(pack)
    val phase = item.phaseOn(today)
    val pill = (phase as? DayPhase.Active)?.pill
    val mode: PackMode
    val pillNumber: String
    val start: LocalDate
    if (pill != null) {
        mode = PackMode.ALREADY
        pillNumber = pill.number.toString()
        start = today
    } else {
        mode = PackMode.STARTING
        pillNumber = "1"
        val maxStart = today.plus(DatePeriod(days = PACK_START_DAYS))
        val planned = when (phase) {
            is DayPhase.Break -> item.nextPackStart(today) ?: today
            is DayPhase.Before -> plan.start
            else -> today
        }
        start = when {
            planned < today -> today
            planned > maxStart -> maxStart
            else -> planned
        }
    }
    val entry = plan.times.firstOrNull() ?: IntakeTime(LocalTime(21, 0), 1000)
    val base = IntakeDraft(
        itemId = item.id,
        kind = IntakeKind.CONTRACEPTIVE,
        name = item.name,
        unit = DoseUnit.TABLET,
        times = listOf(
            DraftTime(
                id = 1,
                time = entry.time,
                amount = formatIntakeAmount(entry.amountMilli, language),
            ),
        ),
        meal = MealRelation.ANY,
        repeat = pack,
        start = start,
        end = plan.end,
        packScheme = scheme,
        packActive = pack.active.toString(),
        packEmpty = pack.empty.toString(),
        packOff = pack.off.toString(),
        packMode = mode,
        packPill = pillNumber,
        reminder = item.reminder,
    )
    return base.copy(initial = base)
}

/**
 * The scheme page draft of taking a finished contraceptive [item] again: it starts
 * today with the first pill and the stored scheme and time.
 */
fun contraceptiveTakeAgainDraft(item: IntakeItem, today: LocalDate, language: String): IntakeDraft {
    val base = contraceptiveDraftFromItem(item, today, language)
    val end = when (val current = base.end) {
        is CourseEnd.Until -> if (current.day < today) CourseEnd.Never else current
        else -> current
    }
    val draft = base.copy(
        packMode = PackMode.STARTING,
        packPill = "1",
        start = today,
        end = end,
        restartOnSave = true,
        initial = null,
    )
    return draft.copy(initial = draft)
}

/**
 * Builds the contraceptive item to save. A new item gets one plan. A stored item keeps
 * its past plans: a new plan from today is written with the same start when only the
 * time changed, otherwise with the start of the chosen scheme and mode. A start in the
 * future leaves the current pack running until then, and a not yet started item replaces
 * its future plan. Nothing changed returns the stored item with the new name.
 */
fun toContraceptiveItem(
    draft: IntakeDraft,
    stored: IntakeItem?,
    today: LocalDate,
    language: String,
): IntakeItem? {
    val pack = packRepeatOf(draft) ?: return null
    val time = draft.times.firstOrNull() ?: return null
    val amount = parseIntakeAmount(time.amount) ?: return null
    val times = listOf(IntakeTime(time.time, amount))
    val name = draft.name.trim()
    if (stored == null) {
        val (from, start) = if (draft.packMode == PackMode.ALREADY) {
            val number = parseSheetNumber(draft.packPill, 1..pack.pillCount()) ?: return null
            today to packStart(today, number)
        } else {
            draft.start to draft.start
        }
        val plan = IntakePlan(
            from = from,
            start = start,
            repeat = pack,
            end = CourseEnd.Never,
            times = times,
        )
        return IntakeItem(
            id = draft.itemId.orEmpty(),
            name = name,
            kind = IntakeKind.CONTRACEPTIVE,
            unit = DoseUnit.TABLET,
            meal = MealRelation.ANY,
            plans = listOf(plan),
            reminder = draft.reminder,
        )
    }
    val base = stored.planOn(today) ?: stored.plans.last()
    val baseDraft = contraceptiveDraftFromItem(stored, today, language)
    val baseTime = baseDraft.times.firstOrNull()
    val timeSame = time.time == baseTime?.time && amount == parseIntakeAmount(baseTime?.amount ?: "")
    val scheduleSame = pack == (base.repeat as? IntakeRepeat.Pack) &&
        draft.packScheme == baseDraft.packScheme &&
        draft.packActive == baseDraft.packActive &&
        draft.packEmpty == baseDraft.packEmpty &&
        draft.packOff == baseDraft.packOff &&
        draft.packMode == baseDraft.packMode &&
        draft.packPill.trim() == baseDraft.packPill &&
        draft.start == baseDraft.start
    val restart = draft.restartOnSave
    if (timeSame && scheduleSame && !restart) {
        return stored.copy(name = name, reminder = draft.reminder)
    }
    val phase = stored.phaseOn(today)
    val updated = if (scheduleSame && !restart) {
        // Only the time (or the dose) changed: the plan from today keeps the start,
        // the repeat and the future plans, and they all get the new times.
        val plan = IntakePlan(
            from = today,
            start = base.start,
            repeat = base.repeat,
            end = base.end,
            times = times,
        )
        val future = stored.plans
            .filter { it.from > today }
            .map { futurePlan -> futurePlan.copy(times = times) }
        val changed = if (phase is DayPhase.Finished || phase is DayPhase.Paused) {
            stored.restart(plan)
        } else {
            stored.withPlan(plan)
        }
        changed.copy(plans = changed.plans + future)
    } else if (draft.packMode == PackMode.ALREADY) {
        val number = parseSheetNumber(draft.packPill, 1..pack.pillCount()) ?: return null
        val plan = IntakePlan(
            from = today,
            start = packStart(today, number),
            repeat = pack,
            end = base.end,
            times = times,
        )
        if (phase is DayPhase.Finished || phase is DayPhase.Paused) {
            stored.restart(plan)
        } else {
            stored.withPlan(plan)
        }
    } else if (draft.start <= today) {
        val plan = IntakePlan(
            from = today,
            start = today,
            repeat = pack,
            end = base.end,
            times = times,
        )
        if (phase is DayPhase.Finished || phase is DayPhase.Paused) {
            stored.restart(plan)
        } else {
            stored.withPlan(plan)
        }
    } else if (phase is DayPhase.Before) {
        // The item has not started yet: the old future plan is replaced.
        val plan = IntakePlan(
            from = draft.start,
            start = draft.start,
            repeat = pack,
            end = base.end,
            times = times,
        )
        stored.copy(plans = stored.plans.filter { it.from < base.from } + plan)
    } else if (phase is DayPhase.Finished || phase is DayPhase.Paused) {
        val plan = IntakePlan(
            from = draft.start,
            start = draft.start,
            repeat = pack,
            end = base.end,
            times = times,
        )
        stored.restart(plan)
    } else {
        // The current pack goes on until the new start; a new time applies from today.
        val newPlan = IntakePlan(
            from = draft.start,
            start = draft.start,
            repeat = pack,
            end = base.end,
            times = times,
        )
        val withToday = if (timeSame) {
            stored
        } else {
            stored.withPlan(
                IntakePlan(
                    from = today,
                    start = base.start,
                    repeat = base.repeat,
                    end = base.end,
                    times = times,
                ),
            )
        }
        withToday.withPlan(newPlan)
    }
    return updated.copy(
        name = name,
        kind = IntakeKind.CONTRACEPTIVE,
        unit = DoseUnit.TABLET,
        reminder = draft.reminder,
    )
}
