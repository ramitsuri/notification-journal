package com.ramitsuri.notificationjournal.core.repository

import com.ramitsuri.notificationjournal.core.data.getTestDb
import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.model.sync.Entity
import com.ramitsuri.notificationjournal.core.utils.TestClock
import com.ramitsuri.notificationjournal.core.utils.TestDataSendHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant
import kotlin.uuid.Uuid

class ReferenceNoteRepositoryTest {
    private lateinit var repository: ReferenceNoteRepository
    private lateinit var testClock: TestClock
    private lateinit var db: com.ramitsuri.notificationjournal.core.data.AppDatabase
    private lateinit var dataSendHelper: TestDataSendHelper

    @Before
    fun setUp() {
        db = getTestDb()
        testClock = TestClock()
        testClock.now = Instant.parse("2025-01-01T10:00:00Z")
        dataSendHelper = TestDataSendHelper()
        dataSendHelper.sendSuccessful = false
        repository = ReferenceNoteRepository(db.referenceNoteDao(), testClock, dataSendHelper)
    }

    @Test
    fun `create trims inputs rejects blank topic or text and sets default timestamps and flags`() = runTest {
        // Blank topic/text
        assertNull(repository.create("   ", "Some text"))
        assertNull(repository.create("Topic", "   "))

        // Valid create
        val note = repository.create("  Gift Ideas  ", "  Buy a book  ")
        assertNotNull(note)
        requireNotNull(note)
        assertEquals("Gift Ideas", note.topic)
        assertEquals("Buy a book", note.text)
        assertEquals(Instant.parse("2025-01-01T10:00:00Z"), note.createdAt)
        assertEquals(Instant.parse("2025-01-01T10:00:00Z"), note.updatedAt)
        assertFalse(note.deleted)
        assertFalse(note.uploaded)

        val active = repository.observeActive().first()
        assertEquals(listOf(note), active)
    }

    @Test
    fun `create reuses existing active Topic casing when matched case-insensitively`() = runTest {
        val note1 = repository.create("Gift ideas", "Item 1")!!
        assertEquals("Gift ideas", note1.topic)

        val note2 = repository.create("  GIFT IDEAS  ", "Item 2")!!
        assertEquals("Gift ideas", note2.topic)
    }

    @Test
    fun `update preserves createdAt bumps updatedAt sets uploaded false and rejects blank inputs or missing deleted rows`() = runTest {
        val note = repository.create("Topic", "Text 1")!!

        // Advance clock
        testClock.now = Instant.parse("2025-01-01T11:00:00Z")

        // Reject blank
        assertNull(repository.update(note.id, "   ", "New text"))
        assertNull(repository.update(note.id, "Topic", "   "))

        // Reject missing
        assertNull(repository.update("missing-id", "Topic", "New text"))

        // Successful update
        val updated = repository.update(note.id, "Topic", "Updated text")
        assertNotNull(updated)
        requireNotNull(updated)
        assertEquals(note.id, updated.id)
        assertEquals("Updated text", updated.text)
        assertEquals(note.createdAt, updated.createdAt)
        assertEquals(Instant.parse("2025-01-01T11:00:00Z"), updated.updatedAt)
        assertFalse(updated.deleted)
        assertFalse(updated.uploaded)

        // Delete note, then verify update fails on deleted row
        repository.delete(note.id)
        assertNull(repository.update(note.id, "Topic", "Another edit"))
    }

    @Test
    fun `update on sole note of Topic allows changing its casing but reuses existing Topic casing when another note exists`() = runTest {
        // Sole note: can change casing
        val note1 = repository.create("gift ideas", "Item 1")!!
        val updated1 = repository.update(note1.id, "Gift Ideas", "Item 1 updated")!!
        assertEquals("Gift Ideas", updated1.topic)

        // Add second note with topic "Books"
        val note2 = repository.create("Books", "Book 1")!!
        assertEquals("Books", note2.topic)

        // Updating note2 topic to "gift ideas" reuses note1's existing casing "Gift Ideas"
        val updated2 = repository.update(note2.id, "gift ideas", "Book 1 updated")!!
        assertEquals("Gift Ideas", updated2.topic)
    }

