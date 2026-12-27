package io.github.guluevruslan.bybb.app.lock

import android.app.KeyguardManager
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.app.BybbApplication
import io.github.guluevruslan.bybb.core.lock.AppLock
import io.github.guluevruslan.bybb.core.lock.AppLockChoice

/** The stored app lock choice. It lives in SharedPreferences, not in the database or a backup. */
object LockSettings {
    private const val PREFS = "app_lock"
    private const val KEY = "choice"

    fun choice(context: Context): AppLockChoice =
        AppLock.choiceOr(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null),
        )

    fun save(context: Context, choice: AppLockChoice) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, choice.name)
            .apply()
    }

    fun enabled(context: Context): Boolean = choice(context) != AppLockChoice.OFF
}

/**
 * The lock state of the whole process. It lives in BybbApplication, not in the saved
 * instance state: when the process dies, the next start is locked again.
 */
class LockState(private val app: BybbApplication) {
    private val core = AppLock(
        choice = LockSettings.choice(app),
        secure = isSecure(),
    )
    private var expectedReturn = false

    var choice: AppLockChoice by mutableStateOf(core.choice)
        private set

    var locked: Boolean by mutableStateOf(core.isLocked(now()))
        private set

    var deviceSecure: Boolean by mutableStateOf(core.secure)
        private set

    fun now(): Long = SystemClock.elapsedRealtime()

    private fun isSecure(): Boolean {
        val keyguard = app.getSystemService(KeyguardManager::class.java)
        return keyguard?.isDeviceSecure == true
    }

    /** Marks one of our system windows that expects a quick return. */
    fun markOwnWindow() {
        expectedReturn = true
    }

    fun clearOwnWindow() {
        expectedReturn = false
    }

    fun onStop(
        now: Long = this.now(),
        configurationChange: Boolean = false,
        promptRunning: Boolean = false,
    ) {
        if (configurationChange || promptRunning) {
            core.onStop(
                now,
                configurationChange = configurationChange,
                promptRunning = promptRunning,
            )
        } else {
            val own = expectedReturn
            expectedReturn = false
            core.onStop(now, ownWindow = own)
        }
        refresh()
    }

    fun onStart(now: Long = this.now()) {
        core.onStart(now, secure = isSecure())
        refresh()
    }

    fun onPromptEnded(stoppedAt: Long?, stillStopped: Boolean) {
        core.onPromptEnded(stoppedAt, stillStopped)
        refresh()
    }

    /** Refreshes the screen lock and clears the mark of an own window on resume. */
    fun onResume() {
        expectedReturn = false
        core.refreshSecure(isSecure())
        refresh()
    }

    fun refreshDeviceSecure() {
        core.refreshSecure(isSecure())
        refresh()
    }

    fun unlock() {
        core.unlock()
        refresh()
    }

    fun changeChoice(choice: AppLockChoice, now: Long = this.now()) {
        LockSettings.save(app, choice)
        core.changeChoice(choice, now, secure = isSecure())
        refresh()
    }

    fun refresh() {
        choice = core.choice
        deviceSecure = core.secure
        locked = core.isLocked(now())
    }
}
