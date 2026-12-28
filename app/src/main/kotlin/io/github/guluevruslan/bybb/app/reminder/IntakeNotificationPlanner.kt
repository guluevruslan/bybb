package io.github.guluevruslan.bybb.app.reminder

import io.github.guluevruslan.bybb.core.intake.CourseNotice
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeLine
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeReminderSettings
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSnooze
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.SlotReminder
import io.github.guluevruslan.bybb.core.intake.courseNoticesDue
import io.github.guluevruslan.bybb.core.intake.firstReminderMoment
import io.github.guluevruslan.bybb.core.intake.intakeDay
import io.github.guluevruslan.bybb.core.intake.intakeRemindersDue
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

/** Which title a slot notification shows. */
enum class IntakeSlotTitle { NORMAL, LATE }

/** Whether a reminder fires before the intake time, and on which day its prefix is shown. */
enum class IntakeBeforeTime { NONE, TODAY, TOMORROW }

/** The inputs of one line of a slot notification text. */
data class IntakeLineText(
    val itemId: String,
    val name: String,
    val amountText: String,
    val unit: DoseUnit,
    val quantity: Int,
    val meal: MealRelation,
)

/** Everything the notification builder needs for one slot. */
data class IntakeSlotNotification(
    val slot: IntakeSlot,
    val title: IntakeSlotTitle,
    val lines: List<IntakeLineText>,
    val showNames: Boolean,
    val takeAll: Boolean,
    val beforeTime: IntakeBeforeTime = IntakeBeforeTime.NONE,
)

/** A slot notification on screen and the ids of the items it shows. */
data class IntakeShownSlot(val slot: IntakeSlot, val itemIds: Set<String>)

/** One missed intake of the summary notification: the item and its planned time. */
data class IntakeMissedKey(val itemId: String, val time: LocalTime)

/** A missed-intake summary on screen: its day and the intakes it lists. */
data class IntakeMissedShown(val day: LocalDate, val keys: List<IntakeMissedKey>)

/** One line of the missed-intake summary notification. */
data class IntakeMissedLine(
    val itemId: String,
    val name: String,
    val time: LocalTime,
    val showName: Boolean,
)

/** Everything the notification builder needs for the missed intakes of today. */
data class IntakeMissedNotification(
    val day: LocalDate,
    val lines: List<IntakeMissedLine>,
) {
    val showNames: Boolean get() = lines.isNotEmpty() && lines.all { line -> line.showName }
}

/** Slots to cancel and slots whose notification is shown again without marked lines. */
data class IntakeRefresh(
    val cancel: List<IntakeSlot>,
    val update: List<IntakeSlotNotification>,
)

/** Which course notice a notification shows. */
enum class IntakeCourseTitle { LAST_DAY, RESUMES }

/** The inputs of a course notification. [day] is the intake day of the notice. */
data class IntakeCourseNotification(
    val itemId: String,
    val itemName: String,
    val kind: IntakeCourseTitle,
    val day: LocalDate,
    val tomorrow: Boolean = false,
)

/**
 * Decides what intake notifications are due, what is cancelled or updated, and what an
 * action writes. Pure Kotlin, so it is covered by JVM unit tests.
 */
object IntakeNotificationPlanner {
    private val maxWindow = 3.hours
    private val lateAfter = 15.minutes

