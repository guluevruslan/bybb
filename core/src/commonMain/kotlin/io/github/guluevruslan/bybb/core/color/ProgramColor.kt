package io.github.guluevruslan.bybb.core.color

import kotlin.jvm.JvmInline
import kotlin.math.pow

/**
 * A program or exercise color stored as packed 0xRRGGBB.
 */
@JvmInline
value class ProgramColor(val rgb: Int) {
    companion object {
        val WHITE: ProgramColor = ProgramColor(0xFFFFFF)

        val MAIN: List<ProgramColor> = listOf(
            0x1F3FD6,
            0xC4232A,
            0xFFC61A,
            0x0B7A53,
            0x17181A,
            0xE4E4E0,
        ).map(::ProgramColor)

        val MORE: List<ProgramColor> = listOf(
            0xF59AC0, 0xF7A35C, 0xCFE06A, 0x7FD6A4, 0x7CD3E0, 0xB9A5F5,
            0xE0508F, 0xEE7A1D, 0x8FB021, 0x2FA56C, 0x1F9FB3, 0x7C58E4,
            0xA82363, 0xB04A0C, 0x5C7410, 0x14694A, 0x0D6676, 0x5A35B5,
            0x6B1D3F, 0x6E4424, 0x8B929B, 0x4D5661, 0x1C2C54, 0x3A2166,
        ).map(::ProgramColor)
    }
}

/**
 * Text and figure colors derived from a program color.
 */
data class FigureColors(
    val text: ProgramColor,
    val body: ProgramColor,
    val far: ProgramColor,
    val accent: ProgramColor,
    val plate: ProgramColor,
)

private const val WHITE = 0xFFFFFF
private const val INK = 0x17181A
private const val DARK_INK = 0x54575F
private const val YELLOW = 0xFFC61A
private const val RED = 0xFF5A4F
private const val DARK_RED = 0xD8292F

private data class PaletteEntry(
    val color: ProgramColor,
    val text: ProgramColor,
    val body: ProgramColor,
    val far: ProgramColor,
    val accent: ProgramColor,
    val plate: ProgramColor,
)

private val TABLE: List<PaletteEntry> = listOf(
    PaletteEntry(
        ProgramColor(0x1F3FD6),
        ProgramColor(WHITE),
        ProgramColor(WHITE),
        ProgramColor(0xA9B6F2),
        ProgramColor(RED),
        ProgramColor(YELLOW),
    ),
    PaletteEntry(
        ProgramColor(0xC4232A),
        ProgramColor(WHITE),
        ProgramColor(WHITE),
        ProgramColor(0xF3B3B1),
        ProgramColor(YELLOW),
        ProgramColor(INK),
    ),
    PaletteEntry(
        ProgramColor(0xFFC61A),
        ProgramColor(INK),
        ProgramColor(INK),
        ProgramColor(0x8F6D00),
        ProgramColor(DARK_RED),
        ProgramColor(WHITE),
    ),
    PaletteEntry(
        ProgramColor(0x0B7A53),
        ProgramColor(WHITE),
        ProgramColor(WHITE),
        ProgramColor(0x9FD3BD),
        ProgramColor(YELLOW),
        ProgramColor(INK),
    ),
    PaletteEntry(
        ProgramColor(0x17181A),
        ProgramColor(WHITE),
        ProgramColor(WHITE),
        ProgramColor(0x8A8C92),
        ProgramColor(RED),
        ProgramColor(YELLOW),
    ),
    PaletteEntry(
        ProgramColor(0xE4E4E0),
        ProgramColor(INK),
        ProgramColor(INK),
        ProgramColor(0x8A8C92),
        ProgramColor(DARK_RED),
        ProgramColor(YELLOW),
    ),
)

fun figureColors(color: ProgramColor): FigureColors {
    TABLE.firstOrNull { it.color == color }?.let {
        return FigureColors(it.text, it.body, it.far, it.accent, it.plate)
    }
    val dark = luminance(color.rgb) < 0.19
    val inkRgb = if (dark) WHITE else INK
    val ink = ProgramColor(inkRgb)
    return FigureColors(
        text = ink,
        body = ink,
        far = ProgramColor(blend(color.rgb, inkRgb)),
        accent = ProgramColor(if (dark) YELLOW else RED),
        plate = ProgramColor(if (dark) INK else WHITE),
    )
}

/**
 * The color as shown in the interface: black becomes a lighter gray in the dark theme.
 */
fun ProgramColor.fill(dark: Boolean): ProgramColor =
    if (dark && rgb == INK) ProgramColor(DARK_INK) else this

private fun luminance(rgb: Int): Double {
    val r = linear((rgb shr 16) and 0xFF)
    val g = linear((rgb shr 8) and 0xFF)
    val b = linear(rgb and 0xFF)
    return 0.2126 * r + 0.7152 * g + 0.0722 * b
}

private fun linear(value: Int): Double {
    val x = value / 255.0
    return if (x <= 0.04045) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
}

private fun blend(a: Int, b: Int): Int {
    val r = blendChannel((a shr 16) and 0xFF, (b shr 16) and 0xFF)
    val g = blendChannel((a shr 8) and 0xFF, (b shr 8) and 0xFF)
    val bl = blendChannel(a and 0xFF, b and 0xFF)
    return (r shl 16) or (g shl 8) or bl
}

private fun blendChannel(a: Int, b: Int): Int = (a * 0.5 + b * 0.5 + 0.5).toInt()
