package com.ramitsuri.notificationjournal.core.ui.journalentry

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ramitsuri.notificationjournal.core.model.DayGroup
import com.ramitsuri.notificationjournal.core.model.EntryConflict
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.model.voice.VoiceNote
import com.ramitsuri.notificationjournal.core.ui.components.CircleIconButton
import com.ramitsuri.notificationjournal.core.ui.components.Date
import com.ramitsuri.notificationjournal.core.ui.components.DayGroupAction
import com.ramitsuri.notificationjournal.core.ui.components.DayStatusBadges
import com.ramitsuri.notificationjournal.core.ui.components.EntryDayHighlight
import com.ramitsuri.notificationjournal.core.ui.components.FailingReconcileChecksDialog
import com.ramitsuri.notificationjournal.core.ui.components.FloatingToolbarPill
import com.ramitsuri.notificationjournal.core.ui.components.JournalEntryDay
import com.ramitsuri.notificationjournal.core.ui.components.JournalEntryDayConfig
import com.ramitsuri.notificationjournal.core.ui.components.JournalEntryToolbarActions
import com.ramitsuri.notificationjournal.core.ui.components.JournalFab
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileBlockerDialog
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileCheckSummaries
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileChecksWarningDialog
import com.ramitsuri.notificationjournal.core.ui.components.dialogConfirmCancelKeys
import com.ramitsuri.notificationjournal.core.ui.components.rememberShortcutsFocusRequester
import com.ramitsuri.notificationjournal.core.ui.theme.Motion
import com.ramitsuri.notificationjournal.core.ui.theme.monoMd
import com.ramitsuri.notificationjournal.core.utils.dayMonthDate
import com.ramitsuri.notificationjournal.core.utils.dayOfMonthText
import com.ramitsuri.notificationjournal.core.utils.dayOfWeek
import com.ramitsuri.notificationjournal.core.utils.hourMinute
import com.ramitsuri.notificationjournal.core.utils.monthShort
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.am
import notificationjournal.core.generated.resources.back
import notificationjournal.core.generated.resources.cancel
import notificationjournal.core.generated.resources.next_day
import notificationjournal.core.generated.resources.no_items
import notificationjournal.core.generated.resources.pm
import notificationjournal.core.generated.resources.previous_day
import notificationjournal.core.generated.resources.reconcile
import notificationjournal.core.generated.resources.reconcile_anyway
import notificationjournal.core.generated.resources.sync_day
import notificationjournal.core.generated.resources.unlock
import notificationjournal.core.generated.resources.unlock_day_message
import notificationjournal.core.generated.resources.unlock_day_title
import notificationjournal.core.generated.resources.view_journal_entry_day
import org.jetbrains.compose.resources.stringResource
import kotlin.math.absoluteValue
import kotlin.time.Clock

/**
 * Screen displaying entries for a journal day in either Queue mode or Browse mode.
 *
 * - In Queue mode ([com.ramitsuri.notificationjournal.core.ui.nav.Route.JournalEntry]): pages through
 *   unreconciled dates using horizontal pager, displays full toolbar actions, supports adding/editing,
 *   empty tags option, and VoiceNotesBanner.
 * - In Browse mode ([com.ramitsuri.notificationjournal.core.ui.nav.Route.ViewJournalEntryDay]): displays
 *   single calendar dates, starts non-empty days locked (tap to copy entry text, editing disabled), uses a
 *   streamlined top bar with Back, `<`, `>`, and Calendar picker, hides empty tags, shows an inline empty-day
 *   state, and shows a confirmation-gated Locked FAB that reveals editing, Reconcile, and Sync day controls
 *   when unlocked.
 */
