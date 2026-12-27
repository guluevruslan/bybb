package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakeKind
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRecord
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeStatus
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.packStart
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class IntakePackAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        start: LocalDate = from,
        pack: IntakeRepeat.Pack = IntakeRepeat.Pack.P28,
        time: LocalTime = LocalTime(21, 0),
    ) = IntakePlan(
        from = from,
        start = start,
        repeat = pack,
        end = CourseEnd.Never,
        times = listOf(IntakeTime(time, 1000)),
    )

    private fun item(
        id: String = "p1",
        name: String = "Противозачаточные",
        plans: List<IntakePlan> = listOf(plan()),
    ) = IntakeItem(
        id = id,
        name = name,
        kind = IntakeKind.CONTRACEPTIVE,
        unit = DoseUnit.TABLET,
        meal = MealRelation.ANY,
        plans = plans,
    )

    private class FakeIntake(
        initialItems: List<IntakeItem> = emptyList(),
        initialRecords: List<IntakeRecord> = emptyList(),
    ) {
        val itemsFlow = MutableStateFlow(initialItems)
        val recordsFlow = MutableStateFlow(initialRecords)
        val calls = mutableListOf<String>()
        private var nextId = 1

        private fun apply(record: IntakeRecord) {
            recordsFlow.value = recordsFlow.value.filterNot {
                it.itemId == record.itemId && it.day == record.day && it.time == record.time
            } + record
        }

        val source = IntakeSource(
            items = itemsFlow,
            records = { from, to ->
                recordsFlow.map { list -> list.filter { it.day >= from && it.day <= to } }
            },
            mark = { record ->
                calls += "mark:${record.itemId}:${record.day}:${record.status.name}:" +
                    "${record.amountMilli}:" +
                    (record.takenAt?.let(::formatIntakeTime) ?: "null")
                apply(record)
            },
            markAll = { records -> records.forEach(::apply) },
            clearMark = { itemId, day, time ->
                calls += "clear:$itemId:$day:${formatIntakeTime(time)}"
                recordsFlow.value = recordsFlow.value.filterNot {
                    it.itemId == itemId && it.day == day && it.time == time
                }
            },
            saveItem = { item ->
                calls += "save:${item.name}"
                val id = item.id.ifEmpty { "n${nextId++}" }
                val saved = item.copy(id = id)
                itemsFlow.value = itemsFlow.value.filterNot { it.id == id } + saved
                id
            },
        )
    }

    private class Clock {
        private var time = 0L

        fun render(scene: ImageComposeScene) {
            time += 16_000_000L
            scene.frame(time)
        }

        fun settle(scene: ImageComposeScene) = repeat(20) { render(scene) }

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.click(x, y) { render(it) }
        }
    }

    private inner class Harness(
        val fake: FakeIntake = FakeIntake(),
        val state: IntakeState = IntakeState(),
    ) {
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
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

        init {
            repeat(3) { clock.render(scene) }
        }

        fun waitUntil(condition: () -> Boolean) {
            repeat(160) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), "Condition did not become true")
        }

        fun settle() = clock.settle(scene)

        fun clickNode(node: SemanticsNode) {
            val center = node.boundsInRoot.center
            clock.click(scene, center.x, center.y)
        }

        fun clickText(text: String) {
            clickNode(scene.nodeByText(text))
            clock.settle(scene)
        }

        fun clickRowPrefix(prefix: String) {
            clickNode(scene.nodeByClickableTextPrefix(prefix))
            clock.settle(scene)
        }

        fun clickDescription(description: String) {
            clickNode(scene.nodeByDescription(description))
            clock.settle(scene)
        }

        fun close() = scene.closeFrames()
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

    private fun SemanticsNode.text(): String =
        if (SemanticsProperties.Text in config) {
            config[SemanticsProperties.Text].joinToString(" ") { it.text }
        } else {
            ""
        }

    private fun SemanticsNode.description(): String =
        if (SemanticsProperties.ContentDescription in config) {
            config[SemanticsProperties.ContentDescription].joinToString(" ")
        } else {
            ""
        }

    private fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
        if (key in this) this[key] else null

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeByClickableTextPrefix(prefix: String): SemanticsNode =
        nodes().firstOrNull { node ->
            SemanticsActions.OnClick in node.config &&
                node.text().startsWith(prefix) &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Clickable node '$prefix' was not found")

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.hasText(text: String): Boolean =
        nodes().any { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.hasTextPrefix(prefix: String): Boolean =
        nodes().any { node ->
            node.text().startsWith(prefix) &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.hasDescription(description: String): Boolean =
        nodes().any { node ->
            node.description() == description &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }

    @Test
    fun nothingChosenAtFirstAndCreateWithBothSegments(): Unit = withLocale(ru) {
        val h = Harness(state = IntakeState().apply { openAdd() })
        try {
            h.waitUntil { h.scene.hasTextPrefix("Противозачаточные") }
            h.settle()
            h.clickRowPrefix("Противозачаточные Готовые")
            h.waitUntil { h.state.page == IntakePage.EDITOR }
            h.settle()
            val draft = assertNotNull(h.state.editor)
            assertEquals(IntakeKind.CONTRACEPTIVE, draft.kind)
            assertEquals("Противозачаточные", draft.name)
            assertNull(draft.packScheme)
            assertFalse(draft.packCanSave)
            assertTrue(h.scene.hasText("Схема"))
            assertTrue(h.scene.hasTextPrefix("21 + 7 дней перерыва"))
            assertTrue(h.scene.hasTextPrefix("21 + 7 пустых"))
            assertTrue(h.scene.hasTextPrefix("24 + 4 пустых"))
            assertTrue(h.scene.hasTextPrefix("28 без перерыва"))
            assertTrue(h.scene.hasTextPrefix("Своя схема"))
            assertTrue(h.scene.hasText("Схема написана на упаковке и в инструкции."))
            assertTrue(h.scene.hasText("Сегодня"))
            assertTrue(h.scene.hasText("Начинаю пачку"))
            assertTrue(h.scene.hasText("Уже принимаю"))
            assertTrue(h.scene.hasTextPrefix("Начало"))
            assertTrue(h.scene.hasTextPrefix("Время"))
            assertTrue(h.scene.hasText("Время 21:00"))

            // Without a scheme nothing is saved.
            h.clickText("Сохранить")
            h.settle()
            assertTrue(h.fake.calls.isEmpty())
            assertEquals(IntakePage.EDITOR, h.state.page)

            // First segment: starting a pack today.
            h.clickRowPrefix("21 + 7 пустых")
            h.settle()
            assertEquals(PackScheme.P21_7_EMPTY, h.state.editor?.packScheme)
            assertTrue(h.state.editor?.packCanSave == true)
            h.clickText("Сохранить")
            h.waitUntil { h.fake.calls.size == 1 }
            h.waitUntil { h.state.page == IntakePage.DAY }
            h.settle()
            val first = h.fake.itemsFlow.value.single()
            assertEquals(IntakeKind.CONTRACEPTIVE, first.kind)
            assertEquals(DoseUnit.TABLET, first.unit)
            assertEquals(MealRelation.ANY, first.meal)
            assertEquals("Противозачаточные", first.name)
            val firstPlan = first.plans.single()
            assertEquals(today, firstPlan.from)
            assertEquals(today, firstPlan.start)
            assertEquals(IntakeRepeat.Pack(21, 7, 0), firstPlan.repeat)
            assertEquals(CourseEnd.Never, firstPlan.end)
            assertEquals(listOf(IntakeTime(LocalTime(21, 0), 1000)), firstPlan.times)

            // Second segment: already taking, pill 10 today.
            h.state.openAdd()
            h.settle()
            h.clickRowPrefix("Противозачаточные Готовые")
            h.waitUntil { h.state.page == IntakePage.EDITOR }
            h.settle()
            h.clickRowPrefix("24 + 4 пустых")
            h.settle()
            h.clickText("Уже принимаю")
            h.settle()
            assertTrue(h.scene.hasTextPrefix("Таблетка по счёту"))
            assertFalse(h.scene.hasTextPrefix("Начало"))
            repeat(9) {
                h.clickDescription("Таблетка по счёту: больше")
            }
            assertEquals("10", h.state.editor?.packPill)
            h.clickText("Сохранить")
            h.waitUntil { h.fake.calls.size == 2 }
            h.waitUntil { h.state.page == IntakePage.DAY }
            val second = h.fake.itemsFlow.value.first { it.id != first.id }
            val secondPlan = second.plans.single()
            assertEquals(today, secondPlan.from)
            assertEquals(packStart(today, 10), secondPlan.start)
            assertEquals(IntakeRepeat.Pack(24, 4, 0), secondPlan.repeat)
            assertEquals(listOf(IntakeTime(LocalTime(21, 0), 1000)), secondPlan.times)

            // The custom scheme opens its three steppers inside the card.
            h.state.openAdd()
            h.settle()
            h.clickRowPrefix("Противозачаточные Готовые")
            h.waitUntil { h.state.page == IntakePage.EDITOR }
            h.settle()
            h.clickRowPrefix("Своя схема")
            h.settle()
            assertTrue(h.scene.hasText("Активные"))
            assertTrue(h.scene.hasText("Пустые"))
            assertTrue(h.scene.hasText("Дни перерыва"))
        } finally {
            h.close()
        }
    }

    @Test
    fun markTodayAndUnmark(): Unit = withLocale(ru) {
        val h = Harness(
            fake = FakeIntake(initialItems = listOf(item())),
            state = IntakeState().apply {
                openList()
                openItem("p1")
            },
        )
        try {
            h.waitUntil { h.scene.hasText("Эта пачка") }
            h.settle()
            assertTrue(h.scene.hasText("Сегодня в 21:00"))
            assertTrue(h.scene.hasText("Таблетка 24 из 28"))
            assertTrue(h.scene.hasText("Сегодня в 21:00"))
            assertTrue(h.scene.hasText("принято"))
            assertTrue(h.scene.hasText("не отмечено"))
            assertTrue(h.scene.hasText("впереди"))
            assertTrue(h.scene.hasText("пустая"))
            assertTrue(h.scene.hasDescription("Таблетка 24, 24 декабря, сегодня"))
            assertTrue(h.scene.hasDescription("Таблетка 25, 25 декабря, впереди"))
            // Three newest unmarked past pills are listed.
            assertTrue(h.scene.hasTextPrefix("Таблетка 23 не отмечена"))

            h.clickText("Принято")
            h.waitUntil { h.fake.calls.size == 1 }
            h.settle()
            val saved = h.fake.recordsFlow.value.single()
            assertEquals(IntakeStatus.TAKEN, saved.status)
            assertEquals(1000, saved.amountMilli)
            assertEquals(LocalTime(10, 15), saved.takenAt)
            assertEquals("mark:p1:2026-12-24:TAKEN:1000:10:15", h.fake.calls.single())
            h.waitUntil { h.scene.hasText("Принято в 10:15") }
            assertTrue(h.scene.hasText("Снять отметку"))
            assertFalse(h.scene.hasText("Принято"))

            h.clickText("Снять отметку")
            h.waitUntil { h.fake.calls.size == 2 }
            h.waitUntil { h.scene.hasText("Принято") }
            assertTrue(h.fake.recordsFlow.value.isEmpty())
        } finally {
            h.close()
        }
    }

    @Test
    fun unmarkedPillSheetAndSkippedCard(): Unit = withLocale(ru) {
        val h = Harness(
            fake = FakeIntake(initialItems = listOf(item())),
            state = IntakeState().apply {
                openList()
                openItem("p1")
            },
        )
        try {
            h.waitUntil { h.scene.hasText("Эта пачка") }
            h.waitUntil { h.scene.hasTextPrefix("Таблетка 23 не отмечена") }
            h.settle()
            h.clickRowPrefix("Таблетка 23 не отмечена")
            h.waitUntil { h.state.missedPill != null }
            h.settle()
            assertTrue(h.scene.hasText("Таблетка 23, 23 декабря"))
            assertTrue(h.scene.hasText("Эта таблетка не отмечена."))
            assertTrue(h.scene.hasText("Принято, забыли отметить"))
            assertTrue(h.scene.hasText("Пропущено"))
            assertTrue(h.scene.hasText("Если таблетка пропущена"))
            assertTrue(
                h.scene.hasText(
                    "Что делать, зависит от препарата и от номера таблетки. Это написано в " +
                        "инструкции, раздел о пропуске приёма. Если сомневаетесь, спросите " +
                        "врача или фармацевта.",
                ),
            )
            assertFalse(h.scene.hasText("Эта пачка"))

            h.clickText("Принято, забыли отметить")
            h.waitUntil { h.fake.calls.size == 1 }
            h.waitUntil { h.state.missedPill == null }
            h.settle()
            val taken = h.fake.recordsFlow.value.single()
            assertEquals(LocalDate(2026, 12, 23), taken.day)
            assertEquals(IntakeStatus.TAKEN, taken.status)
            assertNull(taken.takenAt)
            assertFalse(h.scene.hasTextPrefix("Таблетка 23 не отмечена"))

            // Skip the next unmarked pill, then open its intake sheet from the pack grid.
            h.waitUntil { h.scene.hasTextPrefix("Таблетка 22 не отмечена") }
            h.settle()
            h.clickRowPrefix("Таблетка 22 не отмечена")
            h.waitUntil { h.state.missedPill != null }
            h.settle()
            h.clickText("Пропущено")
            h.waitUntil { h.fake.calls.size == 2 }
            h.waitUntil { h.state.missedPill == null }
            h.settle()
            assertEquals(
                IntakeStatus.SKIPPED,
                h.fake.recordsFlow.value.first { it.day == LocalDate(2026, 12, 22) }.status,
            )
            h.waitUntil { h.scene.hasDescription("Таблетка 22, 22 декабря, пропущена") }
            h.settle()
            h.clickDescription("Таблетка 22, 22 декабря, пропущена")
            h.waitUntil { h.state.sheet != null }
            h.settle()
            assertTrue(h.scene.hasText("Если таблетка пропущена"))
            assertTrue(
                h.scene.hasText(
                    "Что делать, зависит от препарата и от номера таблетки. Это написано в " +
                        "инструкции, раздел о пропуске приёма. Если сомневаетесь, спросите " +
                        "врача или фармацевта.",
                ),
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun newPackEarlierWithoutMarkToday(): Unit = withLocale(ru) {
        val h = Harness(
            fake = FakeIntake(initialItems = listOf(item())),
            state = IntakeState().apply {
                openList()
                openItem("p1")
            },
        )
        try {
            h.waitUntil { h.scene.hasText("Эта пачка") }
            h.waitUntil { h.scene.hasText("Начать новую пачку раньше") }
            h.settle()
            h.clickText("Начать новую пачку раньше")
            h.waitUntil { h.state.packAsk }
            h.settle()
            assertTrue(h.scene.hasText("Начать новую пачку сегодня?"))
            assertTrue(h.scene.hasText("Сегодня будет таблетка 1."))
            h.clickText("Начать новую пачку")
            h.waitUntil { h.fake.calls.size == 1 }
            h.waitUntil { !h.state.packAsk }
            h.settle()
            val saved = h.fake.itemsFlow.value.single()
            assertEquals(2, saved.plans.size)
            assertEquals(LocalDate(2026, 12, 1), saved.plans.first().from)
            assertEquals(LocalDate(2026, 12, 1), saved.plans.first().start)
            val last = saved.plans.last()
            assertEquals(today, last.from)
            assertEquals(today, last.start)
            assertEquals(IntakeRepeat.Pack.P28, last.repeat)
            h.waitUntil { h.scene.hasText("Таблетка 1 из 28") }
        } finally {
            h.close()
        }
    }

    @Test
    fun newPackEarlierWithMarkTodayStartsTomorrow(): Unit = withLocale(ru) {
        val marked = IntakeRecord(
            itemId = "p1",
            day = today,
            time = LocalTime(21, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalTime(21, 4),
        )
        val h = Harness(
            fake = FakeIntake(initialItems = listOf(item()), initialRecords = listOf(marked)),
            state = IntakeState().apply {
                openList()
                openItem("p1")
            },
        )
        try {
            h.waitUntil { h.scene.hasText("Принято в 21:04") }
            h.waitUntil { h.scene.hasText("Начать новую пачку раньше") }
            h.settle()
            h.clickText("Начать новую пачку раньше")
            h.waitUntil { h.state.packAsk }
            h.settle()
            assertTrue(h.scene.hasText("Начать новую пачку завтра?"))
            assertTrue(h.scene.hasText("Завтра будет таблетка 1."))
            h.clickText("Начать новую пачку")
            h.waitUntil { h.fake.calls.size == 1 }
            h.waitUntil { !h.state.packAsk }
            h.settle()
            val saved = h.fake.itemsFlow.value.single()
            val last = saved.plans.last()
            assertEquals(LocalDate(2026, 12, 25), last.from)
            assertEquals(LocalDate(2026, 12, 25), last.start)
            assertEquals(2, saved.plans.size)
        } finally {
            h.close()
        }
    }

    @Test
    fun editingOnlyTheTimeKeepsStart(): Unit = withLocale(ru) {
        val stored = item(
            id = "p1",
            plans = listOf(
                plan(
                    from = LocalDate(2026, 12, 10),
                    start = LocalDate(2026, 12, 10),
                    pack = IntakeRepeat.Pack.P21_7_EMPTY,
                ),
            ),
        )
        val h = Harness(
            fake = FakeIntake(initialItems = listOf(stored)),
            state = IntakeState().apply {
                openList()
                openItem("p1")
            },
        )
        try {
            h.waitUntil { h.scene.hasText("Таблетка 15 из 28") }
            h.waitUntil { h.scene.hasDescription("Изменить") }
            h.settle()
            h.clickDescription("Изменить")
            h.waitUntil { h.state.page == IntakePage.EDITOR }
            h.settle()
            val draft = assertNotNull(h.state.editor)
            assertEquals(PackScheme.P21_7_EMPTY, draft.packScheme)
            assertEquals(PackMode.ALREADY, draft.packMode)
            assertEquals("15", draft.packPill)
            h.clickRowPrefix("Время 21:00")
            h.waitUntil { h.state.editorTimeId != null }
            h.settle()
            assertTrue(h.scene.hasText("Время"))
            h.state.setEditorTime(20, 0)
            h.settle()
            h.clickText("Сохранить")
            h.waitUntil { h.fake.calls.size == 1 }
            h.waitUntil { h.state.page == IntakePage.ITEM("p1") }
            h.settle()
            val saved = h.fake.itemsFlow.value.single()
            assertEquals(2, saved.plans.size)
            assertEquals(stored.plans.single(), saved.plans.first())
            val last = saved.plans.last()
            assertEquals(today, last.from)
            assertEquals(LocalDate(2026, 12, 10), last.start)
            assertEquals(IntakeRepeat.Pack.P21_7_EMPTY, last.repeat)
            assertEquals(listOf(IntakeTime(LocalTime(20, 0), 1000)), last.times)
            assertTrue(h.scene.hasText("Сегодня в 20:00"))
        } finally {
            h.close()
        }
    }

    @Test
    fun finishedPackTakesAgainWithStartToday(): Unit = withLocale(ru) {
        val finished = item(
            id = "p1",
            plans = listOf(
                plan(
                    from = LocalDate(2026, 12, 1),
                    start = LocalDate(2026, 12, 1),
                    pack = IntakeRepeat.Pack.P28,
                ),
            ),
        ).copy(finishedOn = LocalDate(2026, 12, 20))
        val h = Harness(
            fake = FakeIntake(initialItems = listOf(finished)),
            state = IntakeState().apply {
                openList()
                openItem("p1")
            },
        )
        try {
            h.waitUntil { h.scene.hasText("Принимать снова") }
            h.settle()
            assertFalse(h.scene.hasText("Поставить на паузу"))
            assertFalse(h.scene.hasText("Закончить курс"))
            h.clickText("Принимать снова")
            h.waitUntil { h.state.page == IntakePage.EDITOR }
            h.settle()
            val draft = assertNotNull(h.state.editor)
            assertEquals(PackMode.STARTING, draft.packMode)
            assertEquals(today, draft.start)
            assertEquals(PackScheme.P28, draft.packScheme)
            assertTrue(h.scene.hasText("Начинаю пачку"))
            h.clickText("Сохранить")
            h.waitUntil { h.fake.calls.size == 1 }
            h.waitUntil { h.state.page == IntakePage.ITEM("p1") }
            h.settle()
            val saved = h.fake.itemsFlow.value.single()
            assertNull(saved.finishedOn)
            assertEquals(2, saved.plans.size)
            val last = saved.plans.last()
            assertEquals(today, last.from)
            assertEquals(today, last.start)
            assertEquals(IntakeRepeat.Pack.P28, last.repeat)
            h.waitUntil { h.scene.hasText("Таблетка 1 из 28") }
        } finally {
            h.close()
        }
    }

    @Test
    fun timeChangedInMiddleMarksPastAndUnmarksTodayAtRecordTime(): Unit = withLocale(ru) {
        val stored = item(
            id = "p1",
            plans = listOf(
                plan(
                    from = LocalDate(2026, 12, 1),
                    start = LocalDate(2026, 12, 1),
                    pack = IntakeRepeat.Pack.P28,
                    time = LocalTime(21, 0),
                ),
                plan(
                    from = today,
                    start = LocalDate(2026, 12, 1),
                    pack = IntakeRepeat.Pack.P28,
                    time = LocalTime(20, 0),
                ),
            ),
        )
        val oldMark = IntakeRecord(
            itemId = "p1",
            day = today,
            time = LocalTime(21, 0),
            status = IntakeStatus.TAKEN,
            amountMilli = 1000,
            takenAt = LocalTime(21, 4),
        )
        val h = Harness(
            fake = FakeIntake(initialItems = listOf(stored), initialRecords = listOf(oldMark)),
            state = IntakeState().apply {
                openList()
                openItem("p1")
            },
        )
        try {
            h.waitUntil { h.scene.hasText("Принято в 21:04") }
            h.waitUntil { h.scene.hasTextPrefix("Таблетка 23 не отмечена") }
            h.settle()
            assertTrue(h.scene.hasText("Сегодня в 20:00"))
            h.clickText("Снять отметку")
            h.waitUntil { h.fake.calls.size == 1 }
            assertEquals("clear:p1:2026-12-24:21:00", h.fake.calls.single())
            h.waitUntil { h.scene.hasText("Принято") }
            h.waitUntil { h.scene.hasTextPrefix("Таблетка 23 не отмечена") }
            h.settle()
            h.clickRowPrefix("Таблетка 23 не отмечена")
            h.waitUntil { h.state.missedPill != null }
            h.settle()
            h.clickText("Принято, забыли отметить")
            h.waitUntil { h.fake.calls.size == 2 }
            h.waitUntil { h.state.missedPill == null }
            val marked = h.fake.recordsFlow.value.single()
            assertEquals(LocalDate(2026, 12, 23), marked.day)
            assertEquals(LocalTime(21, 0), marked.time)
            assertEquals(IntakeStatus.TAKEN, marked.status)
        } finally {
            h.close()
        }
    }
}
