package com.ramitsuri.notificationjournal.core.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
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
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier =
            modifier
                .clip(CircleShape)
                .background(containerColor)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        TagIcon(
            iconName = iconName,
            tint = iconTint,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = tagValue,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
        )
    }
}
