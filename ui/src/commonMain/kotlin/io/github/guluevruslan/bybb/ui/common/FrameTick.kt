package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.delay

/**
 * Waits [delayMillis] and then until the next frame, so a clock loop does no
 * work while the app is in the background and no frames are drawn.
 */
internal suspend fun delayThenFrame(delayMillis: Long) {
    delay(delayMillis)
    withFrameNanos { }
}
