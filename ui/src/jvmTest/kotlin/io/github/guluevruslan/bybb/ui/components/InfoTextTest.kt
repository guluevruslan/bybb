package io.github.guluevruslan.bybb.ui.components

import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.Calculator
import io.github.guluevruslan.bybb.ui.food.CalcTempo
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class InfoTextTest {
    private val languages = listOf("values" to "en", "values-ru" to "ru")

    @Test
    fun activityTitlesMatchTheActivityFactors() {
        assertActivityTitles("low", Activity.LOW)
        assertActivityTitles("light", Activity.LIGHT)
        assertActivityTitles("medium", Activity.MEDIUM)
        assertActivityTitles("high", Activity.HIGH)
    }

    private fun assertActivityTitles(suffix: String, activity: Activity) {
        for ((folder, language) in languages) {
            val title = assertNotNull(strings(folder)["info_activity_${suffix}_title"])
            val raw = title.substringAfter('×', missingDelimiterValue = "")
            assertTrue(raw.isNotEmpty(), "$language activity title has no factor: $title")
            val factor = raw.replace(',', '.').toDouble()
            assertEquals(activity.factor, factor, 1e-9, "$language $title")
        }
    }

    @Test
    fun paceTextsMatchCalcTempoAndCalculatorConstants() {
        val pairs = listOf("slow" to CalcTempo.SLOW, "normal" to CalcTempo.NORMAL, "fast" to CalcTempo.FAST)
        for ((folder, language) in languages) {
            val strings = strings(folder)
            val decimalSeparator = if (language == "ru") ',' else '.'
            for ((suffix, tempo) in pairs) {
                val text = assertNotNull(strings["info_pace_${suffix}_text"])
                val kg = Regex("(\\d+[.,]\\d+)\u00A0(?:кг|kg)").find(text)
                assertNotNull(kg, "$language pace text has no kg: $text")
                val kgValue = kg.groupValues[1]
                assertTrue(kgValue.contains(decimalSeparator), "$language $kgValue in $text")
                assertEquals(
                    tempo.hundredthsKgPerWeek / 100.0,
                    kgValue.replace(',', '.').toDouble(),
                    1e-9,
                    "$language $text",
                )
                val kcal = Regex("(\\d+)\u00A0(?:ккал|kcal)").find(text)
                assertNotNull(kcal, "$language pace text has no kcal: $text")
                val expectedKcal = (
                    tempo.hundredthsKgPerWeek / 100.0 * Calculator.KCAL_PER_KG_PER_WEEK
                    ).roundToInt()
                assertEquals(expectedKcal, kcal.groupValues[1].toInt(), "$language $text")

                // The pounds text keeps the calories and converts the pace: 0.55, 1.1, 1.65.
                val lbText = assertNotNull(strings["info_pace_${suffix}_text_lb"])
                val lb = Regex("(\\d+[.,]\\d+) lb").find(lbText)
                assertNotNull(lb, "$language pace text has no lb: $lbText")
                val expectedLb = (
                    "%.2f".format(Locale.US, tempo.hundredthsKgPerWeek / 100.0 * 2.20462)
                        .trimEnd('0').trimEnd('.')
                ).replace('.', decimalSeparator)
                assertEquals(expectedLb, lb.groupValues[1], "$language $lbText")
                val lbKcal = assertNotNull(
                    Regex("(\\d+) (?:ккал|kcal)").find(lbText),
                    "$language lb pace text has no kcal: $lbText",
                )
                assertEquals(expectedKcal, lbKcal.groupValues[1].toInt(), "$language $lbText")
            }
        }
    }

    private fun strings(folder: String): Map<String, String> {
        val relative = "src/commonMain/composeResources/$folder/strings.xml"
        val file = listOf(File(relative), File("ui/$relative")).firstOrNull { it.isFile }
            ?: error("Missing resource file $relative")
        val text = file.readText(Charsets.UTF_8)
        return Regex("<string name=\"([^\"]+)\">(.*?)</string>", RegexOption.DOT_MATCHES_ALL)
            .findAll(text)
            .associate { match ->
                match.groupValues[1] to unescape(match.groupValues[2])
            }
    }

    private fun unescape(value: String): String = value
        .replace("&#160;", "\u00A0")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
}
