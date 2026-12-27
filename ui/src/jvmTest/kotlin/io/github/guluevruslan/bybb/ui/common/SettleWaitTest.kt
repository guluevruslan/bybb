package io.github.guluevruslan.bybb.ui.common

import androidx.compose.runtime.BroadcastFrameClock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettleWaitTest {
    @Test
    fun returnsAfterEnoughFramesBeforeTheFallback() = runTest {
        val clock = BroadcastFrameClock()
        var done = false
        val job = launch(clock) {
            settleWait(nanos = 100_000_000L, fallbackMillis = 2_000)
            done = true
        }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        assertFalse(done)
        clock.sendFrame(50_000_000L)
        runCurrent()
        assertFalse(done)
        clock.sendFrame(100_000_000L)
        runCurrent()
        assertTrue(done)
        assertEquals(0L, testScheduler.currentTime)
        assertTrue(job.isCompleted)
    }

    @Test
    fun withoutFramesReturnsAfterExactlyTheFallback() = runTest {
        val clock = BroadcastFrameClock()
        var done = false
        launch(clock) {
            settleWait(nanos = 100_000_000L, fallbackMillis = 2_000)
            done = true
        }
        runCurrent()
        advanceTimeBy(1_999)
        runCurrent()
        assertFalse(done)
        advanceTimeBy(1)
        runCurrent()
        assertTrue(done)
        assertEquals(2_000L, testScheduler.currentTime)
    }

    @Test
    fun cancelFromOutsidePassesThroughAndNothingRunsAfterIt() = runTest {
        val clock = BroadcastFrameClock()
        var after = false
        val deferred = async(clock) {
            settleWait(nanos = 100_000_000L, fallbackMillis = 2_000)
            after = true
        }
        runCurrent()
        clock.sendFrame(0L)
        runCurrent()
        deferred.cancel()
        runCurrent()
        assertFailsWith<CancellationException> { deferred.await() }
        assertFalse(after)
    }
}
