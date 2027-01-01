package com.diario.pastel.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries ORDER BY createdAt DESC")
    fun all(): Flow<List<DiaryEntry>>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun get(id: Long): DiaryEntry?

    @Query("SELECT * FROM entries")
    suspend fun snapshot(): List<DiaryEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DiaryEntry): Long

    @Delete
    suspend fun delete(entry: DiaryEntry)
}
