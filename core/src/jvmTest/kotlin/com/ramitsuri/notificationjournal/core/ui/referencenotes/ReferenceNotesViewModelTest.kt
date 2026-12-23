package com.ramitsuri.notificationjournal.core.ui.referencenotes

import com.ramitsuri.notificationjournal.core.data.AppDatabase
import com.ramitsuri.notificationjournal.core.data.getTestDb
import com.ramitsuri.notificationjournal.core.repository.ReferenceNoteRepository
import com.ramitsuri.notificationjournal.core.utils.TestClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

class ReferenceNotesViewModelTest {
    private lateinit var db: AppDatabase
    private lateinit var testClock: TestClock
    private lateinit var repository: ReferenceNoteRepository
    private lateinit var viewModel: ReferenceNotesViewModel

    @Before
    fun setUp() {
        db = getTestDb()
        testClock = TestClock()
        testClock.now = Instant.parse("2025-01-01T10:00:00Z")
        repository = ReferenceNoteRepository(db.referenceNoteDao(), testClock)
        viewModel = ReferenceNotesViewModel(repository)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `observes groups and allTopics reactively`() =
        runTest {
            repository.create("Books", "Book 1")
            repository.create("Apple", "Apple 1")

            val state = viewModel.state.first { it.groups.size == 2 && it.allTopics.size == 2 }
            assertEquals(listOf("Apple", "Books"), state.allTopics)
            assertEquals(listOf("Apple", "Books"), state.groups.map { it.topic })
        }

    @Test
    fun `autocomplete suggestions filter case-insensitively and exclude exact case-sensitive matches`() =
        runTest {
            repository.create("Books", "Book 1")
            repository.create("Bookstores", "Store 1")
            repository.create("Cookbooks", "Recipe 1")
            repository.create("Audiobooks", "Audio 1")

            viewModel.state.first { it.allTopics.size == 4 }

            viewModel.onAddClicked()
            var editor = viewModel.state.value.editorState
            assertNotNull(editor)

            // Empty topic -> shows all topics
            assertEquals(listOf("Audiobooks", "Books", "Bookstores", "Cookbooks"), editor?.suggestions)

            // Typing "book" -> filters case-insensitively (all 4 contain "book"), none equal "book" exact case-sensitive match
            viewModel.onTopicChanged("book")
            editor = viewModel.state.value.editorState
            assertEquals(listOf("Audiobooks", "Books", "Bookstores", "Cookbooks"), editor?.suggestions)

            // Typing "Books" -> exact match "Books" excluded, returns ["Audiobooks", "Bookstores", "Cookbooks"]
            viewModel.onTopicChanged("Books")
            editor = viewModel.state.value.editorState
            assertEquals(listOf("Audiobooks", "Bookstores", "Cookbooks"), editor?.suggestions)

            // Typing "BOOKSTORES" -> substring matches "Bookstores", no exact case-sensitive match (BOOKSTORES != Bookstores)
            viewModel.onTopicChanged("BOOKSTORES")
            editor = viewModel.state.value.editorState
            assertEquals(listOf("Bookstores"), editor?.suggestions)

            // Clicking suggestion sets topic
            viewModel.onSuggestionClicked("Books")
            editor = viewModel.state.value.editorState
            assertEquals("Books", editor?.topic)
            assertEquals(listOf("Audiobooks", "Bookstores", "Cookbooks"), editor?.suggestions)
        }

    @Test
    fun `canSave validation requires non-blank topic and text`() =
        runTest {
            viewModel.onAddClicked()
            assertFalse(viewModel.state.value.editorState?.canSave == true)

            viewModel.onTopicChanged("   ")
            viewModel.onTextChanged("Valid text")
            assertFalse(viewModel.state.value.editorState?.canSave == true)

            viewModel.onTopicChanged("Valid topic")
            viewModel.onTextChanged("   ")
            assertFalse(viewModel.state.value.editorState?.canSave == true)

            viewModel.onTopicChanged("Valid topic")
            viewModel.onTextChanged("Valid text")
            assertTrue(viewModel.state.value.editorState?.canSave == true)
        }

    @Test
    fun `add flow creates reference note and closes editor`() =
        runTest {
            viewModel.onAddClicked()
            viewModel.onTopicChanged("Health")
            viewModel.onTextChanged("Drink water")
            viewModel.onSaveClicked()

            val state = viewModel.state.first {
                it.editorState == null && it.groups.singleOrNull()?.notes?.singleOrNull()?.text == "Drink water"
            }
            val group = state.groups.single()
            assertEquals("Health", group.topic)
            assertEquals("Drink water", group.notes.single().text)
        }

    @Test
    fun `edit flow updates reference note in place`() =
        runTest {
            val note = repository.create("Health", "Drink 2L water")!!
            viewModel.state.first { it.groups.size == 1 }

            viewModel.onEditClicked(note)
            val initialEditor = viewModel.state.value.editorState
            assertNotNull(initialEditor)
            assertEquals(note.id, initialEditor?.editingId)
            assertEquals("Health", initialEditor?.topic)
            assertEquals("Drink 2L water", initialEditor?.text)
            assertFalse(initialEditor?.isDirty == true)

            testClock.now = Instant.parse("2025-01-01T11:00:00Z")
            viewModel.onTextChanged("Drink 3L water")
            assertTrue(viewModel.state.value.editorState?.isDirty == true)

            viewModel.onSaveClicked()

            val stateAfterSave = viewModel.state.first {
                it.editorState == null && it.groups.singleOrNull()?.notes?.singleOrNull()?.text == "Drink 3L water"
            }
            val updatedNote = stateAfterSave.groups.single().notes.single()
            assertEquals("Health", updatedNote.topic)
            assertEquals("Drink 3L water", updatedNote.text)
            assertEquals(Instant.parse("2025-01-01T10:00:00Z"), updatedNote.createdAt)
            assertEquals(Instant.parse("2025-01-01T11:00:00Z"), updatedNote.updatedAt)
        }

    @Test
    fun `dismiss with dirty state opens discard dialog, discard confirm closes editor, discard cancel keeps editor`() =
        runTest {
            viewModel.onAddClicked()
            assertNull(viewModel.state.value.editorState?.showDiscardDialog.takeIf { it == true })

            // Clean editor dismisses without discard dialog
            viewModel.onDismissRequested()
            assertNull(viewModel.state.value.editorState)

            // Dirty editor dismisses with discard dialog
            viewModel.onAddClicked()
            viewModel.onTopicChanged("Some topic")
            viewModel.onDismissRequested()
            assertTrue(viewModel.state.value.editorState?.showDiscardDialog == true)

            // Cancel discard dialog
            viewModel.onDiscardCancel()
            assertFalse(viewModel.state.value.editorState?.showDiscardDialog == true)
            assertEquals("Some topic", viewModel.state.value.editorState?.topic)

            // Confirm discard closes editor
            viewModel.onDismissRequested()
            viewModel.onDiscardConfirm()
            assertNull(viewModel.state.value.editorState)
        }

    @Test
    fun `delete flow requires confirm in edit mode, confirming deletes note and closes editor`() =
        runTest {
            val note = repository.create("Topic", "Text to delete")!!
            viewModel.state.first { it.groups.size == 1 }

            viewModel.onEditClicked(note)
            viewModel.onDeleteClicked()
            assertTrue(viewModel.state.value.editorState?.showDeleteConfirmDialog == true)

            viewModel.onDeleteCancel()
            assertFalse(viewModel.state.value.editorState?.showDeleteConfirmDialog == true)

            viewModel.onDeleteClicked()
            viewModel.onDeleteConfirm()

            val stateAfterDelete = viewModel.state.first { it.groups.isEmpty() && it.editorState == null }
            assertTrue(stateAfterDelete.groups.isEmpty())
        }
}
