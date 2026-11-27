package com.ramitsuri.notificationjournal.core.repository

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import com.ramitsuri.notificationjournal.core.data.AppDatabase
import com.ramitsuri.notificationjournal.core.data.VoiceNoteDao
import com.ramitsuri.notificationjournal.core.di.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime

@SingleIn(AppScope::class)
@Inject
class VoiceNoteRepository(
    private val db: AppDatabase,
    private val voiceNoteDao: VoiceNoteDao,
    private val journalRepository: JournalRepository,
) {
    /**
     * Atomically deletes [voiceNoteId] and inserts the journal entry in a single transaction.
     *
     * @return `true` if the voice note existed and the entry was inserted, `false` if it had already been deleted.
     */
    suspend fun commitProcessedNote(
        voiceNoteId: String,
        text: String,
        time: LocalDateTime,
    ): Boolean =
        withContext(NonCancellable) {
            db.useWriterConnection { transactor ->
                transactor.immediateTransaction {
                    val deleted = voiceNoteDao.delete(voiceNoteId)
                    if (deleted == 0) {
                        return@immediateTransaction false
                    }
                    journalRepository.insert(
                        text = text,
                        tag = null,
                        time = time,
                    )
                    true
                }
            }
        }
}
