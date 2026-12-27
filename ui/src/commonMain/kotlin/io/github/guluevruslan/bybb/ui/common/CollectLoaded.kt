package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

// A value collected from a flow and the flag that its first value has arrived.
// Both are Compose state, so a host recomposes when either changes.
internal class Loaded<T>(
    private val valueState: MutableState<T>,
    private val loadedState: MutableState<Boolean>,
) {
    var value: T
        get() = valueState.value
        set(next) {
            valueState.value = next
        }

    var loaded: Boolean
        get() = loadedState.value
        set(next) {
            loadedState.value = next
        }
}

// Collects flow into Loaded. The flag is remembered with loadedKey and the value with valueKey,
// so a flow can drop the loaded flag while keeping the old value on screen. The effect restarts
// with effectKeys and calls flow() inside it. A failure calls onFailed and leaves the value
// and the flag as they are; without onFailed the exception is not caught, as before.
// Cancellation is always rethrown.
@Composable
internal fun <T> collectLoaded(
    initial: T,
    effectKeys: List<Any?>,
    loadedKey: Any?,
    valueKey: Any?,
    onFailed: (() -> Unit)? = null,
    flow: () -> Flow<T>,
): Loaded<T> {
    val valueState = remember(valueKey) { mutableStateOf(initial) }
    val loadedState = remember(loadedKey) { mutableStateOf(false) }
    LaunchedEffect(effectKeys) {
        try {
            flow().collect { next ->
                valueState.value = next
                loadedState.value = true
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            val fail = onFailed ?: throw error
            fail()
        }
    }
    return remember(valueState, loadedState) { Loaded(valueState, loadedState) }
}
