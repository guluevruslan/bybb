package io.github.guluevruslan.bybb.data.retry

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest

class RetryTest {
    @Test
    fun delaysGrowToFifteenMinutesThenReturnToOneSecondAfterSuccess() = runTest {
        val times = mutableListOf<Long>()
        var calls = 0
        retryOnFailure { succeeded ->
            calls++
            times += testScheduler.currentTime
            when (calls) {
                1, 2, 3, 4 -> error("fail $calls")
                5 -> {
                    succeeded()
                    error("fail after a value")
                }
                else -> return@retryOnFailure
            }
        }
        assertEquals(listOf(0L, 1_000L, 11_000L, 71_000L, 971_000L, 972_000L), times)
        assertEquals(6, calls)
    }

    @Test
    fun cancellationIsRethrownAtOnce() = runTest {
        var calls = 0
        assertFailsWith<CancellationException> {
            retryOnFailure {
                calls++
                throw CancellationException("stop")
            }
        }
        assertEquals(1, calls)
        assertEquals(0L, testScheduler.currentTime)
    }

    @Test
    fun returnsAfterANormalEnd() = runTest {
        var calls = 0
        retryOnFailure {
            calls++
        }
        assertEquals(1, calls)
        assertEquals(0L, testScheduler.currentTime)
    }
}
