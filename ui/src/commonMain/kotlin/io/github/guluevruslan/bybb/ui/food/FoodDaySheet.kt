package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.core.food.DayChoice
import io.github.guluevruslan.bybb.core.food.Eaten
import io.github.guluevruslan.bybb.core.food.MealList
import io.github.guluevruslan.bybb.core.food.Norm
import io.github.guluevruslan.bybb.core.food.NormDays
import io.github.guluevruslan.bybb.core.food.ownerOf
import io.github.guluevruslan.bybb.data.FoodDay
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.PillAddChip
import io.github.guluevruslan.bybb.ui.components.PillChip
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.RadioRow
import io.github.guluevruslan.bybb.ui.components.SheetTitle
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import kotlinx.datetime.LocalDate

/** The open choice of the norm and the meal list for one day, before "Done". */
data class DaySheetState(
    val day: LocalDate,
    val originalChoice: DayChoice?,
    val originalMeals: List<String>?,
    val choice: DayChoice?,
    val meals: List<String>?,
    val listId: String?,
)

/** One norm choice of the day sheet. [choice] is the value to select when tapped. */
data class DaySheetNormRow(
    val key: String,
    val title: String,
    val subtitle: String,
    val color: Int?,
    val selected: Boolean,
    val choice: DayChoice?,
)

/** One meal list chip of the day sheet. */
data class DaySheetMealChip(
    val id: String,
    val label: String,
    val selected: Boolean,
)

enum class DayTrainingAction {
    REMOVE,
    RESTORE,
}

/** The card at the top of the day sheet that explains or returns a training day. */
data class DayTrainingCard(
    val key: String,
    val title: String,
    val subtitle: String?,
    val actionText: String?,
    val action: DayTrainingAction?,
    val programId: String?,
)

/** Everything the day sheet shows. */
data class DaySheetView(
    val title: String,
    val cards: List<DayTrainingCard>,
    val normRows: List<DaySheetNormRow>,
    val newNormText: String,
    val mealsTitle: String,
    val mealChips: List<DaySheetMealChip>,
    val newMealText: String,
    val note: String,
    val doneText: String,
)

/**
 * The meal list that is shown selected when the day sheet opens: the list of the day's
 * own meals when it matches one, otherwise the meal list of [normId].
 */
fun daySheetInitialListId(
    data: FoodDay,
    normId: String?,
    norms: List<Norm>,
    mealLists: List<MealList>,
): String? {
    val own = data.meals
    if (own != null) return mealLists.firstOrNull { it.meals == own }?.id
    val id = normId
        ?.let { normId -> norms.firstOrNull { it.id == normId }?.mealListId }
        ?: return null
    return id.takeIf { listId -> mealLists.any { it.id == listId } }
}

/**
 * Builds the day sheet of [day] from its stored [data], the draft [draftChoice] and
 * [draftListId], the norms, meal lists and training-day sources of the day.
 */
