package io.github.guluevruslan.bybb.app.reminder

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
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
import io.github.guluevruslan.bybb.core.intake.ReminderMode
import io.github.guluevruslan.bybb.core.intake.SlotReminder
import io.github.guluevruslan.bybb.core.intake.nextIntakeReminderAt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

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
        plans: List<IntakePlan> = listOf(plan()),
        pauses: List<IntakePause> = emptyList(),
        finishedOn: LocalDate? = null,
        reminder: IntakeReminder = IntakeReminder(on = true),
    ) = IntakeItem(
        id = id,
        name = name,
        unit = unit,
        plans = plans,
        pauses = pauses,
        finishedOn = finishedOn,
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
        takenAt = LocalDateTime(day, at),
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
        val newItem = item(reminder = IntakeReminder(on = true, mode = ReminderMode.Once))
        val changedPlan = item(
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 1000)))),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Once),
        )
        val changedPause = item(
            pauses = listOf(IntakePause(from = day.minusDays(1))),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Once),
        )
        val changedReminder = item(
            reminder = IntakeReminder(on = true, mode = ReminderMode.Once, showName = true),
        )
        val unchanged = item(reminder = IntakeReminder(on = true, mode = ReminderMode.Once))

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
                    item = item(name = "Омега-3"),
                    time = LocalTime(8, 0),
                    amountMilli = 2000,
                    mark = IntakeMark.WAITING,
                    takenAt = null,
                    meal = MealRelation.WITH,
                ),
            ),
            at = instant("2026-01-10T08:00:00Z"),
        )
        val normal = IntakeNotificationPlanner.slotNotification(
            planned,
            instant("2026-01-10T08:00:00Z"),
            utc,
            "ru",
        )
        assertEquals(IntakeSlotTitle.NORMAL, normal.title)
        assertEquals(1, normal.lines.size)
        assertFalse(normal.takeAll)
        assertFalse(normal.showNames)
        val line = normal.lines.single()
        assertEquals("a", line.itemId)
        assertEquals("Омега-3", line.name)
        assertEquals("2", line.amountText)
        assertEquals(DoseUnit.CAPSULE, line.unit)
        assertEquals(2, line.quantity)
        assertEquals(MealRelation.WITH, line.meal)

        // The title becomes late only from 15 minutes after the planned time.
        assertEquals(
            IntakeSlotTitle.NORMAL,
            IntakeNotificationPlanner.slotNotification(
                planned,
                instant("2026-01-10T08:14:59Z"),
                utc,
                "ru",
            ).title,
        )
        val late = IntakeNotificationPlanner.slotNotification(
            planned,
            instant("2026-01-10T08:15:00Z"),
            utc,
            "ru",
        )
        assertEquals(IntakeSlotTitle.LATE, late.title)
        // Also for a due reminder whose moment was the planned time.
        assertEquals(
            IntakeSlotTitle.LATE,
            IntakeNotificationPlanner.notifications(
                listOf(planned),
                instant("2026-01-10T08:20:00Z"),
                utc,
                "ru",
            ).single().title,
        )

        val second = item(id = "b", name = "Магний", reminder = IntakeReminder(on = true, showName = true))
        val several = planned.copy(
            lines = planned.lines + IntakeLine(
                item = second,
                time = LocalTime(8, 0),
                amountMilli = 500,
                mark = IntakeMark.WAITING,
                takenAt = null,
                meal = MealRelation.ANY,
            ),
        )
        val two = IntakeNotificationPlanner.slotNotification(
            several,
            instant("2026-01-10T08:00:00Z"),
            utc,
            "en",
        )
        assertTrue(two.takeAll)
        assertEquals(listOf("a", "b"), two.lines.map { it.itemId })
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
        assertTrue(
            IntakeNotificationPlanner.slotNotification(
                allNamed,
                instant("2026-01-10T08:00:00Z"),
                utc,
                "ru",
            ).showNames,
        )
    }

    @Test
    fun lineTextShowsFractionAndRussianSeparator() {
        val line = IntakeLine(
            item = item(),
            time = LocalTime(8, 0),
            amountMilli = 1500,
            mark = IntakeMark.WAITING,
            takenAt = null,
            meal = MealRelation.WITH,
        )
        val ru = IntakeNotificationPlanner.lineText(line, "ru")
        assertEquals("1,5", ru.amountText)
        assertEquals(2, ru.quantity)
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
        val bothShown = listOf(IntakeShownSlot(slot, setOf("a", "b")))

        // One of two lines is marked: the slot is updated without it.
        val update = IntakeNotificationPlanner.refresh(
            shown = bothShown,
            items = both,
            records = listOf(taken("a")),
            settings = IntakeReminderSettings(),
            now = now,
            zone = utc,
            language = "ru",
        )
        assertTrue(update.cancel.isEmpty())
        assertEquals(1, update.update.size)
        assertEquals(listOf("Магний"), update.update.single().lines.map { it.name })
        assertEquals(listOf("b"), update.update.single().lines.map { it.itemId })
        assertEquals(IntakeSlotTitle.LATE, update.update.single().title)

        // The notification already shows the same items: nothing to post.
        val same = IntakeNotificationPlanner.refresh(
            shown = listOf(IntakeShownSlot(slot, setOf("b"))),
            items = both,
            records = listOf(taken("a")),
            settings = IntakeReminderSettings(),
            now = now,
            zone = utc,
            language = "ru",
        )
        assertTrue(same.cancel.isEmpty())
        assertTrue(same.update.isEmpty())

        // Everything is marked: the slot is cancelled.
        val cancel = IntakeNotificationPlanner.refresh(
            shown = bothShown,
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
            shown = bothShown,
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
            shown = bothShown,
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
    fun dueShowsEveryUnmarkedEnabledLineOfTheSlot() {
        val now = instant("2026-01-10T08:30:00Z")
        val repeatPlan = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 500))))
        val once = item(id = "a", reminder = IntakeReminder(on = true, mode = ReminderMode.Once))
        val repeat = item(
            id = "b",
            name = "Магний",
            plans = repeatPlan,
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(30)),
        )
        val off = item(id = "off", name = "Скрытый", reminder = IntakeReminder(on = false))
        val changed = item(
            id = "changed",
            name = "Новый",
            plans = repeatPlan,
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(30)),
        )
        val known = listOf(
            once,
            repeat,
            off,
            changed.copy(plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 1000))))),
        )
        val items = listOf(once, repeat, off, changed)

        // Only the repeating item is due at 08:30, but the unmarked line of the once
        // item is shown too; the off and the changed one are not.
        val due = IntakeNotificationPlanner.due(
            items = items,
            known = known,
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            checkedAt = instant("2026-01-10T08:20:00Z"),
            now = now,
            zone = utc,
        )
        assertEquals(1, due.size)
        assertEquals(instant("2026-01-10T08:30:00Z"), due.single().at)
        assertEquals(listOf("a", "b"), due.single().lines.map { it.item.id })

        // A new process lets the changed item count too, still without the off one.
        val fresh = IntakeNotificationPlanner.due(
            items = items,
            known = null,
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            checkedAt = instant("2026-01-10T08:20:00Z"),
            now = now,
            zone = utc,
        )
        assertEquals(listOf("a", "b", "changed"), fresh.single().lines.map { it.item.id })
    }

    @Test
    fun recordsFromTakesTheEarliestOfYesterdaySlotsSnoozesAndActionSlot() {
        val today = LocalDate(2026, 1, 10)
        assertEquals(
            LocalDate(2026, 1, 9),
            IntakeNotificationPlanner.recordsFrom(today, emptyList(), emptyList()),
        )
        assertEquals(
            LocalDate(2026, 1, 6),
            IntakeNotificationPlanner.recordsFrom(
                today,
                listOf(IntakeSlot(LocalDate(2026, 1, 6), LocalTime(8, 0)), slot),
                listOf(
                    IntakeSnooze(
                        IntakeSlot(LocalDate(2026, 1, 8), LocalTime(9, 0)),
                        instant("2026-01-10T08:30:00Z"),
                    ),
                ),
            ),
        )
        assertEquals(
            LocalDate(2026, 1, 4),
            IntakeNotificationPlanner.recordsFrom(
                today,
                listOf(slot, IntakeSlot(LocalDate(2026, 1, 7), LocalTime(8, 0))),
                listOf(
                    IntakeSnooze(
                        IntakeSlot(LocalDate(2026, 1, 4), LocalTime(9, 0)),
                        instant("2026-01-10T08:30:00Z"),
                    ),
                ),
            ),
        )
        // A slot of the action in the past wins over the yesterday border.
        assertEquals(
            LocalDate(2026, 1, 3),
            IntakeNotificationPlanner.recordsFrom(
                today,
                listOf(IntakeSlot(LocalDate(2026, 1, 3), LocalTime(8, 0))),
                emptyList(),
            ),
        )
        // Future slots do not move the range forward.
        assertEquals(
            LocalDate(2026, 1, 9),
            IntakeNotificationPlanner.recordsFrom(
                today,
                listOf(IntakeSlot(LocalDate(2026, 1, 12), LocalTime(8, 0))),
                emptyList(),
            ),
        )
    }

    @Test
    fun actionRecordsWriteOnlyUnmarkedLinesOfTheSlot() {
        val other = item(
            id = "b",
            name = "Магний",
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 500)))),
        )

        val todayTaken = IntakeNotificationPlanner.actionRecords(
            slot = slot,
            items = listOf(item(), other),
            records = listOf(taken("a")),
            now = instant("2026-01-10T10:15:00Z"),
            zone = utc,
            status = IntakeStatus.TAKEN,
            itemIds = setOf("a", "b"),
        )
        assertEquals(1, todayTaken.size)
        val record = todayTaken.single()
        assertEquals("b", record.itemId)
        assertEquals(day, record.day)
        assertEquals(LocalTime(8, 0), record.time)
        assertEquals(IntakeStatus.TAKEN, record.status)
        assertEquals(500, record.amountMilli)
        assertEquals(LocalDateTime(day, LocalTime(10, 15)), record.takenAt)

        // Only the item ids shown by the notification are written, even when the
        // slot has more unmarked items.
        val shownOnly = IntakeNotificationPlanner.actionRecords(
            slot = slot,
            items = listOf(item(), other),
            records = emptyList(),
            now = instant("2026-01-10T10:15:00Z"),
            zone = utc,
            status = IntakeStatus.TAKEN,
            itemIds = setOf("a"),
        )
        assertEquals(listOf("a"), shownOnly.map { it.itemId })

        // A past slot takes the current local date and time and skipping has no time.
        val pastSlot = IntakeSlot(day.minusDays(1), LocalTime(8, 0))
        val pastTaken = IntakeNotificationPlanner.actionRecords(
            slot = pastSlot,
            items = listOf(item(plans = listOf(plan(from = day.minusDays(2))))),
            records = emptyList(),
            now = instant("2026-01-10T10:15:00Z"),
            zone = utc,
            status = IntakeStatus.TAKEN,
            itemIds = setOf("a"),
        )
        assertEquals(LocalDateTime(day, LocalTime(10, 15)), pastTaken.single().takenAt)

        // Taken after midnight for a slot of the previous day keeps the current moment.
        val beforeMidnight = IntakeSlot(day, LocalTime(23, 0))
        val afterMidnight = IntakeNotificationPlanner.actionRecords(
            slot = beforeMidnight,
            items = listOf(item(plans = listOf(plan(times = listOf(IntakeTime(LocalTime(23, 0), 2000)))))),
            records = emptyList(),
            now = instant("2026-01-11T00:30:00Z"),
            zone = utc,
            status = IntakeStatus.TAKEN,
            itemIds = setOf("a"),
        )
        assertEquals(
            LocalDateTime(LocalDate(2026, 1, 11), LocalTime(0, 30)),
            afterMidnight.single().takenAt,
        )

        val skipped = IntakeNotificationPlanner.actionRecords(
            slot = slot,
            items = listOf(item()),
            records = emptyList(),
            now = instant("2026-01-10T10:15:00Z"),
            zone = utc,
            status = IntakeStatus.SKIPPED,
            itemIds = setOf("a"),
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
                itemIds = setOf("a"),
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
    fun courseDueShowsLastDayAndResumeOnce() {
        val lastDayItem = item(
            id = "course",
            name = "Железо",
            plans = listOf(plan(from = day.minusDays(5), end = CourseEnd.Until(day))),
        )
        val breaksItem = item(
            id = "breaks",
            name = "Магний",
            unit = DoseUnit.CAPSULE,
            plans = listOf(
                plan(
                    from = LocalDate(2025, 12, 13),
                    start = LocalDate(2025, 12, 13),
                    repeat = IntakeRepeat.Breaks(21, 7, io.github.guluevruslan.bybb.core.intake.PeriodUnit.DAY),
                ),
            ),
        )
        val checkedAt = instant("2026-01-10T07:00:00Z")
        val now = instant("2026-01-10T08:05:00Z")

        val due = IntakeNotificationPlanner.courseDue(
            items = listOf(lastDayItem, breaksItem),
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
        val resumes = due.first { it.itemId == "breaks" }
        assertEquals(IntakeCourseTitle.RESUMES, resumes.kind)
        assertEquals(day, resumes.day)

        assertTrue(
            IntakeNotificationPlanner.courseDue(
                items = listOf(lastDayItem, breaksItem),
                known = null,
                settings = IntakeReminderSettings(course = false),
                checkedAt = checkedAt,
                now = now,
                zone = utc,
            ).isEmpty(),
        )
        assertTrue(
            IntakeNotificationPlanner.courseDue(
                items = listOf(lastDayItem, breaksItem),
                known = listOf(
                    lastDayItem.copy(pauses = listOf(IntakePause(from = day.minusDays(1)))),
                    breaksItem,
                ),
                settings = IntakeReminderSettings(),
                checkedAt = checkedAt,
                now = now,
                zone = utc,
            ).map { it.itemId } == listOf("breaks"),
        )
    }

    @Test
    fun switchedOffIntakeKindsShowNothingAndCancelShownNotifications() {
        val items = listOf(item())
        val now = instant("2026-01-10T08:05:00Z")
        val checkedAt = instant("2026-01-10T07:00:00Z")

        // "Time to take" off: nothing is due and shown slots are cancelled.
        val offTake = IntakeReminderSettings(on = false, mode = ReminderMode.Repeat(30))
        assertTrue(
            IntakeNotificationPlanner.due(
                items = items,
                known = null,
                records = emptyList(),
                settings = offTake,
                snoozes = emptyList(),
                checkedAt = checkedAt,
                now = now,
                zone = utc,
            ).isEmpty(),
        )
        val refresh = IntakeNotificationPlanner.refresh(
            shown = listOf(IntakeShownSlot(slot, setOf("a"))),
            items = items,
            records = emptyList(),
            settings = offTake,
            now = now,
            zone = utc,
            language = "ru",
        )
        assertEquals(listOf(slot), refresh.cancel)
        assertTrue(refresh.update.isEmpty())

        // "Start and end of a course" off: no course notifications due.
        assertTrue(
            IntakeNotificationPlanner.courseDue(
                items = listOf(
                    item(
                        plans = listOf(
                            plan(
                                end = CourseEnd.Length(1, io.github.guluevruslan.bybb.core.intake.PeriodUnit.DAY),
                            ),
                        ),
                    ),
                ),
                known = null,
                settings = IntakeReminderSettings(course = false),
                checkedAt = checkedAt,
                now = now,
                zone = utc,
            ).isEmpty(),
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

    @Test
    fun notificationBeforeTheIntakeTimeShowsAllPassedUnmarkedLines() {
        val early = item(
            id = "a",
            name = "Железо",
            reminder = IntakeReminder(on = true, beforeMinutes = 30),
        )
        val later = item(
            id = "b",
            name = "Магний",
            reminder = IntakeReminder(on = true, beforeMinutes = 15),
        )
        val items = listOf(early, later)

        val due730 = IntakeNotificationPlanner.due(
            items = items,
            known = null,
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            checkedAt = instant("2026-01-10T07:20:00Z"),
            now = instant("2026-01-10T07:30:00Z"),
            zone = utc,
        )
        assertEquals(1, due730.size)
        assertEquals(listOf("a"), due730.single().lines.map { it.item.id })
        val earlyNotification = IntakeNotificationPlanner.slotNotification(
            due730.single(),
            instant("2026-01-10T07:30:00Z"),
            utc,
            "ru",
        )
        assertEquals(IntakeBeforeTime.TODAY, earlyNotification.beforeTime)
        assertEquals(listOf("a"), earlyNotification.lines.map { it.itemId })

        val due745 = IntakeNotificationPlanner.due(
            items = items,
            known = null,
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            checkedAt = instant("2026-01-10T07:30:00Z"),
            now = instant("2026-01-10T07:45:00Z"),
            zone = utc,
        )
        assertEquals(1, due745.size)
        assertEquals(listOf("a", "b"), due745.single().lines.map { it.item.id })
        val laterNotification = IntakeNotificationPlanner.slotNotification(
            due745.single(),
            instant("2026-01-10T07:45:00Z"),
            utc,
            "ru",
        )
        assertEquals(IntakeBeforeTime.TODAY, laterNotification.beforeTime)
        assertTrue(laterNotification.takeAll)
        assertEquals(listOf("a", "b"), laterNotification.lines.map { it.itemId })

        val atTime = IntakeNotificationPlanner.slotNotification(
            due745.single(),
            instant("2026-01-10T08:00:00Z"),
            utc,
            "ru",
        )
        assertEquals(IntakeBeforeTime.NONE, atTime.beforeTime)

        // Marked before the reminder: nothing is due at 07:30.
        val marked = listOf(
            IntakeRecord(
                itemId = "a",
                day = day,
                time = LocalTime(8, 0),
                status = IntakeStatus.TAKEN,
                amountMilli = 2000,
                takenAt = LocalDateTime(day, LocalTime(7, 10)),
            ),
        )
        assertTrue(
            IntakeNotificationPlanner.due(
                items = items,
                known = null,
                records = marked,
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                checkedAt = instant("2026-01-10T07:20:00Z"),
                now = instant("2026-01-10T07:30:00Z"),
                zone = utc,
            ).isEmpty(),
        )

        val refresh = IntakeNotificationPlanner.refresh(
            shown = listOf(IntakeShownSlot(slot, setOf("a"))),
            items = items,
            records = emptyList(),
            settings = IntakeReminderSettings(),
            now = instant("2026-01-10T07:35:00Z"),
            zone = utc,
            language = "ru",
        )
        assertTrue(refresh.update.isEmpty())
        assertTrue(refresh.cancel.isEmpty())
    }

    @Test
    fun beforeTimeIsTodayTomorrowOrNoneAroundTheIntake() {
        val day8 = item(
            reminder = IntakeReminder(on = true, beforeMinutes = 30),
        )
        val day8Line = IntakeLine(
            item = day8,
            time = LocalTime(8, 0),
            amountMilli = 2000,
            mark = IntakeMark.WAITING,
            takenAt = null,
            meal = MealRelation.ANY,
        )
        val daySlot = IntakeSlot(day, LocalTime(8, 0))
        val todayReminder = SlotReminder(daySlot, listOf(day8Line), instant("2026-01-10T07:30:00Z"))
        assertEquals(
            IntakeBeforeTime.TODAY,
            IntakeNotificationPlanner.slotNotification(
                todayReminder,
                instant("2026-01-10T07:30:00Z"),
                utc,
                "ru",
            ).beforeTime,
        )
        assertEquals(
            IntakeBeforeTime.NONE,
            IntakeNotificationPlanner.slotNotification(
                todayReminder,
                instant("2026-01-10T08:00:00Z"),
                utc,
                "ru",
            ).beforeTime,
        )
        assertEquals(
            IntakeBeforeTime.NONE,
            IntakeNotificationPlanner.slotNotification(
                todayReminder,
                instant("2026-01-10T08:01:00Z"),
                utc,
                "ru",
            ).beforeTime,
        )

        val tomorrow = LocalDate(2026, 1, 11)
        val midnightItem = item(
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(0, 10), 2000)))),
            reminder = IntakeReminder(on = true, beforeMinutes = 30),
        )
        val midnightLine = day8Line.copy(item = midnightItem, time = LocalTime(0, 10))
        val tomorrowSlot = IntakeSlot(tomorrow, LocalTime(0, 10))
        val tomorrowReminder = SlotReminder(
            tomorrowSlot,
            listOf(midnightLine),
            instant("2026-01-10T23:40:00Z"),
        )
        val tomorrowNotification = IntakeNotificationPlanner.slotNotification(
            tomorrowReminder,
            instant("2026-01-10T23:40:00Z"),
            utc,
            "ru",
        )
        assertEquals(IntakeBeforeTime.TOMORROW, tomorrowNotification.beforeTime)
        // At the planned moment and after it the prefix is gone.
        assertEquals(
            IntakeBeforeTime.NONE,
            IntakeNotificationPlanner.slotNotification(
                tomorrowReminder,
                instant("2026-01-11T00:10:00Z"),
                utc,
                "ru",
            ).beforeTime,
        )
        assertEquals(
            IntakeBeforeTime.NONE,
            IntakeNotificationPlanner.slotNotification(
                tomorrowReminder,
                instant("2026-01-11T00:11:00Z"),
                utc,
                "ru",
            ).beforeTime,
        )

        // A whole-day lead fires on the morning before.
        val dayBeforeSlot = IntakeSlot(tomorrow, LocalTime(8, 0))
        val dayBeforeReminder = SlotReminder(
            dayBeforeSlot,
            listOf(day8Line.copy(time = LocalTime(8, 0))),
            instant("2026-01-10T08:00:00Z"),
        )
        assertEquals(
            IntakeBeforeTime.TOMORROW,
            IntakeNotificationPlanner.slotNotification(
                dayBeforeReminder,
                instant("2026-01-10T08:00:00Z"),
                utc,
                "ru",
            ).beforeTime,
        )
    }

    @Test
    fun courseNoticeKeepsTheIntakeDayWithAWholeDayLead() {
        val lastDay = LocalDate(2026, 1, 12)
        val wholeDayLead = item(
            id = "course",
            name = "Железо",
            plans = listOf(plan(from = day, end = CourseEnd.Until(lastDay))),
            reminder = IntakeReminder(on = true, beforeMinutes = 1440),
        )
        val firesAt = instant("2026-01-11T08:00:00Z")
        val dueTomorrow = IntakeNotificationPlanner.courseDue(
            items = listOf(wholeDayLead),
            known = null,
            settings = IntakeReminderSettings(),
            checkedAt = instant("2026-01-11T07:00:00Z"),
            now = firesAt,
            zone = utc,
        )
        assertEquals(1, dueTomorrow.size)
        val tomorrowNotice = dueTomorrow.single()
        assertEquals(IntakeCourseTitle.LAST_DAY, tomorrowNotice.kind)
        assertEquals(lastDay, tomorrowNotice.day)
        assertTrue(tomorrowNotice.tomorrow)

        val noLead = item(
            id = "course",
            name = "Железо",
            plans = listOf(plan(from = day, end = CourseEnd.Until(lastDay))),
            reminder = IntakeReminder(on = true),
        )
        val dueToday = IntakeNotificationPlanner.courseDue(
            items = listOf(noLead),
            known = null,
            settings = IntakeReminderSettings(),
            checkedAt = instant("2026-01-12T07:00:00Z"),
            now = instant("2026-01-12T08:00:00Z"),
            zone = utc,
        )
        assertEquals(1, dueToday.size)
        val todayNotice = dueToday.single()
        assertEquals(IntakeCourseTitle.LAST_DAY, todayNotice.kind)
        assertEquals(lastDay, todayNotice.day)
        assertFalse(todayNotice.tomorrow)
    }

    @Test
    fun missedListsTodayIntakesOlderThanThreeHoursAfterLastCheck() {
        val morning = item(
            id = "a",
            name = "Омега-3",
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 2000)))),
        )
        val noon = item(
            id = "b",
            name = "Магний",
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(12, 0), 500)))),
            reminder = IntakeReminder(on = true, showName = true),
        )
        val items = listOf(noon, morning)

        val missed = IntakeNotificationPlanner.missed(
            items = items,
            records = emptyList(),
            settings = IntakeReminderSettings(),
            checkedAt = instant("2026-01-10T06:00:00Z"),
            now = instant("2026-01-10T16:00:00Z"),
            zone = utc,
        )
        assertNotNull(missed)
        assertEquals(day, missed.day)
        // Ordered by time of day, not by the order of the items.
        assertEquals(
            listOf("a" to LocalTime(8, 0), "b" to LocalTime(12, 0)),
            missed.lines.map { line -> line.itemId to line.time },
        )
        assertEquals(listOf("Омега-3", "Магний"), missed.lines.map { line -> line.name })
        assertFalse(missed.showNames)

        // All listed items show their names on the lock screen.
        val named = IntakeNotificationPlanner.missed(
            items = listOf(item(reminder = IntakeReminder(on = true, showName = true))),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            checkedAt = instant("2026-01-10T06:00:00Z"),
            now = instant("2026-01-10T16:00:00Z"),
            zone = utc,
        )
        assertNotNull(named)
        assertTrue(named.showNames)
    }

    @Test
    fun missedNeedsCheckTimeAndOnlyTakesTodayAndOlderThanThreeHours() {
        val twoTimes = item(
            plans = listOf(
                plan(
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 2000),
                        IntakeTime(LocalTime(13, 30), 2000),
                    ),
                ),
            ),
        )
        // Without a stored check time the first start shows nothing.
        assertNull(
            IntakeNotificationPlanner.missed(
                items = listOf(twoTimes),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                checkedAt = null,
                now = instant("2026-01-10T16:00:00Z"),
                zone = utc,
            ),
        )
        // At 16:00 the 13:30 intake is not older than three hours yet.
        val early = IntakeNotificationPlanner.missed(
            items = listOf(twoTimes),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            checkedAt = instant("2026-01-10T06:00:00Z"),
            now = instant("2026-01-10T16:00:00Z"),
            zone = utc,
        )
        assertNotNull(early)
        assertEquals(listOf(LocalTime(8, 0)), early.lines.map { line -> line.time })
        // A minute after the cutoff both are listed.
        val later = IntakeNotificationPlanner.missed(
            items = listOf(twoTimes),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            checkedAt = instant("2026-01-10T06:00:00Z"),
            now = instant("2026-01-10T16:31:00Z"),
            zone = utc,
        )
        assertNotNull(later)
        assertEquals(
            listOf(LocalTime(8, 0), LocalTime(13, 30)),
            later.lines.map { line -> line.time },
        )

        // Nothing for yesterday.
        val yesterdayOnly = item(
            plans = listOf(
                plan(
                    from = day.minusDays(1),
                    start = day.minusDays(1),
                    end = CourseEnd.Until(day.minusDays(1)),
                ),
            ),
        )
        assertNull(
            IntakeNotificationPlanner.missed(
                items = listOf(yesterdayOnly),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                checkedAt = instant("2026-01-09T06:00:00Z"),
                now = instant("2026-01-10T16:00:00Z"),
                zone = utc,
            ),
        )
        // Switched off: nothing.
        assertNull(
            IntakeNotificationPlanner.missed(
                items = listOf(twoTimes),
                records = emptyList(),
                settings = IntakeReminderSettings(on = false),
                checkedAt = instant("2026-01-10T06:00:00Z"),
                now = instant("2026-01-10T16:00:00Z"),
                zone = utc,
            ),
        )
    }

    @Test
    fun missedIgnoresNewOrChangedItemsAndSwitchingRemindersOn() {
        val base = item(
            id = "a",
            name = "Омега-3",
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 2000)))),
        )
        val added = item(
            id = "b",
            name = "Магний",
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(9, 0), 500)))),
        )
        val changedTime = item(
            id = "a",
            name = "Омега-3",
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(9, 0), 2000)))),
        )
        val settings = IntakeReminderSettings()
        val checkedAt = instant("2026-01-10T06:00:00Z")
        val now = instant("2026-01-10T16:00:00Z")

        // An item added in the afternoon is not listed; an unchanged one still is.
        val withAdded = IntakeNotificationPlanner.missed(
            items = listOf(base, added),
            records = emptyList(),
            settings = settings,
            checkedAt = checkedAt,
            now = now,
            zone = utc,
            known = listOf(base),
        )
        assertNotNull(withAdded)
        assertEquals(listOf("a"), withAdded.lines.map { line -> line.itemId })

        // A changed time of the item is not listed.
        assertNull(
            IntakeNotificationPlanner.missed(
                items = listOf(changedTime),
                records = emptyList(),
                settings = settings,
                checkedAt = checkedAt,
                now = now,
                zone = utc,
                known = listOf(base),
            ),
        )

        // Reminders switched on again after being off: nothing new is listed.
        assertNull(
            IntakeNotificationPlanner.missed(
                items = listOf(base),
                records = emptyList(),
                settings = settings,
                checkedAt = checkedAt,
                now = now,
                zone = utc,
                known = listOf(base),
                wasOn = false,
            ),
        )

        // A new process (known == null) lists an unchanged item again.
        val newProcess = IntakeNotificationPlanner.missed(
            items = listOf(base),
            records = emptyList(),
            settings = settings,
            checkedAt = checkedAt,
            now = now,
            zone = utc,
            known = null,
        )
        assertNotNull(newProcess)
        assertEquals(listOf("a"), newProcess.lines.map { line -> line.itemId })
    }

    @Test
    fun missedSkipsMarkedSwitchedOffFinishedShownAndKeepsPrevious() {
        val a = item(
            id = "a",
            name = "Омега-3",
            reminder = IntakeReminder(on = true),
        )
        val b = item(
            id = "b",
            name = "Магний",
            reminder = IntakeReminder(on = true),
        )
        val off = item(
            id = "off",
            name = "Скрытый",
            reminder = IntakeReminder(on = false),
        )
        val finished = item(
            id = "finished",
            name = "Закончен",
            finishedOn = day,
            reminder = IntakeReminder(on = true),
        )
        val items = listOf(a, b, off, finished)
        val checkedAt = instant("2026-01-10T06:00:00Z")
        val now = instant("2026-01-10T16:00:00Z")
        val base = IntakeNotificationPlanner.missed(
            items = items,
            records = listOf(taken("b")),
            settings = IntakeReminderSettings(),
            checkedAt = checkedAt,
            now = now,
            zone = utc,
        )
        assertNotNull(base)
        assertEquals(listOf("a"), base.lines.map { line -> line.itemId })

        // The slot notification is already on screen: nothing is doubled.
        assertNull(
            IntakeNotificationPlanner.missed(
                items = items,
                records = listOf(taken("b")),
                settings = IntakeReminderSettings(),
                checkedAt = checkedAt,
                now = now,
                zone = utc,
                shown = listOf(IntakeShownSlot(slot, setOf("a"))),
            ),
        )

        // Shown by the previous check: kept while the intake is still unmarked.
        val previous = IntakeMissedShown(day, listOf(IntakeMissedKey("a", LocalTime(8, 0))))
        val kept = IntakeNotificationPlanner.missed(
            items = items,
            records = listOf(taken("b")),
            settings = IntakeReminderSettings(),
            checkedAt = instant("2026-01-10T15:00:00Z"),
            now = now,
            zone = utc,
            previous = previous,
        )
        assertNotNull(kept)
        assertEquals(listOf("a"), kept.lines.map { line -> line.itemId })

        // Marked later: the summary disappears.
        assertNull(
            IntakeNotificationPlanner.missed(
                items = items,
                records = listOf(taken("a"), taken("b")),
                settings = IntakeReminderSettings(),
                checkedAt = instant("2026-01-10T15:00:00Z"),
                now = now,
                zone = utc,
                previous = previous,
            ),
        )
        // A summary of yesterday is dropped.
        assertNull(
            IntakeNotificationPlanner.missed(
                items = items,
                records = listOf(taken("b")),
                settings = IntakeReminderSettings(),
                checkedAt = instant("2026-01-10T15:00:00Z"),
                now = now,
                zone = utc,
                previous = IntakeMissedShown(day.minusDays(1), previous.keys),
            ),
        )
        // A deleted or finished item disappears from a kept summary.
        assertNull(
            IntakeNotificationPlanner.missed(
                items = emptyList(),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                checkedAt = instant("2026-01-10T15:00:00Z"),
                now = now,
                zone = utc,
                previous = previous,
            ),
        )
    }

    @Test
    fun nextAlarmUsesTheFirstMomentOfTheReminder() {
        val early = item(reminder = IntakeReminder(on = true, beforeMinutes = 30))
        assertEquals(
            instant("2026-01-10T07:30:00Z"),
            nextIntakeReminderAt(
                items = listOf(early),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant("2026-01-10T07:00:00Z"),
                zone = utc,
            ),
        )
        assertEquals(
            instant("2026-01-11T07:30:00Z"),
            nextIntakeReminderAt(
                items = listOf(early),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant("2026-01-10T07:30:00Z"),
                zone = utc,
            ),
        )

        val midnight = item(
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(0, 10), 2000)))),
            reminder = IntakeReminder(on = true, beforeMinutes = 30),
        )
        assertEquals(
            instant("2026-01-10T23:40:00Z"),
            nextIntakeReminderAt(
                items = listOf(midnight),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant("2026-01-10T23:00:00Z"),
                zone = utc,
            ),
        )
    }
}
