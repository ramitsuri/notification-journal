package com.ramitsuri.notificationjournal.core.ui.referencenotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.model.ReferenceNoteGroup
import com.ramitsuri.notificationjournal.core.repository.ReferenceNoteRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReferenceNotesViewModel
    @Inject
    constructor(
        private val repository: ReferenceNoteRepository,
    ) : ViewModel() {
        private val _state = MutableStateFlow(ReferenceNotesState())
        val state: StateFlow<ReferenceNotesState> = _state

        init {
            viewModelScope.launch {
                repository.observeGroups().collect { groups ->
                    val topics = groups.map { it.topic }
                    _state.update { currentState ->
                        val effectiveFilterQuery = if (topics.isEmpty()) "" else currentState.filterQuery
                        val filteredGroups = filterGroups(groups, effectiveFilterQuery)
                        val updatedEditor =
                            currentState.editorState?.copy(
                                allTopics = topics,
                            )
                        val updatedRename =
                            currentState.renameTopicState?.copy(
                                allTopics = topics,
                            )
                        currentState.copy(
                            groups = filteredGroups,
                            allGroups = groups,
                            allTopics = topics,
                            filterQuery = effectiveFilterQuery,
                            editorState = updatedEditor,
                            renameTopicState = updatedRename,
                        )
                    }
                }
            }
        }

        fun onFilterQueryChanged(query: String) {
            _state.update { currentState ->
                val filteredGroups = filterGroups(currentState.allGroups, query)
                currentState.copy(
                    filterQuery = query,
                    groups = filteredGroups,
                )
            }
        }

        fun onClearFilterClicked() {
            onFilterQueryChanged("")
        }

        fun onAddClicked() {
            val allTopics = _state.value.allTopics
            _state.update {
                it.copy(
                    editorState =
                        ReferenceNoteEditorState(
                            editingId = null,
                            topic = "",
                            text = "",
                            initialTopic = "",
                            initialText = "",
                            allTopics = allTopics,
                        ),
                )
            }
        }

        fun onAddToTopicClicked(topic: String) {
            val allTopics = _state.value.allTopics
            _state.update {
                it.copy(
                    editorState =
                        ReferenceNoteEditorState(
                            editingId = null,
                            topic = topic,
                            text = "",
                            initialTopic = topic,
                            initialText = "",
                            allTopics = allTopics,
                        ),
                )
            }
        }

        fun onEditClicked(note: ReferenceNote) {
            val allTopics = _state.value.allTopics
            _state.update {
                it.copy(
                    editorState =
                        ReferenceNoteEditorState(
                            editingId = note.id,
                            topic = note.topic,
                            text = note.text,
                            initialTopic = note.topic,
                            initialText = note.text,
                            allTopics = allTopics,
                        ),
                )
            }
        }

        fun onTopicChanged(value: String) {
            _state.update { currentState ->
                val editor = currentState.editorState ?: return@update currentState
                currentState.copy(editorState = editor.copy(topic = value))
            }
        }

        fun onSuggestionClicked(topic: String) {
            _state.update { currentState ->
                val editor = currentState.editorState ?: return@update currentState
                currentState.copy(editorState = editor.copy(topic = topic))
            }
        }

        fun onTextChanged(value: String) {
            _state.update { currentState ->
                val editor = currentState.editorState ?: return@update currentState
                currentState.copy(editorState = editor.copy(text = value))
            }
        }

        fun onSaveClicked() {
            val currentState = _state.value
            val editor = currentState.editorState ?: return
            if (!editor.canSave) {
                return
            }
            val editingId = editor.editingId
            val topic = editor.topic
            val text = editor.text

            _state.update { it.copy(editorState = null) }

            viewModelScope.launch {
                if (editingId == null) {
                    repository.create(topic, text)
                } else {
                    repository.update(editingId, topic, text)
                }
            }
        }

        fun onDismissRequested() {
            _state.update { currentState ->
                val editor = currentState.editorState ?: return@update currentState
                if (editor.isDirty) {
                    currentState.copy(editorState = editor.copy(showDiscardDialog = true))
                } else {
                    currentState.copy(editorState = null)
                }
            }
        }

        fun onDiscardCancel() {
            _state.update { currentState ->
                val editor = currentState.editorState ?: return@update currentState
                currentState.copy(editorState = editor.copy(showDiscardDialog = false))
            }
        }

        fun onDiscardConfirm() {
            _state.update { it.copy(editorState = null) }
        }

        fun onDeleteClicked() {
            _state.update { currentState ->
                val editor = currentState.editorState ?: return@update currentState
                if (!editor.isEditing) return@update currentState
                currentState.copy(editorState = editor.copy(showDeleteConfirmDialog = true))
            }
        }

        fun onDeleteCancel() {
            _state.update { currentState ->
                val editor = currentState.editorState ?: return@update currentState
                currentState.copy(editorState = editor.copy(showDeleteConfirmDialog = false))
            }
        }

        fun onDeleteConfirm() {
            val editor = _state.value.editorState ?: return
            val editingId = editor.editingId ?: return
            _state.update { it.copy(editorState = null) }
            viewModelScope.launch {
                repository.delete(editingId)
            }
        }

        fun onRenameTopicClicked(topic: String) {
            val allTopics = _state.value.allTopics
            _state.update {
                it.copy(
                    renameTopicState =
                        RenameTopicDialogState(
                            originalTopic = topic,
                            newTopic = topic,
                            allTopics = allTopics,
                        ),
                )
            }
        }

        fun onRenameTopicTextChanged(value: String) {
            _state.update { currentState ->
                val renameState = currentState.renameTopicState ?: return@update currentState
                currentState.copy(renameTopicState = renameState.copy(newTopic = value))
            }
        }

        fun onRenameTopicDismiss() {
            _state.update { it.copy(renameTopicState = null) }
        }

        fun onRenameTopicConfirm() {
            val renameState = _state.value.renameTopicState ?: return
            if (!renameState.canSave) return
            val originalTopic = renameState.originalTopic
            val newTopic = renameState.newTopic

            _state.update { it.copy(renameTopicState = null) }

            viewModelScope.launch {
                repository.renameTopic(originalTopic, newTopic)
            }
        }

        private fun filterGroups(
            allGroups: List<ReferenceNoteGroup>,
            query: String,
        ): List<ReferenceNoteGroup> {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return allGroups
            return allGroups.mapNotNull { group ->
                if (group.topic.contains(trimmed, ignoreCase = true)) {
                    group
                } else {
                    val matchingNotes = group.notes.filter { note ->
                        note.text.contains(trimmed, ignoreCase = true)
                    }
                    if (matchingNotes.isNotEmpty()) {
                        group.copy(notes = matchingNotes)
                    } else {
                        null
                    }
                }
            }
        }
    }

