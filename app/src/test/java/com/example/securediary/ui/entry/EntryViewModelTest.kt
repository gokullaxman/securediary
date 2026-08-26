package com.example.securediary.ui.entry

import com.example.securediary.data.local.entity.EntryEntity
import com.example.securediary.data.local.entity.Mood
import com.example.securediary.data.repository.EntryRepository
import com.example.securediary.data.security.ClipboardHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class EntryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var entryRepository: EntryRepository
    private lateinit var clipboardHelper: ClipboardHelper
    private lateinit var viewModel: EntryViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        entryRepository = mockk(relaxed = true)
        clipboardHelper = mockk(relaxed = true)
        viewModel = EntryViewModel(entryRepository, clipboardHelper)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadEntry_whenEntryExists_populatesState() = runTest {
        val testDate = LocalDate.of(2026, 8, 25)
        val existing = EntryEntity(
            id = 10L,
            date = testDate,
            title = "Existing Title",
            content = "Existing Content",
            mood = Mood.GRATEFUL
        )
        coEvery { entryRepository.getEntryByDateDirect(testDate) } returns existing

        viewModel.loadEntry(testDate)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Existing Title", state.title)
        assertEquals("Existing Content", state.content)
        assertEquals(Mood.GRATEFUL, state.mood)
        assertEquals(10L, state.entryId)
        assertTrue(state.saveStatus is SaveStatus.Saved)
    }

    @Test
    fun loadEntry_whenNoEntryExists_resetsState() = runTest {
        val testDate = LocalDate.of(2026, 8, 25)
        coEvery { entryRepository.getEntryByDateDirect(testDate) } returns null

        viewModel.loadEntry(testDate)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.title)
        assertEquals("", state.content)
        assertNull(state.mood)
        assertEquals(0L, state.entryId)
        assertEquals(SaveStatus.Idle, state.saveStatus)
    }

    @Test
    fun typing_triggersDebouncedAutoSave_andPersistsEntry() = runTest {
        val testDate = LocalDate.of(2026, 8, 25)
        coEvery { entryRepository.getEntryByDateDirect(testDate) } returns null
        coEvery { entryRepository.saveEntry(any()) } returns 5L

        viewModel.loadEntry(testDate)
        advanceUntilIdle()

        viewModel.onTitleChanged("My Day")
        viewModel.onContentChanged("Writing diary entry...")

        assertEquals(SaveStatus.Saving, viewModel.uiState.value.saveStatus)

        // Advance past 1.2s debounce
        advanceTimeBy(1300)
        advanceUntilIdle()

        coVerify(exactly = 1) { entryRepository.saveEntry(any()) }
        assertTrue(viewModel.uiState.value.saveStatus is SaveStatus.Saved)
        assertEquals(5L, viewModel.uiState.value.entryId)
    }

    @Test
    fun emptyEntry_doesNotPersistPhantomRecord() = runTest {
        val testDate = LocalDate.of(2026, 8, 25)
        coEvery { entryRepository.getEntryByDateDirect(testDate) } returns null

        viewModel.loadEntry(testDate)
        advanceUntilIdle()

        // User enters whitespace then clears it
        viewModel.onContentChanged("   ")
        advanceTimeBy(1300)
        advanceUntilIdle()

        coVerify(exactly = 0) { entryRepository.saveEntry(any()) }
    }

    @Test
    fun onDeleteConfirmed_deletesEntryAndMarksStateDeleted() = runTest {
        val testDate = LocalDate.of(2026, 8, 25)
        val existing = EntryEntity(id = 10L, date = testDate, content = "To Delete")
        coEvery { entryRepository.getEntryByDateDirect(testDate) } returns existing

        viewModel.loadEntry(testDate)
        advanceUntilIdle()

        viewModel.onDeleteConfirmed()
        advanceUntilIdle()

        coVerify { entryRepository.deleteEntryByDate(testDate) }
        assertTrue(viewModel.uiState.value.isDeleted)
        assertFalse(viewModel.uiState.value.showDeleteDialog)
    }
}
