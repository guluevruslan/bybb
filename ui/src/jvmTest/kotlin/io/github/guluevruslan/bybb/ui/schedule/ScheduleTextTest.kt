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
            ScheduleDraft(timed = true, reminder = ReminderChoice.HOUR_BEFORE) to "За 1 час",
            ScheduleDraft(timed = true, reminder = ReminderChoice.HALF_HOUR_BEFORE) to "За 30 минут",
            ScheduleDraft(timed = true, reminder = ReminderChoice.AT_START) to "В начале",
            ScheduleDraft(timed = false, reminder = ReminderChoice.MORNING) to "Утром, в 9:00",
            ScheduleDraft(timed = false, reminder = ReminderChoice.EVENING) to "Накануне, в 20:00",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OFF) to "Не напоминать",
            ScheduleDraft(timed = false, reminder = ReminderChoice.OFF) to "Не напоминать",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OWN, ownLead = 90) to "За 1 ч 30 мин",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OWN, ownLead = 60) to "За 1 ч",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OWN, ownLead = 30) to "За 30 мин",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OWN, ownLead = 1) to "За 1 мин",
            ScheduleDraft(timed = false, reminder = ReminderChoice.OWN, ownTime = 480) to "В тот же день в 8:00",
            ScheduleDraft(timed = false, reminder = ReminderChoice.OWN, ownTime = 545) to "В тот же день в 9:05",
            ScheduleDraft(timed = false, reminder = ReminderChoice.OWN, ownTime = 1290, ownDayBefore = true) to
                "Накануне в 21:30",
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
            ScheduleDraft(timed = true, reminder = ReminderChoice.HOUR_BEFORE) to "1 hour before",
            ScheduleDraft(timed = true, reminder = ReminderChoice.HALF_HOUR_BEFORE) to "30 minutes before",
            ScheduleDraft(timed = true, reminder = ReminderChoice.AT_START) to "At the start",
            ScheduleDraft(timed = false, reminder = ReminderChoice.MORNING) to "In the morning, at 9:00",
            ScheduleDraft(timed = false, reminder = ReminderChoice.EVENING) to "The day before, at 20:00",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OFF) to "Do not remind",
            ScheduleDraft(timed = false, reminder = ReminderChoice.OFF) to "Do not remind",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OWN, ownLead = 90) to "1 h 30 min before",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OWN, ownLead = 60) to "1 h before",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OWN, ownLead = 30) to "30 min before",
            ScheduleDraft(timed = true, reminder = ReminderChoice.OWN, ownLead = 1) to "1 min before",
            ScheduleDraft(timed = false, reminder = ReminderChoice.OWN, ownTime = 480) to "On the day at 8:00",
            ScheduleDraft(timed = false, reminder = ReminderChoice.OWN, ownTime = 545) to "On the day at 9:05",
            ScheduleDraft(timed = false, reminder = ReminderChoice.OWN, ownTime = 1290, ownDayBefore = true) to
                "The day before at 21:30",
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
