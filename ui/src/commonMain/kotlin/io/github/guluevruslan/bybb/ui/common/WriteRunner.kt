package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// A flag that blocks a second tap while its write is in flight.
internal class BusyFlag {
    var on: Boolean by mutableStateOf(false)
        internal set
}

// Runs repository writes one at a time. The write itself is never cancelled so that a
// closing screen cannot lose it.
internal class WriteRunner(
    private val scope: CoroutineScope,
    private val writes: Mutex,
    private val onFailed: () -> Unit,
) {
    fun <T> launch(busy: BusyFlag? = null, write: suspend () -> T, after: (T) -> Unit = {}) {
        if (busy?.on == true) return
        busy?.on = true
        scope.launch {
            try {
                val result = writes.withLock {
                    withContext(NonCancellable) { write() }
                }
                after(result)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                onFailed()
            } finally {
                busy?.on = false
            }
        }
    }
}

// Runs a write that its host guards with state.beginWrite() itself. It starts undispatched,
// so a cancel right after the tap cannot skip the write or leave the guard on, and the
// block runs non-cancellable, so leaving the screen cannot stop it half done. The state
// changes after the write still run there; callbacks that navigate are the host's concern.
internal fun CoroutineScope.launchWrite(
    onFailed: () -> Unit,
    onEnd: () -> Unit,
    block: suspend () -> Unit,
) {
    launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            withContext(NonCancellable) { block() }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            onFailed()
        } finally {
            onEnd()
        }
    }
}
