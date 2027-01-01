package com.ramitsuri.notificationjournal.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.automirrored.filled.LabelOff
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ramitsuri.notificationjournal.core.model.DayGroup
import com.ramitsuri.notificationjournal.core.model.EntryConflict
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.TagGroup
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.ui.theme.Motion
import com.ramitsuri.notificationjournal.core.ui.theme.green
import com.ramitsuri.notificationjournal.core.ui.theme.monoMd
import com.ramitsuri.notificationjournal.core.ui.theme.red
import com.ramitsuri.notificationjournal.core.ui.theme.rememberTagPalette
import com.ramitsuri.notificationjournal.core.utils.daySubheader
import com.ramitsuri.notificationjournal.core.utils.getDiffAsAnnotatedText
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
import notificationjournal.core.generated.resources.done
import notificationjournal.core.generated.resources.menu_content_description
import notificationjournal.core.generated.resources.move_down
import notificationjournal.core.generated.resources.move_to_bottom
import notificationjournal.core.generated.resources.move_to_top
import notificationjournal.core.generated.resources.move_up
import notificationjournal.core.generated.resources.next_day
import notificationjournal.core.generated.resources.previous_day
import notificationjournal.core.generated.resources.reconcile_checks_unmet_count
import notificationjournal.core.generated.resources.reorder
import notificationjournal.core.generated.resources.untagged
import notificationjournal.core.generated.resources.upload
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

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
    keyboardHighlightEntryId: String? = null,
    showContent: Boolean,
    onAction: (DayGroupAction) -> Unit,
    reorderingTag: String? = null,
    failingReconcileCheckCount: Int = 0,
    onFailingReconcileChecksClick: (() -> Unit)? = null,
    onEntryLongClick: ((JournalEntry) -> Unit)? = null,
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
        if (config.showHeader) {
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
        }
        val visibleTagGroups =
            remember(dayGroup.tagGroups, showEmptyTags) {
                if (showEmptyTags) {
                    dayGroup.tagGroups
                } else {
                    dayGroup.tagGroups.filter { it.entries.isNotEmpty() }
                }
            }
        LaunchedEffect(keyboardHighlightEntryId, visibleTagGroups) {
            val targetId = keyboardHighlightEntryId ?: return@LaunchedEffect
            val targetGroupIndex =
                visibleTagGroups.indexOfFirst { group ->
                    group.entries.any { it.id == targetId }
                }
            if (targetGroupIndex != -1) {
                lazyColumnState.animateScrollToItem(targetGroupIndex)
            }
        }
        val canScroll by remember {
            derivedStateOf {
                lazyColumnState.canScrollBackward || lazyColumnState.canScrollForward
            }
        }
        val expandScrollState =
            rememberScrollableState { delta ->
                // When content fits after the top bar collapses, LazyColumn disables its own
                // scrollable node; forward upward scroll deltas so the top bar can still expand.
                if (delta > 0f) {
                    scrollConnection
                        .onPreScroll(
                            available = Offset(0f, delta),
                            source = NestedScrollSource.UserInput,
                        ).y
                } else {
                    0f
                }
            }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .scrollable(
                        state = expandScrollState,
                        orientation = Orientation.Vertical,
                        enabled = !canScroll,
                    ),
        ) {
            LazyColumn(
                state = lazyColumnState,
                contentPadding =
                    PaddingValues(
                        top = if (config.showHeader) 0.dp else 8.dp,
                        bottom = 112.dp,
                    ),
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
                    count = visibleTagGroups.size,
                    key = { index -> visibleTagGroups[index].tag },
                ) { index ->
                    val tagGroup = visibleTagGroups[index]
                    TagGroupCard(
                        tagGroup = tagGroup,
                        tags = tags,
                        date = dayGroup.date,
                        config = config,
                        showEmptyTags = showEmptyTags,
                        showConflictDiffInline = showConflictDiffInline,
                        conflicts = conflicts,
                        highlightEntryId = highlightEntryId,
                        keyboardHighlightEntryId = keyboardHighlightEntryId,
                        reorderingTag = reorderingTag,
                        onAction = onAction,
                        onEntryLongClick = onEntryLongClick,
                    )
                }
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
    conflicts: List<EntryConflict>,
    highlightEntryId: String?,
    keyboardHighlightEntryId: String?,
    reorderingTag: String?,
    onAction: (DayGroupAction) -> Unit,
    onEntryLongClick: ((JournalEntry) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val entries = tagGroup.entries
    val isUntagged = Tag.isNoTag(tagGroup.tag)
    val palette = rememberTagPalette(tagGroup.tag, tags)

    val hasConflict =
        remember(entries, conflicts) {
            val entryIds = entries.map { it.id }.toSet()
            conflicts.any { it.entryId in entryIds }
        }
    val isReordering = config.allowEdits && reorderingTag == tagGroup.tag && entries.size >= 2 && !hasConflict
    val canReorder = config.allowEdits && config.allowTagMenu && entries.size >= 2 && !hasConflict

    val showAddButton =
        !isUntagged &&
            (showEmptyTags || entries.isNotEmpty()) &&
            config.allowAdd

    val cardBg = if (isUntagged) MaterialTheme.colorScheme.surfaceContainerLow else palette.containerBg
    val cardFg = if (isUntagged) MaterialTheme.colorScheme.onSurface else palette.fgColor
    val nestedBg = if (isUntagged) MaterialTheme.colorScheme.surfaceContainerHigh else palette.containerNested
    val iconTint = if (isUntagged) MaterialTheme.colorScheme.onSurfaceVariant else palette.fgColor

    Card(
        shape = RoundedCornerShape(28.dp),
        border = if (isReordering) BorderStroke(1.5.dp, cardFg.copy(alpha = 0.5f)) else null,
        colors =
            CardDefaults.cardColors(
                containerColor = cardBg,
                contentColor = cardFg,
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
                                    .background(nestedBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Default.LabelOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = iconTint,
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
                                    .background(nestedBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            TagIcon(
                                iconName = tagIcon,
                                modifier = Modifier.size(18.dp),
                                tint = iconTint,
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
                        color = cardFg,
                    )
                    if (!isUntagged && entries.isNotEmpty()) {
                        Surface(
                            color = nestedBg,
                            contentColor = cardFg,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = entries.size.toString(),
                                style = MaterialTheme.typography.monoMd,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                if (isReordering) {
                    TextButton(
                        onClick = { onAction(DayGroupAction.ExitReorderMode) },
                        shape = CircleShape,
                        colors =
                            ButtonDefaults.textButtonColors(
                                containerColor = nestedBg,
                                contentColor = cardFg,
                            ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.done),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                } else if (config.allowTagMenu && (entries.isNotEmpty() || canReorder)) {
                    val showGroupActions = !isUntagged && entries.isNotEmpty()
                    var showMenu by remember { mutableStateOf(false) }
                    SubHeaderItemMenu(
                        showMenu = showMenu,
                        iconTint = cardFg.copy(alpha = 0.8f),
                        showReorder = canReorder,
                        showGroupActions = showGroupActions,
                        onReorderRequested = { onAction(DayGroupAction.EnterReorderMode(tagGroup.tag)) },
                        onCopyRequested = { onAction(DayGroupAction.CopyTagGroup(tagGroup)) },
                        onDeleteRequested = { onAction(DayGroupAction.DeleteTagGroup(tagGroup)) },
                        onMenuButtonClicked = { showMenu = !showMenu },
                        onMoveToNextDayRequested = { onAction(DayGroupAction.MoveTagGroupToNextDay(tagGroup)) },
                        onMoveToPreviousDayRequested = { onAction(DayGroupAction.MoveTagGroupToPreviousDay(tagGroup)) },
                        onUploadRequested = { onAction(DayGroupAction.UploadTagGroup(tagGroup)) },
                    )
                }
            }

            if (entries.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    entries.forEachIndexed { entryIndex, entry ->
                        val tileShape =
                            when {
                                entries.size == 1 -> RoundedCornerShape(20.dp)
                                entryIndex == 0 ->
                                    RoundedCornerShape(
                                        topStart = 20.dp,
                                        topEnd = 20.dp,
                                        bottomStart = 8.dp,
                                        bottomEnd = 8.dp,
                                    )
                                entryIndex == entries.lastIndex ->
                                    RoundedCornerShape(
                                        topStart = 8.dp,
                                        topEnd = 8.dp,
                                        bottomStart = 20.dp,
                                        bottomEnd = 20.dp,
                                    )
                                else -> RoundedCornerShape(8.dp)
                            }
                        ListItem(
                            item = entry,
                            textColor = cardFg,
                            highlight = highlightEntryId == entry.id,
                            keyboardHighlighted = keyboardHighlightEntryId == entry.id,
                            allowEdits = config.allowEdits,
                            isReordering = isReordering,
                            isFirst = entryIndex == 0,
                            isLast = entryIndex == entries.lastIndex,
                            conflicts = conflicts.filter { it.entryId == entry.id },
                            onCopyRequested = { onAction(DayGroupAction.CopyEntry(entry)) },
                            onEditRequested = { onAction(DayGroupAction.EditEntry(entry)) },
                            onMoveUpRequested = { onAction(DayGroupAction.MoveEntryUp(entry, tagGroup)) },
                            onMoveToTopRequested = { onAction(DayGroupAction.MoveEntryToTop(entry, tagGroup)) },
                            onMoveDownRequested = { onAction(DayGroupAction.MoveEntryDown(entry, tagGroup)) },
                            onMoveToBottomRequested = { onAction(DayGroupAction.MoveEntryToBottom(entry, tagGroup)) },
                            onConflictResolved = { onAction(DayGroupAction.ResolveConflict(entry, it)) },
                            showConflictDiffInline = showConflictDiffInline,
                            onLongClick =
                                if (!isReordering && onEntryLongClick != null) {
                                    { onEntryLongClick(entry) }
                                } else {
                                    null
                                },
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(tileShape)
                                    .background(nestedBg)
                                    .applyIf(keyboardHighlightEntryId == entry.id) {
                                        border(
                                            width = 2.dp,
                                            color = cardFg.copy(alpha = 0.7f),
                                            shape = tileShape,
                                        )
                                    }.onKeyEvent {
                                        if (it.key == Key.E &&
                                            it.type == KeyEventType.KeyUp &&
                                            config.allowEdits &&
                                            !isReordering
                                        ) {
                                            onAction(DayGroupAction.EditEntry(entry))
                                            true
                                        } else {
                                            false
                                        }
                                    },
                        )
                    }
                }
            }

            if (showAddButton) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(nestedBg)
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
                        tint = cardFg,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.add_tag_format, tagGroup.tag),
                        style = MaterialTheme.typography.labelMedium,
                        color = cardFg,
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
                DayStatusBadges(
                    untaggedCount = untaggedCount,
                    conflictCount = conflictCount,
                    failingReconcileCheckCount = failingReconcileCheckCount,
                    onFailingReconcileChecksClick = onFailingReconcileChecksClick,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (allowUpload) {
                CircleIconButton(
                    onClick = onUploadRequested,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (allowReconcile) {
                CircleIconButton(
                    onClick = onReconcileRequested,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Renders status badges for untagged entries, conflicts, and failing reconcile checks for a day.
 */
@Composable
fun DayStatusBadges(
    untaggedCount: Int,
    conflictCount: Int,
    failingReconcileCheckCount: Int,
    onFailingReconcileChecksClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val badgeEnter =
        fadeIn(Motion.stateChange()) +
            scaleIn(initialScale = 0.85f, animationSpec = Motion.stateChange()) +
            expandHorizontally(animationSpec = Motion.stateChange())
    val badgeExit =
        fadeOut(Motion.surfaceExit()) +
            scaleOut(targetScale = 0.85f, animationSpec = Motion.surfaceExit()) +
            shrinkHorizontally(animationSpec = Motion.surfaceExit())

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = untaggedCount > 0,
            enter = badgeEnter,
            exit = badgeExit,
        ) {
            StatusBadge(
                count = untaggedCount,
                icon = Icons.AutoMirrored.Default.LabelOff,
                contentDescription = null,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = conflictCount > 0,
            enter = badgeEnter,
            exit = badgeExit,
        ) {
            StatusBadge(
                count = conflictCount,
                icon = Icons.Default.Error,
                contentDescription = null,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        AnimatedVisibility(
            visible = failingReconcileCheckCount > 0,
            enter = badgeEnter,
            exit = badgeExit,
        ) {
            StatusBadge(
                count = failingReconcileCheckCount,
                icon = Icons.Default.WarningAmber,
                contentDescription =
                    if (failingReconcileCheckCount > 0) {
                        pluralStringResource(
                            Res.plurals.reconcile_checks_unmet_count,
                            failingReconcileCheckCount,
                            failingReconcileCheckCount,
                        )
                    } else {
                        null
                    },
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                onClick = onFailingReconcileChecksClick,
            )
        }
    }
}

@Composable
private fun StatusBadge(
    count: Int,
    icon: ImageVector,
    contentDescription: String?,
    containerColor: Color,
    contentColor: Color,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = CircleShape,
        modifier =
            Modifier
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClick = onClick,
                            )
                    } else {
                        Modifier
                    },
                ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(14.dp),
            )
            AnimatedContent(
                targetState = count,
                transitionSpec = {
                    val direction = if (targetState > initialState) -1 else 1
                    (
                        fadeIn(Motion.stateChange()) +
                            slideInVertically(Motion.stateChange()) { direction * (it / 2) }
                    ) togetherWith (
                        fadeOut(Motion.surfaceExit()) +
                            slideOutVertically(Motion.surfaceExit()) { -direction * (it / 2) }
                    ) using SizeTransform(clip = false)
                },
                label = "statusBadgeCount",
            ) { animatedCount ->
                Text(
                    text = animatedCount.toString(),
                    style = MaterialTheme.typography.monoMd,
                )
            }
        }
    }
}

@Composable
private fun ListItem(
    item: JournalEntry,
    textColor: Color,
    highlight: Boolean,
    keyboardHighlighted: Boolean = false,
    allowEdits: Boolean,
    isReordering: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    conflicts: List<EntryConflict>,
    onCopyRequested: () -> Unit,
    onEditRequested: () -> Unit,
    onMoveUpRequested: () -> Unit,
    onMoveToTopRequested: () -> Unit,
    onMoveDownRequested: () -> Unit,
    onMoveToBottomRequested: () -> Unit,
    onConflictResolved: (EntryConflict?) -> Unit,
    showConflictDiffInline: Boolean,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var showReorderMenu by remember(isReordering) { mutableStateOf(false) }
    var showConflictResolutionDialog by remember { mutableStateOf(false) }
    val highlightColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
    val keyboardHighlightTint = textColor.copy(alpha = 0.08f)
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
                    scaleY = scaleFactor
                }.then(modifier)
                .applyIf(keyboardHighlighted) {
                    background(keyboardHighlightTint)
                }.applyIf(highlight) {
                    background(highlightColor)
                }.combinedClickable(
                    interactionSource = mutableInteractionSource,
                    indication = null,
                    onClick = {
                        isPressed = true
                        when {
                            !allowEdits -> onCopyRequested()
                            isReordering -> showReorderMenu = true
                            else -> onEditRequested()
                        }
                    },
                    onLongClick =
                        onLongClick?.let { callback ->
                            {
                                isPressed = true
                                callback()
                            }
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
                style = MaterialTheme.typography.bodyMedium,
                color = textColor,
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
                    tint = textColor,
                )
            }
        }
        if (isReordering) {
            Box {
                IconButton(
                    onClick = { showReorderMenu = true },
                    modifier =
                        Modifier
                            .size(40.dp)
                            .padding(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(Res.string.menu_content_description),
                        tint = textColor,
                    )
                }
                DropdownMenu(
                    expanded = showReorderMenu,
                    onDismissRequest = { showReorderMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.move_up)) },
                        enabled = !isFirst,
                        onClick = {
                            showReorderMenu = false
                            onMoveUpRequested()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.move_down)) },
                        enabled = !isLast,
                        onClick = {
                            showReorderMenu = false
                            onMoveDownRequested()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.move_to_top)) },
                        enabled = !isFirst,
                        onClick = {
                            showReorderMenu = false
                            onMoveToTopRequested()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.move_to_bottom)) },
                        enabled = !isLast,
                        onClick = {
                            showReorderMenu = false
                            onMoveToBottomRequested()
                        },
                    )
                }
            }
        }
    }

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
private fun SubHeaderItemMenu(
    showMenu: Boolean,
    iconTint: Color,
    showReorder: Boolean,
    showGroupActions: Boolean,
    onReorderRequested: () -> Unit,
    onCopyRequested: () -> Unit,
    onDeleteRequested: () -> Unit,
    onMenuButtonClicked: () -> Unit,
    onMoveToNextDayRequested: () -> Unit,
    onMoveToPreviousDayRequested: () -> Unit,
    onUploadRequested: () -> Unit,
) {
    Box {
        CircleIconButton(
            onClick = onMenuButtonClicked,
            circleSize = 32.dp,
            touchTargetSize = 40.dp,
            containerColor = Color.Transparent,
            contentColor = iconTint,
        ) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(Res.string.menu_content_description),
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = {
                onMenuButtonClicked()
            },
        ) {
            if (showGroupActions) {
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
            if (showReorder) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.reorder)) },
                    onClick = {
                        onMenuButtonClicked()
                        onReorderRequested()
                    },
                )
            }
        }
    }
}
