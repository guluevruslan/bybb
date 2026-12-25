package io.github.guluevruslan.bybb.ui.figure

import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.figure.FigureMove
import kotlin.test.Test
import kotlin.test.assertTrue

class CatalogFiguresTest {
    @Test
    fun everyCatalogMoveIsAFigureMoveKey() {
        val keys = FigureMove.entries.map { it.key }.toSet()
        for (item in Catalog.all) {
            assertTrue(item.move in keys, "${item.id} move ${item.move} is not a FigureMove key")
        }
    }
}
