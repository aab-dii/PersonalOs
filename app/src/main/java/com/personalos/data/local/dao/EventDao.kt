package com.personalos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.personalos.data.local.entity.EventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Upsert
    suspend fun upsert(entity: EventEntity)

    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EventEntity?

    @Query("SELECT * FROM events WHERE date = :date ORDER BY start_at ASC, created_at ASC")
    fun observeByDate(date: String): Flow<List<EventEntity>>

    @Query(
        "SELECT * FROM events WHERE date BETWEEN :startDate AND :endDate " +
            "ORDER BY date ASC, start_at ASC, created_at ASC",
    )
    fun observeByDateRange(
        startDate: String,
        endDate: String,
    ): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY date ASC, start_at ASC, created_at ASC")
    suspend fun getAll(): List<EventEntity>

    @Query("DELETE FROM events")
    suspend fun deleteAll()

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteById(id: String)
}
