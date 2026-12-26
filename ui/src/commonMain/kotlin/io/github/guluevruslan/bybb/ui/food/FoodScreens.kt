package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.BottomBar
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.MainTab
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.ReorderItem
import io.github.guluevruslan.bybb.ui.components.ReorderList
import io.github.guluevruslan.bybb.ui.components.ScreenHeader
import io.github.guluevruslan.bybb.ui.components.SettingsButton
import io.github.guluevruslan.bybb.ui.components.TextAction
import io.github.guluevruslan.bybb.ui.components.fitTextStyle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_change_later
import io.github.guluevruslan.bybb.ui.generated.resources.food_done
import io.github.guluevruslan.bybb.ui.generated.resources.food_how
import io.github.guluevruslan.bybb.ui.generated.resources.food_meals_every_day
import io.github.guluevruslan.bybb.ui.generated.resources.food_meals_hint
import io.github.guluevruslan.bybb.ui.generated.resources.food_meals_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_meals_without_norm
import io.github.guluevruslan.bybb.ui.generated.resources.food_mine_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_new_meal_list
import io.github.guluevruslan.bybb.ui.generated.resources.food_new_norm
import io.github.guluevruslan.bybb.ui.generated.resources.food_norm_plan
import io.github.guluevruslan.bybb.ui.generated.resources.food_norms_empty
import io.github.guluevruslan.bybb.ui.generated.resources.food_norms_section
import io.github.guluevruslan.bybb.ui.generated.resources.food_own_food_empty
import io.github.guluevruslan.bybb.ui.generated.resources.food_own_meal
import io.github.guluevruslan.bybb.ui.generated.resources.food_settings_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_with_norm
import io.github.guluevruslan.bybb.ui.generated.resources.food_with_norm_sub
import io.github.guluevruslan.bybb.ui.generated.resources.food_without_norm
import io.github.guluevruslan.bybb.ui.generated.resources.food_without_norm_sub
import io.github.guluevruslan.bybb.ui.settings.SettingsRow
import io.github.guluevruslan.bybb.ui.settings.SettingsScaffold
import io.github.guluevruslan.bybb.ui.settings.SettingsTitle
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

/** A 42 sp maximum title that shrinks to stay on one line without being cut. */
@Composable
internal fun FoodFittedTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val measurer = rememberTextMeasurer()
    val base = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 42.sp,
        lineHeight = 42.sp,
    )
    BoxWithConstraints(modifier = modifier) {
        val widthPx = constraints.maxWidth
        val fitted = remember(text, widthPx) {
            if (widthPx <= 0) {
                base
            } else {
                fitTextStyle(
                    textMeasurer = measurer,
                    text = text,
                    widthPx = widthPx,
                    maxHeightPx = Int.MAX_VALUE,
                    style = base,
                    minFontSize = 8.sp,
                    maxFontSize = 42.sp,
                    maxLines = 1,
                    keepWordsWhole = false,
                ).style.let { style -> style.copy(lineHeight = style.fontSize) }
            }
        }
        Text(
            text = text,
            style = fitted,
            color = colors.text,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
internal fun FoodFirstScreen(
    onWithNorm: () -> Unit,
    onWithoutNorm: () -> Unit,
    onWorkouts: () -> Unit,
    onHistory: () -> Unit,
    onAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FoodFittedTitle(
                        text = stringResource(Res.string.food_title),
                        modifier = Modifier.weight(1f),
                    )
                    SettingsButton(onClick = onAppSettings)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.food_how),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W700,
                            fontSize = 20.sp,
                            lineHeight = 27.sp,
                        ),
                        color = colors.text,
                    )
                    FoodChoiceCard(
                        title = stringResource(Res.string.food_with_norm),
                        subtitle = stringResource(Res.string.food_with_norm_sub),
                        onClick = onWithNorm,
                    )
                    FoodChoiceCard(
                        title = stringResource(Res.string.food_without_norm),
                        subtitle = stringResource(Res.string.food_without_norm_sub),
                        onClick = onWithoutNorm,
                    )
                    Text(
                        text = stringResource(Res.string.food_change_later),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 16.sp,
                            lineHeight = 21.6.sp,
                        ),
                        color = colors.secondaryText,
                    )
                }
            }
        }
        FoodBottomBar(
            selected = MainTab.FOOD,
            onWorkouts = onWorkouts,
            onHistory = onHistory,
        )
    }
}

