package com.ramitsuri.notificationjournal.core.ui.journalentryday

import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.ui.nav.Route
import com.ramitsuri.notificationjournal.core.utils.BaseTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ViewJournalEntryDayViewModelTest : BaseTest() {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testTagsPopulatedInState() =
        runTest {
            val tagsDao = db.tagsDao()
            val tag1 = Tag(id = "1", value = "Work", order = 1, icon = "work")
            val tag2 = Tag(id = "2", value = "Personal", order = 2, icon = "person")
            tagsDao.clearAndInsert(listOf(tag1, tag2))

            val date = LocalDate(2025, 1, 15)
            val viewModel =
                ViewJournalEntryDayViewModel(
                    arg = Route.ViewJournalEntryDay(date = date),
                    repository = repository,
                    tagsDao = tagsDao,
                )

            val state = viewModel.state.first { it.tags.isNotEmpty() }
            assertEquals(2, state.tags.size)
            assertEquals("Work", state.tags[0].value)
            assertEquals("Personal", state.tags[1].value)
            assertEquals(date, state.selectedDate)
        }
}
