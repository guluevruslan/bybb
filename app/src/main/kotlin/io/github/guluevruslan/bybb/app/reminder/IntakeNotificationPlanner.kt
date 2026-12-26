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
import io.github.guluevruslan.bybb.core.intake.intakeDay
import io.github.guluevruslan.bybb.core.intake.intakeRemindersDue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** Which title a slot notification shows. */
enum class IntakeSlotTitle { NORMAL, LATE }

/** The inputs of one line of a slot notification text. */
data class IntakeLineText(
    val name: String,
    val amountText: String,
    val unit: DoseUnit,
    val quantity: Int,
    val meal: MealRelation,
    val emptyPill: Boolean,
)

/** Everything the notification builder needs for one slot. */
data class IntakeSlotNotification(
    val slot: IntakeSlot,
    val title: IntakeSlotTitle,
    val lines: List<IntakeLineText>,
    val showNames: Boolean,
    val takeAll: Boolean,
)

/** Slots to cancel and slots whose notification is shown again without marked lines. */
data class IntakeRefresh(
    val cancel: List<IntakeSlot>,
    val update: List<IntakeSlotNotification>,
)

/** Which course notice a notification shows. */
enum class IntakeCourseTitle { LAST_DAY, PACK_STARTS }

/** The inputs of a course notification. */
data class IntakeCourseNotification(
    val itemId: String,
    val itemName: String,
    val kind: IntakeCourseTitle,
    val day: LocalDate,
)

/**
 * Decides what intake notifications are due, what is cancelled or updated, and what an
 * action writes. Pure Kotlin, so it is covered by JVM unit tests.
 */
object IntakeNotificationPlanner {
    private val maxWindow = 3.hours

    /**
     * Slot reminders in (max(checkedAt, now - 3 h), now]; nothing when [checkedAt] is null.
     * A line counts only when its item's plans, pauses and reminder did not change since
     * [known]; null (a new process) lets all count.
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
        if (known == null) return due
        return due.mapNotNull { reminder ->
            val lines = reminder.lines.filter { line -> unchanged(known, line.item) }
            if (lines.isEmpty()) null else reminder.copy(lines = lines)
        }
    }

    /** The notification inputs of the due [reminders], in their order. */
    fun notifications(
        reminders: List<SlotReminder>,
        zone: TimeZone,
        language: String,
    ): List<IntakeSlotNotification> =
        reminders.map { reminder -> slotNotification(reminder, zone, language) }

    /** The notification inputs of one [reminder]. */
    fun slotNotification(
        reminder: SlotReminder,
        zone: TimeZone,
        language: String,
    ): IntakeSlotNotification {
        val planned = LocalDateTime(reminder.slot.day, reminder.slot.time).toInstant(zone)
        val title = if (reminder.at > planned) IntakeSlotTitle.LATE else IntakeSlotTitle.NORMAL
        val lines = reminder.lines.map { line -> lineText(line, language) }
        return IntakeSlotNotification(
            slot = reminder.slot,
            title = title,
            lines = lines,
            showNames = reminder.lines.isNotEmpty() &&
                reminder.lines.all { line -> line.item.reminder.showName },
            takeAll = lines.size > 1,
        )
    }

    /**
     * What to do with the notifications that are on screen for [shown] slots: cancel
     * the slots that are gone, switched off or have nothing unmarked, and silently
     * update the others with their unmarked lines only.
     */
    fun refresh(
        shown: List<IntakeSlot>,
        items: List<IntakeItem>,
        records: List<IntakeRecord>,
        settings: IntakeReminderSettings,
        now: Instant,
        zone: TimeZone,
        language: String,
    ): IntakeRefresh {
        if (!settings.on) return IntakeRefresh(cancel = shown, update = emptyList())
        val today = now.toLocalDateTime(zone).date
        val cancel = mutableListOf<IntakeSlot>()
        val update = mutableListOf<IntakeSlotNotification>()
        for (slot in shown) {
            val lines = slotUnmarkedLines(slot, items, records, today)
                .filter { line -> line.item.reminder.on }
            if (lines.isEmpty()) {
                cancel.add(slot)
            } else {
                update.add(slotNotification(SlotReminder(slot, lines, now), zone, language))
            }
        }
        return IntakeRefresh(cancel = cancel, update = update)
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
        return courseNoticesDue(items, settings, after, now, zone).mapNotNull { (at, notice) ->
            if (known != null && !unchanged(known, notice.item)) return@mapNotNull null
            val kind = when (notice) {
                is CourseNotice.LastDay -> IntakeCourseTitle.LAST_DAY
                is CourseNotice.PackStarts -> IntakeCourseTitle.PACK_STARTS
            }
            IntakeCourseNotification(
                itemId = notice.item.id,
                itemName = notice.item.name,
                kind = kind,
                day = at.toLocalDateTime(zone).date,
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
     * The records an action of [slot] writes: all still unmarked lines of the slot.
     * A taken line of today gets the current time as [IntakeRecord.takenAt], otherwise
     * the planned time of the slot; a skipped line has no time.
     */
    fun actionRecords(
        slot: IntakeSlot,
        items: List<IntakeItem>,
        records: List<IntakeRecord>,
        now: Instant,
        zone: TimeZone,
        status: IntakeStatus,
    ): List<IntakeRecord> {
        val local = now.toLocalDateTime(zone)
        val lines = slotUnmarkedLines(slot, items, records, local.date)
        val takenAt = if (status == IntakeStatus.TAKEN) {
            if (slot.day == local.date) {
                LocalTime(local.time.hour, local.time.minute)
            } else {
                slot.time
            }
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
        name = line.item.name,
        amountText = formatAmount(line.amountMilli, language),
        unit = line.item.unit,
        quantity = pluralQuantity(line.amountMilli),
        meal = line.item.meal,
        emptyPill = line.pill?.empty == true,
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
