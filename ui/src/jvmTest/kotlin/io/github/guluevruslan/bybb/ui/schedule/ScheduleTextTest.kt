package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class ScheduleTextTest {
    @Test
    fun reminderTextRussian() {
        val expected = listOf(
            ScheduleDraft(timed = true, reminder = ReminderChoice.OFF) to "",
            ScheduleDraft(timed = false, reminder = ReminderChoice.OFF) to "",
            ScheduleDraft(timed = true, reminder = ReminderChoice.LEAD, ownLead = 90) to "За 1 ч 30 мин",
            ScheduleDraft(timed = true, reminder = ReminderChoice.LEAD, ownLead = 60) to "За 1 ч",
            ScheduleDraft(timed = true, reminder = ReminderChoice.LEAD, ownLead = 30) to "За 30 мин",
            ScheduleDraft(timed = true, reminder = ReminderChoice.LEAD, ownLead = 1) to "За 1 мин",
            ScheduleDraft(timed = true, reminder = ReminderChoice.LEAD, ownLead = 0) to "За 1 мин",
            ScheduleDraft(timed = false, reminder = ReminderChoice.AT, ownTime = 540) to "9:00",
            ScheduleDraft(timed = false, reminder = ReminderChoice.AT, ownTime = 545) to "9:05",
            ScheduleDraft(timed = true, reminder = ReminderChoice.AT, ownTime = 1140) to "19:00",
        )
        withLocale(Ru) {
            expected.forEach { (draft, text) ->
                assertEquals(text, collectReminder(draft), "Wrong reminder for $draft")
            }
        }
    }

    @Test
    fun reminderTextEnglish() {
        val expected = listOf(
            ScheduleDraft(timed = true, reminder = ReminderChoice.OFF) to "",
            ScheduleDraft(timed = true, reminder = ReminderChoice.LEAD, ownLead = 90) to "1 h 30 min before",
            ScheduleDraft(timed = true, reminder = ReminderChoice.LEAD, ownLead = 60) to "1 h before",
            ScheduleDraft(timed = true, reminder = ReminderChoice.LEAD, ownLead = 30) to "30 min before",
            ScheduleDraft(timed = true, reminder = ReminderChoice.LEAD, ownLead = 1) to "1 min before",
            ScheduleDraft(timed = false, reminder = ReminderChoice.AT, ownTime = 540) to "9:00",
            ScheduleDraft(timed = false, reminder = ReminderChoice.AT, ownTime = 545) to "9:05",
        )
        withLocale(Locale.ENGLISH) {
            expected.forEach { (draft, text) ->
                assertEquals(text, collectReminder(draft), "Wrong reminder for $draft")
            }
        }
    }

    private fun collectReminder(draft: ScheduleDraft): String =
        collect { reminderText(draft) }

    private fun collect(content: @Composable () -> String): String {
        var result: String? = null
        val scene = testScene(width = 1, height = 1) {
            result = content()
        }
        try {
            scene.frame()
        } finally {
            scene.closeFrames()
        }
        return requireNotNull(result) { "Composable did not run" }
    }

    private companion object {
        val Ru: Locale = Locale.forLanguageTag("ru")
    }
}
