package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Waits until the frame clock has advanced by [nanos] since its first frame, or
 * until [fallbackMillis] has passed, whichever comes first. The loser is cancelled.
 * Frames stop while the app is in the background, so the delay keeps a write from
 * waiting for the user to come back; tests drive the frame clock and take frames.
 */
internal suspend fun settleWait(nanos: Long, fallbackMillis: Long = 2_000) {
    withTimeoutOrNull(fallbackMillis) {
        var start: Long? = null
        while (true) {
            val time = withFrameNanos { it }
            if (start == null) start = time
            if (time - start >= nanos) break
        }
    }
}
