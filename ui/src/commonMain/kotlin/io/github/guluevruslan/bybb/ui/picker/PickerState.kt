package io.github.guluevruslan.bybb.ui.picker

import io.github.guluevruslan.bybb.core.catalog.ActivityGroup
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.figure.FigureMove

enum class PickerGroup(val muscle: MuscleGroup?) {
    ALL(null),
    BACK(MuscleGroup.BACK),
    CHEST(MuscleGroup.CHEST),
    LEGS(MuscleGroup.LEGS),
    GLUTES(MuscleGroup.GLUTES),
    SHOULDERS(MuscleGroup.SHOULDERS),
    ARMS(MuscleGroup.ARMS),
    ABS(MuscleGroup.ABS),
    CARDIO(MuscleGroup.CARDIO),
}

data class PickerItem(
    val id: String,
    val name: String,
    val details: String,
    val move: FigureMove,
    val chosen: Boolean,
    val activityGroup: ActivityGroup? = null,
)

data class PickerState(
    val backTitle: String,
    val purpose: String,
    val query: String,
    val section: CatalogSection,
    val group: PickerGroup,
    val items: List<PickerItem>,
    val chosenCount: Int,
)

fun pickerSearching(query: String): Boolean = query.any { it.isLetterOrDigit() }

fun pickerActivity(section: CatalogSection, query: String): Boolean =
    section == CatalogSection.ACTIVITY && !pickerSearching(query)

val PickerState.searching: Boolean
    get() = pickerSearching(query)
