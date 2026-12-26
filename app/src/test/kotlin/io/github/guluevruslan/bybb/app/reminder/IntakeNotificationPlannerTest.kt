package io.github.guluevruslan.bybb.app.reminder

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakeLine
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakePause
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeReminder
import io.github.guluevruslan.bybb.core.intake.IntakeReminderSettings
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeSlot
import io.github.guluevruslan.bybb.core.intake.IntakeSnooze
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PillOfPack
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.intake.SlotReminder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone

class IntakeNotificationPlannerTest {
    private val utc = TimeZone.UTC
    private val day = LocalDate(2026, 1, 10)
    private val slot = IntakeSlot(day, LocalTime(8, 0))

    private fun instant(text: String): Instant = Instant.parse(text)

    private fun time(hour: Int, minute: Int) = LocalTime(hour, minute)

    private fun plan(
        from: LocalDate = day,
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        times: List<IntakeTime> = listOf(IntakeTime(LocalTime(8, 0), 2000)),
    ) = IntakePlan(from = from, start = start, repeat = repeat, end = end, times = times)

    private fun item(
        id: String = "a",
        name: String = "Омега-3",
        unit: DoseUnit = DoseUnit.CAPSULE,
        meal: MealRelation = MealRelation.ANY,
        plans: List<IntakePlan> = listOf(plan()),
        pauses: List<IntakePause> = emptyList(),
        reminder: IntakeReminder = IntakeReminder(),
    ) = IntakeItem(
        id = id,
        name = name,
        kind = IntakeKind.SUPPLEMENT,
        unit = unit,
        meal = meal,
        plans = plans,
        pauses = pauses,
        reminder = reminder,
    )

    private fun taken(
        itemId: String = "a",
        at: LocalTime = LocalTime(8, 0),
    ) = IntakeRecord(
        itemId = itemId,
        day = day,
        time = at,
        status = IntakeStatus.TAKEN,
        amountMilli = 2000,
        takenAt = at,
    )

    @Test
    fun dueNeedsACheckTimeAndLooksBackThreeHours() {
        val items = listOf(item())
        val now = instant("2026-01-10T08:05:00Z")

        // Without a stored check time nothing is due (the first start).
        assertTrue(
            IntakeNotificationPlanner.due(
                items = items,
                known = null,
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                checkedAt = null,
                now = now,
                zone = utc,
            ).isEmpty(),
        )

        val due = IntakeNotificationPlanner.due(
            items = items,
            known = null,
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            checkedAt = instant("2026-01-10T07:00:00Z"),
            now = now,
            zone = utc,
        )
        assertEquals(1, due.size)
        assertEquals(slot, due.single().slot)
        assertEquals(instant("2026-01-10T08:00:00Z"), due.single().at)
        assertEquals(listOf("a"), due.single().lines.map { it.item.id })

        // Three and a half hours back is outside the window.
        assertTrue(
            IntakeNotificationPlanner.due(
                items = items,
                known = null,
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                checkedAt = instant("2026-01-09T10:00:00Z"),
                now = instant("2026-01-10T11:30:00Z"),
                zone = utc,
            ).isEmpty(),
        )

        // Switched off in the settings: nothing.
        assertTrue(
            IntakeNotificationPlanner.due(
                items = items,
                known = null,
                records = emptyList(),
                settings = IntakeReminderSettings(on = false),
                snoozes = emptyList(),
                checkedAt = instant("2026-01-10T07:00:00Z"),
                now = now,
                zone = utc,
            ).isEmpty(),
        )
    }

