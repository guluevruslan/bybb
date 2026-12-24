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
        state.finishNewProgram(firstDraftId, "p1")
        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.colorSheet)
        assertNull(state.programId)

        state.finishNewProgram(secondDraftId, "p2")
        assertEquals(AppScreen.Program, state.screen)
        assertTrue(state.canGoBack)
        assertFalse(state.colorSheet)
        assertEquals("p2", state.programId)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertNull(state.programId)

        // On Home any completion is ignored.
        state.finishNewProgram(secondDraftId, "p3")
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.programId)
    }

    @Test
    fun saverKeepsDraftId() {
        val state = AppState()
        state.openNewProgram()
        val draftId = state.draftId

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(draftId, restored.draftId)
        restored.finishNewProgram(draftId, "p1")
        assertEquals(AppScreen.Program, restored.screen)
        assertEquals("p1", restored.programId)
        restored.back()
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
        state.finishNewProgram(wrongDraft, "p1")
        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(listOf("squat"), state.items.map { it.exerciseId })
        assertEquals("yoga", state.sheet?.exerciseId)
        assertNull(state.programId)

        state.finishNewProgram(state.draftId, "p1")
        assertEquals(AppScreen.Program, state.screen)
        assertEquals("p1", state.programId)
        assertTrue(state.items.isEmpty())
        assertNull(state.sheet)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.programId)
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

    @Test
    fun openProgramWorksOnlyFromHome() {
        val state = AppState()
        state.openProgram("p1")
        assertEquals(AppScreen.Program, state.screen)
        assertTrue(state.canGoBack)
        assertEquals("p1", state.programId)
        assertEquals(ProgramMenu.NONE, state.menu)

        // A second call does not push another program.
        state.openProgram("p2")
        assertEquals(AppScreen.Program, state.screen)
        assertEquals("p1", state.programId)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.programId)
        assertFalse(state.canGoBack)

        state.openNewProgram()
        state.openProgram("p1")
        assertEquals(AppScreen.NewProgram, state.screen)
        assertNull(state.programId)
    }

    @Test
    fun menuExistsOnlyOnProgramScreenAndBackClosesItFirst() {
        val state = AppState()
        state.openMenu()
        assertEquals(ProgramMenu.NONE, state.menu)
        state.askDelete()
        assertEquals(ProgramMenu.NONE, state.menu)

        state.openProgram("p1")
        state.openMenu()
        assertEquals(ProgramMenu.MAIN, state.menu)
        state.askDelete()
        assertEquals(ProgramMenu.ASK_DELETE, state.menu)
        state.back()
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(ProgramMenu.NONE, state.menu)

        state.openMenu()
        state.back()
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(ProgramMenu.NONE, state.menu)

        state.openMenu()
        state.closeMenu()
        assertEquals(ProgramMenu.NONE, state.menu)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun showCopySwitchesProgramAndClosesMenu() {
        val state = AppState()
        state.openProgram("p1")
        state.openMenu()

        state.showCopy("p1", "p2")

        assertEquals(AppScreen.Program, state.screen)
        assertEquals("p2", state.programId)
        assertEquals(ProgramMenu.NONE, state.menu)

        // On Home a copy does not switch anything.
        state.back()
        state.showCopy("p2", "p3")
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.programId)
    }

    @Test
    fun showCopyIgnoresAnotherShownProgram() {
        val state = AppState()
        state.openProgram("p1")
        state.openMenu()

        state.showCopy("p0", "p2")

        assertEquals(AppScreen.Program, state.screen)
        assertEquals("p1", state.programId)
        assertEquals(ProgramMenu.MAIN, state.menu)
    }

    @Test
    fun leaveProgramRemovesProgramAndEverythingAboveIt() {
        val state = AppState()
        state.openProgram("p1")
        state.openPicker()
        assertEquals(AppScreen.Picker, state.screen)
        assertTrue(state.pickerForProgram)
        state.openSheet(ItemDraft("row", ItemKind.WEIGHT), isNew = false)

        // Another program is not affected.
        state.leaveProgram("p2")
        assertEquals(AppScreen.Picker, state.screen)
        assertEquals("p1", state.programId)

        state.leaveProgram("p1")

        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertNull(state.programId)
        assertEquals(ProgramMenu.NONE, state.menu)
        assertNull(state.sheet)
        assertFalse(state.pickerForProgram)
    }

    @Test
    fun leaveProgramAlsoClosesMenu() {
        val state = AppState()
        state.openProgram("p1")
        state.openMenu()
        state.leaveProgram("p1")
        assertEquals(AppScreen.Home, state.screen)
        assertEquals(ProgramMenu.NONE, state.menu)

        // On Home it does nothing.
        state.leaveProgram("p1")
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun pickerWorksForBothOwners() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        assertEquals(AppScreen.Picker, state.screen)
        assertFalse(state.pickerForProgram)
        // A second call does not push twice.
        state.openPicker()
        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        state.back()
        assertEquals(AppScreen.Home, state.screen)

        state.openProgram("p1")
        assertEquals(AppScreen.Program, state.screen)
        assertFalse(state.pickerForProgram)
        state.openPicker()
        assertEquals(AppScreen.Picker, state.screen)
        assertTrue(state.pickerForProgram)
        state.openPicker()
        state.back()
        assertEquals(AppScreen.Program, state.screen)
        assertFalse(state.pickerForProgram)
    }

    @Test
    fun openSheetStoresIsNewAndTakeSheet() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle("row")
        assertTrue(state.sheetIsNew)
        val opened = state.sheet
        assertNotNull(opened)

        val taken = state.takeSheet()
        assertEquals(opened, taken)
        assertNull(state.sheet)
        assertFalse(state.sheetIsNew)

        // Not savable: the sheet stays open and nothing is taken.
        val invalid = ItemDraft("row", ItemKind.WEIGHT).withOwnStep("1,")
        state.openSheet(invalid, isNew = false)
        assertNull(state.takeSheet())
        assertEquals(invalid, state.sheet)
        assertFalse(state.sheetIsNew)

        // Save a valid draft and open it again as an existing item.
        state.openSheet(opened, isNew = true)
        state.saveSheet()
        assertEquals(listOf("row"), state.items.map { it.exerciseId })
        state.openItem("row")
        assertFalse(state.sheetIsNew)

        // A stored isNew is kept even when the item is already in the list.
        state.openSheet(opened, isNew = true)
        assertTrue(state.sheetIsNew)
    }

    @Test
    fun saverKeepsProgramIdAndMenu() {
        val state = AppState()
        state.openProgram("p1")
        state.openMenu()
        state.askDelete()

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.Program, restored.screen)
        assertEquals("p1", restored.programId)
        assertEquals(ProgramMenu.ASK_DELETE, restored.menu)

        restored.back()
        assertEquals(AppScreen.Program, restored.screen)
        assertEquals(ProgramMenu.NONE, restored.menu)
        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
        assertNull(restored.programId)
    }

    @Test
    fun saverKeepsPickerOverProgramAndProgramSheet() {
        val state = AppState()
        state.openProgram("p1")
        state.openSheet(ItemDraft("row", ItemKind.WEIGHT), isNew = false)
        val draft = assertNotNull(state.sheet)
        state.openPicker()

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.Picker, restored.screen)
        assertTrue(restored.pickerForProgram)
        assertEquals("p1", restored.programId)
        assertEquals(draft, restored.sheet)
        assertFalse(restored.sheetIsNew)

        restored.openSheet(draft.withOwnStep("1,5"), isNew = true)
        val saved = assertNotNull(AppState.Saver.restore(assertNotNull(save(restored))))
        assertTrue(saved.sheetIsNew)
        assertEquals("1,5", saved.sheet?.ownStep)

        restored.back()
        assertEquals(AppScreen.Picker, restored.screen)
        restored.back()
        assertEquals(AppScreen.Program, restored.screen)
        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
    }

    @Test
    fun openEditProgramOnlyFromProgramWithoutMenuOrSheet() {
        val state = AppState()
        val draft = listOf(ItemDraft("row", ItemKind.WEIGHT))
        state.openEditProgram("Push", ProgramColor.MAIN[2], draft)
        assertEquals(AppScreen.Home, state.screen)

        state.openNewProgram()
        state.openEditProgram("Push", ProgramColor.MAIN[2], draft)
        assertEquals(AppScreen.NewProgram, state.screen)

        state.back()
        state.openProgram("p1")
        state.openMenu()
        val draftIdBefore = state.draftId
        state.openEditProgram("Push", ProgramColor.MAIN[2], draft)
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(draftIdBefore, state.draftId)
        state.closeMenu()

        state.openSheet(ItemDraft("row", ItemKind.WEIGHT), isNew = false)
        state.openEditProgram("Push", ProgramColor.MAIN[2], draft)
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(draftIdBefore, state.draftId)
        state.back()
        assertNull(state.sheet)

        state.colorSheet = true
        state.openEditProgram("Push", ProgramColor.MAIN[2], draft)
        assertEquals(AppScreen.EditProgram, state.screen)
        assertTrue(state.draftId != draftIdBefore)
        assertEquals("Push", state.name)
        assertEquals(ProgramColor.MAIN[2], state.color)
        assertEquals(draft, state.items)
        assertFalse(state.colorSheet)
        assertEquals("p1", state.programId)
    }

    @Test
    fun editDraftMovesAndRemovesItems() {
        val state = AppState()
        state.openProgram("p1")
        state.openEditProgram(
            "Push",
            ProgramColor.MAIN[1],
            listOf(
                ItemDraft("row", ItemKind.WEIGHT),
                ItemDraft("squat", ItemKind.WEIGHT),
                ItemDraft("plank", ItemKind.TIMED),
            ),
        )

        state.moveItem(0, 2)
        assertEquals(listOf("squat", "plank", "row"), state.items.map { it.exerciseId })

        state.moveItem(1, 1)
        assertEquals(listOf("squat", "plank", "row"), state.items.map { it.exerciseId })

        state.removeItem("plank")
        assertEquals(listOf("squat", "row"), state.items.map { it.exerciseId })
        state.removeItem("missing")
        assertEquals(listOf("squat", "row"), state.items.map { it.exerciseId })
    }

    @Test
    fun finishEditProgramClosesOnlyItsOwnDraft() {
        val state = AppState()
        state.openProgram("p1")
        state.openEditProgram("Push", ProgramColor.MAIN[1], listOf(ItemDraft("row", ItemKind.WEIGHT)))
        val firstDraftId = state.draftId
        state.back()
        assertEquals(AppScreen.Program, state.screen)

        state.openEditProgram("Push", ProgramColor.MAIN[1], listOf(ItemDraft("row", ItemKind.WEIGHT)))
        val secondDraftId = state.draftId
        assertTrue(secondDraftId != firstDraftId)
        state.colorSheet = true

        state.finishEditProgram(firstDraftId)
        assertEquals(AppScreen.EditProgram, state.screen)
        assertTrue(state.colorSheet)

        state.finishEditProgram(secondDraftId)
        assertEquals(AppScreen.Program, state.screen)
        assertFalse(state.colorSheet)
        assertEquals("p1", state.programId)
        assertTrue(state.items.isEmpty())

        // On Program any completion is ignored.
        state.finishEditProgram(secondDraftId)
        assertEquals(AppScreen.Program, state.screen)
        assertEquals("p1", state.programId)
    }

    @Test
    fun backFromEditProgramReturnsToProgramAndDropsDraft() {
        val state = AppState()
        state.openProgram("p1")
        state.openEditProgram(
            "Push",
            ProgramColor.MAIN[2],
            listOf(ItemDraft("row", ItemKind.WEIGHT), ItemDraft("squat", ItemKind.WEIGHT)),
        )
        state.name = "Changed"

        state.colorSheet = true
        state.back()
        assertEquals(AppScreen.EditProgram, state.screen)
        assertFalse(state.colorSheet)
        assertEquals("Changed", state.name)

        state.back()
        assertEquals(AppScreen.Program, state.screen)
        assertEquals("p1", state.programId)
        assertTrue(state.items.isEmpty())
        assertEquals("", state.name)
        assertNull(state.sheet)
        assertFalse(state.colorSheet)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.programId)
    }

    @Test
    fun pickerFromEditProgramWorksOnDraftAndEditsProgramDirectlyOnlyNextToProgram() {
        val state = AppState()
        state.openProgram("p1")
        assertEquals(AppScreen.Program, state.screen)
        assertTrue(state.editsProgramDirectly)
        assertFalse(state.pickerForProgram)

        state.openEditProgram("Push", ProgramColor.MAIN[1], listOf(ItemDraft("row", ItemKind.WEIGHT)))
        assertEquals(AppScreen.EditProgram, state.screen)
        assertFalse(state.editsProgramDirectly)
        assertFalse(state.pickerForProgram)

        state.openPicker()
        assertEquals(AppScreen.Picker, state.screen)
        assertFalse(state.pickerForProgram)
        assertFalse(state.editsProgramDirectly)

        state.toggle("squat")
        assertEquals("squat", state.sheet?.exerciseId)
        state.saveSheet()
        assertEquals(listOf("row", "squat"), state.items.map { it.exerciseId })
        state.toggle("row")
        assertEquals(listOf("squat"), state.items.map { it.exerciseId })

        state.back()
        assertEquals(AppScreen.EditProgram, state.screen)
        assertEquals(listOf("squat"), state.items.map { it.exerciseId })
        state.back()
        assertEquals(AppScreen.Program, state.screen)
        assertTrue(state.editsProgramDirectly)
        assertEquals("p1", state.programId)

        state.openPicker()
        assertTrue(state.pickerForProgram)
        assertTrue(state.editsProgramDirectly)

        // A new program picker is not for a program.
        state.back()
        state.back()
        state.openNewProgram()
        state.openPicker()
        assertFalse(state.pickerForProgram)
        assertFalse(state.editsProgramDirectly)
    }

    @Test
    fun leaveProgramClosesEditProgramAndPickerAboveIt() {
        val state = AppState()
        state.openProgram("p1")
        state.openEditProgram("Push", ProgramColor.MAIN[1], listOf(ItemDraft("row", ItemKind.WEIGHT)))
        state.openPicker()
        state.toggle("squat")
        assertEquals(AppScreen.Picker, state.screen)

        state.leaveProgram("p1")

        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertNull(state.programId)
        assertNull(state.sheet)
        assertTrue(state.items.isEmpty())
        assertFalse(state.pickerForProgram)
        assertFalse(state.editsProgramDirectly)
    }

    @Test
    fun saverKeepsEditProgramDraft() {
        val state = AppState()
        state.openProgram("p1")
        state.openEditProgram(
            "Ноги",
            ProgramColor.MAIN[2],
            listOf(ItemDraft("row", ItemKind.WEIGHT), ItemDraft("plank", ItemKind.TIMED)),
        )
        val draftId = state.draftId
        state.colorSheet = true

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.EditProgram, restored.screen)
        assertEquals("p1", restored.programId)
        assertEquals(draftId, restored.draftId)
        assertEquals("Ноги", restored.name)
        assertEquals(ProgramColor.MAIN[2], restored.color)
        assertTrue(restored.colorSheet)
        assertEquals(listOf("row", "plank"), restored.items.map { it.exerciseId })
        assertFalse(restored.pickerForProgram)
        assertFalse(restored.editsProgramDirectly)

        restored.colorSheet = false
        restored.back()
        assertEquals(AppScreen.Program, restored.screen)
        assertEquals("p1", restored.programId)
    }

    @Test
    fun saverKeepsPickerAndSheetOverEditProgram() {
        val state = AppState()
        state.openProgram("p1")
        state.openEditProgram("Ноги", ProgramColor.MAIN[2], listOf(ItemDraft("row", ItemKind.WEIGHT)))
        state.openPicker()
        state.toggle("squat")
        state.changeSheet(state.sheet!!.withOwnStep("1,5"))

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.Picker, restored.screen)
        assertEquals("p1", restored.programId)
        assertEquals("Ноги", restored.name)
        assertEquals(listOf("row"), restored.items.map { it.exerciseId })
        assertEquals("squat", restored.sheet?.exerciseId)
        assertEquals("1,5", restored.sheet?.ownStep)
        assertFalse(restored.pickerForProgram)
        assertFalse(restored.editsProgramDirectly)

        restored.back()
        assertNull(restored.sheet)
        assertEquals(AppScreen.Picker, restored.screen)
        restored.back()
        assertEquals(AppScreen.EditProgram, restored.screen)
        restored.back()
        assertEquals(AppScreen.Program, restored.screen)
    }

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }
}
