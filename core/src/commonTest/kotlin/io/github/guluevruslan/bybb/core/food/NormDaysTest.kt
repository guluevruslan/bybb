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

    // ---- every pair of rule kinds ----

    private val monday = LocalDate(2027, 1, 4)
    private val tuesday = LocalDate(2027, 1, 5)
    private val wednesday = LocalDate(2027, 1, 6)

    /** Only Tuesdays are training days: the training rule then covers Tuesdays alone. */
    private val trainingOnTuesday: (LocalDate) -> Boolean = { it.dayOfWeek == DayOfWeek.TUESDAY }

    /** Only Mondays are training days: the training rule then covers Mondays alone. */
    private val trainingOnMonday: (LocalDate) -> Boolean = { it.dayOfWeek == DayOfWeek.MONDAY }

    private fun pairRules(): List<Pair<String, NormDays>> = listOf(
        "EveryDay" to NormDays.EveryDay,
        "Weekdays" to NormDays.Weekdays(setOf(DayOfWeek.MONDAY)),
        "ByTraining" to NormDays.ByTraining(training = true, rest = false),
        "Dates" to NormDays.Dates(setOf(monday)),
        "None" to NormDays.None,
    )

    /**
     * True when the two rules can share a day with [trainingOnTuesday]: the weekday
     * rule and the date rule take Mondays, EveryDay takes everything and None takes
     * nothing. A weekday can become a training day later, a date is already known.
     */
    private fun sharesADay(first: String, second: String): Boolean = when {
        first == "None" || second == "None" -> false
        first == "EveryDay" || second == "EveryDay" -> true
        first == "Weekdays" && second == "Weekdays" -> true
        first == "Weekdays" && second == "Dates" -> true
        first == "Dates" && second == "Weekdays" -> true
        first == "Dates" && second == "Dates" -> true
        first == "ByTraining" && second == "ByTraining" -> true
        first == "Weekdays" && second == "ByTraining" -> true
        first == "ByTraining" && second == "Weekdays" -> true
        // The date rule holds a Monday that is not a training day.
        else -> false
    }

    /** True when the rule keeps the probe day with [trainingOnTuesday]. */
    private fun keepsProbeDay(rule: String, probe: LocalDate): Boolean = when (rule) {
        "EveryDay" -> true
        "Weekdays" -> probe.dayOfWeek == DayOfWeek.MONDAY
        "ByTraining" -> probe.dayOfWeek == DayOfWeek.TUESDAY
        "Dates" -> probe == monday
        else -> false
    }

    @Test
    fun everyPairOfRulesClashesOnlyWhenTheyShareADay() {
        for ((otherName, otherDays) in pairRules()) {
            for ((candidateName, candidateDays) in pairRules()) {
                val other = norm("o", otherDays, 1)
                val candidate = norm("c", candidateDays, 2)
                val result = clashes(listOf(other), candidate, trainingOnTuesday, monday)
                if (sharesADay(otherName, candidateName)) {
                    assertTrue(result.isNotEmpty(), "$otherName and $candidateName must clash")
                } else {
                    assertTrue(result.isEmpty(), "$otherName and $candidateName must not clash")
                }
            }
        }
    }

    @Test
    fun weekdaysAndTrainingDaysClashWithoutASchedule() {
        // Without a schedule no training day is known ahead, but a workout on a Monday
        // will move that day, so the user must be told now.
        val weekdays = NormDays.Weekdays(setOf(DayOfWeek.MONDAY))
        val training = NormDays.ByTraining(training = true, rest = false)
        for ((otherDays, candidateDays) in listOf(weekdays to training, training to weekdays)) {
            val result = clashes(listOf(norm("o", otherDays, 1)), norm("c", candidateDays, 2), { false }, monday)
            assertEquals(listOf<ClashDays>(ClashDays.SomeDays(null)), result.map { it.days })
        }
    }

    @Test
    fun laterNormOwnsTheSharedDayOfEveryPairOfRules() {
        for ((olderName, olderDays) in pairRules()) {
            for ((newerName, newerDays) in pairRules()) {
                val older = norm("older", olderDays, 1)
                val newer = norm("newer", newerDays, 2)
                for (probe in listOf(monday, tuesday, wednesday)) {
                    val expected = when {
                        keepsProbeDay(newerName, probe) -> "newer"
                        keepsProbeDay(olderName, probe) -> "older"
                        else -> null
                    }
                    val owner = ownerOf(listOf(older, newer), probe, trainingOnTuesday)
                    assertEquals(
                        expected,
                        owner?.id,
                        "$newerName over $olderName on $probe",
                    )
                }
            }
        }
    }

    /** True when the candidate does not clash with the norm [id] of [norms]. */
    private fun noClashWith(
        norms: List<Norm>,
        candidate: Norm,
        isTraining: (LocalDate) -> Boolean,
        id: String,
    ): Boolean = clashes(norms, candidate, isTraining, monday).none { it.norm.id == id }

    @Test
    fun clashWhenAThirdNormTookTheDaysOfTheEveryDayNorm() {
        // The candidate keeps training days only, the other keeps every day and a
        // third norm with a larger taken value owns the days of the other now, so the
        // candidate does not clash with the other.
        val candidate = norm("c", NormDays.ByTraining(training = true, rest = false), 3)
        val other = norm("o", NormDays.EveryDay, 1)
        val far = monday.plusDays(70)

        val everyDayThird = norm("t", NormDays.EveryDay, 2)
        assertTrue(
            noClashWith(listOf(everyDayThird, other), candidate, trainingOnTuesday, "o"),
        )

        val allWeekdaysThird = norm("t", NormDays.Weekdays(DayOfWeek.values().toSet()), 2)
        assertTrue(
            noClashWith(listOf(allWeekdaysThird, other), candidate, trainingOnTuesday, "o"),
        )

        val trainingThird = norm("t", NormDays.ByTraining(training = true, rest = true), 2)
        assertTrue(
            noClashWith(listOf(trainingThird, other), candidate, trainingOnTuesday, "o"),
        )

        // A date norm and a None norm do not own the days of the other, but the
        // training norm still does.
        val dateThird = norm("d", NormDays.Dates(setOf(far)), 2)
        assertTrue(
            noClashWith(listOf(dateThird, trainingThird, other), candidate, trainingOnTuesday, "o"),
        )

        val noneThird = norm("n", NormDays.None, 2)
        assertTrue(
            noClashWith(listOf(noneThird, trainingThird, other), candidate, trainingOnTuesday, "o"),
        )
    }

    @Test
    fun clashWhenAThirdNormTookTheWeekdaysOfTheOther() {
        // Training days are Mondays here, so the candidate and the weekday rule of
        // the other share the Mondays of the calendar.
        val candidate = norm("c", NormDays.ByTraining(training = true, rest = false), 3)
        val other = norm("o", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 1)
        val mondays = (0..CLASH_DAYS_AHEAD).map { monday.plusDays(it) }
            .filter { it.dayOfWeek == DayOfWeek.MONDAY }
            .toSet()

        val everyDayThird = norm("t", NormDays.EveryDay, 2)
        assertTrue(
            noClashWith(listOf(everyDayThird, other), candidate, trainingOnMonday, "o"),
        )

        val weeklyThird = norm("t", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 2)
        assertTrue(
            noClashWith(listOf(weeklyThird, other), candidate, trainingOnMonday, "o"),
        )

        val trainingThird = norm("t", NormDays.ByTraining(training = true, rest = true), 2)
        assertTrue(
            noClashWith(listOf(trainingThird, other), candidate, trainingOnMonday, "o"),
        )

        // Training rules that do not keep every day do not own all Mondays by
        // themselves, so a weekly third norm owns them and still drops the clash.
        val trainingOnlyThird = norm(
            "to",
            NormDays.ByTraining(training = true, rest = false),
            2,
        )
        assertTrue(
            noClashWith(
                listOf(trainingOnlyThird, weeklyThird, other),
                candidate,
                trainingOnMonday,
                "o",
            ),
        )
        val restOnlyThird = norm(
            "ro",
            NormDays.ByTraining(training = false, rest = true),
            2,
        )
        assertTrue(
            noClashWith(listOf(restOnlyThird, weeklyThird, other), candidate, trainingOnMonday, "o"),
        )

        // A date norm holds every Monday of the clash window and the weekly third norm
        // owns the Mondays of the other: the date norm is asked first and does not own
        // the Mondays any more, but the weekly third norm still does.
        val dateThird = norm("d", NormDays.Dates(mondays), 2)
        assertTrue(
            noClashWith(listOf(dateThird, weeklyThird, other), candidate, trainingOnMonday, "o"),
        )
    }

    @Test
    fun clashWhenAThirdNormTookTheTrainingDaysOfTheOther() {
        // The other keeps training Mondays, a date norm holds every Monday of the
        // clash window and a weekly norm owns every day: the other loses every day
        // it shares with the candidate.
        val mondays = (0..CLASH_DAYS_AHEAD).map { monday.plusDays(it) }
            .filter { it.dayOfWeek == DayOfWeek.MONDAY }
            .toSet()
        val dateThird = norm("d", NormDays.Dates(mondays), 2)
        val weeklyThird = norm("w", NormDays.Weekdays(DayOfWeek.values().toSet()), 2)
        val other = norm("o", NormDays.ByTraining(training = true, rest = false), 1)
        val candidate = norm("c", NormDays.EveryDay, 3)
        assertTrue(
            noClashWith(listOf(dateThird, weeklyThird, other), candidate, trainingOnMonday, "o"),
        )
    }

    @Test
    fun clashWhenAThirdNormTookTheTrainingRuleOfTheOther() {
        val candidate = norm("c", NormDays.ByTraining(training = true, rest = false), 3)
        val other = norm("o", NormDays.ByTraining(training = true, rest = false), 1)
        val ownsAll = norm("t", NormDays.ByTraining(training = true, rest = true), 2)
        assertTrue(
            noClashWith(listOf(ownsAll, other), candidate, trainingOnTuesday, "o"),
        )
    }

    @Test
    fun clashWithADateBeyondTheNearestDate() {
        val far = monday.plusDays(70)
        val other = norm("o", NormDays.Dates(setOf(far)), 1)

        // A third date norm holds another date, so the other still owns the far date.
        val candidate = norm("c", NormDays.EveryDay, 2)
        val dateThird = norm("d", NormDays.Dates(setOf(far.plusDays(1))), 2)
        val withThird = clashes(listOf(dateThird, other), candidate, trainingOnTuesday, monday)
        assertEquals(1, withThird.size)
        assertEquals(ClashDays.SomeDays(null), withThird[0].days)

        // A candidate date norm against an every day norm: the same far date.
        val dateCandidate = norm("c", NormDays.Dates(setOf(far)), 2)
        val withDateCandidate = clashes(listOf(other), dateCandidate, trainingOnTuesday, monday)
        assertEquals(1, withDateCandidate.size)
        assertEquals(ClashDays.SomeDays(null), withDateCandidate[0].days)
    }

    @Test
    fun weeklyClashCountsADateNormThatTookTheWeekday() {
        val dateThird = norm("d", NormDays.Dates(setOf(monday)), 2)
        val other = norm("o", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 1)
        val candidate = norm("c", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 3)
        val result = clashes(listOf(dateThird, other), candidate, trainingOnTuesday, monday)
        // The date norm owns the Monday now, so the candidate clashes with it too.
        val byId = result.associateBy { it.norm.id }
        assertEquals(setOf("d", "o"), byId.keys)
        assertEquals(ClashDays.Weekdays(setOf(DayOfWeek.MONDAY)), byId["o"]!!.days)
        assertEquals(ClashDays.SomeDays(monday), byId["d"]!!.days)
    }

    @Test
    fun nextTakenCountsFromTheLargestValue() {
        assertEquals(1L, nextTaken(emptyList()))
        val norms = listOf(
            norm("a", NormDays.EveryDay, 5),
            norm("b", NormDays.None, 2),
            norm("c", NormDays.Dates(setOf(monday)), 7),
        )
        assertEquals(8L, nextTaken(norms))
    }

    @Test
    fun lostDaysOfDateAndNoneNorms() {
        val later = norm("l", NormDays.EveryDay, 2)
        val dates = norm("d", NormDays.Dates(setOf(monday)), 1)
        val lostDates = lostDays(dates, listOf(dates, later), monday) { false }
        assertEquals(emptySet<DayOfWeek>(), lostDates.weekdays)
        assertFalse(lostDates.lostToTraining)
        assertFalse(lostDates.lostToRest)
        assertEquals(0, lostDates.lostDates)

        val none = norm("n", NormDays.None, 1)
        val lostNone = lostDays(none, listOf(none, later), monday) { false }
        assertEquals(emptySet<DayOfWeek>(), lostNone.weekdays)
        assertFalse(lostNone.lostToTraining)
        assertFalse(lostNone.lostToRest)
        assertEquals(0, lostNone.lostDates)
    }

    @Test
    fun lostDaysToLaterEveryDayAndFullWeekNorms() {
        val everyDay = norm("e", NormDays.EveryDay, 1)
        val laterEveryDay = norm("e2", NormDays.EveryDay, 2)
        val lostToEveryDay = lostDays(everyDay, listOf(everyDay, laterEveryDay), monday) { false }
        assertTrue(lostToEveryDay.lostToTraining)
        assertTrue(lostToEveryDay.lostToRest)
        assertEquals(DayOfWeek.values().toSet(), lostToEveryDay.weekdays)

        val fullWeek = norm("w", NormDays.Weekdays(DayOfWeek.values().toSet()), 2)
        val lostToWeek = lostDays(everyDay, listOf(everyDay, fullWeek), monday) { false }
        assertTrue(lostToWeek.lostToTraining)
        assertTrue(lostToWeek.lostToRest)
        assertEquals(DayOfWeek.values().toSet(), lostToWeek.weekdays)
    }

    @Test
    fun lostDaysDatesSkipDaysLostToRest() {
        val trainingDay = LocalDate(2027, 1, 4)
        val restDay = LocalDate(2027, 1, 5)
        val today = LocalDate(2027, 1, 1)
        val everyDay = norm("e", NormDays.EveryDay, 1)
        val keepRest = norm("r", NormDays.ByTraining(training = false, rest = true), 2)
        val dates = norm("d", NormDays.Dates(setOf(trainingDay, restDay)), 3)
        val lost = lostDays(everyDay, listOf(everyDay, keepRest, dates), today) { it == trainingDay }
        assertTrue(lost.lostToRest)
        assertFalse(lost.lostToTraining)
        // The training day is not lost to the rest rule, the rest day is.
        assertEquals(1, lost.lostDates)
    }

    @Test
    fun weeklyClashFilterChecksEveryKindOfLaterNorm() {
        val other = norm("o", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 1)
        val candidate = norm("c", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 3)
        val trainingAll: (LocalDate) -> Boolean = { true }

        // A training rule that keeps rest days covers no Monday when every day is a
        // training day, so it does not block the shared weekday.
        val restThird = norm("r", NormDays.ByTraining(training = false, rest = true), 2)
        val withRest = clashes(listOf(restThird, other), candidate, trainingAll, monday)
        assertEquals(
            ClashDays.Weekdays(setOf(DayOfWeek.MONDAY)),
            withRest.first { it.norm.id == "o" }.days,
        )

        // A training rule that keeps training days but not rest days does not block
        // the shared weekday either: it keeps no rest Monday.
        val trainingOnlyThird = norm("to", NormDays.ByTraining(training = true, rest = false), 2)
        val withTrainingOnly = clashes(listOf(trainingOnlyThird, other), candidate, trainingAll, monday)
        assertEquals(
            ClashDays.Weekdays(setOf(DayOfWeek.MONDAY)),
            withTrainingOnly.first { it.norm.id == "o" }.days,
        )

        // A training rule that keeps every day blocks the shared weekday.
        val trainingThird = norm("t", NormDays.ByTraining(training = true, rest = true), 2)
        assertTrue(
            clashes(listOf(trainingThird, other), candidate, trainingAll, monday)
                .none { it.norm.id == "o" },
        )

        // An every day norm blocks it too.
        val everyDayThird = norm("e", NormDays.EveryDay, 2)
        assertTrue(
            clashes(listOf(everyDayThird, other), candidate, trainingAll, monday)
                .none { it.norm.id == "o" },
        )
    }

    @Test
    fun clashWhenAThirdNormTookTheTrainingDaysOfTheOtherByTrainingRule() {
        // The candidate and the other keep every day, an every day third norm with a
        // larger taken value owns the days of the other now.
        val other = norm("o", NormDays.ByTraining(training = true, rest = false), 1)
        val everyDayThird = norm("t", NormDays.EveryDay, 2)
        val candidate = norm("c", NormDays.EveryDay, 3)
        assertTrue(noClashWith(listOf(everyDayThird, other), candidate, trainingOnMonday, "o"))
    }

    @Test
    fun clashWhenAWeekdayNormDoesNotCoverEveryDayOfTheOtherTrainingRule() {
        // The weekday norm holds every Monday, but it does not count as covering
        // every day of the training rule, which has no training days to lose, so the
        // clash stays: the check without training days is conservative.
        val other = norm("o", NormDays.ByTraining(training = true, rest = false), 1)
        val weeklyThird = norm("w", NormDays.Weekdays(setOf(DayOfWeek.MONDAY)), 2)
        val candidate = norm("c", NormDays.EveryDay, 3)
        val result = clashes(listOf(weeklyThird, other), candidate, trainingOnMonday, monday)
        val clash = result.firstOrNull { it.norm.id == "o" }
        assertEquals(ClashDays.SomeDays(null), clash?.days)
    }

    @Test
    fun clashKeepsTheDateThatALaterNormOwnsOutOfTheList() {
        // A third date norm holds the same far date, so the other owns it no more.
        val far = monday.plusDays(70)
        val dateThird = norm("d", NormDays.Dates(setOf(far)), 2)
        val other = norm("o", NormDays.Dates(setOf(far)), 1)
        val candidate = norm("c", NormDays.Dates(setOf(far)), 3)
        assertTrue(noClashWith(listOf(dateThird, other), candidate, trainingOnTuesday, "o"))
    }

    @Test
    fun trainingRulesCheckEveryCombinationOfTrainingAndRestFlags() {
        val flags = listOf(
            NormDays.ByTraining(training = true, rest = true),
            NormDays.ByTraining(training = true, rest = false),
            NormDays.ByTraining(training = false, rest = true),
        )
        val owner = norm("own", NormDays.ByTraining(training = true, rest = true), 2)

        // rulesOverlap between two training rules: every combination of the flags.
        for (candidateDays in flags) {
            for (otherDays in flags) {
                val other = norm("o", otherDays, 1)
                val candidate = norm("c", candidateDays, 3)
                assertTrue(
                    noClashWith(listOf(owner, other), candidate, trainingOnTuesday, "o"),
                    "candidate $candidateDays, other $otherDays",
                )
            }
        }

        // losesEverySharedDay between two training rules: the third norm is asked first.
        for (thirdDays in flags) {
            for (otherDays in flags) {
                val third = norm("t", thirdDays, 2)
                val other = norm("o", otherDays, 1)
                val candidate = norm("c", NormDays.EveryDay, 3)
                assertTrue(
                    noClashWith(listOf(third, owner, other), candidate, trainingOnTuesday, "o"),
                    "third $thirdDays, other $otherDays",
                )
            }
        }
    }

    private fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)
}
