package com.ramitsuri.notificationjournal.core.ui.referencenotes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.model.ReferenceNoteGroup
import com.ramitsuri.notificationjournal.core.repository.ReferenceNoteRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
                combine(
                    repository.observeGroups(),
                    repository.observeTopics(),
                ) { groups, topics ->
                    groups to topics
                }.collect { (groups, topics) ->
                    _state.update { currentState ->
                        val updatedEditor =
                            currentState.editorState?.copy(
                                allTopics = topics,
                            )
                        currentState.copy(
                            groups = groups,
                            allTopics = topics,
                            editorState = updatedEditor,
                        )
                    }
                }
            }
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
    }

data class ReferenceNotesState(
    val groups: List<ReferenceNoteGroup> = emptyList(),
    val allTopics: List<String> = emptyList(),
    val editorState: ReferenceNoteEditorState? = null,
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
