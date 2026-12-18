package com.ramitsuri.notificationjournal.core.ui.journalentry

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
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
import com.ramitsuri.notificationjournal.core.ui.components.JournalEntryDay
import com.ramitsuri.notificationjournal.core.ui.components.JournalEntryDayConfig
import com.ramitsuri.notificationjournal.core.ui.components.JournalEntryToolbarActions
import com.ramitsuri.notificationjournal.core.ui.components.JournalFab
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileBlockerDialog
import com.ramitsuri.notificationjournal.core.ui.components.ReconcileChecksWarningDialog
import com.ramitsuri.notificationjournal.core.ui.components.rememberShortcutsFocusRequester
import com.ramitsuri.notificationjournal.core.utils.dayMonthDate
import com.ramitsuri.notificationjournal.core.utils.daySubheader
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.alert
import notificationjournal.core.generated.resources.back
import notificationjournal.core.generated.resources.cancel
import notificationjournal.core.generated.resources.delete_warning_message
import notificationjournal.core.generated.resources.next_day
import notificationjournal.core.generated.resources.no_items
import notificationjournal.core.generated.resources.ok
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
import kotlin.math.roundToInt
import kotlin.time.Clock

/**
 * Screen displaying entries for a journal day in either Queue mode or Browse mode.
 *
 * - In Queue mode ([com.ramitsuri.notificationjournal.core.ui.nav.Route.JournalEntry]): pages through
 *   unreconciled dates using horizontal pager, displays full toolbar actions, supports adding/editing,
 *   empty tags option, and VoiceNotesBanner.
 * - In Browse mode ([com.ramitsuri.notificationjournal.core.ui.nav.Route.ViewJournalEntryDay]): displays
 *   single calendar dates, starts non-empty days locked (tap to copy entry text, editing disabled), uses a
 *   streamlined top bar with Back + Date + Calendar picker, hides empty tags, and shows Locked FAB.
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
    var journalEntryForDelete: JournalEntry? by rememberSaveable { mutableStateOf(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    val clipboardManager: ClipboardManager = LocalClipboardManager.current

    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val minDate = remember { LocalDate(1970, 1, 1) }
    val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
    val dayPages =
        remember(dates, state.isBrowseMode, today) {
            if (state.isBrowseMode) {
                val minEpoch = minDate.toEpochDays()
                val todayEpoch = today.toEpochDays()
                (minEpoch..todayEpoch).map { DayPage(date = LocalDate.fromEpochDays(it), isCopy = false) }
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

    LaunchedEffect(state.contentForCopy) {
        if (state.contentForCopy.isNotEmpty()) {
            clipboardManager.setText(AnnotatedString(state.contentForCopy))
            onEntryScreenAction(EntryScreenAction.Copy)
        }
    }

    if (journalEntryForDelete != null) {
        DeleteDialog(
            journalEntryForDelete = journalEntryForDelete,
            onDismiss = { journalEntryForDelete = null },
            onDayGroupAction = onDayGroupAction,
        )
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
                reconcileDialog.failedCheckSummaries.forEach { summary ->
                    Text(text = "• $summary")
                }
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

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent {
                    if (state.isLocked) {
                        if (it.key == Key.DirectionDown && it.type == KeyEventType.KeyDown) {
                            focusManager.moveFocus(FocusDirection.Down)
                        } else if (it.key == Key.DirectionUp && it.type == KeyEventType.KeyDown) {
                            focusManager.moveFocus(FocusDirection.Up)
                        } else if ((it.key == Key.J || it.key == Key.DirectionLeft) &&
                            it.type == KeyEventType.KeyDown
                        ) {
                            coroutineScope.launch { pagerState.animateScrollBy(pages = -1, dayPages = dayPages) }
                            true
                        } else if ((it.key == Key.K || it.key == Key.DirectionRight) &&
                            it.type == KeyEventType.KeyDown
                        ) {
                            coroutineScope.launch { pagerState.animateScrollBy(pages = 1, dayPages = dayPages) }
                            true
                        } else {
                            false
                        }
                    } else if (
                        it.isMetaPressed &&
                        it.key == Key.N &&
                        it.isShiftPressed &&
                        it.type == KeyEventType.KeyUp
                    ) {
                        onEntryScreenAction(EntryScreenAction.AddWithDate(null))
                        true
                    } else if (
                        it.isMetaPressed &&
                        it.key == Key.N &&
                        !it.isShiftPressed &&
                        it.type == KeyEventType.KeyUp
                    ) {
                        if (state.dayGroup == null) {
                            false
                        } else {
                            onEntryScreenAction(EntryScreenAction.AddWithDate(state.dayGroup.date))
                            true
                        }
                    } else if (
                        it.isMetaPressed &&
                        it.key == Key.Comma &&
                        it.type == KeyEventType.KeyUp
                    ) {
                        onEntryScreenAction(EntryScreenAction.NavToSettings)
                        true
                    } else if (it.key == Key.DirectionDown &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        focusManager.moveFocus(FocusDirection.Down)
                    } else if (it.key == Key.DirectionUp &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        focusManager.moveFocus(FocusDirection.Up)
                    } else if ((it.key == Key.J || it.key == Key.DirectionLeft) &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        coroutineScope.launch { pagerState.animateScrollBy(pages = -1, dayPages = dayPages) }
                        true
                    } else if ((it.key == Key.K || it.key == Key.DirectionRight) &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        coroutineScope.launch { pagerState.animateScrollBy(pages = 1, dayPages = dayPages) }
                        true
                    } else if (it.key == Key.S &&
                        it.type == KeyEventType.KeyDown
                    ) {
                        onEntryScreenAction(EntryScreenAction.Sync)
                        true
                    } else if (
                        it.isMetaPressed &&
                        it.isShiftPressed &&
                        !it.isCtrlPressed &&
                        !it.isAltPressed &&
                        it.key == Key.R &&
                        it.type == KeyEventType.KeyUp
                    ) {
                        onDayGroupAction(DayGroupAction.ReconcileDayGroup)
                        true
                    } else {
                        false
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
                TopAppBarDefaults.enterAlwaysScrollBehavior(
                    rememberTopAppBarState(),
                )
            val displayDate =
                dayPages.getOrNull(pagerState.currentPage)?.date ?: selectedDate
            val activeDayGroup = displayDate.let { date -> state.dayGroup?.takeIf { it.date == date } }
            val showDayActions = activeDayGroup != null && activeDayGroup.tagGroups.any { it.entries.isNotEmpty() }

            LaunchedEffect(displayDate, showDayActions) {
                val start = scrollBehavior.state.heightOffset
                if (start != 0f) {
                    animate(initialValue = start, targetValue = 0f) { value, _ ->
                        scrollBehavior.state.heightOffset = value
                    }
                }
            }

            Toolbar(
                scrollBehavior = scrollBehavior,
                showBackButton = showBackButton,
                displayDate = displayDate,
                minDate = minDate,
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

            if (dates.isEmpty()) {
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
                                        allowNotify = state.allowNotify,
                                        isLocked = state.isLocked,
                                        highlight = state.highlight,
                                        failingReconcileCheckCount = state.failingReconcileChecks.size,
                                        onFailingReconcileChecksClick = {
                                            onEntryScreenAction(EntryScreenAction.ShowFailingReconcileChecksDialog)
                                        },
                                        scrollConnection = scrollBehavior.nestedScrollConnection,
                                        showContent = showContent,
                                        onAction = { action ->
                                            when (action) {
                                                is DayGroupAction.DeleteEntry -> {
                                                    journalEntryForDelete = action.entry
                                                }

                                                else -> onDayGroupAction(action)
                                            }
                                        },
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

private fun List<DayPage>.indexOfRealPage(date: LocalDate): Int = indexOfFirst { !it.isCopy && it.date == date }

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
            currentDayPages.firstOrNull { it.key == key }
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
private fun DeleteDialog(
    journalEntryForDelete: JournalEntry?,
    onDismiss: () -> Unit,
    onDayGroupAction: (DayGroupAction) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(text = stringResource(Res.string.alert))
        },
        text = {
            Text(stringResource(Res.string.delete_warning_message))
        },
        confirmButton = {
            Button(
                onClick = {
                    journalEntryForDelete?.let { forDeletion ->
                        onDayGroupAction(DayGroupAction.DeleteEntry(forDeletion))
                    }
                    onDismiss()
                },
                shape = CircleShape,
            ) {
                Text(stringResource(Res.string.ok))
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

@Composable
private fun UnlockConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
    scrollBehavior: TopAppBarScrollBehavior? = null,
    showBackButton: Boolean,
    displayDate: LocalDate?,
    minDate: LocalDate = LocalDate(1970, 1, 1),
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
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            scrollBehavior = scrollBehavior,
            colors =
                TopAppBarDefaults
                    .topAppBarColors()
                    .copy(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.background,
                    ),
            title = {
                if (displayDate != null) {
                    val dateSubheader = daySubheader(toFormat = displayDate)
                    Column {
                        Text(
                            text = dateSubheader.primary,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = dateSubheader.secondary,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                if (showBackButton) {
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
                }
            },
            actions = {
                if (isBrowseMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
                        val isPreviousEnabled = displayDate != null && displayDate > minDate
                        val isNextEnabled = displayDate != null && displayDate < today

                        if (!isLocked && showDayActions) {
                            CircleIconButton(
                                onClick = onReconcileClicked,
                                circleSize = 36.dp,
                                touchTargetSize = 42.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = stringResource(Res.string.reconcile),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            CircleIconButton(
                                onClick = onSyncDayClicked,
                                circleSize = 36.dp,
                                touchTargetSize = 42.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Sync,
                                    contentDescription = stringResource(Res.string.sync_day),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        CircleIconButton(
                            onClick = { onPreviousDayClicked?.invoke() },
                            enabled = isPreviousEnabled,
                            circleSize = 36.dp,
                            touchTargetSize = 42.dp,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(Res.string.previous_day),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        CircleIconButton(
                            onClick = { onNextDayClicked?.invoke() },
                            enabled = isNextEnabled,
                            circleSize = 36.dp,
                            touchTargetSize = 42.dp,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(Res.string.next_day),
                                modifier = Modifier.size(18.dp),
                            )
                        }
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
            },
        )
        if (!isLocked && (untaggedCount > 0 || conflictCount > 0 || failingReconcileCheckCount > 0)) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clipToBounds()
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val fraction = 1f - (scrollBehavior?.state?.collapsedFraction ?: 0f)
                            val height = (placeable.height * fraction).roundToInt()
                            layout(placeable.width, height) {
                                placeable.placeRelative(0, height - placeable.height)
                            }
                        },
            ) {
                DayStatusBadges(
                    untaggedCount = untaggedCount,
                    conflictCount = conflictCount,
                    failingReconcileCheckCount = failingReconcileCheckCount,
                    onFailingReconcileChecksClick = onFailingReconcileChecksClick,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                )
            }
        }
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
    allowNotify: Boolean,
    isLocked: Boolean,
    highlight: EntryDayHighlight?,
    failingReconcileCheckCount: Int,
    onFailingReconcileChecksClick: () -> Unit,
    modifier: Modifier = Modifier,
    scrollConnection: NestedScrollConnection,
    showContent: Boolean,
    onAction: (DayGroupAction) -> Unit,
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
        allowNotify = allowNotify,
        showContent = showContent,
        entryDayHighlight = highlight,
        failingReconcileCheckCount = failingReconcileCheckCount,
        onFailingReconcileChecksClick = onFailingReconcileChecksClick,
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