data class ReferenceNotesState(
    val groups: List<ReferenceNoteGroup> = emptyList(),
    internal val allGroups: List<ReferenceNoteGroup> = emptyList(),
    val allTopics: List<String> = emptyList(),
    val filterQuery: String = "",
    val editorState: ReferenceNoteEditorState? = null,
    val renameTopicState: RenameTopicDialogState? = null,
)

data class ReferenceNoteEditorState(
    val editingId: String? = null,
    val topic: String = "",
    val text: String = "",
    val initialTopic: String = "",
    val initialText: String = "",
    val allTopics: List<String> = emptyList(),
    val showDiscardDialog: Boolean = false,
    val showDeleteConfirmDialog: Boolean = false,
) {
    val isEditing: Boolean get() = editingId != null

    val canSave: Boolean
        get() = topic.trim().isNotEmpty() && text.trim().isNotEmpty()

    val isDirty: Boolean
        get() = topic != initialTopic || text != initialText

    val suggestions: List<String>
        get() {
            val trimmed = topic.trim()
            return if (trimmed.isEmpty()) {
                allTopics
            } else {
                allTopics.filter {
                    it.contains(trimmed, ignoreCase = true) && it != trimmed
                }
            }
        }
}

data class RenameTopicDialogState(
    val originalTopic: String,
    val newTopic: String = "",
    val allTopics: List<String> = emptyList(),
) {
    val trimmedNewTopic: String get() = newTopic.trim()

    val canSave: Boolean
        get() = trimmedNewTopic.isNotEmpty() && trimmedNewTopic != originalTopic

    val mergeTargetTopic: String?
        get() {
            val trimmed = trimmedNewTopic
            if (trimmed.isEmpty() || trimmed == originalTopic) return null
            return allTopics.firstOrNull { existing ->
                existing != originalTopic && existing.equals(trimmed, ignoreCase = true)
            }
        }
}
