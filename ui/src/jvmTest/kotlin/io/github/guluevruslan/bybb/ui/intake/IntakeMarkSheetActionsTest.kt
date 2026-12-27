package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class IntakeMarkSheetActionsTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        start: LocalDate = from,
        end: CourseEnd = CourseEnd.Never,
        times: List<LocalTime> = listOf(LocalTime(8, 0), LocalTime(20, 0)),
    ) = IntakePlan(
        from = from,
        start = start,
        repeat = IntakeRepeat.EveryDay,
        end = end,
        times = times.map { IntakeTime(it, 1000) },
    )

    private fun item(
        id: String = "i1",
        name: String = "Омега-3",
        plans: List<IntakePlan> = listOf(plan()),
    ) = IntakeItem(
        id = id,
        name = name,
        unit = DoseUnit.CAPSULE,
        plans = plans,
    )

    private class FakeIntake(items: List<IntakeItem>) {
        val saved = mutableListOf<IntakeItem>()
        val source = IntakeSource(
            items = flowOf(items),
            saveItem = { item ->
                saved += item
                item.id
            },
        )
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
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

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun ImageComposeScene.clickNode(node: SemanticsNode, time: Long = 200_000_000L) {
        val center = node.boundsInRoot.center
        click(center.x, center.y) { frame(time) }
        repeat(20) { frame(time + 16_000_000L * (it + 1)) }
    }

    private fun ImageComposeScene.settle() {
        repeat(20) { frame(200_000_000L + 16_000_000L * (it + 1)) }
    }

    private fun assertNear(expected: Float, actual: Float, message: String) {
        assertTrue(abs(expected - actual) <= 1.5f, "$message: $expected vs $actual")
    }

    private fun hostScene(state: IntakeState, source: IntakeSource): ImageComposeScene =
        testScene(width = 360, height = 800, density = Density(1f)) {
            BybbTheme(dark = false) {
                IntakeHost(
                    state = state,
                    source = source,
                    language = "ru",
                    today = today,
                    currentTime = { LocalTime(10, 15) },
                    onMessage = {},
                    onCalendar = {},
                )
            }
        }

    private fun daySheetState(itemId: String = "i1", day: LocalDate = yesterday): IntakeState =
        IntakeState(selectedDay = day).apply {
            openSheet(
                itemId = itemId,
                day = day,
                time = LocalTime(8, 0),
                amount = "1",
                takenAt = LocalTime(8, 12),
            )
        }

    @Test
    fun editorOpensFromDayOnlyAfterTheSheetIsClosed() {
        val draft = newIntakeDraft("Омега-3", today)
        val state = IntakeState()
        state.openSheet(
            itemId = "i1",
            day = today,
            time = LocalTime(8, 0),
            amount = "1",
            takenAt = LocalTime(8, 0),
        )
        state.openEditor(draft)
        assertEquals(IntakePage.DAY, state.page)
        assertNull(state.editor)
        state.closeSheet()
        state.openEditor(draft)
        assertEquals(IntakePage.EDITOR, state.page)
        assertEquals(listOf(IntakePage.DAY, IntakePage.EDITOR), state.pages)
        assertNotNull(state.editor)
    }

    @Test
    fun pencilOpensTheEditorAndBackReturnsToTheSameDay() = withLocale(ru) {
        val fake = FakeIntake(listOf(item()))
        val state = daySheetState()
        val scene = hostScene(state, fake.source)
        try {
            scene.settle()
            state.changeAmount("3")
            state.setTakenAt(LocalTime(9, 30))
            scene.settle()
            val pencil = scene.nodes().first { it.description() == "Изменить: Омега-3" }
            val open = scene.nodes().first { it.description() == "Открыть Омега-3" }
            assertNear(48f, pencil.boundsInRoot.width, "Pencil touch area width")
            assertNear(48f, pencil.boundsInRoot.height, "Pencil touch area height")
            assertNear(48f, open.boundsInRoot.width, "Chevron touch area width")
            assertNear(48f, open.boundsInRoot.height, "Chevron touch area height")
            assertNear(pencil.boundsInRoot.top, open.boundsInRoot.top, "Buttons on different lines")
            assertTrue(pencil.boundsInRoot.right <= open.boundsInRoot.left + 1f, "Pencil is not first")
            assertNear(360f - 16f, open.boundsInRoot.right, "Chevron does not end at the content margin")

            scene.clickNode(pencil)
            assertNull(state.sheet)
            assertEquals(IntakePage.EDITOR, state.page)
            assertEquals(listOf(IntakePage.DAY, IntakePage.EDITOR), state.pages)
            assertEquals(yesterday, state.day(today))
            val draft = assertNotNull(state.editor)
            assertEquals("1", draft.times.first().amount)
            assertEquals(LocalTime(8, 0), draft.times.first().time)
            assertTrue(scene.nodes().any { it.text() == "БАДы и витамины" })

            val back = scene.nodes().first { it.text() == "БАДы и витамины" }
            scene.clickNode(back)
            assertEquals(IntakePage.DAY, state.page)
            assertEquals(yesterday, state.day(today))
            assertNull(state.editor)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun savingFromTheSheetEditorReturnsToTheSameDay() = withLocale(ru) {
        val fake = FakeIntake(listOf(item()))
        val state = daySheetState()
        val scene = hostScene(state, fake.source)
        try {
            scene.settle()
            val pencil = scene.nodes().first { it.description() == "Изменить: Омега-3" }
            scene.clickNode(pencil)
            assertEquals(IntakePage.EDITOR, state.page)
            state.changeEditorName("Омега-3 новая")
            scene.settle()
            val save = scene.nodes().first { it.text() == "Сохранить" }
            scene.clickNode(save)
            assertEquals(IntakePage.DAY, state.page)
            assertEquals(yesterday, state.day(today))
            assertNull(state.editor)
            assertEquals(listOf("Омега-3 новая"), fake.saved.map { it.name })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun chevronOpensTheItemPageAndBackReturnsToTheSameDay() = withLocale(ru) {
        val fake = FakeIntake(listOf(item()))
        val state = daySheetState()
        val scene = hostScene(state, fake.source)
        try {
            scene.settle()
            state.changeAmount("3")
            state.setTakenAt(LocalTime(9, 30))
            scene.settle()
            val open = scene.nodes().first { it.description() == "Открыть Омега-3" }
            scene.clickNode(open)
            assertNull(state.sheet)
            assertEquals(IntakePage.ITEM("i1"), state.page)
            assertEquals(listOf(IntakePage.DAY, IntakePage.ITEM("i1")), state.pages)
            assertEquals(yesterday, state.day(today))
            assertTrue(scene.nodes().any { it.text() == "БАДы и витамины" })

            val back = scene.nodes().first { it.text() == "БАДы и витамины" }
            scene.clickNode(back)
            assertEquals(IntakePage.DAY, state.page)
            assertEquals(yesterday, state.day(today))
            assertNull(state.editor)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun finishedItemHasOnlyTheChevron() = withLocale(ru) {
        val finished = item(
            plans = listOf(plan(end = CourseEnd.Length(5, PeriodUnit.DAY))),
        )
        val fake = FakeIntake(listOf(finished))
        val state = daySheetState(day = today)
        val scene = hostScene(state, fake.source)
        try {
            scene.settle()
            assertTrue(scene.nodes().any { it.description() == "Открыть Омега-3" })
            assertTrue(scene.nodes().none { it.description() == "Изменить: Омега-3" })
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun missingItemShowsNeitherButton() = withLocale(ru) {
        val other = item(id = "i2", name = "Железо")
        val fake = FakeIntake(listOf(other))
        val state = daySheetState(day = today)
        val scene = hostScene(state, fake.source)
        try {
            scene.settle()
            assertNotNull(state.sheet)
            val descriptions = scene.nodes().map { it.description() }
            assertTrue(descriptions.none { it.startsWith("Открыть") }, "Chevron is shown: $descriptions")
            assertTrue(descriptions.none { it.startsWith("Изменить:") }, "Pencil is shown: $descriptions")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun longNameWrapsAndButtonsStayAtTopRight() = withLocale(ru) {
        val longName = "Омега-3 с витамином E и магнием цинк"
        val fake = FakeIntake(listOf(item(name = longName)))
        val state = daySheetState(day = today)
        val scene = hostScene(state, fake.source)
        try {
            scene.settle()
            val title = scene.nodes().first { it.text() == longName }
            val pencil = scene.nodes().first { it.description() == "Изменить: $longName" }
            val open = scene.nodes().first { it.description() == "Открыть $longName" }
            assertTrue(title.boundsInRoot.height > 40f, "The long name did not wrap: ${title.boundsInRoot}")
            assertNear(
                title.boundsInRoot.top + 13.5f,
                pencil.boundsInRoot.center.y,
                "Pencil is not at the top",
            )
            assertNear(
                title.boundsInRoot.top + 13.5f,
                open.boundsInRoot.center.y,
                "Chevron is not at the top",
            )
            assertTrue(
                title.boundsInRoot.right <= pencil.boundsInRoot.left + 1f,
                "Title overlaps the buttons: ${title.boundsInRoot} and ${pencil.boundsInRoot}",
            )
            assertNear(360f - 16f, open.boundsInRoot.right, "Chevron does not end at the content margin")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restoredDayEditorStackKeepsTheEditorAndReturnsToTheDay() = withLocale(ru) {
        val stored = item()
        val fake = FakeIntake(listOf(stored))
        val state = IntakeState(selectedDay = yesterday).apply {
            openSheet(
                itemId = "i1",
                day = yesterday,
                time = LocalTime(8, 0),
                amount = "1",
                takenAt = LocalTime(8, 12),
            )
            closeSheet()
            openEditor(intakeDraftFromItem(stored, today, "ru"))
        }
        assertEquals(listOf(IntakePage.DAY, IntakePage.EDITOR), state.pages)
        val restored = IntakeState.restore(state.saveValues())
        assertEquals(listOf(IntakePage.DAY, IntakePage.EDITOR), restored.pages)
        assertEquals(IntakePage.EDITOR, restored.page)
        assertEquals("Омега-3", restored.editor?.name)
        assertEquals(yesterday, restored.day(today))
        val scene = hostScene(restored, fake.source)
        try {
            scene.settle()
            assertTrue(scene.nodes().any { it.text() == "Сохранить" })
            val back = scene.nodes().first { it.text() == "БАДы и витамины" }
            scene.clickNode(back)
            assertEquals(IntakePage.DAY, restored.page)
            assertEquals(yesterday, restored.day(today))
            assertNull(restored.editor)
        } finally {
            scene.closeFrames()
        }
    }
}
