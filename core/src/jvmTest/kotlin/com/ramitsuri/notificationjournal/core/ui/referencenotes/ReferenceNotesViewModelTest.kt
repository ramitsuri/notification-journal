package com.ramitsuri.notificationjournal.core.ui.referencenotes

import com.ramitsuri.notificationjournal.core.data.AppDatabase
import com.ramitsuri.notificationjournal.core.data.getTestDb
import com.ramitsuri.notificationjournal.core.repository.ReferenceNoteRepository
import com.ramitsuri.notificationjournal.core.utils.PrefManager
import com.ramitsuri.notificationjournal.core.utils.TestClock
import com.ramitsuri.notificationjournal.core.utils.TestDataSendHelper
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
    private lateinit var dataSendHelper: TestDataSendHelper
    private lateinit var repository: ReferenceNoteRepository
    private lateinit var viewModel: ReferenceNotesViewModel

    @Before
    fun setUp() {
        db = getTestDb()
        testClock = TestClock()
        testClock.now = Instant.parse("2025-01-01T10:00:00Z")
        dataSendHelper = TestDataSendHelper()
        val prefManager = PrefManager(com.ramitsuri.notificationjournal.core.utils.testJson, com.ramitsuri.notificationjournal.core.utils.getTestDataKeyValueStore())
        repository = ReferenceNoteRepository(db.referenceNoteDao(), testClock, dataSendHelper, prefManager, null)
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

    @Test
    fun `inline filtering filters groups by topic or body text case-insensitively while allTopics remains unfiltered`() =
        runTest {
            repository.create("Gift Ideas", "Buy a book")
            repository.create("Gift Ideas", "Buy a watch")
            repository.create("Health", "Drink water")
            repository.create("Health", "Buy vitamins")

            viewModel.state.first { it.groups.size == 2 }

            // Matching Topic name -> includes Topic with ALL notes
            viewModel.onFilterQueryChanged("gift")
            var state = viewModel.state.value
            assertEquals("gift", state.filterQuery)
            assertEquals(listOf("Gift Ideas"), state.groups.map { it.topic })
            assertEquals(2, state.groups.single().notes.size)
            assertEquals(listOf("Gift Ideas", "Health"), state.allTopics) // Unfiltered!

            // Matching body text in multiple topics -> includes topics with only matching notes
            viewModel.onFilterQueryChanged("buy")
            state = viewModel.state.value
            assertEquals(2, state.groups.size)
            assertEquals("Gift Ideas", state.groups[0].topic)
            assertEquals(2, state.groups[0].notes.size) // Both match "buy"
            assertEquals("Health", state.groups[1].topic)
            assertEquals(1, state.groups[1].notes.size) // Only "Buy vitamins" matches "buy"
            assertEquals("Buy vitamins", state.groups[1].notes.single().text)

            // Body text matching single note
            viewModel.onFilterQueryChanged("water")
            state = viewModel.state.value
            assertEquals(1, state.groups.size)
            assertEquals("Health", state.groups.single().topic)
            assertEquals("Drink water", state.groups.single().notes.single().text)

            // No match
            viewModel.onFilterQueryChanged("nonexistent")
            state = viewModel.state.value
            assertTrue(state.groups.isEmpty())
            assertEquals(listOf("Gift Ideas", "Health"), state.allTopics)

            // Clear filter
            viewModel.onClearFilterClicked()
            state = viewModel.state.value
            assertEquals("", state.filterQuery)
            assertEquals(2, state.groups.size)
        }

    @Test
    fun `onAddToTopicClicked pre-fills topic with isDirty false`() =
        runTest {
            repository.create("Health", "Drink water")
            viewModel.state.first { it.groups.size == 1 }

            viewModel.onAddToTopicClicked("Health")
            val editor = viewModel.state.value.editorState
            assertNotNull(editor)
            assertEquals("Health", editor?.topic)
            assertEquals("", editor?.text)
            assertEquals("Health", editor?.initialTopic)
            assertEquals("", editor?.initialText)
            assertFalse(editor?.isDirty == true)
            assertFalse(editor?.canSave == true) // Text is empty

            // Dismiss immediately without dirty check dialog
            viewModel.onDismissRequested()
            assertNull(viewModel.state.value.editorState)
        }

    @Test
    fun `rename topic dialog validation mergeTargetTopic detection and confirmation`() =
        runTest {
            repository.create("Gift Ideas", "Buy a book")
            repository.create("Gifts", "Buy a watch")
            viewModel.state.first { it.allTopics.size == 2 }

            // Open rename dialog for "Gift Ideas"
            viewModel.onRenameTopicClicked("Gift Ideas")
            var renameState = viewModel.state.value.renameTopicState
            assertNotNull(renameState)
            assertEquals("Gift Ideas", renameState?.originalTopic)
            assertEquals("Gift Ideas", renameState?.newTopic)
            assertFalse(renameState?.canSave == true) // Same topic initially
            assertNull(renameState?.mergeTargetTopic)

            // Type blank -> canSave false
            viewModel.onRenameTopicTextChanged("   ")
            renameState = viewModel.state.value.renameTopicState
            assertFalse(renameState?.canSave == true)

            // Type recase "gift ideas" -> canSave true, mergeTargetTopic null
            viewModel.onRenameTopicTextChanged("gift ideas")
            renameState = viewModel.state.value.renameTopicState
            assertTrue(renameState?.canSave == true)
            assertNull(renameState?.mergeTargetTopic)

            // Type merge target "gifts" -> matches existing "Gifts" case-insensitively -> mergeTargetTopic = "Gifts"
            viewModel.onRenameTopicTextChanged("gifts")
            renameState = viewModel.state.value.renameTopicState
            assertTrue(renameState?.canSave == true)
            assertEquals("Gifts", renameState?.mergeTargetTopic)

            // Confirm rename -> merges "Gift Ideas" into "Gifts"
            viewModel.onRenameTopicConfirm()
            val stateAfterConfirm = viewModel.state.first {
                it.renameTopicState == null && it.allTopics == listOf("Gifts")
            }
            assertEquals(1, stateAfterConfirm.groups.size)
            assertEquals("Gifts", stateAfterConfirm.groups.single().topic)
            assertEquals(2, stateAfterConfirm.groups.single().notes.size)
        }

    @Test
    fun `deleting last note while filtering clears filterQuery so new notes are visible`() =
        runTest {
            val note = repository.create("Gift Ideas", "Buy a book")!!
            viewModel.state.first { it.groups.size == 1 }

            viewModel.onFilterQueryChanged("gift")
            assertEquals("gift", viewModel.state.value.filterQuery)

            repository.delete(note.id)
            val emptyState = viewModel.state.first { it.allTopics.isEmpty() }
            assertEquals("", emptyState.filterQuery)

            repository.create("Books", "Dune")
            val newState = viewModel.state.first { it.groups.size == 1 }
            assertEquals("Books", newState.groups.single().topic)
            assertEquals("Dune", newState.groups.single().notes.single().text)
        }
}
