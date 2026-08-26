package com.example.securediary.ui.calendar

import com.example.securediary.data.local.entity.EntryEntity
import com.example.securediary.data.local.entity.Mood
import com.example.securediary.data.repository.EntryRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var entryRepository: EntryRepository
    private lateinit var viewModel: CalendarViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        entryRepository = mockk(relaxed = true)
        val now = LocalDate.now()
        val entry = EntryEntity(
            id = 1L,
            date = now,
            title = "Test Entry",
            content = "Great day",
            mood = Mood.HAPPY
        )
        every { entryRepository.getEntriesForMonth(any(), any()) } returns flowOf(listOf(entry))
        viewModel = CalendarViewModel(entryRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_loadsEntriesForCurrentMonth() = runTest {
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(YearMonth.now(), state.visibleYearMonth)
        assertEquals(1, state.entriesMap.size)
        assertNotNull(state.entriesMap[LocalDate.now()])
    }

    @Test
    fun onNextMonth_and_onPreviousMonth_updatesVisibleYearMonth() = runTest {
        val currentMonth = YearMonth.now()

        viewModel.onNextMonth()
        advanceUntilIdle()
        assertEquals(currentMonth.plusMonths(1), viewModel.uiState.value.visibleYearMonth)

        viewModel.onPreviousMonth()
        advanceUntilIdle()
        assertEquals(currentMonth, viewModel.uiState.value.visibleYearMonth)
    }

    @Test
    fun onDateSelected_updatesSelectedDateAndEntry() = runTest {
        val today = LocalDate.now()
        val otherDate = today.minusDays(5)

        viewModel.onDateSelected(otherDate)
        advanceUntilIdle()
        assertEquals(otherDate, viewModel.uiState.value.selectedDate)
    }
}
