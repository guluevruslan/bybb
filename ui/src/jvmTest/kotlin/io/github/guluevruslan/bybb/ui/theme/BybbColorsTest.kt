package io.github.guluevruslan.bybb.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

class BybbColorsTest {
    private fun linear(value: Float): Double {
        val channel = value.toDouble()
        return if (channel <= 0.03928) {
            channel / 12.92
        } else {
            ((channel + 0.055) / 1.055).pow(2.4)
        }
    }

    private fun luminance(color: Color): Double =
        0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)

    private fun contrast(first: Color, second: Color): Double {
        val a = luminance(first)
        val b = luminance(second)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    @Test
    fun doneMarkCheckIsReadableInBothThemes(): Unit {
        for (colors in listOf(LightBybbColors, DarkBybbColors)) {
            val ratio = contrast(colors.onDone, colors.done)
            assertTrue(
                ratio >= 4.5,
                "The check on done needs a 4.5:1 contrast, got $ratio",
            )
        }
    }

    @Test
    fun darkDoneStandsOutOnTheDarkCard(): Unit {
        val ratio = contrast(DarkBybbColors.done, DarkBybbColors.sheet)
        assertTrue(
            ratio >= 3.0,
            "The dark done needs a 3:1 contrast on the dark card, got $ratio",
        )
    }

    @Test
    fun doneTextIsReadableWithoutACircle(): Unit {
        for (colors in listOf(LightBybbColors, DarkBybbColors)) {
            for (background in listOf(colors.field, colors.sheet)) {
                val ratio = contrast(colors.doneText, background)
                assertTrue(
                    ratio >= 4.5,
                    "doneText needs a 4.5:1 contrast on its background, got $ratio",
                )
            }
        }
    }
}
