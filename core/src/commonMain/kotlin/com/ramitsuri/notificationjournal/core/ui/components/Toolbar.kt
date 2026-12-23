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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.back
import notificationjournal.core.generated.resources.go_to_date
import notificationjournal.core.generated.resources.more
import notificationjournal.core.generated.resources.reconcile
import notificationjournal.core.generated.resources.reconnect
import notificationjournal.core.generated.resources.reference_notes
import notificationjournal.core.generated.resources.search
import notificationjournal.core.generated.resources.settings
import notificationjournal.core.generated.resources.sync_day
import notificationjournal.core.generated.resources.sync_up
import notificationjournal.core.generated.resources.upload
import notificationjournal.core.generated.resources.view_journal_entry_day
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun FloatingToolbarPill(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = CircleShape,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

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
    onReferenceNotesClicked: () -> Unit,
    onSearchClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingToolbarPill(modifier = modifier) {
        CircleIconButton(
            onClick = onViewByDate,
            circleSize = 32.dp,
            touchTargetSize = 34.dp,
            containerColor = Color.Transparent,
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarToday,
                contentDescription = stringResource(Res.string.view_journal_entry_day),
                modifier = Modifier.size(18.dp),
            )
        }
        if (notUploadedCount > 0) {
            UploadAllButton(
                notUploadedCount = notUploadedCount,
                onClick = onSyncClicked,
            )
        }
        ReconnectButton(
            isConnected = isConnected,
            onClick = onResetReceiveHelper,
        )
        CircleIconButton(
            onClick = onReferenceNotesClicked,
            circleSize = 32.dp,
            touchTargetSize = 34.dp,
            containerColor = Color.Transparent,
        ) {
            Icon(
                imageVector = Icons.Outlined.Bookmarks,
                contentDescription = stringResource(Res.string.reference_notes),
                modifier = Modifier.size(18.dp),
            )
        }
        CircleIconButton(
            onClick = onSearchClicked,
            circleSize = 32.dp,
            touchTargetSize = 34.dp,
            containerColor = Color.Transparent,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = stringResource(Res.string.search),
                modifier = Modifier.size(18.dp),
            )
        }
        CircleIconButton(
            onClick = onSettingsClicked,
            circleSize = 32.dp,
            touchTargetSize = 34.dp,
            containerColor = Color.Transparent,
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(Res.string.settings),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Top app bar action strip for [com.ramitsuri.notificationjournal.core.ui.journalentry.JournalEntryScreen]:
 * upload | reconnect | overflow.
 */
@Composable
fun JournalEntryToolbarActions(
    isConnected: Boolean,
    notUploadedCount: Int,
    showDayActions: Boolean,
    onReconcileClicked: () -> Unit,
    onSyncClicked: () -> Unit,
    onResetReceiveHelper: () -> Unit,
    onViewByDate: () -> Unit,
    onSearchClicked: () -> Unit,
    onSyncDayClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    FloatingToolbarPill(modifier = modifier) {
        if (notUploadedCount > 0) {
            UploadAllButton(
                notUploadedCount = notUploadedCount,
                onClick = onSyncClicked,
            )
        }
        ReconnectButton(
            isConnected = isConnected,
            onClick = onResetReceiveHelper,
        )
        Box {
            CircleIconButton(
                onClick = { showOverflowMenu = true },
                circleSize = 32.dp,
                touchTargetSize = 34.dp,
                containerColor = Color.Transparent,
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(Res.string.more),
                    modifier = Modifier.size(18.dp),
                )
            }
            DropdownMenu(
                expanded = showOverflowMenu,
                onDismissRequest = { showOverflowMenu = false },
            ) {
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                        )
                    },
                    text = { Text(stringResource(Res.string.go_to_date)) },
                    onClick = {
                        showOverflowMenu = false
                        onViewByDate()
                    },
                )
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                        )
                    },
                    text = { Text(stringResource(Res.string.search)) },
                    onClick = {
                        showOverflowMenu = false
                        onSearchClicked()
                    },
                )
                if (showDayActions) {
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                            )
                        },
                        text = { Text(stringResource(Res.string.reconcile)) },
                        onClick = {
                            showOverflowMenu = false
                            onReconcileClicked()
                        },
                    )
                    DropdownMenuItem(
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = null,
                            )
                        },
                        text = { Text(stringResource(Res.string.sync_day)) },
                        onClick = {
                            showOverflowMenu = false
                            onSyncDayClicked()
                        },
                    )
                }
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                        )
                    },
                    text = { Text(stringResource(Res.string.settings)) },
                    onClick = {
                        showOverflowMenu = false
                        onSettingsClicked()
                    },
                )
            }
        }
    }
}

@Composable
private fun UploadAllButton(
    notUploadedCount: Int,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .height(34.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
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
                    contentDescription = stringResource(Res.string.upload),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ReconnectButton(
    isConnected: Boolean,
    onClick: () -> Unit,
) {
    CircleIconButton(
        onClick = onClick,
        circleSize = 32.dp,
        touchTargetSize = 34.dp,
        containerColor = Color.Transparent,
    ) {
        Icon(
            imageVector = if (isConnected) Icons.Outlined.Link else Icons.Outlined.LinkOff,
            contentDescription = stringResource(Res.string.reconnect),
            modifier = Modifier.size(18.dp),
        )
    }
}
