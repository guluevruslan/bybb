package io.github.guluevruslan.bybb.core.input

import io.github.guluevruslan.bybb.core.format.WeightUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NumberDraftTest {
    @Test
    fun typingAfterPrefilledReplacesItAndFormatsWeight() {
        val draft = NumberDraft.weight(60_000)
            .digit('6')
            .digit('1')
            .separator()
            .digit('2')
            .digit('5')
            .digit('7')
        assertEquals("61.25", draft.text)
        assertEquals(61_250, draft.value)
    }

    @Test
    fun eraseOnPrefilledRemovesLastDigit() {
        val draft = NumberDraft.weight(60_000).erase()
        assertEquals("6", draft.text)
        assertEquals(6_000, draft.value)

        val appended = draft.digit('1')
        assertEquals("61", appended.text)
        assertEquals(61_000, appended.value)
    }

    @Test
    fun eraseToEmptyAndTypeAgain() {
        val draft = NumberDraft.weight(60_000).erase().erase()
        assertEquals("", draft.text)
        assertNull(draft.value)
        assertEquals(5_000, draft.digit('5').value)
    }

    @Test
    fun stepAddsExactGrams() {
        val draft = NumberDraft.weight(61_250).plus(2_500)
        assertEquals(63_750, draft.value)
        assertEquals("63.75", draft.text)

        val back = draft.minus(2_500)
        assertEquals(61_250, back.value)
        assertEquals("61.25", back.text)
    }

    @Test
    fun stepStopsAtLimits() {
        assertEquals(1_000_000, NumberDraft.weight(999_900).plus(5_000).value)
        assertEquals("1000", NumberDraft.weight(999_900).plus(5_000).text)
        assertEquals(0, NumberDraft.weight(1_000).minus(5_000).value)
        assertEquals("0", NumberDraft.weight(1_000).minus(5_000).text)
        assertEquals(2_500, NumberDraft.weight(null).plus(2_500).value)
        assertEquals(1000, NumberDraft.reps(999).plus(5).value)
        assertEquals(1, NumberDraft.reps(5).minus(10).value)
    }

    @Test
    fun weightRejectsValuesThatBreakLimits() {
        val atMax = NumberDraft.weight().digit('1').digit('0').digit('0').digit('0')
        assertEquals("1000", atMax.text)
        assertEquals(1_000_000, atMax.value)
        val overMax = atMax.digit('1')
        assertEquals("1000", overMax.text)
        assertEquals(1_000_000, overMax.value)

        val withDecimals = NumberDraft.weight()
            .digit('6').digit('1').separator().digit('2').digit('5')
        assertEquals("61.25", withDecimals.text)
        assertEquals(61_250, withDecimals.value)
        val thirdDecimal = withDecimals.digit('7')
        assertEquals("61.25", thirdDecimal.text)
        assertEquals(61_250, thirdDecimal.value)
    }

    @Test
    fun secondSeparatorIsIgnored() {
        val draft = NumberDraft.weight(60_000).separator().separator().digit('5')
        assertEquals("0.5", draft.text)
        assertEquals(500, draft.value)
        val draft2 = NumberDraft.weight(60_000).separator().digit('5').separator()
        assertEquals("0.5", draft2.text)
        val typed = NumberDraft.weight().digit('6').digit('0').separator().separator().digit('5')
        assertEquals("60.5", typed.text)
        assertEquals(60_500, typed.value)
    }

    @Test
    fun separatorOnPrefilledStartsNewNumber() {
        val draft = NumberDraft.weight(60_000).separator().digit('5')
        assertEquals("0.5", draft.text)
        assertEquals(500, draft.value)
    }

    @Test
    fun separatorOnEmptyStartsZero() {
        val draft = NumberDraft.weight(null).separator().digit('5')
        assertEquals("0.5", draft.text)
        assertEquals(500, draft.value)

        val erased = NumberDraft.weight(60_000).erase().erase().separator().digit('5')
        assertEquals("0.5", erased.text)
        assertEquals(500, erased.value)
    }

    @Test
    fun eraseThenTypeWholeNumberWithSeparator() {
        val draft = NumberDraft.weight(60_000)
            .erase()
            .erase()
            .digit('6')
            .digit('0')
            .separator()
            .digit('5')
        assertEquals("60.5", draft.text)
        assertEquals(60_500, draft.value)
    }

    @Test
    fun secondsDraftLimits() {
        val zero = NumberDraft.seconds().digit('0')
        assertEquals("", zero.text)
        assertNull(zero.value)
        assertEquals(1, NumberDraft.seconds(0).value)
        assertEquals("1", NumberDraft.seconds(0).text)

        val typed = NumberDraft.seconds().digit('8').digit('6').digit('4').digit('0').digit('0')
        assertEquals("86400", typed.text)
        assertEquals(86_400, typed.value)
        assertEquals(86_400, NumberDraft.seconds(86_400).value)
        assertEquals("86400", NumberDraft.seconds(86_400).text)
        assertEquals(86_400, NumberDraft.seconds(90_000).value)
        assertEquals("86400", NumberDraft.seconds(86_400).digit('0').text)
        assertEquals(86_400, NumberDraft.seconds(86_400).plus(100).value)
        assertEquals(1, NumberDraft.seconds(1).minus(100).value)
    }

    @Test
    fun secondsDraftRejectsSeparator() {
        val draft = NumberDraft.seconds(10).separator()
        assertEquals("10", draft.text)
        assertEquals(10, draft.value)
    }

    @Test
    fun metersDraftLimits() {
        val zero = NumberDraft.meters().digit('0')
        assertEquals("", zero.text)
        assertNull(zero.value)
        assertEquals(1, NumberDraft.meters(0).value)
        assertEquals("1", NumberDraft.meters(0).text)

        val atMax = NumberDraft.meters()
            .digit('1').digit('0').digit('0').digit('0').digit('0').digit('0').digit('0')
        assertEquals("1000000", atMax.text)
        assertEquals(1_000_000, atMax.value)
        val overMax = atMax.digit('0')
        assertEquals("1000000", overMax.text)
        assertEquals(1_000_000, overMax.value)
        assertEquals(1_000_000, NumberDraft.meters(1_000_000).plus(100).value)
        assertEquals(1, NumberDraft.meters(1).minus(100).value)
        assertEquals("1000000", NumberDraft.meters(2_000_000).text)
    }

    @Test
    fun separatorIgnoredForReps() {
        val draft = NumberDraft.reps(10).separator()
        assertEquals("10", draft.text)
        assertEquals(10, draft.value)
        assertEquals(10, draft.digit(',').value)
        assertEquals(10, draft.digit('.').value)
    }

    @Test
    fun repsRejectZeroAndLimits() {
        val zero = NumberDraft.reps(10).digit('0')
        assertEquals("10", zero.text)
        assertEquals(10, zero.value)

        val typed = NumberDraft.reps(10).digit('1').digit('0').digit('0').digit('0').digit('0')
        assertEquals("1000", typed.text)
        assertEquals(1000, typed.value)

        val emptyZero = NumberDraft.reps().digit('0')
        assertEquals("", emptyZero.text)
        assertNull(emptyZero.value)
    }

    @Test
    fun weightZeroAndLeadingZeros() {
        val zero = NumberDraft.weight(60_000).digit('0')
        assertEquals("0", zero.text)
        assertEquals(0, zero.value)
        assertEquals("5", zero.digit('5').text)
        assertEquals(5_000, zero.digit('5').value)
    }

    @Test
    fun stepAfterTypingReplacesOnNextDigit() {
        val stepped = NumberDraft.weight(60_000).plus(2_500)
        assertEquals("62.5", stepped.text)
        val typed = stepped.digit('7')
        assertEquals("7", typed.text)
        assertEquals(7_000, typed.value)
    }

    @Test
    fun poundsDraftShowsHundredthsAndReturnsGrams() {
        val typed = NumberDraft.weight(null, WeightUnit.LB)
            .digit('1').digit('3').digit('5')
        assertEquals("135", typed.text)
        assertEquals(61_235, typed.value)

        val stored = NumberDraft.weight(60_000, WeightUnit.LB)
        assertEquals("132.28", stored.text)
        assertEquals(60_001, stored.value)
    }

    @Test
    fun poundsDraftStepsInHundredthsOfAPound() {
        val start = NumberDraft.weight(null, WeightUnit.LB)
            .digit('1').digit('3').digit('5')
        val up = start.plus(2_268)
        assertEquals("140", up.text)
        assertEquals(63_503, up.value)

        var draft = start
        repeat(100) { draft = draft.plus(2_268) }
        repeat(100) { draft = draft.minus(2_268) }
        assertEquals("135", draft.text)
        assertEquals(61_235, draft.value)
    }

    @Test
    fun kilogramsValueSteppedInPoundsDoesNotSnap() {
        val draft = NumberDraft.weight(60_000, WeightUnit.LB).plus(2_268)
        assertEquals("137.28", draft.text)
        assertEquals(62_269, draft.value)
    }

    @Test
    fun poundsDraftChecksTheRangeInGrams() {
        val max = NumberDraft.weight(null, WeightUnit.LB)
            .digit('2').digit('2').digit('0').digit('4')
            .separator().digit('6').digit('2')
        assertEquals("2204.62", max.text)
        assertEquals(999_999, max.value)
        assertEquals("2204.62", max.digit('3').text)
        val over = NumberDraft.weight(null, WeightUnit.LB)
            .digit('2').digit('2').digit('0').digit('5')
        assertEquals("220", over.text)
        assertEquals(99_790, over.value)
    }
}
