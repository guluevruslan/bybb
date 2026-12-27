package io.github.guluevruslan.bybb.core.lock

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppLockTest {
    private val minute = 60_000L

    @Test
    fun offByDefaultAndStaysOpen() {
        val lock = AppLock()
        assertEquals(AppLockChoice.OFF, lock.choice)
        assertFalse(lock.isLocked(0))
        lock.onStop(minute)
        assertFalse(lock.isLocked(minute))
        lock.onStop(2 * minute)
        assertFalse(lock.isLocked(10 * minute))
        lock.onStart(10 * minute)
        assertFalse(lock.isLocked(10 * minute))
    }

    @Test
    fun coldStartWithLockOnIsLocked() {
        assertTrue(AppLock(AppLockChoice.EVERY).isLocked(0))
        assertTrue(AppLock(AppLockChoice.AFTER_5).isLocked(0))
        assertFalse(AppLock(AppLockChoice.OFF).isLocked(0))
        assertFalse(AppLock(AppLockChoice.EVERY, secure = false).isLocked(0))
        assertFalse(AppLock(AppLockChoice.AFTER_5, secure = false).isLocked(0))
    }

    @Test
    fun turningThePhoneDoesNotLock() {
        val lock = AppLock(AppLockChoice.EVERY)
        lock.unlock()
        lock.onStop(1 * minute, configurationChange = true)
        assertFalse(lock.isLocked(1 * minute))
        assertFalse(lock.isLocked(10 * minute))
        lock.onStart(10 * minute)
        assertFalse(lock.isLocked(10 * minute))
    }

    @Test
    fun everyLocksOnLeaving() {
        val lock = AppLock(AppLockChoice.EVERY)
        lock.unlock()
        assertFalse(lock.isLocked(minute))
        lock.onStop(minute)
        assertTrue(lock.isLocked(minute))
        lock.onStart(minute + 1)
        assertTrue(lock.isLocked(minute + 1))
        lock.unlock()
        assertFalse(lock.isLocked(minute + 1))
    }

    @Test
    fun everyOwnWindowIsValidForTwoMinutes() {
        val lock = AppLock(AppLockChoice.EVERY)
        lock.unlock()
        lock.onStop(minute, ownWindow = true)
        assertFalse(lock.isLocked(minute + 119_999))
        assertTrue(lock.isLocked(minute + 120_000))
        lock.onStart(minute + 119_999)
        assertFalse(lock.isLocked(minute + 119_999))
    }

    @Test
    fun everyOwnWindowLocksAtTwoMinutesOnReturn() {
        val lock = AppLock(AppLockChoice.EVERY)
        lock.unlock()
        lock.onStop(minute, ownWindow = true)
        lock.onStart(minute + 120_000)
        assertTrue(lock.isLocked(minute + 120_000))
    }

    @Test
    fun afterFiveLocksAtFiveMinutes() {
        val lock = AppLock(AppLockChoice.AFTER_5)
        lock.unlock()
        lock.onStop(minute)
        assertFalse(lock.isLocked(minute + 299_999))
        assertTrue(lock.isLocked(minute + 300_000))
        lock.onStart(minute + 300_000)
        assertTrue(lock.isLocked(minute + 300_000))
    }

    @Test
    fun afterFiveStaysOpenBeforeFiveMinutes() {
        val lock = AppLock(AppLockChoice.AFTER_5)
        lock.unlock()
        lock.onStop(minute)
        lock.onStart(minute + 299_999)
        assertFalse(lock.isLocked(minute + 299_999))
    }

    @Test
    fun lockedStaysLockedAfterShortLeave() {
        val lock = AppLock(AppLockChoice.AFTER_5)
        assertTrue(lock.isLocked(0))
        lock.onStop(minute)
        assertTrue(lock.isLocked(minute + minute))
        lock.onStart(minute + minute)
        assertTrue(lock.isLocked(minute + minute))
    }

    @Test
    fun ownWindowDoesNotChangeAfterFive() {
        val lock = AppLock(AppLockChoice.AFTER_5)
        lock.unlock()
        lock.onStop(minute, ownWindow = true)
        assertFalse(lock.isLocked(minute + 299_999))
        assertTrue(lock.isLocked(minute + 300_000))
    }

    @Test
    fun promptStopDoesNotCountAsLeaving() {
        val lock = AppLock(AppLockChoice.EVERY)
        lock.unlock()
        lock.onStop(minute, promptRunning = true)
        assertFalse(lock.isLocked(minute))
        lock.onStart(minute + 1)
        assertFalse(lock.isLocked(minute + 1))
    }

    @Test
    fun promptStopWhileLockedKeepsLocked() {
        val lock = AppLock(AppLockChoice.EVERY)
        lock.onStop(minute, promptRunning = true)
        assertTrue(lock.isLocked(minute))
        lock.onStart(minute + 1)
        assertTrue(lock.isLocked(minute + 1))
    }

    @Test
    fun noScreenLockOpensAndKeepsChoice() {
        val lock = AppLock(AppLockChoice.EVERY, secure = false)
        assertFalse(lock.isLocked(0))
        assertEquals(AppLockChoice.EVERY, lock.choice)
        lock.onStop(minute)
        assertFalse(lock.isLocked(minute + 10 * minute))
        lock.onStart(minute + 10 * minute, secure = false)
        assertFalse(lock.isLocked(minute + 10 * minute))
        assertEquals(AppLockChoice.EVERY, lock.choice)
    }

    @Test
    fun screenLockRemovedLaterOpens() {
        val lock = AppLock(AppLockChoice.EVERY)
        assertTrue(lock.isLocked(0))
        lock.onStart(1, secure = false)
        assertFalse(lock.isLocked(1))
        assertEquals(AppLockChoice.EVERY, lock.choice)
    }

    @Test
    fun choiceChangedWhileAway() {
        val lock = AppLock(AppLockChoice.OFF)
        lock.onStop(minute)
        assertFalse(lock.isLocked(minute + 1))
        lock.changeChoice(AppLockChoice.EVERY, minute + 1)
        assertTrue(lock.isLocked(minute + 1))
        lock.changeChoice(AppLockChoice.OFF, minute + 2)
        assertFalse(lock.isLocked(minute + 2))
    }

    @Test
    fun choiceChangedToAfterFiveWhileAway() {
        val lock = AppLock(AppLockChoice.EVERY)
        lock.unlock()
        lock.onStop(minute, ownWindow = true)
        assertFalse(lock.isLocked(minute + minute))
        lock.changeChoice(AppLockChoice.AFTER_5, minute + minute)
        assertFalse(lock.isLocked(minute + 299_999))
        assertTrue(lock.isLocked(minute + 300_000))
    }

    @Test
    fun choiceChangedWhileVisibleStaysOpen() {
        val lock = AppLock(AppLockChoice.OFF)
        lock.changeChoice(AppLockChoice.EVERY, minute)
        assertFalse(lock.isLocked(minute))
        lock.changeChoice(AppLockChoice.AFTER_5, minute + 1)
        assertFalse(lock.isLocked(minute + 1))
        lock.onStop(minute + 2)
        assertFalse(lock.isLocked(minute + 2 + 299_999))
        assertTrue(lock.isLocked(minute + 2 + 300_000))
    }

    @Test
    fun changePromptLeftByHomeLocksWhenEvery() {
        val lock = AppLock(AppLockChoice.EVERY)
        lock.unlock()
        lock.onStop(minute, promptRunning = true)
        assertFalse(lock.isLocked(minute))
        lock.onPromptEnded(stoppedAt = minute, stillStopped = true)
        assertTrue(lock.isLocked(minute))
        lock.onStart(minute + 1)
        assertTrue(lock.isLocked(minute + 1))
    }

    @Test
    fun openPromptLeftByHomeStaysLocked() {
        val lock = AppLock(AppLockChoice.EVERY)
        assertTrue(lock.isLocked(0))
        lock.onStop(minute, promptRunning = true)
        assertTrue(lock.isLocked(minute))
        lock.onPromptEnded(stoppedAt = minute, stillStopped = true)
        assertTrue(lock.isLocked(minute + minute))
        lock.onStart(minute + minute)
        assertTrue(lock.isLocked(minute + minute))
    }

    @Test
    fun api29CodeScreenCancelledIsNotLeaving() {
        val lock = AppLock(AppLockChoice.EVERY)
        lock.unlock()
        lock.onStop(minute, promptRunning = true)
        lock.onStart(minute + 1_000)
        assertFalse(lock.isLocked(minute + 1_000))
        lock.onPromptEnded(stoppedAt = minute, stillStopped = false)
        assertFalse(lock.isLocked(minute + 1_000))
    }

    @Test
    fun successAfterReturnOpens() {
        val lock = AppLock(AppLockChoice.EVERY)
        assertTrue(lock.isLocked(0))
        lock.onStop(minute, promptRunning = true)
        lock.onStart(minute + 1_000)
        assertTrue(lock.isLocked(minute + 1_000))
        lock.unlock()
        assertFalse(lock.isLocked(minute + 1_000))
    }

    @Test
    fun resumeWithoutStopRefreshesScreenLock() {
        val lock = AppLock(AppLockChoice.EVERY)
        assertTrue(lock.isLocked(0))
        lock.refreshSecure(false)
        assertFalse(lock.isLocked(0))
        assertEquals(AppLockChoice.EVERY, lock.choice)
        lock.refreshSecure(true)
        assertFalse(lock.isLocked(0))
    }

    @Test
    fun brokenChoiceReadsAsOff() {
        assertEquals(AppLockChoice.OFF, AppLock.choiceOr(null))
        assertEquals(AppLockChoice.OFF, AppLock.choiceOr(""))
        assertEquals(AppLockChoice.OFF, AppLock.choiceOr("BROKEN"))
        assertEquals(AppLockChoice.EVERY, AppLock.choiceOr("EVERY"))
        assertEquals(AppLockChoice.AFTER_5, AppLock.choiceOr("AFTER_5"))
    }
}
