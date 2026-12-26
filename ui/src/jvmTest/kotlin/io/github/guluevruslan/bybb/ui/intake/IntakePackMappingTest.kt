package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.packStart
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntakePackMappingTest {
    private val today = LocalDate(2026, 12, 24)

    private fun item(
        pack: IntakeRepeat.Pack,
        start: LocalDate,
        from: LocalDate = start,
        plans: List<IntakePlan> = emptyList(),
        time: LocalTime = LocalTime(21, 0),
    ): IntakeItem {
        val plan = IntakePlan(
            from = from,
            start = start,
            repeat = pack,
            end = CourseEnd.Never,
            times = listOf(IntakeTime(time, 1000)),
        )
        return IntakeItem(
            id = "p1",
            name = "Противозачаточные",
            kind = IntakeKind.CONTRACEPTIVE,
            unit = DoseUnit.TABLET,
            meal = MealRelation.ANY,
            plans = plans.ifEmpty { listOf(plan) },
        )
    }

    private fun record(day: LocalDate, status: IntakeStatus, takenAt: LocalTime? = null) =
        IntakeRecord(
            itemId = "p1",
            day = day,
            time = LocalTime(21, 0),
            status = status,
            amountMilli = 1000,
            takenAt = takenAt,
        )

    @Test
    fun firstDayOfEveryScheme() {
        val schemes = listOf(
            IntakeRepeat.Pack.P21_7_OFF to 21,
            IntakeRepeat.Pack.P21_7_EMPTY to 28,
            IntakeRepeat.Pack.P24_4_EMPTY to 28,
            IntakeRepeat.Pack.P28 to 28,
        )
        for ((pack, total) in schemes) {
            val view = intakePackView(item(pack, today), emptyList(), emptyList(), today, "ru")
            assertEquals(total, view.pills.size)
            val first = view.pills.first()
            assertEquals(1, first.number)
            assertEquals(today, first.date)
            assertTrue(first.isToday)
            assertFalse(first.future)
            assertTrue(first.enabled)
            assertEquals(PackPillTone.COMING, first.tone)
            assertEquals("Таблетка 1, 24 декабря, сегодня", first.description)
            assertEquals("Сегодня в 21:00", view.heading)
            assertEquals("Таблетка 1 из $total", view.big)
            assertTrue(view.canTake)
            assertNull(view.markedText)
        }
    }

    @Test
    fun lastDayOfEveryScheme() {
        val schemes = listOf(
            IntakeRepeat.Pack.P21_7_OFF to 21,
            IntakeRepeat.Pack.P21_7_EMPTY to 28,
            IntakeRepeat.Pack.P24_4_EMPTY to 28,
            IntakeRepeat.Pack.P28 to 28,
        )
        for ((pack, total) in schemes) {
            val start = today.minusDays(total - 1)
            val view = intakePackView(item(pack, start), emptyList(), emptyList(), today, "ru")
            val last = view.pills.last()
            assertEquals(total, last.number)
            assertEquals(today, last.date)
            assertTrue(last.isToday)
            assertTrue(last.enabled)
            assertEquals("Таблетка $total из $total", view.big)
            if (pack.empty > 0) {
                assertTrue(last.empty)
                assertEquals(PackPillTone.COMING, last.tone)
                assertEquals("пустая", last.description.substringAfterLast(", "))
            } else {
                assertFalse(last.empty)
            }
            assertEquals(today.minusDays(total - 1), view.pills.first().date)
        }
    }

    @Test
    fun emptyDayAndBreakDay() {
        val emptyPack = IntakeRepeat.Pack.P21_7_EMPTY
        val emptyItem = item(emptyPack, today.minusDays(21))
        val emptyView = intakePackView(emptyItem, emptyList(), emptyList(), today, "ru")
        assertEquals("Таблетка 22 из 28, пустая", emptyView.big)
        val emptyPill = emptyView.pills.first { it.isToday }
        assertEquals(22, emptyPill.number)
        assertTrue(emptyPill.empty)
        assertEquals(PackPillTone.COMING, emptyPill.tone)
        assertEquals("Таблетка 22, 24 декабря, пустая", emptyPill.description)
        assertTrue(emptyView.canTake)

        val breakPack = IntakeRepeat.Pack.P21_7_OFF
        val breakItem = item(breakPack, today.minusDays(23))
        val breakView = intakePackView(breakItem, emptyList(), emptyList(), today, "ru")
        assertEquals("Перерыв, день 3 из 7", breakView.big)
        assertEquals(21, breakView.pills.size)
        assertFalse(breakView.canTake)
        assertEquals(PackPillTone.MISSED, breakView.pills.last().tone)
        assertEquals("Таблетка 21, 21 декабря, не отмечена", breakView.pills.last().description)
        assertTrue(breakView.pills.last().enabled)

        val afterBreak = item(breakPack, today.minusDays(27))
        val afterView = intakePackView(afterBreak, emptyList(), emptyList(), today, "ru")
        assertEquals("Перерыв, день 7 из 7", afterView.big)
        val english = intakePackView(breakItem, emptyList(), emptyList(), today, "en")
        assertEquals("Break, day 3 of 7", english.big)
        assertEquals("Today at 21:00", english.heading)
        assertEquals("Pill 22 of 28, empty", intakePackView(
            emptyItem,
            emptyList(),
            emptyList(),
            today,
            "en",
        ).big)
    }

    @Test
    fun joinedInTheMiddleShowsPlainPillsBeforeFirstUse() {
        val pack = IntakeRepeat.Pack.P21_7_EMPTY
        val start = packStart(today, 12)
        val joined = item(pack, start = start, from = today)
        val view = intakePackView(joined, emptyList(), emptyList(), today, "ru")
        val todayPill = view.pills.first { it.isToday }
        assertEquals(12, todayPill.number)
        assertEquals(today, todayPill.date)
        assertEquals(PackPillTone.COMING, todayPill.tone)
        assertTrue(todayPill.enabled)
        assertEquals("Таблетка 12 из 28", view.big)
        for (number in 1..11) {
            val pill = view.pills[number - 1]
            assertEquals(PackPillTone.PLAIN, pill.tone)
            assertFalse(pill.enabled)
            assertEquals("Таблетка $number, ${formatLongDate(pill.date, "ru")}", pill.description)
        }
        assertTrue(view.unmarked.isEmpty())
    }

    @Test
    fun marksAndUnmarkedRowsAfterEarlierNewPack() {
        val pack = IntakeRepeat.Pack.P28
        val first = IntakePlan(
            from = LocalDate(2026, 11, 1),
            start = LocalDate(2026, 11, 1),
            repeat = pack,
            end = CourseEnd.Never,
            times = listOf(IntakeTime(LocalTime(21, 0), 1000)),
        )
        val second = IntakePlan(
            from = LocalDate(2026, 12, 20),
            start = LocalDate(2026, 12, 20),
            repeat = pack,
            end = CourseEnd.Never,
            times = listOf(IntakeTime(LocalTime(21, 0), 1000)),
        )
        val item = item(
            pack = pack,
            start = LocalDate(2026, 12, 20),
            plans = listOf(first, second),
        )
        val records = listOf(
            record(LocalDate(2026, 12, 21), IntakeStatus.TAKEN, LocalTime(21, 4)),
            record(LocalDate(2026, 12, 23), IntakeStatus.SKIPPED),
        )
        val view = intakePackView(item, records, emptyList(), today, "ru")
        assertEquals("Таблетка 5 из 28", view.big)
        assertEquals(LocalDate(2026, 12, 20), view.pills.first().date)
        assertEquals(PackPillTone.TAKEN, view.pills[1].tone)
        assertEquals("Таблетка 2, 21 декабря, принята", view.pills[1].description)
        assertEquals(PackPillTone.MISSED, view.pills[2].tone)
        assertEquals("Таблетка 3, 22 декабря, не отмечена", view.pills[2].description)
        assertEquals(PackPillTone.MISSED, view.pills[3].tone)
        assertEquals("Таблетка 4, 23 декабря, пропущена", view.pills[3].description)
        assertEquals(PackPillTone.COMING, view.pills[4].tone)
        assertTrue(view.pills[4].isToday)
        assertEquals(1, view.unmarked.size)
        val row = view.unmarked.single()
        assertEquals(3, row.pillNumber)
        assertEquals(LocalDate(2026, 12, 22), row.day)
        assertEquals("Таблетка 3 не отмечена", row.title)
        assertEquals("22 декабря", row.subtitle)
        assertEquals("Уточнить", row.action)
        assertEquals("17 января 2027", view.nextPackText)
        assertEquals("Следующая пачка", view.nextTitle)
        assertEquals("Начать новую пачку раньше", view.startEarlierText)
    }

    @Test
    fun unmarkedRowsAreNewestFirstAndAtMostThree() {
        val item = item(IntakeRepeat.Pack.P28, LocalDate(2026, 12, 1))
        val view = intakePackView(item, emptyList(), emptyList(), today, "ru")
        assertEquals(listOf(23, 22, 21), view.unmarked.map { it.pillNumber })
        assertEquals("Таблетка 23 не отмечена", view.unmarked.first().title)
        assertEquals("23 декабря", view.unmarked.first().subtitle)
        val english = intakePackView(item, emptyList(), emptyList(), today, "en")
        assertEquals("Pill 23 is not marked", english.unmarked.first().title)
        assertEquals("December 23", english.unmarked.first().subtitle)
        assertEquals("Check", english.unmarked.first().action)
    }

    @Test
    fun markedTodayAndUnmark() {
        val item = item(IntakeRepeat.Pack.P28, LocalDate(2026, 12, 1))
        val records = listOf(
            record(today, IntakeStatus.TAKEN, LocalTime(21, 4)),
        )
        val view = intakePackView(item, records, emptyList(), today, "ru")
        assertEquals("Принято в 21:04", view.markedText)
        assertTrue(view.showUnmark)
        assertFalse(view.canTake)
        assertEquals(PackPillTone.TAKEN, view.pills[23].tone)
        assertEquals("Таблетка 24, 24 декабря, принята", view.pills[23].description)

        val english = intakePackView(item, records, emptyList(), today, "en")
        assertEquals("Taken at 21:04", english.markedText)
    }

    @Test
    fun ownSchemeLimitsAndCanSave() {
        assertNotNull(packSchemeRepeat(PackScheme.OWN, "1", "0", "0"))
        assertNotNull(packSchemeRepeat(PackScheme.OWN, "120", "28", "28"))
        assertNull(packSchemeRepeat(PackScheme.OWN, "0", "0", "0"))
        assertNull(packSchemeRepeat(PackScheme.OWN, "121", "0", "0"))
        assertNull(packSchemeRepeat(PackScheme.OWN, "21", "29", "0"))
        assertNull(packSchemeRepeat(PackScheme.OWN, "21", "0", "29"))
        assertNull(packSchemeRepeat(PackScheme.OWN, "", "0", "0"))
        assertEquals(1..120, PACK_ACTIVE_RANGE)
        assertEquals(0..28, PACK_EMPTY_RANGE)
        assertEquals(0..28, PACK_OFF_RANGE)

        val plain = newContraceptiveDraft("Противозачаточные", today)
        assertNull(plain.packScheme)
        assertFalse(plain.packCanSave)
        assertFalse(plain.changed)
        assertEquals("21:00", formatIntakeTime(plain.times.single().time))
        assertEquals("1", plain.times.single().amount)

        val preset = plain.copy(packScheme = PackScheme.P21_7_EMPTY)
        assertTrue(preset.packCanSave)
        val ownBad = plain.copy(packScheme = PackScheme.OWN, packActive = "0")
        assertFalse(ownBad.packCanSave)
        val own = plain.copy(packScheme = PackScheme.OWN, packActive = "24", packEmpty = "4")
        assertTrue(own.packCanSave)
        assertEquals(IntakeRepeat.Pack(24, 4, 0), packRepeatOf(own))
        val alreadyBad = preset.copy(packMode = PackMode.ALREADY, packPill = "29")
        assertFalse(alreadyBad.packCanSave)
        val already = preset.copy(packMode = PackMode.ALREADY, packPill = "28")
        assertTrue(already.packCanSave)
        assertEquals(1..28, packPillRange(preset))
    }

    @Test
    fun draftsFromItemAndToItem() {
        val pack = IntakeRepeat.Pack.P21_7_EMPTY
        val stored = item(pack, LocalDate(2026, 12, 10), from = LocalDate(2026, 12, 10))
        val draft = contraceptiveDraftFromItem(stored, today, "ru")
        assertEquals(PackScheme.P21_7_EMPTY, draft.packScheme)
        assertEquals(PackMode.ALREADY, draft.packMode)
        assertEquals("15", draft.packPill)
        assertTrue(draft.packCanSave)

        val unchanged = toContraceptiveItem(draft, stored, today, "ru")
        assertNotNull(unchanged)
        assertEquals(stored, unchanged)

        val timeOnly = draft.copy(
            times = listOf(DraftTime(1, LocalTime(20, 0), "1")),
        )
        val saved = assertNotNull(toContraceptiveItem(timeOnly, stored, today, "ru"))
        assertEquals(2, saved.plans.size)
        assertEquals(stored.plans[0], saved.plans[0])
        val plan = saved.plans.last()
        assertEquals(today, plan.from)
        assertEquals(stored.plans.last().start, plan.start)
        assertEquals(LocalTime(20, 0), plan.times.single().time)

        val changedPill = draft.copy(packPill = "5")
        val changed = assertNotNull(toContraceptiveItem(changedPill, stored, today, "ru"))
        val newPlan = changed.plans.last()
        assertEquals(today, newPlan.from)
        assertEquals(packStart(today, 5), newPlan.start)
        assertEquals(stored.plans.last(), changed.plans.first())
    }

    private fun LocalDate.minusDays(days: Int): LocalDate =
        LocalDate.fromEpochDays(toEpochDays() - days)
}
