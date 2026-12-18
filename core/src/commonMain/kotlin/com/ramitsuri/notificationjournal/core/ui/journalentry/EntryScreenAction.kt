package com.ramitsuri.notificationjournal.core.ui.journalentry

import kotlinx.datetime.LocalDate

sealed interface EntryScreenAction {
    data class AddWithDate(
        val date: LocalDate? = null,
    ) : EntryScreenAction

    data object NavToSettings : EntryScreenAction

    data object Sync : EntryScreenAction

    data object Copy : EntryScreenAction

    data object ResetReceiveHelper : EntryScreenAction

    data object NavToSearch : EntryScreenAction

    data class NavToViewJournalEntryDay(
        val date: LocalDate,
    ) : EntryScreenAction

    data object NavBack : EntryScreenAction

    data object ConfirmReconcileAnyway : EntryScreenAction

    data object DismissReconcileDialog : EntryScreenAction

    data object ShowFailingReconcileChecksDialog : EntryScreenAction

    data object DismissFailingReconcileChecksDialog : EntryScreenAction

    data object RequestUnlock : EntryScreenAction

    data object ConfirmUnlock : EntryScreenAction

    data object CancelUnlock : EntryScreenAction
}
