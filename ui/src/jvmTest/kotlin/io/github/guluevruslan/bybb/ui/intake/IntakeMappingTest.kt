package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import kotlinx.datetime.LocalDate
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
        meal: MealRelation = MealRelation.ANY,
        plans: List<IntakePlan> = listOf(plan()),
        finishedOn: LocalDate? = null,
    ) = IntakeItem(
        id = id,
        name = name,
        kind = IntakeKind.SUPPLEMENT,
        unit = unit,
        meal = meal,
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
    fun pillOfPackAndEmptyPill() {
        val pack = IntakeRepeat.Pack(21, 7, 0)
        val active = item(
            id = "p1",
            name = "Таблетки",
            unit = DoseUnit.TABLET,
            plans = listOf(plan(start = LocalDate(2026, 12, 13), repeat = pack)),
        )
        val view = intakeDayView(listOf(active), emptyList(), today, today, "ru")
        assertEquals("Таблетка 12 из 28", view.groups.single().rows.single().subtitle)

        val emptyItem = item(
            id = "p2",
            name = "Таблетки",
            unit = DoseUnit.TABLET,
            plans = listOf(plan(start = LocalDate(2026, 12, 1), repeat = pack)),
        )
        val emptyView = intakeDayView(listOf(emptyItem), emptyList(), today, today, "ru")
        assertEquals("Таблетка 24 из 28, пустая", emptyView.groups.single().rows.single().subtitle)

        val english = intakeDayView(listOf(active), emptyList(), today, today, "en")
        assertEquals("Pill 12 of 28", english.groups.single().rows.single().subtitle)
        val englishEmpty = intakeDayView(listOf(emptyItem), emptyList(), today, today, "en")
        assertEquals("Pill 24 of 28, empty", englishEmpty.groups.single().rows.single().subtitle)
    }

    @Test
    fun marksAndFoodRelation() {
        val taken = item(
            id = "taken",
            name = "Железо",
            meal = MealRelation.BEFORE,
            plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 1000)))),
        )
        val records = listOf(
            IntakeRecord("taken", today, LocalTime(8, 0), IntakeStatus.TAKEN, 1000, LocalTime(8, 12)),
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
            item(id = "off", plans = listOf(plan(from = LocalDate(2026, 12, 26), start = LocalDate(2026, 12, 26), end = CourseEnd.Until(LocalDate(2026, 12, 26))))),
        )
        val earliestView = intakeDayView(earliest, emptyList(), todayWithNext, todayWithNext, "ru")
        assertEquals("Следующий приём 28 декабря", earliestView.emptyDay?.nextText)
    }

    @Test
    fun previousLimitsAndEmptyList() {
        val earliest = LocalDate(2026, 12, 20)
        val one = item(plans = listOf(plan(from = earliest)))
        val atEarliest = intakeDayView(listOf(one), emptyList(), earliest, today, "ru")
        assertFalse(atEarliest.canPrevious)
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
        assertFalse(onToday.canNext)

        val two = listOf(
            item(id = "a", plans = listOf(plan(from = LocalDate(2026, 12, 15)))),
            item(id = "b", plans = listOf(plan(from = LocalDate(2026, 12, 10)))),
        )
        val multi = intakeDayView(two, emptyList(), LocalDate(2026, 12, 10), today, "ru")
        assertFalse(multi.canPrevious)
        val multiNext = intakeDayView(two, emptyList(), LocalDate(2026, 12, 11), today, "ru")
        assertTrue(multiNext.canPrevious)

        val empty = intakeDayView(emptyList(), emptyList(), today, today, "ru")
        assertTrue(empty.isEmptyList)
        assertFalse(empty.canPrevious)
        assertNull(empty.summary)
        assertNull(empty.emptyDay)
        assertTrue(empty.groups.isEmpty())
        assertEquals("Сегодня", empty.title)
    }

    @Test
    fun summaryBarsAndShare() {
        val items = (1..13).map { index -> item(id = "i$index", name = "Приём $index") }
        val records = (1..5).map { index ->
            IntakeRecord("i$index", today, LocalTime(8, 0), IntakeStatus.TAKEN, 1000, LocalTime(8, 5))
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
    fun sheetViewShowsDoseOrPillAndValidity() {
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
        assertTrue(view.showDose)
        assertTrue(view.amountValid)
        assertEquals("10:15", view.timeText)
        assertTrue(view.showTime)
        assertFalse(view.hasMark)
        assertEquals(1000, view.skipAmountMilli)

        val invalid = assertNotNull(
            intakeSheetView(draft.copy(amount = "0"), listOf(tablet), emptyList(), today, "ru"),
        )
        assertFalse(invalid.amountValid)

        val pack = item(
            id = "p1",
            name = "Таблетки",
            unit = DoseUnit.TABLET,
            plans = listOf(plan(start = LocalDate(2026, 12, 13), repeat = IntakeRepeat.Pack(21, 7, 0))),
        )
        val pillDraft = IntakeSheetDraft(
            itemId = "p1",
            day = today,
            time = LocalTime(8, 0),
            amount = "",
            takenAt = LocalTime(8, 0),
        )
        val pillView = assertNotNull(intakeSheetView(pillDraft, listOf(pack), emptyList(), today, "ru"))
        assertFalse(pillView.showDose)
        assertTrue(pillView.amountValid)
        assertNotNull(pillView.pill)
        assertEquals(28, pillView.pill?.total)

        val marked = listOf(
            IntakeRecord("i1", today, LocalTime(8, 0), IntakeStatus.TAKEN, 1000, LocalTime(8, 12)),
        )
        val markedView = assertNotNull(
            intakeSheetView(draft, listOf(tablet), marked, today, "ru"),
        )
        assertTrue(markedView.hasMark)
    }
}