@Composable
fun JournalEntryScreen(
    state: ViewState,
    dates: List<LocalDate>,
    selectedDate: LocalDate,
    onDateSettled: (LocalDate) -> Unit,
    showBackButton: Boolean,
    showContent: Boolean,
    pagerScrollEnabled: Boolean,
    onEntryScreenAction: (EntryScreenAction) -> Unit,
    onDayGroupAction: (DayGroupAction) -> Unit,
    onAssistantRequested: (() -> Unit)? = null,
    onReviewVoiceNote: ((VoiceNote) -> Unit)? = null,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val clipboardManager: ClipboardManager = LocalClipboardManager.current

    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var snackbarJob by remember { mutableStateOf<Job?>(null) }
    val amString = stringResource(Res.string.am)
    val pmString = stringResource(Res.string.pm)
    val showEntryTime: (JournalEntry) -> Unit = { entry ->
        val message =
            hourMinute(
                toFormat = entry.entryTime,
                amString = amString,
                pmString = pmString,
            )
        snackbarJob?.cancel()
        snackbarJob =
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                withTimeoutOrNull(3_000L) {
                    snackbarHostState.showSnackbar(
                        message = message,
                        duration = SnackbarDuration.Indefinite,
                    )
                }
                snackbarHostState.currentSnackbarData?.dismiss()
            }
    }
    val minDate = remember { LocalDate(1970, 1, 1) }
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val dayPages =
        remember(dates, state.isBrowseMode, today) {
            if (state.isBrowseMode) {
                BrowseDayPages(minDate = minDate, today = today)
            } else {
                dates.toDayPages()
            }
        }
    val pagerState = rememberDayPagerState(dayPages, selectedDate, onDateSettled)

    // The view needs to be focussed for it to receive keyboard events. Request again when the day
    // changes (the page content is swapped, and in list-detail the list pane had focus) or when
    // entries change (a focused entry may have been removed, which leaves nothing focused).
    val entryIds =
        remember(state.dayGroup) {
            state.dayGroup?.tagGroups?.flatMap { tagGroup ->
                tagGroup.entries.map { it.id }
            }
        }
    val focusRequester = rememberShortcutsFocusRequester(selectedDate, entryIds)
    val visibleEntryIds = entryIds.orEmpty()
    var keyboardHighlightEntryId by remember(selectedDate) { mutableStateOf<String?>(null) }
    LaunchedEffect(visibleEntryIds) {
        if (keyboardHighlightEntryId != null && keyboardHighlightEntryId !in visibleEntryIds) {
            keyboardHighlightEntryId = null
        }
    }

    LaunchedEffect(state.contentForCopy) {
        if (state.contentForCopy.isNotEmpty()) {
            clipboardManager.setText(AnnotatedString(state.contentForCopy))
            onEntryScreenAction(EntryScreenAction.Copy)
        }
    }

    if (state.showUnlockConfirmDialog) {
        UnlockConfirmDialog(
            onConfirm = { onEntryScreenAction(EntryScreenAction.ConfirmUnlock) },
            onDismiss = { onEntryScreenAction(EntryScreenAction.CancelUnlock) },
        )
    }

    when (val reconcileDialog = state.reconcileDialogState) {
        is ReconcileDialogState.HardBlocker -> {
            ReconcileBlockerDialog(
                untaggedCount = reconcileDialog.untaggedCount,
                conflictCount = reconcileDialog.conflictCount,
                onDismiss = { onEntryScreenAction(EntryScreenAction.DismissReconcileDialog) },
            )
        }

        is ReconcileDialogState.FailedChecks -> {
            ReconcileChecksWarningDialog(
                confirmButtonText = stringResource(Res.string.reconcile_anyway),
                onConfirm = { onEntryScreenAction(EntryScreenAction.ConfirmReconcileAnyway) },
                onDismiss = { onEntryScreenAction(EntryScreenAction.DismissReconcileDialog) },
            ) {
                ReconcileCheckSummaries(summaries = reconcileDialog.failedCheckSummaries)
            }
        }

        null -> Unit
    }

    if (state.showFailingReconcileChecksDialog && state.failingReconcileChecks.isNotEmpty()) {
        FailingReconcileChecksDialog(
            failingChecks = state.failingReconcileChecks,
            onDismiss = {
                onEntryScreenAction(EntryScreenAction.DismissFailingReconcileChecksDialog)
            },
        )
    }

    fun findHighlightedEntry(): JournalEntry? =
        keyboardHighlightEntryId?.let { id ->
            state.dayGroup
                ?.tagGroups
                ?.asSequence()
                ?.flatMap { group -> group.entries.asSequence() }
                ?.firstOrNull { candidate -> candidate.id == id }
        }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent {
                    when {
                        it.key == Key.DirectionDown && it.type == KeyEventType.KeyDown -> {
                            if (visibleEntryIds.isEmpty()) {
                                false
                            } else if (it.isMetaPressed) {
                                keyboardHighlightEntryId = visibleEntryIds.last()
                                true
                            } else {
                                val currentIndex = visibleEntryIds.indexOf(keyboardHighlightEntryId)
                                val nextIndex =
                                    if (currentIndex == -1) {
                                        0
                                    } else {
                                        (currentIndex + 1).coerceAtMost(visibleEntryIds.lastIndex)
                                    }
                                keyboardHighlightEntryId = visibleEntryIds[nextIndex]
                                true
                            }
                        }

                        it.key == Key.DirectionUp && it.type == KeyEventType.KeyDown -> {
                            if (visibleEntryIds.isEmpty()) {
                                false
                            } else if (it.isMetaPressed) {
                                keyboardHighlightEntryId = visibleEntryIds.first()
                                true
                            } else {
                                val currentIndex = visibleEntryIds.indexOf(keyboardHighlightEntryId)
                                val prevIndex =
                                    if (currentIndex == -1) {
                                        visibleEntryIds.lastIndex
                                    } else {
                                        (currentIndex - 1).coerceAtLeast(0)
                                    }
                                keyboardHighlightEntryId = visibleEntryIds[prevIndex]
                                true
                            }
                        }

                        it.key == Key.E &&
                            !it.isMetaPressed &&
                            !it.isCtrlPressed &&
                            !it.isAltPressed &&
                            it.type == KeyEventType.KeyUp &&
                            !state.isLocked &&
                            state.reorderingTag == null -> {
                            val entry = findHighlightedEntry()
                            if (entry != null) {
                                onDayGroupAction(DayGroupAction.EditEntry(entry))
                                true
                            } else {
                                false
                            }
                        }

                        it.key == Key.I &&
                            !it.isMetaPressed &&
                            !it.isCtrlPressed &&
                            !it.isAltPressed &&
                            it.type == KeyEventType.KeyUp &&
                            state.reorderingTag == null -> {
                            val entry = findHighlightedEntry()
                            if (entry != null) {
                                showEntryTime(entry)
                                true
                            } else {
                                false
                            }
                        }

                        (it.key == Key.J || it.key == Key.DirectionLeft) && it.type == KeyEventType.KeyDown -> {
                            coroutineScope.launch { pagerState.animateScrollBy(pages = -1, dayPages = dayPages) }
                            true
                        }

                        (it.key == Key.K || it.key == Key.DirectionRight) && it.type == KeyEventType.KeyDown -> {
                            coroutineScope.launch { pagerState.animateScrollBy(pages = 1, dayPages = dayPages) }
                            true
                        }

                        state.isLocked -> false

                        it.isMetaPressed &&
                            it.key == Key.N &&
                            it.isShiftPressed &&
                            it.type == KeyEventType.KeyUp -> {
                            if (state.dayGroup == null) {
                                false
                            } else {
                                onEntryScreenAction(EntryScreenAction.AddWithDate(state.dayGroup.date))
                                true
                            }
                        }

                        it.isMetaPressed &&
                            it.key == Key.N &&
                            !it.isShiftPressed &&
                            it.type == KeyEventType.KeyUp -> {
                            onEntryScreenAction(EntryScreenAction.AddWithDate(null))
                            true
                        }

                        it.isMetaPressed &&
                            it.key == Key.Comma &&
                            it.type == KeyEventType.KeyUp -> {
                            onEntryScreenAction(EntryScreenAction.NavToSettings)
                            true
                        }

                        !state.isBrowseMode && it.key == Key.S && it.type == KeyEventType.KeyDown -> {
                            onEntryScreenAction(EntryScreenAction.Sync)
                            true
                        }

                        it.isMetaPressed &&
                            it.isShiftPressed &&
                            !it.isCtrlPressed &&
                            !it.isAltPressed &&
                            it.key == Key.R &&
                            it.type == KeyEventType.KeyUp -> {
                            onDayGroupAction(DayGroupAction.ReconcileDayGroup)
                            true
                        }

                        else -> false
                    }
                },
        floatingActionButton = {
            if (state.isBrowseMode) {
                if (state.isLocked) {
                    JournalFab(
                        modifier = Modifier.padding(bottom = 32.dp),
                        isLocked = true,
                        onClick = { onEntryScreenAction(EntryScreenAction.RequestUnlock) },
                    )
                } else {
                    val displayDate =
                        dayPages.getOrNull(pagerState.currentPage)?.date ?: selectedDate
                    JournalFab(
                        modifier = Modifier.padding(bottom = 32.dp),
                        onClick = { onEntryScreenAction(EntryScreenAction.AddWithDate(displayDate)) },
                        onAssistantClick = onAssistantRequested,
                    )
                }
            } else {
                JournalFab(
                    modifier = Modifier.padding(bottom = 32.dp),
                    onClick = { onEntryScreenAction(EntryScreenAction.AddWithDate()) },
                    onAssistantClick = onAssistantRequested,
                )
            }
        },
    ) { paddingValues ->
        Column(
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val scrollBehavior =
                TopAppBarDefaults.pinnedScrollBehavior(
                    rememberTopAppBarState(),
                )
            val displayDate =
                dayPages.getOrNull(pagerState.currentPage)?.date ?: selectedDate
            val activeDayGroup = displayDate.let { date -> state.dayGroup?.takeIf { it.date == date } }
            val showDayActions = activeDayGroup != null && activeDayGroup.tagGroups.any { it.entries.isNotEmpty() }
            val totalEntriesCount = activeDayGroup?.tagGroups?.sumOf { it.entries.size }

            Toolbar(
                showBackButton = showBackButton,
                displayDate = displayDate,
                minDate = minDate,
                today = today,
                totalEntriesCount = totalEntriesCount,
                untaggedCount = activeDayGroup?.untaggedCount ?: 0,
                conflictCount = if (activeDayGroup != null) state.dayGroupConflictCount else 0,
                failingReconcileCheckCount = if (activeDayGroup != null) state.failingReconcileChecks.size else 0,
                isConnected = state.isConnected,
                notUploadedCount = state.notUploadedCount,
                showDayActions = showDayActions,
                isBrowseMode = state.isBrowseMode,
                isLocked = state.isLocked,
                onPreviousDayClicked = {
                    coroutineScope.launch { pagerState.animateScrollBy(pages = -1, dayPages = dayPages) }
                },
                onNextDayClicked = {
                    coroutineScope.launch { pagerState.animateScrollBy(pages = 1, dayPages = dayPages) }
                },
                onFailingReconcileChecksClick = {
                    onEntryScreenAction(EntryScreenAction.ShowFailingReconcileChecksDialog)
                },
                onReconcileClicked = { onDayGroupAction(DayGroupAction.ReconcileDayGroup) },
                onSyncDayClicked = { onDayGroupAction(DayGroupAction.UploadDayGroup) },
                onViewByDate = { showDatePicker = true },
                onBackClick = { onEntryScreenAction(EntryScreenAction.NavBack) },
                onSyncClicked = { onEntryScreenAction(EntryScreenAction.Sync) },
                onSettingsClicked = { onEntryScreenAction(EntryScreenAction.NavToSettings) },
                onSearchClicked = { onEntryScreenAction(EntryScreenAction.NavToSearch) },
                onResetReceiveHelper = { onEntryScreenAction(EntryScreenAction.ResetReceiveHelper) },
            )

            if (showDatePicker) {
                Date(
                    selectedDate = selectedDate,
                    allowedSelections = minDate..today,
                    onDismiss = { showDatePicker = false },
                    onResetDate = { },
                    onResetDateToToday = null,
                    onDateSelected = { pickedDate ->
                        showDatePicker = false
                        if (state.isBrowseMode) {
                            onDateSettled(pickedDate)
                        } else {
                            onEntryScreenAction(EntryScreenAction.NavToViewJournalEntryDay(pickedDate))
                        }
                    },
                )
            }

            if (!state.isBrowseMode) {
                VoiceNotesBanner(
                    state = state,
                    onReviewVoiceNote = onReviewVoiceNote,
                )
            }

            if (dayPages.isEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(start = 16.dp, end = 16.dp, bottom = 64.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularWavyProgressIndicator()
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    key = { page -> dayPages.getOrNull(page)?.key ?: page },
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = pagerScrollEnabled,
                ) { page ->
                    val date = dayPages[page].date
                    // Only the selected date's data is loaded. Other pages (the ones peeking in while
                    // swiping, or the new page until its data is loaded) show the date instead.
                    val dayGroup = state.dayGroup?.takeIf { it.date == date }
                    // Only crossfade between placeholder and content, not on every data update
                    updateTransition(targetState = dayGroup).Crossfade(
                        contentKey = { it == null },
                        modifier = Modifier.fillMaxSize(),
                    ) { loadedDayGroup ->
                        when {
                            loadedDayGroup == null -> {
                                DatePlaceholder(date = date)
                            }

                            loadedDayGroup.tagGroups.isEmpty() -> {
                                Column(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .navigationBarsPadding()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 64.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = stringResource(Res.string.no_items),
                                        style = MaterialTheme.typography.displaySmall,
                                    )
                                }
                            }

                            else -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    List(
                                        dayGroup = loadedDayGroup,
                                        conflictCount = state.dayGroupConflictCount,
                                        conflicts = state.entryConflicts,
                                        tags = state.tags,
                                        showEmptyTags = state.showEmptyTags,
                                        showConflictDiffInline = state.showConflictDiffInline,
                                        isLocked = state.isLocked,
                                        highlight = state.highlight,
                                        keyboardHighlightEntryId = keyboardHighlightEntryId,
                                        reorderingTag = state.reorderingTag,
                                        failingReconcileCheckCount = state.failingReconcileChecks.size,
                                        onFailingReconcileChecksClick = {
                                            onEntryScreenAction(EntryScreenAction.ShowFailingReconcileChecksDialog)
                                        },
                                        scrollConnection = scrollBehavior.nestedScrollConnection,
                                        showContent = showContent,
                                        onAction = onDayGroupAction,
                                        onEntryLongClick = showEntryTime,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A page in the day pager. To allow wrapping around, when there are at least 2 dates, the pages are
 * `[last*, first, ..., last, first*]` where `*` marks a copy. Settling on a copy jumps to the real
 * page of the same date, which has neighbors on both sides.
 */
private data class DayPage(
    val date: LocalDate,
    val isCopy: Boolean,
) {
    // Strings so that they can be saved by the pager
    val key: String = if (isCopy) "copy-$date" else "day-$date"
}

private fun List<LocalDate>.toDayPages(): List<DayPage> {
    val pages = map { DayPage(date = it, isCopy = false) }
    if (size < 2) {
        return pages
    }
    return listOf(DayPage(date = last(), isCopy = true)) + pages + DayPage(date = first(), isCopy = true)
}

private class BrowseDayPages(
    private val minDate: LocalDate,
    private val today: LocalDate,
) : AbstractList<DayPage>() {
    private val minEpoch = minDate.toEpochDays()
    override val size: Int = (today.toEpochDays() - minEpoch + 1).toInt().coerceAtLeast(1)

    override fun get(index: Int): DayPage = DayPage(date = LocalDate.fromEpochDays(minEpoch + index), isCopy = false)

    fun indexOfDate(date: LocalDate): Int = (date.toEpochDays() - minEpoch).toInt().takeIf { it in 0 until size } ?: -1

    override fun equals(other: Any?): Boolean =
        other is BrowseDayPages && minDate == other.minDate && today == other.today

    override fun hashCode(): Int = 31 * minDate.hashCode() + today.hashCode()
}

private fun List<DayPage>.indexOfRealPage(date: LocalDate): Int =
    if (this is BrowseDayPages) {
        indexOfDate(date)
    } else {
        indexOfFirst { !it.isCopy && it.date == date }
    }

private fun List<DayPage>.findByKey(key: Any?): DayPage? {
    if (this is BrowseDayPages && key is String && key.startsWith("day-")) {
        val date = runCatching { LocalDate.parse(key.removePrefix("day-")) }.getOrNull() ?: return null
        val index = indexOfDate(date)
        return if (index != -1) get(index) else null
    }
    return firstOrNull { it.key == key }
}

/**
 * Keeps the pager and [selectedDate] in sync in both directions:
 * - When the user settles on a page, [onDateSettled] is called with that page's date. If that page is
 *   a copy, first jumps to the real page for that date.
 * - When [selectedDate] changes from elsewhere (list pane, reconcile, deep link), the pager scrolls to it.
 */
@Composable
private fun rememberDayPagerState(
    dayPages: List<DayPage>,
    selectedDate: LocalDate,
    onDateSettled: (LocalDate) -> Unit,
): PagerState {
    val currentDayPages by rememberUpdatedState(dayPages)
    val currentOnDateSettled by rememberUpdatedState(onDateSettled)
    val pagerState =
        rememberPagerState(
            initialPage = dayPages.indexOfRealPage(selectedDate).coerceAtLeast(0),
        ) { currentDayPages.size }

    LaunchedEffect(pagerState) {
        snapshotFlow {
            // Read the key from the measured pages rather than indexing into pages, so that the
            // page always matches what's on screen even while dates are changing.
            val settledPage = pagerState.settledPage
            val key =
                pagerState.layoutInfo.visiblePagesInfo
                    .firstOrNull { it.index == settledPage }
                    ?.key
            currentDayPages.findByKey(key)
        }.filterNotNull()
            .distinctUntilChanged()
            .collect { page ->
                if (page.isCopy) {
                    // Invisible jump as both pages show the same date. Settling on the real page
                    // will emit again and report the date.
                    val realPage = currentDayPages.indexOfRealPage(page.date)
                    if (realPage != -1) {
                        pagerState.scrollToPage(realPage)
                    }
                } else {
                    currentOnDateSettled(page.date)
                }
            }
    }

    LaunchedEffect(selectedDate, dayPages) {
        val targetPage = dayPages.indexOfRealPage(selectedDate)
        if (targetPage == -1 || pagerState.isScrollInProgress) {
            // Scroll in progress means the user (or keyboard) is moving the pager; it will report
            // back once it settles.
            return@LaunchedEffect
        }
        if (dayPages.getOrNull(pagerState.currentPage)?.date == selectedDate) {
            // Already showing it (possibly on a copy, which jumps to the real page on its own)
            return@LaunchedEffect
        }
        if ((targetPage - pagerState.currentPage).absoluteValue > 1) {
            pagerState.scrollToPage(targetPage)
        } else {
            pagerState.animateScrollToPage(targetPage)
        }
    }
    return pagerState
}

/**
 * Moves [pages] away from where the pager is headed (not where it currently is), so that repeated key
 * presses while an animation is running keep moving forward instead of restarting from the same page.
 */
private suspend fun PagerState.animateScrollBy(
    pages: Int,
    dayPages: List<DayPage>,
) {
    var from = targetPage
    val fromPage = dayPages.getOrNull(from)
    if (fromPage?.isCopy == true) {
        // Headed to a copy, jump to its real page first so that we don't run into the end
        val realPage = dayPages.indexOfRealPage(fromPage.date)
        if (realPage != -1) {
            scrollToPage(realPage)
            from = realPage
        }
    }
    val target = (from + pages).coerceIn(0, (dayPages.size - 1).coerceAtLeast(0))
    if (target != from) {
        animateScrollToPage(target, animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing))
    }
}

@Composable
private fun DatePlaceholder(
    date: LocalDate,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 64.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = dayMonthDate(toFormat = date),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun UnlockConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dialogConfirmCancelKeys(onDismiss = onDismiss, onConfirm = onConfirm),
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(text = stringResource(Res.string.unlock_day_title))
        },
        text = {
            Text(text = stringResource(Res.string.unlock_day_message))
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
            ) {
                Text(text = stringResource(Res.string.unlock))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
            ) {
                Text(text = stringResource(Res.string.cancel))
            }
        },
    )
}

@Composable
private fun Toolbar(
    showBackButton: Boolean,
    displayDate: LocalDate?,
    minDate: LocalDate = LocalDate(1970, 1, 1),
    today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    totalEntriesCount: Int? = null,
    untaggedCount: Int,
    conflictCount: Int,
    failingReconcileCheckCount: Int,
    isConnected: Boolean,
    notUploadedCount: Int,
    showDayActions: Boolean,
    isBrowseMode: Boolean = false,
    isLocked: Boolean = false,
    onPreviousDayClicked: (() -> Unit)? = null,
    onNextDayClicked: (() -> Unit)? = null,
    onFailingReconcileChecksClick: () -> Unit,
    onReconcileClicked: () -> Unit,
    onSyncDayClicked: () -> Unit,
    onViewByDate: () -> Unit,
    onBackClick: () -> Unit,
    onSyncClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onSearchClicked: () -> Unit,
    onResetReceiveHelper: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            if (displayDate != null) {
                val headerInteractionSource = remember { MutableInteractionSource() }
                val dateClickModifier =
                    if (showBackButton) {
                        Modifier.clickable(
                            interactionSource = headerInteractionSource,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = stringResource(Res.string.back),
                            onClick = onBackClick,
                        )
                    } else {
                        Modifier
                    }
                Row(
                    modifier =
                        Modifier
                            .weight(1f)
                            .then(dateClickModifier)
                            .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .defaultMinSize(minWidth = 52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .animateContentSize(animationSpec = Motion.surfaceEnter())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = displayDate,
                            transitionSpec = {
                                val direction = if (targetState > initialState) 1 else -1
                                (
                                    fadeIn(Motion.surfaceEnter()) +
                                        slideInVertically(Motion.surfaceEnter()) { direction * (it / 3) }
                                ) togetherWith (
                                    fadeOut(Motion.surfaceExit()) +
                                        slideOutVertically(Motion.surfaceExit()) { -direction * (it / 3) }
                                ) using SizeTransform(clip = false)
                            },
                            label = "headerDateBadge",
                        ) { animatedDate ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = monthShort(toFormat = animatedDate).uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                )
                                Text(
                                    text = dayOfMonthText(toFormat = animatedDate),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                if (animatedDate.year != today.year) {
                                    Text(
                                        text = animatedDate.year.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AnimatedContent(
                                targetState = displayDate,
                                transitionSpec = {
                                    val direction = if (targetState > initialState) 1 else -1
                                    (
                                        fadeIn(Motion.surfaceEnter()) +
                                            slideInVertically(Motion.surfaceEnter()) { direction * (it / 3) }
                                    ) togetherWith (
                                        fadeOut(Motion.surfaceExit()) +
                                            slideOutVertically(Motion.surfaceExit()) { -direction * (it / 3) }
                                    ) using SizeTransform(clip = false)
                                },
                                label = "headerWeekday",
                            ) { animatedDate ->
                                Text(
                                    text = dayOfWeek(toFormat = animatedDate),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            AnimatedVisibility(
                                visible = totalEntriesCount != null,
                                enter =
                                    fadeIn(Motion.stateChange()) +
                                        scaleIn(initialScale = 0.85f, animationSpec = Motion.stateChange()),
                                exit =
                                    fadeOut(Motion.surfaceExit()) +
                                        scaleOut(targetScale = 0.85f, animationSpec = Motion.surfaceExit()),
                            ) {
                                val displayedCount = remember { mutableStateOf(0) }
                                if (totalEntriesCount != null) {
                                    displayedCount.value = totalEntriesCount
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    shape = CircleShape,
                                ) {
                                    AnimatedContent(
                                        targetState = displayedCount.value,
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
                                        label = "headerTotalCount",
                                    ) { animatedTotal ->
                                        Text(
                                            text = animatedTotal.toString(),
                                            style = MaterialTheme.typography.monoMd,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible =
                                !isLocked &&
                                    (untaggedCount > 0 || conflictCount > 0 || failingReconcileCheckCount > 0),
                            enter =
                                expandVertically(animationSpec = Motion.surfaceEnter()) +
                                    fadeIn(animationSpec = Motion.surfaceEnter()),
                            exit =
                                shrinkVertically(animationSpec = Motion.surfaceExit()) +
                                    fadeOut(animationSpec = Motion.surfaceExit()),
                        ) {
                            DayStatusBadges(
                                untaggedCount = untaggedCount,
                                conflictCount = conflictCount,
                                failingReconcileCheckCount = failingReconcileCheckCount,
                                onFailingReconcileChecksClick = onFailingReconcileChecksClick,
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            if (isBrowseMode) {
                FloatingToolbarPill {
                    val isPreviousEnabled = displayDate != null && displayDate > minDate
                    val isNextEnabled = displayDate != null && displayDate < today

                    if (!isLocked && showDayActions) {
                        BrowseToolbarButton(
                            icon = Icons.Filled.Check,
                            contentDescription = stringResource(Res.string.reconcile),
                            onClick = onReconcileClicked,
                        )
                        BrowseToolbarButton(
                            icon = Icons.Filled.Sync,
                            contentDescription = stringResource(Res.string.sync_day),
                            onClick = onSyncDayClicked,
                        )
                    }

                    BrowseToolbarButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(Res.string.previous_day),
                        enabled = isPreviousEnabled,
                        onClick = { onPreviousDayClicked?.invoke() },
                    )
                    BrowseToolbarButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(Res.string.next_day),
                        enabled = isNextEnabled,
                        onClick = { onNextDayClicked?.invoke() },
                    )
                    BrowseToolbarButton(
                        icon = Icons.Outlined.CalendarToday,
                        contentDescription = stringResource(Res.string.view_journal_entry_day),
                        onClick = onViewByDate,
                    )
                }
            } else {
                JournalEntryToolbarActions(
                    isConnected = isConnected,
                    notUploadedCount = notUploadedCount,
                    showDayActions = showDayActions,
                    onReconcileClicked = onReconcileClicked,
                    onSyncClicked = onSyncClicked,
                    onResetReceiveHelper = onResetReceiveHelper,
                    onViewByDate = onViewByDate,
                    onSearchClicked = onSearchClicked,
                    onSyncDayClicked = onSyncDayClicked,
                    onSettingsClicked = onSettingsClicked,
                )
            }
        }
    }
}

@Composable
private fun BrowseToolbarButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    CircleIconButton(
        onClick = onClick,
        enabled = enabled,
        circleSize = 32.dp,
        touchTargetSize = 34.dp,
        containerColor = Color.Transparent,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun List(
    dayGroup: DayGroup,
    conflictCount: Int,
    conflicts: List<EntryConflict>,
    tags: List<Tag>,
    showEmptyTags: Boolean,
    showConflictDiffInline: Boolean,
    isLocked: Boolean,
    highlight: EntryDayHighlight?,
    keyboardHighlightEntryId: String? = null,
    reorderingTag: String?,
    failingReconcileCheckCount: Int,
    onFailingReconcileChecksClick: () -> Unit,
    modifier: Modifier = Modifier,
    scrollConnection: NestedScrollConnection,
    showContent: Boolean,
    onAction: (DayGroupAction) -> Unit,
    onEntryLongClick: (JournalEntry) -> Unit,
) {
    JournalEntryDay(
        dayGroup = dayGroup,
        tags = tags,
        conflictCount = conflictCount,
        conflicts = conflicts,
        scrollConnection = scrollConnection,
        showEmptyTags = showEmptyTags,
        showConflictDiffInline = showConflictDiffInline,
        onAction = onAction,
        reorderingTag = reorderingTag,
        config =
            if (isLocked) {
                JournalEntryDayConfig.allDisabled.copy(showHeader = false)
            } else {
                JournalEntryDayConfig.allEnabled.copy(
                    allowReconcile = false,
                    allowUpload = false,
                    showHeader = false,
                )
            },
        showContent = showContent,
        entryDayHighlight = highlight,
        keyboardHighlightEntryId = keyboardHighlightEntryId,
        failingReconcileCheckCount = failingReconcileCheckCount,
        onFailingReconcileChecksClick = onFailingReconcileChecksClick,
        onEntryLongClick = onEntryLongClick,
        modifier = modifier,
    )
}

@Composable
private fun VoiceNotesBanner(
    state: ViewState,
    onReviewVoiceNote: ((VoiceNote) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val pendingCount = state.pendingVoiceNotesCount
    val failedNotes = state.failedVoiceNotes

    if (pendingCount > 0) {
        Card(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Transcribing $pendingCount voice note(s) in background...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }

    if (failedNotes.isNotEmpty()) {
        Card(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable(enabled = onReviewVoiceNote != null) {
                        onReviewVoiceNote?.invoke(failedNotes.first())
                    },
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${failedNotes.size} voice note(s) failed to transcribe",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Text(
                        text = "Tap to listen and manually enter",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}
