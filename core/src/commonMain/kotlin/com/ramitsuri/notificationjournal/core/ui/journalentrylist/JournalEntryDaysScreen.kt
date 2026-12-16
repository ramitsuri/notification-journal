package com.ramitsuri.notificationjournal.core.ui.journalentrylist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LabelOff
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Pending
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ramitsuri.notificationjournal.core.model.DateWithCount
import com.ramitsuri.notificationjournal.core.ui.components.JournalFab
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileBlockerDialog
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileChecksWarningDialog
import com.ramitsuri.notificationjournal.core.ui.components.rememberShortcutsFocusRequester
import com.ramitsuri.notificationjournal.core.ui.theme.monoMd
import com.ramitsuri.notificationjournal.core.utils.dayMonthDate
import com.ramitsuri.notificationjournal.core.utils.dayOfWeek
import com.ramitsuri.notificationjournal.core.utils.monthDateYear
import kotlinx.datetime.LocalDate
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.app_name
import notificationjournal.core.generated.resources.cancel
import notificationjournal.core.generated.resources.entries_count
import notificationjournal.core.generated.resources.entry_days_empty
import notificationjournal.core.generated.resources.not_verified
import notificationjournal.core.generated.resources.proceed
import notificationjournal.core.generated.resources.reconcile_all
import notificationjournal.core.generated.resources.reconcile_all_anyway
import notificationjournal.core.generated.resources.reconcile_all_body
import notificationjournal.core.generated.resources.reconcile_all_upload_on_success
import notificationjournal.core.generated.resources.search
import notificationjournal.core.generated.resources.settings
import notificationjournal.core.generated.resources.sync_up
import notificationjournal.core.generated.resources.today
import notificationjournal.core.generated.resources.verify_all
import notificationjournal.core.generated.resources.verifying
import notificationjournal.core.generated.resources.view_journal_entry_day
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun JournalEntryDaysScreen(
    state: ViewState,
    showToolbarActions: Boolean,
    showFloatingActionButton: Boolean,
    // False when shown next to the day screen, which then owns keyboard shortcuts
    ownsKeyboardShortcuts: Boolean,
    onAddClicked: () -> Unit,
    onAssistantClicked: (() -> Unit)? = null,
    onDateSelected: (LocalDate) -> Unit,
    onSettingsClicked: () -> Unit,
    onSearchClicked: () -> Unit,
    onResetReceiveHelper: () -> Unit,
    onViewByDate: () -> Unit,
    onSyncClicked: () -> Unit,
    onReconcileAll: (uploadOnSuccess: Boolean) -> Unit,
    onConfirmReconcileAllAnyway: () -> Unit,
    onDismissReconcileAllDialog: () -> Unit,
    onVerifyClicked: () -> Unit,
) {
    var showReconcileAllConfirmation by remember { mutableStateOf(false) }
    // The view needs to be focussed for it to receive keyboard events
    val focusRequester = rememberShortcutsFocusRequester(state.dateWithCountList, enabled = ownsKeyboardShortcuts)
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent {
                    if (
                        it.isMetaPressed &&
                        it.key == Key.N &&
                        it.type == KeyEventType.KeyUp
                    ) {
                        onAddClicked()
                        true
                    } else if (
                        it.isMetaPressed &&
                        it.key == Key.Comma &&
                        it.type == KeyEventType.KeyUp
                    ) {
                        onSettingsClicked()
                        true
                    } else if (
                        !it.isMetaPressed &&
                        !it.isCtrlPressed &&
                        !it.isAltPressed &&
                        it.key == Key.S &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        onSyncClicked()
                        true
                    } else if (
                        !it.isMetaPressed &&
                        !it.isCtrlPressed &&
                        !it.isAltPressed &&
                        it.key == Key.V &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        if (!state.isVerifying) {
                            onVerifyClicked()
                        }
                        true
                    } else {
                        false
                    }
                },
    ) { paddingValues ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal,
                        ),
                    ),
        ) {
            List(
                selectedDate = state.selectedDate,
                dateWithCountList = state.dateWithCountList,
                todayDate = state.todayDate,
                onClick = onDateSelected,
                modifier = Modifier.fillMaxSize(),
            )
            Toolbar(
                isConnected = state.isConnected,
                notUploadedCount = state.notUploadedCount,
                showToolbarActions = showToolbarActions,
                onResetReceiveHelper = onResetReceiveHelper,
                onViewByDate = onViewByDate,
                onSearchClicked = onSearchClicked,
                onSettingsClicked = onSettingsClicked,
                onSyncClicked = onSyncClicked,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            BottomBar(
                isVerifying = state.isVerifying,
                canVerify = state.dateWithCountList.isNotEmpty(),
                showFloatingActionButton = showFloatingActionButton,
                onVerifyClicked = onVerifyClicked,
                onReconcileAllRequested = { showReconcileAllConfirmation = true },
                onAddClicked = onAddClicked,
                onAssistantClicked = onAssistantClicked,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        ReconcileAllConfirmationDialog(
            showReconcileAllConfirmation = showReconcileAllConfirmation,
            onDismiss = { showReconcileAllConfirmation = false },
            onReconcileAll = {
                showReconcileAllConfirmation = false
                onReconcileAll(it)
            },
        )
        when (val reconcileAllDialog = state.reconcileAllDialogState) {
            is ReconcileAllDialogState.HardBlocker -> {
                ReconcileBlockerDialog(
                    untaggedCount = reconcileAllDialog.untaggedCount,
                    conflictCount = reconcileAllDialog.conflictCount,
                    onDismiss = onDismissReconcileAllDialog,
                )
            }

            is ReconcileAllDialogState.FailedChecks -> {
                ReconcileChecksWarningDialog(
                    confirmButtonText = stringResource(Res.string.reconcile_all_anyway),
                    onConfirm = onConfirmReconcileAllAnyway,
                    onDismiss = onDismissReconcileAllDialog,
                ) {
                    reconcileAllDialog.failedDays.forEach { failedDay ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = dayMonthDate(toFormat = failedDay.date),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            failedDay.failedCheckSummaries.forEach { summary ->
                                Text(text = "• $summary")
                            }
                        }
                    }
                }
            }

            null -> Unit
        }
    }
}