    /**
     * Slot reminders in (max(checkedAt, now - 3 h), now]; nothing when [checkedAt] is null.
     * A slot fires when at least one of its due lines has an item whose plans, pauses and
     * reminder did not change since [known]; null (a new process) lets all count. The
     * reminder of a firing slot shows every unmarked line of the slot whose item has its
     * reminder on and was not filtered by [known].
     */
    fun due(
        items: List<IntakeItem>,
        known: List<IntakeItem>?,
        records: List<IntakeRecord>,
        settings: IntakeReminderSettings,
        snoozes: List<IntakeSnooze>,
        checkedAt: Instant?,
        now: Instant,
        zone: TimeZone,
    ): List<SlotReminder> {
        if (checkedAt == null) return emptyList()
        val after = maxOf(checkedAt, now - maxWindow)
        val due = intakeRemindersDue(items, records, settings, snoozes, after, now, zone)
        val today = now.toLocalDateTime(zone).date
        return due.mapNotNull { reminder ->
            val dueLines = if (known == null) {
                reminder.lines
            } else {
                reminder.lines.filter { line -> unchanged(known, line.item) }
            }
            if (dueLines.isEmpty()) return@mapNotNull null
            val lines = slotUnmarkedLines(reminder.slot, items, records, today)
                .filter { line ->
                    line.item.reminder.on &&
                        (known == null || unchanged(known, line.item)) &&
                        line.item.firstReminderMoment(reminder.slot, zone) <= now
                }
            if (lines.isEmpty()) null else reminder.copy(lines = lines)
        }
    }

    /** The notification inputs of the due [reminders], in their order. */
    fun notifications(
        reminders: List<SlotReminder>,
        now: Instant,
        zone: TimeZone,
        language: String,
    ): List<IntakeSlotNotification> =
        reminders.map { reminder -> slotNotification(reminder, now, zone, language) }

    /**
     * The notification inputs of one [reminder]. The title is late only from 15 minutes
     * after the planned time of the slot, also for a due reminder.
     */
    fun slotNotification(
        reminder: SlotReminder,
        now: Instant,
        zone: TimeZone,
        language: String,
    ): IntakeSlotNotification {
        val planned = LocalDateTime(reminder.slot.day, reminder.slot.time).toInstant(zone)
        val title = if (now >= planned + lateAfter) IntakeSlotTitle.LATE else IntakeSlotTitle.NORMAL
        val lines = reminder.lines.map { line -> lineText(line, language) }
        val tomorrow = now.toLocalDateTime(zone).date.plus(DatePeriod(days = 1))
        val beforeTime = when {
            now >= planned -> IntakeBeforeTime.NONE
            reminder.slot.day == tomorrow -> IntakeBeforeTime.TOMORROW
            else -> IntakeBeforeTime.TODAY
        }
        return IntakeSlotNotification(
            slot = reminder.slot,
            title = title,
            lines = lines,
            showNames = reminder.lines.isNotEmpty() &&
                reminder.lines.all { line -> line.item.reminder.showName },
            takeAll = lines.size > 1,
            beforeTime = beforeTime,
        )
    }

    /**
     * What to do with the notifications that are on screen for [shown] slots: cancel
     * the slots that are gone, switched off or have nothing unmarked, and silently
     * update only the slots whose set of item ids changed.
     */
    fun refresh(
        shown: List<IntakeShownSlot>,
        items: List<IntakeItem>,
        records: List<IntakeRecord>,
        settings: IntakeReminderSettings,
        now: Instant,
        zone: TimeZone,
        language: String,
    ): IntakeRefresh {
        if (!settings.on) {
            return IntakeRefresh(cancel = shown.map { it.slot }, update = emptyList())
        }
        val today = now.toLocalDateTime(zone).date
        val cancel = mutableListOf<IntakeSlot>()
        val update = mutableListOf<IntakeSlotNotification>()
        for (entry in shown) {
            val slot = entry.slot
            val lines = slotUnmarkedLines(slot, items, records, today)
                .filter { line ->
                    line.item.reminder.on &&
                        line.item.firstReminderMoment(slot, zone) <= now
                }
            if (lines.isEmpty()) {
                cancel.add(slot)
            } else {
                val ids = lines.map { line -> line.item.id }.toSet()
                if (ids != entry.itemIds) {
                    update.add(slotNotification(SlotReminder(slot, lines, now), now, zone, language))
                }
            }
        }
        return IntakeRefresh(cancel = cancel, update = update)
    }

