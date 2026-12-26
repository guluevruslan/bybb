package io.github.guluevruslan.bybb.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import io.github.guluevruslan.bybb.ui.components.BybbIcon
import io.github.guluevruslan.bybb.ui.components.BybbIconKind
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.settings
import io.github.guluevruslan.bybb.ui.generated.resources.settings_app
import io.github.guluevruslan.bybb.ui.generated.resources.settings_app_sub
import io.github.guluevruslan.bybb.ui.generated.resources.settings_body
import io.github.guluevruslan.bybb.ui.generated.resources.settings_body_sub
import io.github.guluevruslan.bybb.ui.generated.resources.settings_data
import io.github.guluevruslan.bybb.ui.generated.resources.settings_data_sub
import io.github.guluevruslan.bybb.ui.generated.resources.settings_exercises
import io.github.guluevruslan.bybb.ui.generated.resources.settings_exercises_sub
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(
    backTitle: String,
    onBack: () -> Unit,
    onBody: () -> Unit,
    onExercises: () -> Unit,
    onData: () -> Unit,
    onApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsScaffold(
        backTitle = backTitle,
        onBack = onBack,
        modifier = modifier,
    ) {
        SettingsTitle(stringResource(Res.string.settings))
        SettingsBigButton(
            icon = BybbIconKind.PERSON,
            title = stringResource(Res.string.settings_body),
            subtitle = stringResource(Res.string.settings_body_sub),
            onClick = onBody,
        )
        SettingsBigButton(
            icon = BybbIconKind.BARBELL,
            title = stringResource(Res.string.settings_exercises),
            subtitle = stringResource(Res.string.settings_exercises_sub),
            onClick = onExercises,
        )
        SettingsBigButton(
            icon = BybbIconKind.DATABASE,
            title = stringResource(Res.string.settings_data),
            subtitle = stringResource(Res.string.settings_data_sub),
            onClick = onData,
        )
        SettingsBigButton(
            icon = BybbIconKind.PHONE,
            title = stringResource(Res.string.settings_app),
            subtitle = stringResource(Res.string.settings_app_sub),
            onClick = onApp,
        )
    }
}

@Composable
internal fun SettingsBigButton(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    icon: BybbIconKind? = null,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 92.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.field)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (icon != null) {
            BybbIcon(
                icon = icon,
                contentDescription = null,
                size = 28.dp,
                color = colors.text,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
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
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W400,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.secondaryText,
            )
        }
        BybbIcon(
            icon = BybbIconKind.NEXT,
            contentDescription = null,
            size = 22.dp,
            color = colors.text,
        )
    }
}
