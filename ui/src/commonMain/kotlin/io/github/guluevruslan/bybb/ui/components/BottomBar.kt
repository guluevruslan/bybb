package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.common.LocalPhoneSystem
import io.github.guluevruslan.bybb.ui.common.PhoneSystem
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.menu
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

/** The bottom bar: Menu first, then the quick sections; null selects the Menu tab. */
@Composable
fun BottomBar(
    selected: AppSection?,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val navigation = LocalBottomNavigation.current
    val menuSelected = selected == null || selected !in navigation.quick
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
                .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = bottomGap()),
        ) {
            BottomTab(
                label = stringResource(Res.string.menu),
                icon = BybbIconKind.MENU,
                selected = menuSelected,
                onClick = { if (selected != null) navigation.onMenu() },
                modifier = Modifier.weight(1f),
            )
            navigation.quick.forEach { section ->
                BottomTab(
                    label = section.label,
                    icon = section.icon,
                    selected = selected == section,
                    onClick = { if (selected != section) navigation.onSection(section) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * The space under the labels. The system leaves a high strip for the home indicator of an
 * iPhone, so nothing is added there; an iPhone with a home button has no such strip.
 */
@Composable
private fun bottomGap(): Dp {
    val strip = WindowInsets.navigationBars.getBottom(LocalDensity.current) > 0
    return if (strip && LocalPhoneSystem.current == PhoneSystem.IOS) 0.dp else 14.dp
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
