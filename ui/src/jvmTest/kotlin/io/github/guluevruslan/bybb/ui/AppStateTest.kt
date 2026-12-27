package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.ExerciseLibrary
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.core.settings.AppSettings
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.item.toDraftOrUnknown
import io.github.guluevruslan.bybb.ui.item.withDrafts
import io.github.guluevruslan.bybb.ui.log.LogField
import io.github.guluevruslan.bybb.ui.own.OwnDraft
import io.github.guluevruslan.bybb.ui.picker.PickerGroup
import io.github.guluevruslan.bybb.ui.schedule.ReminderChoice
import io.github.guluevruslan.bybb.ui.schedule.ScheduleDraft
import io.github.guluevruslan.bybb.ui.schedule.ScheduleMode
import io.github.guluevruslan.bybb.ui.schedule.ScheduleSheet
import io.github.guluevruslan.bybb.ui.schedule.ScheduleSheetState
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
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
        state.program.name = "Old"
        state.program.color = ProgramColor.MAIN[2]
        state.colorSheet = true

        state.openNewProgram()

        assertEquals(AppScreen.NewProgram, state.screen)
        assertTrue(state.canGoBack)
        assertEquals("", state.program.name)
        assertEquals(ProgramColor.MAIN.first(), state.program.color)
        assertFalse(state.colorSheet)
    }

    @Test
    fun everyOpenStartsWithAnEmptyDraft() {
        val state = AppState()
        state.openNewProgram()
        state.program.name = "Legs"
        state.program.color = ProgramColor.MAIN[3]
        state.back()
        assertEquals(AppScreen.Home, state.screen)

        state.openNewProgram()

        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals("", state.program.name)
        assertEquals(ProgramColor.MAIN.first(), state.program.color)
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
        val draftId = state.program.id
        state.program.name = "Ноги"

        state.openNewProgram()

        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(draftId, state.program.id)
        assertEquals("Ноги", state.program.name)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun finishNewProgramClosesOnlyItsOwnDraft() {
        val state = AppState()
        state.openNewProgram()
        val firstDraftId = state.program.id
        state.back()

        state.openNewProgram()
        val secondDraftId = state.program.id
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
        val draftId = state.program.id

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(draftId, restored.program.id)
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
        state.program.name = "Ноги"
        state.program.color = ProgramColor.MAIN[4]
        state.colorSheet = true

        val saved = save(state)
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))

        assertEquals(AppScreen.NewProgram, restored.screen)
        assertTrue(restored.canGoBack)
        assertEquals("Ноги", restored.program.name)
        assertEquals(ProgramColor.MAIN[4], restored.program.color)
        assertTrue(restored.colorSheet)

        restored.back()
        assertEquals(AppScreen.NewProgram, restored.screen)
        assertFalse(restored.colorSheet)
        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
    }

    @Test
    fun saverKeepsFigureAndOpenPictureSheet() {
        val state = AppState()
        state.openNewProgram()
        state.program.name = "Ноги"
        state.program.figure = "curl"
        state.program.pictureOpen = true

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.NewProgram, restored.screen)
        assertEquals("curl", restored.program.figure)
        assertTrue(restored.program.pictureOpen)

        restored.back()
        assertEquals(AppScreen.NewProgram, restored.screen)
        assertFalse(restored.program.pictureOpen)
        assertEquals("curl", restored.program.figure)

        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
        assertNull(restored.program.figure)
        assertFalse(restored.program.pictureOpen)
    }

    @Test
    fun figureChoiceBelongsToTheDraftAndUnknownKeyIsKept() {
        val state = AppState()
        state.openNewProgram()
        state.program.figure = "curl"
        state.back()
        state.openNewProgram()
        assertNull(state.program.figure)

        state.back()
        state.openProgram("p1")
        state.openEditProgram(
            name = "Ноги",
            color = ProgramColor.MAIN.first(),
            items = emptyList(),
            figure = "future_move",
        )
        assertEquals(AppScreen.EditProgram, state.screen)
        assertEquals("future_move", state.program.figure)
        assertFalse(state.program.pictureOpen)
        state.program.pictureOpen = true
        state.back()
        assertEquals(AppScreen.EditProgram, state.screen)
        assertFalse(state.program.pictureOpen)
        assertEquals("future_move", state.program.figure)
        state.back()
        assertEquals(AppScreen.Program, state.screen)
        assertNull(state.program.figure)
    }

    @Test
    fun saverKeepsHomeScreen() {
        val state = AppState()
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.Home, restored.screen)
        assertFalse(restored.canGoBack)
        assertEquals("", restored.program.name)
        assertEquals(ProgramColor.MAIN.first(), restored.program.color)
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

        state.toggle(entry("row"))
        assertEquals(ItemDraft(exerciseId = "row", kind = ItemKind.WEIGHT), state.itemSheet.draft)
        assertTrue(state.itemSheet.isNew)
        assertTrue(state.program.items.isEmpty())
        state.saveSheet()
        assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
        assertNull(state.itemSheet.draft)

        state.toggle(entry("plank"))
        assertEquals(ItemKind.TIMED, state.itemSheet.draft?.kind)
        state.saveSheet()
        state.toggle(entry("yoga"))
        assertEquals(ItemKind.ACTIVITY, state.itemSheet.draft?.kind)
        state.saveSheet()
        state.toggle(entry("pullup"))
        assertEquals(ItemKind.REPS, state.itemSheet.draft?.kind)
        state.saveSheet()
        assertEquals(listOf("row", "plank", "yoga", "pullup"), state.program.items.map { it.exerciseId })

        // A chosen exercise is removed at once, without a sheet.
        state.toggle(entry("plank"))
        assertEquals(listOf("row", "yoga", "pullup"), state.program.items.map { it.exerciseId })
        assertNull(state.itemSheet.draft)

        // Adding it again opens a new sheet that is not saved yet.
        state.toggle(entry("plank"))
        assertNotNull(state.itemSheet.draft)
        assertTrue(state.itemSheet.isNew)
        assertEquals(listOf("row", "yoga", "pullup"), state.program.items.map { it.exerciseId })
    }

    @Test
    fun sheetEditingRules() {
        val state = AppState()
        state.openNewProgram()

        // Unknown or not chosen ids do not open the sheet.
        state.openItem("row")
        assertNull(state.itemSheet.draft)
        state.openItem("missing")
        assertNull(state.itemSheet.draft)

        state.toggle(entry("row"))
        val first = state.itemSheet.draft!!
        state.saveSheet()
        assertNull(state.itemSheet.draft)

        // With no open sheet the change is ignored.
        val changed = first.restBy(10).withStep(5000)
        state.itemSheet.change(changed)
        assertNull(state.itemSheet.draft)

        state.openItem("row")
        assertEquals(first, state.itemSheet.draft)
        assertFalse(state.itemSheet.isNew)

        state.itemSheet.change(changed.copy(exerciseId = "squat"))
        assertEquals(first, state.itemSheet.draft)

        state.itemSheet.change(changed)
        assertEquals(changed, state.itemSheet.draft)

        state.saveSheet()
        assertEquals(listOf(changed), state.program.items)
        assertNull(state.itemSheet.draft)

        // A second save does nothing.
        state.saveSheet()
        assertEquals(listOf(changed), state.program.items)
    }

    @Test
    fun saveSheetNeedsValidDraft() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle(entry("row"))
        val draft = state.itemSheet.draft!!.withOwnStep("1,")
        state.itemSheet.change(draft)
        assertFalse(draft.canSave)

        state.saveSheet()

        assertEquals(draft, state.itemSheet.draft)
        assertTrue(state.program.items.isEmpty())
    }

    @Test
    fun saveSheetReplacesInPlaceAndAppends() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle(entry("row"))
        state.saveSheet()
        state.toggle(entry("squat"))
        state.saveSheet()
        state.toggle(entry("yoga"))
        state.saveSheet()
        assertEquals(listOf("row", "squat", "yoga"), state.program.items.map { it.exerciseId })

        state.openItem("squat")
        state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
        state.saveSheet()

        assertEquals(listOf("row", "squat", "yoga"), state.program.items.map { it.exerciseId })
        assertEquals(100, state.program.items[1].restSeconds)
        assertNull(state.program.items[1].ownStep)
    }

    @Test
    fun removeSheetItemRemovesAndCloses() {
        val state = AppState()
        state.openNewProgram()
        state.toggle(entry("row"))
        state.saveSheet()
        state.toggle(entry("squat"))
        state.saveSheet()
        state.toggle(entry("yoga"))
        state.saveSheet()

        state.openItem("squat")
        state.removeSheetItem()
        assertNull(state.itemSheet.draft)
        assertEquals(listOf("row", "yoga"), state.program.items.map { it.exerciseId })

        // No open sheet: nothing happens.
        state.removeSheetItem()
        assertEquals(listOf("row", "yoga"), state.program.items.map { it.exerciseId })
    }

    @Test
    fun backClosesSheetThenColorSheetThenScreen() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle(entry("row"))
        state.colorSheet = true

        state.back()
        assertNull(state.itemSheet.draft)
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
        state.toggle(entry("row"))
        state.saveSheet()
        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(listOf("row"), state.program.items.map { it.exerciseId })

        // Going home keeps the draft until the next form is opened.
        state.back()
        state.openNewProgram()
        assertTrue(state.program.items.isEmpty())
        assertNull(state.itemSheet.draft)
        assertEquals("", state.query)
        assertEquals(CatalogSection.EXERCISE, state.section)
        assertEquals(PickerGroup.ALL, state.group)

        state.toggle(entry("squat"))
        state.saveSheet()
        state.toggle(entry("yoga"))
        val wrongDraft = state.program.id - 1
        state.finishNewProgram(wrongDraft, "p1")
        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(listOf("squat"), state.program.items.map { it.exerciseId })
        assertEquals("yoga", state.itemSheet.draft?.exerciseId)
        assertNull(state.programId)

        state.finishNewProgram(state.program.id, "p1")
        assertEquals(AppScreen.Program, state.screen)
        assertEquals("p1", state.programId)
        assertTrue(state.program.items.isEmpty())
        assertNull(state.itemSheet.draft)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.programId)
    }

    @Test
    fun saverKeepsItemsSheetAndQuery() {
        val state = AppState()
        state.openNewProgram()
        state.program.name = "Ноги"
        state.openPicker()
        state.query = "жим, \"test\""
        state.group = PickerGroup.LEGS
        state.toggle(entry("row"))
        state.itemSheet.change(state.itemSheet.draft!!.withOwnStep("1,5"))
        state.saveSheet()
        state.toggle(entry("squat"))
        state.saveSheet()
        state.openItem("row")
        state.itemSheet.change(state.itemSheet.draft!!.withOwnStep("1,"))

        val saved = save(state)
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(saved)))

        assertEquals(AppScreen.Picker, restored.screen)
        assertEquals("Ноги", restored.program.name)
        assertEquals("жим, \"test\"", restored.query)
        assertEquals(CatalogSection.EXERCISE, restored.section)
        assertEquals(PickerGroup.LEGS, restored.group)
        assertEquals(listOf("row", "squat"), restored.program.items.map { it.exerciseId })
        assertEquals("1,5", restored.program.items[0].ownStep)
        assertNull(restored.program.items[1].ownStep)
        assertEquals(ItemDraft(exerciseId = "row", kind = ItemKind.WEIGHT, ownStep = "1,"), restored.itemSheet.draft)
        assertFalse(restored.itemSheet.isNew)

        restored.back()
        assertNull(restored.itemSheet.draft)
        assertEquals(AppScreen.Picker, restored.screen)
        assertEquals(listOf("row", "squat"), restored.program.items.map { it.exerciseId })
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
        state.openProgramMenu()
        assertEquals(ProgramMenu.NONE, state.menu)
        state.askDelete()
        assertEquals(ProgramMenu.NONE, state.menu)

        state.openProgram("p1")
        state.openProgramMenu()
        assertEquals(ProgramMenu.MAIN, state.menu)
        state.askDelete()
        assertEquals(ProgramMenu.ASK_DELETE, state.menu)
        state.back()
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(ProgramMenu.NONE, state.menu)

        state.openProgramMenu()
        state.back()
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(ProgramMenu.NONE, state.menu)

        state.openProgramMenu()
        state.closeMenu()
        assertEquals(ProgramMenu.NONE, state.menu)
        state.back()
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun showCopySwitchesProgramAndClosesMenu() {
        val state = AppState()
        state.openProgram("p1")
        state.openProgramMenu()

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
        state.openProgramMenu()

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
        state.itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = false)

        // Another program is not affected.
        state.leaveProgram("p2")
        assertEquals(AppScreen.Picker, state.screen)
        assertEquals("p1", state.programId)

        state.leaveProgram("p1")

        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertNull(state.programId)
        assertEquals(ProgramMenu.NONE, state.menu)
        assertNull(state.itemSheet.draft)
        assertFalse(state.pickerForProgram)
    }

    @Test
    fun leaveProgramAlsoClosesMenu() {
        val state = AppState()
        state.openProgram("p1")
        state.openProgramMenu()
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
        state.toggle(entry("row"))
        assertTrue(state.itemSheet.isNew)
        val opened = state.itemSheet.draft
        assertNotNull(opened)

        val taken = state.itemSheet.take()
        assertEquals(opened, taken)
        assertNull(state.itemSheet.draft)
        assertFalse(state.itemSheet.isNew)

        // Not savable: the sheet stays open and nothing is taken.
        val invalid = ItemDraft("row", ItemKind.WEIGHT).withOwnStep("1,")
        state.itemSheet.open(invalid, isNew = false)
        assertNull(state.itemSheet.take())
        assertEquals(invalid, state.itemSheet.draft)
        assertFalse(state.itemSheet.isNew)

        // Save a valid draft and open it again as an existing item.
        state.itemSheet.open(opened, isNew = true)
        state.saveSheet()
        assertEquals(listOf("row"), state.program.items.map { it.exerciseId })
        state.openItem("row")
        assertFalse(state.itemSheet.isNew)

        // A stored isNew is kept even when the item is already in the list.
        state.itemSheet.open(opened, isNew = true)
        assertTrue(state.itemSheet.isNew)
    }

    @Test
    fun saverKeepsProgramIdAndMenu() {
        val state = AppState()
        state.openProgram("p1")
        state.openProgramMenu()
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
        state.itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = false)
        val draft = assertNotNull(state.itemSheet.draft)
        state.openPicker()

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.Picker, restored.screen)
        assertTrue(restored.pickerForProgram)
        assertEquals("p1", restored.programId)
        assertEquals(draft, restored.itemSheet.draft)
        assertFalse(restored.itemSheet.isNew)

        restored.itemSheet.open(draft.withOwnStep("1,5"), isNew = true)
        val saved = assertNotNull(AppState.Saver.restore(assertNotNull(save(restored))))
        assertTrue(saved.itemSheet.isNew)
        assertEquals("1,5", saved.itemSheet.draft?.ownStep)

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
        state.openProgramMenu()
        val draftIdBefore = state.program.id
        state.openEditProgram("Push", ProgramColor.MAIN[2], draft)
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(draftIdBefore, state.program.id)
        state.closeMenu()

        state.itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = false)
        state.openEditProgram("Push", ProgramColor.MAIN[2], draft)
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(draftIdBefore, state.program.id)
        state.back()
        assertNull(state.itemSheet.draft)

        state.colorSheet = true
        state.openEditProgram("Push", ProgramColor.MAIN[2], draft)
        assertEquals(AppScreen.EditProgram, state.screen)
        assertTrue(state.program.id != draftIdBefore)
        assertEquals("Push", state.program.name)
        assertEquals(ProgramColor.MAIN[2], state.program.color)
        assertEquals(draft, state.program.items)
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

        state.program.moveItem(0, 2)
        assertEquals(listOf("squat", "plank", "row"), state.program.items.map { it.exerciseId })

        state.program.moveItem(1, 1)
        assertEquals(listOf("squat", "plank", "row"), state.program.items.map { it.exerciseId })

        state.program.removeItem("plank")
        assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })
        state.program.removeItem("missing")
        assertEquals(listOf("squat", "row"), state.program.items.map { it.exerciseId })
    }

    @Test
    fun finishEditProgramClosesOnlyItsOwnDraft() {
        val state = AppState()
        state.openProgram("p1")
        state.openEditProgram("Push", ProgramColor.MAIN[1], listOf(ItemDraft("row", ItemKind.WEIGHT)))
        val firstDraftId = state.program.id
        state.back()
        assertEquals(AppScreen.Program, state.screen)

        state.openEditProgram("Push", ProgramColor.MAIN[1], listOf(ItemDraft("row", ItemKind.WEIGHT)))
        val secondDraftId = state.program.id
        assertTrue(secondDraftId != firstDraftId)
        state.colorSheet = true

        state.finishEditProgram(firstDraftId)
        assertEquals(AppScreen.EditProgram, state.screen)
        assertTrue(state.colorSheet)

        state.finishEditProgram(secondDraftId)
        assertEquals(AppScreen.Program, state.screen)
        assertFalse(state.colorSheet)
        assertEquals("p1", state.programId)
        assertTrue(state.program.items.isEmpty())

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
        state.program.name = "Changed"

        state.colorSheet = true
        state.back()
        assertEquals(AppScreen.EditProgram, state.screen)
        assertFalse(state.colorSheet)
        assertEquals("Changed", state.program.name)

        state.back()
        assertEquals(AppScreen.Program, state.screen)
        assertEquals("p1", state.programId)
        assertTrue(state.program.items.isEmpty())
        assertEquals("", state.program.name)
        assertNull(state.itemSheet.draft)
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

        state.toggle(entry("squat"))
        assertEquals("squat", state.itemSheet.draft?.exerciseId)
        state.saveSheet()
        assertEquals(listOf("row", "squat"), state.program.items.map { it.exerciseId })
        state.toggle(entry("row"))
        assertEquals(listOf("squat"), state.program.items.map { it.exerciseId })

        state.back()
        assertEquals(AppScreen.EditProgram, state.screen)
        assertEquals(listOf("squat"), state.program.items.map { it.exerciseId })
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
        state.toggle(entry("squat"))
        assertEquals(AppScreen.Picker, state.screen)

        state.leaveProgram("p1")

        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertNull(state.programId)
        assertNull(state.itemSheet.draft)
        assertTrue(state.program.items.isEmpty())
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
        val draftId = state.program.id
        state.colorSheet = true

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.EditProgram, restored.screen)
        assertEquals("p1", restored.programId)
        assertEquals(draftId, restored.program.id)
        assertEquals("Ноги", restored.program.name)
        assertEquals(ProgramColor.MAIN[2], restored.program.color)
        assertTrue(restored.colorSheet)
        assertEquals(listOf("row", "plank"), restored.program.items.map { it.exerciseId })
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
        state.toggle(entry("squat"))
        state.itemSheet.change(state.itemSheet.draft!!.withOwnStep("1,5"))

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.Picker, restored.screen)
        assertEquals("p1", restored.programId)
        assertEquals("Ноги", restored.program.name)
        assertEquals(listOf("row"), restored.program.items.map { it.exerciseId })
        assertEquals("squat", restored.itemSheet.draft?.exerciseId)
        assertEquals("1,5", restored.itemSheet.draft?.ownStep)
        assertFalse(restored.pickerForProgram)
        assertFalse(restored.editsProgramDirectly)

        restored.back()
        assertNull(restored.itemSheet.draft)
        assertEquals(AppScreen.Picker, restored.screen)
        restored.back()
        assertEquals(AppScreen.EditProgram, restored.screen)
        restored.back()
        assertEquals(AppScreen.Program, restored.screen)
    }

    @Test
    fun saverKeepsScheduleDraftsAndSheet() {
        val state = AppState()
        val formDraft = ScheduleDraft(
            mode = ScheduleMode.MONTH,
            dates = setOf(1, 15, 31),
            timed = false,
            reminder = ReminderChoice.AT,
            ownTime = 420,
        )
        val editDraft = ScheduleDraft(
            mode = ScheduleMode.WEEK,
            days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            everyDays = 5,
            dates = setOf(3, 17),
            timed = true,
            minutes = 600,
            perDay = true,
            dayMinutes = mapOf(DayOfWeek.MONDAY to 540, DayOfWeek.FRIDAY to 720),
            reminder = ReminderChoice.AT,
            ownLead = 45,
            ownTime = 450,
        )
        state.openProgram("p1")
        state.openSchedule(editDraft)
        state.program.schedule = formDraft
        state.scheduleEdit.sheet = ScheduleSheetState.time(DayOfWeek.WEDNESDAY)

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.Schedule, restored.screen)
        assertTrue(restored.scheduleForProgram)
        assertEquals("p1", restored.programId)
        assertEquals(formDraft, restored.program.schedule)
        assertEquals(editDraft, restored.scheduleEdit.draft)
        assertEquals(ScheduleSheetState.time(DayOfWeek.WEDNESDAY), restored.scheduleEdit.sheet)

        restored.scheduleEdit.sheet = ScheduleSheetState.None
        restored.finishSchedule(restored.scheduleEdit.id)
        assertEquals(AppScreen.Program, restored.screen)
    }

    @Test
    fun backFromScheduleClosesSheetsThenReturnsWithoutSaving() {
        val state = AppState()
        state.openNewProgram()
        val formDraft = ScheduleDraft(
            mode = ScheduleMode.EVERY,
            everyDays = 2,
            timed = true,
            minutes = 480,
        )
        state.openSchedule(formDraft)
        state.saveSchedule()
        assertEquals(formDraft, state.program.schedule)
        assertEquals(AppScreen.NewProgram, state.screen)

        state.openSchedule(ScheduleDraft(mode = ScheduleMode.WEEK, days = setOf(DayOfWeek.TUESDAY)))
        state.scheduleEdit.draft = state.scheduleEdit.draft.withReminder(ReminderChoice.AT)
        state.scheduleEdit.sheet = ScheduleSheetState(ScheduleSheet.AT)

        state.back()
        assertEquals(AppScreen.Schedule, state.screen)
        assertEquals(ScheduleSheet.NONE, state.scheduleEdit.sheet.sheet)

        state.scheduleEdit.sheet = ScheduleSheetState.time(DayOfWeek.MONDAY)
        state.back()
        assertEquals(AppScreen.Schedule, state.screen)
        assertEquals(ScheduleSheet.NONE, state.scheduleEdit.sheet.sheet)

        state.scheduleEdit.sheet = ScheduleSheetState(ScheduleSheet.LEAD)
        state.back()
        assertEquals(AppScreen.Schedule, state.screen)
        assertEquals(ScheduleSheet.NONE, state.scheduleEdit.sheet.sheet)

        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(formDraft, state.program.schedule)
        assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
        assertEquals(ScheduleSheet.NONE, state.scheduleEdit.sheet.sheet)
    }

    @Test
    fun openScheduleOnlyFromNewProgramOrCleanProgram() {
        val draft = ScheduleDraft(mode = ScheduleMode.EVERY, everyDays = 2)
        val state = AppState()
        state.openSchedule(draft)
        assertEquals(AppScreen.Home, state.screen)

        state.openProgram("p1")
        state.openProgramMenu()
        state.openSchedule(draft)
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(0, state.scheduleEdit.id)
        state.closeMenu()

        state.itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = false)
        state.openSchedule(draft)
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(0, state.scheduleEdit.id)
        state.back()
        assertNull(state.itemSheet.draft)

        val draftIdBefore = state.program.id
        state.openSchedule(draft)
        assertEquals(AppScreen.Schedule, state.screen)
        assertTrue(state.scheduleForProgram)
        assertEquals(draft, state.scheduleEdit.draft)
        assertEquals(1, state.scheduleEdit.id)
        assertEquals(draftIdBefore, state.program.id)

        // A second call does not push another screen.
        state.openSchedule(ScheduleDraft())
        assertEquals(AppScreen.Schedule, state.screen)
        assertEquals(draft, state.scheduleEdit.draft)
        state.back()
        assertEquals(AppScreen.Program, state.screen)

        // EditProgram does not open the schedule.
        state.openEditProgram("Push", ProgramColor.MAIN[1], emptyList())
        state.openSchedule(draft)
        assertEquals(AppScreen.EditProgram, state.screen)
        state.back()

        // Picker does not open the schedule.
        state.openPicker()
        state.openSchedule(draft)
        assertEquals(AppScreen.Picker, state.screen)
        state.back()
        state.back()
        assertEquals(AppScreen.Home, state.screen)

        // The form opens the schedule without changing draftId.
        state.openNewProgram()
        val formDraftId = state.program.id
        val formDraft = ScheduleDraft(mode = ScheduleMode.EVERY, everyDays = 4)
        state.openSchedule(formDraft)
        assertEquals(AppScreen.Schedule, state.screen)
        assertFalse(state.scheduleForProgram)
        assertEquals(formDraftId, state.program.id)
        assertEquals(formDraft, state.scheduleEdit.draft)
        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        assertFalse(state.scheduleForProgram)
    }

    @Test
    fun saveScheduleForFormOnlyWithValidDraft() {
        val state = AppState()
        state.openNewProgram()
        state.openSchedule(ScheduleDraft(mode = ScheduleMode.WEEK))
        state.saveSchedule()
        assertEquals(AppScreen.Schedule, state.screen)
        assertEquals(ScheduleDraft(), state.program.schedule)

        val valid = ScheduleDraft(mode = ScheduleMode.EVERY, everyDays = 3, timed = true, minutes = 600)
        state.scheduleEdit.draft = valid
        state.saveSchedule()
        assertEquals(AppScreen.NewProgram, state.screen)
        assertEquals(valid, state.program.schedule)

        // On the program schedule saveSchedule does nothing.
        state.back()
        state.openProgram("p1")
        state.openSchedule(ScheduleDraft(mode = ScheduleMode.EVERY, everyDays = 2))
        val programDraft = state.scheduleEdit.draft
        state.saveSchedule()
        assertEquals(AppScreen.Schedule, state.screen)
        assertEquals(programDraft, state.scheduleEdit.draft)
        assertEquals(valid, state.program.schedule)
    }

    @Test
    fun finishScheduleClosesOnlyItsOwnOpening() {
        val state = AppState()
        state.openProgram("p1")
        state.openSchedule(ScheduleDraft(mode = ScheduleMode.EVERY))
        val first = state.scheduleEdit.id
        state.back()
        assertEquals(AppScreen.Program, state.screen)

        state.openSchedule(ScheduleDraft(mode = ScheduleMode.EVERY))
        val second = state.scheduleEdit.id
        assertTrue(second != first)
        state.scheduleEdit.sheet = ScheduleSheetState(ScheduleSheet.LEAD)
        state.finishSchedule(first)
        assertEquals(AppScreen.Schedule, state.screen)
        assertEquals(ScheduleSheet.LEAD, state.scheduleEdit.sheet.sheet)

        state.finishSchedule(second)
        assertEquals(AppScreen.Program, state.screen)
        assertEquals(ScheduleSheet.NONE, state.scheduleEdit.sheet.sheet)
        assertEquals(ScheduleDraft(), state.scheduleEdit.draft)

        // On Program any completion is ignored.
        state.finishSchedule(second)
        assertEquals(AppScreen.Program, state.screen)

        // On the form schedule any completion is ignored.
        state.back()
        state.openNewProgram()
        state.openSchedule(ScheduleDraft())
        state.finishSchedule(state.scheduleEdit.id)
        assertEquals(AppScreen.Schedule, state.screen)
    }

    @Test
    fun openNewProgramResetsSchedule() {
        val state = AppState()
        state.openNewProgram()
        state.openSchedule(ScheduleDraft(mode = ScheduleMode.EVERY, everyDays = 3))
        state.saveSchedule()
        state.scheduleEdit.sheet = ScheduleSheetState(ScheduleSheet.AT)
        assertEquals(ScheduleMode.EVERY, state.program.schedule.mode)
        state.back()

        state.openNewProgram()

        assertEquals(ScheduleDraft(), state.program.schedule)
        assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
        assertEquals(ScheduleSheet.NONE, state.scheduleEdit.sheet.sheet)
    }

    @Test
    fun leavingProgramOrFinishingFormClearsScheduleState() {
        val state = AppState()
        state.openProgram("p1")
        state.openSchedule(ScheduleDraft(mode = ScheduleMode.EVERY, everyDays = 2))
        state.program.schedule = ScheduleDraft(mode = ScheduleMode.EVERY, everyDays = 5)

        state.leaveProgram("p1")

        assertEquals(AppScreen.Home, state.screen)
        assertEquals(ScheduleDraft(), state.program.schedule)
        assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
        assertEquals(ScheduleSheet.NONE, state.scheduleEdit.sheet.sheet)

        state.openNewProgram()
        state.openSchedule(ScheduleDraft(mode = ScheduleMode.EVERY, everyDays = 3))
        state.saveSchedule()
        assertEquals(ScheduleMode.EVERY, state.program.schedule.mode)
        state.scheduleEdit.sheet = ScheduleSheetState(ScheduleSheet.AT)

        state.finishNewProgram(state.program.id, "p2")

        assertEquals(AppScreen.Program, state.screen)
        assertEquals(ScheduleDraft(), state.program.schedule)
        assertEquals(ScheduleDraft(), state.scheduleEdit.draft)
        assertEquals(ScheduleSheet.NONE, state.scheduleEdit.sheet.sheet)
    }

    @Test
    fun openCardOnlyFromPickerWithoutSheet() {
        val state = AppState()
        state.openCard("row")
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.card.id)

        state.openNewProgram()
        state.openCard("row")
        assertEquals(AppScreen.NewProgram, state.screen)

        state.openPicker()
        state.openCard("missing")
        assertEquals(AppScreen.Card, state.screen)
        assertEquals("missing", state.card.id)
        state.back()
        assertEquals(AppScreen.Picker, state.screen)
        assertNull(state.card.id)

        state.toggle(entry("row"))
        state.openCard("row")
        assertEquals(AppScreen.Picker, state.screen)
        assertNull(state.card.id)
        state.back()
        assertNull(state.itemSheet.draft)

        state.openCard("row")
        assertEquals(AppScreen.Card, state.screen)
        assertEquals("row", state.card.id)
        assertFalse(state.card.fromSheet)
        assertTrue(state.canGoBack)

        state.back()
        assertEquals(AppScreen.Picker, state.screen)
        assertNull(state.card.id)
        assertFalse(state.card.fromSheet)
        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
    }

    @Test
    fun openCardFromSheetKeepsSheetAndBackLeavesCardFirst() {
        val state = AppState()
        state.openNewProgram()
        state.openCardFromSheet()
        assertEquals(AppScreen.NewProgram, state.screen)
        assertNull(state.card.id)

        state.openPicker()
        state.openCardFromSheet()
        assertEquals(AppScreen.Picker, state.screen)

        state.toggle(entry("row"))
        state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
        state.openCardFromSheet()

        assertEquals(AppScreen.Card, state.screen)
        assertEquals("row", state.card.id)
        assertTrue(state.card.fromSheet)
        assertEquals(100, state.itemSheet.draft?.restSeconds)
        assertTrue(state.itemSheet.isNew)

        // On the card the call does nothing.
        state.openCardFromSheet()
        assertEquals(100, state.itemSheet.draft?.restSeconds)

        // Back leaves the card and keeps the entered sheet.
        state.back()
        assertEquals(AppScreen.Picker, state.screen)
        assertEquals(100, state.itemSheet.draft?.restSeconds)
        assertNull(state.card.id)
        assertFalse(state.card.fromSheet)

        state.back()
        assertEquals(AppScreen.Picker, state.screen)
        assertNull(state.itemSheet.draft)
        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
    }

    @Test
    fun cardFromPickerSheetClosesSheetBeforeCard() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.openCard("row")
        assertEquals(AppScreen.Card, state.screen)

        state.itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = true)
        state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
        state.back()
        assertEquals(AppScreen.Card, state.screen)
        assertNull(state.itemSheet.draft)
        assertEquals("row", state.card.id)
        assertFalse(state.card.fromSheet)

        state.back()
        assertEquals(AppScreen.Picker, state.screen)
        assertNull(state.card.id)
    }

    @Test
    fun cardOverProgramKeepsPickerForProgramAndDirectEditFlags() {
        val state = AppState()
        state.openProgram("p1")
        state.openPicker()
        assertTrue(state.pickerForProgram)
        state.openCard("row")

        assertEquals(AppScreen.Card, state.screen)
        assertTrue(state.pickerForProgram)
        assertTrue(state.editsProgramDirectly)

        state.back()
        assertEquals(AppScreen.Picker, state.screen)
        assertTrue(state.pickerForProgram)
        assertTrue(state.editsProgramDirectly)
        state.back()
        assertEquals(AppScreen.Program, state.screen)

        state.back()
        state.openNewProgram()
        state.openPicker()
        assertFalse(state.pickerForProgram)
        state.openCard("row")
        assertEquals(AppScreen.Card, state.screen)
        assertFalse(state.pickerForProgram)
        assertFalse(state.editsProgramDirectly)
    }

    @Test
    fun leaveProgramRemovesTheCardToo() {
        val state = AppState()
        state.openProgram("p1")
        state.openPicker()
        state.openCard("row")
        assertEquals(AppScreen.Card, state.screen)

        state.leaveProgram("p1")

        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.card.id)
        assertFalse(state.card.fromSheet)
        assertFalse(state.canGoBack)

        state.openProgram("p2")
        state.itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = false)
        state.openCardFromSheet()
        assertEquals(AppScreen.Card, state.screen)
        assertTrue(state.card.fromSheet)

        state.leaveProgram("p2")
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.card.id)
        assertFalse(state.card.fromSheet)
        assertNull(state.itemSheet.draft)
    }

    @Test
    fun saverKeepsCardAndCardFromSheet() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.openCard("row")

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.Card, restored.screen)
        assertEquals("row", restored.card.id)
        assertFalse(restored.card.fromSheet)
        restored.back()
        assertEquals(AppScreen.Picker, restored.screen)
        restored.back()
        assertEquals(AppScreen.NewProgram, restored.screen)

        state.back()
        state.toggle(entry("squat"))
        state.itemSheet.change(state.itemSheet.draft!!.restBy(10))
        state.openCardFromSheet()
        val kept = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.Card, kept.screen)
        assertEquals("squat", kept.card.id)
        assertTrue(kept.card.fromSheet)
        assertEquals(100, kept.itemSheet.draft?.restSeconds)
        assertTrue(kept.itemSheet.isNew)
        kept.back()
        assertEquals(AppScreen.Picker, kept.screen)
        assertEquals(100, kept.itemSheet.draft?.restSeconds)
        assertNull(kept.card.id)
    }

    @Test
    fun restSheetClosesBeforeItemSheetAndResetsWithIt() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle(entry("row"))
        val draft = assertNotNull(state.itemSheet.draft)
        state.itemSheet.openRest()

        // Back closes the wheels first and keeps the item sheet draft.
        state.back()
        assertFalse(state.itemSheet.restOpen)
        assertEquals(draft, state.itemSheet.draft)
        assertEquals(AppScreen.Picker, state.screen)

        // Saving the item sheet closes the wheels too.
        state.itemSheet.openRest()
        state.itemSheet.change(draft.withRest(125))
        state.saveSheet()
        assertFalse(state.itemSheet.restOpen)
        assertNull(state.itemSheet.draft)
        assertEquals(125, state.program.items.single().restSeconds)

        // Reopening or replacing the sheet resets the wheels.
        state.openItem("row")
        state.itemSheet.openRest()
        state.itemSheet.open(draft, isNew = false)
        assertFalse(state.itemSheet.restOpen)
        state.itemSheet.openRest()
        state.removeSheetItem()
        assertFalse(state.itemSheet.restOpen)
        assertNull(state.itemSheet.draft)

        state.itemSheet.open(draft, isNew = false)
        state.itemSheet.openRest()
        state.back()
        assertFalse(state.itemSheet.restOpen)
        assertEquals(draft, state.itemSheet.draft)
        state.itemSheet.openRest()
        state.itemSheet.take()
        assertFalse(state.itemSheet.restOpen)
        assertNull(state.itemSheet.draft)

        state.itemSheet.open(draft, isNew = false)
        state.itemSheet.openRest()
        state.itemSheet.open(draft.withRest(60), isNew = true)
        assertFalse(state.itemSheet.restOpen)
        assertTrue(state.itemSheet.isNew)

        state.back()
        state.back()
        assertEquals(AppScreen.NewProgram, state.screen)
        state.itemSheet.open(draft, isNew = false)
        state.itemSheet.openRest()
        state.finishNewProgram(state.program.id, "p1")
        assertFalse(state.itemSheet.restOpen)
        assertNull(state.itemSheet.draft)

        val programState = AppState()
        programState.openProgram("p1")
        programState.itemSheet.open(draft, isNew = false)
        programState.itemSheet.openRest()
        programState.leaveProgram("p1")
        assertFalse(programState.itemSheet.restOpen)
        assertNull(programState.itemSheet.draft)
    }

    @Test
    fun saverKeepsRestSheet() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle(entry("row"))
        state.itemSheet.change(state.itemSheet.draft!!.withRest(125))
        state.itemSheet.openRest()

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertTrue(restored.itemSheet.restOpen)
        assertEquals(125, restored.itemSheet.draft?.restSeconds)
        restored.back()
        assertFalse(restored.itemSheet.restOpen)
        assertEquals(125, restored.itemSheet.draft?.restSeconds)
        restored.back()
        assertNull(restored.itemSheet.draft)
    }

    @Test
    fun openOwnOnlyFromPickerWithoutSheetAndStartsEmpty() {
        val state = AppState()
        state.openOwn()
        assertEquals(AppScreen.Home, state.screen)
        assertEquals(0, state.ownId)

        state.openNewProgram()
        state.openOwn()
        assertEquals(AppScreen.NewProgram, state.screen)
        state.openPicker()
        state.query = "жим"
        state.group = PickerGroup.LEGS
        state.toggle(entry("row"))
        state.openOwn()
        assertEquals(AppScreen.Picker, state.screen)
        assertEquals(0, state.ownId)

        state.back()
        assertNull(state.itemSheet.draft)
        val firstId = state.ownId
        state.openOwn()
        assertEquals(AppScreen.OwnExercise, state.screen)
        assertEquals(firstId + 1, state.ownId)
        assertEquals(OwnDraft(), state.own)
        assertEquals("Own:${state.ownId}", state.screenPaths.last().split("/").last())
        assertTrue(state.canGoBack)

        // A second call does not push the form again.
        state.openOwn()
        assertEquals(AppScreen.OwnExercise, state.screen)
        assertEquals(firstId + 1, state.ownId)

        state.own = OwnDraft(name = "Черновик", group = MuscleGroup.BACK, move = "row")
        state.colorSheet = true
        state.back()
        assertFalse(state.colorSheet)
        state.back()
        assertEquals(AppScreen.Picker, state.screen)
        assertEquals(OwnDraft(), state.own)
        assertEquals("жим", state.query)
        assertEquals(PickerGroup.LEGS, state.group)

        state.openOwn()
        assertEquals(OwnDraft(), state.own)
        assertEquals(firstId + 2, state.ownId)
    }

    @Test
    fun openOwnChoosesActivityBySectionAndQuery() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()

        state.chooseSection(CatalogSection.ACTIVITY)
        state.openOwn()
        assertTrue(state.own.activity)
        state.back()
        assertEquals(AppScreen.Picker, state.screen)

        state.query = " - "
        state.openOwn()
        assertTrue(state.own.activity)
        state.back()

        state.query = "йога"
        state.openOwn()
        assertFalse(state.own.activity)
        state.back()

        state.chooseSection(CatalogSection.EXERCISE)
        state.query = "yoga"
        state.openOwn()
        assertFalse(state.own.activity)
        state.back()

        state.query = ""
        state.openOwn()
        assertFalse(state.own.activity)
    }

    @Test
    fun openOwnPresetsTheChosenMuscleGroup() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()

        state.group = PickerGroup.CHEST
        state.openOwn()
        assertEquals(OwnDraft(group = MuscleGroup.CHEST), state.own)
        state.own = state.own.copy(group = MuscleGroup.LEGS)
        assertEquals(MuscleGroup.LEGS, state.own.group)
        state.back()

        state.group = PickerGroup.ALL
        state.openOwn()
        assertEquals(OwnDraft(), state.own)
        state.back()

        state.group = PickerGroup.GLUTES
        state.openOwn()
        assertEquals(OwnDraft(group = MuscleGroup.GLUTES), state.own)
        state.back()

        state.group = PickerGroup.CHEST
        state.query = "жим"
        state.openOwn()
        assertEquals(OwnDraft(), state.own)
        state.back()
        state.query = ""

        state.chooseSection(CatalogSection.ACTIVITY)
        state.group = PickerGroup.CHEST
        state.openOwn()
        assertTrue(state.own.activity)
        assertNull(state.own.group)
        state.back()
        assertEquals(AppScreen.Picker, state.screen)
    }

    @Test
    fun finishOwnClosesOnlyItsOwnOpeningAndOpensTheNewSheet() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.query = "старый"
        state.group = PickerGroup.LEGS
        state.openOwn()
        val firstToken = state.ownId
        state.back()

        state.chooseSection(CatalogSection.ACTIVITY)
        state.query = ""
        state.openOwn()
        val secondToken = state.ownId
        assertTrue(secondToken != firstToken)
        state.own = state.own.copy(name = "  Дыхание  ", kind = SetKind.DISTANCE_TIME)

        // A stale completion does nothing.
        state.finishOwn(firstToken, "own:old")
        assertEquals(AppScreen.OwnExercise, state.screen)
        assertNull(state.itemSheet.draft)
        assertEquals("  Дыхание  ", state.own.name)

        state.finishOwn(secondToken, "own:new")
        assertEquals(AppScreen.Picker, state.screen)
        assertEquals("", state.query)
        assertEquals(PickerGroup.ALL, state.group)
        assertEquals(CatalogSection.ACTIVITY, state.section)
        assertEquals(ItemDraft(exerciseId = "own:new", kind = ItemKind.ACTIVITY), state.itemSheet.draft)
        assertTrue(state.itemSheet.isNew)
        assertEquals(OwnDraft(), state.own)

        // On the picker any completion is ignored.
        state.finishOwn(secondToken, "own:other")
        assertEquals(ItemDraft(exerciseId = "own:new", kind = ItemKind.ACTIVITY), state.itemSheet.draft)
    }

    @Test
    fun finishOwnMapsExerciseKindsAndWorksForAllPickers() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.openOwn()
        state.own = OwnDraft(name = "Планка", group = MuscleGroup.ABS, kind = SetKind.TIME)
        state.finishOwn(state.ownId, "own:plank")
        assertEquals(AppScreen.Picker, state.screen)
        assertEquals(CatalogSection.EXERCISE, state.section)
        assertEquals(ItemDraft("own:plank", ItemKind.TIMED), state.itemSheet.draft)
        state.saveSheet()
        assertEquals(listOf("own:plank"), state.program.items.map { it.exerciseId })

        // Edit program picker.
        state.back()
        state.back()
        assertEquals(AppScreen.Home, state.screen)
        state.openProgram("p1")
        state.openEditProgram("Push", ProgramColor.MAIN[1], listOf(ItemDraft("row", ItemKind.WEIGHT)))
        state.openPicker()
        state.openOwn()
        state.own = OwnDraft(name = "Тяга", group = MuscleGroup.BACK, kind = SetKind.DISTANCE_TIME)
        state.finishOwn(state.ownId, "own:dist")
        assertEquals(AppScreen.Picker, state.screen)
        assertFalse(state.pickerForProgram)
        assertFalse(state.editsProgramDirectly)
        assertEquals(ItemDraft("own:dist", ItemKind.TIMED), state.itemSheet.draft)
        state.saveSheet()
        assertEquals(listOf("row", "own:dist"), state.program.items.map { it.exerciseId })

        // Program picker.
        state.back()
        state.back()
        state.back()
        assertEquals(AppScreen.Home, state.screen)
        state.openProgram("p1")
        state.openPicker()
        assertTrue(state.pickerForProgram)
        assertTrue(state.editsProgramDirectly)
        state.openOwn()
        assertFalse(state.pickerForProgram)
        assertFalse(state.editsProgramDirectly)
        state.own = OwnDraft(name = "Жим", group = MuscleGroup.CHEST, kind = SetKind.WEIGHT_REPS)
        state.finishOwn(state.ownId, "own:press")
        assertEquals(AppScreen.Picker, state.screen)
        assertTrue(state.pickerForProgram)
        assertTrue(state.editsProgramDirectly)
        assertEquals(ItemDraft("own:press", ItemKind.WEIGHT), state.itemSheet.draft)
        state.saveSheet()
        assertEquals(listOf("own:press"), state.program.items.map { it.exerciseId })
    }

    @Test
    fun backFromOwnClosesColorSheetFirstThenDropsDraft() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.query = "поиск"
        state.group = PickerGroup.LEGS
        state.openOwn()
        val token = state.ownId
        state.own = OwnDraft(name = "Черновик", move = "row", group = MuscleGroup.CHEST, kind = SetKind.TIME)
        state.colorSheet = true

        state.back()
        assertEquals(AppScreen.OwnExercise, state.screen)
        assertFalse(state.colorSheet)
        assertEquals("Черновик", state.own.name)

        state.back()
        assertEquals(AppScreen.Picker, state.screen)
        assertEquals(token, state.ownId)
        assertEquals(OwnDraft(), state.own)
        assertEquals("поиск", state.query)
        assertEquals(PickerGroup.LEGS, state.group)
        assertNull(state.itemSheet.draft)
    }

    @Test
    fun leaveProgramClosesOwnExerciseAndDropsDraft() {
        val state = AppState()
        state.openProgram("p1")
        state.openPicker()
        state.openOwn()
        state.own = state.own.copy(name = "Черновик", group = MuscleGroup.BACK)
        assertEquals(AppScreen.OwnExercise, state.screen)

        state.leaveProgram("p1")

        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertNull(state.programId)
        assertNull(state.itemSheet.draft)
        assertFalse(state.pickerForProgram)
        assertFalse(state.editsProgramDirectly)
        assertEquals(OwnDraft(), state.own)
    }

    @Test
    fun saverKeepsOwnDraftScreenAndToken() {
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.openOwn()
        val token = state.ownId
        val draft = OwnDraft(
            activity = false,
            name = "Тяга гантели",
            move = "row",
            group = MuscleGroup.BACK,
            kind = SetKind.TIME,
            color = ProgramColor.MAIN[3],
        )
        state.own = draft
        state.colorSheet = true

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.OwnExercise, restored.screen)
        assertEquals("Own:$token", restored.screenPaths.last().split("/").last())
        assertEquals(token, restored.ownId)
        assertEquals(draft, restored.own)
        assertTrue(restored.colorSheet)
        assertFalse(restored.pickerForProgram)
        assertFalse(restored.editsProgramDirectly)

        restored.colorSheet = false
        restored.finishOwn(token, "own:1")
        assertEquals(AppScreen.Picker, restored.screen)
        assertEquals(ItemDraft("own:1", ItemKind.TIMED, ownStep = null), restored.itemSheet.draft)
        assertTrue(restored.itemSheet.isNew)

        val activityState = AppState()
        activityState.openNewProgram()
        activityState.openPicker()
        activityState.chooseSection(CatalogSection.ACTIVITY)
        activityState.openOwn()
        val activityDraft = OwnDraft(activity = true, name = "Дыхание")
        activityState.own = activityDraft
        val activityToken = activityState.ownId

        val restoredActivity = assertNotNull(
            AppState.Saver.restore(assertNotNull(save(activityState))),
        )
        assertEquals(AppScreen.OwnExercise, restoredActivity.screen)
        assertEquals(activityDraft, restoredActivity.own)
        assertEquals(activityToken, restoredActivity.ownId)
        restoredActivity.finishOwn(activityToken, "own:2")
        assertEquals(AppScreen.Picker, restoredActivity.screen)
        assertEquals(ItemDraft("own:2", ItemKind.ACTIVITY), restoredActivity.itemSheet.draft)
    }

    @Test
    fun openWorkoutResetsProgramAndPickerState() {
        val state = AppState()
        state.openNewProgram()
        state.program.name = "Ноги"
        state.program.color = ProgramColor.MAIN[2]
        state.colorSheet = true
        state.openPicker()
        state.query = "присед"
        state.section = CatalogSection.ACTIVITY
        state.group = PickerGroup.LEGS
        state.toggle(entry("row"))
        state.saveSheet()
        state.itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = false)
        state.itemSheet.openRest()

        state.openWorkout("w1")

        assertEquals(AppScreen.Workout, state.screen)
        assertTrue(state.canGoBack)
        assertEquals(listOf(AppScreen.Home, AppScreen.Workout), state.screens)
        assertEquals(listOf("Home", "Home/Workout:w1"), state.screenPaths)
        assertEquals("w1", state.workoutId)
        assertNull(state.programId)
        assertEquals(ProgramMenu.NONE, state.menu)
        assertNull(state.itemSheet.draft)
        assertFalse(state.itemSheet.isNew)
        assertFalse(state.itemSheet.restOpen)
        assertFalse(state.colorSheet)
        assertTrue(state.program.items.isEmpty())
        assertEquals("", state.program.name)
        assertEquals(ProgramColor.MAIN.first(), state.program.color)
        assertEquals("", state.query)
        assertEquals(CatalogSection.EXERCISE, state.section)
        assertEquals(PickerGroup.ALL, state.group)
    }

    @Test
    fun openWorkoutReplacesStackAndKeepsOneWorkout() {
        val state = AppState()
        state.openProgram("p1")
        state.itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = false)
        state.openWorkout("w1")
        assertEquals(listOf(AppScreen.Home, AppScreen.Workout), state.screens)
        assertNull(state.programId)

        state.openWorkout("w1")
        assertEquals(listOf(AppScreen.Home, AppScreen.Workout), state.screens)
        assertEquals("w1", state.workoutId)

        state.openWorkout("w2")
        assertEquals(listOf(AppScreen.Home, AppScreen.Workout), state.screens)
        assertEquals("w2", state.workoutId)
        assertEquals("Home/Workout:w2", state.screenPaths.last())
    }

    @Test
    fun leaveWorkoutOnlyWhenMatching() {
        val state = AppState()
        state.openWorkout("w1")
        state.openProgramMenu()

        state.leaveWorkout("w2")
        assertEquals(AppScreen.Workout, state.screen)
        assertEquals("w1", state.workoutId)
        assertEquals(ProgramMenu.MAIN, state.menu)

        state.leaveWorkout("w1")
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertNull(state.workoutId)
        assertEquals(ProgramMenu.NONE, state.menu)

        // On Home it does nothing.
        state.leaveWorkout("w1")
        assertEquals(AppScreen.Home, state.screen)
    }

    @Test
    fun workoutMenuAndBackOrder() {
        val state = AppState()
        state.openWorkout("w1")
        state.openProgramMenu()
        assertEquals(ProgramMenu.MAIN, state.menu)
        state.askDelete()
        assertEquals(ProgramMenu.ASK_DELETE, state.menu)

        state.back()
        assertEquals(AppScreen.Workout, state.screen)
        assertEquals(ProgramMenu.NONE, state.menu)

        state.openProgramMenu()
        state.closeMenu()
        assertEquals(ProgramMenu.NONE, state.menu)

        state.back()
        assertEquals(AppScreen.Home, state.screen)
        assertFalse(state.canGoBack)
        assertNull(state.workoutId)
        assertEquals(ProgramMenu.NONE, state.menu)
    }

    @Test
    fun saverKeepsWorkoutScreenAndMenu() {
        val state = AppState()
        state.openWorkout("w1")
        state.openProgramMenu()
        state.askDelete()

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.Workout, restored.screen)
        assertEquals("w1", restored.workoutId)
        assertEquals(ProgramMenu.ASK_DELETE, restored.menu)
        assertEquals("Home/Workout:w1", restored.screenPaths.last())

        restored.back()
        assertEquals(AppScreen.Workout, restored.screen)
        assertEquals(ProgramMenu.NONE, restored.menu)
        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
        assertNull(restored.workoutId)
        assertFalse(restored.canGoBack)
    }

    private fun logItem(
        id: String = "i-row",
        sets: List<WorkoutSet> = emptyList(),
        last: LastResult? = null,
    ) = WorkoutItem(
        id = id,
        exerciseId = "row",
        restSeconds = null,
        weightStepGrams = 2500,
        prepSeconds = null,
        plannedMinutes = null,
        done = false,
        sets = sets,
        last = last,
    )

    @Test
    fun openLogWorksOnlyFromCleanWorkoutAndPreparesDraft() {
        val state = AppState()
        val item = logItem(
            last = LastResult(
                date = LocalDate(2026, 12, 21),
                sets = listOf(
                    WorkoutSet("l1", SetValues(weightGrams = 60_000, reps = 9), warmUp = false),
                ),
            ),
        )
        state.openLog(item, SetKind.WEIGHT_REPS)
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.log)

        state.openWorkout("w1")
        state.openProgramMenu()
        state.openLog(item, SetKind.WEIGHT_REPS)
        assertEquals(AppScreen.Workout, state.screen)
        assertNull(state.log)
        state.closeMenu()

        state.openLog(item, SetKind.WEIGHT_REPS)
        assertEquals(AppScreen.Log, state.screen)
        assertEquals("Home/Workout:w1/Log:i-row", state.screenPaths.last())
        val draft = assertNotNull(state.log)
        assertEquals("i-row", draft.itemId)
        assertEquals(SetKind.WEIGHT_REPS, draft.kind)
        assertEquals(2500, draft.weightStepGrams)
        assertEquals(SetValues(weightGrams = 60_000, reps = 9), draft.values)
        assertFalse(draft.warmUp)
        assertNull(draft.field)
        assertNull(draft.correction)
        val token = state.logId

        // A second call on the log screen does nothing.
        state.openLog(logItem(id = "i-squat"), SetKind.WEIGHT_REPS)
        assertEquals(AppScreen.Log, state.screen)
        assertEquals(token, state.logId)
        assertEquals("i-row", state.log?.itemId)

        // Back leaves the log; the next open prepares the draft again.
        state.back()
        assertEquals(AppScreen.Workout, state.screen)
        assertNull(state.log)
        val changed = logItem(
            sets = listOf(WorkoutSet("s1", SetValues(weightGrams = 70_000, reps = 5), warmUp = false)),
        )
        state.openLog(changed, SetKind.WEIGHT_REPS)
        assertEquals(SetValues(weightGrams = 70_000, reps = 5), state.log?.values)
        assertTrue(state.logId != token)
    }

    @Test
    fun backFromLogClosesKeypadThenCancelsCorrectionThenLeaves() {
        val state = AppState()
        state.openWorkout("w1")
        state.openLog(logItem(), SetKind.WEIGHT_REPS)
        val original = assertNotNull(state.log)
        val set = WorkoutSet("s1", SetValues(weightGrams = 50_000, reps = 10), warmUp = true)
        state.log = original
            .startCorrection(set)
            .open(LogField.FIRST)
            .digit('7')
        assertEquals(LogField.FIRST, state.log?.field)
        assertNotNull(state.log?.correction)

        state.back()
        assertEquals(AppScreen.Log, state.screen)
        assertNull(state.log?.field)
        assertNull(state.log?.input)
        assertNotNull(state.log?.correction)
        assertEquals(7000, state.log?.values?.weightGrams)

        state.back()
        assertEquals(AppScreen.Log, state.screen)
        assertNull(state.log?.correction)
        assertEquals(original.values, state.log?.values)
        assertFalse(state.log?.warmUp ?: true)

        state.back()
        assertEquals(AppScreen.Workout, state.screen)
        assertNull(state.log)
        assertTrue(state.canGoBack)
    }

    @Test
    fun cardFromLogKeepsDraftAndBackReturnsToLog() {
        val state = AppState()
        state.openCardFromLog("row")
        assertEquals(AppScreen.Home, state.screen)

        state.openWorkout("w1")
        state.openLog(logItem(), SetKind.WEIGHT_REPS)
        val draft = assertNotNull(state.log).copy(
            values = SetValues(weightGrams = 61_250, reps = 8),
            warmUp = true,
        )
        state.log = draft

        state.openCardFromLog("row")
        assertEquals(AppScreen.Card, state.screen)
        assertEquals("row", state.card.id)
        assertTrue(state.card.fromSheet)
        assertEquals(draft, state.log)
        assertEquals("Home/Workout:w1/Log:i-row/Card:row", state.screenPaths.last())

        // A second call on the card does nothing.
        state.openCardFromLog("squat")
        assertEquals("row", state.card.id)

        state.back()
        assertEquals(AppScreen.Log, state.screen)
        assertNull(state.card.id)
        assertFalse(state.card.fromSheet)
        assertEquals(draft, state.log)

        state.back()
        assertEquals(AppScreen.Workout, state.screen)
        assertNull(state.log)
    }

    @Test
    fun leaveWorkoutAndOpenWorkoutResetLog() {
        val state = AppState()
        state.openWorkout("w1")
        state.openLog(logItem(), SetKind.WEIGHT_REPS)
        assertNotNull(state.log)

        state.leaveWorkout("w1")
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.log)

        state.openWorkout("w1")
        state.openLog(logItem(), SetKind.WEIGHT_REPS)
        assertNotNull(state.log)
        state.openWorkout("w2")
        assertEquals(AppScreen.Workout, state.screen)
        assertEquals(listOf(AppScreen.Home, AppScreen.Workout), state.screens)
        assertNull(state.log)
    }

    @Test
    fun saverKeepsLogDraftValuesFieldAndCorrection() {
        val state = AppState()
        state.openWorkout("w1")
        state.openLog(logItem(), SetKind.WEIGHT_REPS)
        val original = assertNotNull(state.log)
        val set = WorkoutSet("s1", SetValues(weightGrams = 50_000, reps = 10), warmUp = true)
        state.log = original
            .startCorrection(set)
            .open(LogField.FIRST)
            .digit('7')
            .digit('5')
            .separator()
        val token = state.logId
        val before = assertNotNull(state.log)

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals(AppScreen.Log, restored.screen)
        assertEquals("Home/Workout:w1/Log:i-row", restored.screenPaths.last())
        assertEquals(token, restored.logId)
        val draft = assertNotNull(restored.log)
        assertEquals(before.values, draft.values)
        assertTrue(draft.warmUp)
        assertEquals(LogField.FIRST, draft.field)
        assertNull(draft.input)
        val correction = assertNotNull(draft.correction)
        assertEquals("s1", correction.setId)
        assertEquals(original.values, correction.savedValues)
        assertFalse(correction.savedWarmUp)
        assertEquals(SetValues(weightGrams = 50_000, reps = 10), correction.originalValues)
        assertTrue(correction.originalWarmUp)

        restored.back()
        assertEquals(AppScreen.Log, restored.screen)
        assertNull(restored.log?.field)
        assertNotNull(restored.log?.correction)
        restored.back()
        assertEquals(AppScreen.Log, restored.screen)
        assertNull(restored.log?.correction)
        assertEquals(original.values, restored.log?.values)
        restored.back()
        assertEquals(AppScreen.Workout, restored.screen)
        assertNull(restored.log)
    }

    @Test
    fun saverWithoutLogKeepsWorkoutScreen() {
        val state = AppState()
        state.openWorkout("w1")
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.Workout, restored.screen)
        assertNull(restored.log)
    }

    @Test
    fun openActivityBackCardAndSaverKeepIt() {
        val state = AppState()
        state.openActivity("i-yoga")
        state.openCardFromActivity("yoga")
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.activityItemId)

        state.openWorkout("w1")
        state.openProgramMenu()
        state.openActivity("i-yoga")
        assertEquals(AppScreen.Workout, state.screen)
        assertNull(state.activityItemId)
        state.closeMenu()

        state.openActivity("i-yoga")
        assertEquals(AppScreen.Activity, state.screen)
        assertEquals("i-yoga", state.activityItemId)
        val token = state.activityId
        assertEquals("Home/Workout:w1/Activity:$token", state.screenPaths.last())

        // A second open on the activity screen does nothing.
        state.openActivity("i-other")
        assertEquals("i-yoga", state.activityItemId)
        assertEquals(token, state.activityId)

        state.openCardFromActivity("yoga")
        assertEquals(AppScreen.Card, state.screen)
        assertEquals("yoga", state.card.id)
        assertTrue(state.card.fromSheet)
        assertEquals("Home/Workout:w1/Activity:$token/Card:yoga", state.screenPaths.last())
        state.openCardFromActivity("squat")
        assertEquals("yoga", state.card.id)

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.Card, restored.screen)
        restored.back()
        assertEquals(AppScreen.Activity, restored.screen)
        assertEquals("i-yoga", restored.activityItemId)
        assertEquals(token, restored.activityId)
        assertEquals("Home/Workout:w1/Activity:$token", restored.screenPaths.last())

        restored.back()
        assertEquals(AppScreen.Workout, restored.screen)
        assertNull(restored.activityItemId)

        state.back()
        assertEquals(AppScreen.Activity, state.screen)
        state.closeActivity()
        assertEquals(AppScreen.Workout, state.screen)
        assertNull(state.activityItemId)

        state.openActivity("i-yoga")
        state.leaveWorkout("w1")
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.activityItemId)
        assertNull(state.workoutId)
    }

    @Test
    fun openSummaryBackDoneAndSaverKeepIt() {
        val state = AppState()
        state.openSummary("w1")
        assertEquals(AppScreen.Summary, state.screen)
        assertEquals("w1", state.summaryWorkoutId)
        assertEquals(listOf("Home", "Home/Summary:w1"), state.screenPaths)
        assertTrue(state.canGoBack)

        state.openSummaryNote("Old")
        state.summaryNoteDraft = "Draft"
        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        assertEquals(AppScreen.Summary, restored.screen)
        assertEquals("w1", restored.summaryWorkoutId)
        assertTrue(restored.summaryNoteOpen)
        assertEquals("Draft", restored.summaryNoteDraft)
        assertEquals("Home/Summary:w1", restored.screenPaths.last())

        // Back closes the note sheet first, then leaves the summary.
        restored.back()
        assertEquals(AppScreen.Summary, restored.screen)
        assertFalse(restored.summaryNoteOpen)
        restored.back()
        assertEquals(AppScreen.Home, restored.screen)
        assertNull(restored.summaryWorkoutId)
        assertFalse(restored.canGoBack)
        assertEquals(listOf("Home"), restored.screenPaths)

        val second = AppState()
        second.openSummary("w2")
        second.goHome()
        assertEquals(AppScreen.Home, second.screen)
        assertNull(second.summaryWorkoutId)

        // Rotation to the summary keeps the id when there is no note sheet.
        val third = AppState()
        third.openSummary("w3")
        val kept = assertNotNull(AppState.Saver.restore(assertNotNull(save(third))))
        assertEquals(AppScreen.Summary, kept.screen)
        assertEquals("w3", kept.summaryWorkoutId)
        assertFalse(kept.summaryNoteOpen)
        assertEquals("", kept.summaryNoteDraft)
    }

    @Test
    fun cardNoteSheetBackSaverAndResets() {
        val state = AppState()
        state.openCardNote("Nowhere")
        assertFalse(state.card.noteOpen)
        state.openNewProgram()
        state.openPicker()
        state.openCard("row")
        assertEquals(AppScreen.Card, state.screen)
        assertFalse(state.card.noteOpen)

        state.openCardNote("Old")
        assertTrue(state.card.noteOpen)
        assertEquals("Old", state.card.noteDraft)
        assertEquals("row", state.card.noteExerciseId)
        state.card.changeNote("Draft")
        val saved = assertNotNull(save(state)) as Map<String, Any>
        val restored = assertNotNull(AppState.Saver.restore(saved))
        assertEquals(AppScreen.Card, restored.screen)
        assertEquals("row", restored.card.id)
        assertTrue(restored.card.noteOpen)
        assertEquals("Draft", restored.card.noteDraft)
        assertEquals("row", restored.card.noteExerciseId)

        // An older state without the card note keys restores without them.
        val card = assertNotNull(saved["card"] as? Map<*, *>)
        val older = assertNotNull(
            AppState.Saver.restore(
                saved + (
                    "card" to (card - setOf("noteOpen", "noteDraft", "noteExerciseId"))
                    ),
            ),
        )
        assertEquals(AppScreen.Card, older.screen)
        assertEquals("row", older.card.id)
        assertFalse(older.card.noteOpen)
        assertEquals("", older.card.noteDraft)
        assertNull(older.card.noteExerciseId)

        // Back closes the note sheet first, then the card as before.
        restored.back()
        assertEquals(AppScreen.Card, restored.screen)
        assertFalse(restored.card.noteOpen)
        assertEquals("row", restored.card.id)
        restored.back()
        assertEquals(AppScreen.Picker, restored.screen)
        assertNull(restored.card.id)
        assertFalse(restored.card.noteOpen)
        assertEquals("", restored.card.noteDraft)
        assertNull(restored.card.noteExerciseId)

        // Closing the sheet is ignored away from the card.
        val sheetState = AppState()
        sheetState.openNewProgram()
        sheetState.openPicker()
        sheetState.itemSheet.open(ItemDraft("row", ItemKind.WEIGHT), isNew = true)
        sheetState.openCardFromSheet()
        sheetState.openCardNote("From sheet")
        assertEquals("row", sheetState.card.noteExerciseId)
        sheetState.back()
        assertEquals(AppScreen.Card, sheetState.screen)
        assertFalse(sheetState.card.noteOpen)
        assertEquals("row", sheetState.card.id)
        sheetState.back()
        assertEquals(AppScreen.Picker, sheetState.screen)
        assertNull(sheetState.card.id)
        assertEquals("", sheetState.card.noteDraft)
        assertNull(sheetState.card.noteExerciseId)
        sheetState.closeCardNote()
        sheetState.card.changeNote("Typed")
        sheetState.openCardNote("Late")
        assertEquals("Typed", sheetState.card.noteDraft)
        assertFalse(sheetState.card.noteOpen)
    }

    @Test
    fun newItemDraftsUsePassedSettingsDefaults() {
        val settings = AppSettings(
            restSeconds = 120,
            weightStepGrams = 3000,
            prepSeconds = 8,
        )
        val state = AppState()
        state.openNewProgram()
        state.openPicker()
        state.toggle(entry("row"), settings, '.')
        assertEquals(
            ItemDraft(
                exerciseId = "row",
                kind = ItemKind.WEIGHT,
                restSeconds = 120,
                stepGrams = 2500,
                ownStep = "3",
                prepSeconds = 8,
            ),
            state.itemSheet.draft,
        )

        state.back()
        state.openOwn()
        state.own = OwnDraft(name = "Своя тяга", group = MuscleGroup.BACK)
        state.finishOwn(state.ownId, "own:new", settings, ',')
        assertEquals(
            ItemDraft(
                exerciseId = "own:new",
                kind = ItemKind.WEIGHT,
                restSeconds = 120,
                stepGrams = 2500,
                ownStep = "3",
                prepSeconds = 8,
            ),
            state.itemSheet.draft,
        )
    }

    @Test
    fun repeatWorkoutSheetSurvivesRestoreAndClosesOnBack() {
        val state = AppState()
        state.showRepeatWorkout("p1")
        assertTrue(state.canGoBack)
        assertEquals("p1", state.repeatProgramId)

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

        assertEquals("p1", restored.repeatProgramId)
        assertTrue(restored.canGoBack)
        restored.back()
        assertNull(restored.repeatProgramId)
        assertEquals(AppScreen.Home, restored.screen)
        assertFalse(restored.canGoBack)
    }

    @Test
    fun unknownProgramDraftSurvivesRestoreAndKeepsStoredItem() {
        val stored = ProgramItem("id-ghost", "missing-a", 30, 1234, 15, 20)
        val state = AppState()
        state.openProgram("p1")
        state.openEditProgram(
            "Push",
            ProgramColor.MAIN[1],
            listOf(stored.toDraftOrUnknown(ExerciseLibrary(), ',')),
        )

        val restored = assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))
        val draft = restored.program.items.single()
        assertEquals("missing-a", draft.exerciseId)
        assertEquals(
            listOf(stored),
            listOf(stored).withDrafts(listOf(draft), ExerciseLibrary()),
        )
    }

    private fun entry(id: String): CatalogExercise = requireNotNull(Catalog.byId(id))

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }
}
