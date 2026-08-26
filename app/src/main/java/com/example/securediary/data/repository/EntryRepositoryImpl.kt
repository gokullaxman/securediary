package com.example.securediary.data.repository

import com.example.securediary.data.local.dao.EntryDao
import com.example.securediary.data.local.entity.EntryEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EntryRepositoryImpl @Inject constructor(
    private val entryDao: EntryDao
) : EntryRepository {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    override fun getEntryByDate(date: LocalDate): Flow<EntryEntity?> {
        val dateString = date.format(dateFormatter)
        return entryDao.getEntryByDate(dateString)
    }

    override suspend fun getEntryByDateDirect(date: LocalDate): EntryEntity? {
        val dateString = date.format(dateFormatter)
        return entryDao.getEntryByDateDirect(dateString)
    }

    override fun getEntryById(id: Long): Flow<EntryEntity?> {
        return entryDao.getEntryById(id)
    }

    override suspend fun getEntryByIdDirect(id: Long): EntryEntity? {
        return entryDao.getEntryByIdDirect(id)
    }

    override fun getEntriesForMonth(year: Int, month: Int): Flow<List<EntryEntity>> {
        val yearMonth = YearMonth.of(year, month)
        val startDate = yearMonth.atDay(1).format(dateFormatter)
        val endDate = yearMonth.atEndOfMonth().format(dateFormatter)
        return entryDao.getEntriesInRange(startDate, endDate)
    }

    override fun getAllEntries(): Flow<List<EntryEntity>> {
        return entryDao.getAllEntries()
    }

    override fun searchEntries(query: String): Flow<List<EntryEntity>> {
        val sanitizedQuery = query.trim()
        return entryDao.searchEntries(sanitizedQuery)
    }

    override suspend fun saveEntry(entry: EntryEntity): Long {
        val now = System.currentTimeMillis()
        
        // Check if an existing entry exists for this date to preserve ID if necessary
        val existing = entryDao.getEntryByDateDirect(entry.date.format(dateFormatter))
        val entryToSave = if (existing != null && entry.id == 0L) {
            entry.copy(
                id = existing.id,
                createdAt = existing.createdAt,
                updatedAt = now
            )
        } else {
            entry.copy(
                createdAt = if (entry.createdAt == 0L) now else entry.createdAt,
                updatedAt = now
            )
        }

        return entryDao.upsertEntry(entryToSave)
    }

    override suspend fun deleteEntry(entry: EntryEntity) {
        entryDao.deleteEntry(entry)
    }

    override suspend fun deleteEntryById(id: Long) {
        entryDao.deleteEntryById(id)
    }

    override suspend fun deleteEntryByDate(date: LocalDate) {
        val dateString = date.format(dateFormatter)
        entryDao.deleteEntryByDate(dateString)
    }

    override fun getEntryCount(): Flow<Int> {
        return entryDao.getEntryCount()
    }
}
