package io.github.guluevruslan.bybb.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.ui.BybbApp
import io.github.guluevruslan.bybb.ui.rememberAppState
import kotlin.time.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(currentDate())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = application as BybbApplication
            val state = rememberAppState()
            BackHandler(enabled = state.canGoBack) { state.back() }
            BybbApp(
                state = state,
                programs = app.programs.programs,
                createProgram = { app.programs.create(it) },
                today = today,
                dark = isSystemInDarkTheme(),
            )
        }
    }

    override fun onResume() {
        super.onResume()
        today = currentDate()
    }
}

private fun currentDate(): LocalDate =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
