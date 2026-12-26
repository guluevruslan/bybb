package io.github.guluevruslan.bybb.ui.food

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.components.BottomBar
import io.github.guluevruslan.bybb.ui.components.BottomSheet
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.MainTab
import io.github.guluevruslan.bybb.ui.components.PrimaryButton
import io.github.guluevruslan.bybb.ui.components.SettingsButton
import io.github.guluevruslan.bybb.ui.components.SheetTitle
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_add
import io.github.guluevruslan.bybb.ui.generated.resources.food_add_meal
import io.github.guluevruslan.bybb.ui.generated.resources.food_add_meal_own
import io.github.guluevruslan.bybb.ui.generated.resources.food_add_meal_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_copied
import io.github.guluevruslan.bybb.ui.generated.resources.food_day_type
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_add
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_collapse
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_edit
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_expand
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_not_logged
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_return
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_skip
import io.github.guluevruslan.bybb.ui.generated.resources.food_meal_skipped
import io.github.guluevruslan.bybb.ui.generated.resources.food_next_day
import io.github.guluevruslan.bybb.ui.generated.resources.food_norm_plan
import io.github.guluevruslan.bybb.ui.generated.resources.food_previous_day
import io.github.guluevruslan.bybb.ui.generated.resources.food_return_label
import io.github.guluevruslan.bybb.ui.generated.resources.food_skip_label
import io.github.guluevruslan.bybb.ui.generated.resources.food_title
import io.github.guluevruslan.bybb.ui.generated.resources.food_totals
import io.github.guluevruslan.bybb.ui.generated.resources.food_undo
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import io.github.guluevruslan.bybb.ui.theme.DarkBybbColors
import org.jetbrains.compose.resources.stringResource

private val CheckGreen = Color(0xFF0B7A4B)
private val DisabledArrowLight = Color(0xFFB4B5B8)
private val DisabledArrowDark = Color(0xFF74767C)
private val NoNormDot = Color(0xFF8B8D92)
private val ProteinLight = Color(0xFF1F3FD6)
private val ProteinDark = Color(0xFF4A66F0)
private val FatColor = Color(0xFFFFC61A)
private val CarbsLight = Color(0xFF0B7A4B)
private val CarbsDark = Color(0xFF1C8554)

private fun normColor(rgb: Int?): Color =
    if (rgb == null) NoNormDot else Color(0xFF000000L or (rgb.toLong() and 0xFFFFFFL))

