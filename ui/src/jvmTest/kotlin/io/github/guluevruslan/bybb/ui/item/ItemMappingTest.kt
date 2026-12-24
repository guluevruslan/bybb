package io.github.guluevruslan.bybb.ui.item

import io.github.guluevruslan.bybb.data.ProgramItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ItemMappingTest {
    @Test
    fun weightDraftKeepsRestAndStep() {
        val draft = ItemDraft(exerciseId = "row", kind = ItemKind.WEIGHT)
        assertEquals(
            ProgramItem(
                id = "",
                exerciseId = "row",
                restSeconds = 90,
                weightStepGrams = 2500,
                prepSeconds = null,
                plannedMinutes = null,
            ),
            draft.toProgramItem(),
        )
    }

    @Test
    fun weightDraftUsesOwnStepAndChangedRest() {
        val draft = ItemDraft(exerciseId = "row", kind = ItemKind.WEIGHT)
            .restBy(15)
            .withOwnStep("1,25")
        assertEquals(
            ProgramItem(
                id = "",
                exerciseId = "row",
                restSeconds = 105,
                weightStepGrams = 1250,
                prepSeconds = null,
                plannedMinutes = null,
            ),
            draft.toProgramItem(),
        )
    }

    @Test
    fun repsDraftHasNoStepOrPreparation() {
        val draft = ItemDraft(exerciseId = "pullup", kind = ItemKind.REPS, restSeconds = 120)
        val item = draft.toProgramItem()
        assertEquals("pullup", item.exerciseId)
        assertEquals(120, item.restSeconds)
        assertNull(item.weightStepGrams)
        assertNull(item.prepSeconds)
        assertNull(item.plannedMinutes)
    }

    @Test
    fun timedDraftKeepsPreparationOnly() {
        val draft = ItemDraft(
            exerciseId = "plank",
            kind = ItemKind.TIMED,
            restSeconds = 60,
            prepSeconds = 10,
            minutes = 45,
        )
        val item = draft.toProgramItem()
        assertEquals(60, item.restSeconds)
        assertNull(item.weightStepGrams)
        assertEquals(10, item.prepSeconds)
        assertNull(item.plannedMinutes)
    }

    @Test
    fun activityDraftKeepsMinutesOnly() {
        val draft = ItemDraft(
            exerciseId = "yoga",
            kind = ItemKind.ACTIVITY,
            restSeconds = 30,
            prepSeconds = 7,
            minutes = 40,
        )
        val item = draft.toProgramItem()
        assertEquals("yoga", item.exerciseId)
        assertNull(item.restSeconds)
        assertNull(item.weightStepGrams)
        assertNull(item.prepSeconds)
        assertEquals(40, item.plannedMinutes)
    }
}
