package io.github.guluevruslan.bybb.ui.log

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Draft state of the log screen that lives as long as one log token. */
internal class LogSession(initialNote: String) {
    var stopDirty by mutableStateOf(false)
    var stopDraft by mutableStateOf<LogDraft?>(null)
    var noteText by mutableStateOf(initialNote)
    var noteDirty by mutableStateOf(false)
    var noteEdited by mutableStateOf(false)
}
