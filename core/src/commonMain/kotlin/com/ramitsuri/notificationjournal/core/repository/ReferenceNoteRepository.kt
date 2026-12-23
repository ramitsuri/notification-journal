package com.ramitsuri.notificationjournal.core.repository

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
                .sortedWith(compareBy<String> { it.lowercase() }.thenBy { it })
        }

    suspend fun create(topic: String, text: String): ReferenceNote? {
        val trimmedTopic = topic.trim()
        val trimmedText = text.trim()
        if (trimmedTopic.isBlank() || trimmedText.isBlank()) {
            return null
        }

        val activeNotes = dao.getActive()
        val existingTopicMatch = activeNotes
            .map { it.topic }
            .firstOrNull { it.equals(trimmedTopic, ignoreCase = true) }
        val canonicalTopic = existingTopicMatch ?: trimmedTopic

        val now = clock.now()
        val note = ReferenceNote(
            id = Uuid.random().toString(),
            topic = canonicalTopic,
            text = trimmedText,
            createdAt = now,
            updatedAt = now,
            deleted = false,
            uploaded = false,
        )
        dao.upsert(note)
        attemptUpload(listOf(note))
        exportIfConfigured()
        return note
    }

    suspend fun update(id: String, topic: String, text: String): ReferenceNote? {
        val trimmedTopic = topic.trim()
        val trimmedText = text.trim()
        if (trimmedTopic.isBlank() || trimmedText.isBlank()) {
            return null
        }

        val existing = dao.getById(id) ?: return null
        if (existing.deleted) {
            return null
        }

        val activeOtherNotes = dao.getActive().filter { it.id != id }
        val existingTopicMatch = activeOtherNotes
            .map { it.topic }
            .firstOrNull { it.equals(trimmedTopic, ignoreCase = true) }
        val canonicalTopic = existingTopicMatch ?: trimmedTopic

        val now = clock.now()
        val updatedNote = existing.copy(
            topic = canonicalTopic,
            text = trimmedText,
            updatedAt = now,
            deleted = false,
            uploaded = false,
        )
        dao.upsert(updatedNote)
        attemptUpload(listOf(updatedNote))
        exportIfConfigured()
        return updatedNote
    }

    suspend fun delete(id: String): Boolean {
        val existing = dao.getById(id) ?: return false
        if (existing.deleted) {
            return false
        }

        val now = clock.now()
        val deletedNote = existing.copy(
            deleted = true,
            updatedAt = now,
            uploaded = false,
        )
        dao.upsert(deletedNote)
        attemptUpload(listOf(deletedNote))
        exportIfConfigured()
        return true
    }

    suspend fun renameTopic(oldTopic: String, newTopic: String): Int {
        val trimmedNewTopic = newTopic.trim()
        if (trimmedNewTopic.isBlank() || trimmedNewTopic == oldTopic) {
            return 0
        }

        val activeNotes = dao.getActive()
        val notesToRename = activeNotes.filter { it.topic == oldTopic }
        if (notesToRename.isEmpty()) {
            return 0
        }

        val existingOtherTopicMatch = activeNotes
            .map { it.topic }
            .filter { it != oldTopic }
            .firstOrNull { it.equals(trimmedNewTopic, ignoreCase = true) }

        val targetTopic = existingOtherTopicMatch ?: trimmedNewTopic

        val now = clock.now()
        val updatedNotes = notesToRename.map { note ->
            note.copy(
                topic = targetTopic,
                updatedAt = now,
                uploaded = false,
            )
        }

        dao.upsertAll(updatedNotes)
        attemptUpload(updatedNotes)
        exportIfConfigured()
        return updatedNotes.size
    }

    suspend fun uploadAll() {
        val notUploaded = dao.getNotUploaded()
        co.touchlab.kermit.Logger.withTag(TAG).i { "uploadAll found ${notUploaded.size} un-uploaded notes" }
        if (notUploaded.isEmpty()) {
            return
        }
        val sent = runCatching { dataSendHelper.sendReferenceNotes(notUploaded) }.getOrDefault(false)
        if (sent) {
            for (note in notUploaded) {
                dao.markUploadedIfUnchanged(note.id, note.updatedAt)
            }
        }
    }

    suspend fun handlePayload(payload: Entity.ReferenceNotes) {
        if (payload.data.isEmpty()) {
            return
        }
        val incomingNotes = payload.data
        val ids = incomingNotes.map { it.id }
        val existingNotesMap = dao.getByIds(ids).associateBy { it.id }

        val toUpsert = mutableListOf<ReferenceNote>()
        var hasLocalWinnersToPush = false
        var hasIncomingMutations = false

        for (incoming in incomingNotes) {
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

        if (hasIncomingMutations) {
            exportIfConfigured()
        }

        if (hasLocalWinnersToPush) {
            runCatching { uploadAll() }
        }
    }

    private suspend fun exportIfConfigured() {
        val exportRepo = exportRepository ?: return
        try {
            val baseDir = prefManager.getExportDirectory().first()
            if (baseDir.isBlank()) {
                co.touchlab.kermit.Logger.withTag(TAG).w { "Export base directory is blank" }
                return
            }
            val activeNotes = dao.getActive()
            val content = ReferenceNoteGroup.formatForExport(activeNotes)
            exportRepo.exportReferenceNotes(baseDir = baseDir, content = content)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            co.touchlab.kermit.Logger.withTag(TAG).e(e) { "Failed to export reference notes" }
        }
    }

    private suspend fun attemptUpload(notes: List<ReferenceNote>) {
        if (notes.isEmpty()) return
        val sent = runCatching { dataSendHelper.sendReferenceNotes(notes) }.getOrDefault(false)
        if (sent) {
            for (note in notes) {
                dao.markUploadedIfUnchanged(note.id, note.updatedAt)
            }
        }
    }

    companion object {
        private const val TAG = "ReferenceNoteRepo"
    }
}