@Composable
private fun FoodChoiceCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = typography.headingFont,
                    fontWeight = FontWeight.W800,
                    fontSize = 32.sp,
                    lineHeight = 32.sp,
                ),
                color = colors.text,
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 16.sp,
                    lineHeight = 21.6.sp,
                ),
                color = colors.secondaryText,
            )
        }
        BybbIcon(
            icon = BybbIconKind.NEXT,
            contentDescription = null,
            size = 24.dp,
            color = colors.text,
        )
    }
}

@Composable
internal fun FoodMealsScreen(
    state: FoodState,
    onBack: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    var viewport by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val rows = state.meals.map { meal ->
        ReorderItem(
            id = meal.name,
            name = meal.name,
            removable = false,
            checked = meal.marked,
        )
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            ) {
                ScreenHeader(
                    title = if (state.mealsOrigin == FoodScreen.SETTINGS) {
                        stringResource(Res.string.food_settings_title)
                    } else {
                        stringResource(Res.string.food_title)
                    },
                    onBack = onBack,
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .onGloballyPositioned { viewport = it }
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(Res.string.food_meals_title),
                    style = TextStyle(
                        fontFamily = typography.headingFont,
                        fontWeight = FontWeight.W800,
                        fontSize = 42.sp,
                        lineHeight = 42.sp,
                    ),
                    color = colors.text,
                )
                Text(
                    text = stringResource(Res.string.food_meals_hint),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = colors.secondaryText,
                )
                ReorderList(
                    items = rows,
                    onMove = state::moveMeal,
                    onRemove = {},
                    scrollState = scroll,
                    viewport = { viewport },
                    onMoveItem = state::moveMealById,
                    showNumbers = false,
                    handleLeading = true,
                    rowMinHeight = 56.dp,
                    nameFontSize = 17.sp,
                    nameLineHeight = 23.sp,
                    onToggle = state::toggleMeal,
                )
                TextAction(
                    text = stringResource(Res.string.food_own_meal),
                    icon = BybbIconKind.PLUS,
                    onClick = state::openMealSheet,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            PrimaryButton(
                text = stringResource(Res.string.food_done),
                onClick = onDone,
                enabled = state.canDone(),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun FoodSettingsScreen(
    norms: List<NormRowView>,
    mealLists: List<MealListRowView>,
    mealsSubtitle: String,
    ownFoodValue: String,
    ownFoodSubtitle: String,
    onBack: () -> Unit,
    onMeals: () -> Unit,
    onNorm: (String) -> Unit,
    onNewNorm: () -> Unit,
    onMealList: (String) -> Unit,
    onNewMealList: () -> Unit,
    onOwnFood: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasNorms = norms.isNotEmpty()
    SettingsScaffold(
        backTitle = stringResource(Res.string.food_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        SettingsTitle(stringResource(Res.string.food_settings_title))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SectionHeading(stringResource(Res.string.food_norms_section))
            if (hasNorms) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    for (row in norms) {
                        FoodNormRow(
                            title = row.title,
                            subtitle = row.subtitle,
                            color = row.color,
                            onClick = { onNorm(row.id) },
                        )
                    }
                }
            } else {
                NoteText(stringResource(Res.string.food_norms_empty))
            }
            TextAction(
                text = stringResource(Res.string.food_new_norm),
                icon = BybbIconKind.PLUS,
                onClick = onNewNorm,
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SectionHeading(stringResource(Res.string.food_meals_title))
            Column(modifier = Modifier.fillMaxWidth()) {
                if (hasNorms) {
                    for (row in mealLists) {
                        SettingsRow(
                            title = row.title,
                            value = row.subtitle,
                            onClick = { onMealList(row.id) },
                        )
                    }
                    SettingsRow(
                        title = stringResource(Res.string.food_meals_without_norm),
                        value = mealsSubtitle,
                        onClick = onMeals,
                    )
                } else {
                    SettingsRow(
                        title = stringResource(Res.string.food_meals_every_day),
                        value = mealsSubtitle,
                        onClick = onMeals,
                    )
                }
            }
            if (hasNorms) {
                TextAction(
                    text = stringResource(Res.string.food_new_meal_list),
                    icon = BybbIconKind.PLUS,
                    onClick = onNewMealList,
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SectionHeading(stringResource(Res.string.food_mine_title))
            SettingsRow(
                title = ownFoodValue,
                value = ownFoodSubtitle,
                onClick = onOwnFood,
            )
        }
    }
}

@Composable
private fun FoodBottomBar(
    selected: MainTab,
    onWorkouts: () -> Unit,
    onHistory: () -> Unit,
) {
    BottomBar(
        selected = selected,
        onTab = { tab ->
            when (tab) {
                MainTab.WORKOUTS -> onWorkouts()
                MainTab.HISTORY -> onHistory()
                else -> Unit
            }
        },
    )
}