    @Test
    fun `delete creates tombstone stays present in getByIds and getNotUploaded disappears from active and observeTopics and no-ops on missing or deleted`() = runTest {
        val note = repository.create("Topic", "Text")!!

        testClock.now = Instant.parse("2025-01-01T12:00:00Z")
        val deletedSuccess = repository.delete(note.id)
        assertTrue(deletedSuccess)

        // Second delete fails (no-op)
        assertFalse(repository.delete(note.id))

        // Delete missing fails (no-op)
        assertFalse(repository.delete("non-existent-id"))

        // Disappears from active queries and observeTopics
        val active = repository.observeActive().first()
        assertTrue(active.isEmpty())

        val topics = repository.observeTopics().first()
        assertTrue(topics.isEmpty())

        // Preserved in getByIds and getNotUploaded as soft-delete tombstone
        val dao = db.referenceNoteDao()
        val byIds = dao.getByIds(listOf(note.id))
        assertEquals(1, byIds.size)
        assertTrue(byIds[0].deleted)
        assertFalse(byIds[0].uploaded)
        assertEquals(Instant.parse("2025-01-01T12:00:00Z"), byIds[0].updatedAt)

        val notUploaded = dao.getNotUploaded()
        assertEquals(1, notUploaded.size)
        assertEquals(note.id, notUploaded[0].id)
    }

    @Test
    fun `deleting last active note in Topic removes Topic from observeGroups and observeTopics`() = runTest {
        val note1 = repository.create("Topic A", "Text 1")!!
        repository.create("Topic B", "Text 2")!!

        assertEquals(listOf("Topic A", "Topic B"), repository.observeTopics().first())
        assertEquals(2, repository.observeGroups().first().size)

        repository.delete(note1.id)

        assertEquals(listOf("Topic B"), repository.observeTopics().first())
        val groups = repository.observeGroups().first()
        assertEquals(1, groups.size)
        assertEquals("Topic B", groups[0].topic)
    }

    @Test
    fun `canonical ordering sorts Topics alphabetically case-insensitive and notes within Topic by createdAt asc then id asc`() = runTest {
        testClock.now = Instant.parse("2025-01-01T10:00:00Z")
        val noteB1 = repository.create("banana", "Banana item 1")!!

        testClock.now = Instant.parse("2025-01-01T11:00:00Z")
        val noteA2 = repository.create("Apple", "Apple item 2")!!

        testClock.now = Instant.parse("2025-01-01T09:00:00Z")
        val noteA1 = repository.create("Apple", "Apple item 1")!!

        // Topics should be sorted: "Apple", "banana" (case-insensitive alphabetical)
        val topics = repository.observeTopics().first()
        assertEquals(listOf("Apple", "banana"), topics)

        // Groups: Apple group should have noteA1 (09:00), noteA2 (11:00)
        val groups = repository.observeGroups().first()
        assertEquals(2, groups.size)

        assertEquals("Apple", groups[0].topic)
        assertEquals(listOf(noteA1.id, noteA2.id), groups[0].notes.map { it.id })

        assertEquals("banana", groups[1].topic)
        assertEquals(listOf(noteB1.id), groups[1].notes.map { it.id })
    }

    @Test
    fun `renameTopic rejects blank newTopic or exact match and returns 0`() = runTest {
        repository.create("Gift Ideas", "Book")

        // Blank newTopic
        assertEquals(0, repository.renameTopic("Gift Ideas", "   "))

        // Exact match
        assertEquals(0, repository.renameTopic("Gift Ideas", "Gift Ideas"))

        // Non-existent oldTopic
        assertEquals(0, repository.renameTopic("NonExistent", "New Topic"))
    }

    @Test
    fun `renameTopic handles standard rename and updates all affected notes`() = runTest {
        testClock.now = Instant.parse("2025-01-01T10:00:00Z")
        val note1 = repository.create("Gift Ideas", "Book")!!
        val note2 = repository.create("Gift Ideas", "Watch")!!

        testClock.now = Instant.parse("2025-01-01T12:00:00Z")
        val updatedCount = repository.renameTopic("Gift Ideas", "Presents")
        assertEquals(2, updatedCount)

        val topics = repository.observeTopics().first()
        assertEquals(listOf("Presents"), topics)

        val active = repository.observeActive().first()
        assertEquals(2, active.size)
        assertTrue(active.all { it.topic == "Presents" })
        assertTrue(active.all { it.updatedAt == Instant.parse("2025-01-01T12:00:00Z") })
        assertTrue(active.all { !it.uploaded })
        assertEquals(note1.createdAt, active.first { it.id == note1.id }.createdAt)
        assertEquals(note2.createdAt, active.first { it.id == note2.id }.createdAt)
    }

