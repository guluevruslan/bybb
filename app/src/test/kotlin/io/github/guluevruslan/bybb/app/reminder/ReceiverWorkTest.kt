package io.github.guluevruslan.bybb.app.reminder

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReceiverWorkTest {
    @Test
    fun quickWorkCallsOnFinishedOnceAfterIt() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val finished = AtomicInteger(0)
            val done = CompletableDeferred<Unit>()
            val workEnded = CompletableDeferred<Unit>()
            scope.launchReceiverWork(
                timeoutMillis = 100,
                onFinished = {
                    if (finished.incrementAndGet() == 1) done.complete(Unit)
                },
            ) {
                delay(10)
                workEnded.complete(Unit)
            }
            done.await()
            workEnded.await()
            delay(10)
            assertEquals(1, finished.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun slowWorkCallsOnFinishedAtTheTimeoutAndStillEnds() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val finished = AtomicInteger(0)
            val done = CompletableDeferred<Unit>()
            val started = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            val workEnded = CompletableDeferred<Unit>()
            scope.launchReceiverWork(
                timeoutMillis = 30,
                onFinished = {
                    if (finished.incrementAndGet() == 1) done.complete(Unit)
                },
            ) {
                started.complete(Unit)
                gate.await()
                workEnded.complete(Unit)
            }
            started.await()
            done.await()
            assertFalse(workEnded.isCompleted)
            gate.complete(Unit)
            workEnded.await()
            delay(10)
            assertEquals(1, finished.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun failingWorkCallsOnFinishedOnceAndNoExceptionComesOut() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val finished = AtomicInteger(0)
            val done = CompletableDeferred<Unit>()
            scope.launchReceiverWork(
                timeoutMillis = 100,
                onFinished = {
                    if (finished.incrementAndGet() == 1) done.complete(Unit)
                },
            ) {
                error("boom")
            }
            done.await()
            delay(10)
            assertEquals(1, finished.get())
            assertTrue(scope.isActive)
        } finally {
            scope.cancel()
        }
    }
}
