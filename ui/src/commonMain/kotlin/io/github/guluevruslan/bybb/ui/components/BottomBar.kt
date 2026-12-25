package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.food_title
import io.github.guluevruslan.bybb.ui.generated.resources.history
import io.github.guluevruslan.bybb.ui.generated.resources.title_workouts
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

enum class MainTab {
    WORKOUTS,
    FOOD,
    HISTORY,
}

/** Opens the Food tab from the Workouts and Calendar tabs; null keeps [BottomBar]'s onTab. */
val LocalFoodTab = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun BottomBar(
    selected: MainTab,
    onTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val openFood = LocalFoodTab.current
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.line),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 14.dp),
        ) {
            BottomTab(
                label = stringResource(Res.string.title_workouts),
                icon = BybbIconKind.BARBELL,
                selected = selected == MainTab.WORKOUTS,
                onClick = { if (selected != MainTab.WORKOUTS) onTab(MainTab.WORKOUTS) },
                modifier = Modifier.weight(1f),
            )
            BottomTab(
                label = stringResource(Res.string.food_title),
                icon = BybbIconKind.FOOD,
                selected = selected == MainTab.FOOD,
                onClick = {
                    if (selected != MainTab.FOOD) {
                        if (openFood != null) openFood() else onTab(MainTab.FOOD)
                    }
                },
                modifier = Modifier.weight(1f),
            )
            BottomTab(
                label = stringResource(Res.string.history),
                icon = BybbIconKind.CALENDAR,
                selected = selected == MainTab.HISTORY,
                onClick = { if (selected != MainTab.HISTORY) onTab(MainTab.HISTORY) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun RowScope.BottomTab(
    label: String,
    icon: BybbIconKind,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val tint = if (selected) colors.primaryText else colors.secondaryText
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 24.dp,
            color = tint,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = typography.bodyFont,
                fontWeight = FontWeight.W600,
                fontSize = 13.sp,
                lineHeight = 17.5.sp,
            ),
            color = tint,
            textAlign = TextAlign.Center,
        )
    }
}
