package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.activity_by_time
import org.jetbrains.compose.resources.stringResource
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertTrue

class StringPreloadTest {
    // Scrolls from a later item to item 0 inside LaunchedEffect: item 0 is composed for the
    // first time in that effect and takes a string that no other part of the scene shows.
    // Without the preload this deadlocks the AWT event thread in Compose resources 1.13.0.
    @Test
    fun lazyColumnScrollToAnUnshownStringDoesNotHang() = withLocale(Locale.forLanguageTag("ru")) {
        val scene = testScene(width = 390, height = 844) {
            val state = rememberLazyListState(initialFirstVisibleItemIndex = 20)
            LaunchedEffect(Unit) { state.scrollToItem(0) }
            LazyColumn(state = state) {
                items((0 until 30).toList()) { index ->
                    if (index == 0) {
                        Text(stringResource(Res.string.activity_by_time))
                    } else {
                        Text("item $index")
                    }
                }
            }
        }
        try {
            repeat(4) { scene.frame(FRAME_NANO) }
            val image = scene.frame(FRAME_NANO)
            assertTrue(image.width > 0)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun allStringsOfRuAndEnAreLoaded() {
        for (language in listOf("ru", "en")) {
            withLocale(Locale.forLanguageTag(language)) {
                StringPreload.ensure()
            }
        }
    }
}
