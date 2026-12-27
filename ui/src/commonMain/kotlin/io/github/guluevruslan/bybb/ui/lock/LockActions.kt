package io.github.guluevruslan.bybb.ui.lock

import io.github.guluevruslan.bybb.core.lock.AppLockChoice

/**
 * Everything the lock screen and the lock setting need from the platform.
 *
 * [choice] and [locked] are observable: the Android implementation keeps them in
 * Compose state, and the process holds them in one place, not in the saved instance
 * state.
 */
interface LockActions {
    /** The stored choice of the app lock. */
    val choice: AppLockChoice

    /** Whether the diary is locked right now. */
    val locked: Boolean

    /** Whether the phone has a screen lock (code, pattern, password). */
    val deviceSecure: Boolean

    /**
     * Asks for the fingerprint, face or phone code and only after success stores
     * [choice]. Returns true when the choice was changed; a refusal changes nothing.
     */
    suspend fun change(choice: AppLockChoice): Boolean

    /** Opens the system prompt: the fingerprint, face or phone code. */
    fun open()
}

/** The defaults for previews and tests: the lock is off and does nothing. */
object NoLockActions : LockActions {
    override val choice: AppLockChoice = AppLockChoice.OFF

    override val locked: Boolean = false

    override val deviceSecure: Boolean = true

    override suspend fun change(choice: AppLockChoice): Boolean = true

    override fun open() = Unit
}
