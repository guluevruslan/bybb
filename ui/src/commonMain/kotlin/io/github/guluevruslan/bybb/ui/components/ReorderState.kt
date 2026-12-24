package io.github.guluevruslan.bybb.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * State of a row drag in a list whose rows may have different heights.
 */
class ReorderState {
    var dragged: Int? by mutableStateOf(null)
        private set
    var offset: Float by mutableStateOf(0f)
        private set
    var target: Int by mutableStateOf(0)
        private set

    private var heights: List<Int> = emptyList()
    private var tops: IntArray = IntArray(0)
    private var totalHeight: Int = 0

    fun start(index: Int, heights: List<Int>) {
        if (index !in heights.indices) {
            cancel()
            return
        }
        this.heights = heights.toList()
        val starts = IntArray(heights.size)
        var sum = 0
        for (i in heights.indices) {
            starts[i] = sum
            sum += heights[i]
        }
        tops = starts
        totalHeight = sum
        dragged = index
        offset = 0f
        target = index
    }

    fun dragBy(dy: Float) {
        val from = dragged ?: return
        offset += dy
        target = targetFor(from, offset)
    }

    /**
     * Translation of the row at [index] in px.
     */
    fun shift(index: Int): Float {
        val from = dragged ?: return 0f
        if (index !in heights.indices) return 0f
        if (index == from) {
            val minOffset = -tops[from].toFloat()
            val maxOffset = (totalHeight - tops[from] - heights[from]).toFloat()
            return offset.coerceIn(minOffset, maxOffset)
        }
        val to = target
        return when {
            to > from && index in (from + 1)..to -> -heights[from].toFloat()
            to < from && index in to until from -> heights[from].toFloat()
            else -> 0f
        }
    }

    /**
     * Ends the drag. Returns (from, to) when the row changed its place, otherwise null.
     */
    fun drop(): Pair<Int, Int>? {
        val from = dragged ?: return null
        val to = target
        val result = if (from != to) from to to else null
        reset()
        return result
    }

    fun cancel() {
        reset()
    }

    private fun reset() {
        dragged = null
        offset = 0f
        target = 0
        heights = emptyList()
        tops = IntArray(0)
        totalHeight = 0
    }

    private fun targetFor(from: Int, dragOffset: Float): Int {
        val count = heights.size
        if (from !in 0 until count) return from
        val center = tops[from] + heights[from] / 2f + dragOffset
        var result = from
        while (result < count - 1 && center > middle(result + 1)) {
            result++
        }
        while (result > 0 && center < middle(result - 1)) {
            result--
        }
        return result
    }

    private fun middle(index: Int): Float = tops[index] + heights[index] / 2f
}

fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (isEmpty()) return this
    val source = from.coerceIn(0, lastIndex)
    val destination = to.coerceIn(0, lastIndex)
    if (source == destination) return this
    val result = toMutableList()
    val item = result.removeAt(source)
    result.add(destination, item)
    return result
}
