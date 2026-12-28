package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.intake.CourseEnd
import io.github.guluevruslan.bybb.core.intake.DoseUnit
import io.github.guluevruslan.bybb.core.intake.IntakeItem
import io.github.guluevruslan.bybb.core.intake.IntakePlan
import io.github.guluevruslan.bybb.core.intake.IntakeRepeat
import io.github.guluevruslan.bybb.core.intake.IntakeTime
import io.github.guluevruslan.bybb.core.intake.MealRelation
import io.github.guluevruslan.bybb.core.intake.PeriodUnit
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.Workout
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.testing.NoProgramActions
import io.github.guluevruslan.bybb.ui.testing.NoWorkoutActions
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.description
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.hasClickableTextPrefix
import io.github.guluevruslan.bybb.ui.testing.hasText
import io.github.guluevruslan.bybb.ui.testing.isShown
import io.github.guluevruslan.bybb.ui.testing.nodeByClickableTextPrefix
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.role
import io.github.guluevruslan.bybb.ui.testing.tab
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class IntakeAddAppTest {
    private val ru = Locale.forLanguageTag("ru")
    private val today = LocalDate(2026, 12, 24)
    private val now = Instant.parse("2026-12-24T10:15:00Z")

    private fun plan(
        from: LocalDate = LocalDate(2026, 12, 1),
        start: LocalDate = from,
        repeat: IntakeRepeat = IntakeRepeat.EveryDay,
        end: CourseEnd = CourseEnd.Never,
        time: LocalTime = LocalTime(8, 0),
        amountMilli: Int = 1000,
    ) = IntakePlan(
        from = from,
        start = start,
        repeat = repeat,
        end = end,
        times = listOf(IntakeTime(time, amountMilli)),
    )

    private fun item(
        id: String = "i1",
        name: String = "Железо",
        unit: DoseUnit = DoseUnit.TABLET,
        plans: List<IntakePlan> = listOf(plan()),
    ) = IntakeItem(
        id = id,
        name = name,
        unit = unit,
        plans = plans,
    )

    private class FakeIntake(
        initialItems: List<IntakeItem> = emptyList(),
    ) {
        val itemsFlow = MutableStateFlow(initialItems)
        val calls = mutableListOf<String>()
        var gate: CompletableDeferred<Unit>? = null
        var failNext = false
        private var nextId = 1

        val source = IntakeSource(
            items = itemsFlow,
            records = { _, _ -> flowOf(emptyList()) },
            mark = { error("Not used") },
            saveItem = { item ->
                calls += "save:${item.name}"
                gate?.await()
                if (failNext) {
                    failNext = false
                    throw IllegalStateException("Write failed")
                }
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
        val state: AppState = AppState().apply { openMenu() },
        val intake: FakeIntake = FakeIntake(),
    ) {
        val clock = Clock()
        private var pointerTime = 1_000L
        val programs = MutableStateFlow(emptyList<Program>())
        val ownExercises = MutableStateFlow(emptyList<CatalogExercise>())
        val workout = MutableStateFlow<Workout?>(null)
        val notes = MutableStateFlow<Map<String, String>>(emptyMap())
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = programs,
                ownExercises = ownExercises,
                workout = workout,
                exerciseNotes = notes,
                actions = NoProgramActions,
                createExercise = { error("Not used") },
                workoutActions = NoWorkoutActions,
                today = today,
                dark = false,
                now = { now },
                zone = TimeZone.UTC,
                intakeSource = intake.source,
            )
        }

        init {
            repeat(3) { clock.render(scene) }
        }

        fun waitUntil(message: String? = null, condition: () -> Boolean) {
            repeat(160) {
                if (condition()) return
                clock.render(scene)
            }
            assertTrue(condition(), message ?: "Condition did not become true")
        }

        fun waitForContent() = waitUntil {
            scene.nodes().any { node -> node.text().isNotEmpty() || node.description().isNotEmpty() }
        }

        fun settle() = clock.settle(scene)

        fun close() = scene.closeFrames()

        fun clickNode(node: SemanticsNode) {
            val center = unclippedBounds(node).center
            clock.click(scene, center.x, center.y)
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

        fun clickText(text: String, prefix: Boolean = false) {
            clickNode(scene.nodeByText(text, prefix))
            clock.settle(scene)
        }

        fun clickRowPrefix(prefix: String) {
            clickNode(scene.nodeByClickableTextPrefix(prefix))
            clock.settle(scene)
        }

        fun clickTab(label: String) {
            clickNode(scene.tab(label))
            clock.settle(scene)
        }

        fun clickDescription(description: String) {
            clickNode(scene.nodeByDescription(description))
            clock.settle(scene)
        }

        fun scrollToDescription(description: String): SemanticsNode =
            scrollToNode(description) {
                scene.nodes().firstOrNull { it.description() == description }
            }

        fun scrollToText(text: String): SemanticsNode =
            scrollToNode(text) {
                scene.nodes().firstOrNull { it.text() == text }
            }

        private fun isInside(node: SemanticsNode, area: Rect): Boolean {
            val bounds = unclippedBounds(node)
            return bounds.width > 0f && bounds.height > 0f &&
                bounds.top >= area.top && bounds.bottom <= area.bottom &&
                bounds.left >= area.left && bounds.right <= area.right
        }

        private fun scrollValue(): Float? =
            scene.nodes().firstOrNull {
                SemanticsProperties.VerticalScrollAxisRange in it.config && it.isShown()
            }?.config?.valueOrNull(SemanticsProperties.VerticalScrollAxisRange)?.value?.invoke()

        private fun settleScroll(find: () -> SemanticsNode?) {
            var previous: Any? = null
            repeat(120) {
                clock.render(scene)
                val node = find()
                val current: Any = if (node != null) {
                    unclippedBounds(node)
                } else {
                    scrollValue() ?: return
                }
                if (current == previous) return
                previous = current
            }
        }

        private fun scrollToNode(label: String, find: () -> SemanticsNode?): SemanticsNode {
            var searchingUp = false
            repeat(120) {
                val header = scene.nodes().firstOrNull {
                    it.text() == "Что добавить" && it.isShown()
                }
                val save = scene.nodes().firstOrNull {
                    it.text() == "Сохранить" && it.isShown()
                }
                val scrollable = scene.nodes().firstOrNull {
                    SemanticsProperties.VerticalScrollAxisRange in it.config && it.isShown()
                }
                val viewport = scrollable?.let { unclippedBounds(it) }
                val top = maxOf(viewport?.top ?: 0f, header?.let { unclippedBounds(it).bottom } ?: 0f)
                val bottom = minOf(viewport?.bottom ?: 844f, save?.let { unclippedBounds(it).top } ?: 844f)
                val area = Rect(
                    viewport?.left ?: 0f,
                    top,
                    viewport?.right ?: 390f,
                    bottom,
                )
                val node = find()
                if (scrollable == null) {
                    if (node != null) {
                        clock.settle(scene)
                        return node
                    }
                    clock.render(scene)
                    return@repeat
                }
                if (node != null && isInside(node, area)) {
                    clock.settle(scene)
                    val settled = find()
                    if (settled != null && isInside(settled, area)) {
                        return settled
                    }
                    return@repeat
                }
                val bounds = node?.let { unclippedBounds(it) }
                val axis = scrollable.config.valueOrNull(SemanticsProperties.VerticalScrollAxisRange)
                val value = axis?.value?.invoke() ?: 0f
                val max = axis?.maxValue?.invoke() ?: 0f
                if (searchingUp && value <= 0f && (bounds == null || bounds.height <= 0f)) {
                    error("Node '$label' was not found")
                }
                val direction = when {
                    bounds != null && bounds.height > 0f && bounds.top < area.top -> -10f
                    bounds != null && bounds.height > 0f && bounds.bottom > area.bottom -> 10f
                    searchingUp -> -10f
                    value >= max -> {
                        searchingUp = true
                        -10f
                    }
                    else -> 10f
                }
                val x = viewport?.center?.x ?: 195f
                val y = area.center.y.coerceIn(area.top + 1f, maxOf(area.top + 1f, area.bottom - 1f))
                scene.sendPointerEvent(
                    PointerEventType.Scroll,
                    Offset(x, y),
                    scrollDelta = Offset(0f, direction),
                )
                settleScroll(find)
            }
            error("Node '$label' was not scrolled into view")
        }

        fun setText(description: String, text: String) {
            val node = scene.nodeByDescription(description)
            val result = node.config[SemanticsActions.SetText].action?.invoke(AnnotatedString(text))
            assertTrue(result == true, "Could not set the text of $description")
            clock.render(scene)
        }

        fun openFromMenu() {
            waitForContent()
            clock.settle(scene)
            clickTab("Меню")
            waitUntil { scene.hasClickableTextPrefix("БАДы и витамины") }
            clock.settle(scene)
            clickRowPrefix("БАДы и витамины")
            waitUntil { state.screen == AppScreen.Intakes }
            waitUntil { scene.nodes().any { it.role() == Role.Tab && it.text() == "Меню" } }
            clock.settle(scene)
        }

        private fun press(position: androidx.compose.ui.geometry.Offset, waitMs: Long = 50) {
            pointerTime += waitMs
            scene.sendPointerEvent(PointerEventType.Press, position, timeMillis = pointerTime)
            clock.render(scene)
        }

        private fun release(position: androidx.compose.ui.geometry.Offset, waitMs: Long = 100) {
            pointerTime += waitMs
            scene.sendPointerEvent(PointerEventType.Release, position, timeMillis = pointerTime)
            clock.render(scene)
        }

        fun dragWheel(label: String, rows: Float) {
            val bounds = scene.nodeByDescription(label).boundsInRoot
            val start = bounds.center
            val end = androidx.compose.ui.geometry.Offset(start.x, start.y - rows * 48f)
            press(start)
            val steps = maxOf(2, kotlin.math.round(kotlin.math.abs(rows) * 2f).toInt())
            for (step in 1..steps) {
                val fraction = step.toFloat() / steps
                val position = androidx.compose.ui.geometry.Offset(
                    start.x,
                    start.y + (end.y - start.y) * fraction,
                )
                pointerTime += 100
                scene.sendPointerEvent(PointerEventType.Move, position, timeMillis = pointerTime)
                clock.render(scene)
            }
            pointerTime += 300
            scene.sendPointerEvent(PointerEventType.Move, end, timeMillis = pointerTime)
            clock.render(scene)
            release(end, waitMs = 200)
            clock.settle(scene)
        }
    }

    private fun ImageComposeScene.hasTextPrefix(prefix: String): Boolean =
        nodes().any { node ->
            node.text().startsWith(prefix) &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }

    private fun ImageComposeScene.visibleTextCount(text: String): Int =
        nodes().count { node ->
            node.text() == text &&
                node.boundsInRoot.width > 0f &&
                node.boundsInRoot.height > 0f
        }

    @Test
    fun searchAndAddOmegaThree(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            assertTrue(h.scene.hasText("Что добавить"))
            assertTrue(h.scene.hasText("Частые БАДы"))
            assertTrue(h.scene.hasText("Своё название Впишите название сами"))
            assertFalse(h.scene.hasText("Лекарство"))
            assertFalse(h.scene.hasText("Противозачаточные"))
            assertFalse(h.scene.nodes().any { it.role() == Role.Tab })

            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            assertEquals(
                "Омега-3",
                h.scene.nodeByDescription("Название")
                    .config[SemanticsProperties.EditableText].text,
            )
            assertTrue(h.scene.hasText("Дозировка"))
            assertTrue(h.scene.hasText("Приёмы в день"))
            assertTrue(h.scene.hasText("08:00"))
            assertTrue(h.scene.hasTextPrefix("Повторять Каждый день"))
            assertTrue(h.scene.hasTextPrefix("Как долго принимать Без конца"))
            assertTrue(h.scene.hasText("Еда Не важно"))
            assertFalse(h.scene.nodes().any { it.role() == Role.Tab })

            h.clickText("Сохранить")
            h.waitUntil { h.intake.calls.size == 1 }
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
            h.waitUntil { h.scene.hasTextPrefix("Омега-3") }
            h.settle()

            val saved = h.intake.itemsFlow.value.single()
            assertEquals("Омега-3", saved.name)
            assertEquals(DoseUnit.CAPSULE, saved.unit)
            assertEquals(listOf(MealRelation.ANY), saved.plans.single().times.map { it.meal })
            val savedPlan = saved.plans.single()
            assertEquals(today, savedPlan.from)
            assertEquals(today, savedPlan.start)
            assertEquals(IntakeRepeat.EveryDay, savedPlan.repeat)
            assertEquals(CourseEnd.Never, savedPlan.end)
            assertEquals(listOf(IntakeTime(LocalTime(8, 0), 1000)), savedPlan.times)
            assertTrue(h.scene.nodes().any { it.role() == Role.Tab })
        } finally {
            h.close()
        }
    }

    @Test
    fun typedOwnNameAndSupplementSearch(): Unit = withLocale(ru) {
        val existing = item(id = "old", name = "Аспирин")
        val h = Harness(intake = FakeIntake(initialItems = listOf(existing)))
        try {
            h.openFromMenu()
            h.waitForContent()
            h.waitUntil { h.scene.hasTextPrefix("Аспирин") }
            h.settle()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()

            // The own name row opens the editor with an empty name and the capsule unit.
            h.clickRowPrefix("Своё название Впишите")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            assertEquals(
                "",
                h.scene.nodeByDescription("Название")
                    .config[SemanticsProperties.EditableText].text,
            )
            assertEquals(DoseUnit.CAPSULE, h.state.intake.editor?.unit)
            assertTrue(h.scene.hasText("Введите название"))
            h.clickText("Что добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()

            // Search offers one add row with the trimmed typed name.
            h.setText("Название", "  Аспирин  ")
            h.waitUntil { h.state.intake.addQuery == "  Аспирин  " }
            h.settle()
            assertTrue(h.scene.hasText("Уже в вашем списке"))
            assertTrue(h.scene.hasText("Аспирин"))
            assertTrue(h.scene.hasText("Среди готовых ничего нет"))
            assertTrue(h.scene.hasText("Добавить «Аспирин»"))
            assertFalse(h.scene.hasText("Добавить лекарство «Аспирин»"))

            h.clickText("Добавить «Аспирин»")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            assertEquals("Аспирин", h.state.intake.editor?.name)
            assertEquals(DoseUnit.CAPSULE, h.state.intake.editor?.unit)
            assertEquals("1", h.state.intake.editor?.times?.single()?.amount)
            h.clickText("Сохранить")
            h.waitUntil { h.intake.calls.size == 1 }
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
            h.settle()

            val saved = h.intake.itemsFlow.value
            assertEquals(2, saved.size)
            val created = saved.first { it.id != "old" }
            assertEquals("Аспирин", created.name)
            assertEquals(DoseUnit.CAPSULE, created.unit)
        } finally {
            h.close()
        }
    }

    @Test
    fun searchResultsHideTheExactActions(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.setText("Название", "Омега-3")
            h.waitUntil { h.state.intake.addQuery == "Омега-3" }
            h.settle()
            assertTrue(h.scene.hasText("Омега-3"))
            assertFalse(h.scene.hasText("Добавить «Омега-3»"))

            h.setText("Название", "омега")
            h.waitUntil { h.state.intake.addQuery == "омега" }
            h.settle()
            assertTrue(h.scene.hasText("Омега-3"))
            assertTrue(h.scene.hasText("Добавить «омега»"))
        } finally {
            h.close()
        }
    }

    @Test
    fun readySearchLeavesOutItemsAlreadyInTheList(): Unit = withLocale(ru) {
        val stored = listOf(
            item(id = "i1", name = "Железо"),
            item(id = "i2", name = "iron"),
        )
        val h = Harness(intake = FakeIntake(initialItems = stored))
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()

            // The ready entry is left out when its Russian name is in the list.
            h.setText("Название", "желез")
            h.waitUntil { h.state.intake.addQuery == "желез" }
            h.settle()
            assertTrue(h.scene.hasText("Уже в вашем списке"))
            assertEquals(1, h.scene.visibleTextCount("Железо"))
            assertFalse(h.scene.hasText("Среди готовых ничего нет"))

            // Its English name is compared too, ignoring case.
            h.setText("Название", "IRON")
            h.waitUntil { h.state.intake.addQuery == "IRON" }
            h.settle()
            assertTrue(h.scene.hasText("iron"))
            assertFalse(h.scene.hasText("Железо"))
            assertFalse(h.scene.hasText("Среди готовых ничего нет"))
        } finally {
            h.close()
        }
    }

    @Test
    fun unsavedSheetBlocksDiscardsAndSaves(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()

            // A blank name blocks saving and shows the hint under the button.
            h.setText("Название", "   ")
            h.waitUntil { h.state.intake.editor?.nameBlank == true }
            h.settle()
            assertTrue(h.scene.hasText("Введите название"))
            h.clickText("Что добавить")
            h.waitUntil { h.state.intake.editorAsk }
            h.settle()
            assertTrue(h.scene.hasText("Сохранить изменения?"))
            assertTrue(h.scene.hasText("Введите название"))
            assertTrue(h.scene.hasText("Не сохранять"))
            assertTrue(h.scene.hasText("Вернуться"))
            assertFalse(h.scene.hasText("Дозировка"))
            h.clickText("Вернуться")
            h.waitUntil { !h.state.intake.editorAsk }
            h.settle()
            assertTrue(h.scene.hasText("Дозировка"))
            assertEquals("   ", h.state.intake.editor?.name)

            // A valid changed draft shows its name and can be saved or discarded.
            h.setText("Название", "Омега-3 новая")
            h.waitUntil { h.state.intake.editor?.name == "Омега-3 новая" }
            h.settle()
            h.clickText("Что добавить")
            h.waitUntil { h.state.intake.editorAsk }
            h.settle()
            assertTrue(h.scene.hasText("Сохранить изменения?"))
            assertTrue(h.scene.hasText("Омега-3 новая"))
            assertTrue(h.scene.hasText("Не сохранять"))
            assertTrue(h.scene.hasText("Сохранить"))
            assertFalse(h.scene.hasText("Проверьте дозу"))
            h.state.back()
            h.waitUntil { !h.state.intake.editorAsk }
            h.settle()

            // An invalid dose blocks saving with its own line.
            h.setText("Доза в 08:00", "")
            h.waitUntil { h.state.intake.editor?.doseInvalid == true }
            h.settle()
            h.clickText("Что добавить")
            h.waitUntil { h.state.intake.editorAsk }
            h.settle()
            assertTrue(h.scene.hasText("Проверьте дозу"))
            assertTrue(h.scene.hasText("Не сохранять"))
            assertFalse(h.scene.hasText("Сохранить"))
            h.clickText("Не сохранять")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            assertTrue(h.intake.calls.isEmpty())

            // Save straight from the sheet.
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            h.setText("Название", "Омега-3 новая")
            h.waitUntil { h.state.intake.editor?.name == "Омега-3 новая" }
            h.settle()
            h.clickText("Что добавить")
            h.waitUntil { h.state.intake.editorAsk }
            h.settle()
            h.clickText("Сохранить")
            h.waitUntil { h.intake.calls.size == 1 }
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
            h.settle()
            assertEquals("Омега-3 новая", h.intake.itemsFlow.value.single().name)
        } finally {
            h.close()
        }
    }

    @Test
    fun twoTapsSaveOnceAndFailureKeepsInput(): Unit = withLocale(ru) {
        val gate = FakeIntake()
        gate.gate = CompletableDeferred()
        val h = Harness(intake = gate)
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            val node = h.scene.nodeByText("Сохранить")
            val center = node.boundsInRoot.center
            h.clock.click(h.scene, center.x, center.y)
            h.clock.render(h.scene)
            h.clock.click(h.scene, center.x, center.y)
            h.clock.render(h.scene)
            h.waitUntil { gate.calls.size == 1 }
            assertEquals(1, gate.calls.size)
            assertEquals(IntakePage.EDITOR, h.state.intake.page)
            gate.gate?.complete(Unit)
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
            h.settle()
            assertEquals(1, gate.calls.size)
            assertEquals(1, gate.itemsFlow.value.size)
        } finally {
            h.close()
        }

        val failing = FakeIntake()
        failing.failNext = true
        val f = Harness(intake = failing)
        try {
            f.openFromMenu()
            f.waitForContent()
            f.clickText("Добавить")
            f.waitUntil { f.state.intake.page == IntakePage.ADD }
            f.settle()
            f.clickRowPrefix("Омега-3")
            f.waitUntil { f.state.intake.page == IntakePage.EDITOR }
            f.settle()
            f.setText("Название", "Омега-3 новая")
            f.waitUntil { f.state.intake.editor?.name == "Омега-3 новая" }
            f.settle()
            f.clickText("Сохранить")
            f.waitUntil { f.scene.hasText("Не удалось сохранить изменения") }
            assertTrue(failing.itemsFlow.value.isEmpty())
            assertFalse(f.state.intake.saving)
            assertEquals(IntakePage.EDITOR, f.state.intake.page)
            assertEquals("Омега-3 новая", f.state.intake.editor?.name)
            assertEquals(
                "Омега-3 новая",
                f.scene.nodeByDescription("Название")
                    .config[SemanticsProperties.EditableText].text,
            )
            f.settle()
            f.clickText("Сохранить")
            f.waitUntil { f.state.intake.page == IntakePage.DAY }
            f.settle()
            assertEquals(2, failing.calls.size)
            assertEquals("Омега-3 новая", failing.itemsFlow.value.single().name)
        } finally {
            f.close()
        }
    }

    @Test
    fun usedItemOpensStoredEditorWithLockedUnit(): Unit = withLocale(ru) {
        val stored = item(
            id = "i1",
            name = "Железо",
            unit = DoseUnit.TABLET,
            plans = listOf(plan(from = LocalDate(2026, 12, 1), start = LocalDate(2026, 12, 1))),
        )
        val h = Harness(intake = FakeIntake(initialItems = listOf(stored)))
        try {
            h.openFromMenu()
            h.waitForContent()
            h.waitUntil { h.scene.hasTextPrefix("Железо") }
            h.settle()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.setText("Название", "желез")
            h.waitUntil { h.state.intake.addQuery == "желез" }
            h.settle()
            assertTrue(h.scene.hasText("Уже в вашем списке"))
            assertTrue(h.scene.hasText("Железо"))
            h.clickDescription("Открыть Железо")
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.settle()
            assertTrue(h.scene.hasText("Железо"))
            h.clickDescription("Изменить")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            assertEquals("i1", h.state.intake.editor?.itemId)
            assertEquals(
                "Железо",
                h.scene.nodeByDescription("Название")
                    .config[SemanticsProperties.EditableText].text,
            )
            assertTrue(
                h.scene.hasText(
                    "Единицу нельзя сменить: на ней держится история. Добавьте БАД заново.",
                ),
            )
            val tablets = h.scene.nodeByText("Таблетки")
            assertEquals(true, tablets.config.valueOrNull(SemanticsProperties.Selected) ?: false)
            assertTrue(SemanticsProperties.Disabled in tablets.config)
            val capsules = h.scene.nodeByText("Капсулы")
            assertTrue(SemanticsProperties.Disabled in capsules.config)
            assertEquals(
                false,
                capsules.config.valueOrNull(SemanticsProperties.Selected) ?: false,
            )
            // A tap on a disabled chip does not change the unit.
            h.clickText("Капсулы")
            assertEquals(DoseUnit.TABLET, h.state.intake.editor?.unit)

            // Changing only the name keeps the stored plan and returns to the item page.
            h.setText("Название", "Железо новое")
            h.waitUntil { h.state.intake.editor?.name == "Железо новое" }
            h.settle()
            h.clickText("Сохранить")
            h.waitUntil { h.intake.calls.size == 1 }
            h.waitUntil { h.state.intake.page == IntakePage.ITEM("i1") }
            h.waitUntil { h.intake.itemsFlow.value.single().name == "Железо новое" }
            h.settle()
            val saved = h.intake.itemsFlow.value.single()
            assertEquals("i1", saved.id)
            assertEquals(stored.plans, saved.plans)
            assertEquals(DoseUnit.TABLET, saved.unit)
        } finally {
            h.close()
        }
    }

    @Test
    fun editorTimeSheetAddsChangesAndTrashRemovesTimes(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            h.clickText("Ещё приём")
            h.waitUntil("After tapping 'Ещё приём'") { h.state.intake.editor?.times?.size == 2 }
            h.settle()
            assertEquals(
                listOf(LocalTime(8, 0), LocalTime(14, 0)),
                h.state.intake.editor?.times?.map { it.time },
            )
            assertTrue(h.scene.hasText("14:00"))

            // Choosing a time that is already there shows the error and keeps the sheet.
            h.clickText("08:00")
            h.waitUntil { h.state.intake.editorTimeId != null }
            h.settle()
            h.dragWheel("Часы", rows = 6f)
            h.clickText("Готово")
            h.waitUntil { h.state.intake.editorTimeError }
            h.settle()
            assertTrue(h.scene.hasText("Это время уже есть"))
            assertNotNull(h.state.intake.editorTimeId)

            // A free time closes the sheet.
            h.dragWheel("Часы", rows = 1f)
            h.clickText("Готово")
            h.waitUntil { h.state.intake.editorTimeId == null }
            h.settle()
            assertFalse(h.scene.hasText("Это время уже есть"))
            assertEquals(
                setOf(LocalTime(14, 0), LocalTime(15, 0)),
                h.state.intake.editor?.times?.map { it.time }?.toSet(),
            )

            // The TimeSheet has no removal; the trash of the row removes one of two times.
            h.clickText("15:00")
            h.waitUntil("After tapping '15:00'") { h.state.intake.editorTimeId != null }
            h.settle()
            assertFalse(h.scene.hasText("Удалить приём"))
            assertFalse(h.scene.nodes().any { it.description().startsWith("Удалить приём") })
            h.clickText("Готово")
            h.waitUntil("After tapping 'Готово'") { h.state.intake.editorTimeId == null }
            h.settle()
            h.clickDescription("Удалить приём в 15:00")
            h.waitUntil("After tapping 'Удалить приём в 15:00'") { h.state.intake.editor?.times?.size == 1 }
            h.settle()
            assertNull(h.state.intake.editorTimeId)
            assertEquals(
                listOf(LocalTime(14, 0)),
                h.state.intake.editor?.times?.map { it.time },
            )
            assertFalse(h.scene.nodes().any { it.description().startsWith("Удалить приём") })
        } finally {
            h.close()
        }
    }

    @Test
    fun editorTrashRemovesTheMiddleIntakeAndKeepsTheOthers(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()

            // One intake has no trash.
            assertFalse(h.scene.nodes().any { it.description().startsWith("Удалить приём") })

            // The first intake keeps its dose and gets food.
            h.scrollToDescription("Доза в 08:00")
            h.setText("Доза в 08:00", "2")
            h.waitUntil { h.state.intake.editor?.times?.first()?.amount == "2" }
            h.settle()
            h.scrollToDescription("Еда, приём в 08:00, не важно")
            h.clickDescription("Еда, приём в 08:00, не важно")
            h.waitUntil("After tapping 'Еда, приём в 08:00, не важно'") { h.state.intake.editorMealId != null }
            h.settle()
            h.clickText("До еды")
            h.waitUntil("After tapping 'До еды'") { h.state.intake.editorMealId == null }
            h.settle()

            // The second intake at 14:00.
            h.scrollToText("Ещё приём")
            h.clickText("Ещё приём")
            h.waitUntil("After tapping 'Ещё приём'") { h.state.intake.editor?.times?.size == 2 }
            h.settle()
            h.scrollToDescription("Доза в 14:00")
            h.setText("Доза в 14:00", "3")
            h.waitUntil { h.state.intake.editor?.times?.last()?.amount == "3" }
            h.settle()
            h.scrollToDescription("Еда, приём в 14:00, до еды")
            h.clickDescription("Еда, приём в 14:00, до еды")
            h.waitUntil("After tapping 'Еда, приём в 14:00, до еды'") { h.state.intake.editorMealId != null }
            h.settle()
            h.clickText("После еды")
            h.waitUntil("After tapping 'После еды'") { h.state.intake.editorMealId == null }
            h.settle()

            // The third intake at 20:00.
            h.scrollToText("Ещё приём")
            h.clickText("Ещё приём")
            h.waitUntil("After tapping 'Ещё приём'") { h.state.intake.editor?.times?.size == 3 }
            h.settle()
            h.scrollToDescription("Доза в 20:00")
            h.setText("Доза в 20:00", "4")
            h.waitUntil { h.state.intake.editor?.times?.last()?.amount == "4" }
            h.settle()
            h.scrollToDescription("Еда, приём в 20:00, после еды")
            h.clickDescription("Еда, приём в 20:00, после еды")
            h.waitUntil("After tapping 'Еда, приём в 20:00, после еды'") { h.state.intake.editorMealId != null }
            h.settle()
            h.clickText("Во время еды")
            h.waitUntil("After tapping 'Во время еды'") { h.state.intake.editorMealId == null }
            h.settle()

            assertEquals(
                listOf(
                    DraftTime(1, LocalTime(8, 0), "2", MealRelation.BEFORE),
                    DraftTime(2, LocalTime(14, 0), "3", MealRelation.AFTER),
                    DraftTime(3, LocalTime(20, 0), "4", MealRelation.WITH),
                ),
                h.state.intake.editor?.times,
            )
            for (time in listOf("08:00", "14:00", "20:00")) {
                h.scrollToText(time)
                assertTrue(h.scene.hasText(time))
            }

            // The sheet of the middle intake has no delete action.
            h.scrollToText("14:00")
            h.clickText("14:00")
            h.waitUntil("After tapping '14:00'") { h.state.intake.editorTimeId != null }
            h.settle()
            assertFalse(h.scene.hasText("Удалить приём"))
            assertFalse(h.scene.nodes().any { it.description().startsWith("Удалить приём") })
            h.clickText("Готово")
            h.waitUntil("After tapping 'Готово'") { h.state.intake.editorTimeId == null }
            h.settle()

            // Its trash removes only the middle intake.
            for (time in listOf("08:00", "14:00", "20:00")) {
                h.scrollToDescription("Удалить приём в $time")
                assertTrue(
                    h.scene.nodes().any {
                        it.description() == "Удалить приём в $time" && it.isShown()
                    },
                )
            }
            h.scrollToDescription("Удалить приём в 14:00")
            h.clickDescription("Удалить приём в 14:00")
            h.waitUntil("After tapping 'Удалить приём в 14:00'") { h.state.intake.editor?.times?.size == 2 }
            h.settle()
            assertEquals(
                listOf(
                    DraftTime(1, LocalTime(8, 0), "2", MealRelation.BEFORE),
                    DraftTime(3, LocalTime(20, 0), "4", MealRelation.WITH),
                ),
                h.state.intake.editor?.times,
            )
            assertFalse(h.scene.nodes().any { it.text() == "14:00" })
            assertTrue(
                h.scene.nodes().any { it.description() == "Еда, приём в 08:00, до еды" },
            )
            assertTrue(
                h.scene.nodes().any { it.description() == "Еда, приём в 20:00, во время еды" },
            )
            h.scrollToDescription("Доза в 08:00")
            assertEquals(
                "2",
                h.scene.nodeByDescription("Доза в 08:00")
                    .config[SemanticsProperties.EditableText].text,
            )
            h.scrollToDescription("Доза в 20:00")
            assertEquals(
                "4",
                h.scene.nodeByDescription("Доза в 20:00")
                    .config[SemanticsProperties.EditableText].text,
            )

            // Removing another leaves one intake without a trash.
            h.scrollToDescription("Удалить приём в 20:00")
            h.clickDescription("Удалить приём в 20:00")
            h.waitUntil("After tapping 'Удалить приём в 20:00'") { h.state.intake.editor?.times?.size == 1 }
            h.settle()
            assertEquals(
                listOf(DraftTime(1, LocalTime(8, 0), "2", MealRelation.BEFORE)),
                h.state.intake.editor?.times,
            )
            h.scrollToDescription("Еда, приём в 08:00, до еды")
            assertTrue(
                h.scene.nodes().any {
                    it.description() == "Еда, приём в 08:00, до еды" && it.isShown()
                },
            )
            assertFalse(h.scene.nodes().any { it.description().startsWith("Удалить приём") })
        } finally {
            h.close()
        }
    }

    @Test
    fun editorMealRowOpensSheetAndCopyByAddTime(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()

            // Every intake has its own Food row with the spoken description.
            h.clickDescription("Еда, приём в 08:00, не важно")
            h.waitUntil { h.state.intake.editorMealId != null }
            h.settle()
            assertTrue(h.scene.hasText("Приём в 08:00"))
            assertTrue(h.scene.hasText("Не важно"))
            assertTrue(h.scene.hasText("До еды"))
            assertTrue(h.scene.hasText("Во время еды"))
            assertTrue(h.scene.hasText("После еды"))

            // An option tap saves it in the draft and closes the sheet.
            h.clickText("До еды")
            h.waitUntil { h.state.intake.editorMealId == null }
            h.settle()
            assertEquals(
                MealRelation.BEFORE,
                h.state.intake.editor?.times?.single()?.meal,
            )
            assertTrue(h.scene.hasText("Еда До еды"))

            // A new time copies the relation of the last one.
            h.scrollToText("Ещё приём")
            h.clickText("Ещё приём")
            h.waitUntil("After tapping 'Ещё приём'") { h.state.intake.editor?.times?.size == 2 }
            h.settle()
            assertEquals(
                listOf(MealRelation.BEFORE, MealRelation.BEFORE),
                h.state.intake.editor?.times?.map { it.meal },
            )

            h.scrollToDescription("Еда, приём в 14:00, до еды")
            h.clickDescription("Еда, приём в 14:00, до еды")
            h.waitUntil("After tapping 'Еда, приём в 14:00, до еды'") { h.state.intake.editorMealId != null }
            h.settle()
            assertTrue(h.scene.hasText("Приём в 14:00"))
            h.clickText("После еды")
            h.waitUntil("After tapping 'После еды'") { h.state.intake.editorMealId == null }
            h.settle()
            assertEquals(
                listOf(MealRelation.BEFORE, MealRelation.AFTER),
                h.state.intake.editor?.times?.map { it.meal },
            )

            h.clickText("Сохранить")
            h.waitUntil { h.intake.calls.size == 1 }
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
            h.settle()
            val saved = h.intake.itemsFlow.value.single()
            assertEquals(
                listOf(MealRelation.BEFORE, MealRelation.AFTER),
                saved.plans.single().times.map { it.meal },
            )
        } finally {
            h.close()
        }
    }

    @Test
    fun restoreInTheMiddleKeepsPageQueryAndDraft(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.setText("Название", "вит")
            h.waitUntil { h.state.intake.addQuery == "вит" }
            h.settle()
            h.clickRowPrefix("Витамин D3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            h.setText("Название", "Витамин D3 новая")
            h.waitUntil { h.state.intake.editor?.name == "Витамин D3 новая" }
            h.settle()
            h.clickText("Ещё приём")
            h.waitUntil("After tapping 'Ещё приём'") { h.state.intake.editor?.times?.size == 2 }
            h.settle()

            val saved = with(AppState.Saver) {
                with(SaverScope { true }) { save(h.state) }
            }
            val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved) as Map<*, *>))
            assertEquals(AppScreen.Intakes, restored.screen)
            assertEquals(IntakePage.EDITOR, restored.intake.page)
            assertEquals(
                listOf(IntakePage.DAY, IntakePage.ADD, IntakePage.EDITOR),
                restored.intake.pages,
            )
            assertEquals("вит", restored.intake.addQuery)
            val draft = assertNotNull(restored.intake.editor)
            assertEquals("Витамин D3 новая", draft.name)
            assertEquals(
                listOf(LocalTime(8, 0), LocalTime(14, 0)),
                draft.times.map { it.time },
            )
            assertTrue(draft.changed)
        } finally {
            h.close()
        }
    }

    @Test
    fun repeatAndCourseSheetsSaveExactValues(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()

            // Repeat: the first opening offers no weekday chosen.
            h.clickRowPrefix("Повторять")
            h.waitUntil { h.state.intake.repeatSheet != null }
            h.settle()
            assertTrue(h.scene.hasText("Повторять"))
            assertTrue(h.scene.hasText("Каждый день"))
            assertTrue(h.scene.hasText("По дням недели"))
            assertTrue(h.scene.hasText("Раз в несколько дней"))
            assertTrue(h.scene.hasText("С перерывами"))
            h.clickText("По дням недели")
            h.waitUntil { h.state.intake.repeatSheet?.kind == RepeatKind.WEEKDAYS }
            h.settle()
            assertEquals(emptySet(), h.state.intake.repeatSheet?.weekdays)
            h.clickText("Вт")
            h.waitUntil { DayOfWeek.TUESDAY in (h.state.intake.repeatSheet?.weekdays.orEmpty()) }
            h.settle()
            h.clickText("Ср")
            h.waitUntil { DayOfWeek.WEDNESDAY in (h.state.intake.repeatSheet?.weekdays.orEmpty()) }
            h.settle()
            h.clickText("Чт")
            h.waitUntil { DayOfWeek.THURSDAY in (h.state.intake.repeatSheet?.weekdays.orEmpty()) }
            h.settle()
            h.clickText("Готово")
            h.waitUntil { h.state.intake.repeatSheet == null }
            h.settle()
            assertEquals(
                IntakeRepeat.Weekdays(
                    setOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY),
                ),
                h.state.intake.editor?.repeat,
            )
            assertTrue(h.scene.hasTextPrefix("Повторять Вт, ср, чт"))

            // Course: a set time of 2 months from today.
            h.settle()
            assertTrue(h.scene.hasText("Начало Сегодня"))
            h.clickRowPrefix("Как долго принимать")
            h.waitUntil { h.state.intake.courseSheet != null }
            h.settle()
            assertFalse(h.scene.hasText("Начало Сегодня"))
            assertTrue(h.scene.hasText("Без конца"))
            assertTrue(h.scene.hasText("Определённый срок"))
            assertTrue(h.scene.hasText("До даты"))
            h.clickText("Определённый срок")
            h.waitUntil { h.state.intake.courseSheet?.kind == CourseKind.LENGTH }
            h.settle()
            assertEquals("30", h.state.intake.courseSheet?.length)
            assertTrue(h.scene.hasText("Последний приём 22 января."))
            h.setText("Дней", "2")
            h.waitUntil { h.state.intake.courseSheet?.length == "2" }
            h.settle()
            h.clickText("Месяцев")
            h.waitUntil { h.state.intake.courseSheet?.unit == PeriodUnit.MONTH }
            h.settle()
            assertTrue(h.scene.hasText("Последний приём 23 февраля."))
            h.clickText("Готово")
            h.waitUntil { h.state.intake.courseSheet == null }
            h.settle()
            assertEquals(today, h.state.intake.editor?.start)
            assertEquals(CourseEnd.Length(2, PeriodUnit.MONTH), h.state.intake.editor?.end)
            assertTrue(
                h.scene.hasTextPrefix("Как долго принимать С 24 декабря по 23 февраля 2 месяца"),
            )

            h.clickText("Сохранить")
            h.waitUntil { h.intake.calls.size == 1 }
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
            h.settle()
            val saved = h.intake.itemsFlow.value.single()
            assertEquals("Омега-3", saved.name)
            val plan = saved.plans.single()
            assertEquals(today, plan.from)
            assertEquals(today, plan.start)
            assertEquals(
                IntakeRepeat.Weekdays(
                    setOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY),
                ),
                plan.repeat,
            )
            assertEquals(CourseEnd.Length(2, PeriodUnit.MONTH), plan.end)
            assertEquals(listOf(IntakeTime(LocalTime(8, 0), 1000)), plan.times)
        } finally {
            h.close()
        }
    }

    @Test
    fun newRepeatSheetHasNoWeekdayChosenAndDoneIsDisabled(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()
            h.clickRowPrefix("Повторять")
            h.waitUntil { h.state.intake.repeatSheet != null }
            h.settle()
            h.clickText("По дням недели")
            h.waitUntil { h.state.intake.repeatSheet?.kind == RepeatKind.WEEKDAYS }
            h.settle()
            assertEquals(emptySet(), h.state.intake.repeatSheet?.weekdays)
            val done = h.scene.nodes().single {
                it.text() == "Готово" && it.role() == Role.Button
            }
            assertTrue(SemanticsProperties.Disabled in done.config)
            h.clickText("Вт")
            h.waitUntil { DayOfWeek.TUESDAY in h.state.intake.repeatSheet?.weekdays.orEmpty() }
            h.settle()
            val enabled = h.scene.nodes().single {
                it.text() == "Готово" && it.role() == Role.Button
            }
            assertFalse(SemanticsProperties.Disabled in enabled.config)
        } finally {
            h.close()
        }
    }

    @Test
    fun breaksUntilDateCloseWithoutDoneAndRestore(): Unit = withLocale(ru) {
        val h = Harness()
        try {
            h.openFromMenu()
            h.waitForContent()
            h.clickText("Добавить")
            h.waitUntil { h.state.intake.page == IntakePage.ADD }
            h.settle()
            h.clickRowPrefix("Омега-3")
            h.waitUntil { h.state.intake.page == IntakePage.EDITOR }
            h.settle()

            // The breaks card starts with 10 and 5 days and shows the strip and the text.
            h.clickRowPrefix("Повторять")
            h.waitUntil { h.state.intake.repeatSheet != null }
            h.settle()
            h.clickText("С перерывами")
            h.waitUntil { h.state.intake.repeatSheet?.kind == RepeatKind.BREAKS }
            h.settle()
            assertTrue(
                h.scene.hasText(
                    "10 дней приёма, 5 дней перерыва, потом снова. Перерыв с 3 января.",
                ),
            )
            h.setText("Приём", "12")
            h.waitUntil { h.state.intake.repeatSheet?.breakOn == "12" }
            h.settle()
            h.setText("Перерыв", "3")
            h.waitUntil { h.state.intake.repeatSheet?.breakOff == "3" }
            h.settle()
            h.clickText("Недели")
            h.waitUntil { h.state.intake.repeatSheet?.breakUnit == PeriodUnit.WEEK }
            h.settle()
            assertTrue(
                h.scene.hasText(
                    "12 недель приёма, 3 недели перерыва, потом снова. Перерыв с 18 марта.",
                ),
            )

            // Closing without Done changes nothing.
            h.state.intake.back()
            h.waitUntil { h.state.intake.repeatSheet == null }
            h.settle()
            assertEquals(IntakeRepeat.EveryDay, h.state.intake.editor?.repeat)
            assertFalse(h.state.intake.editor!!.changed)

            // The editor's start row opens its own calendar; the end date has its own calendar.
            h.clickRowPrefix("Начало")
            h.waitUntil { h.state.intake.editorStartCalendar }
            h.settle()
            h.clickDescription("1 декабря")
            h.waitUntil {
                !h.state.intake.editorStartCalendar &&
                    h.state.intake.editor?.start == LocalDate(2026, 12, 1)
            }
            h.settle()
            assertTrue(h.scene.hasText("Начало 1 декабря"))
            h.clickRowPrefix("Как долго принимать")
            h.waitUntil { h.state.intake.courseSheet != null }
            h.settle()
            h.clickText("До даты")
            h.waitUntil { h.state.intake.courseSheet?.kind == CourseKind.UNTIL }
            h.settle()
            assertTrue(h.scene.hasText("31 декабря"))
            h.clickText("31 декабря")
            h.waitUntil { h.state.intake.courseSheet?.calendar == CourseCalendar.UNTIL }
            h.settle()
            h.clickDescription("Следующий месяц")
            h.settle()
            h.clickDescription("10 января 2027")
            h.waitUntil {
                h.state.intake.courseSheet?.calendar == null &&
                    h.state.intake.courseSheet?.until == LocalDate(2027, 1, 10)
            }
            h.settle()
            assertTrue(h.scene.hasText("10 января 2027"))
            h.clickText("Готово")
            h.waitUntil { h.state.intake.courseSheet == null }
            h.settle()
            assertEquals(LocalDate(2026, 12, 1), h.state.intake.editor?.start)
            assertEquals(CourseEnd.Until(LocalDate(2027, 1, 10)), h.state.intake.editor?.end)
            assertEquals(IntakeRepeat.EveryDay, h.state.intake.editor?.repeat)

            // An open sheet survives save and restore and closing it changes nothing.
            h.clickRowPrefix("Повторять")
            h.waitUntil { h.state.intake.repeatSheet != null }
            h.settle()
            h.clickText("С перерывами")
            h.waitUntil { h.state.intake.repeatSheet?.kind == RepeatKind.BREAKS }
            h.settle()
            h.setText("Приём", "7")
            h.waitUntil { h.state.intake.repeatSheet?.breakOn == "7" }
            h.settle()
            val savedValues = with(AppState.Saver) {
                with(SaverScope { true }) { save(h.state) }
            }
            val restored = assertNotNull(
                AppState.Saver.restore(assertNotNull(savedValues) as Map<*, *>),
            )
            assertEquals(IntakePage.EDITOR, restored.intake.page)
            val restoredSheet = assertNotNull(restored.intake.repeatSheet)
            assertEquals(RepeatKind.BREAKS, restoredSheet.kind)
            assertEquals("7", restoredSheet.breakOn)
            assertEquals("5", restoredSheet.breakOff)
            assertEquals(PeriodUnit.DAY, restoredSheet.breakUnit)
            assertTrue(restored.intake.back())
            assertNull(restored.intake.repeatSheet)
            assertEquals(IntakeRepeat.EveryDay, restored.intake.editor?.repeat)

            h.state.intake.back()
            h.waitUntil { h.state.intake.repeatSheet == null }
            h.settle()
            h.clickText("Сохранить")
            h.waitUntil { h.intake.calls.size == 1 }
            h.waitUntil { h.state.intake.page == IntakePage.DAY }
            h.settle()
            val saved = h.intake.itemsFlow.value.single()
            val plan = saved.plans.single()
            assertEquals(LocalDate(2026, 12, 1), plan.from)
            assertEquals(LocalDate(2026, 12, 1), plan.start)
            assertEquals(IntakeRepeat.EveryDay, plan.repeat)
            assertEquals(CourseEnd.Until(LocalDate(2027, 1, 10)), plan.end)
            assertEquals(listOf(IntakeTime(LocalTime(8, 0), 1000)), plan.times)
        } finally {
            h.close()
        }
    }
}
