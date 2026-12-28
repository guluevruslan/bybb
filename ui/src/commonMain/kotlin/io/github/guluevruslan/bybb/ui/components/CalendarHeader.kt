package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.generated.resources.Res
import io.github.guluevruslan.bybb.ui.generated.resources.month_next
import io.github.guluevruslan.bybb.ui.generated.resources.month_previous
import io.github.guluevruslan.bybb.ui.theme.BybbTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The header of a calendar month: the month and year at the left, both arrows at the
 * right and the optional count in its own line below. An arrow without an action is
 * shown disabled.
 */
@Composable
internal fun CalendarHeader(
    title: String,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    countText: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                style = TextStyle(
                    fontFamily = typography.bodyFont,
                    fontWeight = FontWeight.W700,
                    fontSize = 20.sp,
                    lineHeight = 27.sp,
                ),
                color = colors.text,
            )
            MonthArrow(
                icon = BybbIconKind.BACK,
                description = stringResource(Res.string.month_previous),
                enabled = onPrevious != null,
                onClick = { onPrevious?.invoke() },
            )
            MonthArrow(
                icon = BybbIconKind.NEXT,
                description = stringResource(Res.string.month_next),
                enabled = onNext != null,
                onClick = { onNext?.invoke() },
            )
        }
        if (countText != null) {
            Text(
                text = countText,
                modifier = Modifier.fillMaxWidth(),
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

/** The arrow of a calendar: a month arrow or a day arrow. */
@Composable
internal fun MonthArrow(
    icon: BybbIconKind,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = BybbTheme.colors
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics(mergeDescendants = true) { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = 22.dp,
            color = if (enabled) colors.text else colors.disabledArrow,
        )
    }
}

/**
 * The date of the chosen calendar day with the open-day link at its right. With a large
 * font the link goes to its own line.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CalendarDayTitle(
    title: String,
    modifier: Modifier = Modifier,
    openText: String? = null,
    onOpen: (() -> Unit)? = null,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val titleStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W600,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    val linkStyle = TextStyle(
        fontFamily = typography.bodyFont,
        fontWeight = FontWeight.W700,
        fontSize = 16.sp,
        lineHeight = 21.6.sp,
    )
    val bigFont = LocalDensity.current.fontScale > 1.1f
    val titleText: @Composable () -> Unit = {
        Text(
            text = title,
            style = titleStyle,
            color = colors.text,
        )
    }
    val openLink: @Composable (Modifier) -> Unit = { linkPadding ->
        if (openText != null && onOpen != null) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(role = Role.Button, onClick = onOpen)
                    .then(linkPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = openText,
                    style = linkStyle,
                    color = colors.primaryText,
                )
            }
        }
    }
    if (bigFont) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            titleText()
            openLink(Modifier)
        }
    } else {
        FlowRow(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.Center,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            titleText()
            openLink(Modifier.padding(horizontal = 4.dp))
        }
    }
}
