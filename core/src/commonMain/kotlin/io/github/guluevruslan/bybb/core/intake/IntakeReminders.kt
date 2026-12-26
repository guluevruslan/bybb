package io.github.guluevruslan.bybb.core.intake

import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** Settings of intake reminders. [on] is 'Time to take', [course] is 'Course and new pack'. */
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

/** A notice about the course of an item, shown together with a slot. */
sealed interface CourseNotice {
    val item: IntakeItem

    data class LastDay(override val item: IntakeItem) : CourseNotice
    data class PackStarts(override val item: IntakeItem, val day: LocalDate) : CourseNotice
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
    val lastDay = now.toLocalDateTime(zone).date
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
    repeat(3) {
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
    if (best != null) return best
    val searchFrom = today.plus(DatePeriod(days = 2))
    for (item in items) {
        if (!item.reminder.on) continue
        val nextDay = item.nextIntakeDay(searchFrom) ?: continue
        val first = item.timesOn(nextDay).firstOrNull() ?: continue
        val at = LocalDateTime(nextDay, first.time).toInstant(zone)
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
 * Course notices for [day]: the last day of a course with an end, and the first day of a
 * new pack for a pack with a break (not the first pack). Notices fire together with the
 * first intake of the item on that day; items with reminder off give none.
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

/** Course notices firing in `(after, now]`, sorted by the moment they fire. */
fun courseNoticesDue(
    items: List<IntakeItem>,
    settings: IntakeReminderSettings,
    after: Instant,
    now: Instant,
    zone: TimeZone,
): List<Pair<Instant, CourseNotice>> {
    if (!settings.course || after >= now) return emptyList()
    val firstDay = after.toLocalDateTime(zone).date.minus(DatePeriod(days = 2))
    val lastDay = now.toLocalDateTime(zone).date
    val result = mutableListOf<Pair<Instant, CourseNotice>>()
    var day = firstDay
    while (day <= lastDay) {
        for (notice in courseNotices(items, settings, day)) {
            val time = notice.item.timesOn(day).firstOrNull()?.time ?: continue
            val at = LocalDateTime(day, time).toInstant(zone)
            if (at > after && at <= now) result.add(at to notice)
        }
        day = day.plus(DatePeriod(days = 1))
    }
    return result.sortedBy { it.first }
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
    repeat(3) {
        for (notice in courseNotices(items, settings, day)) {
            val time = notice.item.timesOn(day).firstOrNull()?.time ?: continue
            val at = LocalDateTime(day, time).toInstant(zone)
            if (at > now && (best == null || at < best)) best = at
        }
        day = day.plus(DatePeriod(days = 1))
    }
    if (best != null) return best
    val fromDay = today.plus(DatePeriod(days = 2))
    for (item in items) {
        if (!item.reminder.on) continue
        for (plan in item.plans) {
            if (plan.end !is CourseEnd.Never) {
                val last = lastActiveDayOfPlan(item, plan) ?: continue
                if (last >= fromDay) {
                    val time = item.timesOn(last).firstOrNull()?.time ?: continue
                    val at = LocalDateTime(last, time).toInstant(zone)
                    if (at > now && (best == null || at < best)) best = at
                }
            }
            val pack = plan.repeat as? IntakeRepeat.Pack ?: continue
            if (pack.off <= 0) continue
            val length = pack.active + pack.empty + pack.off
            val startOffset = daysBetween(plan.start, fromDay)
            var k = if (startOffset <= 0) 1 else (startOffset + length - 1) / length
            if (k < 1) k = 1
            val courseLast = plan.end.lastDay(plan.start)
            val finishLast = item.finishedOn?.minus(DatePeriod(days = 1))
            val bound = when {
                courseLast == null -> finishLast
                finishLast == null -> courseLast
                else -> minOf(courseLast, finishLast)
            }
            var tries = 0
            while (tries < 4000) {
                tries++
                val packDay = plan.start.plus(DatePeriod(days = k * length))
                if (bound != null && packDay > bound) break
                val planOnDay = item.planOn(packDay)
                if (planOnDay == null || planOnDay.from != plan.from) break
                if (item.phaseOn(packDay) is DayPhase.Active) {
                    val time = item.timesOn(packDay).firstOrNull()?.time ?: break
                    val at = LocalDateTime(packDay, time).toInstant(zone)
                    if (at > now && (best == null || at < best)) best = at
                    break
                }
                k++
            }
        }
    }
    return best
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
    val moments = mutableListOf(planned)
    val mode = item.reminder.mode ?: settings.mode
    if (mode is ReminderMode.Repeat) {
        val step = mode.minutes.minutes
        val limit = planned + 24.hours
        val nextIntake = nextPlannedIntakeAfter(item, slot, planned, zone)
        var k = 1
        while (k <= 96) {
            val candidate = planned + step * k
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

private fun nextPlannedIntakeAfter(
    item: IntakeItem,
    slot: IntakeSlot,
    planned: Instant,
    zone: TimeZone,
): Instant? {
    for (offset in 0..3) {
        val day = slot.day.plus(DatePeriod(days = offset))
        var earliest: Instant? = null
        for (t in item.timesOn(day)) {
            val at = LocalDateTime(day, t.time).toInstant(zone)
            if (at > planned && (earliest == null || at < earliest)) earliest = at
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
    val pack = plan.repeat as? IntakeRepeat.Pack
    if (pack != null && pack.off > 0) {
        val length = pack.active + pack.empty + pack.off
        val offset = daysBetween(plan.start, day)
        if (offset > 0 && offset % length == 0) return CourseNotice.PackStarts(item, day)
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
