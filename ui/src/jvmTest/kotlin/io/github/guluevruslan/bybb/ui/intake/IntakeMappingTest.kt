package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.ui.food.FIRST_FOOD_DAY
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntakeMappingTest {
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)
    private val tomorrow = LocalDate(2026, 12, 25)

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        times: List<IntakeTime> = listOf(IntakeTime(LocalTime(8, 0), 1000)),
    ) = IntakePlan(from = from, start = start, repeat = repeat, end = end, times = times)

    private fun item(
        id: String = "i1",
        name: String = "Железо",
        unit: DoseUnit = DoseUnit.TABLET,
        plans: List<IntakePlan> = listOf(plan()),
        finishedOn: LocalDate? = null,
    ) = IntakeItem(
        id = id,
        name = name,
        unit = unit,
        plans = plans,
        finishedOn = finishedOn,
    )

    @Test
    fun everyUnitAndFormInRussianAndEnglish() {
        val cases = listOf(
            Triple(DoseUnit.CAPSULE, 1000, "1\u00A0капсула"),
            Triple(DoseUnit.CAPSULE, 2000, "2\u00A0капсулы"),
            Triple(DoseUnit.CAPSULE, 5000, "5\u00A0капсул"),
            Triple(DoseUnit.CAPSULE, 500, "0,5\u00A0капсулы"),
            Triple(DoseUnit.TABLET, 1000, "1\u00A0таблетка"),
            Triple(DoseUnit.TABLET, 2000, "2\u00A0таблетки"),
            Triple(DoseUnit.TABLET, 5000, "5\u00A0таблеток"),
            Triple(DoseUnit.TABLET, 500, "0,5\u00A0таблетки"),
            Triple(DoseUnit.ML, 5000, "5\u00A0мл"),
            Triple(DoseUnit.G, 3000, "3\u00A0г"),
            Triple(DoseUnit.DROP, 1000, "1\u00A0капля"),
            Triple(DoseUnit.DROP, 2000, "2\u00A0капли"),
            Triple(DoseUnit.DROP, 10000, "10\u00A0капель"),
            Triple(DoseUnit.DROP, 500, "0,5\u00A0капли"),
            Triple(DoseUnit.MG, 200000, "200\u00A0мг"),
            Triple(DoseUnit.IU, 400000, "400\u00A0МЕ"),
        )
        for ((unit, amount, expected) in cases) {
            assertEquals(expected, doseText(unit, amount, "ru"), "$unit $amount ru")
        }
        val english = listOf(
            Triple(DoseUnit.CAPSULE, 1000, "1\u00A0capsule"),
            Triple(DoseUnit.CAPSULE, 2000, "2\u00A0capsules"),
            Triple(DoseUnit.CAPSULE, 500, "0.5\u00A0capsule"),
            Triple(DoseUnit.TABLET, 1000, "1\u00A0tablet"),
            Triple(DoseUnit.TABLET, 2000, "2\u00A0tablets"),
            Triple(DoseUnit.TABLET, 500, "0.5\u00A0tablet"),
            Triple(DoseUnit.ML, 5000, "5\u00A0ml"),
            Triple(DoseUnit.G, 3000, "3\u00A0g"),
            Triple(DoseUnit.DROP, 10000, "10\u00A0drops"),
            Triple(DoseUnit.MG, 200000, "200\u00A0mg"),
            Triple(DoseUnit.IU, 400000, "400\u00A0IU"),
        )
        for ((unit, amount, expected) in english) {
            assertEquals(expected, doseText(unit, amount, "en"), "$unit $amount en")
        }
    }

    @Test
    fun amountParsingCleaningAndSteps() {
        assertEquals(1000, parseIntakeAmount("1"))
        assertEquals(1500, parseIntakeAmount("1,5"))
        assertEquals(1500, parseIntakeAmount("1.5"))
        assertEquals(500, parseIntakeAmount("0,5"))
        assertEquals(1234, parseIntakeAmount("1,234"))
        assertEquals(100_000_000, parseIntakeAmount("100000"))
        assertNull(parseIntakeAmount(""))
        assertNull(parseIntakeAmount("0"))
        assertNull(parseIntakeAmount("abc"))
        assertNull(parseIntakeAmount("100001"))
        assertNull(parseIntakeAmount("1,2345"))
        assertEquals("1,234", cleanIntakeAmountInput("a1,bc23 45"))
        assertEquals("1,5", formatIntakeAmount(1500, "ru"))
        assertEquals("1.5", formatIntakeAmount(1500, "en"))

        assertEquals("1,5", stepIntakeAmount("1", DoseUnit.TABLET, 1, "ru"))
        assertEquals("0,5", stepIntakeAmount("1", DoseUnit.TABLET, -1, "ru"))
        assertEquals("0,5", stepIntakeAmount("0,5", DoseUnit.TABLET, -1, "ru"))
        assertEquals("0,2", stepIntakeAmount("0,2", DoseUnit.TABLET, -1, "ru"))
        assertEquals("2,5", stepIntakeAmount("1,5", DoseUnit.DROP, 1, "ru"))
        assertEquals("0,5", stepIntakeAmount("0,5", DoseUnit.DROP, -1, "ru"))
        assertEquals("50", stepIntakeAmount("0", DoseUnit.MG, 1, "ru"))
        assertEquals("100", stepIntakeAmount("", DoseUnit.IU, 1, "ru"))
        assertEquals("1", stepIntakeAmount("", DoseUnit.DROP, 1, "ru"))
        assertEquals("0,5", stepIntakeAmount("", DoseUnit.G, 1, "ru"))
        assertEquals("0,5", stepIntakeAmount("", DoseUnit.ML, 1, "ru"))
    }

    @Test
    fun marksAndFoodRelation() {
        val taken = item(
            id = "taken",
            name = "Железо",
            plans = listOf(
                plan(times = listOf(IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE))),
            ),
        )
        val records = listOf(
            IntakeRecord(
                "taken",
                today,
                LocalTime(8, 0),
                IntakeStatus.TAKEN,
                1000,
                LocalDateTime(today, LocalTime(8, 12)),
            ),
        )
        val view = intakeDayView(listOf(taken), records, today, today, "ru")
        val row = view.groups.single().rows.single()
        assertEquals(IntakeMark.TAKEN, row.mark)
        assertEquals("1\u00A0таблетка. Принято в 08:12", row.subtitle)
        assertEquals("Снять отметку: Железо", row.markDescription)

        val takenNoTime = listOf(
            IntakeRecord("taken", today, LocalTime(8, 0), IntakeStatus.TAKEN, 1000, null),
        )
        val noTimeView = intakeDayView(listOf(taken), takenNoTime, today, today, "ru")
        assertEquals("1\u00A0таблетка. Принято", noTimeView.groups.single().rows.single().subtitle)

        val skippedView = intakeDayView(
            listOf(taken),
            listOf(IntakeRecord("taken", today, LocalTime(8, 0), IntakeStatus.SKIPPED, 1000)),
            today,
            today,
            "ru",
        )
        assertEquals("1\u00A0таблетка. Пропущено", skippedView.groups.single().rows.single().subtitle)

        val unmarkedView = intakeDayView(listOf(taken), emptyList(), yesterday, today, "ru")
        assertEquals(
            "1\u00A0таблетка, до еды. Не отмечено",
            unmarkedView.groups.single().rows.single().subtitle,
        )
        val unmarkedRow = unmarkedView.groups.single().rows.single()
        assertEquals("Отметить: Железо", unmarkedRow.markDescription)

        val waitingView = intakeDayView(listOf(taken), emptyList(), today, today, "ru")
        assertEquals("1\u00A0таблетка, до еды", waitingView.groups.single().rows.single().subtitle)

        val english = intakeDayView(listOf(taken), records, today, today, "en")
        val englishRow = english.groups.single().rows.single()
        assertEquals("1\u00A0tablet. Taken at 08:12", englishRow.subtitle)
        assertEquals("Remove mark: Железо", englishRow.markDescription)

        val englishSkipped = intakeDayView(
            listOf(taken),
            listOf(IntakeRecord("taken", today, LocalTime(8, 0), IntakeStatus.SKIPPED, 1000)),
            today,
            today,
            "en",
        )
        assertEquals("1\u00A0tablet. Skipped", englishSkipped.groups.single().rows.single().subtitle)

        val englishUnmarked = intakeDayView(listOf(taken), emptyList(), yesterday, today, "en")
        assertEquals(
            "1\u00A0tablet, before food. Not marked",
            englishUnmarked.groups.single().rows.single().subtitle,
        )
        assertEquals("Mark: Железо", englishUnmarked.groups.single().rows.single().markDescription)
    }

    @Test
    fun dayPageShowsRelationOfEachTimesOwnLine() {
        val two = item(
            id = "two",
            name = "Железо",
            plans = listOf(
                plan(
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE),
                        IntakeTime(LocalTime(14, 0), 1000, MealRelation.AFTER),
                    ),
                ),
            ),
        )
        val view = intakeDayView(listOf(two), emptyList(), today, today, "ru")
        assertEquals(
            listOf("1\u00A0таблетка, до еды", "1\u00A0таблетка, после еды"),
            view.groups.flatMap { it.rows }.map { it.subtitle },
        )
        val english = intakeDayView(listOf(two), emptyList(), today, today, "en")
        assertEquals(
            listOf("1\u00A0tablet, before food", "1\u00A0tablet, after food"),
            english.groups.flatMap { it.rows }.map { it.subtitle },
        )

        // An extra record without a planned time has no relation.
        val extra = listOf(
            IntakeRecord("two", today, LocalTime(12, 0), IntakeStatus.TAKEN, 1000),
        )
        val withExtra = intakeDayView(listOf(two), extra, today, today, "ru")
        val extraRow = withExtra.groups.flatMap { it.rows }.first { it.time == LocalTime(12, 0) }
        assertEquals("1\u00A0таблетка. Принято", extraRow.subtitle)
    }

    @Test
    fun takenOnAnotherDayShowsTheDate() {
        val day = LocalDate(2026, 12, 27)
        val late = item(
            id = "late",
            name = "Магний",
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(23, 0), 1000)))),
        )
        val records = listOf(
            IntakeRecord(
                "late",
                day,
                LocalTime(23, 0),
                IntakeStatus.TAKEN,
                1000,
                LocalDateTime(LocalDate(2026, 12, 28), LocalTime(0, 30)),
            ),
        )
        val ruRow = intakeDayView(listOf(late), records, day, day, "ru").groups.single().rows.single()
        assertEquals("1\u00A0таблетка. Принято в 00:30, 28 декабря", ruRow.subtitle)
        val enRow = intakeDayView(listOf(late), records, day, day, "en").groups.single().rows.single()
        assertEquals("1\u00A0tablet. Taken at 00:30, December 28", enRow.subtitle)

        val sameDay = listOf(
            IntakeRecord(
                "late",
                day,
                LocalTime(23, 0),
                IntakeStatus.TAKEN,
                1000,
                LocalDateTime(day, LocalTime(23, 5)),
            ),
        )
        val sameRow = intakeDayView(listOf(late), sameDay, day, day, "ru").groups.single().rows.single()
        assertEquals("1\u00A0таблетка. Принято в 23:05", sameRow.subtitle)
    }

    @Test
    fun groupWithOneAndTwoOpenIntakes() {
        val a = item(id = "a", name = "Железо")
        val b = item(id = "b", name = "Магний")
        val single = intakeDayView(listOf(a), emptyList(), today, today, "ru")
        assertFalse(single.groups.single().canTakeAll)
        assertEquals("08:00", single.groups.single().heading)

        val two = intakeDayView(listOf(a, b), emptyList(), today, today, "ru")
        assertTrue(two.groups.single().canTakeAll)
        assertEquals(2, two.groups.single().rows.size)

        val oneTaken = intakeDayView(
            listOf(a, b),
            listOf(IntakeRecord("a", today, LocalTime(8, 0), IntakeStatus.TAKEN, 1000)),
            today,
            today,
            "ru",
        )
        assertFalse(oneTaken.groups.single().canTakeAll)

        val oneSkipped = intakeDayView(
            listOf(a, b),
            listOf(IntakeRecord("a", today, LocalTime(8, 0), IntakeStatus.SKIPPED, 1000)),
            today,
            today,
            "ru",
        )
        assertFalse(oneSkipped.groups.single().canTakeAll)

        val twoOpenOneSkipped = intakeDayView(
            listOf(a, b, item(id = "c", name = "Цинк")),
            listOf(IntakeRecord("c", today, LocalTime(8, 0), IntakeStatus.SKIPPED, 1000)),
            today,
            today,
            "ru",
        )
        assertTrue(twoOpenOneSkipped.groups.single().canTakeAll)
        assertEquals(3, twoOpenOneSkipped.groups.single().rows.size)
    }

    @Test
    fun dayWithoutIntakesWithAndWithoutNextDay() {
        val todayWithNext = LocalDate(2026, 12, 27)
        val nextDay = LocalDate(2026, 12, 28)
        val startingTomorrow = item(plans = listOf(plan(from = nextDay, start = nextDay)))
        val view = intakeDayView(
            listOf(startingTomorrow),
            emptyList(),
            todayWithNext,
            todayWithNext,
            "ru",
        )
        assertFalse(view.isEmptyList)
        assertNull(view.summary)
        assertEquals("Сегодня приёмов нет", view.emptyDay?.text)
        assertEquals("Следующий приём 28 декабря", view.emptyDay?.nextText)
        assertTrue(view.groups.isEmpty())

        val english = intakeDayView(
            listOf(startingTomorrow),
            emptyList(),
            todayWithNext,
            todayWithNext,
            "en",
        )
        assertEquals("No intakes today", english.emptyDay?.text)
        assertEquals("Next intake: December 28", english.emptyDay?.nextText)

        val past = LocalDate(2026, 12, 26)
        val pastView = intakeDayView(listOf(startingTomorrow), emptyList(), past, todayWithNext, "ru")
        assertEquals("В этот день приёмов нет", pastView.emptyDay?.text)
        assertNull(pastView.emptyDay?.nextText)
        val englishPast = intakeDayView(
            listOf(startingTomorrow),
            emptyList(),
            past,
            todayWithNext,
            "en",
        )
        assertEquals("There are no intakes on this day", englishPast.emptyDay?.text)
        assertNull(englishPast.emptyDay?.nextText)

        val finished = item(finishedOn = todayWithNext)
        val noNext = intakeDayView(listOf(finished), emptyList(), todayWithNext, todayWithNext, "ru")
        assertEquals("Сегодня приёмов нет", noNext.emptyDay?.text)
        assertNull(noNext.emptyDay?.nextText)

        val earliest = listOf(
            item(id = "late", plans = listOf(plan(from = LocalDate(2026, 12, 30), start = LocalDate(2026, 12, 30)))),
            item(id = "soon", plans = listOf(plan(from = LocalDate(2026, 12, 28), start = LocalDate(2026, 12, 28)))),
            item(
                id = "off",
                plans = listOf(
                    plan(
                        from = LocalDate(2026, 12, 26),
                        start = LocalDate(2026, 12, 26),
                        end = CourseEnd.Until(LocalDate(2026, 12, 26)),
                    ),
                ),
            ),
        )
        val earliestView = intakeDayView(earliest, emptyList(), todayWithNext, todayWithNext, "ru")
        assertEquals("Следующий приём 28 декабря", earliestView.emptyDay?.nextText)
    }

    @Test
    fun futureDayShowsPlannedIntakesReadOnly() {
        val threeTimes = item(
            plans = listOf(
                plan(
                    times = listOf(
                        IntakeTime(LocalTime(8, 0), 1000),
                        IntakeTime(LocalTime(13, 0), 2000),
                        IntakeTime(LocalTime(20, 0), 1000),
                    ),
                ),
            ),
        )
        val view = intakeDayView(listOf(threeTimes), emptyList(), tomorrow, today, "ru")
        assertTrue(view.future)
        assertTrue(view.showBackToToday)
        assertEquals("По плану: 3 приёма", view.plannedText)
        assertNull(view.summary)
        assertNull(view.emptyDay)
        assertEquals(listOf("08:00", "13:00", "20:00"), view.groups.map { it.heading })
        assertTrue(view.groups.none { it.canTakeAll })
        assertEquals("1", view.groups.first().rows.single().amountText)
        assertTrue(view.groups.all { group -> group.rows.all { it.mark == IntakeMark.WAITING } })

        val english = intakeDayView(listOf(threeTimes), emptyList(), tomorrow, today, "en")
        assertEquals("Planned: 3 intakes", english.plannedText)
        assertEquals("Сегодня", intakeDayView(listOf(threeTimes), emptyList(), today, today, "ru").title)
        assertFalse(intakeDayView(listOf(threeTimes), emptyList(), today, today, "ru").showBackToToday)

        val limited = item(
            plans = listOf(
                plan(
                    start = LocalDate(2026, 12, 1),
                    end = CourseEnd.Until(LocalDate(2026, 12, 23)),
                ),
            ),
        )
        val emptyFuture = intakeDayView(listOf(limited), emptyList(), tomorrow, today, "ru")
        assertTrue(emptyFuture.future)
        assertNull(emptyFuture.plannedText)
        assertEquals("В этот день приёмов нет", emptyFuture.emptyDay?.text)
        assertTrue(emptyFuture.showBackToToday)
    }

    @Test
    fun previousLimitsAndEmptyList() {
        val earliest = LocalDate(2026, 12, 20)
        val one = item(plans = listOf(plan(from = earliest)))
        val atEarliest = intakeDayView(listOf(one), emptyList(), earliest, today, "ru")
        assertTrue(atEarliest.canPrevious)
        assertTrue(atEarliest.canNext)
        val afterEarliest = intakeDayView(
            listOf(one),
            emptyList(),
            LocalDate(2026, 12, 21),
            today,
            "ru",
        )
        assertTrue(afterEarliest.canPrevious)
        assertTrue(afterEarliest.canNext)
        val onToday = intakeDayView(listOf(one), emptyList(), today, today, "ru")
        assertTrue(onToday.canPrevious)
        assertTrue(onToday.canNext)

        val firstDay = intakeDayView(listOf(one), emptyList(), FIRST_FOOD_DAY, today, "ru")
        assertFalse(firstDay.canPrevious)
        val limit = intakeFutureDayLimit(today)
        assertEquals(LocalDate(2027, 12, 24), limit)
        val atLimit = intakeDayView(listOf(one), emptyList(), limit, today, "ru")
        assertTrue(atLimit.canPrevious)
        assertFalse(atLimit.canNext)
        assertTrue(atLimit.future)
        assertTrue(atLimit.showBackToToday)

        val two = listOf(
            item(id = "a", plans = listOf(plan(from = LocalDate(2026, 12, 15)))),
            item(id = "b", plans = listOf(plan(from = LocalDate(2026, 12, 10)))),
        )
        val multi = intakeDayView(two, emptyList(), LocalDate(2026, 12, 10), today, "ru")
        assertTrue(multi.canPrevious)
        val multiNext = intakeDayView(two, emptyList(), LocalDate(2026, 12, 11), today, "ru")
        assertTrue(multiNext.canPrevious)

        val empty = intakeDayView(emptyList(), emptyList(), today, today, "ru")
        assertTrue(empty.isEmptyList)
        assertTrue(empty.canPrevious)
        assertTrue(empty.canNext)
        assertFalse(empty.showBackToToday)
        assertNull(empty.summary)
        assertNull(empty.emptyDay)
        assertTrue(empty.groups.isEmpty())
        assertEquals("Сегодня", empty.title)
        val emptyPast = intakeDayView(emptyList(), emptyList(), LocalDate(2026, 12, 23), today, "ru")
        assertTrue(emptyPast.canPrevious)
        assertTrue(emptyPast.canNext)
        assertTrue(emptyPast.showBackToToday)
    }

    @Test
    fun summaryBarsAndShare() {
        val items = (1..13).map { index -> item(id = "i$index", name = "Приём $index") }
        val records = (1..5).map { index ->
            IntakeRecord(
                "i$index",
                today,
                LocalTime(8, 0),
                IntakeStatus.TAKEN,
                1000,
                LocalDateTime(today, LocalTime(8, 5)),
            )
        }
        val view = intakeDayView(items, records, today, today, "ru")
        val summary = assertNotNull(view.summary)
        assertEquals("Принято", summary.label)
        assertEquals("5 из 13", summary.countText)
        assertEquals(1, summary.bars.size)
        assertEquals(5f / 13f, summary.bars.single())

        val small = intakeDayView(items.take(5), records.filter { it.itemId in listOf("i1", "i2") }, today, today, "ru")
        val smallSummary = assertNotNull(small.summary)
        assertEquals("2 из 5", smallSummary.countText)
        assertEquals(listOf(1f, 1f, 0f, 0f, 0f), smallSummary.bars)
    }

    @Test
    fun sheetViewShowsDoseAndValidity() {
        val tablet = item(
            id = "i1",
            name = "Железо",
            unit = DoseUnit.TABLET,
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 1000)))),
        )
        val draft = IntakeSheetDraft(
            itemId = "i1",
            day = today,
            time = LocalTime(8, 0),
            amount = "1",
            takenAt = LocalTime(10, 15),
        )
        val view = assertNotNull(intakeSheetView(draft, listOf(tablet), emptyList(), today, "ru"))
        assertEquals("Железо", view.name)
        assertEquals("Сегодня, 08:00", view.whenText)
        assertTrue(view.amountValid)
        assertEquals("10:15", view.timeText)
        assertTrue(view.showTime)
        assertFalse(view.hasMark)
        assertEquals(1000, view.skipAmountMilli)

        val invalid = assertNotNull(
            intakeSheetView(draft.copy(amount = "0"), listOf(tablet), emptyList(), today, "ru"),
        )
        assertFalse(invalid.amountValid)

        val marked = listOf(
            IntakeRecord(
                "i1",
                today,
                LocalTime(8, 0),
                IntakeStatus.TAKEN,
                1000,
                LocalDateTime(today, LocalTime(8, 12)),
            ),
        )
        val markedView = assertNotNull(
            intakeSheetView(draft, listOf(tablet), marked, today, "ru"),
        )
        assertTrue(markedView.hasMark)

        // The mark sheet shows the relation of the line's own time.
        val withMeal = item(
            id = "i1",
            name = "Железо",
            unit = DoseUnit.TABLET,
            plans = listOf(
                plan(times = listOf(IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE))),
            ),
        )
        val mealView = assertNotNull(intakeSheetView(draft, listOf(withMeal), emptyList(), today, "ru"))
        assertEquals("Сегодня, 08:00, до еды", mealView.whenText)
        val mealEnglish = assertNotNull(intakeSheetView(draft, listOf(withMeal), emptyList(), today, "en"))
        assertEquals("Today, 08:00, before food", mealEnglish.whenText)
    }

    @Test
    fun capsulesAreWholeAndSeparatorFollowsLanguage() {
        assertEquals(1000, intakeDoseStep(DoseUnit.CAPSULE))
        assertEquals(500, intakeDoseStep(DoseUnit.TABLET))

        // A stored capsule fraction steps to a whole number, never below one.
        assertEquals("1", stepIntakeAmount("1,5", DoseUnit.CAPSULE, -1, "ru"))
        assertEquals("2", stepIntakeAmount("1,5", DoseUnit.CAPSULE, 1, "ru"))
        assertEquals("1", stepIntakeAmount("1", DoseUnit.CAPSULE, -1, "ru"))
        assertEquals("1", stepIntakeAmount("0,5", DoseUnit.CAPSULE, -1, "ru"))
        assertEquals("1,5", stepIntakeAmount("2", DoseUnit.TABLET, -1, "ru"))
        assertEquals("2,5", stepIntakeAmount("2", DoseUnit.TABLET, 1, "ru"))

        // Capsule fields take digits only and stop at the first separator; other fields
        // show the app separator.
        assertEquals("1", cleanIntakeAmountInput("1,5", "ru", digitsOnly = true))
        assertEquals("1", cleanIntakeAmountInput("1,55", "ru", digitsOnly = true))
        assertEquals("", cleanIntakeAmountInput(",5", "ru", digitsOnly = true))
        assertEquals("1,5", cleanIntakeAmountInput("1.5", "ru"))
        assertEquals("1.5", cleanIntakeAmountInput("1,5", "en"))
        assertEquals("2", roundDoseUpToWhole("1,5"))
        assertEquals("1", roundDoseUpToWhole("0,5"))
        assertEquals("2", roundDoseUpToWhole("2"))
        assertEquals("3", roundDoseUpToWhole("2,5"))
    }
}