@Composable
internal fun FoodDiaryScreen(
    view: DiaryView,
    contentReady: Boolean,
    expanded: Set<String>,
    undoVisible: Boolean,
    addSheetOpen: Boolean,
    addDraft: String,
    addError: String?,
    addSuggestions: List<String>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit,
    onAppSettings: () -> Unit,
    onNormPill: () -> Unit,
    onToggleMeal: (String) -> Unit,
    onEditMeal: (String) -> Unit,
    onAddFood: (String) -> Unit,
    onCopyMeal: (String) -> Unit,
    onSkipMeal: (String) -> Unit,
    onReturnMeal: (String) -> Unit,
    onUndo: () -> Unit,
    onAddMealOpen: () -> Unit,
    onAddMealDraft: (String) -> Unit,
    onAddMealClose: () -> Unit,
    onAddMealConfirm: () -> Unit,
    onEntry: (DiaryEntryLine) -> Unit,
    onWorkouts: () -> Unit,
    onHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val scroll = rememberScrollState()
    val statsLabel = stringResource(Res.string.food_totals)
    val settingsLabel = stringResource(Res.string.food_norm_plan)
    val prevLabel = stringResource(Res.string.food_previous_day)
    val nextLabel = stringResource(Res.string.food_next_day)
    val dayTypeLabel = stringResource(Res.string.food_day_type, view.header.normName)
    val copiedText = stringResource(Res.string.food_copied)
    val undoLabel = stringResource(Res.string.food_undo)
    val dark = colors.background == DarkBybbColors.background
    val arrowDisabled = if (dark) DisabledArrowDark else DisabledArrowLight
    val protein = if (dark) ProteinDark else ProteinLight
    val carbs = if (dark) CarbsDark else CarbsLight
    val barColors = listOf(protein, FatColor, carbs)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (addSheetOpen) {
                        Modifier.clearAndSetSemantics { }
                    } else {
                        Modifier
                    },
                ),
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FoodFittedTitle(
                            text = stringResource(Res.string.food_title),
                            modifier = Modifier.weight(1f),
                        )
                        IconButtonBox(
                            icon = BybbIconKind.STATS,
                            description = statsLabel,
                            onClick = onStats,
                        )
                        IconButtonBox(
                            icon = BybbIconKind.PLAN,
                            description = settingsLabel,
                            onClick = onSettings,
                        )
                        SettingsButton(onClick = onAppSettings)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = view.header.title,
                                style = TextStyle(
                                    fontFamily = typography.bodyFont,
                                    fontWeight = FontWeight.W700,
                                    fontSize = 16.sp,
                                    lineHeight = 21.6.sp,
                                ),
                                color = colors.text,
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(colors.field)
                                    .clickable(role = Role.Button, onClick = onNormPill)
                                    .semantics { contentDescription = dayTypeLabel }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(normColor(view.header.normColor)),
                                )
                                Text(
                                    text = view.header.normName,
                                    style = TextStyle(
                                        fontFamily = typography.bodyFont,
                                        fontWeight = FontWeight.W600,
                                        fontSize = 15.sp,
                                        lineHeight = 20.sp,
                                    ),
                                    color = colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        DayArrow(
                            icon = BybbIconKind.BACK,
                            description = prevLabel,
                            enabled = view.header.canPrevious,
                            disabledColor = arrowDisabled,
                            onClick = onPrevious,
                        )
                        DayArrow(
                            icon = BybbIconKind.NEXT,
                            description = nextLabel,
                            enabled = view.header.canNext,
                            disabledColor = arrowDisabled,
                            onClick = onNext,
                        )
                    }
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
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (contentReady) {
                        DayCard(card = view.card, barColors = barColors)
                        for (meal in view.meals) {
                            val key = meal.name.trim().lowercase()
                            MealBlock(
                                meal = meal,
                                expanded = key in expanded,
                                onToggle = { onToggleMeal(meal.name) },
                                onEdit = { onEditMeal(meal.name) },
                                onAddFood = { onAddFood(meal.name) },
                                onCopy = { onCopyMeal(meal.name) },
                                onSkip = { onSkipMeal(meal.name) },
                                onReturn = { onReturnMeal(meal.name) },
                                onEntry = onEntry,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(role = Role.Button, onClick = onAddMealOpen),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BybbIcon(
                                icon = BybbIconKind.PLUS,
                                contentDescription = null,
                                size = 24.dp,
                                color = colors.primaryText,
                            )
                            Text(
                                text = stringResource(Res.string.food_add_meal),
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
            BottomBar(
                selected = MainTab.FOOD,
                onTab = { tab ->
                    when (tab) {
                        MainTab.WORKOUTS -> onWorkouts()
                        MainTab.HISTORY -> onHistory()
                        else -> Unit
                    }
                },
            )
        }
        if (undoVisible) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.text)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = copiedText,
                    modifier = Modifier.weight(1f),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        lineHeight = 20.sp,
                    ),
                    color = colors.background,
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onUndo)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = undoLabel,
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W700,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = colors.background,
                    )
                }
            }
        }
        if (addSheetOpen) {
            AddMealSheet(
                draft = addDraft,
                error = addError,
                suggestions = addSuggestions,
                onDraft = onAddMealDraft,
                onClose = onAddMealClose,
                onConfirm = onAddMealConfirm,
            )
        }
    }
}

@Composable
private fun IconButtonBox(
    icon: BybbIconKind,
    description: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = colors.text,
        )
    }
}

@Composable
private fun DayArrow(
    icon: BybbIconKind,
    description: String,
    enabled: Boolean,
    disabledColor: Color,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 22.dp,
            color = if (enabled) colors.text else disabledColor,
        )
    }
}

@Composable
private fun DayCard(
    card: DiaryCard,
    barColors: List<Color>,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.field)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val headlineBlock: @Composable () -> Unit = {
            Column {
                Text(
                    text = card.headline,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
                if (card.hasNorm) {
                    Text(
                        text = card.bigNumber,
                        style = TextStyle(
                            fontFamily = typography.headingFont,
                            fontWeight = FontWeight.W800,
                            fontSize = 56.sp,
                            lineHeight = 54.sp,
                        ),
                        color = colors.text,
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = card.bigNumber,
                            style = TextStyle(
                                fontFamily = typography.headingFont,
                                fontWeight = FontWeight.W800,
                                fontSize = 56.sp,
                                lineHeight = 54.sp,
                            ),
                            color = colors.text,
                            maxLines = 1,
                        )
                        Text(
                            text = card.unitText.orEmpty(),
                            modifier = Modifier.padding(bottom = 6.dp),
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W700,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = colors.text,
                        )
                    }
                }
            }
        }
        val eatenBlock: @Composable () -> Unit = {
            Column {
                Text(
                    text = card.eatenText.orEmpty(),
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W400,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    ),
                    color = colors.secondaryText,
                )
                Text(
                    text = card.normText.orEmpty(),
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
        if (card.hasNorm) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val stacked = maxWidth < 230.dp * LocalDensity.current.fontScale
                if (stacked) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        headlineBlock()
                        eatenBlock()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            headlineBlock()
                        }
                        Box(modifier = Modifier.padding(bottom = 5.dp)) {
                            eatenBlock()
                        }
                    }
                }
            }
        } else {
            headlineBlock()
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            card.bars.forEachIndexed { index, bar ->
                MacroBarColumn(
                    bar = bar,
                    color = barColors.getOrElse(index) { colors.primaryFill },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        val note = card.note
        val extra = card.extraNote
        if (note != null || extra != null) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.line),
                )
                if (note != null) {
                    Text(
                        text = note,
                        modifier = Modifier.padding(top = 10.dp),
                        style = TextStyle(
                            fontFamily = typography.bodyFont,
                            fontWeight = FontWeight.W400,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        ),
                        color = colors.text,
                    )
                }
                if (extra != null) {
                    Text(
                        text = extra,
                        modifier = Modifier.padding(top = if (note != null) 6.dp else 10.dp),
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
        }
    }
}