fun daySheetView(
    day: LocalDate,
    today: LocalDate,
    data: FoodDay,
    norms: List<Norm>,
    mealLists: List<MealList>,
    trainingDays: (LocalDate) -> Boolean,
    counting: Boolean,
    draftChoice: DayChoice?,
    draftListId: String?,
    trainingInfo: DayTrainingInfo,
    language: String,
): DaySheetView {
    val ru = isRussian(language)
    val scheduleNorm = if (counting) ownerOf(norms, day, trainingDays) else null
    val scheduleId = scheduleNorm?.id
    val eatenKcal = Eaten.sum(data.entries.map { it.eaten }).kcalRounded()

    val scheduleSuffix = if (ru) "по расписанию" else "by schedule"
    val normRows = buildList {
        val noNormSelected = draftChoice == DayChoice.WithoutNorm ||
            (draftChoice == null && scheduleId == null)
        add(
            DaySheetNormRow(
                key = "none",
                title = if (ru) "Без нормы" else "Without norm",
                subtitle = if (ru) "Только сколько съедено" else "Only what was eaten",
                color = null,
                selected = noNormSelected,
                choice = DayChoice.WithoutNorm,
            ),
        )
        for (norm in norms) {
            val remaining = norm.macros.kcal - eatenKcal
            val base = "${kcalText(norm.macros.kcal, language)}, " + if (ru) {
                "останется ${numberText(remaining, language)}"
            } else {
                "${numberText(remaining, language)} left"
            }
            val subtitle = if (scheduleId == norm.id) "$base, $scheduleSuffix" else base
            val selected = when (draftChoice) {
                DayChoice.WithoutNorm -> false
                is DayChoice.Norm -> draftChoice.id == norm.id
                null -> scheduleId == norm.id
            }
            add(
                DaySheetNormRow(
                    key = norm.id,
                    title = norm.name,
                    subtitle = subtitle,
                    color = norm.color,
                    selected = selected,
                    choice = if (scheduleId == norm.id) null else DayChoice.Norm(norm.id),
                ),
            )
        }
    }

    val byTraining = counting &&
        data.choice == null &&
        scheduleNorm != null &&
        scheduleNorm.days is NormDays.ByTraining &&
        (scheduleNorm.days as NormDays.ByTraining).training &&
        trainingDays(day)
    val reason = if (ru) "поэтому такая норма" else "so this norm applies"
    val cards = buildList {
        if (byTraining) {
            for (program in trainingInfo.planned) {
                add(
                    DayTrainingCard(
                        key = "plan:${program.programId}",
                        title = if (ru) "Тренировка по плану" else "Planned workout",
                        subtitle = "${program.name}, $reason",
                        actionText = if (ru) "Убрать" else "Remove",
                        action = DayTrainingAction.REMOVE,
                        programId = program.programId,
                    ),
                )
            }
            if (trainingInfo.done.isNotEmpty()) {
                val names = trainingInfo.done.joinToString(", ")
                val title = if (day == today) {
                    if (ru) "Сегодня тренировка: $names" else "Training today: $names"
                } else {
                    if (ru) "Тренировка: $names" else "Training: $names"
                }
                add(
                    DayTrainingCard(
                        key = "done",
                        title = title,
                        subtitle = reason,
                        actionText = null,
                        action = null,
                        programId = null,
                    ),
                )
            }
        }
        if (day >= today) {
            for (program in trainingInfo.removed) {
                add(
                    DayTrainingCard(
                        key = "removed:${program.programId}",
                        title = if (ru) {
                            "Тренировка убрана из плана"
                        } else {
                            "Workout removed from plan"
                        },
                        subtitle = program.name,
                        actionText = if (ru) "Вернуть" else "Return",
                        action = DayTrainingAction.RESTORE,
                        programId = program.programId,
                    ),
                )
            }
        }
    }

    return DaySheetView(
        title = dayTitle(day, today, language),
        cards = cards,
        normRows = normRows,
        newNormText = when {
            norms.isEmpty() -> if (ru) "Создать норму" else "Create norm"
            else -> if (ru) "Новая норма" else "New norm"
        },
        mealsTitle = if (ru) "Приёмы пищи" else "Meals",
        mealChips = mealLists.map { list ->
            DaySheetMealChip(
                id = list.id,
                label = list.name,
                selected = list.id == draftListId,
            )
        },
        newMealText = if (ru) "Новый" else "New",
        note = if (ru) {
            "Изменится только этот день. На каждый день – в настройке питания."
        } else {
            "Only this day changes. For every day, use Nutrition settings."
        },
        doneText = if (ru) "Готово" else "Done",
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FoodDaySheet(
    view: DaySheetView,
    enabled: Boolean,
    onClose: () -> Unit,
    onNorm: (DayChoice?) -> Unit,
    onNewNorm: () -> Unit,
    onMealList: (String) -> Unit,
    onNewMealList: () -> Unit,
    onTrainingAction: (DayTrainingCard) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    BottomSheet(
        onClose = onClose,
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(view.title)
        for (card in view.cards) {
            DayTrainingCardRow(
                card = card,
                enabled = enabled,
                onAction = onTrainingAction,
            )
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            for (row in view.normRows) {
                RadioRow(
                    title = row.title,
                    subtitle = row.subtitle,
                    selected = row.selected,
                    color = row.color,
                    onClick = { if (enabled) onNorm(row.choice) },
                )
            }
        }
        TextAction(
            text = view.newNormText,
            icon = BybbIconKind.PLUS,
            onClick = { if (enabled) onNewNorm() },
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionHeading(view.mealsTitle)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (chip in view.mealChips) {
                    PillChip(
                        text = chip.label,
                        selected = chip.selected,
                        onClick = { if (enabled) onMealList(chip.id) },
                    )
                }
                PillAddChip(
                    text = view.newMealText,
                    onClick = { if (enabled) onNewMealList() },
                )
            }
        }
        Text(
            text = view.note,
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = colors.secondaryText,
        )
        PrimaryButton(
            text = view.doneText,
            onClick = onDone,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DayTrainingCardRow(
    card: DayTrainingCard,
    enabled: Boolean,
    onAction: (DayTrainingCard) -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.field)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = card.title,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W600,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.text,
            )
            val subtitle = card.subtitle
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
            }
        }
        val actionText = card.actionText
        if (actionText != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled, role = Role.Button) { onAction(card) }
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionText,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W700,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.primaryText,
                )
            }
        }
    }
}

internal fun saveDaySheet(sheet: DaySheetState?): ArrayList<Any> {
    if (sheet == null) return ArrayList()
    return arrayListOf(
        sheet.day.toString(),
        encodeDayChoice(sheet.originalChoice),
        encodeDayChoice(sheet.choice),
        sheet.listId ?: "",
        sheet.originalMeals?.let { ArrayList(it) } ?: "",
        sheet.meals?.let { ArrayList(it) } ?: "",
    )
}

internal fun restoreDaySheet(value: Any?): DaySheetState? {
    val raw = value as? List<*> ?: return null
    if (raw.size < 6) return null
    val dayText = raw[0] as? String ?: return null
    val day = runCatching { LocalDate.parse(dayText) }.getOrNull() ?: return null
    return DaySheetState(
        day = day,
        originalChoice = decodeDayChoice(raw[1] as? String),
        originalMeals = daySheetMeals(raw[4]),
        choice = decodeDayChoice(raw[2] as? String),
        meals = daySheetMeals(raw[5]),
        listId = (raw[3] as? String)?.takeIf { it.isNotEmpty() },
    )
}

private fun encodeDayChoice(choice: DayChoice?): String = when (choice) {
    null -> ""
    DayChoice.WithoutNorm -> "NONE"
    is DayChoice.Norm -> "NORM:${choice.id}"
}

private fun decodeDayChoice(raw: String?): DayChoice? = when {
    raw.isNullOrEmpty() -> null
    raw == "NONE" -> DayChoice.WithoutNorm
    raw.startsWith("NORM:") -> DayChoice.Norm(raw.removePrefix("NORM:"))
    else -> null
}

private fun daySheetMeals(value: Any?): List<String>? {
    val list = value as? List<*> ?: return null
    if (list.isEmpty()) return null
    return list.mapNotNull { it as? String }
}
