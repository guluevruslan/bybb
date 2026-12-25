package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.saveStableScreenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DayOfWeek
import java.util.Locale
import kotlin.test.Test

class ScheduleScreenshotTest {
    private val ru = Locale.forLanguageTag("ru")

    private val weekRu = ScheduleDraft(
        mode = ScheduleMode.WEEK,
        days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
        timed = true,
        minutes = 1140,
        reminder = ReminderChoice.HOUR_BEFORE,
    )

    private val monthRu = ScheduleDraft(
        mode = ScheduleMode.MONTH,
        dates = setOf(1, 15, 31),
        timed = false,
    )

    private val everyRu = ScheduleDraft(
        mode = ScheduleMode.EVERY,
        everyDays = 3,
        timed = true,
        minutes = 1140,
        reminder = ReminderChoice.HOUR_BEFORE,
    )

    private val daysRu = ScheduleDraft(
        mode = ScheduleMode.WEEK,
        days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
        timed = true,
        minutes = 1140,
        perDay = true,
        dayMinutes = mapOf(DayOfWeek.SATURDAY to 660),
        reminder = ReminderChoice.HOUR_BEFORE,
    )

    private val weekEn = ScheduleDraft(
        mode = ScheduleMode.WEEK,
        days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
        timed = true,
        minutes = 1140,
        reminder = ReminderChoice.HOUR_BEFORE,
    )

    @Composable
    private fun Screen(
        draft: ScheduleDraft,
        programName: String,
        backTitle: String = programName,
        sheet: ScheduleSheetState = ScheduleSheetState.None,
    ) {
        ScheduleScreen(
            draft = draft,
            sheet = sheet,
            backTitle = backTitle,
            programName = programName,
            onBack = {},
            onDraft = {},
            onSheet = {},
            onSave = {},
        )
    }

    @Test
    fun scheduleWeekRu() = screenshots("schedule-week-ru") {
        Screen(weekRu, "Ноги дома")
    }

    @Test
    fun scheduleMonthRu() = screenshots("schedule-month-ru") {
        Screen(monthRu, "Замеры силы")
    }

    @Test
    fun scheduleReminderRu() = screenshots("schedule-reminder-ru") {
        Screen(weekRu, "Ноги дома", sheet = ScheduleSheetState.Reminder)
    }

    @Test
    fun scheduleReminderOwnRu() = screenshots(
        name = "schedule-reminder-own-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.BIG_FONT),
    ) {
        Screen(
            monthRu.copy(
                reminder = ReminderChoice.OWN,
                ownTime = 480,
                ownDayBefore = true,
            ),
            "Замеры силы",
            sheet = ScheduleSheetState.Reminder,
        )
    }

    @Test
    fun scheduleNoneRu() = screenshots(
        name = "schedule-none-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Screen(ScheduleDraft(), "Ноги дома")
    }

    @Test
    fun scheduleEveryRu() = screenshots(
        name = "schedule-every-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Screen(everyRu, "Ноги дома")
    }

    @Test
    fun scheduleDaysRu() = screenshots(
        name = "schedule-days-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Screen(daysRu, "Ноги дома")
    }

    @Test
    fun scheduleEmptyRu() = screenshots(
        name = "schedule-empty-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Screen(ScheduleDraft(mode = ScheduleMode.WEEK), "Ноги дома")
    }

    @Test
    fun scheduleWeekEn() = screenshots(
        name = "schedule-week-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        Screen(weekEn, "Home legs")
    }

    @Test
    fun scheduleMonthEndRu() = withLocale(ru) {
        listOf(TestScreen.NARROW, TestScreen.LANDSCAPE, TestScreen.BIG_FONT).forEach { screen ->
            scrolledMonthScreenshot(screen)
        }
    }

    private fun scrolledMonthScreenshot(screen: TestScreen) {
        val scene = testScene(
            width = screen.width,
            height = screen.height,
            density = Density(1f, screen.fontScale),
        ) {
            BybbTheme(dark = screen.dark) {
                Screen(monthRu, "Замеры силы")
            }
        }
        try {
            scene.frame(FRAME_NANO)
            scene.frame(FRAME_NANO)
            val position = Offset(screen.width / 2f, screen.height / 2f)
            repeat(200) {
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = position,
                    scrollDelta = Offset(0f, 10f),
                )
                scene.frame(FRAME_NANO)
            }
            scene.sendPointerEvent(
                eventType = PointerEventType.Exit,
                position = Offset(-100f, -100f),
            )
            scene.frame(FRAME_NANO)
            var time = FRAME_NANO
            saveStableScreenshot("schedule-month-end-ru-${screen.name.lowercase()}.png") {
                time += 200_000_000L
                scene.frame(time)
            }
        } finally {
            scene.closeFrames()
        }
    }
}
