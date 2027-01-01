package com.ramitsuri.notificationjournal.core.repository

import co.touchlab.kermit.Logger
import com.ramitsuri.notificationjournal.core.data.EntryConflictDao
import com.ramitsuri.notificationjournal.core.data.JournalEntryDao
import com.ramitsuri.notificationjournal.core.data.deduplicatePreferDeleted
import com.ramitsuri.notificationjournal.core.di.AppScope
import com.ramitsuri.notificationjournal.core.model.DateWithCount
import com.ramitsuri.notificationjournal.core.model.EntryConflict
import com.ramitsuri.notificationjournal.core.model.ForceUploadAllStatus
import com.ramitsuri.notificationjournal.core.model.SortOrder
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.model.stats.EntryStats
import com.ramitsuri.notificationjournal.core.model.sync.Entity
import com.ramitsuri.notificationjournal.core.model.sync.Sender
import com.ramitsuri.notificationjournal.core.model.sync.VerifyEntries
import com.ramitsuri.notificationjournal.core.network.DataSendHelper
import com.ramitsuri.notificationjournal.core.utils.Constants
import com.ramitsuri.notificationjournal.core.utils.PrefManager
import com.ramitsuri.notificationjournal.core.utils.hourMinute
import com.ramitsuri.notificationjournal.core.utils.nowLocal
import com.ramitsuri.notificationjournal.core.utils.plus
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.am
import notificationjournal.core.generated.resources.pm
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

