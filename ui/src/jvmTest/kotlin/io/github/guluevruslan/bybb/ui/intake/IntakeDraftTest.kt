package io.github.guluevruslan.bybb.ui.intake

import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeMark
import io.github.guluevruslan.bybb.core.intake.IntakePause
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.core.intake.intakeDay
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntakeDraftTest {
    private val today = LocalDate(2026, 12, 24)
    private val starter = LocalDate(2026, 12, 1)
    private val tomorrow = LocalDate(2026, 12, 25)

    private fun plan(
        from: LocalDate = starter,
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
        pauses: List<IntakePause> = emptyList(),
        finishedOn: LocalDate? = null,
    ) = IntakeItem(
        id = id,
        name = name,
        unit = unit,
        plans = plans,
        pauses = pauses,
        finishedOn = finishedOn,
    )

    @Test
    fun newDraftDefaultsAndUnits() {
        val own = newIntakeDraft("", today)
        assertNull(own.itemId)
        assertEquals(DoseUnit.CAPSULE, own.unit)
        assertEquals("", own.name)
        val time = own.times.single()
        assertEquals(LocalTime(8, 0), time.time)
        assertEquals("1", time.amount)
        assertEquals(MealRelation.ANY, time.meal)
        assertEquals(IntakeRepeat.EveryDay, own.repeat)
        assertEquals(today, own.start)
        assertEquals(CourseEnd.Never, own.end)
        assertNotNull(own.initial)
        assertFalse(own.changed)
        assertFalse(own.canSave)
        assertTrue(own.nameBlank)
        assertFalse(own.doseInvalid)

        val supplement = newIntakeDraft("Омега-3", today)
        assertEquals(DoseUnit.CAPSULE, supplement.unit)
        assertEquals("1", supplement.times.single().amount)
        assertTrue(supplement.canSave)
        assertFalse(supplement.changed)

        val doses = listOf(
            DoseUnit.CAPSULE to "1",
            DoseUnit.TABLET to "1",
            DoseUnit.MG to "100",
            DoseUnit.IU to "1000",
            DoseUnit.DROP to "10",
            DoseUnit.ML to "5",
            DoseUnit.G to "5",
        )
        for ((unit, expected) in doses) {
            val draft = newIntakeDraft("Тест", today, unit = unit)
            assertEquals(unit, draft.unit)
            assertEquals(expected, draft.times.single().amount)
        }

        val longName = "а".repeat(50)
        assertEquals(40, newIntakeDraft(longName, today).name.length)
    }

    @Test
    fun changingUnitUpdatesOnlyUneditedTimes() {
        val base = newIntakeDraft("Тест", today, unit = DoseUnit.TABLET)
        val twoTimes = assertNotNull(addDraftTime(base))
        val firstId = twoTimes.times.first().id
        val secondId = twoTimes.times.last().id
        val edited = changeDraftAmount(twoTimes, secondId, "3")
        assertTrue(edited.changed)
        val changed = changeIntakeUnit(edited, DoseUnit.MG)
        assertEquals(DoseUnit.MG, changed.unit)
        assertEquals("100", changed.times.first { it.id == firstId }.amount)
        assertEquals("3", changed.times.first { it.id == secondId }.amount)

        val editedFirst = changeDraftAmount(twoTimes, firstId, "2,5")
        val ml = changeIntakeUnit(editedFirst, DoseUnit.ML)
        assertEquals("2,5", ml.times.first { it.id == firstId }.amount)
        assertEquals("5", ml.times.first { it.id == secondId }.amount)

        // A tablet fraction rounds up when the unit becomes capsules.
        val capsules = changeIntakeUnit(editedFirst, DoseUnit.CAPSULE)
        assertEquals("3", capsules.times.first { it.id == firstId }.amount)
        assertEquals("1", capsules.times.first { it.id == secondId }.amount)

        val stored = intakeDraftFromItem(item(), today, "ru")
        assertEquals(stored, changeIntakeUnit(stored, DoseUnit.MG))
    }

    @Test
    fun draftFromStoredItemUsesPlanOfToday() {
        val past = plan(
            from = starter,
            start = starter,
            times = listOf(IntakeTime(LocalTime(8, 0), 1000)),
        )
        val current = plan(
            from = LocalDate(2026, 12, 10),
            start = LocalDate(2026, 12, 10),
            repeat = IntakeRepeat.EveryDays(3),
            end = CourseEnd.Length(30, PeriodUnit.DAY),
            times = listOf(
                IntakeTime(LocalTime(8, 0), 500, MealRelation.BEFORE),
                IntakeTime(LocalTime(20, 0), 1500, MealRelation.AFTER),
            ),
        )
        val stored = item(
            name = "Железо",
            plans = listOf(past, current),
        )
        val draft = intakeDraftFromItem(stored, today, "ru")
        assertEquals("i1", draft.itemId)
        assertEquals("Железо", draft.name)
        assertEquals(listOf(MealRelation.BEFORE, MealRelation.AFTER), draft.times.map { it.meal })
        assertEquals(IntakeRepeat.EveryDays(3), draft.repeat)
        assertEquals(LocalDate(2026, 12, 10), draft.start)
        assertEquals(CourseEnd.Length(30, PeriodUnit.DAY), draft.end)
        assertEquals(listOf("0,5", "1,5"), draft.times.map { it.amount })
        assertFalse(draft.changed)
        assertEquals(draft.copy(initial = null), draft.initial)

        val english = intakeDraftFromItem(stored, today, "en")
        assertEquals(listOf("0.5", "1.5"), english.times.map { it.amount })
    }

    @Test
    fun timesAddSortCheckDuplicatesAndRemove() {
        // Adding a time copies the relation of the last one.
        val start = newIntakeDraft("Тест", today)
        assertEquals(listOf(LocalTime(8, 0)), start.times.map { it.time })

        val second = assertNotNull(addDraftTime(start))
        assertEquals(listOf(LocalTime(8, 0), LocalTime(14, 0)), second.times.map { it.time })
        val third = assertNotNull(addDraftTime(second))
        assertEquals(
            listOf(LocalTime(8, 0), LocalTime(14, 0), LocalTime(20, 0)),
            third.times.map { it.time },
        )
        // The last time plus six hours is past midnight: the first free full hour from 08:00.
        val fourth = assertNotNull(addDraftTime(third))
        assertEquals(
            listOf(LocalTime(8, 0), LocalTime(9, 0), LocalTime(14, 0), LocalTime(20, 0)),
            fourth.times.map { it.time },
        )
        assertEquals("1", fourth.times.last().amount)

        val custom = changeDraftAmount(second, second.times.last().id, "2")
        val copied = assertNotNull(addDraftTime(custom))
        assertEquals("2", copied.times.last().amount)

        val withMinutes = changeDraftTime(start, start.times.single().id, LocalTime(8, 30))
        val plusSix = assertNotNull(addDraftTime(withMinutes))
        assertEquals(listOf(LocalTime(8, 30), LocalTime(14, 30)), plusSix.times.map { it.time })

        val evening = changeDraftTime(second, second.times.last().id, LocalTime(20, 0))
        val eveningPlus = assertNotNull(addDraftTime(evening))
        // 20:00 plus six hours is past midnight; 08:00 is taken, so the next one is 09:00.
        assertEquals(
            listOf(LocalTime(8, 0), LocalTime(9, 0), LocalTime(20, 0)),
            eveningPlus.times.map { it.time },
        )

        val duplicate = draftHasTime(second, second.times.first().id, LocalTime(14, 0))
        assertTrue(duplicate)
        assertFalse(draftHasTime(second, second.times.first().id, LocalTime(8, 0)))
        assertFalse(draftHasTime(second, second.times.last().id, LocalTime(14, 0)))
        val moved = changeDraftTime(third, third.times.first().id, LocalTime(21, 0))
        assertEquals(
            listOf(LocalTime(14, 0), LocalTime(20, 0), LocalTime(21, 0)),
            moved.times.map { it.time },
        )
        assertNull(removeDraftTime(start, start.times.single().id))
        assertNull(removeDraftTime(start, 999))
        val oneLeft = removeDraftTime(second, second.times.first().id)
        assertNotNull(oneLeft)
        assertEquals(listOf(LocalTime(14, 0)), oneLeft.times.map { it.time })

        var growing = start
        repeat(INTAKE_MAX_TIMES - 1) { growing = assertNotNull(addDraftTime(growing)) }
        assertEquals(INTAKE_MAX_TIMES, growing.times.size)
        assertEquals(INTAKE_MAX_TIMES, growing.times.map { it.time }.toSet().size)
        assertNull(addDraftTime(growing))
    }

    @Test
    fun toItemBuildsNewItemFromDraft() {
        val base = newIntakeDraft("  Аспирин  ", today)
        val saved = toItem(base, null, today)
        assertEquals("", saved.id)
        assertEquals("Аспирин", saved.name)
        assertEquals(DoseUnit.CAPSULE, saved.unit)
        assertEquals(MealRelation.ANY, saved.plans.single().times.single().meal)
        val plan = saved.plans.single()
        assertEquals(today, plan.from)
        assertEquals(today, plan.start)
        assertEquals(IntakeRepeat.EveryDay, plan.repeat)
        assertEquals(CourseEnd.Never, plan.end)
        assertEquals(listOf(IntakeTime(LocalTime(8, 0), 1000)), plan.times)

        val future = LocalDate(2026, 12, 28)
        val tablet = newIntakeDraft("  Аспирин  ", today, unit = DoseUnit.TABLET)
        val twoTimes = changeDraftAmount(
            assertNotNull(addDraftTime(tablet)),
            tablet.times.single().id,
            "1,5",
        )
        val withMeal = changeDraftMeal(twoTimes, twoTimes.times.first().id, MealRelation.BEFORE)
        val edited = withMeal.copy(
            start = future,
            repeat = IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)),
            end = CourseEnd.Until(LocalDate(2027, 1, 10)),
        )
        val withRepeat = toItem(edited, null, today)
        val custom = withRepeat.plans.single()
        assertEquals(future, custom.from)
        assertEquals(future, custom.start)
        assertEquals(IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), custom.repeat)
        assertEquals(CourseEnd.Until(LocalDate(2027, 1, 10)), custom.end)
        assertEquals(
            listOf(
                IntakeTime(LocalTime(8, 0), 1500, MealRelation.BEFORE),
                IntakeTime(LocalTime(14, 0), 1000),
            ),
            custom.times,
        )
    }

    @Test
    fun storedOnlyNameChangedKeepsPlans() {
        val first = plan(from = starter, start = starter)
        val second = plan(
            from = LocalDate(2026, 12, 10),
            start = LocalDate(2026, 12, 10),
            times = listOf(IntakeTime(LocalTime(9, 0), 2000)),
        )
        val stored = item(
            name = "Железо",
            plans = listOf(first, second),
            finishedOn = LocalDate(2027, 1, 1),
        )
        val draft = intakeDraftFromItem(stored, today, "ru").copy(
            name = "  Железо новое  ",
        )
        assertTrue(draft.changed)
        val saved = toItem(draft, stored, today)
        assertEquals("Железо новое", saved.name)
        assertEquals(stored.plans, saved.plans)
        assertEquals(stored.pauses, saved.pauses)
        assertEquals(stored.finishedOn, saved.finishedOn)
        assertEquals(stored.unit, saved.unit)
    }

    @Test
    fun addDraftTimeCopiesMealOfTheLastTime() {
        val base = newIntakeDraft("Тест", today)
        val two = assertNotNull(addDraftTime(base))
        val withMeal = changeDraftMeal(two, two.times.last().id, MealRelation.AFTER)
        val three = assertNotNull(addDraftTime(withMeal))
        assertEquals(
            listOf(MealRelation.ANY, MealRelation.AFTER, MealRelation.AFTER),
            three.times.map { it.meal },
        )
    }

    @Test
    fun changedRelationStartsNewPlanAndNoChangeGivesNoNewPlan() {
        val original = plan(
            from = starter,
            start = starter,
            times = listOf(IntakeTime(LocalTime(8, 0), 1000, MealRelation.ANY)),
        )
        val stored = item(plans = listOf(original))
        val unchanged = intakeDraftFromItem(stored, today, "ru")
        assertFalse(unchanged.changed)
        val same = toItem(unchanged, stored, today)
        assertEquals(stored, same)

        val draft = intakeDraftFromItem(stored, today, "ru")
        val changed = changeDraftMeal(draft, draft.times.single().id, MealRelation.BEFORE)
        assertTrue(changed.changed)
        val saved = toItem(changed, stored, today)
        assertEquals(2, saved.plans.size)
        assertEquals(original, saved.plans.first())
        val newPlan = saved.plans.last()
        assertEquals(today, newPlan.from)
        assertEquals(starter, newPlan.start)
        assertEquals(
            listOf(IntakeTime(LocalTime(8, 0), 1000, MealRelation.BEFORE)),
            newPlan.times,
        )
        assertEquals(listOf(IntakeTime(LocalTime(8, 0), 1000)), stored.plans.first().times)
    }

    @Test
    fun changedDoseWritesPlanFromTodayAndKeepsPast() {
        val original = plan(from = starter, start = starter)
        val stored = item(plans = listOf(original))
        val draft = intakeDraftFromItem(stored, today, "ru")
        val changed = changeDraftAmount(draft, draft.times.single().id, "2")
        val saved = toItem(changed, stored, today)
        assertEquals(2, saved.plans.size)
        assertEquals(original, saved.plans.first())
        val newPlan = saved.plans.last()
        assertEquals(today, newPlan.from)
        assertEquals(starter, newPlan.start)
        assertEquals(IntakeRepeat.EveryDay, newPlan.repeat)
        assertEquals(CourseEnd.Never, newPlan.end)
        assertEquals(listOf(IntakeTime(LocalTime(8, 0), 2000)), newPlan.times)
        assertEquals("Железо", saved.name)

        val changedRepeat = draft.copy(repeat = IntakeRepeat.EveryDays(2))
        val savedRepeat = toItem(changedRepeat, stored, today)
        assertEquals(2, savedRepeat.plans.size)
        assertEquals(today, savedRepeat.plans.last().from)
        assertEquals(IntakeRepeat.EveryDays(2), savedRepeat.plans.last().repeat)

        val changedEnd = draft.copy(end = CourseEnd.Length(10, PeriodUnit.DAY))
        val savedEnd = toItem(changedEnd, stored, today)
        assertEquals(CourseEnd.Length(10, PeriodUnit.DAY), savedEnd.plans.last().end)

        val changedStart = draft.copy(start = LocalDate(2026, 12, 20))
        val savedStart = toItem(changedStart, stored, today)
        assertEquals(LocalDate(2026, 12, 20), savedStart.plans.last().start)
    }

    @Test
    fun futurePlanIsReplacedAsWhole() {
        val future = plan(
            from = tomorrow,
            start = tomorrow,
            times = listOf(IntakeTime(LocalTime(8, 0), 1000)),
        )
        val stored = item(plans = listOf(future))
        val draft = intakeDraftFromItem(stored, today, "ru")
        assertEquals(tomorrow, draft.start)
        val changed = changeDraftAmount(draft, draft.times.single().id, "2")
        val saved = toItem(changed, stored, today)
        assertEquals(1, saved.plans.size)
        val replanned = saved.plans.single()
        assertEquals(tomorrow, replanned.from)
        assertEquals(tomorrow, replanned.start)
        assertEquals(listOf(IntakeTime(LocalTime(8, 0), 2000)), replanned.times)
    }

    @Test
    fun finishedItemRestartsFromToday() {
        val original = plan(from = starter, start = starter)
        val stored = item(plans = listOf(original), finishedOn = LocalDate(2026, 12, 20))
        val draft = intakeDraftFromItem(stored, today, "ru")
        val changed = changeDraftAmount(draft, draft.times.single().id, "2")
        val saved = toItem(changed, stored, today)
        assertNull(saved.finishedOn)
        assertEquals(2, saved.plans.size)
        assertEquals(original, saved.plans.first())
        assertEquals(today, saved.plans.last().from)
        assertEquals(starter, saved.plans.last().start)
        assertEquals(listOf(IntakeTime(LocalTime(8, 0), 2000)), saved.plans.last().times)
        assertEquals(
            listOf(IntakePause(LocalDate(2026, 12, 20), LocalDate(2026, 12, 23))),
            saved.pauses,
        )
    }

    @Test
    fun pausedItemRestartsFromToday() {
        val original = plan(from = starter, start = starter)
        val pause = IntakePause(from = LocalDate(2026, 12, 20), to = null)
        val stored = item(plans = listOf(original), pauses = listOf(pause))
        val draft = intakeDraftFromItem(stored, today, "ru")
        val changed = changeDraftAmount(draft, draft.times.single().id, "3")
        val saved = toItem(changed, stored, today)
        assertEquals(2, saved.plans.size)
        assertEquals(today, saved.plans.last().from)
        assertEquals(listOf(IntakeTime(LocalTime(8, 0), 3000)), saved.plans.last().times)
        assertEquals(
            listOf(IntakePause(LocalDate(2026, 12, 20), LocalDate(2026, 12, 23))),
            saved.pauses,
        )
    }

    @Test
    fun repeatTextsInRussianAndEnglish() {
        assertEquals("Каждый день", repeatText(IntakeRepeat.EveryDay, "ru"))
        assertEquals("Every day", repeatText(IntakeRepeat.EveryDay, "en"))
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        assertEquals("Пн, ср, пт", repeatText(IntakeRepeat.Weekdays(days), "ru"))
        assertEquals("Mon, Wed, Fri", repeatText(IntakeRepeat.Weekdays(days), "en"))
        assertEquals(
            "Пн, вс",
            repeatText(IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)), "ru"),
        )
        assertEquals("Раз в 2 дня", repeatText(IntakeRepeat.EveryDays(2), "ru"))
        assertEquals("Раз в 5 дней", repeatText(IntakeRepeat.EveryDays(5), "ru"))
        assertEquals("Раз в 11 дней", repeatText(IntakeRepeat.EveryDays(11), "ru"))
        assertEquals("Раз в 21 день", repeatText(IntakeRepeat.EveryDays(21), "ru"))
        assertEquals("Every 3 days", repeatText(IntakeRepeat.EveryDays(3), "en"))
        assertEquals(
            "10 дней через 5",
            repeatText(IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY), "ru"),
        )
        assertEquals(
            "3 недели через 1",
            repeatText(IntakeRepeat.Breaks(3, 1, PeriodUnit.WEEK), "ru"),
        )
        assertEquals(
            "2 месяца через 1",
            repeatText(IntakeRepeat.Breaks(2, 1, PeriodUnit.MONTH), "ru"),
        )
        assertEquals(
            "10 days on, 5 off",
            repeatText(IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY), "en"),
        )
        assertEquals(
            "3 weeks on, 1 off",
            repeatText(IntakeRepeat.Breaks(3, 1, PeriodUnit.WEEK), "en"),
        )
        assertEquals(
            "2 months on, 1 off",
            repeatText(IntakeRepeat.Breaks(2, 1, PeriodUnit.MONTH), "en"),
        )
    }

    @Test
    fun courseTextsWithPluralsInRussianAndEnglish() {
        val counts = listOf(1, 2, 5, 11, 21)
        val dayRu = listOf("1 день", "2 дня", "5 дней", "11 дней", "21 день")
        val weekRu = listOf("1 неделя", "2 недели", "5 недель", "11 недель", "21 неделя")
        val monthRu = listOf("1 месяц", "2 месяца", "5 месяцев", "11 месяцев", "21 месяц")
        val dayEn = listOf("1 day", "2 days", "5 days", "11 days", "21 days")
        val weekEn = listOf("1 week", "2 weeks", "5 weeks", "11 weeks", "21 weeks")
        val monthEn = listOf("1 month", "2 months", "5 months", "11 months", "21 months")
        for ((index, count) in counts.withIndex()) {
            assertEquals(
                dayRu[index],
                courseText(CourseEnd.Length(count, PeriodUnit.DAY), today, "ru"),
            )
            assertEquals(
                weekRu[index],
                courseText(CourseEnd.Length(count, PeriodUnit.WEEK), today, "ru"),
            )
            assertEquals(
                monthRu[index],
                courseText(CourseEnd.Length(count, PeriodUnit.MONTH), today, "ru"),
            )
            assertEquals(
                dayEn[index],
                courseText(CourseEnd.Length(count, PeriodUnit.DAY), today, "en"),
            )
            assertEquals(
                weekEn[index],
                courseText(CourseEnd.Length(count, PeriodUnit.WEEK), today, "en"),
            )
            assertEquals(
                monthEn[index],
                courseText(CourseEnd.Length(count, PeriodUnit.MONTH), today, "en"),
            )
        }
        assertEquals("Без конца", courseText(CourseEnd.Never, today, "ru"))
        assertEquals("No end", courseText(CourseEnd.Never, today, "en"))
        assertEquals(
            "До 24 января",
            courseText(CourseEnd.Until(LocalDate(2026, 1, 24)), today, "ru"),
        )
        assertEquals(
            "До 24 января 2027",
            courseText(CourseEnd.Until(LocalDate(2027, 1, 24)), today, "ru"),
        )
        assertEquals(
            "Until January 24",
            courseText(CourseEnd.Until(LocalDate(2026, 1, 24)), today, "en"),
        )
        assertEquals(
            "Until January 24, 2027",
            courseText(CourseEnd.Until(LocalDate(2027, 1, 24)), today, "en"),
        )
    }

    @Test
    fun courseDatesTextInRussianAndEnglish() {
        val start = LocalDate(2026, 12, 26)
        val end = CourseEnd.Length(30, PeriodUnit.DAY)
        assertEquals(
            "С 26 декабря по 24 января",
            courseDatesText(start, end, today, "ru"),
        )
        assertEquals(
            "From December 26 to January 24",
            courseDatesText(start, end, today, "en"),
        )
        val later = LocalDate(2026, 12, 28)
        assertEquals("С 28 декабря", courseDatesText(later, CourseEnd.Never, today, "ru"))
        assertEquals("From December 28", courseDatesText(later, CourseEnd.Never, today, "en"))
        assertNull(courseDatesText(today, CourseEnd.Never, today, "ru"))
        assertEquals(
            "С 26 декабря по 10 января",
            courseDatesText(start, CourseEnd.Until(LocalDate(2027, 1, 10)), today, "ru"),
        )
    }

    @Test
    fun usedItemsMatchQueryAndIncludeFinished() {
        val omega = item(id = "o", name = "Омега-3")
        val zinc = item(id = "a", name = "Цинк")
        val vitamin = item(
            id = "v",
            name = "Витамин D3",
            finishedOn = LocalDate(2026, 12, 1),
        )
        val items = listOf(omega, zinc, vitamin)
        assertEquals(listOf(vitamin), usedIntakeItems(items, "вит"))
        assertEquals(listOf(omega), usedIntakeItems(items, "оме"))
        assertEquals(listOf(vitamin), usedIntakeItems(items, "  витамин  d3 "))
        assertEquals(listOf(zinc), usedIntakeItems(items, "цин"))
        assertTrue(usedIntakeItems(items, "таблет").isEmpty())
        assertTrue(usedIntakeItems(items, "   ").isEmpty())
        assertTrue(usedIntakeItems(items, "нетакого").isEmpty())
    }

    @Test
    fun repeatAndCourseEndEncodingRoundTrip() {
        val repeats = listOf(
            IntakeRepeat.EveryDay,
            IntakeRepeat.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY)),
            IntakeRepeat.EveryDays(3),
            IntakeRepeat.Breaks(10, 5, PeriodUnit.DAY),
            IntakeRepeat.Breaks(3, 1, PeriodUnit.WEEK),
            IntakeRepeat.Breaks(2, 1, PeriodUnit.MONTH),
        )
        for (repeat in repeats) {
            assertEquals(repeat, decodeRepeat(encodeRepeat(repeat)), "repeat $repeat")
        }
        assertEquals(IntakeRepeat.EveryDay, decodeRepeat("unknown"))
        val ends = listOf(
            CourseEnd.Never,
            CourseEnd.Length(30, PeriodUnit.DAY),
            CourseEnd.Length(2, PeriodUnit.WEEK),
            CourseEnd.Length(3, PeriodUnit.MONTH),
            CourseEnd.Until(LocalDate(2027, 1, 24)),
        )
        for (end in ends) {
            assertEquals(end, decodeCourseEnd(encodeCourseEnd(end)), "end $end")
        }
        assertNull(decodeCourseEnd("broken"))
    }

    @Test
    fun canSaveChecksNameAndDoses() {
        val base = newIntakeDraft("  ", today)
        assertFalse(base.canSave)
        val named = newIntakeDraft("А", today, unit = DoseUnit.TABLET)
        assertTrue(named.canSave)
        val invalid = changeDraftAmount(named, named.times.single().id, "")
        assertFalse(invalid.canSave)
        assertTrue(invalid.doseInvalid)
        assertFalse(invalid.nameBlank)
        val zero = changeDraftAmount(named, named.times.single().id, "0")
        assertFalse(zero.canSave)
        assertTrue(zero.doseInvalid)
        val many = changeDraftAmount(named, named.times.single().id, "1,2345")
        assertEquals("1,234", many.times.single().amount)
        assertTrue(many.canSave)
    }

    @Test
    fun capsuleDoseTakesDigitsOnlyAndKeepsStoredFractionUntilEdited() {
        val capsule = newIntakeDraft("Тест", today)
        val typed = changeDraftAmount(capsule, capsule.times.single().id, "1,5")
        assertEquals("1", typed.times.single().amount)

        val stored = intakeDraftFromItem(
            item(
                unit = DoseUnit.CAPSULE,
                plans = listOf(plan(times = listOf(IntakeTime(LocalTime(8, 0), 1500)))),
            ),
            today,
            "ru",
        )
        assertEquals("1,5", stored.times.single().amount)
        assertFalse(stored.changed)
        assertEquals(1500, toItem(stored, null, today).plans.single().times.single().amountMilli)
    }

    @Test
    fun sheetDoseOfCapsuleTakesDigitsOnlyAndTabletSeparatorFollowsLanguage() {
        val state = IntakeState()
        state.openSheet("i1", today, LocalTime(8, 0), "1", null)
        state.changeAmount("1,5", DoseUnit.CAPSULE, "ru")
        assertEquals("1", state.sheet?.amount)
        state.changeAmount("1.5", DoseUnit.TABLET, "ru")
        assertEquals("1,5", state.sheet?.amount)
        state.changeAmount("1,5", DoseUnit.TABLET, "en")
        assertEquals("1.5", state.sheet?.amount)
        assertEquals(
            "2",
            stepIntakeAmount(state.sheet!!.amount, DoseUnit.CAPSULE, 1, "ru"),
        )
        state.changeAmount("1.5", DoseUnit.CAPSULE, "en")
        assertEquals("1", state.sheet?.amount)
    }

    private fun intakeDays(item: IntakeItem, from: LocalDate, to: LocalDate): List<LocalDate> {
        val days = mutableListOf<LocalDate>()
        var day = from
        while (day <= to) {
            if (intakeDay(listOf(item), emptyList(), day, today).isNotEmpty()) days += day
            day = day.plus(DatePeriod(days = 1))
        }
        return days
    }

    @Test
    fun movedStartOfAnItemThatHasNotBegunKeepsEveryDayOfTheCourse() {
        val endDay = LocalDate(2027, 1, 20)
        val stored = item(
            plans = listOf(
                plan(
                    from = LocalDate(2027, 1, 10),
                    start = LocalDate(2027, 1, 10),
                    end = CourseEnd.Until(endDay),
                ),
            ),
        )
        val draft = intakeDraftFromItem(stored, today, "ru")

        // Earlier start: the plan begins on the new start day, no day is lost.
        val earlier = toItem(draft.copy(start = LocalDate(2027, 1, 5)), stored, today)
        assertEquals(1, earlier.plans.size)
        assertEquals(LocalDate(2027, 1, 5), earlier.plans.single().from)
        assertEquals(LocalDate(2027, 1, 5), earlier.plans.single().start)
        val earlierDays = intakeDays(earlier, LocalDate(2027, 1, 1), LocalDate(2027, 1, 25))
        assertEquals(16, earlierDays.size)
        assertEquals(LocalDate(2027, 1, 5), earlierDays.first())
        assertEquals(endDay, earlierDays.last())

        // Later start: the old plan is replaced as well.
        val later = toItem(draft.copy(start = LocalDate(2027, 1, 15)), stored, today)
        assertEquals(1, later.plans.size)
        assertEquals(LocalDate(2027, 1, 15), later.plans.single().from)
        assertEquals(LocalDate(2027, 1, 15), later.plans.single().start)
        val laterDays = intakeDays(later, LocalDate(2027, 1, 1), LocalDate(2027, 1, 25))
        assertEquals(6, laterDays.size)
        assertEquals(LocalDate(2027, 1, 15), laterDays.first())

        // Start today: the course begins today.
        val now = toItem(draft.copy(start = today), stored, today)
        assertEquals(1, now.plans.size)
        assertEquals(today, now.plans.single().from)
        assertEquals(today, now.plans.single().start)
        val nowDays = intakeDays(now, today, LocalDate(2027, 1, 25))
        assertEquals(28, nowDays.size)
        assertEquals(today, nowDays.first())
    }

    private fun todayRecord(time: LocalTime, status: IntakeStatus = IntakeStatus.TAKEN) =
        IntakeRecord(
            itemId = "i1",
            day = today,
            time = time,
            status = status,
            amountMilli = 1000,
            takenAt = if (status == IntakeStatus.TAKEN) LocalDateTime(today, time) else null,
        )

    @Test
    fun movedTimeAfterAMarkStartsTomorrowAndKeepsOneLineToday() {
        val original = plan(from = starter, start = starter)
        val stored = item(plans = listOf(original))
        val record = todayRecord(LocalTime(8, 0))
        val draft = intakeDraftFromItem(stored, today, "ru")
        val moved = changeDraftTime(draft, draft.times.single().id, LocalTime(9, 0))
        val saved = toItem(moved, stored, today, listOf(record))
        assertEquals(2, saved.plans.size)
        assertEquals(original, saved.plans.first())
        val newPlan = saved.plans.last()
        assertEquals(tomorrow, newPlan.from)
        assertEquals(listOf(IntakeTime(LocalTime(9, 0), 1000)), newPlan.times)
        assertEquals(listOf(IntakeTime(LocalTime(8, 0), 1000)), saved.planOn(today)?.times)
        val todayLines = intakeDay(listOf(saved), listOf(record), today, today)
        assertEquals(1, todayLines.size)
        assertEquals(IntakeMark.TAKEN, todayLines.single().mark)
        assertEquals(LocalTime(8, 0), todayLines.single().time)
        val tomorrowLines = intakeDay(listOf(saved), listOf(record), tomorrow, today)
        assertEquals(1, tomorrowLines.size)
        assertEquals(LocalTime(9, 0), tomorrowLines.single().time)
        assertEquals(IntakeMark.WAITING, tomorrowLines.single().mark)

        val skipped = todayRecord(LocalTime(8, 0), IntakeStatus.SKIPPED)
        val afterSkip = toItem(moved, stored, today, listOf(skipped))
        assertEquals(2, afterSkip.plans.size)
        assertEquals(tomorrow, afterSkip.plans.last().from)
    }

    @Test
    fun addedEveningTimeAfterAMarkStartsToday() {
        val stored = item(plans = listOf(plan(from = starter, start = starter)))
        val record = todayRecord(LocalTime(8, 0))
        val draft = intakeDraftFromItem(stored, today, "ru")
        val added = assertNotNull(addDraftTime(draft))
        val evening = changeDraftTime(added, added.times.last().id, LocalTime(20, 0))
        val saved = toItem(evening, stored, today, listOf(record))
        assertEquals(2, saved.plans.size)
        val newPlan = saved.plans.last()
        assertEquals(today, newPlan.from)
        assertEquals(
            listOf(IntakeTime(LocalTime(8, 0), 1000), IntakeTime(LocalTime(20, 0), 1000)),
            newPlan.times,
        )
        val todayLines = intakeDay(listOf(saved), listOf(record), today, today)
        assertEquals(listOf(LocalTime(8, 0), LocalTime(20, 0)), todayLines.map { it.time })
        assertEquals(listOf(IntakeMark.TAKEN, IntakeMark.WAITING), todayLines.map { it.mark })
    }

    @Test
    fun twoEditsOnOneDayKeepOneNewPlanAndReopenedEditorShowsNewest() {
        val original = plan(from = starter, start = starter)
        val stored = item(plans = listOf(original))
        val records = listOf(todayRecord(LocalTime(8, 0)))
        val firstDraft = intakeDraftFromItem(stored, today, "ru")
        val firstEdit = changeDraftTime(firstDraft, firstDraft.times.single().id, LocalTime(9, 0))
        val firstSaved = toItem(firstEdit, stored, today, records)
        assertEquals(2, firstSaved.plans.size)
        assertEquals(tomorrow, firstSaved.newestPlan.from)
        assertEquals(listOf(IntakeTime(LocalTime(9, 0), 1000)), firstSaved.newestPlan.times)

        // Opening the editor again shows the newest plan, and saving it writes no plan.
        val reopened = intakeDraftFromItem(firstSaved, today, "ru")
        assertEquals(listOf(LocalTime(9, 0)), reopened.times.map { it.time })
        assertFalse(reopened.changed)
        assertEquals(firstSaved, toItem(reopened, firstSaved, today, records))

        val secondEdit = changeDraftTime(reopened, reopened.times.single().id, LocalTime(10, 0))
        val secondSaved = toItem(secondEdit, firstSaved, today, records)
        assertEquals(2, secondSaved.plans.size)
        assertEquals(original, secondSaved.plans.first())
        assertEquals(tomorrow, secondSaved.plans.last().from)
        assertEquals(listOf(IntakeTime(LocalTime(10, 0), 1000)), secondSaved.plans.last().times)
        assertEquals(original, secondSaved.planOn(today))
        assertEquals(1, intakeDay(listOf(secondSaved), records, today, today).size)
    }
}
