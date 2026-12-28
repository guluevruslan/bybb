package io.github.guluevruslan.bybb.ui.food

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.guluevruslan.bybb.core.body.Sex
import io.github.guluevruslan.bybb.core.food.Activity
import io.github.guluevruslan.bybb.core.food.Formula
import io.github.guluevruslan.bybb.core.format.WeightUnit

/**
 * The state of the calorie calculator: its open form and input. It holds values only;
 * the screen of the Food tab stays in FoodState.
 */
@Stable
class CalcEditing(ui: CalcUi? = null) {
    /** The open calculator, or null when it is closed. */
    var ui: CalcUi? by mutableStateOf(ui)
        private set

    fun open(ui: CalcUi) {
        this.ui = ui
    }

    fun close() {
        ui = null
    }

    fun selectSource(source: CalcSource) {
        update { current ->
            val formula = if (
                source == CalcSource.HAND &&
                current.formula == Formula.KATCH &&
                parseCalcBodyFatTenths(current.bodyFatText) == null
            ) {
                Formula.MIFFLIN
            } else {
                current.formula
            }
            current.copy(source = source, formula = formula)
        }
    }

    fun selectSex(sex: Sex) {
        update { it.copy(sex = sex) }
    }

    fun changeAge(text: String) {
        update { it.copy(ageText = cleanCalcInt(text)) }
    }

    fun changeHeight(text: String, language: String = "ru") {
        update { it.copy(heightText = cleanOwnInput(text, language)) }
    }

    fun changeWeight(text: String, language: String = "ru") {
        update { it.copy(weightText = cleanOwnInput(text, language)) }
    }

    fun changeBodyFat(text: String, language: String = "ru") {
        update { it.copy(bodyFatText = cleanOwnInput(text, language)) }
    }

    fun changeGoal(text: String, language: String = "ru") {
        update { it.copy(goalWeightText = cleanOwnInput(text, language)) }
    }

    fun stepAge(direction: Int) {
        update { it.copy(ageText = stepCalcAge(it.ageText, direction)) }
    }

    fun stepHeight(direction: Int, language: String) {
        update { it.copy(heightText = stepCalcHeightMm(it.heightText, direction, language)) }
    }

    fun stepWeight(
        direction: Int,
        language: String,
        unit: WeightUnit = WeightUnit.KG,
    ) {
        update {
            it.copy(
                weightText = stepCalcWeightTenths(it.weightText, direction, language, unit),
            )
        }
    }

    fun stepBodyFat(direction: Int, language: String) {
        update {
            it.copy(
                bodyFatText = stepCalcBodyFatTenths(it.bodyFatText, direction, language),
            )
        }
    }

    fun stepGoal(
        direction: Int,
        language: String,
        placeholder: String = "",
        unit: WeightUnit = WeightUnit.KG,
    ) {
        update {
            it.copy(
                goalWeightText = stepCalcGoalTenths(
                    it.goalWeightText,
                    placeholder,
                    direction,
                    language,
                    unit,
                ),
            )
        }
    }

    fun setUpdateParams(checked: Boolean) {
        update { it.copy(updateParams = checked) }
    }

    fun selectActivity(activity: Activity) {
        update { it.copy(activity = activity) }
    }

    fun selectTempo(tempo: CalcTempo) {
        update { it.copy(tempo = tempo) }
    }

    fun selectFormula(formula: Formula) {
        update { it.copy(formula = formula) }
    }

    private fun update(block: (CalcUi) -> CalcUi) {
        val current = ui ?: return
        ui = block(current)
    }
}
