package io.github.guluevruslan.bybb.ui.food

import kotlin.test.Test
import kotlin.test.assertEquals

/** Stored names of the calendar kind. A new or renamed name needs a new database version. */
class CalendarKindContractTest {
    @Test
    fun calendarKindStoredNamesStay() {
        assertEquals(
            listOf("INTAKES", "NUTRITION", "WORKOUTS"),
            CalendarKind.entries.map { it.name }.sorted(),
        )
    }
}