@Composable
private fun List(
    modifier: Modifier,
    selectedDate: LocalDate?,
    todayDate: LocalDate?,
    dateWithCountList: List<DateWithCount>,
    onClick: (LocalDate) -> Unit,
) {
    if (dateWithCountList.isEmpty()) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.entry_days_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navigationBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = modifier,
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 72.dp + statusBarPadding,
                    bottom = 112.dp + navigationBarPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(
                items = dateWithCountList,
                key = { it.date.toString() },
            ) { dateWithCount ->
                DateWithCountItem(
                    dateWithCount = dateWithCount,
                    isSelected = dateWithCount.date == selectedDate,
                    isToday = dateWithCount.date == todayDate,
                    onClick = { onClick(dateWithCount.date) },
                )
            }
        }
    }
}

@Composable
private fun DateWithCountItem(
    dateWithCount: DateWithCount,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
) {
    val containerBg =
        if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        }
    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(containerBg)
                .clickable(onClick = onClick)
                .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = monthDateYear(toFormat = dateWithCount.date),
                    style = MaterialTheme.typography.headlineMedium,
                    color = contentColor,
                )
                if (isToday) {
                    val todayBg =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    val todayContent =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    Surface(
                        color = todayBg,
                        contentColor = todayContent,
                        shape = CircleShape,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Today,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(Res.string.today),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TooltipContainer(label = dateWithCount.verification.label()) {
                    dateWithCount.verification.Icon()
                }
                val secondaryColor =
                    if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                val dayOfWeekText = dayOfWeek(toFormat = dateWithCount.date)
                val entriesText =
                    pluralStringResource(
                        Res.plurals.entries_count,
                        dateWithCount.entriesCount,
                        dateWithCount.entriesCount,
                    )
                Text(
                    text = "$dayOfWeekText · $entriesText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondaryColor,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (dateWithCount.untaggedCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = CircleShape,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.LabelOff,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = dateWithCount.untaggedCount.toString(),
                            style = MaterialTheme.typography.monoMd,
                        )
                    }
                }
            }
            if (dateWithCount.conflictCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = CircleShape,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = dateWithCount.conflictCount.toString(),
                            style = MaterialTheme.typography.monoMd,
                        )
                    }
                }
            }
            val chevronColor =
                if (isToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = chevronColor,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun TooltipContainer(
    label: String,
    content: @Composable () -> Unit,
) {
    val state = rememberTooltipState()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip {
                Text(label)
            }
        },
        state = state,
    ) {
        content()
    }
}

