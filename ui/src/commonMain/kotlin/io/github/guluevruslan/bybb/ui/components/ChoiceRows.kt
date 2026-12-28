package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/**
 * A row with a radio circle, a title and an optional subtitle, with an optional
 * [chevron] at the right. A divider is drawn under the row unless [divider] is
 * false; set it to false on the last row of a group. [horizontalPadding] insets
 * the content and the divider from the sides.
 */
@Composable
internal fun RadioRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Int? = null,
    divider: Boolean = true,
    horizontalPadding: Dp = 0.dp,
    chevron: Boolean = false,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val accent = color?.let { Color(0xFF000000L or (it.toLong() and 0xFFFFFFL)) }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
                .semantics { this.selected = selected }
                .padding(horizontal = horizontalPadding, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(
                        width = if (selected) 7.dp else 2.dp,
                        color = when {
                            selected -> accent ?: colors.primaryFill
                            else -> colors.secondaryText
                        },
                        shape = CircleShape,
                    ),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = typography.bodyFont,
                        fontWeight = FontWeight.W600,
                        fontSize = 16.sp,
                        lineHeight = 21.6.sp,
                    ),
                    color = if (enabled) colors.text else colors.secondaryText,
                )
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
            if (accent != null) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
            if (chevron) {
                BybbIcon(
                    icon = BybbIconKind.NEXT,
                    contentDescription = null,
                    size = 20.dp,
                    color = colors.text,
                )
            }
        }
        if (divider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .height(1.dp)
                    .background(colors.line),
            )
        }
    }
}
