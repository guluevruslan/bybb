package io.github.guluevruslan.bybb.ui.program

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.figure.FigureMove

data class NewProgramState(
    val name: String,
    val color: ProgramColor,
    val scheduleText: String?,
    val items: List<NewProgramItem>,
    val colorSheet: Boolean = false,
    val figure: String? = null,
    val pictureOpen: Boolean = false,
)

data class NewProgramItem(
    val id: String,
    val name: String,
    val details: String,
    val move: FigureMove,
)

val NewProgramState.canCreate: Boolean
    get() = name.trim().isNotEmpty()
