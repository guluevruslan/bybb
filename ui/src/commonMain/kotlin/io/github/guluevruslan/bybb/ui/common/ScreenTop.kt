package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.staticCompositionLocalOf

/** What the colored top of the current screen needs from the clock and the battery of the phone. */
@Stable
internal class ScreenTop {
    private class Top(val light: Boolean)

    private val tops = mutableStateListOf<Top>()

    /** Null when the screen has no colored top. */
    val light: Boolean? get() = tops.lastOrNull()?.light

    fun add(light: Boolean): () -> Unit {
        val top = Top(light)
        tops += top
        return { tops -= top }
    }
}

internal val LocalScreenTop = staticCompositionLocalOf { ScreenTop() }

/** Called by a screen whose color goes under the clock of the phone. */
@Composable
internal fun ColoredTop(light: Boolean) {
    val screenTop = LocalScreenTop.current
    DisposableEffect(screenTop, light) {
        val remove = screenTop.add(light)
        onDispose { remove() }
    }
}
