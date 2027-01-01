package com.ramitsuri.notificationjournal.core.repository

import app.cash.turbine.test
import com.ramitsuri.notificationjournal.core.model.ForceUploadAllStatus
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.model.sync.Entity
import com.ramitsuri.notificationjournal.core.model.sync.Sender
import com.ramitsuri.notificationjournal.core.utils.BaseTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalRepositoryTest : BaseTest() {
    @Test
    fun sendsEntriesAsExpected() =
        runTest {
            dataSendHelper.sendSuccessful = true
            val entry = journalEntry().copy(id = "1", replacesLocal = true)
            repository.upload(
                listOf(
                    entry,
                ),
            )

            assertEquals(listOf(entry), dataSendHelper.entriesSent)
        }

    @Test
    fun shouldSaveWithReplacesLocalFalseIfSent() =
        runTest {
            dataSendHelper.sendSuccessful = true
            val entry = journalEntry().copy(id = "1", replacesLocal = true)
            db.journalEntryDao().insert(
                listOf(
                    entry,
                ),
            )
            repository.upload(
                listOf(
                    entry,
                ),
            )

            assertFalse(
                db
                    .journalEntryDao()
                    .getAll()
                    .first()
                    .replacesLocal,
            )
        }

    @Test
    fun shouldSaveWithReplacesLocalOriginalIfNotSent() =
        runTest {
            dataSendHelper.sendSuccessful = false
            val entries =
                listOf(
                    journalEntry().copy(id = "1", replacesLocal = true),
                    journalEntry().copy(id = "2", replacesLocal = false),
                )
            db.journalEntryDao().insert(entries)
            repository.upload(entries)

            val entriesFromDb = db.journalEntryDao().getAll()
            assertTrue(entriesFromDb.first { it.id == "1" }.replacesLocal)
            assertFalse(entriesFromDb.first { it.id == "2" }.replacesLocal)
        }

    @Test
    fun shouldReplaceExistingIfReplacesLocalTrue() =
        runTest {
            db.journalEntryDao().insert(
                listOf(
                    journalEntry().copy(id = "1", text = "one"),
                ),
            )
            repository.handlePayload(
                Entity.Entries(
                    sender = Sender(name = "name", id = "id"),
                    data =
                        listOf(
                            journalEntry().copy(id = "1", text = "one-corrected", replacesLocal = true),
                        ),
                ),
            )
            val entries = db.journalEntryDao().getAll()
            assertEquals(1, entries.size)
            assertEquals("one-corrected", entries.first().text)
        }

    @Test
    fun shouldCreateConflictIfReplacesLocalFalseAndContentDifferent() =
        runTest {
            db.journalEntryDao().insert(
                listOf(
                    journalEntry().copy(id = "1", text = "one"),
                ),
            )
            repository.handlePayload(
                Entity.Entries(
                    sender = Sender(name = "name", id = "id"),
                    data =
                        listOf(
                            journalEntry().copy(id = "1", text = "one-corrected", replacesLocal = false),
                        ),
                ),
            )
            val entries = db.journalEntryDao().getAll()
            assertEquals(1, entries.size)
            assertEquals("one", entries.first().text)

            val conflicts = db.entryConflictDao().getFlow().first()
            assertEquals(1, conflicts.size)
            assertEquals("one-corrected", conflicts.first().text)
            assertEquals("1", conflicts.first().entryId)
        }

    @Test
    fun shouldNotCreateConflictIfReplacesLocalFalseAndContentSame() =
        runTest {
            db.journalEntryDao().insert(
                listOf(
                    journalEntry().copy(id = "1", text = "one"),
                ),
            )
            repository.handlePayload(
                Entity.Entries(
                    sender = Sender(name = "name", id = "id"),
                    data =
                        listOf(
                            journalEntry().copy(id = "1", text = "one", replacesLocal = false),
                        ),
                ),
            )
            val entries = db.journalEntryDao().getAll()
            assertEquals(1, entries.size)
            assertEquals("one", entries.first().text)

            db.entryConflictDao().getFlow().test { expectNoEvents() }
        }

    @Test
    fun shouldCreateConflictIfReplacesLocalFalseAndContentDifferentAndUntagged() =
        runTest {
            db.journalEntryDao().insert(
                listOf(
                    journalEntry().copy(id = "1", text = "one"),
                ),
            )
            repository.handlePayload(
                Entity.Entries(
                    sender = Sender(name = "name", id = "id"),
                    data =
                        listOf(
                            journalEntry().copy(id = "1", text = "one-", replacesLocal = false),
                        ),
                ),
            )
            val entries = db.journalEntryDao().getAll()
            assertEquals(1, entries.size)
            assertEquals("one", entries.first().text)

            db.entryConflictDao().getFlow().test {
                val conflicts = awaitItem()
                assertEquals(1, conflicts.size)
                assertEquals("one-", conflicts.first().text)
                assertEquals("1", conflicts.first().entryId)
            }
        }

    @Test
    fun getSuggestions_matchesAllWordsRegardlessOfOrder() =
        runTest {
            val tag = "Health"
            val entries =
                listOf(
                    journalEntry().copy(id = "1", text = "Morning coffee at 7am", tag = tag),
                    journalEntry().copy(id = "2", text = "Evening coffee decaf", tag = tag),
                    journalEntry().copy(id = "3", text = "Morning walk in the park", tag = tag),
                    journalEntry().copy(id = "4", text = "Took vitamins in the morning with coffee", tag = tag),
                    journalEntry().copy(id = "5", text = "Coffee and morning walk", tag = "Personal"),
                )
            db.journalEntryDao().insert(entries)

            // Exact order "morning coffee"
            val inOrder = repository.getSuggestions("morning coffee", tag)
            assertEquals(listOf("Morning coffee at 7am", "Took vitamins in the morning with coffee"), inOrder)

            // Reverse order "coffee morning"
            val reverseOrder = repository.getSuggestions("coffee morning", tag)
            assertEquals(listOf("Morning coffee at 7am", "Took vitamins in the morning with coffee"), reverseOrder)

            // Multiple spaces between words
            val multipleSpaces = repository.getSuggestions("coffee   morning", tag)
            assertEquals(listOf("Morning coffee at 7am", "Took vitamins in the morning with coffee"), multipleSpaces)

            // Single word
            val singleWord = repository.getSuggestions("decaf", tag)
            assertEquals(listOf("Evening coffee decaf"), singleWord)

            // Exact entry text typed is excluded
            val exactMatch = repository.getSuggestions("Evening coffee decaf", tag)
            assertTrue(exactMatch.isEmpty())

            // No match
            val noMatch = repository.getSuggestions("tea morning", tag)
            assertTrue(noMatch.isEmpty())

            // Tag with no entries or NO_TAG
            val noTag = repository.getSuggestions("coffee", Tag.NO_TAG.value)
            assertTrue(noTag.isEmpty())
        }

    @Test
    fun upload_abortsRemainingChunksWhenSendFails() =
        runTest {
            dataSendHelper.sendSuccessful = false
            val entries =
                (1..25).map { index ->
                    journalEntry().copy(id = "$index", text = "Entry $index")
                }
            repository.upload(entries)

            assertEquals(1, dataSendHelper.sendEntriesCallCount)
        }

    @Test
    fun forceUploadAll_abortsRemainingDaysWhenSendFails() =
        runTest {
            val entries =
                listOf(
                    journalEntry().copy(id = "1", entryTime = LocalDateTime.parse("2024-12-01T10:00:00")),
                    journalEntry().copy(id = "2", entryTime = LocalDateTime.parse("2024-12-02T10:00:00")),
                    journalEntry().copy(id = "3", entryTime = LocalDateTime.parse("2024-12-03T10:00:00")),
                )
            db.journalEntryDao().insert(entries)

            dataSendHelper.sendSuccessful = false

            repository.forceUploadAll().test {
                assertEquals(ForceUploadAllStatus.Initial, awaitItem())
                val uploading = awaitItem() as ForceUploadAllStatus.Uploading
                assertEquals(0, uploading.uploadedDaysCount)
                assertEquals(3, uploading.failedDaysCount)
                assertEquals(3, uploading.totalToUploadDaysCount)

                val done = awaitItem() as ForceUploadAllStatus.Done
                assertEquals(0, done.uploadedDaysCount)
                assertEquals(3, done.failedDaysCount)
                assertEquals(3, done.totalToUploadDaysCount)
                awaitComplete()
            }

            assertEquals(1, dataSendHelper.clearDaysAndInsertEntriesCalls.size)
        }

    @Test
    fun uploadAll_retainsTombstonesAndMarksThemUploaded() =
        runTest {
            val entry1 = journalEntry().copy(id = "1", deleted = true, uploaded = false)
            val entry2 = journalEntry().copy(id = "2", deleted = false, uploaded = false)
            db.journalEntryDao().insert(listOf(entry1, entry2))

            dataSendHelper.sendSuccessful = true
            repository.uploadAll()

            val stored1 = db.journalEntryDao().get("1")!!
            val stored2 = db.journalEntryDao().get("2")!!
            assertTrue(stored1.deleted)
            assertTrue(stored1.uploaded)
            assertFalse(stored2.deleted)
            assertTrue(stored2.uploaded)
            assertEquals(listOf("1", "2"), dataSendHelper.entriesSent.map { it.id })
        }

    @Test
    fun delete_clearsExistingConflictsForEntry() =
        runTest {
            val entry = journalEntry().copy(id = "1", text = "local", uploaded = true)
            db.journalEntryDao().insert(entry)
            db.entryConflictDao().insert(
                com.ramitsuri.notificationjournal.core.model.EntryConflict(
                    entryId = "1",
                    entryTime = entry.entryTime,
                    text = "remote",
                    tag = entry.tag,
                    senderName = "Other",
                ),
            )

            repository.delete(entry)

            assertTrue(db.journalEntryDao().get("1")!!.deleted)
            assertTrue(db.entryConflictDao().getFlow().first().isEmpty())
        }

    @Test
    fun handlePayload_remoteDeleteWinsOverLiveLocalEntryWithEditsAndClearsConflicts() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val local =
                journalEntry().copy(
                    id = "1",
                    entryTime = date,
                    text = "edited locally",
                    tag = "Work",
                    reconciled = true,
                    uploaded = false,
                )
            val sibling =
                journalEntry().copy(
                    id = "2",
                    entryTime = date,
                    text = "sibling",
                    tag = "Work",
                    reconciled = true,
                    uploaded = true,
                )
            db.journalEntryDao().insert(listOf(local, sibling))
            db.entryConflictDao().insert(
                com.ramitsuri.notificationjournal.core.model.EntryConflict(
                    entryId = "1",
                    entryTime = date,
                    text = "conflicting",
                    tag = "Personal",
                    senderName = "Other",
                ),
            )

            val shouldPush =
                repository.handlePayload(
                    Entity.Entries(
                        sender = Sender(name = "Other", id = "other"),
                        data =
                            listOf(
                                local.copy(text = "old text", tag = "Personal", deleted = true, uploaded = false),
                            ),
                    ),
                )

            assertFalse(shouldPush)
            val updatedLocal = db.journalEntryDao().get("1")!!
            assertTrue(updatedLocal.deleted)
            assertTrue(updatedLocal.uploaded)
            assertTrue(db.entryConflictDao().getFlow().first().isEmpty())
            val updatedSibling = db.journalEntryDao().get("2")!!
            assertFalse(updatedSibling.reconciled)
            assertFalse(updatedSibling.uploaded)
        }

    @Test
    fun handlePayload_remoteDeleteForUnknownEntryStoresTombstone() =
        runTest {
            val remoteDelete = journalEntry().copy(id = "missing-1", deleted = true, uploaded = false)
            db.entryConflictDao().insert(
                com.ramitsuri.notificationjournal.core.model.EntryConflict(
                    entryId = "missing-1",
                    entryTime = remoteDelete.entryTime,
                    text = remoteDelete.text,
                    tag = remoteDelete.tag,
                    senderName = "Other",
                ),
            )

            val shouldPush =
                repository.handlePayload(
                    Entity.Entries(
                        sender = Sender(name = "Other", id = "other"),
                        data = listOf(remoteDelete),
                    ),
                )

            assertFalse(shouldPush)
            val stored = db.journalEntryDao().get("missing-1")!!
            assertTrue(stored.deleted)
            assertTrue(stored.uploaded)
            assertTrue(db.entryConflictDao().getFlow().first().isEmpty())
        }

    @Test
    fun handlePayload_localTombstoneBeatsIncomingLiveEntryAndRequestsPush() =
        runTest {
            val tombstone =
                journalEntry().copy(
                    id = "1",
                    text = "original",
                    tag = Tag.NO_TAG.value,
                    deleted = true,
                    uploaded = true,
                )
            db.journalEntryDao().insert(tombstone)

            val incomingCases =
                listOf(
                    tombstone.copy(deleted = false),
                    tombstone.copy(text = "edited remotely", deleted = false),
                    tombstone.copy(tag = "Work", deleted = false),
                    tombstone.copy(text = "force replace", deleted = false, replacesLocal = true),
                )

            incomingCases.forEach { incoming ->
                db.journalEntryDao().upsert(tombstone)
                val shouldPush =
                    repository.handlePayload(
                        Entity.Entries(
                            sender = Sender(name = "Other", id = "other"),
                            data = listOf(incoming),
                        ),
                    )
                assertTrue(shouldPush)
                val stored = db.journalEntryDao().get("1")!!
                assertTrue(stored.deleted)
                assertFalse(stored.uploaded)
                assertTrue(db.entryConflictDao().getFlow().first().isEmpty())
            }
        }

    @Test
    fun handlePayload_remoteDeleteMarksPendingLocalTombstoneUploaded() =
        runTest {
            val tombstone = journalEntry().copy(id = "1", deleted = true, uploaded = false)
            db.journalEntryDao().insert(tombstone)

            val shouldPush =
                repository.handlePayload(
                    Entity.Entries(
                        sender = Sender(name = "Other", id = "other"),
                        data = listOf(tombstone),
                    ),
                )

            assertFalse(shouldPush)
            val stored = db.journalEntryDao().get("1")!!
            assertTrue(stored.deleted)
            assertTrue(stored.uploaded)
        }

    @Test
    fun handleWorkPayload_doesNotResurrectLocallyDeletedEntry() =
        runTest {
            val tombstone = journalEntry().copy(id = "work-1", deleted = true, uploaded = true)
            db.journalEntryDao().insert(tombstone)

            repository.handleWorkPayload(
                workPayload(tombstone.copy(text = "stale live", deleted = false)),
            )

            val stored = db.journalEntryDao().get("work-1")!!
            assertTrue(stored.deleted)
            assertTrue(stored.uploaded)
            assertEquals("Test", stored.text)
        }

    @Test
    fun uploadForDateAndTag_includePendingTombstonesOnly() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val otherDate = LocalDateTime.parse("2025-01-08T09:00:00")
            val liveWork = journalEntry().copy(id = "live-work", entryTime = date, tag = "Work", deleted = false, uploaded = true)
            val pendingDeletedWork = journalEntry().copy(id = "del-work", entryTime = date, tag = "Work", deleted = true, uploaded = false)
            val uploadedDeletedWork = journalEntry().copy(id = "old-del-work", entryTime = date, tag = "Work", deleted = true, uploaded = true)
            val pendingDeletedHealth = journalEntry().copy(id = "del-health", entryTime = date, tag = "Health", deleted = true, uploaded = false)
            val otherDayEntry = journalEntry().copy(id = "other", entryTime = otherDate, tag = "Work", deleted = true, uploaded = false)
            db.journalEntryDao().insert(
                listOf(liveWork, pendingDeletedWork, uploadedDeletedWork, pendingDeletedHealth, otherDayEntry),
            )

            dataSendHelper.sendSuccessful = true
            repository.uploadForDateAndTag(date.date, "Work")
            assertEquals(setOf("live-work", "del-work"), dataSendHelper.entriesSent.map { it.id }.toSet())
            assertTrue(db.journalEntryDao().get("del-work")!!.uploaded)

            dataSendHelper.entriesSent.clear()
            repository.uploadForDate(date.date)
            assertEquals(setOf("live-work", "del-health"), dataSendHelper.entriesSent.map { it.id }.toSet())
            assertTrue(db.journalEntryDao().get("del-health")!!.uploaded)
        }

    @Test
    fun upload_doesNotOverwriteConcurrentDeleteWhileAwaitingAck() =
        runTest {
            val original = journalEntry().copy(id = "1", text = "original", deleted = false, uploaded = false)
            db.journalEntryDao().insert(original)

            val gatedRepository =
                JournalRepository(
                    dao = db.journalEntryDao(),
                    conflictDao = db.entryConflictDao(),
                    dataSendHelper =
                        object : com.ramitsuri.notificationjournal.core.network.DataSendHelper by dataSendHelper {
                            override suspend fun sendEntries(entries: List<JournalEntry>): Boolean {
                                // Simulate local delete landing while upload is awaiting ACK
                                db.journalEntryDao().upsert(original.copy(deleted = true, uploaded = false))
                                return true
                            }
                        },
                    prefManager = prefManager,
                )

            gatedRepository.upload(listOf(original))

            val stored = db.journalEntryDao().get("1")!!
            assertTrue(stored.deleted)
            assertFalse(stored.uploaded)
        }

    @Test
    fun statsAndEntryTags_excludeDeletedTombstones() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val live = journalEntry().copy(id = "1", entryTime = date, tag = "Work", deleted = false, uploaded = true)
            val deleted = journalEntry().copy(id = "2", entryTime = date, tag = "GhostTag", deleted = true, uploaded = true)
            db.journalEntryDao().insert(listOf(live, deleted))

            val stats = repository.getStats()
            assertEquals("1", stats.all.entries)
            assertEquals("1", stats.uploadedAndNotReconciled.entries)
            assertEquals(listOf("Work"), repository.getEntryTags().first())
        }

    @Test
    fun forceUploadAll_includesDatesWithOnlyTombstonesAndMarksPendingTombstonesUploaded() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val tombstone = journalEntry().copy(id = "1", entryTime = date, deleted = true, uploaded = false)
            db.journalEntryDao().insert(tombstone)

            dataSendHelper.sendSuccessful = true
            repository.forceUploadAll().test {
                assertEquals(ForceUploadAllStatus.Initial, awaitItem())
                awaitItem() // Uploading
                val done = awaitItem() as ForceUploadAllStatus.Done
                assertEquals(1, done.uploadedDaysCount)
                assertEquals(1, done.totalToUploadDaysCount)
                awaitComplete()
            }

            assertEquals(listOf(listOf(date.date)), dataSendHelper.clearDaysAndInsertEntriesCalls)
            assertEquals(listOf("1"), dataSendHelper.clearDaysAndInsertEntriesSent.map { it.id })
            assertTrue(dataSendHelper.clearDaysAndInsertEntriesSent.first().deleted)
            val stored = db.journalEntryDao().get("1")!!
            assertTrue(stored.deleted)
            assertTrue(stored.uploaded)
        }

    @Test
    fun clearDaysAndInsert_remotePreservesTombstonesAndRequestsPushForResurrectionAttempt() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val uploadedTombstone = journalEntry().copy(id = "t-uploaded", entryTime = date, deleted = true, uploaded = true)
            val pendingTombstone = journalEntry().copy(id = "t-pending", entryTime = date, deleted = true, uploaded = false)
            val liveOld = journalEntry().copy(id = "old-live", entryTime = date, deleted = false, uploaded = true)
            db.journalEntryDao().insert(listOf(uploadedTombstone, pendingTombstone, liveOld))

            val incomingLive = journalEntry().copy(id = "new-live", entryTime = date, text = "new", deleted = false)
            val incomingResurrection = uploadedTombstone.copy(text = "stale live", deleted = false)
            val incomingDelete = journalEntry().copy(id = "remote-del", entryTime = date, deleted = true)

            val shouldPush =
                repository.clearDaysAndInsert(
                    days = listOf(date.date),
                    entries = listOf(incomingLive, incomingResurrection, incomingDelete),
                    uploadEntries = false,
                )

            assertTrue(shouldPush)
            // Removed live entry is gone
            org.junit.Assert.assertNull(db.journalEntryDao().get("old-live"))
            // Incoming live and delete are saved as uploaded
            assertFalse(db.journalEntryDao().get("new-live")!!.deleted)
            assertTrue(db.journalEntryDao().get("new-live")!!.uploaded)
            assertTrue(db.journalEntryDao().get("remote-del")!!.deleted)
            assertTrue(db.journalEntryDao().get("remote-del")!!.uploaded)
            // Pending local tombstone survives untouched
            assertTrue(db.journalEntryDao().get("t-pending")!!.deleted)
            assertFalse(db.journalEntryDao().get("t-pending")!!.uploaded)
            // Uploaded tombstone beats stale incoming live entry and is queued to push back
            assertTrue(db.journalEntryDao().get("t-uploaded")!!.deleted)
            assertFalse(db.journalEntryDao().get("t-uploaded")!!.uploaded)
        }

    @Test
    fun clearDaysAndInsert_uploadFailedDoesNotMarkMatchingLocalTombstoneUploaded() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val pendingTombstone = journalEntry().copy(id = "t-pending", entryTime = date, deleted = true, uploaded = false)
            db.journalEntryDao().insert(pendingTombstone)
            dataSendHelper.sendSuccessful = false

            repository.clearDaysAndInsert(
                days = listOf(date.date),
                entries = listOf(pendingTombstone),
                uploadEntries = true,
            )

            val stored = db.journalEntryDao().get("t-pending")!!
            assertTrue(stored.deleted)
            assertFalse(stored.uploaded)
        }

    @Test
    fun update_doesNotResurrectLocallyDeletedEntry() =
        runTest {
            val tombstone = journalEntry().copy(id = "1", text = "old", deleted = true, uploaded = true)
            db.journalEntryDao().insert(tombstone)

            repository.update(tombstone.copy(text = "stale edit", deleted = false))

            val stored = db.journalEntryDao().get("1")!!
            assertTrue(stored.deleted)
            assertTrue(stored.uploaded)
            assertEquals("old", stored.text)
        }

    @Test
    fun resolveConflict_doesNotResurrectOrSendWhenEntryDeletedConcurrently() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val staleEntry = journalEntry().copy(id = "1", entryTime = date, text = "local", deleted = false)
            val conflict =
                com.ramitsuri.notificationjournal.core.model.EntryConflict(
                    entryId = "1",
                    entryTime = date,
                    text = "remote",
                    tag = "Work",
                    senderName = "Other",
                )
            db.journalEntryDao().insert(staleEntry.copy(deleted = true, uploaded = true))
            db.entryConflictDao().insert(conflict)
            dataSendHelper.sendSuccessful = true

            // Keep local branch
            repository.resolveConflict(staleEntry, selectedConflict = null)
            assertTrue(db.journalEntryDao().get("1")!!.deleted)
            assertTrue(db.entryConflictDao().getFlow().first().isEmpty())
            assertTrue(dataSendHelper.entriesSent.isEmpty())

            // Pick conflict branch
            db.entryConflictDao().insert(conflict)
            repository.resolveConflict(staleEntry, selectedConflict = conflict)
            assertTrue(db.journalEntryDao().get("1")!!.deleted)
            assertTrue(db.entryConflictDao().getFlow().first().isEmpty())
            assertTrue(dataSendHelper.entriesSent.isEmpty())
        }

    @Test
    fun handleWorkPayload_remoteDeleteClearsConflictsAndUnreconcilesDate() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val local = journalEntry().copy(id = "work-1", entryTime = date, reconciled = true, uploaded = true)
            val sibling = journalEntry().copy(id = "work-2", entryTime = date, reconciled = true, uploaded = true)
            db.journalEntryDao().insert(listOf(local, sibling))
            db.entryConflictDao().insert(
                com.ramitsuri.notificationjournal.core.model.EntryConflict(
                    entryId = "work-1",
                    entryTime = date,
                    text = "conflict",
                    tag = "Work",
                    senderName = "Other",
                ),
            )

            repository.handleWorkPayload(workPayload(local.copy(deleted = true)))

            val stored = db.journalEntryDao().get("work-1")!!
            assertTrue(stored.deleted)
            assertFalse(stored.uploaded)
            assertTrue(db.entryConflictDao().getFlow().first().isEmpty())
            val storedSibling = db.journalEntryDao().get("work-2")!!
            assertFalse(storedSibling.reconciled)
            assertFalse(storedSibling.uploaded)
        }

    @Test
    fun handlePayload_deduplicatesBatchPreferringDeletedWithoutExtraPush() =
        runTest {
            val live = journalEntry().copy(id = "1", text = "live", deleted = false, uploaded = true)
            db.journalEntryDao().insert(live)

            val shouldPush =
                repository.handlePayload(
                    Entity.Entries(
                        sender = Sender(name = "Other", id = "other"),
                        data =
                            listOf(
                                live.copy(deleted = true),
                                live.copy(text = "trailing stale live", deleted = false),
                            ),
                    ),
                )

            assertFalse(shouldPush)
            val stored = db.journalEntryDao().get("1")!!
            assertTrue(stored.deleted)
            assertTrue(stored.uploaded)
        }

    @Test
    fun upload_failedResendDoesNotFlipAlreadyUploadedEntryToNotUploaded() =
        runTest {
            val uploaded = journalEntry().copy(id = "1", deleted = false, uploaded = true)
            db.journalEntryDao().insert(uploaded)
            dataSendHelper.sendSuccessful = false

            repository.upload(listOf(uploaded))

            assertTrue(db.journalEntryDao().get("1")!!.uploaded)
        }

    @Test
    fun handlePayload_conflictIdempotency() =
        runTest {
            db.journalEntryDao().insert(
                listOf(
                    journalEntry().copy(id = "1", text = "original"),
                ),
            )
            val conflictPayload =
                Entity.Entries(
                    sender = Sender(name = "name", id = "id"),
                    data =
                        listOf(
                            journalEntry().copy(id = "1", text = "conflicting", replacesLocal = false),
                        ),
                )

            // Deliver first time
            repository.handlePayload(conflictPayload)
            val conflictsFirst = db.entryConflictDao().getFlow().first()
            assertEquals(1, conflictsFirst.size)

            // Deliver second time (re-delivery)
            repository.handlePayload(conflictPayload)
            val conflictsSecond = db.entryConflictDao().getFlow().first()
            assertEquals(1, conflictsSecond.size)
            assertEquals("conflicting", conflictsSecond.first().text)
        }

    @Test
    fun handleWorkPayload_savesEntriesWithUploadedFalseAndReplacesLocalFalse() =
        runTest {
            val payload =
                workPayload(
                    journalEntry().copy(
                        id = "work-1",
                        text = "Work entry 1",
                        uploaded = true,
                        replacesLocal = true,
                    ),
                    journalEntry().copy(
                        id = "work-2",
                        text = "Work entry 2",
                        uploaded = true,
                        replacesLocal = false,
                    ),
                )

            repository.handleWorkPayload(payload)

            val entry1 = repository.get("work-1")
            val entry2 = repository.get("work-2")

            org.junit.Assert.assertNotNull(entry1)
            org.junit.Assert.assertNotNull(entry2)
            assertFalse(entry1!!.uploaded)
            assertFalse(entry1.replacesLocal)
            assertEquals("Work entry 1", entry1.text)
            assertFalse(entry2!!.uploaded)
            assertFalse(entry2.replacesLocal)
            assertEquals("Work entry 2", entry2.text)
        }

    @Test
    fun handleWorkPayload_entriesReturnedByGetForUploadAndScheduledForSync() =
        runTest {
            val payload =
                workPayload(
                    journalEntry().copy(id = "work-1", text = "Work note"),
                )

            repository.handleWorkPayload(payload)

            val forUpload = repository.getForUpload()
            assertEquals(1, forUpload.size)
            assertEquals("work-1", forUpload.first().id)
            assertFalse(forUpload.first().uploaded)

            dataSendHelper.sendSuccessful = true
            repository.uploadAll()

            assertEquals(listOf("work-1"), dataSendHelper.entriesSent.map { it.id })
            assertTrue(repository.get("work-1")!!.uploaded)
        }

    @Test
    fun getNotReconciledDateWithCountsFlow_entriesCountReflectsAllNonDeletedEntriesAndUpdatesReactively() =
        runTest {
            val date1 = LocalDateTime.parse("2025-01-06T10:00:00")
            val date2 = LocalDateTime.parse("2025-01-07T10:00:00")

            val entry1 = journalEntry().copy(id = "1", entryTime = date1, tag = "Health")
            val entry2 = journalEntry().copy(id = "2", entryTime = date1, tag = Tag.NO_TAG.value)
            val entryDeleted = journalEntry().copy(id = "3", entryTime = date1, tag = "Health", deleted = true)
            val entry3 = journalEntry().copy(id = "4", entryTime = date2, tag = "Work")

            db.journalEntryDao().insert(listOf(entry1, entry2, entryDeleted, entry3))

            repository.getNotReconciledDateWithCountsFlow().test {
                val initialList = awaitItem()
                assertEquals(2, initialList.size)

                val day1 = initialList.first { it.date == date1.date }
                assertEquals(2, day1.entriesCount)
                assertEquals(1, day1.untaggedCount)

                val day2 = initialList.first { it.date == date2.date }
                assertEquals(1, day2.entriesCount)
                assertEquals(0, day2.untaggedCount)

                val newEntry = journalEntry().copy(id = "5", entryTime = date1, tag = "Personal")
                db.journalEntryDao().insert(listOf(newEntry))

                val updatedList = awaitItem()
                val updatedDay1 = updatedList.first { it.date == date1.date }
                assertEquals(3, updatedDay1.entriesCount)

                db.journalEntryDao().update(listOf(entry1.copy(deleted = true)))

                val afterDeleteList = awaitItem()
                val afterDeleteDay1 = afterDeleteList.first { it.date == date1.date }
                assertEquals(2, afterDeleteDay1.entriesCount)
            }
        }

    @Test
    fun markUnreconciledMarksNonDeletedEntriesForDateAsUnreconciled() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val entry1 = journalEntry().copy(id = "1", entryTime = date, reconciled = true, uploaded = true)
            val entry2 = journalEntry().copy(id = "2", entryTime = date, reconciled = true, uploaded = true)
            db.journalEntryDao().insert(listOf(entry1, entry2))

            assertTrue(repository.getNotReconciledDatesFlow().first().isEmpty())

            repository.markUnreconciled(date.date)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first()
            assertEquals(listOf(date.date), notReconciledDates)
            val entriesFromDb = db.journalEntryDao().getAll()
            assertEquals(2, entriesFromDb.size)
            assertFalse(entriesFromDb[0].reconciled)
            assertFalse(entriesFromDb[0].uploaded)
            assertFalse(entriesFromDb[1].reconciled)
            assertFalse(entriesFromDb[1].uploaded)
        }

    @Test
    fun deleteReconciledEntryMarksRemainingEntriesOnDateUnreconciled() =
        runTest {
            val date = LocalDateTime.parse("2025-01-07T09:00:00")
            val entry1 = journalEntry().copy(id = "1", entryTime = date, reconciled = true, uploaded = true)
            val entry2 = journalEntry().copy(id = "2", entryTime = date, reconciled = true, uploaded = true)
            db.journalEntryDao().insert(listOf(entry1, entry2))

            assertTrue(repository.getNotReconciledDatesFlow().first().isEmpty())

            repository.delete(entry1)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first()
            assertEquals(listOf(date.date), notReconciledDates)
            val remainingEntry = db.journalEntryDao().get("2")!!
            assertFalse(remainingEntry.reconciled)
            assertFalse(remainingEntry.uploaded)
        }

    private fun workPayload(vararg entries: JournalEntry) =
        Entity.Entries(
            sender = Sender(name = "Work Mac", id = "work-mac"),
            data = entries.toList(),
        )

    private fun journalEntry() =
        JournalEntry(
            id = "id",
            entryTime = LocalDateTime.parse("2024-12-25T12:00:00"),
            text = "Test",
            tag = Tag.NO_TAG.value,
            uploaded = false,
            replacesLocal = false,
            deleted = false,
            reconciled = false,
        )
}
