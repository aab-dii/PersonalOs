package com.personalos.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.personalos.data.local.entity.HabitEntity
import com.personalos.data.local.entity.HabitLogEntity
import com.personalos.data.local.entity.HabitTargetHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Upsert
    suspend fun upsertHabit(entity: HabitEntity)

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabitById(id: String): HabitEntity?

    @Query("SELECT * FROM habits WHERE is_archived = 0 ORDER BY created_at ASC")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY is_archived ASC, created_at ASC")
    fun observeAllHabits(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTargetHistory(entity: HabitTargetHistoryEntity)

    @Query(
        "SELECT * FROM habit_target_history WHERE habit_id = :habitId " +
            "ORDER BY effective_from ASC, created_at ASC",
    )
    suspend fun getTargetHistoryForHabit(habitId: String): List<HabitTargetHistoryEntity>

    @Query(
        "SELECT * FROM habit_target_history WHERE habit_id = :habitId " +
            "ORDER BY effective_from ASC, created_at ASC",
    )
    fun observeTargetHistory(habitId: String): Flow<List<HabitTargetHistoryEntity>>

    @Query("SELECT * FROM habit_target_history WHERE id = :id LIMIT 1")
    suspend fun getTargetHistoryById(id: String): HabitTargetHistoryEntity?

    @Upsert
    suspend fun upsertLog(entity: HabitLogEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLog(entity: HabitLogEntity)

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId AND date = :date LIMIT 1")
    suspend fun getLogForDate(
        habitId: String,
        date: String,
    ): HabitLogEntity?

    @Query("SELECT * FROM habit_logs WHERE date = :date ORDER BY created_at ASC")
    fun observeLogsByDate(date: String): Flow<List<HabitLogEntity>>

    @Query(
        "SELECT * FROM habit_logs WHERE habit_id = :habitId " +
            "AND date BETWEEN :startDate AND :endDate ORDER BY date ASC",
    )
    fun observeLogsForHabitInRange(
        habitId: String,
        startDate: String,
        endDate: String,
    ): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habits ORDER BY created_at ASC")
    suspend fun getAllHabits(): List<HabitEntity>

    @Query("SELECT * FROM habit_target_history ORDER BY effective_from ASC, created_at ASC")
    suspend fun getAllTargetHistories(): List<HabitTargetHistoryEntity>

    @Query("SELECT * FROM habit_logs ORDER BY date ASC, created_at ASC")
    suspend fun getAllLogs(): List<HabitLogEntity>

    @Query("DELETE FROM habit_logs")
    suspend fun deleteAllLogs()

    @Query("DELETE FROM habit_target_history")
    suspend fun deleteAllTargetHistories()

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()
}
