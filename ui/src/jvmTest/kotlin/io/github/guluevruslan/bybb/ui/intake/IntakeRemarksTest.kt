package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.history.YearMonth
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePause
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.settings.LanguageChoice
import io.github.guluevruslan.bybb.core.settings.ThemeChoice
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.food.CalendarKind
import io.github.guluevruslan.bybb.ui.history.historyState
import io.github.guluevruslan.bybb.ui.history.HistoryScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsAppScreen
import io.github.guluevruslan.bybb.ui.settings.SettingsChoiceSheet
import io.github.guluevruslan.bybb.ui.settings.weightUnitChoiceText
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class IntakeRemarksTest {
    private val ru = Locale.forLanguageTag("ru")
    private val en = Locale.ENGLISH
    private val today = LocalDate(2026, 12, 24)
    private val tomorrow = LocalDate(2026, 12, 25)

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        times: List<LocalTime> = listOf(LocalTime(8, 0), LocalTime(20, 0)),
    ) = IntakePlan(
        from = from,
        start = start,
        repeat = repeat,
        end = end,
        times = times.map { IntakeTime(it, 1000) },
    )

    private fun item(
        id: String = "i1",
        name: String = "Железо",
        plans: List<IntakePlan> = listOf(plan()),
        pauses: List<IntakePause> = emptyList(),
    ) = IntakeItem(
        id = id,
        name = name,
        unit = DoseUnit.TABLET,
        plans = plans,
        pauses = pauses,
    )

    private class FakeIntake(
        items: List<IntakeItem>,
        initialRecords: List<IntakeRecord> = emptyList(),
    ) {
        val recordsFlow = MutableStateFlow(initialRecords)
        val writes = mutableListOf<String>()
        val source = IntakeSource(
            items = flowOf(items),
            records = { from, to ->
                recordsFlow.map { list -> list.filter { it.day >= from && it.day <= to } }
            },
            mark = { record -> writes += "mark:${record.itemId}:${record.day}" },
            markAll = { list -> writes += "markAll:${list.size}" },
            clearMark = { itemId, day, _ -> writes += "clear:$itemId:$day" },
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

    private fun ImageComposeScene.unmergedNodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.unmergedRootSemanticsNode) }
        return result
    }

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun ImageComposeScene.allTexts(): List<String> = nodes().map { it.text() }

    private fun ImageComposeScene.clickNode(
        node: SemanticsNode,
        time: Long = 200_000_000L,
    ) {
        val center = node.boundsInRoot.center
        click(center.x, center.y) { frame(time) }
        repeat(20) { frame(time + 16_000_000L * (it + 1)) }
    }

    private fun assertNear(expected: Float, actual: Float, message: String) {
        assertTrue(abs(expected - actual) <= 1.5f, "$message: $expected vs $actual")
    }

    @Test
    fun doseRowAt360IsOneLine() = withLocale(ru) {
        val state = IntakeState().apply {
            openAdd()
            openEditor(newIntakeDraft("Омега-3", today, DoseUnit.CAPSULE))
        }
        val fake = FakeIntake(emptyList())
        val scene = testScene(width = 360, height = 800, density = Density(1f)) {
            BybbTheme(dark = false) {
                IntakeHost(
                    state = state,
                    source = fake.source,
                    language = "ru",
                    today = today,
                    currentTime = { LocalTime(10, 15) },
                    onMessage = {},
                    onCalendar = {},
                )
            }
        }
        try {
            repeat(20) { scene.frame((it + 1) * 16_000_000L) }
            val nodes = scene.nodes()
            val time = nodes.first { it.text() == "08:00" }
            val field = nodes.first { it.description() == "Доза в 08:00" }
            assertNear(time.boundsInRoot.center.y, field.boundsInRoot.center.y, "Centres differ")
            assertTrue(time.boundsInRoot.right <= field.boundsInRoot.left, "Not in one row")
            val grid = field.boundsInRoot
            assertTrue(grid.left > 0f && grid.right < 360f, "Field off screen: $grid")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun calendarSwitchChipsAt360AreOneLine() = withLocale(ru) {
        val scene = testScene(width = 360, height = 800, density = Density(1f)) {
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
                    intakes = {},
                )
            }
        }
        try {
            repeat(6) { scene.frame((it + 1) * 16_000_000L) }
            val nodes = scene.nodes()
            val chips = listOf("Тренировки", "Питание", "Приёмы").map { label ->
                nodes.first { it.text() == label }
            }
            val centers = chips.map { it.boundsInRoot.center.y }
            centers.forEach { assertNear(centers[0], it, "Chips on different lines") }
            val bounds: List<Rect> = chips.map { it.boundsInRoot }
            assertTrue(bounds.last().right <= 360f, "Chip off screen: ${bounds.last()}")
            for (index in 0 until bounds.lastIndex) {
                assertTrue(
                    bounds[index].right <= bounds[index + 1].left,
                    "Chips overlap: ${bounds[index]} and ${bounds[index + 1]}",
                )
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun futureDayIsReadOnlyAndBackToTodayWorks() = withLocale(ru) {
        val fake = FakeIntake(listOf(item()))
        val state = IntakeState(selectedDay = tomorrow)
        val scene = testScene(width = 360, height = 800, density = Density(1f)) {
            BybbTheme(dark = false) {
                IntakeHost(
                    state = state,
                    source = fake.source,
                    language = "ru",
                    today = today,
                    currentTime = { LocalTime(10, 15) },
                    onMessage = {},
                    onCalendar = {},
                )
            }
        }
        try {
            repeat(20) { scene.frame((it + 1) * 16_000_000L) }
            val texts = scene.allTexts()
            assertTrue(texts.any { it == "По плану: 2 приёма" }, "Planned line missing: $texts")
            assertTrue(texts.any { it == "Железо" }, "Row missing: $texts")
            assertTrue(texts.none { it == "Принять всё" }, "Take all is shown: $texts")
            assertTrue(texts.none { it == "Принято" }, "Summary is shown: $texts")
            assertTrue(texts.none { it == "Добавить" }, "Add action is shown on a future day: $texts")
            assertTrue(texts.any { it == "К сегодня" }, "Back to today missing: $texts")
            val nodes = scene.nodes()
            assertTrue(
                nodes.none { it.description() == "Отметить: Железо" },
                "Future row has a mark button",
            )
            assertTrue(
                nodes.none { node ->
                    SemanticsActions.OnClick in node.config &&
                        node.text() == "Железо"
                },
                "Future row is clickable",
            )
            scene.clickNode(nodes.first { it.text() == "Железо" })
            assertTrue(fake.writes.isEmpty(), "Future row wrote: ${fake.writes}")
            assertNull(state.sheet)

            scene.clickNode(scene.nodes().first { it.text() == "К сегодня" })
            assertNull(state.selectedDay)
            assertTrue(scene.allTexts().any { it == "Сегодня" }, "Today title missing")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun midnightTurnsTomorrowIntoTodayWithMarks() = withLocale(ru) {
        val fake = FakeIntake(listOf(item()))
        val state = IntakeState(selectedDay = tomorrow)
        val scene = testScene(width = 360, height = 800, density = Density(1f)) {
            BybbTheme(dark = false) {
                IntakeHost(
                    state = state,
                    source = fake.source,
                    language = "ru",
                    today = tomorrow,
                    currentTime = { LocalTime(10, 15) },
                    onMessage = {},
                    onCalendar = {},
                )
            }
        }
        try {
            repeat(20) { scene.frame((it + 1) * 16_000_000L) }
            val texts = scene.allTexts()
            assertTrue(texts.any { it == "Принято 0 из 2" }, "Summary missing on the new today: $texts")
            val mark = scene.nodes().first { it.description() == "Отметить: Железо" }
            scene.clickNode(mark)
            assertEquals("mark:i1:$tomorrow", fake.writes.single())
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restoredFutureSheetRefusesToWrite() = withLocale(ru) {
        val fake = FakeIntake(listOf(item()))
        val values = IntakeState(selectedDay = tomorrow).let { base ->
            base.openSheet(
                itemId = "i1",
                day = tomorrow,
                time = LocalTime(8, 0),
                amount = "1",
                takenAt = LocalTime(8, 0),
            )
            base.saveValues()
        }
        val restored = IntakeState.restore(values)
        assertTrue(restored.sheet?.day == tomorrow)
        val scene = testScene(width = 360, height = 800, density = Density(1f)) {
            BybbTheme(dark = false) {
                IntakeHost(
                    state = restored,
                    source = fake.source,
                    language = "ru",
                    today = today,
                    currentTime = { LocalTime(10, 15) },
                    onMessage = {},
                    onCalendar = {},
                )
            }
        }
        try {
            repeat(20) { scene.frame((it + 1) * 16_000_000L) }
            val taken = scene.nodes().first { it.text() == "Принято" }
            scene.clickNode(taken)
            assertTrue(fake.writes.isEmpty(), "Future sheet wrote: ${fake.writes}")
            val skip = scene.nodes().firstOrNull { it.text() == "Пропустить" }
            if (skip != null) {
                scene.clickNode(skip)
                assertTrue(fake.writes.isEmpty(), "Future skip wrote: ${fake.writes}")
            }
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun itemActionsHaveIconsAndAlignedTexts() {
        assertTrue(BybbIconKind.PAUSE.path.isNotEmpty())
        assertTrue(BybbIconKind.STOP.path.isNotEmpty())
        withLocale(ru) {
            val fake = FakeIntake(listOf(item()))
            val state = IntakeState().apply {
                openList()
                openItem("i1")
            }
            val scene = testScene(width = 360, height = 1400, density = Density(1f)) {
                BybbTheme(dark = false) {
                    IntakeHost(
                        state = state,
                        source = fake.source,
                        language = "ru",
                        today = today,
                        currentTime = { LocalTime(10, 15) },
                        onMessage = {},
                        onCalendar = {},
                    )
                }
            }
            try {
                repeat(20) { scene.frame((it + 1) * 16_000_000L) }
                val nodes = scene.unmergedNodes()
                val pause = nodes.first { it.text() == "Поставить на паузу" }
                val finish = nodes.first { it.text() == "Закончить приём" }
                val delete = nodes.first { it.text() == "Удалить" }
                val lefts = listOf(pause, finish, delete).map { it.boundsInRoot.left }
                lefts.forEach { assertNear(lefts[0], it, "Action texts start differently") }
                assertTrue(lefts[0] >= 30f, "Text has no room for an icon: $lefts")
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun pausedItemContinueHasAnIconAndAlignedText() = withLocale(ru) {
        val fake = FakeIntake(
            listOf(item(pauses = listOf(IntakePause(LocalDate(2026, 12, 20), null)))),
        )
        val state = IntakeState().apply {
            openList()
            openItem("i1")
        }
        val scene = testScene(width = 360, height = 1400, density = Density(1f)) {
            BybbTheme(dark = false) {
                IntakeHost(
                    state = state,
                    source = fake.source,
                    language = "ru",
                    today = today,
                    currentTime = { LocalTime(10, 15) },
                    onMessage = {},
                    onCalendar = {},
                )
            }
        }
        try {
            repeat(20) { scene.frame((it + 1) * 16_000_000L) }
            val button = scene.nodes().first { it.text() == "Продолжить" }
            val text = scene.unmergedNodes().first { it.text() == "Продолжить" }
            val leftFree = text.boundsInRoot.left - 32f - button.boundsInRoot.left
            val rightFree = button.boundsInRoot.right - text.boundsInRoot.right
            assertTrue(
                abs(leftFree - rightFree) <= 2f,
                "Resume icon and text are not centred: left $leftFree, right $rightFree",
            )
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun restoredFutureCalendarDayShowsCard() = withLocale(ru) {
        val fake = FakeIntake(listOf(item()))
        val restored = IntakeState.restore(IntakeState(calendarDay = tomorrow).saveValues())
        val scene = testScene(width = 360, height = 800, density = Density(1f)) {
            BybbTheme(dark = false) {
                IntakeCalendarHost(
                    state = restored,
                    source = fake.source,
                    language = "ru",
                    today = today,
                    onMessage = {},
                    onOpenDay = {},
                )
            }
        }
        try {
            repeat(20) { scene.frame((it + 1) * 16_000_000L) }
            val texts = scene.allTexts()
            assertTrue(texts.any { it == "25 декабря" }, "Day title missing: $texts")
            assertTrue(texts.any { it == "По плану: 2 приёма" }, "Day summary missing: $texts")
            assertTrue(texts.any { it == "08:00" }, "Row time missing: $texts")
            assertTrue(texts.any { it == "Железо" }, "Row name missing: $texts")
            assertTrue(texts.any { it == "1\u00A0таблетка" }, "Row dose missing: $texts")
            assertTrue(texts.any { it == "по плану" }, "Planned legend missing: $texts")
            assertFalse(texts.any { it == "Открыть день" }, "Future day has an open button")
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun settingsWeightOptionsShowFullUnits() {
        withLocale(ru) {
            val scene = testScene(width = 360, height = 800, density = Density(1f)) {
                BybbTheme(dark = false) {
                    val options = listOf(
                        weightUnitChoiceText(WeightUnit.KG),
                        weightUnitChoiceText(WeightUnit.LB),
                    )
                    SettingsChoiceSheet(
                        title = "Единицы веса",
                        options = options,
                        selectedIndex = 1,
                        onSelect = {},
                        onClose = {},
                    )
                }
            }
            try {
                repeat(6) { scene.frame((it + 1) * 16_000_000L) }
                val texts = scene.allTexts()
                assertTrue("Килограммы (кг)" in texts, "Russian kg option missing: $texts")
                assertTrue("Фунты (lb)" in texts, "Russian lb option missing: $texts")
            } finally {
                scene.closeFrames()
            }
        }
        withLocale(en) {
            val scene = testScene(width = 360, height = 800, density = Density(1f)) {
                BybbTheme(dark = false) {
                    val options = listOf(
                        weightUnitChoiceText(WeightUnit.KG),
                        weightUnitChoiceText(WeightUnit.LB),
                    )
                    SettingsChoiceSheet(
                        title = "Units of weight",
                        options = options,
                        selectedIndex = 1,
                        onSelect = {},
                        onClose = {},
                    )
                }
            }
            try {
                repeat(6) { scene.frame((it + 1) * 16_000_000L) }
                val texts = scene.allTexts()
                assertTrue("Kilograms (kg)" in texts, "English kg option missing: $texts")
                assertTrue("Pounds (lbs)" in texts, "English lb option missing: $texts")
            } finally {
                scene.closeFrames()
            }
        }
    }

    @Test
    fun settingsAppRowShowsFullUnit() = withLocale(ru) {
        val scene = testScene(width = 360, height = 800, density = Density(1f)) {
            BybbTheme(dark = false) {
                SettingsAppScreen(
                    backTitle = "Настройки",
                    language = LanguageChoice.SYSTEM,
                    theme = ThemeChoice.SYSTEM,
                    notificationsEnabled = false,
                    onBack = {},
                    onNotifications = {},
                    onLanguage = {},
                    onTheme = {},
                    weightUnit = WeightUnit.LB,
                )
            }
        }
        try {
            repeat(6) { scene.frame((it + 1) * 16_000_000L) }
            val texts = scene.allTexts()
            assertTrue(
                "Единицы веса Фунты (lb)" in texts,
                "Row with full unit missing: $texts",
            )
        } finally {
            scene.closeFrames()
        }
    }

}
