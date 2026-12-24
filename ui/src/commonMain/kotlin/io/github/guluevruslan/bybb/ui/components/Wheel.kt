package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.wheel_less
import io.github.guluevruslan.bybb.ui.generated.resources.wheel_more
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val WheelRowHeight = 48.dp

private enum class GestureOutcome { TAP, FLING, CANCEL }

private class WheelState(
    val size: Int,
    initialPosition: Float,
    initialReported: Int,
    initialSeenValue: Int,
) {
    var position by mutableFloatStateOf(initialPosition)

    // The last number the wheel reported (or was moved to from outside).
    var lastReported: Int = initialReported

    // The last `value` parameter the composition has seen.
    var lastSeenValue: Int = initialSeenValue

    var animationJob: Job? = null

    fun middle(): Int = WheelMath.valueAt(position, size)

    fun report(onValue: (Int) -> Unit) {
        val current = middle()
        if (current != lastReported) {
            lastReported = current
            onValue(current)
        }
    }
}

@Composable
fun NumberWheel(
    value: Int,
    size: Int,
    onValue: (Int) -> Unit,
    label: String,
    twoDigits: Boolean,
    visibleRows: Int,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val density = LocalDensity.current
    val rowHeightPx = with(density) { WheelRowHeight.toPx() }
    val state = remember(size) {
        val initialPosition = WheelMath.wrap(value, size).toFloat()
        WheelState(
            size = size,
            initialPosition = initialPosition,
            initialReported = WheelMath.valueAt(initialPosition, size),
            initialSeenValue = value,
        )
    }
    val currentOnValue by rememberUpdatedState(onValue)
    val scope = rememberCoroutineScope()
    val moreLabel = stringResource(Res.string.wheel_more)
    val lessLabel = stringResource(Res.string.wheel_less)

    fun launchTo(target: Float) {
        state.animationJob?.cancel()
        state.animationJob = scope.launch {
            animateWheelTo(state, target) { currentOnValue(it) }
        }
    }

    // Runs in the frame of the composition that read `value`, so an echo of our own
    // onValue is recognised by lastReported and never interrupts a running animation.
    SideEffect {
        if (value != state.lastSeenValue) {
            state.lastSeenValue = value
            if (value != state.lastReported) {
                state.animationJob?.cancel()
                state.animationJob = null
                val target = WheelMath.wrap(value, size)
                state.position = WheelMath.nearestPosition(target, state.position, size)
                state.lastReported = target
            }
        }
    }

    val currentPosition = state.position
    val currentValue = WheelMath.valueAt(currentPosition, size)
    val maxFontSp = with(density) { 46.dp.toSp().value }
    val visibleLimit = visibleRows / 2f + 0.5f
    val firstRow = floor(currentPosition - visibleLimit).toInt() + 1
    val lastRow = ceil(currentPosition + visibleLimit).toInt() - 1

    Box(
        modifier = modifier
            .height(WheelRowHeight * visibleRows)
            .clipToBounds()
            .clearAndSetSemantics {
                contentDescription = label
                stateDescription = currentValue.toString()
                progressBarRangeInfo = ProgressBarRangeInfo(
                    currentValue.toFloat(),
                    0f..(size - 1).toFloat(),
                )
                setProgress { progress ->
                    val requested = progress.roundToInt().coerceIn(0, size - 1)
                    launchTo(WheelMath.nearestPosition(requested, state.position, size))
                    true
                }
                customActions = listOf(
                    CustomAccessibilityAction(moreLabel) {
                        val target = WheelMath.wrap(state.middle() + 1, size)
                        launchTo(WheelMath.nearestPosition(target, state.position, size))
                        true
                    },
                    CustomAccessibilityAction(lessLabel) {
                        val target = WheelMath.wrap(state.middle() - 1, size)
                        launchTo(WheelMath.nearestPosition(target, state.position, size))
                        true
                    },
                )
            }
            .pointerInput(size, visibleRows) {
                val rowPx = WheelRowHeight.toPx()
                val centerY = rowPx * visibleRows / 2f
                val tapSlop = viewConfiguration.touchSlop
                // One scope per gesture: no suspending calls between pointer events, so no
                // event can be missed while the wheel waits.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    state.animationJob?.cancel()
                    state.animationJob = null
                    down.consume()
                    val startPosition = state.position
                    var lastY = down.position.y
                    var maxMovement = 0f
                    val samples = ArrayDeque<Pair<Long, Float>>()
                    samples.addLast(down.uptimeMillis to down.position.y)
                    var outcome: GestureOutcome? = null
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: continue
                            val consumedBefore = change.isConsumed
                            change.consume()
                            val y = change.position.y
                            if (!change.pressed) {
                                lastY = y
                                samples.addLast(change.uptimeMillis to y)
                                outcome = when {
                                    consumedBefore -> GestureOutcome.CANCEL
                                    maxMovement <= tapSlop -> GestureOutcome.TAP
                                    else -> GestureOutcome.FLING
                                }
                                break
                            }
                            val dy = y - lastY
                            maxMovement = maxOf(maxMovement, abs(y - down.position.y))
                            if (dy != 0f) {
                                state.position -= dy / rowPx
                                state.report { currentOnValue(it) }
                                lastY = y
                            }
                            samples.addLast(change.uptimeMillis to y)
                            while (
                                samples.size > 2 &&
                                change.uptimeMillis - samples.first().first > 100L
                            ) {
                                samples.removeFirst()
                            }
                        }
                    } finally {
                        when (outcome) {
                            null, GestureOutcome.CANCEL ->
                                launchTo(state.position.roundToInt().toFloat())
                            GestureOutcome.TAP -> {
                                val offsetRows = (down.position.y - centerY) / rowPx
                                launchTo((startPosition + offsetRows).roundToInt().toFloat())
                            }
                            GestureOutcome.FLING -> {
                                val velocityPx = velocityFrom(samples)
                                val velocityRows = -velocityPx / rowPx
                                launchTo(WheelMath.settleTarget(state.position, velocityRows))
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        for (row in firstRow..lastRow) {
            val distance = row - currentPosition
            val absoluteDistance = abs(distance)
            val opacity = rowOpacity(absoluteDistance)
            if (opacity <= 0f) continue
            val desiredSp = 40f + (28f - 40f) * absoluteDistance.coerceIn(0f, 1f)
            val fontSp = minOf(desiredSp, maxFontSp)
            Text(
                text = wheelNumber(WheelMath.wrap(row, size), twoDigits),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = opacity
                        translationY = distance * rowHeightPx
                    },
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = fontSp.sp,
                    lineHeight = fontSp.sp,
                ),
                color = colors.text,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun wheelNumber(number: Int, twoDigits: Boolean): String =
    if (twoDigits) number.toString().padStart(2, '0') else number.toString()

private fun rowOpacity(distance: Float): Float = when {
    distance <= 0f -> 1f
    distance <= 1f -> 1f + (0.5f - 1f) * distance
    distance <= 2f -> 0.5f + (0.25f - 0.5f) * (distance - 1f)
    distance <= 3f -> 0.25f + (0f - 0.25f) * (distance - 2f)
    else -> 0f
}

private fun velocityFrom(samples: ArrayDeque<Pair<Long, Float>>): Float {
    if (samples.size < 2) return 0f
    val first = samples.first()
    val last = samples.last()
    val elapsed = last.first - first.first
    if (elapsed <= 0L) return 0f
    return (last.second - first.second) * 1000f / elapsed.toFloat()
}

private suspend fun animateWheelTo(
    state: WheelState,
    target: Float,
    onValue: (Int) -> Unit,
) {
    val start = state.position
    if (start == target) {
        state.report(onValue)
        return
    }
    val rows = abs(target - start)
    val durationMs = (120f + rows * 30f).coerceIn(120f, 700f)
    val startNanos = withFrameNanos { it }
    while (true) {
        val frameNanos = withFrameNanos { it }
        if (!currentCoroutineContext().isActive) return
        val elapsedMs = (frameNanos - startNanos) / 1_000_000f
        val fraction = (elapsedMs / durationMs).coerceIn(0f, 1f)
        val remaining = 1f - fraction
        val eased = 1f - remaining * remaining * remaining
        state.position = start + (target - start) * eased
        state.report(onValue)
        if (fraction >= 1f) break
    }
    state.position = target
    state.report(onValue)
}
