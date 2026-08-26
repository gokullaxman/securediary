package com.example.securediary.data.repository

import com.example.securediary.data.local.entity.EntryEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface EntryRepository {
    fun getEntryByDate(date: LocalDate): Flow<EntryEntity?>
    suspend fun getEntryByDateDirect(date: LocalDate): EntryEntity?
    fun getEntryById(id: Long): Flow<EntryEntity?>
    suspend fun getEntryByIdDirect(id: Long): EntryEntity?
    fun getEntriesForMonth(year: Int, month: Int): Flow<List<EntryEntity>>
    fun getAllEntries(): Flow<List<EntryEntity>>
    fun searchEntries(query: String): Flow<List<EntryEntity>>
    suspend fun saveEntry(entry: EntryEntity): Long
    suspend fun deleteEntry(entry: EntryEntity)
    suspend fun deleteEntryById(id: Long)
    suspend fun deleteEntryByDate(date: LocalDate)
    fun getEntryCount(): Flow<Int>
}
