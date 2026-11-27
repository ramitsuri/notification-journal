package com.ramitsuri.notificationjournal.core.repository

import androidx.room.execSQL
import androidx.room.useWriterConnection
import com.ramitsuri.notificationjournal.core.model.voice.VoiceNote
import com.ramitsuri.notificationjournal.core.model.voice.VoiceNoteStatus
import com.ramitsuri.notificationjournal.core.utils.BaseTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VoiceNoteRepositoryTest : BaseTest() {
    private lateinit var voiceNoteRepository: VoiceNoteRepository

    @Before
    fun setUp() {
        voiceNoteRepository =
            VoiceNoteRepository(
                db = db,
                voiceNoteDao = db.voiceNoteDao(),
                journalRepository = repository,
            )
    }

    @Test
    fun commitProcessedNote_insertsJournalEntryAndDeletesVoiceNote() =
        runTest {
            val recordedAt = LocalDateTime.parse("2025-05-01T09:30:00")
            val note =
                VoiceNote(
                    id = "note-1",
                    filePath = "/tmp/note-1.pcm",
                    recordedAt = recordedAt,
                    status = VoiceNoteStatus.PROCESSING,
                )
            db.voiceNoteDao().insert(note)

            val committed =
                voiceNoteRepository.commitProcessedNote(
                    voiceNoteId = note.id,
                    text = "Buy groceries",
                    time = recordedAt,
                )

            assertTrue(committed)
            assertNull(db.voiceNoteDao().get(note.id))

            val entries = db.journalEntryDao().getAll()
            assertEquals(1, entries.size)
            assertEquals("Buy groceries", entries.first().text)
            assertEquals(recordedAt, entries.first().entryTime)
        }

    @Test
    fun commitProcessedNote_calledTwice_doesNotInsertDuplicateJournalEntry() =
        runTest {
            val recordedAt = LocalDateTime.parse("2025-05-01T10:00:00")
            val note =
                VoiceNote(
                    id = "note-2",
                    filePath = "/tmp/note-2.pcm",
                    recordedAt = recordedAt,
                    status = VoiceNoteStatus.PROCESSING,
                )
            db.voiceNoteDao().insert(note)

            val firstCommit =
                voiceNoteRepository.commitProcessedNote(
                    voiceNoteId = note.id,
                    text = "Morning walk",
                    time = recordedAt,
                )
            val secondCommit =
                voiceNoteRepository.commitProcessedNote(
                    voiceNoteId = note.id,
                    text = "Morning walk",
                    time = recordedAt,
                )

            assertTrue(firstCommit)
            assertFalse(secondCommit)
            assertNull(db.voiceNoteDao().get(note.id))
            assertEquals(1, db.journalEntryDao().getAll().size)
        }

    @Test
    fun commitProcessedNote_calledConcurrently_insertsOnlyOneJournalEntry() =
        runTest {
            val recordedAt = LocalDateTime.parse("2025-05-01T11:00:00")
            val note =
                VoiceNote(
                    id = "note-concurrent",
                    filePath = "/tmp/note-concurrent.pcm",
                    recordedAt = recordedAt,
                    status = VoiceNoteStatus.PROCESSING,
                )
            db.voiceNoteDao().insert(note)

            val results =
                awaitAll(
                    async(Dispatchers.IO) {
                        voiceNoteRepository.commitProcessedNote(
                            voiceNoteId = note.id,
                            text = "Concurrent note",
                            time = recordedAt,
                        )
                    },
                    async(Dispatchers.IO) {
                        voiceNoteRepository.commitProcessedNote(
                            voiceNoteId = note.id,
                            text = "Concurrent note",
                            time = recordedAt,
                        )
                    },
                )

            assertEquals(1, results.count { it })
            assertEquals(1, results.count { !it })
            assertNull(db.voiceNoteDao().get(note.id))
            assertEquals(1, db.journalEntryDao().getAll().size)
        }

    @Test
    fun commitProcessedNote_whenEntryInsertFails_rollsBackVoiceNoteDelete() =
        runTest {
            val recordedAt = LocalDateTime.parse("2025-05-01T12:00:00")
            val note =
                VoiceNote(
                    id = "note-rollback",
                    filePath = "/tmp/note-rollback.pcm",
                    recordedAt = recordedAt,
                    status = VoiceNoteStatus.PROCESSING,
                )
            db.voiceNoteDao().insert(note)

            db.useWriterConnection { connection ->
                connection.execSQL(
                    "CREATE TRIGGER fail_journal_insert BEFORE INSERT ON journalentry " +
                        "BEGIN SELECT RAISE(ABORT, 'Simulated insert failure'); END",
                )
            }

            val result =
                runCatching {
                    voiceNoteRepository.commitProcessedNote(
                        voiceNoteId = note.id,
                        text = "Should roll back",
                        time = recordedAt,
                    )
                }

            assertTrue(result.isFailure)
            val preservedNote = db.voiceNoteDao().get(note.id)
            assertNotNull(preservedNote)
            assertEquals(VoiceNoteStatus.PROCESSING, preservedNote?.status)
            assertTrue(db.journalEntryDao().getAll().isEmpty())
        }
}
