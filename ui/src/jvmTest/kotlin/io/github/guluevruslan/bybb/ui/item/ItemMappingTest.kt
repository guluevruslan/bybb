package io.github.guluevruslan.bybb.ui.item

import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.data.ProgramItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ItemMappingTest {
    private val library = ExerciseLibrary()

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
            .restBy(10)
            .withOwnStep("1,25")
        assertEquals(
            ProgramItem(
                id = "",
                exerciseId = "row",
                restSeconds = 100,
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
        assertNull(item.toDraft(library,','))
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
            item.toDraft(library,','),
        )
    }

    @Test
    fun toDraftKeepsStoredZeroRest() {
        val draft = assertNotNull(ProgramItem("id", "row", 0, 2500, null, null).toDraft(library, ','))
        assertEquals(0, draft.restSeconds)
        assertNull(draft.restBeforeOff)
        assertEquals(0, draft.toProgramItem().restSeconds)
    }

    @Test
    fun toDraftKeepsKindsAndValues() {
        val weight = ProgramItem("id", "squat", 105, 5000, null, null).toDraft(library, '.')
        assertEquals(
            ItemDraft(
                exerciseId = "squat",
                kind = ItemKind.WEIGHT,
                restSeconds = 105,
                stepGrams = 5000,
                ownStep = null,
                prepSeconds = 5,
                minutes = 30,
                storedStepGrams = 5000,
            ),
            weight,
        )

        val reps = ProgramItem("id", "pullup", 120, null, null, null).toDraft(library, '.')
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

        val timed = ProgramItem("id", "plank", 60, null, 10, null).toDraft(library, '.')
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

        val activity = ProgramItem("id", "yoga", null, null, null, 40).toDraft(library, '.')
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
        val ru = assertNotNull(item.toDraft(library,','))
        assertEquals(ItemKind.WEIGHT, ru.kind)
        assertEquals("1,5", ru.ownStep)
        assertEquals(2500, ru.stepGrams)
        assertEquals(1500, ru.weightStepGrams)

        val en = assertNotNull(item.toDraft(library,'.'))
        assertEquals("1.5", en.ownStep)
        assertEquals(1500, en.weightStepGrams)
    }

    @Test
    fun newItemDraftPrefillsPresetAndOwnStep() {
        val settings = AppSettings(
            restSeconds = 120,
            weightStepGrams = 3000,
            prepSeconds = 8,
        )
        assertEquals(
            ItemDraft(
                exerciseId = "row",
                kind = ItemKind.WEIGHT,
                restSeconds = 120,
                stepGrams = 2500,
                ownStep = "3",
                prepSeconds = 8,
            ),
            newItemDraft("row", ItemKind.WEIGHT, settings, '.'),
        )
        assertEquals(
            ItemDraft(
                exerciseId = "own:1",
                kind = ItemKind.WEIGHT,
                restSeconds = 120,
                stepGrams = 2500,
                ownStep = "3",
                prepSeconds = 8,
            ),
            newItemDraft("own:1", ItemKind.WEIGHT, settings, '.'),
        )
        val preset = settings.copy(weightStepGrams = 5000)
        val draft = newItemDraft("row", ItemKind.WEIGHT, preset, ',')
        assertEquals(5000, draft.stepGrams)
        assertNull(draft.ownStep)
        assertEquals(5000, draft.weightStepGrams)
    }

    @Test
    fun newItemDraftWithZeroDefaultRestStartsOffAndSwitchGivesNinety() {
        val settings = AppSettings(restSeconds = 0)
        val draft = newItemDraft("row", ItemKind.WEIGHT, settings, ',')
        assertEquals(0, draft.restSeconds)
        assertNull(draft.restBeforeOff)
        val on = draft.withRestTimer(true, defaultRestSeconds = settings.restSeconds)
        assertEquals(90, on.restSeconds)
        assertEquals(90, on.toProgramItem().restSeconds)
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
            items.withDrafts(drafts, library),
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
            items.withDrafts(listOf(ItemDraft("row", ItemKind.WEIGHT, restSeconds = 105)), library),
        )
        assertEquals(
            listOf(ProgramItem("id-ghost", "missing-a", 30, null, null, null)),
            items.withDrafts(emptyList(), library),
        )
        assertEquals(
            listOf(ProgramItem("", "row", 90, 2500, null, null)),
            emptyList<ProgramItem>().withDrafts(listOf(ItemDraft("row", ItemKind.WEIGHT)), library),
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

    @Test
    fun unknownDraftRoundTripsAndKeepsStoredSettings() {
        val stored = ProgramItem("id-ghost", "missing-a", 30, 1234, 15, 20)
        val draft = stored.toDraftOrUnknown(library, ',')
        assertEquals("missing-a", draft.exerciseId)
        assertEquals(ItemKind.WEIGHT, draft.kind)
        assertTrue(draft.preserveStored)
        assertEquals(listOf(stored), listOf(stored).withDrafts(listOf(draft), library))
        assertEquals(
            listOf(stored),
            listOf(stored).withDrafts(listOf(draft.copy(restSeconds = 999)), library),
        )
    }

    private val own = CatalogExercise(
        id = "own:1",
        section = CatalogSection.EXERCISE,
        group = MuscleGroup.BACK,
        kind = SetKind.WEIGHT_REPS,
        equipment = Equipment.NONE,
        move = "row",
        nameEn = "Своя тяга",
        nameRu = "Своя тяга",
        synonyms = emptyList(),
        own = true,
    )

    @Test
    fun toDraftAndFromDraftWorkForOwnExercise() {
        val libraryWithOwn = ExerciseLibrary(listOf(own))
        val draft = assertNotNull(ProgramItem("id-own", "own:1", 120, 1500, null, null).toDraft(libraryWithOwn, ','))
        assertEquals(
            ItemDraft(
                "own:1",
                ItemKind.WEIGHT,
                restSeconds = 120,
                stepGrams = 2500,
                ownStep = "1,5",
                storedStepGrams = 1500,
            ),
            draft,
        )
        assertEquals(
            ProgramItem("", "own:1", 120, 1500, null, null),
            draft.toProgramItem(),
        )
    }

    @Test
    fun withDraftsKeepsOnlyItemsUnknownToLibraryAndDrafts() {
        val libraryWithOwn = ExerciseLibrary(listOf(own))
        val items = listOf(
            ProgramItem("id-own", "own:1", 90, 2500, null, null),
            ProgramItem("id-ghost", "missing-a", 30, null, null, null),
        )
        val draft = ItemDraft("own:1", ItemKind.WEIGHT, restSeconds = 120)

        // Before the library arrives the own item is unknown, so it stays while not drafted.
        assertEquals(items, items.withDrafts(emptyList(), library))
        // A late library must not duplicate the item that is already in the drafts.
        assertEquals(
            listOf(
                ProgramItem("id-own", "own:1", 120, 2500, null, null),
                items[1],
            ),
            items.withDrafts(listOf(draft), libraryWithOwn),
        )
        // An own item known to the library but absent from drafts is treated as removed.
        assertEquals(listOf(items[1]), items.withDrafts(emptyList(), libraryWithOwn))
    }
}
