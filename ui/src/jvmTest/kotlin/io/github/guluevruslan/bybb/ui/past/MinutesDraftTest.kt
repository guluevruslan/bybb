package io.github.guluevruslan.bybb.ui.past

import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.ui.log.LogDraft
import io.github.guluevruslan.bybb.ui.log.LogField
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MinutesDraftTest {
    @Test
    fun stepsRoundToMultiplesOfFiveAndNeverBelowOne() {
        var draft = MinutesDraft.of(6)
        draft = draft.minus()
        assertEquals(5, draft.value)
        draft = draft.minus()
        assertEquals(1, draft.value)
        draft = draft.plus()
        assertEquals(5, draft.value)
        draft = draft.plus()
        assertEquals(10, draft.value)

        assertEquals(5, MinutesDraft.of(null).plus().value)
        assertEquals(1, MinutesDraft.of(null).minus().value)
        assertEquals(1, MinutesDraft.of(1).minus().value)
        assertEquals(1000, MinutesDraft.of(1000).plus().value)
        assertEquals(1000, MinutesDraft.of(996).plus().value)
        assertEquals(995, MinutesDraft.of(999).minus().value)
        assertEquals(1, MinutesDraft.of(0).value)
        assertEquals(1000, MinutesDraft.of(1001).value)
    }

    @Test
    fun typingReplacesAndEraseWalksBackToInvalid() {
        val typed = MinutesDraft.of(61).digit('5').digit('0')
        assertEquals(50, typed.value)
        assertEquals("50", typed.text())
        val erased = typed.erase()
        assertEquals(5, erased.value)
        assertEquals("5", erased.text())
        val empty = erased.erase()
        assertNull(empty.value)
        assertFalse(empty.valid)
        assertEquals("0", empty.text())
        // Zero is not accepted; the next nonzero digit starts a fresh value.
        assertNull(empty.digit('0').value)
        assertEquals(7, empty.digit('7').value)
        assertTrue(MinutesDraft.of(5).valid)
        assertEquals("61", MinutesDraft.of(61).text())
        assertEquals("0", MinutesDraft.of(null).text())
    }

    @Test
    fun minutesDraftInsideLogDraftUsesTheWholeMinuteRules() {
        val draft = LogDraft(
            itemId = "w1",
            kind = SetKind.REPS,
            weightStepGrams = null,
            values = SetValues(),
            minutes = MinutesDraft.of(61),
        )
        assertEquals("61", draft.text(LogField.SECOND))
        assertNull(draft.problem)
        val open = draft.open(LogField.SECOND)
        assertEquals(LogField.SECOND, open.field)
        assertEquals(open, open.open(LogField.FIRST))

        val stepped = draft.plus(LogField.SECOND)
        assertEquals(65, stepped.minutes?.value)
        assertEquals(60, stepped.minus(LogField.SECOND).minutes?.value)

        val typed = draft.open(LogField.SECOND).digit('7').digit('0')
        assertEquals(70, typed.minutes?.value)
        assertEquals("70", typed.text(LogField.SECOND))
        // The separator does nothing for minutes.
        assertEquals(typed, typed.separator())
        val closed = typed.next()
        assertNull(closed.field)
        assertEquals(70, closed.minutes?.value)
        assertEquals(typed.copy(field = null), closed)

        val invalid = draft.open(LogField.SECOND).erase().erase()
        assertNull(invalid.minutes?.value)
        assertEquals(LogField.SECOND, invalid.problem)
    }
}
