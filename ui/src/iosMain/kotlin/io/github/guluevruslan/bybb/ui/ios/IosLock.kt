package io.github.guluevruslan.bybb.ui.ios

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.lock.AppLock
import io.github.guluevruslan.bybb.core.lock.AppLockChoice
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.lock_reason
import io.github.guluevruslan.bybb.ui.lock.LockActions
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSUserDefaults
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthentication
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.CLOCK_MONOTONIC_RAW
import platform.posix.clock_gettime_nsec_np
import kotlin.coroutines.resume

/**
 * The lock of the app on iOS: Face ID, Touch ID or the phone code. It lives as long as the
 * process, so the next start is locked again. Main thread only.
 */
internal object IosLock : LockActions {
    private const val KEY = "app_lock"
    private val scope = MainScope()
    private val core = AppLock(
        choice = AppLock.choiceOr(NSUserDefaults.standardUserDefaults.stringForKey(KEY)),
        secure = isSecure(),
    )
    private val choiceFlow = MutableStateFlow(core.choice)

    /** True while the question of the system is on screen. */
    private var asking = false

    /** The app is in front and gets touches. */
    private var active = false
    private var wantOpen = false
    private var expectedReturn = false

    override var choice: AppLockChoice by mutableStateOf(core.choice)
        private set

    override var locked: Boolean by mutableStateOf(core.isLocked(now()))
        private set

    override var deviceSecure: Boolean by mutableStateOf(core.secure)
        private set

    /** The choice for work outside the screens, such as texts of notifications. */
    val choices: StateFlow<AppLockChoice> = choiceFlow.asStateFlow()

    /** Whether the content must be covered when the app stops being in front. */
    val coversContent: Boolean get() = choice != AppLockChoice.OFF && !locked && !asking

    /** Marks a window of the system that we open ourselves, such as the settings of the phone. */
    fun markOwnWindow() {
        expectedReturn = true
    }

    fun onActive() {
        active = true
        expectedReturn = false
        core.refreshSecure(isSecure())
        refresh()
        if (locked && wantOpen) open()
    }

    fun onInactive() {
        active = false
    }

    fun onBackground() {
        core.onStop(now(), ownWindow = expectedReturn)
        expectedReturn = false
        refresh()
        // The next return asks again, also when the last question was cancelled.
        wantOpen = locked
    }

    fun onForeground() {
        core.onStart(now(), secure = isSecure())
        refresh()
    }

    override fun open() {
        if (!locked || asking) return
        if (!active) {
            wantOpen = true
            return
        }
        wantOpen = false
        scope.launch {
            if (confirm()) core.unlock() else core.refreshSecure(isSecure())
            refresh()
        }
    }

    override suspend fun change(choice: AppLockChoice): Boolean {
        if (choice == core.choice) return true
        val secure = isSecure()
        if (choice != AppLockChoice.OFF && !secure) return false
        if (secure && (asking || !confirm())) return false
        NSUserDefaults.standardUserDefaults.setObject(choice.name, forKey = KEY)
        core.changeChoice(choice, now(), secure = secure)
        refresh()
        return true
    }

    @OptIn(ExperimentalForeignApi::class)
    private suspend fun confirm(): Boolean {
        asking = true
        try {
            val reason = getString(Res.string.lock_reason)
            val context = LAContext()
            return suspendCancellableCoroutine { next ->
                next.invokeOnCancellation { context.invalidate() }
                context.evaluatePolicy(LAPolicyDeviceOwnerAuthentication, reason) { success, _ ->
                    // The answer comes on a thread of the system.
                    dispatch_async(dispatch_get_main_queue()) {
                        if (next.isActive) next.resume(success)
                    }
                }
            }
        } finally {
            asking = false
        }
    }

    private fun refresh() {
        choice = core.choice
        choiceFlow.value = core.choice
        deviceSecure = core.secure
        locked = core.isLocked(now())
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun isSecure(): Boolean =
        LAContext().canEvaluatePolicy(LAPolicyDeviceOwnerAuthentication, error = null)

    /** Milliseconds of a clock that also runs while the phone sleeps. */
    @OptIn(ExperimentalForeignApi::class)
    private fun now(): Long =
        (clock_gettime_nsec_np(CLOCK_MONOTONIC_RAW.toUInt()) / NANOS_IN_MILLI).toLong()

    private const val NANOS_IN_MILLI = 1_000_000uL
}
