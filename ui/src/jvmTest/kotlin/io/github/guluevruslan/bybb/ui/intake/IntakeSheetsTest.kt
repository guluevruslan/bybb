package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.DayPhase
import io.github.guluevruslan.bybb.core.intake.lastDay
import io.github.guluevruslan.bybb.core.intake.phaseOn
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntakeSheetsTest {
    private val today = LocalDate(2026, 12, 24)

    private fun stateWithEditor(): IntakeState {
        val state = IntakeState()
        state.openAdd()
        state.openEditor(newIntakeDraft("Омега-3", today))
        return state
    }

    @Test
    fun repeatSheetDefaultsAndLimits() {
        val defaults = newRepeatSheetDraft(IntakeRepeat.EveryDay)
        assertEquals(RepeatKind.EVERY_DAY, defaults.kind)
        assertEquals(
            setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            defaults.weekdays,
        )
        assertEquals("2", defaults.everyDays)
        assertEquals("10", defaults.breakOn)
        assertEquals("5", defaults.breakOff)
        assertEquals(PeriodUnit.DAY, defaults.breakUnit)
        assertEquals(IntakeRepeat.EveryDay, repeatFromSheet(defaults))

        assertEquals(IntakeRepeat.EveryDay, repeatFromSheet(defaults.copy(kind = RepeatKind.EVERY_DAY)))
        assertNull(repeatFromSheet(defaults.copy(kind = RepeatKind.WEEKDAYS, weekdays = emptySet())))
        assertEquals(
            IntakeRepeat.Weekdays(setOf(DayOfWeek.TUESDAY)),
            repeatFromSheet(defaults.copy(kind = RepeatKind.WEEKDAYS, weekdays = setOf(DayOfWeek.TUESDAY))),
        )

        val everyDays = defaults.copy(kind = RepeatKind.EVERY_DAYS)
        assertEquals(IntakeRepeat.EveryDays(2), repeatFromSheet(everyDays.copy(everyDays = "2")))
        assertEquals(IntakeRepeat.EveryDays(90), repeatFromSheet(everyDays.copy(everyDays = "90")))
        assertNull(repeatFromSheet(everyDays.copy(everyDays = "1")))
        assertNull(repeatFromSheet(everyDays.copy(everyDays = "91")))
        assertNull(repeatFromSheet(everyDays.copy(everyDays = "")))
        assertNull(repeatFromSheet(everyDays.copy(everyDays = "0")))
        assertEquals("12", cleanSheetNumber(" 1a2 "))
        assertEquals("12", cleanSheetNumber("12x"))
        assertEquals("123", cleanSheetNumber("1234"))
        assertEquals("3", stepSheetNumber("2", 1, EVERY_DAYS_RANGE))
        assertEquals("2", stepSheetNumber("2", -1, EVERY_DAYS_RANGE))
        assertEquals("90", stepSheetNumber("90", 1, EVERY_DAYS_RANGE))
        assertEquals("2", stepSheetNumber("", 1, EVERY_DAYS_RANGE))
        assertEquals("", stepSheetNumber("", -1, EVERY_DAYS_RANGE))

        val breaks = defaults.copy(kind = RepeatKind.BREAKS)
        assertEquals(IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY), repeatFromSheet(breaks))
        assertEquals(IntakeRepeat.Breaks(1, 365, PeriodUnit.WEEK), repeatFromSheet(
            breaks.copy(breakOn = "1", breakOff = "365", breakUnit = PeriodUnit.WEEK),
        ))
        assertNull(repeatFromSheet(breaks.copy(breakOn = "0")))
        assertNull(repeatFromSheet(breaks.copy(breakOn = "366")))
        assertNull(repeatFromSheet(breaks.copy(breakOff = "")))
        assertEquals("11", stepSheetNumber("10", 1, BREAK_RANGE))
        assertEquals("9", stepSheetNumber("10", -1, BREAK_RANGE))
        assertEquals("1", stepSheetNumber("1", -1, BREAK_RANGE))
        assertEquals("365", stepSheetNumber("365", 1, BREAK_RANGE))
    }

    @Test
    fun repeatSheetKeepsValuesOfOtherKindsAndAppliesOnDone() {
        val state = stateWithEditor()
        state.openRepeatSheet()
        assertEquals(RepeatKind.EVERY_DAY, state.repeatSheet?.kind)
        state.changeRepeatKind(RepeatKind.WEEKDAYS)
        state.toggleRepeatWeekday(DayOfWeek.MONDAY)
        state.toggleRepeatWeekday(DayOfWeek.TUESDAY)
        state.changeRepeatKind(RepeatKind.EVERY_DAYS)
        state.changeRepeatEveryDays("7")
        state.changeRepeatKind(RepeatKind.BREAKS)
        state.changeRepeatBreakOn("12")
        state.changeRepeatBreakOff("3")
        state.selectRepeatBreakUnit(PeriodUnit.WEEK)

        state.changeRepeatKind(RepeatKind.WEEKDAYS)
        assertEquals(
            setOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            state.repeatSheet?.weekdays,
        )
        state.changeRepeatKind(RepeatKind.EVERY_DAYS)
        assertEquals("7", state.repeatSheet?.everyDays)
        state.changeRepeatKind(RepeatKind.BREAKS)
        assertEquals("12", state.repeatSheet?.breakOn)
        assertEquals("3", state.repeatSheet?.breakOff)
        assertEquals(PeriodUnit.WEEK, state.repeatSheet?.breakUnit)
        assertEquals(IntakeRepeat.Breaks(12, 3, PeriodUnit.WEEK), repeatFromSheet(state.repeatSheet!!))

        // Closing without Done changes nothing.
        state.closeRepeatSheet()
        assertNull(state.repeatSheet)
        assertEquals(IntakeRepeat.EveryDay, state.editor?.repeat)
        assertFalse(state.editor!!.changed)

        // Done applies the selected kind.
        state.openRepeatSheet()
        assertEquals(RepeatKind.EVERY_DAY, state.repeatSheet?.kind)
        state.changeRepeatKind(RepeatKind.BREAKS)
        state.changeRepeatBreakOn("12")
        state.changeRepeatBreakOff("3")
        state.selectRepeatBreakUnit(PeriodUnit.WEEK)
        state.finishRepeatSheet()
        assertNull(state.repeatSheet)
        assertEquals(IntakeRepeat.Breaks(12, 3, PeriodUnit.WEEK), state.editor?.repeat)
        assertTrue(state.editor!!.changed)

        // An empty weekday choice cannot be applied.
        state.openRepeatSheet()
        assertEquals(RepeatKind.BREAKS, state.repeatSheet?.kind)
        assertEquals("12", state.repeatSheet?.breakOn)
        state.changeRepeatKind(RepeatKind.WEEKDAYS)
        for (day in DayOfWeek.entries) {
            if (day in state.repeatSheet!!.weekdays) state.toggleRepeatWeekday(day)
        }
        assertNull(repeatFromSheet(state.repeatSheet!!))
        state.finishRepeatSheet()
        assertNotNull(state.repeatSheet)
        assertEquals(IntakeRepeat.Breaks(12, 3, PeriodUnit.WEEK), state.editor?.repeat)
    }

    @Test
    fun repeatSheetStartsFromStoredRepeat() {
        val weekdays = newRepeatSheetDraft(
            IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY)),
        )
        assertEquals(RepeatKind.WEEKDAYS, weekdays.kind)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), weekdays.weekdays)
        assertEquals("2", weekdays.everyDays)

        val every = newRepeatSheetDraft(IntakeRepeat.EveryDays(5))
        assertEquals(RepeatKind.EVERY_DAYS, every.kind)
        assertEquals("5", every.everyDays)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), every.weekdays)

        val breaks = newRepeatSheetDraft(IntakeRepeat.Breaks(7, 2, PeriodUnit.MONTH))
        assertEquals(RepeatKind.BREAKS, breaks.kind)
        assertEquals("7", breaks.breakOn)
        assertEquals("2", breaks.breakOff)
        assertEquals(PeriodUnit.MONTH, breaks.breakUnit)
        assertEquals("2", breaks.everyDays)
    }

    @Test
    fun everyDaysTextAndDates() {
        val start = LocalDate(2026, 12, 26)
        assertEquals(
            listOf(LocalDate(2026, 12, 26), LocalDate(2026, 12, 28), LocalDate(2026, 12, 30)),
            everyDaysDates(start, 2),
        )
        assertEquals("Приём 26, 28 и 30 декабря", everyDaysText(start, 2, "ru"))
        assertEquals("Intakes on December 26, 28 and 30", everyDaysText(start, 2, "en"))
        val draft = RepeatSheetDraft(kind = RepeatKind.EVERY_DAYS, everyDays = "2")
        assertEquals(
            "Приём 26, 28 и 30 декабря",
            repeatSheetPreviewText(draft, start, "ru"),
        )
        assertNull(repeatSheetPreviewText(draft.copy(everyDays = "1"), start, "ru"))

        // Month change.
        val january = LocalDate(2026, 1, 31)
        assertEquals(
            listOf(LocalDate(2026, 1, 31), LocalDate(2026, 2, 2), LocalDate(2026, 2, 4)),
            everyDaysDates(january, 2),
        )
        assertEquals("Приём 31 января, 2 и 4 февраля", everyDaysText(january, 2, "ru"))
        assertEquals(
            "Intakes on January 31, February 2 and 4",
            everyDaysText(january, 2, "en"),
        )

        // Year change.
        val december = LocalDate(2026, 12, 30)
        assertEquals(
            listOf(LocalDate(2026, 12, 30), LocalDate(2027, 1, 1), LocalDate(2027, 1, 3)),
            everyDaysDates(december, 2),
        )
        assertEquals("Приём 30 декабря, 1 и 3 января", everyDaysText(december, 2, "ru"))
        assertEquals(
            "Intakes on December 30, January 1 and 3",
            everyDaysText(december, 2, "en"),
        )
    }

    @Test
    fun breaksTextStripAndPhase() {
        val start = LocalDate(2026, 12, 26)
        assertEquals(LocalDate(2027, 1, 5), breakStartDate(start, 10, PeriodUnit.DAY))
        assertEquals(
            "10 дней приёма, 5 дней перерыва, потом снова. Перерыв с 5 января.",
            breaksText(start, 10, 5, PeriodUnit.DAY, "ru"),
        )
        assertEquals(
            "10 days of intake, 5 days of break, then again. The break starts on January 5.",
            breaksText(start, 10, 5, PeriodUnit.DAY, "en"),
        )
        assertEquals(LocalDate(2027, 1, 9), breakStartDate(start, 2, PeriodUnit.WEEK))
        assertEquals(
            "2 недели приёма, 1 неделя перерыва, потом снова. Перерыв с 9 января.",
            breaksText(start, 2, 1, PeriodUnit.WEEK, "ru"),
        )
        assertEquals(
            "1 месяц приёма, 2 месяца перерыва, потом снова. Перерыв с 26 января.",
            breaksText(start, 1, 2, PeriodUnit.MONTH, "ru"),
        )

        val strip = breakStripDays(10, 5)
        assertEquals(42, strip.size)
        assertEquals(10, strip.take(15).count { it })
        assertTrue(strip[0])
        assertTrue(strip[9])
        assertFalse(strip[10])
        assertFalse(strip[14])
        assertTrue(strip[15])
        assertFalse(strip[25])

        // The break text agrees with the core day phase.
        val item = IntakeItem(
            id = "i1",
            name = "Омега-3",
            unit = DoseUnit.CAPSULE,
            plans = listOf(
                IntakePlan(
                    from = start,
                    start = start,
                    repeat = IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY),
                    end = CourseEnd.Never,
                    times = listOf(IntakeTime(LocalTime(8, 0), 1000)),
                ),
            ),
        )
        assertTrue(item.phaseOn(LocalDate(2027, 1, 4)) is DayPhase.Active)
        val breakPhase = item.phaseOn(LocalDate(2027, 1, 5))
        assertTrue(breakPhase is DayPhase.Break)
        assertEquals(LocalDate(2027, 1, 10), breakPhase.resumes)
    }

    @Test
    fun courseSheetDefaultsLimitsAndUnitCut() {
        val start = LocalDate(2026, 12, 26)
        val defaults = newCourseSheetDraft(start, CourseEnd.Never)
        assertEquals(CourseKind.NO_END, defaults.kind)
        assertEquals(start, defaults.start)
        assertEquals("30", defaults.length)
        assertEquals(PeriodUnit.DAY, defaults.unit)
        assertEquals(LocalDate(2027, 1, 25), defaults.until)
        assertEquals(CourseEnd.Never, courseEndFromSheet(defaults))

        val length = newCourseSheetDraft(start, CourseEnd.Length(2, PeriodUnit.MONTH))
        assertEquals(CourseKind.LENGTH, length.kind)
        assertEquals("2", length.length)
        assertEquals(PeriodUnit.MONTH, length.unit)
        assertEquals(CourseEnd.Length(2, PeriodUnit.MONTH), courseEndFromSheet(length))

        val until = newCourseSheetDraft(start, CourseEnd.Until(LocalDate(2027, 3, 1)))
        assertEquals(CourseKind.UNTIL, until.kind)
        assertEquals(LocalDate(2027, 3, 1), until.until)
        assertEquals(CourseEnd.Until(LocalDate(2027, 3, 1)), courseEndFromSheet(until))

        val days = defaults.copy(kind = CourseKind.LENGTH)
        assertEquals(CourseEnd.Length(30, PeriodUnit.DAY), courseEndFromSheet(days))
        assertEquals(CourseEnd.Length(365, PeriodUnit.DAY), courseEndFromSheet(days.copy(length = "365")))
        assertNull(courseEndFromSheet(days.copy(length = "0")))
        assertNull(courseEndFromSheet(days.copy(length = "366")))
        assertNull(courseEndFromSheet(days.copy(length = "")))
        val weeks = days.copy(unit = PeriodUnit.WEEK)
        assertEquals(CourseEnd.Length(104, PeriodUnit.WEEK), courseEndFromSheet(weeks.copy(length = "104")))
        assertNull(courseEndFromSheet(weeks.copy(length = "105")))
        val months = days.copy(unit = PeriodUnit.MONTH)
        assertEquals(CourseEnd.Length(36, PeriodUnit.MONTH), courseEndFromSheet(months.copy(length = "36")))
        assertNull(courseEndFromSheet(months.copy(length = "37")))

        assertEquals(1..365, courseLengthRange(PeriodUnit.DAY))
        assertEquals(1..104, courseLengthRange(PeriodUnit.WEEK))
        assertEquals(1..36, courseLengthRange(PeriodUnit.MONTH))

        // A value above the new limit is cut when the unit changes.
        assertEquals("104", courseSheetWithUnit(days.copy(length = "400"), PeriodUnit.WEEK).length)
        assertEquals(PeriodUnit.WEEK, courseSheetWithUnit(days.copy(length = "400"), PeriodUnit.WEEK).unit)
        assertEquals(
            "36",
            courseSheetWithUnit(days.copy(length = "400"), PeriodUnit.MONTH).length,
        )
        assertEquals("2", courseSheetWithUnit(months.copy(length = "2"), PeriodUnit.DAY).length)
        assertEquals("31", stepSheetNumber("30", 1, courseLengthRange(PeriodUnit.DAY)))
        assertEquals("1", stepSheetNumber("1", -1, courseLengthRange(PeriodUnit.DAY)))
        assertEquals("365", stepSheetNumber("365", 1, courseLengthRange(PeriodUnit.DAY)))
    }

    @Test
    fun courseDatesTextAndRanges() {
        val start = LocalDate(2026, 12, 26)
        assertEquals(
            "Последний приём 24 января.",
            courseLengthText(start, 30, PeriodUnit.DAY, "ru"),
        )
        assertEquals(
            "The last intake is on January 24.",
            courseLengthText(start, 30, PeriodUnit.DAY, "en"),
        )
        // Months from January 31 follow the calendar.
        val january = LocalDate(2026, 1, 31)
        val last = CourseEnd.Length(1, PeriodUnit.MONTH).lastDay(january)
        assertEquals(LocalDate(2026, 2, 27), last)
        assertEquals(
            "Последний приём 27 февраля.",
            courseLengthText(january, 1, PeriodUnit.MONTH, "ru"),
        )
        // The year change.
        assertEquals(
            LocalDate(2027, 1, 25),
            CourseEnd.Length(1, PeriodUnit.MONTH).lastDay(start),
        )
        assertEquals(
            "Последний приём 25 января.",
            courseLengthText(start, 1, PeriodUnit.MONTH, "ru"),
        )
        assertEquals(LocalDate(2027, 1, 24), CourseEnd.Length(30, PeriodUnit.DAY).lastDay(start))

        assertEquals("Сегодня", startDateText(today, today, "ru"))
        assertEquals("Today", startDateText(today, today, "en"))
        assertEquals("5 декабря", startDateText(LocalDate(2026, 12, 5), today, "ru"))
        assertEquals("5 января 2027", startDateText(LocalDate(2027, 1, 5), today, "ru"))
        assertEquals("December 5", startDateText(LocalDate(2026, 12, 5), today, "en"))
        assertEquals("January 5, 2027", startDateText(LocalDate(2027, 1, 5), today, "en"))

        assertEquals(
            LocalDate(2025, 12, 24)..LocalDate(2027, 12, 24),
            courseStartRange(today),
        )
        assertEquals(
            LocalDate(2026, 12, 26)..LocalDate(2027, 12, 24),
            courseUntilRange(start, today),
        )
        assertEquals(
            LocalDate(2027, 12, 24)..LocalDate(2027, 12, 24),
            courseUntilRange(LocalDate(2027, 12, 24), today),
        )

        // Moving the start after the end date moves the date to the start.
        val draft = newCourseSheetDraft(start, CourseEnd.Until(LocalDate(2027, 1, 10)))
        val moved = courseSheetWithStart(draft, LocalDate(2027, 2, 1))
        assertEquals(LocalDate(2027, 2, 1), moved.start)
        assertEquals(LocalDate(2027, 2, 1), moved.until)
        val earlier = courseSheetWithStart(draft, LocalDate(2027, 1, 1))
        assertEquals(LocalDate(2027, 1, 10), earlier.until)
        assertEquals(draft, courseSheetWithUntil(draft, LocalDate(2026, 12, 25)))
        assertEquals(
            LocalDate(2027, 1, 20),
            courseSheetWithUntil(draft, LocalDate(2027, 1, 20)).until,
        )
    }

    @Test
    fun courseSheetStateCloseApplyAndCalendarBack() {
        val state = stateWithEditor()
        state.openCourseSheet()
        assertEquals(CourseKind.NO_END, state.courseSheet?.kind)
        state.changeCourseKind(CourseKind.LENGTH)
        state.changeCourseLength("2")
        state.selectCourseUnit(PeriodUnit.MONTH)
        state.changeCourseKind(CourseKind.UNTIL)
        state.changeCourseUntil(LocalDate(2027, 2, 1), today)
        state.openCourseCalendar(CourseCalendar.UNTIL)
        assertEquals(CourseCalendar.UNTIL, state.courseSheet?.calendar)
        assertTrue(state.canGoBack())
        assertTrue(state.back())
        assertNull(state.courseSheet?.calendar)
        assertNotNull(state.courseSheet)
        assertTrue(state.back())
        assertNull(state.courseSheet)
        assertEquals(today, state.editor?.start)
        assertEquals(CourseEnd.Never, state.editor?.end)

        // The editor start row stores the start; the sheet reads it for its range and texts.
        state.changeEditorStart(LocalDate(2027, 1, 5), today)
        assertEquals(LocalDate(2027, 1, 5), state.editor?.start)

        // Switching kinds keeps the values of the other kinds.
        state.openCourseSheet()
        assertEquals(LocalDate(2027, 1, 5), state.courseSheet?.start)
        state.changeCourseKind(CourseKind.LENGTH)
        assertEquals("30", state.courseSheet?.length)
        state.changeCourseLength("2")
        state.selectCourseUnit(PeriodUnit.MONTH)
        state.changeCourseKind(CourseKind.UNTIL)
        state.changeCourseUntil(LocalDate(2027, 2, 1), today)
        state.changeCourseKind(CourseKind.LENGTH)
        assertEquals("2", state.courseSheet?.length)
        assertEquals(PeriodUnit.MONTH, state.courseSheet?.unit)
        assertEquals(LocalDate(2027, 1, 5), state.courseSheet?.start)
        state.closeCourseSheet()

        // Start beyond a year ahead is ignored.
        val startBefore = state.editor?.start
        state.changeEditorStart(LocalDate(2028, 1, 1), today)
        assertEquals(startBefore, state.editor?.start)
        state.changeEditorStart(LocalDate(2025, 12, 24), today)
        assertEquals(LocalDate(2025, 12, 24), state.editor?.start)

        // A start after a chosen "until" date moves the date to the start.
        val moved = stateWithEditor()
        moved.openCourseSheet()
        moved.changeCourseKind(CourseKind.UNTIL)
        moved.changeCourseUntil(LocalDate(2027, 2, 1), today)
        moved.finishCourseSheet()
        assertEquals(CourseEnd.Until(LocalDate(2027, 2, 1)), moved.editor?.end)
        moved.changeEditorStart(LocalDate(2027, 3, 1), today)
        assertEquals(CourseEnd.Until(LocalDate(2027, 3, 1)), moved.editor?.end)

        // An end date before the start is ignored.
        state.openCourseSheet()
        state.changeCourseKind(CourseKind.UNTIL)
        val untilBefore = state.courseSheet?.until
        state.changeCourseUntil(LocalDate(2025, 12, 1), today)
        assertEquals(untilBefore, state.courseSheet?.until)

        state.changeCourseKind(CourseKind.LENGTH)
        state.finishCourseSheet()
        assertNull(state.courseSheet)
        assertEquals(LocalDate(2025, 12, 24), state.editor?.start)
        assertEquals(CourseEnd.Length(2, PeriodUnit.MONTH), state.editor?.end)
        assertEquals("2 месяца", courseText(state.editor!!.end, today, "ru"))

        // A wrong number cannot be applied.
        state.openCourseSheet()
        state.changeCourseKind(CourseKind.LENGTH)
        state.changeCourseLength("")
        assertNull(courseEndFromSheet(state.courseSheet!!))
        state.finishCourseSheet()
        assertNotNull(state.courseSheet)
        assertEquals(CourseEnd.Length(2, PeriodUnit.MONTH), state.editor?.end)
    }

    @Test
    fun sheetsSurviveSaveAndRestore() {
        val state = stateWithEditor()
        state.openRepeatSheet()
        state.changeRepeatKind(RepeatKind.WEEKDAYS)
        state.toggleRepeatWeekday(DayOfWeek.MONDAY)
        state.toggleRepeatWeekday(DayOfWeek.SUNDAY)
        state.changeRepeatKind(RepeatKind.EVERY_DAYS)
        state.changeRepeatEveryDays("9")
        state.changeRepeatKind(RepeatKind.BREAKS)
        state.changeRepeatBreakOn("4")
        state.changeRepeatBreakOff("6")
        state.selectRepeatBreakUnit(PeriodUnit.MONTH)
        state.changeRepeatKind(RepeatKind.WEEKDAYS)
        val saved = with(IntakeState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(IntakeState.Saver.restore(assertNotNull(saved)))
        assertEquals(IntakePage.EDITOR, restored.page)
        val sheet = assertNotNull(restored.repeatSheet)
        assertEquals(RepeatKind.WEEKDAYS, sheet.kind)
        assertEquals(
            setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY, DayOfWeek.SUNDAY),
            sheet.weekdays,
        )
        assertEquals("9", sheet.everyDays)
        assertEquals("4", sheet.breakOn)
        assertEquals("6", sheet.breakOff)
        assertEquals(PeriodUnit.MONTH, sheet.breakUnit)
        // A saved state without the sheet values opens with closed sheets.
        val old = assertNotNull(
            IntakeState.Saver.restore(
                state.saveValues().filterKeys { it != "repeatSheet" && it != "courseSheet" },
            ),
        )
        assertNull(old.repeatSheet)
        assertNull(old.courseSheet)

        restored.closeRepeatSheet()
        restored.openCourseSheet()
        restored.changeCourseKind(CourseKind.LENGTH)
        restored.changeCourseLength("3")
        restored.selectCourseUnit(PeriodUnit.WEEK)
        restored.changeCourseKind(CourseKind.UNTIL)
        restored.changeCourseUntil(LocalDate(2027, 3, 4), today)
        restored.openCourseCalendar(CourseCalendar.UNTIL)
        val savedCourse = with(IntakeState.Saver) {
            with(SaverScope { true }) { save(restored) }
        }
        val restoredCourse = assertNotNull(
            IntakeState.Saver.restore(assertNotNull(savedCourse)),
        )
        val course = assertNotNull(restoredCourse.courseSheet)
        assertEquals(CourseKind.UNTIL, course.kind)
        assertEquals("3", course.length)
        assertEquals(PeriodUnit.WEEK, course.unit)
        assertEquals(LocalDate(2027, 3, 4), course.until)
        assertEquals(CourseCalendar.UNTIL, course.calendar)
        assertEquals(today, course.start)

        // A corrupt sheet value restores as closed.
        val values = HashMap(restoredCourse.saveValues())
        values["courseSheet"] = arrayListOf<Any>("NOPE")
        val fallback = assertNotNull(IntakeState.Saver.restore(values))
        assertNull(fallback.courseSheet)
    }
}
