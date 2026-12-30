package com.ramitsuri.notificationjournal.core.ui.referencenotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.model.ReferenceNoteGroup
import com.ramitsuri.notificationjournal.core.ui.components.Toolbar
import com.ramitsuri.notificationjournal.core.ui.components.dialogConfirmCancelKeys
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.add_entry_content_description
import notificationjournal.core.generated.resources.cancel
import notificationjournal.core.generated.resources.clear_filter
import notificationjournal.core.generated.resources.delete
import notificationjournal.core.generated.resources.discard
import notificationjournal.core.generated.resources.filter_reference_notes
import notificationjournal.core.generated.resources.reference_note_add_title
import notificationjournal.core.generated.resources.reference_note_add_to_topic
import notificationjournal.core.generated.resources.reference_note_delete_confirm_message
import notificationjournal.core.generated.resources.reference_note_delete_confirm_title
import notificationjournal.core.generated.resources.reference_note_edit_title
import notificationjournal.core.generated.resources.reference_note_rename_merge_hint
import notificationjournal.core.generated.resources.reference_note_rename_topic
import notificationjournal.core.generated.resources.reference_note_rename_topic_label
import notificationjournal.core.generated.resources.reference_note_rename_topic_title
import notificationjournal.core.generated.resources.reference_note_text_label
import notificationjournal.core.generated.resources.reference_note_topic_label
import notificationjournal.core.generated.resources.reference_notes_empty
import notificationjournal.core.generated.resources.reference_notes_filter_empty
import notificationjournal.core.generated.resources.save
import notificationjournal.core.generated.resources.unsaved_warning_message
import org.jetbrains.compose.resources.stringResource

