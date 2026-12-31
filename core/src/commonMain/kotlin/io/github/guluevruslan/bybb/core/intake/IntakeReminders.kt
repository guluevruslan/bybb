package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** Settings of intake reminders. [on] is 'Time to take', [course] is 'Start and end of a course'. */
data class IntakeReminderSettings(
    val on: Boolean = true,
    val mode: ReminderMode = ReminderMode.Once,
    val course: Boolean = true,
)

/** The planned moment of an intake: [day] and [time]. All items of one slot make one notification. */
data class IntakeSlot(val day: LocalDate, val time: LocalTime)

/** A snooze of the whole [slot] until [until]. */
data class IntakeSnooze(val slot: IntakeSlot, val until: Instant)

/** A reminder that fires at [at] for [slot], with the [lines] that are due in the window. */
data class SlotReminder(val slot: IntakeSlot, val lines: List<IntakeLine>, val at: Instant)

/**
 * The first reminder moment of [slot] for this item: the planned moment minus
 * [IntakeReminder.beforeMinutes]. Subtracting from the instant keeps a clock change
 * inside the interval right.
 */
fun IntakeItem.firstReminderMoment(slot: IntakeSlot, zone: TimeZone): Instant {
    val planned = LocalDateTime(slot.day, slot.time).toInstant(zone)
    return planned - (reminder.beforeMinutes ?: 0).minutes
}

/** A notice about the course of an item, shown together with a slot. */
sealed interface CourseNotice {
    val item: IntakeItem

    data class LastDay(override val item: IntakeItem) : CourseNotice
    data class Resumes(override val item: IntakeItem, val day: LocalDate) : CourseNotice
}

/**
 * Reminders due in `(after, now]`, at most one per slot at its latest moment in the window,
 * sorted by slot. The [SlotReminder.lines] are the lines that have at least one moment in
 * the window. [records] must cover yesterday..tomorrow. Returns nothing when
 * [IntakeReminderSettings.on] is false.
 */
fun intakeRemindersDue(
    items: List<IntakeItem>,
    records: List<IntakeRecord>,
    settings: IntakeReminderSettings,
    snoozes: List<IntakeSnooze>,
    after: Instant,
    now: Instant,
    zone: TimeZone,
): List<SlotReminder> {
    if (!settings.on || after >= now) return emptyList()
    val firstDay = after.toLocalDateTime(zone).date.minus(DatePeriod(days = 2))
    val lastDay = now.toLocalDateTime(zone).date.plus(DatePeriod(days = MAX_LEAD_DAYS))
    val result = mutableListOf<SlotReminder>()
    var day = firstDay
    while (day <= lastDay) {
        val byTime = intakeDay(items, records, day, day).groupBy { it.time }
        for ((time, lines) in byTime) {
            val slot = IntakeSlot(day, time)
            val until = snoozeUntil(slot, snoozes)
            var latest: Instant? = null
            val dueLines = mutableListOf<IntakeLine>()
            for (line in lines) {
                val moments = lineMoments(line, slot, settings, until, zone)
                var lineLatest: Instant? = null
                for (moment in moments) {
                    if (moment > after && moment <= now) {
                        if (lineLatest == null || moment > lineLatest) lineLatest = moment
                    }
                }
                if (lineLatest != null) {
                    dueLines.add(line)
                    if (latest == null || lineLatest > latest) latest = lineLatest
                }
            }
            if (latest != null) result.add(SlotReminder(slot, dueLines, latest))
        }
        day = day.plus(DatePeriod(days = 1))
    }
    return result.sortedWith(compareBy<SlotReminder> { it.slot.day }.thenBy { it.slot.time })
}

/**
 * A reminder of the future. [repeat] is true when it only repeats an earlier reminder of
 * the slot; the first reminder of an item and the end of a snooze are not repeats.
 */
data class IntakeReminderAhead(val reminder: SlotReminder, val repeat: Boolean)

/**
 * All reminders after [now] of the slots from yesterday to [lastDay], as if nothing more
 * gets marked, sorted by their moment and then by slot. For a system that cannot wake the
 * app and needs its notifications planned ahead. Repeats are listed only for slots up to
 * [lastRepeatDay], because they can be as many as 96 a day. The lines are those the
 * reminder shows at its moment: the unmarked ones whose first reminder has come.
 * [records] must cover yesterday and all later days.
 */
