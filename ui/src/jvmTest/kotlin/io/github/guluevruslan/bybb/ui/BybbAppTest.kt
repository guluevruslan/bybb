package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.catalog.Catalog
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.Program
import io.github.guluevruslan.bybb.data.ProgramItem
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.saveStableScreenshot
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.item.ItemDraft
import io.github.guluevruslan.bybb.ui.item.ItemKind
import io.github.guluevruslan.bybb.ui.item.catalogDetails
import io.github.guluevruslan.bybb.ui.item.itemDetails
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BybbAppTest {
    private val today = LocalDate(2026, 12, 24)
    private val ru = Locale.forLanguageTag("ru")

    private fun program(
        name: String,
        color: ProgramColor = ProgramColor.MAIN.first(),
    ) = Program(
        id = "id-$name",
        name = name,
        color = color,
        schedule = null,
        items = emptyList(),
        lastWorkout = null,
    )

    private class Clock {
        var time = 0L
            private set

        fun render(scene: ImageComposeScene, stepNanos: Long = FRAME_NANOS): Image {
            time += stepNanos
            return scene.render(time)
        }

        fun renderSameTime(scene: ImageComposeScene): Image = scene.render(time)

        fun click(scene: ImageComposeScene, x: Float, y: Float) {
            scene.click(x, y) { render(it) }
        }

        // Renders frames for 300 ms so that a layer change settles before the next tap.
        fun settle(scene: ImageComposeScene) {
            repeat(20) { render(scene) }
        }
    }

    @Test
    fun beforeFirstValueOnlyBackgroundIsShown() = withLocale(ru) {
        val flow = MutableSharedFlow<List<Program>>(replay = 1)
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = AppState(),
                programs = flow,
                createProgram = {},
                today = today,
                dark = false,
            )
        }
        try {
            var image = clock.render(scene)
            repeat(3) { image = clock.render(scene) }
            assertTrue(
                isBackgroundOnly(image),
                "Expected only the background before the first program list value",
            )

            flow.tryEmit(emptyList())
            var sawContent = false
            repeat(20) {
                val next = clock.render(scene)
                if (!isBackgroundOnly(next)) sawContent = true
            }
            assertTrue(sawContent, "First launch card did not appear after the first value")
        } finally {
            scene.close()
        }
    }

    @Test
    fun firstLaunchCreateProgramAddsProgramAndReturnsHome() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val created = mutableListOf<NewProgram>()
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = { draft ->
                    created += draft
                    flow.value = flow.value + program(draft.name, draft.color)
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(state.canGoBack)

            state.name = "  Ноги  "
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }

            assertEquals(1, created.size)
            assertEquals("Ноги", created.single().name)
            assertEquals(ProgramColor.MAIN.first(), created.single().color)
            assertNull(created.single().schedule)
            assertTrue(created.single().items.isEmpty())
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(listOf("Ноги"), flow.value.map { it.name })

            val homeImage = clock.render(scene)
            assertTrue(
                homeImage.hasColor(TileBlue, 16..190, 80..420),
                "Created program tile is not visible on the home screen",
            )
            saveStableScreenshot("app-home-after-create-ru.png") { clock.renderSameTime(scene) }

            // The program card is on the home screen and opens only the message for now.
            clock.settle(scene)
            clock.click(scene, 100f, 250f)
            assertTrue(clock.render(scene).hasMessageBar(), "Program card tap did not show the message")
        } finally {
            scene.close()
        }
    }

    @Test
    fun doubleTapCreatesProgramOnlyOnce() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {
                    calls += 1
                    gate.await()
                    flow.value = listOf(program("Ноги", it.color))
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.name = "Ноги"
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertEquals(1, calls, "Double tap called createProgram more than once")
            assertEquals(AppScreen.NewProgram, state.screen)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Home) break
            }
            assertEquals(AppScreen.Home, state.screen)
            assertEquals(1, calls)
            assertEquals(listOf("Ноги"), flow.value.map { it.name })
        } finally {
            scene.close()
        }
    }

    @Test
    fun colorSheetOpenedDuringSaveDoesNotKeepTheForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {
                    calls += 1
                    gate.await()
                    flow.value = listOf(program("Ноги", it.color))
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            assertEquals(1, calls)
            assertEquals(AppScreen.NewProgram, state.screen)

            state.colorSheet = true
            clock.render(scene)

            gate.complete(Unit)
            for (frame in 0 until 20) {
                clock.render(scene)
                if (state.screen == AppScreen.Home) break
            }
            assertEquals(AppScreen.Home, state.screen)
            assertFalse(state.colorSheet)
            assertFalse(state.canGoBack)
            assertEquals(1, calls)
        } finally {
            scene.close()
        }
    }

    @Test
    fun leavingAndOpeningNewFormDuringSaveKeepsTheNewForm() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val gate = CompletableDeferred<Unit>()
        var calls = 0
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {
                    calls += 1
                    gate.await()
                    flow.value = listOf(program("Ноги", it.color))
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            assertEquals(1, calls)

            state.back()
            clock.render(scene)
            assertEquals(AppScreen.Home, state.screen)
            state.openNewProgram()
            state.name = "Спина"
            clock.render(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            gate.complete(Unit)
            repeat(10) { clock.render(scene) }

            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals("Спина", state.name)
            assertTrue(state.canGoBack)
            assertEquals(1, calls)
        } finally {
            scene.close()
        }
    }

    @Test
    fun failingCreateStaysOnFormWithDraftAndRestartableMessage() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        var calls = 0
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {
                    calls += 1
                    error("Save failed")
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.name = "  Ноги  "
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            repeat(2) { clock.render(scene) }
            assertEquals(1, calls)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals("  Ноги  ", state.name)
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")

            // A new message restarts the three second timer.
            clock.click(scene, 195f, 795f)
            assertEquals(2, calls)
            clock.render(scene, 1_000_000_000L)
            assertTrue(
                clock.render(scene, 1_500_000_000L).hasMessageBar(),
                "Message disappeared before three seconds after restart",
            )
            assertFalse(
                clock.render(scene, 2_000_000_000L).hasMessageBar(),
                "Message did not disappear after three seconds",
            )
        } finally {
            scene.close()
        }
    }

    @Test
    fun messageScreenshot() = withLocale(ru) {
        val flow = MutableStateFlow(listOf(program("Ноги")))
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {},
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 358f, 40f)
            repeat(3) { clock.render(scene) }
            assertTrue(clock.renderSameTime(scene).hasMessageBar(), "Not ready message is not shown")
            saveStableScreenshot("app-message-ru.png") { clock.renderSameTime(scene) }
        } finally {
            scene.close()
        }
    }

    @Test
    fun createProgramWithChosenExercise() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val created = mutableListOf<NewProgram>()
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = { draft ->
                    created += draft
                    flow.value = flow.value + program(draft.name, draft.color)
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)

            // Home -> create.
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            // Choose in the empty form.
            clock.click(scene, 195f, 647f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)

            // Plus at the first row opens the sheet.
            clock.click(scene, 350f, 357f)
            clock.settle(scene)
            assertEquals("row", state.sheet?.exerciseId)
            assertTrue(state.sheetIsNew)
            clock.render(scene)

            // Add to the program.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertNull(state.sheet)
            assertEquals(listOf("row"), state.items.map { it.exerciseId })

            // Done returns to the form.
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)

            state.name = "Ноги"
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }

            assertEquals(1, created.size)
            assertEquals("Ноги", created.single().name)
            assertEquals(
                listOf(ProgramItem("", "row", 90, 2500, null, null)),
                created.single().items,
            )
            assertEquals(AppScreen.Home, state.screen)
            assertTrue(state.items.isEmpty())
        } finally {
            scene.close()
        }
    }

    @Test
    fun itemOpenedInFormCanBeRemoved() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {},
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)

            // Home -> create -> Choose -> plus -> Add -> Done.
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            clock.click(scene, 195f, 647f)
            clock.settle(scene)
            clock.click(scene, 350f, 357f)
            clock.settle(scene)
            clock.render(scene)
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            clock.click(scene, 195f, 795f)
            clock.settle(scene)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("row"), state.items.map { it.exerciseId })

            // Open the item in the form.
            clock.render(scene)
            clock.click(scene, 195f, 636f)
            clock.settle(scene)
            assertEquals("row", state.sheet?.exerciseId)
            assertFalse(state.sheetIsNew)
            clock.render(scene)

            // Remove it.
            clock.click(scene, 195f, 800f)
            assertNull(state.sheet)
            assertTrue(state.items.isEmpty())
            assertEquals(AppScreen.NewProgram, state.screen)
        } finally {
            scene.close()
        }
    }

    @Test
    fun pickerDoneDoubleTapDoesNotCreateProgram() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val created = mutableListOf<NewProgram>()
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = { draft ->
                    created += draft
                    flow.value = flow.value + program(draft.name, draft.color)
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            clock.click(scene, 195f, 647f)
            clock.settle(scene)
            assertEquals(AppScreen.Picker, state.screen)
            state.name = "Ноги"
            state.toggle("row")
            state.saveSheet()
            clock.render(scene)
            assertEquals(listOf("row"), state.items.map { it.exerciseId })

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertTrue(created.isEmpty(), "Double tap on Done created a program")

            clock.settle(scene)
            clock.click(scene, 195f, 795f)
            repeat(5) { clock.render(scene) }
            assertEquals(1, created.size)
            assertEquals("Ноги", created.single().name)
            assertEquals(AppScreen.Home, state.screen)
        } finally {
            scene.close()
        }
    }

    @Test
    fun addDoubleTapKeepsPickerOpen() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {},
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            clock.click(scene, 195f, 647f)
            clock.settle(scene)
            clock.click(scene, 350f, 357f)
            clock.settle(scene)
            assertEquals("row", state.sheet?.exerciseId)

            clock.click(scene, 195f, 795f)
            clock.click(scene, 195f, 795f)
            assertNull(state.sheet)
            assertEquals(listOf("row"), state.items.map { it.exerciseId })
            assertEquals(AppScreen.Picker, state.screen)
        } finally {
            scene.close()
        }
    }

    @Test
    fun failingCreateKeepsItems() = withLocale(ru) {
        val flow = MutableStateFlow(emptyList<Program>())
        var calls = 0
        val state = AppState()
        val clock = Clock()
        val scene = testScene(width = 390, height = 844, density = Density(1f)) {
            BybbApp(
                state = state,
                programs = flow,
                createProgram = {
                    calls += 1
                    error("Save failed")
                },
                today = today,
                dark = false,
            )
        }
        try {
            waitForContent(scene, clock)
            clock.click(scene, 195f, 492f)
            clock.settle(scene)
            state.openPicker()
            clock.render(scene)
            state.toggle("row")
            clock.render(scene)
            state.saveSheet()
            clock.render(scene)
            state.back()
            clock.render(scene)
            clock.settle(scene)
            state.name = "Ноги"
            clock.render(scene)

            clock.click(scene, 195f, 795f)
            repeat(2) { clock.render(scene) }

            assertEquals(1, calls)
            assertEquals(AppScreen.NewProgram, state.screen)
            assertEquals(listOf("row"), state.items.map { it.exerciseId })
            assertTrue(clock.render(scene).hasMessageBar(), "Save error message is not shown")
        } finally {
            scene.close()
        }
    }

    @Test
    fun appPickerSheetRu() = screenshots("app-picker-sheet-ru") {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                openPicker()
                toggle("row")
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        BybbApp(
            state = state,
            programs = flow,
            createProgram = {},
            today = today,
            dark = dark,
        )
    }

    @Test
    fun appPickerSheetEn() = screenshots(
        name = "app-picker-sheet-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                openPicker()
                toggle("row")
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        BybbApp(
            state = state,
            programs = flow,
            createProgram = {},
            today = today,
            dark = dark,
        )
    }

    @Test
    fun appFormItemsRu() = screenshots("app-form-items-ru") {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                name = "Ноги дома"
                for (id in listOf("row", "plank", "yoga")) {
                    toggle(id)
                    saveSheet()
                }
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        BybbApp(
            state = state,
            programs = flow,
            createProgram = {},
            today = today,
            dark = dark,
        )
    }

    @Test
    fun appFormItemsEn() = screenshots(
        name = "app-form-items-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        val dark = BybbTheme.colors == DarkBybbColors
        val state = remember {
            AppState().apply {
                openNewProgram()
                name = "Legs at home"
                for (id in listOf("row", "plank", "yoga")) {
                    toggle(id)
                    saveSheet()
                }
            }
        }
        val flow = remember { MutableStateFlow(emptyList<Program>()) }
        BybbApp(
            state = state,
            programs = flow,
            createProgram = {},
            today = today,
            dark = dark,
        )
    }

    @Test
    fun itemTextsFollowLocale() {
        val row = requireNotNull(Catalog.byId("row"))
        val yoga = requireNotNull(Catalog.byId("yoga"))
        withLocale(Locale.ENGLISH) {
            assertEquals(
                "Rest 1:30, step 2.5 kg",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT)) },
            )
            assertEquals(
                "30 minutes",
                collectText { itemDetails(ItemDraft("yoga", ItemKind.ACTIVITY)) },
            )
            assertEquals("Back, barbell", collectText { catalogDetails(row, "", "en") })
            assertEquals("Activity, by time", collectText { catalogDetails(yoga, "", "en") })
        }
        withLocale(ru) {
            assertEquals(
                "Отдых 1:30, шаг 2,5 кг",
                collectText { itemDetails(ItemDraft("row", ItemKind.WEIGHT)) },
            )
            assertEquals(
                "30 минут",
                collectText { itemDetails(ItemDraft("yoga", ItemKind.ACTIVITY)) },
            )
            assertEquals("Спина, штанга", collectText { catalogDetails(row, "", "ru") })
            assertEquals("Занятие, по времени", collectText { catalogDetails(yoga, "", "ru") })
            assertEquals(
                "Bent-over barbell row",
                collectText { catalogDetails(row, "row", "ru") },
            )
        }
    }

    private fun collectText(content: @Composable () -> String): String {
        var result: String? = null
        val scene = testScene(width = 1, height = 1) {
            result = content()
        }
        try {
            scene.render()
        } finally {
            scene.close()
        }
        return requireNotNull(result) { "Text was not composed" }
    }

    private fun waitForContent(scene: ImageComposeScene, clock: Clock) {
        var content = false
        repeat(20) {
            val image = clock.render(scene)
            if (!isBackgroundOnly(image)) content = true
            if (content) return
        }
        assertTrue(content, "Content did not appear")
    }

    private fun Image.hasMessageBar(): Boolean =
        hasColor(MessageBarColor, 0..width, (height - 145)..(height - 90), step = 1)

    private fun Image.hasColor(
        color: Int,
        xRange: IntRange,
        yRange: IntRange,
        step: Int = 2,
    ): Boolean {
        val bitmap = Bitmap.makeFromImage(this)
        var y = yRange.first
        while (y <= yRange.last) {
            var x = xRange.first
            while (x <= xRange.last) {
                if (bitmap.getColor(x, y) == color) return true
                x += step
            }
            y += step
        }
        return false
    }

    private fun isBackgroundOnly(image: Image): Boolean {
        val colors = sampledColors(image)
        return colors.size == 1 && BackgroundColor in colors
    }

    private fun sampledColors(image: Image): Set<Int> {
        val bitmap = Bitmap.makeFromImage(image)
        val colors = mutableSetOf<Int>()
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                colors += bitmap.getColor(x, y)
                x += 2
            }
            y += 2
        }
        return colors
    }

    private companion object {
        const val FRAME_NANOS = 16_000_000L
        val BackgroundColor = LightBybbColors.background.toArgb()
        val MessageBarColor = LightBybbColors.text.toArgb()
        val TileBlue = 0xFF1F3FD6.toInt()
    }
}
