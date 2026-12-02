package com.personalos.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.personalos.data.local.entity.TimeBlockEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeBlockDao {
    @Upsert
    suspend fun upsert(entity: TimeBlockEntity)

    @Upsert
    suspend fun upsertAll(entities: List<TimeBlockEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreAll(entities: List<TimeBlockEntity>)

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

    @Query("SELECT * FROM time_blocks WHERE series_id = :seriesId ORDER BY date ASC, start_at ASC, created_at ASC")
    suspend fun getBySeriesId(seriesId: String): List<TimeBlockEntity>

    @Query(
        "DELETE FROM time_blocks " +
            "WHERE series_id = :seriesId AND status = 'PLANNED' AND COALESCE(series_occurrence_date, date) >= :pivotDate",
    )
    suspend fun deletePlannedBySeriesIdFromDate(
        seriesId: String,
        pivotDate: String,
    ): Int

    @Query("DELETE FROM time_blocks WHERE series_id = :seriesId AND status = 'PLANNED'")
    suspend fun deletePlannedBySeriesId(seriesId: String): Int

    @Query("DELETE FROM time_blocks")
    suspend fun deleteAll()

    @Query("DELETE FROM time_blocks WHERE id = :id")
    suspend fun deleteById(id: String)
}
