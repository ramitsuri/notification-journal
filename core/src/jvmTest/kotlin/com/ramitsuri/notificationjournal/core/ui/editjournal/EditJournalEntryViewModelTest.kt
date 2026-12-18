package com.ramitsuri.notificationjournal.core.ui.editjournal

import com.ramitsuri.notificationjournal.core.data.dictionary.DictionaryDao
import com.ramitsuri.notificationjournal.core.data.dictionary.DictionaryItem
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.spellcheck.SpellChecker
import com.ramitsuri.notificationjournal.core.ui.nav.Route
import com.ramitsuri.notificationjournal.core.utils.BaseTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditJournalEntryViewModelTest : BaseTest() {
    private lateinit var spellChecker: SpellChecker
    private val testDate = LocalDate(2025, 1, 7)

    @Before
    fun setUp() {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        db.close()
    }

    @Test
    fun `save on reconciled entry sets reconciled false`() =
        runTest {
            val entry =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Original text",
                    tag = "Personal",
                    reconciled = true,
                )
            db.journalEntryDao().insert(entry)

            assertTrue(repository.getNotReconciledDatesFlow().first().isEmpty())

            val viewModel = createViewModel("entry-1")
            viewModel.state.first { it.textFieldState.text.toString() == "Original text" }

            viewModel.tagClicked("Work")
            viewModel.save()

            viewModel.saved.first { it }

            val updatedEntry = db.journalEntryDao().get("entry-1")!!
            assertFalse(updatedEntry.reconciled)
            assertEquals("Work", updatedEntry.tag)
            assertEquals(listOf(testDate), repository.getNotReconciledDatesFlow().first())
        }

    @Test
    fun `save moving reconciled entry to different date unreconciles source and destination dates`() =
        runTest {
            val entry1 =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Entry 1",
                    tag = "Personal",
                    reconciled = true,
                )
            val entry2 =
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "Entry 2",
                    tag = "Personal",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entry1, entry2))

            assertTrue(repository.getNotReconciledDatesFlow().first().isEmpty())

            val viewModel = createViewModel("entry-1")
            viewModel.state.first { it.textFieldState.text.toString() == "Entry 1" }

            val nextDate = LocalDate(2025, 1, 8)
            viewModel.dateSelected(nextDate)
            viewModel.save()

            viewModel.saved.first { it }

            val movedEntry = db.journalEntryDao().get("entry-1")!!
            assertFalse(movedEntry.reconciled)
            assertEquals(nextDate, movedEntry.entryTime.date)

            val remainingEntry = db.journalEntryDao().get("entry-2")!!
            assertFalse(remainingEntry.reconciled)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first().sorted()
            assertEquals(listOf(testDate, nextDate), notReconciledDates)
        }

    @Test
    fun `clicking already selected tag deselects it`() =
        runTest {
            val entry =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Original text",
                    tag = "Personal",
                    reconciled = false,
                )
            db.journalEntryDao().insert(entry)

            val viewModel = createViewModel("entry-1")
            viewModel.state.first { it.selectedTag == "Personal" }

            viewModel.tagClicked("Personal")
            assertNull(viewModel.state.value.selectedTag)
        }

    private fun TestScope.createViewModel(entryId: String): EditJournalEntryViewModel {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        spellChecker =
            SpellChecker(
                backgroundScope,
                dispatcher,
                dispatcher,
                object : DictionaryDao() {
                    override suspend fun getItems(): List<DictionaryItem> = listOf()

                    override suspend fun insert(item: DictionaryItem) {}
                },
            )
        return EditJournalEntryViewModel(
            arg = Route.EditEntry(entryId = entryId),
            repository = repository,
            tagsDao = db.tagsDao(),
            templatesDao = db.templateDao(),
            spellChecker = spellChecker,
            prefManager = prefManager,
            clock = clock,
        )
    }
}
