package io.github.guluevruslan.bybb.ui.item

import androidx.compose.runtime.Composable
import io.github.guluevruslan.bybb.core.catalog.CatalogExercise
import io.github.guluevruslan.bybb.core.catalog.Equipment
import io.github.guluevruslan.bybb.core.format.Format
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.core.format.stepIn
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.activity_by_time
import io.github.guluevruslan.bybb.ui.generated.resources.decimal_separator
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_ab_wheel
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_barbell
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_bodyweight
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_cable
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_dumbbells
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_kettlebell
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_machine
import io.github.guluevruslan.bybb.ui.generated.resources.equipment_pullup_bar
import io.github.guluevruslan.bybb.ui.generated.resources.group_abs
import io.github.guluevruslan.bybb.ui.generated.resources.group_arms
import io.github.guluevruslan.bybb.ui.generated.resources.group_back
import io.github.guluevruslan.bybb.ui.generated.resources.group_cardio
import io.github.guluevruslan.bybb.ui.generated.resources.group_chest
import io.github.guluevruslan.bybb.ui.generated.resources.group_glutes
import io.github.guluevruslan.bybb.ui.generated.resources.group_legs
import io.github.guluevruslan.bybb.ui.generated.resources.group_shoulders
import io.github.guluevruslan.bybb.ui.generated.resources.item_no_rest
import io.github.guluevruslan.bybb.ui.generated.resources.item_no_rest_step
import io.github.guluevruslan.bybb.ui.generated.resources.item_rest
import io.github.guluevruslan.bybb.ui.generated.resources.item_rest_step
import io.github.guluevruslan.bybb.ui.generated.resources.minutes_count
import io.github.guluevruslan.bybb.ui.generated.resources.own_activity
import io.github.guluevruslan.bybb.ui.generated.resources.own_details
import io.github.guluevruslan.bybb.ui.workout.weightUnitLabel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun itemDetails(draft: ItemDraft): String {
    val separator = stringResource(Res.string.decimal_separator).first()
    val unit = draft.unit
    val unitLabel = weightUnitLabel(unit)
    val step = Format.weight(
        stepIn(draft.weightStepGrams ?: draft.stepGrams, unit),
        separator,
        unit,
    )
    return when (draft.kind) {
        ItemKind.ACTIVITY -> pluralStringResource(
            Res.plurals.minutes_count,
            draft.minutes,
            draft.minutes,
        )
        ItemKind.WEIGHT -> if (draft.restSeconds == 0) {
            stringResource(Res.string.item_no_rest_step, step, unitLabel)
        } else {
            stringResource(
                Res.string.item_rest_step,
                Format.duration(draft.restSeconds),
                step,
                unitLabel,
            )
        }
        ItemKind.REPS, ItemKind.TIMED -> if (draft.restSeconds == 0) {
            stringResource(Res.string.item_no_rest)
        } else {
            stringResource(
                Res.string.item_rest,
                Format.duration(draft.restSeconds),
            )
        }
    }
}

@Composable
fun catalogDetails(item: CatalogExercise, query: String, language: String): String {
    val latin = query.any { it in 'a'..'z' || it in 'A'..'Z' }
    if (language == "ru" && latin) return item.nameEn
    if (item.own) {
        if (item.section == CatalogSection.ACTIVITY) {
            return stringResource(Res.string.own_activity)
        }
        val group = item.group?.let { muscleGroupLabel(it) }
        return listOfNotNull(group, stringResource(Res.string.own_details)).joinToString(", ")
    }
    if (item.section == CatalogSection.ACTIVITY) {
        return stringResource(Res.string.activity_by_time)
    }
    val group = item.group?.let { muscleGroupLabel(it) }
    val equipment = item.equipment.label?.let { stringResource(it) }
    return listOfNotNull(group, equipment).joinToString(", ")
}

@Composable
fun muscleGroupLabel(group: MuscleGroup): String = stringResource(group.label)

private val MuscleGroup.label: StringResource
    get() = when (this) {
        MuscleGroup.BACK -> Res.string.group_back
        MuscleGroup.CHEST -> Res.string.group_chest
        MuscleGroup.LEGS -> Res.string.group_legs
        MuscleGroup.GLUTES -> Res.string.group_glutes
        MuscleGroup.SHOULDERS -> Res.string.group_shoulders
        MuscleGroup.ARMS -> Res.string.group_arms
        MuscleGroup.ABS -> Res.string.group_abs
        MuscleGroup.CARDIO -> Res.string.group_cardio
    }

private val Equipment.label: StringResource?
    get() = when (this) {
        Equipment.BARBELL -> Res.string.equipment_barbell
        Equipment.DUMBBELL -> Res.string.equipment_dumbbells
        Equipment.MACHINE -> Res.string.equipment_machine
        Equipment.BODYWEIGHT -> Res.string.equipment_bodyweight
        Equipment.CABLE -> Res.string.equipment_cable
        Equipment.KETTLEBELL -> Res.string.equipment_kettlebell
        Equipment.PULLUP_BAR -> Res.string.equipment_pullup_bar
        Equipment.AB_WHEEL -> Res.string.equipment_ab_wheel
        Equipment.NONE -> null
    }
