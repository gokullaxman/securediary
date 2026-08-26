package com.example.securediary.data.repository

import com.example.securediary.data.local.dao.EntryDao
import com.example.securediary.data.local.entity.EntryEntity
import com.example.securediary.data.local.entity.Mood
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class EntryRepositoryTest {

    private lateinit var entryDao: EntryDao
    private lateinit var repository: EntryRepositoryImpl

    @Before
    fun setUp() {
        entryDao = mockk(relaxed = true)
        repository = EntryRepositoryImpl(entryDao)
    }

    @Test
    fun getEntryByDate_queriesDaoWithIsoFormattedDate() = runTest {
        val testDate = LocalDate.of(2026, 8, 25)
        val expectedEntity = EntryEntity(
            id = 1L,
            date = testDate,
            title = "Test Title",
            content = "Test Content",
            mood = Mood.HAPPY
        )

        every { entryDao.getEntryByDate("2026-08-25") } returns flowOf(expectedEntity)

        val result = repository.getEntryByDate(testDate).first()
        assertEquals(expectedEntity, result)
    }

    @Test
    fun saveEntry_whenNoExistingEntry_preservesDateAndGeneratesTimestamps() = runTest {
        val testDate = LocalDate.of(2026, 8, 25)
        val newEntry = EntryEntity(
            id = 0L,
            date = testDate,
            title = "New Diary",
            content = "Awesome day",
            mood = Mood.EXCITED
        )

        coEvery { entryDao.getEntryByDateDirect("2026-08-25") } returns null
        coEvery { entryDao.upsertEntry(any()) } returns 1L

        val resultId = repository.saveEntry(newEntry)

        assertEquals(1L, resultId)
        val slot = slot<EntryEntity>()
        coVerify { entryDao.upsertEntry(capture(slot)) }
        assertEquals("New Diary", slot.captured.title)
        assertEquals("Awesome day", slot.captured.content)
        assertEquals(Mood.EXCITED, slot.captured.mood)
        assertNotNull(slot.captured.createdAt)
        assertNotNull(slot.captured.updatedAt)
    }

    @Test
    fun saveEntry_whenExistingEntryFound_reusesExistingIdToPreventDuplicateKeys() = runTest {
        val testDate = LocalDate.of(2026, 8, 25)
        val existingEntry = EntryEntity(
            id = 42L,
            date = testDate,
            title = "Old Title",
            content = "Old Content",
            createdAt = 1000L,
            updatedAt = 1000L
        )

        val updatedEntry = EntryEntity(
            id = 0L, // user edits from UI without knowing id
            date = testDate,
            title = "Updated Title",
            content = "Updated Content",
            mood = Mood.GRATEFUL
        )

        coEvery { entryDao.getEntryByDateDirect("2026-08-25") } returns existingEntry
        coEvery { entryDao.upsertEntry(any()) } returns 42L

        repository.saveEntry(updatedEntry)

        val slot = slot<EntryEntity>()
        coVerify { entryDao.upsertEntry(capture(slot)) }
        assertEquals(42L, slot.captured.id)
        assertEquals(1000L, slot.captured.createdAt)
        assertEquals("Updated Title", slot.captured.title)
    }

    @Test
    fun getEntriesForMonth_computesStartAndEndOfMonthCorrectly() = runTest {
        val expectedList = listOf(
            EntryEntity(id = 1L, date = LocalDate.of(2026, 8, 1), content = "Start of month"),
            EntryEntity(id = 2L, date = LocalDate.of(2026, 8, 31), content = "End of month")
        )

        every { entryDao.getEntriesInRange("2026-08-01", "2026-08-31") } returns flowOf(expectedList)

        val result = repository.getEntriesForMonth(2026, 8).first()
        assertEquals(2, result.size)
        assertEquals("2026-08-01", result[0].date.toString())
        assertEquals("2026-08-31", result[1].date.toString())
    }

    @Test
    fun searchEntries_delegatesToDaoWithSanitizedQuery() = runTest {
        val searchResults = listOf(
            EntryEntity(id = 1L, date = LocalDate.of(2026, 8, 20), title = "Secret note", content = "Hidden message")
        )

        every { entryDao.searchEntries("secret") } returns flowOf(searchResults)

        val result = repository.searchEntries("  secret  ").first()
        assertEquals(1, result.size)
        assertEquals("Secret note", result[0].title)
    }

    @Test
    fun deleteEntry_callsDaoDelete() = runTest {
        val entry = EntryEntity(id = 5L, date = LocalDate.of(2026, 8, 25), content = "To be deleted")
        repository.deleteEntry(entry)
        coVerify { entryDao.deleteEntry(entry) }
    }
}
