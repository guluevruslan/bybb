package io.github.guluevruslan.bybb.core.food

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NormDaysTest {
    private val macros = Macros(100, 50, 100)

    private fun norm(
        id: String,
        days: NormDays,
        taken: Long,
        color: Int = 0,
    ) = Norm(id, "Norm $id", color, macros, "list", days, taken)

    private val day = LocalDate(2026, 12, 25)
    private val weekday = day.dayOfWeek

    private fun coveringRules(): List<NormDays> = listOf(
        NormDays.EveryDay,
        NormDays.Weekdays(setOf(weekday)),
        NormDays.ByTraining(training = true, rest = true),
        NormDays.Dates(setOf(day)),
    )

    @Test
    fun rulesMustBeValid() {
        kotlin.test.assertFailsWith<IllegalArgumentException> { NormDays.Weekdays(emptySet()) }
        kotlin.test.assertFailsWith<IllegalArgumentException> { NormDays.Dates(emptySet()) }
        kotlin.test.assertFailsWith<IllegalArgumentException> { NormDays.ByTraining(false, false) }
    }

    @Test
    fun coversEachRule() {
        val everyDay = norm("e", NormDays.EveryDay, 1)
        assertTrue(covers(everyDay, day, false))
        assertTrue(covers(everyDay, day, true))

        val weekdays = norm("w", NormDays.Weekdays(setOf(weekday)), 1)
        assertTrue(covers(weekdays, day, false))
        assertFalse(covers(weekdays, day.plusDays(1), false))

        val training = norm("t", NormDays.ByTraining(training = true, rest = false), 1)
        assertTrue(covers(training, day, true))
        assertFalse(covers(training, day, false))
        val rest = norm("r", NormDays.ByTraining(training = false, rest = true), 1)
        assertTrue(covers(rest, day, false))
        assertFalse(covers(rest, day, true))

        val dates = norm("d", NormDays.Dates(setOf(day)), 1)
        assertTrue(covers(dates, day, false))
        assertFalse(covers(dates, day.plusDays(1), false))

        assertFalse(covers(norm("n", NormDays.None, 1), day, true))
    }

    @Test
    fun ownerWinsOnOverlapsOfEveryPairOfRules() {
        val isTraining: (LocalDate) -> Boolean = { true }
        val rules = coveringRules()
        for (first in rules) {
            for (second in rules) {
                val old = norm("old", first, 1)
                val newer = norm("new", second, 2)
                assertEquals(newer, ownerOf(listOf(old, newer), day, isTraining))
                assertEquals(newer, ownerOf(listOf(newer, old), day, isTraining))
                val older = norm("old", first, 3)
                assertEquals(older, ownerOf(listOf(older, newer), day, isTraining))
            }
        }
        // None never covers, even with the largest taken value.
        val none = norm("none", NormDays.None, 99)
        for (rule in rules) {
            val other = norm("other", rule, 1)
            assertEquals(other, ownerOf(listOf(none, other), day, isTraining))
        }
        assertEquals(null, ownerOf(listOf(none), day, isTraining))
        assertEquals(null, ownerOf(emptyList(), day, isTraining))
    }

    @Test
    fun ownerIsNotTheSameOnAnotherWeekday() {
        val monday = LocalDate(2026, 12, 28)
        val everyDay = norm("e", NormDays.EveryDay, 1)
        val onlyFriday = norm("f", NormDays.Weekdays(setOf(DayOfWeek.FRIDAY)), 2)
        val isTraining: (LocalDate) -> Boolean = { false }
        assertEquals(onlyFriday, ownerOf(listOf(everyDay, onlyFriday), day, isTraining))
        assertEquals(everyDay, ownerOf(listOf(everyDay, onlyFriday), monday, isTraining))
    }

    @Test
    fun deletedNormGivesDaysBack() {
        val old = norm("old", NormDays.EveryDay, 1)
        val newer = norm("new", NormDays.Weekdays(setOf(weekday)), 2)
        val isTraining: (LocalDate) -> Boolean = { false }
        assertEquals(newer, ownerOf(listOf(old, newer), day, isTraining))
        assertEquals(old, ownerOf(listOf(old), day, isTraining))
        // Another day of the old norm belonged to it even before the deletion.
        assertEquals(newer, ownerOf(listOf(old, newer), day, isTraining))
    }

    @Test
    fun clashesWeeklyRulesListWeekdays() {
        val candidate = norm("c", NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), 2)
        val other = norm("o", NormDays.Weekdays(setOf(DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)), 1)
        val result = clashes(listOf(other), candidate, { false }, day)
        assertEquals(1, result.size)
        assertEquals(other, result[0].norm)
        assertEquals(
            ClashDays.Weekdays(setOf(DayOfWeek.WEDNESDAY)),
            result[0].days,
        )
    }

    @Test
    fun clashesEveryDayAgainstWeekdaysListsWeekdays() {
        val candidate = norm("c", NormDays.EveryDay, 2)
        val other = norm("o", NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)), 1)
        val result = clashes(listOf(other), candidate, { false }, day)
        assertEquals(1, result.size)
        assertEquals(
            ClashDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)),
            result[0].days,
        )
    }

    @Test
    fun clashesNonWeeklyRulesGiveSomeDaysAndNearestDate() {
        val trainingDay = LocalDate(2026, 12, 27)
        val candidate = norm("c", NormDays.EveryDay, 2)
        val other = norm("o", NormDays.ByTraining(training = true, rest = false), 1)
        val result = clashes(listOf(other), candidate, { it == trainingDay }, day)
        assertEquals(1, result.size)
        assertEquals(other, result[0].norm)
        assertEquals(ClashDays.SomeDays(trainingDay), result[0].days)
    }

    @Test
    fun clashesDatesUseNearestWithin62Days() {
        val near = LocalDate(2027, 1, 10) // 16 days after 2026-12-25
        val far = LocalDate(2027, 3, 1) // more than 62 days after 2026-12-25
        val candidate = norm("c", NormDays.Dates(setOf(near, far)), 2)
        val other = norm("o", NormDays.Dates(setOf(near, far)), 1)
        val withNear = clashes(listOf(other), candidate, { false }, day)
        assertEquals(1, withNear.size)
        assertEquals(ClashDays.SomeDays(near), withNear[0].days)

        val farOnly = norm("o2", NormDays.Dates(setOf(far)), 1)
        val noNear = clashes(listOf(farOnly), candidate, { false }, day)
        assertEquals(1, noNear.size)
        assertEquals(ClashDays.SomeDays(null), noNear[0].days)
    }

    @Test
    fun clashesSkipNormThatAlreadyLostDays() {
        val candidate = norm("c", NormDays.EveryDay, 1)
        val earlier = norm("o", NormDays.Weekdays(setOf(weekday)), 2)
        assertTrue(clashes(listOf(earlier), candidate, { false }, day).isEmpty())
        // A norm that does not overlap is not listed.
        val same = norm("c", NormDays.EveryDay, 2)
        val otherDay = norm("o", NormDays.Dates(setOf(LocalDate(2027, 1, 10))), 1)
        // EveryDay does overlap the date, so it is listed.
        assertEquals(1, clashes(listOf(otherDay), same, { false }, day).size)
        // None never clashes.
        val none = norm("n", NormDays.None, 3)
        assertTrue(clashes(listOf(earlier), none, { false }, day).isEmpty())
        // The candidate itself is not listed.
        assertTrue(clashes(listOf(same), same, { false }, day).isEmpty())
    }

    @Test
    fun clashesSkipNormThatAlreadyLostToThirdNorm() {
        // A every day taken 1, B Monday taken 2, candidate Monday taken 3:
        // A owns no Monday any more, so A is not listed.
        val a = norm("a", NormDays.EveryDay, 1)
        val b = norm("b", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 2)
        val candidate = norm("b", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 3)
        assertTrue(clashes(listOf(a, b), candidate, { false }, day).isEmpty())
    }

    @Test
    fun clashesWeeklySkipWeekdaysTakenByThirdNorm() {
        val other = norm("o", NormDays.EveryDay, 1)
        val third = norm("t", NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)), 2)
        val candidate = norm("c", NormDays.EveryDay, 3)
        val result = clashes(listOf(other, third), candidate, { false }, day)
        assertEquals(2, result.size)
        val byId = result.associateBy { it.norm.id }
        assertEquals(
            DayOfWeek.values().toSet() - setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
            (byId["o"]!!.days as ClashDays.Weekdays).days,
        )
        assertEquals(
            setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
            (byId["t"]!!.days as ClashDays.Weekdays).days,
        )
    }

    @Test
    fun clashesSavingSameDaysAgainGivesNoClash() {
        val other = norm("o", NormDays.EveryDay, 1)
        val stored = norm("c", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 2)
        val candidate = norm("c", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 2)
        assertTrue(clashes(listOf(other, stored), candidate, { false }, day).isEmpty())

        val date = LocalDate(2027, 1, 10)
        val otherDates = norm("o", NormDays.Dates(setOf(date)), 1)
        val storedDates = norm("c", NormDays.Dates(setOf(date)), 2)
        val candidateDates = norm("c", NormDays.Dates(setOf(date)), 2)
        assertTrue(clashes(listOf(otherDates, storedDates), candidateDates, { false }, day).isEmpty())
    }

    @Test
    fun clashesSkipOtherWhenThirdTrainingNormCoversItsDays() {
        val trainingDay = LocalDate(2026, 12, 27)
        val other = norm("o", NormDays.ByTraining(training = true, rest = false), 1)
        val third = norm("t", NormDays.ByTraining(training = true, rest = false), 2)
        val candidate = norm("c", NormDays.EveryDay, 3)
        val result = clashes(listOf(other, third), candidate, { it == trainingDay }, day)
        assertEquals(listOf("t"), result.map { it.norm.id })
        assertEquals(ClashDays.SomeDays(trainingDay), result[0].days)
    }

    @Test
    fun clashesWeeklySkipNormOwnedEveryDayByTrainingNorm() {
        val other = norm("o", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 1)
        val third = norm("t", NormDays.ByTraining(training = true, rest = true), 2)
        val candidate = norm("c", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 3)
        val result = clashes(listOf(other, third), candidate, { false }, day)
        // The training norm owns every day, including Monday.
        assertEquals(listOf("t"), result.map { it.norm.id })
    }

    @Test
    fun lostDaysWeekdaysToLaterWeeklyRules() {
        // "every day, except Mon, Wed"
        val everyDay = norm("e", NormDays.EveryDay, 1)
        val later = norm("o", NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), 2)
        val lost = lostDays(everyDay, listOf(everyDay, later), day) { false }
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), lost.weekdays)
        assertFalse(lost.lostToTraining)
        assertFalse(lost.lostToRest)
        assertEquals(0, lost.lostDates)

        // An earlier norm does not take days.
        val earlier = norm("o", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 0)
        assertTrue(lostDays(everyDay, listOf(everyDay, earlier), day) { false }.weekdays.isEmpty())
        // A norm only loses its own weekdays.
        val fridays = norm("f", NormDays.Weekdays(setOf(DayOfWeek.FRIDAY)), 1)
        assertTrue(lostDays(fridays, listOf(fridays, later), day) { false }.weekdays.isEmpty())
    }

    @Test
    fun lostDaysTrainingAndRest() {
        val everyDay = norm("e", NormDays.EveryDay, 1)
        val keepRest = norm("o", NormDays.ByTraining(training = true, rest = false), 2)
        val lostTraining = lostDays(everyDay, listOf(everyDay, keepRest), day) { false }
        assertTrue(lostTraining.lostToTraining)
        assertFalse(lostTraining.lostToRest)
        assertTrue(lostTraining.weekdays.isEmpty())

        val keepTraining = norm("o", NormDays.ByTraining(training = false, rest = true), 2)
        val lostRest = lostDays(everyDay, listOf(everyDay, keepTraining), day) { false }
        assertFalse(lostRest.lostToTraining)
        assertTrue(lostRest.lostToRest)

        // A norm that covers only training days does not lost rest days.
        val trainingOnly = norm("t", NormDays.ByTraining(training = true, rest = false), 1)
        val lostByTrainingOnly = lostDays(trainingOnly, listOf(trainingOnly, keepTraining), day) { false }
        assertFalse(lostByTrainingOnly.lostToTraining)
        assertFalse(lostByTrainingOnly.lostToRest)
        assertTrue(lostDays(trainingOnly, listOf(trainingOnly, keepRest), day) { false }.lostToTraining)
    }

    @Test
    fun lostDaysDatesCount() {
        val monday = LocalDate(2027, 1, 4)
        val tuesday = LocalDate(2027, 1, 5)
        assertEquals(DayOfWeek.MONDAY, monday.dayOfWeek)
        val mondays = norm("m", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 1)
        val dates = norm("d", NormDays.Dates(setOf(monday, tuesday)), 2)
        assertEquals(1, lostDays(mondays, listOf(mondays, dates), day) { false }.lostDates)

        val everyDay = norm("e", NormDays.EveryDay, 1)
        assertEquals(2, lostDays(everyDay, listOf(everyDay, dates), day) { false }.lostDates)
        // An earlier date rule does not count.
        val earlier = norm("d", NormDays.Dates(setOf(monday, tuesday)), 0)
        assertEquals(0, lostDays(everyDay, listOf(everyDay, earlier), day) { false }.lostDates)
    }

    @Test
    fun lostDaysDatesIgnorePastAndUncovered() {
        val today = LocalDate(2026, 12, 31)
        val pastDate = LocalDate(2026, 12, 30)
        val futureDate = LocalDate(2027, 1, 4)
        assertEquals(DayOfWeek.MONDAY, futureDate.dayOfWeek)
        val dates = norm("d", NormDays.Dates(setOf(pastDate, futureDate)), 2)

        // A date before today is not counted.
        val everyDay = norm("e", NormDays.EveryDay, 1)
        assertEquals(1, lostDays(everyDay, listOf(everyDay, dates), today) { false }.lostDates)

        // A training rule counts only training dates.
        val trainingOnly = norm("t", NormDays.ByTraining(training = true, rest = false), 1)
        assertEquals(0, lostDays(trainingOnly, listOf(trainingOnly, dates), today) { false }.lostDates)
        assertEquals(1, lostDays(trainingOnly, listOf(trainingOnly, dates), today) { true }.lostDates)

        // A weekday already listed as lost is not counted again as a date.
        val mondays = norm("m", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 1)
        val weekly = norm("w", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 2)
        val mondayDate = norm("d2", NormDays.Dates(setOf(futureDate)), 3)
        val lost = lostDays(mondays, listOf(mondays, weekly, mondayDate), today) { false }
        assertTrue(DayOfWeek.MONDAY in lost.weekdays)
        assertEquals(0, lost.lostDates)
    }

    @Test
    fun lostDaysDatesSkipDaysLostToTraining() {
        val today = LocalDate(2026, 12, 31)
        val date = LocalDate(2027, 1, 4)
        val everyDay = norm("e", NormDays.EveryDay, 1)
        val training = norm("t", NormDays.ByTraining(training = true, rest = false), 2)
        val dates = norm("d", NormDays.Dates(setOf(date)), 3)

        // A date on a training day is already lost to the training rule.
        val onTraining = lostDays(everyDay, listOf(everyDay, training, dates), today) { it == date }
        assertTrue(onTraining.lostToTraining)
        assertFalse(onTraining.lostToRest)
        assertEquals(0, onTraining.lostDates)

        // The same date on a rest day is counted.
        val onRest = lostDays(everyDay, listOf(everyDay, training, dates), today) { false }
        assertTrue(onRest.lostToTraining)
        assertEquals(1, onRest.lostDates)
    }

    @Test
    fun freeWeekdays() {
        val monday = LocalDate(2027, 1, 4)
        val week = norm("w", NormDays.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY)), 1)
        val free = freeWeekdays(listOf(week))
        assertEquals(DayOfWeek.values().toSet() - setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), free.weekdays)
        assertTrue(free.nothingCovers)

        // A date rule covers some of the free days.
        val withDates = freeWeekdays(listOf(week, norm("d", NormDays.Dates(setOf(monday)), 1)))
        assertEquals(free.weekdays, withDates.weekdays)
        assertFalse(withDates.nothingCovers)

        // A training rule also stretches over the free days.
        val withTraining = freeWeekdays(listOf(week, norm("t", NormDays.ByTraining(true, true), 1)))
        assertFalse(withTraining.nothingCovers)

        // Every day leaves no free weekdays.
        val withEveryDay = freeWeekdays(listOf(week, norm("e", NormDays.EveryDay, 1)))
        assertTrue(withEveryDay.weekdays.isEmpty())
        assertFalse(withEveryDay.nothingCovers)
    }

    private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
}
