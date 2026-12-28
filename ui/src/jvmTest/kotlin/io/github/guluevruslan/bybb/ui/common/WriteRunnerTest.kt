package io.github.guluevruslan.bybb.ui.common

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WriteRunnerTest {
    @Test
    fun secondLaunchWhileBusyDoesNothing() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        var failures = 0
        var runs = 0
        val runner = WriteRunner(scope, Mutex(), onFailed = { failures += 1 })
        val busy = BusyFlag()
        runner.launch(busy, write = { gate.await(); runs += 1 })
        assertTrue(busy.on)
        runner.launch(busy, write = { runs += 1 })
        runCurrent()
        assertEquals(0, runs)
        assertTrue(busy.on)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, runs)
        assertFalse(busy.on)
        assertEquals(0, failures)
    }

    @Test
    fun writesWithoutBusyRunOneAfterAnother() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        val events = mutableListOf<String>()
        val runner = WriteRunner(scope, Mutex(), onFailed = {})
        runner.launch(
            write = {
                events += "a start"
                gate.await()
                events += "a end"
            },
        )
        runner.launch(
            write = {
                events += "b start"
                events += "b end"
            },
        )
        runCurrent()
        assertEquals(listOf("a start"), events)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("a start", "a end", "b start", "b end"), events)
    }

    @Test
    fun failureCallsOnFailedOnceAndFreesTheFlag() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        var failures = 0
        var runs = 0
        val runner = WriteRunner(scope, Mutex(), onFailed = { failures += 1 })
        val busy = BusyFlag()
        runner.launch(busy, write = { error("boom") })
        advanceUntilIdle()
        assertEquals(1, failures)
        assertFalse(busy.on)
        runner.launch(busy, write = { runs += 1 })
        advanceUntilIdle()
        assertEquals(1, runs)
        assertEquals(1, failures)
        assertFalse(busy.on)
    }

    @Test
    fun cancellationDuringWriteLetsItFinishAndFreesTheFlag() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        var failures = 0
        var finished = false
        val runner = WriteRunner(scope, Mutex(), onFailed = { failures += 1 })
        val busy = BusyFlag()
        runner.launch(
            busy,
            write = {
                gate.await()
                finished = true
            },
        )
        runCurrent()
        assertTrue(busy.on)
        scope.cancel()
        gate.complete(Unit)
        advanceUntilIdle()
        assertTrue(finished)
        assertEquals(0, failures)
        assertFalse(busy.on)
    }

    @Test
    fun afterReceivesTheResult() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        var received: Int? = null
        val runner = WriteRunner(scope, Mutex(), onFailed = {})
        runner.launch(write = { 42 }, after = { received = it })
        advanceUntilIdle()
        assertEquals(42, received)
    }

    @Test
    fun waitingWriteSurvivesScopeCancellationAndKeepsOrder() = runTest {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        val events = mutableListOf<String>()
        val runner = WriteRunner(scope, Mutex(), onFailed = {})
        runner.launch(
            write = {
                events += "a start"
                gate.await()
                events += "a end"
            },
        )
        runner.launch(
            write = {
                events += "b start"
                events += "b end"
            },
        )
        runCurrent()
        assertEquals(listOf("a start"), events)

        scope.cancel()
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("a start", "a end", "b start", "b end"), events)
    }
}