@Composable
fun ReferenceNotesScreen(
    state: ReferenceNotesState,
    onFilterQueryChanged: (String) -> Unit,
    onClearFilterClicked: () -> Unit,
    onAddClicked: () -> Unit,
    onAddToTopicClicked: (String) -> Unit,
    onEditClicked: (ReferenceNote) -> Unit,
    onTopicChanged: (String) -> Unit,
    onSuggestionClicked: (String) -> Unit,
    onTextChanged: (String) -> Unit,
    onSaveClicked: () -> Unit,
    onDismissRequested: () -> Unit,
    onDiscardCancel: () -> Unit,
    onDiscardConfirm: () -> Unit,
    onDeleteClicked: () -> Unit,
    onDeleteCancel: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onRenameTopicClicked: (String) -> Unit,
    onRenameTopicTextChanged: (String) -> Unit,
    onRenameTopicDismiss: () -> Unit,
    onRenameTopicConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    val editorState = state.editorState
    if (editorState != null) {
        if (editorState.showDiscardDialog) {
            AlertDialog(
                onDismissRequest = onDiscardCancel,
                modifier = Modifier.dialogConfirmCancelKeys(onDismiss = onDiscardCancel, onConfirm = onDiscardConfirm),
                title = { Text(stringResource(Res.string.unsaved_warning_message)) },
                confirmButton = {
                    TextButton(onClick = onDiscardConfirm) {
                        Text(stringResource(Res.string.discard))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDiscardCancel) {
                        Text(stringResource(Res.string.cancel))
                    }
                },
            )
        } else if (editorState.showDeleteConfirmDialog) {
            AlertDialog(
                onDismissRequest = onDeleteCancel,
                modifier = Modifier.dialogConfirmCancelKeys(onDismiss = onDeleteCancel, onConfirm = onDeleteConfirm),
                title = { Text(stringResource(Res.string.reference_note_delete_confirm_title)) },
                text = { Text(stringResource(Res.string.reference_note_delete_confirm_message)) },
                confirmButton = {
                    Button(onClick = onDeleteConfirm) {
                        Text(stringResource(Res.string.delete))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDeleteCancel) {
                        Text(stringResource(Res.string.cancel))
                    }
                },
            )
        } else {
            AddEditReferenceNoteDialog(
                editorState = editorState,
                onTopicChanged = onTopicChanged,
                onSuggestionClicked = onSuggestionClicked,
                onTextChanged = onTextChanged,
                onSaveClicked = onSaveClicked,
                onDismissRequested = onDismissRequested,
                onDeleteClicked = onDeleteClicked,
            )
        }
    }

    val renameState = state.renameTopicState
    if (renameState != null) {
        RenameTopicDialog(
            renameTopicState = renameState,
            onRenameTopicTextChanged = onRenameTopicTextChanged,
            onRenameTopicConfirm = onRenameTopicConfirm,
            onRenameTopicDismiss = onRenameTopicDismiss,
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                modifier =
                    Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                shape = RoundedCornerShape(20.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onAddClicked,
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(Res.string.add_entry_content_description),
                )
            }
        },
    ) { paddingValues ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .consumeWindowInsets(paddingValues)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal,
                        ),
                    ),
        ) {
            Toolbar(
                onBackClick = onBack,
            )
            if (state.allTopics.isNotEmpty()) {
                OutlinedTextField(
                    value = state.filterQuery,
                    onValueChange = onFilterQueryChanged,
                    placeholder = { Text(stringResource(Res.string.filter_reference_notes)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (state.filterQuery.isNotEmpty()) {
                            IconButton(onClick = onClearFilterClicked) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = stringResource(Res.string.clear_filter),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            if (state.allTopics.isEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 64.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(Res.string.reference_notes_empty),
                        style = MaterialTheme.typography.displaySmall,
                    )
                }
            } else if (state.groups.isEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 64.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(Res.string.reference_notes_filter_empty),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onClearFilterClicked) {
                        Text(stringResource(Res.string.clear_filter))
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                ReferenceNotesList(
                    groups = state.groups,
                    onEditClicked = onEditClicked,
                    onAddToTopicClicked = onAddToTopicClicked,
                    onRenameTopicClicked = onRenameTopicClicked,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun ReferenceNotesList(
    groups: List<ReferenceNoteGroup>,
    onEditClicked: (ReferenceNote) -> Unit,
    onAddToTopicClicked: (String) -> Unit,
    onRenameTopicClicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LazyColumn(
        modifier = modifier,
        state = listState,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.forEach { group ->
            item(key = "topic_${group.topic}") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp),
                ) {
                    Text(
                        text = group.topic,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { onAddToTopicClicked(group.topic) },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(Res.string.reference_note_add_to_topic),
                        )
                    }
                    IconButton(
                        onClick = { onRenameTopicClicked(group.topic) },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(Res.string.reference_note_rename_topic),
                        )
                    }
                }
            }
            items(group.notes, key = { it.id }) { note ->
                ReferenceNoteListItem(
                    note = note,
                    onEditClicked = { onEditClicked(note) },
                )
            }
        }
        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
private fun ReferenceNoteListItem(
    note: ReferenceNote,
    onEditClicked: () -> Unit,
) {
    Card(
        onClick = onEditClicked,
        shape = RoundedCornerShape(16.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = note.text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEditReferenceNoteDialog(
    editorState: ReferenceNoteEditorState,
    onTopicChanged: (String) -> Unit,
    onSuggestionClicked: (String) -> Unit,
    onTextChanged: (String) -> Unit,
    onSaveClicked: () -> Unit,
    onDismissRequested: () -> Unit,
    onDeleteClicked: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequested,
        title = {
            Text(
                text =
                    stringResource(
                        if (editorState.isEditing) {
                            Res.string.reference_note_edit_title
                        } else {
                            Res.string.reference_note_add_title
                        },
                    ),
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = editorState.topic,
                    onValueChange = onTopicChanged,
                    label = { Text(stringResource(Res.string.reference_note_topic_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (editorState.suggestions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        editorState.suggestions.forEach { suggestion ->
                            SuggestionChip(
                                onClick = { onSuggestionClicked(suggestion) },
                                label = { Text(suggestion) },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = editorState.text,
                    onValueChange = onTextChanged,
                    label = { Text(stringResource(Res.string.reference_note_text_label)) },
                    minLines = 3,
                    maxLines = 8,
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                        ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onSaveClicked,
                enabled = editorState.canSave,
            ) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (editorState.isEditing) {
                    IconButton(onClick = onDeleteClicked) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(Res.string.delete),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                TextButton(onClick = onDismissRequested) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        },
    )
}

@Composable
private fun RenameTopicDialog(
    renameTopicState: RenameTopicDialogState,
    onRenameTopicTextChanged: (String) -> Unit,
    onRenameTopicConfirm: () -> Unit,
    onRenameTopicDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onRenameTopicDismiss,
        title = {
            Text(stringResource(Res.string.reference_note_rename_topic_title))
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = renameTopicState.newTopic,
                    onValueChange = onRenameTopicTextChanged,
                    label = { Text(stringResource(Res.string.reference_note_rename_topic_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                renameTopicState.mergeTargetTopic?.let { mergeTarget ->
                    Text(
                        text = stringResource(Res.string.reference_note_rename_merge_hint, mergeTarget),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onRenameTopicConfirm,
                enabled = renameTopicState.canSave,
            ) {
                Text(stringResource(Res.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onRenameTopicDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
    )
}
