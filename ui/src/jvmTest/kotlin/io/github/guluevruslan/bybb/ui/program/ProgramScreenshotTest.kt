package io.github.guluevruslan.bybb.ui.program

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.ui.components.MenuAction
import io.github.guluevruslan.bybb.ui.components.MenuSheet
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.center
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.nodeByDescription
import io.github.guluevruslan.bybb.ui.testing.nodeByText
import io.github.guluevruslan.bybb.ui.testing.nodes
import io.github.guluevruslan.bybb.ui.testing.screenshots
import io.github.guluevruslan.bybb.ui.testing.testScene
import io.github.guluevruslan.bybb.ui.testing.text
import io.github.guluevruslan.bybb.ui.testing.valueOrNull
import io.github.guluevruslan.bybb.ui.testing.withLocale
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import java.util.Locale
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

        fun clickNode(node: SemanticsNode) {
            val center = unclippedBounds(node).center
            scene.click(center.x, center.y) { it.frame(frame) }
            repeat(2) {
                frame += 50_000_000L
                scene.frame(frame)
            }
        }

        fun clickByText(text: String) {
            clickNode(scene.nodeByText(text))
        }

        fun clickDescription(description: String) {
            clickNode(scene.nodeByDescription(description))
        }

        fun clickScrolledText(text: String) {
            clickNode(scrollToText(text))
        }

        fun clickDimmedArea() {
            val scrim = scene.nodeByDescription("Закрыть")
            val sheetTop = scrollableBounds().top
            val center = scrim.center()
            scene.click(center.x, sheetTop - 8f) { it.frame(frame) }
            repeat(2) {
                frame += 50_000_000L
                scene.frame(frame)
            }
        }

        private fun nextFrame() {
            frame += 16_000_000L
            scene.frame(frame)
        }

        private fun settle() {
            repeat(10) { nextFrame() }
        }

        private fun laidOut(node: SemanticsNode): Boolean =
            node.size.width > 0 && node.size.height > 0

        private fun unclippedBounds(node: SemanticsNode): Rect {
            val position = node.positionInRoot
            return Rect(
                position.x,
                position.y,
                position.x + node.size.width,
                position.y + node.size.height,
            )
        }

        private fun isInside(node: SemanticsNode, area: Rect): Boolean {
            val bounds = unclippedBounds(node)
            return bounds.width > 0f && bounds.height > 0f &&
                bounds.top >= area.top && bounds.bottom <= area.bottom &&
                bounds.left >= area.left && bounds.right <= area.right
        }

        private fun scrollValue(): Float? =
            scene.nodes().firstOrNull {
                SemanticsProperties.VerticalScrollAxisRange in it.config && laidOut(it)
            }?.config?.valueOrNull(SemanticsProperties.VerticalScrollAxisRange)?.value?.invoke()

        private fun settleScroll(text: String) {
            var previous: Any? = null
            repeat(120) {
                nextFrame()
                val node = scene.nodes().firstOrNull { text in it.text() && laidOut(it) }
                val current: Any = if (node != null) {
                    unclippedBounds(node)
                } else {
                    scrollValue() ?: return
                }
                if (current == previous) return
                previous = current
            }
        }

        private fun scrollToText(text: String): SemanticsNode {
            repeat(120) {
                val viewport = scrollableBounds()
                val node = scene.nodes().firstOrNull {
                    text in it.text() && laidOut(it)
                }
                if (node != null && isInside(node, viewport)) {
                    settle()
                    return node
                }
                val direction = if (node != null && node.positionInRoot.y < viewport.top) -10f else 10f
                val center = viewport.center
                scene.sendPointerEvent(
                    eventType = PointerEventType.Scroll,
                    position = Offset(center.x, center.y),
                    scrollDelta = Offset(0f, direction),
                )
                settleScroll(text)
            }
            error("Text was not scrolled into view: $text")
        }

        private fun scrollableBounds(): Rect {
            val node = scene.nodes().first {
                SemanticsProperties.VerticalScrollAxisRange in it.config &&
                    it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f
            }
            return unclippedBounds(node)
        }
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

    @Test
    fun screenCallbacksFire() = withLocale(ru) {
        val menuFired = mutableListOf<String>()
        val menuScene = screenScene(ruState, menuFired)
        try {
            menuScene.clickDescription("Меню")
        } finally {
            menuScene.scene.closeFrames()
        }
        assertEquals(listOf("menu"), menuFired, "Menu button should fire only onMenu")

        val backFired = mutableListOf<String>()
        val backScene = screenScene(ruState, backFired)
        try {
            backScene.clickByText("Тренировки")
        } finally {
            backScene.scene.closeFrames()
        }
        assertEquals(listOf("back"), backFired, "Back should fire only onBack")

        val editFired = mutableListOf<String>()
        val editScene = screenScene(ruState, editFired)
        try {
            editScene.clickByText("Изменить")
        } finally {
            editScene.scene.closeFrames()
        }
        assertEquals(listOf("edit"), editFired, "Edit did not fire: $editFired")

        val scheduleFired = mutableListOf<String>()
        val scheduleScene = screenScene(ruState, scheduleFired)
        try {
            scheduleScene.clickScrolledText("Расписание")
        } finally {
            scheduleScene.scene.closeFrames()
        }
        assertEquals(listOf("schedule"), scheduleFired, "Schedule row did not fire: $scheduleFired")

        val itemFired = mutableListOf<String>()
        val itemScene = screenScene(ruState, itemFired)
        try {
            itemScene.clickScrolledText("Подтягивания")
        } finally {
            itemScene.scene.closeFrames()
        }
        assertEquals(listOf("item:pullup"), itemFired, "Item row did not fire: $itemFired")

        val addFired = mutableListOf<String>()
        val addScene = screenScene(ruState, addFired)
        try {
            addScene.clickScrolledText("Упражнение или занятие")
        } finally {
            addScene.scene.closeFrames()
        }
        assertEquals(listOf("add"), addFired, "Add action did not fire: $addFired")

        val startFired = mutableListOf<String>()
        val startScene = screenScene(ruState, startFired)
        try {
            startScene.clickByText("Начать тренировку")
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
            s.clickScrolledText("Начать тренировку")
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
            actionScene.clickByText("Создать копию")
        } finally {
            actionScene.scene.closeFrames()
        }
        assertEquals(listOf("action"), actionFired, "Menu action did not fire: $actionFired")

        val dangerFired = mutableListOf<String>()
        val dangerScene = menuScene(asking = false, dangerFired)
        try {
            dangerScene.clickByText("Удалить программу")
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
            confirmScene.clickByText("Удалить")
        } finally {
            confirmScene.scene.closeFrames()
        }
        assertEquals(listOf("confirm"), confirmFired, "Confirm did not fire: $confirmFired")

        val keepFired = mutableListOf<String>()
        val keepScene = menuScene(asking = true, keepFired)
        try {
            keepScene.clickByText("Оставить")
        } finally {
            keepScene.scene.closeFrames()
        }
        assertEquals(listOf("close"), keepFired, "Keep did not close: $keepFired")

        val dimFired = mutableListOf<String>()
        val dimScene = menuScene(asking = true, dimFired)
        try {
            dimScene.clickDimmedArea()
        } finally {
            dimScene.scene.closeFrames()
        }
        assertTrue("close" in dimFired, "Dim did not close the menu: $dimFired")
        assertTrue("confirm" !in dimFired, "Confirm fired on dim: $dimFired")
    }
}
