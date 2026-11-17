package com.personalos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.personalos.data.local.entity.TimeBlockEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeBlockDao {
    @Upsert
    suspend fun upsert(entity: TimeBlockEntity)

    @Query("SELECT * FROM time_blocks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TimeBlockEntity?

    @Query("SELECT * FROM time_blocks WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<TimeBlockEntity?>

    @Query("SELECT * FROM time_blocks WHERE date = :date ORDER BY start_at ASC, created_at ASC")
    fun observeByDate(date: String): Flow<List<TimeBlockEntity>>

    @Query(
        "SELECT * FROM time_blocks WHERE date BETWEEN :startDate AND :endDate " +
            "ORDER BY date ASC, start_at ASC, created_at ASC",
    )
    fun observeByDateRange(
        startDate: String,
        endDate: String,
    ): Flow<List<TimeBlockEntity>>

    @Query("SELECT * FROM time_blocks WHERE task_id = :taskId ORDER BY date ASC, start_at ASC")
    fun observeByTaskId(taskId: String): Flow<List<TimeBlockEntity>>

    @Query("SELECT * FROM time_blocks WHERE task_id IS NOT NULL ORDER BY date ASC, start_at ASC")
    fun observeLinkedTimeBlocks(): Flow<List<TimeBlockEntity>>

    @Query("SELECT * FROM time_blocks ORDER BY date ASC, start_at ASC, created_at ASC")
    suspend fun getAll(): List<TimeBlockEntity>

    @Query("DELETE FROM time_blocks")
    suspend fun deleteAll()

    @Query("DELETE FROM time_blocks WHERE id = :id")
    suspend fun deleteById(id: String)
}
