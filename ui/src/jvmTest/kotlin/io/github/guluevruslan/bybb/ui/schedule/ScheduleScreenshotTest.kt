package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.saveStableScreenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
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
    fun reminderLateRu() = withLocale(Locale.forLanguageTag("ru")) {
        val screen = TestScreen.NORMAL
        val scene = testScene(
            width = screen.width,
            height = screen.height,
            density = Density(1f, screen.fontScale),
        ) {
            BybbTheme(dark = screen.dark) {
                Screen(lateRu, "Ноги дома", sheet = ScheduleSheetState(ScheduleSheet.AT))
            }
        }
        try {
            var time = 1_000_000_000L
            var pointerTime = 1_000L
            fun frame(stepNanos: Long = 16_000_000L) {
                time += stepNanos
                scene.frame(time)
            }
            repeat(3) { frame() }
            // The sheet opens at 18:00, one hour before the start: drag to 19:00 to show the error.
            val bounds = scene.handle("Часы").boundsInRoot
            val start = bounds.center
            val end = Offset(start.x, start.y - 48f)
            pointerTime += 50
            scene.sendPointerEvent(PointerEventType.Press, start, timeMillis = pointerTime)
            frame()
            for (step in 1..2) {
                pointerTime += 100
                scene.sendPointerEvent(
                    PointerEventType.Move,
                    Offset(start.x, start.y + (end.y - start.y) * step / 2f),
                    timeMillis = pointerTime,
                )
                frame()
            }
            pointerTime += 300
            scene.sendPointerEvent(PointerEventType.Move, end, timeMillis = pointerTime)
            frame()
            pointerTime += 200
            scene.sendPointerEvent(PointerEventType.Release, end, timeMillis = pointerTime)
            frame()
            repeat(10) { frame() }
            saveStableScreenshot("reminder-late-${screen.name.lowercase()}.png") {
                time += 200_000_000L
                scene.frame(time)
            }
        } finally {
            scene.closeFrames()
        }
    }

    private fun ImageComposeScene.handle(description: String): SemanticsNode {
        val nodes = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            nodes += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return nodes.firstOrNull { node ->
            node.config.getOrElseNullable(
                SemanticsProperties.ContentDescription,
                { null },
            )?.any { it == description } == true
        } ?: error("Handle '$description' was not found")
    }
}
