package io.github.guluevruslan.bybb.app.backup

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Decides which side reports the end of a restore that runs in the application
 * scope: the waiting caller or the process-wide orphan channel. Both sides
 * claim the single report with one atomic flag, so a cancellation racing with
 * the end of the restore reports the result exactly once.
 */
class RestoreHandover {
    private val delivered = AtomicBoolean(false)

    /**
     * Called once by the worker when the restore ends. Returns true when the
     * waiting caller gets the result; returns false when the caller was already
     * cancelled, so the worker sends the result to the orphan channel.
     */
    fun finishForCaller(): Boolean = delivered.compareAndSet(false, true)

    /**
     * Called by the waiting caller when its wait is cancelled. Returns true
     * when the cancellation won and the worker will send the result to the
     * orphan channel; returns false when the worker already gave the result to
     * the caller, so the cancelled caller has to forward it to the channel.
     */
    fun cancelCaller(): Boolean = delivered.compareAndSet(false, true)
}
