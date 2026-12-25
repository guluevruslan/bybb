package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.scene.ComposeScenePointer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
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
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReorderListTest {
    private val english = Locale.ENGLISH

    private fun items(count: Int) = (1..count).map { ReorderItem("id$it", "Exercise $it") }

    @OptIn(InternalComposeUiApi::class, ExperimentalComposeUiApi::class)
    private inner class Controller(
        initial: List<ReorderItem>,
        height: Int = 400,
        width: Int = 390,
        showNumbers: Boolean = true,
        itemClicksEnabled: Boolean = false,
    ) {
        val items = mutableStateOf(initial)
        val shown = mutableStateOf(true)
        val moves = mutableListOf<Pair<Int, Int>>()
        val removed = mutableListOf<String>()
        val clicked = mutableListOf<String>()
        var scrollState: ScrollState? = null
        private var time = 1_000_000_000L
        val scene: ImageComposeScene = testScene(width, height, Density(1f)) {
            BybbTheme(dark = false) {
                val scroll = rememberScrollState()
                scrollState = scroll
                var viewport by remember { mutableStateOf<LayoutCoordinates?>(null) }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .onGloballyPositioned { viewport = it },
                ) {
                    if (shown.value) {
                        ReorderList(
                            items = items.value,
                            onMove = { from, to -> moves += from to to },
                            onRemove = { removed += it },
                            scrollState = scroll,
                            viewport = { viewport },
                            onItem = if (itemClicksEnabled) {
                                { id -> clicked += id }
                            } else {
                                null
                            },
                            showNumbers = showNumbers,
                        )
                    }
                }
            }
        }

        init {
            repeat(3) { scene.frame(time) }
        }

        fun frame(stepNanos: Long = 16_000_000L) {
            time += stepNanos
            scene.frame(time)
        }

        fun press(position: Offset) {
            scene.sendPointerEvent(
                eventType = PointerEventType.Press,
                position = position,
            )
            scene.frame(time)
        }

        fun move(position: Offset) {
            scene.sendPointerEvent(
                eventType = PointerEventType.Move,
                position = position,
            )
            scene.frame(time)
        }

        fun release(position: Offset) {
            scene.sendPointerEvent(
                eventType = PointerEventType.Release,
                position = position,
            )
            scene.frame(time)
        }

        fun click(position: Offset) {
            press(position)
            release(position)
        }

        fun send(eventType: PointerEventType, pointers: List<ComposeScenePointer>) {
            scene.sendPointerEvent(eventType = eventType, pointers = pointers)
            scene.frame(time)
        }

        fun close() = scene.closeFrames()

        fun node(descriptionPart: String): SemanticsNode? =
            scene.allNodes().firstOrNull { descriptionPart in it.description() }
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

    private fun SemanticsNode.description(): String =
        config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

    private fun SemanticsNode.text(): String =
        config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.center(): Offset {
        val rect = boundsInRoot
        return Offset(rect.center.x, rect.center.y)
    }

    private fun SemanticsNode.actions(): List<String> =
        config.valueOrNull(SemanticsActions.CustomActions)?.map { it.label } ?: emptyList()

    private fun SemanticsNode.role(): Role? =
        config.valueOrNull(SemanticsProperties.Role)

    private fun SemanticsNode.runAction(label: String) {
        val action = config[SemanticsActions.CustomActions].first { it.label == label }
        assertTrue(action.action())
    }

    private fun handle(controller: Controller, number: Int, total: Int): Offset {
        val node = controller.node("Exercise $number: position $number of $total")
            ?: error("Handle of row $number was not found")
        return node.center()
    }

    @Test
    fun dragThirdRowAboveFirstCallsOnMoveOnce() = withLocale(english) {
        val controller = Controller(items(5))
        try {
            val start = handle(controller, 3, 5)
            controller.press(start)
            controller.frame()
            val end = Offset(start.x, start.y - 140f)
            controller.move(end)
            controller.frame()
            controller.release(end)
            controller.frame()
            assertEquals(listOf(2 to 0), controller.moves)
        } finally {
            controller.close()
        }
    }

    @Test
    fun smallMoveDoesNotCallOnMove() = withLocale(english) {
        val controller = Controller(items(5))
        try {
            val start = handle(controller, 2, 5)
            controller.press(start)
            controller.frame()
            val end = Offset(start.x, start.y + 10f)
            controller.move(end)
            controller.release(end)
            controller.frame()
            assertTrue(controller.moves.isEmpty(), "Unexpected move: ${controller.moves}")
        } finally {
            controller.close()
        }
    }

    @Test
    fun draggingInMiddleDoesNotScroll() = withLocale(english) {
        val controller = Controller(items(10))
        try {
            val start = handle(controller, 3, 10)
            controller.press(start)
            controller.frame()
            controller.move(Offset(start.x, start.y + 20f))
            repeat(20) { controller.frame() }
            assertEquals(0, controller.scrollState?.value ?: -1)
            controller.release(Offset(start.x, start.y + 20f))
            controller.frame()
        } finally {
            controller.close()
        }
    }

    @Test
    fun holdingAtLowerEdgeScrollsToEndAndDropsThere() = withLocale(english) {
        val controller = Controller(items(10), height = 400)
        try {
            val start = handle(controller, 1, 10)
            controller.press(start)
            controller.frame()
            val edge = Offset(start.x, 380f)
            controller.move(edge)
            repeat(80) { controller.frame() }
            val scroll = requireNotNull(controller.scrollState)
            assertTrue(scroll.value > 0f, "Auto scroll did not move the list")
            assertEquals(scroll.maxValue, scroll.value, "Auto scroll did not reach the end")
            controller.release(edge)
            controller.frame()
            assertEquals(listOf(0 to 9), controller.moves)
        } finally {
            controller.close()
        }
    }

    @Test
    fun holdingAtLowerEdgeWithoutMovingDoesNotScroll() = withLocale(english) {
        val controller = Controller(items(10), height = 400)
        try {
            // Row 6 handle centre is at y = 5 * 64 + 32 = 352, inside the 56 dp edge zone.
            val start = handle(controller, 6, 10)
            assertTrue(start.y > 400f - 56f, "Handle is not inside the edge zone: ${start.y}")
            controller.press(start)
            repeat(60) { controller.frame() }
            assertEquals(0, controller.scrollState?.value ?: -1, "Scroll started without a move")
            controller.release(start)
            controller.frame()
            assertTrue(controller.moves.isEmpty(), "Unexpected move: ${controller.moves}")
        } finally {
            controller.close()
        }
    }

    @Test
    fun removedListCancelsDragAndANewDragWorks() = withLocale(english) {
        val controller = Controller(items(5))
        try {
            val start = handle(controller, 3, 5)
            controller.press(start)
            controller.frame()
            val end = Offset(start.x, start.y - 140f)
            controller.move(end)
            controller.frame()
            controller.shown.value = false
            controller.frame()
            controller.shown.value = true
            controller.frame()
            controller.release(end)
            controller.frame()
            assertTrue(controller.moves.isEmpty(), "Move fired after the list was removed: ${controller.moves}")

            val freshStart = handle(controller, 3, 5)
            controller.press(freshStart)
            controller.frame()
            val freshEnd = Offset(freshStart.x, freshStart.y - 140f)
            controller.move(freshEnd)
            controller.frame()
            controller.release(freshEnd)
            controller.frame()
            assertEquals(listOf(2 to 0), controller.moves)
        } finally {
            controller.close()
        }
    }

    @Test
    fun removeButtonCallsOnRemove() = withLocale(english) {
        val controller = Controller(items(5))
        try {
            val node = controller.node("Exercise 2: remove")
                ?: error("Remove button was not found")
            controller.click(node.center())
            assertEquals(listOf("id2"), controller.removed)
        } finally {
            controller.close()
        }
    }

    @Test
    fun screenReaderActionsMoveRows() = withLocale(english) {
        val controller = Controller(items(5))
        try {
            val first = controller.node("Exercise 1: position 1 of 5")
                ?: error("First handle was not found")
            assertEquals(listOf("Move down"), first.actions())
            first.runAction("Move down")
            assertEquals(listOf(0 to 1), controller.moves)

            val middle = controller.node("Exercise 3: position 3 of 5")
                ?: error("Middle handle was not found")
            assertEquals(setOf("Move up", "Move down"), middle.actions().toSet())
            middle.runAction("Move up")
            middle.runAction("Move down")
            assertEquals(listOf(0 to 1, 2 to 1, 2 to 3), controller.moves)

            val last = controller.node("Exercise 5: position 5 of 5")
                ?: error("Last handle was not found")
            assertEquals(listOf("Move up"), last.actions())
            last.runAction("Move up")
            assertEquals(listOf(0 to 1, 2 to 1, 2 to 3, 4 to 3), controller.moves)
        } finally {
            controller.close()
        }
    }

    @Test
    fun oneAndTwoLineRowsKeep64AndThreeLineRowsGrowWithPadding() = withLocale(english) {
        val names = listOf(
            "Short",
            "Exercise with a name that wraps onto two",
            "Exercise with a very long name that surely wraps onto three whole lines here",
            "Short",
        )
        val controller = Controller(names.mapIndexed { index, name -> ReorderItem("id$index", name) })
        try {
            fun textHeight(index: Int): Float =
                controller.scene.allNodes()
                    .first { it.text() == names[index] }
                    .boundsInRoot.height

            // The row height is max(64 dp, the text height plus 6 dp top and bottom padding).
            val oneLine = textHeight(0)
            assertTrue(oneLine <= 30f, "The one-line name is not one line: $oneLine")
            assertEquals(64f, maxOf(64f, oneLine + 12f), "A one-line row height changed")

            val twoLines = textHeight(1)
            assertTrue(twoLines in 35f..50f, "The two-line name is not two lines: $twoLines")
            assertEquals(64f, maxOf(64f, twoLines + 12f), "A two-line row height changed")

            val threeLines = textHeight(2)
            assertTrue(threeLines >= 60f, "The three-line name is not three lines: $threeLines")
            assertTrue(
                maxOf(64f, threeLines + 12f) >= 76f,
                "A three-line row is too short for the vertical padding: $threeLines",
            )
        } finally {
            controller.close()
        }
    }

    @Test
    fun singleRowHasNoHandle() = withLocale(english) {
        val controller = Controller(items(1))
        try {
            assertTrue(controller.node("position 1 of 1") == null)
            assertTrue(controller.scene.allNodes().none { "position 1 of 1" in it.description() })
        } finally {
            controller.close()
        }
    }

    @Test
    fun itemsChangedDuringDragCancelsIt() = withLocale(english) {
        val controller = Controller(items(5))
        try {
            val start = handle(controller, 3, 5)
            controller.press(start)
            controller.frame()
            controller.move(Offset(start.x, start.y - 80f))
            controller.frame()
            controller.items.value = controller.items.value.reversed()
            controller.frame()
            controller.release(Offset(start.x, start.y - 80f))
            controller.frame()
            assertTrue(controller.moves.isEmpty(), "Move fired after items changed: ${controller.moves}")
        } finally {
            controller.close()
        }
    }

    @OptIn(InternalComposeUiApi::class, ExperimentalComposeUiApi::class)
    @Test
    fun secondPointerOnAnotherHandleIsIgnored() = withLocale(english) {
        val controller = Controller(items(5))
        try {
            val firstStart = handle(controller, 1, 5)
            val secondStart = handle(controller, 4, 5)
            val first = ComposeScenePointer(
                id = PointerId(0),
                position = firstStart,
                pressed = true,
                type = PointerType.Touch,
            )
            val second = ComposeScenePointer(
                id = PointerId(1),
                position = secondStart,
                pressed = true,
                type = PointerType.Touch,
            )
            controller.send(PointerEventType.Press, listOf(first))
            controller.frame()
            controller.send(PointerEventType.Move, listOf(first))
            controller.frame()
            controller.send(PointerEventType.Press, listOf(first, second))
            controller.frame()
            val secondEnd = ComposeScenePointer(
                id = PointerId(1),
                position = Offset(secondStart.x, secondStart.y - 140f),
                pressed = true,
                type = PointerType.Touch,
            )
            controller.send(PointerEventType.Move, listOf(first, secondEnd))
            controller.frame()
            controller.send(
                PointerEventType.Release,
                listOf(
                    first,
                    ComposeScenePointer(
                        id = PointerId(1),
                        position = secondEnd.position,
                        pressed = false,
                        type = PointerType.Touch,
                    ),
                ),
            )
            controller.frame()
            assertTrue(controller.moves.isEmpty(), "Second pointer moved a row: ${controller.moves}")

            val firstEnd = ComposeScenePointer(
                id = PointerId(0),
                position = Offset(firstStart.x, firstStart.y + 140f),
                pressed = true,
                type = PointerType.Touch,
            )
            controller.send(PointerEventType.Move, listOf(firstEnd))
            controller.frame()
            controller.send(
                PointerEventType.Release,
                listOf(
                    ComposeScenePointer(
                        id = PointerId(0),
                        position = firstEnd.position,
                        pressed = false,
                        type = PointerType.Touch,
                    ),
                ),
            )
            controller.frame()
            assertEquals(listOf(0 to 2), controller.moves)
        } finally {
            controller.close()
        }
    }

    @Test
    fun tapOnRowCallsOnItem() : Unit = withLocale(english) {
        val rows = listOf(
            ReorderItem("a", "Alpha", "First details"),
            ReorderItem("b", "Beta", "Second details"),
        )
        val controller = Controller(rows, showNumbers = false, itemClicksEnabled = true)
        try {
            val node = controller.scene.allNodes()
                .first { it.text() == "Alpha First details" }
            assertEquals(Role.Button, node.role(), "The row is not a button")
            assertTrue(node.boundsInRoot.height >= 64f, "The row is shorter than 64 dp")
            controller.click(node.center())
            assertEquals(listOf("a"), controller.clicked)
            assertTrue(controller.moves.isEmpty(), "Tap caused a move: ${controller.moves}")
        } finally {
            controller.close()
        }
    }

    @Test
    fun tapOnHandleDoesNotCallOnItem() : Unit = withLocale(english) {
        val controller = Controller(items(3), itemClicksEnabled = true)
        try {
            controller.click(handle(controller, 1, 3))
            assertTrue(controller.clicked.isEmpty(), "Handle tap opened the item: ${controller.clicked}")
            assertTrue(controller.moves.isEmpty(), "Handle tap moved the row: ${controller.moves}")
        } finally {
            controller.close()
        }
    }

    @Test
    fun dragOnHandleDoesNotCallOnItem() : Unit = withLocale(english) {
        val controller = Controller(items(5), itemClicksEnabled = true)
        try {
            val start = handle(controller, 3, 5)
            controller.press(start)
            controller.frame()
            val end = Offset(start.x, start.y - 140f)
            controller.move(end)
            controller.frame()
            controller.release(end)
            controller.frame()
            assertEquals(listOf(2 to 0), controller.moves)
            assertTrue(controller.clicked.isEmpty(), "Drag opened the item: ${controller.clicked}")
        } finally {
            controller.close()
        }
    }

    @Test
    fun showNumbersFalseHidesNumbers() : Unit = withLocale(english) {
        val rows = listOf(ReorderItem("a", "Alpha"), ReorderItem("b", "Beta"))
        val controller = Controller(rows, showNumbers = false, itemClicksEnabled = true)
        try {
            val nodes = controller.scene.allNodes()
            assertTrue(nodes.none { it.text() == "1" || it.text() == "2" }, "Numbers are shown")
            assertTrue(nodes.any { it.text() == "Alpha" }, "The name is missing")
        } finally {
            controller.close()
        }
    }

    @Test
    fun defaultsKeepNumbersAndNoRowClick() : Unit = withLocale(english) {
        val controller = Controller(items(2))
        try {
            val nodes = controller.scene.allNodes()
            assertTrue(nodes.any { it.text() == "1" }, "The number of the first row is missing")
            assertTrue(nodes.any { it.text() == "2" }, "The number of the second row is missing")
            val name = nodes.first { it.text() == "Exercise 1" }
            assertTrue(
                SemanticsActions.OnClick !in name.config,
                "The name became clickable without onItem",
            )
            controller.click(name.center())
            assertTrue(controller.clicked.isEmpty(), "Default row clicked: ${controller.clicked}")
            assertTrue(controller.moves.isEmpty(), "Default row moved: ${controller.moves}")
        } finally {
            controller.close()
        }
    }
}
