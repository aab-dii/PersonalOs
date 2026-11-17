package com.personalos.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.personalos.data.local.entity.ActualActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActualActivityDao {
    @Upsert
    suspend fun upsert(entity: ActualActivityEntity)

    @Query("SELECT * FROM actual_activities WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ActualActivityEntity?

    @Query("SELECT * FROM actual_activities WHERE time_block_id = :timeBlockId LIMIT 1")
    suspend fun getByTimeBlockId(timeBlockId: String): ActualActivityEntity?

    @Query(
        "SELECT * FROM actual_activities WHERE date = :date " +
            "ORDER BY COALESCE(start_at, created_at) ASC, created_at ASC",
    )
    fun observeByDate(date: String): Flow<List<ActualActivityEntity>>

    @Query(
        "SELECT * FROM actual_activities WHERE date BETWEEN :startDate AND :endDate " +
            "ORDER BY date ASC, COALESCE(start_at, created_at) ASC, created_at ASC",
    )
    fun observeByDateRange(
        startDate: String,
        endDate: String,
    ): Flow<List<ActualActivityEntity>>

    @Query("SELECT * FROM actual_activities ORDER BY date ASC, created_at ASC")
    suspend fun getAll(): List<ActualActivityEntity>

    @Query("DELETE FROM actual_activities")
    suspend fun deleteAll()

    @Query("DELETE FROM actual_activities WHERE id = :id")
    suspend fun deleteById(id: String)
}
