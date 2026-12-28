package io.github.guluevruslan.bybb.core.body

import io.github.guluevruslan.bybb.core.format.WeightUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BodyInputTest {
    @Test
    fun parseAcceptsBothSeparatorsAndWholeNumbers() {
        assertEquals(67_600, BodyInput.parse("67,6", BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals(67_600, BodyInput.parse("67.6", BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals(67_000, BodyInput.parse("67", BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals(67_000, BodyInput.parse("67,", BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals(67_000, BodyInput.parse("67.", BodyMetric.WEIGHT, WeightUnit.KG))

        assertEquals(235, BodyInput.parse("23,5", BodyMetric.FAT, WeightUnit.KG))
        assertEquals(235, BodyInput.parse("23.5", BodyMetric.FAT, WeightUnit.KG))
        assertEquals(20, BodyInput.parse("2", BodyMetric.FAT, WeightUnit.KG))

        assertEquals(805, BodyInput.parse("80,5", BodyMetric.NECK, WeightUnit.KG))
        assertEquals(805, BodyInput.parse("80.5", BodyMetric.NECK, WeightUnit.KG))
        assertEquals(800, BodyInput.parse("80", BodyMetric.NECK, WeightUnit.KG))

        assertEquals(500, BodyInput.parse(".5", BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals(500, BodyInput.parse(",5", BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals(67_600, BodyInput.parse("067.6", BodyMetric.WEIGHT, WeightUnit.KG))
    }

    @Test
    fun parseRejectsBrokenAndNegativeText() {
        assertNull(BodyInput.parse("", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse(",", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse(".", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse("-67.6", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse("67.6.1", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse("67,6.1", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse("67.65", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse("abc", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse("67 kg", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse(" 67", BodyMetric.WEIGHT, WeightUnit.KG))
        assertNull(BodyInput.parse("99999999999999999999", BodyMetric.WEIGHT, WeightUnit.KG))
    }

    @Test
    fun rangeIsCheckedSeparately() {
        // The limits are always in grams, whatever unit the screen shows.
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
        assertEquals("67.6", BodyInput.format(67_600, BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals("68", BodyInput.format(68_000, BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals("20", BodyInput.format(BodyMetric.WEIGHT.min, BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals("400", BodyInput.format(BodyMetric.WEIGHT.max, BodyMetric.WEIGHT, WeightUnit.KG))
        assertEquals("67,6", BodyInput.format(67_600, BodyMetric.WEIGHT, WeightUnit.KG, ','))
        assertEquals("23.5", BodyInput.format(235, BodyMetric.FAT, WeightUnit.KG))
        assertEquals("2", BodyInput.format(20, BodyMetric.FAT, WeightUnit.KG))
        assertEquals("75", BodyInput.format(750, BodyMetric.FAT, WeightUnit.KG))
        assertEquals("80.5", BodyInput.format(805, BodyMetric.NECK, WeightUnit.KG))
        assertEquals("80", BodyInput.format(800, BodyMetric.NECK, WeightUnit.KG))
        assertEquals("0.5", BodyInput.format(5, BodyMetric.NECK, WeightUnit.KG))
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
        // The longest pound text still fits the five digits.
        assertEquals("881.8", BodyInput.clean("881.8"))
    }

    @Test
    fun steppedChangesByMetricStepAndStaysInRange() {
        assertEquals(67_700, BodyInput.stepped(67_600, BodyMetric.WEIGHT, WeightUnit.KG, 1))
        assertEquals(67_500, BodyInput.stepped(67_600, BodyMetric.WEIGHT, WeightUnit.KG, -1))
        assertEquals(236, BodyInput.stepped(235, BodyMetric.FAT, WeightUnit.KG, 1))
        assertEquals(234, BodyInput.stepped(235, BodyMetric.FAT, WeightUnit.KG, -1))
        assertEquals(810, BodyInput.stepped(805, BodyMetric.WAIST, WeightUnit.KG, 1))
        assertEquals(800, BodyInput.stepped(805, BodyMetric.WAIST, WeightUnit.KG, -1))

        assertEquals(
            BodyMetric.WEIGHT.max,
            BodyInput.stepped(BodyMetric.WEIGHT.max, BodyMetric.WEIGHT, WeightUnit.KG, 1),
        )
        assertEquals(
            BodyMetric.WEIGHT.min,
            BodyInput.stepped(BodyMetric.WEIGHT.min, BodyMetric.WEIGHT, WeightUnit.KG, -1),
        )
        assertEquals(BodyMetric.NECK.max, BodyInput.stepped(BodyMetric.NECK.max, BodyMetric.NECK, WeightUnit.KG, 1))
        assertEquals(BodyMetric.NECK.min, BodyInput.stepped(BodyMetric.NECK.min, BodyMetric.NECK, WeightUnit.KG, -1))
        assertEquals(67_600, BodyInput.stepped(67_600, BodyMetric.WEIGHT, WeightUnit.KG, 0))
    }

    @Test
    fun steppedFromNullStartsAtMinimum() {
        for (metric in BodyMetric.entries) {
            assertEquals(
                metric.min + metric.step,
                BodyInput.stepped(null, metric, WeightUnit.KG, 1),
                metric.name,
            )
            assertEquals(metric.min, BodyInput.stepped(null, metric, WeightUnit.KG, -1), metric.name)
        }
    }

    @Test
    fun poundsParseFormatAndStepThroughWeightUnit() {
        assertEquals(45, BodyInput.parse("0,1", BodyMetric.WEIGHT, WeightUnit.LB))
        assertEquals(454, BodyInput.parse("1", BodyMetric.WEIGHT, WeightUnit.LB))
        assertEquals(45_359, BodyInput.parse("100", BodyMetric.WEIGHT, WeightUnit.LB))
        assertEquals(80_014, BodyInput.parse("176,4", BodyMetric.WEIGHT, WeightUnit.LB))
        assertEquals("176.4", BodyInput.format(80_014, BodyMetric.WEIGHT, WeightUnit.LB))
        assertEquals("176.4", BodyInput.format(80_001, BodyMetric.WEIGHT, WeightUnit.LB))
        assertEquals("0.1", BodyInput.format(45, BodyMetric.WEIGHT, WeightUnit.LB))
        assertEquals(
            "44.1",
            BodyInput.format(
                BodyInput.acceptedRange(BodyMetric.WEIGHT, WeightUnit.LB).first,
                BodyMetric.WEIGHT,
                WeightUnit.LB,
            ),
        )
        assertEquals(
            "881.8",
            BodyInput.format(
                BodyInput.acceptedRange(BodyMetric.WEIGHT, WeightUnit.LB).last,
                BodyMetric.WEIGHT,
                WeightUnit.LB,
                '.',
            ),
        )

        // One step is 0.1 of the unit: 0.1 lb = 45 g.
        assertEquals(80_059, BodyInput.stepped(80_014, BodyMetric.WEIGHT, WeightUnit.LB, 1))
        assertEquals(79_969, BodyInput.stepped(80_014, BodyMetric.WEIGHT, WeightUnit.LB, -1))
        assertEquals(45, BodyInput.stepped(null, BodyMetric.WEIGHT, WeightUnit.LB, 1) - BodyMetric.WEIGHT.min)
        assertEquals(
            BodyMetric.WEIGHT.max,
            BodyInput.stepped(BodyMetric.WEIGHT.max, BodyMetric.WEIGHT, WeightUnit.LB, 1),
        )
        assertEquals(
            BodyMetric.WEIGHT.min,
            BodyInput.stepped(BodyMetric.WEIGHT.min, BodyMetric.WEIGHT, WeightUnit.LB, -1),
        )

        // Percent and centimetres ignore the unit.
        assertEquals(235, BodyInput.parse("23,5", BodyMetric.FAT, WeightUnit.LB))
        assertEquals("23.5", BodyInput.format(235, BodyMetric.FAT, WeightUnit.LB))
        assertEquals(236, BodyInput.stepped(235, BodyMetric.FAT, WeightUnit.LB, 1))
        assertEquals(810, BodyInput.stepped(805, BodyMetric.WAIST, WeightUnit.LB, 1))
    }

    private fun tenthsText(tenths: Int): String =
        if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"

    private fun textTenths(text: String): Int {
        val parts = text.split('.')
        val frac = if (parts.size == 2) parts[1].toInt() else 0
        return parts[0].toInt() * 10 + frac
    }

    @Test
    fun tenthsOfAPoundSurviveTheWholeRange() {
        for (metric in listOf(BodyMetric.WEIGHT, BodyMetric.MUSCLE)) {
            val range = BodyInput.acceptedRange(metric, WeightUnit.LB)
            assertTrue(BodyInput.inRange(metric, range.first))
            assertTrue(BodyInput.inRange(metric, range.last))
            val firstTenths = textTenths(BodyInput.format(range.first, metric, WeightUnit.LB, '.'))
            val lastTenths = textTenths(BodyInput.format(range.last, metric, WeightUnit.LB, '.'))
            assertTrue(BodyInput.parse(tenthsText(firstTenths - 1), metric, WeightUnit.LB)!! < metric.min)
            assertTrue(BodyInput.parse(tenthsText(lastTenths + 1), metric, WeightUnit.LB)!! > metric.max)
            assertEquals(range.first, BodyInput.parse(tenthsText(firstTenths), metric, WeightUnit.LB))
            assertEquals(range.last, BodyInput.parse(tenthsText(lastTenths), metric, WeightUnit.LB))

            for (tenths in firstTenths..lastTenths) {
                val text = tenthsText(tenths)
                val grams = BodyInput.parse(text, metric, WeightUnit.LB)
                    ?: error("$metric $text was not parsed")
                assertTrue(BodyInput.inRange(metric, grams), "$metric $text is out of range")
                assertEquals(text, BodyInput.format(grams, metric, WeightUnit.LB, '.'), "$metric $text")
                if (tenths < lastTenths) {
                    val next = BodyInput.stepped(grams, metric, WeightUnit.LB, 1)
                    assertEquals(
                        tenthsText(tenths + 1),
                        BodyInput.format(next, metric, WeightUnit.LB, '.'),
                        "$metric step from $text",
                    )
                }
            }
        }
    }

    @Test
    fun acceptedRangeRoundsLimitsInwards() {
        val weightKg = BodyInput.acceptedRange(BodyMetric.WEIGHT, WeightUnit.KG)
        assertEquals(20_000..400_000, weightKg)
        val weightLb = BodyInput.acceptedRange(BodyMetric.WEIGHT, WeightUnit.LB)
        assertEquals(20_003, weightLb.first)
        assertEquals(399_978, weightLb.last)
        assertTrue(BodyInput.inRange(BodyMetric.WEIGHT, weightLb.first))
        assertTrue(BodyInput.inRange(BodyMetric.WEIGHT, weightLb.last))
        assertEquals(19_958, BodyInput.parse("44", BodyMetric.WEIGHT, WeightUnit.LB))
        assertFalse(BodyInput.inRange(BodyMetric.WEIGHT, 19_958))
        assertEquals(400_023, BodyInput.parse("881.9", BodyMetric.WEIGHT, WeightUnit.LB))
        assertFalse(BodyInput.inRange(BodyMetric.WEIGHT, 400_023))

        val muscleLb = BodyInput.acceptedRange(BodyMetric.MUSCLE, WeightUnit.LB)
        assertEquals(BodyInput.acceptedRange(BodyMetric.FAT, WeightUnit.LB), BodyMetric.FAT.min..BodyMetric.FAT.max)
        assertEquals(BodyMetric.FAT.min..BodyMetric.FAT.max, BodyInput.acceptedRange(BodyMetric.FAT, WeightUnit.LB))
        assertEquals(BodyMetric.NECK.min..BodyMetric.NECK.max, BodyInput.acceptedRange(BodyMetric.NECK, WeightUnit.LB))
        assertTrue(BodyInput.inRange(BodyMetric.MUSCLE, muscleLb.first))
        assertTrue(BodyInput.inRange(BodyMetric.MUSCLE, muscleLb.last))
        val muscleFirst = textTenths(BodyInput.format(muscleLb.first, BodyMetric.MUSCLE, WeightUnit.LB, '.'))
        val muscleLast = textTenths(BodyInput.format(muscleLb.last, BodyMetric.MUSCLE, WeightUnit.LB, '.'))
        assertTrue(
            BodyInput.parse(tenthsText(muscleFirst - 1), BodyMetric.MUSCLE, WeightUnit.LB)!! < BodyMetric.MUSCLE.min,
        )
        assertTrue(
            BodyInput.parse(tenthsText(muscleLast + 1), BodyMetric.MUSCLE, WeightUnit.LB)!! > BodyMetric.MUSCLE.max,
        )
    }
}
