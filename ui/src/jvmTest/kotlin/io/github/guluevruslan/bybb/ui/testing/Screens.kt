package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.CoroutineDispatcher
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import java.lang.reflect.InvocationTargetException
import java.util.Locale
import javax.swing.SwingUtilities
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertTrue

const val FRAME_NANO = 1_000_000_000L

// Compose keeps its own task queue and runs it in the next render,
// and the tests use no real delays.
class TestThreadDispatcher : CoroutineDispatcher() {
    private val owner = Thread.currentThread()

    override fun isDispatchNeeded(context: CoroutineContext): Boolean =
        Thread.currentThread() !== owner

    override fun dispatch(context: CoroutineContext, block: Runnable) {
    }
}

// Compose's RectManager posts delayed callbacks to Skiko's main dispatcher (the AWT event
// thread) and mutates the same RectList that rendering touches. Running scenes on the test
// thread races with those callbacks ('LayoutNode N not found in RectList'), so every scene
// is created and rendered on the AWT event thread.
fun <T> onUiThread(block: () -> T): T {
    if (SwingUtilities.isEventDispatchThread()) return block()
    var result: Result<T>? = null
    try {
        SwingUtilities.invokeAndWait { result = runCatching(block) }
    } catch (error: InvocationTargetException) {
        throw error.cause ?: error
    }
    return result!!.getOrThrow()
}

fun testScene(
    width: Int,
    height: Int,
    density: Density = Density(1f),
    content: @Composable () -> Unit,
): ImageComposeScene {
    check(SwingUtilities.isEventDispatchThread()) {
        "testScene must be created on the AWT event thread; use onUiThread or withLocale"
    }
    return ImageComposeScene(
        width = width,
        height = height,
        density = density,
        coroutineContext = TestThreadDispatcher(),
        content = content,
    )
}

private val RuLocale = Locale.forLanguageTag("ru")

enum class TestScreen(
    val width: Int,
    val height: Int,
    val fontScale: Float,
    val dark: Boolean,
) {
    NARROW(320, 640, 1f, false),
    NORMAL(390, 844, 1f, false),
    NORMAL_DARK(390, 844, 1f, true),
    LARGE(430, 932, 1f, false),
    LANDSCAPE(844, 390, 1f, false),
    BIG_FONT(390, 844, 1.5f, false),
}

fun screenshots(
    name: String,
    locale: Locale = RuLocale,
    screens: List<TestScreen> = TestScreen.entries,
    content: @Composable () -> Unit,
) {
    withLocale(locale) {
        screens.forEach { screen ->
            screenshot(
                fileName = "$name-${screen.name.lowercase()}.png",
                width = screen.width,
                height = screen.height,
                fontScale = screen.fontScale,
                dark = screen.dark,
                locale = locale,
                content = content,
            )
        }
    }
}

fun screenshot(
    fileName: String,
    width: Int,
    height: Int,
    fontScale: Float = 1f,
    dark: Boolean = false,
    locale: Locale = RuLocale,
    content: @Composable () -> Unit,
) {
    withLocale(locale) {
        val scene = testScene(
            width = width,
            height = height,
            density = Density(1f, fontScale),
        ) {
            BybbTheme(dark = dark) {
                content()
            }
        }
        try {
            saveStableScreenshot(fileName) {
                scene.render(FRAME_NANO)
            }
        } finally {
            scene.close()
        }
    }
}

fun saveStableScreenshot(fileName: String, render: () -> Image) {
    var last: ByteArray? = null
    var bytes: ByteArray? = null
    var stable = false
    var colored = false
    for (frameIndex in 1..50) {
        val image = render()
        val data = requireNotNull(image.encodeToData(EncodedImageFormat.PNG)) {
            "Failed to encode the image to PNG"
        }
        val frameBytes = data.bytes
        colored = hasManyColors(image)
        if (colored && last != null && frameBytes.contentEquals(last)) {
            stable = true
            bytes = frameBytes
            break
        }
        last = frameBytes
        bytes = frameBytes
    }
    assertTrue(
        stable,
        "Screenshot $fileName did not finish loading after 50 frames (has content: $colored)",
    )
    val data = requireNotNull(bytes) { "No frame was rendered for $fileName" }
    val file = File("build/screenshots/$fileName")
    file.parentFile.mkdirs()
    file.writeBytes(data)
    assertTrue(file.length() > 0, "Screenshot file is empty")
}

fun hasManyColors(image: Image): Boolean {
    val bitmap = Bitmap.makeFromImage(image)
    val colors = mutableSetOf<Int>()
    var y = 0
    while (y < bitmap.height) {
        var x = 0
        while (x < bitmap.width) {
            colors += bitmap.getColor(x, y)
            if (colors.size > 10) return true
            x += 4
        }
        y += 4
    }
    return false
}

fun ImageComposeScene.click(
    x: Float,
    y: Float,
    render: (ImageComposeScene) -> Unit = { it.render(FRAME_NANO) },
) {
    sendPointerEvent(PointerEventType.Press, Offset(x, y))
    render(this)
    sendPointerEvent(PointerEventType.Release, Offset(x, y))
    render(this)
}

fun <T> withLocale(locale: Locale, block: () -> T): T = onUiThread {
    val previous = Locale.getDefault()
    Locale.setDefault(locale)
    try {
        block()
    } finally {
        Locale.setDefault(previous)
    }
}
