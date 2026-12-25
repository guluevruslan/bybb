package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.ui.components.MenuAction
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.LightBybbColors
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProgramScreenshotTest {
    private val ru = Locale.forLanguageTag("ru")

    private val items = listOf(
        NewProgramItem(
            id = "pullup",
            name = "Подтягивания",
            details = "Отдых 2:00",
            move = FigureMove.PULLUP,
        ),
        NewProgramItem(
            id = "row",
            name = "Тяга штанги в наклоне",
            details = "Отдых 2:00, шаг 2,5 кг",
            move = FigureMove.ROW,
        ),
        NewProgramItem(
            id = "dumbbell",
            name = "Тяга гантели одной рукой",
            details = "Отдых 1:30, шаг 2,5 кг",
            move = FigureMove.CABLEROW,
        ),
        NewProgramItem(
            id = "plank",
            name = "Планка",
            details = "Отдых 1:00",
            move = FigureMove.PLANK,
        ),
        NewProgramItem(
            id = "stretch",
            name = "Растяжка",
            details = "5 мин",
            move = FigureMove.STRETCH,
        ),
    )

    private val ruState = ProgramState(
        name = "Спина",
        color = ProgramColor(0x1F3FD6),
        countText = "5 упражнений",
        scheduleText = "Вт, Сб в 19:00",
        items = items,
        start = ProgramStart.READY,
    )

    private val longState = ProgramState(
        name = "Восстановительная тренировка после болезни",
        color = ProgramColor(0x17181A),
        countText = "4 упражнения",
        scheduleText = "Каждый день в 19:00",
        items = items.take(4),
        start = ProgramStart.RUNNING_OTHER,
        runningName = "Ноги",
    )

    private val emptyState = ProgramState(
        name = "Ноги",
        color = ProgramColor(0xFFC61A),
        countText = "Упражнений пока нет",
        scheduleText = "Не задано",
        items = emptyList(),
        start = ProgramStart.EMPTY,
    )

    private val enState = ProgramState(
        name = "Back",
        color = ProgramColor(0x1F3FD6),
        countText = "4 exercises, 1 activity",
        scheduleText = "Tue, Sat at 19:00",
        items = items.take(4),
        start = ProgramStart.READY,
    )

    private val dimOverBackground: Int = blendOver(
        fg = Color(0xFF17181A).copy(alpha = 0.6f),
        bg = LightBybbColors.background,
    )

    @Composable
    private fun ProgramContent(state: ProgramState) {
        ProgramScreen(
            state = state,
            onBack = {},
            onMenu = {},
            onEdit = {},
            onSchedule = {},
            onItem = {},
            onAddItem = {},
            onStart = {},
            onResume = {},
        )
    }

    @Composable
    private fun MenuOverProgram(state: ProgramState, asking: Boolean) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            ProgramScreen(
                state = state,
                onBack = {},
                onMenu = {},
                onEdit = {},
                onSchedule = {},
                onItem = {},
                onAddItem = {},
                onStart = {},
                onResume = {},
            )
            MenuSheet(
                title = "Программа «Спина»",
                actions = listOf(MenuAction("Создать копию", {})),
                danger = "Удалить программу",
                question = "Удалить программу «Спина»?",
                note = "Прошлые тренировки останутся в истории.",
                confirm = "Удалить",
                asking = asking,
                onAsk = {},
                onConfirm = {},
                onClose = {},
            )
        }
    }

    @Test
    fun programRu() = screenshots("program-ru") {
        ProgramContent(ruState)
    }

    @Test
    fun programLongRu() = screenshots("program-long-ru") {
        ProgramContent(longState)
    }

    @Test
    fun programMenuRu() = screenshots("program-menu-ru") {
        MenuOverProgram(ruState, asking = false)
    }

    @Test
    fun programDeleteRu() = screenshots("program-delete-ru") {
        MenuOverProgram(ruState, asking = true)
    }

    @Test
    fun programEmptyRu() = screenshots(
        name = "program-empty-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        ProgramContent(emptyState)
    }

    @Test
    fun programEn() = screenshots(
        name = "program-en",
        locale = Locale.ENGLISH,
        screens = listOf(TestScreen.NORMAL),
    ) {
        ProgramContent(enState)
    }

    private class TapScene(
        val scene: ImageComposeScene,
        val fired: MutableList<String>,
    ) {
        var frame: Long = FRAME_NANO
    }

    private fun screenScene(
        state: ProgramState,
        fired: MutableList<String>,
        width: Int = 390,
        height: Int = 844,
    ): TapScene {
        val scene = testScene(width, height, Density(1f)) {
            BybbTheme(dark = false) {
                ProgramScreen(
                    state = state,
                    onBack = { fired += "back" },
                    onMenu = { fired += "menu" },
                    onEdit = { fired += "edit" },
                    onSchedule = { fired += "schedule" },
                    onItem = { fired += "item:$it" },
                    onAddItem = { fired += "add" },
                    onStart = { fired += "start" },
                    onResume = { fired += "resume" },
                )
            }
        }
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
        return TapScene(scene, fired)
    }

    private fun menuScene(
        asking: Boolean,
        fired: MutableList<String>,
    ): TapScene {
        val scene = testScene(390, 844, Density(1f)) {
            BybbTheme(dark = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BybbTheme.colors.background),
                ) {
                    MenuSheet(
                        title = "Программа «Спина»",
                        actions = listOf(MenuAction("Создать копию") { fired += "action" }),
                        danger = "Удалить программу",
                        question = "Удалить программу «Спина»?",
                        note = "Прошлые тренировки останутся в истории.",
                        confirm = "Удалить",
                        asking = asking,
                        onAsk = { fired += "ask" },
                        onConfirm = { fired += "confirm" },
                        onClose = { fired += "close" },
                    )
                }
            }
        }
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
        return TapScene(scene, fired)
    }

    private fun TapScene.tap(x: Int, y: Int, expectedColor: Int, what: String) {
        val image = scene.frame(frame)
        assertPixel(image, x, y, expectedColor, what)
        scene.click(x.toFloat(), y.toFloat()) { it.frame(frame) }
        repeat(2) {
            frame += 50_000_000L
            scene.frame(frame)
        }
    }

    private fun assertPixel(image: Image, x: Int, y: Int, expected: Int, what: String) {
        val actual = Bitmap.makeFromImage(image).use { it.getColor(x, y) } and 0xFFFFFF
        val want = expected and 0xFFFFFF
        assertEquals(
            want,
            actual,
            "$what: expected #${want.hex()} at ($x,$y) but found #${actual.hex()}",
        )
    }

    private fun Int.hex(): String = toString(16).padStart(6, '0')

    private fun blendOver(fg: Color, bg: Color): Int {
        fun channel(f: Float, b: Float): Int =
            (f * fg.alpha + b * (1f - fg.alpha)).times(255f).roundToInt().coerceIn(0, 255)
        val r = channel(fg.red, bg.red)
        val g = channel(fg.green, bg.green)
        val b = channel(fg.blue, bg.blue)
        return (r shl 16) or (g shl 8) or b
    }

    @Test
    fun screenCallbacksFire() = withLocale(ru) {
        val menuFired = mutableListOf<String>()
        val menuScene = screenScene(ruState, menuFired)
        try {
            menuScene.tap(377, 34, LightBybbColors.background.toArgb(), "Menu button")
        } finally {
            menuScene.scene.closeFrames()
        }
        assertEquals(listOf("menu"), menuFired, "Menu button should fire only onMenu")

        val backFired = mutableListOf<String>()
        val backScene = screenScene(ruState, backFired)
        try {
            backScene.tap(15, 34, LightBybbColors.background.toArgb(), "Back button")
        } finally {
            backScene.scene.closeFrames()
        }
        assertEquals(listOf("back"), backFired, "Back should fire only onBack")

        val editFired = mutableListOf<String>()
        val editScene = screenScene(ruState, editFired)
        try {
            editScene.tap(300, 140, LightBybbColors.field.toArgb(), "Edit button")
        } finally {
            editScene.scene.closeFrames()
        }
        assertEquals(listOf("edit"), editFired, "Edit did not fire: $editFired")

        val scheduleFired = mutableListOf<String>()
        val scheduleScene = screenScene(ruState, scheduleFired)
        try {
            scheduleScene.tap(300, 220, LightBybbColors.field.toArgb(), "Schedule row")
        } finally {
            scheduleScene.scene.closeFrames()
        }
        assertEquals(listOf("schedule"), scheduleFired, "Schedule row did not fire: $scheduleFired")

        val itemFired = mutableListOf<String>()
        val itemScene = screenScene(ruState, itemFired)
        try {
            itemScene.tap(82, 285, LightBybbColors.background.toArgb(), "First item row")
        } finally {
            itemScene.scene.closeFrames()
        }
        assertEquals(listOf("item:pullup"), itemFired, "Item row did not fire: $itemFired")

        val addFired = mutableListOf<String>()
        val addScene = screenScene(ruState, addFired)
        try {
            addScene.tap(44, 659, LightBybbColors.background.toArgb(), "Add exercise action")
        } finally {
            addScene.scene.closeFrames()
        }
        assertEquals(listOf("add"), addFired, "Add action did not fire: $addFired")

        val startFired = mutableListOf<String>()
        val startScene = screenScene(ruState, startFired)
        try {
            startScene.tap(60, 795, LightBybbColors.primaryFill.toArgb(), "Start button")
        } finally {
            startScene.scene.closeFrames()
        }
        assertEquals(listOf("start"), startFired, "Start did not fire: $startFired")
    }

    @Test
    fun startReachableInLandscape() = withLocale(ru) {
        val fired = mutableListOf<String>()
        val s = screenScene(ruState, fired, width = 844, height = 390)
        try {
            s.scene.scrollDown(422f, 200f)
            s.tap(200, 341, LightBybbColors.primaryFill.toArgb(), "Start button in landscape")
        } finally {
            s.scene.closeFrames()
        }
        assertEquals(listOf("start"), fired, "Start did not fire in landscape: $fired")
    }

    @Test
    fun menuActionsFire() = withLocale(ru) {
        val actionFired = mutableListOf<String>()
        val actionScene = menuScene(asking = false, actionFired)
        try {
            actionScene.tap(300, 738, LightBybbColors.sheet.toArgb(), "Menu action row")
        } finally {
            actionScene.scene.closeFrames()
        }
        assertEquals(listOf("action"), actionFired, "Menu action did not fire: $actionFired")

        val dangerFired = mutableListOf<String>()
        val dangerScene = menuScene(asking = false, dangerFired)
        try {
            dangerScene.tap(300, 793, LightBybbColors.sheet.toArgb(), "Danger row")
        } finally {
            dangerScene.scene.closeFrames()
        }
        assertEquals(listOf("ask"), dangerFired, "Danger row did not fire onAsk: $dangerFired")
    }

    @Test
    fun deleteConfirmAndKeep() = withLocale(ru) {
        val confirmFired = mutableListOf<String>()
        val confirmScene = menuScene(asking = true, confirmFired)
        try {
            confirmScene.tap(60, 728, LightBybbColors.destructiveFill.toArgb(), "Confirm button")
        } finally {
            confirmScene.scene.closeFrames()
        }
        assertEquals(listOf("confirm"), confirmFired, "Confirm did not fire: $confirmFired")

        val keepFired = mutableListOf<String>()
        val keepScene = menuScene(asking = true, keepFired)
        try {
            keepScene.tap(60, 792, LightBybbColors.field.toArgb(), "Keep button")
        } finally {
            keepScene.scene.closeFrames()
        }
        assertEquals(listOf("close"), keepFired, "Keep did not close: $keepFired")

        val dimFired = mutableListOf<String>()
        val dimScene = menuScene(asking = true, dimFired)
        try {
            dimScene.tap(195, 100, dimOverBackground, "Dimmed area")
        } finally {
            dimScene.scene.closeFrames()
        }
        assertTrue("close" in dimFired, "Dim did not close the menu: $dimFired")
        assertTrue("confirm" !in dimFired, "Confirm fired on dim: $dimFired")
    }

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
}
