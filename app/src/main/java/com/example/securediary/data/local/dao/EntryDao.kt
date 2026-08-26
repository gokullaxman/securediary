package com.example.securediary.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.securediary.data.local.entity.EntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: EntryEntity): Long

    @Query("SELECT * FROM entries WHERE date = :dateString LIMIT 1")
    fun getEntryByDate(dateString: String): Flow<EntryEntity?>

    @Query("SELECT * FROM entries WHERE date = :dateString LIMIT 1")
    suspend fun getEntryByDateDirect(dateString: String): EntryEntity?

    @Query("SELECT * FROM entries WHERE id = :id LIMIT 1")
    fun getEntryById(id: Long): Flow<EntryEntity?>

    @Query("SELECT * FROM entries WHERE id = :id LIMIT 1")
    suspend fun getEntryByIdDirect(id: Long): EntryEntity?

    @Query("SELECT * FROM entries WHERE date >= :startDateString AND date <= :endDateString ORDER BY date ASC")
    fun getEntriesInRange(startDateString: String, endDateString: String): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries ORDER BY date DESC")
    fun getAllEntries(): Flow<List<EntryEntity>>

    @Query(
        """
        SELECT * FROM entries 
        WHERE title LIKE '%' || :query || '%' 
           OR content LIKE '%' || :query || '%' 
           OR date LIKE '%' || :query || '%' 
        ORDER BY date DESC
        """
    )
    fun searchEntries(query: String): Flow<List<EntryEntity>>

    @Delete
    suspend fun deleteEntry(entry: EntryEntity)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)

    @Query("DELETE FROM entries WHERE date = :dateString")
    suspend fun deleteEntryByDate(dateString: String)

    @Query("SELECT COUNT(*) FROM entries")
    fun getEntryCount(): Flow<Int>
}
