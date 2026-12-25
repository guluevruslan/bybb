package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.DayOfWeek
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ScheduleScreenTest {
    private val english = Locale.ENGLISH

    private inner class Host(
        initial: ScheduleDraft,
        initialSheet: ScheduleSheetState = ScheduleSheetState.None,
        width: Int = 390,
        height: Int = 844,
    ) {
        val draft = mutableStateOf(initial)
        val sheet = mutableStateOf(initialSheet)
        var saves = 0
        var backs = 0
        private var time = 1_000_000_000L
        private var pointerTime = 1_000L

        val scene: ImageComposeScene = testScene(width, height, Density(1f)) {
            BybbTheme(dark = false) {
                ScheduleScreen(
                    draft = draft.value,
                    sheet = sheet.value,
                    backTitle = "Home legs",
                    programName = "Home legs",
                    onBack = { backs++ },
                    onDraft = { draft.value = it },
                    onSheet = { sheet.value = it },
                    onSave = { saves++ },
                )
            }
        }

        init {
            repeat(3) { scene.frame(time) }
        }

        fun frame(stepNanos: Long = 16_000_000L) {
            time += stepNanos
            scene.frame(time)
        }

        fun settle(frames: Int = 8) {
            repeat(frames) { frame() }
        }

        fun click(position: Offset) {
            pointerTime += 50
            scene.sendPointerEvent(
                eventType = PointerEventType.Press,
                position = position,
                timeMillis = pointerTime,
            )
            scene.frame(time)
            pointerTime += 10
            scene.sendPointerEvent(
                eventType = PointerEventType.Release,
                position = position,
                timeMillis = pointerTime,
            )
            repeat(4) { frame() }
        }

        fun clickText(text: String) {
            val node = nodeWithText(text) ?: error("Text was not found: $text")
            click(node.boundsInRoot.center)
        }

        fun clickDescription(description: String) {
            val node = nodeWithDescription(description) ?: error("Description was not found: $description")
            click(node.boundsInRoot.center)
        }

        fun dragWheel(label: String, rows: Float) {
            val bounds = wheelNode(label).boundsInRoot
            val start = bounds.center
            val end = Offset(start.x, start.y - rows * 48f)
            pointerTime += 50
            scene.sendPointerEvent(PointerEventType.Press, start, timeMillis = pointerTime)
            scene.frame(time)
            val steps = kotlin.math.max(2, kotlin.math.round(kotlin.math.abs(rows) * 2f).toInt())
            for (step in 1..steps) {
                val fraction = step.toFloat() / steps
                pointerTime += 100
                scene.sendPointerEvent(
                    PointerEventType.Move,
                    Offset(start.x, start.y + (end.y - start.y) * fraction),
                    timeMillis = pointerTime,
                )
                scene.frame(time)
            }
            pointerTime += 300
            scene.sendPointerEvent(PointerEventType.Move, end, timeMillis = pointerTime)
            scene.frame(time)
            pointerTime += 200
            scene.sendPointerEvent(PointerEventType.Release, end, timeMillis = pointerTime)
            scene.frame(time)
            settle(10)
        }

        fun nodeWithText(text: String): SemanticsNode? =
            scene.allNodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.Text)
                    ?.any { it.text == text } == true
            }

        fun nodeWithDescription(description: String): SemanticsNode? =
            scene.allNodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.ContentDescription)
                    ?.any { it == description } == true
            }

        fun nodeContainingText(text: String): SemanticsNode? =
            scene.allNodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.Text)
                    ?.any { it.text.contains(text) } == true
            }

        fun wheelNode(label: String): SemanticsNode =
            nodeWithDescription(label) ?: error("Wheel was not found: $label")

        fun selectedOf(node: SemanticsNode): Boolean =
            node.config.valueOrNull(SemanticsProperties.Selected) ?: false

        fun close() = scene.closeFrames()
    }

    private fun ImageComposeScene.allNodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    @Test
    fun choosingModesUpdatesDraftAndSelection(): Unit = withLocale(english) {
        val host = Host(ScheduleDraft())
        try {
            val noSchedule = host.nodeWithText("No schedule")
            assertNotNull(noSchedule)
            assertTrue(host.selectedOf(noSchedule), "No schedule should be selected by default")

            host.clickText("Days of the week")
            host.settle()
            assertEquals(ScheduleMode.WEEK, host.draft.value.mode)
            val week = host.nodeWithText("Days of the week")
            assertNotNull(week)
            assertTrue(host.selectedOf(week))

            host.clickText("Every few days")
            host.settle()
            assertEquals(ScheduleMode.EVERY, host.draft.value.mode)
            host.clickText("Every month")
            host.settle()
            assertEquals(ScheduleMode.MONTH, host.draft.value.mode)
            host.clickText("No schedule")
            host.settle()
            assertEquals(ScheduleMode.NONE, host.draft.value.mode)
        } finally {
            host.close()
        }
    }

    @Test
    fun choosingDaysTogglesThem(): Unit = withLocale(english) {
        val host = Host(ScheduleDraft(mode = ScheduleMode.WEEK))
        try {
            host.clickText("Tue")
            host.settle()
            assertEquals(setOf(DayOfWeek.TUESDAY), host.draft.value.days)
            val tuesday = host.nodeWithDescription("Tuesday")
            assertNotNull(tuesday)
            assertTrue(host.selectedOf(tuesday))

            host.clickText("Sat")
            host.settle()
            assertEquals(setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY), host.draft.value.days)

            host.clickText("Tue")
            host.settle()
            assertEquals(setOf(DayOfWeek.SATURDAY), host.draft.value.days)
            val deselected = host.nodeWithDescription("Tuesday")
            assertNotNull(deselected)
            assertFalse(host.selectedOf(deselected))
        } finally {
            host.close()
        }
    }

    @Test
    fun choosingDatesAndLateHint(): Unit = withLocale(english) {
        val host = Host(ScheduleDraft(mode = ScheduleMode.MONTH))
        try {
            host.clickText("1")
            host.settle()
            host.clickText("15")
            host.settle()
            assertEquals(setOf(1, 15), host.draft.value.dates)
            assertNull(host.nodeWithText("If a month has no such date, the workout is on its last day."))

            host.clickText("31")
            host.settle()
            assertEquals(setOf(1, 15, 31), host.draft.value.dates)
            assertNotNull(host.nodeWithText("If a month has no such date, the workout is on its last day."))

            host.clickText("15")
            host.settle()
            assertEquals(setOf(1, 31), host.draft.value.dates)
        } finally {
            host.close()
        }
    }

    @Test
    fun everyDaysChangeByButtons(): Unit = withLocale(english) {
        val host = Host(ScheduleDraft(mode = ScheduleMode.EVERY))
        try {
            assertNotNull(host.nodeWithText("Every 3 days"))
            host.clickDescription("One day more")
            host.settle()
            assertEquals(4, host.draft.value.everyDays)
            host.clickDescription("One day less")
            host.settle()
            host.clickDescription("One day less")
            host.settle()
            assertEquals(2, host.draft.value.everyDays)
            assertNotNull(host.nodeWithText("Every other day"))
        } finally {
            host.close()
        }
    }

    @Test
    fun timeSheetChangesTheDraft(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.WEEK,
                days = setOf(DayOfWeek.TUESDAY),
                timed = false,
                minutes = 1140,
                reminder = ReminderChoice.MORNING,
            ),
        )
        try {
            assertNotNull(host.nodeWithText("Any"))
            host.clickText("Time")
            host.settle()
            assertEquals(ScheduleSheetState.time(), host.sheet.value)
            assertNotNull(host.nodeWithText("Workout time"))
            assertNull(host.nodeWithText("Remove the time"))

            host.clickText("Cancel")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertFalse(host.draft.value.timed)

            host.clickText("Time")
            host.settle()
            host.dragWheel("Hours", rows = 1f)
            host.clickText("Done")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertTrue(host.draft.value.timed)
            assertEquals(1200, host.draft.value.minutes)
            assertEquals(ReminderChoice.HOUR_BEFORE, host.draft.value.reminder)
            assertNotNull(host.nodeWithText("20:00"))

            host.clickText("Time")
            host.settle()
            host.clickText("Remove the time")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertFalse(host.draft.value.timed)
            assertEquals(ReminderChoice.MORNING, host.draft.value.reminder)
            assertNotNull(host.nodeWithText("Any"))
        } finally {
            host.close()
        }
    }

    @Test
    fun separateTimesPerDay(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.WEEK,
                days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
                timed = true,
                minutes = 1140,
                reminder = ReminderChoice.HOUR_BEFORE,
            ),
        )
        try {
            assertNotNull(host.nodeWithText("Separate time for each day"))
            host.clickText("Separate time for each day")
            host.settle()
            assertTrue(host.draft.value.perDay)
            assertTrue(host.draft.value.separateTimes)
            assertNotNull(host.nodeWithText("One time for all days"))
            assertNotNull(host.nodeContainingText("Tuesday"))
            assertNotNull(host.nodeContainingText("Saturday"))

            host.clickText("Tuesday")
            host.settle()
            assertEquals(ScheduleSheetState.time(DayOfWeek.TUESDAY), host.sheet.value)
            assertNotNull(host.nodeWithText("Time, Tuesday"))
            host.dragWheel("Hours", rows = 1f)
            host.clickText("Done")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertEquals(1200, host.draft.value.minutesOn(DayOfWeek.TUESDAY))
            assertEquals(1140, host.draft.value.minutesOn(DayOfWeek.SATURDAY))
            assertEquals(1140, host.draft.value.minutes)

            host.clickText("Saturday")
            host.settle()
            assertEquals(ScheduleSheetState.time(DayOfWeek.SATURDAY), host.sheet.value)
            assertNotNull(host.nodeWithText("Time, Saturday"))
            host.clickText("Cancel")
            host.settle()

            host.clickText("One time for all days")
            host.settle()
            assertFalse(host.draft.value.perDay)
            assertFalse(host.draft.value.separateTimes)
            assertNotNull(host.nodeWithText("Time"))
            assertNotNull(host.nodeWithText("Separate time for each day"))
        } finally {
            host.close()
        }
    }

    @Test
    fun separateTimesKeepsTheRemainingDayTime(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.WEEK,
                days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
                timed = true,
                minutes = 1140,
                perDay = true,
                dayMinutes = mapOf(DayOfWeek.SATURDAY to 660),
                reminder = ReminderChoice.HOUR_BEFORE,
            ),
        )
        try {
            assertNotNull(host.nodeWithText("Tuesday"))
            assertNotNull(host.nodeWithText("19:00"))
            assertNotNull(host.nodeWithText("11:00"))

            host.clickText("Tue")
            host.settle()
            assertEquals(setOf(DayOfWeek.SATURDAY), host.draft.value.days)
            assertTrue(host.draft.value.separateTimes)
            assertNotNull(host.nodeWithText("Saturday"))
            assertNotNull(host.nodeWithText("11:00"))
            assertNull(host.nodeWithText("19:00"))
            assertNotNull(host.nodeWithText("One time for all days"))

            host.clickText("Tue")
            host.settle()
            assertNotNull(host.nodeWithText("19:00"))
            assertNotNull(host.nodeWithText("11:00"))

            host.clickText("Tue")
            host.settle()
            host.clickText("Sat")
            host.settle()
            assertFalse(host.draft.value.showsPerDay)
            assertFalse(host.draft.value.separateTimes)
            assertNotNull(host.nodeWithText("Time"))
            assertNull(host.nodeWithText("Separate time for each day"))
            assertNotNull(host.nodeWithText("Choose at least one day"))
        } finally {
            host.close()
        }
    }

    @Test
    fun reminderChoiceWithTime(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.WEEK,
                days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
                timed = true,
                minutes = 1140,
                reminder = ReminderChoice.HOUR_BEFORE,
            ),
        )
        try {
            host.clickText("Remind")
            host.settle()
            assertEquals(ScheduleSheetState.Reminder, host.sheet.value)
            val hourBefore = host.nodeWithText("1 hour before")
            assertNotNull(hourBefore)
            assertTrue(host.selectedOf(hourBefore))
            assertNotNull(host.nodeWithText("30 minutes before"))
            assertNotNull(host.nodeWithText("At the start"))
            assertNotNull(host.nodeWithText("Do not remind"))
            assertNotNull(host.nodeWithText("My own time"))

            host.clickText("At the start")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertEquals(ReminderChoice.AT_START, host.draft.value.reminder)
            assertNotNull(host.nodeWithText("At the start"))

            host.clickText("Remind")
            host.settle()
            host.clickText("My own time")
            host.settle()
            assertEquals(ScheduleSheetState.OwnReminder, host.sheet.value)
            assertNotNull(host.nodeWithText("How long before"))
            assertEquals(ReminderChoice.AT_START, host.draft.value.reminder)

            host.clickText("Done")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertEquals(ReminderChoice.OWN, host.draft.value.reminder)
            assertEquals(90, host.draft.value.ownLead)
            assertNotNull(host.nodeWithText("1 h 30 min before"))

            host.clickText("Remind")
            host.settle()
            val own = host.nodeContainingText("My own time")
            assertNotNull(own)
            assertTrue(host.selectedOf(own))
            host.clickText("Do not remind")
            host.settle()
            assertEquals(ReminderChoice.OFF, host.draft.value.reminder)
            assertNotNull(host.nodeWithText("Do not remind"))
        } finally {
            host.close()
        }
    }

    @Test
    fun reminderChoiceWithoutTime(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.MONTH,
                dates = setOf(1, 15),
                timed = false,
                reminder = ReminderChoice.MORNING,
            ),
        )
        try {
            host.clickText("Remind")
            host.settle()
            assertEquals(ScheduleSheetState.Reminder, host.sheet.value)
            val morning = host.nodeWithText("In the morning, at 9:00")
            assertNotNull(morning)
            assertTrue(host.selectedOf(morning))
            assertNull(host.nodeWithText("1 hour before"))
            assertNotNull(host.nodeWithText("The day before, at 20:00"))

            host.clickText("The day before, at 20:00")
            host.settle()
            assertEquals(ReminderChoice.EVENING, host.draft.value.reminder)
            assertEquals(ScheduleSheetState.None, host.sheet.value)

            host.clickText("Remind")
            host.settle()
            host.clickText("My own time")
            host.settle()
            assertEquals(ScheduleSheetState.OwnReminder, host.sheet.value)
            assertNotNull(host.nodeWithText("When to remind"))
            host.clickText("The day before")
            host.settle()
            host.clickText("Done")
            host.settle()
            assertEquals(ReminderChoice.OWN, host.draft.value.reminder)
            assertEquals(480, host.draft.value.ownTime)
            assertTrue(host.draft.value.ownDayBefore)
            assertNotNull(host.nodeWithText("The day before at 8:00"))
        } finally {
            host.close()
        }
    }

    @Test
    fun ownReminderSheetReturnsToReminderOnCancel(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.WEEK,
                days = setOf(DayOfWeek.TUESDAY),
                timed = true,
                reminder = ReminderChoice.HOUR_BEFORE,
            ),
            initialSheet = ScheduleSheetState.OwnReminder,
        )
        try {
            assertNotNull(host.nodeWithText("How long before"))
            host.clickText("Cancel")
            host.settle()
            assertEquals(ScheduleSheetState.Reminder, host.sheet.value)
            assertNotNull(host.nodeWithText("1 hour before"))
        } finally {
            host.close()
        }
    }

    @Test
    fun saveIsDisabledWithoutDays(): Unit = withLocale(english) {
        val host = Host(ScheduleDraft(mode = ScheduleMode.WEEK))
        try {
            assertNotNull(host.nodeWithText("Choose at least one day"))
            host.clickText("Save")
            host.settle()
            assertEquals(0, host.saves)

            host.clickText("Mon")
            host.settle()
            assertNull(host.nodeWithText("Choose at least one day"))
            host.clickText("Save")
            host.settle()
            assertEquals(1, host.saves)
        } finally {
            host.close()
        }
    }

    @Test
    fun saveIsDisabledWithoutDates(): Unit = withLocale(english) {
        val host = Host(ScheduleDraft(mode = ScheduleMode.MONTH))
        try {
            assertNotNull(host.nodeWithText("Choose at least one date"))
            host.clickText("Save")
            host.settle()
            assertEquals(0, host.saves)

            host.clickText("15")
            host.settle()
            assertNull(host.nodeWithText("Choose at least one date"))
            host.clickText("Save")
            host.settle()
            assertEquals(1, host.saves)
        } finally {
            host.close()
        }
    }

    @Test
    fun saveWorksWithoutASchedule(): Unit = withLocale(english) {
        val host = Host(ScheduleDraft())
        try {
            host.clickText("Save")
            host.settle()
            assertEquals(1, host.saves)
        } finally {
            host.close()
        }
    }
}
