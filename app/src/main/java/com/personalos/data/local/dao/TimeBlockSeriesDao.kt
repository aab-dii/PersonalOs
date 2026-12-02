package com.personalos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.personalos.data.local.entity.TimeBlockSeriesEntity

@Dao
interface TimeBlockSeriesDao {
    @Upsert
    suspend fun upsert(entity: TimeBlockSeriesEntity)

    @Query("SELECT * FROM time_block_series WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TimeBlockSeriesEntity?

    @Query("SELECT * FROM time_block_series WHERE is_active = 1 ORDER BY created_at ASC")
    suspend fun getActiveSeries(): List<TimeBlockSeriesEntity>

    @Query("SELECT * FROM time_block_series ORDER BY created_at ASC")
    suspend fun getAll(): List<TimeBlockSeriesEntity>

    @Query("DELETE FROM time_block_series")
    suspend fun deleteAll()
}
