package com.example.securediary.ui.search

import com.example.securediary.data.local.entity.EntryEntity
import com.example.securediary.data.local.entity.Mood
import com.example.securediary.data.repository.EntryRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var entryRepository: EntryRepository
    private lateinit var viewModel: SearchViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        entryRepository = mockk(relaxed = true)
        viewModel = SearchViewModel(entryRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onQueryChanged_debouncesAndExecutesSearch() = runTest {
        val entry = EntryEntity(
            id = 1L,
            date = LocalDate.of(2026, 8, 25),
            title = "Special Meeting",
            content = "This was an amazing secret meeting with friends.",
            mood = Mood.EXCITED
        )
        every { entryRepository.searchEntries("secret") } returns flowOf(listOf(entry))

        viewModel.onQueryChanged("secret")
        advanceTimeBy(300)
        advanceUntilIdle()

        val resultState = viewModel.uiState.value
        assertTrue(resultState.hasSearched)
        assertEquals(1, resultState.results.size)
        assertEquals("Special Meeting", resultState.results[0].title)
        assertTrue(resultState.results[0].excerpt.contains("secret"))
    }

    @Test
    fun onClearQuery_resetsResults() = runTest {
        val entry = EntryEntity(
            id = 1L,
            date = LocalDate.of(2026, 8, 25),
            title = "Special Meeting",
            content = "This was an amazing secret meeting with friends.",
            mood = Mood.EXCITED
        )
        every { entryRepository.searchEntries("secret") } returns flowOf(listOf(entry))

        viewModel.onQueryChanged("secret")
        advanceTimeBy(300)
        advanceUntilIdle()

        viewModel.onClearQuery()
        advanceTimeBy(300)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.query)
        assertFalse(state.hasSearched)
        assertTrue(state.results.isEmpty())
    }
}
