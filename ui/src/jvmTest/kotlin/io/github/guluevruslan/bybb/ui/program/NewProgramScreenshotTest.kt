package io.github.guluevruslan.bybb.ui.program

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.core.settings.NotificationSettings
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewProgramScreenshotTest {
    private val emptyState = NewProgramState(
        name = "",
        color = ProgramColor(0x1F3FD6),
        scheduleText = null,
        items = emptyList(),
    )

    private val itemsState = NewProgramState(
        name = "Ноги дома",
        color = ProgramColor(0xFFC61A),
        scheduleText = "Вт, Сб в 19:00",
        items = listOf(
            NewProgramItem(
                id = "squat",
                name = "Приседание со штангой",
                details = "Отдых 2:30, шаг 2,5 кг",
                move = FigureMove.SQUAT,
            ),
            NewProgramItem(
                id = "plank",
                name = "Планка",
                details = "Отдых 1:00",
                move = FigureMove.PLANK,
            ),
        ),
    )

    private val paletteState = NewProgramState(
        name = "Утро",
        color = ProgramColor(0x1F9FB3),
        scheduleText = null,
        items = emptyList(),
        colorSheet = true,
    )

    private val scheduleRuState = NewProgramState(
        name = "Ноги дома",
        color = ProgramColor(0xFFC61A),
        scheduleText = "Вт, Сб в 19:00",
        items = emptyList(),
    )

    private val scheduleEnState = NewProgramState(
        name = "Home legs",
        color = ProgramColor(0xFFC61A),
        scheduleText = "Tue, Sat at 19:00",
        items = emptyList(),
    )

    private val orderRuState = NewProgramState(
        name = "Ноги и спина",
        color = ProgramColor(0x1F3FD6),
        scheduleText = "Вт, Сб в 19:00",
        items = listOf(
            NewProgramItem(
                id = "squat",
                name = "Приседание со штангой в глубоком диапазоне движения",
                details = "Отдых 2:30, шаг 2,5 кг",
                move = FigureMove.SQUAT,
            ),
            NewProgramItem(
                id = "row",
                name = "Тяга штанги в наклоне одной рукой с упором на скамью",
                details = "Отдых 2:00, шаг 2,5 кг",
                move = FigureMove.ROW,
            ),
            NewProgramItem(
                id = "plank",
                name = "Планка с поднятой рукой и ногой на долгое время",
                details = "Отдых 1:00",
                move = FigureMove.PLANK,
            ),
        ),
    )

    private val orderEnState = NewProgramState(
        name = "Legs and back",
        color = ProgramColor(0x1F3FD6),
        scheduleText = "Tue, Sat at 19:00",
        items = listOf(
            NewProgramItem(
                id = "squat",
                name = "Deep barbell squat with a very long exercise name",
                details = "Rest 2:30, step 2.5 kg",
                move = FigureMove.SQUAT,
            ),
            NewProgramItem(
                id = "row",
                name = "One-arm bent-over barbell row with bench support",
                details = "Rest 2:00, step 2.5 kg",
                move = FigureMove.ROW,
            ),
            NewProgramItem(
                id = "plank",
                name = "Plank with a raised arm and leg for a long time",
                details = "Rest 1:00",
                move = FigureMove.PLANK,
            ),
        ),
    )

    private val longState = NewProgramState(
        name = "Восстановительная тренировка после болезни и больницы",
        color = ProgramColor(0x1F3FD6),
        scheduleText = null,
        items = emptyList(),
    )

    @Composable
    private fun NewProgramContent(state: NewProgramState) {
        NewProgramScreen(
            state = state,
            onBack = {},
            onName = {},
            onColor = {},
            onColorSheet = {},
            onSchedule = {},
            onMove = { _, _ -> },
            onAddItem = {},
            onItem = {},
            onCreate = {},
        )
    }

    @Test
    fun newProgramEmptyRu() = screenshots("new-program-empty-ru") {
        NewProgramContent(emptyState)
    }

    @Test
    fun newProgramItemsRu() = screenshots("new-program-items-ru") {
        NewProgramContent(itemsState)
    }

    @Test
    fun newProgramPaletteRu() = screenshots("new-program-palette-ru") {
        NewProgramContent(paletteState)
    }

    @Test
    fun newProgramEn() = screenshots(
        name = "new-program-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        NewProgramContent(emptyState)
    }

    @Test
    fun newProgramScheduleRu() = screenshots(
        name = "new-program-schedule-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        NewProgramContent(scheduleRuState)
    }

    @Test
    fun newProgramScheduleEn() = screenshots(
        name = "new-program-schedule-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        NewProgramContent(scheduleEnState)
    }

    @Test
    fun newProgramOrderRu() = screenshots("new-program-order-ru") {
        NewProgramContent(orderRuState)
    }

    @Test
    fun newProgramOrderEn() = screenshots(
        name = "new-program-order-en",
        locale = Locale.ENGLISH,
    ) {
        NewProgramContent(orderEnState)
    }

    @Test
    fun newProgramLongRu() = screenshots(
        name = "new-program-long-ru",
        screens = listOf(TestScreen.NARROW, TestScreen.BIG_FONT),
    ) {
        NewProgramContent(longState)
    }

    @Test
    fun newProgramYellowRu() = screenshots(
        name = "new-program-yellow-ru",
        screens = listOf(TestScreen.NORMAL, TestScreen.NORMAL_DARK),
    ) {
        NewProgramContent(scheduleRuState)
    }

    @Test
    fun programNotifyEditorScreens() = screenshots(
        name = "program-notify-editor",
        screens = listOf(
            TestScreen.PHONE360,
            TestScreen.NARROW,
            TestScreen.BIG_FONT,
            TestScreen.NORMAL_DARK,
        ),
    ) {
        NewProgramScreen(
            state = itemsState,
            onBack = {},
            onName = {},
            onColor = {},
            onColorSheet = {},
            onSchedule = {},
            onMove = { _, _ -> },
            onAddItem = {},
            onItem = {},
            onCreate = {},
            notifyDuring = true,
            notifications = NotificationSettings(),
            notificationsEnabled = false,
        )
    }

    @Test
    fun callbacksFire() = withLocale(Locale.forLanguageTag("ru")) {
        val fired = mutableListOf<String>()
        val scene = scene(emptyState, fired)
        try {
            scene.click(100f, 32f)
            val mainColor = scene.nodeByDescription("Цвет 2")
            scene.click(mainColor.center().x, mainColor.center().y)
            val more = scene.nodeByDescription("Другой цвет")
            scene.click(more.center().x, more.center().y)
            val create = scene.nodeByText("Создать программу")
            scene.click(create.center().x, create.center().y)
        } finally {
            scene.closeFrames()
        }
        assertTrue("back" in fired, "Back did not fire: $fired")
        assertTrue("color:${ProgramColor(0xC4232A).rgb}" in fired, "Main color did not fire: $fired")
        assertTrue("sheet:true" in fired, "Rainbow circle did not fire: $fired")
        assertFalse(fired.any { it.startsWith("create") }, "Create fired with an empty name: $fired")
        assertFalse(fired.any { it.startsWith("color:${ProgramColor(0xFFC61A).rgb}") }, "Wrong main color: $fired")

        val namedFired = mutableListOf<String>()
        val namedScene = scene(itemsState, namedFired)
        try {
            val create = namedScene.nodeByText("Создать программу")
            namedScene.click(create.center().x, create.center().y)
        } finally {
            namedScene.closeFrames()
        }
        assertTrue("create" in namedFired, "Create did not fire with a name: $namedFired")

        val itemsFired = mutableListOf<String>()
        val itemsScene = scene(itemsState, itemsFired)
        try {
            val squat = itemsScene.nodeContaining("Приседание со штангой")
            itemsScene.click(squat.center().x, squat.center().y)
            val plank = itemsScene.nodeContaining("Планка")
            itemsScene.click(plank.center().x, plank.center().y)
        } finally {
            itemsScene.closeFrames()
        }
        assertTrue("item:squat" in itemsFired, "Item did not fire: $itemsFired")
        assertTrue("item:plank" in itemsFired, "Row tap did not fire: $itemsFired")
    }

    @Test
    fun colorSheetCallbacks() = withLocale(Locale.forLanguageTag("ru")) {
        val fired = mutableListOf<String>()
        val scene = scene(paletteState, fired)
        try {
            scene.click(195f, 636f)
        } finally {
            scene.closeFrames()
        }
        assertTrue(fired.isEmpty(), "Tap on empty sheet space fired callbacks: $fired")

        val sheetFired = mutableListOf<String>()
        val sheetScene = scene(paletteState, sheetFired)
        try {
            sheetScene.click(43f, 605f)
        } finally {
            sheetScene.closeFrames()
        }
        val firstSheetColor = ProgramColor.MORE[0]
        assertTrue(
            "color:${firstSheetColor.rgb}" in sheetFired,
            "Sheet color did not fire: $sheetFired",
        )
        assertTrue("sheet:false" in sheetFired, "Sheet did not close after choosing a color: $sheetFired")

        val dimFired = mutableListOf<String>()
        val dimScene = scene(paletteState, dimFired)
        try {
            dimScene.click(195f, 200f)
        } finally {
            dimScene.closeFrames()
        }
        assertTrue("sheet:false" in dimFired, "Tap on the dimmed area did not close the sheet: $dimFired")
    }

    @Test
    fun createReachableInLandscape() = withLocale(Locale.forLanguageTag("ru")) {
        val fired = mutableListOf<String>()
        val scene = scene(itemsState, fired, width = 844, height = 390)
        try {
            scene.scrollDown(422f, 200f)
            scene.click(422f, 341f)
        } finally {
            scene.closeFrames()
        }
        assertTrue("create" in fired, "Create did not fire in landscape: $fired")
    }

    @Test
    fun nameVisibleAndCreateReachableWithKeyboard() = withLocale(Locale.forLanguageTag("ru")) {
        val fired = mutableListOf<String>()
        val scene = scene(itemsState, fired, width = 390, height = 380)
        try {
            val image = scene.frame(FRAME_NANO)
            assertTrue(
                image.isColor(Color(0xFFFFC61A).toArgb(), 20..370, 130..240),
                "Name card is not visible with the keyboard open",
            )
            val field = scene.nodeByDescription("Название программы")
            assertTrue(field.boundsInRoot.width > 0f, "Name field is not visible with the keyboard open")
            scene.scrollDown(195f, 200f)
            val create = scene.nodeByText("Создать программу")
            scene.click(create.center().x, create.center().y)
        } finally {
            scene.closeFrames()
        }
        assertTrue("create" in fired, "Create did not fire with the keyboard open: $fired")
    }

    @Test
    fun lastColorReachableAfterScrollInLandscape() = withLocale(Locale.forLanguageTag("ru")) {
        val lastColor = ProgramColor.MORE.last()
        val before = mutableListOf<String>()
        val beforeScene = scene(paletteState, before, width = 844, height = 300)
        try {
            beforeScene.click(679f, 326f)
        } finally {
            beforeScene.closeFrames()
        }
        assertTrue(before.isEmpty(), "Last color was tappable before scrolling: $before")

        val fired = mutableListOf<String>()
        val scene = scene(paletteState, fired, width = 844, height = 300)
        try {
            scene.scrollDown(422f, 200f)
            scene.click(679f, 247f)
        } finally {
            scene.closeFrames()
        }
        assertTrue(
            "color:${lastColor.rgb}" in fired,
            "Last sheet color did not fire in landscape: $fired",
        )
        assertTrue("sheet:false" in fired, "Sheet did not close after choosing a color: $fired")
    }

    private fun ImageComposeScene.nodes(): List<SemanticsNode> {
        val result = mutableListOf<SemanticsNode>()
        fun visit(node: SemanticsNode) {
            result += node
            node.children.forEach(::visit)
        }
        semanticsOwners.forEach { visit(it.rootSemanticsNode) }
        return result
    }

    private fun SemanticsNode.description(): String =
        config.getOrElseNullable(SemanticsProperties.ContentDescription) { null }?.joinToString(" ") ?: ""

    private fun SemanticsNode.text(): String =
        config.getOrElseNullable(SemanticsProperties.Text) { null }?.joinToString(" ") { it.text } ?: ""

    private fun SemanticsNode.center(): Offset = boundsInRoot.center

    private fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.description() == description && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node with description '$description' was not found")

    private fun ImageComposeScene.nodeByText(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            node.text() == text && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node '$text' was not found")

    private fun ImageComposeScene.nodeContaining(text: String): SemanticsNode =
        nodes().firstOrNull { node ->
            text in node.text() && node.boundsInRoot.width > 0f && node.boundsInRoot.height > 0f
        } ?: error("Node containing '$text' was not found")

    private fun ImageComposeScene.scrollDown(x: Float, y: Float, times: Int = 150) {
        repeat(times) {
            sendPointerEvent(
                eventType = PointerEventType.Scroll,
                position = Offset(x, y),
                scrollDelta = Offset(0f, 10f),
            )
            render(FRAME_NANO)
        }
    }

    private fun Image.isColor(color: Int, xRange: IntRange, yRange: IntRange): Boolean =
        Bitmap.makeFromImage(this).use { bitmap ->
            for (y in yRange) {
                for (x in xRange) {
                    if (bitmap.getColor(x, y) == color) return@use true
                }
            }
            false
        }

    private fun scene(
        state: NewProgramState,
        fired: MutableList<String>,
        width: Int = 390,
        height: Int = 844,
    ): ImageComposeScene = testScene(
        width = width,
        height = height,
        density = Density(1f),
    ) {
        BybbTheme(dark = false) {
            NewProgramScreen(
                state = state,
                onBack = { fired += "back" },
                onName = { fired += "name:$it" },
                onColor = { fired += "color:${it.rgb}" },
                onColorSheet = { fired += "sheet:$it" },
                onSchedule = { fired += "schedule" },
                onMove = { from, to -> fired += "move:$from:$to" },
                onAddItem = { fired += "add" },
                onItem = { fired += "item:$it" },
                onCreate = { fired += "create" },
            )
        }
    }.also { scene ->
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
    }
}
