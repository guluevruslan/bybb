package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.ui.food.CalendarKind
import io.github.guluevruslan.bybb.ui.history.HistoryScreen
import io.github.guluevruslan.bybb.ui.history.historyState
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class IntakeCalendarSwitchTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val today = LocalDate(2026, 12, 24)
    private val ruLabels = listOf("Тренировки", "Питание", "Приёмы")
    private val enLabels = listOf("Workouts", "Nutrition", "Intakes")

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

    private fun ImageComposeScene.segment(label: String): SemanticsNode = nodes().first { node ->
        node.text() == label &&
            node.config.valueOrNull(SemanticsProperties.Role) == Role.Tab
    }

    private fun ImageComposeScene.clickNode(node: SemanticsNode, time: Long = 200_000_000L) {
        val center = node.boundsInRoot.center
        click(center.x, center.y) { frame(time) }
        repeat(20) { frame(time + 16_000_000L * (it + 1)) }
    }

    private fun assertNear(expected: Float, actual: Float, message: String) {
        assertTrue(abs(expected - actual) <= 1.5f, "$message: $expected vs $actual")
    }

    private fun calendarScene(
        calendarKind: () -> CalendarKind,
        onCalendarKind: (CalendarKind) -> Unit = {},
    ): ImageComposeScene = testScene(width = 360, height = 800, density = Density(1f)) {
        BybbTheme(dark = false) {
            HistoryScreen(
                state = historyState(
                    history = emptyList(),
                    month = YearMonth(2026, 12),
                    today = today,
                ),
                backTitle = "История",
                onBack = {},
                onPrevious = {},
                onNext = {},
                onWorkout = {},
                calendarKind = calendarKind(),
                onCalendarKind = onCalendarKind,
                nutrition = {},
                intakes = {},
            )
        }
    }

    private fun checkEqualSegmentsAt360(locale: Locale, labels: List<String>) = withLocale(locale) {
        val scene = calendarScene({ CalendarKind.WORKOUTS })
        try {
            repeat(6) { scene.frame((it + 1) * 16_000_000L) }
            val segments = labels.map { scene.segment(it) }
            val bounds: List<Rect> = segments.map { it.boundsInRoot }
            bounds.forEach { assertNear(bounds[0].top, it.top, "Segments on different lines") }
            bounds.forEach { assertNear(bounds[0].height, it.height, "Segments have different heights") }
            bounds.forEach { assertNear(bounds[0].width, it.width, "Segments have different widths") }
            assertNear(16f, bounds.first().left, "Plate does not start at the content margin")
            assertNear(360f - 16f, bounds.last().right, "Plate does not end at the content margin")
            for (index in 0 until bounds.lastIndex) {
                assertTrue(
                    bounds[index].right <= bounds[index + 1].left,
                    "Segments overlap: ${bounds[index]} and ${bounds[index + 1]}",
                )
            }
            assertTrue(scene.nodes().any { SemanticsProperties.SelectableGroup in it.config })
            segments.forEachIndexed { index, node ->
                assertEquals(Role.Tab, node.config[SemanticsProperties.Role])
                assertEquals(
                    index == 0,
                    node.config[SemanticsProperties.Selected],
                    "Wrong selected state of ${labels[index]}",
                )
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun segmentsAreEqualToOneLineAt360InRussian() = checkEqualSegmentsAt360(ru, ruLabels)

    @Test
    fun segmentsAreEqualToOneLineAt360InEnglish() = checkEqualSegmentsAt360(en, enLabels)

    @Test
    fun switchingKeepsTheSwitchPositionOnAllThreeCalendars() = withLocale(ru) {
        val kind = mutableStateOf(CalendarKind.WORKOUTS)
        val scene = calendarScene(
            calendarKind = { kind.value },
            onCalendarKind = { kind.value = it },
        )
        try {
            repeat(6) { scene.frame((it + 1) * 16_000_000L) }
            val initialTop = scene.segment(ruLabels[0]).boundsInRoot.top
            val expected = listOf(
                CalendarKind.WORKOUTS,
                CalendarKind.NUTRITION,
                CalendarKind.INTAKES,
                CalendarKind.WORKOUTS,
            )
            ruLabels.forEachIndexed { index, label ->
                scene.clickNode(scene.segment(label))
                assertEquals(expected[index], kind.value)
                val bounds = ruLabels.map { scene.segment(it).boundsInRoot }
                bounds.forEach { assertNear(initialTop, it.top, "Switch moved on $label") }
                assertTrue(
                    scene.segment(label).config[SemanticsProperties.Selected],
                    "$label is not selected",
                )
                assertFalse(
                    scene.segment(ruLabels[(index + 1) % ruLabels.size])
                        .config[SemanticsProperties.Selected],
                    "Another segment stays selected after $label",
                )
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun bigFontAndNarrowScreenScrollsWithoutWrapping() = withLocale(ru) {
        val scene = testScene(width = 320, height = 900, density = Density(1f, 1.5f)) {
            BybbTheme(dark = false) {
                HistoryScreen(
                    state = historyState(
                        history = emptyList(),
                        month = YearMonth(2026, 12),
                        today = today,
                    ),
                    backTitle = "История",
                    onBack = {},
                    onPrevious = {},
                    onNext = {},
                    onWorkout = {},
                    calendarKind = CalendarKind.INTAKES,
                    onCalendarKind = {},
                    nutrition = {},
                    intakes = {},
                )
            }
        }
        try {
            repeat(40) { scene.frame((it + 1) * 16_000_000L) }
            val segments = ruLabels.map { scene.segment(it) }
            val bounds = segments.map { it.boundsInRoot }
            val widths = segments.map { it.size.width.toFloat() }
            bounds.forEach { assertNear(bounds[0].top, it.top, "Segments wrapped") }
            bounds.forEach { assertTrue(it.height < 100f, "Segment wrapped: $it") }
            assertTrue(
                bounds.first().width < widths.first() - 0.5f,
                "The first segment is not clipped by the scroll: ${bounds.first()} vs ${widths.first()}",
            )
            val selected = bounds.last()
            assertTrue(
                selected.left >= 0f && selected.right <= 320f,
                "The selected segment is not in view: $selected",
            )
            assertNear(320f - 16f, selected.right, "The selected segment is not at the right edge")
            assertNear(widths.last(), selected.width, "The selected segment is clipped")
            assertTrue(
                widths.distinct().size > 1,
                "Widths are still equal at big font: $widths",
            )
        } finally {
            scene.closeFrames()
        }
    }
}
