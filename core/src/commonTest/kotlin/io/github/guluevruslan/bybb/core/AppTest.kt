package io.github.guluevruslan.bybb.core

import kotlin.test.Test
import kotlin.test.assertEquals

class AppTest {
    @Test
    fun appNameIsBybb() {
        assertEquals("bybb", appName())
    }
}