@Composable
internal fun MacroBarColumn(
    bar: DiaryBar,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val fraction = bar.fraction.coerceIn(0f, 1f)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = bar.label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W700,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = colors.text,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.line),
        ) {
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(color),
                )
            }
        }
        Text(
            text = buildAnnotatedString {
                withStyle(TextStyle(fontWeight = FontWeight.W700).toSpanStyle()) {
                    append(bar.valueText)
                }
                if (bar.detailText.isNotEmpty()) {
                    withStyle(TextStyle(fontWeight = FontWeight.W400).toSpanStyle()) {
                        append(bar.detailText)
                    }
                }
            },
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W400,
                fontSize = 14.sp,
                lineHeight = 19.sp,
            ),
            color = colors.text,
        )
    }
}

@Composable
private fun MealBlock(
    meal: DiaryMeal,
    expanded: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onAddFood: () -> Unit,
    onCopy: () -> Unit,
    onSkip: () -> Unit,
    onReturn: () -> Unit,
    onEntry: (DiaryEntryLine) -> Unit,
) {
    val colors = BybbTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        when (meal.state) {
            DiaryMealState.FILLED -> {
                val expandLabel = stringResource(
                    if (expanded) Res.string.food_meal_collapse else Res.string.food_meal_expand,
                    meal.name,
                )
                val editLabel = stringResource(Res.string.food_meal_edit, meal.name)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = expandLabel,
                                onClick = onToggle,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(CheckGreen),
                            contentAlignment = Alignment.Center,
                        ) {
                            BybbIcon(
                                icon = BybbIconKind.CHECK,
                                contentDescription = null,
                                size = 16.dp,
                                color = Color.White,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = meal.name,
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(
                                        fontFamily = BybbTheme.typography.bodyFont,
                                        fontWeight = FontWeight.W700,
                                        fontSize = 18.sp,
                                        lineHeight = 24.sp,
                                    ),
                                    color = colors.text,
                                )
                                BybbIcon(
                                    icon = if (expanded) {
                                        BybbIconKind.CHEVRON_UP
                                    } else {
                                        BybbIconKind.CHEVRON_DOWN
                                    },
                                    contentDescription = null,
                                    size = 20.dp,
                                    color = colors.secondaryText,
                                )
                            }
                            Text(
                                text = meal.summaryText,
                                style = TextStyle(
                                    fontFamily = BybbTheme.typography.bodyFont,
                                    fontWeight = FontWeight.W400,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                ),
                                color = colors.secondaryText,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.field)
                            .clickable(role = Role.Button, onClick = onEdit)
                            .semantics { contentDescription = editLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        BybbIcon(
                            icon = BybbIconKind.PEN,
                            contentDescription = null,
                            size = 24.dp,
                            color = colors.text,
                        )
                    }
                }
                if (expanded) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        for (entry in meal.entries) {
                            val brandAt = brandStart(entry.name, entry.brand)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable(role = Role.Button) { onEntry(entry) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        if (brandAt != null) {
                                            append(entry.name.substring(0, brandAt))
                                            withStyle(
                                                TextStyle(
                                                    fontWeight = FontWeight.W400,
                                                    color = colors.secondaryText,
                                                ).toSpanStyle(),
                                            ) {
                                                append(entry.name.substring(brandAt))
                                            }
                                        } else {
                                            append(entry.name)
                                        }
                                        if (entry.amountText.isNotEmpty()) {
                                            withStyle(
                                                TextStyle(color = colors.secondaryText).toSpanStyle(),
                                            ) {
                                                append(if (brandAt != null) ", ${entry.amountText}" else " ${entry.amountText}")
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    style = TextStyle(
                                        fontFamily = BybbTheme.typography.bodyFont,
                                        fontWeight = FontWeight.W400,
                                        fontSize = 16.sp,
                                        lineHeight = 21.6.sp,
                                    ),
                                    color = colors.text,
                                )
                                Text(
                                    text = entry.kcalText,
                                    style = TextStyle(
                                        fontFamily = BybbTheme.typography.bodyFont,
                                        fontWeight = FontWeight.W600,
                                        fontSize = 16.sp,
                                        lineHeight = 21.6.sp,
                                    ),
                                    color = colors.text,
                                )
                            }
                        }
                    }
                }
            }
            DiaryMealState.EMPTY -> {
                val addLabel = stringResource(Res.string.food_meal_add, meal.name)
                val skipLabel = stringResource(Res.string.food_meal_skip, meal.name)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = meal.name,
                            style = TextStyle(
                                fontFamily = BybbTheme.typography.bodyFont,
                                fontWeight = FontWeight.W700,
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                            ),
                            color = colors.text,
                        )
                        Text(
                            text = stringResource(Res.string.food_meal_not_logged),
                            style = TextStyle(
                                fontFamily = BybbTheme.typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.field)
                            .clickable(role = Role.Button, onClick = onAddFood)
                            .semantics { contentDescription = addLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        BybbIcon(
                            icon = BybbIconKind.PLUS,
                            contentDescription = null,
                            size = 24.dp,
                            color = colors.text,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (meal.copyText != null) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button, onClick = onCopy),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BybbIcon(
                                icon = BybbIconKind.COPY,
                                contentDescription = null,
                                size = 20.dp,
                                color = colors.primaryText,
                            )
                            Text(
                                text = meal.copyText,
                                modifier = Modifier.weight(1f),
                                style = TextStyle(
                                    fontFamily = BybbTheme.typography.bodyFont,
                                    fontWeight = FontWeight.W600,
                                    fontSize = 16.sp,
                                    lineHeight = 21.6.sp,
                                ),
                                color = colors.primaryText,
                            )
                        }
                    } else {
                        Box(modifier = Modifier.weight(1f))
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button, onClick = onSkip)
                            .semantics { contentDescription = skipLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(Res.string.food_skip_label),
                            style = TextStyle(
                                fontFamily = BybbTheme.typography.bodyFont,
                                fontWeight = FontWeight.W600,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                }
            }
            DiaryMealState.SKIPPED -> {
                val returnLabel = stringResource(Res.string.food_meal_return, meal.name)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = meal.name,
                            style = TextStyle(
                                fontFamily = BybbTheme.typography.bodyFont,
                                fontWeight = FontWeight.W700,
                                fontSize = 18.sp,
                                lineHeight = 24.sp,
                            ),
                            color = colors.text,
                        )
                        Text(
                            text = stringResource(Res.string.food_meal_skipped),
                            style = TextStyle(
                                fontFamily = BybbTheme.typography.bodyFont,
                                fontWeight = FontWeight.W400,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(role = Role.Button, onClick = onReturn)
                            .semantics { contentDescription = returnLabel }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(Res.string.food_return_label),
                            style = TextStyle(
                                fontFamily = BybbTheme.typography.bodyFont,
                                fontWeight = FontWeight.W600,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = colors.secondaryText,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(1.dp)
                .background(colors.line),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMealSheet(
    draft: String,
    error: String?,
    suggestions: List<String>,
    onDraft: (String) -> Unit,
    onClose: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val ownLabel = stringResource(Res.string.food_add_meal_own)
    val fieldTextStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W400,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    BottomSheet(
        onClose = onClose,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 20.dp),
        spacing = 12.dp,
    ) {
        SheetTitle(stringResource(Res.string.food_add_meal_title))
        if (error != null) {
            Text(
                text = error,
                modifier = Modifier.fillMaxWidth(),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W500,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.destructiveText,
            )
        }
        if (suggestions.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (name in suggestions) {
                    val selected = draft.trim().equals(name, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (selected) colors.text else colors.field)
                            .clickable(role = Role.Button) { onDraft(name) }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = name,
                            style = TextStyle(
                                fontFamily = typography.bodyFont,
                                fontWeight = FontWeight.W600,
                                fontSize = 16.sp,
                                lineHeight = 21.6.sp,
                            ),
                            color = if (selected) colors.background else colors.text,
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.field)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = draft,
                onValueChange = onDraft,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = ownLabel },
                textStyle = fieldTextStyle.copy(color = colors.text),
                singleLine = true,
                cursorBrush = SolidColor(colors.text),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    ) {
                        if (draft.isEmpty()) {
                            Text(
                                text = ownLabel,
                                style = fieldTextStyle,
                                color = colors.secondaryText,
                                maxLines = 1,
                            )
                        }
                        innerTextField()
                    }
                },
            )
        }
        PrimaryButton(
            text = stringResource(Res.string.food_add),
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
