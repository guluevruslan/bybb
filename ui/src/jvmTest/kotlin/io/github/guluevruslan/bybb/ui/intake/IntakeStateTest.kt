package io.github.guluevruslan.bybb.ui.intake

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntakeStateTest {
    private val today = LocalDate(2026, 12, 24)
    private val yesterday = LocalDate(2026, 12, 23)

    @Test
    fun dayFollowsTodayAndMovesByDays() {
        val state = IntakeState()
        assertEquals(today, state.day(today))
        state.previous(today)
        assertEquals(yesterday, state.day(today))
        state.previous(today)
        assertEquals(LocalDate(2026, 12, 22), state.day(today))
        state.next(today)
        assertEquals(yesterday, state.day(today))
        state.next(today)
        assertEquals(today, state.day(today))
        assertNull(state.selectedDay)
        state.next(today)
        assertEquals(today, state.day(today))
        assertNull(state.selectedDay)
    }

    @Test
    fun sheetBackOrderCloseAndLeave() {
        val state = IntakeState()
        assertFalse(state.canGoBack())
        assertFalse(state.back())
        assertTrue(state.canLeaveByBar())

        state.openSheet(
            itemId = "i1",
            day = today,
            time = LocalTime(8, 0),
            amount = "1",
            takenAt = LocalTime(9, 0),
        )
        val sheet = assertNotNull(state.sheet)
        assertEquals("i1", sheet.itemId)
        assertEquals(today, sheet.day)
        assertEquals(LocalTime(8, 0), sheet.time)
        assertEquals("1", sheet.amount)
        assertEquals(LocalTime(9, 0), sheet.takenAt)
        assertFalse(sheet.timeOpen)
        assertTrue(state.canGoBack())
        assertFalse(state.canLeaveByBar())

        // A second open keeps the draft.
        state.changeAmount("2")
        state.openSheet("other", today, LocalTime(10, 0), "5", null)
        assertEquals("i1", state.sheet?.itemId)
        assertEquals("2", state.sheet?.amount)

        state.openTime()
        assertEquals(true, state.sheet?.timeOpen)
        assertTrue(state.back())
        assertEquals(false, state.sheet?.timeOpen)
        assertNotNull(state.sheet)

        state.setTakenAt(LocalTime(11, 30))
        assertEquals(LocalTime(11, 30), state.sheet?.takenAt)
        assertEquals(false, state.sheet?.timeOpen)

        assertTrue(state.back())
        assertNull(state.sheet)
        assertFalse(state.canGoBack())
        assertTrue(state.canLeaveByBar())
        assertFalse(state.back())

        state.previous(today)
        state.openSheet("i1", yesterday, LocalTime(8, 0), "1", LocalTime(7, 0))
        state.openTime()
        state.leave()
        assertNull(state.selectedDay)
        assertNull(state.sheet)
        assertEquals(today, state.day(today))
        assertTrue(state.canLeaveByBar())
    }

    @Test
    fun changeAmountCleansInput() {
        val state = IntakeState()
        state.openSheet("i1", today, LocalTime(8, 0), "1", null)
        state.changeAmount(" 12,3456 кг")
        assertEquals("12,345", state.sheet?.amount)
        state.changeAmount("")
        assertEquals("", state.sheet?.amount)
    }

    @Test
    fun saveAndRestore() {
        val state = IntakeState()
        state.previous(today)
        state.openSheet("i1", yesterday, LocalTime(8, 30), "1,5", LocalTime(9, 45))
        state.openTime()
        state.changeAmount("2,25")
        val saved = with(IntakeState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val restored = assertNotNull(IntakeState.Saver.restore(assertNotNull(saved)))
        assertEquals(yesterday, restored.selectedDay)
        val sheet = assertNotNull(restored.sheet)
        assertEquals("i1", sheet.itemId)
        assertEquals(yesterday, sheet.day)
        assertEquals(LocalTime(8, 30), sheet.time)
        assertEquals("2,25", sheet.amount)
        assertEquals(LocalTime(9, 45), sheet.takenAt)
        assertTrue(sheet.timeOpen)
        assertFalse(restored.saving)
    }

    @Test
    fun oldAppStateListWithoutIntakeGivesNewIntakeState() {
        val state = AppState()
        state.openMenu()
        state.openIntakes()
        assertEquals(AppScreen.Intakes, state.screen)
        assertEquals(listOf("Home", "Home/Menu", "Home/Menu/Intakes"), state.screenPaths)
        state.intake.previous(today)
        state.intake.openSheet("i1", yesterday, LocalTime(8, 0), "1", null)
        state.intake.openTime()

        val saved = with(AppState.Saver) {
            with(SaverScope { true }) { save(state) }
        }
        val savedList = assertNotNull(saved) as List<*>
        val restored = assertNotNull(AppState.Saver.restore(savedList))
        assertEquals(AppScreen.Intakes, restored.screen)
        assertEquals(yesterday, restored.intake.day(today))
        assertEquals("i1", restored.intake.sheet?.itemId)
        assertEquals(true, restored.intake.sheet?.timeOpen)

        val older = assertNotNull(AppState.Saver.restore(savedList.dropLast(1)))
        assertEquals(AppScreen.Intakes, older.screen)
        assertNull(older.intake.selectedDay)
        assertNull(older.intake.sheet)
        assertEquals(today, older.intake.day(today))
    }

    @Test
    fun appStateNavigationFromMenuHomeAndBar() {
        val state = AppState()
        state.openIntakes()
        assertEquals(AppScreen.Intakes, state.screen)
        assertEquals(listOf("Home", "Home/Intakes"), state.screenPaths)

        state.openIntakeSheetForTest()
        assertFalse(state.openHistoryAllowed())
        state.back()
        assertNull(state.intake.sheet)
        state.openHistory()
        assertEquals(AppScreen.History, state.screen)
        state.back()
        assertEquals(AppScreen.Intakes, state.screen)

        state.openMenu()
        assertEquals(AppScreen.Menu, state.screen)
        assertEquals(listOf("Home", "Home/Menu"), state.screenPaths)
        assertNull(state.intake.selectedDay)

        state.openIntakes()
        state.intake.previous(today)
        state.goHome()
        assertEquals(AppScreen.Home, state.screen)
        assertNull(state.intake.selectedDay)
        assertNull(state.intake.sheet)
    }

    private fun AppState.openIntakeSheetForTest() {
        intake.openSheet("i1", today, LocalTime(8, 0), "1", null)
    }

    private fun AppState.openHistoryAllowed(): Boolean {
        openHistory()
        return screen == AppScreen.History
    }
}