fun intakeRemindersAhead(
    items: List<IntakeItem>,
    records: List<IntakeRecord>,
    settings: IntakeReminderSettings,
    snoozes: List<IntakeSnooze>,
    now: Instant,
    zone: TimeZone,
    lastDay: LocalDate,
    lastRepeatDay: LocalDate,
): List<IntakeReminderAhead> {
    if (!settings.on) return emptyList()
    val result = mutableListOf<IntakeReminderAhead>()
    var day = now.toLocalDateTime(zone).date.minus(DatePeriod(days = 1))
    while (day <= lastDay) {
        val byTime = intakeDay(items, records, day, day)
            .filter { line -> line.item.reminder.on && isUnmarked(line) }
            .groupBy { it.time }
        for ((time, lines) in byTime) {
            val slot = IntakeSlot(day, time)
            val until = snoozeUntil(slot, snoozes)
            val firsts = lines.associateWith { line -> line.item.firstReminderMoment(slot, zone) }
            val main = (firsts.values + listOfNotNull(until)).filter { it > now }.toSet()
            val repeats = if (day <= lastRepeatDay) {
                lines.flatMap { line -> lineMoments(line, slot, settings, until, zone) }
                    .filter { it > now && it !in main }
                    .toSet()
            } else {
                emptySet()
            }
            for (at in main + repeats) {
                val shown = lines.filter { line -> firsts.getValue(line) <= at }
                if (shown.isEmpty()) continue
                result += IntakeReminderAhead(SlotReminder(slot, shown, at), repeat = at !in main)
            }
        }
        day = day.plus(DatePeriod(days = 1))
    }
    return result.sortedWith(
        compareBy<IntakeReminderAhead> { it.reminder.at }
            .thenBy { it.reminder.slot.day }
            .thenBy { it.reminder.slot.time },
    )
}

/**
 * The earliest reminder moment after [now], or null when there is none. [records] must
 * cover yesterday..tomorrow.
 */
fun nextIntakeReminderAt(
    items: List<IntakeItem>,
    records: List<IntakeRecord>,
    settings: IntakeReminderSettings,
    snoozes: List<IntakeSnooze>,
    now: Instant,
    zone: TimeZone,
): Instant? {
    if (!settings.on) return null
    val today = now.toLocalDateTime(zone).date
    var best: Instant? = null
    var day = today.minus(DatePeriod(days = 1))
    repeat(3 + MAX_LEAD_DAYS) {
        val byTime = intakeDay(items, records, day, today).groupBy { it.time }
        for ((time, lines) in byTime) {
            val slot = IntakeSlot(day, time)
            val until = snoozeUntil(slot, snoozes)
            for (line in lines) {
                for (moment in lineMoments(line, slot, settings, until, zone)) {
                    if (moment > now && (best == null || moment < best)) best = moment
                }
            }
        }
        day = day.plus(DatePeriod(days = 1))
    }
    val searchFrom = today.plus(DatePeriod(days = 2 + MAX_LEAD_DAYS))
    for (item in items) {
        if (!item.reminder.on) continue
        val nextDay = item.nextIntakeDay(searchFrom) ?: continue
        val first = item.timesOn(nextDay).firstOrNull() ?: continue
        val at = item.firstReminderMoment(IntakeSlot(nextDay, first.time), zone)
        if (at > now && (best == null || at < best)) best = at
    }
    return best
}

/**
 * Snoozes that are still worth keeping: no older than 24 hours and with an unmarked line
 * in their slot. [records] must cover the days of the snoozes.
 */
fun pendingSnoozes(
    snoozes: List<IntakeSnooze>,
    records: List<IntakeRecord>,
    items: List<IntakeItem>,
    now: Instant,
): List<IntakeSnooze> = snoozes.filter { snooze ->
    if (now - snooze.until > 24.hours) return@filter false
    val lines = intakeDay(items, records, snooze.slot.day, snooze.slot.day)
    lines.any { it.time == snooze.slot.time && isUnmarked(it) }
}

/**
 * Course notices for [day]: the last day of a course with an end, and the first day after
 * a break of a plan with breaks (not the first day of the plan). Notices fire together
 * with the first intake of the item on that day; items with reminder off give none.
 */
fun courseNotices(
    items: List<IntakeItem>,
    settings: IntakeReminderSettings,
    day: LocalDate,
): List<CourseNotice> {
    if (!settings.course) return emptyList()
    return items.mapNotNull { noticeFor(it, day) }
}

/**
 * The notices of [slot.day] for the items whose first intake time on that day is
 * [IntakeSlot.time], so they can be shown together with the slot reminder.
 */
fun noticesFor(
    slot: IntakeSlot,
    items: List<IntakeItem>,
    settings: IntakeReminderSettings,
): List<CourseNotice> = courseNotices(items, settings, slot.day).filter { notice ->
    notice.item.timesOn(slot.day).firstOrNull()?.time == slot.time
}

/**
 * A course notice due at [at] for the intake day [day]; [at] can be on the day before
 * [day] when the item has an advance reminder.
 */
