package com.personalos.domain.repository

import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTargetHistory
import kotlinx.coroutines.flow.Flow

interface HabitRepository {
    suspend fun createHabitWithInitialTarget(
        habit: Habit,
        initialTarget: HabitTargetHistory,
    )

    suspend fun upsertHabit(habit: Habit)

    suspend fun getById(id: String): Habit?

    fun observeActiveHabits(): Flow<List<Habit>>

    fun observeAllHabits(): Flow<List<Habit>>

    fun observeTargetHistory(habitId: String): Flow<List<HabitTargetHistory>>

    suspend fun updateHabitTarget(
        habitId: String,
        newTargetValue: Double,
        frequency: HabitFrequency,
        unit: String?,
        effectiveFrom: String,
        nowMillis: Long,
    ): HabitTargetHistory

    suspend fun recordHabitLog(
        habitId: String,
        date: String,
        recordedValue: Double,
        note: String? = null,
        nowMillis: Long,
    ): HabitLog

    suspend fun getLogForDate(
        habitId: String,
        date: String,
    ): HabitLog?

    fun observeLogsByDate(date: String): Flow<List<HabitLog>>

    fun observeLogsForHabitInRange(
        habitId: String,
        startDate: String,
        endDate: String,
    ): Flow<List<HabitLog>>

    suspend fun archiveHabit(
        habitId: String,
        nowMillis: Long,
    ): Habit
}