@Composable
private fun DateWithCount.Verification.label(): String =
    when (this) {
        is DateWithCount.Verification.InProgress -> {
            stringResource(Res.string.verifying)
        }

        is DateWithCount.Verification.NotVerified -> {
            stringResource(Res.string.not_verified)
        }

        is DateWithCount.Verification.Verified -> {
            with
        }
    }

@Composable
private fun DateWithCount.Verification.Icon() {
    val (icon, tint) =
        when (this) {
            is DateWithCount.Verification.InProgress -> {
                Icons.Default.Pending to MaterialTheme.colorScheme.onSurfaceVariant
            }

            is DateWithCount.Verification.NotVerified -> {
                Icons.Default.Cancel to MaterialTheme.colorScheme.error
            }

            is DateWithCount.Verification.Verified -> {
                Icons.Default.CheckCircle to MaterialTheme.colorScheme.tertiary
            }
        }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(16.dp),
    )
}

@Composable
private fun Toolbar(
    isConnected: Boolean,
    notUploadedCount: Int,
    showToolbarActions: Boolean,
    onSyncClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onSearchClicked: () -> Unit,
    onResetReceiveHelper: () -> Unit,
    onViewByDate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp + statusBarPadding,
                    bottom = 12.dp,
                ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (showToolbarActions) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onViewByDate),
                    contentAlignment = Alignment.Center,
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
                                .height(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable(onClick = onSyncClicked)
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
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onResetReceiveHelper),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.Outlined.Link else Icons.Outlined.LinkOff,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onSearchClicked),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(Res.string.search),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onSettingsClicked),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(Res.string.settings),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBar(
    isVerifying: Boolean,
    canVerify: Boolean,
    showFloatingActionButton: Boolean,
    onVerifyClicked: () -> Unit,
    onReconcileAllRequested: () -> Unit,
    onAddClicked: () -> Unit,
    onAssistantClicked: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val navigationBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = 20.dp + navigationBarPadding,
                ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = CircleShape,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .clickable(
                            enabled = !isVerifying && canVerify,
                            onClick = onVerifyClicked,
                        ),
            ) {
                Text(
                    text =
                        stringResource(
                            if (isVerifying) Res.string.verifying else Res.string.verify_all,
                        ),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shape = CircleShape,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onReconcileAllRequested),
            ) {
                Text(
                    text = stringResource(Res.string.reconcile_all),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        if (showFloatingActionButton) {
            JournalFab(
                onClick = onAddClicked,
                onAssistantClick = onAssistantClicked,
            )
        }
    }
}

@Composable
private fun ReconcileAllConfirmationDialog(
    showReconcileAllConfirmation: Boolean,
    onDismiss: () -> Unit,
    onReconcileAll: (uploadOnSuccess: Boolean) -> Unit,
) {
    var uploadOnSuccess by remember { mutableStateOf(true) }
    if (showReconcileAllConfirmation) {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(text = stringResource(Res.string.reconcile_all))
            },
            text = {
                Column {
                    Text(stringResource(Res.string.reconcile_all_body))
                    Row(
                        modifier =
                            Modifier
                                .clickable(role = Role.Checkbox, onClick = { uploadOnSuccess = !uploadOnSuccess })
                                .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.reconcile_all_upload_on_success),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Checkbox(checked = uploadOnSuccess, onCheckedChange = null)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismiss()
                        onReconcileAll(uploadOnSuccess)
                    },
                    shape = CircleShape,
                ) {
                    Text(stringResource(Res.string.proceed))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    shape = CircleShape,
                ) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }
}
