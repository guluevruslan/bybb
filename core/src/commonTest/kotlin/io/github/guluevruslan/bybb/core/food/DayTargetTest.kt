package io.github.guluevruslan.bybb.core.food

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DayTargetTest {
    private val macros = Macros(100, 50, 100)
    private val otherMacros = Macros(150, 60, 200)

    private val norm = Norm(
        id = "n1",
        name = "Every day",
        color = 0x1F3FD6,
        macros = macros,
        mealListId = "list",
        days = NormDays.EveryDay,
        taken = 1,
    )

    private val saved = SavedDay.WithNorm(SavedNorm("Old norm", 0xC4232A, otherMacros))
    private val savedSnapshot = DayTarget(null, "Old norm", 0xC4232A, otherMacros)
    private val normTarget = DayTarget("n1", "Every day", 0x1F3FD6, macros)

    private val today = LocalDate(2026, 12, 25)
    private val past = LocalDate(2026, 12, 20)
    private val future = LocalDate(2026, 12, 30)

    private val isTraining: (LocalDate) -> Boolean = { false }

    @Test
    fun choiceWithoutNormWins() {
        assertNull(
            resolveDay(past, today, DayChoice.WithoutNorm, null, listOf(norm), isTraining, counting = true),
        )
        assertNull(
            resolveDay(today, today, DayChoice.WithoutNorm, null, listOf(norm), isTraining, counting = true),
        )
    }

    @Test
    fun choiceByNormIdWins() {
        val target = resolveDay(
            day = today,
            today = today,
            choice = DayChoice.Norm("n1"),
            saved = null,
            norms = listOf(norm),
            isTraining = isTraining,
            counting = false,
        )
        assertEquals(normTarget, target)
    }

    @Test
    fun pastDaySnapshotWinsOverChoice() {
        assertEquals(
            savedSnapshot,
            resolveDay(past, today, DayChoice.Norm("n1"), saved, listOf(norm), isTraining, counting = false),
        )
        // A saved "no norm" wins over a choice too.
        assertNull(
            resolveDay(past, today, DayChoice.Norm("n1"), SavedDay.NoNorm, listOf(norm), isTraining, counting = true),
        )
    }

    @Test
    fun savedNoNormKeepsPastDayEmptyWhenCountingIsOn() {
        assertNull(
            resolveDay(past, today, null, SavedDay.NoNorm, listOf(norm), isTraining, counting = true),
        )
        assertNull(
            resolveDay(past, today, DayChoice.WithoutNorm, SavedDay.NoNorm, listOf(norm), isTraining, counting = true),
        )
    }

    @Test
    fun missingChosenNormFallsThrough() {
        // Past day with a snapshot keeps it.
        assertEquals(
            savedSnapshot,
            resolveDay(past, today, DayChoice.Norm("gone"), saved, listOf(norm), isTraining, counting = true),
        )
        // Past day without a snapshot falls to the owner when counting is on.
        assertEquals(
            normTarget,
            resolveDay(past, today, DayChoice.Norm("gone"), null, listOf(norm), isTraining, counting = true),
        )
        // Today falls to the owner when counting is on.
        assertEquals(
            normTarget,
            resolveDay(today, today, DayChoice.Norm("gone"), saved, listOf(norm), isTraining, counting = true),
        )
        // Otherwise no norm.
        assertNull(resolveDay(today, today, DayChoice.Norm("gone"), null, listOf(norm), isTraining, counting = false))
    }

    @Test
    fun pastDayUsesSavedSnapshot() {
        assertEquals(
            savedSnapshot,
            resolveDay(past, today, null, saved, listOf(norm), isTraining, counting = true),
        )
        // Without a snapshot the past day falls to the owner when counting.
        assertEquals(
            normTarget,
            resolveDay(past, today, null, null, listOf(norm), isTraining, counting = true),
        )
        assertNull(resolveDay(past, today, null, null, listOf(norm), isTraining, counting = false))
    }

    @Test
    fun todayAndFutureIgnoreSavedSnapshot() {
        assertEquals(
            normTarget,
            resolveDay(today, today, null, saved, listOf(norm), isTraining, counting = true),
        )
        assertEquals(
            normTarget,
            resolveDay(future, today, null, saved, listOf(norm), isTraining, counting = true),
        )
        // A saved "no norm" of the past does not hide today's owner either.
        assertEquals(
            normTarget,
            resolveDay(today, today, null, SavedDay.NoNorm, listOf(norm), isTraining, counting = true),
        )
    }

    @Test
    fun countingOffMeansNoNorm() {
        assertNull(resolveDay(today, today, null, null, listOf(norm), isTraining, counting = false))
        assertNull(resolveDay(future, today, null, saved, listOf(norm), isTraining, counting = false))
    }

    @Test
    fun noOwnerMeansNoNorm() {
        val none = norm.copy(days = NormDays.None)
        assertNull(resolveDay(today, today, null, null, listOf(none), isTraining, counting = true))
    }
}
