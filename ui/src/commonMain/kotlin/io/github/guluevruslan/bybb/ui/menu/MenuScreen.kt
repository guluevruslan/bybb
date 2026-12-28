package io.github.guluevruslan.bybb.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.common.hiddenWhen
import io.github.guluevruslan.bybb.ui.components.BottomBar
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.components.Chevron
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_title
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.menu
import io.github.guluevruslan.bybb.ui.generated.resources.menu_calendar_sub
import io.github.guluevruslan.bybb.ui.generated.resources.menu_feedback
import io.github.guluevruslan.bybb.ui.generated.resources.menu_food_sub
import io.github.guluevruslan.bybb.ui.generated.resources.menu_privacy
import io.github.guluevruslan.bybb.ui.generated.resources.menu_supplements
import io.github.guluevruslan.bybb.ui.generated.resources.menu_supplements_sub
import io.github.guluevruslan.bybb.ui.generated.resources.menu_workouts_sub
import io.github.guluevruslan.bybb.ui.generated.resources.settings
import io.github.guluevruslan.bybb.ui.generated.resources.settings_body
import io.github.guluevruslan.bybb.ui.generated.resources.settings_body_sub
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun MenuScreen(
    onCalendar: () -> Unit,
    onBody: () -> Unit,
    onWorkouts: () -> Unit,
    onNutrition: () -> Unit,
    onSupplements: () -> Unit,
    onSettings: () -> Unit,
    onFeedback: () -> Unit,
    onPrivacy: () -> Unit,
    workoutsSubtitle: MenuSubtitle = MenuSubtitle.Fixed,
    nutritionSubtitle: MenuSubtitle = MenuSubtitle.Fixed,
    supplementsSubtitle: MenuSubtitle = MenuSubtitle.Fixed,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val titleStyle = TextStyle(
        fontFamily = typography.headingFont,
        fontWeight = FontWeight.W800,
        fontSize = 42.sp,
        lineHeight = 42.sp,
    )
    val workouts = subtitleDisplay(
        workoutsSubtitle,
        stringResource(Res.string.menu_workouts_sub),
    )
    val nutrition = subtitleDisplay(
        nutritionSubtitle,
        stringResource(Res.string.menu_food_sub),
    )
    val supplements = subtitleDisplay(
        supplementsSubtitle,
        stringResource(Res.string.menu_supplements_sub),
    )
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
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
            ) {
                Text(
                    text = stringResource(Res.string.menu),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
                    style = titleStyle,
                    color = colors.text,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MenuBigRow(
                        icon = BybbIconKind.CALENDAR,
                        title = stringResource(Res.string.history),
                        subtitle = stringResource(Res.string.menu_calendar_sub),
                        onClick = onCalendar,
                    )
                    MenuBigRow(
                        icon = BybbIconKind.PERSON,
                        title = stringResource(Res.string.settings_body),
                        subtitle = stringResource(Res.string.settings_body_sub),
                        onClick = onBody,
                    )
                    MenuBigRow(
                        icon = BybbIconKind.BARBELL,
                        title = stringResource(Res.string.title_workouts),
                        subtitle = workouts.text,
                        hideSubtitle = workouts.hidden,
                        onClick = onWorkouts,
                    )
                    MenuBigRow(
                        icon = BybbIconKind.FOOD,
                        title = stringResource(Res.string.food_title),
                        subtitle = nutrition.text,
                        hideSubtitle = nutrition.hidden,
                        onClick = onNutrition,
                    )
                    MenuBigRow(
                        icon = BybbIconKind.PILL,
                        title = stringResource(Res.string.menu_supplements),
                        subtitle = supplements.text,
                        hideSubtitle = supplements.hidden,
                        onClick = onSupplements,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    MenuPlainRow(
                        icon = BybbIconKind.GEAR,
                        title = stringResource(Res.string.settings),
                        onClick = onSettings,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.line),
                    )
                    MenuPlainRow(
                        icon = BybbIconKind.CHAT,
                        title = stringResource(Res.string.menu_feedback),
                        onClick = onFeedback,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.line),
                    )
                    MenuPlainRow(
                        icon = BybbIconKind.INFO,
                        title = stringResource(Res.string.menu_privacy),
                        onClick = onPrivacy,
                    )
                }
            }
        }
        BottomBar(selected = null)
    }
}

private data class RowSubtitle(
    val text: String,
    val hidden: Boolean,
)

private fun subtitleDisplay(status: MenuSubtitle, fixed: String): RowSubtitle = when (status) {
    MenuSubtitle.Loading -> RowSubtitle("\u00A0", hidden = true)
    MenuSubtitle.Fixed -> RowSubtitle(fixed, hidden = false)
    is MenuSubtitle.Live -> RowSubtitle(status.text, hidden = false)
}

@Composable
private fun MenuBigRow(
    icon: BybbIconKind,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    hideSubtitle: Boolean = false,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 26.dp,
            color = colors.text,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                ),
                color = colors.text,
            )
            Text(
                text = subtitle,
                modifier = Modifier.hiddenWhen(hideSubtitle),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        }
        Chevron()
    }
}

@Composable
private fun MenuPlainRow(
    icon: BybbIconKind,
    title: String,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = colors.text,
        )
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 16.sp,
                lineHeight = 21.6.sp,
            ),
            color = colors.text,
        )
        Chevron()
    }
}
