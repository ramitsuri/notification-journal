package com.ramitsuri.notificationjournal.core.ui.journalentrylist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LabelOff
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Pending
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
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
import com.ramitsuri.notificationjournal.core.ui.components.Date
import com.ramitsuri.notificationjournal.core.ui.components.JournalFab
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileBlockerDialog
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileCheckSummaries
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileChecksWarningDialog
import com.ramitsuri.notificationjournal.core.ui.components.dialogConfirmCancelKeys
import com.ramitsuri.notificationjournal.core.ui.components.rememberShortcutsFocusRequester
import com.ramitsuri.notificationjournal.core.ui.nav.LocalIsListDetailScene
import com.ramitsuri.notificationjournal.core.ui.theme.deriveNestedContainerColor
import com.ramitsuri.notificationjournal.core.ui.theme.monoMd
import com.ramitsuri.notificationjournal.core.utils.dayMonthDate
import com.ramitsuri.notificationjournal.core.utils.dayOfMonthText
import com.ramitsuri.notificationjournal.core.utils.dayOfWeek
import com.ramitsuri.notificationjournal.core.utils.isDarkMode
import com.ramitsuri.notificationjournal.core.utils.monthShort
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.app_name
import notificationjournal.core.generated.resources.cancel
import notificationjournal.core.generated.resources.entry_days_empty
import notificationjournal.core.generated.resources.not_verified
import notificationjournal.core.generated.resources.proceed
import notificationjournal.core.generated.resources.reconcile_all
import notificationjournal.core.generated.resources.reconcile_all_anyway
import notificationjournal.core.generated.resources.reconcile_all_body
import notificationjournal.core.generated.resources.reconcile_all_upload_on_success
import notificationjournal.core.generated.resources.today
import notificationjournal.core.generated.resources.verify_all
import notificationjournal.core.generated.resources.verifying
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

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
    onReferenceNotesClicked: () -> Unit,
    onResetReceiveHelper: () -> Unit,
    onViewByDate: (LocalDate) -> Unit,
    onSyncClicked: () -> Unit,
    onReconcileAll: (uploadOnSuccess: Boolean) -> Unit,
    onConfirmReconcileAllAnyway: () -> Unit,
    onDismissReconcileAllDialog: () -> Unit,
    onVerifyClicked: () -> Unit,
) {
    var showReconcileAllConfirmation by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    // The view needs to be focussed for it to receive keyboard events
    val focusRequester = rememberShortcutsFocusRequester(state.dateWithCountList, enabled = ownsKeyboardShortcuts)
    var keyboardHighlightDate by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(state.dateWithCountList) {
        if (keyboardHighlightDate != null && state.dateWithCountList.none { it.date == keyboardHighlightDate }) {
            keyboardHighlightDate = null
        }
    }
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
                        it.key == Key.DirectionDown &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        if (state.dateWithCountList.isEmpty()) {
                            false
                        } else if (it.isMetaPressed) {
                            keyboardHighlightDate = state.dateWithCountList.last().date
                            true
                        } else {
                            val currentIndex = state.dateWithCountList.indexOfFirst { item -> item.date == keyboardHighlightDate }
                            val nextIndex =
                                if (currentIndex == -1) {
                                    0
                                } else {
                                    (currentIndex + 1).coerceAtMost(state.dateWithCountList.lastIndex)
                                }
                            keyboardHighlightDate = state.dateWithCountList[nextIndex].date
                            true
                        }
                    } else if (
                        it.key == Key.DirectionUp &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        if (state.dateWithCountList.isEmpty()) {
                            false
                        } else if (it.isMetaPressed) {
                            keyboardHighlightDate = state.dateWithCountList.first().date
                            true
                        } else {
                            val currentIndex = state.dateWithCountList.indexOfFirst { item -> item.date == keyboardHighlightDate }
                            val prevIndex =
                                if (currentIndex == -1) {
                                    state.dateWithCountList.lastIndex
                                } else {
                                    (currentIndex - 1).coerceAtLeast(0)
                                }
                            keyboardHighlightDate = state.dateWithCountList[prevIndex].date
                            true
                        }
                    } else if (
                        (it.key == Key.Enter || it.key == Key.NumPadEnter) &&
                        !it.isMetaPressed &&
                        !it.isCtrlPressed &&
                        !it.isAltPressed &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        val date = keyboardHighlightDate
                        if (date != null) {
                            onDateSelected(date)
                            true
                        } else {
                            false
                        }
                    } else if (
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
                keyboardHighlightDate = keyboardHighlightDate,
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
                onViewByDate = { showDatePicker = true },
                onSearchClicked = onSearchClicked,
                onReferenceNotesClicked = onReferenceNotesClicked,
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
        if (showDatePicker) {
            val today = state.todayDate ?: Clock.System.todayIn(TimeZone.currentSystemDefault())
            Date(
                selectedDate = state.selectedDate ?: today,
                allowedSelections = LocalDate(1970, 1, 1)..today,
                onDismiss = { showDatePicker = false },
                onResetDate = { },
                onResetDateToToday = null,
                onDateSelected = { pickedDate ->
                    showDatePicker = false
                    onViewByDate(pickedDate)
                },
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
                            ReconcileCheckSummaries(summaries = failedDay.failedCheckSummaries)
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
    keyboardHighlightDate: LocalDate?,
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
        val lazyListState = rememberLazyListState()
        LaunchedEffect(keyboardHighlightDate, dateWithCountList) {
            val targetDate = keyboardHighlightDate ?: return@LaunchedEffect
            val targetIndex = dateWithCountList.indexOfFirst { it.date == targetDate }
            if (targetIndex != -1) {
                lazyListState.animateScrollToItem(targetIndex)
            }
        }
        val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navigationBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            state = lazyListState,
            modifier = modifier,
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 76.dp + statusBarPadding,
                    bottom = 112.dp + navigationBarPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(
                items = dateWithCountList,
                key = { it.date.toString() },
            ) { dateWithCount ->
                DateWithCountItem(
                    dateWithCount = dateWithCount,
                    isSelected = dateWithCount.date == selectedDate,
                    isKeyboardHighlighted = dateWithCount.date == keyboardHighlightDate,
                    isToday = dateWithCount.date == todayDate,
                    showYear = todayDate != null && dateWithCount.date.year != todayDate.year,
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
    isKeyboardHighlighted: Boolean,
    isToday: Boolean,
    showYear: Boolean,
    onClick: () -> Unit,
) {
    val isListDetail = LocalIsListDetailScene.current
    val isDark = isDarkMode()
    val needsAttention =
        dateWithCount.verification !is DateWithCount.Verification.Verified &&
            (dateWithCount.untaggedCount > 0 || dateWithCount.conflictCount > 0)

    val usePrimaryHero = if (isListDetail) isSelected else isToday
    val useSecondaryHero = !usePrimaryHero && needsAttention
    val isHero = usePrimaryHero || useSecondaryHero

    val containerBg: Color
    val contentColor: Color
    val nestedBg: Color
    when {
        usePrimaryHero -> {
            containerBg = MaterialTheme.colorScheme.primaryContainer
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            nestedBg = deriveNestedContainerColor(containerBg, isDark)
        }

        useSecondaryHero -> {
            containerBg = MaterialTheme.colorScheme.secondaryContainer
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            nestedBg = deriveNestedContainerColor(containerBg, isDark)
        }

        else -> {
            containerBg = MaterialTheme.colorScheme.surfaceContainerLow
            contentColor = MaterialTheme.colorScheme.onSurface
            nestedBg = MaterialTheme.colorScheme.surfaceContainerHigh
        }
    }

    val monthText = monthShort(toFormat = dateWithCount.date).uppercase()
    val dayText = dayOfMonthText(toFormat = dateWithCount.date)

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(containerBg)
                .then(
                    if (isKeyboardHighlighted) {
                        Modifier.border(
                            width = 2.dp,
                            color = contentColor.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(28.dp),
                        )
                    } else {
                        Modifier
                    },
                ).clickable(onClick = onClick)
                .padding(if (isHero) 20.dp else 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isHero) {
                Column(
                    modifier = Modifier.widthIn(min = 52.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = monthText,
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.8f),
                    )
                    Text(
                        text = dayText,
                        style = MaterialTheme.typography.displayLarge,
                        color = contentColor,
                    )
                    if (showYear) {
                        Text(
                            text = dateWithCount.date.year.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor.copy(alpha = 0.75f),
                        )
                    }
                }
            } else {
                Column(
                    modifier =
                        Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(nestedBg)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = monthText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = dayText,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (showYear) {
                        Text(
                            text = dateWithCount.date.year.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (isHero) 8.dp else 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = dayOfWeek(toFormat = dateWithCount.date),
                        style =
                            if (isHero) {
                                MaterialTheme.typography.headlineMedium
                            } else {
                                MaterialTheme.typography.titleLarge
                            },
                        color = contentColor,
                    )
                    Surface(
                        color = nestedBg,
                        contentColor = if (isHero) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = dateWithCount.entriesCount.toString(),
                            style = MaterialTheme.typography.monoMd,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val chipContentColor =
                        if (isHero) contentColor else MaterialTheme.colorScheme.onSurfaceVariant

                    TooltipContainer(label = dateWithCount.verification.label()) {
                        Surface(
                            color = nestedBg,
                            contentColor = chipContentColor,
                            shape = CircleShape,
                            modifier = Modifier.height(24.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                dateWithCount.verification.Icon(
                                    defaultTint = chipContentColor,
                                )
                            }
                        }
                    }

                    if (isListDetail && isToday && !isSelected) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.height(24.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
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

                    if (dateWithCount.untaggedCount > 0) {
                        Surface(
                            color = nestedBg,
                            contentColor = chipContentColor,
                            shape = CircleShape,
                            modifier = Modifier.height(24.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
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
                            modifier = Modifier.height(24.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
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
                }
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint =
                if (isHero) {
                    contentColor.copy(
                        alpha = 0.6f,
                    )
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                },
            modifier = Modifier.size(20.dp),
        )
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
private fun DateWithCount.Verification.Icon(defaultTint: Color) {
    val (icon, tint) =
        when (this) {
            is DateWithCount.Verification.InProgress -> {
                Icons.Default.Pending to defaultTint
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
        modifier = Modifier.size(14.dp),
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
    onReferenceNotesClicked: () -> Unit,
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
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (showToolbarActions) {
            com.ramitsuri.notificationjournal.core.ui.components.JournalToolbarActions(
                isConnected = isConnected,
                notUploadedCount = notUploadedCount,
                onViewByDate = onViewByDate,
                onSyncClicked = onSyncClicked,
                onResetReceiveHelper = onResetReceiveHelper,
                onReferenceNotesClicked = onReferenceNotesClicked,
                onSearchClicked = onSearchClicked,
                onSettingsClicked = onSettingsClicked,
            )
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
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val verifyEnabled = !isVerifying && canVerify
            val verifyShape =
                RoundedCornerShape(
                    topStart = 50.dp,
                    bottomStart = 50.dp,
                    topEnd = 8.dp,
                    bottomEnd = 8.dp,
                )
            val reconcileShape =
                RoundedCornerShape(
                    topStart = 8.dp,
                    bottomStart = 8.dp,
                    topEnd = 50.dp,
                    bottomEnd = 50.dp,
                )
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = verifyShape,
                modifier =
                    Modifier
                        .alpha(if (verifyEnabled) 1f else 0.38f)
                        .clip(verifyShape)
                        .clickable(
                            enabled = verifyEnabled,
                            role = Role.Button,
                            onClick = onVerifyClicked,
                        ),
            ) {
                Text(
                    text =
                        stringResource(
                            if (isVerifying) Res.string.verifying else Res.string.verify_all,
                        ),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = reconcileShape,
                modifier =
                    Modifier
                        .clip(reconcileShape)
                        .clickable(
                            role = Role.Button,
                            onClick = onReconcileAllRequested,
                        ),
            ) {
                Text(
                    text = stringResource(Res.string.reconcile_all),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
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
        val confirm = {
            onDismiss()
            onReconcileAll(uploadOnSuccess)
        }
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.dialogConfirmCancelKeys(onDismiss = onDismiss, onConfirm = confirm),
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
