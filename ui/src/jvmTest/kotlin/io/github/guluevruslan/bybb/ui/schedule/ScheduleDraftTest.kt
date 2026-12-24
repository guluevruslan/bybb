package io.github.guluevruslan.bybb.ui.schedule

import io.github.guluevruslan.bybb.core.schedule.Reminder
import io.github.guluevruslan.bybb.core.schedule.Repeat
import io.github.guluevruslan.bybb.core.schedule.Schedule
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScheduleDraftTest {
    @Test
    fun defaultsHaveNoSchedule() {
        val draft = ScheduleDraft()
        assertEquals(ScheduleMode.NONE, draft.mode)
        assertEquals(1140, draft.minutes)
        assertEquals(3, draft.everyDays)
        assertEquals(90, draft.ownLead)
        assertEquals(480, draft.ownTime)
        assertNull(draft.problem)
        assertFalse(draft.showsPerDay)
        assertFalse(draft.separateTimes)
        assertNull(draft.toSchedule())
        assertEquals(draft, null.toDraft())
    }

    @Test
    fun showsPerDayAndSeparateTimes() {
        val base = ScheduleDraft(mode = ScheduleMode.WEEK, days = setOf(DayOfWeek.TUESDAY), timed = true)
        assertFalse(base.showsPerDay)
        val twoDays = base.copy(days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY))
        assertTrue(twoDays.showsPerDay)
        assertFalse(twoDays.separateTimes)
        assertTrue(twoDays.copy(perDay = true).separateTimes)
        assertFalse(twoDays.copy(timed = false, perDay = true).showsPerDay)
        assertFalse(twoDays.copy(mode = ScheduleMode.EVERY, perDay = true).separateTimes)
        val oneDay = base.copy(perDay = true, dayMinutes = mapOf(DayOfWeek.TUESDAY to 1200))
        assertTrue(oneDay.showsPerDay)
        assertTrue(oneDay.separateTimes)
        assertFalse(base.copy(perDay = true, days = emptySet()).showsPerDay)
        assertFalse(base.copy(perDay = true, days = emptySet()).separateTimes)
        assertEquals(1200, twoDays.copy(dayMinutes = mapOf(DayOfWeek.TUESDAY to 1200)).minutesOn(DayOfWeek.TUESDAY))
        assertEquals(1140, twoDays.copy(dayMinutes = mapOf(DayOfWeek.TUESDAY to 1200)).minutesOn(DayOfWeek.SATURDAY))
    }

    @Test
    fun removingADayKeepsSeparateTimesForTheRemainingDay() {
        val tuesday = DayOfWeek.TUESDAY
        val saturday = DayOfWeek.SATURDAY
        val start = ScheduleDraft(
            mode = ScheduleMode.WEEK,
            days = setOf(tuesday, saturday),
            timed = true,
            minutes = 1140,
            perDay = true,
            dayMinutes = mapOf(saturday to 660),
            reminder = ReminderChoice.HOUR_BEFORE,
        )
        assertEquals(
            Schedule(
                Repeat.Weekly(mapOf(tuesday to LocalTime(19, 0), saturday to LocalTime(11, 0))),
                Reminder.Before(60),
            ),
            start.toSchedule(),
        )

        val withoutTuesday = start.toggleDay(tuesday)
        assertEquals(setOf(saturday), withoutTuesday.days)
        assertTrue(withoutTuesday.showsPerDay)
        assertTrue(withoutTuesday.separateTimes)
        assertEquals(
            Schedule(Repeat.Weekly(mapOf(saturday to LocalTime(11, 0))), Reminder.Before(60)),
            withoutTuesday.toSchedule(),
        )

        val restored = withoutTuesday.toggleDay(tuesday)
        assertTrue(restored.showsPerDay)
        assertTrue(restored.separateTimes)
        assertEquals(
            Schedule(
                Repeat.Weekly(mapOf(tuesday to LocalTime(19, 0), saturday to LocalTime(11, 0))),
                Reminder.Before(60),
            ),
            restored.toSchedule(),
        )

        val empty = start.toggleDay(tuesday).toggleDay(saturday)
        assertFalse(empty.showsPerDay)
        assertFalse(empty.separateTimes)
        assertEquals(ScheduleProblem.NO_DAYS, empty.problem)
        assertNull(empty.toSchedule())
    }

    @Test
    fun withTimeTurnsDayChoiceIntoBefore() {
        val base = ScheduleDraft(timed = false)
        assertEquals(ReminderChoice.HOUR_BEFORE, base.copy(reminder = ReminderChoice.MORNING).withTime(1200).reminder)
        assertEquals(ReminderChoice.HOUR_BEFORE, base.copy(reminder = ReminderChoice.EVENING).withTime(1200).reminder)
        assertEquals(ReminderChoice.OWN, base.copy(reminder = ReminderChoice.OWN).withTime(1200).reminder)
        assertEquals(ReminderChoice.OFF, base.copy(reminder = ReminderChoice.OFF).withTime(1200).reminder)
        assertEquals(ReminderChoice.HALF_HOUR_BEFORE, base.copy(reminder = ReminderChoice.HALF_HOUR_BEFORE).withTime(1200).reminder)
        val timed = base.copy(timed = true, reminder = ReminderChoice.MORNING).withTime(900)
        assertEquals(900, timed.minutes)
        assertTrue(timed.timed)
        assertEquals(ReminderChoice.MORNING, timed.reminder)
    }

    @Test
    fun withoutTimeTurnsBeforeIntoMorning() {
        val base = ScheduleDraft(timed = true, perDay = true)
        listOf(ReminderChoice.HOUR_BEFORE, ReminderChoice.HALF_HOUR_BEFORE, ReminderChoice.AT_START).forEach { choice ->
            val draft = base.copy(reminder = choice).withoutTime()
            assertFalse(draft.timed)
            assertFalse(draft.perDay)
            assertEquals(ReminderChoice.MORNING, draft.reminder)
        }
        assertEquals(ReminderChoice.OWN, base.copy(reminder = ReminderChoice.OWN).withoutTime().reminder)
        assertEquals(ReminderChoice.OFF, base.copy(reminder = ReminderChoice.OFF).withoutTime().reminder)
    }

    @Test
    fun ownValuesAreClamped() {
        assertEquals(ReminderChoice.OWN, ScheduleDraft().withOwnLead(0).let { it.reminder })
        assertEquals(1, ScheduleDraft().withOwnLead(0).ownLead)
        assertEquals(1439, ScheduleDraft().withOwnLead(5000).ownLead)
        assertEquals(45, ScheduleDraft().withOwnLead(45).ownLead)
        val day = ScheduleDraft(timed = false).withOwnTime(1290, dayBefore = true)
        assertEquals(ReminderChoice.OWN, day.reminder)
        assertEquals(1290, day.ownTime)
        assertTrue(day.ownDayBefore)
    }

    @Test
    fun everyDaysStayInRange() {
        var draft = ScheduleDraft(everyDays = 1)
        draft = draft.everyBy(-1)
        assertEquals(1, draft.everyDays)
        draft = ScheduleDraft(everyDays = 30).everyBy(1)
        assertEquals(30, draft.everyDays)
        assertEquals(4, ScheduleDraft().everyBy(1).everyDays)
        assertEquals(2, ScheduleDraft().everyBy(-1).everyDays)
    }

    @Test
    fun problemsForEmptyChoices() {
        assertEquals(ScheduleProblem.NO_DAYS, ScheduleDraft(mode = ScheduleMode.WEEK).problem)
        assertNull(ScheduleDraft(mode = ScheduleMode.WEEK).toSchedule())
        assertEquals(ScheduleProblem.NO_DATES, ScheduleDraft(mode = ScheduleMode.MONTH).problem)
        assertNull(ScheduleDraft(mode = ScheduleMode.MONTH).toSchedule())
        assertNull(ScheduleDraft(mode = ScheduleMode.EVERY).problem)
    }

    @Test
    fun toScheduleForEachMode() {
        val tuesday = DayOfWeek.TUESDAY
        val saturday = DayOfWeek.SATURDAY
        val dayOnly = ScheduleDraft(mode = ScheduleMode.WEEK, days = setOf(saturday, tuesday))
        assertEquals(
            Schedule(Repeat.Weekly(mapOf(tuesday to null, saturday to null)), Reminder.At(LocalTime(9, 0))),
            dayOnly.toSchedule(),
        )
        val common = dayOnly.withTime(1140).copy(reminder = ReminderChoice.OWN).withOwnLead(45).copy(days = setOf(tuesday, saturday))
        assertEquals(
            Schedule(
                Repeat.Weekly(mapOf(tuesday to LocalTime(19, 0), saturday to LocalTime(19, 0))),
                Reminder.Before(45),
            ),
            common.toSchedule(),
        )
        val separate = dayOnly.withTime(1140).copy(
            perDay = true,
            dayMinutes = mapOf(saturday to 660),
            reminder = ReminderChoice.AT_START,
        )
        assertEquals(
            Schedule(
                Repeat.Weekly(mapOf(tuesday to LocalTime(19, 0), saturday to LocalTime(11, 0))),
                Reminder.Before(0),
            ),
            separate.toSchedule(),
        )
        val every = ScheduleDraft(mode = ScheduleMode.EVERY, everyDays = 3, reminder = ReminderChoice.EVENING)
        assertEquals(
            Schedule(Repeat.EveryDays(3, null), Reminder.At(LocalTime(20, 0), dayBefore = true)),
            every.toSchedule(),
        )
        val month = ScheduleDraft(
            mode = ScheduleMode.MONTH,
            dates = setOf(31, 1, 15),
            timed = true,
            minutes = 480,
            reminder = ReminderChoice.OWN,
            ownLead = 90,
        )
        assertEquals(
            Schedule(Repeat.Monthly(setOf(1, 15, 31), LocalTime(8, 0)), Reminder.Before(90)),
            month.toSchedule(),
        )
        assertEquals(
            Schedule(Repeat.Monthly(setOf(1, 15), null), Reminder.None),
            ScheduleDraft(mode = ScheduleMode.MONTH, dates = setOf(1, 15), reminder = ReminderChoice.OFF).toSchedule(),
        )
    }

    @Test
    fun reminderChoicesMapWithAndWithoutTime() {
        fun reminderOf(choice: ReminderChoice, timed: Boolean): Reminder? {
            val draft = ScheduleDraft(
                mode = ScheduleMode.EVERY,
                timed = timed,
                reminder = choice,
                ownLead = 45,
                ownTime = 1290,
                ownDayBefore = true,
            )
            return draft.toSchedule()?.reminder
        }
        assertEquals(Reminder.Before(60), reminderOf(ReminderChoice.HOUR_BEFORE, true))
        assertEquals(Reminder.Before(30), reminderOf(ReminderChoice.HALF_HOUR_BEFORE, true))
        assertEquals(Reminder.Before(0), reminderOf(ReminderChoice.AT_START, true))
        assertEquals(Reminder.Before(45), reminderOf(ReminderChoice.OWN, true))
        assertEquals(Reminder.None, reminderOf(ReminderChoice.OFF, true))
        assertEquals(Reminder.At(LocalTime(9, 0)), reminderOf(ReminderChoice.MORNING, false))
        assertEquals(Reminder.At(LocalTime(20, 0), dayBefore = true), reminderOf(ReminderChoice.EVENING, false))
        assertEquals(Reminder.At(LocalTime(21, 30), dayBefore = true), reminderOf(ReminderChoice.OWN, false))
        assertEquals(Reminder.None, reminderOf(ReminderChoice.OFF, false))
        assertEquals(Reminder.At(LocalTime(9, 0)), reminderOf(ReminderChoice.HOUR_BEFORE, false))
        assertEquals(Reminder.Before(60), reminderOf(ReminderChoice.MORNING, true))
    }

    @Test
    fun toDraftKeepsFieldsAndFirstDay() {
        val schedule = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.SATURDAY to LocalTime(11, 0),
                    DayOfWeek.TUESDAY to LocalTime(19, 0),
                ),
            ),
            Reminder.Before(45),
        )
        val draft = schedule.toDraft()
        assertEquals(ScheduleMode.WEEK, draft.mode)
        assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY), draft.days)
        assertTrue(draft.timed)
        assertTrue(draft.perDay)
        assertEquals(1140, draft.minutes)
        assertEquals(mapOf(DayOfWeek.SATURDAY to 660), draft.dayMinutes)
        assertEquals(ReminderChoice.OWN, draft.reminder)
        assertEquals(45, draft.ownLead)
        assertEquals(schedule, draft.toSchedule())

        val same = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.SATURDAY to LocalTime(19, 0),
                    DayOfWeek.TUESDAY to LocalTime(19, 0),
                ),
            ),
            Reminder.HourBefore,
        ).toDraft()
        assertFalse(same.perDay)
        assertTrue(same.dayMinutes.isEmpty())
        assertEquals(1140, same.minutes)
        assertEquals(ReminderChoice.HOUR_BEFORE, same.reminder)
    }

    @Test
    fun everyValidScheduleRoundTrips() {
        val times = listOf(
            LocalTime(0, 0),
            LocalTime(6, 15),
            LocalTime(9, 0),
            LocalTime(19, 0),
            LocalTime(23, 59),
        )
        val weeklyDaySets = listOf(
            setOf(DayOfWeek.MONDAY),
            setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            DayOfWeek.entries.toSet(),
        )
        val repeats = buildList {
            for (days in weeklyDaySets) {
                add(Repeat.Weekly(days.associateWith { null }))
                for (time in times) {
                    add(Repeat.Weekly(days.associateWith { time }))
                }
                if (days.size >= 2) {
                    val list = days.toList()
                    for (first in times) {
                        for (second in listOf(LocalTime(0, 1), LocalTime(11, 11), LocalTime(13, 7), LocalTime(23, 58))) {
                            if (first != second) {
                                add(Repeat.Weekly(days.associateWith { day -> if (day == list.last()) second else first }))
                            }
                        }
                    }
                }
            }
            for (n in listOf(1, 2, 3, 5, 21, 30)) {
                add(Repeat.EveryDays(n, null))
                for (time in times) add(Repeat.EveryDays(n, time))
            }
            for (dates in listOf(setOf(1), setOf(1, 15, 31), setOf(28), (1..31).toSet())) {
                add(Repeat.Monthly(dates, null))
                for (time in times) add(Repeat.Monthly(dates, time))
            }
        }
        val reminders = listOf(
            Reminder.None,
            Reminder.HourBefore,
            Reminder.HalfHourBefore,
            Reminder.AtStart,
            Reminder.Before(45),
            Reminder.Before(1),
            Reminder.Before(1439),
            Reminder.DayAtNine,
            Reminder.DayBeforeAtTwenty,
            Reminder.At(LocalTime(9, 0), dayBefore = true),
            Reminder.At(LocalTime(20, 0), dayBefore = false),
            Reminder.At(LocalTime(21, 30), dayBefore = true),
            Reminder.At(LocalTime(6, 15), dayBefore = false),
        )
        var count = 0
        for (repeat in repeats) {
            for (reminder in reminders) {
                val timed = repeat.hasTime
                if (timed && reminder is Reminder.At) continue
                if (!timed && reminder is Reminder.Before) continue
                val schedule = Schedule(repeat, reminder)
                val restored = schedule.toDraft().toSchedule()
                assertEquals(schedule, restored, "Round trip failed for $schedule")
                count++
            }
        }
        assertTrue(count > 500, "Too few combinations: $count")
    }

    @Test
    fun nullScheduleRoundTrips() {
        assertNull(null.toDraft().toSchedule())
    }
}
