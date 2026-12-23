package com.ramitsuri.notificationjournal.core.ui.journalentry

import com.ramitsuri.notificationjournal.core.data.ReconcileCheckDao
import com.ramitsuri.notificationjournal.core.model.EntryConflict
import com.ramitsuri.notificationjournal.core.model.ReconcileCheck
import com.ramitsuri.notificationjournal.core.model.ReconcileCheckMatchType
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.entry.JournalEntry
import com.ramitsuri.notificationjournal.core.model.sync.Entity
import com.ramitsuri.notificationjournal.core.model.sync.Payload
import com.ramitsuri.notificationjournal.core.network.DataReceiveHelper
import com.ramitsuri.notificationjournal.core.network.VerifyEntriesHelper
import com.ramitsuri.notificationjournal.core.network.WebSocketHelper
import com.ramitsuri.notificationjournal.core.repository.ReferenceNoteRepository
import com.ramitsuri.notificationjournal.core.sync.AppLifecycleCoordinator
import com.ramitsuri.notificationjournal.core.utils.BaseTest
import com.ramitsuri.notificationjournal.core.utils.testJson
import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class JournalEntryViewModelTest : BaseTest() {
    private lateinit var reconcileCheckDao: ReconcileCheckDao
    private lateinit var httpClient: HttpClient

    // Tuesday, Jan 7, 2025
    private val testDate = LocalDate(2025, 1, 7)

    @Before
    fun setUp() {
        reconcileCheckDao = db.reconcileCheckDao()
        httpClient = HttpClient()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        httpClient.close()
        db.close()
    }

    @Test
    fun `onReconcile with untagged entries exposes hard blocker and does not reconcile`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            val untaggedEntry =
                JournalEntry(
                    id = "entry-untagged",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Quick note",
                    tag = Tag.NO_TAG.value,
                )
            db.journalEntryDao().insert(untaggedEntry)
            viewModel.state.first { state ->
                val dayGroup = state.dayGroup
                dayGroup != null && dayGroup.date == testDate && dayGroup.untaggedCount == 1
            }

            viewModel.onReconcile()

            val blockerState =
                viewModel.state.first { it.reconcileDialogState != null }
            assertEquals(
                ReconcileDialogState.HardBlocker(untaggedCount = 1, conflictCount = 0),
                blockerState.reconcileDialogState,
            )
            assertFalse(db.journalEntryDao().get("entry-untagged")!!.reconciled)

            viewModel.dismissReconcileDialog()
            val dismissedState = viewModel.state.first { it.reconcileDialogState == null }
            assertNull(dismissedState.reconcileDialogState)
            collectJob.cancel()
        }

    @Test
    fun `onReconcile with unresolved conflicts exposes hard blocker and does not reconcile`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val entry =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Woke up at 7",
                    tag = "Health",
                )
            db.journalEntryDao().insert(entry)
            db.entryConflictDao().insert(
                EntryConflict(
                    id = "conflict-1",
                    entryId = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Woke up at 8",
                    tag = "Health",
                    senderName = "Phone",
                ),
            )

            val loadedState =
                viewModel.state.first {
                    it.dayGroup?.date == testDate && it.dayGroupConflictCount == 1
                }
            assertEquals(1, loadedState.dayGroupConflictCount)

            viewModel.onReconcile()

            val blockerState = viewModel.state.first { it.reconcileDialogState != null }
            assertEquals(
                ReconcileDialogState.HardBlocker(untaggedCount = 0, conflictCount = 1),
                blockerState.reconcileDialogState,
            )
            assertFalse(db.journalEntryDao().get("entry-1")!!.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `onReconcile with both untagged entries and conflicts reports both in hard blocker`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-tagged",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Ran",
                    tag = "Health",
                ),
            )
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-untagged",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "Untagged note",
                    tag = Tag.NO_TAG.value,
                ),
            )
            db.entryConflictDao().insert(
                EntryConflict(
                    id = "conflict-1",
                    entryId = "entry-tagged",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Walked",
                    tag = "Health",
                    senderName = "Watch",
                ),
            )

            viewModel.state.first { state ->
                val dayGroup = state.dayGroup
                dayGroup != null &&
                    dayGroup.date == testDate &&
                    dayGroup.untaggedCount == 1 &&
                    state.dayGroupConflictCount == 1
            }

            viewModel.onReconcile()

            val blockerState = viewModel.state.first { it.reconcileDialogState != null }
            assertEquals(
                ReconcileDialogState.HardBlocker(untaggedCount = 1, conflictCount = 1),
                blockerState.reconcileDialogState,
            )
            collectJob.cancel()
        }

    @Test
    fun `onReconcile reconciles immediately when all enabled checks pass`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Woke up at 7am",
                    tag = "Health",
                ),
            )
            val passingCheck =
                ReconcileCheck(
                    id = "check-pass",
                    tag = "Health",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY),
                    matchType = ReconcileCheckMatchType.STARTS_WITH,
                    query = "Woke up at",
                    enabled = true,
                )
            val disabledCheck =
                ReconcileCheck(
                    id = "check-disabled",
                    tag = "Feeling",
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = false,
                )
            val otherDayCheck =
                ReconcileCheck(
                    id = "check-monday",
                    tag = "Activity",
                    daysOfWeek = setOf(DayOfWeek.MONDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            reconcileCheckDao.upsert(passingCheck)
            reconcileCheckDao.upsert(disabledCheck)
            reconcileCheckDao.upsert(otherDayCheck)

            viewModel.state.first { state ->
                val dayGroup = state.dayGroup
                dayGroup != null &&
                    dayGroup.date == testDate &&
                    dayGroup.tagGroups.any { group -> group.entries.isNotEmpty() }
            }

            viewModel.onReconcile()

            db.journalEntryDao().getForDateFlow(testDate.toString()).first { entries ->
                entries.isNotEmpty() && entries.all { it.reconciled }
            }
            assertNull(viewModel.state.value.reconcileDialogState)
            assertTrue(db.journalEntryDao().get("entry-1")!!.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `onReconcile exposes soft warning on failed checks and dismiss cancels without reconciling`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Drank water",
                    tag = "Health",
                ),
            )
            val failingCheck =
                ReconcileCheck(
                    id = "check-fail",
                    tag = "Feeling",
                    daysOfWeek = DayOfWeek.entries.toSet(),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            reconcileCheckDao.upsert(failingCheck)

            viewModel.state.first { state ->
                val dayGroup = state.dayGroup
                dayGroup != null &&
                    dayGroup.date == testDate &&
                    dayGroup.tagGroups.any { group -> group.entries.isNotEmpty() }
            }

            viewModel.onReconcile()

            val warningState = viewModel.state.first { it.reconcileDialogState != null }
            assertEquals(
                ReconcileDialogState.FailedChecks(
                    date = testDate,
                    failedCheckSummaries = listOf(failingCheck.summary()),
                ),
                warningState.reconcileDialogState,
            )
            assertFalse(db.journalEntryDao().get("entry-1")!!.reconciled)

            viewModel.dismissReconcileDialog()
            val dismissedState = viewModel.state.first { it.reconcileDialogState == null }
            assertNull(dismissedState.reconcileDialogState)
            assertFalse(db.journalEntryDao().get("entry-1")!!.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `confirmReconcileAnyway reconciles after soft warning`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Drank water",
                    tag = "Health",
                ),
            )
            val failingCheck =
                ReconcileCheck(
                    id = "check-fail",
                    tag = "Activity",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY),
                    matchType = ReconcileCheckMatchType.CONTAINS_ALL_WORDS,
                    query = "to, work",
                    enabled = true,
                )
            reconcileCheckDao.upsert(failingCheck)

            viewModel.state.first { state ->
                val dayGroup = state.dayGroup
                dayGroup != null &&
                    dayGroup.date == testDate &&
                    dayGroup.tagGroups.any { group -> group.entries.isNotEmpty() }
            }

            viewModel.onReconcile()
            val warningState = viewModel.state.first { it.reconcileDialogState != null }
            assertEquals(
                ReconcileDialogState.FailedChecks(
                    date = testDate,
                    failedCheckSummaries = listOf("Tue, Wed • Activity • contains \"to\", \"work\""),
                ),
                warningState.reconcileDialogState,
            )

            viewModel.confirmReconcileAnyway()

            db.journalEntryDao().getForDateFlow(testDate.toString()).first { entries ->
                entries.isNotEmpty() && entries.all { it.reconciled }
            }
            assertNull(viewModel.state.value.reconcileDialogState)
            assertTrue(db.journalEntryDao().get("entry-1")!!.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `onReconcile on empty day group is a no-op even when checks are configured`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            reconcileCheckDao.upsert(
                ReconcileCheck(
                    id = "check-1",
                    tag = "Feeling",
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                ),
            )
            viewModel.state.first { it.dayGroup?.date == testDate }

            viewModel.onReconcile()
            testScheduler.advanceUntilIdle()

            assertNull(viewModel.state.value.reconcileDialogState)
            collectJob.cancel()
        }

    @Test
    fun `failingReconcileChecks is empty when all scheduled enabled checks pass`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Woke up at 7am",
                    tag = "Health",
                ),
            )
            reconcileCheckDao.upsert(
                ReconcileCheck(
                    id = "check-pass",
                    tag = "Health",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY),
                    matchType = ReconcileCheckMatchType.STARTS_WITH,
                    query = "Woke up at",
                    enabled = true,
                ),
            )
            reconcileCheckDao.upsert(
                ReconcileCheck(
                    id = "check-disabled",
                    tag = "Feeling",
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = false,
                ),
            )
            reconcileCheckDao.upsert(
                ReconcileCheck(
                    id = "check-monday",
                    tag = "Activity",
                    daysOfWeek = setOf(DayOfWeek.MONDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                ),
            )

            val loadedState =
                viewModel.state.first { state ->
                    val dayGroup = state.dayGroup
                    dayGroup != null &&
                        dayGroup.date == testDate &&
                        dayGroup.tagGroups.any { it.entries.isNotEmpty() }
                }

            assertEquals(emptyList<ReconcileCheck>(), loadedState.failingReconcileChecks)
            collectJob.cancel()
        }

    @Test
    fun `failingReconcileChecks surfaces only failing scheduled checks`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Drank water",
                    tag = "Health",
                ),
            )
            val passingCheck =
                ReconcileCheck(
                    id = "check-pass",
                    tag = "Health",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            val failingCheck =
                ReconcileCheck(
                    id = "check-fail",
                    tag = "Feeling",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            val disabledCheck =
                ReconcileCheck(
                    id = "check-disabled",
                    tag = "Activity",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = false,
                )
            reconcileCheckDao.upsert(passingCheck)
            reconcileCheckDao.upsert(failingCheck)
            reconcileCheckDao.upsert(disabledCheck)

            val loadedState =
                viewModel.state.first { state ->
                    state.dayGroup?.date == testDate && state.failingReconcileChecks.isNotEmpty()
                }

            assertEquals(listOf(failingCheck), loadedState.failingReconcileChecks)
            collectJob.cancel()
        }

    @Test
    fun `failingReconcileChecks updates reactively when entries are added, tagged, edited, or deleted`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.tagsDao().insertIfPossible(Tag(id = "tag-2", order = 2, value = "Feeling"))

            val healthCheck =
                ReconcileCheck(
                    id = "check-health",
                    tag = "Health",
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            val feelingCheck =
                ReconcileCheck(
                    id = "check-feeling",
                    tag = "Feeling",
                    matchType = ReconcileCheckMatchType.STARTS_WITH,
                    query = "Grateful",
                    enabled = true,
                )
            reconcileCheckDao.upsert(healthCheck)
            reconcileCheckDao.upsert(feelingCheck)

            val healthEntry =
                JournalEntry(
                    id = "entry-health",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Ran 5k",
                    tag = "Health",
                )
            db.journalEntryDao().insert(healthEntry)

            val initialFailureState =
                viewModel.state.first { state ->
                    state.dayGroup?.date == testDate && state.failingReconcileChecks == listOf(feelingCheck)
                }
            assertEquals(listOf(feelingCheck), initialFailureState.failingReconcileChecks)

            val untaggedFeelingEntry =
                JournalEntry(
                    id = "entry-feeling",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Grateful for coffee",
                    tag = Tag.NO_TAG.value,
                )
            db.journalEntryDao().insert(untaggedFeelingEntry)

            val stillFailingState =
                viewModel.state.first { state ->
                    state.dayGroup?.untaggedCount == 1
                }
            assertEquals(listOf(feelingCheck), stillFailingState.failingReconcileChecks)

            repository.update(untaggedFeelingEntry.copy(tag = "Feeling"))

            val passingState =
                viewModel.state.first { state ->
                    state.dayGroup?.untaggedCount == 0 && state.failingReconcileChecks.isEmpty()
                }
            assertEquals(emptyList<ReconcileCheck>(), passingState.failingReconcileChecks)

            val taggedFeelingEntry = db.journalEntryDao().get("entry-feeling")!!
            repository.updateText(taggedFeelingEntry.copy(text = "Tired"))

            val editedFailureState =
                viewModel.state.first { state ->
                    state.failingReconcileChecks == listOf(feelingCheck)
                }
            assertEquals(listOf(feelingCheck), editedFailureState.failingReconcileChecks)

            repository.delete(healthEntry)

            val bothFailingState =
                viewModel.state.first { state ->
                    state.failingReconcileChecks.toSet() == setOf(healthCheck, feelingCheck)
                }
            assertEquals(setOf(healthCheck, feelingCheck), bothFailingState.failingReconcileChecks.toSet())

            repository.delete(db.journalEntryDao().get("entry-feeling")!!)

            val emptyDayState =
                viewModel.state.first { state ->
                    state.dayGroup?.tagGroups?.isEmpty() == true && state.failingReconcileChecks.isEmpty()
                }
            assertEquals(emptyList<ReconcileCheck>(), emptyDayState.failingReconcileChecks)
            collectJob.cancel()
        }

    @Test
    fun `failingReconcileChecks updates reactively when reconcile checks and tags change`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            val healthTag = Tag(id = "tag-1", order = 1, value = "Health")
            db.tagsDao().insertIfPossible(healthTag)
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Walked",
                    tag = "Health",
                ),
            )

            val initialState =
                viewModel.state.first { state ->
                    state.dayGroup?.date == testDate && state.tags == listOf(healthTag)
                }
            assertEquals(emptyList<ReconcileCheck>(), initialState.failingReconcileChecks)

            val check =
                ReconcileCheck(
                    id = "check-1",
                    tag = "Feeling",
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            reconcileCheckDao.upsert(check)

            val addedCheckState =
                viewModel.state.first { it.failingReconcileChecks == listOf(check) }
            assertEquals(listOf(check), addedCheckState.failingReconcileChecks)

            reconcileCheckDao.update(check.copy(enabled = false))

            val disabledCheckState =
                viewModel.state.first { it.failingReconcileChecks.isEmpty() }
            assertEquals(emptyList<ReconcileCheck>(), disabledCheckState.failingReconcileChecks)

            reconcileCheckDao.update(check.copy(enabled = true))

            val reenabledCheckState =
                viewModel.state.first { it.failingReconcileChecks == listOf(check) }
            assertEquals(listOf(check), reenabledCheckState.failingReconcileChecks)

            val editedCheck = check.copy(tag = "Health")
            reconcileCheckDao.update(editedCheck)

            val editedCheckState =
                viewModel.state.first { it.failingReconcileChecks.isEmpty() }
            assertEquals(emptyList<ReconcileCheck>(), editedCheckState.failingReconcileChecks)

            val addedTag = Tag(id = "tag-2", order = 2, value = "Feeling")
            db.tagsDao().insertIfPossible(addedTag)

            val updatedTagsState =
                viewModel.state.first { it.tags.size == 2 }
            assertEquals(listOf(healthTag, addedTag), updatedTagsState.tags)
            assertEquals(emptyList<ReconcileCheck>(), updatedTagsState.failingReconcileChecks)
            collectJob.cancel()
        }

    @Test
    fun `failingReconcileChecks updates when switching dates and hides on empty day groups`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            // 2025-01-07 = Tuesday, 2025-01-08 = Wednesday, 2025-01-09 = Thursday
            val wednesday = LocalDate(2025, 1, 8)
            val thursday = LocalDate(2025, 1, 9)

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.tagsDao().insertIfPossible(Tag(id = "tag-2", order = 2, value = "Activity"))

            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-tue",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Slept well",
                    tag = "Health",
                ),
            )
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-wed",
                    entryTime = LocalDateTime(2025, 1, 8, 8, 0),
                    text = "Went running",
                    tag = "Activity",
                ),
            )

            val tuesdayCheck =
                ReconcileCheck(
                    id = "check-tue",
                    tag = "Activity",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            val wednesdayCheck =
                ReconcileCheck(
                    id = "check-wed",
                    tag = "Health",
                    daysOfWeek = setOf(DayOfWeek.WEDNESDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            val thursdayCheck =
                ReconcileCheck(
                    id = "check-thu",
                    tag = "Health",
                    daysOfWeek = setOf(DayOfWeek.THURSDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            reconcileCheckDao.upsert(tuesdayCheck)
            reconcileCheckDao.upsert(wednesdayCheck)
            reconcileCheckDao.upsert(thursdayCheck)

            val tuesdayState =
                viewModel.state.first { state ->
                    state.dayGroup?.date == testDate && state.failingReconcileChecks == listOf(tuesdayCheck)
                }
            assertEquals(listOf(tuesdayCheck), tuesdayState.failingReconcileChecks)

            viewModel.onDateSelected(wednesday)

            val wednesdayState =
                viewModel.state.first { state ->
                    state.dayGroup?.date == wednesday && state.failingReconcileChecks == listOf(wednesdayCheck)
                }
            assertEquals(listOf(wednesdayCheck), wednesdayState.failingReconcileChecks)

            viewModel.onDateSelected(thursday)

            val thursdayEmptyState =
                viewModel.state.first { state ->
                    state.dayGroup?.date == thursday
                }
            assertEquals(emptyList<ReconcileCheck>(), thursdayEmptyState.failingReconcileChecks)

            viewModel.onDateSelected(testDate)

            val backToTuesdayState =
                viewModel.state.first { state ->
                    state.dayGroup?.date == testDate && state.failingReconcileChecks == listOf(tuesdayCheck)
                }
            assertEquals(listOf(tuesdayCheck), backToTuesdayState.failingReconcileChecks)
            collectJob.cancel()
        }

    @Test
    fun `showFailingReconcileChecksDialog opens only when failing checks exist and dismisses`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Slept well",
                    tag = "Health",
                ),
            )
            viewModel.state.first { state ->
                state.dayGroup?.date == testDate && state.dayGroup.tagGroups.any { it.entries.isNotEmpty() }
            }

            viewModel.showFailingReconcileChecksDialog()
            assertFalse(viewModel.state.value.showFailingReconcileChecksDialog)

            val failingCheck =
                ReconcileCheck(
                    id = "check-fail",
                    tag = "Activity",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            reconcileCheckDao.upsert(failingCheck)

            viewModel.state.first { state ->
                state.failingReconcileChecks == listOf(failingCheck)
            }

            viewModel.showFailingReconcileChecksDialog()
            val openState = viewModel.state.first { it.showFailingReconcileChecksDialog }
            assertTrue(openState.showFailingReconcileChecksDialog)

            viewModel.dismissFailingReconcileChecksDialog()
            val dismissedState = viewModel.state.first { !it.showFailingReconcileChecksDialog }
            assertFalse(dismissedState.showFailingReconcileChecksDialog)
            collectJob.cancel()
        }

    @Test
    fun `showFailingReconcileChecksDialog clears when switching dates`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            val wednesday = LocalDate(2025, 1, 8)
            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-tue",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Slept well",
                    tag = "Health",
                ),
            )
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-wed",
                    entryTime = LocalDateTime(2025, 1, 8, 8, 0),
                    text = "Drank water",
                    tag = "Health",
                ),
            )
            val failingEveryDay =
                ReconcileCheck(
                    id = "check-fail",
                    tag = "Activity",
                    daysOfWeek = DayOfWeek.entries.toSet(),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            reconcileCheckDao.upsert(failingEveryDay)

            viewModel.state.first { state ->
                state.dayGroup?.date == testDate && state.failingReconcileChecks == listOf(failingEveryDay)
            }
            viewModel.showFailingReconcileChecksDialog()
            assertTrue(viewModel.state.first { it.showFailingReconcileChecksDialog }.showFailingReconcileChecksDialog)

            viewModel.onDateSelected(wednesday)

            val wednesdayState =
                viewModel.state.first { state ->
                    state.dayGroup?.date == wednesday && state.failingReconcileChecks == listOf(failingEveryDay)
                }
            assertFalse(wednesdayState.showFailingReconcileChecksDialog)
            collectJob.cancel()
        }

    @Test
    fun `showFailingReconcileChecksDialog clears when failing checks resolve and stays closed`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.tagsDao().insertIfPossible(Tag(id = "tag-2", order = 2, value = "Activity"))
            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 8, 0),
                    text = "Slept well",
                    tag = "Health",
                ),
            )
            val activityCheck =
                ReconcileCheck(
                    id = "check-activity",
                    tag = "Activity",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            reconcileCheckDao.upsert(activityCheck)

            viewModel.state.first { state ->
                state.failingReconcileChecks == listOf(activityCheck)
            }
            viewModel.showFailingReconcileChecksDialog()
            assertTrue(viewModel.state.first { it.showFailingReconcileChecksDialog }.showFailingReconcileChecksDialog)

            db.journalEntryDao().insert(
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Went running",
                    tag = "Activity",
                ),
            )
            val clearedState =
                viewModel.state.first { state ->
                    state.failingReconcileChecks.isEmpty() && !state.showFailingReconcileChecksDialog
                }
            assertFalse(clearedState.showFailingReconcileChecksDialog)

            val newCheck =
                ReconcileCheck(
                    id = "check-new",
                    tag = "Feeling",
                    daysOfWeek = setOf(DayOfWeek.TUESDAY),
                    matchType = ReconcileCheckMatchType.ANY_ENTRY,
                    enabled = true,
                )
            reconcileCheckDao.upsert(newCheck)

            val laterFailingState =
                viewModel.state.first { state ->
                    state.failingReconcileChecks == listOf(newCheck)
                }
            assertFalse(laterFailingState.showFailingReconcileChecksDialog)
            collectJob.cancel()
        }

    @Test
    fun `reordering reconciled entry sets reconciled false and date appears in not reconciled flow`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val entry1 =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "First",
                    tag = "Health",
                    reconciled = true,
                )
            val entry2 =
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "Second",
                    tag = "Health",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entry1, entry2))
            assertTrue(repository.getNotReconciledDatesFlow().first().isEmpty())

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.isNotEmpty() }
                }
            val tagGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }

            viewModel.moveUp(entry2, tagGroup)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first { it.isNotEmpty() }
            assertEquals(listOf(testDate), notReconciledDates)

            val updatedEntry2 = db.journalEntryDao().get("entry-2")!!
            assertFalse(updatedEntry2.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `moveDown on reconciled entry sets reconciled false`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val entry1 =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "1",
                    tag = "Health",
                    reconciled = true,
                )
            val entry2 =
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "2",
                    tag = "Health",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entry1, entry2))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.isNotEmpty() }
                }
            val tagGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }

            viewModel.moveDown(entry1, tagGroup)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first { it.isNotEmpty() }
            assertEquals(listOf(testDate), notReconciledDates)
            assertFalse(db.journalEntryDao().get("entry-1")!!.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `moveToTop on reconciled entry sets reconciled false`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val entry1 =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "1",
                    tag = "Health",
                    reconciled = true,
                )
            val entry2 =
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "2",
                    tag = "Health",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entry1, entry2))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.isNotEmpty() }
                }
            val tagGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }

            viewModel.moveToTop(entry2, tagGroup)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first { it.isNotEmpty() }
            assertEquals(listOf(testDate), notReconciledDates)
            assertFalse(db.journalEntryDao().get("entry-2")!!.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `moveToBottom on reconciled entry sets reconciled false`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val entry1 =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "1",
                    tag = "Health",
                    reconciled = true,
                )
            val entry2 =
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "2",
                    tag = "Health",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entry1, entry2))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.isNotEmpty() }
                }
            val tagGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }

            viewModel.moveToBottom(entry1, tagGroup)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first { it.isNotEmpty() }
            assertEquals(listOf(testDate), notReconciledDates)
            assertFalse(db.journalEntryDao().get("entry-1")!!.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `moving tag group of reconciled entries to next day unreconciles source and destination dates`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.tagsDao().insertIfPossible(Tag(id = "tag-2", order = 2, value = "Work"))
            val entry1 =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Health entry",
                    tag = "Health",
                    reconciled = true,
                )
            val entry2 =
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "Work entry",
                    tag = "Work",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entry1, entry2))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.isNotEmpty() }
                }
            val healthGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }

            viewModel.moveToNextDay(healthGroup)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first { it.size == 2 }.sorted()
            val nextDate = LocalDate(2025, 1, 8)
            assertEquals(listOf(testDate, nextDate), notReconciledDates)

            val movedEntry = db.journalEntryDao().get("entry-1")!!
            assertFalse(movedEntry.reconciled)
            val remainingEntry = db.journalEntryDao().get("entry-2")!!
            assertFalse(remainingEntry.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `delete tag group of reconciled entries marks remaining entries on date unreconciled`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.tagsDao().insertIfPossible(Tag(id = "tag-2", order = 2, value = "Work"))
            val entry1 =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Health entry",
                    tag = "Health",
                    reconciled = true,
                )
            val entry2 =
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "Work entry",
                    tag = "Work",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entry1, entry2))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.isNotEmpty() }
                }
            val healthGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }

            viewModel.delete(healthGroup)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first { it.isNotEmpty() }
            assertEquals(listOf(testDate), notReconciledDates)

            val remainingEntry = db.journalEntryDao().get("entry-2")!!
            assertFalse(remainingEntry.reconciled)
            collectJob.cancel()
        }

    @Test
    fun `resolveConflict with selected conflict marks resolved entry unreconciled`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val entry =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Local text",
                    tag = "Health",
                    reconciled = true,
                )
            db.journalEntryDao().insert(entry)
            val conflict =
                EntryConflict(
                    id = "conflict-1",
                    entryId = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Remote text",
                    tag = "Health",
                    senderName = "Phone",
                )
            db.entryConflictDao().insert(conflict)

            viewModel.resolveConflict(entry, conflict)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first { it.isNotEmpty() }
            assertEquals(listOf(testDate), notReconciledDates)

            val resolvedEntry = db.journalEntryDao().get("entry-1")!!
            assertFalse(resolvedEntry.reconciled)
            assertEquals("Remote text", resolvedEntry.text)
            collectJob.cancel()
        }

    @Test
    fun testTagsPopulatedInStateInBrowseMode() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val tagsDao = db.tagsDao()
            val tag1 = Tag(id = "1", value = "Work", order = 1, icon = "work")
            val tag2 = Tag(id = "2", value = "Personal", order = 2, icon = "person")
            tagsDao.clearAndInsert(listOf(tag1, tag2))

            val date = LocalDate(2025, 1, 15)
            val viewModel = createViewModel(mode = JournalEntryViewModel.Mode.Browse(initialDate = date))
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            val state = viewModel.state.first { it.tags.isNotEmpty() }
            assertEquals(2, state.tags.size)
            assertEquals("Work", state.tags[0].value)
            assertEquals("Personal", state.tags[1].value)
            assertEquals(date, state.dayGroup?.date)
            assertTrue(state.isBrowseMode)
            collectJob.cancel()
        }

    @Test
    fun testBrowseModeInitialLockedStateAndShowEmptyTagsFalse() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val tagsDao = db.tagsDao()
            val tag1 = Tag(id = "1", value = "Work", order = 1, icon = "work")
            tagsDao.clearAndInsert(listOf(tag1))

            val date = LocalDate(2025, 1, 15)
            val entry =
                JournalEntry(
                    id = "e1",
                    entryTime = LocalDateTime(2025, 1, 15, 10, 0),
                    text = "unreconciled entry",
                    tag = "Work",
                    reconciled = false,
                )
            db.journalEntryDao().insert(entry)

            val viewModel = createViewModel(mode = JournalEntryViewModel.Mode.Browse(initialDate = date))
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            val state = viewModel.state.first { it.dayGroup?.tagGroups?.isNotEmpty() == true }
            assertTrue(state.isBrowseMode)
            assertTrue(state.isLocked)
            assertFalse(state.showEmptyTags)
            collectJob.cancel()
        }

    @Test
    fun testQueueModeIsNotLocked() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val tagsDao = db.tagsDao()
            val tag1 = Tag(id = "1", value = "Work", order = 1, icon = "work")
            tagsDao.clearAndInsert(listOf(tag1))

            val date = LocalDate(2025, 1, 15)
            val entry =
                JournalEntry(
                    id = "e1",
                    entryTime = LocalDateTime(2025, 1, 15, 10, 0),
                    text = "unreconciled entry",
                    tag = "Work",
                    reconciled = false,
                )
            db.journalEntryDao().insert(entry)

            val viewModel = createViewModel(mode = JournalEntryViewModel.Mode.Queue(initialDate = date))
            val collectJob =
                backgroundScope.launch(
                    UnconfinedTestDispatcher(testScheduler),
                ) { viewModel.state.collect {} }

            val state = viewModel.state.first { it.dayGroup?.tagGroups?.isNotEmpty() == true }
            assertFalse(state.isBrowseMode)
            assertFalse(state.isLocked)
            collectJob.cancel()
        }

    @Test
    fun testHighlightIndexCalculatedCorrectlyInBrowseAndQueueModes() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val tagsDao = db.tagsDao()
            val tag1 = Tag(id = "1", value = "Work", order = 1, icon = "work")
            val tag2 = Tag(id = "2", value = "Personal", order = 2, icon = "person")
            val tag3 = Tag(id = "3", value = "Health", order = 3, icon = "health")
            tagsDao.clearAndInsert(listOf(tag1, tag2, tag3))

            val date = LocalDate(2025, 1, 15)
            val time = LocalDateTime(2025, 1, 15, 10, 0)
            val targetId = "target-entry-id"

            db.journalEntryDao().insert(
                listOf(
                    JournalEntry(id = "e1", entryTime = time, text = "work 1", tag = "Work"),
                    JournalEntry(id = targetId, entryTime = time, text = "health 1", tag = "Health"),
                ),
            )

            // In Browse mode, showEmptyTags is false, so Personal (empty) is filtered out. Work is 0, Health is 1.
            val viewModelBrowse =
                createViewModel(
                    mode = JournalEntryViewModel.Mode.Browse(initialDate = date, highlightEntryId = targetId),
                )
            val collectJobBrowse =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModelBrowse.state.collect {}
                }

            val stateBrowse = viewModelBrowse.state.first { it.highlight != null }
            assertEquals(1, stateBrowse.highlight?.index)
            assertEquals(targetId, stateBrowse.highlight?.entryId)
            collectJobBrowse.cancel()

            // In Queue mode with showEmptyTags = false, Work is 0, Health is 1.
            prefManager.setShowEmptyTags(false)
            val viewModelQueueHidden =
                createViewModel(
                    mode = JournalEntryViewModel.Mode.Queue(initialDate = date, highlightEntryId = targetId),
                )
            val collectJobQueueHidden =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModelQueueHidden.state.collect {}
                }
            val stateQueueHidden = viewModelQueueHidden.state.first { it.highlight != null }
            assertEquals(1, stateQueueHidden.highlight?.index)
            assertEquals(targetId, stateQueueHidden.highlight?.entryId)
            collectJobQueueHidden.cancel()

            // In Queue mode with showEmptyTags = true, Work is 0, Personal (empty) is 1, Health is 2.
            prefManager.setShowEmptyTags(true)
            val viewModelQueueShown =
                createViewModel(
                    mode = JournalEntryViewModel.Mode.Queue(initialDate = date, highlightEntryId = targetId),
                )
            val collectJobQueueShown =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModelQueueShown.state.collect {}
                }
            val stateQueueShown = viewModelQueueShown.state.first { it.highlight != null && it.showEmptyTags }
            assertEquals(2, stateQueueShown.highlight?.index)
            assertEquals(targetId, stateQueueShown.highlight?.entryId)
            collectJobQueueShown.cancel()
        }

    @Test
    fun testOnDateSelectedAndNextDayCappedAtToday() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
            val viewModel = createViewModel(mode = JournalEntryViewModel.Mode.Browse(initialDate = today))
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.state.collect {}
                }

            val initialState = viewModel.state.first { it.dayGroup?.date == today }
            assertEquals(today, initialState.dayGroup?.date)

            val futureDate = LocalDate.fromEpochDays(today.toEpochDays() + 5)
            viewModel.onDateSelected(futureDate)

            val cappedState = viewModel.state.first { it.dayGroup != null }
            assertEquals(today, cappedState.dayGroup?.date)

            viewModel.nextDay()
            val nextDayState = viewModel.state.first { it.dayGroup != null }
            assertEquals(today, nextDayState.dayGroup?.date)

            collectJob.cancel()
        }

    @Test
    fun testPreviousDayAndEmptyDayStateInBrowseMode() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val initialDate = LocalDate(2025, 1, 15)
            val prevDate = LocalDate(2025, 1, 14)
            val viewModel = createViewModel(mode = JournalEntryViewModel.Mode.Browse(initialDate = initialDate))
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.state.collect {}
                }

            val initialState = viewModel.state.first { it.dayGroup?.date == initialDate }
            assertEquals(initialDate, initialState.dayGroup?.date)

            viewModel.previousDay()

            val prevDayState = viewModel.state.first { it.dayGroup?.date == prevDate }
            assertEquals(prevDate, prevDayState.dayGroup?.date)
            assertEquals(prevDate, prevDayState.selectedDate)
            assertTrue(prevDayState.dayGroup!!.tagGroups.isEmpty())
            assertFalse(prevDayState.isLocked)

            collectJob.cancel()
        }

    @Test
    fun testOnReconcileIgnoredWhileLockedInBrowseMode() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val tagsDao = db.tagsDao()
            tagsDao.clearAndInsert(listOf(Tag(id = "1", value = "Work", order = 1, icon = "work")))

            val date = LocalDate(2025, 1, 15)
            val entry =
                JournalEntry(
                    id = "e1",
                    entryTime = LocalDateTime(2025, 1, 15, 10, 0),
                    text = "unreconciled entry",
                    tag = "Work",
                    reconciled = false,
                )
            db.journalEntryDao().insert(entry)

            val viewModel = createViewModel(mode = JournalEntryViewModel.Mode.Browse(initialDate = date))
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.state.collect {}
                }

            val lockedState = viewModel.state.first { it.dayGroup?.tagGroups?.isNotEmpty() == true }
            assertTrue(lockedState.isLocked)

            viewModel.onReconcile()
            assertFalse(db.journalEntryDao().get("e1")!!.reconciled)

            collectJob.cancel()
        }

    @Test
    fun testHighlightClearedOnDateChange() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val tagsDao = db.tagsDao()
            val tag1 = Tag(id = "1", value = "Work", order = 1, icon = "work")
            tagsDao.clearAndInsert(listOf(tag1))

            val date = LocalDate(2025, 1, 15)
            val otherDate = LocalDate(2025, 1, 14)
            val targetId = "target-entry-id"
            db.journalEntryDao().insert(
                JournalEntry(
                    id = targetId,
                    entryTime = LocalDateTime(2025, 1, 15, 10, 0),
                    text = "work entry",
                    tag = "Work",
                ),
            )

            val viewModel =
                createViewModel(
                    mode = JournalEntryViewModel.Mode.Browse(initialDate = date, highlightEntryId = targetId),
                )
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.state.collect {}
                }

            val stateWithHighlight = viewModel.state.first { it.highlight != null }
            assertEquals(targetId, stateWithHighlight.highlight?.entryId)

            viewModel.onDateSelected(otherDate)

            val stateOtherDate = viewModel.state.first { it.dayGroup?.date == otherDate }
            assertNull(stateOtherDate.highlight)

            collectJob.cancel()
        }

    @Test
    fun testUnlockConfirmationFlowAndZeroDbWrites() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val tagsDao = db.tagsDao()
            val tag1 = Tag(id = "1", value = "Work", order = 1, icon = "work")
            tagsDao.clearAndInsert(listOf(tag1))

            val date = LocalDate(2025, 1, 15)
            val entry =
                JournalEntry(
                    id = "e1",
                    entryTime = LocalDateTime(2025, 1, 15, 10, 0),
                    text = "reconciled entry",
                    tag = "Work",
                    reconciled = true,
                )
            db.journalEntryDao().insert(entry)

            val viewModel = createViewModel(mode = JournalEntryViewModel.Mode.Browse(initialDate = date))
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.state.collect {}
                }

            val initialState = viewModel.state.first { it.dayGroup?.tagGroups?.isNotEmpty() == true }
            assertTrue(initialState.isLocked)
            assertFalse(initialState.showUnlockConfirmDialog)

            // Request unlock -> opens confirm dialog
            viewModel.requestUnlock()
            val dialogState = viewModel.state.first { it.showUnlockConfirmDialog }
            assertTrue(dialogState.isLocked)

            // Cancel unlock -> closes dialog, stays locked
            viewModel.cancelUnlock()
            val cancelledState = viewModel.state.first { !it.showUnlockConfirmDialog }
            assertTrue(cancelledState.isLocked)

            // Request and confirm unlock -> unlocks editing with zero DB writes
            viewModel.requestUnlock()
            viewModel.confirmUnlock()
            val unlockedState = viewModel.state.first { !it.isLocked }
            assertFalse(unlockedState.showUnlockConfirmDialog)

            // Zero DB writes verification
            assertTrue(db.journalEntryDao().get("e1")!!.reconciled)

            collectJob.cancel()
        }

    @Test
    fun testLockResetOnDateSelected() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val tagsDao = db.tagsDao()
            val tag1 = Tag(id = "1", value = "Work", order = 1, icon = "work")
            tagsDao.clearAndInsert(listOf(tag1))

            val dateA = LocalDate(2025, 1, 15)
            val dateB = LocalDate(2025, 1, 14)
            val entry =
                JournalEntry(
                    id = "e1",
                    entryTime = LocalDateTime(2025, 1, 15, 10, 0),
                    text = "reconciled entry",
                    tag = "Work",
                    reconciled = true,
                )
            db.journalEntryDao().insert(entry)

            val viewModel = createViewModel(mode = JournalEntryViewModel.Mode.Browse(initialDate = dateA))
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.state.collect {}
                }

            viewModel.state.first { it.dayGroup?.date == dateA && it.isLocked }
            viewModel.requestUnlock()
            viewModel.confirmUnlock()
            viewModel.state.first { it.dayGroup?.date == dateA && !it.isLocked }

            // Switch date -> resets lock state
            viewModel.onDateSelected(dateB)
            viewModel.state.first { it.dayGroup?.date == dateB }

            // Return to dateA -> locked again
            viewModel.onDateSelected(dateA)
            val reLockedState = viewModel.state.first { it.dayGroup?.date == dateA && it.isLocked }
            assertTrue(reLockedState.isLocked)

            collectJob.cancel()
        }

    @Test
    fun testFullEditAndReconcileInBrowseMode() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val tagsDao = db.tagsDao()
            val tag1 = Tag(id = "1", value = "Work", order = 1, icon = "work")
            val tag2 = Tag(id = "2", value = "Personal", order = 2, icon = "person")
            tagsDao.clearAndInsert(listOf(tag1, tag2))

            val date = LocalDate(2025, 1, 15)
            val entry =
                JournalEntry(
                    id = "e1",
                    entryTime = LocalDateTime(2025, 1, 15, 10, 0),
                    text = "reconciled entry",
                    tag = "Work",
                    reconciled = true,
                )
            db.journalEntryDao().insert(entry)

            val viewModel = createViewModel(mode = JournalEntryViewModel.Mode.Browse(initialDate = date))
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                    viewModel.state.collect {}
                }

            viewModel.state.first { it.dayGroup?.date == date && it.isLocked }
            viewModel.requestUnlock()
            viewModel.confirmUnlock()
            viewModel.state.first { !it.isLocked }

            // Edit entry -> Ticket 02 lazy unreconcile
            repository.update(entry.copy(tag = "Personal", reconciled = false))
            val unreconciledEntry =
                viewModel.state.first {
                    db.journalEntryDao().get("e1")?.reconciled == false
                }
            assertNotNull(unreconciledEntry)

            // Reconcile -> exports & updates DB to reconciled = true & re-locks in place
            viewModel.onReconcile()
            viewModel.state.first {
                db.journalEntryDao().get("e1")?.reconciled == true
            }

            val finalState = viewModel.state.first { it.dayGroup?.date == date && it.isLocked }
            assertTrue(finalState.isLocked)
            assertEquals(date, finalState.dayGroup?.date)

            collectJob.cancel()
        }

    @Test
    fun `boundary reorder no-ops perform zero DB writes and keep entries reconciled`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val entry1 =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "First",
                    tag = "Health",
                    reconciled = true,
                )
            val entry2 =
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "Second",
                    tag = "Health",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entry1, entry2))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.isNotEmpty() }
                }
            val tagGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }

            // Move first entry up / to top -> no-op
            viewModel.moveUp(entry1, tagGroup)
            viewModel.moveToTop(entry1, tagGroup)

            // Move last entry down / to bottom -> no-op
            viewModel.moveDown(entry2, tagGroup)
            viewModel.moveToBottom(entry2, tagGroup)

            assertTrue(repository.getNotReconciledDatesFlow().first().isEmpty())
            assertTrue(db.journalEntryDao().get("entry-1")!!.reconciled)
            assertTrue(db.journalEntryDao().get("entry-2")!!.reconciled)
            assertEquals(LocalDateTime(2025, 1, 7, 9, 0), db.journalEntryDao().get("entry-1")!!.entryTime)
            assertEquals(LocalDateTime(2025, 1, 7, 10, 0), db.journalEntryDao().get("entry-2")!!.entryTime)

            collectJob.cancel()
        }

    @Test
    fun `reordering untagged entries persists new order and marks changed entry unreconciled`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            val entry1 =
                JournalEntry(
                    id = "entry-1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "Untagged 1",
                    tag = Tag.NO_TAG.value,
                    reconciled = true,
                )
            val entry2 =
                JournalEntry(
                    id = "entry-2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "Untagged 2",
                    tag = Tag.NO_TAG.value,
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entry1, entry2))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.untaggedCount == 2
                }
            val untaggedGroup = state.dayGroup!!.tagGroups.first { it.tag == Tag.NO_TAG.value }

            viewModel.moveUp(entry2, untaggedGroup)

            val notReconciledDates = repository.getNotReconciledDatesFlow().first { it.isNotEmpty() }
            assertEquals(listOf(testDate), notReconciledDates)

            val updatedEntry2 = db.journalEntryDao().get("entry-2")!!
            assertFalse(updatedEntry2.reconciled)
            assertTrue(updatedEntry2.entryTime < entry1.entryTime)

            collectJob.cancel()
        }

    @Test
    fun `reordering identical timestamps produces strictly increasing timestamps`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val sameTime = LocalDateTime(2025, 1, 7, 10, 0, 0, 0)
            val entryA =
                JournalEntry(
                    id = "entry-a",
                    entryTime = sameTime,
                    text = "A",
                    tag = "Health",
                    reconciled = true,
                )
            val entryB =
                JournalEntry(
                    id = "entry-b",
                    entryTime = sameTime,
                    text = "B",
                    tag = "Health",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entryA, entryB))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.size == 2 }
                }
            val tagGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }
            val firstEntry = tagGroup.entries[0]
            val secondEntry = tagGroup.entries[1]

            viewModel.moveUp(secondEntry, tagGroup)

            val loadedFirst = db.journalEntryDao().get(firstEntry.id)!!
            val loadedSecond = db.journalEntryDao().get(secondEntry.id)!!

            assertTrue(loadedSecond.entryTime < loadedFirst.entryTime)

            collectJob.cancel()
        }

    @Test
    fun `reordering with 1ms gap pushes colliding neighbors and keeps non colliding untouched`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val timeA = LocalDateTime(2025, 1, 7, 10, 0, 0, 0)
            val timeB = LocalDateTime(2025, 1, 7, 10, 0, 0, 1_000_000)
            val timeC = LocalDateTime(2025, 1, 7, 10, 0, 5, 0)

            val entryA = JournalEntry(id = "A", entryTime = timeA, text = "A", tag = "Health", reconciled = true)
            val entryB = JournalEntry(id = "B", entryTime = timeB, text = "B", tag = "Health", reconciled = true)
            val entryC = JournalEntry(id = "C", entryTime = timeC, text = "C", tag = "Health", reconciled = true)
            db.journalEntryDao().insert(listOf(entryA, entryB, entryC))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.size == 3 }
                }
            val tagGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }

            viewModel.moveUp(entryC, tagGroup)

            val loadedA = db.journalEntryDao().get("A")!!
            val loadedB = db.journalEntryDao().get("B")!!
            val loadedC = db.journalEntryDao().get("C")!!

            assertTrue(loadedA.reconciled)
            assertEquals(timeA, loadedA.entryTime)

            assertFalse(loadedC.reconciled)
            assertFalse(loadedB.reconciled)

            assertTrue(loadedA.entryTime < loadedC.entryTime)
            assertTrue(loadedC.entryTime < loadedB.entryTime)

            collectJob.cancel()
        }

    @Test
    fun `reordering at day start boundary clamps within day`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val midnight = LocalDateTime(2025, 1, 7, 0, 0, 0, 0)
            val entry1 = JournalEntry(id = "e1", entryTime = midnight, text = "1", tag = "Health", reconciled = true)
            val entry2 = JournalEntry(id = "e2", entryTime = midnight, text = "2", tag = "Health", reconciled = true)
            db.journalEntryDao().insert(listOf(entry1, entry2))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.size == 2 }
                }
            val tagGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }
            val firstEntry = tagGroup.entries[0]
            val secondEntry = tagGroup.entries[1]

            viewModel.moveUp(secondEntry, tagGroup)
            testScheduler.advanceUntilIdle()

            val loadedFirst = db.journalEntryDao().get(firstEntry.id)!!
            val loadedSecond = db.journalEntryDao().get(secondEntry.id)!!

            assertEquals(testDate, loadedFirst.entryTime.date)
            assertEquals(testDate, loadedSecond.entryTime.date)
            assertTrue(loadedSecond.entryTime < loadedFirst.entryTime)

            collectJob.cancel()
        }

    @Test
    fun `reordering at day end boundary clamps within day`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }

            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            val endOfDay = LocalDateTime(2025, 1, 7, 23, 59, 59, 999_000_000)
            val entry1 = JournalEntry(id = "e1", entryTime = endOfDay, text = "1", tag = "Health", reconciled = true)
            val entry2 = JournalEntry(id = "e2", entryTime = endOfDay, text = "2", tag = "Health", reconciled = true)
            db.journalEntryDao().insert(listOf(entry1, entry2))

            val state =
                viewModel.state.first { s ->
                    s.dayGroup?.date == testDate && s.dayGroup.tagGroups.any { it.entries.size == 2 }
                }
            val tagGroup = state.dayGroup!!.tagGroups.first { it.tag == "Health" }
            val firstEntry = tagGroup.entries[0]
            val secondEntry = tagGroup.entries[1]

            viewModel.moveDown(firstEntry, tagGroup)
            testScheduler.advanceUntilIdle()

            val loadedFirst = db.journalEntryDao().get(firstEntry.id)!!
            val loadedSecond = db.journalEntryDao().get(secondEntry.id)!!

            assertEquals(testDate, loadedFirst.entryTime.date)
            assertEquals(testDate, loadedSecond.entryTime.date)
            assertTrue(loadedSecond.entryTime < loadedFirst.entryTime)

            collectJob.cancel()
        }

    @Test
    fun `reorder mode lifecycle and auto-exit rules`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.tagsDao().insertIfPossible(Tag(id = "tag-2", order = 2, value = "Work"))
            db.tagsDao().insertIfPossible(Tag(id = "tag-3", order = 3, value = "Solo"))

            val entryH1 =
                JournalEntry(
                    id = "h1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "h1",
                    tag = "Health",
                    reconciled = true,
                )
            val entryH2 =
                JournalEntry(
                    id = "h2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "h2",
                    tag = "Health",
                    reconciled = true,
                )
            val entryW1 =
                JournalEntry(
                    id = "w1",
                    entryTime = LocalDateTime(2025, 1, 7, 11, 0),
                    text = "w1",
                    tag = "Work",
                    reconciled = true,
                )
            val entryW2 =
                JournalEntry(
                    id = "w2",
                    entryTime = LocalDateTime(2025, 1, 7, 12, 0),
                    text = "w2",
                    tag = "Work",
                    reconciled = true,
                )
            val entrySolo =
                JournalEntry(
                    id = "s1",
                    entryTime = LocalDateTime(2025, 1, 7, 13, 0),
                    text = "s1",
                    tag = "Solo",
                    reconciled = true,
                )
            val entryU1 =
                JournalEntry(
                    id = "u1",
                    entryTime = LocalDateTime(2025, 1, 7, 14, 0),
                    text = "u1",
                    tag = Tag.NO_TAG.value,
                    reconciled = true,
                )
            val entryU2 =
                JournalEntry(
                    id = "u2",
                    entryTime = LocalDateTime(2025, 1, 7, 15, 0),
                    text = "u2",
                    tag = Tag.NO_TAG.value,
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entryH1, entryH2, entryW1, entryW2, entrySolo, entryU1, entryU2))

            // Test 1: Browse mode rejects reorder while locked and auto-exits when re-locked on reconcile
            val browseViewModel = createViewModel(mode = JournalEntryViewModel.Mode.Browse(testDate))
            val collectBrowse =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { browseViewModel.state.collect {} }
            browseViewModel.state.first { it.isLocked }
            browseViewModel.enterReorderMode("Health")
            assertNull(browseViewModel.state.value.reorderingTag)

            browseViewModel.confirmUnlock()
            browseViewModel.state.first { !it.isLocked }
            browseViewModel.enterReorderMode("Health")
            assertEquals("Health", browseViewModel.state.first { it.reorderingTag == "Health" }.reorderingTag)
            // Tag entries to satisfy reconcile blocker check, then reconcile to re-lock Browse mode
            repository.update(entryU1.copy(tag = "Health"))
            repository.update(entryU2.copy(tag = "Health"))
            browseViewModel.state.first { it.dayGroup?.untaggedCount == 0 }
            browseViewModel.onReconcile()
            val relockedState = browseViewModel.state.first { it.isLocked }
            assertNull(relockedState.reorderingTag)
            collectBrowse.cancel()

            // Restore untagged entries for Queue mode checks
            repository.update(entryU1.copy(tag = Tag.NO_TAG.value, reconciled = true))
            repository.update(entryU2.copy(tag = Tag.NO_TAG.value, reconciled = true))

            // Test 2: Queue mode enterReorderMode, Untagged, switching tags, and exitReorderMode with zero DB writes
            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
            viewModel.state.first {
                it.dayGroup?.date == testDate && it.dayGroup.tagGroups.size >= 4 && it.dayGroup.untaggedCount == 2
            }

            // Rejected if tag group does not exist or has < 2 entries
            viewModel.enterReorderMode("NonExistentTag")
            assertNull(viewModel.state.value.reorderingTag)
            viewModel.enterReorderMode("Solo")
            assertNull(viewModel.state.value.reorderingTag)

            // Enter reorder mode for Untagged
            viewModel.enterReorderMode(Tag.NO_TAG.value)
            assertEquals(
                Tag.NO_TAG.value,
                viewModel.state.first { it.reorderingTag == Tag.NO_TAG.value }.reorderingTag,
            )

            // Enter reorder mode for Health (replaces Untagged)
            viewModel.enterReorderMode("Health")
            assertEquals("Health", viewModel.state.first { it.reorderingTag == "Health" }.reorderingTag)

            // exitReorderMode clears reorderingTag with zero DB writes
            viewModel.exitReorderMode()
            assertNull(viewModel.state.first { it.reorderingTag == null }.reorderingTag)
            testScheduler.advanceUntilIdle()
            assertTrue(repository.getNotReconciledDatesFlow().first().isEmpty())
            assertTrue(db.journalEntryDao().get("h1")!!.reconciled)
            assertTrue(db.journalEntryDao().get("h2")!!.reconciled)

            // Switch active reorder tag from Health to Work
            viewModel.enterReorderMode("Health")
            assertEquals("Health", viewModel.state.first { it.reorderingTag == "Health" }.reorderingTag)
            viewModel.enterReorderMode("Work")
            assertEquals("Work", viewModel.state.first { it.reorderingTag == "Work" }.reorderingTag)

            // Reordering while reorderingTag is active keeps reorderingTag set
            val workGroup =
                viewModel.state.value.dayGroup!!
                    .tagGroups
                    .first { it.tag == "Work" }
            viewModel.moveUp(entryW2, workGroup)
            assertEquals("Work", viewModel.state.value.reorderingTag)

            // Test 3: Auto-exit on date change
            viewModel.enterReorderMode("Health")
            assertEquals("Health", viewModel.state.first { it.reorderingTag == "Health" }.reorderingTag)
            viewModel.onDateSelected(LocalDate(2025, 1, 6))
            assertNull(viewModel.state.first { it.dayGroup?.date == LocalDate(2025, 1, 6) }.reorderingTag)

            // Return to testDate
            viewModel.onDateSelected(testDate)
            viewModel.state.first { it.dayGroup?.date == testDate }

            // Test 4: Auto-exit on reconcile
            repository.update(entryU1.copy(tag = "Health"))
            repository.update(entryU2.copy(tag = "Health"))
            viewModel.state.first { it.dayGroup?.untaggedCount == 0 }
            viewModel.enterReorderMode("Health")
            assertEquals("Health", viewModel.state.first { it.reorderingTag == "Health" }.reorderingTag)
            viewModel.onReconcile()
            viewModel.state.first { it.reorderingTag == null && db.journalEntryDao().get("w2")!!.reconciled }
            assertNull(viewModel.state.value.reorderingTag)

            // Test 5: Auto-exit when tag group entries drop below 2
            viewModel.enterReorderMode("Work")
            assertEquals("Work", viewModel.state.first { it.reorderingTag == "Work" }.reorderingTag)
            repository.delete(entryW1)
            assertNull(
                viewModel.state
                    .first {
                        it.dayGroup
                            ?.tagGroups
                            ?.firstOrNull { g -> g.tag == "Work" }
                            ?.entries
                            ?.size == 1
                    }.reorderingTag,
            )

            collectJob.cancel()
        }

    @Test
    fun `reordering is blocked when tag group has unresolved conflict and resumes once cleared`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            db.tagsDao().insertIfPossible(Tag(id = "tag-1", order = 1, value = "Health"))
            db.tagsDao().insertIfPossible(Tag(id = "tag-2", order = 2, value = "Work"))

            val entryH1 =
                JournalEntry(
                    id = "h1",
                    entryTime = LocalDateTime(2025, 1, 7, 9, 0),
                    text = "h1",
                    tag = "Health",
                    reconciled = true,
                )
            val entryH2 =
                JournalEntry(
                    id = "h2",
                    entryTime = LocalDateTime(2025, 1, 7, 10, 0),
                    text = "h2",
                    tag = "Health",
                    reconciled = true,
                )
            val entryW1 =
                JournalEntry(
                    id = "w1",
                    entryTime = LocalDateTime(2025, 1, 7, 11, 0),
                    text = "w1",
                    tag = "Work",
                    reconciled = true,
                )
            val entryW2 =
                JournalEntry(
                    id = "w2",
                    entryTime = LocalDateTime(2025, 1, 7, 12, 0),
                    text = "w2",
                    tag = "Work",
                    reconciled = true,
                )
            db.journalEntryDao().insert(listOf(entryH1, entryH2, entryW1, entryW2))

            val conflict =
                EntryConflict(
                    id = "conflict-h1",
                    entryId = "h1",
                    entryTime = entryH1.entryTime,
                    text = "h1 remote",
                    tag = "Health",
                    senderName = "Phone",
                )
            db.entryConflictDao().insert(conflict)

            val viewModel = createViewModel()
            val collectJob =
                backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
            val loadedState =
                viewModel.state.first {
                    it.dayGroup?.date == testDate && it.entryConflicts.isNotEmpty()
                }
            val healthGroup = loadedState.dayGroup!!.tagGroups.first { it.tag == "Health" }

            // Cannot enter reorder mode for tag group with conflict
            viewModel.enterReorderMode("Health")
            assertNull(viewModel.state.value.reorderingTag)

            // Direct move calls are no-ops with zero DB writes
            viewModel.moveUp(entryH2, healthGroup)
            viewModel.moveDown(entryH1, healthGroup)
            viewModel.moveToTop(entryH2, healthGroup)
            viewModel.moveToBottom(entryH1, healthGroup)
            testScheduler.advanceUntilIdle()
            assertTrue(repository.getNotReconciledDatesFlow().first().isEmpty())
            assertEquals(entryH1.entryTime, db.journalEntryDao().get("h1")!!.entryTime)
            assertEquals(entryH2.entryTime, db.journalEntryDao().get("h2")!!.entryTime)

            // Unconflicted tag group can still enter reorder mode
            viewModel.enterReorderMode("Work")
            assertEquals("Work", viewModel.state.first { it.reorderingTag == "Work" }.reorderingTag)

            // Auto-exits reorder mode if a conflict arrives for the active tag group
            val workConflict =
                EntryConflict(
                    id = "conflict-w1",
                    entryId = "w1",
                    entryTime = entryW1.entryTime,
                    text = "w1 remote",
                    tag = "Work",
                    senderName = "Phone",
                )
            db.entryConflictDao().insert(workConflict)
            assertNull(
                viewModel.state
                    .first { it.entryConflicts.any { c -> c.entryId == "w1" } }
                    .reorderingTag,
            )

            // Clearing the conflict allows entering reorder mode again
            viewModel.resolveConflict(entryH1, null)
            viewModel.state.first { s -> s.entryConflicts.none { it.entryId == "h1" } }
            viewModel.enterReorderMode("Health")
            assertEquals("Health", viewModel.state.first { it.reorderingTag == "Health" }.reorderingTag)

            collectJob.cancel()
        }

    private fun TestScope.createViewModel(
        mode: JournalEntryViewModel.Mode = JournalEntryViewModel.Mode.Queue(testDate),
    ): JournalEntryViewModel {
        val webSocketHelper =
            WebSocketHelper(
                httpClient = httpClient,
                json = testJson,
                encryptionHelper = encryptionHelper,
            )
        val dataReceiveHelper =
            object : DataReceiveHelper {
                override val payloadFlow = MutableSharedFlow<Payload>()

                override fun setEntityHandler(handler: suspend (Entity) -> Unit) = Unit
            }
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val verifyEntriesHelper =
            VerifyEntriesHelper(
                coroutineScope = backgroundScope,
                ioDispatcher = dispatcher,
                dataSendHelper = dataSendHelper,
                dataReceiveHelper = dataReceiveHelper,
                repository = repository,
                clock = clock,
            )
        val lifecycleCoordinator =
            AppLifecycleCoordinator(
                coroutineScope = backgroundScope,
                ioDispatcher = dispatcher,
                webSocketHelper = webSocketHelper,
                verifyEntriesHelper = verifyEntriesHelper,
                dataReceiveHelper = dataReceiveHelper,
                dataSendHelper = dataSendHelper,
                repository = repository,
                referenceNoteRepository = ReferenceNoteRepository(db.referenceNoteDao(), clock, dataSendHelper, prefManager, null),
                tagsDao = db.tagsDao(),
                templatesDao = db.templateDao(),
                reconcileCheckDao = reconcileCheckDao,
                prefManager = prefManager,
            )
        return JournalEntryViewModel(
            mode = mode,
            repository = repository,
            exportRepository = null,
            tagsDao = db.tagsDao(),
            reconcileCheckDao = reconcileCheckDao,
            prefManager = prefManager,
            webSocketHelper = webSocketHelper,
            voiceNoteDao = db.voiceNoteDao(),
            lifecycleCoordinator = lifecycleCoordinator,
        )
    }
}
