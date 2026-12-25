package io.github.guluevruslan.bybb.core.body

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BodyInputTest {
    @Test
    fun parseAcceptsBothSeparatorsAndWholeNumbers() {
        assertEquals(67_600, BodyInput.parse("67,6", BodyMetric.WEIGHT))
        assertEquals(67_600, BodyInput.parse("67.6", BodyMetric.WEIGHT))
        assertEquals(67_000, BodyInput.parse("67", BodyMetric.WEIGHT))
        assertEquals(67_000, BodyInput.parse("67,", BodyMetric.WEIGHT))
        assertEquals(67_000, BodyInput.parse("67.", BodyMetric.WEIGHT))

        assertEquals(235, BodyInput.parse("23,5", BodyMetric.FAT))
        assertEquals(235, BodyInput.parse("23.5", BodyMetric.FAT))
        assertEquals(20, BodyInput.parse("2", BodyMetric.FAT))

        assertEquals(805, BodyInput.parse("80,5", BodyMetric.NECK))
        assertEquals(805, BodyInput.parse("80.5", BodyMetric.NECK))
        assertEquals(800, BodyInput.parse("80", BodyMetric.NECK))

        assertEquals(500, BodyInput.parse(".5", BodyMetric.WEIGHT))
        assertEquals(500, BodyInput.parse(",5", BodyMetric.WEIGHT))
        assertEquals(67_600, BodyInput.parse("067.6", BodyMetric.WEIGHT))
    }

    @Test
    fun parseRejectsBrokenAndNegativeText() {
        assertNull(BodyInput.parse("", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse(",", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse(".", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse("-67.6", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse("67.6.1", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse("67,6.1", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse("67.65", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse("abc", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse("67 kg", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse(" 67", BodyMetric.WEIGHT))
        assertNull(BodyInput.parse("99999999999999999999", BodyMetric.WEIGHT))
    }

    @Test
    fun rangeIsCheckedSeparately() {
        for (metric in BodyMetric.entries) {
            assertTrue(BodyInput.inRange(metric, metric.min), metric.name)
            assertTrue(BodyInput.inRange(metric, metric.max), metric.name)
            assertTrue(BodyInput.inRange(metric, (metric.min + metric.max) / 2), metric.name)
            assertFalse(BodyInput.inRange(metric, metric.min - 1), metric.name)
            assertFalse(BodyInput.inRange(metric, metric.max + 1), metric.name)
        }
        assertTrue(BodyInput.inRange(BodyMetric.WEIGHT, 67_600))
        assertFalse(BodyInput.inRange(BodyMetric.WEIGHT, 19_999))
        assertFalse(BodyInput.inRange(BodyMetric.WEIGHT, 400_100))
    }

    @Test
    fun formatDropsTrailingZeroAndUsesGivenSeparator() {
        assertEquals("67.6", BodyInput.format(67_600, BodyMetric.WEIGHT))
        assertEquals("68", BodyInput.format(68_000, BodyMetric.WEIGHT))
        assertEquals("20", BodyInput.format(BodyMetric.WEIGHT.min, BodyMetric.WEIGHT))
        assertEquals("400", BodyInput.format(BodyMetric.WEIGHT.max, BodyMetric.WEIGHT))
        assertEquals("67,6", BodyInput.format(67_600, BodyMetric.WEIGHT, ','))
        assertEquals("23.5", BodyInput.format(235, BodyMetric.FAT))
        assertEquals("2", BodyInput.format(20, BodyMetric.FAT))
        assertEquals("75", BodyInput.format(750, BodyMetric.FAT))
        assertEquals("80.5", BodyInput.format(805, BodyMetric.NECK))
        assertEquals("80", BodyInput.format(800, BodyMetric.NECK))
        assertEquals("0.5", BodyInput.format(5, BodyMetric.NECK))
    }

    @Test
    fun cleanKeepsOneSeparatorAndFiveDigits() {
        assertEquals("67,6", BodyInput.clean("67,6"))
        assertEquals("67.6", BodyInput.clean("67.6"))
        assertEquals("67.6", BodyInput.clean("6a7.65"))
        assertEquals("12345", BodyInput.clean("123456"))
        assertEquals("1234.5", BodyInput.clean("1234.5"))
        assertEquals("123.4", BodyInput.clean("123.45"))
        assertEquals("12,3", BodyInput.clean("12,34,56"))
        assertEquals("67,", BodyInput.clean("67,"))
        assertEquals("12345", BodyInput.clean("12345.6"))
        assertEquals("", BodyInput.clean(""))
        assertEquals("", BodyInput.clean("abc"))
        assertEquals(",5", BodyInput.clean(",5abc"))
    }

    @Test
    fun steppedChangesByMetricStepAndStaysInRange() {
        assertEquals(67_700, BodyInput.stepped(67_600, BodyMetric.WEIGHT, 1))
        assertEquals(67_500, BodyInput.stepped(67_600, BodyMetric.WEIGHT, -1))
        assertEquals(236, BodyInput.stepped(235, BodyMetric.FAT, 1))
        assertEquals(234, BodyInput.stepped(235, BodyMetric.FAT, -1))
        assertEquals(810, BodyInput.stepped(805, BodyMetric.WAIST, 1))
        assertEquals(800, BodyInput.stepped(805, BodyMetric.WAIST, -1))

        assertEquals(BodyMetric.WEIGHT.max, BodyInput.stepped(BodyMetric.WEIGHT.max, BodyMetric.WEIGHT, 1))
        assertEquals(BodyMetric.WEIGHT.min, BodyInput.stepped(BodyMetric.WEIGHT.min, BodyMetric.WEIGHT, -1))
        assertEquals(BodyMetric.NECK.max, BodyInput.stepped(BodyMetric.NECK.max, BodyMetric.NECK, 1))
        assertEquals(BodyMetric.NECK.min, BodyInput.stepped(BodyMetric.NECK.min, BodyMetric.NECK, -1))
        assertEquals(67_600, BodyInput.stepped(67_600, BodyMetric.WEIGHT, 0))
    }

    @Test
    fun steppedFromNullStartsAtMinimum() {
        for (metric in BodyMetric.entries) {
            assertEquals(metric.min + metric.step, BodyInput.stepped(null, metric, 1), metric.name)
            assertEquals(metric.min, BodyInput.stepped(null, metric, -1), metric.name)
        }
    }
}
