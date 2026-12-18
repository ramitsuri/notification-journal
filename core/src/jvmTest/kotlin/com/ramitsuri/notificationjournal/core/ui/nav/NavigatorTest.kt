package com.ramitsuri.notificationjournal.core.ui.nav

import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.utils.BaseTest
import com.ramitsuri.notificationjournal.core.utils.TestClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class NavigatorTest : BaseTest() {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        (clock as TestClock).now = Instant.parse("2025-01-15T12:00:00Z")
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testNavigateToViewJournalEntryDayDirectly() =
        runTest(testDispatcher) {
            val navigator =
                Navigator(
                    repository = repository,
                    scope = backgroundScope,
                    clock = clock,
                )
            backgroundScope.launch { navigator.dates.collect() }
            navigator.dates.first { it != null }

            val targetDate = LocalDate(2025, 1, 15)
            navigator.navigate(Route.ViewJournalEntryDay(date = targetDate))

            assertEquals(Route.ViewJournalEntryDay(date = targetDate), navigator.backstack.last())
        }

    @Test
    fun testOpenJournalEntry_unreconciledDate_routesToJournalEntry() =
        runTest(testDispatcher) {
            val unreconciledDate = LocalDate(2025, 1, 15)
            db.journalEntryDao().insert(
                listOf(
                    JournalEntry(
                        id = "e1",
                        entryTime = LocalDateTime(2025, 1, 15, 10, 0),
                        text = "Unreconciled entry",
                        reconciled = false,
                    ),
                ),
            )

            val navigator =
                Navigator(
                    repository = repository,
                    scope = backgroundScope,
                    clock = clock,
                )
            backgroundScope.launch { navigator.dates.collect() }
            navigator.dates.first { it?.contains(unreconciledDate) == true }

            navigator.navigate(Route.JournalEntry(selectedDate = unreconciledDate))
            navigator.awaitDestination { it is Route.JournalEntry }

            assertEquals(Route.JournalEntry(selectedDate = unreconciledDate), navigator.backstack.last())
            assertEquals(unreconciledDate, navigator.selectedDate)
        }

    @Test
    fun testOpenJournalEntry_reconciledDate_routesToViewJournalEntryDay() =
        runTest(testDispatcher) {
            val reconciledDate = LocalDate(2025, 1, 10)
            val entryId = "entry-123"
            db.journalEntryDao().insert(
                listOf(
                    JournalEntry(
                        id = entryId,
                        entryTime = LocalDateTime(2025, 1, 10, 10, 0),
                        text = "Reconciled entry",
                        reconciled = true,
                    ),
                ),
            )

            val navigator =
                Navigator(
                    repository = repository,
                    scope = backgroundScope,
                    clock = clock,
                )
            backgroundScope.launch { navigator.dates.collect() }
            navigator.dates.first { it != null }

            navigator.navigate(Route.JournalEntry(selectedDate = reconciledDate, highlightEntryId = entryId))
            navigator.awaitDestination { it is Route.ViewJournalEntryDay }

            assertEquals(
                Route.ViewJournalEntryDay(date = reconciledDate, entryId = entryId),
                navigator.backstack.last(),
            )
        }

    @Test
    fun testReconcilingOrUnreconcilingDateWhileOnViewJournalEntryDayDoesNotDisruptBackstack() =
        runTest(testDispatcher) {
            val date = LocalDate(2025, 1, 10)
            val entry =
                JournalEntry(
                    id = "e1",
                    entryTime = LocalDateTime(2025, 1, 10, 10, 0),
                    text = "Entry",
                    reconciled = true,
                )
            db.journalEntryDao().insert(entry)

            val navigator =
                Navigator(
                    repository = repository,
                    scope = backgroundScope,
                    clock = clock,
                )
            backgroundScope.launch { navigator.dates.collect() }
            navigator.dates.first { it != null }

            navigator.navigate(Route.ViewJournalEntryDay(date = date))
            assertEquals(Route.ViewJournalEntryDay(date = date), navigator.backstack.last())

            // Unreconcile entry in DB -> updates dates flow
            db.journalEntryDao().update(listOf(entry.copy(reconciled = false)))
            navigator.dates.first { it?.contains(date) == true }

            // Verify Browse backstack is not disrupted
            assertEquals(Route.ViewJournalEntryDay(date = date), navigator.backstack.last())

            // Reconcile entry back in DB
            db.journalEntryDao().update(listOf(entry.copy(reconciled = true)))
            navigator.dates.first { it?.contains(date) == false }

            // Verify Browse backstack is still intact
            assertEquals(Route.ViewJournalEntryDay(date = date), navigator.backstack.last())
        }

    @Test
    fun testRequestAndConsumePendingBrowseDate() =
        runTest(testDispatcher) {
            val navigator =
                Navigator(
                    repository = repository,
                    scope = backgroundScope,
                    clock = clock,
                )
            assertNull(navigator.pendingBrowseDate)

            val date = LocalDate(2025, 1, 12)
            navigator.requestBrowseDate(date)
            assertEquals(date, navigator.pendingBrowseDate)

            navigator.consumePendingBrowseDate()
            assertNull(navigator.pendingBrowseDate)
        }

    private suspend fun Navigator.awaitDestination(predicate: (Route) -> Boolean) {
        while (!predicate(backstack.last())) {
            yield()
        }
    }
}
