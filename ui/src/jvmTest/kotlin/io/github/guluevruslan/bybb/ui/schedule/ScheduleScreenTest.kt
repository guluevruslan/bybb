package io.github.guluevruslan.bybb.ui.schedule

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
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

        fun viewportNode(): SemanticsNode? =
            scene.nodes().firstOrNull {
                SemanticsProperties.VerticalScrollAxisRange in it.config &&
                    it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f
            }

        fun unclippedBounds(node: SemanticsNode): Rect {
            val position = node.positionInRoot
            return Rect(
                position.x,
                position.y,
                position.x + node.size.width,
                position.y + node.size.height,
            )
        }

        private fun isInside(node: SemanticsNode, area: Rect): Boolean {
            val bounds = unclippedBounds(node)
            return bounds.width > 0f && bounds.height > 0f &&
                bounds.top >= area.top && bounds.bottom <= area.bottom &&
                bounds.left >= area.left && bounds.right <= area.right
        }

        private fun scrollValue(): Float? =
            viewportNode()?.config?.valueOrNull(SemanticsProperties.VerticalScrollAxisRange)?.value?.invoke()

        private fun settleScroll(text: String) {
            var previous: Any? = null
            repeat(120) {
                frame()
                val node = nodeWithText(text)
                val current: Any = if (node != null) {
                    unclippedBounds(node)
                } else {
                    scrollValue() ?: return
                }
                if (current == previous) return
                previous = current
            }
        }

        fun scrollToText(text: String): SemanticsNode {
            repeat(120) {
                val viewport = viewportNode()
                val node = nodeWithText(text)
                if (viewport == null) {
                    if (node != null) {
                        settle()
                        return node
                    }
                    frame()
                    return@repeat
                }
                val area = unclippedBounds(viewport)
                if (node != null && isInside(node, area)) {
                    settle()
                    return node
                }
                val direction = if (node != null && node.positionInRoot.y < area.top) -10f else 10f
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = area.center,
                    scrollDelta = Offset(0f, direction),
                )
                settleScroll(text)
            }
            error("Text was not scrolled into view: $text")
        }

        fun clickDescription(description: String) {
            val node = nodeWithDescription(description) ?: error("Description was not found: $description")
            click(node.boundsInRoot.center)
        }

        fun tapOutsideSheet() {
            val sheetTop = scene.nodes().first {
                SemanticsProperties.VerticalScrollAxisRange in it.config &&
                    it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f
            }.boundsInRoot.top
            val scrim = scene.nodes()
                .filter {
                    SemanticsActions.OnClick in it.config &&
                        it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f
                }
                .maxBy { it.boundsInRoot.width * it.boundsInRoot.height }
            click(Offset(scrim.boundsInRoot.center.x, sheetTop - 8f))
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
            scene.nodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.Text)
                    ?.any { it.text == text } == true
            }

        fun nodeWithDescription(description: String): SemanticsNode? =
            scene.nodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.ContentDescription)
                    ?.any { it == description } == true
            }

        fun nodeContainingText(text: String): SemanticsNode? =
            scene.nodes().firstOrNull { node ->
                node.config.valueOrNull(SemanticsProperties.Text)
                    ?.any { it.text.contains(text) } == true
            }

        fun wheelNode(label: String): SemanticsNode =
            nodeWithDescription(label) ?: error("Wheel was not found: $label")

        fun selectedOf(node: SemanticsNode): Boolean =
            node.config.valueOrNull(SemanticsProperties.Selected) ?: false

        fun close() = scene.closeFrames()
    }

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
                reminder = ReminderChoice.OFF,
            ),
        )
        try {
            assertNotNull(host.nodeWithText("Any"))
            host.clickText("Time")
            host.settle()
            assertEquals(ScheduleSheetState.time(), host.sheet.value)
            assertNotNull(host.nodeWithText("Workout time"))
            assertNull(host.nodeWithText("Remove the time"))

            host.click(Offset(195f, 40f))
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
            assertEquals(ReminderChoice.OFF, host.draft.value.reminder)
            assertNotNull(host.nodeWithText("20:00"))

            host.clickText("Time")
            host.settle()
            host.clickText("Remove the time")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertFalse(host.draft.value.timed)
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
                reminder = ReminderChoice.LEAD,
                ownLead = 60,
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
            host.tapOutsideSheet()
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)

            val oneTime = host.scrollToText("One time for all days")
            host.click(host.unclippedBounds(oneTime).center)
            host.settle()
            val oneTimeNow = host.nodeWithText("One time for all days")
            assertFalse(
                host.draft.value.perDay,
                "The tap on 'One time for all days' did not turn separate times off; " +
                    "node at ${oneTimeNow?.positionInRoot ?: "missing"}, " +
                    "size ${oneTimeNow?.size ?: "none"}, " +
                    "visible area ${host.viewportNode()?.let { host.unclippedBounds(it) }}",
            )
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
                reminder = ReminderChoice.LEAD,
                ownLead = 60,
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
    fun reminderSwitchWithTimeStartsLeadAndChangesOnlyAfterDone(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.WEEK,
                days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
                timed = true,
                minutes = 1140,
                reminder = ReminderChoice.OFF,
            ),
        )
        try {
            assertNotNull(host.nodeWithText("Reminder"))
            assertNull(host.nodeWithText("Before the start"))
            assertNull(host.nodeWithText("At a chosen time"))
            assertNull(host.nodeWithText("If the workout is already done that day, there will be no reminder."))

            host.clickText("Reminder")
            host.settle()
            assertEquals(ReminderChoice.LEAD, host.draft.value.reminder)
            assertEquals(60, host.draft.value.ownLead)
            assertNotNull(host.nodeWithText("Before the start"))
            assertNotNull(host.nodeWithText("1 h before"))
            assertNotNull(host.nodeWithText("At a chosen time"))
            assertNotNull(host.nodeWithText("If the workout is already done that day, there will be no reminder."))

            // Tapping the other choice opens the wheel and changes nothing yet.
            host.clickText("At a chosen time")
            host.settle()
            assertEquals(ScheduleSheetState(ScheduleSheet.AT), host.sheet.value)
            assertEquals(ReminderChoice.LEAD, host.draft.value.reminder)
            assertNotNull(host.nodeWithText("When to remind"))
            host.click(Offset(195f, 40f))
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertEquals(ReminderChoice.LEAD, host.draft.value.reminder)

            host.clickText("At a chosen time")
            host.settle()
            host.dragWheel("Hours", rows = -1f)
            host.clickText("Done")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertEquals(ReminderChoice.AT, host.draft.value.reminder)
            assertEquals(480, host.draft.value.ownTime)
            assertNotNull(host.nodeWithText("8:00"))
            assertNull(host.nodeWithText("1 h before"))

            // Tapping the before-start row opens the lead wheel; the choice stays AT until Done.
            host.clickText("Before the start")
            host.settle()
            assertEquals(ScheduleSheetState(ScheduleSheet.LEAD), host.sheet.value)
            assertNotNull(host.nodeWithText("How long before"))
            assertEquals(ReminderChoice.AT, host.draft.value.reminder)
            host.clickText("Done")
            host.settle()
            assertEquals(ReminderChoice.LEAD, host.draft.value.reminder)
            assertNotNull(host.nodeWithText("1 h before"))

            host.clickText("Reminder")
            host.settle()
            assertEquals(ReminderChoice.OFF, host.draft.value.reminder)
            assertNull(host.nodeWithText("Before the start"))
            assertNull(host.nodeWithText("If the workout is already done that day, there will be no reminder."))
        } finally {
            host.close()
        }
    }

    @Test
    fun reminderSwitchWithoutTimeOpensTheWheelAndCancelLeavesItOff(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.MONTH,
                dates = setOf(1, 15),
                timed = false,
                reminder = ReminderChoice.OFF,
            ),
        )
        try {
            assertNull(host.nodeWithText("Reminder time"))
            host.clickText("Reminder")
            host.settle()
            assertEquals(ScheduleSheetState(ScheduleSheet.AT), host.sheet.value)
            assertEquals(ReminderChoice.OFF, host.draft.value.reminder)
            assertNotNull(host.nodeWithText("When to remind"))

            host.click(Offset(195f, 40f))
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertEquals(ReminderChoice.OFF, host.draft.value.reminder)
            assertNull(host.nodeWithText("Reminder time"))

            host.clickText("Reminder")
            host.settle()
            host.clickText("Done")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertEquals(ReminderChoice.AT, host.draft.value.reminder)
            assertEquals(540, host.draft.value.ownTime)
            assertNotNull(host.nodeWithText("Reminder time"))
            assertNotNull(host.nodeWithText("9:00"))
            assertNotNull(host.nodeWithText("If the workout is already done that day, there will be no reminder."))

            host.clickText("Reminder time")
            host.settle()
            assertEquals(ScheduleSheetState(ScheduleSheet.AT), host.sheet.value)
            host.dragWheel("Hours", rows = 1f)
            host.clickText("Done")
            host.settle()
            assertEquals(600, host.draft.value.ownTime)
            assertNotNull(host.nodeWithText("10:00"))

            host.clickText("Reminder")
            host.settle()
            assertEquals(ReminderChoice.OFF, host.draft.value.reminder)
            assertNull(host.nodeWithText("Reminder time"))
        } finally {
            host.close()
        }
    }

    @Test
    fun reminderWheelBlocksDoneUntilTheTimeIsBeforeTheStart(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.WEEK,
                days = setOf(DayOfWeek.TUESDAY),
                timed = true,
                minutes = 480,
                reminder = ReminderChoice.LEAD,
                ownLead = 60,
            ),
        )
        try {
            host.clickText("At a chosen time")
            host.settle()
            assertEquals(ScheduleSheetState(ScheduleSheet.AT), host.sheet.value)
            val error = "Choose a time before the start: 8:00"
            // The wheel opens at 7:00, one hour before the start.
            assertNull(host.nodeWithText(error))
            assertEquals(
                "7",
                host.wheelNode("Hours").config.valueOrNull(SemanticsProperties.StateDescription),
            )
            val hoursBounds = host.wheelNode("Hours").boundsInRoot

            // Drag to 8:00: Done is dimmed and does nothing while the time is not before the start.
            host.dragWheel("Hours", rows = 1f)
            host.settle()
            assertNotNull(host.nodeWithText(error))
            assertEquals(hoursBounds, host.wheelNode("Hours").boundsInRoot)
            host.clickText("Done")
            host.settle()
            assertEquals(ScheduleSheetState(ScheduleSheet.AT), host.sheet.value)
            assertEquals(ReminderChoice.LEAD, host.draft.value.reminder)

            host.dragWheel("Hours", rows = 1f)
            host.settle()
            assertNotNull(host.nodeWithText(error))

            host.dragWheel("Hours", rows = -1f)
            host.settle()
            host.dragWheel("Hours", rows = -1f)
            host.settle()
            assertNull(host.nodeWithText(error))
            host.clickText("Done")
            host.settle()
            assertEquals(ScheduleSheetState.None, host.sheet.value)
            assertEquals(ReminderChoice.AT, host.draft.value.reminder)
            assertEquals(420, host.draft.value.ownTime)
            assertNotNull(host.nodeWithText("7:00"))
        } finally {
            host.close()
        }
    }

    @Test
    fun reminderWheelWithSeparateTimesUsesTheEarliestStart(): Unit = withLocale(english) {
        val host = Host(
            ScheduleDraft(
                mode = ScheduleMode.WEEK,
                days = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
                timed = true,
                minutes = 1140,
                perDay = true,
                dayMinutes = mapOf(DayOfWeek.SATURDAY to 660),
                reminder = ReminderChoice.LEAD,
            ),
        )
        try {
            host.clickText("At a chosen time")
            host.settle()
            host.dragWheel("Hours", rows = 1f)
            host.settle()
            host.dragWheel("Hours", rows = 1f)
            host.settle()
            // 11:00 is not before the Saturday start of 11:00.
            assertNotNull(host.nodeWithText("Choose a time before the start: 11:00"))
            host.clickText("Done")
            host.settle()
            assertEquals(ScheduleSheetState(ScheduleSheet.AT), host.sheet.value)
            host.dragWheel("Hours", rows = -1f)
            host.settle()
            assertNull(host.nodeWithText("Choose a time before the start: 11:00"))
            host.clickText("Done")
            host.settle()
            assertEquals(600, host.draft.value.ownTime)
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
