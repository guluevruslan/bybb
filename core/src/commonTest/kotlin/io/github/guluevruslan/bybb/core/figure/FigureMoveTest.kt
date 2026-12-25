package io.github.guluevruslan.bybb.core.figure

import kotlin.test.Test
import kotlin.test.assertEquals

class FigureMoveTest {
    @Test
    fun findsKnownKeys() {
        assertEquals(FigureMove.ROW, FigureMove.byKey("row"))
        assertEquals(FigureMove.BRIDGE1, FigureMove.byKey("bridge1"))
        assertEquals(FigureMove.SWIM, FigureMove.byKey("swim"))
    }

    @Test
    fun returnsNoneForUnknownOrNull() {
        assertEquals(FigureMove.NONE, FigureMove.byKey("unknown"))
        assertEquals(FigureMove.NONE, FigureMove.byKey(""))
        assertEquals(FigureMove.NONE, FigureMove.byKey(null))
    }

    @Test
    fun hasExactly116MovementsBesidesNone() {
        assertEquals(116, FigureMove.entries.count { it != FigureMove.NONE })
    }

    @Test
    fun keysAreUnique() {
        val keys = FigureMove.entries.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
    }
}