    @Test
    fun `renameTopic handles case-only recase`() = runTest {
        repository.create("gift ideas", "Book")!!

        val updatedCount = repository.renameTopic("gift ideas", "Gift Ideas")
        assertEquals(1, updatedCount)

        val topics = repository.observeTopics().first()
        assertEquals(listOf("Gift Ideas"), topics)
    }

    @Test
    fun `renameTopic merges into existing Topic reusing canonical casing of target`() = runTest {
        repository.create("Gifts", "Watch")!!
        repository.create("Gift Ideas", "Book")!!

        val updatedCount = repository.renameTopic("Gift Ideas", "gifts")
        assertEquals(1, updatedCount)

        val topics = repository.observeTopics().first()
        assertEquals(listOf("Gifts"), topics)

        val groups = repository.observeGroups().first()
        assertEquals(1, groups.size)
        assertEquals("Gifts", groups[0].topic)
        assertEquals(2, groups[0].notes.size)
    }

    @Test
    fun `create update delete renameTopic attempt upload and mark uploaded on send success`() = runTest {
        dataSendHelper.sendSuccessful = true

        // Create
        val note = repository.create("Topic 1", "Text 1")!!
        assertEquals(1, dataSendHelper.sendReferenceNotesCallCount)
        assertEquals(listOf(note.id), dataSendHelper.referenceNotesSent.map { it.id })
        val dbNote1 = db.referenceNoteDao().getById(note.id)!!
        assertTrue(dbNote1.uploaded)

        // Update
        repository.update(note.id, "Topic 1", "Updated Text")!!
        assertEquals(2, dataSendHelper.sendReferenceNotesCallCount)
        val dbNote2 = db.referenceNoteDao().getById(note.id)!!
        assertTrue(dbNote2.uploaded)

        // Rename Topic
        repository.renameTopic("Topic 1", "New Topic")
        assertEquals(3, dataSendHelper.sendReferenceNotesCallCount)
        val dbNote3 = db.referenceNoteDao().getById(note.id)!!
        assertTrue(dbNote3.uploaded)

        // Delete
        repository.delete(note.id)
        assertEquals(4, dataSendHelper.sendReferenceNotesCallCount)
        val dbNote4 = db.referenceNoteDao().getById(note.id)!!
        assertTrue(dbNote4.uploaded)
        assertTrue(dbNote4.deleted)
    }

    @Test
    fun `uploadAll sends all unuploaded rows and marks uploaded on success`() = runTest {
        dataSendHelper.sendSuccessful = false
        val note1 = repository.create("Topic 1", "Text 1")!!
        val dbNote1 = db.referenceNoteDao().getById(note1.id)!!
        assertFalse(dbNote1.uploaded)

        // Fix send status and uploadAll
        dataSendHelper.sendSuccessful = true
        repository.uploadAll()

        val dbNote2 = db.referenceNoteDao().getById(note1.id)!!
        assertTrue(dbNote2.uploaded)
    }

    @Test
    fun `uploadAll does not mark note uploaded if updatedAt changed concurrently`() = runTest {
        dataSendHelper.sendSuccessful = false
        val note = repository.create("Topic 1", "Text 1")!!

        val dao = db.referenceNoteDao()
        val newerTime = Instant.parse("2025-01-01T15:00:00Z")
        dao.upsert(note.copy(updatedAt = newerTime, uploaded = false))

        val count = dao.markUploadedIfUnchanged(note.id, note.updatedAt)
        assertEquals(0, count)

        val afterUpload = dao.getById(note.id)!!
        assertFalse(afterUpload.uploaded)
        assertEquals(newerTime, afterUpload.updatedAt)
    }

    @Test
    fun `handlePayload inserts missing remote note with uploaded true`() = runTest {
        val now = Instant.parse("2025-01-01T10:00:00Z")
        val remoteNote = ReferenceNote(
            id = "remote-1",
            topic = "Remote Topic",
            text = "Remote Text",
            createdAt = now,
            updatedAt = now,
            deleted = false,
            uploaded = false,
        )

        repository.handlePayload(Entity.ReferenceNotes(data = listOf(remoteNote)))

        val local = db.referenceNoteDao().getById("remote-1")
        assertNotNull(local)
        requireNotNull(local)
        assertEquals("Remote Topic", local.topic)
        assertEquals("Remote Text", local.text)
        assertTrue(local.uploaded)
    }

