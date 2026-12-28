package io.github.guluevruslan.bybb.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guluevruslan.bybb.ui.theme.BybbTheme

/**
 * A black icon in a rounded tile: [BybbTheme.colors.field] on the page and in a sheet,
 * [BybbTheme.colors.buttonOnCard] on a gray card. A chosen tile is blue with a white icon.
 */
@Composable
fun ActionTile(
    icon: BybbIconKind,
    description: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onCard: Boolean = false,
    selected: Boolean? = null,
    size: Dp = 48.dp,
    corner: Dp = 14.dp,
    iconSize: Dp = 24.dp,
) {
    val colors = BybbTheme.colors
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    val semanticsModifier = if (description != null || selected != null) {
        Modifier.semantics {
            if (description != null) contentDescription = description
            if (selected != null) this.selected = selected
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(
                when {
                    selected == true -> colors.primaryFill
                    onCard -> colors.buttonOnCard
                    else -> colors.field
                },
            )
            .then(clickModifier)
            .then(semanticsModifier),
        contentAlignment = Alignment.Center,
    ) {
        BybbIcon(
            icon = icon,
            contentDescription = null,
            size = iconSize,
            color = if (selected == true) Color.White else colors.text,
        )
    }
}

/** One step beside a number: minus or plus in the action tile. */
@Composable
fun StepButton(
    icon: BybbIconKind,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCard: Boolean = false,
    size: Dp = 48.dp,
    corner: Dp = 14.dp,
    iconSize: Dp = 24.dp,
) {
    ActionTile(
        icon = icon,
        description = description,
        onClick = onClick,
        modifier = modifier,
        onCard = onCard,
        size = size,
        corner = corner,
        iconSize = iconSize,
    )
}

/** A text action with the plus tile, then the text in [BybbTheme.colors.text]. */
@Composable
fun AddTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    onCard: Boolean = false,
    verticalPadding: Dp = 6.dp,
) {
    val colors = BybbTheme.colors
    val typography = BybbTheme.typography
    val semanticsModifier = if (description != null) {
        Modifier.semantics { contentDescription = description }
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = verticalPadding)
            .then(semanticsModifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ActionTile(
            icon = BybbIconKind.PLUS,
            description = null,
            onClick = null,
            onCard = onCard,
        )
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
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
