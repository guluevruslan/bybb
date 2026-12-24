package io.github.guluevruslan.bybb.ui.item

import io.github.guluevruslan.bybb.data.ProgramItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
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

    @Test
    fun toDraftReturnsNullForUnknownExercise() {
        val item = ProgramItem("id", "missing", 90, 2500, null, null)
        assertNull(item.toDraft(','))
    }

    @Test
    fun toDraftFillsDefaultsForNullValues() {
        val item = ProgramItem(
            id = "id",
            exerciseId = "row",
            restSeconds = null,
            weightStepGrams = null,
            prepSeconds = null,
            plannedMinutes = null,
        )
        assertEquals(
            ItemDraft(
                exerciseId = "row",
                kind = ItemKind.WEIGHT,
                restSeconds = 90,
                stepGrams = 2500,
                ownStep = null,
                prepSeconds = 5,
                minutes = 30,
            ),
            item.toDraft(','),
        )
    }

    @Test
    fun toDraftKeepsKindsAndValues() {
        val weight = ProgramItem("id", "squat", 105, 5000, null, null).toDraft('.')
        assertEquals(
            ItemDraft(
                exerciseId = "squat",
                kind = ItemKind.WEIGHT,
                restSeconds = 105,
                stepGrams = 5000,
                ownStep = null,
                prepSeconds = 5,
                minutes = 30,
            ),
            weight,
        )

        val reps = ProgramItem("id", "pullup", 120, null, null, null).toDraft('.')
        assertEquals(
            ItemDraft(
                exerciseId = "pullup",
                kind = ItemKind.REPS,
                restSeconds = 120,
                stepGrams = 2500,
                ownStep = null,
                prepSeconds = 5,
                minutes = 30,
            ),
            reps,
        )

        val timed = ProgramItem("id", "plank", 60, null, 10, null).toDraft('.')
        assertEquals(
            ItemDraft(
                exerciseId = "plank",
                kind = ItemKind.TIMED,
                restSeconds = 60,
                stepGrams = 2500,
                ownStep = null,
                prepSeconds = 10,
                minutes = 30,
            ),
            timed,
        )

        val activity = ProgramItem("id", "yoga", null, null, null, 40).toDraft('.')
        assertEquals(
            ItemDraft(
                exerciseId = "yoga",
                kind = ItemKind.ACTIVITY,
                restSeconds = 90,
                stepGrams = 2500,
                ownStep = null,
                prepSeconds = 5,
                minutes = 40,
            ),
            activity,
        )
    }

    @Test
    fun toDraftUsesOwnStepForUnknownStep() {
        val item = ProgramItem("id", "row", 90, 1500, null, null)
        val ru = assertNotNull(item.toDraft(','))
        assertEquals(ItemKind.WEIGHT, ru.kind)
        assertEquals("1,5", ru.ownStep)
        assertEquals(2500, ru.stepGrams)
        assertEquals(1500, ru.weightStepGrams)

        val en = assertNotNull(item.toDraft('.'))
        assertEquals("1.5", en.ownStep)
        assertEquals(1500, en.weightStepGrams)
    }

    @Test
    fun withDraftReplacesInPlaceAndAppends() {
        val items = listOf(
            ProgramItem("id-row", "row", 90, 2500, null, null),
            ProgramItem("id-squat", "squat", 90, 2500, null, null),
        )
        val changed = ItemDraft("row", ItemKind.WEIGHT, restSeconds = 120, stepGrams = 5000)

        val replaced = items.withDraft(changed)
        assertEquals(
            listOf(
                ProgramItem("id-row", "row", 120, 5000, null, null),
                items[1],
            ),
            replaced,
        )

        val added = items.withDraft(
            ItemDraft("plank", ItemKind.TIMED, restSeconds = 45, prepSeconds = 8),
        )
        assertEquals(3, added.size)
        assertEquals(ProgramItem("", "plank", 45, null, 8, null), added[2])

        val withActivity = items.withDraft(ItemDraft("yoga", ItemKind.ACTIVITY, minutes = 25))
        assertEquals(ProgramItem("", "yoga", null, null, null, 25), withActivity[2])
    }

    @Test
    fun withDraftsUsesDraftOrderKeepsIdsAndAppendsUnknown() {
        val items = listOf(
            ProgramItem("id-row", "row", 90, 2500, null, null),
            ProgramItem("id-ghost", "missing-a", 30, null, null, null),
            ProgramItem("id-squat", "squat", 90, 2500, null, null),
            ProgramItem("id-ghost-2", "missing-b", null, null, null, 20),
        )
        val drafts = listOf(
            ItemDraft("squat", ItemKind.WEIGHT, restSeconds = 120, stepGrams = 5000),
            ItemDraft("plank", ItemKind.TIMED, restSeconds = 45, prepSeconds = 8),
            ItemDraft("row", ItemKind.WEIGHT, restSeconds = 60, stepGrams = 1250, ownStep = "1,25"),
        )

        assertEquals(
            listOf(
                ProgramItem("id-squat", "squat", 120, 5000, null, null),
                ProgramItem("", "plank", 45, null, 8, null),
                ProgramItem("id-row", "row", 60, 1250, null, null),
                ProgramItem("id-ghost", "missing-a", 30, null, null, null),
                ProgramItem("id-ghost-2", "missing-b", null, null, null, 20),
            ),
            items.withDrafts(drafts),
        )
    }

    @Test
    fun withDraftsDropsRemovedKnownItemsButKeepsUnknown() {
        val items = listOf(
            ProgramItem("id-row", "row", 90, 2500, null, null),
            ProgramItem("id-ghost", "missing-a", 30, null, null, null),
            ProgramItem("id-squat", "squat", 90, 2500, null, null),
        )

        assertEquals(
            listOf(
                ProgramItem("id-row", "row", 105, 2500, null, null),
                ProgramItem("id-ghost", "missing-a", 30, null, null, null),
            ),
            items.withDrafts(listOf(ItemDraft("row", ItemKind.WEIGHT, restSeconds = 105))),
        )
        assertEquals(
            listOf(ProgramItem("id-ghost", "missing-a", 30, null, null, null)),
            items.withDrafts(emptyList()),
        )
        assertEquals(
            listOf(ProgramItem("", "row", 90, 2500, null, null)),
            emptyList<ProgramItem>().withDrafts(listOf(ItemDraft("row", ItemKind.WEIGHT))),
        )
    }

    @Test
    fun withoutRemovesOnlyMatchingExercise() {
        val items = listOf(
            ProgramItem("id-row", "row", 90, 2500, null, null),
            ProgramItem("id-squat", "squat", 90, 2500, null, null),
        )
        assertEquals(listOf(items[1]), items.without("row"))
        assertEquals(items, items.without("missing"))
        assertEquals(emptyList<ProgramItem>(), items.without("row").without("squat"))
    }
}
