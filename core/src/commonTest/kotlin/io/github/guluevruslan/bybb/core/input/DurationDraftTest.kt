package io.github.guluevruslan.bybb.core.input

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DurationDraftTest {
    @Test
    fun emptyShowsZero() {
        val draft = DurationDraft.of()
        assertEquals("0:00", draft.text)
        assertNull(draft.value)
        assertEquals(draft, draft.erase())
    }

    @Test
    fun initialValueIsCoerced() {
        assertEquals("1:15", DurationDraft.of(75).text)
        assertEquals(75, DurationDraft.of(75).value)
        assertEquals("0:01", DurationDraft.of(0).text)
        assertEquals(1, DurationDraft.of(0).value)
        assertEquals("0:01", DurationDraft.of(-5).text)
        assertEquals(1, DurationDraft.of(-5).value)
        assertEquals("1440:00", DurationDraft.of(86_400).text)
        assertEquals(86_400, DurationDraft.of(86_400).value)
        assertEquals("1440:00", DurationDraft.of(100_000).text)
        assertEquals(86_400, DurationDraft.of(100_000).value)
    }

    @Test
    fun minutesMayExceedFiftyNine() {
        val draft = DurationDraft.of(3_725)
        assertEquals("62:05", draft.text)
        assertEquals(3_725, draft.value)
    }

    @Test
    fun digitsFillFromTheRight() {
        val one = DurationDraft.of().digit('1')
        assertEquals("0:01", one.text)
        assertEquals(1, one.value)

        val thirteen = one.digit('3')
        assertEquals("0:13", thirteen.text)
        assertEquals(13, thirteen.value)

        val ninety = thirteen.digit('0')
        assertEquals("1:30", ninety.text)
        assertEquals(90, ninety.value)
    }

    @Test
    fun typedNinetyStaysUnnormalised() {
        val draft = DurationDraft.of().digit('9').digit('0')
        assertEquals("0:90", draft.text)
        assertEquals(90, draft.value)
    }

    @Test
    fun firstDigitAfterInitialValueReplacesIt() {
        val draft = DurationDraft.of(75).digit('5')
        assertEquals("0:05", draft.text)
        assertEquals(5, draft.value)
    }

    @Test
    fun firstDigitAfterStepReplacesValue() {
        val stepped = DurationDraft.of(75).plus(10)
        assertEquals("1:25", stepped.text)
        val typed = stepped.digit('9')
        assertEquals("0:09", typed.text)
        assertEquals(9, typed.value)
    }

    @Test
    fun leadingZerosAreDropped() {
        val zero = DurationDraft.of().digit('0')
        assertEquals("0:00", zero.text)
        assertNull(zero.value)
        val typed = zero.digit('0').digit('5')
        assertEquals("0:05", typed.text)
        assertEquals(5, typed.value)

        val replaced = DurationDraft.of(75).digit('0')
        assertEquals("0:00", replaced.text)
        assertNull(replaced.value)
        assertEquals(7, replaced.digit('7').value)
    }

    @Test
    fun lettersAndOtherCharactersAreIgnored() {
        val draft = DurationDraft.of().digit('a').digit(' ').digit('1').digit(':').digit('x')
        assertEquals("0:01", draft.text)
        assertEquals(1, draft.value)
        val initial = DurationDraft.of(75).digit(',')
        assertEquals("1:15", initial.text)
        assertEquals(75, initial.value)
    }

    @Test
    fun eraseFromInitialValueWalksDownToEmpty() {
        val first = DurationDraft.of(75).erase()
        assertEquals("0:11", first.text)
        assertEquals(11, first.value)

        val second = first.erase()
        assertEquals("0:01", second.text)
        assertEquals(1, second.value)

        val empty = second.erase()
        assertEquals("0:00", empty.text)
        assertNull(empty.value)
        assertEquals(empty, empty.erase())
    }

    @Test
    fun eraseFromInitialWithoutLeadingZeros() {
        val draft = DurationDraft.of(5)
        assertEquals("0:05", draft.text)
        val erased = draft.erase()
        assertEquals("0:00", erased.text)
        assertNull(erased.value)
    }

    @Test
    fun eraseTypedDigits() {
        val draft = DurationDraft.of().digit('1').digit('3').digit('0')
        assertEquals("1:30", draft.text)
        val back = draft.erase()
        assertEquals("0:13", back.text)
        assertEquals(13, back.value)
        val one = back.erase()
        assertEquals("0:01", one.text)
        assertEquals(1, one.value)
        val empty = one.erase()
        assertEquals("0:00", empty.text)
        assertNull(empty.value)
        assertEquals(empty, empty.erase())
    }

    @Test
    fun limitAtMaxSecondsAndNextDigitIgnored() {
        val digits = listOf('1', '4', '4', '0', '0', '0')
        var draft = DurationDraft.of()
        for (c in digits) draft = draft.digit(c)
        assertEquals("1440:00", draft.text)
        assertEquals(86_400, draft.value)

        val next = draft.digit('0')
        assertEquals("1440:00", next.text)
        assertEquals(86_400, next.value)
    }

    @Test
    fun digitExceedingMaxSecondsIsIgnored() {
        var draft = DurationDraft.of()
        for (c in "144000") draft = draft.digit(c)
        val over = draft.digit('1')
        assertEquals(86_400, over.value)

        val tooBig = DurationDraft.of().digit('9').digit('9')
        assertEquals("0:99", tooBig.text)
        assertEquals(99, tooBig.value)
    }

    @Test
    fun sixDigitsMaximum() {
        val draft = DurationDraft.of()
            .digit('1').digit('0').digit('0').digit('0').digit('0').digit('0')
        assertEquals("1000:00", draft.text)
        assertEquals(60_000, draft.value)
    }

    @Test
    fun plusAndMinusAtLimits() {
        assertEquals(1, DurationDraft.of(1).minus(10).value)
        assertEquals("0:01", DurationDraft.of(1).minus(10).text)
        assertEquals(86_400, DurationDraft.of(86_400).plus(100).value)
        assertEquals("1440:00", DurationDraft.of(86_400).plus(100).text)
        assertEquals(1, DurationDraft.of().minus(5).value)
        assertEquals("0:01", DurationDraft.of().minus(5).text)
        assertEquals(30, DurationDraft.of().plus(30).value)
        assertEquals("0:30", DurationDraft.of().plus(30).text)
    }

    @Test
    fun plusAndMinusDoNotOverflow() {
        assertEquals(86_400, DurationDraft.of(75).plus(Int.MAX_VALUE).value)
        assertEquals(1, DurationDraft.of(75).minus(Int.MAX_VALUE).value)
        assertEquals(86_400, DurationDraft.of().minus(Int.MIN_VALUE).value)
        assertEquals(1, DurationDraft.of().plus(Int.MIN_VALUE).value)
    }

    @Test
    fun stepNormalisesAndEraseStartsFromShownText() {
        val stepped = DurationDraft.of().digit('9').digit('0').plus(30)
        assertEquals("2:00", stepped.text)
        assertEquals(120, stepped.value)
        val erased = stepped.erase()
        assertEquals("0:20", erased.text)
        assertEquals(20, erased.value)
    }
}
