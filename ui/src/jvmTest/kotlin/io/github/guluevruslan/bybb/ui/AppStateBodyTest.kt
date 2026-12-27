package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.saveable.SaverScope
import io.github.guluevruslan.bybb.core.body.BodyMetric
import io.github.guluevruslan.bybb.core.body.BodyPart
import io.github.guluevruslan.bybb.core.body.BodyProfile
import io.github.guluevruslan.bybb.core.body.BodyRecord
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.ui.body.BodySheet
import io.github.guluevruslan.bybb.ui.body.BodySheetState
import io.github.guluevruslan.bybb.ui.body.BodyState
import io.github.guluevruslan.bybb.ui.body.bodyEntrySaveValues
import io.github.guluevruslan.bybb.ui.body.bodyMeasureSaveValues
import io.github.guluevruslan.bybb.ui.body.newBodyEntryDraft
import io.github.guluevruslan.bybb.ui.body.newBodyMeasureDraft
import io.github.guluevruslan.bybb.ui.picker.PickerGroup
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppStateBodyTest {
    private val today = LocalDate(2026, 12, 22)

    private fun openBody(state: AppState = AppState()): AppState {
        state.openMenu()
        state.openBody()
        return state
    }

    private fun entry(part: BodyPart) = newBodyEntryDraft(part, today, emptyList(), ',')

    private fun roundTrip(state: AppState): AppState =
        assertNotNull(AppState.Saver.restore(assertNotNull(save(state))))

    private fun save(state: AppState): Any? =
        with(AppState.Saver) {
            with(SaverScope { true }) {
                save(state)
            }
        }

    @Test
    fun bodyPartScreenMapsEveryPartToItsPage() {
        assertEquals(AppScreen.BodyBasics, bodyPartScreen(BodyPart.BASIC))
        assertEquals(AppScreen.BodyComposition, bodyPartScreen(BodyPart.COMPOSITION))
        assertEquals(AppScreen.BodyGirths, bodyPartScreen(BodyPart.GIRTH))
    }

    @Test
    fun eachPartOpensFromBodyAndBackReturnsToBody() {
        for ((part, screen) in listOf(
            BodyPart.BASIC to AppScreen.BodyBasics,
            BodyPart.COMPOSITION to AppScreen.BodyComposition,
            BodyPart.GIRTH to AppScreen.BodyGirths,
        )) {
            val state = openBody()
            state.openBodyPart(part)
            assertEquals(screen, state.screen)
            assertEquals(
                listOf("Home", "Home/Menu", "Home/Menu/Body", "Home/Menu/Body/${screen.name}"),
                state.screenPaths,
            )
            state.back()
            assertEquals(AppScreen.Body, state.screen)
            state.back()
            assertEquals(AppScreen.Menu, state.screen)
        }
    }

    @Test
    fun openBodyPartDoubleTapAndNotFromPartPageKeepsOneScreen() {
        val state = openBody()
        state.openBodyPart(BodyPart.COMPOSITION)
        state.openBodyPart(BodyPart.COMPOSITION)
        assertEquals(AppScreen.BodyComposition, state.screen)
        state.openBodyPart(BodyPart.GIRTH)
        assertEquals(AppScreen.BodyComposition, state.screen)
        assertEquals(
            listOf("Home", "Home/Menu", "Home/Menu/Body", "Home/Menu/Body/BodyComposition"),
            state.screenPaths,
        )
        state.back()
        assertEquals(AppScreen.Body, state.screen)
    }

    @Test
    fun entryOpensFromBodyPencilAndFromItsPartPage() {
        val state = openBody()
        assertNull(state.body.entry)
        state.openBodyEntry(entry(BodyPart.BASIC))
        assertEquals(AppScreen.Body, state.screen)
        assertNull(state.body.entry)

        state.openBodyEntry(entry(BodyPart.COMPOSITION))
        assertEquals(AppScreen.BodyEntry, state.screen)
        assertEquals(BodyPart.COMPOSITION, state.body.entry?.part)
        assertEquals(AppScreen.Body, state.bodyOrigin)
        state.closeBodyEntry()
        assertEquals(AppScreen.Body, state.screen)
        assertNull(state.body.entry)

        state.openBodyPart(BodyPart.GIRTH)
        state.openBodyEntry(entry(BodyPart.COMPOSITION))
        assertEquals(AppScreen.BodyGirths, state.screen)
        assertNull(state.body.entry)

        state.openBodyEntry(entry(BodyPart.GIRTH))
        assertEquals(AppScreen.BodyEntry, state.screen)
        assertEquals(BodyPart.GIRTH, state.body.entry?.part)
        assertEquals(AppScreen.BodyGirths, state.bodyOrigin)
        assertEquals(
            "Home/Menu/Body/BodyGirths/BodyEntry",
            state.screenPaths.last(),
        )
        state.openBodyEntry(entry(BodyPart.GIRTH))
        assertEquals(1, state.screenPaths.count { it.endsWith("BodyEntry") })
        state.closeBodyEntry()
        assertEquals(AppScreen.BodyGirths, state.screen)
        assertNull(state.body.entry)
    }

    @Test
    fun metricOpensOnlyFromAPartPageAndBackReturnsToIt() {
        val state = openBody()
        state.openBodyMetric(BodyMetric.WEIGHT)
        assertEquals(AppScreen.Body, state.screen)
        assertNull(state.body.metric)

        state.openBodyMeasure(newBodyMeasureDraft(BodyMetric.WEIGHT, today, emptyList(), ','))
        assertNull(state.body.measure)

        state.openBodyPart(BodyPart.BASIC)
        state.openBodyMetric(BodyMetric.WEIGHT)
        assertEquals(AppScreen.BodyMetric, state.screen)
        assertEquals(BodyMetric.WEIGHT, state.body.metric)
        assertEquals(AppScreen.BodyBasics, state.bodyOrigin)
        assertEquals(
            "Home/Menu/Body/BodyBasics/BodyMetric:WEIGHT",
            state.screenPaths.last(),
        )
        state.back()
        assertEquals(AppScreen.BodyBasics, state.screen)
        assertNull(state.body.metric)

        state.back()
        assertEquals(AppScreen.Body, state.screen)
        state.openBodyPart(BodyPart.COMPOSITION)
        assertEquals(AppScreen.BodyComposition, state.screen)
        state.openBodyMetric(BodyMetric.FAT)
        assertEquals(AppScreen.BodyMetric, state.screen)
        assertEquals(AppScreen.BodyComposition, state.bodyOrigin)
        state.closeBodyMetric()
        assertEquals(AppScreen.BodyComposition, state.screen)

        val measure = newBodyMeasureDraft(BodyMetric.WEIGHT, today, emptyList(), ',')
        state.openBodyMeasure(measure)
        assertEquals(measure, state.body.measure)
        state.body.closeMeasure()
        assertNull(state.body.measure)
    }

    @Test
    fun sheetsOpenOnlyFromBasicsAndBackClearsThem() {
        val state = openBody()
        state.openBodySheet(BodySheetState.sex(BodyProfile()))
        assertEquals(BodySheet.NONE, state.body.sheet.sheet)

        state.openBodyPart(BodyPart.BASIC)
        state.openBodySheet(BodySheetState.sex(BodyProfile()))
        assertEquals(BodySheet.SEX, state.body.sheet.sheet)
        assertEquals(AppScreen.BodyBasics, state.screen)

        state.back()
        assertEquals(BodySheet.NONE, state.body.sheet.sheet)
        assertEquals(AppScreen.BodyBasics, state.screen)

        state.openBodySheet(BodySheetState.sex(BodyProfile()))
        assertEquals(BodySheet.SEX, state.body.sheet.sheet)
        state.body.closeSheet()
        state.back()
        assertEquals(AppScreen.Body, state.screen)
        assertEquals(BodySheet.NONE, state.body.sheet.sheet)
    }

    @Test
    fun saverRoundTripOnEveryNewScreen() {
        for ((part, screen) in listOf(
            BodyPart.BASIC to AppScreen.BodyBasics,
            BodyPart.COMPOSITION to AppScreen.BodyComposition,
            BodyPart.GIRTH to AppScreen.BodyGirths,
        )) {
            val state = openBody()
            state.openBodyPart(part)
            val restored = roundTrip(state)
            assertEquals(screen, restored.screen)
            assertEquals(
                listOf("Home", "Home/Menu", "Home/Menu/Body", "Home/Menu/Body/${screen.name}"),
                restored.screenPaths,
            )
            restored.back()
            assertEquals(AppScreen.Body, restored.screen)
            restored.back()
            assertEquals(AppScreen.Menu, restored.screen)
        }
        val bodyRestored = roundTrip(openBody())
        assertEquals(AppScreen.Body, bodyRestored.screen)
        assertEquals(listOf("Home", "Home/Menu", "Home/Menu/Body"), bodyRestored.screenPaths)
    }

    @Test
    fun saverRoundTripWithEntryAndMetricOnTop() {
        val withEntry = openBody()
        withEntry.openBodyPart(BodyPart.COMPOSITION)
        withEntry.openBodyEntry(entry(BodyPart.COMPOSITION))
        val entryRestored = roundTrip(withEntry)
        assertEquals(AppScreen.BodyEntry, entryRestored.screen)
        assertEquals(BodyPart.COMPOSITION, entryRestored.body.entry?.part)
        assertEquals(AppScreen.BodyComposition, entryRestored.bodyOrigin)
        assertEquals(
            "Home/Menu/Body/BodyComposition/BodyEntry",
            entryRestored.screenPaths.last(),
        )
        entryRestored.closeBodyEntry()
        assertEquals(AppScreen.BodyComposition, entryRestored.screen)

        val pencilEntry = openBody()
        pencilEntry.openBodyEntry(entry(BodyPart.GIRTH))
        val pencilRestored = roundTrip(pencilEntry)
        assertEquals(AppScreen.BodyEntry, pencilRestored.screen)
        assertEquals(AppScreen.Body, pencilRestored.bodyOrigin)
        pencilRestored.closeBodyEntry()
        assertEquals(AppScreen.Body, pencilRestored.screen)

        val withMetric = openBody()
        withMetric.openBodyPart(BodyPart.BASIC)
        withMetric.openBodyMetric(BodyMetric.WEIGHT)
        val metricRestored = roundTrip(withMetric)
        assertEquals(AppScreen.BodyMetric, metricRestored.screen)
        assertEquals(BodyMetric.WEIGHT, metricRestored.body.metric)
        assertEquals(AppScreen.BodyBasics, metricRestored.bodyOrigin)
        assertEquals(
            "Home/Menu/Body/BodyBasics/BodyMetric:WEIGHT",
            metricRestored.screenPaths.last(),
        )
        metricRestored.back()
        assertEquals(AppScreen.BodyBasics, metricRestored.screen)
    }

    @Test
    fun saverKeepsTheShownTextsAndTheStoredGrams(): Unit {
        val records = listOf(
            BodyRecord(BodyMetric.MUSCLE, today, 80_000),
            BodyRecord(BodyMetric.WEIGHT, today, 68_000),
        )

        val entryState = openBody()
        entryState.openBodyPart(BodyPart.COMPOSITION)
        entryState.openBodyEntry(
            newBodyEntryDraft(BodyPart.COMPOSITION, today, records, ',', WeightUnit.LB),
        )
        val entryDraft = assertNotNull(entryState.body.entry)
        assertEquals("176,4", entryDraft.values[BodyMetric.MUSCLE])
        val entryRestored = assertNotNull(AppState.Saver.restore(assertNotNull(save(entryState))))
        val restoredEntry = assertNotNull(entryRestored.body.entry)
        assertEquals(entryDraft.values, restoredEntry.values)
        assertEquals(entryDraft.opened, restoredEntry.opened)
        assertEquals(entryDraft.saved, restoredEntry.saved)
        // The untouched field still saves the stored grams after the restore.
        assertEquals(
            80_000,
            bodyEntrySaveValues(restoredEntry, WeightUnit.LB)[BodyMetric.MUSCLE],
        )

        val measureState = openBody()
        measureState.openBodyPart(BodyPart.BASIC)
        measureState.openBodyMetric(BodyMetric.WEIGHT)
        measureState.openBodyMeasure(
            newBodyMeasureDraft(BodyMetric.WEIGHT, today, records, ',', WeightUnit.LB),
        )
        val measureDraft = assertNotNull(measureState.body.measure)
        assertEquals("149,9", measureDraft.values[BodyMetric.WEIGHT])
        val measureRestored = assertNotNull(AppState.Saver.restore(assertNotNull(save(measureState))))
        val restoredMeasure = assertNotNull(measureRestored.body.measure)
        assertEquals(measureDraft.opened, restoredMeasure.opened)
        assertEquals(measureDraft.origin, restoredMeasure.origin)
        assertEquals(
            68_000,
            bodyMeasureSaveValues(restoredMeasure, WeightUnit.LB)[BodyMetric.WEIGHT],
        )
    }

    @Test
    fun oldStackWithoutPartPagesOpensAndGoesBackToBody() {
        val metricState = AppState(
            screens = listOf(AppScreen.Home, AppScreen.Settings, AppScreen.Body, AppScreen.BodyMetric),
            name = "",
            color = ProgramColor.MAIN.first(),
            colorSheet = false,
            draftId = 0,
            query = "",
            section = CatalogSection.EXERCISE,
            group = PickerGroup.ALL,
            items = emptyList(),
            sheet = null,
            body = BodyState(metric = BodyMetric.WEIGHT),
        )
        assertEquals(AppScreen.BodyMetric, metricState.screen)
        assertEquals(AppScreen.Body, metricState.bodyOrigin)
        assertEquals(
            listOf(
                "Home",
                "Home/Settings",
                "Home/Settings/Body",
                "Home/Settings/Body/BodyMetric:WEIGHT",
            ),
            metricState.screenPaths,
        )
        val restoredMetric = roundTrip(metricState)
        assertEquals(AppScreen.BodyMetric, restoredMetric.screen)
        assertEquals(BodyMetric.WEIGHT, restoredMetric.body.metric)
        restoredMetric.back()
        assertEquals(AppScreen.Body, restoredMetric.screen)
        restoredMetric.back()
        assertEquals(AppScreen.Settings, restoredMetric.screen)
        restoredMetric.back()
        assertEquals(AppScreen.Home, restoredMetric.screen)

        val entryState = AppState(
            screens = listOf(AppScreen.Home, AppScreen.Settings, AppScreen.Body, AppScreen.BodyEntry),
            name = "",
            color = ProgramColor.MAIN.first(),
            colorSheet = false,
            draftId = 0,
            query = "",
            section = CatalogSection.EXERCISE,
            group = PickerGroup.ALL,
            items = emptyList(),
            sheet = null,
            body = BodyState(entry = entry(BodyPart.GIRTH)),
        )
        assertEquals(AppScreen.BodyEntry, entryState.screen)
        assertEquals(AppScreen.Body, entryState.bodyOrigin)
        val restoredEntry = roundTrip(entryState)
        assertEquals(AppScreen.BodyEntry, restoredEntry.screen)
        assertEquals(BodyPart.GIRTH, restoredEntry.body.entry?.part)
        restoredEntry.closeBodyEntry()
        assertEquals(AppScreen.Body, restoredEntry.screen)

        val bodyOnly = AppState(
            screens = listOf(AppScreen.Home, AppScreen.Settings, AppScreen.Body),
            name = "",
            color = ProgramColor.MAIN.first(),
            colorSheet = false,
            draftId = 0,
            query = "",
            section = CatalogSection.EXERCISE,
            group = PickerGroup.ALL,
            items = emptyList(),
            sheet = null,
        )
        val restoredBody = roundTrip(bodyOnly)
        assertEquals(AppScreen.Body, restoredBody.screen)
        assertTrue(restoredBody.canGoBack)
        restoredBody.openBodyPart(BodyPart.BASIC)
        assertEquals(AppScreen.BodyBasics, restoredBody.screen)
    }
}
