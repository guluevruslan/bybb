package io.github.guluevruslan.bybb.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.color.ProgramColor

enum class AppScreen {
    Home,
    NewProgram,
}

@Stable
class AppState internal constructor(
    screens: List<AppScreen>,
    name: String,
    color: ProgramColor,
    colorSheet: Boolean,
    draftId: Int,
) {
    constructor() : this(
        screens = listOf(AppScreen.Home),
        name = "",
        color = ProgramColor.MAIN.first(),
        colorSheet = false,
        draftId = 0,
    )

    private val stack = mutableStateListOf<AppScreen>().apply { addAll(screens) }

    val screen: AppScreen get() = stack.last()

    val canGoBack: Boolean get() = stack.size > 1

    var draftId: Int = draftId

    var name by mutableStateOf(name)

    var color by mutableStateOf(color)

    var colorSheet by mutableStateOf(colorSheet)

    internal val screens: List<AppScreen> get() = stack

    fun openNewProgram() {
        if (screen == AppScreen.NewProgram) return
        draftId += 1
        name = ""
        color = ProgramColor.MAIN.first()
        colorSheet = false
        stack.add(AppScreen.NewProgram)
    }

    fun back() {
        when {
            colorSheet -> colorSheet = false
            stack.size > 1 -> stack.removeAt(stack.lastIndex)
        }
    }

    fun finishNewProgram(draftId: Int) {
        if (screen != AppScreen.NewProgram || this.draftId != draftId) return
        colorSheet = false
        stack.removeAt(stack.lastIndex)
    }

    companion object {
        val Saver: Saver<AppState, Any> = listSaver(
            save = { state ->
                listOf(
                    state.screens.joinToString(",") { it.name },
                    state.name,
                    state.color.rgb,
                    state.colorSheet,
                    state.draftId,
                )
            },
            restore = { values ->
                val screens = (values[0] as String)
                    .split(",")
                    .filter { it.isNotEmpty() }
                    .map(AppScreen::valueOf)
                    .ifEmpty { listOf(AppScreen.Home) }
                AppState(
                    screens = screens,
                    name = values[1] as String,
                    color = ProgramColor(values[2] as Int),
                    colorSheet = values[3] as Boolean,
                    draftId = values[4] as Int,
                )
            },
        )
    }
}

@Composable
fun rememberAppState(): AppState = rememberSaveable(saver = AppState.Saver) { AppState() }