data class DueCourseNotice(
    val at: Instant,
    val day: LocalDate,
    val notice: CourseNotice,
)

/** Course notices firing in `(after, now]`, sorted by the moment they fire. */
fun courseNoticesDue(
    items: List<IntakeItem>,
    settings: IntakeReminderSettings,
    after: Instant,
    now: Instant,
    zone: TimeZone,
): List<DueCourseNotice> {
    if (!settings.course || after >= now) return emptyList()
    val firstDay = after.toLocalDateTime(zone).date.minus(DatePeriod(days = 2))
    val lastDay = now.toLocalDateTime(zone).date.plus(DatePeriod(days = MAX_LEAD_DAYS))
    val result = mutableListOf<DueCourseNotice>()
    var day = firstDay
    while (day <= lastDay) {
        for (notice in courseNotices(items, settings, day)) {
            val time = notice.item.timesOn(day).firstOrNull()?.time ?: continue
            val at = notice.item.firstReminderMoment(IntakeSlot(day, time), zone)
            if (at > after && at <= now) result.add(DueCourseNotice(at, day, notice))
        }
        day = day.plus(DatePeriod(days = 1))
    }
    return result.sortedBy { it.at }
}

/** The earliest course notice moment after [now], or null when there is none. */
fun nextCourseNoticeAt(
    items: List<IntakeItem>,
    settings: IntakeReminderSettings,
    now: Instant,
    zone: TimeZone,
): Instant? {
    if (!settings.course) return null
    val today = now.toLocalDateTime(zone).date
    var best: Instant? = null
    var day = today.minus(DatePeriod(days = 1))
    repeat(3 + MAX_LEAD_DAYS) {
        for (notice in courseNotices(items, settings, day)) {
            val time = notice.item.timesOn(day).firstOrNull()?.time ?: continue
            val at = notice.item.firstReminderMoment(IntakeSlot(day, time), zone)
            if (at > now && (best == null || at < best)) best = at
        }
        day = day.plus(DatePeriod(days = 1))
    }
    val fromDay = today.plus(DatePeriod(days = 2 + MAX_LEAD_DAYS))
    for (item in items) {
        if (!item.reminder.on) continue
        for (plan in item.plans) {
            if (plan.end !is CourseEnd.Never) {
                val last = lastActiveDayOfPlan(item, plan) ?: continue
                if (last >= fromDay) {
                    val time = item.timesOn(last).firstOrNull()?.time ?: continue
                    val at = item.firstReminderMoment(IntakeSlot(last, time), zone)
                    if (at > now && (best == null || at < best)) best = at
                }
            }
            val breaks = plan.repeat as? IntakeRepeat.Breaks ?: continue
            val resume = nextResumeDay(item, plan, breaks, fromDay) ?: continue
            val time = item.timesOn(resume).firstOrNull()?.time ?: continue
            val at = item.firstReminderMoment(IntakeSlot(resume, time), zone)
            if (at > now && (best == null || at < best)) best = at
        }
    }
    return best
}

/** The first day at or after [fromDay] on which [plan] starts again after a break. */
private fun nextResumeDay(
    item: IntakeItem,
    plan: IntakePlan,
    breaks: IntakeRepeat.Breaks,
    fromDay: LocalDate,
): LocalDate? {
    val cycle = breaks.on + breaks.off
    val courseLast = plan.end.lastDay(plan.start)
    val finishLast = item.finishedOn?.minus(DatePeriod(days = 1))
    val bound = when {
        courseLast == null -> finishLast
        finishLast == null -> courseLast
        else -> minOf(courseLast, finishLast)
    }
    var k = firstCycleAtOrAfter(plan.start, breaks, fromDay)
    var tries = 0
    while (tries < MAX_RESUME_SEARCH_CYCLES) {
        tries++
        val day = breaks.unit.add(plan.start, k * cycle)
        if (bound != null && day > bound) return null
        val planOnDay = item.planOn(day)
        if (planOnDay == null || planOnDay.from != plan.from) return null
        if (
            item.phaseOn(day) is DayPhase.Active &&
            item.phaseOn(day.minus(DatePeriod(days = 1))) is DayPhase.Break
        ) {
            return day
        }
        k++
    }
    return null
}

