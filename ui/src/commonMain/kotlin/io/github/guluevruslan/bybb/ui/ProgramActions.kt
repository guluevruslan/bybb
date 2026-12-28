package io.github.guluevruslan.bybb.ui

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.schedule.Schedule
import io.github.guluevruslan.bybb.data.NewProgram
import io.github.guluevruslan.bybb.data.ProgramItem
import kotlinx.datetime.LocalDate

interface ProgramActions {
    suspend fun create(new: NewProgram): String
    suspend fun changeItems(id: String, change: (List<ProgramItem>) -> List<ProgramItem>)
    suspend fun change(
        id: String,
        name: String,
        color: ProgramColor,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    )
    suspend fun save(
        id: String,
        name: String,
        color: ProgramColor,
        figure: String?,
        notifyDuring: Boolean?,
        change: (List<ProgramItem>) -> List<ProgramItem>,
    ) {
        change(id, name, color, change)
        setFigure(id, figure)
        setNotifyDuring(id, notifyDuring)
    }
    suspend fun setFigure(id: String, figure: String?)
    suspend fun setSchedule(id: String, schedule: Schedule?)
    suspend fun setNotifyDuring(id: String, notifyDuring: Boolean?)
    suspend fun copy(id: String, name: String): String
    suspend fun delete(id: String)
    suspend fun skipDay(programId: String, day: LocalDate, today: LocalDate)
    suspend fun restoreDay(programId: String, day: LocalDate)
}
