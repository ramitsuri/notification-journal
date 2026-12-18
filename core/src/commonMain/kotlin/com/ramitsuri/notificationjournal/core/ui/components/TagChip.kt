package com.ramitsuri.notificationjournal.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.ui.theme.rememberTagPalette

@Composable
fun TagChip(
    tagValue: String,
    selected: Boolean,
    onClick: () -> Unit,
    orderedTags: List<Tag>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalPadding: Dp = 12.dp,
    verticalPadding: Dp = 6.dp,
    iconSize: Dp = 16.dp,
    iconSpacing: Dp = 6.dp,
    textStyle: TextStyle = MaterialTheme.typography.labelMedium,
) {
    val palette = rememberTagPalette(tagValue = tagValue, orderedTags = orderedTags)
    val tagObj =
        remember(tagValue, orderedTags) {
            orderedTags.find { it.value == tagValue }
        }
    val iconName = tagObj?.icon ?: Tag.DEFAULT_ICON

    val containerColor =
        if (selected) {
            palette.containerBg
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val textColor =
        if (selected) {
            palette.fgColor
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    val iconTint = palette.fgColor

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(iconSpacing),
        modifier =
            modifier
                .alpha(if (enabled) 1f else 0.38f)
                .clip(CircleShape)
                .background(containerColor)
                .then(
                    if (selected) {
                        Modifier.border(width = 1.5.dp, color = palette.accent, shape = CircleShape)
                    } else {
                        Modifier
                    },
                ).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
    ) {
        TagIcon(
            iconName = iconName,
            tint = iconTint,
            modifier = Modifier.size(iconSize),
        )
        Text(
            text = tagValue,
            style = textStyle,
            color = textColor,
        )
    }
}
