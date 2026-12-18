package com.ramitsuri.notificationjournal.core.ui.editjournal

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramitsuri.notificationjournal.core.data.JournalEntryTemplateDao
import com.ramitsuri.notificationjournal.core.data.TagsDao
import com.ramitsuri.notificationjournal.core.di.PlatformConfig
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.model.template.JournalEntryTemplate
import com.ramitsuri.notificationjournal.core.model.template.getShortcutTemplates
import com.ramitsuri.notificationjournal.core.repository.JournalRepository
import com.ramitsuri.notificationjournal.core.spellcheck.SpellChecker
import com.ramitsuri.notificationjournal.core.spellcheck.replaceMisspelledWord
import com.ramitsuri.notificationjournal.core.ui.nav.Route
import com.ramitsuri.notificationjournal.core.utils.Constants
import com.ramitsuri.notificationjournal.core.utils.JournalEntryNotificationHelper
import com.ramitsuri.notificationjournal.core.utils.PrefManager
import com.ramitsuri.notificationjournal.core.utils.minus
import com.ramitsuri.notificationjournal.core.utils.nowLocal
import com.ramitsuri.notificationjournal.core.utils.plus
import com.ramitsuri.notificationjournal.core.utils.replaceTimeWithTemplate
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

class EditJournalEntryViewModel
    @AssistedInject
    constructor(
        @Assisted arg: Route.EditEntry,
        private val repository: JournalRepository,
        private val tagsDao: TagsDao,
        private val templatesDao: JournalEntryTemplateDao,
        private val spellChecker: SpellChecker,
        private val prefManager: PrefManager,
        platformConfig: PlatformConfig,
        private val notificationHelper: JournalEntryNotificationHelper?,
        private val clock: Clock = Clock.System,
    ) : ViewModel() {
        @AssistedFactory
        interface Factory {
            fun create(arg: Route.EditEntry): EditJournalEntryViewModel
        }

        private val _saved = MutableStateFlow(false)
        val saved: StateFlow<Boolean> = _saved

        private val _state: MutableStateFlow<EditJournalEntryViewState> =
            MutableStateFlow(
                EditJournalEntryViewState(
                    allowNotify = platformConfig.allowJournalEntryNotify,
                ),
            )
        val state: StateFlow<EditJournalEntryViewState> = _state

        private lateinit var entry: JournalEntry
        private val enableGettingSuggestions = AtomicBoolean(true)

        init {
            viewModelScope.launch {
                entry = repository.get(arg.entryId) ?: return@launch
                _state.update {
                    it.textFieldState.setTextAndPlaceCursorAtEnd(entry.text)
                    it.copy(
                        selectedTag = entry.tag,
                        dateTime = entry.entryTime,
                    )
                }
            }
            loadTags()
            loadTemplates()
            loadCorrections()
            loadSuggestions()
            loadFontSize()
        }

        fun tagClicked(
            tag: String,
            clearExisting: Boolean = true,
        ) {
            _state.update {
                if (it.selectedTag == tag && clearExisting) {
                    it.copy(selectedTag = null)
                } else {
                    it.copy(selectedTag = tag)
                }
            }
            viewModelScope.launch {
                // If tag clicked, enable suggestions
                enableGettingSuggestions.set(true)
                val text = _state.value.textFieldState.text
                val selectedTag = _state.value.selectedTag
                _state.update {
                    it.copy(suggestions = getSuggestions(text = text, tag = selectedTag))
                }
            }
        }

        fun templateClicked(template: JournalEntryTemplate) {
            _state.value.textFieldState.edit {
                if (template.replacesExistingValues) {
                    tagClicked(tag = template.tag, clearExisting = false)
                    delete(0, length)
                    insert(0, template.text)
                } else {
                    insert(selection.start, template.text)
                }
            }
        }

        /**
         * Persists edits and lazily unreconciles the entry (`reconciled = false`). If the entry moved to
         * another date, the original date is also unreconciled so its remaining entries and export stay
         * in sync.
         */
        fun save() {
            if (!::entry.isInitialized) {
                return
            }
            val currentState = _state.value
            val text = currentState.textFieldState.text.toString()
            if (text.isEmpty()) {
                return
            }
            val dateTime = currentState.dateTime
            val tag = currentState.selectedTag ?: Tag.NO_TAG.value
            viewModelScope.launch {
                val updatedEntry =
                    entry.copy(
                        text = text,
                        tag = tag,
                        entryTime = dateTime,
                        reconciled = false,
                    )
                repository.updateText(updatedEntry)
                if (entry.entryTime.date != dateTime.date) {
                    repository.markUnreconciled(entry.entryTime.date)
                }
                _saved.update {
                    true
                }
            }
        }

        fun delete() {
            if (!::entry.isInitialized) {
                return
            }
            viewModelScope.launch {
                repository.delete(entry)
                _saved.update {
                    true
                }
            }
        }

        fun notify(inTime: Duration) {
            if (!::entry.isInitialized) {
                return
            }
            notificationHelper?.show(entry, inTime)
        }

        fun nextDay() {
            _state.update {
                it.copy(
                    dateTime = it.dateTime.plus(1.days),
                )
            }
        }

        fun previousDay() {
            _state.update {
                it.copy(
                    dateTime = it.dateTime.minus(1.days),
                )
            }
        }

        fun dateSelected(date: LocalDate) {
            _state.update {
                it.copy(dateTime = date.atTime(it.dateTime.time))
            }
        }

        fun timeSelected(time: LocalTime) {
            _state.update {
                it.copy(dateTime = LocalDateTime(it.dateTime.date, time))
            }
        }

        fun resetDate() {
            val currentDateTime = _state.value.dateTime
            val originalDateTime = entry.entryTime
            val resetDateTime = LocalDateTime(date = originalDateTime.date, time = currentDateTime.time)
            _state.update { it.copy(dateTime = resetDateTime) }
        }

        fun resetTime() {
            val currentDateTime = _state.value.dateTime
            val originalDateTime = entry.entryTime
            val resetDateTime = LocalDateTime(date = currentDateTime.date, time = originalDateTime.time)
            _state.update { it.copy(dateTime = resetDateTime) }
        }

        fun correctionAccepted(
            word: String,
            correction: String,
        ) {
            _state.value.textFieldState.replaceMisspelledWord(word = word, correction = correction)
        }

        fun addDictionaryWord(word: String) {
            viewModelScope.launch {
                spellChecker.addWord(word)
            }
        }

        fun onSuggestionClicked(suggestion: String?) {
            if (suggestion != null) {
                val formattedSuggestion = replaceTimeWithTemplate(suggestion)
                enableGettingSuggestions.set(false)
                _state.value.textFieldState.edit {
                    delete(0, length)
                    insert(0, formattedSuggestion)
                }
            } else {
                enableGettingSuggestions.set(false)
            }
            _state.update { it.copy(suggestions = listOf()) }
        }

        override fun onCleared() {
            super.onCleared()
            spellChecker.reset()
        }

        private fun loadTags() {
            viewModelScope.launch {
                _state.update {
                    it.copy(tags = tagsDao.getAll())
                }
            }
        }

        private fun loadTemplates() {
            viewModelScope.launch {
                _state.update {
                    it.copy(
                        templates =
                            templatesDao
                                .getAll()
                                .plus(JournalEntryTemplate.getShortcutTemplates()),
                    )
                }
            }
        }

        private fun loadCorrections() {
            viewModelScope.launch {
                snapshotFlow {
                    _state.value.textFieldState.text
                }.debounce(300)
                    .map { it.toString() }
                    .collect { text ->
                        spellChecker.onTextUpdated(text)
                        _state.update { existingState ->
                            existingState.copy(textChangeNeedsWarning = ::entry.isInitialized && text != entry.text)
                        }
                    }
            }
            viewModelScope.launch {
                spellChecker
                    .corrections
                    .collect { corrections ->
                        _state.update {
                            it.copy(corrections = corrections)
                        }
                    }
            }
        }

        private fun loadSuggestions() {
            viewModelScope.launch {
                snapshotFlow {
                    _state.value.textFieldState.text
                }.debounce(300)
                    .collect { text ->
                        val tag = _state.value.selectedTag
                        _state.update {
                            it.copy(suggestions = getSuggestions(text = text, tag = tag))
                        }
                    }
            }
            viewModelScope.launch {
                snapshotFlow {
                    val lastLine =
                        _state.value.textFieldState.text
                            .split("\n")
                            .lastOrNull()
                    lastLine == null || lastLine.isEmpty()
                }.distinctUntilChanged()
                    .collect { isEmpty ->
                        if (isEmpty) {
                            enableGettingSuggestions.compareAndSet(false, true)
                        }
                    }
            }
        }

        private suspend fun getSuggestions(
            text: CharSequence,
            tag: String?,
        ): List<String> {
            if (!enableGettingSuggestions.get()) {
                return listOf()
            }
            if (tag == null || Tag.isNoTag(tag)) {
                return listOf()
            }
            val actualText = text.toString()
            if (actualText.length < 2) {
                return listOf()
            }
            return repository.getSuggestions(text = actualText, tag = tag)
        }

        private fun loadFontSize() {
            viewModelScope.launch {
                prefManager.getAddEditFontSize().collect { fontSize ->
                    _state.update { state ->
                        state.copy(addEditFontSize = fontSize)
                    }
                }
            }
        }
    }

data class EditJournalEntryViewState(
    val textFieldState: TextFieldState = TextFieldState(),
    val tags: List<Tag> = listOf(),
    val selectedTag: String? = null,
    val templates: List<JournalEntryTemplate> = listOf(),
    val corrections: Map<String, List<String>> = mapOf(),
    val dateTime: LocalDateTime = Clock.System.nowLocal(),
    val textChangeNeedsWarning: Boolean = false,
    val suggestions: List<String> = listOf(),
    val addEditFontSize: Int = Constants.DEFAULT_ADD_EDIT_FONT_SIZE,
    val allowNotify: Boolean = false,
)
