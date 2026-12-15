package com.ramitsuri.notificationjournal.core.ui.search

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramitsuri.notificationjournal.core.data.TagsDao
import com.ramitsuri.notificationjournal.core.model.SortOrder
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.repository.JournalRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate

class SearchViewModel
    @Inject
    constructor(
        private val repository: JournalRepository,
        private val tagsDao: TagsDao,
    ) : ViewModel() {
        private val tagSelections: MutableStateFlow<List<String>> = MutableStateFlow(listOf())
        private val searchTextState = TextFieldState()
        private val startDateFlow: MutableStateFlow<LocalDate?> = MutableStateFlow(null)
        private val endDateFlow: MutableStateFlow<LocalDate?> = MutableStateFlow(null)
        private val isExactMatchFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)
        private val sortOrderFlow: MutableStateFlow<SortOrder> = MutableStateFlow(SortOrder.DESC)

        private var initialSelectionForTags = true

        val state =
            com.ramitsuri.notificationjournal.core.utils
                .combine(
                    repository.getEntryTags().map { tags -> tags.filter { !Tag.isNoTag(it) } },
                    tagsDao.getAllFlow(),
                    tagSelections,
                    snapshotFlow { searchTextState.text.toString() }.debounce(300),
                    startDateFlow,
                    endDateFlow,
                    isExactMatchFlow,
                    sortOrderFlow,
                ) { entryTags, allTags, selections, searchText, startDate, endDate, isExactMatch, sortOrder ->
                    if (initialSelectionForTags && selections.isEmpty()) {
                        tagSelections.update { entryTags }
                    }

                    // Allow search with empty text if only single tag selected so that there's still a limited
                    // amount of results
                    val text =
                        if (searchText.isEmpty() && selections.size == 1) {
                            searchText
                        } else {
                            searchText.takeIf { it.isNotEmpty() }
                        }

                    // When entryTags are empty, then don't pass any tags so that search can ignore tags
                    val tags = selections.takeIf { entryTags.isNotEmpty() }

                    val results =
                        text
                            ?.let {
                                repository.search(
                                    query = it,
                                    tags = tags,
                                    startDate = startDate,
                                    endDate = endDate,
                                    exactMatch = isExactMatch,
                                    sortOrder = sortOrder,
                                )
                            }
                            ?: listOf()

                    ViewState(
                        searchTextState = searchTextState,
                        tags = entryTags.map { ViewState.Tag(it, it in selections) },
                        allTags = allTags,
                        results = results,
                        startDate = startDate,
                        endDate = endDate,
                        isExactMatch = isExactMatch,
                        sortOrder = sortOrder,
                        resultCount = results.size,
                    )
                }.stateIn(
                    viewModelScope,
                    SharingStarted.WhileSubscribed(5_000),
                    ViewState(),
                )

        fun tagClicked(tag: String) {
            initialSelectionForTags = false
            tagSelections.update { currentSelections ->
                if (tag in currentSelections) {
                    currentSelections - tag
                } else {
                    currentSelections + tag
                }
            }
        }

        fun selectAllTagsClicked() {
            initialSelectionForTags = false
            tagSelections.update {
                state.value.tags.map { it.value }
            }
        }

        fun unselectAllTagsClicked() {
            initialSelectionForTags = false
            tagSelections.update { listOf() }
        }

        fun clearSearchTerm() {
            searchTextState.clearText()
        }

        fun onStartDateSelected(date: LocalDate?) {
            startDateFlow.update { date }
        }

        fun onEndDateSelected(date: LocalDate?) {
            endDateFlow.update { date }
        }

        fun onExactMatchToggled(enabled: Boolean) {
            isExactMatchFlow.update { enabled }
        }

        fun onSortOrderChanged(order: SortOrder) {
            sortOrderFlow.update { order }
        }
    }

data class ViewState(
    val searchTextState: TextFieldState = TextFieldState(),
    val tags: List<Tag> = listOf(),
    val allTags: List<com.ramitsuri.notificationjournal.core.model.Tag> = listOf(),
    val results: List<JournalEntry> = listOf(),
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val isExactMatch: Boolean = false,
    val sortOrder: SortOrder = SortOrder.DESC,
    val resultCount: Int = 0,
) {
    data class Tag(
        val value: String,
        val selected: Boolean,
    )
}
