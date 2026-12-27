package io.github.guluevruslan.bybb.core.intake

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IntakeReminderTest {
    @Test
    fun repeatLimits() {
        assertFailsWith<IllegalArgumentException> { ReminderMode.Repeat(0) }
        assertFailsWith<IllegalArgumentException> { ReminderMode.Repeat(-15) }
        assertFailsWith<IllegalArgumentException> { ReminderMode.Repeat(14) }
        assertFailsWith<IllegalArgumentException> { ReminderMode.Repeat(16) }
        assertFailsWith<IllegalArgumentException> { ReminderMode.Repeat(721) }
        assertFailsWith<IllegalArgumentException> { ReminderMode.Repeat(730) }
        assertFailsWith<IllegalArgumentException> { ReminderMode.Repeat(22) }
        assertEquals(15, ReminderMode.Repeat(15).minutes)
        assertEquals(30, ReminderMode.Repeat(30).minutes)
        assertEquals(720, ReminderMode.Repeat(720).minutes)
        assertEquals(ReminderMode.Once, ReminderMode.Once)
        assertEquals(ReminderMode.Repeat(45), ReminderMode.Repeat(45))
    }

    @Test
    fun reminderDefaults() {
        val reminder = IntakeReminder()
        assertEquals(false, reminder.on)
        assertEquals(null, reminder.mode)
        assertEquals(false, reminder.nightRepeats)
        assertEquals(false, reminder.showName)
        assertEquals(
            IntakeReminder(
                on = false,
                mode = ReminderMode.Repeat(60),
                nightRepeats = true,
                showName = true,
            ),
            IntakeReminder(false, ReminderMode.Repeat(60), true, true),
        )
    }
}
