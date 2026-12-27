package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.mutableStateOf
import io.github.guluevruslan.bybb.ui.testing.FRAME_NANO
import io.github.guluevruslan.bybb.ui.testing.closeFrames
import io.github.guluevruslan.bybb.ui.testing.frame
import io.github.guluevruslan.bybb.ui.testing.onUiThread
import io.github.guluevruslan.bybb.ui.testing.testScene
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CollectLoadedTest {
    @Test
    fun firstValueSetsLoaded() = onUiThread {
        val flow = MutableStateFlow(listOf("a"))
        var loaded: Loaded<List<String>>? = null
        val scene = testScene(width = 1, height = 1) {
            loaded = collectLoaded(
                initial = emptyList(),
                effectKeys = listOf(flow),
                loadedKey = Unit,
                valueKey = Unit,
                onFailed = null,
            ) { flow }
        }
        try {
            scene.frame(FRAME_NANO)
            assertTrue(loaded!!.loaded)
            assertEquals(listOf("a"), loaded!!.value)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun failingFlowCallsOnFailedOnceAndKeepsTheOldValue() = onUiThread {
        val key = mutableStateOf(1)
        var failures = 0
        var loaded: Loaded<String>? = null
        val scene = testScene(width = 1, height = 1) {
            val current = key.value
            loaded = collectLoaded(
                initial = "",
                effectKeys = listOf(current),
                loadedKey = Unit,
                valueKey = Unit,
                onFailed = { failures += 1 },
            ) {
                if (current == 1) {
                    flowOf("old")
                } else {
                    flow { throw IllegalStateException("broken flow") }
                }
            }
        }
        try {
            scene.frame(FRAME_NANO)
            assertEquals("old", loaded!!.value)
            assertTrue(loaded!!.loaded)
            key.value = 2
            scene.frame(FRAME_NANO)
            assertEquals(1, failures)
            assertEquals("old", loaded!!.value)
            assertTrue(loaded!!.loaded)
            scene.frame(FRAME_NANO)
            assertEquals(1, failures)
        } finally {
            scene.closeFrames()
        }
    }

    @Test
    fun changingLoadedKeyResetsFlagAndKeepsValue() = onUiThread {
        val loadedKey = mutableStateOf("first")
        val flow = MutableStateFlow("loaded")
        var loaded: Loaded<String>? = null
        val scene = testScene(width = 1, height = 1) {
            loaded = collectLoaded(
                initial = "",
                effectKeys = listOf("fixed"),
                loadedKey = loadedKey.value,
                valueKey = "value",
                onFailed = null,
            ) { flow }
        }
        try {
            scene.frame(FRAME_NANO)
            assertTrue(loaded!!.loaded)
            assertEquals("loaded", loaded!!.value)
            loadedKey.value = "second"
            scene.frame(FRAME_NANO)
            assertFalse(loaded!!.loaded)
            assertEquals("loaded", loaded!!.value)
        } finally {
            scene.closeFrames()
        }
    }
}
