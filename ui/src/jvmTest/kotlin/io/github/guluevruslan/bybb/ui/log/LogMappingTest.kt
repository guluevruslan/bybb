package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.model.SetKind
import io.github.guluevruslan.bybb.core.model.SetValues
import io.github.guluevruslan.bybb.data.LastResult
import io.github.guluevruslan.bybb.data.WorkoutItem
import io.github.guluevruslan.bybb.data.WorkoutSet
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LogMappingTest {
    private val ru = Locale.forLanguageTag("ru")

    private fun logged(setId: String, text: String, warmUp: Boolean = false) =
        LoggedSlotItem(setId = setId, text = text, warmUp = warmUp)

    @Test
    fun startsWithCurrentSetAndNextNumbers() {
        val slots = buildLogSlots(emptyList(), nextWorkingNumber = 1, correctingSetId = null)
        assertEquals(
            listOf(
                LogSlot("1", LogSlotKind.CURRENT),
                LogSlot("2", LogSlotKind.NEXT),
                LogSlot("3", LogSlotKind.NEXT),
                LogSlot("4", LogSlotKind.NEXT),
            ),
            slots,
        )
    }

    @Test
    fun keepsAllLoggedSetsAndAlwaysCurrent() {
        val logged = listOf(
            logged("s1", "50×10"),
            logged("s2", "60×8"),
            logged("s3", "60×8"),
            logged("s4", "62,5×8"),
        )
        val slots = buildLogSlots(logged, nextWorkingNumber = 5, correctingSetId = null)
        assertEquals(
            listOf(
                LogSlot("50×10", LogSlotKind.LOGGED, "s1"),
                LogSlot("60×8", LogSlotKind.LOGGED, "s2"),
                LogSlot("60×8", LogSlotKind.LOGGED, "s3"),
                LogSlot("62,5×8", LogSlotKind.LOGGED, "s4"),
                LogSlot("5", LogSlotKind.CURRENT),
            ),
            slots,
        )
    }

    @Test
    fun mapsZeroToEightLoggedSetsAndPadsNextToAtLeastFour() {
        for (count in 0..8) {
            val logged = (1..count).map { logged("s$it", "60×$it") }
            val slots = buildLogSlots(logged, nextWorkingNumber = count + 1, correctingSetId = null)
            assertEquals(
                (1..count).map { LogSlot("60×$it", LogSlotKind.LOGGED, "s$it") },
                slots.take(count),
                "count=$count logged sets",
            )
            assertEquals(
                LogSlot((count + 1).toString(), LogSlotKind.CURRENT),
                slots[count],
                "count=$count current",
            )
            val expectedTotal = maxOf(count + 1, 4)
            assertEquals(expectedTotal, slots.size, "count=$count total")
            assertEquals(
                ((count + 2)..expectedTotal).map { LogSlot(it.toString(), LogSlotKind.NEXT) },
                slots.drop(count + 1),
                "count=$count next sets",
            )
        }
    }

    @Test
    fun warmUpsAreMarkedAndCurrentUsesNextWorkingNumber() {
        val sets = listOf(
            WorkoutSet("s1", SetValues(weightGrams = 20_000, reps = 10), warmUp = true),
            WorkoutSet("s2", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
        )
        assertEquals(2, nextWorkingSetNumber(sets))
        assertEquals(1, nextWorkingSetNumber(sets.take(1)))

        val logged = listOf(
            logged("s1", "20×10", warmUp = true),
            logged("s2", "60×8"),
        )
        val slots = buildLogSlots(logged, nextWorkingSetNumber(sets), correctingSetId = null)
        assertEquals(
            listOf(
                LogSlot("20×10", LogSlotKind.WARM_UP, "s1"),
                LogSlot("60×8", LogSlotKind.LOGGED, "s2"),
                LogSlot("2", LogSlotKind.CURRENT),
                LogSlot("3", LogSlotKind.NEXT),
            ),
            slots,
        )
    }

    @Test
    fun correctingSetIsMarkedAlsoWhenWarmUpAndCurrentStays() {
        val sets = listOf(
            logged("s1", "20×10", warmUp = true),
            logged("s2", "60×8"),
            logged("s3", "60×8"),
        )
        val warmUp = buildLogSlots(sets, nextWorkingNumber = 3, correctingSetId = "s1")
        assertEquals(LogSlot("20×10", LogSlotKind.CORRECTING, "s1"), warmUp[0])
        assertEquals(LogSlot("60×8", LogSlotKind.LOGGED, "s2"), warmUp[1])
        assertEquals(LogSlot("3", LogSlotKind.CURRENT), warmUp[3])

        val working = buildLogSlots(sets, nextWorkingNumber = 3, correctingSetId = "s3")
        assertEquals(LogSlot("60×8", LogSlotKind.CORRECTING, "s3"), working[2])
        assertEquals(LogSlot("3", LogSlotKind.CURRENT), working.last())
        assertEquals(4, working.size)
    }

    @Test
    fun correctingOneOlderThanLastThreeKeepsItInPlace() {
        val logged = listOf(
            logged("s1", "50×10"),
            logged("s2", "60×8"),
            logged("s3", "60×8"),
            logged("s4", "60×8"),
        )
        val slots = buildLogSlots(logged, nextWorkingNumber = 4, correctingSetId = "s1")
        assertEquals(
            listOf(
                LogSlot("50×10", LogSlotKind.CORRECTING, "s1"),
                LogSlot("60×8", LogSlotKind.LOGGED, "s2"),
                LogSlot("60×8", LogSlotKind.LOGGED, "s3"),
                LogSlot("60×8", LogSlotKind.LOGGED, "s4"),
                LogSlot("4", LogSlotKind.CURRENT),
            ),
            slots,
        )
    }

    @Test
    fun preparedDraftFollowsCoreRuleAndCopiesItemSettings() {
        val item = WorkoutItem(
            id = "item-1",
            exerciseId = "row",
            restSeconds = 90,
            weightStepGrams = 1250,
            prepSeconds = null,
            plannedMinutes = null,
            done = false,
            sets = listOf(
                WorkoutSet("s1", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
            ),
            last = LastResult(
                date = LocalDate(2026, 12, 21),
                sets = listOf(
                    WorkoutSet("l1", SetValues(weightGrams = 60_000, reps = 9), warmUp = false),
                    WorkoutSet("l2", SetValues(weightGrams = 62_500, reps = 7), warmUp = false),
                ),
            ),
        )
        val draft = preparedDraft(item, SetKind.WEIGHT_REPS)
        assertEquals("item-1", draft.itemId)
        assertEquals(SetKind.WEIGHT_REPS, draft.kind)
        assertEquals(1250, draft.weightStepGrams)
        assertEquals(SetValues(weightGrams = 60_000, reps = 7), draft.values)
        assertEquals(false, draft.warmUp)
        assertNull(draft.field)
        assertNull(draft.correction)
    }

    @Test
    fun warmUpButtonIsShownUntilAWorkingSetIsLogged() {
        val draft = draft()
        val warmUp = set("s1", warmUp = true)
        val working = set("s2", warmUp = false)

        // No sets at all.
        assertTrue(showWarmUpButton(emptyList(), draft))
        // Only warm-ups never hide the button.
        assertTrue(showWarmUpButton(listOf(warmUp), draft))
        // A stored working set hides it.
        assertFalse(showWarmUpButton(listOf(working), draft))
        assertFalse(showWarmUpButton(listOf(warmUp, working), draft))

        // A pending working set is part of the effective sets and hides it.
        val pendingItem = item(emptyList())
        val pendingSets = effectiveSetsOf(pendingItem, listOf(working), emptySet())
        assertFalse(showWarmUpButton(pendingSets, draft))

        // A hidden working set is not effective, so the button stays.
        val storedItem = item(listOf(working))
        val visibleSets = effectiveSetsOf(storedItem, emptyList(), setOf("s2"))
        assertTrue(showWarmUpButton(visibleSets, draft))
    }

    @Test
    fun warmUpButtonStaysDuringCorrectionAndWhenWarmUpIsOn() {
        val working = set("s1", warmUp = false)
        val correcting = draft().startCorrection(working)
        assertTrue(showWarmUpButton(listOf(working), correcting))

        val afterStop = draft().afterStop(working, listOf(working), emptyList())
        assertTrue(showWarmUpButton(listOf(working), afterStop))

        val warmUpDraft = draft().toggleWarmUp()
        assertTrue(warmUpDraft.warmUp)
        assertTrue(showWarmUpButton(listOf(working), warmUpDraft))
    }

    private fun set(id: String, warmUp: Boolean) = WorkoutSet(
        id = id,
        values = SetValues(weightGrams = 60_000, reps = 8),
        warmUp = warmUp,
    )

    private fun item(sets: List<WorkoutSet>) = WorkoutItem(
        id = "item-1",
        exerciseId = "row",
        restSeconds = 90,
        weightStepGrams = 2500,
        prepSeconds = null,
        plannedMinutes = null,
        done = false,
        sets = sets,
        last = null,
    )

    private fun draft() = LogDraft(
        itemId = "item-1",
        kind = SetKind.WEIGHT_REPS,
        weightStepGrams = 2500,
        values = SetValues(weightGrams = 60_000, reps = 8),
    )

    @Test
    fun lastTextUsesDateAndWorkingSetsOnly() = withLocale(ru) {
        val last = LastResult(
            date = LocalDate(2026, 12, 21),
            sets = listOf(
                WorkoutSet("l1", SetValues(weightGrams = 20_000, reps = 10), warmUp = true),
                WorkoutSet("l2", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
                WorkoutSet("l3", SetValues(weightGrams = 60_000, reps = 8), warmUp = false),
            ),
        )
        val text = collectText { logLastText(SetKind.WEIGHT_REPS, last, LocalDate(2026, 12, 24)) }
        assertEquals("Прошлый раз, 21 декабря: 60×8, 60×8", text)
        val none = collectText { logLastText(SetKind.WEIGHT_REPS, null, LocalDate(2026, 12, 24)) }
        assertNull(none)
        val warmOnly = collectText {
            logLastText(
                SetKind.WEIGHT_REPS,
                LastResult(LocalDate(2026, 12, 21), last.sets.take(1)),
                LocalDate(2026, 12, 24),
            )
        }
        assertNull(warmOnly)
    }

    private fun collectText(content: @Composable () -> String?): String? {
        var result: String? = null
        var called = false
        val scene = testScene(width = 1, height = 1) {
            result = content()
            called = true
        }
        try {
            scene.frame()
        } finally {
            scene.closeFrames()
        }
        return result.takeIf { called }
    }
}