    @Test
    fun dueCountsOnlyLinesWhosePlansPausesAndReminderDidNotChange() {
        val now = instant("2026-01-10T08:05:00Z")
        val checkedAt = instant("2026-01-10T07:00:00Z")
        val newItem = item(reminder = IntakeReminder(mode = ReminderMode.Once))
        val changedPlan = item(
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 1000)))),
            reminder = IntakeReminder(mode = ReminderMode.Once),
        )
        val changedPause = item(
            pauses = listOf(IntakePause(from = day.minusDays(1))),
            reminder = IntakeReminder(mode = ReminderMode.Once),
        )
        val changedReminder = item(
            reminder = IntakeReminder(on = true, mode = ReminderMode.Once, showName = true),
        )
        val unchanged = item(reminder = IntakeReminder(mode = ReminderMode.Once))

        fun dueWith(known: List<IntakeItem>?) = IntakeNotificationPlanner.due(
            items = listOf(newItem),
            known = known,
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            checkedAt = checkedAt,
            now = now,
            zone = utc,
        )

        // A new process remembers nothing and lets all count.
        assertEquals(1, dueWith(null).size)
        // The same item from the last check counts.
        assertEquals(1, dueWith(listOf(unchanged)).size)
        // Changed plans, pauses or reminder do not fire at once.
        assertTrue(dueWith(listOf(changedPlan)).isEmpty())
        assertTrue(dueWith(listOf(changedPause)).isEmpty())
        assertTrue(dueWith(listOf(changedReminder)).isEmpty())
        // A removed item does not count either.
        assertTrue(dueWith(listOf(item(id = "other"))).isEmpty())
    }

    private fun LocalDate.minusDays(days: Int): LocalDate =
        LocalDate.fromEpochDays(toEpochDays() - days)

    @Test
    fun slotNotificationHasTheTitleLinesAndPrivacyInputs() {
        val planned = SlotReminder(
            slot = slot,
            lines = listOf(
                IntakeLine(
                    item = item(name = "Омега-3", meal = MealRelation.WITH),
                    time = LocalTime(8, 0),
                    amountMilli = 2000,
                    mark = IntakeMark.WAITING,
                    takenAt = null,
                    pill = null,
                ),
            ),
            at = instant("2026-01-10T08:00:00Z"),
        )
        val normal = IntakeNotificationPlanner.slotNotification(planned, utc, "ru")
        assertEquals(IntakeSlotTitle.NORMAL, normal.title)
        assertEquals(1, normal.lines.size)
        assertFalse(normal.takeAll)
        assertFalse(normal.showNames)
        val line = normal.lines.single()
        assertEquals("Омега-3", line.name)
        assertEquals("2", line.amountText)
        assertEquals(DoseUnit.CAPSULE, line.unit)
        assertEquals(2, line.quantity)
        assertEquals(MealRelation.WITH, line.meal)
        assertFalse(line.emptyPill)

        val late = IntakeNotificationPlanner.slotNotification(
            planned.copy(at = instant("2026-01-10T08:15:00Z")),
            utc,
            "ru",
        )
        assertEquals(IntakeSlotTitle.LATE, late.title)

        val second = item(id = "b", name = "Магний", reminder = IntakeReminder(showName = true))
        val several = planned.copy(
            lines = planned.lines + IntakeLine(
                item = second,
                time = LocalTime(8, 0),
                amountMilli = 500,
                mark = IntakeMark.WAITING,
                takenAt = null,
                pill = null,
            ),
        )
        val two = IntakeNotificationPlanner.slotNotification(several, utc, "en")
        assertTrue(two.takeAll)
        assertEquals("0.5", two.lines.last().amountText)
        assertEquals(2, two.lines.last().quantity)
        // Not every item shows its name, so the lock screen stays private.
        assertFalse(two.showNames)

        val allNamed = several.copy(
            lines = listOf(
                several.lines.last().copy(item = second),
                several.lines.last().copy(item = second.copy(id = "c")),
            ),
        )
        assertTrue(IntakeNotificationPlanner.slotNotification(allNamed, utc, "ru").showNames)
    }

    @Test
    fun lineTextShowsFractionEmptyPillAndRussianSeparator() {
        val line = IntakeLine(
            item = item(meal = MealRelation.WITH),
            time = LocalTime(8, 0),
            amountMilli = 1500,
            mark = IntakeMark.WAITING,
            takenAt = null,
            pill = PillOfPack(number = 24, total = 28, empty = true),
        )
        val ru = IntakeNotificationPlanner.lineText(line, "ru")
        assertEquals("1,5", ru.amountText)
        assertEquals(2, ru.quantity)
        assertTrue(ru.emptyPill)
        assertEquals(MealRelation.WITH, ru.meal)

        val en = IntakeNotificationPlanner.lineText(line.copy(amountMilli = 1000), "en")
        assertEquals("1", en.amountText)
        assertEquals(1, en.quantity)
    }

    @Test
    fun refreshUpdatesSilentlyOrCancelsGoneAndFinishedSlots() {
        val other = item(id = "b", name = "Магний")
        val both = listOf(item(), other)
        val now = instant("2026-01-10T08:30:00Z")

        // One of two lines is marked: the slot is updated without it.
        val update = IntakeNotificationPlanner.refresh(
            shown = listOf(slot),
            items = both,
            records = listOf(taken("a")),
            settings = IntakeReminderSettings(),
            now = now,
            zone = utc,
            language = "ru",
        )
        assertTrue(update.cancel.isEmpty())
        assertEquals(1, update.update.size)
        assertEquals(listOf("b"), update.update.single().lines.map { it.name })
        assertEquals(IntakeSlotTitle.LATE, update.update.single().title)

        // Everything is marked: the slot is cancelled.
        val cancel = IntakeNotificationPlanner.refresh(
            shown = listOf(slot),
            items = both,
            records = listOf(taken("a"), taken("b")),
            settings = IntakeReminderSettings(),
            now = now,
            zone = utc,
            language = "ru",
        )
        assertEquals(listOf(slot), cancel.cancel)
        assertTrue(cancel.update.isEmpty())

        // The item is gone or its reminder is off.
        val gone = IntakeNotificationPlanner.refresh(
            shown = listOf(slot),
            items = listOf(item(reminder = IntakeReminder(on = false))),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            now = now,
            zone = utc,
            language = "ru",
        )
        assertEquals(listOf(slot), gone.cancel)

        // The feature is switched off.
        val off = IntakeNotificationPlanner.refresh(
            shown = listOf(slot),
            items = both,
            records = emptyList(),
            settings = IntakeReminderSettings(on = false),
            now = now,
            zone = utc,
            language = "ru",
        )
        assertEquals(listOf(slot), off.cancel)
        assertTrue(off.update.isEmpty())
    }

    @Test
    fun actionRecordsWriteOnlyUnmarkedLinesOfTheSlot() {
        val other = item(id = "b", name = "Магний", plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 500)))))

        val todayTaken = IntakeNotificationPlanner.actionRecords(
            slot = slot,
            items = listOf(item(), other),
            records = listOf(taken("a")),
            now = instant("2026-01-10T10:15:00Z"),
            zone = utc,
            status = IntakeStatus.TAKEN,
        )
        assertEquals(1, todayTaken.size)
        val record = todayTaken.single()
        assertEquals("b", record.itemId)
        assertEquals(day, record.day)
        assertEquals(LocalTime(8, 0), record.time)
        assertEquals(IntakeStatus.TAKEN, record.status)
        assertEquals(500, record.amountMilli)
        assertEquals(LocalTime(10, 15), record.takenAt)

        // A past slot takes the planned time and skipping has no time.
        val pastSlot = IntakeSlot(day.minusDays(1), LocalTime(8, 0))
        val pastTaken = IntakeNotificationPlanner.actionRecords(
            slot = pastSlot,
            items = listOf(item(plans = listOf(plan(from = day.minusDays(2))))),
            records = emptyList(),
            now = instant("2026-01-10T10:15:00Z"),
            zone = utc,
            status = IntakeStatus.TAKEN,
        )
        assertEquals(LocalTime(8, 0), pastTaken.single().takenAt)

        val skipped = IntakeNotificationPlanner.actionRecords(
            slot = slot,
            items = listOf(item()),
            records = emptyList(),
            now = instant("2026-01-10T10:15:00Z"),
            zone = utc,
            status = IntakeStatus.SKIPPED,
        )
        assertEquals(IntakeStatus.SKIPPED, skipped.single().status)
        assertNull(skipped.single().takenAt)

        // Everything is marked: nothing to write.
        assertTrue(
            IntakeNotificationPlanner.actionRecords(
                slot = slot,
                items = listOf(item()),
                records = listOf(taken()),
                now = instant("2026-01-10T10:15:00Z"),
                zone = utc,
                status = IntakeStatus.TAKEN,
            ).isEmpty(),
        )
    }

    @Test
    fun snoozeReplacesTheSameSlotOnly() {
        val otherSlot = IntakeSlot(day, LocalTime(12, 0))
        val first = instant("2026-01-10T08:30:00Z")
        val second = instant("2026-01-10T10:00:00Z")
        val result = IntakeNotificationPlanner.withSnooze(
            snoozes = listOf(IntakeSnooze(slot, first), IntakeSnooze(otherSlot, first)),
            slot = slot,
            until = second,
        )
        assertEquals(2, result.size)
        assertEquals(listOf(otherSlot to first, slot to second), result.map { it.slot to it.until })
    }

    @Test
    fun courseDueShowsLastDayAndPackStartOnce() {
        val lastDayItem = item(
            id = "course",
            name = "Железо",
            plans = listOf(plan(from = day.minusDays(5), end = CourseEnd.Until(day))),
        )
        val packItem = item(
            id = "pack",
            name = "Противозачаточные",
            unit = DoseUnit.TABLET,
            plans = listOf(
                plan(
                    from = LocalDate(2025, 12, 13),
                    start = LocalDate(2025, 12, 13),
                    repeat = IntakeRepeat.Pack(21, 0, 7),
                ),
            ),
        )
        val checkedAt = instant("2026-01-10T07:00:00Z")
        val now = instant("2026-01-10T08:05:00Z")

        val due = IntakeNotificationPlanner.courseDue(
            items = listOf(lastDayItem, packItem),
            known = null,
            settings = IntakeReminderSettings(),
            checkedAt = checkedAt,
            now = now,
            zone = utc,
        )
        assertEquals(2, due.size)
        val last = due.first { it.itemId == "course" }
        assertEquals(IntakeCourseTitle.LAST_DAY, last.kind)
        assertEquals("Железо", last.itemName)
        assertEquals(day, last.day)
        val pack = due.first { it.itemId == "pack" }
        assertEquals(IntakeCourseTitle.PACK_STARTS, pack.kind)
        assertEquals(day, pack.day)

        assertTrue(
            IntakeNotificationPlanner.courseDue(
                items = listOf(lastDayItem, packItem),
                known = null,
                settings = IntakeReminderSettings(course = false),
                checkedAt = checkedAt,
                now = now,
                zone = utc,
            ).isEmpty(),
        )
        assertTrue(
            IntakeNotificationPlanner.courseDue(
                items = listOf(lastDayItem, packItem),
                known = listOf(
                    lastDayItem.copy(pauses = listOf(IntakePause(from = day.minusDays(1)))),
                    packItem,
                ),
                settings = IntakeReminderSettings(),
                checkedAt = checkedAt,
                now = now,
                zone = utc,
            ).map { it.itemId } == listOf("pack"),
        )
    }

    @Test
    fun staleCourseTagsDropGoneAndSwitchedOffItems() {
        val items = listOf(
            item(id = "on"),
            item(id = "off", reminder = IntakeReminder(on = false)),
        )
        assertEquals(
            listOf("off", "deleted"),
            IntakeNotificationPlanner.staleCourseTags(
                activeTags = listOf("on", "off", "deleted"),
                items = items,
                settings = IntakeReminderSettings(),
            ),
        )
        assertEquals(
            listOf("on", "off", "deleted"),
            IntakeNotificationPlanner.staleCourseTags(
                activeTags = listOf("on", "off", "deleted"),
                items = items,
                settings = IntakeReminderSettings(course = false),
            ),
        )
    }
}
