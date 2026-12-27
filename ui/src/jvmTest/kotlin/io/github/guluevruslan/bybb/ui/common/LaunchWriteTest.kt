package io.github.guluevruslan.bybb.ui.common

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LaunchWriteTest {
    @Test
    fun bothStepsRunAndEndIsCalledOnceAfterThemWhenTheScopeIsCancelled() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        val events = mutableListOf<String>()
        var failures = 0
        var ends = 0
        scope.launchWrite(
            onFailed = { failures += 1 },
            onEnd = {
                ends += 1
                events += "end"
            },
        ) {
            events += "first"
            gate.await()
            events += "second"
        }
        assertEquals(listOf("first"), events)
        scope.cancel()
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("first", "second", "end"), events)
        assertEquals(1, ends)
        assertEquals(0, failures)
    }

    @Test
    fun failureCallsOnFailedAndEnd() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val events = mutableListOf<String>()
        scope.launchWrite(
            onFailed = { events += "failed" },
            onEnd = { events += "end" },
        ) {
            events += "write"
            error("boom")
        }
        advanceUntilIdle()
        assertEquals(listOf("write", "failed", "end"), events)
    }

    @Test
    fun cancelRightAfterLaunchStillWritesBothSteps() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        val events = mutableListOf<String>()
        var failures = 0
        scope.launchWrite(
            onFailed = { failures += 1 },
            onEnd = { events += "end" },
        ) {
            events += "first"
            gate.await()
            events += "second"
        }
        // No dispatch has run yet: the write already started and waits on the gate.
        assertEquals(listOf("first"), events)
        scope.cancel()
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("first", "second", "end"), events)
        assertEquals(0, failures)
    }

    @Test
    fun cancelledScopeDoesNotCallOnFailed() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        scope.cancel()
        val gate = CompletableDeferred<Unit>()
        val events = mutableListOf<String>()
        var failures = 0
        scope.launchWrite(
            onFailed = { failures += 1 },
            onEnd = { events += "end" },
        ) {
            events += "write"
            gate.await()
            events += "done"
        }
        gate.complete(Unit)
        advanceUntilIdle()
        assertTrue(events.contains("done"))
        assertEquals(0, failures)
        assertEquals(1, events.count { it == "end" })
    }
}
