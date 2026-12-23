package com.ramitsuri.notificationjournal.core.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

@Dao
abstract class ReferenceNoteDao {
    @Query("SELECT * FROM reference_notes WHERE deleted = 0")
    abstract fun getActiveFlow(): Flow<List<ReferenceNote>>

    @Query("SELECT * FROM reference_notes WHERE deleted = 0")
    abstract suspend fun getActive(): List<ReferenceNote>

    @Query("SELECT * FROM reference_notes WHERE id = :id")
    abstract suspend fun getById(id: String): ReferenceNote?

    open suspend fun getByIds(ids: List<String>): List<ReferenceNote> {
        if (ids.isEmpty()) return emptyList()
        return ids.chunked(SQLITE_MAX_BIND_PARAMS).flatMap { getByIdsInternal(it) }
    }

    @Query("SELECT * FROM reference_notes WHERE id IN (:ids)")
    protected abstract suspend fun getByIdsInternal(ids: List<String>): List<ReferenceNote>

    @Query("SELECT * FROM reference_notes WHERE uploaded = 0")
    abstract suspend fun getNotUploaded(): List<ReferenceNote>

    @Upsert
    abstract suspend fun upsert(note: ReferenceNote)

    @Upsert
    abstract suspend fun upsertAll(notes: List<ReferenceNote>)

    @Query("UPDATE reference_notes SET uploaded = 1 WHERE id = :id AND updated_at = :expectedUpdatedAt")
    abstract suspend fun markUploadedIfUnchanged(id: String, expectedUpdatedAt: Instant): Int

    companion object {
        private const val SQLITE_MAX_BIND_PARAMS = 500
    }
}
