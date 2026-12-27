package io.github.guluevruslan.bybb.app.reminder

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** The time a broadcast may take before it is finished: Android's limit is about 10 s. */
internal const val RECEIVER_TIMEOUT_MILLIS = 8_000L

/**
 * Runs the work of a broadcast receiver in the scope and calls [onFinished]
 * exactly once, no later than [timeoutMillis] after the start. The timeout
 * only ends the wait: slow work goes on in the background and is not cancelled.
 */
internal fun CoroutineScope.launchReceiverWork(
    timeoutMillis: Long,
    onFinished: () -> Unit,
    work: suspend () -> Unit,
): Job {
    val workJob = launch {
        try {
            work()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // A broadcast must never crash the process.
        }
    }
    return launch {
        try {
            withTimeoutOrNull(timeoutMillis) { workJob.join() }
        } finally {
            onFinished()
        }
    }
}
