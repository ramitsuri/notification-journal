package com.ramitsuri.notificationjournal.core.utils

import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.model.ReconcileCheck
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.model.sync.VerifyEntries
import com.ramitsuri.notificationjournal.core.model.template.JournalEntryTemplate
import com.ramitsuri.notificationjournal.core.network.DataSendHelper
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

class TestDataSendHelper : DataSendHelper {
    var sendSuccessful = true
    var sendEntriesCallCount = 0
    val entriesSent = mutableListOf<JournalEntry>()
    var sendReferenceNotesCallCount = 0
    val referenceNotesSent = mutableListOf<ReferenceNote>()
    val clearDaysAndInsertEntriesCalls = mutableListOf<List<LocalDate>>()
    val clearDaysAndInsertEntriesSent = mutableListOf<JournalEntry>()

    override suspend fun sendEntries(entries: List<JournalEntry>): Boolean {
        sendEntriesCallCount++
        if (sendSuccessful) {
            entriesSent.addAll(entries)
        } else {
            entriesSent.removeAll { true }
        }
        return sendSuccessful
    }

    override suspend fun sendTags(tags: List<Tag>): Boolean = sendSuccessful

    override suspend fun sendTemplates(templates: List<JournalEntryTemplate>): Boolean = sendSuccessful

    override suspend fun sendReconcileChecks(checks: List<ReconcileCheck>): Boolean = sendSuccessful

    override suspend fun sendReferenceNotes(notes: List<ReferenceNote>): Boolean {
        sendReferenceNotesCallCount++
        if (sendSuccessful) {
            referenceNotesSent.addAll(notes)
        } else {
            referenceNotesSent.removeAll { true }
        }
        return sendSuccessful
    }

    override suspend fun sendClearDaysAndInsertEntries(
        days: List<LocalDate>,
        entries: List<JournalEntry>,
    ): Boolean {
        clearDaysAndInsertEntriesCalls.add(days)
        clearDaysAndInsertEntriesSent.addAll(entries)
        return sendSuccessful
    }

    override suspend fun sendVerifyEntriesRequest(
        date: LocalDate,
        verification: VerifyEntries.Verification,
        time: Instant,
    ): Boolean = sendSuccessful

    override suspend fun sendVerifyEntriesResponse(
        date: LocalDate,
        verification: VerifyEntries.Verification,
        time: Instant,
    ): Boolean = sendSuccessful

    override suspend fun sendSyncRequest(): Boolean = sendSuccessful
}
