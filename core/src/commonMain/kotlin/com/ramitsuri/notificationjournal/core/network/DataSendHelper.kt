package com.ramitsuri.notificationjournal.core.network

import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.model.ReconcileCheck
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.model.sync.VerifyEntries
import com.ramitsuri.notificationjournal.core.model.template.JournalEntryTemplate
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

interface DataSendHelper {
    suspend fun sendEntries(entries: List<JournalEntry>): Boolean

    suspend fun sendTags(tags: List<Tag>): Boolean

    suspend fun sendTemplates(templates: List<JournalEntryTemplate>): Boolean

    suspend fun sendReconcileChecks(checks: List<ReconcileCheck>): Boolean

    suspend fun sendReferenceNotes(notes: List<ReferenceNote>): Boolean

    suspend fun sendClearDaysAndInsertEntries(
        days: List<LocalDate>,
        entries: List<JournalEntry>,
    ): Boolean

    suspend fun sendVerifyEntriesRequest(
        date: LocalDate,
        verification: VerifyEntries.Verification,
        time: Instant,
    ): Boolean

    suspend fun sendVerifyEntriesResponse(
        date: LocalDate,
        verification: VerifyEntries.Verification,
        time: Instant,
    ): Boolean

    suspend fun sendSyncRequest(): Boolean
}
