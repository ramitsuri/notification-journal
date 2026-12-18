package com.ramitsuri.notificationjournal.core.ui.journalentry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.ramitsuri.notificationjournal.core.data.ReconcileCheckDao
import com.ramitsuri.notificationjournal.core.data.TagsDao
import com.ramitsuri.notificationjournal.core.data.VoiceNoteDao
import com.ramitsuri.notificationjournal.core.di.PlatformConfig
import com.ramitsuri.notificationjournal.core.model.DayGroup
import com.ramitsuri.notificationjournal.core.model.EntryConflict
import com.ramitsuri.notificationjournal.core.model.ReconcileCheck
import com.ramitsuri.notificationjournal.core.model.ReconcileCheckEvaluator
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.TagGroup
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.model.toDayGroups
import com.ramitsuri.notificationjournal.core.model.voice.VoiceNote
import com.ramitsuri.notificationjournal.core.model.voice.VoiceNoteStatus
import com.ramitsuri.notificationjournal.core.network.WebSocketHelper
import com.ramitsuri.notificationjournal.core.repository.ExportRepository
import com.ramitsuri.notificationjournal.core.repository.JournalRepository
import com.ramitsuri.notificationjournal.core.sync.AppLifecycleCoordinator
import com.ramitsuri.notificationjournal.core.ui.components.EntryDayHighlight
import com.ramitsuri.notificationjournal.core.utils.JournalEntryNotificationHelper
import com.ramitsuri.notificationjournal.core.utils.PrefManager
import com.ramitsuri.notificationjournal.core.utils.combine
import com.ramitsuri.notificationjournal.core.utils.dayMonthDateWithYearSuspend
import com.ramitsuri.notificationjournal.core.utils.minus
import com.ramitsuri.notificationjournal.core.utils.plus
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * ViewModel backing both Queue mode ([com.ramitsuri.notificationjournal.core.ui.nav.Route.JournalEntry])
 * and Browse mode ([com.ramitsuri.notificationjournal.core.ui.nav.Route.ViewJournalEntryDay]).
 *
 * Both routes share this ViewModel and [JournalEntryScreen]:
 * - Queue mode (`Route.JournalEntry`) displays unreconciled dates from `Navigator.dates`, allows editing,
 *   shows full toolbar actions, empty tags option, and VoiceNotesBanner.
 * - Browse mode (`Route.ViewJournalEntryDay`) displays single calendar dates, starts non-empty days locked
 *   (tap to copy entry text, editing disabled), uses a streamlined toolbar with Back, `<`, `>`, and
 *   Calendar picker, hides empty tags, shows an inline empty-day state, and replaces the FAB with a
 *   confirmation-gated Locked FAB that reveals editing, Reconcile, and Sync day controls when unlocked.
 *
 * Lazy-unreconcile invariant: unlocking performs zero DB writes; only actual mutations (tag edits,
 * deletes, reordering, cross-day moves, conflict resolution) set `reconciled = false`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class JournalEntryViewModel
    @AssistedInject
    constructor(
        @Assisted mode: Mode,
        private val repository: JournalRepository,
        private val exportRepository: ExportRepository?,
        private val tagsDao: TagsDao,
        private val reconcileCheckDao: ReconcileCheckDao,
        private val prefManager: PrefManager,
        webSocketHelper: WebSocketHelper,
        voiceNoteDao: VoiceNoteDao,
        private val lifecycleCoordinator: AppLifecycleCoordinator,
        platformConfig: PlatformConfig,
        private val notificationHelper: JournalEntryNotificationHelper?,
    ) : ViewModel() {
        sealed interface Mode {
            val initialDate: LocalDate
            val highlightEntryId: String?

            data class Queue(
                override val initialDate: LocalDate,
                override val highlightEntryId: String? = null,
            ) : Mode

            data class Browse(
                override val initialDate: LocalDate,
                override val highlightEntryId: String? = null,
            ) : Mode
        }

        @AssistedFactory
        interface Factory {
            fun create(mode: Mode): JournalEntryViewModel
        }

        private val isBrowseMode: Boolean = mode is Mode.Browse
        private val highlightEntryId: String? = mode.highlightEntryId

        private val allowNotify: Boolean = platformConfig.allowJournalEntryNotify

        private val contentForCopy: MutableStateFlow<String> = MutableStateFlow("")
        private val selectedDate: MutableStateFlow<LocalDate> = MutableStateFlow(mode.initialDate)
        private val reconcileDialogState: MutableStateFlow<ReconcileDialogState?> = MutableStateFlow(null)
        private val showFailingReconcileChecksDialog: MutableStateFlow<Boolean> = MutableStateFlow(false)
        private val isBrowseEditingUnlocked: MutableStateFlow<Boolean> = MutableStateFlow(false)
        private val showUnlockConfirmDialog: MutableStateFlow<Boolean> = MutableStateFlow(false)
        private val reorderingTag: MutableStateFlow<String?> = MutableStateFlow(null)

        val state: StateFlow<ViewState> =
            combine(
                contentForCopy,
                selectedDate.flatMapLatest { date ->
                    repository.getForDateFlow(date).map { entries -> date to entries }
                },
                repository.getForUploadCountFlow(),
                repository.getConflicts(),
                prefManager.showEmptyTags(),
                prefManager.showConflictDiffInline(),
                webSocketHelper.isConnected,
                voiceNoteDao.getPendingOrFailedFlow(),
                reconcileDialogState,
                showFailingReconcileChecksDialog,
                tagsDao.getAllFlow(),
                reconcileCheckDao.getAllFlow(),
                isBrowseEditingUnlocked,
                showUnlockConfirmDialog,
                reorderingTag,
            ) {
                contentForCopy,
                (date, entries),
                forUploadCount,
                entryConflicts,
                prefShowEmptyTags,
                showConflictDiffInline,
                isConnected,
                voiceNotes,
                reconcileDialogState,
                showFailingChecksDialog,
                tags,
                reconcileChecks,
                isBrowseEditingUnlocked,
                showUnlockConfirmDialog,
                rawReorderingTag,
                ->
                val entryIds = entries.map { it.id }
                val dayGroup =
                    entries
                        .toDayGroups(tags.map { it.value })
                        .firstOrNull()
                        ?: DayGroup(date = date, tagGroups = listOf())
                val failingReconcileChecks =
                    if (entries.isEmpty()) {
                        emptyList()
                    } else {
                        ReconcileCheckEvaluator.evaluate(
                            dayGroup = dayGroup,
                            checks = reconcileChecks,
                        )
                    }
                if (showFailingChecksDialog && failingReconcileChecks.isEmpty()) {
                    showFailingReconcileChecksDialog.value = false
                }
                val effectiveShowEmptyTags = if (isBrowseMode) false else prefShowEmptyTags
                val highlight =
                    if (date == mode.initialDate) {
                        highlightEntryId?.let { entryId ->
                            val index = getEntryIndex(dayGroup, entryId, effectiveShowEmptyTags)
                            if (index != null) {
                                EntryDayHighlight(index, entryId)
                            } else {
                                null
                            }
                        }
                    } else {
                        null
                    }
                val isLocked =
                    isBrowseMode &&
                        dayGroup.tagGroups.any { tagGroup ->
                            tagGroup.entries.isNotEmpty()
                        } &&
                        !isBrowseEditingUnlocked
                val activeReorderingTag =
                    rawReorderingTag?.takeIf { tag ->
                        !isLocked &&
                            (dayGroup.tagGroups.firstOrNull { it.tag == tag }?.entries?.size ?: 0) >= 2
                    }
                if (rawReorderingTag != null && activeReorderingTag == null) {
                    reorderingTag.value = null
                }
                ViewState(
                    dayGroup = dayGroup,
                    selectedDate = date,
                    isBrowseMode = isBrowseMode,
                    isLocked = isLocked,
                    tags = tags,
                    notUploadedCount = forUploadCount,
                    entryConflicts = entryConflicts.filter { entryIds.contains(it.entryId) },
                    showConflictDiffInline = showConflictDiffInline,
                    contentForCopy = contentForCopy,
                    showEmptyTags = effectiveShowEmptyTags,
                    allowNotify = if (isLocked) false else allowNotify,
                    isConnected = isConnected,
                    voiceNotes = voiceNotes,
                    failingReconcileChecks = failingReconcileChecks,
                    showFailingReconcileChecksDialog =
                        showFailingChecksDialog && failingReconcileChecks.isNotEmpty(),
                    reconcileDialogState = reconcileDialogState,
                    highlight = highlight,
                    showUnlockConfirmDialog = showUnlockConfirmDialog,
                    reorderingTag = activeReorderingTag,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue =
                    ViewState(
                        dayGroup = null,
                        selectedDate = mode.initialDate,
                        isBrowseMode = isBrowseMode,
                        isLocked = isBrowseMode,
                    ),
            )

        fun onDateSelected(date: LocalDate) {
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
            val clampedDate = if (date > today) today else date
            if (selectedDate.value != clampedDate) {
                reconcileDialogState.value = null
                showFailingReconcileChecksDialog.value = false
                isBrowseEditingUnlocked.value = false
                showUnlockConfirmDialog.value = false
                reorderingTag.value = null
            }
            selectedDate.value = clampedDate
        }

        fun enterReorderMode(tag: String) {
            if (state.value.isLocked) {
                return
            }
            val dayGroup = currentDayGroup ?: return
            val tagGroup = dayGroup.tagGroups.firstOrNull { it.tag == tag } ?: return
            if (tagGroup.entries.size < 2) {
                return
            }
            reorderingTag.value = tag
        }

        fun exitReorderMode() {
            reorderingTag.value = null
        }

        fun previousDay() {
            val previousDate = LocalDate.fromEpochDays(selectedDate.value.toEpochDays() - 1)
            onDateSelected(previousDate)
        }

        fun nextDay() {
            val nextDate = LocalDate.fromEpochDays(selectedDate.value.toEpochDays() + 1)
            onDateSelected(nextDate)
        }

        /**
         * Day group for the currently selected date, null if it's still loading (for example, right after
         * the date was switched and the previous date's data is still in [state]).
         */
        private val currentDayGroup: DayGroup?
            get() = state.value.dayGroup?.takeIf { it.date == selectedDate.value }

        fun delete(journalEntry: JournalEntry) {
            viewModelScope.launch {
                repository.delete(journalEntry)
            }
        }

        fun delete(tagGroup: TagGroup) {
            viewModelScope.launch {
                repository.delete(tagGroup.entries)
            }
        }

        fun editTag(
            journalEntry: JournalEntry,
            tag: String,
        ) {
            if (journalEntry.tag == tag) {
                return
            }
            viewModelScope.launch {
                repository.update(journalEntry.copy(tag = tag, reconciled = false))
            }
        }

        fun moveToPreviousDay(journalEntry: JournalEntry) {
            val currentEntryTime = journalEntry.entryTime
            val previousDayTime = currentEntryTime.minus(1.days)
            setDate(journalEntry, previousDayTime)
        }

        fun moveToNextDay(journalEntry: JournalEntry) {
            val currentEntryTime = journalEntry.entryTime
            val nextDayTime = currentEntryTime.plus(1.days)
            setDate(journalEntry, nextDayTime)
        }

        // Move it down in the list of entries that are ordered by ascending of display time
        fun moveDown(
            journalEntry: JournalEntry,
            tagGroup: TagGroup,
        ) {
            val currentIndex = tagGroup.entries.indexOfFirst { it.id == journalEntry.id }
            if (currentIndex == -1 || currentIndex >= tagGroup.entries.lastIndex) {
                return
            }
            reorderEntry(journalEntry, tagGroup, currentIndex, currentIndex + 1)
        }

        // Move it to bottom of the list of entries that are ordered by ascending of display time
        fun moveToBottom(
            journalEntry: JournalEntry,
            tagGroup: TagGroup,
        ) {
            val currentIndex = tagGroup.entries.indexOfFirst { it.id == journalEntry.id }
            if (currentIndex == -1 || currentIndex >= tagGroup.entries.lastIndex) {
                return
            }
            reorderEntry(journalEntry, tagGroup, currentIndex, tagGroup.entries.lastIndex)
        }

        // Move it up in the list of entries that are ordered by ascending of display time
        fun moveUp(
            journalEntry: JournalEntry,
            tagGroup: TagGroup,
        ) {
            val currentIndex = tagGroup.entries.indexOfFirst { it.id == journalEntry.id }
            if (currentIndex <= 0) {
                return
            }
            reorderEntry(journalEntry, tagGroup, currentIndex, currentIndex - 1)
        }

        // Move it to top of the list of entries that are ordered by ascending of display time
        fun moveToTop(
            journalEntry: JournalEntry,
            tagGroup: TagGroup,
        ) {
            val currentIndex = tagGroup.entries.indexOfFirst { it.id == journalEntry.id }
            if (currentIndex <= 0) {
                return
            }
            reorderEntry(journalEntry, tagGroup, currentIndex, 0)
        }

        private fun reorderEntry(
            journalEntry: JournalEntry,
            tagGroup: TagGroup,
            currentIndex: Int,
            targetIndex: Int,
        ) {
            val entries = tagGroup.entries
            val reordered =
                entries.toMutableList().apply {
                    removeAt(currentIndex)
                    add(targetIndex, journalEntry)
                }
            val day = journalEntry.entryTime.date
            val dayStartMs =
                LocalDateTime(day, LocalTime(0, 0, 0, 0)).toInstant(TimeZone.UTC).toEpochMilliseconds()
            val dayEndMs =
                LocalDateTime(day, LocalTime(23, 59, 59, 999_000_000)).toInstant(TimeZone.UTC).toEpochMilliseconds()

            val originalMs = reordered.map { it.entryTime.toInstant(TimeZone.UTC).toEpochMilliseconds() }
            val assignedMs = originalMs.toMutableList()

            val desired =
                when (targetIndex) {
                    0 -> (assignedMs[1] - 1L).coerceAtLeast(dayStartMs)
                    reordered.lastIndex -> (assignedMs[targetIndex - 1] + 1L).coerceAtMost(dayEndMs)
                    else -> {
                        if (targetIndex < currentIndex) {
                            (assignedMs[targetIndex + 1] - 1L).coerceAtLeast(dayStartMs)
                        } else {
                            (assignedMs[targetIndex - 1] + 1L).coerceAtMost(dayEndMs)
                        }
                    }
                }
            assignedMs[targetIndex] = desired

            var isStrictlyIncreasing = true
            for (i in 1..assignedMs.lastIndex) {
                if (assignedMs[i] <= assignedMs[i - 1]) {
                    isStrictlyIncreasing = false
                    break
                }
            }

            if (!isStrictlyIncreasing) {
                // Forward pass
                for (i in 1..assignedMs.lastIndex) {
                    if (assignedMs[i] <= assignedMs[i - 1]) {
                        assignedMs[i] = (assignedMs[i - 1] + 1L).coerceAtMost(dayEndMs)
                    }
                }
                // Backward pass
                for (i in (assignedMs.lastIndex - 1) downTo 0) {
                    if (assignedMs[i] >= assignedMs[i + 1]) {
                        assignedMs[i] = (assignedMs[i + 1] - 1L).coerceAtLeast(dayStartMs)
                    }
                }
            }

            val changedEntries =
                reordered.mapIndexedNotNull { index, entry ->
                    val newTime = Instant.fromEpochMilliseconds(assignedMs[index]).toLocalDateTime(TimeZone.UTC)
                    if (newTime != entry.entryTime) {
                        entry.copy(entryTime = newTime, reconciled = false)
                    } else {
                        null
                    }
                }

            if (changedEntries.isEmpty()) {
                return
            }

            viewModelScope.launch {
                repository.update(changedEntries)
            }
        }

        fun moveToPreviousDay(tagGroup: TagGroup) {
            moveTagGroupBy(tagGroup, -1.days)
        }

        fun moveToNextDay(tagGroup: TagGroup) {
            moveTagGroupBy(tagGroup, 1.days)
        }

        private fun moveTagGroupBy(
            tagGroup: TagGroup,
            delta: Duration,
        ) {
            viewModelScope.launch {
                val datesToUnreconcile =
                    tagGroup.entries
                        .map { it.entryTime.date }
                        .distinct()
                tagGroup.entries.forEach { journalEntry ->
                    val shiftedTime =
                        if (delta.isNegative()) {
                            journalEntry.entryTime.minus(-delta)
                        } else {
                            journalEntry.entryTime.plus(delta)
                        }
                    repository.update(journalEntry.copy(entryTime = shiftedTime, reconciled = false))
                }
                datesToUnreconcile.forEach { date ->
                    repository.markUnreconciled(date)
                }
            }
        }

        fun upload() {
            val dayGroup = currentDayGroup ?: return
            viewModelScope.launch {
                repository.upload(dayGroup.tagGroups.flatMap { it.entries })
            }
        }

        fun upload(tagGroup: TagGroup) {
            viewModelScope.launch {
                repository.upload(tagGroup.entries)
            }
        }

        fun upload(entry: JournalEntry) {
            viewModelScope.launch {
                repository.upload(listOf(entry))
            }
        }

        fun sync() {
            Logger.withTag(TAG).d { "Attempting to sync" }
            viewModelScope.launch {
                repository.uploadAll()
            }
        }

        fun resolveConflict(
            entry: JournalEntry,
            selectedConflict: EntryConflict?,
        ) {
            viewModelScope.launch {
                repository.resolveConflict(entry, selectedConflict)
            }
        }

        fun onCopy(entry: JournalEntry) {
            contentForCopy.update { entry.text }
        }

        fun onCopy(tagGroup: TagGroup) {
            contentForCopy.update {
                tagGroup
                    .entries
                    .joinToString(separator = "\n") { it.text }
            }
        }

        fun onReconcile() {
            if (state.value.isLocked) {
                return
            }
            viewModelScope.launch {
                val dayGroup = currentDayGroup ?: return@launch
                if (dayGroup.tagGroups.all { it.entries.isEmpty() }) {
                    Logger.withTag(TAG).w { "Cannot export empty day group" }
                    return@launch
                }
                val blocker = hardBlockerOrNull(dayGroup)
                if (blocker != null) {
                    Logger.withTag(TAG).w {
                        "Cannot reconcile day group: untagged=${blocker.untaggedCount}, conflicts=${blocker.conflictCount}"
                    }
                    reconcileDialogState.value = blocker
                    return@launch
                }
                val failedChecks =
                    ReconcileCheckEvaluator.evaluate(
                        dayGroup = dayGroup,
                        checks = reconcileCheckDao.getEnabled(),
                    )
                if (failedChecks.isNotEmpty()) {
                    reconcileDialogState.value =
                        ReconcileDialogState.FailedChecks(
                            date = dayGroup.date,
                            failedCheckSummaries = failedChecks.map { it.summary() },
                        )
                    return@launch
                }
                reconcile(dayGroup)
            }
        }

        /** Proceeds with reconciling the day after the user overrides failed Reconcile Checks. */
        fun confirmReconcileAnyway() {
            if (state.value.isLocked) {
                return
            }
            val failedDialog = reconcileDialogState.value as? ReconcileDialogState.FailedChecks ?: return
            reconcileDialogState.value = null
            val dayGroup = currentDayGroup ?: return
            if (dayGroup.date != failedDialog.date || dayGroup.tagGroups.all { it.entries.isEmpty() }) {
                return
            }
            val blocker = hardBlockerOrNull(dayGroup)
            if (blocker != null) {
                reconcileDialogState.value = blocker
                return
            }
            reconcile(dayGroup)
        }

        /** Dismisses any active single-day reconcile blocker or warning dialog. */
        fun dismissReconcileDialog() {
            reconcileDialogState.value = null
        }

        /** Opens the informational dialog listing failing Reconcile Checks for the viewed Day Group. */
        fun showFailingReconcileChecksDialog() {
            if (state.value.failingReconcileChecks.isNotEmpty()) {
                showFailingReconcileChecksDialog.value = true
            }
        }

        /** Dismisses the informational failing Reconcile Checks dialog. */
        fun dismissFailingReconcileChecksDialog() {
            showFailingReconcileChecksDialog.value = false
        }

        fun requestUnlock() {
            if (isBrowseMode && state.value.isLocked) {
                showUnlockConfirmDialog.value = true
            }
        }

        fun confirmUnlock() {
            isBrowseEditingUnlocked.value = true
            showUnlockConfirmDialog.value = false
        }

        fun cancelUnlock() {
            showUnlockConfirmDialog.value = false
        }

        private fun hardBlockerOrNull(dayGroup: DayGroup): ReconcileDialogState.HardBlocker? {
            val dayGroupEntryIds =
                dayGroup.tagGroups
                    .flatMap { it.entries }
                    .map { it.id }
                    .toSet()
            val untaggedCount = dayGroup.untaggedCount
            val conflictCount =
                state.value.entryConflicts
                    .filter { it.entryId in dayGroupEntryIds }
                    .distinctBy { it.entryId }
                    .size
            return if (untaggedCount > 0 || conflictCount > 0) {
                ReconcileDialogState.HardBlocker(
                    untaggedCount = untaggedCount,
                    conflictCount = conflictCount,
                )
            } else {
                null
            }
        }

        fun onContentCopied() {
            contentForCopy.update { "" }
        }

        fun resetReceiveHelper() {
            lifecycleCoordinator.resetReceiveHelper(resetWebsocket = true)
        }

        fun notify(
            entry: JournalEntry,
            inTime: Duration,
        ) {
            notificationHelper?.show(entry, inTime)
        }

        private fun setDate(
            journalEntry: JournalEntry,
            entryTime: LocalDateTime,
        ) {
            val oldDate = journalEntry.entryTime.date
            val newDate = entryTime.date
            viewModelScope.launch {
                repository.update(journalEntry.copy(entryTime = entryTime, reconciled = false))
                if (oldDate != newDate) {
                    repository.markUnreconciled(oldDate)
                }
            }
        }

        private fun reconcile(dayGroup: DayGroup) {
            viewModelScope.launch {
                export(listOf(dayGroup))
                dayGroup
                    .tagGroups
                    .map { it.entries }
                    .flatten()
                    .map { it.copy(reconciled = true) }
                    .let { repository.update(it) }
                if (isBrowseMode) {
                    isBrowseEditingUnlocked.value = false
                }
                reorderingTag.value = null
            }
        }

        private suspend fun export(dayGroups: List<DayGroup>) {
            val exportRepository = exportRepository ?: return
            val exportDirectory = prefManager.getExportDirectory().first()
            if (exportDirectory.isBlank()) {
                return
            }
            dayGroups.forEach { dayGroup ->
                exportRepository.export(
                    baseDir = exportDirectory,
                    forDate = dayGroup.date,
                    content = dayGroup.content(),
                )
            }
        }

        private suspend fun DayGroup.content() =
            contentForExport(
                dayMonthDateWithYear = dayMonthDateWithYearSuspend(date),
                copyEmptyTags = prefManager.copyWithEmptyTags().first(),
            )

        private fun getEntryIndex(
            dayGroup: DayGroup?,
            entryId: String?,
            showEmptyTags: Boolean,
        ): Int? {
            if (dayGroup == null || entryId == null) {
                return null
            }
            val tagGroups =
                if (showEmptyTags) {
                    dayGroup.tagGroups
                } else {
                    dayGroup.tagGroups.filter { it.entries.isNotEmpty() }
                }
            return tagGroups
                .indexOfFirst { tagGroup -> tagGroup.entries.any { it.id == entryId } }
                .takeIf { it >= 0 }
        }

        companion object {
            private const val TAG = "JournalEntryViewModel"
        }
    }

data class ViewState(
    val dayGroup: DayGroup?,
    val selectedDate: LocalDate? = dayGroup?.date,
    val isBrowseMode: Boolean = false,
    val isLocked: Boolean = false,
    val tags: List<Tag> = listOf(),
    // Total across days
    val notUploadedCount: Int = 0,
    val entryConflicts: List<EntryConflict> = listOf(),
    val showConflictDiffInline: Boolean = false,
    val contentForCopy: String = "",
    val showEmptyTags: Boolean = false,
    val allowNotify: Boolean = false,
    val isConnected: Boolean = false,
    val voiceNotes: List<VoiceNote> = listOf(),
    val failingReconcileChecks: List<ReconcileCheck> = listOf(),
    val showFailingReconcileChecksDialog: Boolean = false,
    val reconcileDialogState: ReconcileDialogState? = null,
    val highlight: EntryDayHighlight? = null,
    val showUnlockConfirmDialog: Boolean = false,
    val reorderingTag: String? = null,
) {
    val pendingVoiceNotesCount: Int
        get() = voiceNotes.count { it.status == VoiceNoteStatus.PROCESSING }

    val failedVoiceNotes: List<VoiceNote>
        get() = voiceNotes.filter { it.status == VoiceNoteStatus.FAILED }

    private val entryIdsForDayGroup: List<String> =
        dayGroup
            ?.tagGroups
            ?.flatMap { tagGroup ->
                tagGroup.entries.map { it.id }
            } ?: emptyList()
    val dayGroupConflictCount: Int =
        entryConflicts
            .distinctBy { it.entryId }
            .count { it.entryId in entryIdsForDayGroup }
}

sealed interface ReconcileDialogState {
    /** Built-in blockers (untagged entries and/or unresolved conflicts) that cannot be overridden. */
    data class HardBlocker(
        val untaggedCount: Int,
        val conflictCount: Int,
    ) : ReconcileDialogState

    /** Soft warnings for active [com.ramitsuri.notificationjournal.core.model.ReconcileCheck]s that failed. */
    data class FailedChecks(
        val date: LocalDate,
        val failedCheckSummaries: List<String>,
    ) : ReconcileDialogState
}
