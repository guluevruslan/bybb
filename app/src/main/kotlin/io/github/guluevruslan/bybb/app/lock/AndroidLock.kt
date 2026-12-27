package io.github.guluevruslan.bybb.app.lock

import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import io.github.guluevruslan.bybb.app.R
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.ui.lock.LockActions
import kotlinx.coroutines.CompletableDeferred

/**
 * The Android side of the lock: the system fingerprint, face or phone code prompt and
 * the activity stop and start events that feed [LockState].
 */
class AndroidLock(
    private val activity: ComponentActivity,
    private val state: LockState,
) : LockActions {
    override val choice: AppLockChoice get() = state.choice

    override val locked: Boolean get() = state.locked

    override val deviceSecure: Boolean get() = state.deviceSecure

    private var started = false
    private var resumed = false
    private var wantOpen = false
    private var running = false
    private var cancellation: CancellationSignal? = null
    private var promptChange: AppLockChoice? = null
    private var promptResult: CompletableDeferred<Boolean>? = null
    private var stopWhilePrompt: Long? = null

    fun markOwnWindow() {
        state.markOwnWindow()
    }

    fun clearOwnWindow() {
        state.clearOwnWindow()
    }

    fun onStart() {
        started = true
        state.onStart()
    }

    fun onResume() {
        resumed = true
        state.onResume()
        if (state.locked && wantOpen && !running) {
            wantOpen = false
            startPrompt()
        }
    }

    fun onStop() {
        val now = state.now()
        val config = activity.isChangingConfigurations
        resumed = false
        started = false
        wantOpen = false
        if (running) {
            stopWhilePrompt = if (config) null else now
            state.onStop(
                now = now,
                configurationChange = config,
                promptRunning = true,
            )
        } else {
            stopWhilePrompt = null
            state.onStop(now = now, configurationChange = config)
            wantOpen = !config && state.locked
        }
    }

    fun onDestroy() {
        wantOpen = false
        cancelPrompt()
    }

    override fun open() {
        if (!state.locked) return
        if (running) return
        if (!resumed || activity.isFinishing) {
            wantOpen = true
            return
        }
        startPrompt()
    }

    override suspend fun change(choice: AppLockChoice): Boolean {
        if (choice == state.choice) return true
        if (choice != AppLockChoice.OFF && !state.deviceSecure) return false
        if (!state.deviceSecure) {
            state.changeChoice(choice)
            return true
        }
        if (!resumed || running) return false
        val result = CompletableDeferred<Boolean>()
        promptChange = choice
        promptResult = result
        if (!startPrompt()) {
            promptChange = null
            promptResult = null
            return false
        }
        return try {
            result.await()
        } finally {
            if (promptResult === result) {
                cancelPrompt()
            }
        }
    }

    private fun startPrompt(): Boolean {
        if (running) return false
        val biometricPrompt = try {
            val builder = BiometricPrompt.Builder(activity)
                .setTitle(activity.getString(R.string.lock_prompt_title))
            allowDeviceCredential(builder)
            builder.build()
        } catch (_: Exception) {
            return false
        }
        val signal = CancellationSignal()
        running = true
        cancellation = signal
        wantOpen = false
        return try {
            biometricPrompt.authenticate(signal, activity.mainExecutor, callback)
            true
        } catch (_: Exception) {
            detachPrompt()
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun allowDeviceCredential(builder: BiometricPrompt.Builder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL,
            )
        } else {
            builder.setDeviceCredentialAllowed(true)
        }
    }

    private fun detachPrompt(): Pair<AppLockChoice?, CompletableDeferred<Boolean>?> {
        val change = promptChange
        val deferred = promptResult
        running = false
        cancellation = null
        promptChange = null
        promptResult = null
        return change to deferred
    }

    private fun cancelPrompt() {
        val signal = cancellation
        val (change, deferred) = detachPrompt()
        stopWhilePrompt = null
        if (change != null) deferred?.complete(false)
        if (signal != null) {
            runCatching { signal.cancel() }
        }
    }

    private val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
            if (!running) return
            val (change, deferred) = detachPrompt()
            stopWhilePrompt = null
            wantOpen = false
            if (change != null) {
                state.changeChoice(change)
                deferred?.complete(true)
            } else {
                state.unlock()
            }
        }

        override fun onAuthenticationFailed() {
            // One wrong try: the system prompt stays on screen.
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
            if (!running) return
            val (change, deferred) = detachPrompt()
            val missedStop = stopWhilePrompt
            stopWhilePrompt = null
            if (errorCode == ERROR_NO_DEVICE_CREDENTIAL) {
                // No screen lock anymore: nobody could open the app otherwise.
                state.refreshDeviceSecure()
                if (change == null && !state.deviceSecure) {
                    state.unlock()
                }
            }
            deferred?.complete(false)
            if (missedStop != null) {
                val stillStopped = !started
                state.onPromptEnded(stoppedAt = missedStop, stillStopped = stillStopped)
                if (stillStopped && state.locked) {
                    wantOpen = true
                }
            }
        }
    }

    private companion object {
        // BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL
        const val ERROR_NO_DEVICE_CREDENTIAL = 14
    }
}
