package io.github.guluevruslan.bybb.core.format

import kotlin.test.Test
import kotlin.test.assertEquals

class FormatTest {
    @Test
    fun weightUsesPassedSeparatorAndDropsTrailingZeros() {
        assertEquals("61.25", Format.weight(61_250))
        assertEquals("61,25", Format.weight(61_250, ','))
        assertEquals("60", Format.weight(60_000))
        assertEquals("61.2", Format.weight(61_200))
        assertEquals("61,2", Format.weight(61_200, ','))
        assertEquals("0", Format.weight(0))
        assertEquals("0.5", Format.weight(500))
        assertEquals("0,05", Format.weight(50, ','))
        assertEquals("1000", Format.weight(1_000_000))
        assertEquals("63.75", Format.weight(63_750))
    }

    @Test
    fun setFormatsWeightAndReps() {
        assertEquals("60×10", Format.set(60_000, 10))
        assertEquals("61.25×8", Format.set(61_250, 8))
        assertEquals("62,5×5", Format.set(62_500, 5, ','))
    }

    @Test
    fun durationFormatsMinutesAndHours() {
        assertEquals("1:15", Format.duration(75))
        assertEquals("1:02:05", Format.duration(3725))
        assertEquals("0:00", Format.duration(0))
        assertEquals("1:00", Format.duration(60))
        assertEquals("59:59", Format.duration(3599))
        assertEquals("1:00:00", Format.duration(3600))
        assertEquals("10:05:09", Format.duration(10 * 3600 + 5 * 60 + 9))
    }
}
