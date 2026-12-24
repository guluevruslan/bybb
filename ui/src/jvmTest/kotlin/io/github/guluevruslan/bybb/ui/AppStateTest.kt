package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.picker.PickerGroup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppStateTest {
    @Test
    fun startsOnHomeAndBackDoesNothing() {
        val state = AppState()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
    }

    @Test
    fun openNewProgramPushesScreenWithEmptyDraft() {
        val state = AppState()
        state.name = "Old"
        state.color = ProgramColor.MAIN[2]
        state.colorSheet = true

        state.openNewProgram()

        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.canGoBack)
        assertEquals("", state.name)
        assertEquals(ProgramColor.MAIN.first(), state.color)
        assertFalse(state.colorSheet)
    }

    @Test
    fun everyOpenStartsWithAnEmptyDraft() {
        val state = AppState()
        state.openNewProgram()
        state.name = "Legs"
        state.color = ProgramColor.MAIN[3]
        state.back()
        assertEquals(AppScreen.Home, state.screen)

        state.openNewProgram()

        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals("", state.name)
        assertEquals(ProgramColor.MAIN.first(), state.color)
        assertFalse(state.colorSheet)
    }

    @Test
    fun backClosesColorSheetFirstThenLeavesScreen() {
        val state = AppState()
        state.openNewProgram()
        state.colorSheet = true

        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.canGoBack)
        assertFalse(state.colorSheet)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun openNewProgramTwiceKeepsOneFormAndDraftId() {
        val state = AppState()
        state.openNewProgram()
        val draftId = state.draftId
        state.name = "Ноги"

        state.openNewProgram()

        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(draftId, state.draftId)
        assertEquals("Ноги", state.name)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun finishNewProgramClosesOnlyItsOwnDraft() {
        val state = AppState()
        state.openNewProgram()
        val firstDraftId = state.draftId
        state.back()

        state.openNewProgram()
        val secondDraftId = state.draftId
        assertTrue(secondDraftId != firstDraftId)
        state.colorSheet = true

        // A stale completion does nothing, not even closing the sheet.
        state.finishNewProgram(firstDraftId)
        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.colorSheet)

        state.finishNewProgram(secondDraftId)
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertFalse(state.colorSheet)

        // On Home any completion is ignored.
        state.finishNewProgram(secondDraftId)
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun saverKeepsDraftId() {
        val state = AppState()
        state.openNewProgram()
        val draftId = state.draftId

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(draftId, restored.draftId)
        restored.finishNewProgram(draftId)
        assertEquals(AppScreen.Home, restored.screen)
    }

    @Test
    fun saverKeepsScreenDraftAndColorSheet() {
        val state = AppState()
        state.openNewProgram()
        state.name = "Ноги"
        state.color = ProgramColor.MAIN[4]
        state.colorSheet = true

        val saved = save(state)
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))

        assertEquals(AppScreen.NewProgram, restored.screen)
        assertTrue(restored.canGoBack)
        assertEquals("Ноги", restored.name)
        assertEquals(ProgramColor.MAIN[4], restored.color)
        assertTrue(restored.colorSheet)

        restored.back()
        assertEquals(AppScreen.NewProgram, restored.screen)
        assertFalse(restored.colorSheet)
        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
    }

    @Test
    fun saverKeepsHomeScreen() {
        val state = AppState()
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.Home, restored.screen)
        assertFalse(restored.canGoBack)
        assertEquals("", restored.name)
        assertEquals(ProgramColor.MAIN.first(), restored.color)
        assertFalse(restored.colorSheet)
    }

    @Test
    fun openPickerOnlyFromNewProgramAndOnce() {
        val state = AppState()
        state.openPicker()
        assertEquals(AppScreen.Home, state.screen)

        state.openNewProgram()
        state.query = "жим"
        state.section = CatalogSection.ACTIVITY
        state.group = PickerGroup.BACK
        state.openPicker()
        assertEquals(AppScreen.Picker, state.screen)
        assertEquals("", state.query)
        assertEquals(CatalogSection.EXERCISE, state.section)
        assertEquals(PickerGroup.ALL, state.group)

        // A double tap does not push the picker twice.
        state.openPicker()
        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun chooseSectionResetsGroup() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.group = PickerGroup.LEGS

        state.chooseSection(CatalogSection.ACTIVITY)

        assertEquals(CatalogSection.ACTIVITY, state.section)
        assertEquals(PickerGroup.ALL, state.group)

        state.group = PickerGroup.ABS
        state.chooseSection(CatalogSection.EXERCISE)
        assertEquals(CatalogSection.EXERCISE, state.section)
        assertEquals(PickerGroup.ALL, state.group)
    }

    @Test
    fun toggleAddsThroughSheetAndRemovesChosenAtOnce() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()

        state.toggle("missing")
        assertNull(state.sheet)
        assertTrue(state.items.isEmpty())

        state.toggle("row")
        assertEquals(ItemDraft(exerciseId = "row", kind = ItemKind.WEIGHT), state.sheet)
        assertTrue(state.sheetIsNew)
        assertTrue(state.items.isEmpty())
        state.saveSheet()
        assertEquals(listOf("row"), state.items.map { it.exerciseId })
        assertNull(state.sheet)

        state.toggle("plank")
        assertEquals(ItemKind.TIMED, state.sheet?.kind)
        state.saveSheet()
        state.toggle("yoga")
        assertEquals(ItemKind.ACTIVITY, state.sheet?.kind)
        state.saveSheet()
        state.toggle("pullup")
        assertEquals(ItemKind.REPS, state.sheet?.kind)
        state.saveSheet()
        assertEquals(listOf("row", "plank", "yoga", "pullup"), state.items.map { it.exerciseId })

        // A chosen exercise is removed at once, without a sheet.
        state.toggle("plank")
        assertEquals(listOf("row", "yoga", "pullup"), state.items.map { it.exerciseId })
        assertNull(state.sheet)

        // Adding it again opens a new sheet that is not saved yet.
        state.toggle("plank")
        assertNotNull(state.sheet)
        assertTrue(state.sheetIsNew)
        assertEquals(listOf("row", "yoga", "pullup"), state.items.map { it.exerciseId })
    }

    @Test
    fun sheetEditingRules() {
        val state = AppState()
        state.openNewProgram()

        // Unknown or not chosen ids do not open the sheet.
        state.openItem("row")
        assertNull(state.sheet)
        state.openItem("missing")
        assertNull(state.sheet)

        state.toggle("row")
        val first = state.sheet!!
        state.saveSheet()
        assertNull(state.sheet)

        // With no open sheet the change is ignored.
        val changed = first.restBy(15).withStep(5000)
        state.changeSheet(changed)
        assertNull(state.sheet)

        state.openItem("row")
        assertEquals(first, state.sheet)
        assertFalse(state.sheetIsNew)

        state.changeSheet(changed.copy(exerciseId = "squat"))
        assertEquals(first, state.sheet)

        state.changeSheet(changed)
        assertEquals(changed, state.sheet)

        state.saveSheet()
        assertEquals(listOf(changed), state.items)
        assertNull(state.sheet)

        // A second save does nothing.
        state.saveSheet()
        assertEquals(listOf(changed), state.items)
    }

    @Test
    fun saveSheetNeedsValidDraft() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle("row")
        val draft = state.sheet!!.withOwnStep("1,")
        state.changeSheet(draft)
        assertFalse(draft.canSave)

        state.saveSheet()

        assertEquals(draft, state.sheet)
        assertTrue(state.items.isEmpty())
    }

    @Test
    fun saveSheetReplacesInPlaceAndAppends() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle("row")
        state.saveSheet()
        state.toggle("squat")
        state.saveSheet()
        state.toggle("yoga")
        state.saveSheet()
        assertEquals(listOf("row", "squat", "yoga"), state.items.map { it.exerciseId })

        state.openItem("squat")
        state.changeSheet(state.sheet!!.restBy(15))
        state.saveSheet()

        assertEquals(listOf("row", "squat", "yoga"), state.items.map { it.exerciseId })
        assertEquals(105, state.items[1].restSeconds)
        assertNull(state.items[1].ownStep)
    }

    @Test
    fun removeSheetItemRemovesAndCloses() {
        val state = AppState()
        state.openNewProgram()
        state.toggle("row")
        state.saveSheet()
        state.toggle("squat")
        state.saveSheet()
        state.toggle("yoga")
        state.saveSheet()

        state.openItem("squat")
        state.removeSheetItem()
        assertNull(state.sheet)
        assertEquals(listOf("row", "yoga"), state.items.map { it.exerciseId })

        // No open sheet: nothing happens.
        state.removeSheetItem()
        assertEquals(listOf("row", "yoga"), state.items.map { it.exerciseId })
    }

    @Test
    fun backClosesSheetThenColorSheetThenScreen() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle("row")
        state.colorSheet = true

        state.back()
        assertNull(state.sheet)
        assertTrue(state.colorSheet)
        assertEquals(AppScreen.Picker, state.screen)

        state.back()
        assertFalse(state.colorSheet)
        assertEquals(AppScreen.Picker, state.screen)

        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.canGoBack)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
    }

    @Test
    fun openAndFinishClearItemsAndSheet() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle("row")
        state.saveSheet()
        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(listOf("row"), state.items.map { it.exerciseId })

        // Going home keeps the draft until the next form is opened.
        state.back()
        state.openNewProgram()
        assertTrue(state.items.isEmpty())
        assertNull(state.sheet)
        assertEquals("", state.query)
        assertEquals(CatalogSection.EXERCISE, state.section)
        assertEquals(PickerGroup.ALL, state.group)

        state.toggle("squat")
        state.saveSheet()
        state.toggle("yoga")
        val wrongDraft = state.draftId - 1
        state.finishNewProgram(wrongDraft)
        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(listOf("squat"), state.items.map { it.exerciseId })
        assertEquals("yoga", state.sheet?.exerciseId)

        state.finishNewProgram(state.draftId)
        assertEquals(AppScreen.Home, state.screen)
        assertTrue(state.items.isEmpty())
        assertNull(state.sheet)
    }

    @Test
    fun saverKeepsItemsSheetAndQuery() {
        val state = AppState()
        state.openNewProgram()
        state.name = "Ноги"
        state.openPicker()
        state.query = "жим, \"test\""
        state.group = PickerGroup.LEGS
        state.toggle("row")
        state.changeSheet(state.sheet!!.withOwnStep("1,5"))
        state.saveSheet()
        state.toggle("squat")
        state.saveSheet()
        state.openItem("row")
        state.changeSheet(state.sheet!!.withOwnStep("1,"))

        val saved = save(state)
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))

        assertEquals(AppScreen.Picker, restored.screen)
        assertEquals("Ноги", restored.name)
        assertEquals("жим, \"test\"", restored.query)
        assertEquals(CatalogSection.EXERCISE, restored.section)
        assertEquals(PickerGroup.LEGS, restored.group)
        assertEquals(listOf("row", "squat"), restored.items.map { it.exerciseId })
        assertEquals("1,5", restored.items[0].ownStep)
        assertNull(restored.items[1].ownStep)
        assertEquals(ItemDraft(exerciseId = "row", kind = ItemKind.WEIGHT, ownStep = "1,"), restored.sheet)
        assertFalse(restored.sheetIsNew)

        restored.back()
        assertNull(restored.sheet)
        assertEquals(AppScreen.Picker, restored.screen)
        assertEquals(listOf("row", "squat"), restored.items.map { it.exerciseId })
        restored.back()
        assertEquals(AppScreen.NewProgram, restored.screen)
    }

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }
}
