package com.ramitsuri.notificationjournal.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.back
import notificationjournal.core.generated.resources.search
import notificationjournal.core.generated.resources.settings
import notificationjournal.core.generated.resources.sync_up
import notificationjournal.core.generated.resources.view_journal_entry_day
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun Toolbar(
    onBackClick: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    CenterAlignedTopAppBar(
        colors =
            TopAppBarDefaults
                .topAppBarColors()
                .copy(scrolledContainerColor = MaterialTheme.colorScheme.background),
        title = { },
        navigationIcon = {
            CircleIconButton(
                onClick = onBackClick,
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(Res.string.back),
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
    )
}

@Composable
fun JournalToolbarActions(
    isConnected: Boolean,
    notUploadedCount: Int,
    onViewByDate: () -> Unit,
    onSyncClicked: () -> Unit,
    onResetReceiveHelper: () -> Unit,
    onSearchClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(
            onClick = onViewByDate,
            circleSize = 36.dp,
            touchTargetSize = 42.dp,
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = stringResource(Res.string.view_journal_entry_day),
                modifier = Modifier.size(18.dp),
            )
        }
        if (notUploadedCount > 0) {
            Box(
                modifier =
                    Modifier
                        .height(42.dp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = onSyncClicked,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                        Modifier
                            .height(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "$notUploadedCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = vectorResource(Res.drawable.sync_up),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        CircleIconButton(
            onClick = onResetReceiveHelper,
            circleSize = 36.dp,
            touchTargetSize = 42.dp,
        ) {
            Icon(
                imageVector = if (isConnected) Icons.Outlined.Link else Icons.Outlined.LinkOff,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
        CircleIconButton(
            onClick = onSearchClicked,
            circleSize = 36.dp,
            touchTargetSize = 42.dp,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = stringResource(Res.string.search),
                modifier = Modifier.size(18.dp),
            )
        }
        CircleIconButton(
            onClick = onSettingsClicked,
            circleSize = 36.dp,
            touchTargetSize = 42.dp,
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(Res.string.settings),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
