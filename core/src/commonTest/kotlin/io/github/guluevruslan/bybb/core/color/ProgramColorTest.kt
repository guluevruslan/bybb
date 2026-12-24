package io.github.guluevruslan.bybb.core.color

import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProgramColorTest {
    @Test
    fun paletteSizesAndValues() {
        assertEquals(6, ProgramColor.MAIN.size)
        assertEquals(24, ProgramColor.MORE.size)
        assertEquals(
            listOf(0x1F3FD6, 0xC4232A, 0xFFC61A, 0x0B7A53, 0x17181A, 0xE4E4E0),
            ProgramColor.MAIN.map { it.rgb },
        )
        assertEquals(0xF59AC0, ProgramColor.MORE.first().rgb)
        assertEquals(0x7C58E4, ProgramColor.MORE[11].rgb)
        assertEquals(0x3A2166, ProgramColor.MORE.last().rgb)
        assertEquals(24, ProgramColor.MORE.map { it.rgb }.distinct().size)
    }

    @Test
    fun mainColorsUseTheTable() {
        val blue = figureColors(ProgramColor(0x1F3FD6))
        assertEquals(ProgramColor(0xFFFFFF), blue.text)
        assertEquals(ProgramColor(0xFFFFFF), blue.body)
        assertEquals(ProgramColor(0xA9B6F2), blue.far)
        assertEquals(ProgramColor(0xFF5A4F), blue.accent)
        assertEquals(ProgramColor(0xFFC61A), blue.plate)

        val black = figureColors(ProgramColor(0x17181A))
        assertEquals(ProgramColor(0xFFFFFF), black.text)
        assertEquals(ProgramColor(0x8A8C92), black.far)
        assertEquals(ProgramColor(0xFF5A4F), black.accent)
        assertEquals(ProgramColor(0xFFC61A), black.plate)

        val light = figureColors(ProgramColor(0xE4E4E0))
        assertEquals(ProgramColor(0x17181A), light.text)
        assertEquals(ProgramColor(0x8A8C92), light.far)
        assertEquals(ProgramColor(0xD8292F), light.accent)
        assertEquals(ProgramColor(0xFFC61A), light.plate)
    }

    @Test
    fun otherColorsAreComputedFromLuminance() {
        val dark = figureColors(ProgramColor(0x000000))
        assertEquals(ProgramColor(0xFFFFFF), dark.text)
        assertEquals(ProgramColor(0xFFFFFF), dark.body)
        assertEquals(ProgramColor(0x808080), dark.far)
        assertEquals(ProgramColor(0xFFC61A), dark.accent)
        assertEquals(ProgramColor(0x17181A), dark.plate)

        val light = figureColors(ProgramColor(0xFFFFFF))
        assertEquals(ProgramColor(0x17181A), light.text)
        assertEquals(ProgramColor(0x17181A), light.body)
        assertEquals(ProgramColor(0xFF5A4F), light.accent)
        assertEquals(ProgramColor(0xFFFFFF), light.plate)

        // #7c58e4 is below the 0.19 luminance threshold, so the text is white.
        assertEquals(ProgramColor(0xFFFFFF), figureColors(ProgramColor(0x7C58E4)).text)
    }

    @Test
    fun blackIsLighterInTheDarkTheme() {
        val black = ProgramColor(0x17181A)
        assertEquals(ProgramColor(0x54575F), black.fill(dark = true))
        assertEquals(black, black.fill(dark = false))

        val blue = ProgramColor(0x1F3FD6)
        assertEquals(blue, blue.fill(dark = true))
        assertEquals(blue, blue.fill(dark = false))

        val fill = black.fill(dark = true)
        assertTrue(contrast(fill.rgb, 0xFFFFFF) >= 4.5)
    }

    @Test
    fun everyPaletteColorIsReadable() {
        val failures = mutableListOf<String>()
        (ProgramColor.MAIN + ProgramColor.MORE).forEach { color ->
            val text = figureColors(color).text
            val ratio = contrast(color.rgb, text.rgb)
            if (ratio < 4.5) failures += "${hex(color.rgb)} on ${hex(text.rgb)} = $ratio"
        }
        assertTrue(failures.isEmpty(), failures.joinToString())
    }

    private fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun luminance(rgb: Int): Double {
        fun channel(v: Int): Double {
            val x = v / 255.0
            return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel((rgb shr 16) and 0xFF) +
            0.7152 * channel((rgb shr 8) and 0xFF) +
            0.0722 * channel(rgb and 0xFF)
    }

    private fun hex(rgb: Int): String = "#" + rgb.toString(16).padStart(6, '0')
}
