package com.ramitsuri.notificationjournal.core.ui.editjournal

import androidx.lifecycle.ViewModelStore
import com.ramitsuri.notificationjournal.core.data.dictionary.DictionaryDao
import com.ramitsuri.notificationjournal.core.data.dictionary.DictionaryItem
import com.ramitsuri.notificationjournal.core.di.PlatformConfig
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.spellcheck.SpellChecker
import com.ramitsuri.notificationjournal.core.ui.nav.Route
import com.ramitsuri.notificationjournal.core.utils.BaseTest
import com.ramitsuri.notificationjournal.core.utils.JournalEntryNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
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
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class EditJournalEntryViewModelTest : BaseTest() {
    private val viewModelStore = ViewModelStore()
    private val testDate = LocalDate(2025, 1, 7)

    @After
    fun tearDown() {
        viewModelStore.clear()
        Dispatchers.resetMain()
        db.close()
    }

    @Test
    fun `save on reconciled entry sets reconciled false`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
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
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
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
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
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

    @Test
    fun `delete removes entry and signals completion`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val entry =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "To delete",
                    tag = "Personal",
                    reconciled = false,
                )
            db.journalEntryDao().insert(entry)

            val viewModel = createViewModel("entry-1")
            viewModel.state.first { it.textFieldState.text.toString() == "To delete" }

            viewModel.delete()
            viewModel.saved.first { it }

            assertTrue(db.journalEntryDao().get("entry-1")!!.deleted)
        }

    @Test
    fun `notify delegates to notification helper and exposes allowNotify`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val entry =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Remind me",
                    tag = "Personal",
                    reconciled = false,
                )
            db.journalEntryDao().insert(entry)

            var notifiedEntry: JournalEntry? = null
            var notifiedIn: Duration? = null
            val helper =
                object : JournalEntryNotificationHelper {
                    override fun show(
                        journalEntry: JournalEntry,
                        showIn: Duration,
                    ) {
                        notifiedEntry = journalEntry
                        notifiedIn = showIn
                    }
                }
            val viewModel =
                createViewModel(
                    entryId = "entry-1",
                    allowJournalEntryNotify = true,
                    notificationHelper = helper,
                )
            val loadedState =
                viewModel.state.first { it.textFieldState.text.toString() == "Remind me" }
            assertTrue(loadedState.allowNotify)

            viewModel.notify(15.minutes)

            assertEquals("entry-1", notifiedEntry?.id)
            assertEquals(15.minutes, notifiedIn)
        }

    private fun TestScope.createViewModel(
        entryId: String,
        allowJournalEntryNotify: Boolean = false,
        notificationHelper: JournalEntryNotificationHelper? = null,
    ): EditJournalEntryViewModel {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val ioDispatcher = StandardTestDispatcher(testScheduler)
        val spellChecker =
            SpellChecker(
                backgroundScope,
                ioDispatcher,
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
            platformConfig =
                PlatformConfig(
                    isDesktop = !allowJournalEntryNotify,
                    allowJournalImport = false,
                    allowJournalEntryNotify = allowJournalEntryNotify,
                ),
            notificationHelper = notificationHelper,
            clock = clock,
        ).also { viewModelStore.put("edit", it) }
    }
}
