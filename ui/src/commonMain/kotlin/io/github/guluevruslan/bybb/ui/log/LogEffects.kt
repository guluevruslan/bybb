package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.withFrameNanos
import io.github.guluevruslan.bybb.ui.AppScreen
import io.github.guluevruslan.bybb.ui.AppState
import io.github.guluevruslan.bybb.ui.WorkoutActions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val NoteSaveNanos = 500_000_000L

/**
 * Effects of the log screen. They are written by hand because they write while
 * the page is leaving, when a page scope is already cancelled.
 */
@Composable
internal fun LogEffects(
    draft: LogDraft,
    logToken: Int,
    exerciseId: String,
    session: LogSession,
    state: AppState,
    scope: CoroutineScope,
    writes: Mutex,
    workoutActions: WorkoutActions,
    saveChangesFailed: String,
    showMessage: (String) -> Unit,
    controller: LogController,
) {
    val stopCorrectionDirty = draft.correction?.afterStop == true && draft.changed
    SideEffect {
        session.stopDirty = stopCorrectionDirty
        session.stopDraft = if (stopCorrectionDirty) draft else null
    }

    LaunchedEffect(logToken, session.noteDirty, session.noteText, exerciseId) {
        if (!session.noteDirty) return@LaunchedEffect
        val text = session.noteText
        var start: Long? = null
        while (true) {
            val time = withFrameNanos { it }
            if (start == null) start = time
            if (time - start >= NoteSaveNanos) break
        }
        try {
            writes.withLock {
                withContext(NonCancellable) {
                    workoutActions.setExerciseNote(exerciseId, text)
                }
            }
            if (state.logId == logToken && session.noteText == text) {
                session.noteDirty = false
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            showMessage(saveChangesFailed)
        }
    }

    DisposableEffect(logToken, exerciseId) {
        onDispose {
            if (session.noteDirty) {
                val text = session.noteText
                session.noteDirty = false
                CoroutineScope(scope.coroutineContext + NonCancellable).launch {
                    try {
                        writes.withLock {
                            withContext(NonCancellable) {
                                workoutActions.setExerciseNote(exerciseId, text)
                            }
                        }
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        if (state.logId == logToken && session.noteText == text) {
                            session.noteDirty = true
                        }
                        showMessage(saveChangesFailed)
                    }
                }
            }
        }
    }

    DisposableEffect(logToken, exerciseId) {
        onDispose {
            val savedDraft = session.stopDraft
            if (session.stopDirty && savedDraft != null) {
                val left = state.logId != logToken ||
                    AppScreen.Log !in state.screens
                if (left) {
                    session.stopDirty = false
                    session.stopDraft = null
                    CoroutineScope(scope.coroutineContext + NonCancellable).launch {
                        try {
                            controller.saveStoppedCorrection(savedDraft, writes)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            showMessage(saveChangesFailed)
                        }
                    }
                }
            }
        }
    }
}