    /**
     * The missed-intake summary of today, or null when there is nothing to list. It holds
     * the intakes of today that became due after [checkedAt] but are older than the three
     * hour window, plus the intakes of [previous] when it belongs to the same day. Only
     * unmarked lines of items with reminders on count, intakes whose slot notification is
     * in [shown] are left out, and nothing is listed without [checkedAt] or with the
     * feature off. A new missed intake counts only when its item did not change since
     * [known]; null (a new process) lets all count. When [wasOn] is false, the reminders
     * were off at the last check, so no new missed intakes are listed. Lines are ordered
     * by time and then by the order of [items].
     */
    fun missed(
        items: List<IntakeItem>,
        records: List<IntakeRecord>,
        settings: IntakeReminderSettings,
        checkedAt: Instant?,
        now: Instant,
        zone: TimeZone,
        known: List<IntakeItem>? = null,
        wasOn: Boolean = true,
        shown: List<IntakeShownSlot> = emptyList(),
        previous: IntakeMissedShown? = null,
    ): IntakeMissedNotification? {
        if (!settings.on || checkedAt == null) return null
        val today = now.toLocalDateTime(zone).date
        val cutoff = now - maxWindow
        val todayLines = intakeDay(items, records, today, today).filter { line ->
            line.item.reminder.on && isUnmarked(line)
        }
        val keys = mutableSetOf<IntakeMissedKey>()
        if (previous != null && previous.day == today) {
            keys += previous.keys
        }
        if (wasOn && cutoff > checkedAt) {
            for (line in todayLines) {
                if (known != null && !unchanged(known, line.item)) continue
                val first = line.item.firstReminderMoment(IntakeSlot(today, line.time), zone)
                if (first > checkedAt && first <= cutoff) {
                    keys += IntakeMissedKey(itemId = line.item.id, time = line.time)
                }
            }
        }
        val lines = todayLines
            .filter { line ->
                val key = IntakeMissedKey(itemId = line.item.id, time = line.time)
                key in keys && shown.none { entry ->
                    entry.slot.day == today &&
                        entry.slot.time == line.time &&
                        line.item.id in entry.itemIds
                }
            }
            .map { line ->
                IntakeMissedLine(
                    itemId = line.item.id,
                    name = line.item.name,
                    time = line.time,
                    showName = line.item.reminder.showName,
                )
            }
        if (lines.isEmpty()) return null
        return IntakeMissedNotification(day = today, lines = lines)
    }

    /**
     * The first day of records a check needs: the earliest of yesterday, the days of
     * [slots] and the days of [snoozes].
     */
    fun recordsFrom(
        today: LocalDate,
        slots: List<IntakeSlot>,
        snoozes: List<IntakeSnooze>,
    ): LocalDate {
        var from = today.minus(DatePeriod(days = 1))
        for (slot in slots) if (slot.day < from) from = slot.day
        for (snooze in snoozes) if (snooze.slot.day < from) from = snooze.slot.day
        return from
    }

    /** Course notices firing in (max(checkedAt, now - 3 h), now]; none without [checkedAt]. */
    fun courseDue(
        items: List<IntakeItem>,
        known: List<IntakeItem>?,
        settings: IntakeReminderSettings,
        checkedAt: Instant?,
        now: Instant,
        zone: TimeZone,
    ): List<IntakeCourseNotification> {
        if (checkedAt == null) return emptyList()
        val after = maxOf(checkedAt, now - maxWindow)
        val tomorrow = now.toLocalDateTime(zone).date.plus(DatePeriod(days = 1))
        return courseNoticesDue(items, settings, after, now, zone).mapNotNull { due ->
            val notice = due.notice
            if (known != null && !unchanged(known, notice.item)) return@mapNotNull null
            val kind = when (notice) {
                is CourseNotice.LastDay -> IntakeCourseTitle.LAST_DAY
                is CourseNotice.Resumes -> IntakeCourseTitle.RESUMES
            }
            IntakeCourseNotification(
                itemId = notice.item.id,
                itemName = notice.item.name,
                kind = kind,
                day = due.day,
                tomorrow = due.day == tomorrow,
            )
        }
    }

