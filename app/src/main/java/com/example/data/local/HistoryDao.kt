package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE type = :type ORDER BY createdAt DESC, id DESC")
    fun observeByType(type: HistoryType): Flow<List<HistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity): Long

    @Query("DELETE FROM history WHERE id NOT IN (SELECT id FROM history ORDER BY createdAt DESC, id DESC LIMIT 10000)")
    suspend fun trimToLimit()

    @Transaction
    suspend fun insertAndTrim(entry: HistoryEntity): Long {
        val id = insert(entry)
        trimToLimit()
        return id
    }

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history WHERE type = :type")
    suspend fun clearByType(type: HistoryType)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}