/** The first cycle number k >= 1 with `unit.add(start, k * cycle) >= fromDay`. */
private fun firstCycleAtOrAfter(start: LocalDate, breaks: IntakeRepeat.Breaks, fromDay: LocalDate): Int {
    val cycle = breaks.on + breaks.off
    val diff = daysBetween(start, fromDay)
    if (diff <= 0) return 1
    var k = when (breaks.unit) {
        PeriodUnit.DAY -> (diff + cycle - 1) / cycle
        PeriodUnit.WEEK -> (diff + cycle * 7 - 1) / (cycle * 7)
        PeriodUnit.MONTH -> diff / (cycle * 28)
    }
    if (k < 1) k = 1
    while (breaks.unit.add(start, k * cycle) < fromDay) k++
    while (k > 1 && breaks.unit.add(start, (k - 1) * cycle) >= fromDay) k--
    return k
}

private fun lineMoments(
    line: IntakeLine,
    slot: IntakeSlot,
    settings: IntakeReminderSettings,
    snoozeUntil: Instant?,
    zone: TimeZone,
): List<Instant> {
    if (!isUnmarked(line)) return emptyList()
    val item = line.item
    if (!item.reminder.on) return emptyList()
    val planned = LocalDateTime(slot.day, slot.time).toInstant(zone)
    val before = (item.reminder.beforeMinutes ?: 0).minutes
    val first = planned - before
    val moments = mutableListOf(first)
    val mode = item.reminder.mode ?: settings.mode
    if (mode is ReminderMode.Repeat) {
        val step = mode.minutes.minutes
        val limit = first + 24.hours
        val nextIntake = nextFirstIntakeAfter(item, slot, planned, before, zone)
        var k = 1
        while (true) {
            val candidate = first + step * k
            if (candidate >= limit) break
            if (nextIntake != null && candidate >= nextIntake) break
            if (item.reminder.nightRepeats || !isNight(candidate, zone)) {
                if (snoozeUntil == null || candidate > snoozeUntil) moments.add(candidate)
            }
            k++
        }
    }
    if (snoozeUntil != null) moments.add(snoozeUntil)
    return moments
}

private fun nextFirstIntakeAfter(
    item: IntakeItem,
    slot: IntakeSlot,
    planned: Instant,
    before: Duration,
    zone: TimeZone,
): Instant? {
    for (offset in 0..3) {
        val day = slot.day.plus(DatePeriod(days = offset))
        var earliest: Instant? = null
        for (t in item.timesOn(day)) {
            val at = LocalDateTime(day, t.time).toInstant(zone)
            if (at > planned) {
                val first = at - before
                if (earliest == null || first < earliest) earliest = first
            }
        }
        if (earliest != null) return earliest
    }
    return null
}

private fun isNight(instant: Instant, zone: TimeZone): Boolean {
    val time = instant.toLocalDateTime(zone).time
    return time.hour >= 23 || time.hour < 8
}

private fun isUnmarked(line: IntakeLine): Boolean =
    line.mark == IntakeMark.WAITING || line.mark == IntakeMark.UNMARKED

private fun snoozeUntil(slot: IntakeSlot, snoozes: List<IntakeSnooze>): Instant? {
    var until: Instant? = null
    for (snooze in snoozes) {
        if (snooze.slot == slot && (until == null || snooze.until > until)) until = snooze.until
    }
    return until
}

private fun noticeFor(item: IntakeItem, day: LocalDate): CourseNotice? {
    if (!item.reminder.on) return null
    val plan = item.planOn(day) ?: return null
    if (day < plan.start) return null
    if (item.phaseOn(day) !is DayPhase.Active) return null
    if (plan.end !is CourseEnd.Never) {
        val last = lastActiveDayOfPlan(item, plan)
        if (last == day) return CourseNotice.LastDay(item)
    }
    if (plan.repeat is IntakeRepeat.Breaks) {
        val previous = day.minus(DatePeriod(days = 1))
        if (item.phaseOn(previous) is DayPhase.Break) return CourseNotice.Resumes(item, day)
    }
    return null
}

private fun lastActiveDayOfPlan(item: IntakeItem, plan: IntakePlan): LocalDate? {
    val courseLast = plan.end.lastDay(plan.start) ?: return null
    val finishLast = item.finishedOn?.minus(DatePeriod(days = 1))
    val bound = if (finishLast != null && finishLast < courseLast) finishLast else courseLast
    val lower = maxOf(plan.start, plan.from)
    if (bound < lower) return null
    var day = bound
    repeat(MAX_COURSE_SEARCH_DAYS) {
        if (day < lower) return null
        val current = item.planOn(day)
        if (current != null && current.from == plan.from && item.phaseOn(day) is DayPhase.Active) {
            return day
        }
        day = day.minus(DatePeriod(days = 1))
    }
    return null
}

private const val MAX_COURSE_SEARCH_DAYS = 4000
private const val MAX_RESUME_SEARCH_CYCLES = 4000
private const val MAX_LEAD_DAYS = REMIND_BEFORE_MINUTES_MAX / 1440
