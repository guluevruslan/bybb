package io.github.guluevruslan.bybb.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds

/**
 * Runs a database test on real time with a real 60 s limit.
 *
 * Room waits for a free connection with a 30 s timeout in the caller's context
 * (ConnectionPoolImpl.acquireWithTimeout). On runTest or a test dispatcher that timeout runs on
 * virtual time: when the only connection is busy for a moment in another thread, the clock jumps
 * 30 s at once and Room throws "Timed out attempting to acquire a writer connection", or repeats
 * it without end. DAO calls run in Room's own context and are safe, but useWriterConnection and
 * useReaderConnection called on a test dispatcher are not. This is why these tests must not use
 * runTest.
 */
internal fun databaseTest(block: suspend CoroutineScope.() -> Unit) {
    runBlocking {
        withTimeout(60.seconds) {
            block()
        }
    }
}
