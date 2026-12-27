package io.github.guluevruslan.bybb.data.retry

import io.github.guluevruslan.bybb.core.retry.RetrySchedule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Runs [block] and retries it after a failure with growing delays: 1 s, 10 s,
 * 60 s, then every 15 minutes. The block gets a `succeeded` callback that
 * resets the delay to 1 s; a collector calls it after each handled value.
 * Cancellation is never caught. Returns when the block completes normally.
 */
suspend fun retryOnFailure(block: suspend (succeeded: () -> Unit) -> Unit) {
    var failures = 0
    while (true) {
        try {
            block { failures = 0 }
            return
        } catch (error: CancellationException) {
            throw error
        } catch (_: Throwable) {
            failures++
            delay(RetrySchedule.processDelay(failures))
        }
    }
}
