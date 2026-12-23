package com.ramitsuri.notificationjournal.core.repository

import com.ramitsuri.notificationjournal.core.data.ReferenceNoteDao
import com.ramitsuri.notificationjournal.core.di.AppScope
import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.model.ReferenceNoteGroup
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.uuid.Uuid

@SingleIn(AppScope::class)
@Inject
class ReferenceNoteRepository(
    private val dao: ReferenceNoteDao,
    private val clock: Clock,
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
        return updatedNotes.size
    }
}
