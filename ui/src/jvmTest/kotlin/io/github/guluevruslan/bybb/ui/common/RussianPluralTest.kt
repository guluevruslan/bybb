package io.github.guluevruslan.bybb.ui.common

import kotlin.test.Test
import kotlin.test.assertEquals

class RussianPluralTest {
    @Test
    fun picksTheFormForEveryEnding() {
        val cases = listOf(
            0 to "лет",
            1 to "год",
            2 to "года",
            4 to "года",
            5 to "лет",
            10 to "лет",
            11 to "лет",
            12 to "лет",
            14 to "лет",
            15 to "лет",
            21 to "год",
            22 to "года",
            25 to "лет",
            100 to "лет",
            101 to "год",
            111 to "лет",
            112 to "лет",
            121 to "год",
        )
        for ((count, expected) in cases) {
            assertEquals(expected, russianPlural(count, "год", "года", "лет"), "count=$count")
        }
    }
}
