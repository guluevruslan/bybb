package io.github.guluevruslan.bybb.ui.program

import io.github.guluevruslan.bybb.core.color.ProgramColor
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewProgramStateTest {
    private fun state(name: String) = NewProgramState(
        name = name,
        color = ProgramColor.MAIN.first(),
        scheduleText = null,
        items = emptyList(),
    )

    @Test
    fun emptyNameCannotCreate() {
        assertFalse(state("").canCreate)
    }

    @Test
    fun spacesOnlyCannotCreate() {
        assertFalse(state("   ").canCreate)
        assertFalse(state("\t\n  ").canCreate)
    }

    @Test
    fun nameCanCreate() {
        assertTrue(state("Ноги").canCreate)
        assertTrue(state("  Ноги  ").canCreate)
        assertTrue(state("a").canCreate)
    }
}
