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
    fun defaultsHaveNoScheduleAndNoReminder() {
        val draft = ScheduleDraft()
        assertEquals(ScheduleMode.NONE, draft.mode)
        assertEquals(1140, draft.minutes)
        assertEquals(3, draft.everyDays)
        assertEquals(60, draft.ownLead)
        assertEquals(540, draft.ownTime)
        assertEquals(ReminderChoice.OFF, draft.reminder)
        assertNull(draft.earliestStart)
        assertFalse(draft.reminderTimeProblem(600))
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
    fun earliestStartAndReminderTimeProblem() {
        val untimed = ScheduleDraft(mode = ScheduleMode.WEEK, days = setOf(DayOfWeek.MONDAY), timed = false)
        assertNull(untimed.earliestStart)
        assertFalse(untimed.reminderTimeProblem(1439))

        val common = ScheduleDraft(
            mode = ScheduleMode.WEEK,
            days = setOf(DayOfWeek.MONDAY),
            timed = true,
            minutes = 1140,
        )
        assertEquals(1140, common.earliestStart)
        assertFalse(common.reminderTimeProblem(1139))
        assertTrue(common.reminderTimeProblem(1140))
        assertTrue(common.reminderTimeProblem(1141))

        val separate = ScheduleDraft(
            mode = ScheduleMode.WEEK,
            days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
            timed = true,
            minutes = 1140,
            perDay = true,
            dayMinutes = mapOf(DayOfWeek.SATURDAY to 660),
        )
        assertEquals(660, separate.earliestStart)
        assertFalse(separate.reminderTimeProblem(659))
        assertTrue(separate.reminderTimeProblem(660))

        val oneDay = separate.copy(days = setOf(DayOfWeek.SATURDAY), perDay = true)
        assertEquals(660, oneDay.earliestStart)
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
            reminder = ReminderChoice.LEAD,
            ownLead = 60,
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
    fun withTimeKeepsReminderOnlyWhenTheChosenTimeIsStillBeforeTheStart() {
        val untimedAt = ScheduleDraft(timed = false, reminder = ReminderChoice.AT, ownTime = 540)
        // 10:00 start, reminder at 9:00: still before the start.
        val stillValid = untimedAt.withTime(600)
        assertTrue(stillValid.timed)
        assertEquals(ReminderChoice.AT, stillValid.reminder)
        assertEquals(540, stillValid.ownTime)

        // A start at or before the reminder time turns AT into LEAD.
        assertEquals(ReminderChoice.LEAD, untimedAt.withTime(540).reminder)
        assertEquals(ReminderChoice.LEAD, untimedAt.withTime(480).reminder)

        assertEquals(
            ReminderChoice.OFF,
            ScheduleDraft(timed = false, reminder = ReminderChoice.OFF).withTime(600).reminder,
        )
        assertEquals(ReminderChoice.OFF, ScheduleDraft().withTime(1200).reminder)
        assertEquals(ReminderChoice.LEAD, ScheduleDraft(reminder = ReminderChoice.LEAD).withTime(1200).reminder)
    }

    @Test
    fun withoutTimeTurnsLeadIntoAtWithTheStoredTime() {
        val base = ScheduleDraft(timed = true, perDay = true, ownTime = 540)
        val draft = base.copy(reminder = ReminderChoice.LEAD).withoutTime()
        assertFalse(draft.timed)
        assertFalse(draft.perDay)
        assertEquals(ReminderChoice.AT, draft.reminder)
        assertEquals(540, draft.ownTime)

        val at = base.copy(reminder = ReminderChoice.AT, ownTime = 420).withoutTime()
        assertEquals(ReminderChoice.AT, at.reminder)
        assertEquals(420, at.ownTime)
        assertEquals(ReminderChoice.OFF, base.copy(reminder = ReminderChoice.OFF).withoutTime().reminder)
    }

    @Test
    fun changingStartTimesTurnsAnInvalidAtIntoLead() {
        val tuesday = DayOfWeek.TUESDAY
        val saturday = DayOfWeek.SATURDAY
        val base = ScheduleDraft(
            mode = ScheduleMode.WEEK,
            days = setOf(tuesday, saturday),
            timed = true,
            minutes = 1140,
            reminder = ReminderChoice.AT,
            ownTime = 540,
            ownLead = 75,
        )
        // Still before both starts.
        assertEquals(ReminderChoice.AT, base.withDayTime(saturday, 660).reminder)
        // Without separate times the common 19:00 start counts, so AT stays valid.
        assertEquals(ReminderChoice.AT, base.withDayTime(saturday, 480).reminder)
        // Separate times: the earliest chosen start governs the reminder.
        assertEquals(ReminderChoice.LEAD, base.withPerDay(true).withDayTime(saturday, 480).reminder)
        assertEquals(ReminderChoice.LEAD, base.withPerDay(true).withDayTime(saturday, 540).reminder)
        // Toggling days: adding a day that starts before the reminder turns AT into LEAD.
        val withMonday = base.copy(days = setOf(tuesday), dayMinutes = emptyMap()).toggleDay(saturday)
        assertEquals(ReminderChoice.AT, withMonday.reminder)
        val early = base.copy(
            days = setOf(tuesday),
            dayMinutes = mapOf(saturday to 480),
            minutes = 1140,
        )
        val added = early.toggleDay(saturday)
        assertEquals(ReminderChoice.AT, added.reminder)
        val timedEarly = ScheduleDraft(
            mode = ScheduleMode.WEEK,
            days = setOf(tuesday, saturday),
            timed = true,
            minutes = 1140,
            perDay = true,
            dayMinutes = mapOf(saturday to 480),
            reminder = ReminderChoice.AT,
            ownTime = 540,
        )
        // Removing the early day leaves only the 19:00 start, so AT is valid again.
        assertEquals(ReminderChoice.AT, timedEarly.toggleDay(saturday).reminder)
        // Turning separate times off uses the common time.
        val notSeparate = timedEarly.withPerDay(false)
        assertEquals(ReminderChoice.AT, notSeparate.reminder)
    }

    @Test
    fun initialReminderTimeOpensAtAValidTime() {
        // No start time: the stored time.
        assertEquals(540, ScheduleDraft(timed = false, ownTime = 540).initialReminderTime)
        // A valid stored time stays as it is.
        val valid = ScheduleDraft(timed = true, minutes = 1140, ownTime = 600)
        assertFalse(valid.reminderTimeProblem(valid.initialReminderTime))
        assertEquals(600, valid.initialReminderTime)
        // A stored time at or after the start opens an hour before the start.
        assertEquals(1080, ScheduleDraft(timed = true, minutes = 1140, ownTime = 1140).initialReminderTime)
        assertEquals(1080, ScheduleDraft(timed = true, minutes = 1140, ownTime = 1200).initialReminderTime)
        // One hour before a start early in the day is clamped to 0:00.
        assertEquals(0, ScheduleDraft(timed = true, minutes = 30, ownTime = 60).initialReminderTime)
        // A start at 0:00 has no valid time: the wheel opens at 0:00.
        assertEquals(0, ScheduleDraft(timed = true, minutes = 0, ownTime = 0).initialReminderTime)
        assertEquals(0, ScheduleDraft(timed = true, minutes = 0, ownTime = 540).initialReminderTime)
        // Separate times: the earliest start governs.
        val separate = ScheduleDraft(
            mode = ScheduleMode.WEEK,
            days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
            timed = true,
            minutes = 1140,
            perDay = true,
            dayMinutes = mapOf(DayOfWeek.SATURDAY to 660),
            ownTime = 700,
        )
        assertEquals(600, separate.initialReminderTime)
        assertEquals(659, separate.copy(ownTime = 659).initialReminderTime)
    }

    @Test
    fun ownValuesAreClamped() {
        val lead = ScheduleDraft().withOwnLead(0)
        assertEquals(ReminderChoice.LEAD, lead.reminder)
        assertEquals(1, lead.ownLead)
        assertEquals(1439, ScheduleDraft().withOwnLead(5000).ownLead)
        assertEquals(45, ScheduleDraft().withOwnLead(45).ownLead)
        val time = ScheduleDraft(timed = false).withOwnTime(1290)
        assertEquals(ReminderChoice.AT, time.reminder)
        assertEquals(1290, time.ownTime)
        assertEquals(1439, time.withOwnTime(2000).ownTime)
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
            Schedule(Repeat.Weekly(mapOf(tuesday to null, saturday to null)), Reminder.None),
            dayOnly.toSchedule(),
        )
        val dayOnlyAt = dayOnly.copy(reminder = ReminderChoice.AT, ownTime = 540)
        assertEquals(
            Schedule(Repeat.Weekly(mapOf(tuesday to null, saturday to null)), Reminder.At(LocalTime(9, 0))),
            dayOnlyAt.toSchedule(),
        )
        val common = dayOnly.withTime(1140)
            .copy(reminder = ReminderChoice.LEAD, ownLead = 45)
            .copy(days = setOf(tuesday, saturday))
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
            reminder = ReminderChoice.LEAD,
            ownLead = 0,
        )
        assertEquals(
            Schedule(
                Repeat.Weekly(mapOf(tuesday to LocalTime(19, 0), saturday to LocalTime(11, 0))),
                Reminder.Before(1),
            ),
            separate.toSchedule(),
        )
        val timedAt = dayOnly.withTime(1140).copy(reminder = ReminderChoice.AT, ownTime = 540)
        assertEquals(
            Schedule(
                Repeat.Weekly(mapOf(tuesday to LocalTime(19, 0), saturday to LocalTime(19, 0))),
                Reminder.At(LocalTime(9, 0)),
            ),
            timedAt.toSchedule(),
        )
        val invalidAt = dayOnly.withTime(1140).copy(
            reminder = ReminderChoice.AT,
            ownTime = 1200,
            ownLead = 30,
        )
        assertEquals(
            Schedule(
                Repeat.Weekly(mapOf(tuesday to LocalTime(19, 0), saturday to LocalTime(19, 0))),
                Reminder.Before(30),
            ),
            invalidAt.toSchedule(),
        )
        val every = ScheduleDraft(
            mode = ScheduleMode.EVERY,
            everyDays = 3,
            reminder = ReminderChoice.AT,
            ownTime = 1200,
        )
        assertEquals(
            Schedule(Repeat.EveryDays(3, null), Reminder.At(LocalTime(20, 0))),
            every.toSchedule(),
        )
        val month = ScheduleDraft(
            mode = ScheduleMode.MONTH,
            dates = setOf(31, 1, 15),
            timed = true,
            minutes = 480,
            reminder = ReminderChoice.LEAD,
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
        assertEquals(ReminderChoice.LEAD, draft.reminder)
        assertEquals(45, draft.ownLead)
        assertEquals(schedule, draft.toSchedule())

        val same = Schedule(
            Repeat.Weekly(
                mapOf(
                    DayOfWeek.SATURDAY to LocalTime(19, 0),
                    DayOfWeek.TUESDAY to LocalTime(19, 0),
                ),
            ),
            Reminder.Before(60),
        ).toDraft()
        assertFalse(same.perDay)
        assertTrue(same.dayMinutes.isEmpty())
        assertEquals(1140, same.minutes)
        assertEquals(ReminderChoice.LEAD, same.reminder)
        assertEquals(60, same.ownLead)

        val at = Schedule(
            Repeat.Weekly(mapOf(DayOfWeek.TUESDAY to LocalTime(19, 0))),
            Reminder.At(LocalTime(9, 0)),
        ).toDraft()
        assertEquals(ReminderChoice.AT, at.reminder)
        assertEquals(540, at.ownTime)
        assertEquals(ReminderChoice.OFF, Schedule(Repeat.EveryDays(1)).toDraft().reminder)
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
                        val seconds = listOf(
                            LocalTime(0, 1),
                            LocalTime(11, 11),
                            LocalTime(13, 7),
                            LocalTime(23, 58),
                        )
                        for (second in seconds) {
                            if (first != second) {
                                add(
                                    Repeat.Weekly(
                                        days.associateWith { day -> if (day == list.last()) second else first },
                                    ),
                                )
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
            Reminder.Before(60),
            Reminder.Before(30),
            Reminder.Before(45),
            Reminder.Before(1),
            Reminder.Before(1439),
            Reminder.At(LocalTime(0, 0)),
            Reminder.At(LocalTime(6, 15)),
            Reminder.At(LocalTime(9, 0)),
            Reminder.At(LocalTime(19, 0)),
            Reminder.At(LocalTime(23, 59)),
        )
        var count = 0
        for (repeat in repeats) {
            for (reminder in reminders) {
                val timed = repeat.hasTime
                if (!timed && reminder is Reminder.Before) continue
                if (timed && reminder is Reminder.At && !atFits(repeat, reminder.time)) continue
                val schedule = Schedule(repeat, reminder)
                val restored = schedule.toDraft().toSchedule()
                assertEquals(schedule, restored, "Round trip failed for $schedule")
                count++
            }
        }
        assertTrue(count > 500, "Too few combinations: $count")
    }

    private fun atFits(repeat: Repeat, time: LocalTime): Boolean = when (repeat) {
        is Repeat.Weekly -> repeat.days.values.all { start -> start == null || time < start }
        is Repeat.EveryDays -> repeat.time?.let { time < it } ?: true
        is Repeat.Monthly -> repeat.time?.let { time < it } ?: true
    }

    @Test
    fun nullScheduleRoundTrips() {
        assertNull(null.toDraft().toSchedule())
    }
}
