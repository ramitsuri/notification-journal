package com.ramitsuri.notificationjournal.core.repository

import co.touchlab.kermit.Logger
import com.ramitsuri.notificationjournal.core.data.ReferenceNoteDao
import com.ramitsuri.notificationjournal.core.di.AppScope
import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.model.ReferenceNoteGroup
import com.ramitsuri.notificationjournal.core.model.sync.Entity
import com.ramitsuri.notificationjournal.core.network.DataSendHelper
import com.ramitsuri.notificationjournal.core.utils.PrefManager
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.uuid.Uuid

@SingleIn(AppScope::class)
@Inject
class ReferenceNoteRepository(
    private val dao: ReferenceNoteDao,
    private val clock: Clock,
    private val dataSendHelper: DataSendHelper,
    private val prefManager: PrefManager,
    private val exportRepository: ExportRepository?,
) {
    private val mutationMutex = Mutex()
    private val exportMutex = Mutex()

    fun observeActive(): Flow<List<ReferenceNote>> = dao.getActiveFlow()

    fun observeGroups(): Flow<List<ReferenceNoteGroup>> =
        observeActive().map { notes ->
            ReferenceNoteGroup.groupAndSort(notes)
        }

    fun observeTopics(): Flow<List<String>> =
        observeActive().map { notes ->
            notes
                .map { it.topic }
                .distinct()
                .sortedWith(TOPIC_COMPARATOR)
        }

    suspend fun create(topic: String, text: String): ReferenceNote? {
        val trimmedTopic = topic.trim()
        val trimmedText = text.trim()
        if (trimmedTopic.isBlank() || trimmedText.isBlank()) {
            return null
        }

        val note = mutationMutex.withLock {
            val canonicalTopic = resolveCanonicalTopic(trimmedTopic, dao.getActive())
            val now = clock.now()
            ReferenceNote(
                id = Uuid.random().toString(),
                topic = canonicalTopic,
                text = trimmedText,
                createdAt = now,
                updatedAt = now,
                deleted = false,
                uploaded = false,
            ).also { dao.upsert(it) }
        }
        exportIfConfigured()
        attemptUpload(listOf(note))
        return note
    }

    suspend fun update(id: String, topic: String, text: String): ReferenceNote? {
        val trimmedTopic = topic.trim()
        val trimmedText = text.trim()
        if (trimmedTopic.isBlank() || trimmedText.isBlank()) {
            return null
        }

        val updatedNote = mutationMutex.withLock {
            val existing = dao.getById(id) ?: return null
            if (existing.deleted) {
                return null
            }

            val activeOtherNotes = dao.getActive().filter { it.id != id }
            val canonicalTopic = resolveCanonicalTopic(trimmedTopic, activeOtherNotes)

            val now = clock.now()
            existing.copy(
                topic = canonicalTopic,
                text = trimmedText,
                updatedAt = now,
                deleted = false,
                uploaded = false,
            ).also { dao.upsert(it) }
        }
        exportIfConfigured()
        attemptUpload(listOf(updatedNote))
        return updatedNote
    }

    suspend fun delete(id: String): Boolean {
        val deletedNote = mutationMutex.withLock {
            val existing = dao.getById(id) ?: return false
            if (existing.deleted) {
                return false
            }

            val now = clock.now()
            existing.copy(
                deleted = true,
                updatedAt = now,
                uploaded = false,
            ).also { dao.upsert(it) }
        }
        exportIfConfigured()
        attemptUpload(listOf(deletedNote))
        return true
    }

    suspend fun renameTopic(oldTopic: String, newTopic: String): Int {
        val trimmedNewTopic = newTopic.trim()
        if (trimmedNewTopic.isBlank() || trimmedNewTopic == oldTopic) {
            return 0
        }

        val updatedNotes = mutationMutex.withLock {
            val activeNotes = dao.getActive()
            val notesToRename = activeNotes.filter { it.topic == oldTopic }
            if (notesToRename.isEmpty()) {
                return 0
            }

            val otherNotes = activeNotes.filter { it.topic != oldTopic }
            val targetTopic = resolveCanonicalTopic(trimmedNewTopic, otherNotes)

            val now = clock.now()
            notesToRename.map { note ->
                note.copy(
                    topic = targetTopic,
                    updatedAt = now,
                    uploaded = false,
                )
            }.also { dao.upsertAll(it) }
        }

        exportIfConfigured()
        attemptUpload(updatedNotes)
        return updatedNotes.size
    }

    suspend fun uploadAll() {
        val notUploaded = dao.getNotUploaded()
        Logger.withTag(TAG).i { "uploadAll found ${notUploaded.size} un-uploaded notes" }
        attemptUpload(notUploaded)
    }

    /**
     * Applies an incoming [Entity.ReferenceNotes] batch using last-write-wins on `updatedAt`.
     *
     * Returns `true` when at least one local row beat an older incoming row with differing fields
     * and was marked `uploaded = false`. Callers running on the WebSocket receive loop (such as
     * `AppLifecycleCoordinator`) must schedule [uploadAll] asynchronously instead of awaiting it
     * inline, otherwise `WebSocketHelper.startReceiver()` deadlocks waiting for its own ACK.
     */
    suspend fun handlePayload(payload: Entity.ReferenceNotes): Boolean {
        if (payload.data.isEmpty()) {
            return false
        }

        val dedupedIncoming = linkedMapOf<String, ReferenceNote>()
        for (incoming in payload.data) {
            val previous = dedupedIncoming[incoming.id]
            if (previous == null || incoming.updatedAt > previous.updatedAt) {
                dedupedIncoming[incoming.id] = incoming
            }
        }

        var hasLocalWinnersToPush = false
        var hasIncomingMutations = false

        mutationMutex.withLock {
            val existingNotesMap = dao.getByIds(dedupedIncoming.keys.toList()).associateBy { it.id }
            val toUpsert = mutableListOf<ReferenceNote>()

            for (incoming in dedupedIncoming.values) {
                val local = existingNotesMap[incoming.id]
                if (local == null) {
                    toUpsert.add(incoming.copy(uploaded = true))
                    hasIncomingMutations = true
                } else if (incoming.updatedAt > local.updatedAt) {
                    toUpsert.add(incoming.copy(uploaded = true))
                    hasIncomingMutations = true
                } else if (incoming.updatedAt < local.updatedAt) {
                    val fieldsDiffer = local.topic != incoming.topic ||
                        local.text != incoming.text ||
                        local.createdAt != incoming.createdAt ||
                        local.deleted != incoming.deleted
                    if (fieldsDiffer) {
                        toUpsert.add(local.copy(uploaded = false))
                        hasLocalWinnersToPush = true
                    }
                }
            }

            if (toUpsert.isNotEmpty()) {
                dao.upsertAll(toUpsert)
            }
        }

        if (hasIncomingMutations) {
            exportIfConfigured()
        }

        return hasLocalWinnersToPush
    }

    private fun resolveCanonicalTopic(
        trimmedTopic: String,
        candidates: List<ReferenceNote>,
    ): String =
        candidates
            .map { it.topic }
            .firstOrNull { it.equals(trimmedTopic, ignoreCase = true) }
            ?: trimmedTopic

    private suspend fun exportIfConfigured() {
        val exportRepo = exportRepository ?: return
        exportMutex.withLock {
            try {
                val baseDir = prefManager.getExportDirectory().first()
                if (baseDir.isBlank()) {
                    Logger.withTag(TAG).w { "Export base directory is blank" }
                    return
                }
                val activeNotes = dao.getActive()
                val content = ReferenceNoteGroup.formatForExport(activeNotes)
                exportRepo.exportReferenceNotes(baseDir = baseDir, content = content)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.withTag(TAG).e(e) { "Failed to export reference notes" }
            }
        }
    }

    private suspend fun attemptUpload(notes: List<ReferenceNote>) {
        if (notes.isEmpty()) return
        for (chunk in notes.chunked(UPLOAD_CHUNK_SIZE)) {
            val sent =
                try {
                    dataSendHelper.sendReferenceNotes(chunk)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.withTag(TAG).e(e) { "Failed to upload ${chunk.size} reference notes" }
                    false
                }
            if (!sent) {
                Logger.withTag(TAG).w { "Aborting remaining reference note upload chunks due to unconfirmed send" }
                return
            }
            for (note in chunk) {
                dao.markUploadedIfUnchanged(note.id, note.updatedAt)
            }
        }
    }

    companion object {
        private const val TAG = "ReferenceNoteRepo"
        private const val UPLOAD_CHUNK_SIZE = 10
        private val TOPIC_COMPARATOR = compareBy<String> { it.lowercase() }.thenBy { it }
    }
}
