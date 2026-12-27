package io.github.guluevruslan.bybb.ui.workout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.guluevruslan.bybb.core.format.WeightUnit
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.weight_unit_kg
import io.github.guluevruslan.bybb.ui.generated.resources.weight_unit_kg_long
import io.github.guluevruslan.bybb.ui.generated.resources.weight_unit_lb
import io.github.guluevruslan.bybb.ui.generated.resources.weight_unit_lb_long
import org.jetbrains.compose.resources.stringResource

/** The unit of weight of the running app, provided once at the root of BybbApp. */
val LocalWeightUnit = staticCompositionLocalOf { WeightUnit.KG }

/** The short unit shown next to a weight: "kg", "кг" or "lb". */
@Composable
fun weightUnitLabel(unit: WeightUnit = LocalWeightUnit.current): String = stringResource(
    when (unit) {
        WeightUnit.KG -> Res.string.weight_unit_kg
        WeightUnit.LB -> Res.string.weight_unit_lb
    },
)

/** The unit word used inside an accessibility description. */
@Composable
fun weightUnitDescription(unit: WeightUnit = LocalWeightUnit.current): String = stringResource(
    when (unit) {
        WeightUnit.KG -> Res.string.weight_unit_kg_long
        WeightUnit.LB -> Res.string.weight_unit_lb_long
    },
)
