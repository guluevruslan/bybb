package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The plan ahead must hold the same reminders that alarms, one after another, would show. */
class IntakeRemindersAheadTest {
    private val berlin = TimeZone.of("Europe/Berlin")
    private val today = LocalDate(2026, 3, 27)
    private val everyHour = IntakeReminderSettings(mode = ReminderMode.Repeat(60))

    private data class Shown(val at: Instant, val slot: IntakeSlot, val itemIds: List<String>)

    private fun item(
        id: String,
        vararg hours: Int,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        reminder: IntakeReminder = IntakeReminder(on = true),
    ) = IntakeItem(
        id = id,
        name = id,
        unit = DoseUnit.TABLET,
        plans = listOf(
            IntakePlan(
                from = LocalDate(2026, 1, 1),
                start = LocalDate(2026, 1, 1),
                repeat = repeat,
                end = CourseEnd.Never,
                times = hours.map { IntakeTime(LocalTime(it, 0), 1000) },
            ),
        ),
        reminder = reminder,
    )

    private fun at(day: LocalDate, hour: Int, minute: Int = 0): Instant =
        LocalDateTime(day, LocalTime(hour, minute)).toInstant(berlin)

    private fun ahead(
        items: List<IntakeItem>,
        settings: IntakeReminderSettings,
        now: Instant,
        records: List<IntakeRecord> = emptyList(),
        snoozes: List<IntakeSnooze> = emptyList(),
        repeatDays: Int = 10,
    ): List<IntakeReminderAhead> = intakeRemindersAhead(
        items = items,
        records = records,
        settings = settings,
        snoozes = snoozes,
        now = now,
        zone = berlin,
        lastDay = today.plus(DatePeriod(days = 10)),
        lastRepeatDay = today.plus(DatePeriod(days = repeatDays)),
    )

    private fun byAlarms(
        items: List<IntakeItem>,
        settings: IntakeReminderSettings,
        now: Instant,
        until: Instant,
        records: List<IntakeRecord>,
        snoozes: List<IntakeSnooze>,
    ): List<Shown> {
        val result = mutableListOf<Shown>()
        var checked = now
        while (true) {
            val next = nextIntakeReminderAt(items, records, settings, snoozes, checked, berlin) ?: break
            if (next > until) break
            result += IntakeNotificationPlanner.due(
                items = items,
                known = null,
                records = records,
                settings = settings,
                snoozes = snoozes,
                checkedAt = checked,
                now = next,
                zone = berlin,
            ).map { Shown(next, it.slot, it.lines.map { line -> line.item.id }) }
            checked = next
        }
        return result
    }

    @Test
    fun sameRemindersAsAlarmsOverAClockChange() {
        val items = listOf(
            item("a", 8, 20),
            item("b", 8, reminder = IntakeReminder(on = true, beforeMinutes = 30)),
            item("c", 2, reminder = IntakeReminder(on = true, mode = ReminderMode.Once)),
            item("d", 22, reminder = IntakeReminder(on = true, nightRepeats = true)),
            item("e", 1, reminder = IntakeReminder(on = true, beforeMinutes = 1440)),
            item("f", 12, repeat = IntakeRepeat.Breaks(on = 2, off = 1, unit = PeriodUnit.DAY)),
            item("g", 8, reminder = IntakeReminder(on = false)),
        )
        val records = listOf(
            IntakeRecord("a", today, LocalTime(8, 0), IntakeStatus.TAKEN, 1000),
            IntakeRecord("a", today, LocalTime(20, 0), IntakeStatus.SKIPPED, 1000),
        )
        val now = at(today, 9, 10)
        val snoozes = listOf(IntakeSnooze(IntakeSlot(today, LocalTime(8, 0)), now + 30.minutes))
        val until = now + 5.days
        for (settings in listOf(IntakeReminderSettings(), everyHour)) {
            val expected = byAlarms(items, settings, now, until, records, snoozes)
            val planned = ahead(items, settings, now, records, snoozes)
                .map { it.reminder }
                .filter { it.at <= until }
                .map { Shown(it.at, it.slot, it.lines.map { line -> line.item.id }) }
            assertTrue(expected.size > 20)
            assertEquals(expected, planned)
        }
    }

    @Test
    fun firstRemindersAndSnoozesAreNotRepeats() {
        val now = at(today, 7)
        val slot = IntakeSlot(today, LocalTime(8, 0))
        val planned = ahead(
            items = listOf(item("a", 8)),
            settings = everyHour,
            now = now,
            snoozes = listOf(IntakeSnooze(slot, at(today, 9, 30))),
        ).filter { it.reminder.slot == slot }
        assertEquals(
            listOf(at(today, 8), at(today, 9, 30)),
            planned.filterNot { it.repeat }.map { it.reminder.at },
        )
        assertEquals(at(today, 10), planned.first { it.repeat }.reminder.at)
    }

    @Test
    fun repeatsStopAfterTheirLastDay() {
        val planned = ahead(listOf(item("a", 8)), everyHour, at(today, 7), repeatDays = 1)
        assertEquals(
            today.plus(DatePeriod(days = 1)),
            planned.filter { it.repeat }.maxOf { it.reminder.slot.day },
        )
        assertEquals(11, planned.count { !it.repeat })
    }

    @Test
    fun nothingWhenRemindersAreOff() {
        assertTrue(ahead(listOf(item("a", 8)), IntakeReminderSettings(on = false), at(today, 7)).isEmpty())
    }
}
