package io.github.guluevruslan.bybb.core.lock

/** The app lock chosen in the App settings. */
enum class AppLockChoice {
    OFF,
    EVERY,
    AFTER_5,
}

/**
 * The rules of the app lock, kept in memory for the life of the process.
 *
 * The lock hides the diary from someone who holds the unlocked phone; it does not
 * encrypt anything. Time is a monotonic clock in milliseconds (SystemClock.elapsedRealtime
 * on Android), which also counts sleep.
 *
 * At a cold start (a new process) with the lock on the app is always locked. Leaving
 * means the activity stopped: a configuration change (turning the phone) and our own
 * system windows do not count as leaving. For our own windows a mark of an expected
 * return is valid for 2 minutes and only for [AppLockChoice.EVERY]; after that the app
 * locks. [AppLockChoice.AFTER_5] locks when 5 minutes or more passed since the stop.
 * If the phone has no screen lock, the app opens and the setting stays.
 */
class AppLock(
    choice: AppLockChoice = AppLockChoice.OFF,
    secure: Boolean = true,
) {
    var choice: AppLockChoice = choice
        private set

    var secure: Boolean = secure
        private set

    private var locked: Boolean = secure && choice != AppLockChoice.OFF
    private var away: Boolean = false
    private var leftAt: Long? = null
    private var expectedUntil: Long? = null

    /** Whether the diary is locked at the monotonic moment [now]. */
    fun isLocked(now: Long): Boolean {
        if (!secure) return false
        if (locked) return true
        if (!away) return false
        return when (choice) {
            AppLockChoice.OFF -> false
            AppLockChoice.EVERY -> {
                val expected = expectedUntil
                if (expected == null) true else now >= expected
            }
            AppLockChoice.AFTER_5 -> {
                val left = leftAt
                left != null && now - left >= AFTER_LEAVING_MILLIS
            }
        }
    }

    /**
     * Records that the activity stopped at [now].
     *
     * [configurationChange] is a turn of the phone or another configuration change:
     * the app is not left. [promptRunning] is a system biometric or credential prompt
     * in front of the activity: its own stop does not count as leaving. [ownWindow] is
     * one of our system windows (file picker, permission request, mail, link,
     * notification settings) that expects a quick return.
     */
    fun onStop(
        now: Long,
        configurationChange: Boolean = false,
        ownWindow: Boolean = false,
        promptRunning: Boolean = false,
    ) {
        if (configurationChange || promptRunning) return
        if (!secure) {
            locked = false
            return
        }
        away = true
        leftAt = now
        when (choice) {
            AppLockChoice.OFF -> {
                locked = false
                expectedUntil = null
            }
            AppLockChoice.EVERY -> {
                if (ownWindow) {
                    expectedUntil = now + EXPECTED_RETURN_MILLIS
                } else {
                    expectedUntil = null
                    locked = true
                }
            }
            AppLockChoice.AFTER_5 -> {
                expectedUntil = null
            }
        }
    }

    /** Records that the activity started again at [now]. */
    fun onStart(now: Long, secure: Boolean = this.secure) {
        this.secure = secure
        if (!secure) {
            locked = false
            away = false
            leftAt = null
            expectedUntil = null
            return
        }
        if (!away) return
        away = false
        val left = leftAt
        val expected = expectedUntil
        leftAt = null
        expectedUntil = null
        if (locked) return
        locked = when (choice) {
            AppLockChoice.OFF -> false
            AppLockChoice.EVERY -> if (expected == null) true else now >= expected
            AppLockChoice.AFTER_5 -> left == null || now - left >= AFTER_LEAVING_MILLIS
        }
    }

    /**
     * Refreshes whether the phone has a screen lock without changing the away state.
     * Used when the activity resumes: a permission dialog pauses, it does not stop.
     */
    fun refreshSecure(secure: Boolean) {
        this.secure = secure
        if (!secure) {
            locked = false
            away = false
            leftAt = null
            expectedUntil = null
        }
    }

    /**
     * Ends a system prompt that was cancelled or failed. While the prompt was on screen
     * its stop was not counted as leaving. If the activity is still stopped at the end
     * (the person pressed Home during the prompt), the stop at [stoppedAt] counts now.
     * When the activity has already come back (the phone code screen of API 29 stopped
     * us and was cancelled), it is not leaving: nothing is recorded.
     */
    fun onPromptEnded(stoppedAt: Long?, stillStopped: Boolean) {
        if (stillStopped && stoppedAt != null) onStop(now = stoppedAt)
    }

    /** Opens the diary after a successful fingerprint, face or phone code check. */
    fun unlock() {
        locked = false
        away = false
        leftAt = null
        expectedUntil = null
    }

    /**
     * Changes the stored choice at [now]. A change while the activity is away (for
     * example when the process kept a stop from before) re-evaluates the lock for the
     * new choice. A change while the activity is visible keeps it open: the person has
     * just confirmed it with their fingerprint or phone code.
     */
    fun changeChoice(choice: AppLockChoice, now: Long, secure: Boolean = this.secure) {
        this.secure = secure
        this.choice = choice
        if (!secure) {
            locked = false
            return
        }
        if (choice == AppLockChoice.OFF) {
            locked = false
            expectedUntil = null
            return
        }
        if (!away) {
            locked = false
            return
        }
        if (locked) return
        locked = when (choice) {
            AppLockChoice.OFF -> false
            AppLockChoice.EVERY -> {
                val expected = expectedUntil
                if (expected == null) true else now >= expected
            }
            AppLockChoice.AFTER_5 -> {
                val left = leftAt
                left != null && now - left >= AFTER_LEAVING_MILLIS
            }
        }
    }

    companion object {
        /** How long the app stays open after leaving when the choice is AFTER_5. */
        const val AFTER_LEAVING_MILLIS: Long = 5 * 60 * 1000L

        /** How long the mark of an expected return is valid for our own system windows. */
        const val EXPECTED_RETURN_MILLIS: Long = 2 * 60 * 1000L

        /** Parses a stored choice; a missing or broken value reads as off. */
        fun choiceOr(raw: String?): AppLockChoice =
            AppLockChoice.entries.firstOrNull { it.name == raw } ?: AppLockChoice.OFF
    }
}
