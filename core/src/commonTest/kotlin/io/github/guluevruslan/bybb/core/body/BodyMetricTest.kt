package io.github.guluevruslan.bybb.core.body

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BodyMetricTest {
    @Test
    fun orderAndPartsFollowTheScreens() {
        assertEquals(
            listOf(
                BodyMetric.WEIGHT,
                BodyMetric.FAT,
                BodyMetric.WATER,
                BodyMetric.MUSCLE,
                BodyMetric.NECK,
                BodyMetric.SHOULDERS,
                BodyMetric.CHEST,
                BodyMetric.WAIST,
                BodyMetric.HIPS,
                BodyMetric.BICEPS_RIGHT,
                BodyMetric.BICEPS_LEFT,
                BodyMetric.THIGH_RIGHT,
                BodyMetric.THIGH_LEFT,
                BodyMetric.CALF_RIGHT,
                BodyMetric.CALF_LEFT,
            ),
            BodyMetric.entries,
        )
        assertEquals(BodyPart.BASIC, BodyMetric.WEIGHT.part)
        assertEquals(
            listOf(BodyMetric.FAT, BodyMetric.WATER, BodyMetric.MUSCLE),
            BodyMetric.entries.filter { it.part == BodyPart.COMPOSITION },
        )
        assertEquals(11, BodyMetric.entries.count { it.part == BodyPart.GIRTH })
    }

    @Test
    fun unitsRangesAndSteps() {
        assertEquals(BodyUnit.KILOGRAM, BodyMetric.WEIGHT.unit)
        assertEquals(20_000, BodyMetric.WEIGHT.min)
        assertEquals(400_000, BodyMetric.WEIGHT.max)
        assertEquals(100, BodyMetric.WEIGHT.step)

        assertEquals(BodyUnit.PERCENT, BodyMetric.FAT.unit)
        assertEquals(20, BodyMetric.FAT.min)
        assertEquals(750, BodyMetric.FAT.max)
        assertEquals(1, BodyMetric.FAT.step)
        assertEquals(200, BodyMetric.WATER.min)
        assertEquals(800, BodyMetric.WATER.max)

        assertEquals(BodyUnit.KILOGRAM, BodyMetric.MUSCLE.unit)
        assertEquals(5_000, BodyMetric.MUSCLE.min)
        assertEquals(150_000, BodyMetric.MUSCLE.max)
        assertEquals(100, BodyMetric.MUSCLE.step)

        assertEquals(BodyUnit.CENTIMETRE, BodyMetric.NECK.unit)
        assertEquals(200, BodyMetric.NECK.min)
        assertEquals(800, BodyMetric.NECK.max)
        assertEquals(5, BodyMetric.NECK.step)

        assertEquals(500, BodyMetric.SHOULDERS.min)
        assertEquals(2_200, BodyMetric.SHOULDERS.max)
        assertEquals(400, BodyMetric.CHEST.min)
        assertEquals(2_200, BodyMetric.CHEST.max)
        assertEquals(350, BodyMetric.WAIST.min)
        assertEquals(2_500, BodyMetric.WAIST.max)
        assertEquals(400, BodyMetric.HIPS.min)
        assertEquals(2_500, BodyMetric.HIPS.max)
        assertEquals(100, BodyMetric.BICEPS_RIGHT.min)
        assertEquals(900, BodyMetric.BICEPS_RIGHT.max)
        assertEquals(100, BodyMetric.BICEPS_LEFT.min)
        assertEquals(900, BodyMetric.BICEPS_LEFT.max)
        assertEquals(200, BodyMetric.THIGH_RIGHT.min)
        assertEquals(1_300, BodyMetric.THIGH_RIGHT.max)
        assertEquals(200, BodyMetric.THIGH_LEFT.min)
        assertEquals(1_300, BodyMetric.THIGH_LEFT.max)
        assertEquals(150, BodyMetric.CALF_RIGHT.min)
        assertEquals(900, BodyMetric.CALF_RIGHT.max)
        assertEquals(150, BodyMetric.CALF_LEFT.min)
        assertEquals(900, BodyMetric.CALF_LEFT.max)

        for (metric in BodyMetric.entries) {
            val expectedStep = when (metric.unit) {
                BodyUnit.KILOGRAM -> 100
                BodyUnit.PERCENT -> 1
                BodyUnit.CENTIMETRE -> 5
            }
            assertEquals(expectedStep, metric.step, metric.name)
            assertEquals(0, metric.min % metric.step, metric.name)
            assertEquals(0, metric.max % metric.step, metric.name)
        }
    }

    @Test
    fun pairsFindRightAndLeft() {
        assertEquals(BodyMetric.BICEPS_RIGHT, BodyPair.BICEPS.right)
        assertEquals(BodyMetric.BICEPS_LEFT, BodyPair.BICEPS.left)
        assertEquals(BodyMetric.THIGH_RIGHT, BodyPair.THIGH.right)
        assertEquals(BodyMetric.THIGH_LEFT, BodyPair.THIGH.left)
        assertEquals(BodyMetric.CALF_RIGHT, BodyPair.CALF.right)
        assertEquals(BodyMetric.CALF_LEFT, BodyPair.CALF.left)

        assertEquals(BodyPair.BICEPS, pairOf(BodyMetric.BICEPS_RIGHT))
        assertEquals(BodyPair.BICEPS, pairOf(BodyMetric.BICEPS_LEFT))
        assertEquals(BodyPair.THIGH, pairOf(BodyMetric.THIGH_RIGHT))
        assertEquals(BodyPair.THIGH, pairOf(BodyMetric.THIGH_LEFT))
        assertEquals(BodyPair.CALF, pairOf(BodyMetric.CALF_RIGHT))
        assertEquals(BodyPair.CALF, pairOf(BodyMetric.CALF_LEFT))

        for (metric in BodyMetric.entries) {
            val inPair = metric == BodyMetric.BICEPS_RIGHT || metric == BodyMetric.BICEPS_LEFT ||
                metric == BodyMetric.THIGH_RIGHT || metric == BodyMetric.THIGH_LEFT ||
                metric == BodyMetric.CALF_RIGHT || metric == BodyMetric.CALF_LEFT
            assertEquals(inPair, pairOf(metric) != null, metric.name)
        }
        assertNull(pairOf(BodyMetric.WEIGHT))
    }
}
