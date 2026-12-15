package com.ramitsuri.notificationjournal.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowLeft
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardTab
import androidx.compose.material.icons.automirrored.filled.LabelOff
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ramitsuri.notificationjournal.core.model.DayGroup
import com.ramitsuri.notificationjournal.core.model.EntryConflict
import com.ramitsuri.notificationjournal.core.model.NotifyTime
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.TagGroup
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.ui.theme.green
import com.ramitsuri.notificationjournal.core.ui.theme.monoMd
import com.ramitsuri.notificationjournal.core.ui.theme.red
import com.ramitsuri.notificationjournal.core.ui.theme.rememberTagPalette
import com.ramitsuri.notificationjournal.core.utils.dayMonthDate
import com.ramitsuri.notificationjournal.core.utils.daySubheader
import com.ramitsuri.notificationjournal.core.utils.getDiffAsAnnotatedText
import com.ramitsuri.notificationjournal.core.utils.hourMinute
import com.ramitsuri.notificationjournal.core.utils.monthDayHourMinute
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.add_tag_format
import notificationjournal.core.generated.resources.conflict_this_device
import notificationjournal.core.generated.resources.conflicts
import notificationjournal.core.generated.resources.copy
import notificationjournal.core.generated.resources.delete
import notificationjournal.core.generated.resources.duplicate
import notificationjournal.core.generated.resources.menu_content_description
import notificationjournal.core.generated.resources.next_day
import notificationjournal.core.generated.resources.notify
import notificationjournal.core.generated.resources.previous_day
import notificationjournal.core.generated.resources.untagged
import notificationjournal.core.generated.resources.upload
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

@Composable
fun JournalEntryDay(
    dayGroup: DayGroup,
    tags: List<Tag>,
    conflictCount: Int,
    conflicts: List<EntryConflict>,
    scrollConnection: NestedScrollConnection,
    showEmptyTags: Boolean,
    showConflictDiffInline: Boolean,
    config: JournalEntryDayConfig,
    entryDayHighlight: EntryDayHighlight? = null,
    allowNotify: Boolean,
    showContent: Boolean,
    onAction: (DayGroupAction) -> Unit,
    failingReconcileCheckCount: Int = 0,
    onFailingReconcileChecksClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val lazyColumnState = rememberLazyListState(initialFirstVisibleItemIndex = entryDayHighlight?.index ?: 0)
    var highlightEntryId: String? by remember { mutableStateOf(null) }
    LaunchedEffect(entryDayHighlight) {
        repeat(3) {
            delay(200)
            highlightEntryId = entryDayHighlight?.entryId
            delay(200)
            highlightEntryId = null
        }
    }
    Column(modifier = modifier.fillMaxSize()) {
        HeaderItem(
            date = dayGroup.date,
            untaggedCount = dayGroup.untaggedCount,
            conflictCount = conflictCount,
            failingReconcileCheckCount = failingReconcileCheckCount,
            onFailingReconcileChecksClick = onFailingReconcileChecksClick,
            allowReconcile = config.allowReconcile,
            allowUpload = config.allowUpload,
            onReconcileRequested = { onAction(DayGroupAction.ReconcileDayGroup) },
            onUploadRequested = { onAction(DayGroupAction.UploadDayGroup) },
        )
        LazyColumn(
            state = lazyColumnState,
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier =
                Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        enabled = !showContent,
                    ).alpha(if (showContent) 1f else 0f)
                    .nestedScroll(scrollConnection)
                    .padding(horizontal = 16.dp),
        ) {
            items(
                count = dayGroup.tagGroups.size,
                key = { index -> dayGroup.tagGroups[index].tag },
            ) { index ->
                val tagGroup = dayGroup.tagGroups[index]
                TagGroupCard(
                    tagGroup = tagGroup,
                    tags = tags,
                    date = dayGroup.date,
                    config = config,
                    showEmptyTags = showEmptyTags,
                    showConflictDiffInline = showConflictDiffInline,
                    allowNotify = allowNotify,
                    conflicts = conflicts,
                    highlightEntryId = highlightEntryId,
                    onAction = onAction,
                )
            }
        }
    }
}

