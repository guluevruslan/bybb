package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.screenshots
import kotlinx.datetime.DayOfWeek
import java.util.Locale
import kotlin.test.Test

class ScheduleScreenshotTest {
    private val offRu = ScheduleDraft(
        mode = ScheduleMode.WEEK,
        days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
        timed = true,
        minutes = 1140,
        reminder = ReminderChoice.OFF,
    )

    private val leadRu = ScheduleDraft(
        mode = ScheduleMode.WEEK,
        days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
        timed = true,
        minutes = 1140,
        reminder = ReminderChoice.LEAD,
        ownLead = 90,
    )

    private val anyRu = ScheduleDraft(
        mode = ScheduleMode.MONTH,
        dates = setOf(1, 15, 31),
        timed = false,
        reminder = ReminderChoice.AT,
        ownTime = 540,
    )

    private val lateRu = ScheduleDraft(
        mode = ScheduleMode.WEEK,
        days = setOf(DayOfWeek.TUESDAY),
        timed = true,
        minutes = 1140,
        reminder = ReminderChoice.AT,
        ownTime = 1200,
    )

    @Composable
    private fun Screen(
        draft: ScheduleDraft,
        programName: String,
        sheet: ScheduleSheetState = ScheduleSheetState.None,
    ) {
        ScheduleScreen(
            draft = draft,
            sheet = sheet,
            backTitle = programName,
            programName = programName,
            onBack = {},
            onDraft = {},
            onSheet = {},
            onSave = {},
        )
    }

    @Test
    fun scheduleOffRu() = screenshots(
        name = "schedule-off",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Screen(offRu, "Ноги дома")
    }

    @Test
    fun scheduleReminderLeadRu() = screenshots(
        name = "schedule-reminder-lead",
        screens = listOf(TestScreen.NORMAL, TestScreen.NARROW, TestScreen.BIG_FONT, TestScreen.NORMAL_DARK),
    ) {
        Screen(leadRu, "Ноги дома")
    }

    @Test
    fun scheduleReminderLeadEn() = screenshots(
        name = "schedule-reminder-lead-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Screen(leadRu, "Home legs")
    }

    @Test
    fun scheduleReminderAnyRu() = screenshots(
        name = "schedule-reminder-any",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Screen(anyRu, "Замеры силы")
    }

    @Test
    fun reminderLateRu() = screenshots(
        name = "reminder-late",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Screen(lateRu, "Ноги дома", sheet = ScheduleSheetState(ScheduleSheet.AT))
    }
}
