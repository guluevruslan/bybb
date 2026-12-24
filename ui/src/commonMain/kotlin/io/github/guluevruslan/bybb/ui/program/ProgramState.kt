package io.github.guluevruslan.bybb.ui.program

import io.github.guluevruslan.bybb.core.color.ProgramColor

data class ProgramState(
    val name: String,
    val color: ProgramColor,
    val countText: String,
    val scheduleText: String,
    val items: List<NewProgramItem>,
    val start: ProgramStart,
    val runningName: String = "",
)

enum class ProgramStart {
    READY,
    EMPTY,
    RUNNING_THIS,
    RUNNING_OTHER,
}
