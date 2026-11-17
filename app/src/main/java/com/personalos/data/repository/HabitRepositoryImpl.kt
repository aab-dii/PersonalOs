package com.personalos.data.repository

import androidx.room.withTransaction
import com.personalos.core.common.IdGenerator
import com.personalos.data.local.dao.HabitDao
import com.personalos.data.local.database.PersonalOSDatabase
import com.personalos.data.local.mapper.toDomain
import com.personalos.data.local.mapper.toEntity
import com.personalos.domain.model.Habit
import com.personalos.domain.model.HabitFrequency
import com.personalos.domain.model.HabitLog
import com.personalos.domain.model.HabitTargetHistory
import com.personalos.domain.model.HabitTrackingType
import com.personalos.domain.repository.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class HabitRepositoryImpl @Inject constructor(
    private val database: PersonalOSDatabase,
    private val habitDao: HabitDao,
) : HabitRepository {
    override suspend fun createHabitWithInitialTarget(
        habit: Habit,
        initialTarget: HabitTargetHistory,
    ) {
        require(initialTarget.habitId == habit.id) {
            "Initial target habitId (${initialTarget.habitId}) must match habit id (${habit.id})"
        }
        validateTargetForTrackingType(habit.trackingType, initialTarget.targetValue)
        database.withTransaction {
            habitDao.upsertHabit(habit.toEntity())
            habitDao.insertTargetHistory(initialTarget.toEntity())
        }
    }

    override suspend fun upsertHabit(habit: Habit) {
        habitDao.upsertHabit(habit.toEntity())
    }

    override suspend fun getById(id: String): Habit? = habitDao.getHabitById(id)?.toDomain()

    override fun observeActiveHabits(): Flow<List<Habit>> =
        habitDao.observeActiveHabits().map { list -> list.map { it.toDomain() } }

    override fun observeAllHabits(): Flow<List<Habit>> =
        habitDao.observeAllHabits().map { list -> list.map { it.toDomain() } }

    override fun observeTargetHistory(habitId: String): Flow<List<HabitTargetHistory>> =
        habitDao.observeTargetHistory(habitId).map { list -> list.map { it.toDomain() } }

    override suspend fun updateHabitTarget(
        habitId: String,
        newTargetValue: Double,
        frequency: HabitFrequency,
        unit: String?,
        effectiveFrom: String,
        nowMillis: Long,
    ): HabitTargetHistory = database.withTransaction {
        val currentHabit = habitDao.getHabitById(habitId)?.toDomain()
            ?: throw NoSuchElementException("Habit not found: $habitId")
        validateTargetForTrackingType(currentHabit.trackingType, newTargetValue)

        val snapshot = HabitTargetHistory(
            id = IdGenerator.newId(),
            habitId = habitId,
            targetValue = newTargetValue,
            frequency = frequency,
            unit = unit,
            effectiveFrom = effectiveFrom,
            createdAt = nowMillis,
        )
        habitDao.insertTargetHistory(snapshot.toEntity())

        val updatedHabit = currentHabit.copy(
            frequency = frequency,
            unit = unit?.trim()?.ifBlank { null },
            updatedAt = maxOf(nowMillis, currentHabit.updatedAt),
        )
        habitDao.upsertHabit(updatedHabit.toEntity())
        snapshot
    }

    override suspend fun recordHabitLog(
        habitId: String,
        date: String,
        recordedValue: Double,
        note: String?,
        nowMillis: Long,
    ): HabitLog = database.withTransaction {
        val habit = habitDao.getHabitById(habitId)?.toDomain()
            ?: throw NoSuchElementException("Habit not found: $habitId")
        validateMeasurementForTrackingType(habit.trackingType, recordedValue)

        val history = habitDao.getTargetHistoryForHabit(habitId).map { it.toDomain() }
        val effectiveTarget = HabitTargetHistory.resolveEffectiveTarget(history, forDate = date)
            ?: throw IllegalStateException("Habit $habitId has no target configuration")

        val existing = habitDao.getLogForDate(habitId, date)?.toDomain()
        val resolvedTarget = if (existing != null) {
            habitDao.getTargetHistoryById(existing.targetHistoryId)?.toDomain() ?: effectiveTarget
        } else {
            effectiveTarget
        }

        val log = HabitLog(
            id = existing?.id ?: IdGenerator.newId(),
            habitId = habitId,
            targetHistoryId = resolvedTarget.id,
            date = date,
            recordedValue = recordedValue,
            isCompleted = recordedValue >= resolvedTarget.targetValue,
            note = note?.trim()?.ifBlank { null },
            createdAt = existing?.createdAt ?: nowMillis,
            updatedAt = maxOf(nowMillis, existing?.updatedAt ?: nowMillis),
        )
        habitDao.upsertLog(log.toEntity())
        log
    }

    override suspend fun getLogForDate(
        habitId: String,
        date: String,
    ): HabitLog? = habitDao.getLogForDate(habitId, date)?.toDomain()

    override fun observeLogsByDate(date: String): Flow<List<HabitLog>> =
        habitDao.observeLogsByDate(date).map { list -> list.map { it.toDomain() } }

    override fun observeLogsForHabitInRange(
        habitId: String,
        startDate: String,
        endDate: String,
    ): Flow<List<HabitLog>> =
        habitDao.observeLogsForHabitInRange(habitId, startDate, endDate)
            .map { list -> list.map { it.toDomain() } }

    override suspend fun archiveHabit(
        habitId: String,
        nowMillis: Long,
    ): Habit = database.withTransaction {
        val current = habitDao.getHabitById(habitId)?.toDomain()
            ?: throw NoSuchElementException("Habit not found: $habitId")
        val archived = current.archive(nowMillis)
        if (archived != current) {
            habitDao.upsertHabit(archived.toEntity())
        }
        archived
    }

    private fun validateTargetForTrackingType(
        trackingType: HabitTrackingType,
        targetValue: Double,
    ) {
        if (trackingType == HabitTrackingType.BINARY) {
            require(targetValue == 1.0) { "Binary habit targetValue must be 1.0" }
        } else {
            require(targetValue > 0.0 && targetValue.isFinite()) {
                "Habit targetValue must be finite and positive"
            }
        }
    }

    private fun validateMeasurementForTrackingType(
        trackingType: HabitTrackingType,
        recordedValue: Double,
    ) {
        require(recordedValue >= 0.0 && recordedValue.isFinite()) {
            "Habit measurement must be finite and non-negative"
        }
        if (trackingType == HabitTrackingType.BINARY) {
            require(recordedValue == 0.0 || recordedValue == 1.0) {
                "Binary habit measurement must be 0.0 or 1.0"
            }
        }
    }
}