    @Test
    fun `handlePayload newer remote edit overwrites older local edit`() = runTest {
        dataSendHelper.sendSuccessful = false
        testClock.now = Instant.parse("2025-01-01T10:00:00Z")
        val localNote = repository.create("Topic", "Local Text")!!

        val newerRemote = localNote.copy(
            text = "Remote Updated Text",
            updatedAt = Instant.parse("2025-01-01T11:00:00Z"),
            uploaded = false,
        )

        repository.handlePayload(Entity.ReferenceNotes(data = listOf(newerRemote)))

        val result = db.referenceNoteDao().getById(localNote.id)!!
        assertEquals("Remote Updated Text", result.text)
        assertEquals(Instant.parse("2025-01-01T11:00:00Z"), result.updatedAt)
        assertTrue(result.uploaded)
    }

    @Test
    fun `handlePayload newer remote delete overwrites older local edit`() = runTest {
        testClock.now = Instant.parse("2025-01-01T10:00:00Z")
        val localNote = repository.create("Topic", "Local Text")!!

        val newerRemoteDelete = localNote.copy(
            deleted = true,
            updatedAt = Instant.parse("2025-01-01T11:00:00Z"),
        )

        repository.handlePayload(Entity.ReferenceNotes(data = listOf(newerRemoteDelete)))

        val result = db.referenceNoteDao().getById(localNote.id)!!
        assertTrue(result.deleted)
        assertTrue(result.uploaded)
    }

    @Test
    fun `handlePayload newer remote edit revives older local delete`() = runTest {
        testClock.now = Instant.parse("2025-01-01T10:00:00Z")
        val localNote = repository.create("Topic", "Local Text")!!

        testClock.now = Instant.parse("2025-01-01T11:00:00Z")
        repository.delete(localNote.id)

        val newerRemoteRevive = localNote.copy(
            text = "Revived Text",
            deleted = false,
            updatedAt = Instant.parse("2025-01-01T12:00:00Z"),
        )

        repository.handlePayload(Entity.ReferenceNotes(data = listOf(newerRemoteRevive)))

        val result = db.referenceNoteDao().getById(localNote.id)!!
        assertFalse(result.deleted)
        assertEquals("Revived Text", result.text)
        assertTrue(result.uploaded)
    }

    @Test
    fun `handlePayload older remote edit against newer local edit keeps local intact and pushes local winner`() = runTest {
        dataSendHelper.sendSuccessful = true
        testClock.now = Instant.parse("2025-01-01T12:00:00Z")
        val localNote = repository.create("Topic", "Newer Local Text")!!

        // Clear send tracking
        dataSendHelper.sendReferenceNotesCallCount = 0
        dataSendHelper.referenceNotesSent.clear()

        val olderRemote = localNote.copy(
            text = "Older Remote Text",
            updatedAt = Instant.parse("2025-01-01T10:00:00Z"),
        )

        repository.handlePayload(Entity.ReferenceNotes(data = listOf(olderRemote)))

        val result = db.referenceNoteDao().getById(localNote.id)!!
        assertEquals("Newer Local Text", result.text)
        assertEquals(Instant.parse("2025-01-01T12:00:00Z"), result.updatedAt)

        // Local winner pushed via uploadAll
        assertEquals(1, dataSendHelper.sendReferenceNotesCallCount)
        assertEquals(listOf(localNote.id), dataSendHelper.referenceNotesSent.map { it.id })
    }

    @Test
    fun `handlePayload equal updatedAt is strict no-op`() = runTest {
        dataSendHelper.sendSuccessful = true
        testClock.now = Instant.parse("2025-01-01T10:00:00Z")
        val localNote = repository.create("Topic", "Local Text")!!

        dataSendHelper.sendReferenceNotesCallCount = 0
        dataSendHelper.referenceNotesSent.clear()

        val equalRemote = localNote.copy(
            text = "Different text but same timestamp",
            updatedAt = Instant.parse("2025-01-01T10:00:00Z"),
        )

        repository.handlePayload(Entity.ReferenceNotes(data = listOf(equalRemote)))

        val result = db.referenceNoteDao().getById(localNote.id)!!
        assertEquals("Local Text", result.text)
        assertEquals(0, dataSendHelper.sendReferenceNotesCallCount)
    }
}
