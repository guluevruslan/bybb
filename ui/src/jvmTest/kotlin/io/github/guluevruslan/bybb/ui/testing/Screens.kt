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
import java.util.Collections
import java.util.Locale
import java.util.WeakHashMap
import javax.swing.SwingUtilities
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertTrue

const val FRAME_NANO = 1_000_000_000L

private val lastFrames = WeakHashMap<ImageComposeScene, Image>()
private val closedScenes: MutableSet<ImageComposeScene> =
    Collections.newSetFromMap(WeakHashMap<ImageComposeScene, Boolean>())

/**
 * Renders the next frame and closes the image this scene returned from the previous call.
 *
 * The returned image is valid only until the next frame of the same scene: read its pixels
 * before drawing another frame, or copy what you need first. All scenes live on the AWT
 * event thread, so this must be called there too.
 */
fun ImageComposeScene.frame(nanoTime: Long = 0): Image {
    check(SwingUtilities.isEventDispatchThread()) {
        "frame must be called on the AWT event thread"
    }
    check(this !in closedScenes) { "frame called on a closed scene" }
    val image = this.render(nanoTime)
    lastFrames.put(this, image)?.close()
    return image
}

/** Closes the remembered frame and the scene. Closing twice is harmless. */
fun ImageComposeScene.closeFrames() {
    check(SwingUtilities.isEventDispatchThread()) {
        "closeFrames must be called on the AWT event thread"
    }
    if (!closedScenes.add(this)) return
    lastFrames.remove(this)?.close()
    close()
}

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
    MemoryGuard.start()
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
    MemoryGuard.start()
    check(SwingUtilities.isEventDispatchThread()) {
        "testScene must be created on the AWT event thread; use onUiThread or withLocale"
    }
    // See StringPreload.ensure: an uncached string inside a LaunchedEffect deadlocks the scene.
    StringPreload.ensure()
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
    PHONE360(360, 800, 1f, false),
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
                scene.frame(FRAME_NANO)
            }
        } finally {
            scene.closeFrames()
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
        val frameBytes = requireNotNull(image.encodeToData(EncodedImageFormat.PNG)) {
            "Failed to encode the image to PNG"
        }.use { it.bytes }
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

fun hasManyColors(image: Image): Boolean =
    Bitmap.makeFromImage(image).use { bitmap ->
        val colors = mutableSetOf<Int>()
        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                colors += bitmap.getColor(x, y)
                if (colors.size > 10) return@use true
                x += 4
            }
            y += 4
        }
        false
    }

fun ImageComposeScene.click(
    x: Float,
    y: Float,
    render: (ImageComposeScene) -> Unit = { it.frame(FRAME_NANO) },
) {
    sendPointerEvent(PointerEventType.Press, Offset(x, y))
    render(this)
    sendPointerEvent(PointerEventType.Release, Offset(x, y))
    render(this)
}

fun <T> withLocale(locale: Locale, block: () -> T): T = onUiThread {
    MemoryGuard.start()
    val previous = Locale.getDefault()
    Locale.setDefault(locale)
    try {
        block()
    } finally {
        Locale.setDefault(previous)
    }
}