@Composable
private fun TagGroupCard(
    tagGroup: TagGroup,
    tags: List<Tag>,
    date: LocalDate,
    config: JournalEntryDayConfig,
    showEmptyTags: Boolean,
    showConflictDiffInline: Boolean,
    allowNotify: Boolean,
    conflicts: List<EntryConflict>,
    highlightEntryId: String?,
    onAction: (DayGroupAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = tagGroup.entries
    val isUntagged = Tag.isNoTag(tagGroup.tag)
    val palette = rememberTagPalette(tagGroup.tag, tags)

    val showAddButton =
        !isUntagged &&
            (showEmptyTags || entries.isNotEmpty()) &&
            config.allowAdd

    if (!showEmptyTags && entries.isEmpty()) {
        return
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isUntagged) {
                        Box(
                            modifier =
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Default.LabelOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    } else {
                        val tagIcon =
                            remember(tagGroup.tag, tags) {
                                tags.firstOrNull { it.value == tagGroup.tag }?.icon ?: Tag.DEFAULT_ICON
                            }
                        Box(
                            modifier =
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(palette.iconBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            TagIcon(
                                iconName = tagIcon,
                                modifier = Modifier.size(18.dp),
                                tint = palette.fgColor,
                            )
                        }
                    }
                    Text(
                        text =
                            if (isUntagged) {
                                stringResource(Res.string.untagged)
                            } else {
                                tagGroup.tag
                            },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (isUntagged) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = entries.size.toString(),
                            style = MaterialTheme.typography.monoMd,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                } else if (config.allowTagMenu && entries.isNotEmpty()) {
                    var showMenu by remember { mutableStateOf(false) }
                    SubHeaderItemMenu(
                        showMenu = showMenu,
                        onCopyRequested = { onAction(DayGroupAction.CopyTagGroup(tagGroup)) },
                        onDeleteRequested = { onAction(DayGroupAction.DeleteTagGroup(tagGroup)) },
                        onMenuButtonClicked = { showMenu = !showMenu },
                        onMoveToNextDayRequested = { onAction(DayGroupAction.MoveTagGroupToNextDay(tagGroup)) },
                        onMoveToPreviousDayRequested = { onAction(DayGroupAction.MoveTagGroupToPreviousDay(tagGroup)) },
                        onUploadRequested = { onAction(DayGroupAction.UploadTagGroup(tagGroup)) },
                    )
                }
            }

            entries.forEach { entry ->
                ListItem(
                    item = entry,
                    highlight = highlightEntryId == entry.id,
                    allowEdits = config.allowEdits,
                    allowNotify = allowNotify,
                    conflicts = conflicts.filter { it.entryId == entry.id },
                    onCopyRequested = { onAction(DayGroupAction.CopyEntry(entry)) },
                    onDeleteRequested = { onAction(DayGroupAction.DeleteEntry(entry)) },
                    onEditRequested = { onAction(DayGroupAction.EditEntry(entry)) },
                    onMoveUpRequested = { onAction(DayGroupAction.MoveEntryUp(entry, tagGroup)) },
                    onMoveToTopRequested = { onAction(DayGroupAction.MoveEntryToTop(entry, tagGroup)) },
                    onMoveDownRequested = { onAction(DayGroupAction.MoveEntryDown(entry, tagGroup)) },
                    onMoveToBottomRequested = { onAction(DayGroupAction.MoveEntryToBottom(entry, tagGroup)) },
                    tags = tags,
                    selectedTag = entry.tag,
                    onTagClicked = { onAction(DayGroupAction.EditTag(entry, it)) },
                    onMoveToNextDayRequested = { onAction(DayGroupAction.MoveEntryToNextDay(entry)) },
                    onMoveToPreviousDayRequested = { onAction(DayGroupAction.MoveEntryToPreviousDay(entry)) },
                    onDuplicateRequested = { onAction(DayGroupAction.DuplicateEntry(entry)) },
                    onUploadRequested = { onAction(DayGroupAction.UploadEntry(entry)) },
                    onConflictResolved = { onAction(DayGroupAction.ResolveConflict(entry, it)) },
                    onNotifyTimePicked = { onAction(DayGroupAction.Notify(entry, it)) },
                    showConflictDiffInline = showConflictDiffInline,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .onKeyEvent {
                                if (it.key == Key.E && it.type == KeyEventType.KeyUp) {
                                    onAction(DayGroupAction.EditEntry(entry))
                                    true
                                } else {
                                    false
                                }
                            },
                )
            }

            if (showAddButton) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable {
                                onAction(
                                    DayGroupAction.AddEntry(
                                        date,
                                        tagGroup.timeAfterLastEntry,
                                        tagGroup.tag,
                                    ),
                                )
                            }.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = palette.fgColor,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.add_tag_format, tagGroup.tag),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.fgColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderItem(
    date: LocalDate,
    untaggedCount: Int,
    conflictCount: Int,
    failingReconcileCheckCount: Int,
    onFailingReconcileChecksClick: (() -> Unit)?,
    allowReconcile: Boolean,
    allowUpload: Boolean,
    onReconcileRequested: () -> Unit,
    onUploadRequested: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateSubheader = daySubheader(toFormat = date)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = dateSubheader.primary,
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dateSubheader.secondary,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (untaggedCount > 0) {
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
                                text = untaggedCount.toString(),
                                style = MaterialTheme.typography.monoMd,
                            )
                        }
                    }
                }
                if (conflictCount > 0) {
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
                                text = conflictCount.toString(),
                                style = MaterialTheme.typography.monoMd,
                            )
                        }
                    }
                }
                if (failingReconcileCheckCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shape = CircleShape,
                        modifier =
                            Modifier.then(
                                if (onFailingReconcileChecksClick != null) {
                                    Modifier
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.Button,
                                            onClick = onFailingReconcileChecksClick,
                                        )
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = failingReconcileCheckCount.toString(),
                                style = MaterialTheme.typography.monoMd,
                            )
                        }
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (allowUpload) {
                Box(
                    modifier =
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onUploadRequested),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (allowReconcile) {
                Box(
                    modifier =
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                            .clickable(onClick = onReconcileRequested),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun ListItem(
    item: JournalEntry,
    highlight: Boolean,
    allowEdits: Boolean,
    allowNotify: Boolean,
    conflicts: List<EntryConflict>,
    onCopyRequested: () -> Unit,
    onEditRequested: () -> Unit,
    onDeleteRequested: () -> Unit,
    onMoveUpRequested: () -> Unit,
    onMoveToTopRequested: () -> Unit,
    onMoveDownRequested: () -> Unit,
    onMoveToBottomRequested: () -> Unit,
    tags: List<Tag>,
    selectedTag: String?,
    onTagClicked: (String) -> Unit,
    onMoveToNextDayRequested: () -> Unit,
    onMoveToPreviousDayRequested: () -> Unit,
    onDuplicateRequested: () -> Unit,
    onUploadRequested: () -> Unit,
    onConflictResolved: (EntryConflict?) -> Unit,
    onNotifyTimePicked: (Duration) -> Unit,
    showConflictDiffInline: Boolean,
    modifier: Modifier = Modifier,
) {
    var showDetails by remember { mutableStateOf(false) }
    var showConflictResolutionDialog by remember { mutableStateOf(false) }
    val highlightColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
    val mutableInteractionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    LaunchedEffect(isPressed) {
        if (isPressed) {
            delay(100)
            isPressed = false
        }
    }
    val scaleFactor by animateFloatAsState(if (isPressed) 0.94f else 1f)
    Row(
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = scaleFactor
                }.then(modifier)
                .applyIf(highlight) {
                    background(highlightColor)
                }.clickable(
                    interactionSource = mutableInteractionSource,
                    indication = null,
                    onClick = {
                        isPressed = true
                        if (allowEdits) showDetails = true else onCopyRequested()
                    },
                ),
    ) {
        Row(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.text,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (allowEdits && conflicts.isNotEmpty()) {
            IconButton(
                onClick = { showConflictResolutionDialog = true },
                modifier =
                    Modifier
                        .size(40.dp)
                        .padding(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Error,
                    contentDescription = stringResource(Res.string.conflicts),
                )
            }
        }
    }

    DetailsDialog(
        allowEdits = allowEdits,
        showDetails = showDetails,
        text = item.text,
        tags = tags,
        selectedTag = selectedTag,
        time = item.entryTime,
        allowNotify = allowNotify,
        onCopyRequested = onCopyRequested,
        onEditRequested = onEditRequested,
        onDeleteRequested = onDeleteRequested,
        onMoveUpRequested = onMoveUpRequested,
        onMoveToTopRequested = onMoveToTopRequested,
        onMoveDownRequested = onMoveDownRequested,
        onMoveToBottomRequested = onMoveToBottomRequested,
        onMoveToNextDayRequested = onMoveToNextDayRequested,
        onMoveToPreviousDayRequested = onMoveToPreviousDayRequested,
        onTagClicked = { tag -> onTagClicked(tag) },
        onDuplicateRequested = onDuplicateRequested,
        onUploadRequested = onUploadRequested,
        onDismiss = { showDetails = false },
        onNotifyTimePicked = onNotifyTimePicked,
    )

    ConflictResolutionDialog(
        showDialog = showConflictResolutionDialog,
        entry = item,
        conflicts = conflicts,
        onConflictResolved = onConflictResolved,
        showDiffInline = showConflictDiffInline,
        onDismiss = { showConflictResolutionDialog = false },
    )
}

@Composable
private fun ConflictResolutionDialog(
    showDialog: Boolean,
    entry: JournalEntry,
    conflicts: List<EntryConflict>,
    onConflictResolved: (EntryConflict?) -> Unit,
    showDiffInline: Boolean,
    onDismiss: () -> Unit,
) {
    val leftColor = MaterialTheme.colorScheme.red
    val rightColor = MaterialTheme.colorScheme.green
    if (showDialog) {
        Dialog(
            onDismissRequest = onDismiss,
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    dismissOnClickOutside = true,
                ),
        ) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth(0.9f)
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState()),
                ) {
                    EntryConflictView(
                        device = stringResource(Res.string.conflict_this_device),
                        entryTime = entry.entryTime,
                        text = AnnotatedString(entry.text),
                        tag = entry.tag,
                        onClick = {
                            onDismiss()
                            onConflictResolved(null)
                        },
                    )
                    conflicts.forEach { conflict ->
                        Spacer(modifier = Modifier.height(16.dp))
                        EntryConflictView(
                            device = conflict.senderName,
                            entryTime =
                                if (conflict.entryTime != entry.entryTime) {
                                    conflict.entryTime
                                } else {
                                    null
                                },
                            text =
                                if (conflict.text != entry.text) {
                                    if (showDiffInline) {
                                        remember(conflict.id) {
                                            getDiffAsAnnotatedText(
                                                entry.text,
                                                conflict.text,
                                                leftColor,
                                                rightColor,
                                            )
                                        }
                                    } else {
                                        AnnotatedString(conflict.text)
                                    }
                                } else {
                                    null
                                },
                            tag =
                                if (conflict.tag != entry.tag) {
                                    conflict.tag
                                } else {
                                    null
                                },
                            showDiffInline = showDiffInline,
                            onClick = {
                                onDismiss()
                                onConflictResolved(conflict)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryConflictView(
    device: String,
    entryTime: LocalDateTime?,
    text: AnnotatedString?,
    tag: String?,
    showDiffInline: Boolean = false,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onClick)
                .padding(12.dp),
    ) {
        Text(device, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            entryTime?.let {
                Text(monthDayHourMinute(it), style = MaterialTheme.typography.bodySmall)
            }
            tag?.let {
                Text(
                    "\u00B7",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (entryTime != null || tag != null) {
            Spacer(modifier = Modifier.height(4.dp))
        }
        text?.let {
            if (showDiffInline) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun DetailsDialog(
    allowEdits: Boolean,
    showDetails: Boolean,
    text: String,
    tags: List<Tag>,
    selectedTag: String?,
    time: LocalDateTime,
    allowNotify: Boolean,
    onCopyRequested: () -> Unit,
    onEditRequested: () -> Unit,
    onDeleteRequested: () -> Unit,
    onMoveUpRequested: () -> Unit,
    onMoveToTopRequested: () -> Unit,
    onMoveDownRequested: () -> Unit,
    onMoveToBottomRequested: () -> Unit,
    onMoveToNextDayRequested: () -> Unit,
    onMoveToPreviousDayRequested: () -> Unit,
    onTagClicked: (String) -> Unit,
    onDuplicateRequested: () -> Unit,
    onUploadRequested: () -> Unit,
    onDismiss: () -> Unit,
    onNotifyTimePicked: (Duration) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(showDetails, focusRequester) {
        if (showDetails) {
            focusRequester.requestFocus()
        }
    }

    var showDate by remember { mutableStateOf(false) }
    LaunchedEffect(showDate) {
        if (showDate) {
            delay(2000)
            showDate = false
        }
    }

    if (showDetails) {
        Dialog(
            onDismissRequest = onDismiss,
            properties =
                DialogProperties(
                    usePlatformDefaultWidth = false,
                    dismissOnClickOutside = true,
                ),
        ) {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth(0.9f)
                            .padding(20.dp)
                            .focusRequester(focusRequester)
                            .onKeyEvent {
                                if (it.key == Key.E && it.type == KeyEventType.KeyUp && allowEdits) {
                                    onDismiss()
                                    onEditRequested()
                                    true
                                } else {
                                    false
                                }
                            },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (allowEdits) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable(onClick = onMoveToPreviousDayRequested),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowLeft,
                                    contentDescription = stringResource(Res.string.previous_day),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(40.dp))
                        }
                        Text(
                            text =
                                if (showDate) {
                                    dayMonthDate(toFormat = time.date)
                                } else {
                                    hourMinute(toFormat = time.time)
                                },
                            style = MaterialTheme.typography.titleMedium,
                            modifier =
                                Modifier
                                    .clickable {
                                        showDate = !showDate
                                    }.padding(8.dp),
                        )
                        if (allowEdits) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable(onClick = onMoveToNextDayRequested),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowRight,
                                    contentDescription = stringResource(Res.string.next_day),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(40.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable(
                                    enabled = allowEdits,
                                    onClick = {
                                        onDismiss()
                                        onEditRequested()
                                    },
                                ).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (allowNotify) {
                            NotifyButton(onNotifyTimePicked = onNotifyTimePicked)
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        tags.forEach { tag ->
                            val palette = rememberTagPalette(tag.value, tags)
                            val isSelected = tag.value == selectedTag
                            FilterChip(
                                enabled = allowEdits,
                                selected = isSelected,
                                onClick = {
                                    onTagClicked(tag.value)
                                    onDismiss()
                                },
                                label = {
                                    val textColor =
                                        if (isSelected) {
                                            palette.fgColor
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    Text(
                                        text = tag.value,
                                        color = textColor,
                                    )
                                },
                                leadingIcon = {
                                    TagIcon(
                                        iconName = tag.icon ?: Tag.DEFAULT_ICON,
                                        modifier = Modifier.size(18.dp),
                                        tint = palette.fgColor,
                                    )
                                },
                                shape = CircleShape,
                                colors =
                                    FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        selectedContainerColor = palette.containerBg,
                                        labelColor = MaterialTheme.colorScheme.onSurface,
                                        selectedLabelColor = palette.fgColor,
                                        iconColor = palette.fgColor,
                                        selectedLeadingIconColor = palette.fgColor,
                                    ),
                                border = null,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    TimeModifiers(
                        onMoveDownRequested = {
                            onMoveDownRequested()
                            onDismiss()
                        },
                        onMoveToBottomRequested = {
                            onMoveToBottomRequested()
                            onDismiss()
                        },
                        onMoveUpRequested = {
                            onMoveUpRequested()
                            onDismiss()
                        },
                        onMoveToTopRequested = {
                            onMoveToTopRequested()
                            onDismiss()
                        },
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    ButtonRow(
                        onCopyRequested = {
                            onCopyRequested()
                            onDismiss()
                        },
                        onDeleteRequested = {
                            onDeleteRequested()
                            onDismiss()
                        },
                        onDuplicateRequested = {
                            onDuplicateRequested()
                            onDismiss()
                        },
                        onUploadRequested = {
                            onUploadRequested()
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.NotifyButton(onNotifyTimePicked: (Duration) -> Unit) {
    var showNotifyTimes by remember { mutableStateOf(false) }
    Spacer(modifier = Modifier.weight(1f))
    Box {
        IconButton(
            onClick = { showNotifyTimes = true },
            modifier =
                Modifier
                    .size(48.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = stringResource(Res.string.notify),
            )
        }
        DropdownMenu(
            expanded = showNotifyTimes,
            onDismissRequest = {
                showNotifyTimes = false
            },
        ) {
            NotifyTime.entries.forEach { notifyTime ->
                DropdownMenuItem(
                    text = { Text(stringResource(notifyTime.res)) },
                    onClick = {
                        showNotifyTimes = false
                        onNotifyTimePicked(notifyTime.duration)
                    },
                )
            }
        }
    }
}

@Composable
private fun TimeModifiers(
    modifier: Modifier = Modifier,
    onMoveUpRequested: () -> Unit,
    onMoveToTopRequested: () -> Unit,
    onMoveDownRequested: () -> Unit,
    onMoveToBottomRequested: () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Button(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Filled.KeyboardTab,
                rotateDegrees = 90F,
                onClick = onMoveToBottomRequested,
            )
            Button(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.ArrowDownward,
                onClick = onMoveDownRequested,
            )
            Button(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.ArrowUpward,
                onClick = onMoveUpRequested,
            )
            Button(
                modifier = Modifier.weight(1f),
                icon = Icons.AutoMirrored.Filled.KeyboardTab,
                rotateDegrees = 270F,
                onClick = onMoveToTopRequested,
            )
        }
    }
}

@Composable
private fun Button(
    icon: ImageVector,
    contentDescription: String? = null,
    rotateDegrees: Float? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clickable(role = Role.Button, onClick = onClick)
                .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            modifier =
                Modifier
                    .size(24.dp)
                    .padding(4.dp)
                    .rotate(rotateDegrees ?: 0F),
            imageVector = icon,
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun ButtonRow(
    onCopyRequested: () -> Unit,
    onDeleteRequested: () -> Unit,
    onDuplicateRequested: () -> Unit,
    onUploadRequested: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Button(
            icon = Icons.Filled.ContentCopy,
            contentDescription = stringResource(Res.string.copy),
            onClick = onCopyRequested,
            modifier =
                Modifier
                    .weight(1f),
        )
        Button(
            icon = Icons.Filled.Delete,
            contentDescription = stringResource(Res.string.delete),
            onClick = onDeleteRequested,
            modifier =
                Modifier
                    .weight(1f),
        )
        Button(
            icon = Icons.Filled.CopyAll,
            contentDescription = stringResource(Res.string.duplicate),
            onClick = onDuplicateRequested,
            modifier =
                Modifier
                    .weight(1f),
        )
        Button(
            icon = Icons.Filled.Sync,
            contentDescription = stringResource(Res.string.upload),
            onClick = onUploadRequested,
            modifier =
                Modifier
                    .weight(1f),
        )
    }
}

@Composable
private fun SubHeaderItemMenu(
    showMenu: Boolean,
    onCopyRequested: () -> Unit,
    onDeleteRequested: () -> Unit,
    onMenuButtonClicked: () -> Unit,
    onMoveToNextDayRequested: () -> Unit,
    onMoveToPreviousDayRequested: () -> Unit,
    onUploadRequested: () -> Unit,
) {
    Box {
        Box(
            modifier =
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMenuButtonClicked),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(Res.string.menu_content_description),
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = {
                onMenuButtonClicked()
            },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.copy)) },
                onClick = {
                    onMenuButtonClicked()
                    onCopyRequested()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.next_day)) },
                onClick = {
                    onMenuButtonClicked()
                    onMoveToNextDayRequested()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.previous_day)) },
                onClick = {
                    onMenuButtonClicked()
                    onMoveToPreviousDayRequested()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.delete)) },
                onClick = {
                    onMenuButtonClicked()
                    onDeleteRequested()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.upload)) },
                onClick = {
                    onMenuButtonClicked()
                    onUploadRequested()
                },
            )
        }
    }
}
