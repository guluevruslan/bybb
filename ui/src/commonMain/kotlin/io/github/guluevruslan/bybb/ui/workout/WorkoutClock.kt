package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.ui.common.delayThenFrame
import kotlin.time.Instant

/** The workout clock: elapsed time from [startedAt], updated every second. */
@Composable
internal fun WorkoutClock(
    startedAt: Instant,
    now: () -> Instant,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    var seconds by remember(startedAt) {
        mutableStateOf(elapsedSeconds(startedAt, now()))
    }
    LaunchedEffect(startedAt) {
        while (true) {
            val current = now()
            seconds = elapsedSeconds(startedAt, current)
            val elapsedMs = (current - startedAt).inWholeMilliseconds.coerceAtLeast(0)
            delayThenFrame(1000L - elapsedMs % 1000L)
        }
    }
    Text(
        text = Format.duration(seconds),
        modifier = modifier,
        style = style,
        color = color,
        maxLines = 1,
    )
}

private fun elapsedSeconds(startedAt: Instant, now: Instant): Int =
    (now - startedAt).inWholeSeconds.coerceAtLeast(0).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
