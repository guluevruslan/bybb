package io.github.guluevruslan.bybb.core.intake

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class IntakeRemindersTest {
    private val utc = TimeZone.UTC
    private val day0 = LocalDate(2026, 1, 1)

    private fun t(hour: Int, minute: Int = 0) = IntakeTime(LocalTime(hour, minute), 1000)

    private fun instant(day: LocalDate, time: LocalTime, zone: TimeZone = utc): Instant =
        LocalDateTime(day, time).toInstant(zone)

    private fun item(
        id: String = "a",
        times: List<IntakeTime> = listOf(t(8)),
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        from: LocalDate = day0,
        start: LocalDate = from,
        pauses: List<IntakePause> = emptyList(),
        finishedOn: LocalDate? = null,
        reminder: IntakeReminder = IntakeReminder(on = true),
    ) = IntakeItem(
        id = id,
        name = id,
        unit = DoseUnit.TABLET,
        plans = listOf(
            IntakePlan(
                from = from,
                start = start,
                repeat = repeat,
                end = end,
                times = times,
            ),
        ),
        pauses = pauses,
        finishedOn = finishedOn,
        reminder = reminder,
    )

    private fun record(
        itemId: String,
        day: LocalDate,
        time: LocalTime,
        status: IntakeStatus = IntakeStatus.TAKEN,
    ) = IntakeRecord(itemId, day, time, status, 1000)

    @Test
    fun onceFiresOnlyAtPlannedMoment() {
        val a = item()
        val slot = IntakeSlot(day0, LocalTime(8, 0))
        val planned = instant(day0, LocalTime(8, 0))
        val due = intakeRemindersDue(
            items = listOf(a),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = instant(day0, LocalTime(7, 59)),
            now = instant(day0, LocalTime(8, 1)),
            zone = utc,
        )
        assertEquals(1, due.size)
        assertEquals(slot, due.single().slot)
        assertEquals(planned, due.single().at)
        assertEquals(1, due.single().lines.size)
        assertTrue(
            intakeRemindersDue(
                items = listOf(a),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = planned,
                now = instant(day0, LocalTime(9, 0)),
                zone = utc,
            ).isEmpty(),
        )
        assertEquals(
            planned,
            nextIntakeReminderAt(
                items = listOf(a),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(day0, LocalTime(7, 0)),
                zone = utc,
            ),
        )
    }

    @Test
    fun repeatModes15And30And60() {
        val base = instant(day0, LocalTime(8, 0))
        for (step in listOf(15, 30, 60)) {
            val settings = IntakeReminderSettings(mode = ReminderMode.Repeat(step))
            val a = item()
            assertEquals(
                base + step.minutes,
                nextIntakeReminderAt(
                    items = listOf(a),
                    records = emptyList(),
                    settings = settings,
                    snoozes = emptyList(),
                    now = base,
                    zone = utc,
                ),
                "step $step",
            )
            val due = intakeRemindersDue(
                items = listOf(a),
                records = emptyList(),
                settings = settings,
                snoozes = emptyList(),
                after = base,
                now = base + step.minutes,
                zone = utc,
            )
            assertEquals(base + step.minutes, due.single().at, "step $step")
            assertEquals(IntakeSlot(day0, LocalTime(8, 0)), due.single().slot)
        }
        // Every 30 minutes stops at the next planned intake, which is tomorrow at 8:00.
        val thirty = IntakeReminderSettings(mode = ReminderMode.Repeat(30))
        assertEquals(
            instant(day0.plus(DatePeriod(days = 1)), LocalTime(8, 0)),
            nextIntakeReminderAt(
                items = listOf(item()),
                records = emptyList(),
                settings = thirty,
                snoozes = emptyList(),
                now = instant(day0, LocalTime(22, 30)),
                zone = utc,
            ),
        )
    }

    @Test
    fun itemOverridesSettingsInBothDirections() {
        val base = instant(day0, LocalTime(8, 0))
        val repeatItem = item(reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(60)))
        assertEquals(
            base + 60.minutes,
            nextIntakeReminderAt(
                items = listOf(repeatItem),
                records = emptyList(),
                settings = IntakeReminderSettings(mode = ReminderMode.Once),
                snoozes = emptyList(),
                now = base,
                zone = utc,
            ),
        )
        val onceItem = item(reminder = IntakeReminder(on = true, mode = ReminderMode.Once))
        assertEquals(
            instant(day0.plus(DatePeriod(days = 1)), LocalTime(8, 0)),
            nextIntakeReminderAt(
                items = listOf(onceItem),
                records = emptyList(),
                settings = IntakeReminderSettings(mode = ReminderMode.Repeat(15)),
                snoozes = emptyList(),
                now = base,
                zone = utc,
            ),
        )
    }

    @Test
    fun plannedAtNightIsRememberedAndRepeatsSkipNight() {
        val late = item(times = listOf(t(23, 30)), reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(15)))
        val latePlanned = instant(day0, LocalTime(23, 30))
        val lateDue = intakeRemindersDue(
            items = listOf(late),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = latePlanned - 1.minutes,
            now = latePlanned,
            zone = utc,
        )
        assertEquals(latePlanned, lateDue.single().at)
        // Next allowed repeat is at 08:00 next day.
        assertEquals(
            instant(day0.plus(DatePeriod(days = 1)), LocalTime(8, 0)),
            nextIntakeReminderAt(
                items = listOf(late),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = latePlanned,
                zone = utc,
            ),
        )
        val lateNight = item(
            times = listOf(t(23, 30)),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(15), nightRepeats = true),
        )
        assertEquals(
            latePlanned + 15.minutes,
            nextIntakeReminderAt(
                items = listOf(lateNight),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = latePlanned,
                zone = utc,
            ),
        )

        val early = item(times = listOf(t(2, 0)), reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(15)))
        val earlyPlanned = instant(day0, LocalTime(2, 0))
        assertEquals(
            earlyPlanned,
            nextIntakeReminderAt(
                items = listOf(early),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = earlyPlanned - 1.minutes,
                zone = utc,
            ),
        )
        assertEquals(
            instant(day0, LocalTime(8, 0)),
            nextIntakeReminderAt(
                items = listOf(early),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = earlyPlanned,
                zone = utc,
            ),
        )
        val earlyNight = item(
            times = listOf(t(2, 0)),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(15), nightRepeats = true),
        )
        assertEquals(
            earlyPlanned + 15.minutes,
            nextIntakeReminderAt(
                items = listOf(earlyNight),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = earlyPlanned,
                zone = utc,
            ),
        )
    }

    @Test
    fun repeatAfterMidnightBelongsToYesterdaysSlot() {
        val late = item(
            times = listOf(t(23, 30)),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(15), nightRepeats = true),
        )
        val moment = instant(day0.plus(DatePeriod(days = 1)), LocalTime(0, 30))
        val due = intakeRemindersDue(
            items = listOf(late),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = moment - 1.minutes,
            now = moment,
            zone = utc,
        )
        assertEquals(IntakeSlot(day0, LocalTime(23, 30)), due.single().slot)
        assertEquals(moment, due.single().at)
    }

    @Test
    fun nextIntakeOfSameItemStopsRepeatsButAnotherItemDoesNot() {
        val same = item(
            id = "a",
            times = listOf(t(8), t(12)),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(30)),
        )
        val at1130 = instant(day0, LocalTime(11, 30))
        val due1130 = intakeRemindersDue(
            items = listOf(same),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = at1130 - 1.minutes,
            now = at1130,
            zone = utc,
        )
        assertEquals(IntakeSlot(day0, LocalTime(8, 0)), due1130.single().slot)
        assertEquals(at1130, due1130.single().at)

        val noon = instant(day0, LocalTime(12, 0))
        val dueNoon = intakeRemindersDue(
            items = listOf(same),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = noon - 1.minutes,
            now = noon,
            zone = utc,
        )
        assertEquals(listOf(IntakeSlot(day0, LocalTime(12, 0))), dueNoon.map { it.slot })

        val a = item(
            id = "a",
            times = listOf(t(8), t(12)),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(60)),
        )
        val b = item(id = "b", times = listOf(t(10)))
        val at10 = instant(day0, LocalTime(10, 0))
        val due = intakeRemindersDue(
            items = listOf(a, b),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = at10 - 1.minutes,
            now = at10,
            zone = utc,
        )
        assertEquals(2, due.size)
        assertTrue(due.any { it.slot == IntakeSlot(day0, LocalTime(8, 0)) && it.at == at10 })
        assertTrue(due.any { it.slot == IntakeSlot(day0, LocalTime(10, 0)) && it.at == at10 })
    }

    @Test
    fun repeatsStopBefore24Hours() {
        val everyOther = item(
            repeat = IntakeRepeat.EveryDays(2),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(60), nightRepeats = true),
        )
        val base = instant(day0, LocalTime(8, 0))
        val at0700 = base + (23 * 60).minutes
        val due = intakeRemindersDue(
            items = listOf(everyOther),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = at0700 - 1.minutes,
            now = at0700,
            zone = utc,
        )
        assertEquals(at0700, due.single().at)
        assertTrue(
            intakeRemindersDue(
                items = listOf(everyOther),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = base + 23.hours,
                now = base + 25.hours,
                zone = utc,
            ).isEmpty(),
        )
    }

    @Test
    fun markedLinesHaveNoReminders() {
        val a = item(id = "a")
        val b = item(id = "b")
        val time = LocalTime(8, 0)
        val after = instant(day0, LocalTime(7, 59))
        val now = instant(day0, LocalTime(8, 1))
        val dueOne = intakeRemindersDue(
            items = listOf(a, b),
            records = listOf(record("a", day0, time)),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = after,
            now = now,
            zone = utc,
        )
        assertEquals(listOf("b"), dueOne.single().lines.map { it.item.id })

        val dueBoth = intakeRemindersDue(
            items = listOf(a, b),
            records = listOf(
                record("a", day0, time),
                record("b", day0, time, IntakeStatus.SKIPPED),
            ),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = after,
            now = now,
            zone = utc,
        )
        assertTrue(dueBoth.isEmpty())

        assertEquals(
            instant(day0.plus(DatePeriod(days = 1)), time),
            nextIntakeReminderAt(
                items = listOf(a),
                records = listOf(record("a", day0, time)),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = now,
                zone = utc,
            ),
        )
    }

    @Test
    fun severalItemsInOneSlotWithDifferentModes() {
        val a = item(id = "a", reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(15)))
        val b = item(id = "b", reminder = IntakeReminder(on = true, mode = ReminderMode.Once))
        val c = item(id = "c", reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(60)))
        val at8 = instant(day0, LocalTime(8, 0))
        val at815 = at8 + 15.minutes
        val due8 = intakeRemindersDue(
            items = listOf(a, b, c),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = at8 - 1.minutes,
            now = at8,
            zone = utc,
        )
        assertEquals(1, due8.size)
        assertEquals(listOf("a", "b", "c"), due8.single().lines.map { it.item.id })
        assertEquals(at8, due8.single().at)

        val due815 = intakeRemindersDue(
            items = listOf(a, b, c),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = at8,
            now = at815,
            zone = utc,
        )
        assertEquals(1, due815.size)
        assertEquals(IntakeSlot(day0, LocalTime(8, 0)), due815.single().slot)
        assertEquals(at815, due815.single().at)
        assertEquals(listOf("a"), due815.single().lines.map { it.item.id })
    }

    @Test
    fun snoozeWithOnceAndWithRepeat() {
        val slot = IntakeSlot(day0, LocalTime(8, 0))
        val at8 = instant(day0, LocalTime(8, 0))
        val until = at8 + 20.minutes
        val snooze = IntakeSnooze(slot, until)

        val once = item(reminder = IntakeReminder(on = true, mode = ReminderMode.Once))
        assertEquals(
            until,
            nextIntakeReminderAt(
                items = listOf(once),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = listOf(snooze),
                now = at8,
                zone = utc,
            ),
        )
        val dueOnce = intakeRemindersDue(
            items = listOf(once),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = listOf(snooze),
            after = at8,
            now = until,
            zone = utc,
        )
        assertEquals(slot, dueOnce.single().slot)
        assertEquals(until, dueOnce.single().at)

        val repeatItem = item(reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(15)))
        // The repeat at 8:15 is not later than until, so it is dropped; until itself fires.
        val dueRepeat = intakeRemindersDue(
            items = listOf(repeatItem),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = listOf(snooze),
            after = at8,
            now = until + 1.minutes,
            zone = utc,
        )
        assertEquals(until, dueRepeat.single().at)
        // The next repeat is at 8:30.
        assertEquals(
            at8 + 30.minutes,
            nextIntakeReminderAt(
                items = listOf(repeatItem),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = listOf(snooze),
                now = until,
                zone = utc,
            ),
        )
    }

    @Test
    fun snoozeAtNightFiresAtNight() {
        val late = item(reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(15)))
        val slot = IntakeSlot(day0, LocalTime(8, 0))
        val earlyMorning = instant(day0.plus(DatePeriod(days = 1)), LocalTime(2, 0))
        val snooze = IntakeSnooze(slot, earlyMorning)
        val due = intakeRemindersDue(
            items = listOf(late),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = listOf(snooze),
            after = earlyMorning - 1.minutes,
            now = earlyMorning,
            zone = utc,
        )
        assertEquals(slot, due.single().slot)
        assertEquals(earlyMorning, due.single().at)
    }

    @Test
    fun pausedFinishedAndBreakHaveNoReminders() {
        val time = LocalTime(8, 0)
        val at8 = instant(day0, time)
        val after = at8 - 1.minutes
        val now = at8 + 1.minutes

        val paused = item(pauses = listOf(IntakePause(day0, day0)))
        assertTrue(
            intakeRemindersDue(
                items = listOf(paused),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = after,
                now = now,
                zone = utc,
            ).isEmpty(),
        )
        assertEquals(
            instant(day0.plus(DatePeriod(days = 1)), time),
            nextIntakeReminderAt(
                items = listOf(paused),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = at8,
                zone = utc,
            ),
        )

        val finished = item(finishedOn = day0)
        assertTrue(
            intakeRemindersDue(
                items = listOf(finished),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = after,
                now = now,
                zone = utc,
            ).isEmpty(),
        )
        assertNull(
            nextIntakeReminderAt(
                items = listOf(finished),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = at8,
                zone = utc,
            ),
        )

        val breaks = item(repeat = IntakeRepeat.Breaks(1, 1, PeriodUnit.DAY))
        val breakDay = day0.plus(DatePeriod(days = 1))
        assertTrue(
            intakeRemindersDue(
                items = listOf(breaks),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = instant(breakDay, time) - 1.minutes,
                now = instant(breakDay, time) + 1.minutes,
                zone = utc,
            ).isEmpty(),
        )
        assertEquals(
            instant(day0.plus(DatePeriod(days = 2)), time),
            nextIntakeReminderAt(
                items = listOf(breaks),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(breakDay, time),
                zone = utc,
            ),
        )
    }

    @Test
    fun switchedOffAsAWholeAndPerItem() {
        val a = item(id = "a")
        val after = instant(day0, LocalTime(7, 59))
        val now = instant(day0, LocalTime(8, 1))
        val offSettings = IntakeReminderSettings(on = false)
        assertTrue(
            intakeRemindersDue(
                items = listOf(a),
                records = emptyList(),
                settings = offSettings,
                snoozes = emptyList(),
                after = after,
                now = now,
                zone = utc,
            ).isEmpty(),
        )
        assertNull(
            nextIntakeReminderAt(
                items = listOf(a),
                records = emptyList(),
                settings = offSettings,
                snoozes = emptyList(),
                now = instant(day0, LocalTime(7, 0)),
                zone = utc,
            ),
        )

        val offItem = item(id = "a", reminder = IntakeReminder(on = false))
        assertTrue(
            intakeRemindersDue(
                items = listOf(offItem),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = after,
                now = now,
                zone = utc,
            ).isEmpty(),
        )
        assertNull(
            nextIntakeReminderAt(
                items = listOf(offItem),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(day0, LocalTime(7, 0)),
                zone = utc,
            ),
        )

        val b = item(id = "b")
        val due = intakeRemindersDue(
            items = listOf(offItem, b),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = after,
            now = now,
            zone = utc,
        )
        assertEquals(listOf("b"), due.single().lines.map { it.item.id })
    }

    @Test
    fun windowIsAfterExclusiveAndNowInclusive() {
        val a = item()
        val at8 = instant(day0, LocalTime(8, 0))
        assertTrue(
            intakeRemindersDue(
                items = listOf(a),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = at8,
                now = at8,
                zone = utc,
            ).isEmpty(),
        )
        assertTrue(
            intakeRemindersDue(
                items = listOf(a),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = at8,
                now = instant(day0, LocalTime(9, 0)),
                zone = utc,
            ).isEmpty(),
        )
        assertEquals(
            1,
            intakeRemindersDue(
                items = listOf(a),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = instant(day0, LocalTime(7, 59)),
                now = at8,
                zone = utc,
            ).size,
        )
    }

    @Test
    fun nextReminderFarAway() {
        // 2026-01-01 is Thursday; the next Monday is 2026-01-05.
        val weekly = item(repeat = IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY)))
        assertEquals(
            instant(LocalDate(2026, 1, 5), LocalTime(8, 0)),
            nextIntakeReminderAt(
                items = listOf(weekly),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(day0, LocalTime(12, 0)),
                zone = utc,
            ),
        )

        // One month on, three months off from 2026-01-01: the next intake is 2026-05-01.
        val monthly = item(repeat = IntakeRepeat.Breaks(1, 3, PeriodUnit.MONTH))
        assertEquals(
            instant(LocalDate(2026, 5, 1), LocalTime(8, 0)),
            nextIntakeReminderAt(
                items = listOf(monthly),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(LocalDate(2026, 2, 15), LocalTime(0, 0)),
                zone = utc,
            ),
        )
    }

    @Test
    fun dstChangeUsesToInstantAndRealMinutes() {
        val berlin = TimeZone.of("Europe/Berlin")
        // 2027-03-28 02:00 CET jumps to 03:00 CEST.
        val gapDay = LocalDate(2027, 3, 28)
        val gapItem = item(from = gapDay, times = listOf(t(2, 30)))
        val expected = LocalDateTime(gapDay, LocalTime(2, 30)).toInstant(berlin)
        val due = intakeRemindersDue(
            items = listOf(gapItem),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = expected - 1.minutes,
            now = expected,
            zone = berlin,
        )
        assertEquals(expected, due.single().at)
        assertEquals(
            expected,
            nextIntakeReminderAt(
                items = listOf(gapItem),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = expected - 1.minutes,
                zone = berlin,
            ),
        )

        val repeatItem = item(
            from = gapDay,
            times = listOf(t(1, 30)),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(90), nightRepeats = true),
        )
        val base = LocalDateTime(gapDay, LocalTime(1, 30)).toInstant(berlin)
        assertEquals(
            base + 90.minutes,
            nextIntakeReminderAt(
                items = listOf(repeatItem),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = base,
                zone = berlin,
            ),
        )
    }

    @Test
    fun lastDayOfCourseNotice() {
        val lengthItem = item(end = CourseEnd.Length(3, PeriodUnit.DAY))
        assertTrue(
            courseNotices(
                listOf(lengthItem),
                IntakeReminderSettings(),
                day0.plus(DatePeriod(days = 1)),
            ).isEmpty(),
        )
        assertEquals(
            listOf(CourseNotice.LastDay(lengthItem)),
            courseNotices(
                listOf(lengthItem),
                IntakeReminderSettings(),
                day0.plus(DatePeriod(days = 2)),
            ),
        )
        assertTrue(
            courseNotices(
                listOf(lengthItem),
                IntakeReminderSettings(),
                day0.plus(DatePeriod(days = 3)),
            ).isEmpty(),
        )

        val untilDay = LocalDate(2026, 1, 5)
        val untilItem = item(end = CourseEnd.Until(untilDay))
        assertEquals(
            listOf(CourseNotice.LastDay(untilItem)),
            courseNotices(listOf(untilItem), IntakeReminderSettings(), untilDay),
        )
        val offItem = item(
            end = CourseEnd.Length(3, PeriodUnit.DAY),
            reminder = IntakeReminder(on = false),
        )
        assertTrue(
            courseNotices(
                listOf(offItem),
                IntakeReminderSettings(),
                day0.plus(DatePeriod(days = 2)),
            ).isEmpty(),
        )
        assertTrue(
            courseNotices(
                listOf(lengthItem),
                IntakeReminderSettings(course = false),
                day0.plus(DatePeriod(days = 2)),
            ).isEmpty(),
        )
        assertEquals(
            listOf(CourseNotice.LastDay(lengthItem)),
            courseNotices(
                listOf(lengthItem),
                IntakeReminderSettings(on = false, course = true),
                day0.plus(DatePeriod(days = 2)),
            ),
        )
    }

    @Test
    fun resumeWithBreakOnly() {
        val withBreak = item(repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY))
        val day28 = day0.plus(DatePeriod(days = 28))
        val day56 = day0.plus(DatePeriod(days = 56))
        assertTrue(courseNotices(listOf(withBreak), IntakeReminderSettings(), day0).isEmpty())
        assertTrue(
            courseNotices(
                listOf(withBreak),
                IntakeReminderSettings(),
                day0.plus(DatePeriod(days = 21)),
            ).isEmpty(),
        )
        assertEquals(
            listOf(CourseNotice.Resumes(withBreak, day28)),
            courseNotices(listOf(withBreak), IntakeReminderSettings(), day28),
        )
        assertEquals(
            listOf(CourseNotice.Resumes(withBreak, day56)),
            courseNotices(listOf(withBreak), IntakeReminderSettings(), day56),
        )

        val everyDay = item()
        assertTrue(courseNotices(listOf(everyDay), IntakeReminderSettings(), day28).isEmpty())
    }

    @Test
    fun lastDayWinsOverResumeOnTheSameDay() {
        val start = day0
        val last = start.plus(DatePeriod(days = 28))
        val item = item(
            repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY),
            end = CourseEnd.Until(last),
        )
        assertEquals(
            listOf(CourseNotice.LastDay(item)),
            courseNotices(listOf(item), IntakeReminderSettings(), last),
        )
        assertEquals(
            listOf(CourseNotice.LastDay(item)),
            noticesFor(IntakeSlot(last, LocalTime(8, 0)), listOf(item), IntakeReminderSettings()),
        )
    }

    @Test
    fun noticesFireAtFirstTimeOfDay() {
        val withBreak = item(times = listOf(t(8), t(20)), repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY))
        val day28 = day0.plus(DatePeriod(days = 28))
        val settings = IntakeReminderSettings()
        assertEquals(
            listOf(CourseNotice.Resumes(withBreak, day28)),
            noticesFor(IntakeSlot(day28, LocalTime(8, 0)), listOf(withBreak), settings),
        )
        assertTrue(
            noticesFor(
                IntakeSlot(day28, LocalTime(20, 0)),
                listOf(withBreak),
                settings,
            ).isEmpty(),
        )
        val off = item(
            times = listOf(t(8), t(20)),
            repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY),
            reminder = IntakeReminder(on = false),
        )
        assertTrue(
            noticesFor(IntakeSlot(day28, LocalTime(8, 0)), listOf(off), settings).isEmpty(),
        )

        val at = instant(day28, LocalTime(8, 0))
        assertEquals(
            listOf(DueCourseNotice(at, day28, CourseNotice.Resumes(withBreak, day28))),
            courseNoticesDue(listOf(withBreak), settings, at - 1.minutes, at, utc),
        )
        assertEquals(
            at,
            nextCourseNoticeAt(
                listOf(withBreak),
                settings,
                instant(day0, LocalTime(12, 0)),
                utc,
            ),
        )

        val farItem = item(end = CourseEnd.Length(30, PeriodUnit.DAY))
        val lastDay = day0.plus(DatePeriod(days = 29))
        assertEquals(
            instant(lastDay, LocalTime(8, 0)),
            nextCourseNoticeAt(
                listOf(farItem),
                settings,
                instant(day0, LocalTime(12, 0)),
                utc,
            ),
        )
    }

    @Test
    fun nextCourseNoticeFindsResumeFarAheadInDaysWeeksAndMonths() {
        val settings = IntakeReminderSettings()
        val start = LocalDate(2026, 1, 5)
        val dayItem = item(
            from = LocalDate(2025, 12, 1),
            start = start,
            repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY),
        )
        // Cycle: 28 days; the resume after 2026-01-05 is 2026-02-02.
        assertEquals(
            LocalDate(2026, 2, 2),
            dayItem.nextIntakeDay(LocalDate(2026, 1, 26)),
        )
        assertEquals(
            instant(LocalDate(2026, 2, 2), LocalTime(8, 0)),
            nextCourseNoticeAt(
                listOf(dayItem),
                settings,
                instant(LocalDate(2026, 1, 25), LocalTime(12, 0)),
                utc,
            ),
        )

        val weekItem = item(
            from = LocalDate(2025, 12, 1),
            start = start,
            repeat = IntakeRepeat.Breaks(3, 1, PeriodUnit.WEEK),
        )
        // Four weeks per cycle; the next cycle starts 2026-02-02.
        assertEquals(DayPhase.Break(LocalDate(2026, 2, 2)), weekItem.phaseOn(LocalDate(2026, 1, 27)))
        assertEquals(
            listOf(CourseNotice.Resumes(weekItem, LocalDate(2026, 2, 2))),
            courseNotices(listOf(weekItem), settings, LocalDate(2026, 2, 2)),
        )
        assertEquals(
            instant(LocalDate(2026, 2, 2), LocalTime(8, 0)),
            nextCourseNoticeAt(
                listOf(weekItem),
                settings,
                instant(LocalDate(2026, 1, 26), LocalTime(12, 0)),
                utc,
            ),
        )

        val monthItem = item(
            from = LocalDate(2025, 12, 1),
            start = start,
            repeat = IntakeRepeat.Breaks(1, 1, PeriodUnit.MONTH),
        )
        // One month on, one month off from 2026-01-05: the next cycle starts 2026-03-05.
        assertEquals(DayPhase.Break(LocalDate(2026, 3, 5)), monthItem.phaseOn(LocalDate(2026, 2, 10)))
        assertEquals(
            listOf(CourseNotice.Resumes(monthItem, LocalDate(2026, 3, 5))),
            courseNotices(listOf(monthItem), settings, LocalDate(2026, 3, 5)),
        )
        assertEquals(
            instant(LocalDate(2026, 3, 5), LocalTime(8, 0)),
            nextCourseNoticeAt(
                listOf(monthItem),
                settings,
                instant(LocalDate(2026, 2, 10), LocalTime(12, 0)),
                utc,
            ),
        )
    }

    @Test
    fun breaks21With7WithStartInPast() {
        val start = LocalDate(2025, 11, 20)
        val today = LocalDate(2026, 1, 20)
        val breakDay = LocalDate(2026, 2, 5)
        val resumeDay = LocalDate(2026, 2, 12)
        val breakItem = item(
            from = LocalDate(2025, 12, 1),
            start = start,
            repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY),
            times = listOf(t(8)),
            reminder = IntakeReminder(on = false),
        )
        // Cycles of 28 days from 2025-11-20: Jan 15..Feb 4 on, Feb 5..11 off.
        assertEquals(DayPhase.Active, breakItem.phaseOn(today))
        assertEquals(DayPhase.Break(resumeDay), breakItem.phaseOn(breakDay))
        val withReminders = breakItem.copy(reminder = IntakeReminder(on = true))
        assertTrue(
            intakeRemindersDue(
                items = listOf(withReminders),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = instant(breakDay, LocalTime(7, 59)),
                now = instant(breakDay, LocalTime(8, 1)),
                zone = utc,
            ).isEmpty(),
        )
        assertEquals(
            listOf(CourseNotice.Resumes(withReminders, resumeDay)),
            courseNotices(
                listOf(withReminders),
                IntakeReminderSettings(),
                resumeDay,
            ),
        )
        assertEquals(
            instant(resumeDay, LocalTime(8, 0)),
            nextIntakeReminderAt(
                items = listOf(withReminders),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(breakDay, LocalTime(12, 0)),
                zone = utc,
            ),
        )
    }

    @Test
    fun pendingSnoozesDropOldAndResolvedOnes() {
        val slotA = IntakeSlot(day0, LocalTime(8, 0))
        val slotB = IntakeSlot(day0, LocalTime(12, 0))
        val a = item(id = "a", times = listOf(t(8), t(12)))
        val now = instant(day0, LocalTime(12, 30))
        val freshA = IntakeSnooze(slotA, now - 1.hours)
        val oldB = IntakeSnooze(slotB, now - 25.hours)
        val resolvedB = IntakeSnooze(slotB, now - 1.hours)
        assertEquals(
            listOf(freshA, resolvedB),
            pendingSnoozes(listOf(freshA, oldB, resolvedB), emptyList(), listOf(a), now),
        )
        val records = listOf(record("a", day0, LocalTime(12, 0)))
        assertEquals(
            listOf(freshA),
            pendingSnoozes(listOf(freshA, oldB, resolvedB), records, listOf(a), now),
        )
        val paused = item(
            id = "a",
            times = listOf(t(8), t(12)),
            pauses = listOf(IntakePause(day0, day0)),
        )
        assertTrue(
            pendingSnoozes(listOf(freshA), emptyList(), listOf(paused), now).isEmpty(),
        )
    }

    @Test
    fun beforeMinutesShiftsTheFirstMomentAndWidensTheDaySearch() {
        val halfHourBefore = item(
            times = listOf(t(0, 10)),
            reminder = IntakeReminder(on = true, beforeMinutes = 30),
        )
        val at2340 = instant(day0, LocalTime(23, 40))
        val slot = IntakeSlot(day0.plus(DatePeriod(days = 1)), LocalTime(0, 10))
        val due = intakeRemindersDue(
            items = listOf(halfHourBefore),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = at2340 - 1.minutes,
            now = at2340,
            zone = utc,
        )
        assertEquals(1, due.size)
        assertEquals(slot, due.single().slot)
        assertEquals(at2340, due.single().at)
        assertEquals(
            at2340,
            nextIntakeReminderAt(
                items = listOf(halfHourBefore),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(day0, LocalTime(23, 0)),
                zone = utc,
            ),
        )

        val wholeDayBefore = item(
            times = listOf(t(0, 10)),
            reminder = IntakeReminder(on = true, beforeMinutes = 1440),
        )
        val nextWholeDay = instant(day0.plus(DatePeriod(days = 1)), LocalTime(0, 10))
        assertEquals(
            nextWholeDay,
            nextIntakeReminderAt(
                items = listOf(wholeDayBefore),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(day0, LocalTime(12, 0)),
                zone = utc,
            ),
        )
        val wholeDayDue = intakeRemindersDue(
            items = listOf(wholeDayBefore),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = nextWholeDay - 1.minutes,
            now = nextWholeDay,
            zone = utc,
        )
        assertEquals(1, wholeDayDue.size)
        assertEquals(
            IntakeSlot(day0.plus(DatePeriod(days = 2)), LocalTime(0, 10)),
            wholeDayDue.single().slot,
        )
        assertEquals(nextWholeDay, wholeDayDue.single().at)
    }

    @Test
    fun repeatsCountFromTheFirstMomentAndStopAtTheNextFirstMoment() {
        val repeated = item(
            times = listOf(t(8), t(12, 15)),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(30), beforeMinutes = 30),
        )
        // The first moments are 07:30 and 11:45; the repeat of the first slot stops before 11:45.
        assertEquals(
            instant(day0, LocalTime(11, 30)),
            nextIntakeReminderAt(
                items = listOf(repeated),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(day0, LocalTime(11, 0)),
                zone = utc,
            ),
        )
        assertEquals(
            instant(day0, LocalTime(11, 45)),
            nextIntakeReminderAt(
                items = listOf(repeated),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = instant(day0, LocalTime(11, 30)),
                zone = utc,
            ),
        )

        val everyOther = item(
            repeat = IntakeRepeat.EveryDays(2),
            reminder = IntakeReminder(
                on = true,
                mode = ReminderMode.Repeat(60),
                nightRepeats = true,
                beforeMinutes = 30,
            ),
        )
        val first = instant(day0, LocalTime(7, 30))
        assertEquals(
            first + 23.hours,
            nextIntakeReminderAt(
                items = listOf(everyOther),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = first + 22.hours,
                zone = utc,
            ),
        )
        assertEquals(
            first + 48.hours,
            nextIntakeReminderAt(
                items = listOf(everyOther),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = first + 23.hours,
                zone = utc,
            ),
        )
    }

    @Test
    fun nightRuleKeepsTheFirstMomentAndSkipsEarlyRepeatsAtNight() {
        val night = item(
            times = listOf(t(0, 10)),
            reminder = IntakeReminder(on = true, mode = ReminderMode.Repeat(15), beforeMinutes = 30),
        )
        val first = instant(day0, LocalTime(23, 40))
        val due = intakeRemindersDue(
            items = listOf(night),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = first - 1.minutes,
            now = first,
            zone = utc,
        )
        assertEquals(first, due.single().at)
        assertEquals(
            instant(day0.plus(DatePeriod(days = 1)), LocalTime(8, 10)),
            nextIntakeReminderAt(
                items = listOf(night),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = first,
                zone = utc,
            ),
        )
        val nightAllowed = night.copy(
            reminder = night.reminder.copy(nightRepeats = true),
        )
        assertEquals(
            first + 15.minutes,
            nextIntakeReminderAt(
                items = listOf(nightAllowed),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = first,
                zone = utc,
            ),
        )
    }

    @Test
    fun itemsOfOneSlotWithDifferentLeadTimesKeepTheirOwnDueLines() {
        val early = item(id = "a", reminder = IntakeReminder(on = true, beforeMinutes = 30))
        val later = item(id = "b", reminder = IntakeReminder(on = true, beforeMinutes = 15))
        val slot = IntakeSlot(day0, LocalTime(8, 0))
        val at730 = instant(day0, LocalTime(7, 30))
        val dueEarly = intakeRemindersDue(
            items = listOf(early, later),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = at730 - 1.minutes,
            now = at730,
            zone = utc,
        )
        assertEquals(slot, dueEarly.single().slot)
        assertEquals(listOf("a"), dueEarly.single().lines.map { it.item.id })

        val at745 = instant(day0, LocalTime(7, 45))
        val dueLater = intakeRemindersDue(
            items = listOf(early, later),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = at730,
            now = at745,
            zone = utc,
        )
        assertEquals(slot, dueLater.single().slot)
        assertEquals(at745, dueLater.single().at)
        assertEquals(listOf("b"), dueLater.single().lines.map { it.item.id })
    }

    @Test
    fun markedBeforeTheReminderGivesNoReminderAndSnoozeCountsFromTheTap() {
        val early = item(
            id = "a",
            reminder = IntakeReminder(on = true, beforeMinutes = 30),
        )
        val at730 = instant(day0, LocalTime(7, 30))
        assertTrue(
            intakeRemindersDue(
                items = listOf(early),
                records = listOf(record("a", day0, LocalTime(8, 0))),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                after = at730 - 1.minutes,
                now = at730,
                zone = utc,
            ).isEmpty(),
        )
        assertEquals(
            instant(day0.plus(DatePeriod(days = 1)), LocalTime(7, 30)),
            nextIntakeReminderAt(
                items = listOf(early),
                records = listOf(record("a", day0, LocalTime(8, 0))),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = at730,
                zone = utc,
            ),
        )

        val slot = IntakeSlot(day0, LocalTime(8, 0))
        val until = instant(day0, LocalTime(8, 0))
        assertEquals(
            until,
            nextIntakeReminderAt(
                items = listOf(early),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = listOf(IntakeSnooze(slot, until)),
                now = at730,
                zone = utc,
            ),
        )
        val nextDaySlot = IntakeSlot(day0.plus(DatePeriod(days = 1)), LocalTime(0, 10))
        val snooze = IntakeSnooze(nextDaySlot, instant(day0, LocalTime(23, 50)))
        val nightItem = item(times = listOf(t(0, 10)))
        assertEquals(
            listOf(snooze),
            pendingSnoozes(
                snoozes = listOf(snooze),
                records = emptyList(),
                items = listOf(nightItem),
                now = instant(day0, LocalTime(23, 40)),
            ),
        )
    }

    @Test
    fun beforeMinutesCrossesAClockChangeByRealMinutes() {
        val berlin = TimeZone.of("Europe/Berlin")
        // 2027-03-28 02:00 CET jumps to 03:00 CEST.
        val gapDay = LocalDate(2027, 3, 28)
        val gapItem = item(
            from = gapDay,
            times = listOf(t(3, 0)),
            reminder = IntakeReminder(
                on = true,
                mode = ReminderMode.Repeat(30),
                nightRepeats = true,
                beforeMinutes = 90,
            ),
        )
        val planned = LocalDateTime(gapDay, LocalTime(3, 0)).toInstant(berlin)
        val first = planned - 90.minutes
        val due = intakeRemindersDue(
            items = listOf(gapItem),
            records = emptyList(),
            settings = IntakeReminderSettings(),
            snoozes = emptyList(),
            after = first - 1.minutes,
            now = first,
            zone = berlin,
        )
        assertEquals(first, due.single().at)
        assertEquals(
            first + 30.minutes,
            nextIntakeReminderAt(
                items = listOf(gapItem),
                records = emptyList(),
                settings = IntakeReminderSettings(),
                snoozes = emptyList(),
                now = first,
                zone = berlin,
            ),
        )
    }

    @Test
    fun courseNoticesFireAtTheFirstIntakeMoment() {
        val withBreak = item(
            times = listOf(t(8), t(20)),
            repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY),
            reminder = IntakeReminder(on = true, beforeMinutes = 30),
        )
        val day28 = day0.plus(DatePeriod(days = 28))
        val noticeTime = instant(day28, LocalTime(8, 0)) - 30.minutes
        assertEquals(
            listOf(DueCourseNotice(noticeTime, day28, CourseNotice.Resumes(withBreak, day28))),
            courseNoticesDue(
                items = listOf(withBreak),
                settings = IntakeReminderSettings(),
                after = noticeTime - 1.minutes,
                now = noticeTime,
                zone = utc,
            ),
        )
        assertEquals(
            noticeTime,
            nextCourseNoticeAt(
                items = listOf(withBreak),
                settings = IntakeReminderSettings(),
                now = instant(day0, LocalTime(12, 0)),
                zone = utc,
            ),
        )
        assertEquals(
            listOf(CourseNotice.Resumes(withBreak, day28)),
            noticesFor(IntakeSlot(day28, LocalTime(8, 0)), listOf(withBreak), IntakeReminderSettings()),
        )

        val wholeDayBefore = item(
            times = listOf(t(8)),
            end = CourseEnd.Length(3, PeriodUnit.DAY),
            reminder = IntakeReminder(on = true, beforeMinutes = 1440),
        )
        val lastDay = day0.plus(DatePeriod(days = 2))
        assertEquals(
            instant(lastDay, LocalTime(8, 0)) - 1440.minutes,
            nextCourseNoticeAt(
                items = listOf(wholeDayBefore),
                settings = IntakeReminderSettings(),
                now = instant(day0, LocalTime(12, 0)),
                zone = utc,
            ),
        )
        // A whole-day lead fires on the day before, but the notice keeps the intake day.
        val atDayBefore = instant(lastDay, LocalTime(8, 0)) - 1440.minutes
        assertEquals(
            listOf(
                DueCourseNotice(
                    atDayBefore,
                    lastDay,
                    CourseNotice.LastDay(wholeDayBefore),
                ),
            ),
            courseNoticesDue(
                items = listOf(wholeDayBefore),
                settings = IntakeReminderSettings(),
                after = atDayBefore - 1.minutes,
                now = atDayBefore,
                zone = utc,
            ),
        )
        // Without a lead the notice fires on the intake day itself.
        val sameDay = item(
            times = listOf(t(8)),
            repeat = IntakeRepeat.Breaks(21, 7, PeriodUnit.DAY),
            reminder = IntakeReminder(on = true),
        )
        val atSameDay = instant(day28, LocalTime(8, 0))
        assertEquals(
            listOf(DueCourseNotice(atSameDay, day28, CourseNotice.Resumes(sameDay, day28))),
            courseNoticesDue(
                items = listOf(sameDay),
                settings = IntakeReminderSettings(),
                after = atSameDay - 1.minutes,
                now = atSameDay,
                zone = utc,
            ),
        )
    }
}