    /** Course notification tags that no longer belong to an item with reminders on. */
    fun staleCourseTags(
        activeTags: List<String>,
        items: List<IntakeItem>,
        settings: IntakeReminderSettings,
    ): List<String> {
        val valid = if (settings.course) {
            items.filter { item -> item.reminder.on }.map { item -> item.id }.toSet()
        } else {
            emptySet()
        }
        return activeTags.filterNot { tag -> tag in valid }
    }

    /**
     * The records an action of [slot] writes: the still unmarked lines of the slot whose
     * item id is in [itemIds] (the ids the notification showed). A taken line gets the
     * current local date and time as [IntakeRecord.takenAt], also when the slot belongs
     * to the previous day; a skipped line has no time.
     */
    fun actionRecords(
        slot: IntakeSlot,
        items: List<IntakeItem>,
        records: List<IntakeRecord>,
        now: Instant,
        zone: TimeZone,
        status: IntakeStatus,
        itemIds: Set<String>,
    ): List<IntakeRecord> {
        val local = now.toLocalDateTime(zone)
        val lines = slotUnmarkedLines(slot, items, records, local.date)
            .filter { line -> line.item.id in itemIds }
        val takenAt = if (status == IntakeStatus.TAKEN) {
            LocalDateTime(local.date, LocalTime(local.time.hour, local.time.minute))
        } else {
            null
        }
        return lines.map { line ->
            IntakeRecord(
                itemId = line.item.id,
                day = slot.day,
                time = slot.time,
                status = status,
                amountMilli = line.amountMilli,
                takenAt = takenAt,
            )
        }
    }

    /** Replaces the snooze of the same [slot] with [until]. */
    fun withSnooze(
        snoozes: List<IntakeSnooze>,
        slot: IntakeSlot,
        until: Instant,
    ): List<IntakeSnooze> =
        snoozes.filterNot { snooze -> snooze.slot == slot } + IntakeSnooze(slot, until)

    /** The dose in thousandths as text: 1500 -> "1,5" in Russian, "1.5" in English. */
    fun formatAmount(amountMilli: Int, language: String): String {
        val whole = amountMilli / 1000
        val fraction = amountMilli % 1000
        if (fraction == 0) return whole.toString()
        val fracText = fraction.toString().padStart(3, '0').trimEnd('0')
        val separator = if (language == "ru") "," else "."
        return "$whole$separator$fracText"
    }

    /** The quantity passed to the unit plurals; 2 picks the form of a fractional dose. */
    fun pluralQuantity(amountMilli: Int): Int =
        if (amountMilli % 1000 == 0) amountMilli / 1000 else 2

    /** The inputs of one line of the notification text. */
    fun lineText(line: IntakeLine, language: String): IntakeLineText = IntakeLineText(
        itemId = line.item.id,
        name = line.item.name,
        amountText = formatAmount(line.amountMilli, language),
        unit = line.item.unit,
        quantity = pluralQuantity(line.amountMilli),
        meal = line.meal,
    )

    private fun slotUnmarkedLines(
        slot: IntakeSlot,
        items: List<IntakeItem>,
        records: List<IntakeRecord>,
        today: LocalDate,
    ): List<IntakeLine> =
        intakeDay(items, records, slot.day, today).filter { line ->
            line.time == slot.time && isUnmarked(line)
        }

    private fun unchanged(known: List<IntakeItem>, item: IntakeItem): Boolean {
        val previous = known.firstOrNull { it.id == item.id } ?: return false
        return previous.plans == item.plans &&
            previous.pauses == item.pauses &&
            previous.reminder == item.reminder
    }

    private fun isUnmarked(line: IntakeLine): Boolean =
        line.mark == IntakeMark.WAITING || line.mark == IntakeMark.UNMARKED
}
