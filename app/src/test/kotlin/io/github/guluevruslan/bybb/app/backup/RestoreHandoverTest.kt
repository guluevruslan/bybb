package io.github.guluevruslan.bybb.app.backup

import java.util.concurrent.CyclicBarrier
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RestoreHandoverTest {
    @Test
    fun resultWhileTheCallerWaitsGoesToTheCaller() {
        val handover = RestoreHandover()
        assertTrue(handover.finishForCaller())
    }

    @Test
    fun callerCancelledBeforeTheResultGivesItToTheChannel() {
        val handover = RestoreHandover()
        assertTrue(handover.cancelCaller())
        assertFalse(handover.finishForCaller())
    }

    @Test
    fun cancellationAndResultAtTheSameTimeReportExactlyOnce() {
        repeat(2000) {
            val handover = RestoreHandover()
            val barrier = CyclicBarrier(2)
            val channelReports = AtomicInteger(0)
            val worker = thread {
                barrier.await()
                if (!handover.finishForCaller()) channelReports.incrementAndGet()
            }
            val caller = thread {
                barrier.await()
                if (!handover.cancelCaller()) channelReports.incrementAndGet()
            }
            worker.join()
            caller.join()
            assertEquals(1, channelReports.get())
        }
    }
}
