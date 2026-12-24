package io.github.guluevruslan.bybb.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReorderStateTest {
    @Test
    fun targetChangesAtNeighbourMiddleWithDifferentHeights() {
        val state = ReorderState()
        // Tops: row 0 at 0, row 1 at 100, row 2 at 160. Total 240.
        state.start(1, listOf(100, 60, 80))
        assertEquals(1, state.target)
        assertEquals(1, state.dragged)

        // Row 1 centre is 130. Row 0 centre is 50.
        state.dragBy(-80f)
        assertEquals(1, state.target, "Centre is exactly on the neighbour middle")
        state.dragBy(-1f)
        assertEquals(0, state.target, "Centre passed the middle of the row above")

        state.dragBy(1f)
        assertEquals(1, state.target)
        // Row 2 centre is 200. The offset is now -80.
        state.dragBy(150f)
        assertEquals(1, state.target, "Centre is exactly on the neighbour middle")
        state.dragBy(1f)
        assertEquals(2, state.target)
    }

    @Test
    fun extremeDragIsClamped() {
        val state = ReorderState()
        state.start(1, listOf(100, 60, 80))
        state.dragBy(-1000f)
        assertEquals(0, state.target)
        assertEquals(-100f, state.shift(1), "Dragged row stays inside the list")
        assertEquals(60f, state.shift(0), "Row between moves by the dragged height")
        assertEquals(0f, state.shift(2))

        state.dragBy(3000f)
        assertEquals(2, state.target)
        assertEquals(80f, state.shift(1), "Dragged row stops at the bottom edge")
        assertEquals(0f, state.shift(0))
        assertEquals(-60f, state.shift(2))
    }

    @Test
    fun offsetIsAccumulatedWithoutClamping() {
        val state = ReorderState()
        state.start(1, listOf(100, 60, 80))
        state.dragBy(-200f)
        assertEquals(-200f, state.offset)
        state.dragBy(150f)
        assertEquals(-50f, state.offset)
        assertEquals(-50f, state.shift(1), "The row returns under the finger")
        assertEquals(1, state.target)
        assertEquals(0f, state.shift(0))
        assertEquals(0f, state.shift(2))
    }

    @Test
    fun dropWithoutMoveReturnsNull() {
        val state = ReorderState()
        state.start(0, listOf(64, 64))
        state.dragBy(10f)
        assertNull(state.drop())
        assertNull(state.dragged)
        assertEquals(0f, state.shift(0))
        assertNull(state.drop(), "A second drop does nothing")
    }

    @Test
    fun dropReturnsMoveAndResets() {
        val state = ReorderState()
        state.start(2, listOf(64, 64, 64))
        state.dragBy(-200f)
        assertEquals(0, state.target)
        assertEquals(2 to 0, state.drop())
        assertNull(state.dragged)
        assertEquals(0f, state.offset)
        assertEquals(0f, state.shift(1))
    }

    @Test
    fun cancelResetsState() {
        val state = ReorderState()
        state.start(1, listOf(64, 64, 64))
        state.dragBy(-100f)
        assertEquals(0, state.target)
        state.cancel()
        assertNull(state.dragged)
        assertEquals(0f, state.offset)
        assertEquals(0f, state.shift(1))
        assertNull(state.drop())
    }

    @Test
    fun shiftWithoutDragIsZero() {
        val state = ReorderState()
        assertEquals(0f, state.shift(0))
        state.dragBy(50f)
        assertNull(state.dragged)
    }

    @Test
    fun movedReordersAndClampsIndexes() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("c", "a", "b", "d"), list.moved(2, 0))
        assertEquals(listOf("b", "c", "d", "a"), list.moved(0, 3))
        assertEquals(listOf("a", "b", "d", "c"), list.moved(2, 10))
        assertEquals(list, list.moved(-5, 0))
        assertEquals(listOf("d", "a", "b", "c"), list.moved(10, -3))
        assertEquals(listOf("a", "b", "c", "d"), list.moved(1, 1))
        assertEquals(emptyList(), emptyList<String>().moved(0, 0))
    }
}
