package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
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
