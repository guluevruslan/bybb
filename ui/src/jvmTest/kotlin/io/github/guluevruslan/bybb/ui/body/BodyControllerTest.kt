package io.github.guluevruslan.bybb.ui.body

import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.common.WriteRunner
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BodyControllerTest {
    private val today = LocalDate(2026, 12, 27)
    private val messages = BodyMessages(
        checkMarked = "check marked",
        enterNumber = "enter number",
        saved = "saved",
        measureNumberNeeded = "number needed",
        measureNumberInvalid = "number invalid",
        deleted = "deleted",
    )

    private class FakeBodyActions(
        val gate: CompletableDeferred<Unit>? = null,
        var fail: Boolean = false,
    ) : BodyActions {
        val saves = mutableListOf<Triple<LocalDate, Map<BodyMetric, Int>, LocalDate>>()
        val deletes = mutableListOf<Pair<BodyMetric, LocalDate>>()

        override suspend fun save(day: LocalDate, values: Map<BodyMetric, Int>, today: LocalDate) {
            saves += Triple(day, values, today)
            gate?.await()
            if (fail) error("boom")
        }

        override suspend fun delete(metric: BodyMetric, day: LocalDate) {
            deletes += metric to day
            gate?.await()
            if (fail) error("boom")
        }

        override suspend fun setSex(sex: Sex?) = Unit

        override suspend fun setBirthDate(date: LocalDate?) = Unit

        override suspend fun setHeight(heightMillimetres: Int?) = Unit
    }

    private fun openBody(state: AppState = AppState()): AppState {
        state.openMenu()
        state.openBody()
        return state
    }

    private fun entryDraft(vararg fields: Pair<BodyMetric, String>): BodyEntryDraft {
        var draft = newBodyEntryDraft(BodyPart.COMPOSITION, today, emptyList(), ',')
        for ((metric, text) in fields) {
            draft = bodyEntrySetText(draft, metric, text)
        }
        return draft
    }

    private fun measureDraft(vararg fields: Pair<BodyMetric, String>): BodyMeasureDraft {
        var draft = newBodyMeasureDraft(BodyMetric.FAT, today, emptyList(), ',')
        for ((metric, text) in fields) {
            draft = bodyMeasureSetText(draft, metric, text)
        }
        return draft
    }

    @Test
    fun entryWithWrongNumberShowsCheckMarkedAndWritesNothing() {
        runTest {
            val state = openBody()
            val draft = entryDraft(BodyMetric.FAT to "999")
            state.openBodyEntry(draft)
            val actions = FakeBodyActions()
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = BodyController(
                state = state,
                actions = { actions },
                writer = WriteRunner(scope, Mutex(), onFailed = {}),
                messages = { messages },
                showMessage = { shown += it },
                today = { today },
                unit = { WeightUnit.KG },
                records = { emptyList() },
            )
            controller.saveEntry(draft)
            advanceUntilIdle()
            assertEquals(listOf(messages.checkMarked), shown)
            assertTrue(actions.saves.isEmpty())
            assertNotNull(state.body.entry)
        }
    }

    @Test
    fun emptyEntryShowsEnterNumberAndWritesNothing() {
        runTest {
            val state = openBody()
            val draft = entryDraft()
            state.openBodyEntry(draft)
            val actions = FakeBodyActions()
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = BodyController(
                state = state,
                actions = { actions },
                writer = WriteRunner(scope, Mutex(), onFailed = {}),
                messages = { messages },
                showMessage = { shown += it },
                today = { today },
                unit = { WeightUnit.KG },
                records = { emptyList() },
            )
            controller.saveEntry(draft)
            advanceUntilIdle()
            assertEquals(listOf(messages.enterNumber), shown)
            assertTrue(actions.saves.isEmpty())
            assertNotNull(state.body.entry)
        }
    }

    @Test
    fun measureWithoutNumberAndWithWrongNumberShowMessageAndWriteNothing() {
        runTest {
            val state = openBody()
            state.openBodyPart(BodyPart.COMPOSITION)
            val actions = FakeBodyActions()
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = BodyController(
                state = state,
                actions = { actions },
                writer = WriteRunner(scope, Mutex(), onFailed = {}),
                messages = { messages },
                showMessage = { shown += it },
                today = { today },
                unit = { WeightUnit.KG },
                records = { emptyList() },
            )
            val empty = measureDraft()
            state.openBodyMeasure(empty)
            controller.saveMeasure(empty)
            advanceUntilIdle()
            assertEquals(listOf(messages.measureNumberNeeded), shown)
            assertTrue(actions.saves.isEmpty())
            assertNotNull(state.body.measure)

            state.body.closeMeasure()
            val wrong = measureDraft(BodyMetric.FAT to "999")
            state.openBodyMeasure(wrong)
            controller.saveMeasure(wrong)
            advanceUntilIdle()
            assertEquals(
                listOf(messages.measureNumberNeeded, messages.measureNumberInvalid),
                shown,
            )
            assertTrue(actions.saves.isEmpty())
            assertNotNull(state.body.measure)
        }
    }

    @Test
    fun savedEntryClosesItAndStillSendsMessageAfterUserLeaves() {
        runTest {
            val state = openBody()
            val draft = entryDraft(BodyMetric.FAT to "20")
            state.openBodyEntry(draft)
            val actions = FakeBodyActions()
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = BodyController(
                state = state,
                actions = { actions },
                writer = WriteRunner(scope, Mutex(), onFailed = {}),
                messages = { messages },
                showMessage = { shown += it },
                today = { today },
                unit = { WeightUnit.KG },
                records = { emptyList() },
            )
            controller.saveEntry(draft)
            advanceUntilIdle()
            assertNull(state.body.entry)
            assertEquals(AppScreen.Body, state.screen)
            assertEquals(listOf(messages.saved), shown)
            assertEquals(
                listOf(Triple(today, mapOf(BodyMetric.FAT to 200), today)),
                actions.saves,
            )

            val secondState = openBody()
            val secondDraft = entryDraft(BodyMetric.FAT to "20")
            secondState.openBodyEntry(secondDraft)
            val gate = CompletableDeferred<Unit>()
            val secondActions = FakeBodyActions(gate)
            val secondShown = mutableListOf<String>()
            val secondScope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val secondController = BodyController(
                state = secondState,
                actions = { secondActions },
                writer = WriteRunner(secondScope, Mutex(), onFailed = {}),
                messages = { messages },
                showMessage = { secondShown += it },
                today = { today },
                unit = { WeightUnit.KG },
                records = { emptyList() },
            )
            secondController.saveEntry(secondDraft)
            runCurrent()
            assertEquals(1, secondActions.saves.size)
            secondState.closeBodyEntry()
            secondState.openBodyPart(BodyPart.COMPOSITION)
            val otherSheet = measureDraft()
            secondState.openBodyMeasure(otherSheet)
            gate.complete(Unit)
            advanceUntilIdle()
            assertNull(secondState.body.entry)
            assertEquals(AppScreen.BodyComposition, secondState.screen)
            assertSame(otherSheet, secondState.body.measure)
            assertEquals(listOf(messages.saved), secondShown)
        }
    }

    @Test
    fun savedMeasureKeepsAnotherOpenDraft() {
        runTest {
            val otherMetric = bodyMeasureSetText(
                newBodyMeasureDraft(BodyMetric.WATER, today, emptyList(), ','),
                BodyMetric.WATER,
                "50",
            )
            val otherDay = measureDraft(BodyMetric.FAT to "20").copy(
                day = LocalDate(2026, 12, 26),
            )
            val replacements = listOf(otherMetric, otherDay)
            for (replacement in replacements) {
                val state = openBody()
                state.openBodyPart(BodyPart.COMPOSITION)
                val draft = measureDraft(BodyMetric.FAT to "20")
                state.openBodyMeasure(draft)
                val gate = CompletableDeferred<Unit>()
                val actions = FakeBodyActions(gate)
                val shown = mutableListOf<String>()
                val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
                val controller = BodyController(
                    state = state,
                    actions = { actions },
                    writer = WriteRunner(scope, Mutex(), onFailed = {}),
                    messages = { messages },
                    showMessage = { shown += it },
                    today = { today },
                    unit = { WeightUnit.KG },
                    records = { emptyList() },
                )
                controller.saveMeasure(draft)
                runCurrent()
                assertEquals(1, actions.saves.size)
                state.body.changeMeasure(replacement)
                gate.complete(Unit)
                advanceUntilIdle()
                assertSame(replacement, state.body.measure)
                assertEquals(listOf(messages.saved), shown)
            }
        }
    }

    @Test
    fun deleteClosesSheetAndMetricPageOnlyWhenLastRecordIsGone() {
        runTest {
            val day = LocalDate(2026, 12, 20)
            val earlier = LocalDate(2026, 12, 19)
            for ((records, expectPageClosed) in listOf(
                listOf(BodyRecord(BodyMetric.WEIGHT, day, 70_000)) to true,
                listOf(
                    BodyRecord(BodyMetric.WEIGHT, day, 70_000),
                    BodyRecord(BodyMetric.WEIGHT, earlier, 71_000),
                ) to false,
            )) {
                val state = openBody()
                state.openBodyPart(BodyPart.BASIC)
                state.openBodyMetric(BodyMetric.WEIGHT)
                val draft = newBodyMeasureEdit(BodyMetric.WEIGHT, day, records, ',')
                state.openBodyMeasure(draft)
                val actions = FakeBodyActions()
                val shown = mutableListOf<String>()
                val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
                val controller = BodyController(
                    state = state,
                    actions = { actions },
                    writer = WriteRunner(scope, Mutex(), onFailed = {}),
                    messages = { messages },
                    showMessage = { shown += it },
                    today = { today },
                    unit = { WeightUnit.KG },
                    records = { records },
                )
                controller.deleteMeasure(draft)
                advanceUntilIdle()
                assertEquals(listOf(BodyMetric.WEIGHT to day), actions.deletes)
                assertNull(state.body.measure)
                assertEquals(listOf(messages.deleted), shown)
                if (expectPageClosed) {
                    assertEquals(AppScreen.BodyBasics, state.screen)
                    assertNull(state.body.metric)
                } else {
                    assertEquals(AppScreen.BodyMetric, state.screen)
                    assertEquals(BodyMetric.WEIGHT, state.body.metric)
                }
            }
        }
    }

    @Test
    fun deleteDuringRunningSaveDoesNothing() {
        runTest {
            val day = LocalDate(2026, 12, 20)
            val records = listOf(BodyRecord(BodyMetric.WEIGHT, day, 70_000))
            val state = openBody()
            state.openBodyPart(BodyPart.BASIC)
            state.openBodyMetric(BodyMetric.WEIGHT)
            val draft = newBodyMeasureEdit(BodyMetric.WEIGHT, day, records, ',')
            state.openBodyMeasure(draft)
            val gate = CompletableDeferred<Unit>()
            val actions = FakeBodyActions(gate)
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = BodyController(
                state = state,
                actions = { actions },
                writer = WriteRunner(scope, Mutex(), onFailed = {}),
                messages = { messages },
                showMessage = { shown += it },
                today = { today },
                unit = { WeightUnit.KG },
                records = { records },
            )
            controller.saveMeasure(draft)
            runCurrent()
            assertEquals(1, actions.saves.size)
            controller.deleteMeasure(draft)
            advanceUntilIdle()
            assertTrue(actions.deletes.isEmpty())
            assertEquals(1, actions.saves.size)
            assertSame(draft, state.body.measure)
            assertTrue(shown.isEmpty())
            gate.complete(Unit)
            advanceUntilIdle()
            assertTrue(actions.deletes.isEmpty())
            assertNull(state.body.measure)
            assertEquals(listOf(messages.saved), shown)
        }
    }

    @Test
    fun failedWriteCallsOnFailedOnceKeepsDraftAndNextSaveWorks() {
        runTest {
            val state = openBody()
            val draft = entryDraft(BodyMetric.FAT to "20")
            state.openBodyEntry(draft)
            val actions = FakeBodyActions(fail = true)
            var failures = 0
            val shown = mutableListOf<String>()
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
            val controller = BodyController(
                state = state,
                actions = { actions },
                writer = WriteRunner(scope, Mutex(), onFailed = { failures += 1 }),
                messages = { messages },
                showMessage = { shown += it },
                today = { today },
                unit = { WeightUnit.KG },
                records = { emptyList() },
            )
            controller.saveEntry(draft)
            advanceUntilIdle()
            assertEquals(1, failures)
            assertEquals(1, actions.saves.size)
            assertTrue(shown.isEmpty())
            assertEquals(AppScreen.BodyEntry, state.screen)
            assertSame(draft, state.body.entry)

            actions.fail = false
            controller.saveEntry(draft)
            advanceUntilIdle()
            assertEquals(1, failures)
            assertEquals(2, actions.saves.size)
            assertEquals(listOf(messages.saved), shown)
            assertEquals(AppScreen.Body, state.screen)
            assertNull(state.body.entry)
        }
    }
}
