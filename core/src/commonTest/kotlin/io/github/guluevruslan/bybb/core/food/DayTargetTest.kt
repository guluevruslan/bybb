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
        assertNull(resolveDay(past, today, DayChoice.WithoutNorm, null, listOf(norm), isTraining))
        assertNull(resolveDay(today, today, DayChoice.WithoutNorm, null, listOf(norm), isTraining))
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
        )
        assertEquals(normTarget, target)
    }

    @Test
    fun pastDaySnapshotWinsOverChoice() {
        assertEquals(
            savedSnapshot,
            resolveDay(past, today, DayChoice.Norm("n1"), saved, listOf(norm), isTraining),
        )
        // A saved "no norm" wins over a choice too.
        assertNull(resolveDay(past, today, DayChoice.Norm("n1"), SavedDay.NoNorm, listOf(norm), isTraining))
    }

    @Test
    fun savedNoNormKeepsPastDayEmpty() {
        assertNull(resolveDay(past, today, null, SavedDay.NoNorm, listOf(norm), isTraining))
        assertNull(resolveDay(past, today, DayChoice.WithoutNorm, SavedDay.NoNorm, listOf(norm), isTraining))
    }

    @Test
    fun missingChosenNormFallsThrough() {
        // Past day with a snapshot keeps it.
        assertEquals(
            savedSnapshot,
            resolveDay(past, today, DayChoice.Norm("gone"), saved, listOf(norm), isTraining),
        )
        // Past day without a snapshot falls to the owner.
        assertEquals(
            normTarget,
            resolveDay(past, today, DayChoice.Norm("gone"), null, listOf(norm), isTraining),
        )
        // Today falls to the owner.
        assertEquals(
            normTarget,
            resolveDay(today, today, DayChoice.Norm("gone"), saved, listOf(norm), isTraining),
        )
        // A missing norm with no owner means no norm.
        assertNull(resolveDay(today, today, DayChoice.Norm("gone"), null, emptyList(), isTraining))
    }

    @Test
    fun pastDayUsesSavedSnapshot() {
        assertEquals(
            savedSnapshot,
            resolveDay(past, today, null, saved, listOf(norm), isTraining),
        )
        // Without a snapshot the past day falls to the owner.
        assertEquals(
            normTarget,
            resolveDay(past, today, null, null, listOf(norm), isTraining),
        )
        // With no norms the past day has no norm.
        assertNull(resolveDay(past, today, null, null, emptyList(), isTraining))
    }

    @Test
    fun todayAndFutureIgnoreSavedSnapshot() {
        assertEquals(
            normTarget,
            resolveDay(today, today, null, saved, listOf(norm), isTraining),
        )
        assertEquals(
            normTarget,
            resolveDay(future, today, null, saved, listOf(norm), isTraining),
        )
        // A saved "no norm" of the past does not hide today's owner either.
        assertEquals(
            normTarget,
            resolveDay(today, today, null, SavedDay.NoNorm, listOf(norm), isTraining),
        )
    }

    @Test
    fun noNormsMeansNoNorm() {
        assertNull(resolveDay(today, today, null, null, emptyList(), isTraining))
        assertNull(resolveDay(future, today, null, saved, emptyList(), isTraining))
    }

    @Test
    fun noOwnerMeansNoNorm() {
        val none = norm.copy(days = NormDays.None)
        assertNull(resolveDay(today, today, null, null, listOf(none), isTraining))
    }
}