@SingleIn(AppScope::class)
@Inject
class JournalRepository(
    private val dao: JournalEntryDao,
    private val conflictDao: EntryConflictDao,
    private val clock: Clock = Clock.System,
    private val dataSendHelper: DataSendHelper,
    private val prefManager: PrefManager,
) {
    private val mutationMutex = Mutex()

    fun getFlow(): Flow<List<JournalEntry>> = dao.getAllFlowNotReconciled()

    fun getNotReconciledDateWithCountsFlow(): Flow<List<DateWithCount>> =
        combine(
            // Used so that it refreshes the data
            conflictDao.getFlow(),
            dao.getNotReconciledEntryTimesFlow(),
        ) { _, entryTimes ->
            entryTimes.map { it.date }.distinct()
        }.map { entryDates ->
            entryDates.map { date ->
                val entriesForDate = getForDateFlow(date).first()
                val conflictCount = entriesForDate.map { it.id }.let { conflictDao.getCount(it) }
                val untaggedCount = entriesForDate.count { Tag.isNoTag(it.tag) }
                DateWithCount(
                    date = date,
                    conflictCount = conflictCount,
                    untaggedCount = untaggedCount,
                    entriesCount = entriesForDate.size,
                )
            }
        }

    fun getNotReconciledDatesFlow(): Flow<List<LocalDate>> =
        dao
            .getNotReconciledEntryTimesFlow()
            .map { dateTimes ->
                dateTimes
                    .map { it.date }
                    .distinct()
            }

    fun getForDateFlow(date: LocalDate): Flow<List<JournalEntry>> = dao.getForDateFlow(date.toString())

    fun getForUploadCountFlow() = dao.getForUploadCountFlow()

    suspend fun getForUpload(): List<JournalEntry> = dao.getForUpload()

    suspend fun getAll() = dao.getAll()

    suspend fun get(id: String): JournalEntry? = dao.get(id)

    suspend fun update(journalEntry: JournalEntry) {
        update(listOf(journalEntry))
    }

    // Separate so that not all calls have to check if text contains template time
    suspend fun updateText(journalEntry: JournalEntry) {
        update(
            listOf(
                journalEntry.copy(
                    text =
                        replaceWithTimeTemplateIfNecessary(
                            originalText = journalEntry.text,
                            time = journalEntry.entryTime,
                        ),
                ),
            ),
        )
    }

    suspend fun update(journalEntries: List<JournalEntry>) {
        mutationMutex.withLock {
            updateInternal(journalEntries)
        }
    }

    private suspend fun updateInternal(journalEntries: List<JournalEntry>) {
        dao.updatePreservingDeleted(journalEntries)
    }

    suspend fun clearDaysAndInsert(
        days: List<LocalDate>,
        entries: List<JournalEntry>,
        uploadEntries: Boolean,
    ): Boolean {
        val uploaded =
            if (uploadEntries) {
                // If not able to send it right away, these entries would need to be reimported for them to show up
                // on other devices. Otherwise, need to add support for tracking which days have been imported.
                dataSendHelper.sendClearDaysAndInsertEntries(days, entries)
            } else {
                // If uploaded is false, then we're receiving these entries from another device, consider them uploaded
                // because other device already has them.
                true
            }
        return mutationMutex.withLock {
            val dayStrings = days.map { it.toString() }
            val hasLocalWinnersToPush =
                dao.clearDaysAndInsert(
                    days = dayStrings,
                    entries = entries.map { it.copy(uploaded = uploaded, replacesLocal = false) },
                    markMatchingTombstonesUploaded = uploaded,
                )
            entries
                .filter { it.deleted }
                .forEach { conflictDao.deleteForEntryId(it.id) }
            hasLocalWinnersToPush
        }
    }

    suspend fun insert(
        text: String,
        tag: String? = null,
        time: LocalDateTime = clock.nowLocal(),
    ) {
        val defaultTag = prefManager.getDefaultTag()
        val entries =
            text
                .split("\n")
                .filter { it.isNotBlank() }
                .mapIndexed { index, entry ->
                    val entryTime = time.plus(index.times(10).milliseconds)
                    val entryText =
                        replaceWithTimeTemplateIfNecessary(
                            originalText = entry,
                            time = entryTime,
                        ).trim()
                    JournalEntry(entryTime = entryTime, text = entryText, tag = tag ?: defaultTag)
                }
        mutationMutex.withLock {
            dao.insert(entries)
        }
    }

    suspend fun delete(entry: JournalEntry) {
        delete(listOf(entry))
    }

    suspend fun delete(entries: List<JournalEntry>) {
        mutationMutex.withLock {
            val datesToUnreconcile =
                entries
                    .map { it.entryTime.date }
                    .distinct()
            updateInternal(entries.map { it.copy(deleted = true, replacesLocal = false) })
            entries.forEach { entry ->
                conflictDao.deleteForEntryId(entry.id)
            }
            datesToUnreconcile.forEach { date ->
                markUnreconciledInternal(date)
            }
        }
    }

    suspend fun uploadAll() {
        Logger.i(TAG) { "Attempting to upload all" }
        val entries = dao.getForUpload()
        if (entries.isEmpty()) {
            Logger.i(TAG) { "Nothing to upload all" }
            return
        }
        upload(entries)
    }

    suspend fun uploadForDate(date: LocalDate) {
        upload(dao.getForUploadForDate(date.toString()))
    }

    suspend fun uploadForDateAndTag(
        date: LocalDate,
        tag: String,
    ) {
        upload(dao.getForUploadForDateAndTag(date.toString(), tag))
    }

    fun forceUploadAll(): Flow<ForceUploadAllStatus> =
        flow {
            Logger.i(TAG) { "Attempting to force upload all" }

            emit(ForceUploadAllStatus.Initial)

            val entryTimes = dao.getAllEntryTimes()
            if (entryTimes.isEmpty()) {
                Logger.i(TAG) { "Nothing to force upload all" }
                emit(ForceUploadAllStatus.NothingToUpload)
                return@flow
            }

            val dates = entryTimes.map { it.date }.distinct()
            var uploading =
                ForceUploadAllStatus.Uploading(
                    uploadedDaysCount = 0,
                    failedDaysCount = 0,
                    totalToUploadDaysCount = dates.size,
                )
            for (date in dates) {
                val dateString = date.toString()
                // Include tombstones so receivers keep/apply deletions rather than losing them
                val entries = dao.getAllForDate(dateString)
                val deletedPending = entries.filter { it.deleted && !it.uploaded }
                val sent = dataSendHelper.sendClearDaysAndInsertEntries(listOf(date), entries)
                if (sent) {
                    deletedPending.forEach { deletedEntry ->
                        dao.markUploadedIfUnchanged(
                            id = deletedEntry.id,
                            entryTime = deletedEntry.entryTime,
                            text = deletedEntry.text,
                            tag = deletedEntry.tag,
                            deleted = deletedEntry.deleted,
                            reconciled = deletedEntry.reconciled,
                        )
                    }
                    uploading = uploading.copy(uploadedDaysCount = uploading.uploadedDaysCount + 1)
                } else {
                    uploading =
                        uploading.copy(
                            failedDaysCount = uploading.failedDaysCount + (dates.size - uploading.uploadedDaysCount),
                        )
                    emit(uploading)
                    Logger.withTag(TAG).w { "Aborting remaining forceUploadAll days due to unconfirmed send" }
                    break
                }
                emit(uploading)
            }

            emit(
                ForceUploadAllStatus.Done(
                    uploadedDaysCount = uploading.uploadedDaysCount,
                    failedDaysCount = uploading.failedDaysCount,
                    totalToUploadDaysCount = uploading.totalToUploadDaysCount,
                ),
            )
        }

    suspend fun upload(entries: List<JournalEntry>) {
        Logger.i(TAG) { "Syncing ${entries.size} entries" }
        for (chunk in entries.chunked(10)) {
            val sent = sendAndMarkUploaded(chunk)
            if (!sent) {
                Logger.withTag(TAG).w { "Aborting remaining upload chunks due to unconfirmed send" }
                return
            }
        }
    }

    /**
     * Applies an incoming [Entity.Entries] payload with permanent tombstones and delete-always-wins semantics.
     *
     * Returns `true` when at least one local tombstone beat an incoming live entry and must be pushed back.
     * Callers running on the WebSocket receive loop (such as `AppLifecycleCoordinator`) must schedule
     * [uploadAll] asynchronously instead of awaiting it inline, otherwise `WebSocketHelper.startReceiver()`
     * deadlocks waiting for its own ACK.
     */
    suspend fun handlePayload(payload: Entity.Entries): Boolean {
        var hasLocalWinnersToPush = false
        val dedupedIncoming = deduplicatePreferDeleted(payload.data)
        mutationMutex.withLock {
            dedupedIncoming.forEach { payloadEntry ->
                // Since they're coming from a different client, they should be considered
                // uploaded for this client so that we don't upload them again.
                val existing = dao.get(payloadEntry.id)
                if (existing == null) {
                    if (payloadEntry.deleted) {
                        conflictDao.deleteForEntryId(payloadEntry.id)
                    }
                    // Save with replacesLocal false because that was a one time thing, we don't want this entry to be
                    // sent with replacesLocal anymore
                    dao.upsert(payloadEntry.copy(uploaded = true, replacesLocal = false))
                    return@forEach
                }

                if (existing.deleted) {
                    conflictDao.deleteForEntryId(existing.id)
                    if (!payloadEntry.deleted) {
                        // Delete always wins: ignore the incoming live copy and push the tombstone back
                        if (existing.uploaded) {
                            dao.upsert(existing.copy(uploaded = false, replacesLocal = false))
                        }
                        hasLocalWinnersToPush = true
                    } else if (!existing.uploaded) {
                        dao.markUploadedIfUnchanged(
                            id = existing.id,
                            entryTime = existing.entryTime,
                            text = existing.text,
                            tag = existing.tag,
                            deleted = true,
                            reconciled = existing.reconciled,
                        )
                    }
                    return@forEach
                }

                if (payloadEntry.deleted) {
                    // Delete always wins: apply incoming tombstone even if local has edits
                    conflictDao.deleteForEntryId(existing.id)
                    dao.upsert(payloadEntry.copy(uploaded = true, replacesLocal = false))
                    if (existing.reconciled) {
                        markUnreconciledInternal(existing.entryTime.date)
                    }
                    return@forEach
                }

                // Sender asked to replace local live entry
                if (payloadEntry.replacesLocal) {
                    dao.upsert(payloadEntry.copy(uploaded = true, replacesLocal = false))
                    return@forEach
                }

                // No conflict between entries, save received entry
                val entryConflict = existing.getEntryConflict(payloadEntry, payload.sender)
                if (entryConflict == null) {
                    dao.upsert(payloadEntry.copy(uploaded = true))
                    return@forEach
                }

                // Conflict between local and received entries, leave saved entry alone, save conflict
                Logger.withTag(TAG).w {
                    "Conflict detected for entry ${entryConflict.entryId} from ${payload.sender.name.ifEmpty {
                        payload.sender.id
                    }}"
                }
                conflictDao.deleteForEntryId(entryConflict.entryId)
                conflictDao.insert(entryConflict)
            }
        }
        return hasLocalWinnersToPush
    }

    suspend fun handleWorkPayload(payload: Entity.Entries) {
        val dedupedIncoming = deduplicatePreferDeleted(payload.data)
        mutationMutex.withLock {
            dedupedIncoming.forEach { payloadEntry ->
                val existing = dao.get(payloadEntry.id)
                if (existing?.deleted == true) {
                    conflictDao.deleteForEntryId(existing.id)
                    if (!payloadEntry.deleted) {
                        return@forEach
                    }
                }
                if (payloadEntry.deleted) {
                    conflictDao.deleteForEntryId(payloadEntry.id)
                }
                // Force uploaded = false so home sync pushes it later
                dao.upsert(payloadEntry.copy(uploaded = false, replacesLocal = false))
                if (existing != null && !existing.deleted && payloadEntry.deleted && existing.reconciled) {
                    markUnreconciledInternal(existing.entryTime.date)
                }
            }
        }
    }

    fun getConflicts(): Flow<List<EntryConflict>> = conflictDao.getFlow()

    suspend fun resolveConflict(
        entry: JournalEntry,
        selectedConflict: EntryConflict?,
    ) {
        val entryToSend =
            mutationMutex.withLock {
                val existing = dao.get(entry.id)
                if (existing == null || existing.deleted) {
                    conflictDao.deleteForEntryId(entry.id)
                    return@withLock null
                }

                val newEntry =
                    if (selectedConflict == null) { // No conflict selected, retain local entry
                        existing
                    } else {
                        existing.copy(
                            text = selectedConflict.text,
                            entryTime = selectedConflict.entryTime,
                            tag = selectedConflict.tag,
                            reconciled = false,
                        )
                    }

                if (selectedConflict != null) {
                    updateInternal(listOf(newEntry))
                    if (existing.entryTime.date != newEntry.entryTime.date) {
                        markUnreconciledInternal(existing.entryTime.date)
                    }
                }

                Logger.withTag(TAG).i { "Resolved conflict for entry ${newEntry.id}" }
                conflictDao.deleteForEntryId(newEntry.id)
                newEntry
            } ?: return

        sendAndMarkUploaded(listOf(entryToSend.copy(replacesLocal = true)))
    }

    suspend fun search(
        query: String,
        tags: List<String>?,
        startDate: LocalDate? = null,
        endDate: LocalDate? = null,
        exactMatch: Boolean = false,
        sortOrder: SortOrder = SortOrder.DESC,
    ): List<JournalEntry> {
        val startDateString = startDate?.toString()
        val endDateString = endDate?.toString()
        val sortAscending = sortOrder == SortOrder.ASC
        return if (tags == null) {
            dao.search(
                query = query,
                startDate = startDateString,
                endDate = endDateString,
                exactMatch = exactMatch,
                sortAscending = sortAscending,
            )
        } else {
            dao.search(
                query = query,
                tags = tags,
                startDate = startDateString,
                endDate = endDateString,
                exactMatch = exactMatch,
                sortAscending = sortAscending,
            )
        }
    }

    suspend fun getSuggestions(
        text: String,
        tag: String,
    ): List<String> {
        if (Tag.isNoTag(tag)) {
            return listOf()
        }
        val words = text.split(" ").filter { it.isNotBlank() }
        if (words.isEmpty()) {
            return listOf()
        }
        // Room queries don't support dynamic LIKE clauses for a list of words, so query for the longest
        // word in SQL to narrow down results, then check that the rest of the words match here
        val searchWord = words.maxByOrNull { it.length } ?: return listOf()
        return search(
            query = searchWord,
            tags = listOf(tag),
        ).filter { entry ->
            words.all { word ->
                entry.text.contains(word, ignoreCase = true)
            }
        }.filter { it.text.trim() != text.trim() }
            .map { it.text }
            .distinctBy { it.lowercase() }
            .take(10)
    }

    fun getEntryTags(): Flow<List<String>> = dao.getEntryTags()

    suspend fun markAllReconciled() {
        mutationMutex.withLock {
            dao.markAllReconciled()
        }
    }

    /**
     * Marks all non-deleted entries for [date] as unreconciled (`reconciled = false`, `uploaded = false`).
     *
     * Lazy-unreconcile invariant: peeking at or unlocking a reconciled day performs zero DB writes;
     * only actual mutations unreconcile the modified entry and, for deletes/cross-day moves, any
     * remaining entries on the source date so the Day Group re-enters the queue and syncs cleanly.
     */
    suspend fun markUnreconciled(date: LocalDate) {
        mutationMutex.withLock {
            markUnreconciledInternal(date)
        }
    }

    private suspend fun markUnreconciledInternal(date: LocalDate) {
        dao.markUnreconciledForDate(date.toString())
    }

    suspend fun getStats(): EntryStats =
        coroutineScope {
            fun List<LocalDateTime>.dates() =
                map { it.date }
                    .distinct()
                    .size
                    .toString()

            val notUploadedNotReconciled =
                let {
                    val uploaded = false
                    val reconciled = false
                    async { dao.getEntryTimes(uploaded, reconciled).dates() } to
                        async { dao.getEntryCount(uploaded, reconciled).toString() }
                }
            val uploadedNotReconciled =
                let {
                    val uploaded = true
                    val reconciled = false
                    async { dao.getEntryTimes(uploaded, reconciled).dates() } to
                        async { dao.getEntryCount(uploaded, reconciled).toString() }
                }
            val notUploadedReconciled =
                let {
                    val uploaded = false
                    val reconciled = true
                    async { dao.getEntryTimes(uploaded, reconciled).dates() } to
                        async { dao.getEntryCount(uploaded, reconciled).toString() }
                }
            val uploadedReconciled =
                let {
                    val uploaded = true
                    val reconciled = true
                    async { dao.getEntryTimes(uploaded, reconciled).dates() } to
                        async { dao.getEntryCount(uploaded, reconciled).toString() }
                }
            // All dates won't necessarily add up to individual dates because same date could have
            // uploaded as well as not uploaded entries for example
            val all =
                let {
                    async { dao.getEntryTimes().dates() } to
                        async { dao.getEntryCount().toString() }
                }
            EntryStats(
                uploadedAndReconciled =
                    EntryStats.Count(
                        days = uploadedReconciled.first.await(),
                        entries = uploadedReconciled.second.await(),
                    ),
                uploadedAndNotReconciled =
                    EntryStats.Count(
                        days = uploadedNotReconciled.first.await(),
                        entries = uploadedNotReconciled.second.await(),
                    ),
                notUploadedAndReconciled =
                    EntryStats.Count(
                        days = notUploadedReconciled.first.await(),
                        entries = notUploadedReconciled.second.await(),
                    ),
                notUploadedAndNotReconciled =
                    EntryStats.Count(
                        days = notUploadedNotReconciled.first.await(),
                        entries = notUploadedNotReconciled.second.await(),
                    ),
                all =
                    EntryStats.Count(
                        days = all.first.await(),
                        entries = all.second.await(),
                    ),
            )
        }

    suspend fun getVerificationForDate(date: LocalDate): VerifyEntries.Verification? =
        getForDateFlow(date)
            .firstOrNull()
            ?.let {
                VerifyEntries.Verification(entries = it)
            }

    private suspend fun replaceWithTimeTemplateIfNecessary(
        originalText: String,
        time: LocalDateTime,
    ): String =
        if (originalText.contains(Constants.TEMPLATED_TIME)) {
            originalText.replace(
                Constants.TEMPLATED_TIME,
                hourMinute(
                    toFormat = time,
                    amString = getString(Res.string.am),
                    pmString = getString(Res.string.pm),
                ),
            )
        } else {
            originalText
        }

    private suspend fun sendAndMarkUploaded(entries: List<JournalEntry>): Boolean {
        val sent = dataSendHelper.sendEntries(entries)
        if (sent) {
            Logger.withTag(TAG).d { "Successfully uploaded ${entries.size} entries" }
            // Once sent, mark as uploaded and clear replacesLocal only if the row has not changed locally
            // while waiting for the ACK (for example, from a concurrent delete or edit).
            entries.forEach { entry ->
                dao.markUploadedIfUnchanged(
                    id = entry.id,
                    entryTime = entry.entryTime,
                    text = entry.text,
                    tag = entry.tag,
                    deleted = entry.deleted,
                    reconciled = entry.reconciled,
                )
            }
        } else {
            Logger.withTag(TAG).w { "Failed to upload ${entries.size} entries" }
        }
        return sent
    }

    private fun JournalEntry.getEntryConflict(
        incomingEntry: JournalEntry,
        incomingEntrySender: Sender,
    ): EntryConflict? {
        if (entryTime == incomingEntry.entryTime &&
            text == incomingEntry.text &&
            tag == incomingEntry.tag
        ) {
            return null
        }

        // Assume that local entry is older because the other entry now has a tag
        if (tag == Tag.NO_TAG.value &&
            incomingEntry.tag != Tag.NO_TAG.value
        ) {
            return null
        }

        return EntryConflict(
            entryId = incomingEntry.id,
            entryTime = incomingEntry.entryTime,
            text = incomingEntry.text,
            tag = incomingEntry.tag,
            senderName = incomingEntrySender.name,
        )
    }

    companion object {
        private const val TAG = "JournalRepository"
    }
}
