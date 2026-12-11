package com.dokanerhisab.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CacheDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CacheEntity)

    @Query("SELECT json FROM cache WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT json FROM cache WHERE `key` = :key")
    fun observe(key: String): Flow<String?>
}

@Dao
interface PendingDao {
    @Insert
    suspend fun insert(entity: PendingMutationEntity): Long

    @Query("SELECT * FROM pending_mutations ORDER BY created_at ASC")
    suspend fun all(): List<PendingMutationEntity>

    @Query("SELECT * FROM pending_mutations ORDER BY created_at ASC")
    fun observeAll(): Flow<List<PendingMutationEntity>>

    @Query("SELECT COUNT(*) FROM pending_mutations")
    fun observeCount(): Flow<Int>

    @Query("UPDATE pending_mutations SET status = :status, retries = retries + 1, last_error = :error WHERE id = :id")
    suspend fun markFailed(id: Long, status: String, error: String)

    @Query("DELETE FROM pending_mutations WHERE id = :id")
    suspend fun remove(id: Long)

    @Query("DELETE FROM pending_mutations")
    suspend fun clear()
}