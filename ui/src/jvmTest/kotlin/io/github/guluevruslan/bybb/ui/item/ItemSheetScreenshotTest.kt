package io.github.guluevruslan.bybb.ui.item

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.core.figure.FigureMove
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.TestScreen
import io.github.guluevruslan.bybb.ui.testing.click
import io.github.guluevruslan.bybb.ui.testing.screenshot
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ItemSheetScreenshotTest {
    private val ru = Locale.forLanguageTag("ru")
    private val rowDraft = ItemDraft(exerciseId = "row", kind = ItemKind.WEIGHT)
    private val timedDraft = ItemDraft(exerciseId = "plank", kind = ItemKind.TIMED)
    private val activityDraft = ItemDraft(exerciseId = "yoga", kind = ItemKind.ACTIVITY)

    private val dimOverBackground: Int = blendOver(
        fg = Color(0xFF17181A).copy(alpha = 0.6f),
        bg = LightBybbColors.background,
    )

    @Composable
    private fun Sheet(
        name: String,
        move: FigureMove,
        draft: ItemDraft,
        saveText: String,
        onHow: (() -> Unit)? = null,
        removeText: String? = null,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BybbTheme.colors.background),
        ) {
            ItemSheet(
                name = name,
                move = move,
                draft = draft,
                saveText = saveText,
                onDraft = {},
                onSave = {},
                onClose = {},
                onHow = onHow,
                removeText = removeText,
            )
        }
    }

    @Test
    fun itemWeightRu() = screenshots("item-weight-ru") {
        Sheet(
            name = "Тяга штанги в наклоне",
            move = FigureMove.ROW,
            draft = rowDraft,
            saveText = "Добавить в программу",
            onHow = {},
        )
    }

    @Test
    fun itemOwnRu() = screenshots("item-own-ru") {
        Sheet(
            name = "Тяга штанги в наклоне",
            move = FigureMove.ROW,
            draft = rowDraft.withOwnStep("1,5"),
            saveText = "Добавить в программу",
            onHow = {},
        )
    }

    @Test
    fun itemTimedRu() = screenshots("item-timed-ru") {
        Sheet(
            name = "Планка",
            move = FigureMove.PLANK,
            draft = timedDraft,
            saveText = "Добавить в программу",
            onHow = {},
        )
    }

    @Test
    fun itemActivityRu() = screenshots("item-activity-ru") {
        Sheet(
            name = "Йога",
            move = FigureMove.YOGA,
            draft = activityDraft,
            saveText = "Добавить в программу",
        )
    }

    @Test
    fun itemEditRu() = screenshots("item-edit-ru") {
        Sheet(
            name = "Тяга штанги в наклоне",
            move = FigureMove.ROW,
            draft = rowDraft,
            saveText = "Сохранить",
            onHow = {},
            removeText = "Убрать из программы",
        )
    }

    @Test
    fun itemRestOffRu() = screenshot(
        fileName = "item-rest-off-ru.png",
        width = 390,
        height = 844,
    ) {
        Sheet(
            name = "Тяга штанги в наклоне",
            move = FigureMove.ROW,
            draft = rowDraft.withRestTimer(false),
            saveText = "Добавить в программу",
            onHow = {},
        )
    }

    @Test
    fun itemRestOffDarkRu() = screenshot(
        fileName = "item-rest-off-dark-ru.png",
        width = 390,
        height = 844,
        dark = true,
    ) {
        Sheet(
            name = "Тяга штанги в наклоне",
            move = FigureMove.ROW,
            draft = rowDraft.withRestTimer(false),
            saveText = "Добавить в программу",
            onHow = {},
        )
    }

    @Test
    fun itemOwnEmptyRu() = screenshots(
        name = "item-own-empty-ru",
        screens = listOf(TestScreen.NORMAL),
    ) {
        Sheet(
            name = "Тяга штанги в наклоне",
            move = FigureMove.ROW,
            draft = rowDraft.withOwnStep(""),
            saveText = "Добавить в программу",
            onHow = {},
        )
    }

    private class ItemScene(
        val scene: ImageComposeScene,
        val draft: MutableState<ItemDraft>,
        val fired: MutableList<String>,
    ) {
        var frame: Long = FRAME_NANO
    }

    private fun itemScene(
        initial: ItemDraft,
        width: Int = 390,
        height: Int = 844,
    ): ItemScene = itemScene(mutableStateOf(initial), mutableListOf(), width, height)

    private fun itemScene(
        draft: MutableState<ItemDraft>,
        fired: MutableList<String>,
        width: Int = 390,
        height: Int = 844,
    ): ItemScene {
        val scene = testScene(width, height, Density(1f)) {
            BybbTheme(dark = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BybbTheme.colors.background),
                ) {
                    ItemSheet(
                        name = "Тяга штанги в наклоне",
                        move = FigureMove.ROW,
                        draft = draft.value,
                        saveText = "Добавить в программу",
                        onDraft = { draft.value = it },
                        onSave = { fired += "save" },
                        onClose = { fired += "close" },
                        onHow = { fired += "how" },
                    )
                }
            }
        }
        scene.frame(FRAME_NANO)
        scene.frame(FRAME_NANO)
        return ItemScene(scene, draft, fired)
    }

    private fun ItemScene.tap(x: Int, y: Int, expectedColor: Int, what: String) {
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
    fun restPlusTwice() = withLocale(ru) {
        val draft = mutableStateOf(rowDraft)
        val fired = mutableListOf<String>()
        val first = itemScene(draft, fired)
        try {
            first.tap(345, 627, LightBybbColors.text.toArgb(), "Rest plus icon")
        } finally {
            first.scene.closeFrames()
        }
        assertEquals(100, draft.value.restSeconds, "Rest plus should go to the next 10 seconds")
        val second = itemScene(draft, fired)
        try {
            second.tap(345, 627, LightBybbColors.text.toArgb(), "Rest plus icon")
        } finally {
            second.scene.closeFrames()
        }
        assertEquals(110, draft.value.restSeconds, "Rest plus twice should give 110 seconds")
    }

    @Test
    fun tapStepFive() = withLocale(ru) {
        val s = itemScene(rowDraft)
        try {
            s.tap(300, 706, LightBybbColors.field.toArgb(), "Step 5 button")
            assertEquals(5000, s.draft.value.stepGrams, "Tapping step 5 should set 5000 grams")
            assertTrue(s.draft.value.ownStep == null, "Tapping a preset step should clear own step")
        } finally {
            s.scene.closeFrames()
        }
    }

    @Test
    fun tapOwnClearsStepAndDisablesSave() = withLocale(ru) {
        val s = itemScene(rowDraft)
        try {
            s.tap(350, 706, LightBybbColors.field.toArgb(), "Own step button")
            assertEquals("", s.draft.value.ownStep, "Tapping Own should set an empty own step")
            assertFalse(s.draft.value.canSave, "Empty own step should disable saving")
            s.tap(195, 772, LightBybbColors.field.toArgb(), "Disabled Save button")
            assertFalse("save" in s.fired, "Save fired with an empty own step: ${s.fired}")
        } finally {
            s.scene.closeFrames()
        }
    }

    @Test
    fun tapDimCloses() = withLocale(ru) {
        val s = itemScene(rowDraft)
        try {
            s.tap(195, 100, dimOverBackground, "Dimmed area")
            assertTrue("close" in s.fired, "Tapping the dimmed area did not close the sheet: ${s.fired}")
            assertFalse("save" in s.fired, "Save fired on the dimmed area: ${s.fired}")
        } finally {
            s.scene.closeFrames()
        }
    }

    @Test
    fun tapEmptySheetSpaceDoesNothing() = withLocale(ru) {
        val s = itemScene(rowDraft)
        try {
            s.tap(8, 500, LightBybbColors.sheet.toArgb(), "Empty sheet space")
            assertTrue(s.fired.isEmpty(), "Tap on empty sheet space fired callbacks: ${s.fired}")
            assertEquals(rowDraft, s.draft.value, "Tap on empty sheet space changed the draft")
        } finally {
            s.scene.closeFrames()
        }
    }

    @Test
    fun saveReachableInLandscape() = withLocale(ru) {
        val s = itemScene(rowDraft, width = 844, height = 390)
        try {
            s.scene.scrollDown(422f, 200f)
            s.tap(180, 341, LightBybbColors.primaryFill.toArgb(), "Save button in landscape")
            assertTrue("save" in s.fired, "Save did not fire in landscape: ${s.fired}")
        } finally {
            s.scene.closeFrames()
        }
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
